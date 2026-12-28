package com.example.analytics

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.audio.OperationType
import com.example.audio.handleFirestoreError
import com.example.data.PreferencesRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val REPO_TAG = "AdminAnalyticsRepo"
private const val COLLECTION_INSTALLS = "analytics_installs"
private const val COLLECTION_HISTORICAL = "analytics_historical"

class AdminAnalyticsRepository(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val analyticsManager: AnalyticsManager
) {
    private val appContext = context.applicationContext

    private val firestore: FirebaseFirestore? by lazy {
        if (!com.example.isFirebaseInitialized(appContext)) return@lazy null
        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.onFailure {
            Log.w(REPO_TAG, "Named Firestore initialization failed: ${it.message}")
        }.getOrNull()
    }

    private fun currentAuth(): FirebaseAuth? = com.example.safeFirebaseAuth(appContext)

    fun currentAdminAccessState(): AdminAccessState {
        val user = currentAuth()?.currentUser
        return AdminAccessEvaluator.evaluate(
            email = user?.email,
            emailVerified = user?.isEmailVerified == true
        )
    }

    /**
     * Records one anonymous install/session heartbeat for the currently signed-in account.
     * Strictly scoped to `/analytics_installs/{uid}` so users can never read or alter others' rows.
     * Fails gracefully when offline or signed out so Kural reading is never impacted.
     */
    suspend fun syncCurrentUserSession(incrementOpenCount: Boolean): Result<Unit> {
        val user = currentAuth()?.currentUser ?: return Result.success(Unit)
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val uid = user.uid
        val path = "$COLLECTION_INSTALLS/$uid"
        val todayUtc = UtcDateHelper.todayUtcDate()
        val channel = analyticsManager.detectInstallChannel()
        val localMeta = preferencesRepository.getOrCreateLocalInstallMetadata(todayUtc)

        return try {
            val docRef = db.collection(COLLECTION_INSTALLS).document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "installId" to localMeta.installId,
                    "installChannel" to channel.wireValue,
                    "appVersion" to BuildConfig.VERSION_NAME,
                    "firstOpenDate" to localMeta.firstOpenDateUtc,
                    "lastActiveDate" to todayUtc,
                    "activeDates" to listOf(todayUtc),
                    "openCount" to 1,
                    "firstOpenAt" to FieldValue.serverTimestamp(),
                    "lastOpenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val existingDates = (snapshot.get("activeDates") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter(UtcDateHelper::isValidDateKey)
                    .orEmpty()
                val updatedDates = (existingDates + todayUtc)
                    .distinct()
                    .sortedDescending()
                    .take(MAX_ACTIVE_DATES_STORED)
                val existingOpens = (snapshot.get("openCount") as? Number)?.toInt() ?: 1
                val nextOpens = if (incrementOpenCount) {
                    (existingOpens + 1).coerceAtMost(1_000_000)
                } else {
                    existingOpens.coerceAtLeast(1)
                }
                val updates = hashMapOf<String, Any>(
                    "appVersion" to BuildConfig.VERSION_NAME,
                    "lastActiveDate" to todayUtc,
                    "activeDates" to updatedDates,
                    "openCount" to nextOpens,
                    "lastOpenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Reads real aggregate analytics records exclusively for the verified Admin email.
     * Server-side Firestore Security Rules enforce this gate independently of the client check.
     */
    suspend fun loadAdminAnalyticsStats(): Result<AdminAnalyticsStats> {
        val accessState = currentAdminAccessState()
        if (accessState !is AdminAccessState.Authorized) {
            return Result.failure(
                SecurityException("Access denied: admin verification required.")
            )
        }
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val todayUtc = UtcDateHelper.todayUtcDate()

        return try {
            val installsSnapshot = db.collection(COLLECTION_INSTALLS).get().await()
            val installRecords = installsSnapshot.documents.mapNotNull { doc ->
                doc.toInstallRecordOrNull()
            }

            val historicalSummaries = try {
                val histSnapshot = db.collection(COLLECTION_HISTORICAL).get().await()
                histSnapshot.documents.mapNotNull { doc ->
                    doc.toHistoricalSummaryOrNull()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, COLLECTION_HISTORICAL)
                emptyList()
            }

            val hasGaResource = listOf("ga_trackingId", "firebase_analytics_measurement_id").any { resName ->
                val resId = appContext.resources.getIdentifier(resName, "string", appContext.packageName)
                resId != 0 && appContext.getString(resId).isNotBlank()
            }
            val stats = AnalyticsStatsCalculator.compute(
                records = installRecords,
                historicalSummaries = historicalSummaries,
                todayUtcDate = todayUtc,
                firebaseAnalyticsConfiguredInJson = hasGaResource
            )
            Result.success(stats)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.LIST, COLLECTION_INSTALLS)
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COLLECTION_INSTALLS)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toInstallRecordOrNull(): AnalyticsInstallRecord? {
        return runCatching {
            val rawDates = (get("activeDates") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter(UtcDateHelper::isValidDateKey)
                .orEmpty()
            AnalyticsInstallRecord(
                userId = getString("userId").orEmpty(),
                installId = getString("installId").orEmpty(),
                installChannel = getString("installChannel") ?: InstallChannel.UNKNOWN.wireValue,
                appVersion = getString("appVersion").orEmpty(),
                firstOpenDate = getString("firstOpenDate").orEmpty(),
                lastActiveDate = getString("lastActiveDate").orEmpty(),
                activeDates = rawDates,
                openCount = (get("openCount") as? Number)?.toInt() ?: 0,
                firstOpenAt = getTimestamp("firstOpenAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                lastOpenAt = getTimestamp("lastOpenAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }.getOrNull()
    }

    private fun DocumentSnapshot.toHistoricalSummaryOrNull(): AnalyticsHistoricalSummary? {
        return runCatching {
            AnalyticsHistoricalSummary(
                periodLabel = getString("periodLabel").orEmpty(),
                source = getString("source").orEmpty(),
                totalInstalls = (get("totalInstalls") as? Number)?.toInt() ?: 0,
                totalOpens = (get("totalOpens") as? Number)?.toInt() ?: 0,
                notes = getString("notes").orEmpty(),
                importedAt = getTimestamp("importedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }.getOrNull()
    }
}

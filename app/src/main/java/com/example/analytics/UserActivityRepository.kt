package com.example.analytics

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.audio.OperationType
import com.example.audio.handleFirestoreError
import com.example.data.ActiveActivitySessionLocal
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.PreferencesRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val ACTIVITY_TAG = "UserActivityRepo"
private const val COLLECTION_INSTALLS = "analytics_installs"
private const val MAX_DURATION_SECONDS = 604_800L
private const val QUERY_LIMIT_SESSIONS = 250L
private const val QUERY_LIMIT_EVENTS = 500L

data class AuthenticatedUserSnapshot(
    val uid: String,
    val email: String?,
    val emailVerified: Boolean,
    val displayName: String?
)

class UserActivityRepository(
    context: Context,
    private val preferencesRepository: PreferencesRepository
) {
    private val appContext = context.applicationContext

    private val firestore: FirebaseFirestore? by lazy {
        if (!com.example.isFirebaseInitialized(appContext)) return@lazy null
        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.onFailure {
            Log.w(ACTIVITY_TAG, "Named Firestore initialization failed: ${it.message}")
        }.getOrNull()
    }

    internal var clockMs: () -> Long = { System.currentTimeMillis() }

    internal var currentUserProvider: () -> AuthenticatedUserSnapshot? = {
        com.example.safeFirebaseAuth(appContext)?.currentUser?.let { user ->
            AuthenticatedUserSnapshot(
                uid = user.uid,
                email = user.email,
                emailVerified = user.isEmailVerified,
                displayName = user.displayName
            )
        }
    }

    internal var sessionCreator: suspend (sessionId: String, payload: Map<String, Any?>) -> Result<Unit> = { sessionId, payload ->
        val db = firestore
        if (db == null) {
            Result.failure(IllegalStateException("Firestore unavailable"))
        } else {
            try {
                db.collection(COLLECTION_ACTIVITY_SESSIONS).document(sessionId).set(payload).await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_ACTIVITY_SESSIONS/$sessionId")
                Result.failure(e)
            }
        }
    }

    internal var sessionUpdater: suspend (sessionId: String, updates: Map<String, Any?>) -> Result<Unit> = { sessionId, updates ->
        val db = firestore
        if (db == null) {
            Result.failure(IllegalStateException("Firestore unavailable"))
        } else {
            try {
                db.collection(COLLECTION_ACTIVITY_SESSIONS).document(sessionId).update(updates).await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_ACTIVITY_SESSIONS/$sessionId")
                Result.failure(e)
            }
        }
    }

    internal var eventCreator: suspend (eventId: String, payload: Map<String, Any?>) -> Result<Unit> = { eventId, payload ->
        val db = firestore
        if (db == null) {
            Result.failure(IllegalStateException("Firestore unavailable"))
        } else {
            try {
                db.collection(COLLECTION_ACTIVITY_EVENTS).document(eventId).set(payload).await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_ACTIVITY_EVENTS/$eventId")
                Result.failure(e)
            }
        }
    }

    internal var dashboardFetcher: suspend () -> Result<ActivityDashboardData> = {
        fetchDashboardFromFirestore()
    }

    internal var retentionWriter: suspend (policy: AnalyticsRetentionPolicy, updatedByUid: String) -> Result<Unit> = { policy, updatedByUid ->
        val db = firestore
        if (db == null) {
            Result.failure(IllegalStateException("Firestore unavailable"))
        } else {
            try {
                val payload = hashMapOf<String, Any>(
                    "retentionDays" to policy.retentionDays.coerceIn(7, 730),
                    "showDisplayNames" to policy.showDisplayNames,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "updatedBy" to updatedByUid
                )
                db.collection(COLLECTION_ANALYTICS_CONFIG)
                    .document(DOC_ANALYTICS_RETENTION)
                    .set(payload)
                    .await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_ANALYTICS_CONFIG/$DOC_ANALYTICS_RETENTION")
                Result.failure(e)
            }
        }
    }

    fun currentAccessState(): AdminAccessState {
        val user = currentUserProvider() ?: return AdminAccessState.SignedOut
        return AdminAccessEvaluator.evaluate(email = user.email, emailVerified = user.emailVerified)
    }

    /**
     * Marks any previously open local session for the current user as interrupted (estimated duration)
     * before starting a fresh session on login/app relaunch.
     */
    suspend fun markPendingSessionInterruptedIfNeeded(): Result<Unit> {
        val user = currentUserProvider() ?: return Result.success(Unit)
        val pending = preferencesRepository.getActiveActivitySession() ?: return Result.success(Unit)
        if (pending.userId != user.uid) {
            preferencesRepository.clearActiveActivitySession()
            return Result.success(Unit)
        }
        val estimatedSeconds = ((pending.lastSeenAtMs - pending.loginAtMs) / 1000L)
            .coerceIn(0L, MAX_DURATION_SECONDS)
        val updates = hashMapOf<String, Any?>(
            "lastSeenAt" to Timestamp(java.util.Date(pending.lastSeenAtMs.coerceAtLeast(pending.loginAtMs))),
            "logoutDate" to "",
            "logoutAt" to null,
            "sessionStatus" to SessionStatus.INTERRUPTED.wireValue,
            "durationSeconds" to estimatedSeconds.toInt(),
            "isEstimatedDuration" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val res = sessionUpdater(pending.sessionId, updates)
        preferencesRepository.clearActiveActivitySession()
        return res
    }

    /**
     * Starts a new authenticated user session (only after closing any previous interrupted one)
     * and appends a login event.
     */
    suspend fun recordLogin(markPreviousInterrupted: Boolean = true): Result<String?> {
        val user = currentUserProvider() ?: return Result.success(null)
        if (markPreviousInterrupted) {
            val existing = preferencesRepository.getActiveActivitySession()
            if (existing != null && existing.userId == user.uid) {
                markPendingSessionInterruptedIfNeeded()
            } else if (existing != null) {
                preferencesRepository.clearActiveActivitySession()
            }
        }
        val nowMs = clockMs()
        val todayUtc = UtcDateHelper.todayUtcDate(nowMs)
        val pid = PseudonymousIdGenerator.fromUid(user.uid)
        val safeName = UserDisplayNameResolver.sanitizeForStorage(user.displayName)
        val suffix = UUID.randomUUID().toString().replace("-", "").take(16)
        val sessionId = PseudonymousIdGenerator.safeDocId("ses", user.uid, suffix)

        val sessionPayload = hashMapOf<String, Any?>(
            "sessionId" to sessionId,
            "userId" to user.uid,
            "pseudonymousId" to pid,
            "displayName" to safeName,
            "loginDate" to todayUtc,
            "loginAt" to FieldValue.serverTimestamp(),
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "logoutDate" to "",
            "logoutAt" to null,
            "sessionStatus" to SessionStatus.ACTIVE.wireValue,
            "durationSeconds" to 0,
            "isEstimatedDuration" to false,
            "isHistorical" to false,
            "appVersion" to BuildConfig.VERSION_NAME.take(32),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        preferencesRepository.saveActiveActivitySession(
            ActiveActivitySessionLocal(
                sessionId = sessionId,
                userId = user.uid,
                loginAtMs = nowMs,
                lastSeenAtMs = nowMs,
                loginDateUtc = todayUtc
            )
        )

        val sessionResult = sessionCreator(sessionId, sessionPayload)
        if (sessionResult.isFailure) {
            return Result.failure(sessionResult.exceptionOrNull() ?: IllegalStateException("Session create failed"))
        }

        appendEvent(
            user = user,
            eventType = ActivityEventType.LOGIN,
            kuralId = "",
            kuralNumber = 0,
            collectionId = "",
            deliveryStatus = "none",
            sessionId = sessionId,
            nowMs = nowMs
        )
        return Result.success(sessionId)
    }

    /**
     * Updates lastSeenAt and duration for the current user's active session while app is foregrounded.
     * If no local session exists for this user, creates one cleanly.
     */
    suspend fun recordHeartbeat(): Result<Unit> {
        val user = currentUserProvider() ?: return Result.success(Unit)
        val local = preferencesRepository.getActiveActivitySession()
        if (local == null || local.userId != user.uid) {
            return recordLogin(markPreviousInterrupted = false).map { Unit }
        }
        val nowMs = clockMs()
        val elapsedSeconds = ((nowMs - local.loginAtMs) / 1000L).coerceIn(0L, MAX_DURATION_SECONDS)
        preferencesRepository.updateActiveActivitySessionLastSeen(local.sessionId, nowMs)
        val updates = hashMapOf<String, Any?>(
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "durationSeconds" to elapsedSeconds.toInt(),
            "isEstimatedDuration" to false,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return sessionUpdater(local.sessionId, updates)
    }

    /**
     * Records an individual logout for ONLY the currently authenticated user.
     * Never signs out other users, never requires Admin approval, and preserves favourites/settings.
     */
    suspend fun recordLogoutForCurrentUser(): Result<Unit> {
        val user = currentUserProvider() ?: run {
            preferencesRepository.clearActiveActivitySession()
            return Result.success(Unit)
        }
        val nowMs = clockMs()
        val todayUtc = UtcDateHelper.todayUtcDate(nowMs)
        val local = preferencesRepository.getActiveActivitySession()
        val activeSessionId = if (local != null && local.userId == user.uid) local.sessionId else ""

        if (activeSessionId.isNotEmpty() && local != null) {
            val durationSeconds = ((nowMs - local.loginAtMs) / 1000L).coerceIn(0L, MAX_DURATION_SECONDS)
            val updates = hashMapOf<String, Any?>(
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "logoutDate" to todayUtc,
                "logoutAt" to FieldValue.serverTimestamp(),
                "sessionStatus" to SessionStatus.LOGGED_OUT.wireValue,
                "durationSeconds" to durationSeconds.toInt(),
                "isEstimatedDuration" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            sessionUpdater(activeSessionId, updates)
        }

        val eventResult = appendEvent(
            user = user,
            eventType = ActivityEventType.LOGOUT,
            kuralId = "",
            kuralNumber = 0,
            collectionId = "",
            deliveryStatus = "none",
            sessionId = activeSessionId,
            nowMs = nowMs
        )
        preferencesRepository.clearActiveActivitySession()
        return eventResult
    }

    /**
     * Records that the authenticated user copied a Kural.
     * PRIVACY GUARANTEE: Accepts ONLY KuralEntity metadata — NEVER clipboard text or pasted contents.
     */
    suspend fun recordKuralCopy(kural: KuralEntity): Result<Unit> {
        val user = currentUserProvider() ?: return Result.success(Unit)
        val validCollection = KuralCollection.fromId(kural.collectionId).id
        val validNumber = kural.kuralNumber.takeIf { it in 1..1330 } ?: return Result.success(Unit)
        val activeSessionId = preferencesRepository.getActiveActivitySession()
            ?.takeIf { it.userId == user.uid }
            ?.sessionId
            .orEmpty()
        val kuralId = kural.uid.ifBlank { KuralEntity.makeUid(validCollection, validNumber) }.take(80)
        return appendEvent(
            user = user,
            eventType = ActivityEventType.COPY,
            kuralId = kuralId,
            kuralNumber = validNumber,
            collectionId = validCollection,
            deliveryStatus = "completed",
            sessionId = activeSessionId,
            nowMs = clockMs()
        )
    }

    /**
     * Records that the authenticated user initiated sharing a Kural.
     * ACCURACY GUARANTEE: Always stores deliveryStatus = "initiated" (never claims confirmed delivery).
     */
    suspend fun recordKuralShareInitiated(kural: KuralEntity): Result<Unit> {
        val user = currentUserProvider() ?: return Result.success(Unit)
        val validCollection = KuralCollection.fromId(kural.collectionId).id
        val validNumber = kural.kuralNumber.takeIf { it in 1..1330 } ?: return Result.success(Unit)
        val activeSessionId = preferencesRepository.getActiveActivitySession()
            ?.takeIf { it.userId == user.uid }
            ?.sessionId
            .orEmpty()
        val kuralId = kural.uid.ifBlank { KuralEntity.makeUid(validCollection, validNumber) }.take(80)
        return appendEvent(
            user = user,
            eventType = ActivityEventType.SHARE_INITIATED,
            kuralId = kuralId,
            kuralNumber = validNumber,
            collectionId = validCollection,
            deliveryStatus = "initiated",
            sessionId = activeSessionId,
            nowMs = clockMs()
        )
    }

    /**
     * Admin-only read of activity sessions, Copy/Share/Login-Logout events, historical installs,
     * and retention config. Server-side Firestore Security Rules enforce Owner-only access independently.
     */
    suspend fun loadActivityDashboardData(): Result<ActivityDashboardData> {
        if (currentAccessState() !is AdminAccessState.Authorized) {
            return Result.failure(SecurityException("Access denied: verified owner authorization required."))
        }
        return dashboardFetcher()
    }

    /**
     * Admin-only update of retention window and display-name privacy toggle.
     */
    suspend fun saveRetentionPolicy(
        retentionDays: Int,
        showDisplayNames: Boolean
    ): Result<AnalyticsRetentionPolicy> {
        val user = currentUserProvider()
        if (user == null || currentAccessState() !is AdminAccessState.Authorized) {
            return Result.failure(SecurityException("Access denied: verified owner authorization required."))
        }
        val clamped = retentionDays.coerceIn(7, 730)
        val policy = AnalyticsRetentionPolicy(
            retentionDays = clamped,
            showDisplayNames = showDisplayNames,
            updatedAtMs = clockMs(),
            updatedBy = user.uid
        )
        return retentionWriter(policy, user.uid).map { policy }
    }

    private suspend fun appendEvent(
        user: AuthenticatedUserSnapshot,
        eventType: ActivityEventType,
        kuralId: String,
        kuralNumber: Int,
        collectionId: String,
        deliveryStatus: String,
        sessionId: String,
        nowMs: Long
    ): Result<Unit> {
        val suffix = UUID.randomUUID().toString().replace("-", "").take(16)
        val eventId = PseudonymousIdGenerator.safeDocId("evt", user.uid, suffix)
        val payload = hashMapOf<String, Any?>(
            "eventId" to eventId,
            "userId" to user.uid,
            "pseudonymousId" to PseudonymousIdGenerator.fromUid(user.uid),
            "displayName" to UserDisplayNameResolver.sanitizeForStorage(user.displayName),
            "eventType" to eventType.wireValue,
            "kuralId" to kuralId,
            "kuralNumber" to kuralNumber,
            "collectionId" to collectionId,
            "eventDate" to UtcDateHelper.todayUtcDate(nowMs),
            "eventAt" to FieldValue.serverTimestamp(),
            "deliveryStatus" to deliveryStatus,
            "isHistorical" to false,
            "sessionId" to sessionId.take(160)
        )
        return eventCreator(eventId, payload)
    }

    private suspend fun fetchDashboardFromFirestore(): Result<ActivityDashboardData> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            val sessionsSnap = db.collection(COLLECTION_ACTIVITY_SESSIONS)
                .orderBy("loginAt", Query.Direction.DESCENDING)
                .limit(QUERY_LIMIT_SESSIONS)
                .get()
                .await()
            val sessions = sessionsSnap.documents.mapNotNull { it.toActivitySessionOrNull() }

            val eventsSnap = db.collection(COLLECTION_ACTIVITY_EVENTS)
                .orderBy("eventAt", Query.Direction.DESCENDING)
                .limit(QUERY_LIMIT_EVENTS)
                .get()
                .await()
            val events = eventsSnap.documents.mapNotNull { it.toActivityEventOrNull() }

            val historicalInstalls = try {
                val snap = db.collection(COLLECTION_INSTALLS).get().await()
                snap.documents.mapNotNull { it.toHistoricalInstallOrNull() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, COLLECTION_INSTALLS)
                emptyList()
            }

            val retention = try {
                val snap = db.collection(COLLECTION_ANALYTICS_CONFIG)
                    .document(DOC_ANALYTICS_RETENTION)
                    .get()
                    .await()
                if (snap.exists()) {
                    AnalyticsRetentionPolicy(
                        retentionDays = ((snap.get("retentionDays") as? Number)?.toInt() ?: 90).coerceIn(7, 730),
                        showDisplayNames = snap.getBoolean("showDisplayNames") ?: true,
                        updatedAtMs = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .toEpochMsOrNull(),
                        updatedBy = snap.getString("updatedBy").orEmpty()
                    )
                } else {
                    AnalyticsRetentionPolicy()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AnalyticsRetentionPolicy()
            }

            Result.success(
                ActivityDashboardData(
                    sessions = sessions,
                    events = events,
                    historicalInstallUsers = historicalInstalls,
                    retentionPolicy = retention,
                    loadedAtMs = clockMs()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COLLECTION_ACTIVITY_SESSIONS)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toActivitySessionOrNull(): UserActivitySession? = runCatching {
        UserActivitySession(
            sessionId = getString("sessionId") ?: id,
            userId = getString("userId").orEmpty(),
            pseudonymousId = getString("pseudonymousId").orEmpty(),
            displayName = getString("displayName").orEmpty(),
            loginDate = getString("loginDate").orEmpty(),
            loginAtMs = getTimestamp("loginAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).toEpochMsOrNull(),
            lastSeenAtMs = getTimestamp("lastSeenAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).toEpochMsOrNull(),
            logoutDate = getString("logoutDate").orEmpty(),
            logoutAtMs = getTimestamp("logoutAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).toEpochMsOrNull(),
            sessionStatus = SessionStatus.fromWireValue(getString("sessionStatus")),
            durationSeconds = (get("durationSeconds") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            isEstimatedDuration = getBoolean("isEstimatedDuration") ?: false,
            isHistorical = getBoolean("isHistorical") ?: false,
            appVersion = getString("appVersion").orEmpty()
        )
    }.getOrNull()

    private fun DocumentSnapshot.toActivityEventOrNull(): UserActivityEvent? = runCatching {
        val type = ActivityEventType.fromWireValue(getString("eventType")) ?: return@runCatching null
        UserActivityEvent(
            eventId = getString("eventId") ?: id,
            userId = getString("userId").orEmpty(),
            pseudonymousId = getString("pseudonymousId").orEmpty(),
            displayName = getString("displayName").orEmpty(),
            eventType = type,
            kuralId = getString("kuralId").orEmpty(),
            kuralNumber = (get("kuralNumber") as? Number)?.toInt() ?: 0,
            collectionId = getString("collectionId").orEmpty(),
            eventDate = getString("eventDate").orEmpty(),
            eventAtMs = getTimestamp("eventAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).toEpochMsOrNull(),
            deliveryStatus = getString("deliveryStatus").orEmpty(),
            isHistorical = getBoolean("isHistorical") ?: false,
            sessionId = getString("sessionId").orEmpty()
        )
    }.getOrNull()

    private fun DocumentSnapshot.toHistoricalInstallOrNull(): AnalyticsInstallRecord? = runCatching {
        AnalyticsInstallRecord(
            userId = getString("userId").orEmpty(),
            installId = getString("installId").orEmpty(),
            installChannel = getString("installChannel") ?: InstallChannel.UNKNOWN.wireValue,
            appVersion = getString("appVersion").orEmpty(),
            firstOpenDate = getString("firstOpenDate").orEmpty(),
            lastActiveDate = getString("lastActiveDate").orEmpty(),
            openCount = (get("openCount") as? Number)?.toInt() ?: 0,
            firstOpenAt = getTimestamp("firstOpenAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            lastOpenAt = getTimestamp("lastOpenAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }.getOrNull()
}

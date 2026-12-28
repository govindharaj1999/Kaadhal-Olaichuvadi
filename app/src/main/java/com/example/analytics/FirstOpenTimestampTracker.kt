package com.example.analytics

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.PreferencesRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val FIRST_OPEN_TAG = "FirstOpenTracker"
private const val COLLECTION_INSTALLS = "analytics_installs"
private const val FIELD_FIRST_OPEN_AT = "firstOpenAt"

data class FormattedFirstOpen(
    val isAvailable: Boolean,
    val dateLine: String,
    val timeLine: String? = null
)

object FirstOpenTimestampFormatter {
    const val IST_ZONE_ID = "Asia/Kolkata"
    const val NOT_AVAILABLE_TEXT = "First Open Date: Not Available"

    fun format(epochMs: Long?): FormattedFirstOpen {
        if (epochMs == null || epochMs <= 0L) {
            return FormattedFirstOpen(
                isAvailable = false,
                dateLine = NOT_AVAILABLE_TEXT,
                timeLine = null
            )
        }

        val istZone = TimeZone.getTimeZone(IST_ZONE_ID)
        val instantDate = Date(epochMs)
        val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply {
            timeZone = istZone
        }
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.US).apply {
            timeZone = istZone
        }

        return FormattedFirstOpen(
            isAvailable = true,
            dateLine = "First Opened: ${dateFormat.format(instantDate)}",
            timeLine = "Time: ${timeFormat.format(instantDate).uppercase(Locale.US)} IST"
        )
    }
}

/**
 * Isolated write-once tracker for the app's first-open timestamp.
 *
 * - On a brand-new install (no prior install metadata in DataStore), captures the
 *   first-open epoch timestamp once and never overwrites it on subsequent launches.
 * - On an upgraded existing install where prior install metadata already exists without
 *   an exact timestamp, refuses to fabricate a timestamp from the current clock and only
 *   adopts a real committed server `firstOpenAt` timestamp from the signed-in user's own
 *   Firestore `/analytics_installs/{uid}` document if available.
 * - Strictly read-only toward Firestore and never logs user IDs, emails, or tokens.
 */
class FirstOpenTimestampTracker(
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
            Log.w(FIRST_OPEN_TAG, "Named Firestore initialization unavailable")
        }.getOrNull()
    }

    val firstOpenTimestampMs: Flow<Long?> = preferencesRepository.firstOpenTimestampMs

    suspend fun recordFirstOpenIfEligible(nowMs: Long = System.currentTimeMillis()): Long? {
        return preferencesRepository.recordOrGetFirstOpenTimestampMs(nowMs)
    }

    suspend fun syncFromAuthenticatedFirestoreIfAvailable(): Long? {
        val uid = com.example.safeFirebaseAuth(appContext)?.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val db = firestore ?: return null

        return try {
            val snapshot = db.collection(COLLECTION_INSTALLS)
                .document(uid)
                .get()
                .await()
            if (!snapshot.exists()) return null

            val serverTimestamp = snapshot.getTimestamp(
                FIELD_FIRST_OPEN_AT,
                DocumentSnapshot.ServerTimestampBehavior.NONE
            ) ?: return null

            val serverEpochMs = serverTimestamp.toDate().time
            if (serverEpochMs <= 0L) return null

            preferencesRepository.saveServerFirstOpenTimestampIfMissing(serverEpochMs)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Log.w(FIRST_OPEN_TAG, "Server first-open timestamp unavailable")
            null
        }
    }
}

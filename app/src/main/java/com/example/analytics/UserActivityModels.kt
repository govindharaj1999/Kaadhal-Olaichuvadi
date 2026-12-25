package com.example.analytics

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

const val COLLECTION_ACTIVITY_SESSIONS: String = "user_activity_sessions"
const val COLLECTION_ACTIVITY_EVENTS: String = "user_activity_events"
const val COLLECTION_ANALYTICS_CONFIG: String = "analytics_config"
const val DOC_ANALYTICS_RETENTION: String = "retention"

enum class ActivityEventType(val wireValue: String) {
    LOGIN("login"),
    LOGOUT("logout"),
    COPY("copy"),
    SHARE_INITIATED("share_initiated");

    companion object {
        fun fromWireValue(raw: String?): ActivityEventType? =
            entries.firstOrNull { it.wireValue == raw }
    }
}

enum class SessionStatus(val wireValue: String) {
    ACTIVE("active"),
    LOGGED_OUT("logged_out"),
    INTERRUPTED("interrupted");

    companion object {
        fun fromWireValue(raw: String?): SessionStatus =
            entries.firstOrNull { it.wireValue == raw } ?: INTERRUPTED
    }
}

enum class ActivityDateRange {
    TODAY,
    YESTERDAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
    CUSTOM
}

enum class ActivityFilterType {
    ALL,
    COPY,
    SHARE,
    LOGIN_LOGOUT
}

@Keep
@IgnoreExtraProperties
data class UserActivitySession(
    val sessionId: String = "",
    val userId: String = "",
    val pseudonymousId: String = "",
    val displayName: String = "",
    val loginDate: String = "",
    val loginAtMs: Long? = null,
    val lastSeenAtMs: Long? = null,
    val logoutDate: String = "",
    val logoutAtMs: Long? = null,
    val sessionStatus: SessionStatus = SessionStatus.INTERRUPTED,
    val durationSeconds: Long = 0L,
    val isEstimatedDuration: Boolean = false,
    val isHistorical: Boolean = false,
    val appVersion: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserActivityEvent(
    val eventId: String = "",
    val userId: String = "",
    val pseudonymousId: String = "",
    val displayName: String = "",
    val eventType: ActivityEventType = ActivityEventType.LOGIN,
    val kuralId: String = "",
    val kuralNumber: Int = 0,
    val collectionId: String = "",
    val eventDate: String = "",
    val eventAtMs: Long? = null,
    val deliveryStatus: String = "none",
    val isHistorical: Boolean = false,
    val sessionId: String = ""
)

data class AnalyticsRetentionPolicy(
    val retentionDays: Int = 90,
    val showDisplayNames: Boolean = true,
    val updatedAtMs: Long? = null,
    val updatedBy: String = ""
)

data class ActivityFilterState(
    val dateRange: ActivityDateRange = ActivityDateRange.LAST_30_DAYS,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val userQuery: String = "",
    val kuralNumberQuery: String = "",
    val filterType: ActivityFilterType = ActivityFilterType.ALL
)

data class ActivityDashboardData(
    val sessions: List<UserActivitySession> = emptyList(),
    val events: List<UserActivityEvent> = emptyList(),
    val historicalInstallUsers: List<AnalyticsInstallRecord> = emptyList(),
    val retentionPolicy: AnalyticsRetentionPolicy = AnalyticsRetentionPolicy(),
    val loadedAtMs: Long = System.currentTimeMillis()
) {
    val hasAnyHistoricalRecords: Boolean
        get() = sessions.any { it.isHistorical } ||
            events.any { it.isHistorical } ||
            historicalInstallUsers.isNotEmpty()
}

data class FilteredActivityResult(
    val sessions: List<UserActivitySession>,
    val copyEvents: List<UserActivityEvent>,
    val shareEvents: List<UserActivityEvent>,
    val loginLogoutEvents: List<UserActivityEvent>,
    val totalUniqueUsers: Int,
    val totalVisits: Int,
    val activeSessionsCount: Int,
    val historicalUsersCount: Int,
    val dateStartKey: String?,
    val dateEndKey: String?
)

object PseudonymousIdGenerator {
    fun fromUid(uid: String): String {
        val clean = uid.trim()
        if (clean.isEmpty()) return "USR-00000000"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("kaadhal_olai_pid_v1:$clean".toByteArray(Charsets.UTF_8))
        val hex = digest.take(4).joinToString("") { "%02X".format(it) }
        return "USR-$hex"
    }

    fun safeDocId(prefix: String, rawUid: String, suffix: String): String {
        val sanitizedUid = rawUid.replace(Regex("[^a-zA-Z0-9_]"), "").take(18).ifEmpty { "u" }
        val sanitizedSuffix = suffix.replace(Regex("[^a-zA-Z0-9_]"), "").take(24)
        return "${prefix}_${sanitizedUid}_$sanitizedSuffix"
    }
}

object UserDisplayNameResolver {
    fun sanitizeForStorage(rawDisplayName: String?): String {
        val trimmed = rawDisplayName?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        // Never store email addresses as display names for privacy
        if (trimmed.contains("@")) return ""
        return trimmed.take(80)
    }

    fun labelForAdmin(
        displayName: String,
        pseudonymousId: String,
        showDisplayNames: Boolean
    ): String {
        val safePid = pseudonymousId.ifBlank { "USR-00000000" }
        val safeName = displayName.trim()
        return if (showDisplayNames && safeName.isNotEmpty() && !safeName.contains("@")) {
            "$safeName ($safePid)"
        } else {
            safePid
        }
    }
}

object ActivityTimeFormatter {
    fun formatDateTime(epochMs: Long?, fallbackDateKey: String = ""): String {
        if (epochMs == null || epochMs <= 0L) {
            return fallbackDateKey.ifBlank { "நேரம் பதிவாகவில்லை" }
        }
        val fmt = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US)
        return fmt.format(Date(epochMs))
    }

    fun formatDurationTamil(durationSeconds: Long, isEstimated: Boolean, status: SessionStatus): String {
        val clamped = durationSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600L
        val minutes = (clamped % 3600L) / 60L
        val seconds = clamped % 60L
        val base = when {
            hours > 0L -> "${hours} மணி ${minutes} நிமி"
            minutes > 0L -> "${minutes} நிமி ${seconds} விநா"
            else -> "${seconds} விநா"
        }
        return when {
            status == SessionStatus.ACTIVE -> "~$base (செயலில் உள்ளது)"
            status == SessionStatus.INTERRUPTED || isEstimated -> "~$base (மதிப்பீடு)"
            else -> base
        }
    }

    fun localDateKey(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }
        return fmt.format(Date(epochMs))
    }

    fun utcDateKey(epochMs: Long): String = UtcDateHelper.todayUtcDate(epochMs)

    fun resolveDateBoundsUtc(
        range: ActivityDateRange,
        customStart: String,
        customEnd: String,
        todayUtc: String = UtcDateHelper.todayUtcDate()
    ): Pair<String?, String?> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        val baseCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = fmt.parse(todayUtc) ?: Date()
        }
        fun daysAgo(days: Int): String {
            val copy = baseCal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, -days)
            return fmt.format(copy.time)
        }
        return when (range) {
            ActivityDateRange.TODAY -> todayUtc to todayUtc
            ActivityDateRange.YESTERDAY -> daysAgo(1) to daysAgo(1)
            ActivityDateRange.LAST_7_DAYS -> daysAgo(6) to todayUtc
            ActivityDateRange.LAST_30_DAYS -> daysAgo(29) to todayUtc
            ActivityDateRange.CUSTOM -> {
                val start = customStart.trim().takeIf(UtcDateHelper::isValidDateKey)
                val end = customEnd.trim().takeIf(UtcDateHelper::isValidDateKey)
                if (start != null && end != null && start > end) {
                    end to start
                } else {
                    start to end
                }
            }
        }
    }
}

object ActivityFilterEngine {
    fun filter(
        data: ActivityDashboardData,
        filterState: ActivityFilterState,
        todayUtc: String = UtcDateHelper.todayUtcDate()
    ): FilteredActivityResult {
        val (startKey, endKey) = ActivityTimeFormatter.resolveDateBoundsUtc(
            range = filterState.dateRange,
            customStart = filterState.customStartDate,
            customEnd = filterState.customEndDate,
            todayUtc = todayUtc
        )
        val userNeedle = filterState.userQuery.trim().lowercase(Locale.ROOT)
        val kuralNeedle = filterState.kuralNumberQuery.trim().toIntOrNull()
        val hasKuralQuery = filterState.kuralNumberQuery.trim().isNotEmpty()

        fun inDateRange(dateKey: String): Boolean {
            if (startKey == null && endKey == null) return true
            if (!UtcDateHelper.isValidDateKey(dateKey)) return false
            if (startKey != null && dateKey < startKey) return false
            if (endKey != null && dateKey > endKey) return false
            return true
        }

        fun matchesUser(userId: String, pseudonymousId: String, displayName: String): Boolean {
            if (userNeedle.isEmpty()) return true
            return userId.lowercase(Locale.ROOT).contains(userNeedle) ||
                pseudonymousId.lowercase(Locale.ROOT).contains(userNeedle) ||
                displayName.lowercase(Locale.ROOT).contains(userNeedle)
        }

        val filteredSessions = data.sessions
            .filter { session ->
                inDateRange(session.loginDate) &&
                    matchesUser(session.userId, session.pseudonymousId, session.displayName)
            }
            .sortedByDescending { it.loginAtMs ?: 0L }

        val dateAndUserEvents = data.events
            .filter { event ->
                inDateRange(event.eventDate) &&
                    matchesUser(event.userId, event.pseudonymousId, event.displayName)
            }
            .sortedByDescending { it.eventAtMs ?: 0L }

        val matchesKuralFilter: (UserActivityEvent) -> Boolean = { event ->
            if (!hasKuralQuery) true
            else if (kuralNeedle == null) false
            else event.kuralNumber == kuralNeedle
        }

        val showCopy = filterState.filterType == ActivityFilterType.ALL ||
            filterState.filterType == ActivityFilterType.COPY
        val showShare = filterState.filterType == ActivityFilterType.ALL ||
            filterState.filterType == ActivityFilterType.SHARE
        val showLoginLogout = filterState.filterType == ActivityFilterType.ALL ||
            filterState.filterType == ActivityFilterType.LOGIN_LOGOUT

        val copyEvents = if (showCopy) {
            dateAndUserEvents.filter { it.eventType == ActivityEventType.COPY && matchesKuralFilter(it) }
        } else {
            emptyList()
        }

        val shareEvents = if (showShare) {
            dateAndUserEvents.filter { it.eventType == ActivityEventType.SHARE_INITIATED && matchesKuralFilter(it) }
        } else {
            emptyList()
        }

        val loginLogoutEvents = if (showLoginLogout && !hasKuralQuery) {
            dateAndUserEvents.filter {
                it.eventType == ActivityEventType.LOGIN || it.eventType == ActivityEventType.LOGOUT
            }
        } else {
            emptyList()
        }

        val uniqueUserIds = mutableSetOf<String>()
        filteredSessions.forEach { if (it.userId.isNotBlank()) uniqueUserIds.add(it.userId) }
        data.historicalInstallUsers
            .filter { record ->
                matchesUser(
                    record.userId,
                    PseudonymousIdGenerator.fromUid(record.userId),
                    ""
                )
            }
            .forEach { if (it.userId.isNotBlank()) uniqueUserIds.add(it.userId) }

        val activeCount = filteredSessions.count { it.sessionStatus == SessionStatus.ACTIVE }
        val historicalUsers = data.historicalInstallUsers.size

        return FilteredActivityResult(
            sessions = if (hasKuralQuery) emptyList() else filteredSessions,
            copyEvents = copyEvents,
            shareEvents = shareEvents,
            loginLogoutEvents = loginLogoutEvents,
            totalUniqueUsers = uniqueUserIds.size,
            totalVisits = filteredSessions.size,
            activeSessionsCount = activeCount,
            historicalUsersCount = historicalUsers,
            dateStartKey = startKey,
            dateEndKey = endKey
        )
    }
}

internal fun Timestamp?.toEpochMsOrNull(): Long? = this?.toDate()?.time

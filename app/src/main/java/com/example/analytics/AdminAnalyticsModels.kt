package com.example.analytics

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

const val ADMIN_EMAIL: String = "govindharaj716@gmail.com"
const val MAX_ACTIVE_DATES_STORED: Int = 62

enum class InstallChannel(val wireValue: String) {
    DIRECT_SHARED_APK("direct_shared_apk"),
    GOOGLE_PLAY("google_play"),
    OTHER_STORE("other_store"),
    UNKNOWN("unknown");

    companion object {
        fun fromWireValue(raw: String?): InstallChannel {
            return entries.firstOrNull { it.wireValue == raw } ?: UNKNOWN
        }
    }
}

sealed interface AdminAccessState {
    data object SignedOut : AdminAccessState
    data class Unauthorized(
        val email: String?,
        val emailVerified: Boolean
    ) : AdminAccessState
    data class Authorized(
        val email: String
    ) : AdminAccessState
}

object AdminAccessEvaluator {
    fun evaluate(email: String?, emailVerified: Boolean): AdminAccessState {
        val normalized = email?.trim()
        if (normalized.isNullOrEmpty()) return AdminAccessState.SignedOut
        return if (normalized.equals(ADMIN_EMAIL, ignoreCase = true) && emailVerified) {
            AdminAccessState.Authorized(normalized)
        } else {
            AdminAccessState.Unauthorized(email = normalized, emailVerified = emailVerified)
        }
    }

    fun isAuthorizedOwner(email: String?, emailVerified: Boolean): Boolean {
        return evaluate(email, emailVerified) is AdminAccessState.Authorized
    }
}

@Keep
@IgnoreExtraProperties
data class AnalyticsInstallRecord(
    val userId: String = "",
    val installId: String = "",
    val installChannel: String = InstallChannel.UNKNOWN.wireValue,
    val appVersion: String = "",
    val firstOpenDate: String = "",
    val lastActiveDate: String = "",
    val activeDates: List<String> = emptyList(),
    val openCount: Int = 1,
    val firstOpenAt: Timestamp? = null,
    val lastOpenAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnalyticsHistoricalSummary(
    val periodLabel: String = "",
    val source: String = "",
    val totalInstalls: Int = 0,
    val totalOpens: Int = 0,
    val notes: String = "",
    val importedAt: Timestamp? = null
)

data class DailyUsagePoint(
    val dateKey: String,
    val shortLabel: String,
    val activeUsers: Int,
    val newInstalls: Int
)

data class AdminAnalyticsStats(
    val totalRecordedInstalls: Int = 0,
    val totalAppOpens: Long = 0L,
    val dau: Int = 0,
    val wau: Int = 0,
    val mau: Int = 0,
    val newUsersToday: Int = 0,
    val returningUsersToday: Int = 0,
    val newUsersLast30Days: Int = 0,
    val returningUsersLast30Days: Int = 0,
    val channelCounts: Map<InstallChannel, Int> = emptyMap(),
    val dailyTrend: List<DailyUsagePoint> = emptyList(),
    val historicalSummaries: List<AnalyticsHistoricalSummary> = emptyList(),
    val collectionStartDate: String? = null,
    val todayUtcDate: String = "",
    val firebaseAnalyticsConfiguredInJson: Boolean = false
) {
    val historicalDataAvailable: Boolean
        get() = historicalSummaries.isNotEmpty()
}

object UtcDateHelper {
    private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun isValidDateKey(value: String): Boolean = DATE_REGEX.matches(value)

    fun todayUtcDate(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        return fmt.format(nowMs)
    }

    fun recentDateKeys(days: Int, endDateKey: String): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = fmt.parse(endDateKey) ?: Calendar.getInstance(TimeZone.getTimeZone("UTC")).time
        }
        val result = ArrayList<String>(days)
        for (i in (days - 1) downTo 0) {
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, -i)
            result.add(fmt.format(copy.time))
        }
        return result
    }

    fun shortLabel(dateKey: String): String {
        return if (dateKey.length == 10) {
            "${dateKey.substring(5, 7)}/${dateKey.substring(8, 10)}"
        } else {
            dateKey
        }
    }
}

object AnalyticsStatsCalculator {
    fun compute(
        records: List<AnalyticsInstallRecord>,
        historicalSummaries: List<AnalyticsHistoricalSummary>,
        todayUtcDate: String,
        firebaseAnalyticsConfiguredInJson: Boolean = false
    ): AdminAnalyticsStats {
        val last7Days = UtcDateHelper.recentDateKeys(days = 7, endDateKey = todayUtcDate).toSet()
        val last14Days = UtcDateHelper.recentDateKeys(days = 14, endDateKey = todayUtcDate)
        val last30Days = UtcDateHelper.recentDateKeys(days = 30, endDateKey = todayUtcDate).toSet()

        var dau = 0
        var wau = 0
        var mau = 0
        var newToday = 0
        var returningToday = 0
        var new30 = 0
        var returning30 = 0
        var totalOpens = 0L

        val channelCounts = InstallChannel.entries.associateWith { 0 }.toMutableMap()
        val trendActive = last14Days.associateWith { 0 }.toMutableMap()
        val trendNew = last14Days.associateWith { 0 }.toMutableMap()

        var earliestDate: String? = null

        for (record in records) {
            val dates = record.activeDates.filter(UtcDateHelper::isValidDateKey).toSet()
            val firstDate = record.firstOpenDate.takeIf(UtcDateHelper::isValidDateKey)
            totalOpens += record.openCount.coerceAtLeast(0).toLong()

            val channel = InstallChannel.fromWireValue(record.installChannel)
            channelCounts[channel] = (channelCounts[channel] ?: 0) + 1

            if (firstDate != null) {
                if (earliestDate == null || firstDate < earliestDate) {
                    earliestDate = firstDate
                }
            }

            val activeToday = todayUtcDate in dates
            if (activeToday) {
                dau++
                if (firstDate == todayUtcDate) {
                    newToday++
                } else if (firstDate != null && firstDate < todayUtcDate) {
                    returningToday++
                }
            }

            if (dates.any { it in last7Days }) wau++

            val activeIn30 = dates.any { it in last30Days }
            if (activeIn30) {
                mau++
                if (firstDate != null && firstDate in last30Days) {
                    new30++
                    if (record.openCount > 1 || dates.size > 1) {
                        returning30++
                    }
                } else if (firstDate != null) {
                    returning30++
                }
            }

            for (dateKey in last14Days) {
                if (dateKey in dates) {
                    trendActive[dateKey] = (trendActive[dateKey] ?: 0) + 1
                }
                if (firstDate == dateKey) {
                    trendNew[dateKey] = (trendNew[dateKey] ?: 0) + 1
                }
            }
        }

        val dailyTrend = last14Days.map { dateKey ->
            DailyUsagePoint(
                dateKey = dateKey,
                shortLabel = UtcDateHelper.shortLabel(dateKey),
                activeUsers = trendActive[dateKey] ?: 0,
                newInstalls = trendNew[dateKey] ?: 0
            )
        }

        return AdminAnalyticsStats(
            totalRecordedInstalls = records.size,
            totalAppOpens = totalOpens,
            dau = dau,
            wau = wau,
            mau = mau,
            newUsersToday = newToday,
            returningUsersToday = returningToday,
            newUsersLast30Days = new30,
            returningUsersLast30Days = returning30,
            channelCounts = channelCounts,
            dailyTrend = dailyTrend,
            historicalSummaries = historicalSummaries,
            collectionStartDate = earliestDate,
            todayUtcDate = todayUtcDate,
            firebaseAnalyticsConfiguredInJson = firebaseAnalyticsConfiguredInJson
        )
    }
}

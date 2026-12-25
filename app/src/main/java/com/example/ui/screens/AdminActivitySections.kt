package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.analytics.ActivityDashboardData
import com.example.analytics.ActivityDateRange
import com.example.analytics.ActivityEventType
import com.example.analytics.ActivityFilterEngine
import com.example.analytics.ActivityFilterState
import com.example.analytics.ActivityFilterType
import com.example.analytics.ActivityTimeFormatter
import com.example.analytics.AnalyticsRetentionPolicy
import com.example.analytics.SessionStatus
import com.example.analytics.UserActivityEvent
import com.example.analytics.UserActivitySession
import com.example.analytics.UserDisplayNameResolver
import com.example.data.KuralCollection
import com.example.ui.ActivityDashboardState
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

@Composable
fun AdminActivityTrackingSections(
    activityState: ActivityDashboardState,
    filterState: ActivityFilterState,
    retentionMessage: String?,
    isSavingRetention: Boolean,
    onRefreshActivity: () -> Unit,
    onUpdateFilter: ((ActivityFilterState) -> ActivityFilterState) -> Unit,
    onResetFilter: () -> Unit,
    onSaveRetentionPolicy: (Int, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_activity_sections_root"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        when (activityState) {
            is ActivityDashboardState.Idle,
            is ActivityDashboardState.Loading -> {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.admin_activity_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is ActivityDashboardState.Error -> {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.admin_activity_error_title),
                            fontFamily = TamilSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = activityState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        OutlinedButton(
                            onClick = onRefreshActivity,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.admin_retry))
                        }
                    }
                }
            }

            is ActivityDashboardState.Loaded -> {
                val data = activityState.data
                val filtered = remember(data, filterState) {
                    ActivityFilterEngine.filter(data = data, filterState = filterState)
                }
                val showNames = data.retentionPolicy.showDisplayNames

                ActivityFiltersCard(
                    filterState = filterState,
                    rangeStart = filtered.dateStartKey,
                    rangeEnd = filtered.dateEndKey,
                    onUpdateFilter = onUpdateFilter,
                    onResetFilter = onResetFilter
                )

                UserActivityHistoryCard(
                    data = data,
                    sessions = filtered.sessions,
                    loginLogoutEvents = filtered.loginLogoutEvents,
                    totalUniqueUsers = filtered.totalUniqueUsers,
                    totalVisits = filtered.totalVisits,
                    activeSessionsCount = filtered.activeSessionsCount,
                    historicalUsersCount = filtered.historicalUsersCount,
                    showDisplayNames = showNames
                )

                if (filterState.filterType == ActivityFilterType.ALL ||
                    filterState.filterType == ActivityFilterType.COPY
                ) {
                    KuralCopyAuditCard(
                        copyEvents = filtered.copyEvents,
                        showDisplayNames = showNames
                    )
                }

                if (filterState.filterType == ActivityFilterType.ALL ||
                    filterState.filterType == ActivityFilterType.SHARE
                ) {
                    KuralShareAuditCard(
                        shareEvents = filtered.shareEvents,
                        showDisplayNames = showNames
                    )
                }

                RetentionPolicyCard(
                    policy = data.retentionPolicy,
                    isSaving = isSavingRetention,
                    statusMessage = retentionMessage,
                    onSave = onSaveRetentionPolicy
                )
            }
        }
    }
}

@Composable
private fun ActivityFiltersCard(
    filterState: ActivityFilterState,
    rangeStart: String?,
    rangeEnd: String?,
    onUpdateFilter: ((ActivityFilterState) -> ActivityFilterState) -> Unit,
    onResetFilter: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_activity_filters_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FilterList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.admin_filter_title),
                        fontFamily = TamilSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(
                    onClick = onResetFilter,
                    modifier = Modifier.testTag("admin_filter_clear_button")
                ) {
                    Text(text = stringResource(R.string.admin_filter_clear))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_today),
                    selected = filterState.dateRange == ActivityDateRange.TODAY,
                    tag = "admin_filter_today",
                    onClick = { onUpdateFilter { it.copy(dateRange = ActivityDateRange.TODAY) } }
                )
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_yesterday),
                    selected = filterState.dateRange == ActivityDateRange.YESTERDAY,
                    tag = "admin_filter_yesterday",
                    onClick = { onUpdateFilter { it.copy(dateRange = ActivityDateRange.YESTERDAY) } }
                )
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_7d),
                    selected = filterState.dateRange == ActivityDateRange.LAST_7_DAYS,
                    tag = "admin_filter_7d",
                    onClick = { onUpdateFilter { it.copy(dateRange = ActivityDateRange.LAST_7_DAYS) } }
                )
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_30d),
                    selected = filterState.dateRange == ActivityDateRange.LAST_30_DAYS,
                    tag = "admin_filter_30d",
                    onClick = { onUpdateFilter { it.copy(dateRange = ActivityDateRange.LAST_30_DAYS) } }
                )
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_custom),
                    selected = filterState.dateRange == ActivityDateRange.CUSTOM,
                    tag = "admin_filter_custom",
                    onClick = { onUpdateFilter { it.copy(dateRange = ActivityDateRange.CUSTOM) } }
                )
            }

            if (filterState.dateRange == ActivityDateRange.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filterState.customStartDate,
                        onValueChange = { value ->
                            onUpdateFilter { it.copy(customStartDate = value.take(10)) }
                        },
                        label = { Text(stringResource(R.string.admin_filter_start_date_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_filter_custom_start")
                    )
                    OutlinedTextField(
                        value = filterState.customEndDate,
                        onValueChange = { value ->
                            onUpdateFilter { it.copy(customEndDate = value.take(10)) }
                        },
                        label = { Text(stringResource(R.string.admin_filter_end_date_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_filter_custom_end")
                    )
                }
            }

            if (!rangeStart.isNullOrBlank() || !rangeEnd.isNullOrBlank()) {
                Text(
                    text = stringResource(
                        R.string.admin_filter_range_summary,
                        rangeStart ?: "—",
                        rangeEnd ?: "—"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_type_all),
                    selected = filterState.filterType == ActivityFilterType.ALL,
                    tag = "admin_filter_type_all",
                    onClick = { onUpdateFilter { it.copy(filterType = ActivityFilterType.ALL) } }
                )
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_type_copy),
                    selected = filterState.filterType == ActivityFilterType.COPY,
                    tag = "admin_filter_type_copy",
                    onClick = { onUpdateFilter { it.copy(filterType = ActivityFilterType.COPY) } }
                )
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_type_share),
                    selected = filterState.filterType == ActivityFilterType.SHARE,
                    tag = "admin_filter_type_share",
                    onClick = { onUpdateFilter { it.copy(filterType = ActivityFilterType.SHARE) } }
                )
                FilterChipPill(
                    label = stringResource(R.string.admin_filter_type_auth),
                    selected = filterState.filterType == ActivityFilterType.LOGIN_LOGOUT,
                    tag = "admin_filter_type_auth",
                    onClick = { onUpdateFilter { it.copy(filterType = ActivityFilterType.LOGIN_LOGOUT) } }
                )
            }

            OutlinedTextField(
                value = filterState.userQuery,
                onValueChange = { value -> onUpdateFilter { it.copy(userQuery = value) } },
                label = { Text(stringResource(R.string.admin_filter_user_search)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_filter_user_input")
            )

            OutlinedTextField(
                value = filterState.kuralNumberQuery,
                onValueChange = { value ->
                    val digitsOnly = value.filter { it.isDigit() }.take(4)
                    onUpdateFilter { it.copy(kuralNumberQuery = digitsOnly) }
                },
                label = { Text(stringResource(R.string.admin_filter_kural_search)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_filter_kural_input")
            )
        }
    }
}

@Composable
private fun UserActivityHistoryCard(
    data: ActivityDashboardData,
    sessions: List<UserActivitySession>,
    loginLogoutEvents: List<UserActivityEvent>,
    totalUniqueUsers: Int,
    totalVisits: Int,
    activeSessionsCount: Int,
    historicalUsersCount: Int,
    showDisplayNames: Boolean
) {
    val olaColors = LocalOlaichuvadiColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_activity_history_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_activity_history_title),
                        fontFamily = TamilSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.admin_activity_history_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityMiniKpi(
                    label = stringResource(R.string.admin_activity_kpi_unique_users),
                    value = totalUniqueUsers.toString(),
                    modifier = Modifier.weight(1f)
                )
                ActivityMiniKpi(
                    label = stringResource(R.string.admin_activity_kpi_total_visits),
                    value = totalVisits.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityMiniKpi(
                    label = stringResource(R.string.admin_activity_kpi_active_sessions),
                    value = activeSessionsCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                ActivityMiniKpi(
                    label = stringResource(R.string.admin_activity_kpi_historical_users),
                    value = historicalUsersCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            if (!data.hasAnyHistoricalRecords) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_activity_historical_missing_banner")
                ) {
                    Text(
                        text = stringResource(R.string.admin_activity_historical_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.6f))

            if (sessions.isEmpty()) {
                Text(
                    text = stringResource(R.string.admin_activity_no_sessions),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sessions.forEachIndexed { index, session ->
                    if (index > 0) {
                        HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.5f))
                    }
                    ActivitySessionRow(session = session, showDisplayNames = showDisplayNames)
                }
            }

            if (loginLogoutEvents.isNotEmpty()) {
                HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.6f))
                Text(
                    text = stringResource(R.string.admin_activity_login_logout_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                loginLogoutEvents.take(20).forEach { event ->
                    val label = UserDisplayNameResolver.labelForAdmin(
                        displayName = event.displayName,
                        pseudonymousId = event.pseudonymousId,
                        showDisplayNames = showDisplayNames
                    )
                    val isLogin = event.eventType == ActivityEventType.LOGIN
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isLogin) Icons.AutoMirrored.Filled.Login
                            else Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = if (isLogin) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isLogin) stringResource(R.string.admin_activity_event_login)
                            else stringResource(R.string.admin_activity_event_logout),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = ActivityTimeFormatter.formatDateTime(event.eventAtMs, event.eventDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivitySessionRow(
    session: UserActivitySession,
    showDisplayNames: Boolean
) {
    val userLabel = UserDisplayNameResolver.labelForAdmin(
        displayName = session.displayName,
        pseudonymousId = session.pseudonymousId,
        showDisplayNames = showDisplayNames
    )
    val statusText = when (session.sessionStatus) {
        SessionStatus.ACTIVE -> stringResource(R.string.admin_activity_status_active)
        SessionStatus.LOGGED_OUT -> stringResource(R.string.admin_activity_status_logged_out)
        SessionStatus.INTERRUPTED -> stringResource(R.string.admin_activity_status_interrupted)
    }
    val logoutText = when (session.sessionStatus) {
        SessionStatus.ACTIVE -> stringResource(R.string.admin_activity_logout_active)
        SessionStatus.INTERRUPTED -> stringResource(R.string.admin_activity_logout_interrupted)
        SessionStatus.LOGGED_OUT -> ActivityTimeFormatter.formatDateTime(session.logoutAtMs, session.logoutDate)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = userLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = if (session.isHistorical) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
            ) {
                Text(
                    text = if (session.isHistorical) {
                        stringResource(R.string.admin_activity_historical_badge)
                    } else {
                        stringResource(R.string.admin_activity_new_badge)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (session.isHistorical) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = "${stringResource(R.string.admin_activity_login_label)} ${
                ActivityTimeFormatter.formatDateTime(session.loginAtMs, session.loginDate)
            }",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${stringResource(R.string.admin_activity_logout_label)} $logoutText",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${stringResource(R.string.admin_activity_duration_label)} ${
                ActivityTimeFormatter.formatDurationTamil(
                    durationSeconds = session.durationSeconds,
                    isEstimated = session.isEstimatedDuration,
                    status = session.sessionStatus
                )
            } • $statusText",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun KuralCopyAuditCard(
    copyEvents: List<UserActivityEvent>,
    showDisplayNames: Boolean
) {
    val olaColors = LocalOlaichuvadiColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_copy_audit_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.admin_copy_section_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.admin_copy_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
            if (copyEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.admin_copy_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                copyEvents.forEachIndexed { index, event ->
                    if (index > 0) {
                        HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.5f))
                    }
                    KuralEventRow(
                        event = event,
                        showDisplayNames = showDisplayNames,
                        extraStatusText = null
                    )
                }
            }
        }
    }
}

@Composable
private fun KuralShareAuditCard(
    shareEvents: List<UserActivityEvent>,
    showDisplayNames: Boolean
) {
    val olaColors = LocalOlaichuvadiColors.current
    val initiatedLabel = stringResource(R.string.admin_share_status_initiated)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_share_audit_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.admin_share_section_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.admin_share_accuracy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
            if (shareEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.admin_share_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                shareEvents.forEachIndexed { index, event ->
                    if (index > 0) {
                        HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.5f))
                    }
                    KuralEventRow(
                        event = event,
                        showDisplayNames = showDisplayNames,
                        extraStatusText = initiatedLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun KuralEventRow(
    event: UserActivityEvent,
    showDisplayNames: Boolean,
    extraStatusText: String?
) {
    val userLabel = UserDisplayNameResolver.labelForAdmin(
        displayName = event.displayName,
        pseudonymousId = event.pseudonymousId,
        showDisplayNames = showDisplayNames
    )
    val collectionLabel = if (event.collectionId == KuralCollection.THIRUVALLUVAR.id) {
        stringResource(R.string.admin_collection_thiruvalluvar)
    } else {
        stringResource(R.string.admin_collection_kaadhal)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.admin_kural_number_format, event.kuralNumber),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = collectionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "$userLabel • ${ActivityTimeFormatter.formatDateTime(event.eventAtMs, event.eventDate)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!extraStatusText.isNullOrBlank()) {
            Text(
                text = extraStatusText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun RetentionPolicyCard(
    policy: AnalyticsRetentionPolicy,
    isSaving: Boolean,
    statusMessage: String?,
    onSave: (Int, Boolean) -> Unit
) {
    var selectedDays by remember(policy.retentionDays) { mutableIntStateOf(policy.retentionDays) }
    var showNames by remember(policy.showDisplayNames) { mutableStateOf(policy.showDisplayNames) }
    val options = listOf(30, 90, 180, 365)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_retention_policy_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Policy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.admin_retention_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.admin_retention_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { days ->
                    FilterChipPill(
                        label = stringResource(R.string.admin_retention_days_format, days),
                        selected = selectedDays == days,
                        tag = "admin_retention_days_$days",
                        onClick = { selectedDays = days }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_retention_show_names_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.admin_retention_show_names_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showNames,
                    onCheckedChange = { showNames = it },
                    modifier = Modifier.testTag("admin_retention_show_names_switch")
                )
            }
            Button(
                onClick = { onSave(selectedDays, showNames) },
                enabled = !isSaving,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_retention_save_button")
            ) {
                Text(text = stringResource(R.string.admin_retention_save))
            }
            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun ActivityMiniKpi(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        border = if (selected) null else BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

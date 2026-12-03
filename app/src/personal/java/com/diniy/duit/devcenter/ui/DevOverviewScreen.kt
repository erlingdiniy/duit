package com.diniy.duit.devcenter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.AnalyticsDateRange
import com.diniy.duit.devcenter.AnalyticsSourceState
import com.diniy.duit.devcenter.DevCenterSection
import com.diniy.duit.devcenter.DevCenterUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevOverviewScreen(
    uiState: DevCenterUiState,
    onSelectSection: (DevCenterSection) -> Unit,
    onSelectDateRange: (AnalyticsDateRange) -> Unit,
    onTriggerSync: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val tokens = rememberDevThemeTokens()
    val dash = uiState.dashboard
    val health = dash.health
    val gaReady = (uiState.analyticsState as? AnalyticsSourceState.Ready)?.snapshot
    val isEnrolled = uiState.vault.isBackendEnrolled
    val hasOAuth = isEnrolled ||
        !uiState.vault.encryptedAnalyticsToken.isNullOrBlank() ||
        !uiState.vault.encryptedAnalyticsRefreshToken.isNullOrBlank()

    val services = uiState.infraSnapshot.services
    val healthyCount = services.count { it.state == "healthy" }
    val issueCount = services.count { it.state == "error" || it.state == "warning" }

    val statusTitle = when {
        uiState.isRefreshing -> "Syncing Telemetry"
        health.connected && isEnrolled -> "Mission Control Live"
        health.connected -> "GitHub Connected"
        gaReady?.isCached == true -> "Cached Snapshot"
        isEnrolled -> "Worker Offline"
        else -> "Setup Required"
    }
    val statusDotColor = when {
        uiState.errorBanner != null -> tokens.dangerTint
        uiState.isRefreshing || gaReady?.isCached == true -> tokens.warningTint
        health.connected -> tokens.healthyTint
        else -> tokens.warningTint
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ov_sync_status") {
            SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = SpatialGlassTier.Elevated,
                accentTint = if (health.connected) tokens.healthyTint else tokens.warningTint
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                    }
                    if (isEnrolled) {
                        DevToneBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_hardware_key_039f), tone = "healthy")
                    }
                    if (gaReady?.isCached == true) {
                        DevToneBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_cached_b169), tone = "cached")
                    }
                    if (gaReady?.freshnessStatus == "stale") {
                        DevToneBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_analytics_stale_85eb), tone = "warning")
                    }
                    if (uiState.community.pendingReview > 0) {
                        DevToneBadge(label = "${uiState.community.pendingReview} requests to review", tone = "planned")
                    }
                }
                Spacer(Modifier.height(6.dp))
                DevKeyValueRow(
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_last_sync_2072),
                    value = formatIsoShort(uiState.vault.lastFullSyncIso ?: health.checkedAtIso)
                )
                Spacer(Modifier.height(8.dp))
                DevSegmentedBar(
                    items = AnalyticsDateRange.entries,
                    selected = uiState.analyticsDateRange,
                    labelOf = { it.label },
                    onSelect = onSelectDateRange
                )
                if (!health.connected || !hasOAuth) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrismaticButton(
                            text = "Retry Sync",
                            onClick = onTriggerSync,
                            enabled = !uiState.isRefreshing,
                            variant = PrismaticButtonVariant.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (!hasOAuth) {
                            PrismaticButton(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_settings_c7f7),
                                onClick = { onSelectSection(DevCenterSection.SETTINGS) },
                                variant = PrismaticButtonVariant.Primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item(key = "ov_users_kpis") {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DevMetricTile(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_observed_users_b5a3),
                    value = gaReady?.totalUsers?.toString() ?: "—",
                    sub = gaReady?.takeIf { it.activeCountsAvailable }?.let { "DAU ${it.dau}, WAU ${it.wau}" } ?: "Opted-in telemetry",
                    icon = Icons.Rounded.People,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(tokens.cardCornerDp.dp))
                        .candyPressable(
                            onClick = { onSelectSection(DevCenterSection.ANALYTICS) },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_analytics_1bd3)
                        )
                )
                DevMetricTile(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_new_users_3a6d),
                    value = gaReady?.newUsers?.toString() ?: "—",
                    sub = gaReady?.let { "${it.returningRatePercent}% returning" }
                        ?: if (isEnrolled) "Awaiting cloud sync" else "Enroll owner device",
                    icon = Icons.Rounded.PersonAdd,
                    accentTint = tokens.secondaryAccent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(tokens.cardCornerDp.dp))
                        .candyPressable(
                            onClick = { onSelectSection(DevCenterSection.ANALYTICS) },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_analytics_1bd3)
                        )
                )
            }
        }

        item(key = "ov_quality_kpis") {
            val unread = uiState.unreadFeedbackCount
            val openBugs = uiState.openBugReportCount
            val openFeatures = uiState.openFeatureRequestCount
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DevMetricTile(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_crash_free_4b11),
                    value = gaReady?.crashFreeUsersPercent?.let {
                        String.format(Locale.US, "%.2f%%", it)
                    } ?: "—",
                    sub = gaReady?.let { "${it.crashAffectedUsers} affected" } ?: "Not measured yet",
                    accentTint = tokens.healthyTint,
                    icon = Icons.Rounded.VerifiedUser,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(tokens.cardCornerDp.dp))
                        .candyPressable(
                            onClick = { onSelectSection(DevCenterSection.CRASH_REPORTS) },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_crash_reports_4e89)
                        )
                )
                DevMetricTile(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unread_inbox_0030),
                    value = unread.toString(),
                    sub = "$openBugs bugs, $openFeatures ideas",
                    accentTint = if (unread > 0) tokens.warningTint else null,
                    icon = Icons.Rounded.MarkEmailUnread,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(tokens.cardCornerDp.dp))
                        .candyPressable(
                            onClick = { onSelectSection(DevCenterSection.FEEDBACK) },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_inbox_f95c)
                        )
                )
            }
        }

        item(key = "ov_growth_chart") {
            when (val aState = uiState.analyticsState) {
                AnalyticsSourceState.Loading -> {
                    DevLoadingSkeletonCard(lines = 3)
                }
                is AnalyticsSourceState.Error -> {
                    DevErrorStateCard(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_activity_unavailable_b405),
                        message = aState.message,
                        primaryLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_retry_9f5c),
                        onPrimary = onTriggerSync,
                        secondaryLabel = "Analytics",
                        onSecondary = { onSelectSection(DevCenterSection.ANALYTICS) }
                    )
                }
                is AnalyticsSourceState.Ready if aState.snapshot.growthTrend.isNotEmpty() -> {
                    SpatialGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(tokens.cardCornerDp.dp))
                            .candyPressable(
                                onClick = { onSelectSection(DevCenterSection.ANALYTICS) },
                                onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_analytics_1bd3)
                            ),
                        tier = SpatialGlassTier.Standard
                    ) {
                        DevSectionHeader(
                            title = "User Activity (${aState.snapshot.dateRange.label})",
                            trailingLabel = "Analytics",
                            onTrailingClick = { onSelectSection(DevCenterSection.ANALYTICS) }
                        )
                        Spacer(Modifier.height(8.dp))
                        DevSparklineChart(
                            labels = aState.snapshot.growthTrend.map { it.dateLabel },
                            values = aState.snapshot.growthTrend.map { it.activeUsers.toFloat() },
                            unitSuffix = " users"
                        )
                    }
                }
                else -> {
                    DevEmptyStateCard(
                        icon = Icons.Rounded.QueryStats,
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_no_activity_trend_yet_2f3c),
                        subtitle = if (isEnrolled) {
                            "Awaiting scheduled keyless WIF analytics sync."
                        } else {
                            "Connect Google Analytics in Settings."
                        },
                        actionLabel = if (isEnrolled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_sync_cloud_0980) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_settings_1346),
                        onAction = {
                            if (isEnrolled) onTriggerSync() else onSelectSection(DevCenterSection.SETTINGS)
                        }
                    )
                }
            }
        }

        item(key = "ov_quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DevSectionTitle(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_quick_access_8525),
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DevQuickActionTile(
                        icon = Icons.Rounded.Campaign,
                        label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_broadcast_77ca),
                        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_send_or_schedule_96b4),
                        accentTint = tokens.primaryAccent,
                        onClick = { onSelectSection(DevCenterSection.NOTIFICATIONS) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    DevQuickActionTile(
                        icon = Icons.Rounded.NewReleases,
                        label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_releases_8fa4),
                        subtitle = dash.latestStable?.version?.let { "Stable $it" }
                            ?: dash.latestBeta?.version?.let { "Beta $it" }
                            ?: "Build ledger",
                        accentTint = tokens.secondaryAccent,
                        onClick = { onSelectSection(DevCenterSection.RELEASES) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DevQuickActionTile(
                        icon = Icons.Rounded.MonitorHeart,
                        label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_system_health_bd51),
                        subtitle = if (services.isNotEmpty()) "$healthyCount/${services.size} healthy" else "Run checks",
                        accentTint = if (issueCount == 0) tokens.healthyTint else tokens.warningTint,
                        onClick = { onSelectSection(DevCenterSection.INFRASTRUCTURE) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    DevQuickActionTile(
                        icon = Icons.Rounded.Sync,
                        label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_sync_cloud_0980),
                        subtitle = if (uiState.isRefreshing) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_refreshing_5b7b) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_update_snapshot_7e2a),
                        accentTint = tokens.healthyTint,
                        onClick = onTriggerSync,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        item(key = "ov_releases_summary") {
            SpatialGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.cardCornerDp.dp))
                    .candyPressable(
                        onClick = { onSelectSection(DevCenterSection.RELEASES) },
                        onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_releases_80d7)
                    ),
                tier = SpatialGlassTier.Standard
            ) {
                DevSectionHeader(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_releases_8fa4),
                    trailingLabel = "View All",
                    onTrailingClick = { onSelectSection(DevCenterSection.RELEASES) }
                )
                Spacer(Modifier.height(4.dp))
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_latest_stable_65c1), value = dash.latestStable?.version ?: "—")
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_latest_beta_af26), value = dash.latestBeta?.version ?: "—")
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_private_build_296c), value = dash.latestPrivateDev?.version ?: "—")
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_total_downloads_85b6), value = dash.totalApkDownloads.toString())
                val topVer = gaReady?.appVersions?.firstOrNull()
                if (topVer != null && gaReady.totalUsers > 0L) {
                    val share = ((topVer.users * 100L) / gaReady.totalUsers).coerceIn(0L, 100L)
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_top_version_f977), value = "v${topVer.label} ($share%)")
                }
            }
        }

        item(key = "ov_recent_activity") {
            SpatialGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.cardCornerDp.dp))
                    .candyPressable(
                        onClick = { onSelectSection(DevCenterSection.AUDIT_LOGS) },
                        onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_audit_logs_78c1)
                    ),
                tier = SpatialGlassTier.Standard
            ) {
                DevSectionHeader(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_recent_activity_8aeb),
                    trailingLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_audit_logs_344c),
                    onTrailingClick = { onSelectSection(DevCenterSection.AUDIT_LOGS) }
                )
                Spacer(Modifier.height(6.dp))
                val recents = uiState.combinedAuditLog.take(4)
                if (recents.isEmpty()) {
                    Text(
                        text = "No developer actions recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recents.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = entry.action,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.summary}, ${formatIsoShort(entry.timestampIso)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                DevToneBadge(label = entry.status, tone = entry.status)
                            }
                        }
                    }
                }
            }
        }
    }
}

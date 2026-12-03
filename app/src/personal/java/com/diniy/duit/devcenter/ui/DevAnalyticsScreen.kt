package com.diniy.duit.devcenter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.diniy.duit.BuildConfig
import com.diniy.duit.analytics.UsageAnalytics
import com.diniy.duit.analytics.UsageAnalyticsPolicy
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.AnalyticsDateRange
import com.diniy.duit.devcenter.AnalyticsSourceState
import com.diniy.duit.devcenter.DevCenterUiState

@Composable
fun DevAnalyticsScreen(
    uiState: DevCenterUiState,
    onSelectDateRange: (AnalyticsDateRange) -> Unit,
    onRefresh: () -> Unit,
    onSignInWithGoogle: ((String) -> Unit) -> Unit = {},
    onTriggerSync: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberDevThemeTokens()
    val context = LocalContext.current
    val optInEnabled = UsageAnalytics.isCollectionEnabled()
    val channel = UsageAnalyticsPolicy.resolveReleaseChannel(BuildConfig.VERSION_NAME, BuildConfig.PRIVATE_DEV_EDITION)
    val trafficType = UsageAnalyticsPolicy.resolveTrafficType(BuildConfig.PRIVATE_DEV_EDITION, BuildConfig.ANALYTICS_QA_TEST)
    val projectId = uiState.vault.firebaseProjectId.ifBlank { "duit-beta" }
    val overviewUrl = "https://console.firebase.google.com/project/$projectId/analytics/app/android:com.diniy.duit.beta/overview"
    val debugViewUrl = "https://console.firebase.google.com/project/$projectId/analytics/app/android:com.diniy.duit.beta/debugview"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "an_filters") {
            DevSegmentedBar(
                items = AnalyticsDateRange.entries,
                selected = uiState.analyticsDateRange,
                labelOf = { it.label },
                onSelect = onSelectDateRange
            )
        }

        item(key = "an_scope_card") {
            SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = SpatialGlassTier.Elevated,
                accentTint = if (optInEnabled) tokens.healthyTint else tokens.warningTint
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_usage_analytics_6e0d))
                    DevToneBadge(
                        label = if (optInEnabled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_opted_in_ed77) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_opted_out_87e2),
                        tone = if (optInEnabled) "healthy" else "paused"
                    )
                }
                Spacer(Modifier.height(6.dp))
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_scope_4651), value = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_opted_in_users_only_f978))
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_app_downloads_f1e3), value = uiState.dashboard.totalApkDownloads.toString())
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_channel_879f), value = "$channel, ${trafficType ?: "public"}")
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_ad_tracking_7e27), value = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_disabled_f4f4))
                val checkedIso = when (val s = uiState.analyticsState) {
                    is AnalyticsSourceState.Ready -> s.snapshot.syncedAtIso
                    is AnalyticsSourceState.Empty -> s.syncedAtIso
                    is AnalyticsSourceState.Error -> s.syncedAtIso
                    else -> null
                }
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_updated_f2f8), value = formatIsoShort(checkedIso))
            }
        }

        when (val state = uiState.analyticsState) {
            AnalyticsSourceState.Loading -> {
                item(key = "an_loading") {
                    DevLoadingSkeletonCard(lines = 4)
                }
            }

            is AnalyticsSourceState.Unavailable -> {
                item(key = "an_unavailable") {
                    val enrolled = uiState.vault.isBackendEnrolled
                    DevUnavailableCard(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_analytics_report_3697),
                        summary = state.summary,
                        actionLabel = when {
                            enrolled && onTriggerSync != null -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_run_cloud_sync_ebd9)
                            state.canSignInWithGoogle -> "Sign In"
                            else -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_settings_c7f7)
                        },
                        onAction = {
                            when {
                                enrolled && onTriggerSync != null -> onTriggerSync()
                                state.canSignInWithGoogle -> onSignInWithGoogle { url -> context.openHttpsUrl(url) }
                                else -> onOpenSettings()
                            }
                        }
                    )
                }
            }

            is AnalyticsSourceState.Empty -> {
                item(key = "an_empty") {
                    DevEmptyStateCard(
                        icon = Icons.Rounded.Analytics,
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_no_observed_events_eac6),
                        subtitle = "No analytics activity recorded in the last ${state.dateRange.days} days.",
                        actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_refresh_56e3),
                        onAction = onRefresh
                    )
                }
            }

            is AnalyticsSourceState.Error -> {
                item(key = "an_error") {
                    DevErrorStateCard(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_analytics_error_8061),
                        message = state.message,
                        primaryLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_retry_9f5c),
                        onPrimary = onRefresh,
                        secondaryLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_settings_c7f7),
                        onSecondary = onOpenSettings
                    )
                }
            }

            is AnalyticsSourceState.Ready -> {
                val snap = state.snapshot
                if (snap.realtimeActiveUsers > 0L || snap.realtimeEventCount > 0L || snap.realtimeEvents.isNotEmpty()) {
                    item(key = "an_realtime") {
                        SpatialGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = SpatialGlassTier.Standard,
                            accentTint = tokens.healthyTint
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_live_30_min_a895))
                                DevToneBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_realtime_5973), tone = "healthy")
                            }
                            Spacer(Modifier.height(6.dp))
                            DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_active_users_8f7c), value = snap.realtimeActiveUsers.toString())
                            DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_events_c549), value = snap.realtimeEventCount.toString())
                            snap.realtimeEvents.take(6).forEach { ev ->
                                DevKeyValueRow(label = ev.label, value = "${ev.count} events")
                            }
                        }
                    }
                }

                item(key = "an_kpi_1") {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DevMetricTile(
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_total_observed_68f8),
                            value = snap.totalUsers.toString(),
                            sub = "${snap.sessions} visits",
                            icon = Icons.Rounded.Group,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        DevMetricTile(
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_new_returning_e960),
                            value = "${snap.newUsers} / ${snap.returningUsers}",
                            sub = "${snap.returningRatePercent}% returning",
                            icon = Icons.Rounded.PersonAdd,
                            accentTint = tokens.secondaryAccent,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }

                item(key = "an_kpi_2") {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DevMetricTile(
                            title = "DAU / WAU / MAU",
                            value = if (snap.activeCountsAvailable) "${snap.dau} / ${snap.wau} / ${snap.mau}" else "—",
                            sub = snap.retentionWeek1Percent?.let { "Week-1 retention ${"%.1f".format(it)}%" }
                                ?: if (snap.activeCountsAvailable) "Stickiness ${snap.dauPerMauPercent}%" else "Not reported by GA4",
                            icon = Icons.Rounded.Timeline,
                            accentTint = tokens.healthyTint,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        DevMetricTile(
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_avg_visit_5f53),
                            value = "${snap.avgEngagementSeconds}s",
                            sub = "Updates ${snap.updateAdoptions}",
                            icon = Icons.Rounded.Schedule,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }

                item(key = "an_growth_chart") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_user_growth_351a))
                            if (snap.isCached) DevToneBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_cached_b169), tone = "cached")
                        }
                        Spacer(Modifier.height(8.dp))
                        DevSparklineChart(
                            labels = snap.growthTrend.map { it.dateLabel },
                            values = snap.growthTrend.map { it.activeUsers.toFloat() },
                            unitSuffix = " users"
                        )
                    }
                }

                item(key = "an_features") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle(if (snap.featureAdoption.isNotEmpty()) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_feature_adoption_4420) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_feature_usage_12c3))
                        Spacer(Modifier.height(8.dp))
                        if (snap.featureAdoption.isNotEmpty()) {
                            DevRankedBarList(
                                rows = snap.featureAdoption.map { f ->
                                    Triple(
                                        f.feature.replace('_', ' '),
                                        f.users,
                                        "${f.users} users" + (f.percentOfActive?.let { " (${"%.1f".format(it)}%)" } ?: "")
                                    )
                                },
                                accent = tokens.primaryAccent
                            )
                        } else {
                            DevRankedBarList(
                                rows = snap.popularFeatures.map { Triple(it.label, it.count, "${it.count} uses, ${it.users} users") },
                                accent = tokens.primaryAccent
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Opted-in users only. Owner and QA devices are excluded.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SpatialTheme.colors.secondaryText
                        )
                    }
                }

                item(key = "an_themes_widgets") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_themes_widgets_a8f0))
                        Spacer(Modifier.height(6.dp))
                        DevKeyValueRow(
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_home_widget_opens_e614),
                            value = "${snap.widgetUsageCount} (${snap.widgetUsers} users)"
                        )
                        Spacer(Modifier.height(8.dp))
                        DevRankedBarList(
                            rows = snap.themePopularity.map { Triple(it.label, it.count, "${it.count} picks, ${it.users} users") },
                            accent = tokens.secondaryAccent
                        )
                    }
                }

                item(key = "an_versions_channels") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_app_versions_channels_9245))
                        Spacer(Modifier.height(8.dp))
                        DevRankedBarList(
                            rows = snap.appVersions.map { Triple("v${it.label}", it.users, "${it.users} users") },
                            accent = tokens.primaryAccent
                        )
                        if (snap.releaseChannels.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            DevRankedBarList(
                                rows = snap.releaseChannels.map { Triple("Channel ${it.label}", it.users, "${it.users} users") },
                                accent = tokens.healthyTint
                            )
                        }
                    }
                }

                item(key = "an_geo_device") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_countries_android_devices_0a62))
                        Spacer(Modifier.height(8.dp))
                        DevRankedBarList(
                            rows = snap.countries.map { Triple(it.label, it.users, "${it.users} users") },
                            accent = tokens.secondaryAccent
                        )
                        if (snap.androidVersions.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            DevRankedBarList(
                                rows = snap.androidVersions.map { Triple("Android ${it.label}", it.users, "${it.users} users") },
                                accent = tokens.primaryAccent
                            )
                        }
                        if (snap.deviceModels.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            DevRankedBarList(
                                rows = snap.deviceModels.map { Triple(it.label, it.users, "${it.users} users") },
                                accent = tokens.warningTint
                            )
                        }
                        if (snap.languages.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            DevRankedBarList(
                                rows = snap.languages.map { Triple("Language ${it.label}", it.users, "${it.users} users") },
                                accent = tokens.secondaryAccent
                            )
                        }
                    }
                }

                if (snap.quotaHourlyRemaining != null || snap.quotaDailyRemaining != null) {
                    item(key = "an_quota") {
                        SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                            DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_ga4_limits_8f2f))
                            Spacer(Modifier.height(6.dp))
                            snap.quotaHourlyRemaining?.let { DevKeyValueRow(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_hourly_remaining_5576), it.toString()) }
                            snap.quotaDailyRemaining?.let { DevKeyValueRow(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_daily_remaining_fc11), it.toString()) }
                        }
                    }
                }
            }
        }

        item(key = "an_console_links") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_firebase_console_3dfd))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_analytics_1bd3),
                        onClick = { context.openHttpsUrl(overviewUrl) },
                        variant = PrismaticButtonVariant.Secondary,
                        modifier = Modifier.weight(1f)
                    )
                    PrismaticButton(
                        text = "DebugView",
                        onClick = { context.openHttpsUrl(debugViewUrl) },
                        variant = PrismaticButtonVariant.Ghost,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

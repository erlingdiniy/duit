package com.diniy.duit.devcenter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.AnalyticsDateRange
import com.diniy.duit.devcenter.DevCenterUiState
import com.diniy.duit.devcenter.DevCenterViewModel
import java.util.Locale

/**
 * Performance from supported sources only: consent-gated app start buckets (GA4) and GA4 app_exception stability.
 * Rendering traces, ANRs and Firebase Performance data have no read API, so they open in Firebase Console.
 */
@Composable
fun DevPerformanceScreen(
    uiState: DevCenterUiState,
    viewModel: DevCenterViewModel,
    onSelectDateRange: (AnalyticsDateRange) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val context = LocalContext.current
    val perf = uiState.performance
    LaunchedEffect(uiState.vault.isBackendEnrolled, uiState.analyticsDateRange) {
        if (uiState.vault.isBackendEnrolled) viewModel.loadPerformance()
    }
    val projectId = perf.firebaseProjectId.ifBlank { uiState.vault.firebaseProjectId.ifBlank { "duit-beta" } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pf_period") {
            DevSegmentedBar(
                items = AnalyticsDateRange.entries,
                selected = uiState.analyticsDateRange,
                labelOf = { it.label },
                onSelect = onSelectDateRange
            )
        }
        when {
            !uiState.vault.isBackendEnrolled -> item(key = "pf_unenrolled") {
                DevUnavailableCard(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_performance_63c9),
                    summary = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_connect_mission_control_on_t_6de1),
                    actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_settings_c7f7),
                    onAction = onOpenSettings
                )
            }
            perf.isLoading && !perf.loadedOnce -> item(key = "pf_loading") { DevLoadingSkeletonCard(lines = 4) }
            perf.error != null -> item(key = "pf_error") {
                DevUnavailableCard(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_could_not_load_c735), summary = perf.error, actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_retry_9f5c), onAction = viewModel::loadPerformance)
            }
            else -> {
                item(key = "pf_startup") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_app_start_by_version_610a))
                        Spacer(Modifier.height(6.dp))
                        if (!perf.available) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_no_startup_data_yet_it_comes_1611),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        } else {
                            perf.startup.forEach { row ->
                                DevKeyValueRow(
                                    label = "v${row.appVersion}",
                                    value = "${row.fast} fast, ${row.ok} ok, ${row.slow} slow" +
                                        (row.slowPercent?.let { String.format(Locale.US, " (%.1f%% slow)", it) } ?: "")
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_fast_under_1_s_ok_1_to_2_5_s_9b24),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
                item(key = "pf_stability") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_stability_ga4_exceptions_5a7f))
                        Spacer(Modifier.height(6.dp))
                        DevKeyValueRow(
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_crash_free_users_8713),
                            value = perf.crashFreePercent?.let { String.format(Locale.US, "%.2f%%", it) } ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_not_reported_98e8)
                        )
                        DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_exception_events_5d57), value = perf.exceptionEvents?.toString() ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_not_reported_98e8))
                        if (perf.freshness.isNotBlank() && perf.freshness != "fresh") {
                            Spacer(Modifier.height(4.dp))
                            DevToneBadge(label = "Data ${perf.freshness.replace('_', ' ')}", tone = "warning")
                        }
                    }
                }
                item(key = "pf_console") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_rendering_slow_screens_and_a_0d1e))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            perf.limitation.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_these_have_no_public_read_ap_7677) },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticButton(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_firebase_performance_dcec),
                            onClick = { context.openHttpsUrl("https://console.firebase.google.com/project/$projectId/performance") },
                            variant = PrismaticButtonVariant.Secondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

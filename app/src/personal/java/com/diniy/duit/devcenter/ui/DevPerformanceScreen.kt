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
                    title = "Performance",
                    summary = "Connect Mission Control on this owner device to see startup and stability data.",
                    actionLabel = "Settings",
                    onAction = onOpenSettings
                )
            }
            perf.isLoading && !perf.loadedOnce -> item(key = "pf_loading") { DevLoadingSkeletonCard(lines = 4) }
            perf.error != null -> item(key = "pf_error") {
                DevUnavailableCard(title = "Could not load", summary = perf.error, actionLabel = "Retry", onAction = viewModel::loadPerformance)
            }
            else -> {
                item(key = "pf_startup") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle("App start by version")
                        Spacer(Modifier.height(6.dp))
                        if (!perf.available) {
                            Text(
                                "No startup data yet. It comes only from users who allow usage analytics, from v12 onwards.",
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
                                "Fast: under 1 s. OK: 1 to 2.5 s. Slow: over 2.5 s (first screen drawn).",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
                item(key = "pf_stability") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle("Stability (GA4 exceptions)")
                        Spacer(Modifier.height(6.dp))
                        DevKeyValueRow(
                            label = "Crash-free users",
                            value = perf.crashFreePercent?.let { String.format(Locale.US, "%.2f%%", it) } ?: "Not reported"
                        )
                        DevKeyValueRow(label = "Exception events", value = perf.exceptionEvents?.toString() ?: "Not reported")
                        if (perf.freshness.isNotBlank() && perf.freshness != "fresh") {
                            Spacer(Modifier.height(4.dp))
                            DevToneBadge(label = "Data ${perf.freshness.replace('_', ' ')}", tone = "warning")
                        }
                    }
                }
                item(key = "pf_console") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        DevSectionTitle("Rendering, slow screens and ANRs")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            perf.limitation.ifBlank { "These have no public read API. Open them in Firebase Console." },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticButton(
                            text = "Open Firebase Performance",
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

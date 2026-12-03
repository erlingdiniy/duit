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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.diniy.duit.BuildConfig
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.AnalyticsDateRange
import com.diniy.duit.devcenter.AnalyticsSourceState
import com.diniy.duit.devcenter.DevCenterUiState
import com.diniy.duit.diagnostics.CrashReporting
import java.util.Locale

private enum class CrashBreakdownTab(val label: String) {
    APP_VERSION("Version"),
    ANDROID_VERSION("Android"),
    DEVICE("Device")
}

private enum class CrashConsoleTarget(val label: String, val query: String) {
    ISSUES("Crash Issues", ""),
    NON_FATALS("Non-Fatals", "?types=non-fatal"),
    ANRS("ANRs", "?types=anr")
}

@Composable
fun DevCrashReportsScreen(
    uiState: DevCenterUiState,
    onSelectDateRange: (AnalyticsDateRange) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val context = LocalContext.current
    val tokens = rememberDevThemeTokens()
    var breakdownTab by rememberSaveable { mutableStateOf(CrashBreakdownTab.APP_VERSION) }
    var consoleTarget by rememberSaveable { mutableStateOf(CrashConsoleTarget.ISSUES) }

    val projectId = uiState.vault.firebaseProjectId.ifBlank { "duit-beta" }
    val consoleBaseUrl = "https://console.firebase.google.com/project/$projectId/crashlytics/app/android:com.diniy.duit.beta/issues"
    val readySnap = (uiState.analyticsState as? AnalyticsSourceState.Ready)?.snapshot

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "crash_period") {
            DevSegmentedBar(
                items = AnalyticsDateRange.entries,
                selected = uiState.analyticsDateRange,
                labelOf = { it.label },
                onSelect = onSelectDateRange
            )
        }

        if (uiState.analyticsState is AnalyticsSourceState.Loading) {
            item(key = "crash_loading") {
                DevLoadingSkeletonCard(lines = 3)
            }
        } else if (readySnap == null) {
            item(key = "crash_ga_unavailable") {
                val enrolled = uiState.vault.isBackendEnrolled
                DevUnavailableCard(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_exception_telemetry_4bcb),
                    summary = if (enrolled) {
                        "Awaiting first scheduled keyless WIF analytics sync for crash-free metrics."
                    } else {
                        "Connect Mission Control or Analytics access in Settings for crash-free metrics."
                    },
                    actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_settings_c7f7),
                    onAction = onOpenSettings
                )
            }
        } else {
            item(key = "crash_kpis_1") {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DevMetricTile(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_crash_free_users_3c30),
                        value = readySnap.crashFreeUsersPercent?.let {
                            String.format(Locale.US, "%.2f%%", it)
                        } ?: "—",
                        sub = "${readySnap.activeUsers} observed users",
                        accentTint = tokens.healthyTint,
                        icon = Icons.Rounded.VerifiedUser,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    DevMetricTile(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_crash_free_visits_3f71),
                        value = readySnap.crashFreeSessionsPercent?.let {
                            String.format(Locale.US, "%.2f%%", it)
                        } ?: "—",
                        sub = "${readySnap.sessions} visits",
                        accentTint = tokens.secondaryAccent,
                        icon = Icons.Rounded.CheckCircleOutline,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            item(key = "crash_kpis_2") {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DevMetricTile(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_affected_users_2bca),
                        value = readySnap.crashAffectedUsers.toString(),
                        sub = "Opted-in app_exception",
                        accentTint = if (readySnap.crashAffectedUsers > 0L) tokens.warningTint else tokens.healthyTint,
                        icon = Icons.Rounded.WarningAmber,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    DevMetricTile(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_exception_events_4d2a),
                        value = readySnap.crashEventCount.toString(),
                        sub = if (readySnap.isCached) "Cached snapshot" else "Live signal",
                        icon = Icons.Rounded.BugReport,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            item(key = "crash_breakdowns") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_exception_breakdown_cbaa))
                    Spacer(Modifier.height(8.dp))
                    DevSegmentedBar(
                        items = CrashBreakdownTab.entries,
                        selected = breakdownTab,
                        labelOf = { it.label },
                        onSelect = { breakdownTab = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    val rows = when (breakdownTab) {
                        CrashBreakdownTab.APP_VERSION -> readySnap.crashesByAppVersion
                        CrashBreakdownTab.ANDROID_VERSION -> readySnap.crashesByOsVersion
                        CrashBreakdownTab.DEVICE -> readySnap.crashesByDevice
                    }.map { Triple(it.label, it.count, "${it.count} events, ${it.users} users") }
                    DevRankedBarList(rows = rows, accent = tokens.warningTint)
                }
            }
        }

        item(key = "crashlytics_sdk_local") {
            val optIn = CrashReporting.isCollectionEnabled()
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_crashlytics_local_diagnostic_8e78))
                    DevToneBadge(
                        label = if (optIn) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_opted_in_0789) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_opted_out_594b),
                        tone = if (optIn) "healthy" else "paused"
                    )
                }
                Spacer(Modifier.height(6.dp))
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_channel_879f), value = BuildConfig.RELEASE_CHANNEL)
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_version_2da6), value = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_firebase_project_c01b), value = projectId)
            }
        }

        item(key = "crashlytics_spark_console") {
            SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = SpatialGlassTier.Elevated,
                accentTint = tokens.primaryAccent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_crashlytics_console_8dec))
                    DevToneBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_free_plan_46bb), tone = "neutral")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Stack traces, non-fatals, and ANRs open in Firebase Console on the free plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
                Spacer(Modifier.height(8.dp))
                DevChoiceChipRow(
                    items = CrashConsoleTarget.entries,
                    selected = consoleTarget,
                    labelOf = { it.label },
                    onSelect = { consoleTarget = it }
                )
                Spacer(Modifier.height(8.dp))
                PrismaticButton(
                    text = "Open Console",
                    onClick = { context.openHttpsUrl("$consoleBaseUrl${consoleTarget.query}") },
                    variant = PrismaticButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

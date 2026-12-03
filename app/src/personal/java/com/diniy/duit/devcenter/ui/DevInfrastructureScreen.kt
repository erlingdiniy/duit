package com.diniy.duit.devcenter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.DevCenterUiState
import com.diniy.duit.devcenter.DevCenterViewModel
import com.diniy.duit.devcenter.InfraProbeKind

@Composable
fun DevInfrastructureScreen(
    uiState: DevCenterUiState,
    viewModel: DevCenterViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val tokens = rememberDevThemeTokens()
    val infra = uiState.infraSnapshot
    val services = infra.services
    val healthyCount = services.count { it.state == "healthy" }
    val issueCount = services.count { it.state == "error" || it.state == "warning" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "infra_summary") {
            SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = SpatialGlassTier.Elevated,
                accentTint = if (issueCount == 0 && healthyCount > 0) tokens.healthyTint else tokens.warningTint
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_system_health_bd51), modifier = Modifier.weight(1f).padding(end = 8.dp))
                    PrismaticButton(
                        text = "Run Checks",
                        onClick = viewModel::runConnectionHealthCheck,
                        enabled = !uiState.isRefreshing,
                        isLoading = uiState.isRefreshing,
                        variant = PrismaticButtonVariant.Primary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DevMetricTile(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_healthy_services_cece),
                        value = "$healthyCount / ${services.size}",
                        sub = if (issueCount == 0) "No active alerts" else "$issueCount attention needed",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    DevMetricTile(
                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_last_full_sync_07c1),
                        value = formatIsoCompact(infra.lastSyncIso ?: uiState.vault.lastFullSyncIso),
                        sub = "${services.count { it.probeKind == InfraProbeKind.VERIFIED_REMOTE }} remote verified",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        item(key = "infra_auth_expiry") {
            val v = uiState.vault
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevSectionTitle(if (v.isBackendEnrolled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_hardware_auth_session_93ab) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_sign_in_keys_b4fe))
                    PrismaticButton(
                        text = if (v.isBackendEnrolled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_sync_cloud_0980) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_settings_c7f7),
                        onClick = {
                            if (v.isBackendEnrolled) viewModel.triggerBackendSync() else onOpenSettings()
                        },
                        variant = PrismaticButtonVariant.Ghost
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (v.isBackendEnrolled) {
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_device_label_8bf3), value = v.enrolledDeviceLabel.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_owner_device_4ab9) })
                    DevKeyValueRow(
                        label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_hardware_key_039f),
                        value = if (v.hardwareKeyBacked) "AndroidKeyStore ECDSA P-256 (Hardware)" else "AndroidKeyStore ECDSA P-256"
                    )
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_session_renewal_3218), value = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_auto_jwt_silent_pop_ready_df2d))
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_worker_auth_db5e), value = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_github_wif_server_managed_30f8))
                } else {
                    val now = System.currentTimeMillis()
                    val expiryStatus = when {
                        v.encryptedAnalyticsToken.isNullOrBlank() && v.encryptedAnalyticsRefreshToken.isNullOrBlank() -> "Not signed in"
                        infra.oauthExpiresAtMs <= 0L -> "Manual bearer"
                        infra.oauthExpiresAtMs <= now -> if (infra.oauthAutoRefreshReady) "Expired (auto-refresh ready)" else "Expired"
                        else -> "${((infra.oauthExpiresAtMs - now) / 60_000L).coerceAtLeast(1L)}m left"
                    }
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_github_pat_2964), value = v.githubPatHint)
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_google_oauth_token_48a9), value = expiryStatus)
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_silent_refresh_f7be), value = if (infra.oauthAutoRefreshReady) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_ready_20c7) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unavailable_2c9c))
                }
            }
        }

        if (services.isNotEmpty()) {
            item(key = "infra_services_header") {
                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_live_probe_matrix_8f0d), modifier = Modifier.padding(top = 4.dp))
            }
            items(services, key = { it.id }) { svc ->
                val kindTone = when (svc.probeKind) {
                    InfraProbeKind.VERIFIED_REMOTE -> "verified_remote"
                    InfraProbeKind.LOCAL_SDK -> "neutral"
                    InfraProbeKind.UNCONFIGURED -> "unconfigured"
                }
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = svc.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DevToneBadge(label = svc.probeKind.label, tone = kindTone)
                            DevToneBadge(label = svc.state.replaceFirstChar { it.uppercase() }, tone = svc.state)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(svc.summary, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                    if (svc.detail.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(svc.detail, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                    svc.quotaText?.let { q ->
                        Spacer(Modifier.height(6.dp))
                        DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_quota_c6ec), value = q)
                    }
                }
            }
        }

        item(key = "infra_free_tier_quotas") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_free_tier_limits_fb3f))
                Spacer(Modifier.height(6.dp))
                DevKeyValueRow(
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_github_core_limit_2377),
                    value = infra.githubRateRemaining?.let { "$it / ${infra.githubRateLimit ?: 5000}" } ?: "Unverified"
                )
                infra.githubRateResetIso?.let { DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_github_reset_a9e3), value = formatIsoShort(it)) }
                DevKeyValueRow(
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_analytics_hourly_8607),
                    value = infra.ga4HourlyQuotaRemaining?.toString() ?: "40,000 / hr tier"
                )
                DevKeyValueRow(
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_analytics_daily_10d4),
                    value = infra.ga4DailyQuotaRemaining?.toString() ?: "200,000 / day tier"
                )
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_remote_flags_free_cd0c), value = "100k fetches / day, \$0 billing")
            }
        }
    }
}

package com.diniy.duit.devcenter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.DevCenterUiState

/**
 * Read-only summary of how Developer Center is protected. Every line reflects code that exists:
 * Keystore P-256 enrollment, Worker JWT + device check on every admin route, step-up signatures,
 * Worker rate limits, audit logs and FLAG_SECURE (DeveloperCenterEntryPoint).
 */
@Composable
fun DevSecurityCenterScreen(
    uiState: DevCenterUiState,
    onOpenSettings: () -> Unit,
    onOpenAuditLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val v = uiState.vault
    val active = uiState.enrolledDevices.count { it.revokedAtMs == null }
    val revoked = uiState.enrolledDevices.size - active

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "sec_device") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_this_owner_device_1611))
                    DevToneBadge(
                        label = if (v.isBackendEnrolled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_enrolled_41d2) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_not_enrolled_1268),
                        tone = if (v.isBackendEnrolled) "healthy" else "warning"
                    )
                }
                Spacer(Modifier.height(6.dp))
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_device_a5a7), value = v.enrolledDeviceLabel.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_not_set_9303) })
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_signing_key_6a99), value = if (v.hardwareKeyBacked) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_android_keystore_hardware_ba_8a8c) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_android_keystore_0f91))
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_sessions_e11e), value = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_renew_automatically_with_a_s_a132))
            }
        }
        item(key = "sec_devices") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_enrolled_devices_f6bd))
                Spacer(Modifier.height(6.dp))
                if (uiState.enrolledDevices.isEmpty()) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_open_settings_to_load_the_de_baf8), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                } else {
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_active_a733), value = active.toString())
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_revoked_85f1), value = revoked.toString())
                }
                Spacer(Modifier.height(8.dp))
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_manage_devices_e5c2),
                    onClick = onOpenSettings,
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item(key = "sec_server") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_server_side_protection_a728))
                Spacer(Modifier.height(6.dp))
                listOf(
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_every_admin_request_is_check_ba27),
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_live_broadcasts_scheduled_br_7313),
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_public_endpoints_are_rate_li_686a),
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_the_apk_holds_no_admin_secre_1e99),
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_screens_here_block_screensho_c70f)
                ).forEach { line ->
                    Text("• $line", style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
        item(key = "sec_audit") {
            PrismaticButton(
                text = "Open audit logs (${uiState.combinedAuditLog.size})",
                onClick = onOpenAuditLogs,
                variant = PrismaticButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

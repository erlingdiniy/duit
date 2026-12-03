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
                    DevSectionTitle("This owner device")
                    DevToneBadge(
                        label = if (v.isBackendEnrolled) "Enrolled" else "Not enrolled",
                        tone = if (v.isBackendEnrolled) "healthy" else "warning"
                    )
                }
                Spacer(Modifier.height(6.dp))
                DevKeyValueRow(label = "Device", value = v.enrolledDeviceLabel.ifBlank { "Not set" })
                DevKeyValueRow(label = "Signing key", value = if (v.hardwareKeyBacked) "Android Keystore, hardware-backed" else "Android Keystore")
                DevKeyValueRow(label = "Sessions", value = "Renew automatically with a signed proof; no passwords or tokens to type")
            }
        }
        item(key = "sec_devices") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                DevSectionTitle("Enrolled devices")
                Spacer(Modifier.height(6.dp))
                if (uiState.enrolledDevices.isEmpty()) {
                    Text("Open Settings to load the device list.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                } else {
                    DevKeyValueRow(label = "Active", value = active.toString())
                    DevKeyValueRow(label = "Revoked", value = revoked.toString())
                }
                Spacer(Modifier.height(8.dp))
                PrismaticButton(
                    text = "Manage devices",
                    onClick = onOpenSettings,
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item(key = "sec_server") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                DevSectionTitle("Server-side protection")
                Spacer(Modifier.height(6.dp))
                listOf(
                    "Every admin request is checked by the Worker: short-lived token plus an unrevoked device.",
                    "Live broadcasts, scheduled broadcasts, Remote Config publish and rollback, kill switches and device revoke need a fresh signature from this device.",
                    "Public endpoints are rate limited and keep only hashed identifiers.",
                    "The APK holds no admin secrets. The hidden entry and local unlock never grant server access on their own.",
                    "Screens here block screenshots and Recents previews (FLAG_SECURE)."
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

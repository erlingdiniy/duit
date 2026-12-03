package com.diniy.duit.devcenter.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diniy.duit.BuildConfig
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.candySwitchColors
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.DevAuthUiState
import com.diniy.duit.devcenter.DevAutoLockTimeout
import com.diniy.duit.devcenter.DevCenterAnalyticsOAuth
import com.diniy.duit.devcenter.DevCenterUiState
import com.diniy.duit.devcenter.DevCenterViewModel
import com.diniy.duit.devcenter.EXPERIMENTAL_GA4_API_ENABLED
import com.diniy.duit.devcenter.KillSwitchTarget

@Composable
fun DevSettingsScreen(
    uiState: DevCenterUiState,
    authState: DevAuthUiState,
    viewModel: DevCenterViewModel,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val context = LocalContext.current
    val vault = uiState.vault
    val ks = uiState.dashboard.killSwitches

    // Sensitive fields use remember (never rememberSaveable) so Binder saved state never stores credentials.
    var patInput by remember { mutableStateOf("") }
    var sourceRepoInput by remember(vault.sourceRepo) { mutableStateOf(vault.sourceRepo) }
    var distRepoInput by remember(vault.distributionRepo) { mutableStateOf(vault.distributionRepo) }
    var consoleRepoInput by remember(vault.consoleRepo) { mutableStateOf(vault.consoleRepo) }
    var privateUpdateRepoInput by remember(vault.privateUpdateRepo) { mutableStateOf(vault.privateUpdateRepo) }
    var firebaseProjectInput by remember(vault.firebaseProjectId) { mutableStateOf(vault.firebaseProjectId) }
    var sheetIdInput by remember(vault.feedbackSheetId) { mutableStateOf(vault.feedbackSheetId) }
    var sheetRangeInput by remember(vault.feedbackSheetRange) { mutableStateOf(vault.feedbackSheetRange) }
    var sheetsTokenInput by remember { mutableStateOf("") }
    var ga4PropertyInput by remember(vault.ga4PropertyId) { mutableStateOf(vault.ga4PropertyId) }
    val effectiveOAuthClientId = vault.ga4OAuthClientId.ifBlank { BuildConfig.DEV_ANALYTICS_OAUTH_CLIENT_ID }
    var ga4OAuthClientIdInput by remember(effectiveOAuthClientId) { mutableStateOf(effectiveOAuthClientId) }
    var analyticsTokenInput by remember { mutableStateOf("") }

    val selectedScopes = remember(vault.googleGrantedScopes) {
        mutableStateListOf<String>().apply {
            val base = if (vault.googleGrantedScopes.isNotEmpty()) {
                vault.googleGrantedScopes
            } else {
                DevCenterAnalyticsOAuth.DEFAULT_MISSION_CONTROL_SCOPES.toSet()
            }
            addAll(base)
        }
    }

    var githubExpanded by remember { mutableStateOf(false) }
    var googleExpanded by remember { mutableStateOf(false) }
    var showManualAnalyticsToken by remember { mutableStateOf(false) }
    var feedbackExpanded by remember { mutableStateOf(false) }
    var showAdvancedTroubleshooting by remember { mutableStateOf(false) }
    var showEmergencySwitches by remember { mutableStateOf(false) }
    var showUnenrollDialog by remember { mutableStateOf(false) }
    var revokeTargetId by remember { mutableStateOf<String?>(null) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showWipeCredsDialog by remember { mutableStateOf(false) }

    if (showChangePinDialog) {
        ChangeDeveloperPinDialog(
            onDismiss = { showChangePinDialog = false },
            onConfirm = { curPin, newPin, confirmPin, onErr ->
                viewModel.authManager.changePin(curPin, newPin, confirmPin) { result ->
                    result.onSuccess { showChangePinDialog = false }
                    result.onFailure { onErr(it.message ?: "Failed to update PIN.") }
                }
            }
        )
    }

    if (showWipeCredsDialog) {
        AlertDialog(
            onDismissRequest = { showWipeCredsDialog = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_clear_credentials_56f0)) },
            text = {
                Text(
                    "Removes saved Mission Control session tokens and optional troubleshooting overrides from Developer Center storage. Financial records stay untouched.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeCredsDialog = false
                        viewModel.clearAllCredentials()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_clear_keys_0afd), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWipeCredsDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_cancel_77df))
                }
            }
        )
    }

    if (showUnenrollDialog) {
        AlertDialog(
            onDismissRequest = { showUnenrollDialog = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_disconnect_owner_device_51eb)) },
            text = {
                Text(
                    "Revokes this phone on Cloudflare Worker and deletes local hardware session keys. Settings will hide Developer Center until re-enrolled. Financial data stays untouched.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnenrollDialog = false
                        viewModel.unenrollThisDevice()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_disconnect_ed28), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnenrollDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_cancel_77df))
                }
            }
        )
    }

    revokeTargetId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { revokeTargetId = null },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_revoke_device_access_297d)) },
            text = {
                Text(
                    "Immediately invalidates all active and refresh sessions for device $targetId using a fresh hardware key signature.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        revokeTargetId = null
                        viewModel.revokeEnrolledDevice(targetId)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_revoke_0be7), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { revokeTargetId = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_cancel_77df))
                }
            }
        )
    }

    val hasPat = !vault.encryptedGithubPat.isNullOrBlank()
    val effectiveBackend = vault.backendUrlOverride.ifBlank { BuildConfig.DEV_BACKEND_URL }.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_not_set_9303) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "zero_config_mission_control") {
            SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = SpatialGlassTier.Elevated,
                accentTint = if (vault.isBackendEnrolled) colors.success else colors.warning
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_automatic_connection_cf56), modifier = Modifier.weight(1f).padding(end = 8.dp))
                    DevToneBadge(
                        label = if (vault.isBackendEnrolled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_enrolled_41d2) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_manual_4e83),
                        tone = if (vault.isBackendEnrolled) "healthy" else "warning"
                    )
                }
                Spacer(Modifier.height(6.dp))
                DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_device_a5a7), value = vault.enrolledDeviceLabel.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unenrolled_91d7) })
                DevKeyValueRow(
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_key_protection_0786),
                    value = if (vault.hardwareKeyBacked) "Hardware Keystore (Backed)" else "Hardware Keystore"
                )
                DevKeyValueRow(
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_worker_endpoint_4f94),
                    value = effectiveBackend,
                    monospaced = true,
                    stacked = true
                )
                if (vault.isBackendEnrolled) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrismaticButton(
                            text = "Refresh Now",
                            onClick = viewModel::triggerBackendSync,
                            variant = PrismaticButtonVariant.Primary,
                            modifier = Modifier.weight(1f)
                        )
                        PrismaticButton(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_disconnect_ed28),
                            onClick = { showUnenrollDialog = true },
                            variant = PrismaticButtonVariant.Ghost,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (vault.isBackendEnrolled) {
            item(key = "enrolled_devices") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DevSectionTitle("Enrolled Owner Devices (${uiState.enrolledDevices.size})")
                        PrismaticButton(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_refresh_56e3),
                            onClick = viewModel::refreshEnrolledDevices,
                            enabled = !uiState.isLoadingDevices,
                            variant = PrismaticButtonVariant.Ghost
                        )
                    }
                    if (uiState.enrolledDevices.isEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_no_device_list_loaded_yet_d4f4), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.enrolledDevices.forEach { dev ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = if (dev.isCurrentDevice) "${dev.label} (This phone)" else dev.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = "${dev.keyAlgorithm}, ${if (dev.revokedAtMs != null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_revoked_85f1) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_active_a733)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (dev.revokedAtMs != null) colors.error else colors.secondaryText
                                        )
                                    }
                                    if (dev.revokedAtMs == null) {
                                        PrismaticButton(
                                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_revoke_0be7),
                                            onClick = { revokeTargetId = dev.deviceId },
                                            variant = PrismaticButtonVariant.Secondary
                                        )
                                    } else {
                                        DevToneBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_revoked_85f1), tone = "error")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "advanced_troubleshooting_toggle") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .candyPressable(
                            onClick = { showAdvancedTroubleshooting = !showAdvancedTroubleshooting },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_toggle_advanced_manual_troub_8c10)
                        )
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_advanced_troubleshooting_8127))
                        Text(
                            text = if (vault.isBackendEnrolled) {
                                "Optional manual overrides (not needed for daily Zero-Config use)"
                            } else {
                                "Optional fallback overrides (not needed after Owner enrollment)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Icon(
                        imageVector = if (showAdvancedTroubleshooting) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.secondaryText
                    )
                }
            }
        }

        if (showAdvancedTroubleshooting) {
        item(key = "google_mission_oauth") {
            val hasGoogleAuth = !vault.encryptedAnalyticsToken.isNullOrBlank() ||
                !vault.encryptedAnalyticsRefreshToken.isNullOrBlank()
            val autoRefreshReady = vault.analyticsAuthMode == "oauth" &&
                !vault.encryptedAnalyticsRefreshToken.isNullOrBlank()

            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .candyPressable(
                            onClick = { googleExpanded = !googleExpanded },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_toggle_google_oauth_settings_1345)
                        )
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_google_oauth_ga4_b986))
                        Text(
                            text = when {
                                autoRefreshReady -> "Property ${vault.ga4PropertyId.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unset_1431) }}, Auto-refresh active"
                                hasGoogleAuth -> "Property ${vault.ga4PropertyId.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unset_1431) }}, ${vault.analyticsTokenHint}"
                                else -> "GA4, Sheets & Remote Config OAuth"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DevToneBadge(
                            label = if (hasGoogleAuth) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_connected_c2f9) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unset_1431),
                            tone = if (hasGoogleAuth) "ok" else "warning"
                        )
                        Icon(
                            imageVector = if (googleExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colors.secondaryText
                        )
                    }
                }

                AnimatedVisibility(visible = googleExpanded) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = ga4PropertyInput,
                            onValueChange = { if (it.length <= 15 && it.all(Char::isDigit)) ga4PropertyInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_ga4_property_id_ef62),
                            placeholder = "565972794"
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = firebaseProjectInput,
                            onValueChange = { firebaseProjectInput = it.trim().take(64) },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_firebase_project_id_2aaa),
                            placeholder = "duit-beta"
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = ga4OAuthClientIdInput,
                            onValueChange = { ga4OAuthClientIdInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_android_oauth_client_id_a27d),
                            placeholder = "digits-id.apps.googleusercontent.com"
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_requested_oauth_scopes_e148), style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                        val scopeOptions = listOf(
                            DevCenterAnalyticsOAuth.ANALYTICS_READONLY_SCOPE to "GA4 Analytics (Read-Only)",
                            DevCenterAnalyticsOAuth.SHEETS_READONLY_SCOPE to "Google Sheets Feedback (Read-Only)",
                            DevCenterAnalyticsOAuth.REMOTE_CONFIG_SCOPE to "Firebase Remote Config",
                            DevCenterAnalyticsOAuth.SHEETS_READWRITE_SCOPE to "Google Sheets Triage Sync (Read/Write)"
                        )
                        scopeOptions.forEach { (scopeUri, label) ->
                            val checked = scopeUri in selectedScopes
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { on ->
                                            if (on && scopeUri !in selectedScopes) selectedScopes.add(scopeUri)
                                            else if (!on) selectedScopes.remove(scopeUri)
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(label, style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrismaticButton(
                                text = "Google Sign-In",
                                onClick = {
                                    viewModel.startAnalyticsGoogleSignIn(
                                        propertyId = ga4PropertyInput,
                                        oauthClientId = ga4OAuthClientIdInput,
                                        scopes = selectedScopes.toList()
                                    ) { url -> context.openHttpsUrl(url) }
                                },
                                enabled = EXPERIMENTAL_GA4_API_ENABLED && selectedScopes.isNotEmpty(),
                                variant = PrismaticButtonVariant.Primary,
                                modifier = Modifier.weight(1f)
                            )
                            PrismaticButton(
                                text = "Sign Out",
                                onClick = viewModel::clearAnalyticsSource,
                                variant = PrismaticButtonVariant.Ghost,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { showManualAnalyticsToken = !showManualAnalyticsToken },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (showManualAnalyticsToken) "Hide Manual Key" else "Manual Key Fallback",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        AnimatedVisibility(visible = showManualAnalyticsToken) {
                            Column {
                                SecretInputField(
                                    value = analyticsTokenInput,
                                    onValueChange = { analyticsTokenInput = it },
                                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_read_only_access_key_4e22),
                                    placeholder = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_optional_google_oauth_token_fa09)
                                )
                                Spacer(Modifier.height(8.dp))
                                PrismaticButton(
                                    text = "Save Key",
                                    onClick = {
                                        viewModel.saveAnalyticsConfig(
                                            propertyId = ga4PropertyInput,
                                            rawAnalyticsToken = analyticsTokenInput,
                                            oauthClientId = ga4OAuthClientIdInput
                                        )
                                        analyticsTokenInput = ""
                                    },
                                    variant = PrismaticButtonVariant.Secondary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "github_connection") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .candyPressable(
                            onClick = { githubExpanded = !githubExpanded },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_toggle_github_settings_0cc1)
                        )
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_github_multi_repo_pat_c2f3))
                        Text(vault.githubPatHint, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DevToneBadge(label = if (hasPat) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_saved_c0ae) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unset_1431), tone = if (hasPat) "ok" else "warning")
                        Icon(
                            imageVector = if (githubExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colors.secondaryText
                        )
                    }
                }

                AnimatedVisibility(visible = githubExpanded) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Least-privilege fine-grained PAT: Contents (Read), Actions (Read/Write), Variables (Read/Write), Issues (Read/Write). Zero admin/delete access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                        Spacer(Modifier.height(8.dp))
                        SecretInputField(
                            value = patInput,
                            onValueChange = { patInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_github_pat_2964),
                            placeholder = if (hasPat) "Configured (${vault.githubPatHint})" else "github_pat_..."
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = sourceRepoInput,
                            onValueChange = { sourceRepoInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_source_repo_5b21),
                            placeholder = "erlingdiniy/duit"
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = distRepoInput,
                            onValueChange = { distRepoInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_distribution_repo_7b37),
                            placeholder = "erlingdiniy/duit-beta"
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = consoleRepoInput,
                            onValueChange = { consoleRepoInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_console_relay_repo_b502),
                            placeholder = "erlingdiniy/duit-developer-console"
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = privateUpdateRepoInput,
                            onValueChange = { privateUpdateRepoInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_private_updates_repo_fd4e),
                            placeholder = "erlingdiniy/duit-developer-console"
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrismaticButton(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_save_efc0),
                                onClick = {
                                    viewModel.saveGithubCredentials(
                                        rawPat = patInput,
                                        distributionRepo = distRepoInput,
                                        consoleRepo = consoleRepoInput,
                                        privateUpdateRepo = privateUpdateRepoInput,
                                        sourceRepo = sourceRepoInput,
                                        firebaseProjectId = firebaseProjectInput
                                    )
                                    patInput = ""
                                },
                                variant = PrismaticButtonVariant.Primary,
                                modifier = Modifier.weight(1f)
                            )
                            PrismaticButton(
                                text = "Test",
                                onClick = viewModel::runConnectionHealthCheck,
                                enabled = hasPat && !uiState.isRefreshing,
                                variant = PrismaticButtonVariant.Secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (hasPat) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrismaticButton(
                                    text = "Remove PAT",
                                    onClick = viewModel::removeGithubPat,
                                    variant = PrismaticButtonVariant.Ghost,
                                    modifier = Modifier.weight(1f)
                                )
                                PrismaticButton(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_clear_keys_0afd),
                                    onClick = { showWipeCredsDialog = true },
                                    variant = PrismaticButtonVariant.Ghost,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "feedback_source") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .candyPressable(
                            onClick = { feedbackExpanded = !feedbackExpanded },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_toggle_feedback_source_setti_db54)
                        )
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_legacy_feedback_override_a713))
                        Text(
                            text = if (vault.feedbackSheetId.isBlank()) "Optional CSV or legacy Sheet override (not needed with Mission Control)" else vault.sheetsTokenHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Icon(
                        imageVector = if (feedbackExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.secondaryText
                    )
                }

                AnimatedVisibility(visible = feedbackExpanded) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = sheetIdInput,
                            onValueChange = { sheetIdInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_google_sheet_id_fc39),
                            placeholder = "1AbC..."
                        )
                        Spacer(Modifier.height(8.dp))
                        PrismaticTextField(
                            value = sheetRangeInput,
                            onValueChange = { sheetRangeInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_sheet_range_617a),
                            placeholder = "Feedback!A1:F200"
                        )
                        Spacer(Modifier.height(8.dp))
                        SecretInputField(
                            value = sheetsTokenInput,
                            onValueChange = { sheetsTokenInput = it },
                            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_optional_sheets_token_overri_36ba),
                            placeholder = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_uses_google_oauth_when_blank_33da)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = vault.feedbackAlertsEnabled,
                                    role = Role.Switch,
                                    onValueChange = viewModel::setFeedbackAlertsEnabled
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_new_feedback_alerts_6h_6dff), style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                            Switch(checked = vault.feedbackAlertsEnabled, onCheckedChange = null)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrismaticButton(
                                text = "Save Source",
                                onClick = {
                                    viewModel.saveFeedbackSheetConfig(sheetIdInput, sheetRangeInput, sheetsTokenInput)
                                    sheetsTokenInput = ""
                                },
                                variant = PrismaticButtonVariant.Secondary,
                                modifier = Modifier.weight(1f)
                            )
                            PrismaticButton(
                                text = "Clear Source",
                                onClick = viewModel::clearFeedbackSource,
                                variant = PrismaticButtonVariant.Ghost,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
        }

        item(key = "kill_switches") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .candyPressable(
                            onClick = { showEmergencySwitches = !showEmergencySwitches },
                            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_toggle_emergency_switches_6193)
                        )
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_emergency_switches_98df), modifier = Modifier.weight(1f).padding(end = 8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DevToneBadge(
                            label = if (ks.customBroadcastEnabled == true && ks.releaseAutomationEnabled == true) "Armed" else "Check",
                            tone = if (ks.customBroadcastEnabled == true && ks.releaseAutomationEnabled == true) "enabled" else "warning"
                        )
                        Icon(
                            imageVector = if (showEmergencySwitches) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colors.secondaryText
                        )
                    }
                }
                AnimatedVisibility(visible = showEmergencySwitches) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        KillSwitchRow(
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_custom_broadcasts_993f),
                            variableName = KillSwitchTarget.CUSTOM_BROADCAST.variableName,
                            enabled = ks.customBroadcastEnabled,
                            canMutate = (vault.isBackendEnrolled || hasPat) && !uiState.isUpdatingKillSwitch,
                            onToggleRequest = { next ->
                                viewModel.requestKillSwitchToggle(KillSwitchTarget.CUSTOM_BROADCAST, next)
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        KillSwitchRow(
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_release_automation_6637),
                            variableName = KillSwitchTarget.RELEASE_AUTOMATION.variableName,
                            enabled = ks.releaseAutomationEnabled,
                            canMutate = (vault.isBackendEnrolled || hasPat) && !uiState.isUpdatingKillSwitch,
                            onToggleRequest = { next ->
                                viewModel.requestKillSwitchToggle(KillSwitchTarget.RELEASE_AUTOMATION, next)
                            }
                        )
                    }
                }
            }
        }

        item(key = "dev_auth_settings") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_developer_security_ad2d))
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(
                            value = authState.isBiometricEnabled,
                            role = Role.Switch,
                            onValueChange = viewModel.authManager::setBiometricEnabled
                        )
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_biometric_unlock_d916), style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_quick_fingerprint_unlock_45bb), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                    Switch(
                        checked = authState.isBiometricEnabled,
                        onCheckedChange = null,
                        colors = candySwitchColors(
                            personal = SwitchDefaults.colors(
                                checkedTrackColor = colors.coral,
                                checkedThumbColor = Color.White,
                                checkedBorderColor = colors.sticker,
                                uncheckedTrackColor = colors.baseSurface,
                                uncheckedThumbColor = colors.secondaryText,
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_inactivity_auto_lock_3355), style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                Spacer(Modifier.height(4.dp))
                DevChoiceChipRow(
                    items = DevAutoLockTimeout.entries,
                    selected = authState.autoLockTimeout,
                    labelOf = { it.label },
                    onSelect = viewModel.authManager::setAutoLockTimeout
                )

                Spacer(Modifier.height(10.dp))
                PrismaticButton(
                    text = "Change PIN",
                    onClick = { showChangePinDialog = true },
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showAdvancedTroubleshooting) {
            item(key = "wipe_local_keys_card") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_reset_local_credentials_3821))
                    Spacer(Modifier.height(6.dp))
                    PrismaticButton(
                        text = "Wipe Keys",
                        onClick = { showWipeCredsDialog = true },
                        variant = PrismaticButtonVariant.Ghost,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (BuildConfig.PUBLIC_EDITION || BuildConfig.PRIVATE_DEV_EDITION) {
            item(key = "dev_private_updates_shortcut") {
                com.diniy.duit.update.EditionUpdateSettingsCard()
            }
        }
    }
}

@Composable
private fun KillSwitchRow(
    title: String,
    variableName: String,
    enabled: Boolean?,
    canMutate: Boolean,
    onToggleRequest: (Boolean) -> Unit
) {
    val colors = SpatialTheme.colors
    val label = when (enabled) {
        true -> "Enabled"
        false -> "Paused"
        null -> "Unknown"
    }
    val tone = when (enabled) {
        true -> "enabled"
        false -> "paused"
        null -> "warning"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                DevToneBadge(label = label, tone = tone)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = variableName,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PrismaticButton(
            text = if (enabled == true) "Pause" else "Enable",
            onClick = { onToggleRequest(enabled != true) },
            enabled = canMutate && enabled != null,
            variant = PrismaticButtonVariant.Secondary
        )
    }
}

@Composable
private fun SecretInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            autoCorrectEnabled = false
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    )
}

@Composable
private fun ChangeDeveloperPinDialog(
    onDismiss: () -> Unit,
    onConfirm: (currentPin: String, newPin: String, confirmPin: String, onError: (String) -> Unit) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_change_developer_pin_403f)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) currentPin = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_current_6_digit_pin_ec39)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_new_6_digit_pin_8f8c)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_confirm_new_pin_8560)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = currentPin.length == 6 && newPin.length == 6 && confirmPin.length == 6,
                onClick = { onConfirm(currentPin, newPin, confirmPin) { errorMsg = it } },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_update_fb91))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_cancel_77df))
            }
        }
    )
}

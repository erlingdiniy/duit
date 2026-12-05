package com.diniy.duit.feature.settings

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.components.rememberSpatialScreenPadding
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.feature.notifications.ObservePermissionRefreshOnResume
import com.diniy.duit.feature.notifications.openAppNotificationSettings
import com.diniy.duit.feature.notifications.rememberNotificationPermissionRequester
import com.diniy.duit.security.BiometricAvailability
import com.diniy.duit.security.BiometricAuthGateway

/**
 * App Permissions destination in Settings.
 * Displays real OS permission states for Notifications, Biometrics, and Storage Access Framework.
 */
@Composable
fun AppPermissionsScreen(
    hasOsNotificationPermission: Boolean,
    biometricAvailability: BiometricAvailability,
    isBiometricAuthEnabled: Boolean,
    onPermissionUpdated: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val haptic = rememberDuitHaptic()
    val screenPadding = rememberSpatialScreenPadding(hasFloatingBottomBar = false)

    var resumeRefreshTick by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val permissionRequester = rememberNotificationPermissionRequester(
        hasOsPermission = hasOsNotificationPermission,
        onPermissionUpdated = {
            resumeRefreshTick++
            onPermissionUpdated()
        }
    )
    ObservePermissionRefreshOnResume(onResumeAfterPause = {
        resumeRefreshTick++
        onPermissionUpdated()
    })

    BackHandler(onBack = onBack)

    PrismaticBackground(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = screenPadding,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_back),
                            tint = colors.primaryText
                        )
                    }
                    Column {
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_app_permissions),
                            style = typography.screenHeading,
                            color = colors.primaryText,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_review_device_access_and_privacy_con),
                            style = typography.caption,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            // Introduction Card
            item(key = "intro_card") {
                CandyBubbleCard(
                    tone = CandyTone.Neutral,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CandyIconBlob(
                            icon = Icons.Rounded.Shield,
                            tone = CandyTone.Mint,
                            size = 44.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_zero_invasive_permissions),
                                style = typography.cardTitle.copy(fontSize = 15.sp),
                                color = colors.primaryText
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_duit_never_asks_for_camera_microphon),
                                style = typography.supportingInfo.copy(fontSize = 13.sp),
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }

            // 1. Notifications Permission
            item(key = "permission_notifications") {
                val notifStatus = androidx.compose.ui.res.stringResource(
                    if (hasOsNotificationPermission) com.diniy.duit.R.string.pr_perm_allowed else com.diniy.duit.R.string.pr_perm_not_allowed
                )
                val notifTone = if (hasOsNotificationPermission) CandyTone.Mint else CandyTone.Coral

                PermissionItemCard(
                    icon = Icons.Rounded.Notifications,
                    tone = notifTone,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_notifications_reminders),
                    badgeText = notifStatus,
                    badgeTone = notifTone,
                    description = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_used_to_alert_you_before_bill_due_da),
                    actionLabel = if (hasOsNotificationPermission) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_android_notification_settings_a1f5) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_grant_notification_access_6e4d),
                    actionIcon = if (hasOsNotificationPermission) Icons.Rounded.Settings else Icons.Rounded.CheckCircle,
                    onAction = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        if (hasOsNotificationPermission || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            openAppNotificationSettings(context)
                        } else {
                            permissionRequester.requestOrOpenSettings()
                        }
                    }
                )
            }

            // 2. Biometrics Capability
            item(key = "permission_biometrics") {
                val (bioStatus, bioTone, bioDescription, bioActionLabel) = when (biometricAvailability) {
                    BiometricAvailability.AVAILABLE -> {
                        if (isBiometricAuthEnabled) {
                            Quadruple(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_available),
                                CandyTone.Mint,
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_bio_active),
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_action_manage_sec)
                            )
                        } else {
                            Quadruple(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_available),
                                CandyTone.Mint,
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_bio_ready),
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_action_cfg_bio)
                            )
                        }
                    }
                    BiometricAvailability.NONE_ENROLLED -> {
                        Quadruple(
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_not_set_up),
                            CandyTone.Sunny,
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_bio_none),
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_action_add_fp)
                        )
                    }
                    BiometricAvailability.UNAVAILABLE -> {
                        Quadruple(
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_unavailable),
                            CandyTone.Neutral,
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_bio_unavail),
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_action_manage_pin)
                        )
                    }
                    BiometricAvailability.CHANGED_OR_INVALIDATED -> {
                        Quadruple(
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_needs_update),
                            CandyTone.Coral,
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_bio_invalid),
                            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_action_manage_sec)
                        )
                    }
                }

                PermissionItemCard(
                    icon = Icons.Rounded.Fingerprint,
                    tone = bioTone,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_biometrics_app_lock),
                    badgeText = bioStatus,
                    badgeTone = bioTone,
                    description = bioDescription,
                    actionLabel = bioActionLabel,
                    actionIcon = Icons.Rounded.Lock,
                    onAction = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                            // Fingerprints are enrolled in Android itself, not inside duit.
                            val enroll = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                android.content.Intent(android.provider.Settings.ACTION_BIOMETRIC_ENROLL)
                            } else {
                                android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
                            }
                            runCatching { context.startActivity(enroll) }.onFailure { onOpenSecuritySettings() }
                        } else {
                            onOpenSecuritySettings()
                        }
                    }
                )
            }

            // 3. Storage & Documents (SAF)
            item(key = "permission_storage") {
                PermissionItemCard(
                    icon = Icons.Rounded.FolderShared,
                    tone = CandyTone.Mint,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_storage_document_picker),
                    badgeText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_not_needed),
                    badgeTone = CandyTone.Mint,
                    description = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_uses_android_s_official_storage_acce),
                    actionLabel = null,
                    actionIcon = null,
                    onAction = null
                )
            }

            // 4. Background Scheduling (WorkManager)
            item(key = "permission_background") {
                PermissionItemCard(
                    icon = Icons.Rounded.Schedule,
                    tone = CandyTone.Sky,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_background_reminders),
                    badgeText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_not_needed),
                    badgeTone = CandyTone.Sky,
                    description = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reminders_use_android_s_workmanager_),
                    actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_perm_battery_btn),
                    actionIcon = Icons.Rounded.Settings,
                    onAction = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        val batteryIntent = android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        val appDetails = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = android.net.Uri.fromParts("package", context.packageName, null)
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(batteryIntent) }.onFailure { runCatching { context.startActivity(appDetails) } }
                    }
                )
            }

            // 5. Camera (System Picker On Tap)
            item(key = "permission_camera") {
                PermissionItemCard(
                    icon = Icons.Rounded.CameraAlt,
                    tone = CandyTone.Sky,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_perm_camera_title),
                    badgeText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_perm_camera_badge),
                    badgeTone = CandyTone.Sky,
                    description = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_perm_camera_desc),
                    actionLabel = null,
                    actionIcon = null,
                    onAction = null
                )
            }

            // 6. Smart Automation (Optional Notification Listener)
            item(key = "permission_automation") {
                val flat = androidx.compose.runtime.remember(resumeRefreshTick) {
                    android.provider.Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
                }
                val me = android.content.ComponentName(context, com.diniy.duit.notifications.DuitNotificationListener::class.java)
                val listenerEnabled = flat.split(":").any { android.content.ComponentName.unflattenFromString(it) == me }
                PermissionItemCard(
                    icon = Icons.Rounded.AutoMode,
                    tone = if (listenerEnabled) CandyTone.Mint else CandyTone.Neutral,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_auto_title),
                    badgeText = androidx.compose.ui.res.stringResource(if (listenerEnabled) com.diniy.duit.R.string.pr_perm_allowed else com.diniy.duit.R.string.pr_perm_auto_off),
                    badgeTone = if (listenerEnabled) CandyTone.Mint else CandyTone.Neutral,
                    description = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_perm_auto_desc),
                    actionLabel = androidx.compose.ui.res.stringResource(if (listenerEnabled) com.diniy.duit.R.string.pr_perm_auto_btn_manage else com.diniy.duit.R.string.pr_perm_auto_btn_grant),
                    actionIcon = Icons.Rounded.Settings,
                    onAction = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    tone: CandyTone,
    title: String,
    badgeText: String,
    badgeTone: CandyTone,
    description: String,
    actionLabel: String?,
    actionIcon: ImageVector?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography

    CandyBubbleCard(
        tone = tone,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CandyIconBlob(
                    icon = icon,
                    tone = tone,
                    size = 42.dp,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = typography.cardTitle.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.primaryText
                    )
                    Spacer(Modifier.height(2.dp))
                    val isLiquidGlass = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLiquidGlass) colors.baseSurface else colors.floatingNavSurface)
                            .border(
                                BorderStroke(if (isLiquidGlass) 0.75.dp else 1.dp, if (isLiquidGlass) colors.divider else colors.sticker),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = typography.caption.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isLiquidGlass) colors.secondaryText else colors.primaryText
                        )
                    }
                }
            }

            Text(
                text = description,
                style = typography.supportingInfo.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = colors.secondaryText
            )

            if (actionLabel != null && onAction != null) {
                val isLiquidBtn = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isLiquidBtn) colors.elevatedSurface else colors.floatingNavSurface)
                        .border(
                            BorderStroke(if (isLiquidBtn) 0.75.dp else 1.5.dp, if (isLiquidBtn) colors.divider else colors.sticker),
                            RoundedCornerShape(14.dp)
                        )
                        .candyPressable(onClick = onAction, onClickLabel = actionLabel),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (actionIcon != null) {
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = null,
                                tint = if (isLiquidBtn) colors.primaryAction else colors.primaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = actionLabel,
                            style = typography.buttonLabel.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isLiquidBtn) colors.primaryAction else colors.primaryText
                        )
                    }
                }
            }
        }
    }
}

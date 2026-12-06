package com.diniy.duit.feature.onboarding

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.BuildConfig
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyStatusBadge
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.theme.LocalVisualTheme
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.model.OnboardingGoal
import com.diniy.duit.feature.notifications.ObservePermissionRefreshOnResume
import com.diniy.duit.feature.notifications.openAppNotificationSettings
import com.diniy.duit.feature.notifications.rememberNotificationPermissionRequester
import com.diniy.duit.notifications.DuitNotificationListener

private fun isNotificationAccessEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
    val me = ComponentName(context, DuitNotificationListener::class.java)
    return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
}

private fun openBatteryTroubleshooting(context: Context) {
    val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = android.net.Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(batteryIntent) }.onFailure { runCatching { context.startActivity(appDetails) } }
}

/**
 * Guided Permissions & Privacy onboarding step.
 * Explains every permission plainly before launching any Android dialog or settings page,
 * never stacks multiple prompts simultaneously, refreshes live on resume, and keeps every
 * optional permission skippable.
 */
@Composable
fun OnboardingPermissionsPage(
    selectedGoals: Set<OnboardingGoal>,
    hasOsNotificationPermission: Boolean,
    isAppLockEnabled: Boolean,
    crashReportingEnabled: Boolean,
    usageAnalyticsEnabled: Boolean,
    onCrashReportingChange: (Boolean) -> Unit,
    onUsageAnalyticsChange: (Boolean) -> Unit,
    onPermissionUpdated: () -> Unit,
    onOpenPinSetup: (() -> Unit)?,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onClosePreview: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val isClean = LocalVisualTheme.current.isClean
    val ink = if (isClean) Color.Transparent else colors.sticker
    val haptic = rememberDuitHaptic()

    var hasNotifAccess by remember { mutableStateOf(isNotificationAccessEnabled(context)) }
    val notifRequester = rememberNotificationPermissionRequester(
        hasOsPermission = hasOsNotificationPermission,
        onPermissionUpdated = {
            hasNotifAccess = isNotificationAccessEnabled(context)
            onPermissionUpdated()
        }
    )
    ObservePermissionRefreshOnResume(
        onResumeAfterPause = {
            hasNotifAccess = isNotificationAccessEnabled(context)
            onPermissionUpdated()
        }
    )

    BackHandler(onBack = onBack)

    PrismaticBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.floatingNavSurface)
                        .then(if (isClean) Modifier else Modifier.border(BorderStroke(1.5.dp, ink), RoundedCornerShape(14.dp)))
                        .candyPressable(onClick = onBack, onClickLabel = stringResource(R.string.t_back)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.t_back), tint = colors.primaryText, modifier = Modifier.size(20.dp))
                }
                if (onClosePreview != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.floatingNavSurface)
                            .candyPressable(onClick = onClosePreview, onClickLabel = stringResource(R.string.common_close)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_close), tint = colors.primaryText, modifier = Modifier.size(20.dp))
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.onboard_perm_title),
                    style = typography.screenHeading,
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.onboard_perm_subtitle),
                    style = typography.supportingInfo,
                    color = colors.secondaryText
                )

                // 1. Standard App Notifications
                PermissionStepCard(
                    icon = Icons.Rounded.Notifications,
                    tone = if (hasOsNotificationPermission) CandyTone.Mint else CandyTone.Coral,
                    title = stringResource(R.string.onboard_perm_notif_title),
                    badge = stringResource(if (hasOsNotificationPermission) R.string.pr_perm_allowed else R.string.pr_perm_not_allowed),
                    description = stringResource(R.string.onboard_perm_notif_desc),
                    extraHint = if (!hasOsNotificationPermission && notifRequester.isPromptBlockedBySystem) {
                        stringResource(R.string.onboard_perm_notif_denied)
                    } else null,
                    actionLabel = stringResource(
                        when {
                            hasOsNotificationPermission || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notifRequester.isPromptBlockedBySystem ->
                                R.string.onboard_perm_notif_settings_btn
                            else -> R.string.onboard_perm_notif_btn
                        }
                    ),
                    onAction = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        if (hasOsNotificationPermission) openAppNotificationSettings(context)
                        else notifRequester.requestOrOpenSettings()
                    }
                )

                // 2. Notification Access (separate Android settings authorization for Auto Tracking)
                val autoRecommended = OnboardingGoal.AUTO_TRACK in selectedGoals
                PermissionStepCard(
                    icon = Icons.Rounded.AutoMode,
                    tone = if (hasNotifAccess) CandyTone.Mint else if (autoRecommended) CandyTone.Sunny else CandyTone.Neutral,
                    title = stringResource(R.string.onboard_perm_auto_title),
                    badge = stringResource(if (hasNotifAccess) R.string.pr_perm_allowed else R.string.pr_perm_auto_off),
                    recommendedTag = if (autoRecommended && !hasNotifAccess) stringResource(R.string.onboard_perm_recommended) else null,
                    description = stringResource(R.string.onboard_perm_auto_desc),
                    actionLabel = stringResource(R.string.onboard_perm_auto_btn),
                    onAction = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )

                // 3. Camera (System camera/photo picker on demand — zero persistent permission requested)
                PermissionStepCard(
                    icon = Icons.Rounded.CameraAlt,
                    tone = CandyTone.Sky,
                    title = stringResource(R.string.onboard_perm_camera_title),
                    badge = stringResource(R.string.onboard_perm_camera_badge),
                    description = stringResource(R.string.onboard_perm_camera_desc),
                    actionLabel = null,
                    onAction = null
                )

                // 4. Backup Storage (SAF) & WorkManager / Battery recovery link
                PermissionStepCard(
                    icon = Icons.Rounded.FolderShared,
                    tone = CandyTone.Neutral,
                    title = stringResource(R.string.onboard_perm_backup_bg_title),
                    badge = stringResource(R.string.pr_perm_not_needed),
                    description = stringResource(R.string.onboard_perm_backup_bg_desc),
                    extraHint = stringResource(R.string.onboard_perm_battery_hint),
                    actionLabel = if (hasNotifAccess || hasOsNotificationPermission) stringResource(R.string.onboard_perm_battery_btn) else null,
                    onAction = if (hasNotifAccess || hasOsNotificationPermission) {
                        { openBatteryTroubleshooting(context) }
                    } else null
                )

                // 5. Security: PIN & Biometrics (official biometric/PIN lock, never disguised as a permission)
                if (onOpenPinSetup != null) {
                    PermissionStepCard(
                        icon = Icons.Rounded.Lock,
                        tone = if (isAppLockEnabled) CandyTone.Mint else CandyTone.Neutral,
                        title = stringResource(R.string.onboard_perm_lock_title),
                        badge = stringResource(if (isAppLockEnabled) R.string.onboard_perm_lock_ready else R.string.pr_perm_not_set_up),
                        description = stringResource(R.string.onboard_perm_lock_desc),
                        actionLabel = if (!isAppLockEnabled) stringResource(R.string.onboard_perm_lock_btn) else null,
                        onAction = if (!isAppLockEnabled) {
                            {
                                haptic(HapticFeedbackType.TextHandleMove)
                                onOpenPinSetup()
                            }
                        } else null
                    )
                }

                // 6. Separate optional Analytics & Crash Reporting (Public edition only, default OFF)
                if (BuildConfig.PUBLIC_EDITION) {
                    CandyBubbleCard(tone = CandyTone.Neutral, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.aqua, modifier = Modifier.size(20.dp))
                                Text(
                                    text = stringResource(R.string.setup_privacy_consent_title),
                                    style = typography.cardTitle.copy(fontSize = 15.sp),
                                    color = colors.primaryText
                                )
                            }
                            Text(
                                text = stringResource(R.string.setup_privacy_consent_body),
                                style = typography.caption,
                                color = colors.secondaryText
                            )
                            PermissionConsentRow(
                                title = stringResource(R.string.pr_crash_toggle_title),
                                body = stringResource(R.string.pr_crash_toggle_desc),
                                checked = crashReportingEnabled,
                                onCheckedChange = onCrashReportingChange
                            )
                            PermissionConsentRow(
                                title = stringResource(R.string.pr_analytics_toggle_title),
                                body = stringResource(R.string.pr_analytics_toggle_desc),
                                checked = usageAnalyticsEnabled,
                                onCheckedChange = onUsageAnalyticsChange
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
            Spacer(Modifier.height(10.dp))

            OnboardingPrimaryCta(
                label = stringResource(R.string.t_onboard_continue),
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    haptic(HapticFeedbackType.TextHandleMove)
                    onContinue()
                }
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.onboard_perm_skip), style = typography.caption, color = colors.secondaryText)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionStepCard(
    icon: ImageVector,
    tone: CandyTone,
    title: String,
    badge: String,
    description: String,
    recommendedTag: String? = null,
    extraHint: String? = null,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    CandyBubbleCard(tone = tone, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryAction.copy(alpha = if (colors.isDark) 0.2f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = colors.primaryAction, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = typography.cardTitle.copy(fontSize = 15.sp), color = colors.primaryText)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CandyStatusBadge(text = badge, tone = tone)
                        if (recommendedTag != null) {
                            CandyStatusBadge(text = recommendedTag, tone = CandyTone.Sunny)
                        }
                    }
                }
            }
            Text(
                text = description,
                style = typography.supportingInfo.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = colors.secondaryText
            )
            if (extraHint != null) {
                Text(
                    text = extraHint,
                    style = typography.caption,
                    color = colors.primaryAction
                )
            }
            if (actionLabel != null && onAction != null) {
                PrismaticButton(
                    text = actionLabel,
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
private fun PermissionConsentRow(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = typography.cardTitle.copy(fontSize = 14.sp), color = colors.primaryText)
            Text(text = body, style = typography.caption, color = colors.secondaryText)
        }
        Switch(checked = checked, onCheckedChange = null, colors = com.diniy.duit.core.ui.components.candySwitchColors())
    }
}

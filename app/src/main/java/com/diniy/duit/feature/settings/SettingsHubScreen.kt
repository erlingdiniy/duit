package com.diniy.duit.feature.settings

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.width
import com.diniy.duit.core.ui.components.candyPressable
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.shape.CircleShape
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.GlassCardTier
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.PrismaticBadge
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticErrorBanner
import com.diniy.duit.core.ui.components.PrismaticGlassCard
import com.diniy.duit.core.ui.theme.LocalPrismaticGlass
import com.diniy.duit.domain.model.AnimationIntensity
import com.diniy.duit.domain.model.BudgetPeriodType
import com.diniy.duit.domain.model.DashboardSectionKey
import com.diniy.duit.domain.model.GlassIntensity
import com.diniy.duit.domain.model.ThemeMode

/**
 * Widget Studio is built (route WIDGETS, WidgetStudioScreen) but its Settings entry is hidden until a
 * later update. Launcher widgets and their saved settings keep working. Flip to true to show it again.
 */
internal const val WIDGET_STUDIO_ENTRY_ENABLED = true

enum class SettingsHubRoute {
    HUB,
    APPEARANCE,
    MOTION_HAPTICS,
    DASHBOARD,
    FINANCIAL,
    BACKUP_RESTORE,
    DATA_MANAGEMENT,
    ABOUT,
    FEATURE_GUIDE,
    APP_PERMISSIONS,
    PRIVACY_DATA,
    HELP_CENTRE,
    WIDGETS,
    FINANCIAL_HUB,
    SPACES,
    AUTOMATION,
    INTELLIGENCE,
    CARDS,
    AUTO_BACKUP,
    DEVICE_SYNC,
    COMMUNITY
}

@Composable
fun SettingsHubContainerScreen(
    uiState: SettingsHubUiState,
    route: SettingsHubRoute,
    onNavigateRoute: (SettingsHubRoute) -> Unit,
    onBackToApp: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenSalaryCycles: () -> Unit,
    onOpenNotificationCentre: () -> Unit = {},
    onOpenCategories: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    viewModel: SettingsViewModel,
    onReplayTour: () -> Unit = {},
    onPreviewFullOnboarding: (() -> Unit)? = null,
    hasOsNotificationPermission: Boolean = false,
    onPermissionUpdated: () -> Unit = {},
    onOpenDeveloperCenter: () -> Unit = {}
) {
    var financialOpenedFromHub by rememberSaveable { mutableStateOf(false) }
    var dashboardFromAppearance by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(route) {
        if (route == SettingsHubRoute.BACKUP_RESTORE) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.BACKUP_AND_RESTORE)
        }
        if (route == SettingsHubRoute.WIDGETS) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.WIDGET_STUDIO)
        }
    }

    when (route) {
        SettingsHubRoute.HUB -> SettingsHubOverviewScreen(
            uiState = uiState,
            onBack = onBackToApp,
            onSelectRoute = { next ->
                if (next == SettingsHubRoute.FINANCIAL) financialOpenedFromHub = true
                onNavigateRoute(next)
            },
            onOpenNotifications = onOpenNotifications,
            onOpenNotificationCentre = onOpenNotificationCentre,
            onOpenSecurity = onOpenSecurity,
            onSelectTheme = viewModel::setThemeMode,
            onSelectGlassIntensity = viewModel::setGlassIntensity,
            onSetHaptics = viewModel::setHapticFeedbackEnabled,
            onSetCommissionFeature = viewModel::setCommissionFeatureEnabled,
            onSetUsageAnalytics = viewModel::setUsageAnalyticsEnabled,
            onOpenDeveloperCenter = onOpenDeveloperCenter
        )
        SettingsHubRoute.APPEARANCE -> AppearanceSettingsScreen(
            uiState = uiState,
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onSelectVisualTheme = viewModel::setVisualTheme,
            onSelectTheme = viewModel::setThemeMode,
            onSelectGlassIntensity = viewModel::setGlassIntensity,
            onSelectAnimationIntensity = viewModel::setAnimationIntensity,
            onSetReduceMotion = viewModel::setReduceMotion,
            onOpenHomeLayout = {
                dashboardFromAppearance = true
                onNavigateRoute(SettingsHubRoute.DASHBOARD)
            }
        )
        // Phase 11J: Motion & Haptics screen removed; the legacy route opens Appearance.
        SettingsHubRoute.MOTION_HAPTICS -> AppearanceSettingsScreen(
            uiState = uiState,
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onSelectVisualTheme = viewModel::setVisualTheme,
            onSelectTheme = viewModel::setThemeMode,
            onSelectGlassIntensity = viewModel::setGlassIntensity,
            onSelectAnimationIntensity = viewModel::setAnimationIntensity,
            onSetReduceMotion = viewModel::setReduceMotion,
            onOpenHomeLayout = {
                dashboardFromAppearance = true
                onNavigateRoute(SettingsHubRoute.DASHBOARD)
            }
        )
        SettingsHubRoute.WIDGETS -> WidgetStudioScreen(
            uiState = uiState,
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onOpenAppearance = { onNavigateRoute(SettingsHubRoute.APPEARANCE) },
            onSetAlwaysMask = viewModel::setAlwaysMaskWidgetAmounts,
            onSetWidgetStyle = viewModel::setWidgetStyle,
            onSetWidgetAppearance = viewModel::setWidgetAppearance,
            onSetWidgetGoal = viewModel::setWidgetGoalId
        )
        SettingsHubRoute.DASHBOARD -> DashboardCustomizationScreen(
            uiState = uiState,
            onBack = {
                if (dashboardFromAppearance) {
                    dashboardFromAppearance = false
                    onNavigateRoute(SettingsHubRoute.APPEARANCE)
                } else {
                    onNavigateRoute(SettingsHubRoute.HUB)
                }
            },
            onSetVisible = viewModel::setDashboardSectionVisible,
            onMove = viewModel::moveDashboardSection,
            onRestoreDefault = viewModel::restoreDefaultDashboardLayout,
            onClearFeedback = viewModel::clearFeedback
        )
        // Money preferences can be opened from Settings Hub or directly from Planning.
        SettingsHubRoute.FINANCIAL -> FinancialPreferencesScreen(
            uiState = uiState,
            onBack = {
                if (financialOpenedFromHub) {
                    financialOpenedFromHub = false
                    onNavigateRoute(SettingsHubRoute.HUB)
                } else {
                    onBackToApp()
                }
            },
            onSetDefaultWallet = viewModel::setDefaultWalletId,
            onSetBudgetPeriod = viewModel::setDefaultBudgetPeriodType,
            onSetAutoAdvanceRecurring = viewModel::setAutoAdvanceRecurringCommitments,
            onSetCommissionTracking = viewModel::setCommissionTrackingEnabled,
            onResetCommissionFormula = viewModel::resetCommissionFormulaConfig,
            onOpenSalaryCycles = onOpenSalaryCycles,
            onOpenCategories = onOpenCategories
        )
        SettingsHubRoute.BACKUP_RESTORE -> BackupAndRestoreScreen(
            uiState = uiState,
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onVerifyPin = onVerifyPin,
            viewModel = viewModel
        )
        SettingsHubRoute.DATA_MANAGEMENT -> DataManagementScreen(
            uiState = uiState,
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onVerifyPin = onVerifyPin,
            viewModel = viewModel
        )
        SettingsHubRoute.ABOUT -> AboutDuitScreen(
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onOpenOwnerMode = onOpenDeveloperCenter
        )
        SettingsHubRoute.COMMUNITY -> com.diniy.duit.feature.community.PublicCommunityScreen(
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) }
        )
        SettingsHubRoute.HELP_CENTRE -> HelpCentreScreen(
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onOpenRoute = onNavigateRoute
        )
        SettingsHubRoute.PRIVACY_DATA -> PrivacyDataScreen(
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onOpenRoute = onNavigateRoute,
            crashReportingEnabled = uiState.appSettings.crashReportingEnabled,
            onSetCrashReporting = viewModel::setCrashReportingEnabled,
            usageAnalyticsEnabled = uiState.appSettings.usageAnalyticsEnabled,
            onSetUsageAnalytics = viewModel::setUsageAnalyticsEnabled
        )
        SettingsHubRoute.FEATURE_GUIDE -> FeatureGuideScreen(
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) },
            onReplayTour = onReplayTour,
            onPreviewFullOnboarding = onPreviewFullOnboarding
        )
        SettingsHubRoute.FINANCIAL_HUB -> com.diniy.duit.feature.hub.FinancialHubScreen(
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) }
        )
        SettingsHubRoute.SPACES -> com.diniy.duit.feature.hub.FinancialHubScreen(onBack = { onNavigateRoute(SettingsHubRoute.HUB) }, initialTool = com.diniy.duit.feature.hub.HubTool.BUSINESS)
        SettingsHubRoute.AUTOMATION -> com.diniy.duit.feature.hub.FinancialHubScreen(onBack = { onNavigateRoute(SettingsHubRoute.HUB) }, initialTool = com.diniy.duit.feature.hub.HubTool.AUTOMATION)
        SettingsHubRoute.INTELLIGENCE -> com.diniy.duit.feature.hub.FinancialHubScreen(onBack = { onNavigateRoute(SettingsHubRoute.HUB) }, initialTool = com.diniy.duit.feature.hub.HubTool.HEALTH)
        SettingsHubRoute.CARDS -> com.diniy.duit.feature.hub.FinancialHubScreen(onBack = { onNavigateRoute(SettingsHubRoute.HUB) }, initialTool = com.diniy.duit.feature.hub.HubTool.CARDS)
        SettingsHubRoute.AUTO_BACKUP -> com.diniy.duit.feature.hub.FinancialHubScreen(onBack = { onNavigateRoute(SettingsHubRoute.HUB) }, initialTool = com.diniy.duit.feature.hub.HubTool.AUTO_BACKUP)
        SettingsHubRoute.DEVICE_SYNC -> com.diniy.duit.feature.hub.FinancialHubScreen(onBack = { onNavigateRoute(SettingsHubRoute.HUB) }, initialTool = com.diniy.duit.feature.hub.HubTool.DEVICE_SYNC)
        SettingsHubRoute.APP_PERMISSIONS -> AppPermissionsScreen(
            hasOsNotificationPermission = hasOsNotificationPermission,
            biometricAvailability = uiState.securityState.biometricAvailability,
            isBiometricAuthEnabled = uiState.securityState.isBiometricEnabled,
            onPermissionUpdated = onPermissionUpdated,
            onOpenSecuritySettings = onOpenSecurity,
            onBack = { onNavigateRoute(SettingsHubRoute.HUB) }
        )
    }
}

@Composable
private fun SettingsHubOverviewScreen(
    uiState: SettingsHubUiState,
    onBack: () -> Unit,
    onSelectRoute: (SettingsHubRoute) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenNotificationCentre: () -> Unit,
    onOpenSecurity: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectGlassIntensity: (GlassIntensity) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetCommissionFeature: (Boolean) -> Unit = {},
    onSetUsageAnalytics: (Boolean) -> Unit = {},
    onOpenDeveloperCenter: () -> Unit = {}
) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    val app = uiState.appSettings
    // Public edition only (the personal build has no feedback URL and no network access).
    var showFeedback by rememberSaveable { mutableStateOf(false) }
    if (showFeedback) com.diniy.duit.feedback.HelpFeedbackScreen(onClose = { showFeedback = false })
    // Public edition with a real QR configured only; never shown as a popup elsewhere.
    val hostContext = androidx.compose.ui.platform.LocalContext.current
    val supportAvailable = remember { com.diniy.duit.support.isSupportPageAvailable(hostContext) }
    var showSupport by rememberSaveable { mutableStateOf(false) }
    if (showSupport) com.diniy.duit.support.SupportDuitScreen(onClose = { showSupport = false })
    val defaultWalletName = uiState.wallets.firstOrNull { it.id == app.defaultWalletId }?.name ?: "First liquid wallet"
    val visibleCount = DashboardSectionKey.entries.size - app.hiddenDashboardSections.size
    val showOwnerSection = com.diniy.duit.devcenter.DeveloperCenterEntryPoint.isAvailable &&
        com.diniy.duit.devcenter.DeveloperCenterEntryPoint.rememberIsOwnerVisible()

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_settings),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_preferences_privacy_encrypted_backup_dat),
        onBack = onBack,
        statusMessage = uiState.statusMessage,
        errorMessage = uiState.errorMessage,
        onClearFeedback = {}
    ) {
        if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
            // v12 Experience Overhaul: 9 canonical Settings groups; Explore tools live in the Explore tab.
            item(key = "group_appearance") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_appearance)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Palette,
                            accent = colors.coral,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_appearance),
                            subtitle = "${com.diniy.duit.core.locale.tr(app.visualTheme.label)} · ${com.diniy.duit.core.locale.tr(app.themeMode.label)}",
                            onClick = { onSelectRoute(SettingsHubRoute.APPEARANCE) }
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.DashboardCustomize,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_dashboard_studio),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_x_sections_shown_da21, visibleCount, DashboardSectionKey.entries.size),
                            onClick = { onSelectRoute(SettingsHubRoute.DASHBOARD) }
                        )
                        if (WIDGET_STUDIO_ENTRY_ENABLED) {
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.Widgets,
                                accent = colors.aqua,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_widgets),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_home_screen_widgets_previews_privacy),
                                onClick = { onSelectRoute(SettingsHubRoute.WIDGETS) }
                            )
                        }
                    }
                }
            }
            item(key = "group_preferences") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.setup_preferences)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        val budgetPeriodLabel = if (app.defaultBudgetPeriodType == BudgetPeriodType.MONTHLY) "Monthly" else "Salary cycle"
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accent = colors.sunny,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_money_preferences),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_x_budgets_3db0, defaultWalletName, budgetPeriodLabel),
                            onClick = { onSelectRoute(SettingsHubRoute.FINANCIAL) }
                        )
                        SettingsGroupedSwitchItem(
                            icon = Icons.Rounded.Vibration,
                            accent = colors.peach,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_haptic_feedback_98d6),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_gentle_vibration_on_taps),
                            checked = app.hapticFeedbackEnabled,
                            onCheckedChange = onSetHaptics
                        )
                        if (com.diniy.duit.BuildConfig.OPTIONAL_COMMISSION) {
                            SettingsGroupedSwitchItem(
                                icon = Icons.Rounded.Calculate,
                                accent = colors.lavender,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_commission_tracking),
                                subtitle = if (app.commissionFeatureEnabled) {
                                    "Sales, commission and payouts in Planning, Quick Add and Insights"
                                } else {
                                    "Off. Turn on to track sales and commission. Saved records are kept"
                                },
                                checked = app.commissionFeatureEnabled,
                                onCheckedChange = onSetCommissionFeature
                            )
                        }
                    }
                }
            }
            item(key = "group_auto_tracking") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_auto_tracking_group)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.AutoMode,
                            accent = colors.coral,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_smart_automation),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_payment_detection_automation_inbox_rules),
                            onClick = { onSelectRoute(SettingsHubRoute.AUTOMATION) }
                        )
                    }
                }
            }
            item(key = "group_notifications") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_notifications)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Notifications,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_notifications),
                            subtitle = if (uiState.notificationSettings.masterEnabled) {
                                countLabel(uiState.notificationSettings.enabledCategories.size, "category", "categories") +
                                    " · ${uiState.notificationSettings.formattedReminderTime}"
                            } else {
                                "Smart reminders paused"
                            },
                            onClick = onOpenNotifications
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Inbox,
                            accent = colors.skyBlue,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_notification_centre),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_recent_reminders_and_alerts),
                            onClick = onOpenNotificationCentre
                        )
                    }
                }
            }
            item(key = "group_security_privacy") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_security_privacy)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Shield,
                            accent = colors.sunny,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_security),
                            subtitle = buildString {
                                append(if (uiState.securityState.isAppLockEnabled) "PIN lock on" else "PIN lock off")
                                append(" · ")
                                append(if (uiState.securityState.privacySettings.isAnyMaskActive) "Amounts hidden" else "Amounts visible")
                            },
                            onClick = onOpenSecurity
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Shield,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_privacy_your_data),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_what_s_stored_what_s_sent_and_how_to_del),
                            onClick = { onSelectRoute(SettingsHubRoute.PRIVACY_DATA) }
                        )
                        if (com.diniy.duit.BuildConfig.ANALYTICS_ENABLED) {
                            SettingsGroupedSwitchItem(
                                icon = Icons.Rounded.Info,
                                accent = colors.skyBlue,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_usage_analytics),
                                subtitle = if (app.usageAnalyticsEnabled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_on_anonymous_feature_counts_d5e4) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_off_anonymous_feature_counts_c1a6),
                                checked = app.usageAnalyticsEnabled,
                                onCheckedChange = onSetUsageAnalytics
                            )
                        }
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.VerifiedUser,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_app_permissions),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_notifications_biometrics_and_storage),
                            onClick = { onSelectRoute(SettingsHubRoute.APP_PERMISSIONS) }
                        )
                    }
                }
            }
            item(key = "group_data") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_backup_data)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Backup,
                            accent = colors.skyBlue,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_backup_restore),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_encrypted_local_backup_and_safe_restore),
                            onClick = { onSelectRoute(SettingsHubRoute.BACKUP_RESTORE) }
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.CloudUpload,
                            accent = colors.skyBlue,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_auto_backup),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_auto_backup_body),
                            onClick = { onSelectRoute(SettingsHubRoute.AUTO_BACKUP) }
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Storage,
                            accent = colors.peach,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_data_management),
                            subtitle = recordCountLabel(uiState.storageSummary.totalFinancialRecords) + " on this device · Export and tools",
                            onClick = { onSelectRoute(SettingsHubRoute.DATA_MANAGEMENT) }
                        )
                    }
                }
            }
            item(key = "group_connected") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_connected_devices)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Sync,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_device_sync),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_device_sync_body),
                            onClick = { onSelectRoute(SettingsHubRoute.DEVICE_SYNC) }
                        )
                    }
                }
            }
            item(key = "group_help") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_help_support)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.AutoStories,
                            accent = colors.peach,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_help_centre),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_quick_guides_for_every_part_of_duit),
                            onClick = { onSelectRoute(SettingsHubRoute.HELP_CENTRE) }
                        )
                        if (com.diniy.duit.feature.community.publicCommunityAvailable(androidx.compose.ui.platform.LocalContext.current)) {
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.Lightbulb,
                                accent = colors.sunny,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.cm_settings_row),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.cm_settings_row_sub),
                                onClick = { onSelectRoute(SettingsHubRoute.COMMUNITY) }
                            )
                        }
                        if (com.diniy.duit.BuildConfig.FEEDBACK_URL.isNotEmpty()) {
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.Forum,
                                accent = colors.coral,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_help_feedback),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_report_a_bug_suggest_a_feature_or_say_hi),
                                onClick = { showFeedback = true }
                            )
                        }
                        if (supportAvailable) {
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.LocalCafe,
                                accent = colors.sunny,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_support_duit),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_donations_temporarily_unavailable_100_op),
                                onClick = { showSupport = true }
                            )
                        }
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.AutoStories,
                            accent = colors.sunny,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_getting_started_feature_guide),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_learn_how_to_use_duit_replay_tour),
                            onClick = { onSelectRoute(SettingsHubRoute.FEATURE_GUIDE) }
                        )
                    }
                }
            }
            item(key = "group_about") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_about_duit)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Info,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_about_duit),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_version_and_app_information),
                            onClick = { onSelectRoute(SettingsHubRoute.ABOUT) }
                        )
                    }
                }
            }
        } else {
            // Personal edition: unchanged layout.
            // Public edition only. Turning it off hides commission tools; no record is ever deleted.
            if (com.diniy.duit.BuildConfig.OPTIONAL_COMMISSION) {
                item(key = "group_optional_features") {
                    com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_optional_features)) {
                        SettingsSwitchRow(
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_commission_tracking),
                            subtitle = if (app.commissionFeatureEnabled) {
                                "Sales, commission and payouts in Planning, Quick Add and Insights."
                            } else {
                                "Off. Turn on to track sales and commission. Any saved records are kept."
                            },
                            checked = app.commissionFeatureEnabled,
                            onCheckedChange = onSetCommissionFeature
                        )
                    }
                }
            }

            item(key = "group_data") {
                com.diniy.duit.core.ui.components.SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_your_data)) {
                    com.diniy.duit.core.ui.components.SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = com.diniy.duit.core.ui.components.SpatialGlassTier.Standard,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Backup,
                            accent = colors.skyBlue,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_backup_restore),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_encrypted_local_backup_and_safe_restore),
                            onClick = { onSelectRoute(SettingsHubRoute.BACKUP_RESTORE) }
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Storage,
                            accent = colors.peach,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_data_management),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_records_on_this_device_export_an_dcd3, uiState.storageSummary.totalFinancialRecords),
                            onClick = { onSelectRoute(SettingsHubRoute.DATA_MANAGEMENT) }
                        )
                        if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.AutoStories,
                                accent = colors.peach,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_help_centre),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_quick_guides_for_every_part_of_duit),
                                onClick = { onSelectRoute(SettingsHubRoute.HELP_CENTRE) }
                            )
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.Shield,
                                accent = colors.aqua,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_privacy_your_data),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_what_s_stored_what_s_sent_and_how_to_del),
                                onClick = { onSelectRoute(SettingsHubRoute.PRIVACY_DATA) }
                            )
                        }
                        if (com.diniy.duit.BuildConfig.FEEDBACK_URL.isNotEmpty()) {
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.Forum,
                                accent = colors.coral,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_help_feedback),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_report_a_bug_suggest_a_feature_or_say_hi),
                                onClick = { showFeedback = true }
                            )
                        }
                        if (supportAvailable) {
                            SettingsGroupedRowItem(
                                icon = Icons.Rounded.LocalCafe,
                                accent = colors.sunny,
                                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_support_duit),
                                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_donations_temporarily_unavailable_100_op),
                                onClick = { showSupport = true }
                            )
                        }
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.AutoStories,
                            accent = colors.sunny,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_getting_started_feature_guide),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_learn_how_to_use_duit_replay_tour),
                            onClick = { onSelectRoute(SettingsHubRoute.FEATURE_GUIDE) }
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.VerifiedUser,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_app_permissions),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_notifications_biometrics_and_storage),
                            onClick = { onSelectRoute(SettingsHubRoute.APP_PERMISSIONS) }
                        )
                        SettingsGroupedRowItem(
                            icon = Icons.Rounded.Info,
                            accent = colors.aqua,
                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_about_duit),
                            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_version_and_app_information),
                            onClick = { onSelectRoute(SettingsHubRoute.ABOUT) }
                        )
                    }
                }
            }
        }
        if (showOwnerSection) {
            item(key = "group_developer") {
                com.diniy.duit.devcenter.DeveloperCenterEntryPoint.SettingsDeveloperSection(
                    onOpenDeveloperCenter = onOpenDeveloperCenter
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsScreen(
    uiState: SettingsHubUiState,
    onBack: () -> Unit,
    onSelectVisualTheme: (com.diniy.duit.domain.model.VisualTheme) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectGlassIntensity: (GlassIntensity) -> Unit,
    onSelectAnimationIntensity: (AnimationIntensity) -> Unit = {},
    onSetReduceMotion: (Boolean) -> Unit = {},
    onOpenHomeLayout: () -> Unit = {}
) {
    val settings = uiState.appSettings
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    val visibleCount = DashboardSectionKey.entries.size - settings.hiddenDashboardSections.size

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_appearance),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_design_theme_color_mode_home_layout),
        onBack = onBack
    ) {
        item(key = "visual_theme") {
            com.diniy.duit.core.ui.components.SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isLiquid = settings.visualTheme.isClean
                    Box(
                        modifier = Modifier
                            .size(if (isLiquid) 38.dp else 40.dp)
                            .rotate(if (isLiquid) 0f else -6f)
                            .clip(RoundedCornerShape(if (isLiquid) 12.dp else 14.dp))
                            .background(if (isLiquid) colors.primaryAction.copy(alpha = if (colors.isDark) 0.16f else 0.10f) else colors.coral),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = if (isLiquid) colors.primaryAction else colors.onCoral,
                            modifier = Modifier
                                .size(if (isLiquid) 19.dp else 20.dp)
                                .rotate(if (isLiquid) 0f else 6f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_design_theme), style = typography.cardTitle, color = colors.primaryText)
                        Text(
                            text = com.diniy.duit.core.locale.tr(settings.visualTheme.summary),
                            style = typography.caption,
                            color = colors.secondaryText
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                // Live previews, each drawn by its own theme (shared with onboarding). Tap applies at once.
                com.diniy.duit.feature.onboarding.ThemeChoiceCards(
                    selectedTheme = settings.visualTheme,
                    previewDark = colors.isDark
                ) { style -> if (style != settings.visualTheme) onSelectVisualTheme(style) }
            }
        }

        item(key = "theme_mode") {
            com.diniy.duit.core.ui.components.SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_color_mode), style = typography.cardTitle, color = colors.primaryText)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        com.diniy.duit.core.ui.components.SpatialGlassPill(
                            label = com.diniy.duit.core.locale.tr(mode.label),
                            modifier = Modifier.weight(1f),
                            selected = settings.themeMode == mode,
                            onClick = { onSelectTheme(mode) }
                        )
                    }
                }
            }
        }

        item(key = "app_language") {
            val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
            val current = remember(activity) {
                activity?.let { com.diniy.duit.core.locale.AppLanguage.current(it) }
                    ?: com.diniy.duit.core.locale.AppLanguage.SYSTEM
            }
            com.diniy.duit.core.ui.components.SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.settings_language),
                    style = typography.cardTitle,
                    color = colors.primaryText
                )
                Text(
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.settings_language_body),
                    style = typography.caption,
                    color = colors.secondaryText
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.diniy.duit.core.locale.AppLanguage.entries.forEach { language ->
                        val label = when (language) {
                            com.diniy.duit.core.locale.AppLanguage.SYSTEM -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.language_system)
                            // Language names stay in their own language so users can always find theirs.
                            com.diniy.duit.core.locale.AppLanguage.ENGLISH -> "English"
                            com.diniy.duit.core.locale.AppLanguage.MALAY -> "Bahasa Melayu"
                        }
                        com.diniy.duit.core.ui.components.SpatialGlassPill(
                            label = label,
                            modifier = Modifier.weight(1f),
                            selected = current == language,
                            onClick = {
                                if (activity != null && language != current) {
                                    com.diniy.duit.core.locale.AppLanguage.apply(activity, language)
                                }
                            }
                        )
                    }
                }
            }
        }

        if (settings.visualTheme == com.diniy.duit.domain.model.VisualTheme.LIQUID_GLASS) {
            item(key = "glass_intensity") {
                com.diniy.duit.core.ui.components.SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_glass_intensity), style = typography.cardTitle, color = colors.primaryText)
                        Text(
                            text = com.diniy.duit.core.locale.tr(settings.glassIntensity.summary),
                            style = typography.caption,
                            color = colors.secondaryText
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassIntensity.entries.forEach { level ->
                            com.diniy.duit.core.ui.components.SpatialGlassPill(
                                label = com.diniy.duit.core.locale.tr(level.label),
                                modifier = Modifier.weight(1f),
                                selected = settings.glassIntensity == level,
                                onClick = { onSelectGlassIntensity(level) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "motion_preferences") {
            com.diniy.duit.core.ui.components.SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_motion_intensity),
                        style = typography.cardTitle,
                        color = colors.primaryText
                    )
                    Text(
                        text = com.diniy.duit.core.locale.tr(settings.animationIntensity.summary),
                        style = typography.caption,
                        color = colors.secondaryText
                    )
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimationIntensity.entries.forEach { level ->
                        com.diniy.duit.core.ui.components.SpatialGlassPill(
                            label = com.diniy.duit.core.locale.tr(level.label),
                            selected = settings.animationIntensity == level,
                            onClick = { onSelectAnimationIntensity(level) }
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = LocalPrismaticGlass.current.glassBorderSubtle
                )
                SettingsGroupedSwitchItem(
                    icon = Icons.Rounded.Animation,
                    accent = colors.skyBlue,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_reduce_motion),
                    subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_reduce_motion_sub),
                    checked = settings.reduceMotion,
                    onCheckedChange = onSetReduceMotion
                )
            }
        }

        item(key = "appearance_reset") {
            var confirmReset by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
            com.diniy.duit.core.ui.components.SpatialGlassButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reset_appearance),
                onClick = { confirmReset = true },
                variant = com.diniy.duit.core.ui.components.SpatialButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth()
            )
            if (confirmReset) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { confirmReset = false },
                    title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reset_appearance_dc529)) },
                    text = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_design_theme_goes_back_to_candy_bubb)) },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            confirmReset = false
                            onSelectVisualTheme(com.diniy.duit.domain.model.VisualTheme.CANDY_BUBBLE)
                            onSelectTheme(ThemeMode.SYSTEM)
                            onSelectGlassIntensity(GlassIntensity.BALANCED)
                            onSelectAnimationIntensity(AnimationIntensity.BALANCED)
                            onSetReduceMotion(false)
                        }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reset)) }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { confirmReset = false }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
                    }
                )
            }
        }

        item(key = "appearance_more") {
            com.diniy.duit.core.ui.components.SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
            ) {
                SettingsGroupedRowItem(
                    icon = Icons.Rounded.DashboardCustomize,
                    accent = colors.aqua,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_home_layout),
                    subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_x_sections_shown_da21, visibleCount, DashboardSectionKey.entries.size),
                    onClick = onOpenHomeLayout
                )
            }
        }
    }
}

@Composable
private fun DashboardCustomizationScreen(
    uiState: SettingsHubUiState,
    onBack: () -> Unit,
    onSetVisible: (DashboardSectionKey, Boolean) -> Unit,
    onMove: (DashboardSectionKey, Int) -> Unit,
    onRestoreDefault: () -> Unit,
    onClearFeedback: () -> Unit
) {
    val glass = LocalPrismaticGlass.current
    val settings = uiState.appSettings

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_dashboard_customization),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reorder_or_hide_optional_home_cards_),
        onBack = onBack,
        statusMessage = uiState.statusMessage,
        onClearFeedback = onClearFeedback
    ) {
        item(key = "pinned_safe_to_spend") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Elevated, accentTint = glass.aquaAccent) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_safe_to_spend_overview), style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Always pinned at the top of Home for financial safety.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PrismaticBadge(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_pinned), containerColor = glass.aquaContainer, contentColor = glass.onAquaContainer)
                }
            }
        }

        item(key = "sections_list") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.lavenderAccent) {
                val order = settings.dashboardSectionOrder
                order.forEachIndexed { idx, section ->
                    if (idx > 0) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = glass.glassBorderSubtle)
                    }
                    val visible = section !in settings.hiddenDashboardSections
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(com.diniy.duit.core.locale.tr(section.title), style = MaterialTheme.typography.titleSmall)
                            Text(com.diniy.duit.core.locale.tr(section.description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onMove(section, -1) }, enabled = idx > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_move_x_up_a55b, section.title))
                        }
                        IconButton(onClick = { onMove(section, +1) }, enabled = idx < order.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_move_x_down_5332, section.title))
                        }
                        Switch(checked = visible, onCheckedChange = { onSetVisible(section, it) }, colors = com.diniy.duit.core.ui.components.candySwitchColors())
                    }
                }
                Spacer(Modifier.height(12.dp))
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_restore_default_layout),
                    onClick = onRestoreDefault,
                    variant = PrismaticButtonVariant.Secondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinancialPreferencesScreen(
    uiState: SettingsHubUiState,
    onBack: () -> Unit,
    onSetDefaultWallet: (Long?) -> Unit,
    onSetBudgetPeriod: (BudgetPeriodType) -> Unit,
    onSetAutoAdvanceRecurring: (Boolean) -> Unit,
    onSetCommissionTracking: (Boolean) -> Unit,
    onResetCommissionFormula: () -> Unit,
    onOpenSalaryCycles: () -> Unit,
    onOpenCategories: () -> Unit
) {
    val glass = LocalPrismaticGlass.current
    val settings = uiState.appSettings
    var pendingBudgetPeriod by remember { mutableStateOf<BudgetPeriodType?>(null) }
    var pendingAutoAdvance by remember { mutableStateOf<Boolean?>(null) }
    var showConfirmResetCommission by rememberSaveable { mutableStateOf(false) }

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_financial_preferences),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_wallet_defaults_cycles_budgets_categ),
        onBack = onBack
    ) {
        item(key = "currency_safety") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Elevated, accentTint = glass.aquaAccent) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_currency_display), style = MaterialTheme.typography.titleMedium)
                    PrismaticBadge(label = "MYR (RM)", containerColor = glass.aquaContainer, contentColor = glass.onAquaContainer)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_all_amounts_use_integer_sen_arithmet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "default_wallet") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.skyBlueAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_default_source_wallet), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_pre_selected_when_opening_the_transa),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.defaultWalletId == null,
                        onClick = { onSetDefaultWallet(null) },
                        label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_auto_first_liquid)) },
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                    uiState.wallets.forEach { wallet ->
                        FilterChip(
                            selected = settings.defaultWalletId == wallet.id,
                            onClick = { onSetDefaultWallet(wallet.id) },
                            label = { Text(wallet.name) },
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
            }
        }

        item(key = "budget_recurring") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.peachAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_default_budget_period), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_sets_the_default_period_view_for_new),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BudgetPeriodType.entries.forEach { period ->
                        FilterChip(
                            selected = settings.defaultBudgetPeriodType == period,
                            onClick = {
                                if (settings.defaultBudgetPeriodType != period) {
                                    pendingBudgetPeriod = period
                                }
                            },
                            label = { Text(com.diniy.duit.core.locale.tr(period.label)) },
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = glass.glassBorderSubtle)
                SettingsSwitchRow(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_auto_advance_recurring_bills),
                    subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_automatically_schedule_next_recurrin),
                    checked = settings.autoAdvanceRecurringCommitments,
                    onCheckedChange = { next -> pendingAutoAdvance = next }
                )
            }
        }

        item(key = "commission_cycles_categories") {
            if (!settings.commissionFeatureEnabled) return@item // public edition with Commission Tracking off
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.lavenderAccent) {
                SettingsSwitchRow(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_show_commission_notice_on_home),
                    subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_displays_pending_commission_totals_o),
                    checked = settings.commissionTrackingEnabled,
                    onCheckedChange = onSetCommissionTracking
                )
                if (settings.commissionFormulaConfig.isConfigured) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_saved_formula_x_x_a01c, (settings.commissionFormulaConfig.formulaName.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_custom_rule_3bc9) }), (settings.commissionFormulaConfig.rateBps / 100.0)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reset_commission_formula),
                        onClick = { showConfirmResetCommission = true },
                        variant = PrismaticButtonVariant.Ghost
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = glass.glassBorderSubtle)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_salary_cycles),
                        onClick = onOpenSalaryCycles,
                        variant = PrismaticButtonVariant.Secondary
                    )
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_categories),
                        onClick = onOpenCategories,
                        variant = PrismaticButtonVariant.Secondary
                    )
                }
            }
        }
    }

    pendingBudgetPeriod?.let { chosen ->
        AlertDialog(
            onDismissRequest = { pendingBudgetPeriod = null },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_change_default_budget_period)) },
            text = {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_switching_default_budget_period_to_fe94, chosen.label))
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetBudgetPeriod(chosen)
                    pendingBudgetPeriod = null
                }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingBudgetPeriod = null }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }

    pendingAutoAdvance?.let { nextValue ->
        AlertDialog(
            onDismissRequest = { pendingAutoAdvance = null },
            title = { Text(if (nextValue) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_enable_auto_advance_b949) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_disable_auto_advance_6830)) },
            text = {
                Text(
                    if (nextValue) {
                        "Paid recurring commitments will automatically advance to the next cycle's due date while keeping current-cycle Safe to Spend accurate."
                    } else {
                        "Paid commitments stay marked Paid until you manually open the next occurrence. Past payment history remains intact."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetAutoAdvanceRecurring(nextValue)
                    pendingAutoAdvance = null
                }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_apply)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingAutoAdvance = null }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }

    if (showConfirmResetCommission) {
        AlertDialog(
            onDismissRequest = { showConfirmResetCommission = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reset_commission_formula_7a286)) },
            text = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_clears_the_saved_commission_estimato)) },
            confirmButton = {
                TextButton(onClick = {
                    onResetCommissionFormula()
                    showConfirmResetCommission = false
                }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reset)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmResetCommission = false }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }
}

/** Phase 11B: About has its own small sub-pages; Back (system or toolbar) returns to About. */
private enum class AboutPage { MAIN, PRIVACY, LICENSES }

@Composable
internal fun AboutDuitScreen(onBack: () -> Unit, onOpenOwnerMode: () -> Unit = {}) {
    var page by rememberSaveable { mutableStateOf(AboutPage.MAIN) }
    when (page) {
        AboutPage.MAIN -> AboutMainPage(
            onBack = onBack,
            onOpenPrivacy = { page = AboutPage.PRIVACY },
            onOpenLicenses = { page = AboutPage.LICENSES },
            onOpenOwnerMode = onOpenOwnerMode
        )
        AboutPage.PRIVACY -> AboutPrivacyPage(onBack = { page = AboutPage.MAIN })
        AboutPage.LICENSES -> AboutLicensesPage(onBack = { page = AboutPage.MAIN })
    }
}

@Composable
private fun AboutMainPage(
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenOwnerMode: () -> Unit = {}
) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    val context = LocalContext.current
    // Version comes from the installed package (build metadata), never hardcoded.
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    }
    var logoTapCount by remember { mutableStateOf(0) }
    var lastLogoTapMs by remember { mutableStateOf(0L) }

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_about_duit),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_app_information),
        onBack = onBack
    ) {
        item(key = "identity") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.diniy.duit.R.drawable.duit_logo),
                    contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_duit_logo),
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            if (com.diniy.duit.devcenter.DeveloperCenterEntryPoint.isAvailable) {
                                val now = android.os.SystemClock.elapsedRealtime()
                                val nextCount = if (now - lastLogoTapMs <= 2_500L) logoTapCount + 1 else 1
                                lastLogoTapMs = now
                                if (nextCount >= 7) {
                                    logoTapCount = 0
                                    onOpenOwnerMode()
                                } else {
                                    logoTapCount = nextCount
                                }
                            }
                        }
                )
                Spacer(Modifier.height(14.dp))
                val isLiquidAbout = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean
                Text(
                    text = androidx.compose.ui.text.buildAnnotatedString {
                        append("duit")
                        withStyle(androidx.compose.ui.text.SpanStyle(color = if (isLiquidAbout) colors.primaryAction else colors.coral)) { append(".") }
                    },
                    style = typography.screenHeading,
                    color = colors.primaryText
                )
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_your_money_made_simple), style = typography.supportingInfo, color = colors.secondaryText)
                if (!versionName.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.baseSurface)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_version_x_d2f2, versionName), style = typography.caption, color = colors.secondaryText)
                    }
                }
            }
        }

        // Beta builds show update status and a manual check here; other builds render nothing.
        item(key = "app_updates") { com.diniy.duit.update.EditionUpdateSettingsCard() }

        item(key = "info_menu") {
            com.diniy.duit.core.ui.components.SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
            ) {
                SettingsGroupedRowItem(
                    icon = Icons.Rounded.Shield,
                    accent = colors.aqua,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_privacy_security),
                    subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_your_financial_data_stays_on_your_de),
                    onClick = onOpenPrivacy
                )
                SettingsGroupedRowItem(
                    icon = Icons.Rounded.Info,
                    accent = colors.skyBlue,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_source_licenses),
                    subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_third_party_acknowledgements),
                    onClick = onOpenLicenses
                )
            }
        }

        item(key = "credit") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_designed_developed_by), style = typography.caption, color = colors.secondaryText)
                Spacer(Modifier.height(2.dp))
                // Deep teal in light mode; the theme's primary ink keeps it readable in dark mode.
                Text("Erling Diniy", style = typography.cardTitle, color = colors.primaryText)
                Spacer(Modifier.height(2.dp))
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_made_with_care_in_malaysia), style = typography.caption, color = colors.secondaryText)
            }
        }
    }
}

@Composable
private fun AboutInfoCard(icon: ImageVector, accent: Color, title: String, body: String) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    val isLiquidGlass = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean
    com.diniy.duit.core.ui.components.SpatialGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isLiquidGlass) 20.dp else 26.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .rotate(if (isLiquidGlass) 0f else -6f)
                    .clip(RoundedCornerShape(if (isLiquidGlass) 12.dp else 13.dp))
                    .background(if (isLiquidGlass) accent.copy(alpha = if (colors.isDark) 0.16f else 0.11f) else accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isLiquidGlass) colors.readableOn(accent) else colors.onCoral,
                    modifier = Modifier.size(19.dp).rotate(if (isLiquidGlass) 0f else 6f)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = typography.cardTitle, color = colors.primaryText)
                Spacer(Modifier.height(4.dp))
                Text(body, style = typography.supportingInfo, color = colors.secondaryText)
            }
        }
    }
}

@Composable
private fun AboutPrivacyPage(onBack: () -> Unit) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_privacy_security),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_how_duit_looks_after_your_money_data),
        onBack = onBack
    ) {
        item(key = "on_device") {
            AboutInfoCard(
                Icons.Rounded.Storage,
                colors.aqua,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_card_on_device_title),
                com.diniy.duit.devcenter.DeveloperCenterEntryPoint.privacySummaryOrNull(com.diniy.duit.BuildConfig.FCM_ENABLED)
                    ?: if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_summary_public)
                    } else {
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_summary_offline)
                    }
            )
        }
        item(key = "lock") {
            AboutInfoCard(
                Icons.Rounded.Shield,
                colors.coral,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_card_lock_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_card_lock_body)
            )
        }
        item(key = "mask") {
            AboutInfoCard(
                Icons.Rounded.Palette,
                colors.sunny,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_card_mask_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_card_mask_body)
            )
        }
        item(key = "backup") {
            AboutInfoCard(
                Icons.Rounded.Backup,
                colors.skyBlue,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_card_backup_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_card_backup_body)
            )
        }
    }
}

internal data class LicenseNotice(val name: String, val copyright: String, val license: String)

// Only components shipped in the app. Font notices are copied from the font files' own metadata.
private val BaseLicenseNotices = listOf(
    LicenseNotice(
        "Fredoka (font)",
        "Copyright 2016 The Fredoka Project Authors (https://github.com/hafontia/Fredoka-One)",
        "This Font Software is licensed under the SIL Open Font License, Version 1.1. This license is available with a FAQ at: http://scripts.sil.org/OFL"
    ),
    LicenseNotice(
        "Nunito (font)",
        "Copyright 2014 The Nunito Project Authors (https://github.com/googlefonts/nunito)",
        "This Font Software is licensed under the SIL Open Font License, Version 1.1. This license is available with a FAQ at: https://scripts.sil.org/OFL"
    ),
    LicenseNotice(
        "Plus Jakarta Sans (font)",
        "Copyright 2020 The Plus Jakarta Sans Project Authors (https://github.com/tokotype/PlusJakartaSans)",
        "This Font Software is licensed under the SIL Open Font License, Version 1.1. This license is available with a FAQ at: http://scripts.sil.org/OFL"
    ),
    LicenseNotice(
        "Tesseract OCR, Tesseract4Android & tessdata_fast (eng, msa)",
        "Copyright Google Inc. and Tesseract contributors; Tesseract4Android copyright Robert Pösel and contributors (adaptech-cz).",
        "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
    ),
    LicenseNotice(
        "Leptonica, libjpeg-turbo, libpng (via Tesseract4Android)",
        "Copyright Dan Bloomberg and Leptonica contributors; the libjpeg-turbo Project and the Independent JPEG Group; the PNG Reference Library Authors.",
        "Leptonica: BSD 2-Clause. libjpeg-turbo: IJG and BSD-style licenses. libpng: PNG Reference Library License v2."
    ),
    LicenseNotice(
        "ZXing core (QR codes for Shared Finance invites)",
        "Copyright ZXing authors.",
        "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
    ),
    LicenseNotice(
        "PdfBox-Android (Apache PDFBox)",
        "Copyright The Apache Software Foundation; Android port copyright Tom Roush. Includes the Liberation Sans fallback font (SIL OFL 1.1).",
        "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
    ),
    LicenseNotice(
        "AndroidX & Jetpack Compose",
        "Copyright The Android Open Source Project. Includes Compose UI, Material 3, Material Icons, Activity, Lifecycle, Navigation, Room, DataStore, WorkManager, Glance, Biometric, Fragment and Core.",
        "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
    ),
    LicenseNotice(
        "Kotlin & kotlinx.coroutines",
        "Copyright JetBrains s.r.o. and Kotlin Programming Language contributors.",
        "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
    )
)

internal fun activeLicenseNotices(
    publicEdition: Boolean = com.diniy.duit.BuildConfig.FCM_ENABLED
): List<LicenseNotice> =
    if (publicEdition) {
        BaseLicenseNotices + listOf(
            LicenseNotice(
                "Firebase Analytics SDK",
                "Copyright Google LLC. Bundled strictly for optional opt-in anonymous feature analytics (off by default, ad IDs disabled).",
                "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
            ),
            LicenseNotice(
                "Firebase Cloud Messaging SDK",
                "Copyright Google LLC. Bundled only in public builds to deliver optional Developer Broadcast announcements.",
                "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
            ),
            LicenseNotice(
                "Firebase Crashlytics SDK",
                "Copyright Google LLC. Bundled strictly for optional opt-in crash and ANR diagnostics (zero financial data).",
                "Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0"
            )
        )
    } else {
        BaseLicenseNotices
    }

@Composable
internal fun AboutLicensesPage(onBack: () -> Unit) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_source_licenses),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_third_party_acknowledgements),
        onBack = onBack
    ) {
        activeLicenseNotices().forEach { notice ->
            item(key = "license_${notice.name}") {
                com.diniy.duit.core.ui.components.SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(notice.name, style = typography.cardTitle, color = colors.primaryText)
                    Spacer(Modifier.height(4.dp))
                    Text(notice.copyright, style = typography.caption, color = colors.secondaryText)
                    Spacer(Modifier.height(6.dp))
                    Text(notice.license, style = typography.supportingInfo, color = colors.secondaryText)
                }
            }
        }
    }
}

@Composable
internal fun SettingsPageScaffold(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    contentPaddingOverride: PaddingValues? = null,
    statusMessage: String? = null,
    errorMessage: String? = null,
    onClearFeedback: () -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    val glass = LocalPrismaticGlass.current
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val listContent: @Composable () -> Unit = {
        val screenPadding = contentPaddingOverride
            ?: com.diniy.duit.core.ui.components.rememberSpatialScreenPadding(hasFloatingBottomBar = false)
        LazyColumn(
            // Tablets and landscape: keep a readable column instead of stretching rows edge to edge.
            modifier = Modifier.fillMaxSize().wrapContentWidth().widthIn(max = 840.dp),
            contentPadding = screenPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "settings_header") {
                val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
                val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onBack != null) {
                        com.diniy.duit.core.ui.components.SpatialGlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_back),
                            onClick = onBack
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = typography.screenHeading,
                            color = colors.primaryText,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = subtitle,
                            style = typography.supportingInfo,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            if (errorMessage != null) {
                item(key = "settings_error") {
                    PrismaticErrorBanner(message = errorMessage, onDismiss = onClearFeedback)
                }
            }

            if (statusMessage != null) {
                item(key = "settings_status") {
                    PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.aquaAccent) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = com.diniy.duit.core.ui.theme.SpatialTheme.colors.readableOn(glass.aquaAccent), modifier = Modifier.weight(1f))
                            TextButton(onClick = onClearFeedback) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_dismiss)) }
                        }
                    }
                }
            }

            content()
        }
    }

    if (contentPaddingOverride == null) {
        PrismaticBackground { listContent() }
    } else {
        listContent()
    }
}

@Composable
private fun SettingsGroupedRowItem(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    val isLiquidGlass = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(if (isLiquidGlass) 14.dp else 20.dp))
            .candyPressable(onClick = onClick, onClickLabel = "Open $title")
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isLiquidGlass) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (colors.isDark) 0.16f else 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.readableOn(accent),
                    modifier = Modifier.size(19.dp)
                )
            }
        } else {
            // Candy icon blob: solid accent squircle, slightly tilted, dark ink icon (readable in both modes)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .rotate(-6f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.onCoral,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(6f)
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(end = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) 8.dp else 0.dp)) {
            Text(
                text = title,
                style = typography.transactionDescription,
                color = colors.primaryText
            )
            // Public edition: a little air between title and subtitle, and room before the chevron.
            if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = typography.caption,
                color = colors.secondaryText
            )
        }
        if (isLiquidGlass) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.secondaryText.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
        } else {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.baseSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.primaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupedSwitchItem(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    val haptic = com.diniy.duit.core.ui.components.rememberDuitHaptic()
    val isLiquidGlass = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = { next ->
                // Public edition: a light tick on toggle (uses the setting as it was before this tap).
                if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) haptic(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ToggleOn.takeIf { next } ?: androidx.compose.ui.hapticfeedback.HapticFeedbackType.ToggleOff)
                onCheckedChange(next)
            })
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isLiquidGlass) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (colors.isDark) 0.16f else 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.readableOn(accent), modifier = Modifier.size(19.dp))
            }
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .rotate(-6f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.onCoral, modifier = Modifier.size(20.dp).rotate(6f))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = typography.transactionDescription, color = colors.primaryText)
            if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) Spacer(Modifier.height(2.dp))
            Text(subtitle, style = typography.caption, color = colors.secondaryText)
        }
        Switch(
            checked = checked,
            onCheckedChange = null, // the whole row toggles (single, accessible target)
            colors = com.diniy.duit.core.ui.components.candySwitchColors(personal = androidx.compose.material3.SwitchDefaults.colors(
                checkedTrackColor = colors.coral,
                checkedThumbColor = Color.White,
                checkedBorderColor = colors.sticker,
                uncheckedTrackColor = colors.baseSurface,
                uncheckedThumbColor = colors.secondaryText,
                uncheckedBorderColor = Color.Transparent
            ))
        )
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            val type = com.diniy.duit.core.ui.theme.SpatialTheme.typography
            Text(title, style = type.transactionDescription, color = colors.primaryText)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = type.caption, color = colors.secondaryText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = com.diniy.duit.core.ui.components.candySwitchColors(personal = androidx.compose.material3.SwitchDefaults.colors(
                checkedTrackColor = colors.coral,
                checkedThumbColor = Color.White,
                checkedBorderColor = colors.sticker,
                uncheckedTrackColor = colors.baseSurface,
                uncheckedThumbColor = colors.secondaryText,
                uncheckedBorderColor = Color.Transparent
            ))
        )
    }
}

/**
 * Settings > Privacy & Your Data (public edition). Every statement here matches the code:
 * Room/DataStore and Receipt Vault private files on device with Android backup off; AES-256-GCM
 * password backups via the system file picker; PIN kept as a salted PBKDF2 value sealed by Android
 * Keystore; FLAG_SECURE and masked widgets/notifications while App Lock is on; feedback fields as
 * sent by FeedbackClient; FCM topic broadcasts without analytics; Support donations unavailable.
 */
@Composable
internal fun PrivacyDataScreen(
    onBack: () -> Unit,
    onOpenRoute: (SettingsHubRoute) -> Unit,
    crashReportingEnabled: Boolean = false,
    onSetCrashReporting: (Boolean) -> Unit = {},
    usageAnalyticsEnabled: Boolean = false,
    onSetUsageAnalytics: (Boolean) -> Unit = {}
) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    var showSummary by rememberSaveable { mutableStateOf(false) }
    var showFeedback by rememberSaveable { mutableStateOf(false) }
    if (showSummary) {
        androidx.activity.compose.BackHandler { showSummary = false }
        AboutPrivacyPage(onBack = { showSummary = false })
        return
    }
    if (showFeedback) com.diniy.duit.feedback.HelpFeedbackScreen(onClose = { showFeedback = false })
    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_privacy_your_data),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_plain_answers_about_what_duit_keeps_),
        onBack = onBack
    ) {
        item(key = "where") {
            AboutInfoCard(
                Icons.Rounded.Storage,
                colors.aqua,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_where_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_where_body)
            )
        }
        item(key = "backup") {
            AboutInfoCard(
                Icons.Rounded.Backup,
                colors.skyBlue,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_backup_sync_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_backup_sync_body)
            )
        }
        item(key = "lock") {
            AboutInfoCard(
                Icons.Rounded.Shield,
                colors.coral,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_lock_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_lock_body)
            )
        }
        item(key = "feedback") {
            AboutInfoCard(
                Icons.Rounded.Forum,
                colors.peach,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_feedback_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_feedback_body)
            )
        }
        item(key = "updates") {
            AboutInfoCard(
                Icons.Rounded.SystemUpdate,
                colors.aqua,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_updates_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_updates_body)
            )
        }
        item(key = "broadcasts") {
            AboutInfoCard(
                Icons.Rounded.Notifications,
                colors.skyBlue,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_broadcasts_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_broadcasts_body)
            )
        }
        if (com.diniy.duit.BuildConfig.CRASHLYTICS_ENABLED) {
            item(key = "crash_reports") {
                val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
                com.diniy.duit.core.ui.components.SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_crash_reports), style = typography.cardTitle, color = colors.primaryText)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(if (crashReportingEnabled) com.diniy.duit.R.string.pr_crash_on else com.diniy.duit.R.string.pr_crash_off),
                        style = typography.caption,
                        color = if (crashReportingEnabled) colors.readableOn(colors.aqua) else colors.secondaryText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .toggleable(
                                value = crashReportingEnabled,
                                role = Role.Switch,
                                onValueChange = onSetCrashReporting
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_crash_toggle_title),
                                style = typography.transactionDescription,
                                color = colors.primaryText
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_crash_toggle_desc),
                                style = typography.caption,
                                color = colors.secondaryText
                            )
                        }
                        Switch(
                            checked = crashReportingEnabled,
                            onCheckedChange = null,
                            colors = com.diniy.duit.core.ui.components.candySwitchColors(
                                personal = androidx.compose.material3.SwitchDefaults.colors(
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
                }
            }
        }
        if (com.diniy.duit.BuildConfig.ANALYTICS_ENABLED) {
            item(key = "usage_analytics") {
                val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
                com.diniy.duit.core.ui.components.SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_usage_analytics), style = typography.cardTitle, color = colors.primaryText)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(if (usageAnalyticsEnabled) com.diniy.duit.R.string.pr_analytics_on else com.diniy.duit.R.string.pr_analytics_off),
                        style = typography.caption,
                        color = if (usageAnalyticsEnabled) colors.readableOn(colors.aqua) else colors.secondaryText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .toggleable(
                                value = usageAnalyticsEnabled,
                                role = Role.Switch,
                                onValueChange = onSetUsageAnalytics
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_analytics_toggle_title),
                                style = typography.transactionDescription,
                                color = colors.primaryText
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_analytics_toggle_desc),
                                style = typography.caption,
                                color = colors.secondaryText
                            )
                        }
                        Switch(
                            checked = usageAnalyticsEnabled,
                            onCheckedChange = null,
                            colors = com.diniy.duit.core.ui.components.candySwitchColors(
                                personal = androidx.compose.material3.SwitchDefaults.colors(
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
                }
            }
        }
        item(key = "support") {
            AboutInfoCard(
                Icons.Rounded.LocalCafe,
                colors.sunny,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_support_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_support_body)
            )
        }
        item(key = "delete") {
            AboutInfoCard(
                Icons.Rounded.DeleteSweep,
                colors.lavender,
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_delete_title),
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.pr_data_delete_body)
            )
        }
        item(key = "links") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_privacy_security_summary), onClick = { showSummary = true }, variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth())
                val context = androidx.compose.ui.platform.LocalContext.current
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_read_the_full_privacy_policy),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(PRIVACY_POLICY_URL))
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
                if (com.diniy.duit.BuildConfig.FEEDBACK_URL.isNotEmpty()) {
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_help_feedback), onClick = { showFeedback = true }, variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_backup_restore), onClick = { onOpenRoute(SettingsHubRoute.BACKUP_RESTORE) }, variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f))
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_data_management), onClick = { onOpenRoute(SettingsHubRoute.DATA_MANAGEMENT) }, variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Public Privacy Policy (published with the release on the distribution repository). */
internal const val PRIVACY_POLICY_URL = "https://github.com/erlingdiniy/duit-beta/blob/main/PRIVACY.md"

/** "1 record", "2 records". */
internal fun recordCountLabel(count: Int): String = countLabel(count, "record", "records")

/** "1 wallet", "0 wallets", "3 wallets". */
internal fun countLabel(count: Int, one: String, many: String): String = "$count ${if (count == 1) one else many}"

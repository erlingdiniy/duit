@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.diniy.duit.feature.navigation

import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.update.EditionUpdatePrompt
import com.diniy.duit.feature.onboarding.FirstTimeSetupScreen
import com.diniy.duit.feature.onboarding.OnboardingGate
import com.diniy.duit.feature.onboarding.OnboardingScreen
import com.diniy.duit.feature.onboarding.OnboardingStage
import kotlinx.coroutines.flow.first
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.diniy.duit.DuitContainer
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.DuitQuickActionFab
import com.diniy.duit.core.ui.components.PrismaticFloatingBottomBar
import com.diniy.duit.core.ui.components.PrismaticLoadingCard
import com.diniy.duit.core.ui.components.PrismaticNavItem
import com.diniy.duit.core.ui.components.PrismaticNavigationRail
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.glass.liquidGlassBackdropSource
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.feature.activity.ActivityScreen
import com.diniy.duit.feature.activity.ActivityViewModel
import com.diniy.duit.feature.budgets.PlanningSectionTab
import com.diniy.duit.feature.home.HomeScreen
import com.diniy.duit.feature.home.HomeViewModel
import com.diniy.duit.feature.insights.InsightsScreen
import com.diniy.duit.feature.insights.InsightsViewModel
import com.diniy.duit.feature.notifications.NotificationCentreScreen
import com.diniy.duit.feature.notifications.NotificationSettingsScreen
import com.diniy.duit.feature.notifications.NotificationViewModel
import com.diniy.duit.feature.planning.PlanningScreen
import com.diniy.duit.feature.planning.PlanningViewModel
import com.diniy.duit.feature.security.PinFlowMode
import com.diniy.duit.feature.security.PinSetupScreen
import com.diniy.duit.feature.security.PinUnlockScreen
import com.diniy.duit.feature.security.SecuritySettingsScreen
import com.diniy.duit.feature.settings.SettingsHubContainerScreen
import com.diniy.duit.feature.settings.SettingsHubRoute
import com.diniy.duit.feature.settings.SettingsViewModel
import com.diniy.duit.feature.transactions.CategoryManagementSheet
import com.diniy.duit.feature.transactions.TransactionDetailSheet
import com.diniy.duit.feature.transactions.TransactionEditorSheet
import com.diniy.duit.feature.wallets.EditWalletSheet
import com.diniy.duit.feature.wallets.WalletDetailSheet
import com.diniy.duit.notifications.NotificationDeepLink
import com.diniy.duit.security.AppLockUiState
import com.diniy.duit.widgets.WidgetDeepLink

object DuitRoute {
    const val HOME = "home"
    const val WALLETS = "wallets"
    const val ACTIVITY = "activity"
    const val EXPLORE = "explore"
    const val PLANNING = "planning"
    const val INSIGHTS = "insights"
}

@Composable
fun DuitAppShell(
    container: DuitContainer,
    appLockState: AppLockUiState,
    onTriggerBiometric: () -> Unit,
    modifier: Modifier = Modifier,
    updatesReady: Boolean = false
) {
    val lockManager = container.appLockManager

    // Wait until security state loads from DataStore so locked screens never flash.
    if (!appLockState.isReady) {
        PrismaticBackground(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PrismaticLoadingCard()
            }
        }
        return
    }

    // While locked, unmount the financial NavHost completely so lock screen cannot be bypassed.
    if (appLockState.isLocked) {
        PinUnlockScreen(
            appLockState = appLockState,
            onSubmitPin = lockManager::verifyPinAndUnlock,
            onTriggerBiometric = onTriggerBiometric,
            onDismissError = lockManager::clearAuthError,
            onConfirmFactoryReset = { lockManager.resetProtectedAccessAndWipeData() }
        )
        return
    }

    val coroutineScope = rememberCoroutineScope()
    var showSettingsHub by rememberSaveable { mutableStateOf(false) }
    var financialHubFromHome by rememberSaveable { mutableStateOf(false) }
    var settingsHubDirectReturn by rememberSaveable { mutableStateOf(false) }
    var settingsHubRoute by rememberSaveable { mutableStateOf(SettingsHubRoute.HUB) }
    var showDeveloperCenter by rememberSaveable { mutableStateOf(false) }
    var showSecuritySettings by rememberSaveable { mutableStateOf(false) }
    var showNotificationCentre by rememberSaveable { mutableStateOf(false) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    var showReceiptVault by rememberSaveable { mutableStateOf(false) }
    var showTaxPocket by rememberSaveable { mutableStateOf(false) }
    var walletsSubTool by rememberSaveable { mutableStateOf<com.diniy.duit.feature.hub.HubTool?>(null) }
    var receiptDraftTxId by rememberSaveable { mutableStateOf<Long?>(null) }
    var calendarFocusDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var showNotificationSettings by rememberSaveable { mutableStateOf(false) }
    var showReplayTour by rememberSaveable { mutableStateOf(false) }
    var qaOnboardingPreviewStage by rememberSaveable { mutableStateOf<OnboardingStage?>(null) }
    var qaPreviewTourFromSetup by rememberSaveable { mutableStateOf(false) }
    var activePinFlowMode by rememberSaveable { mutableStateOf<PinFlowMode?>(null) }
    var requestedPlanningTab by rememberSaveable { mutableStateOf<PlanningSectionTab?>(null) }
    var requestCommissionSection by rememberSaveable { mutableStateOf(false) }
    val celebrate = com.diniy.duit.core.ui.components.LocalCandyCelebrate.current
    val glassIntensity = com.diniy.duit.core.ui.theme.LocalGlassIntensity.current

    val pendingDeepLink by container.pendingNotificationDeepLink.collectAsStateWithLifecycle()
    val pendingWidgetDeepLink by container.pendingWidgetDeepLink.collectAsStateWithLifecycle()

    LaunchedEffect(pendingDeepLink, pendingWidgetDeepLink) {
        if (pendingDeepLink != null || pendingWidgetDeepLink != null) {
            showDeveloperCenter = false
            showSettingsHub = false
            showSecuritySettings = false
            showNotificationCentre = false
            showNotificationSettings = false
            showCalendar = false
            showReceiptVault = false
            showTaxPocket = false
            walletsSubTool = null
        }
    }

    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            userPreferencesRepository = container.userPreferencesRepository,
            notificationPreferencesRepository = container.notificationPreferencesRepository,
            walletRepository = container.walletRepository,
            appLockManager = container.appLockManager,
            backupRestoreCoordinator = container.backupRestoreCoordinator
        )
    )
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val notificationViewModel: NotificationViewModel = viewModel(
        factory = NotificationViewModel.factory(
            planningRepository = container.planningRepository,
            obligationRepository = container.obligationRepository,
            savingsRepository = container.savingsRepository,
            commissionRepository = container.commissionRepository,
            preferencesRepository = container.notificationPreferencesRepository,
            historyRepository = container.notificationHistoryRepository,
            reminderScheduler = container.reminderScheduler,
            notificationPoster = container.notificationPoster,
            appLockManager = container.appLockManager
        )
    )
    val notificationState by notificationViewModel.uiState.collectAsStateWithLifecycle()

    // Phase 11L: first-run gate. Only a genuine new install sees onboarding (see OnboardingGate).
    var onboardingStage by rememberSaveable { mutableStateOf(OnboardingStage.UNKNOWN) }
    var setupSaving by remember { mutableStateOf(false) }
    var tourFromSetup by rememberSaveable { mutableStateOf(false) }
    var setupError by remember { mutableStateOf<String?>(null) }
    var onboardingReadySummary by rememberSaveable { mutableStateOf<String?>(null) }
    var qaReadySummary by rememberSaveable { mutableStateOf<String?>(null) }
    var onboardingGoals by rememberSaveable(
        stateSaver = androidx.compose.runtime.saveable.listSaver(
            save = { it.map { goal -> goal.name } },
            restore = { names ->
                names.mapNotNull { n -> com.diniy.duit.domain.model.OnboardingGoal.entries.firstOrNull { it.name == n } }.toSet()
            }
        )
    ) { mutableStateOf(emptySet<com.diniy.duit.domain.model.OnboardingGoal>()) }
    var onboardingCrashConsent by rememberSaveable { mutableStateOf(false) }
    var onboardingAnalyticsConsent by rememberSaveable { mutableStateOf(false) }
    var qaGoals by rememberSaveable(
        stateSaver = androidx.compose.runtime.saveable.listSaver(
            save = { it.map { goal -> goal.name } },
            restore = { names ->
                names.mapNotNull { n -> com.diniy.duit.domain.model.OnboardingGoal.entries.firstOrNull { it.name == n } }.toSet()
            }
        )
    ) { mutableStateOf(setOf(com.diniy.duit.domain.model.OnboardingGoal.DAILY_SPENDING, com.diniy.duit.domain.model.OnboardingGoal.BUDGET_SAVE)) }
    var qaCrashConsent by rememberSaveable { mutableStateOf(false) }
    var qaAnalyticsConsent by rememberSaveable { mutableStateOf(false) }
    val onboardContext = androidx.compose.ui.platform.LocalContext.current
    val onboardBackupPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching { com.diniy.duit.feature.settings.readBytesFromUri(onboardContext, uri) }
                    .onSuccess { raw ->
                        settingsViewModel.inspectSelectedBackup(
                            rawBytes = raw,
                            fileName = com.diniy.duit.feature.settings.resolveDisplayName(onboardContext, uri)
                        )
                    }
                    .onFailure {
                        settingsViewModel.reportError(it.message ?: "Unable to read selected backup file.")
                    }
            }
        }
    }
    LaunchedEffect(Unit) {
        if (onboardingStage != OnboardingStage.UNKNOWN) return@LaunchedEffect
        val prefs = container.userPreferencesRepository
        val decision = runCatching {
            val flag = prefs.observeOnboardingCompleted().first()
            if (flag == true) {
                false
            } else {
                val records = container.backupRestoreCoordinator.loadStorageSummary().totalFinancialRecords
                OnboardingGate.isNewUser(flag, records, prefs.hasStoredPreferences(), appLockState.isAppLockEnabled)
            }
        }.getOrDefault(false) // on any error, never onboard
        if (decision) {
            // Explicit "in progress" marker: a theme picked during onboarding counts as a stored
            // preference, so without it an interrupted first run would be mistaken for an existing user.
            runCatching { prefs.setOnboardingCompleted(false) }
            onboardingStage = OnboardingStage.TOUR
        } else {
            // Existing install: remember it so deleting all wallets later can never trigger onboarding.
            runCatching { prefs.setOnboardingCompleted(true) }
            onboardingStage = OnboardingStage.DONE
        }
    }

    if (com.diniy.duit.BuildConfig.QA_ONBOARDING_PREVIEW) {
        val qaPreviewRequested by container.qaOnboardingPreviewRequested.collectAsStateWithLifecycle()
        LaunchedEffect(qaPreviewRequested) {
            if (qaPreviewRequested) {
                container.consumeQaOnboardingPreview()
                showSettingsHub = false
                qaPreviewTourFromSetup = false
                qaOnboardingPreviewStage = OnboardingStage.TOUR
            }
        }
    }

    if (activePinFlowMode != null) {
        PinSetupScreen(
            mode = activePinFlowMode!!,
            onVerifyCurrentPin = lockManager::verifyCurrentPin,
            onSetupNewPin = { pin ->
                lockManager.setupPinAndEnableAppLock(pin).also {
                    if (it.isSuccess) container.reminderScheduler.enqueueImmediateSync()
                }
            },
            onChangePin = lockManager::changePin,
            onDisableWithPin = { pin ->
                lockManager.disableAppLockWithPin(pin).also {
                    if (it.isSuccess) container.reminderScheduler.enqueueImmediateSync()
                }
            },
            onSuccess = { activePinFlowMode = null },
            onCancel = { activePinFlowMode = null }
        )
        return
    }

    if (showReplayTour) {
        // Replay is view-only: it never touches data, permissions, PIN or the completion flag.
        OnboardingScreen(
            onFinishTour = { showReplayTour = false },
            onProceedToSetup = { showReplayTour = false },
            isReplayTour = true
        )
        return
    }

    if (com.diniy.duit.BuildConfig.QA_ONBOARDING_PREVIEW) {
        when (qaOnboardingPreviewStage) {
            OnboardingStage.TOUR -> {
                OnboardingScreen(
                    onFinishTour = {
                        settingsViewModel.cancelRestoreFlow()
                        qaOnboardingPreviewStage = null
                    },
                    onProceedToSetup = {
                        settingsViewModel.cancelRestoreFlow()
                        qaPreviewTourFromSetup = false
                        qaOnboardingPreviewStage = OnboardingStage.FEATURE_INTRO
                    },
                    isReplayTour = false,
                    allowCloseOnFirstPage = true,
                    startAtLastPage = qaPreviewTourFromSetup,
                    onRestoreBackup = { onboardBackupPicker.launch(arrayOf("*/*")) },
                    statusError = settingsState.errorMessage,
                    onDismissStatusError = settingsViewModel::clearFeedback,
                    themePage = {
                        com.diniy.duit.feature.onboarding.OnboardingThemePage(
                            selectedTheme = settingsState.appSettings.visualTheme,
                            selectedMode = settingsState.appSettings.themeMode,
                            onSelectTheme = settingsViewModel::setVisualTheme,
                            onSelectMode = settingsViewModel::setThemeMode
                        )
                    }
                )
                com.diniy.duit.feature.settings.BackupRestoreDialogsHost(
                    uiState = settingsState,
                    onCancel = settingsViewModel::cancelRestoreFlow,
                    onDecrypt = { pwd -> settingsViewModel.decryptSelectedBackup(pwd) },
                    onConfirmRestore = {
                        settingsViewModel.cancelRestoreFlow()
                        qaOnboardingPreviewStage = null
                        celebrate("QA preview: backup validated safely")
                    },
                    isQaPreview = true
                )
                return
            }
            OnboardingStage.FEATURE_INTRO -> {
                com.diniy.duit.feature.onboarding.OnboardingFeatureIntroPage(
                    onContinue = { qaOnboardingPreviewStage = OnboardingStage.GOALS },
                    onSkip = { qaOnboardingPreviewStage = OnboardingStage.GOALS },
                    onBack = {
                        qaPreviewTourFromSetup = true
                        qaOnboardingPreviewStage = OnboardingStage.TOUR
                    },
                    onClosePreview = { qaOnboardingPreviewStage = null }
                )
                return
            }
            OnboardingStage.GOALS -> {
                com.diniy.duit.feature.onboarding.OnboardingGoalsPage(
                    initialGoals = qaGoals,
                    onContinue = { chosen ->
                        qaGoals = chosen
                        qaOnboardingPreviewStage = OnboardingStage.PERMISSIONS
                    },
                    onSkip = { qaOnboardingPreviewStage = OnboardingStage.PERMISSIONS },
                    onBack = { qaOnboardingPreviewStage = OnboardingStage.FEATURE_INTRO },
                    onClosePreview = { qaOnboardingPreviewStage = null }
                )
                return
            }
            OnboardingStage.PERMISSIONS -> {
                com.diniy.duit.feature.onboarding.OnboardingPermissionsPage(
                    selectedGoals = qaGoals,
                    hasOsNotificationPermission = notificationState.hasOsPermission,
                    isAppLockEnabled = appLockState.isAppLockEnabled,
                    crashReportingEnabled = qaCrashConsent,
                    usageAnalyticsEnabled = qaAnalyticsConsent,
                    onCrashReportingChange = { qaCrashConsent = it },
                    onUsageAnalyticsChange = { qaAnalyticsConsent = it },
                    onPermissionUpdated = notificationViewModel::refreshPermissionAndSync,
                    onOpenPinSetup = null,
                    onContinue = { qaOnboardingPreviewStage = OnboardingStage.SETUP },
                    onSkip = { qaOnboardingPreviewStage = OnboardingStage.SETUP },
                    onBack = { qaOnboardingPreviewStage = OnboardingStage.GOALS },
                    onClosePreview = { qaOnboardingPreviewStage = null }
                )
                return
            }
            OnboardingStage.SETUP -> {
                val closePreview = { qaOnboardingPreviewStage = null }
                val backToPermissions = { qaOnboardingPreviewStage = OnboardingStage.PERMISSIONS }
                androidx.activity.compose.BackHandler(onBack = backToPermissions)
                val walletReadyFmt = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_ready_wallet_summary)
                val skippedSummary = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_ready_skipped_summary)
                FirstTimeSetupScreen(
                    hasOsNotificationPermission = notificationState.hasOsPermission,
                    onPermissionUpdated = notificationViewModel::refreshPermissionAndSync,
                    onCompleteSetup = { name, _, balanceSen, _, _, _ ->
                        qaReadySummary = String.format(
                            walletReadyFmt,
                            name,
                            com.diniy.duit.core.currency.MyrFormatter.format(balanceSen)
                        )
                        qaOnboardingPreviewStage = OnboardingStage.READY
                    },
                    onSkipSetup = {
                        qaReadySummary = skippedSummary
                        qaOnboardingPreviewStage = OnboardingStage.READY
                    },
                    onBack = backToPermissions,
                    onClosePreview = closePreview
                )
                return
            }
            OnboardingStage.READY -> {
                androidx.activity.compose.BackHandler { qaOnboardingPreviewStage = OnboardingStage.SETUP }
                com.diniy.duit.feature.onboarding.OnboardingReadyScreen(
                    summaryText = qaReadySummary ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_ready_skipped_summary),
                    onEnterHome = { qaOnboardingPreviewStage = null },
                    onClosePreview = { qaOnboardingPreviewStage = null }
                )
                return
            }
            else -> Unit
        }
    }

    when (onboardingStage) {
        OnboardingStage.TOUR -> {
            OnboardingScreen(
                onFinishTour = { onboardingStage = OnboardingStage.FEATURE_INTRO },
                onProceedToSetup = {
                    tourFromSetup = false
                    onboardingStage = OnboardingStage.FEATURE_INTRO
                },
                startAtLastPage = tourFromSetup,
                onRestoreBackup = { onboardBackupPicker.launch(arrayOf("*/*")) },
                statusError = settingsState.errorMessage,
                onDismissStatusError = settingsViewModel::clearFeedback,
                themePage = {
                    // Saved immediately; the app theme (and this onboarding) switches at once.
                    com.diniy.duit.feature.onboarding.OnboardingThemePage(
                        selectedTheme = settingsState.appSettings.visualTheme,
                        selectedMode = settingsState.appSettings.themeMode,
                        onSelectTheme = settingsViewModel::setVisualTheme,
                        onSelectMode = settingsViewModel::setThemeMode
                    )
                }
            )
            com.diniy.duit.feature.settings.BackupRestoreDialogsHost(
                uiState = settingsState,
                onCancel = settingsViewModel::cancelRestoreFlow,
                onDecrypt = { pwd -> settingsViewModel.decryptSelectedBackup(pwd) },
                onConfirmRestore = {
                    settingsViewModel.confirmRestoreBackup(
                        onRestored = { onboardingStage = OnboardingStage.DONE }
                    )
                }
            )
            return
        }
        OnboardingStage.FEATURE_INTRO -> {
            com.diniy.duit.feature.onboarding.OnboardingFeatureIntroPage(
                onContinue = { onboardingStage = OnboardingStage.GOALS },
                onSkip = { onboardingStage = OnboardingStage.GOALS },
                onBack = {
                    tourFromSetup = true
                    onboardingStage = OnboardingStage.TOUR
                }
            )
            return
        }
        OnboardingStage.GOALS -> {
            com.diniy.duit.feature.onboarding.OnboardingGoalsPage(
                initialGoals = onboardingGoals,
                onContinue = { chosen ->
                    onboardingGoals = chosen
                    onboardingStage = OnboardingStage.PERMISSIONS
                },
                onSkip = {
                    onboardingGoals = emptySet()
                    onboardingStage = OnboardingStage.PERMISSIONS
                },
                onBack = { onboardingStage = OnboardingStage.FEATURE_INTRO }
            )
            return
        }
        OnboardingStage.PERMISSIONS -> {
            com.diniy.duit.feature.onboarding.OnboardingPermissionsPage(
                selectedGoals = onboardingGoals,
                hasOsNotificationPermission = notificationState.hasOsPermission,
                isAppLockEnabled = appLockState.isAppLockEnabled,
                crashReportingEnabled = onboardingCrashConsent,
                usageAnalyticsEnabled = onboardingAnalyticsConsent,
                onCrashReportingChange = { onboardingCrashConsent = it },
                onUsageAnalyticsChange = { onboardingAnalyticsConsent = it },
                onPermissionUpdated = notificationViewModel::refreshPermissionAndSync,
                onOpenPinSetup = {
                    activePinFlowMode = if (appLockState.isAppLockEnabled) PinFlowMode.CHANGE_EXISTING else PinFlowMode.SETUP_NEW
                },
                onContinue = { onboardingStage = OnboardingStage.SETUP },
                onSkip = { onboardingStage = OnboardingStage.SETUP },
                onBack = { onboardingStage = OnboardingStage.GOALS }
            )
            return
        }
        OnboardingStage.SETUP -> {
            val backToPermissions = {
                if (!setupSaving) {
                    setupError = null
                    onboardingStage = OnboardingStage.PERMISSIONS
                }
            }
            androidx.activity.compose.BackHandler(onBack = backToPermissions)
            val walletReadyFmt = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_ready_wallet_summary)
            val skippedSummary = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_ready_skipped_summary)
            FirstTimeSetupScreen(
                hasOsNotificationPermission = notificationState.hasOsPermission,
                onPermissionUpdated = notificationViewModel::refreshPermissionAndSync,
                isSaving = setupSaving,
                onCompleteSetup = { name, type, balanceSen, enableNotifications, accent, modules ->
                    if (!setupSaving) {
                        setupSaving = true
                        setupError = null
                        coroutineScope.launch {
                            runCatching {
                                val now = System.currentTimeMillis()
                                val savedWalletId = container.walletRepository.upsertWallet(
                                    Wallet(
                                        id = 0L,
                                        name = name,
                                        type = type,
                                        balanceSen = balanceSen,
                                        isExcludedFromSafeToSpend = type == WalletType.SAVINGS,
                                        accentToken = accent,
                                        createdAtEpochMs = now,
                                        updatedAtEpochMs = now,
                                        isIncludedInTotalBalance = true,
                                        isArchived = false
                                    )
                                )
                                val starterLast4 = modules.starterCardLast4
                                val starterBank = modules.starterCardBankName
                                if (starterLast4 != null && starterBank != null) {
                                    val preset = com.diniy.duit.feature.cards.MalaysianBankPresets.firstOrNull { it.bank == starterBank }
                                        ?: com.diniy.duit.feature.cards.MalaysianBankPresets.first()
                                    container.cardRepository.saveCard(
                                        com.diniy.duit.data.local.entity.CardEntity(
                                            name = starterBank,
                                            kind = if (modules.starterCardIsCredit) {
                                                com.diniy.duit.domain.cards.CardKind.CREDIT
                                            } else {
                                                com.diniy.duit.domain.cards.CardKind.DEBIT
                                            },
                                            bank = starterBank,
                                            network = preset.defaultNetwork,
                                            last4 = starterLast4,
                                            expiryMonth = null,
                                            expiryYear = null,
                                            colorArgb = preset.primaryArgb,
                                            walletId = if (modules.starterCardIsCredit) null else savedWalletId,
                                            linkedDebtId = null,
                                            creditLimitSen = null,
                                            statementDay = null,
                                            dueDays = null,
                                            minPaymentBps = 500,
                                            minPaymentFloorSen = 5_000L,
                                            monthlyLimitSen = null,
                                            cashbackBps = 0,
                                            isArchived = false,
                                            createdAtEpochMs = now
                                        )
                                    )
                                }
                                container.userPreferencesRepository.setOnboardingGoals(onboardingGoals)
                                val suggestedPins = onboardingGoals.flatMap { it.suggestedFavoriteTools }.toSet()
                                if (suggestedPins.isNotEmpty()) {
                                    container.userPreferencesRepository.setFavoriteHubTools(suggestedPins)
                                }
                                container.userPreferencesRepository.setDashboardSectionVisible(
                                    com.diniy.duit.domain.model.DashboardSectionKey.FINANCIAL_OVERVIEW,
                                    modules.showFinancialOverview
                                )
                                container.userPreferencesRepository.setCommissionTrackingEnabled(modules.trackCommission)
                                if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
                                    container.userPreferencesRepository.setCrashReportingEnabled(onboardingCrashConsent)
                                    container.userPreferencesRepository.setUsageAnalyticsEnabled(onboardingAnalyticsConsent)
                                }
                                container.userPreferencesRepository.setOnboardingCompleted(true)
                            }.onSuccess {
                                if (enableNotifications || notificationState.hasOsPermission) {
                                    notificationViewModel.setMasterEnabled(true)
                                }
                                com.diniy.duit.analytics.UsageAnalytics.logOnboardingCompleted(skipped = false)
                                onboardingReadySummary = String.format(
                                    walletReadyFmt,
                                    name,
                                    com.diniy.duit.core.currency.MyrFormatter.format(balanceSen)
                                )
                                onboardingStage = OnboardingStage.READY
                            }.onFailure {
                                setupError = "Couldn't save your wallet. Please try again."
                            }
                            setupSaving = false
                        }
                    }
                },
                onSkipSetup = {
                    if (!setupSaving) {
                        setupSaving = true
                        setupError = null
                        coroutineScope.launch {
                            try {
                                runCatching {
                                    container.userPreferencesRepository.setOnboardingGoals(onboardingGoals)
                                    val suggestedPins = onboardingGoals.flatMap { it.suggestedFavoriteTools }.toSet()
                                    if (suggestedPins.isNotEmpty()) {
                                        container.userPreferencesRepository.setFavoriteHubTools(suggestedPins)
                                    }
                                    if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
                                        container.userPreferencesRepository.setCrashReportingEnabled(onboardingCrashConsent)
                                        container.userPreferencesRepository.setUsageAnalyticsEnabled(onboardingAnalyticsConsent)
                                    }
                                    container.userPreferencesRepository.setOnboardingCompleted(true)
                                }.onSuccess {
                                    com.diniy.duit.analytics.UsageAnalytics.logOnboardingCompleted(skipped = true)
                                    onboardingReadySummary = skippedSummary
                                    onboardingStage = OnboardingStage.READY
                                }.onFailure {
                                    setupError = "Couldn't save your setup. Please try again."
                                }
                            } finally {
                                setupSaving = false
                            }
                        }
                    }
                },
                onBack = backToPermissions,
                errorMessage = setupError
            )
            return
        }
        OnboardingStage.READY -> {
            // Setup already persisted on step 5; Back enters Home instead of duplicating wallets.
            androidx.activity.compose.BackHandler { onboardingStage = OnboardingStage.DONE }
            com.diniy.duit.feature.onboarding.OnboardingReadyScreen(
                summaryText = onboardingReadySummary ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_ready_skipped_summary),
                onEnterHome = { onboardingStage = OnboardingStage.DONE }
            )
            return
        }
        else -> Unit
    }

    // Notification Centre opens on top of Settings or Notification settings; Back returns there.
    if (showNotificationCentre) {
        NotificationCentreScreen(
            uiState = notificationState,
            onBack = { showNotificationCentre = false },
            onOpenSettings = {
                showNotificationCentre = false
                showNotificationSettings = true
            },
            onMarkAsRead = notificationViewModel::markAsRead,
            onMarkAllAsRead = notificationViewModel::markAllAsRead,
            onClearHistory = notificationViewModel::clearHistory,
            onNavigateToTarget = { target, epochDay ->
                showNotificationCentre = false
                // Opened from Settings: leave Settings too so the deep link lands on its screen.
                showNotificationSettings = false
                showSettingsHub = false
                if (target == NotificationDeepLink.CALENDAR) container.pendingCalendarEpochDay = epochDay
                container.setPendingDeepLink(target)
            },
            onPermissionUpdated = notificationViewModel::refreshPermissionAndSync
        )
        return
    }

    if (showNotificationSettings) {
        NotificationSettingsScreen(
            uiState = notificationState,
            onBack = { showNotificationSettings = false },
            onSetMasterEnabled = notificationViewModel::setMasterEnabled,
            onSetCategoryEnabled = notificationViewModel::setCategoryEnabled,
            onSetOffsetEnabled = notificationViewModel::setOffsetEnabled,
            onSetBudgetThresholdEnabled = notificationViewModel::setBudgetThresholdEnabled,
            onSetOverdueEnabled = notificationViewModel::setOverdueEnabled,
            onSetReminderTime = notificationViewModel::setReminderTime,
            onSetHideLockScreenAmounts = notificationViewModel::setHideLockScreenAmounts,
            onPermissionUpdated = notificationViewModel::refreshPermissionAndSync,
            onSendTestNotification = notificationViewModel::sendTestNotification,
            onOpenNotificationCentre = { showNotificationCentre = true }
        )
        return
    }

    if (showSecuritySettings) {
        SecuritySettingsScreen(
            appLockState = appLockState,
            onBack = { showSecuritySettings = false },
            onOpenPinFlow = { mode -> activePinFlowMode = mode },
            onToggleBiometric = lockManager::setBiometricEnabled,
            onSelectAutoLockTimeout = lockManager::setAutoLockTimeout,
            onToggleHideBalances = { hidden ->
                lockManager.setHideSensitiveBalances(hidden)
                container.reminderScheduler.enqueueImmediateSync()
            },
            onTogglePrivacyMode = { enabled ->
                lockManager.setPrivacyModeEnabled(enabled)
                container.reminderScheduler.enqueueImmediateSync()
            },
            onToggleAlwaysMaskWidgetAmounts = { alwaysMask ->
                lockManager.setAlwaysMaskWidgetAmounts(alwaysMask)
            },
            onLockNow = {
                showSecuritySettings = false
                showSettingsHub = false
                lockManager.lockNow()
            },
            onOpenNotificationsSettings = { showNotificationSettings = true }
        )
        return
    }

    val navController = rememberNavController()

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSecondaryRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    var pendingOpenCategoriesFromSettings by rememberSaveable { mutableStateOf(false) }
    var pendingPostSettingsRoute by rememberSaveable { mutableStateOf<String?>(null) }

    if (com.diniy.duit.devcenter.DeveloperCenterEntryPoint.isAvailable && showDeveloperCenter) {
        com.diniy.duit.devcenter.DeveloperCenterEntryPoint.DeveloperCenterHost(
            container = container,
            isAppLockEnabled = appLockState.isAppLockEnabled,
            onBack = { showDeveloperCenter = false }
        )
        return
    }

    if (showSettingsHub) {
        SettingsHubContainerScreen(
            uiState = settingsState,
            route = settingsHubRoute,
            onNavigateRoute = { next ->
                val exitDirectToApp = (financialHubFromHome && settingsHubRoute == SettingsHubRoute.FINANCIAL_HUB && next == SettingsHubRoute.HUB) ||
                    (settingsHubDirectReturn && settingsHubRoute == SettingsHubRoute.AUTO_BACKUP && next == SettingsHubRoute.HUB)
                if (exitDirectToApp) {
                    financialHubFromHome = false
                    settingsHubDirectReturn = false
                    settingsHubRoute = SettingsHubRoute.HUB
                    showSettingsHub = false
                } else {
                    settingsHubRoute = next
                }
            },
            onBackToApp = {
                financialHubFromHome = false
                settingsHubDirectReturn = false
                settingsHubRoute = SettingsHubRoute.HUB
                showSettingsHub = false
            },
            onOpenNotifications = { showNotificationSettings = true },
            onOpenNotificationCentre = { showNotificationCentre = true },
            onOpenSecurity = { showSecuritySettings = true },
            onOpenSalaryCycles = {
                showSettingsHub = false
                financialHubFromHome = false
                settingsHubDirectReturn = false
                requestedPlanningTab = PlanningSectionTab.GOALS
                pendingPostSettingsRoute = DuitRoute.PLANNING
            },
            onOpenCategories = {
                showSettingsHub = false
                financialHubFromHome = false
                settingsHubDirectReturn = false
                pendingOpenCategoriesFromSettings = true
                pendingPostSettingsRoute = DuitRoute.ACTIVITY
            },
            onVerifyPin = lockManager::verifyCurrentPin,
            viewModel = settingsViewModel,
            onReplayTour = { showReplayTour = true },
            onPreviewFullOnboarding = if (com.diniy.duit.BuildConfig.QA_ONBOARDING_PREVIEW) {
                {
                    showSettingsHub = false
                    qaPreviewTourFromSetup = false
                    qaOnboardingPreviewStage = OnboardingStage.TOUR
                }
            } else {
                null
            },
            hasOsNotificationPermission = notificationState.hasOsPermission,
            onPermissionUpdated = notificationViewModel::refreshPermissionAndSync,
            onOpenDeveloperCenter = { showDeveloperCenter = true }
        )
        return
    }

    fun resolvePlanningTab(link: NotificationDeepLink): PlanningSectionTab = when (link) {
        NotificationDeepLink.PLANNING_COMMITMENTS,
        NotificationDeepLink.PLANNING_PAYLATER,
        NotificationDeepLink.PLANNING_DEBTS -> PlanningSectionTab.COMMITMENTS
        NotificationDeepLink.PLANNING_BUDGETS -> PlanningSectionTab.BUDGETS
        NotificationDeepLink.PLANNING_GOALS,
        NotificationDeepLink.PLANNING_SALARY,
        NotificationDeepLink.PLANNING_COMMISSIONS,
        NotificationDeepLink.HOME,
        NotificationDeepLink.ACTIVITY,
        NotificationDeepLink.HOME_ADD_TRANSACTION,
        NotificationDeepLink.INSIGHTS,
        NotificationDeepLink.CALENDAR -> PlanningSectionTab.GOALS
    }



    val receiptVaultViewModel = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
        viewModel<com.diniy.duit.feature.receipts.ReceiptVaultViewModel>(
            factory = com.diniy.duit.feature.receipts.ReceiptVaultViewModel.factory(
                receiptRepository = container.receiptRepository,
                transactionRepository = container.transactionRepository,
                categoryRepository = container.categoryRepository,
                previewModeController = container.previewModeController
            )
        )
    } else null
    val receiptVaultState = receiptVaultViewModel?.uiState?.collectAsStateWithLifecycle()?.value

    val taxPocketBinding = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
        val taxViewModel: com.diniy.duit.feature.tax.TaxReliefViewModel = viewModel(
            factory = com.diniy.duit.feature.tax.TaxReliefViewModel.factory(
                taxReliefRepository = container.taxReliefRepository,
                receiptRepository = container.receiptRepository,
                previewModeController = container.previewModeController
            )
        )
        val taxState by taxViewModel.uiState.collectAsStateWithLifecycle()
        com.diniy.duit.feature.tax.TaxPocketBinding(
            state = taxState,
            onSelectYear = taxViewModel::selectYear,
            onSaveEntry = taxViewModel::saveEntry,
            onUpdateStatus = taxViewModel::updateStatus,
            onDeleteEntry = taxViewModel::deleteEntry
        )
    } else null

    if (showTaxPocket && taxPocketBinding != null) {
        com.diniy.duit.feature.tax.MyTaxPocketScreen(
            binding = taxPocketBinding,
            onClose = { showTaxPocket = false }
        )
        return
    }

    val subTool = walletsSubTool
    if (subTool != null) {
        com.diniy.duit.feature.hub.FinancialHubScreen(
            onBack = { walletsSubTool = null },
            initialTool = subTool
        )
        return
    }

    if (showCalendar) {
        val calendarViewModel: com.diniy.duit.feature.calendar.CalendarViewModel = viewModel(
            factory = com.diniy.duit.feature.calendar.CalendarViewModel.factory(
                transactionRepository = container.transactionRepository,
                planningRepository = container.planningRepository,
                savingsRepository = container.savingsRepository,
                previewModeController = container.previewModeController,
                obligationRepository = container.obligationRepository
            )
        )
        val calendarState by calendarViewModel.uiState.collectAsStateWithLifecycle()
        // A Money Reminder tap while the Calendar is already open just moves to that date.
        LaunchedEffect(pendingDeepLink) {
            if (pendingDeepLink == NotificationDeepLink.CALENDAR) {
                container.setPendingDeepLink(null)
                calendarFocusDay = container.pendingCalendarEpochDay.also { container.pendingCalendarEpochDay = null }
            }
        }
        LaunchedEffect(calendarFocusDay) {
            calendarFocusDay?.let { calendarViewModel.selectDay(it); calendarFocusDay = null }
        }
        com.diniy.duit.feature.calendar.CalendarScreen(
            uiState = calendarState,
            onBack = { showCalendar = false },
            onPreviousMonth = calendarViewModel::previousMonth,
            onNextMonth = calendarViewModel::nextMonth,
            onToday = calendarViewModel::goToToday,
            onSelectDay = calendarViewModel::selectDay,
            onRetry = calendarViewModel::retry,
            onSaveReminder = calendarViewModel::saveReminder,
            onDeleteReminder = calendarViewModel::deleteReminder
        )
        return
    }

    if (updatesReady && onboardingStage == OnboardingStage.DONE) EditionUpdatePrompt()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DuitRoute.HOME

    LaunchedEffect(pendingPostSettingsRoute, backStackEntry) {
        val targetRoute = pendingPostSettingsRoute ?: return@LaunchedEffect
        if (backStackEntry == null) return@LaunchedEffect
        pendingPostSettingsRoute = null
        navigateToRoute(targetRoute)
    }

    // Consume OS or in-app notification deep links strictly after passing App Lock and once NavHost graph is attached
    LaunchedEffect(pendingDeepLink, backStackEntry) {
        val target = pendingDeepLink ?: return@LaunchedEffect
        if (backStackEntry == null) return@LaunchedEffect
        if (target.planningTabKey.isEmpty()) return@LaunchedEffect // handled by the effect below
        container.setPendingDeepLink(null)
        requestedPlanningTab = resolvePlanningTab(target)
        navController.navigate(DuitRoute.PLANNING) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val reducedMotion = rememberReducedMotionEnabled()

    // Shared transaction / category / wallet modal state
    var showTransactionEditor by rememberSaveable { mutableStateOf(false) }
    var showQuickAddSheet by rememberSaveable { mutableStateOf(false) }
    // Home/Insights notification taps; runs only after App Lock, like the planning links above.
    LaunchedEffect(pendingDeepLink, backStackEntry) {
        val target = pendingDeepLink?.takeIf { it.planningTabKey.isEmpty() } ?: return@LaunchedEffect
        if (backStackEntry == null) return@LaunchedEffect
        container.setPendingDeepLink(null)
        if (target == NotificationDeepLink.CALENDAR) {
            calendarFocusDay = container.pendingCalendarEpochDay.also { container.pendingCalendarEpochDay = null }
            showCalendar = true
            return@LaunchedEffect
        }
        val route = when (target) {
            NotificationDeepLink.INSIGHTS -> DuitRoute.INSIGHTS
            NotificationDeepLink.ACTIVITY -> DuitRoute.ACTIVITY
            else -> DuitRoute.HOME
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        if (target == NotificationDeepLink.HOME_ADD_TRANSACTION) showQuickAddSheet = true
    }
    var editorInitialType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }

    var inspectedTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailDeleteError by rememberSaveable { mutableStateOf<String?>(null) }

    var showCategorySheet by rememberSaveable { mutableStateOf(false) }
    var categoryInitialType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }

    LaunchedEffect(pendingOpenCategoriesFromSettings) {
        if (pendingOpenCategoriesFromSettings) {
            pendingOpenCategoriesFromSettings = false
            categoryInitialType = TransactionType.EXPENSE
            showCategorySheet = true
        }
    }

    var inspectedWalletId by rememberSaveable { mutableStateOf<Long?>(null) }
    var walletActionError by rememberSaveable { mutableStateOf<String?>(null) }
    var editingWalletId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(currentRoute, onboardingStage) {
        if (onboardingStage == OnboardingStage.DONE) {
            val feature = when (currentRoute) {
                DuitRoute.HOME -> com.diniy.duit.analytics.AnalyticsFeature.HOME
                DuitRoute.WALLETS -> com.diniy.duit.analytics.AnalyticsFeature.WALLETS
                DuitRoute.ACTIVITY -> com.diniy.duit.analytics.AnalyticsFeature.TRANSACTIONS
                DuitRoute.PLANNING -> com.diniy.duit.analytics.AnalyticsFeature.PLANNING
                DuitRoute.INSIGHTS -> com.diniy.duit.analytics.AnalyticsFeature.INSIGHTS
                else -> null
            }
            if (feature != null) com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(feature)
        }
    }
    LaunchedEffect(showCalendar) {
        if (showCalendar) com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.MONEY_CALENDAR)
    }
    LaunchedEffect(showReceiptVault) {
        if (showReceiptVault) com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.RECEIPT_VAULT)
    }
    LaunchedEffect(showTaxPocket) {
        if (showTaxPocket) com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.MY_TAX_POCKET)
    }
    LaunchedEffect(showNotificationSettings, showNotificationCentre) {
        if (showNotificationSettings || showNotificationCentre) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.MONEY_REMINDERS)
        }
    }
    LaunchedEffect(inspectedWalletId) {
        if (inspectedWalletId != null) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.WALLETS)
        }
    }
    LaunchedEffect(showTransactionEditor, inspectedTransactionId) {
        if (showTransactionEditor || inspectedTransactionId != null) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.TRANSACTIONS)
        }
    }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(
            walletRepository = container.walletRepository,
            transactionRepository = container.transactionRepository,
            planningRepository = container.planningRepository,
            commissionRepository = container.commissionRepository,
            savingsRepository = container.savingsRepository,
            obligationRepository = container.obligationRepository,
            preferencesRepository = container.userPreferencesRepository,
            previewModeController = container.previewModeController,
            budgetRepository = container.budgetRepository,
            categoryRepository = container.categoryRepository,
            cardRepository = container.cardRepository,
            automationRepository = container.automationRepository
        )
    )
    val activityViewModel: ActivityViewModel = viewModel(
        factory = ActivityViewModel.factory(
            transactionRepository = container.transactionRepository,
            walletRepository = container.walletRepository,
            categoryRepository = container.categoryRepository,
            planningRepository = container.planningRepository,
            previewModeController = container.previewModeController,
            cardRepository = container.cardRepository,
            userPreferencesRepository = container.userPreferencesRepository,
            automationRepository = container.automationRepository
        )
    )
    val planningViewModel: PlanningViewModel = viewModel(
        factory = PlanningViewModel.factory(
            planningRepository = container.planningRepository,
            commissionRepository = container.commissionRepository,
            savingsRepository = container.savingsRepository,
            budgetRepository = container.budgetRepository,
            categoryRepository = container.categoryRepository,
            obligationRepository = container.obligationRepository,
            transactionRepository = container.transactionRepository,
            walletRepository = container.walletRepository,
            previewModeController = container.previewModeController,
            userPreferencesRepository = container.userPreferencesRepository
        )
    )
    val insightsViewModel: InsightsViewModel = viewModel(
        factory = InsightsViewModel.factory(
            walletRepository = container.walletRepository,
            transactionRepository = container.transactionRepository,
            planningRepository = container.planningRepository,
            commissionRepository = container.commissionRepository,
            savingsRepository = container.savingsRepository,
            budgetRepository = container.budgetRepository,
            categoryRepository = container.categoryRepository,
            obligationRepository = container.obligationRepository,
            previewModeController = container.previewModeController
        )
    )

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val activityState by activityViewModel.uiState.collectAsStateWithLifecycle()
    val planningState by planningViewModel.uiState.collectAsStateWithLifecycle()
    val insightsState by insightsViewModel.uiState.collectAsStateWithLifecycle()

    val navItems = listOf(
        PrismaticNavItem(
            route = DuitRoute.HOME,
            label = stringResource(R.string.nav_home),
            iconRes = R.drawable.ic_solar_home,
            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_home_dashboard)
        ),
        PrismaticNavItem(
            route = DuitRoute.WALLETS,
            label = stringResource(R.string.nav_wallets),
            iconRes = R.drawable.ic_solar_wallet,
            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_wallets_cards)
        ),
        PrismaticNavItem(
            route = DuitRoute.ACTIVITY,
            label = stringResource(R.string.nav_activity),
            iconRes = R.drawable.ic_solar_activity,
            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_activity_ledger)
        ),
        PrismaticNavItem(
            route = DuitRoute.EXPLORE,
            label = stringResource(R.string.nav_explore),
            iconRes = R.drawable.ic_solar_explore,
            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ex_all_tools_subtitle)
        )
    )
    val barSelectedRoute = if (currentRoute == DuitRoute.PLANNING || currentRoute == DuitRoute.INSIGHTS) {
        DuitRoute.EXPLORE
    } else {
        currentRoute
    }

    val openNewTransaction: (TransactionType) -> Unit = { type ->
        editingTransactionId = null
        editorInitialType = type
        showTransactionEditor = true
    }

    // Consume Home Screen Widget deep links strictly after App Lock authentication & NavHost graph attachment.
    LaunchedEffect(pendingWidgetDeepLink, backStackEntry) {
        val target = pendingWidgetDeepLink ?: return@LaunchedEffect
        if (backStackEntry == null) return@LaunchedEffect
        container.setPendingWidgetDeepLink(null)
        com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.WIDGETS)
        when (target) {
            WidgetDeepLink.HOME -> navigateToRoute(DuitRoute.HOME)
            WidgetDeepLink.ACTIVITY -> navigateToRoute(DuitRoute.ACTIVITY)
            WidgetDeepLink.PLANNING_COMMITMENTS -> {
                requestedPlanningTab = PlanningSectionTab.COMMITMENTS
                navigateToRoute(DuitRoute.PLANNING)
            }
            WidgetDeepLink.PLANNING_GOALS -> {
                requestedPlanningTab = PlanningSectionTab.GOALS
                navigateToRoute(DuitRoute.PLANNING)
            }
            WidgetDeepLink.PLANNING_BUDGETS_LINK -> {
                requestedPlanningTab = PlanningSectionTab.BUDGETS
                navigateToRoute(DuitRoute.PLANNING)
            }
            WidgetDeepLink.INSIGHTS -> navigateToRoute(DuitRoute.INSIGHTS)
            WidgetDeepLink.QUICK_ADD_EXPENSE,
            WidgetDeepLink.QUICK_ADD_INCOME,
            WidgetDeepLink.QUICK_ADD_TRANSFER -> {
                navigateToRoute(DuitRoute.HOME)
                target.toQuickAddTransactionType()?.let(openNewTransaction)
            }
        }
    }

    val openTransactionDetail: (FinanceTransaction) -> Unit = { tx ->
        detailDeleteError = null
        inspectedTransactionId = tx.id
    }
    val visualTheme = com.diniy.duit.core.ui.theme.LocalVisualTheme.current
    val quickAddCommissionCallback: (() -> Unit)? = if (homeState.appSettings.commissionFeatureEnabled) {
        {
            requestCommissionSection = true
            navigateToRoute(DuitRoute.PLANNING)
        }
    } else {
        null
    }
    val quickAddCategoriesCallback: () -> Unit = {
        categoryInitialType = TransactionType.EXPENSE
        showCategorySheet = true
    }

    PrismaticBackground(
        modifier = modifier.semantics { testTagsAsResourceId = true }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp
            val layoutDirection = LocalLayoutDirection.current
            val enableLiquidChrome = !useNavigationRail &&
                visualTheme == com.diniy.duit.domain.model.VisualTheme.LIQUID_GLASS
            val glassBackdropState = if (enableLiquidChrome) {
                com.diniy.duit.core.ui.glass.rememberLiquidGlassBackdropState(
                    initialQualityMode = com.diniy.duit.core.ui.glass.LiquidGlassCapabilities.qualityModeFor(glassIntensity)
                ).also { state ->
                    androidx.compose.runtime.SideEffect {
                        val targetMode = com.diniy.duit.core.ui.glass.LiquidGlassCapabilities.qualityModeFor(glassIntensity)
                        if (state.qualityMode != targetMode) {
                            state.qualityMode = targetMode
                        }
                    }
                }
            } else {
                null
            }
            val fabScrollConnection = remember(glassBackdropState, coroutineScope) {
                if (glassBackdropState == null) {
                    null
                } else {
                    var idleJob: kotlinx.coroutines.Job? = null
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (kotlin.math.abs(available.y) > 1.5f) {
                                if (!glassBackdropState.isScrolling) {
                                    glassBackdropState.isScrolling = true
                                }
                                idleJob?.cancel()
                                idleJob = coroutineScope.launch {
                                    kotlinx.coroutines.delay(140L)
                                    glassBackdropState.isScrolling = false
                                }
                            }
                            return Offset.Zero
                        }
                    }
                }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                com.diniy.duit.core.ui.glass.LocalLiquidGlassBackdrop provides glassBackdropState
            ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavigationRail) {
                        PrismaticFloatingBottomBar(
                            items = navItems,
                            currentRoute = barSelectedRoute,
                            onSelect = { navigateToRoute(it.route) },
                            // Dock Quick Add beside the floating 4-tab capsule so it never covers
                            // bottom-right card CTAs such as Add Funds or row amounts.
                            onQuickAddClick = null,
                            onTrailingQuickAddClick = if (!WindowInsets.isImeVisible) {
                                { showQuickAddSheet = true }
                            } else {
                                null
                            }
                        )
                    }
                }
            ) { innerPadding ->
                val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
                // Generous bottom clearance so the last scrollable card & CTA scroll completely
                // above the floating bottom dock & FAB without ever being obscured.
                val extraDockBreathing = if (useNavigationRail) 20.dp else 44.dp
                val baseBottom = innerPadding.calculateBottomPadding() + extraDockBreathing
                val screenPadding = PaddingValues(
                    start = if (useNavigationRail) 12.dp else innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    bottom = maxOf(baseBottom, imeBottom + 16.dp)
                )

                Row(
                    modifier = if (glassBackdropState != null) {
                        Modifier
                            .fillMaxSize()
                            .liquidGlassBackdropSource(glassBackdropState)
                            .background(com.diniy.duit.core.ui.theme.SpatialTheme.colors.appBackground)
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
                    if (useNavigationRail) {
                        PrismaticNavigationRail(
                            items = navItems,
                            currentRoute = barSelectedRoute,
                            onSelect = { navigateToRoute(it.route) },
                            onQuickAddClick = { showQuickAddSheet = true }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .then(
                                if (fabScrollConnection != null) {
                                    Modifier.nestedScroll(fabScrollConnection)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        // Phase 11K: NavHost still owns the route and back stack (Back, deep links,
                        // tab requests); it renders nothing itself.
                        NavHost(
                            navController = navController,
                            startDestination = DuitRoute.HOME,
                            enterTransition = { EnterTransition.None },
                            exitTransition = { ExitTransition.None },
                            popEnterTransition = { EnterTransition.None },
                            popExitTransition = { ExitTransition.None },
                            modifier = Modifier.size(0.dp)
                        ) {
                            composable(DuitRoute.HOME) {}
                            composable(DuitRoute.WALLETS) {}
                            composable(DuitRoute.ACTIVITY) {}
                            composable(DuitRoute.EXPLORE) {}
                            composable(DuitRoute.PLANNING) {}
                            composable(DuitRoute.INSIGHTS) {}
                        }

                        // Keep-alive tabs: each tab composes once on first visit and then stays in
                        // memory, so switching tabs no longer re-composes a whole screen (that was the
                        // measured one-frame hitch). Hidden tabs are invisible, untouchable and hidden
                        // from TalkBack.
                        val visitedTabs = remember { mutableStateListOf<String>() }
                        if (currentRoute !in visitedTabs) visitedTabs.add(currentRoute)
                        var previousRoute by remember { mutableStateOf(currentRoute) }
                        var transitionDir by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                        LaunchedEffect(currentRoute) {
                            if (currentRoute != previousRoute) {
                                transitionDir = tabDirection(previousRoute, currentRoute)
                                previousRoute = currentRoute
                            }
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            listOf(
                                DuitRoute.HOME,
                                DuitRoute.WALLETS,
                                DuitRoute.ACTIVITY,
                                DuitRoute.EXPLORE,
                                DuitRoute.PLANNING,
                                DuitRoute.INSIGHTS
                            ).forEach { tab ->
                                if (tab in visitedTabs) {
                                    key(tab) {
                                        val selected = tab == currentRoute
                                        val tabProgressState = animateFloatAsState(
                                            targetValue = if (selected) 1f else 0f,
                                            animationSpec = com.diniy.duit.core.ui.motion.DuitMotion.cardSpring(),
                                            label = "tab_progress"
                                        )
                                        val slidePx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .zIndex(if (selected) 1f else 0f)
                                                .graphicsLayer {
                                                    val tabProgress = tabProgressState.value
                                                    alpha = tabProgress.coerceIn(0f, 1f)
                                                    if (!reducedMotion && transitionDir != 0 && tabProgress < 0.999f) {
                                                        val offset = (1f - tabProgress.coerceIn(0f, 1.05f)) * slidePx * transitionDir
                                                        translationX = if (selected) offset else -offset
                                                    } else {
                                                        translationX = 0f
                                                    }
                                                }
                                                .drawWithContent {
                                                    if (tabProgressState.value > 0.001f) {
                                                        drawContent()
                                                    }
                                                }
                                                .then(
                                                    if (selected) {
                                                        Modifier
                                                    } else {
                                                        Modifier
                                                            .clearAndSetSemantics { }
                                                            .pointerInput(Unit) {
                                                                awaitPointerEventScope {
                                                                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                                                                }
                                                            }
                                                    }
                                                )
                                        ) {
                                            val tabIsActive = selected &&
                                                !showSettingsHub &&
                                                !showCalendar &&
                                                !showReceiptVault &&
                                                !showTaxPocket &&
                                                walletsSubTool == null &&
                                                !showNotificationSettings &&
                                                !showSecuritySettings &&
                                                !showNotificationCentre &&
                                                !showDeveloperCenter
                                            androidx.compose.runtime.CompositionLocalProvider(
                                                com.diniy.duit.core.ui.state.LocalIsTabActive provides tabIsActive
                                            ) {
                                                when (tab) {
                                                DuitRoute.HOME -> {
                                HomeScreen(
                                    uiState = homeState,
                                    contentPadding = screenPadding,
                                    onSelectTheme = homeViewModel::setThemeMode,
                                    onToggleSamplePreview = homeViewModel::setSamplePreview,
                                    onAddWallet = homeViewModel::addWallet,
                                    onSelectWallet = { wallet ->
                                        walletActionError = null
                                        inspectedWalletId = wallet.id
                                    },
                                    onOpenTransactionEditor = openNewTransaction,
                                    onDismissError = homeViewModel::dismissError,
                                    onOpenCommissionCalculator = {
                                        requestCommissionSection = true
                                        openSecondaryRoute(DuitRoute.PLANNING)
                                    },
                                    onOpenSavingsGoals = {
                                        requestedPlanningTab = PlanningSectionTab.GOALS
                                        openSecondaryRoute(DuitRoute.PLANNING)
                                    },
                                    onOpenCommitments = {
                                        requestedPlanningTab = PlanningSectionTab.COMMITMENTS
                                        openSecondaryRoute(DuitRoute.PLANNING)
                                    },
                                    onOpenActivity = { navigateToRoute(DuitRoute.ACTIVITY) },
                                    onSelectTransaction = openTransactionDetail,
                                    onOpenSecuritySettings = { showSecuritySettings = true },
                                    onOpenSettingsHub = {
                                        settingsHubDirectReturn = false
                                        financialHubFromHome = false
                                        settingsHubRoute = SettingsHubRoute.HUB
                                        settingsViewModel.refreshStorageSummary()
                                        showSettingsHub = true
                                    },
                                    onToggleBalanceVisibility = {
                                        coroutineScope.launch {
                                            lockManager.toggleBalanceVisibilityFromHome()
                                            container.reminderScheduler.enqueueImmediateSync()
                                        }
                                    },
                                    unreadNotificationCount = notificationState.unreadCount,
                                    onOpenNotifications = { showNotificationCentre = true },
                                    // Smart Money Calendar: public edition only, like the other v1.1+ features.
                                    onOpenCalendar = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) ({ showCalendar = true }) else null,
                                    onOpenFinancialHub = { navigateToRoute(DuitRoute.EXPLORE) },
                                    onSetDefaultCard = settingsViewModel::setDefaultCardId,
                                    onReorderCards = settingsViewModel::setCardOrderIds,
                                    onOpenWallets = { navigateToRoute(DuitRoute.WALLETS) },
                                    onOpenCardsManager = { walletsSubTool = com.diniy.duit.feature.hub.HubTool.CARDS },
                                    onOpenBudgets = {
                                        requestedPlanningTab = PlanningSectionTab.BUDGETS
                                        openSecondaryRoute(DuitRoute.PLANNING)
                                    },
                                    onOpenAutomation = { walletsSubTool = com.diniy.duit.feature.hub.HubTool.AUTOMATION },
                                    onOpenBackup = {
                                        settingsHubDirectReturn = true
                                        settingsHubRoute = SettingsHubRoute.AUTO_BACKUP
                                        settingsViewModel.refreshStorageSummary()
                                        showSettingsHub = true
                                    },
                                    onDismissGettingStarted = homeViewModel::dismissGettingStarted
                                )
                            
                                                }
                                                DuitRoute.WALLETS -> {
                                com.diniy.duit.feature.wallets.WalletsAndCardsScreen(
                                    uiState = homeState,
                                    contentPadding = screenPadding,
                                    onAddWallet = homeViewModel::addWallet,
                                    onSelectWallet = { wallet ->
                                        walletActionError = null
                                        inspectedWalletId = wallet.id
                                    },
                                    onTransfer = { openNewTransaction(TransactionType.TRANSFER) },
                                    onOpenCardsManager = { walletsSubTool = com.diniy.duit.feature.hub.HubTool.CARDS },
                                    onOpenWealth = { walletsSubTool = com.diniy.duit.feature.hub.HubTool.NET_WORTH },
                                    onSetDefaultCard = settingsViewModel::setDefaultCardId,
                                    onReorderCards = settingsViewModel::setCardOrderIds,
                                    onExitPreview = { homeViewModel.setSamplePreview(false) }
                                )
                                                }
                                                DuitRoute.EXPLORE -> {
                                com.diniy.duit.feature.hub.FinancialHubScreen(
                                    onBack = null,
                                    contentPadding = screenPadding,
                                    favorites = homeState.appSettings.favoriteHubTools,
                                    onToggleFavorite = settingsViewModel::toggleFavoriteHubTool,
                                    activeSpace = homeState.appSettings.activeFinancialSpace,
                                    onSelectSpace = settingsViewModel::setActiveFinancialSpace,
                                    callbacks = com.diniy.duit.feature.hub.ExploreCallbacks(
                                        onOpenBudgets = {
                                            requestedPlanningTab = PlanningSectionTab.BUDGETS
                                            openSecondaryRoute(DuitRoute.PLANNING)
                                        },
                                        onOpenSavings = {
                                            requestedPlanningTab = PlanningSectionTab.GOALS
                                            openSecondaryRoute(DuitRoute.PLANNING)
                                        },
                                        onOpenCommitments = {
                                            requestedPlanningTab = PlanningSectionTab.COMMITMENTS
                                            openSecondaryRoute(DuitRoute.PLANNING)
                                        },
                                        onOpenInsights = { openSecondaryRoute(DuitRoute.INSIGHTS) },
                                        onOpenReceiptVault = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) ({
                                            receiptDraftTxId = null
                                            showReceiptVault = true
                                        }) else null,
                                        onOpenTaxPocket = if (taxPocketBinding != null) ({ showTaxPocket = true }) else null,
                                        onOpenCalendar = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) ({ showCalendar = true }) else null,
                                        onOpenWallets = { navigateToRoute(DuitRoute.WALLETS) }
                                    )
                                )
                                                }
                                                DuitRoute.ACTIVITY -> {
                                ActivityScreen(
                                    uiState = activityState,
                                    contentPadding = screenPadding,
                                    onSelectFilter = activityViewModel::selectFilter,
                                    onSearchQueryChange = activityViewModel::updateSearchQuery,
                                    onExtraFiltersChange = activityViewModel::updateExtraFilters,
                                    onOpenNewTransaction = openNewTransaction,
                                    onSelectTransaction = openTransactionDetail,
                                    onOpenCategories = {
                                        categoryInitialType = TransactionType.EXPENSE
                                        showCategorySheet = true
                                    },
                                    onOpenReceiptVault = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) ({
                                        receiptDraftTxId = null
                                        showReceiptVault = true
                                    }) else null,
                                    onOpenAutomation = { walletsSubTool = com.diniy.duit.feature.hub.HubTool.AUTOMATION },
                                    onEnablePreview = activityViewModel::enableSamplePreview,
                                    onExitPreview = activityViewModel::exitSamplePreview,
                                    onDismissError = activityViewModel::dismissError
                                )
                            
                                                }
                                                DuitRoute.PLANNING -> {
                                // Savings Challenges: public edition only, like the other v1.2 features.
                                val challengesBinding = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
                                    val challengesViewModel: com.diniy.duit.feature.savings.challenges.SavingsChallengesViewModel = viewModel(
                                        factory = com.diniy.duit.feature.savings.challenges.SavingsChallengesViewModel.factory(container.savingsRepository)
                                    )
                                    val challengesState by challengesViewModel.uiState.collectAsStateWithLifecycle()
                                    com.diniy.duit.feature.savings.challenges.SavingsChallengesBinding(
                                        state = challengesState,
                                        safeToSpendSen = homeState.summary.safeToSpendSen,
                                        onSave = challengesViewModel::save,
                                        onSetPaused = challengesViewModel::setPaused,
                                        onSetSkipped = challengesViewModel::setSkipped,
                                        onDelete = challengesViewModel::delete,
                                        onRetry = challengesViewModel::retry
                                    )
                                } else null
                                PlanningScreen(
                                    challenges = challengesBinding,
                                    taxPocket = taxPocketBinding,
                                    commissionEnabled = homeState.appSettings.commissionFeatureEnabled,
                                    uiState = planningState,
                                    contentPadding = screenPadding,
                                    onShiftMonth = planningViewModel::shiftMonth,
                                    onOpenFinancialPreferences = {
                                        settingsHubRoute = SettingsHubRoute.FINANCIAL
                                        settingsViewModel.refreshStorageSummary()
                                        showSettingsHub = true
                                    },
                                    onSelectPeriodMode = planningViewModel::selectPeriodMode,
                                    onSaveSalaryCycle = planningViewModel::saveSalaryCycle,
                                    onDeleteSalaryCycle = planningViewModel::deleteSalaryCycle,
                                    onSaveDailySales = planningViewModel::saveDailySalesRecord,
                                    onDeleteDailySales = planningViewModel::deleteDailySalesRecord,
                                    onSaveRuleVersion = planningViewModel::saveCommissionRuleVersion,
                                    onCreateSource = planningViewModel::createCommissionSource,
                                    onRenameSource = planningViewModel::renameCommissionSource,
                                    onToggleArchiveSource = planningViewModel::setCommissionSourceArchived,
                                    onSaveCommission = planningViewModel::saveCommissionRecord,
                                    onDeleteCommission = planningViewModel::deleteCommissionRecord,
                                    onRecordPayment = planningViewModel::recordCommissionPayment,
                                    onDeletePayment = planningViewModel::deleteCommissionPayment,
                                    onSaveSavingsGoal = planningViewModel::saveSavingsGoal,
                                    onCompleteSavingsGoal = planningViewModel::completeSavingsGoal,
                                    onArchiveSavingsGoal = planningViewModel::archiveSavingsGoal,
                                    onDeleteSavingsGoal = planningViewModel::deleteSavingsGoal,
                                    onAllocateToGoal = planningViewModel::allocateToGoal,
                                    onTransferToProtectedAndAllocate = planningViewModel::transferToProtectedWalletAndAllocate,
                                    onWithdrawFromGoal = planningViewModel::withdrawFromGoal,
                                    onTransferGoalToSpending = planningViewModel::transferFromGoalToSpendingWallet,
                                    onReassignGoalAllocation = planningViewModel::reassignGoalAllocation,
                                    onSelectBudgetPeriodType = planningViewModel::selectBudgetPeriodType,
                                    onShiftBudgetPeriod = planningViewModel::shiftBudgetPeriod,
                                    onSaveBudget = planningViewModel::saveBudget,
                                    onSetBudgetArchived = planningViewModel::setBudgetArchived,
                                    onDeleteBudget = planningViewModel::deleteBudget,
                                    onCopyPreviousMonthBudgets = planningViewModel::copyPreviousMonthBudgets,
                                    onSaveCommitmentDetail = planningViewModel::saveCommitmentDetail,
                                    onSetCommitmentArchived = planningViewModel::setCommitmentArchived,
                                    onDeleteCommitment = planningViewModel::deleteCommitment,
                                    onRecordCommitmentPayment = planningViewModel::recordCommitmentPayment,
                                    onOpenNextCommitmentOccurrence = planningViewModel::openNextRecurringOccurrence,
                                    onSavePayLaterPlan = planningViewModel::savePayLaterPlan,
                                    onSetPayLaterArchived = planningViewModel::setPayLaterArchived,
                                    onDeletePayLaterPlan = planningViewModel::deletePayLaterPlan,
                                    onRecordPayLaterPayment = planningViewModel::recordPayLaterPayment,
                                    onSaveDebt = planningViewModel::saveDebt,
                                    onSetDebtArchived = planningViewModel::setDebtArchived,
                                    onDeleteDebt = planningViewModel::deleteDebt,
                                    onRecordDebtSettlement = planningViewModel::recordDebtSettlement,
                                    onOpenCategories = {
                                        categoryInitialType = TransactionType.EXPENSE
                                        showCategorySheet = true
                                    },
                                    onEnablePreview = planningViewModel::enableSamplePreview,
                                    onExitPreview = planningViewModel::exitSamplePreview,
                                    onDismissError = planningViewModel::dismissError,
                                    requestedSectionTab = requestedPlanningTab,
                                    onConsumeRequestedSectionTab = { requestedPlanningTab = null },
                                    requestCommissionSection = requestCommissionSection,
                                    onConsumeCommissionSection = { requestCommissionSection = false },
                                    onBack = {
                                        if (!navController.popBackStack()) navigateToRoute(DuitRoute.EXPLORE)
                                    }
                                )
                            
                                                }
                                                DuitRoute.INSIGHTS -> {
                                // Money Personality: public edition only, offline and read-only.
                                val personalityBinding = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
                                    val personalityViewModel: com.diniy.duit.feature.personality.MoneyPersonalityViewModel = viewModel(
                                        factory = com.diniy.duit.feature.personality.MoneyPersonalityViewModel.factory(
                                            transactionRepository = container.transactionRepository,
                                            categoryRepository = container.categoryRepository,
                                            savingsRepository = container.savingsRepository,
                                            budgetRepository = container.budgetRepository,
                                            planningRepository = container.planningRepository,
                                            obligationRepository = container.obligationRepository,
                                            previewModeController = container.previewModeController
                                        )
                                    )
                                    val personalityState by personalityViewModel.uiState.collectAsStateWithLifecycle()
                                    com.diniy.duit.feature.personality.MoneyPersonalityBinding(
                                        state = personalityState,
                                        onPreviousMonth = personalityViewModel::previousMonth,
                                        onNextMonth = personalityViewModel::nextMonth,
                                        onRetry = personalityViewModel::retry
                                    )
                                } else null
                                val littleWinsBinding = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) {
                                    val littleWinsViewModel: com.diniy.duit.feature.wins.LittleWinsViewModel = viewModel(
                                        factory = com.diniy.duit.feature.wins.LittleWinsViewModel.factory(
                                            savingsRepository = container.savingsRepository,
                                            budgetRepository = container.budgetRepository,
                                            transactionRepository = container.transactionRepository,
                                            categoryRepository = container.categoryRepository,
                                            planningRepository = container.planningRepository,
                                            obligationRepository = container.obligationRepository,
                                            milestoneRepository = container.milestoneRepository,
                                            previewModeController = container.previewModeController
                                        )
                                    )
                                    val littleWinsState by littleWinsViewModel.uiState.collectAsStateWithLifecycle()
                                    com.diniy.duit.feature.wins.LittleWinsBinding(
                                        state = littleWinsState,
                                        onSelectCategory = littleWinsViewModel::selectCategory,
                                        onMarkCelebrated = littleWinsViewModel::markCelebrated
                                    )
                                } else null
                                InsightsScreen(
                                    personality = personalityBinding,
                                    littleWins = littleWinsBinding,
                                    commissionEnabled = homeState.appSettings.commissionFeatureEnabled,
                                    uiState = insightsState,
                                    contentPadding = screenPadding,
                                    onShiftMonth = insightsViewModel::shiftMonth,
                                    onSelectPeriodPreset = insightsViewModel::selectPeriodPreset,
                                    onSetCustomDateRange = insightsViewModel::setCustomDateRange,
                                    onSelectTrendHorizon = insightsViewModel::selectTrendHorizon,
                                    onInspectCategory = insightsViewModel::openCategoryBreakdown,
                                    onDismissCategorySheet = insightsViewModel::dismissCategoryBreakdown,
                                    onEnablePreview = insightsViewModel::enableSamplePreview,
                                    onExitPreview = insightsViewModel::exitSamplePreview,
                                    onAddTransaction = { openNewTransaction(TransactionType.EXPENSE) },
                                    onBack = {
                                        if (!navController.popBackStack()) navigateToRoute(DuitRoute.EXPLORE)
                                    }
                                )
                            
                                                }
                                            }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (visualTheme == com.diniy.duit.domain.model.VisualTheme.LIQUID_GLASS) {
                val openScanReceipt: () -> Unit = {
                    walletsSubTool = com.diniy.duit.feature.hub.HubTool.SCAN_RECEIPT
                }
                com.diniy.duit.core.ui.components.PureQuickActionSheetOverlay(
                    visible = showQuickAddSheet,
                    onDismiss = { showQuickAddSheet = false },
                    onSelectTransactionType = openNewTransaction,
                    onOpenCommissionTools = quickAddCommissionCallback,
                    onOpenCategories = quickAddCategoriesCallback,
                    onScanReceipt = openScanReceipt
                )
            }
            }
        }
    }

    val quickActionScanReceipt: () -> Unit = {
        walletsSubTool = com.diniy.duit.feature.hub.HubTool.SCAN_RECEIPT
    }

    if (showQuickAddSheet && visualTheme.isMatte) {
        com.diniy.duit.core.ui.components.VerdeQuickActionSheet(
            onDismiss = { showQuickAddSheet = false },
            onSelectTransactionType = openNewTransaction,
            onOpenCommissionTools = quickAddCommissionCallback,
            onOpenCategories = quickAddCategoriesCallback,
            onScanReceipt = quickActionScanReceipt
        )
    }

    if (showQuickAddSheet && !visualTheme.isClean) {
        com.diniy.duit.core.ui.components.SpatialQuickAddSheet(
            onDismiss = { showQuickAddSheet = false },
            onSelectTransactionType = openNewTransaction,
            onOpenCommissionTools = quickAddCommissionCallback,
            onOpenCategories = quickAddCategoriesCallback,
            onScanReceipt = quickActionScanReceipt
        )
    }

    if (showTransactionEditor) {
        val existingTx = editingTransactionId?.let { id ->
            homeState.transactions.firstOrNull { it.id == id }
        }
        TransactionEditorSheet(
            wallets = homeState.wallets + homeState.archivedWallets,
            categories = activityState.categories,
            initialType = editorInitialType,
            existingTransaction = existingTx,
            defaultWalletId = homeState.appSettings.defaultWalletId,
            isSubmitting = activityState.isSubmitting,
            cards = homeState.cards,
            appSettings = homeState.appSettings,
            onOpenCommissionTools = quickAddCommissionCallback,
            onManageCategories = { type ->
                categoryInitialType = type
                showCategorySheet = true
            },
            onSubmitWithCard = { transaction, startNewCycle, cycleLabel, cardId, onError ->
                activityViewModel.saveTransaction(
                    transaction = transaction,
                    startNewSalaryCycle = startNewCycle,
                    salaryCycleLabel = cycleLabel,
                    cardId = cardId,
                    onSuccess = {
                        showTransactionEditor = false
                        editingTransactionId = null
                        celebrate("Transaction saved")
                    },
                    onError = onError
                )
            },
            onDismiss = {
                showTransactionEditor = false
                editingTransactionId = null
            }
        )
    }

    inspectedTransactionId?.let { txId ->
        val tx = homeState.transactions.firstOrNull { it.id == txId }
        if (tx != null) {
            val linkedReceipts = receiptVaultState?.allReceipts?.count { it.transactionId == tx.id } ?: 0
            TransactionDetailSheet(
                transaction = tx,
                walletsById = activityState.walletsById,
                isReadOnlyPreview = activityState.isSamplePreview,
                deleteError = detailDeleteError,
                linkedReceiptCount = linkedReceipts,
                onOpenReceiptsForTransaction = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION && tx.type != TransactionType.TRANSFER) ({
                    inspectedTransactionId = null
                    receiptDraftTxId = if (linkedReceipts == 0) tx.id else null
                    showReceiptVault = true
                }) else null,
                onEdit = {
                    inspectedTransactionId = null
                    editingTransactionId = tx.id
                    editorInitialType = tx.type
                    showTransactionEditor = true
                },
                onConfirmDelete = { id ->
                    activityViewModel.deleteTransaction(
                        transactionId = id,
                        onSuccess = {
                            inspectedTransactionId = null
                            detailDeleteError = null
                        },
                        onError = { err -> detailDeleteError = err }
                    )
                },
                onDismiss = {
                    inspectedTransactionId = null
                    detailDeleteError = null
                }
            )
        }
    }

    if (showReceiptVault && receiptVaultViewModel != null && receiptVaultState != null) {
        com.diniy.duit.feature.receipts.ReceiptVaultScreen(
            state = receiptVaultState,
            fileStorage = container.receiptFileStorage,
            initialDraftTransaction = receiptDraftTxId?.let { id -> homeState.transactions.firstOrNull { it.id == id } },
            onSelectTab = receiptVaultViewModel::selectTab,
            onSearchQueryChange = receiptVaultViewModel::updateSearchQuery,
            onSaveReceipt = { rec, onSaved, onErr ->
                receiptVaultViewModel.saveReceipt(rec, onSaved = { onSaved() }, onError = onErr)
            },
            onLinkTransaction = receiptVaultViewModel::linkToTransaction,
            onDeleteReceipt = receiptVaultViewModel::deleteReceipt,
            onDismissError = receiptVaultViewModel::dismissError,
            onClose = {
                showReceiptVault = false
                receiptDraftTxId = null
            }
        )
    }

    inspectedWalletId?.let { wId ->
        val allWallets = homeState.wallets + homeState.archivedWallets
        val wallet = allWallets.firstOrNull { it.id == wId }
        if (wallet != null) {
            val walletTxs = remember(homeState.transactions, wId) {
                homeState.transactions.filter { it.walletId == wId || it.targetWalletId == wId }
            }
            WalletDetailSheet(
                wallet = wallet,
                walletTransactions = walletTxs,
                walletsById = allWallets.associateBy { it.id },
                isReadOnlyPreview = homeState.isSamplePreview,
                actionError = walletActionError,
                onEditWallet = {
                    inspectedWalletId = null
                    editingWalletId = wallet.id
                },
                onToggleArchive = { archived ->
                    homeViewModel.setWalletArchived(
                        walletId = wallet.id,
                        archived = archived,
                        onSuccess = {
                            walletActionError = null
                            inspectedWalletId = null
                        },
                        onError = { err -> walletActionError = err }
                    )
                },
                onDeleteWallet = {
                    homeViewModel.deleteWalletSafely(
                        walletId = wallet.id,
                        onSuccess = {
                            walletActionError = null
                            inspectedWalletId = null
                        },
                        onError = { err -> walletActionError = err }
                    )
                },
                onSelectTransaction = { tx ->
                    inspectedWalletId = null
                    openTransactionDetail(tx)
                },
                onDismiss = {
                    inspectedWalletId = null
                    walletActionError = null
                }
            )
        }
    }

    editingWalletId?.let { wId ->
        val allWallets = homeState.wallets + homeState.archivedWallets
        val wallet = allWallets.firstOrNull { it.id == wId }
        if (wallet != null) {
            val txCount = homeState.transactions.count { it.walletId == wId || it.targetWalletId == wId }
            EditWalletSheet(
                wallet = wallet,
                transactionCount = txCount,
                onSave = { updated, onError ->
                    homeViewModel.updateWallet(
                        wallet = updated,
                        onSuccess = { editingWalletId = null },
                        onError = onError
                    )
                },
                onDismiss = { editingWalletId = null }
            )
        }
    }

    if (showCategorySheet) {
        CategoryManagementSheet(
            categories = activityState.categories,
            initialType = categoryInitialType,
            onCreateCategory = activityViewModel::createCategory,
            onRenameCategory = activityViewModel::renameCategory,
            onToggleArchive = activityViewModel::setCategoryArchived,
            onDismiss = { showCategorySheet = false }
        )
    }
}


private val TabOrder = listOf(DuitRoute.HOME, DuitRoute.WALLETS, DuitRoute.ACTIVITY, DuitRoute.EXPLORE)

/** +1 when moving to a tab on the right, -1 to the left, 0 otherwise. */
private fun tabDirection(from: String?, to: String?): Int {
    fun canonicalIndex(route: String?): Int = when (route) {
        DuitRoute.PLANNING, DuitRoute.INSIGHTS -> TabOrder.indexOf(DuitRoute.EXPLORE)
        else -> TabOrder.indexOf(route)
    }
    val a = canonicalIndex(from)
    val b = canonicalIndex(to)
    return if (a < 0 || b < 0 || a == b) 0 else if (b > a) 1 else -1
}

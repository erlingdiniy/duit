package com.diniy.duit.feature.home

import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.diniy.duit.core.ui.components.candyEntrance
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyDateTile
import com.diniy.duit.core.ui.components.CandyDecor
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyMoneyText
import com.diniy.duit.core.ui.components.CandyPerforation
import com.diniy.duit.core.ui.components.CandyProgressRing
import com.diniy.duit.core.ui.components.CandySectionHeader
import com.diniy.duit.core.ui.components.CandyStatusBadge
import com.diniy.duit.core.ui.components.CandySticker
import com.diniy.duit.core.ui.components.CandyTicketShape
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.SpatialGlassSurface
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.candyTone
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.PrismaticEmptyStateCard
import com.diniy.duit.core.ui.components.PrismaticErrorBanner
import com.diniy.duit.core.ui.components.PrismaticLoadingCard
import com.diniy.duit.core.ui.components.SamplePreviewBanner
import com.diniy.duit.core.ui.components.SpatialAnimatedCounterText
import com.diniy.duit.core.ui.components.SpatialBentoMetricCard
import com.diniy.duit.core.ui.components.SpatialBentoMetricItem
import com.diniy.duit.core.ui.components.SpatialBentoSummaryRow
import com.diniy.duit.core.ui.components.SpatialButtonVariant
import com.diniy.duit.core.ui.components.SpatialCompactListRow
import com.diniy.duit.core.ui.components.SpatialGlassBottomSheetSurface
import com.diniy.duit.core.ui.components.SpatialGlassButton
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassIconButton
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.SpatialGlassSection
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.prismaticTween
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.state.maskedAmount
import com.diniy.duit.core.ui.state.maskedBalance
import com.diniy.duit.core.ui.state.privacySafeAmountSemantics
import com.diniy.duit.core.ui.glass.LiquidGlassOrbButton
import com.diniy.duit.core.ui.glass.LiquidGlassPanelBox
import com.diniy.duit.core.ui.glass.LiquidGlassPanelPresets
import com.diniy.duit.core.ui.theme.DuitTheme
import com.diniy.duit.core.ui.theme.LocalGlassIntensity
import com.diniy.duit.core.ui.theme.LocalVisualTheme
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.model.GlassIntensity
import com.diniy.duit.domain.model.VisualTheme
import com.diniy.duit.core.util.DateTimeFormatters
import com.diniy.duit.domain.calculator.ObligationCalculator
import com.diniy.duit.domain.model.Commitment
import com.diniy.duit.domain.model.CommitmentStatus
import com.diniy.duit.domain.model.DashboardSectionKey
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.SalaryCycle
import com.diniy.duit.domain.model.ThemeMode
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.domain.preview.SamplePreviewData
import com.diniy.duit.feature.transactions.CategoryIconMapper

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    contentPadding: PaddingValues,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleSamplePreview: (Boolean) -> Unit,
    onAddWallet: (
        name: String,
        type: WalletType,
        openingBalanceInput: String,
        excludeFromSafeToSpend: Boolean,
        includeInTotalBalance: Boolean,
        accent: PrismaticAccentToken,
        onSuccess: () -> Unit,
        onValidationError: (String) -> Unit
    ) -> Unit,
    onSelectWallet: (Wallet) -> Unit,
    onOpenTransactionEditor: (TransactionType) -> Unit,
    onDismissError: () -> Unit,
    onOpenCommissionCalculator: () -> Unit,
    onOpenSavingsGoals: () -> Unit = {},
    onOpenCommitments: () -> Unit = {},
    onOpenActivity: () -> Unit = {},
    onSelectTransaction: (FinanceTransaction) -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    onOpenSettingsHub: () -> Unit = onOpenSecuritySettings,
    onToggleBalanceVisibility: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenCalendar: (() -> Unit)? = null,
    onOpenFinancialHub: (() -> Unit)? = null,
    onSetDefaultCard: (Long?) -> Unit = {},
    onReorderCards: (List<Long>) -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenCardsManager: () -> Unit = {},
    onOpenBudgets: () -> Unit = {},
    onOpenAutomation: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onDismissGettingStarted: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showThemeSheet by rememberSaveable { mutableStateOf(false) }
    var showAddWalletSheet by rememberSaveable { mutableStateOf(false) }
    var showAllWalletsSheet by rememberSaveable { mutableStateOf(false) }
    var dismissedRemoteNoticeMsg by rememberSaveable { mutableStateOf<String?>(null) }
    val remoteConfig by com.diniy.duit.config.RemoteAppConfig.snapshot.collectAsStateWithLifecycle()
    val performHaptic = rememberDuitHaptic()
    val spacing = SpatialTheme.spacing
    val walletsById = remember(uiState.wallets, uiState.archivedWallets) {
        (uiState.wallets + uiState.archivedWallets).associateBy { it.id }
    }

    androidx.compose.runtime.LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.SAFE_TO_SPEND)
        }
    }
    androidx.compose.runtime.LaunchedEffect(showAddWalletSheet, showAllWalletsSheet) {
        if (showAddWalletSheet || showAllWalletsSheet) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.WALLETS)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing)
        ) {
            // 1. Compact Uncluttered Spatial Header
            item(key = "header", contentType = "header") {
                SpatialHomeHeader(
                    isSamplePreview = uiState.isSamplePreview,
                    activeCycleLabel = uiState.activeSalaryCycle?.label,
                    unreadNotificationCount = unreadNotificationCount,
                    onToggleBalanceVisibility = {
                        performHaptic(HapticFeedbackType.TextHandleMove)
                        onToggleBalanceVisibility()
                    },
                    onOpenNotifications = onOpenNotifications,
                    onOpenSettingsHub = onOpenSettingsHub,
                    onOpenCalendar = onOpenCalendar
                )
            }

            if (uiState.errorMessage != null) {
                item(key = "error", contentType = "error") {
                    PrismaticErrorBanner(
                        message = uiState.errorMessage,
                        onDismiss = onDismissError
                    )
                }
            }

            item(key = "preview_banner", contentType = "banner") {
                AnimatedVisibility(visible = uiState.isSamplePreview) {
                    SamplePreviewBanner(onExitPreview = { onToggleSamplePreview(false) })
                }
            }

            if (remoteConfig.maintenanceBannerEnabled &&
                remoteConfig.maintenanceBannerMessage.isNotBlank() &&
                dismissedRemoteNoticeMsg != remoteConfig.maintenanceBannerMessage
            ) {
                item(key = "remote_maintenance_banner", contentType = "banner") {
                    val noticeColors = SpatialTheme.colors
                    SpatialGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = SpatialGlassTier.Standard,
                        accentTint = noticeColors.warning,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = remoteConfig.maintenanceBannerTitle.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_service_notice_ef39) },
                                    style = SpatialTheme.typography.cardTitle,
                                    color = noticeColors.primaryText
                                )
                                Text(
                                    text = remoteConfig.maintenanceBannerMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noticeColors.secondaryText
                                )
                            }
                            TextButton(
                                onClick = { dismissedRemoteNoticeMsg = remoteConfig.maintenanceBannerMessage },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_dismiss))
                            }
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                item(key = "loading_hero", contentType = "loading") { PrismaticLoadingCard() }
                item(key = "loading_secondary", contentType = "loading") { PrismaticLoadingCard() }
            } else {
                // 2. Primary Hero — Safe to Spend (Always Pinned)
                item(key = "hero_safe_to_spend", contentType = "hero") {
                    if (LocalVisualTheme.current.isMatte) {
                        val today = remember { java.time.LocalDate.now() }
                        val weekly = remember(uiState.transactions, today) {
                            com.diniy.duit.core.ui.components.weeklyExpenseSen(uiState.transactions, today)
                        }
                        com.diniy.duit.core.ui.components.VerdeBalanceHeroCard(
                            totalBalanceSen = uiState.summary.totalBalanceSen,
                            walletCount = uiState.wallets.size,
                            safeToSpendSen = uiState.summary.safeToSpendSen,
                            activeReservePeriodLabel = uiState.summary.activeReservePeriodLabel,
                            weeklySen = weekly,
                            todayIndex = com.diniy.duit.core.ui.components.weekdayIndex(today),
                            onToggleBalanceVisibility = {
                                performHaptic(HapticFeedbackType.TextHandleMove)
                                onToggleBalanceVisibility()
                            },
                            onAddIncome = { onOpenTransactionEditor(TransactionType.INCOME) },
                            onAddExpense = { onOpenTransactionEditor(TransactionType.EXPENSE) }
                        )
                        return@item
                    }
                    SpatialSafeToSpendHeroCard(
                        safeToSpendSen = uiState.summary.safeToSpendSen,
                        upcomingUnreservedSen = uiState.summary.upcomingCommitmentsUnreservedSen,
                        activeReservePeriodLabel = uiState.summary.activeReservePeriodLabel,
                        totalBalanceSen = uiState.summary.totalBalanceSen,
                        savingsBalanceSen = uiState.summary.savingsBalanceSen,
                        onToggleBalanceVisibility = {
                            performHaptic(HapticFeedbackType.TextHandleMove)
                            onToggleBalanceVisibility()
                        }
                    )
                }

                item(key = "home_getting_started", contentType = "getting_started") {
                    GettingStartedChecklistCard(
                        uiState = uiState,
                        onAddWallet = { showAddWalletSheet = true },
                        onOpenCards = onOpenCardsManager,
                        onAddTransaction = { onOpenTransactionEditor(TransactionType.EXPENSE) },
                        onOpenAutomation = onOpenAutomation,
                        onOpenBudgets = onOpenBudgets,
                        onOpenSavings = onOpenSavingsGoals,
                        onOpenBackup = onOpenBackup,
                        onDismiss = onDismissGettingStarted
                    )
                }

                val hiddenSections = uiState.appSettings.hiddenDashboardSections
                val rawOrder = uiState.appSettings.dashboardSectionOrder
                val defaultOrder = DashboardSectionKey.entries.toList()
                val orderedSections = if (rawOrder.isEmpty()) defaultOrder else rawOrder
                val hasCustomOrder = rawOrder.isNotEmpty() && rawOrder != defaultOrder

                orderedSections.filter { it !in hiddenSections }.forEach { section ->
                    when (section) {
                        // 3. Signature Bank Cards Carousel
                        DashboardSectionKey.BANK_CARDS -> {
                            item(key = "home_bank_cards", contentType = "bank_cards") {
                                com.diniy.duit.core.ui.motion.DuitStaggeredEntrance(index = 0) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        HomeSectionHeader(
                                            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ex_my_bank_cards),
                                            count = uiState.cards.size.takeIf { it > 0 },
                                            actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_view_all_931e),
                                            onAction = onOpenWallets
                                        )
                                        com.diniy.duit.feature.cards.BankCardCarouselSection(
                                            cards = uiState.cards,
                                            entries = uiState.cardEntries,
                                            wallets = uiState.wallets,
                                            defaultCardId = uiState.appSettings.defaultCardId,
                                            cardOrderIds = uiState.appSettings.cardOrderIds,
                                            onSetDefaultCard = onSetDefaultCard,
                                            onReorderCards = onReorderCards,
                                            onOpenCardsManager = onOpenCardsManager,
                                            isSamplePreview = uiState.isSamplePreview
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Income & Expenses Bento
                        DashboardSectionKey.INCOME_EXPENSE -> {
                            item(key = "home_income_expense", contentType = "income_expense") {
                                com.diniy.duit.core.ui.motion.DuitStaggeredEntrance(index = 1) {
                                    SpatialIncomeExpenseSummarySection(
                                        incomeSen = uiState.summary.cycleIncomeSen,
                                        expenseSen = uiState.summary.cycleExpenseSen,
                                        onOpenActivity = onOpenActivity
                                    )
                                }
                            }
                        }

                        // 5. Automatic Transaction Review (only when relevant)
                        DashboardSectionKey.AUTO_REVIEW -> {
                            if (uiState.pendingAutomationCount > 0 && !uiState.isSamplePreview) {
                                item(key = "home_auto_review", contentType = "auto_review") {
                                    SpatialAutomationReviewCallout(
                                        pendingCount = uiState.pendingAutomationCount,
                                        onClick = onOpenAutomation
                                    )
                                }
                            }
                        }

                        // 6. Budget Progress (only when budgets are configured)
                        DashboardSectionKey.BUDGET_PROGRESS -> {
                            val overview = uiState.budgetOverview
                            if (overview != null && (overview.overallBudget != null || overview.categoryBudgets.isNotEmpty())) {
                                item(key = "home_budget_progress", contentType = "budget_progress") {
                                    SpatialHomeBudgetProgressSection(
                                        overview = overview,
                                        onOpenBudgets = onOpenBudgets
                                    )
                                }
                            }
                        }

                        // 7. Upcoming Commitments (only when relevant)
                        DashboardSectionKey.UPCOMING_COMMITMENTS -> {
                            if (uiState.upcomingCommitments.isNotEmpty()) {
                                item(key = "upcoming_payments_section", contentType = "upcoming_payments") {
                                    SpatialUpcomingPaymentsPreviewSection(
                                        commitments = uiState.upcomingCommitments,
                                        activeCycle = uiState.activeSalaryCycle,
                                        isSamplePreview = uiState.isSamplePreview,
                                        onViewAllCommitments = onOpenCommitments
                                    )
                                }
                            }
                        }

                        // 8. Recent Activity (clean latest 4 + View all -> Activity)
                        DashboardSectionKey.RECENT_ACTIVITY -> {
                            if (uiState.transactions.isNotEmpty()) {
                                item(key = "recent_transactions_section", contentType = "recent_transactions") {
                                    SpatialRecentTransactionsPreviewSection(
                                        transactions = uiState.transactions.take(4),
                                        walletsById = walletsById,
                                        isSamplePreview = uiState.isSamplePreview,
                                        onSelectTransaction = onSelectTransaction,
                                        onViewAllActivity = onOpenActivity
                                    )
                                }
                            }
                        }

                        // Pending Commissions Notice (conditional)
                        DashboardSectionKey.PENDING_COMMISSIONS -> {
                            if (uiState.appSettings.commissionFeatureEnabled && uiState.appSettings.commissionTrackingEnabled && uiState.summary.pendingCommissionsSen > 0L) {
                                item(key = "pending_commissions", contentType = "notice") {
                                    SpatialPendingCommissionsCard(
                                        pendingCommissionsSen = uiState.summary.pendingCommissionsSen,
                                        onClick = onOpenCommissionCalculator
                                    )
                                }
                            }
                        }

                        // Optional Dashboard Studio: Secondary Savings & Obligations Bento (only when configured)
                        DashboardSectionKey.SECONDARY_METRICS -> {
                            val hasSecondaryActivity = uiState.summary.activeGoalsCount > 0 ||
                                uiState.summary.upcomingCommitmentsCount > 0 ||
                                uiState.summary.upcomingFutureCommitmentsCount > 0 ||
                                uiState.summary.savingsBalanceSen > 0L
                            if (hasSecondaryActivity) {
                                item(key = "secondary_metrics", contentType = "metrics") {
                                    SpatialSecondaryFinancialBento(
                                        totalBalanceSen = uiState.summary.totalBalanceSen,
                                        walletCount = uiState.summary.walletCount,
                                        savingsBalanceSen = uiState.summary.savingsBalanceSen,
                                        goalAllocatedSen = uiState.summary.goalAllocatedSen,
                                        activeGoalsCount = uiState.summary.activeGoalsCount,
                                        currentCycleReservedSen = uiState.summary.upcomingCommitmentsUnreservedSen,
                                        upcomingFutureBillsSen = uiState.summary.upcomingFutureCommitmentsSen,
                                        upcomingFutureCount = uiState.summary.upcomingFutureCommitmentsCount,
                                        upcomingCount = uiState.summary.upcomingCommitmentsCount,
                                        onOpenSavingsGoals = onOpenSavingsGoals,
                                        onOpenCommitments = onOpenCommitments,
                                        onOpenAllWallets = onOpenWallets
                                    )
                                }
                            }
                        }

                        // Quick actions live cleanly inside the trailing + Quick Action sheet.
                        DashboardSectionKey.QUICK_ACTIONS -> Unit

                        // Explore has its own primary tab; show on Home only if the user explicitly reorders it.
                        DashboardSectionKey.FINANCIAL_OVERVIEW -> {
                            if (hasCustomOrder && onOpenFinancialHub != null && !uiState.isSamplePreview) {
                                item(key = "financial_overview", contentType = "financial_overview") {
                                    com.diniy.duit.feature.hub.HomeFinancialOverviewCard(onOpenHub = onOpenFinancialHub)
                                }
                            }
                        }

                        // First-run wallet onboarding CTA when empty; Wallets tab owns the full account list.
                        DashboardSectionKey.WALLETS -> {
                            if (uiState.wallets.isEmpty() && uiState.archivedWallets.isEmpty() && !uiState.isSamplePreview) {
                                item(key = "empty_ledger", contentType = "empty") {
                                    PrismaticEmptyStateCard(
                                        iconRes = R.drawable.ic_solar_wallet,
                                        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_first_wallet_ready),
                                        message = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_where_you_keep_your_money_like_2622)
                                        else "Add a bank account, e-wallet, or cash wallet to track your Ringgit balance privately on-device.",
                                        actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_wallet),
                                        onActionClick = { showAddWalletSheet = true },
                                        secondaryActionLabel = "View Sample",
                                        onSecondaryActionClick = { onToggleSamplePreview(true) }
                                    )
                                }
                            } else if (hasCustomOrder) {
                                item(key = "wallets_preview_section", contentType = "wallets_preview") {
                                    SpatialWalletsPreviewSection(
                                        activeWallets = uiState.wallets,
                                        archivedCount = uiState.archivedWallets.size,
                                        isSamplePreview = uiState.isSamplePreview,
                                        onSelectWallet = onSelectWallet,
                                        onAddWallet = { showAddWalletSheet = true },
                                        onViewAllWallets = onOpenWallets
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showThemeSheet) {
        ThemeSettingsSheet(
            currentTheme = uiState.themeMode,
            onSelectTheme = onSelectTheme,
            onDismiss = { showThemeSheet = false }
        )
    }

    val celebrate = com.diniy.duit.core.ui.components.LocalCandyCelebrate.current
    if (showAddWalletSheet) {
        AddWalletSheet(
            onSaveWallet = { name, type, openingBalance, excludedFromSafe, includeInTotal, accent, onValidationError ->
                onAddWallet(
                    name,
                    type,
                    openingBalance,
                    excludedFromSafe,
                    includeInTotal,
                    accent,
                    { showAddWalletSheet = false; celebrate("Wallet created") },
                    onValidationError
                )
            },
            onDismiss = { showAddWalletSheet = false }
        )
    }

    if (showAllWalletsSheet) {
        AllWalletsBottomSheet(
            activeWallets = uiState.wallets,
            archivedWallets = uiState.archivedWallets,
            isSamplePreview = uiState.isSamplePreview,
            onSelectWallet = { wallet ->
                showAllWalletsSheet = false
                onSelectWallet(wallet)
            },
            onAddWallet = {
                showAllWalletsSheet = false
                showAddWalletSheet = true
            },
            onDismiss = { showAllWalletsSheet = false }
        )
    }
}

@Composable
private fun SpatialHomeHeader(
    isSamplePreview: Boolean,
    activeCycleLabel: String?,
    unreadNotificationCount: Int,
    onToggleBalanceVisibility: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettingsHub: () -> Unit,
    onOpenCalendar: (() -> Unit)? = null
) {
    // Experiment 01: privacy lives in the hero, notifications in Settings. Callbacks stay wired.
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    if (LocalVisualTheme.current.isMatte) {
        VerdeHomeHeader(
            isSamplePreview = isSamplePreview,
            unreadNotificationCount = unreadNotificationCount,
            onToggleBalanceVisibility = onToggleBalanceVisibility,
            onOpenNotifications = onOpenNotifications,
            onOpenSettingsHub = onOpenSettingsHub,
            onOpenCalendar = onOpenCalendar
        )
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            // Phase 11I: tighter gap to the Safe to Spend card (layout height trimmed; nothing is clipped)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val trim = 10.dp.roundToPx()
                layout(placeable.width, (placeable.height - trim).coerceAtLeast(0)) { placeable.place(0, 0) }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("duit")
                        withStyle(
                            SpanStyle(
                                color = if (LocalVisualTheme.current.isMatte && !colors.isDark) {
                                    colors.primaryAction
                                } else {
                                    colors.coral
                                }
                            )
                        ) { append(".") }
                    },
                    style = typography.screenHeading.copy(fontSize = 34.sp, lineHeight = 38.sp),
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() }
                )
                if (isSamplePreview) {
                    CandySticker(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_sample), tone = CandyTone.Sunny, tilt = 4f)
                }
            }
            // Phase 11I: cycle subtitle removed; the cycle is shown inside the Safe to Spend card.
        }

        val isLiquidGlass = LocalVisualTheme.current.isClean
        if (onOpenCalendar != null) {
            if (isLiquidGlass) {
                LiquidGlassOrbButton(
                    icon = androidx.compose.material.icons.Icons.Rounded.CalendarMonth,
                    contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_money_calendar),
                    onClick = onOpenCalendar
                )
            } else {
                com.diniy.duit.core.ui.components.CandyMintIconButton(
                    icon = androidx.compose.material.icons.Icons.Rounded.CalendarMonth,
                    contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_money_calendar),
                    onClick = onOpenCalendar
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        HomeSettingsButton(onClick = onOpenSettingsHub)
    }
}

/** Verde. bento tile: matte surface, small label, large tabular figure, one caption line. */
@Composable
private fun VerdeBentoTile(
    label: String,
    value: String,
    caption: String,
    semantics: String,
    masked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(SpatialTheme.geometry.radiusLg))
            .background(colors.elevatedSurface)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Open $label", onClick = onClick)
            .padding(16.dp)
            .privacySafeAmountSemantics(semantics, masked, value)
    ) {
        Text(label, style = typography.caption, color = colors.secondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Text(value, style = typography.cardBalance, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(caption, style = typography.caption, color = colors.secondaryText, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** Verde. header: wordmark + greeting, then calendar and settings. */
@Composable
private fun VerdeHomeHeader(
    isSamplePreview: Boolean,
    unreadNotificationCount: Int,
    onToggleBalanceVisibility: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettingsHub: () -> Unit,
    onOpenCalendar: (() -> Unit)?
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val greetingRes = remember {
        when (java.time.LocalTime.now().hour) {
            in 5..11 -> com.diniy.duit.R.string.ui_good_morning
            in 12..17 -> com.diniy.duit.R.string.ui_good_afternoon
            else -> com.diniy.duit.R.string.ui_good_evening
        }
    }
    val greeting = androidx.compose.ui.res.stringResource(greetingRes)
    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "duit.",
                    style = typography.screenHeading,
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() }
                )
                if (isSamplePreview) CandyStatusBadge(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_sample), tone = CandyTone.Sunny)
            }
            Text(greeting, style = typography.supportingInfo, color = colors.secondaryText)
        }
        // Privacy toggle lives on the Total balance card; notifications live in Settings.
        if (onOpenCalendar != null) {
            com.diniy.duit.core.ui.components.VerdeIconButton(
                icon = Icons.Rounded.CalendarMonth,
                contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_money_calendar),
                onClick = onOpenCalendar
            )
        }
        com.diniy.duit.core.ui.components.VerdeIconButton(
            icon = Icons.Rounded.Settings,
            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_settings_hub),
            onClick = onOpenSettingsHub,
            filled = true
        )
    }
}

/** Phase 11E: mint Candy Bubble settings button; Phase 10E: optical Liquid Glass orb in Liquid Glass theme. */
@Composable
private fun HomeSettingsButton(onClick: () -> Unit) {
    if (LocalVisualTheme.current.isClean) {
        LiquidGlassOrbButton(
            icon = Icons.Rounded.Settings,
            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_settings_hub),
            onClick = onClick
        )
    } else {
        com.diniy.duit.core.ui.components.CandyMintIconButton(
            icon = Icons.Rounded.Settings,
            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_settings_hub),
            onClick = onClick
        )
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    count: Int? = null,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    if (!LocalVisualTheme.current.isClean) {
        CandySectionHeader(
            title = title,
            count = count,
            subtitle = subtitle,
            actionLabel = actionLabel,
            onAction = onAction
        )
        return
    }
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() }
                )
                if (count != null) {
                    Text(
                        text = count.toString(),
                        style = typography.caption,
                        color = colors.secondaryText
                    )
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = typography.caption,
                    color = colors.secondaryText
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .candyPressable(onClick = onAction, onClickLabel = actionLabel)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = typography.caption.copy(fontFamily = typography.cardTitle.fontFamily),
                    color = colors.primaryAction
                )
            }
        }
    }
}

@Composable
private fun SpatialSafeToSpendHeroCard(
    safeToSpendSen: Long,
    upcomingUnreservedSen: Long,
    activeReservePeriodLabel: String,
    totalBalanceSen: Long = 0L,
    savingsBalanceSen: Long = 0L,
    onToggleBalanceVisibility: () -> Unit
) {
    if (LocalVisualTheme.current.isClean) {
        LiquidGlassSafeToSpendHeroCard(
            safeToSpendSen = safeToSpendSen,
            upcomingUnreservedSen = upcomingUnreservedSen,
            activeReservePeriodLabel = activeReservePeriodLabel,
            totalBalanceSen = totalBalanceSen,
            savingsBalanceSen = savingsBalanceSen,
            onToggleBalanceVisibility = onToggleBalanceVisibility
        )
        return
    }
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacySettings = LocalPrivacySettings.current
    val isMasked = privacySettings.isAnyMaskActive
    val isTight = safeToSpendSen < 0L
    val heroFill = if (isTight) colors.expenseContainer else colors.coral
    val heroInk = if (isTight) colors.onExpenseContainer else colors.onCoral
    val trayColor = if (isTight) heroInk.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.38f)
    val sunny = colors.sunny
    val stickerInk = colors.sticker

    // Outer box lets the coin sticker break out of the card edge.
    Box(modifier = Modifier.fillMaxWidth().candyEntrance("home_hero")) {
        SpatialGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, end = 4.dp),
            containerColor = heroFill,
            sticker = true,
            shape = RoundedCornerShape(32.dp)
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        // Layered candy bubbles: big soft cream, small sunny drop.
                        drawCircle(Color.White.copy(alpha = 0.20f), radius = size.width * 0.36f, center = Offset(size.width * 0.98f, size.height * 0.02f))
                        drawCircle(Color.White.copy(alpha = 0.12f), radius = size.width * 0.16f, center = Offset(size.width * 0.66f, size.height * 0.10f))
                        drawCircle(sunny.copy(alpha = 0.55f), radius = size.width * 0.09f, center = Offset(size.width * 0.04f, size.height * 0.98f))
                    }
            )
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp)) {
                Text(
                    text = "${androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_total_balance)} · ${maskedBalance(totalBalanceSen)}",
                    style = typography.caption.copy(fontFamily = typography.cardTitle.fontFamily),
                    color = heroInk.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 56.dp, bottom = 4.dp)
                )
                Text(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_safe_to_spend), style = typography.cardTitle.copy(fontSize = 18.sp), color = heroInk)
                Text(
                    text = activeReservePeriodLabel,
                    style = typography.caption,
                    color = heroInk.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 56.dp)
                )

                Spacer(Modifier.height(12.dp))

                SpatialAnimatedCounterText(
                    amountSen = safeToSpendSen,
                    accessibilityLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_safe_to_spend_b1e9),
                    style = typography.heroBalance.copy(fontSize = 50.sp, lineHeight = 56.sp, letterSpacing = (-1.5).sp),
                    color = heroInk,
                    splitMinorScale = 0.46f
                )

                Spacer(Modifier.height(8.dp))

                CandySticker(
                    text = if (isTight) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_overcommitted_72bd) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_good_to_go_9558),
                    tone = if (isTight) CandyTone.Sunny else CandyTone.Mint,
                    tilt = -3f,
                    leadingIcon = if (isTight) Icons.Rounded.Warning else Icons.Rounded.CheckCircle
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(trayColor)
                        .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = heroInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (upcomingUnreservedSen > 0L) {
                            "${maskedBalance(upcomingUnreservedSen)} set aside for this cycle's bills. Savings protected."
                        } else {
                            "This cycle's bills are settled. Savings protected."
                        },
                        style = typography.caption,
                        color = heroInk,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    // Hide/Show amount lives here (single control, synced with global privacy state).
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(heroInk)
                            .candyPressable(
                                onClick = onToggleBalanceVisibility,
                                onClickLabel = if (isMasked) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_show_sensitive_amounts_1763) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_hide_sensitive_amounts_6785)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = heroFill,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isMasked) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_show_d97d) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_hide_34d8),
                            style = typography.caption,
                            color = heroFill
                        )
                    }
                }
            }
        }

        // Decorative coin sticker (hidden from TalkBack).
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 14.dp)
                .size(58.dp)
                .rotate(14f)
                .clearAndSetSemantics { }
                .drawBehind {
                    translate(left = 3.dp.toPx(), top = 3.dp.toPx()) {
                        drawCircle(stickerInk)
                    }
                }
                .clip(CircleShape)
                .background(sunny)
                .border(BorderStroke(2.5.dp, stickerInk), CircleShape)
                .drawBehind {
                    drawCircle(stickerInk.copy(alpha = 0.25f), radius = size.minDimension * 0.34f, style = Stroke(width = 2.dp.toPx()))
                },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "RM", style = typography.cardTitle.copy(fontSize = 15.sp), color = colors.onSunny)
        }
    }
}

/**
 * Phase 10E Professional Liquid Glass Safe-to-Spend Hero Surface (Home only):
 * Single prominent optical glass surface anchoring Home with clean typography, real allocation
 * breakdown bar (Safe vs Bills vs Savings), and disciplined LOW/MID/HIGH optics — zero generic
 * blue-purple gradients, zero rainbow borders, zero decorative stickers.
 */
@Composable
private fun LiquidGlassSafeToSpendHeroCard(
    safeToSpendSen: Long,
    upcomingUnreservedSen: Long,
    activeReservePeriodLabel: String,
    totalBalanceSen: Long,
    savingsBalanceSen: Long,
    onToggleBalanceVisibility: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val intensity = LocalGlassIntensity.current
    val privacySettings = LocalPrivacySettings.current
    val isMasked = privacySettings.isAnyMaskActive
    val isTight = safeToSpendSen < 0L
    val isLow = intensity == GlassIntensity.SUBTLE
    val isHigh = intensity == GlassIntensity.RICH

    val heroSpec = remember(colors, intensity) {
        LiquidGlassPanelPresets.card(
            colors = colors,
            intensity = intensity,
            elevated = true
        ).copy(
            fillColor = when (intensity) {
                GlassIntensity.SUBTLE -> colors.elevatedSurface
                GlassIntensity.BALANCED -> if (colors.isDark) Color(0xFF171A23).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.88f)
                GlassIntensity.RICH -> if (colors.isDark) Color(0xFF161A25).copy(alpha = 0.80f) else Color.White.copy(alpha = 0.78f)
            },
            topSheenAlpha = when (intensity) {
                GlassIntensity.SUBTLE -> 0f
                GlassIntensity.BALANCED -> if (colors.isDark) 0.10f else 0.55f
                GlassIntensity.RICH -> if (colors.isDark) 0.18f else 0.82f
            },
            bottomReflectionAlpha = when (intensity) {
                GlassIntensity.SUBTLE -> 0f
                GlassIntensity.BALANCED -> if (colors.isDark) 0.06f else 0.03f
                GlassIntensity.RICH -> if (colors.isDark) 0.20f else 0.06f
            },
            rimHighlightAlpha = when (intensity) {
                GlassIntensity.SUBTLE -> 0f
                GlassIntensity.BALANCED -> if (colors.isDark) 0.28f else 0.85f
                GlassIntensity.RICH -> if (colors.isDark) 0.46f else 0.96f
            },
            chromaticGlintAlpha = 0f,
            borderColor = if (colors.isDark) Color(0x22FFFFFF) else Color(0x160F172A),
            shadowElevation = when (intensity) {
                GlassIntensity.SUBTLE -> if (colors.isDark) 0.dp else 2.dp
                GlassIntensity.BALANCED -> 6.dp
                GlassIntensity.RICH -> if (colors.isDark) 10.dp else 9.dp
            }
        )
    }

    val allocation = remember(safeToSpendSen, upcomingUnreservedSen, savingsBalanceSen) {
        computeSafeAllocationBreakdown(
            safeToSpendSen = safeToSpendSen,
            reservedBillsSen = upcomingUnreservedSen,
            savingsBalanceSen = savingsBalanceSen
        )
    }
    val showAllocationBar = !isMasked && allocation.isVisible

    LiquidGlassPanelBox(
        spec = heroSpec,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .candyEntrance("home_hero")
    ) {
        // Subtle architectural optical light catch in HIGH mode only (never a generic AI neon gradient)
        if (isHigh) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val accentGlow = if (isTight) colors.expense else colors.primaryAction
                        drawCircle(
                            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                colors = listOf(
                                    accentGlow.copy(alpha = if (colors.isDark) 0.12f else 0.06f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.90f, size.height * 0.12f),
                                radius = size.width * 0.62f
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.12f),
                            radius = size.width * 0.62f
                        )
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_total_balance)} · ${maskedBalance(totalBalanceSen)}",
                        style = typography.caption.copy(fontFamily = typography.cardTitle.fontFamily),
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_safe_to_spend),
                        style = typography.cardTitle.copy(fontSize = 15.sp),
                        color = colors.secondaryText
                    )
                    Text(
                        text = activeReservePeriodLabel,
                        style = typography.caption,
                        color = colors.secondaryText.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isLow) colors.baseSurface
                            else colors.baseSurface.copy(alpha = if (colors.isDark) 0.65f else 0.72f)
                        )
                        .candyPressable(
                            onClick = onToggleBalanceVisibility,
                            onClickLabel = if (isMasked) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_show_sensitive_amounts_1763) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_hide_sensitive_amounts_6785)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = colors.primaryAction,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isMasked) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_show_d97d) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_hide_34d8),
                        style = typography.caption.copy(fontFamily = typography.cardTitle.fontFamily),
                        color = colors.primaryAction
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            SpatialAnimatedCounterText(
                amountSen = safeToSpendSen,
                accessibilityLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_safe_to_spend_b1e9),
                style = typography.heroBalance.copy(fontSize = 46.sp, lineHeight = 52.sp, letterSpacing = (-1.4).sp),
                color = if (isTight) colors.expense else colors.primaryText,
                splitMinorScale = 0.48f
            )

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isTight) colors.expense else colors.income)
                )
                Text(
                    text = if (isTight) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_overcommitted_72bd) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_good_to_go_9558),
                    style = typography.caption.copy(fontFamily = typography.cardTitle.fontFamily),
                    color = if (isTight) colors.expense else colors.income
                )
                Text(
                    text = if (upcomingUnreservedSen > 0L) {
                        "· ${maskedBalance(upcomingUnreservedSen)} reserved for bills"
                    } else {
                        "· Cycle bills settled"
                    },
                    style = typography.caption,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showAllocationBar) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.baseSurface),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (allocation.safeFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(allocation.safeFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.primaryAction)
                        )
                    }
                    if (allocation.billsFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(allocation.billsFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.warning)
                        )
                    }
                    if (allocation.savingsFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(allocation.savingsFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.income)
                        )
                    }
                }

                if (allocation.activeCount > 1) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (allocation.safeFraction > 0f) {
                            AllocationLegendDot(
                                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_safe_x_ca4b, allocation.safePercent),
                                dotColor = colors.primaryAction
                            )
                        }
                        if (allocation.billsFraction > 0f) {
                            AllocationLegendDot(
                                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_bills_x_1d31, allocation.billsPercent),
                                dotColor = colors.warning
                            )
                        }
                        if (allocation.savingsFraction > 0f) {
                            AllocationLegendDot(
                                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_savings_x_fc8a, allocation.savingsPercent),
                                dotColor = colors.income
                            )
                        }
                    }
                }
            }
        }
    }
}

internal data class SafeAllocationBreakdown(
    val safeFraction: Float,
    val billsFraction: Float,
    val savingsFraction: Float,
    val safePercent: Int,
    val billsPercent: Int,
    val savingsPercent: Int,
    val activeCount: Int
) {
    val isVisible: Boolean get() = activeCount > 0
}

/**
 * Pure, deterministic breakdown of Safe to Spend vs Current-Cycle Bills vs Protected Savings.
 * Fractions sum to 1.0f and integer percentages sum to 100 via largest-remainder rounding.
 */
internal fun computeSafeAllocationBreakdown(
    safeToSpendSen: Long,
    reservedBillsSen: Long,
    savingsBalanceSen: Long
): SafeAllocationBreakdown {
    if (safeToSpendSen < 0L) {
        return SafeAllocationBreakdown(0f, 0f, 0f, 0, 0, 0, 0)
    }
    val safeSen = safeToSpendSen.coerceAtLeast(0L)
    val billsSen = reservedBillsSen.coerceAtLeast(0L)
    val savingsSen = savingsBalanceSen.coerceAtLeast(0L)
    val totalSen = safeSen + billsSen + savingsSen
    if (totalSen <= 0L) {
        return SafeAllocationBreakdown(0f, 0f, 0f, 0, 0, 0, 0)
    }
    val totalD = totalSen.toDouble()
    val exactF = doubleArrayOf(safeSen / totalD, billsSen / totalD, savingsSen / totalD)
    val rawPct = DoubleArray(3) { exactF[it] * 100.0 }
    val floors = IntArray(3) { kotlin.math.floor(rawPct[it]).toInt() }
    val remainders = (0..2).sortedByDescending { rawPct[it] - floors[it] }
    var rem = 100 - floors.sum()
    for (idx in remainders) {
        if (rem <= 0) break
        if (exactF[idx] > 0.0) {
            floors[idx] += 1
            rem -= 1
        }
    }
    val activeCount = listOf(safeSen, billsSen, savingsSen).count { it > 0L }
    return SafeAllocationBreakdown(
        safeFraction = exactF[0].toFloat(),
        billsFraction = exactF[1].toFloat(),
        savingsFraction = exactF[2].toFloat(),
        safePercent = floors[0],
        billsPercent = floors[1],
        savingsPercent = floors[2],
        activeCount = activeCount
    )
}

@Composable
private fun AllocationLegendDot(label: String, dotColor: Color) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = typography.caption.copy(fontSize = 11.sp),
            color = colors.secondaryText
        )
    }
}

@Composable
private fun SpatialSecondaryFinancialBento(
    totalBalanceSen: Long,
    walletCount: Int,
    savingsBalanceSen: Long,
    goalAllocatedSen: Long,
    activeGoalsCount: Int,
    currentCycleReservedSen: Long,
    upcomingFutureBillsSen: Long,
    upcomingFutureCount: Int,
    upcomingCount: Int,
    onOpenSavingsGoals: () -> Unit,
    onOpenCommitments: () -> Unit,
    onOpenAllWallets: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val isLiquidGlass = LocalVisualTheme.current.isClean
    val privacy = LocalPrivacySettings.current
    val walletCaption = if (walletCount == 1) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_wallet_count_one)
    else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_wallet_count_many, walletCount)
    val goalFraction = if (savingsBalanceSen > 0L) {
        (goalAllocatedSen.toFloat() / savingsBalanceSen.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val totalText = maskedBalance(totalBalanceSen)
    val savingsText = maskedBalance(savingsBalanceSen)
    val reservedText = maskedBalance(currentCycleReservedSen)
    val futureText = maskedBalance(upcomingFutureBillsSen)

    if (LocalVisualTheme.current.isMatte) {
        // Verde. bento: two matte tiles, big tabular figures, no nested cards. Total balance lives in the hero.
        val protectedLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_protected_savings)
        val reservedLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_reserved_cycle)
        val goalsCaption = if (activeGoalsCount > 0) {
            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_goals_set_summary, activeGoalsCount, (goalFraction * 100).toInt())
        } else {
            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_kept_out_of_safe_to_spend)
        }
        val billsCaption = if (upcomingCount > 0) {
            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_x_due, upcomingCount)
        } else {
            androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_no_unpaid_bills)
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VerdeBentoTile(
                label = protectedLabel,
                value = savingsText,
                caption = goalsCaption,
                semantics = protectedLabel,
                masked = privacy.isAnyMaskActive,
                onClick = onOpenSavingsGoals,
                modifier = Modifier.weight(1f)
            )
            VerdeBentoTile(
                label = reservedLabel,
                value = reservedText,
                caption = billsCaption,
                semantics = reservedLabel,
                masked = privacy.isAnyMaskActive,
                onClick = onOpenCommitments,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    if (isLiquidGlass) {
        val totalBalanceSemanticsPrefix = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_total_balance)
        val protectedSavingsSemantics = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_protected_savings)
        val reservedSemantics = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_reserved_cycle)
        Column(modifier = Modifier.fillMaxWidth().candyEntrance("home_summary")) {
            // Simple, well-spaced metrics: Total Balance & Protected Savings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Verde. already shows Total balance in the hero card, so only Protected savings stays here.
                if (!LocalVisualTheme.current.isMatte) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .candyPressable(onClick = onOpenAllWallets, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_view_all_wallets_06e2))
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .privacySafeAmountSemantics("$totalBalanceSemanticsPrefix, $walletCaption", privacy.isAnyMaskActive, totalText)
                ) {
                    Text(totalBalanceSemanticsPrefix, style = typography.caption, color = colors.secondaryText)
                    Spacer(Modifier.height(4.dp))
                    CandyMoneyText(totalText, typography.cardBalance.copy(fontSize = 22.sp), colors.primaryText)
                    Spacer(Modifier.height(3.dp))
                    Text(walletCaption, style = typography.caption, color = colors.secondaryText)
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .width(1.dp)
                        .fillMaxHeight(0.74f)
                        .background(colors.divider)
                )
                }

                val savingsCaption = if (activeGoalsCount > 0) {
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_goals_set_summary, activeGoalsCount, (goalFraction * 100).toInt())
                } else {
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_protected)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .candyPressable(onClick = onOpenSavingsGoals, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_savings_goals_1019))
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .privacySafeAmountSemantics(protectedSavingsSemantics, privacy.isAnyMaskActive, savingsText)
                ) {
                    Text(protectedSavingsSemantics, style = typography.caption, color = colors.secondaryText)
                    Spacer(Modifier.height(4.dp))
                    CandyMoneyText(savingsText, typography.cardBalance.copy(fontSize = 22.sp), colors.primaryText)
                    Spacer(Modifier.height(3.dp))
                    Text(savingsCaption, style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.divider, thickness = 0.75.dp)

            // Clean Bills Reserve row (no pastel ticket card)
            val dueText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_x_due, upcomingCount)
            val noUnpaidText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_no_unpaid_bills)
            val nextText = if (upcomingFutureCount > 0) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_next_x, futureText) else ""
            val billsSub = buildString {
                if (upcomingCount > 0) {
                    append(dueText)
                } else {
                    append(noUnpaidText)
                }
                if (upcomingFutureCount > 0) {
                    append(" $nextText")
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .candyPressable(onClick = onOpenCommitments, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_commitments_ec1c))
                    .padding(vertical = 12.dp, horizontal = 2.dp)
                    .privacySafeAmountSemantics(reservedSemantics, privacy.isAnyMaskActive, reservedText),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.warning.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_reserved_cycle), style = typography.transactionDescription, color = colors.primaryText)
                    Text(billsSub, style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                CandyMoneyText(reservedText, typography.transactionAmount, colors.primaryText, minorScale = 0.72f)
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            HorizontalDivider(color = colors.divider, thickness = 0.75.dp)
        }
        return
    }

    val totalBalanceSemanticsPrefix = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_total_balance)
    val protectedSavingsSemantics = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_protected_savings)
    Column(
        modifier = Modifier.candyEntrance("home_summary"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Wallet pocket: total balance across included wallets
            CandyBubbleCard(
                tone = CandyTone.Sky,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .privacySafeAmountSemantics("$totalBalanceSemanticsPrefix, $walletCaption", privacy.isAnyMaskActive, totalText),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 28.dp, bottomEnd = 12.dp),
                onClick = onOpenAllWallets,
                onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_view_all_wallets_06e2)
            ) {
                CandyIconBlob(Icons.Rounded.AccountBalanceWallet, CandyTone.Sky, size = 40.dp, tilt = -8f, solid = true)
                Spacer(Modifier.height(12.dp))
                Text(totalBalanceSemanticsPrefix, style = typography.caption, color = colors.secondaryText)
                CandyMoneyText(totalText, typography.cardBalance, colors.primaryText)
                Spacer(Modifier.height(8.dp))
                CandyStatusBadge(walletCaption, CandyTone.Sky)
            }

            // Savings jar: protected balance with goal-allocation ring
            CandyBubbleCard(
                tone = CandyTone.Sunny,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .privacySafeAmountSemantics(protectedSavingsSemantics, privacy.isAnyMaskActive, savingsText),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 12.dp, bottomEnd = 28.dp),
                onClick = onOpenSavingsGoals,
                onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_savings_goals_1019)
            ) {
                CandyProgressRing(fraction = goalFraction, tone = CandyTone.Sunny, size = 40.dp, stroke = 5.dp) {
                    Icon(Icons.Rounded.Savings, contentDescription = null, tint = candyTone(CandyTone.Sunny).ink, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(protectedSavingsSemantics, style = typography.caption, color = colors.secondaryText)
                CandyMoneyText(savingsText, typography.cardBalance, colors.primaryText)
                Spacer(Modifier.height(8.dp))
                CandyStatusBadge(
                    if (activeGoalsCount > 0) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_goals_set_summary, activeGoalsCount, (goalFraction * 100).toInt())
                    else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_protected),
                    CandyTone.Sunny
                )
            }
        }

        // Bill ticket: current-cycle reserve with a perforated next-cycle stub
        val peach = candyTone(CandyTone.Peach)
        SpatialGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .privacySafeAmountSemantics("Current cycle reserved", privacy.isAnyMaskActive, reservedText),
            shape = CandyTicketShape(notchFraction = 0.66f),
            containerColor = peach.container,
            onClick = onOpenCommitments,
            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_commitments_ec1c)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(0.66f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CandyIconBlob(Icons.AutoMirrored.Rounded.ReceiptLong, CandyTone.Peach, size = 32.dp, tilt = 6f, solid = true)
                        Spacer(Modifier.width(8.dp))
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_reserved_cycle), style = typography.caption, color = colors.secondaryText, modifier = Modifier.weight(1f))
                        if (upcomingCount > 0) {
                            CandySticker(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_due_ab94, upcomingCount), tone = CandyTone.Coral, tilt = 4f)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    CandyMoneyText(reservedText, typography.largeBalance.copy(fontSize = 26.sp), colors.primaryText)
                    Text(
                        text = if (upcomingCount > 0) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_bill_due_cycle, upcomingCount)
                        else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_no_unpaid_bills_cycle),
                        style = typography.caption,
                        color = peach.ink
                    )
                }
                CandyPerforation(
                    color = peach.fill,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp)
                )
                Column(
                    modifier = Modifier.weight(0.34f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_next_cycle), style = typography.caption, color = colors.secondaryText)
                    CandyMoneyText(futureText, typography.transactionAmount, colors.primaryText, minorScale = 0.72f)
                    Text(
                        text = if (upcomingFutureCount > 0) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_not_reserved_count, upcomingFutureCount)
                        else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_nothing_yet),
                        style = typography.caption,
                        color = colors.secondaryText,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun SpatialPendingCommissionsCard(
    pendingCommissionsSen: Long,
    onClick: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current
    val amount = maskedBalance(pendingCommissionsSen)

    if (LocalVisualTheme.current.isClean) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .candyPressable(onClick = onClick, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_commissions_ac48))
                    .padding(vertical = 10.dp, horizontal = 2.dp)
                    .privacySafeAmountSemantics("Pending commissions, awaiting payout", privacy.isAnyMaskActive, amount),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.primaryAction.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = colors.primaryAction,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_pending_commissions), style = typography.transactionDescription, color = colors.primaryText)
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_awaiting_payout), style = typography.caption, color = colors.secondaryText)
                }
                Spacer(Modifier.width(8.dp))
                CandyMoneyText(amount, typography.transactionAmount, colors.primaryText, minorScale = 0.72f)
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            HorizontalDivider(color = colors.divider, thickness = 0.75.dp)
        }
        return
    }

    CandyBubbleCard(
        tone = CandyTone.Sunny,
        decor = CandyDecor.Corner,
        modifier = Modifier
            .fillMaxWidth()
            .privacySafeAmountSemantics("Pending commissions, awaiting payout", privacy.isAnyMaskActive, amount),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick,
        onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_commissions_ac48)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CandyIconBlob(Icons.Rounded.Payments, CandyTone.Sunny, size = 40.dp, tilt = 6f, solid = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_pending_commissions), style = typography.transactionDescription, color = colors.primaryText)
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_awaiting_payout_not_safe), style = typography.caption, color = colors.secondaryText)
            }
            Spacer(Modifier.width(8.dp))
            CandyMoneyText(amount, typography.transactionAmount, candyTone(CandyTone.Sunny).ink, minorScale = 0.72f)
        }
    }
}

@Composable
private fun SpatialUpcomingPaymentsPreviewSection(
    commitments: List<Commitment>,
    activeCycle: SalaryCycle?,
    isSamplePreview: Boolean,
    onViewAllCommitments: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current
    val previewItems = commitments.take(3)

    val isLiquidGlass = LocalVisualTheme.current.isClean
    Column(verticalArrangement = Arrangement.spacedBy(if (isLiquidGlass) 4.dp else 10.dp)) {
        HomeSectionHeader(
            title = if (isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_coming_up_sample_5205) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_coming_up_f582),
            count = commitments.size,
            actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_all_bills_649c),
            onAction = onViewAllCommitments
        )
        if (isLiquidGlass) {
            val listShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(listShape)
                    .background(colors.elevatedSurface)
                    .border(BorderStroke(0.75.dp, colors.divider), listShape)
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                previewItems.forEachIndexed { idx, commitment ->
                    if (idx > 0) {
                        HorizontalDivider(color = colors.divider, thickness = 0.75.dp)
                    }
                    val isInCurrentCycle = ObligationCalculator.isDueWithinHorizon(
                        dueDateEpochDay = commitment.dueDateEpochDay,
                        activeCycle = activeCycle
                    )
                    val remainingSen = (commitment.amountSen - commitment.paidSen.coerceAtLeast(0L)).coerceAtLeast(0L)
                    val cycleLabel = when {
                        commitment.status == CommitmentStatus.PAID -> "Paid"
                        isInCurrentCycle -> "This cycle"
                        else -> "Next cycle"
                    }
                    val dueSub = if (commitment.status == CommitmentStatus.PARTIALLY_PAID) {
                        "${DateTimeFormatters.formatEpochDay(commitment.dueDateEpochDay)} · Paid ${maskedAmount(commitment.paidSen)}"
                    } else {
                        "${DateTimeFormatters.formatEpochDay(commitment.dueDateEpochDay)} · $cycleLabel"
                    }
                    val formattedRemaining = maskedBalance(remainingSen)
                    val localDate = java.time.LocalDate.ofEpochDay(commitment.dueDateEpochDay)
                    val monthShort = localDate.month.name.take(3)
                    val dayStr = localDate.dayOfMonth.toString()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .candyPressable(onClick = onViewAllCommitments, onClickLabel = "Open ${commitment.title}")
                            .padding(vertical = 10.dp)
                            .privacySafeAmountSemantics(
                                label = "${commitment.title}, $dueSub",
                                isMasked = privacy.isAnyMaskActive,
                                visibleFormattedAmount = formattedRemaining
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .size(width = 42.dp, height = 42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.primaryAction.copy(alpha = if (colors.isDark) 0.16f else 0.10f)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = monthShort,
                                style = typography.caption.copy(fontSize = 9.sp, lineHeight = 10.sp),
                                color = colors.primaryAction,
                                maxLines = 1
                            )
                            Text(
                                text = dayStr,
                                style = typography.cardTitle.copy(fontSize = 15.sp, lineHeight = 16.sp),
                                color = colors.primaryText,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = commitment.title,
                                style = typography.transactionDescription,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dueSub,
                                style = typography.caption,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        CandyMoneyText(formattedRemaining, typography.transactionAmount, colors.primaryText, minorScale = 0.72f)
                    }
                }
            }
            return
        }
        SpatialGlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = SpatialGlassTier.Standard,
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
        ) {
        previewItems.forEach { commitment ->
            val isInCurrentCycle = ObligationCalculator.isDueWithinHorizon(
                dueDateEpochDay = commitment.dueDateEpochDay,
                activeCycle = activeCycle
            )
            val remainingSen = (commitment.amountSen - commitment.paidSen.coerceAtLeast(0L)).coerceAtLeast(0L)
            val (badgeLabel, tone) = when {
                commitment.status == CommitmentStatus.PAID -> "Paid" to CandyTone.Mint
                isInCurrentCycle -> "This cycle" to CandyTone.Coral
                else -> "Next cycle" to CandyTone.Sky
            }
            val dueSub = if (commitment.status == CommitmentStatus.PARTIALLY_PAID) {
                "Due ${DateTimeFormatters.formatEpochDay(commitment.dueDateEpochDay)} · Paid ${maskedAmount(commitment.paidSen)}"
            } else {
                "Due ${DateTimeFormatters.formatEpochDay(commitment.dueDateEpochDay)}"
            }
            val formattedRemaining = maskedBalance(remainingSen)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .candyPressable(onClick = onViewAllCommitments, onClickLabel = "Open ${commitment.title}")
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .privacySafeAmountSemantics(
                        label = "${commitment.title}, $dueSub, $badgeLabel",
                        isMasked = privacy.isAnyMaskActive,
                        visibleFormattedAmount = formattedRemaining
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CandyDateTile(epochDay = commitment.dueDateEpochDay, tone = tone)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = commitment.title,
                        style = typography.transactionDescription,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dueSub,
                        style = typography.caption,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    CandyMoneyText(formattedRemaining, typography.transactionAmount, colors.primaryText, minorScale = 0.72f)
                    Spacer(Modifier.height(4.dp))
                    CandyStatusBadge(badgeLabel, tone)
                }
            }
        }
        }
    }
}

private fun walletTone(token: PrismaticAccentToken): CandyTone = when (token) {
    PrismaticAccentToken.AQUA -> CandyTone.Mint
    PrismaticAccentToken.LAVENDER -> CandyTone.Coral
    PrismaticAccentToken.SKY_BLUE -> CandyTone.Sky
    PrismaticAccentToken.PEACH -> CandyTone.Peach
    PrismaticAccentToken.SLATE -> CandyTone.Sunny
}

private fun walletIcon(type: WalletType): ImageVector = when (type) {
    WalletType.CASH -> Icons.Rounded.Payments
    WalletType.BANK -> Icons.Rounded.AccountBalance
    WalletType.EWALLET -> Icons.Rounded.Smartphone
    WalletType.SAVINGS -> Icons.Rounded.Savings
}

@Composable
private fun walletTags(wallet: Wallet): List<String> = buildList {
    add(com.diniy.duit.core.locale.tr(wallet.type.displayName))
    if (!wallet.isIncludedInTotalBalance) add(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_hidden))
    else if (wallet.isExcludedFromSafeToSpend) add(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_protected))
    if (wallet.isArchived) add(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_archived))
}

@Composable
private fun SpatialWalletsPreviewSection(
    activeWallets: List<Wallet>,
    archivedCount: Int,
    isSamplePreview: Boolean,
    onSelectWallet: (Wallet) -> Unit,
    onAddWallet: () -> Unit,
    onViewAllWallets: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current
    val totalWalletsCount = activeWallets.size + archivedCount

    val isLiquidGlass = LocalVisualTheme.current.isClean
    Column(verticalArrangement = Arrangement.spacedBy(if (isLiquidGlass) 4.dp else 10.dp)) {
        HomeSectionHeader(
            title = if (isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_wallets_sample_71d1) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_wallets_98d5),
            count = activeWallets.size,
            subtitle = if (archivedCount > 0) "$archivedCount archived" else null,
            actionLabel = if (totalWalletsCount > 0) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_view_all_931e) else null,
            onAction = onViewAllWallets
        )
        if (activeWallets.isEmpty()) {
            SpatialCompactListRow(
                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_all_archived),
                subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_tap_to_view_x_archived_wallet_s_or_0572, archivedCount),
                trailingPrimaryText = "View All",
                trailingPrimaryColor = colors.primaryAction,
                onClick = onViewAllWallets
            )
        } else if (isLiquidGlass) {
            // Clean horizontal compact wallet strip (breaks vertical list monotony without pastel cards)
            val tileShape = RoundedCornerShape(20.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                activeWallets.take(6).forEach { wallet ->
                    val tags = walletTags(wallet)
                    val balance = maskedBalance(wallet.balanceSen)
                    val accentColor = when (wallet.type) {
                        WalletType.SAVINGS -> colors.income
                        WalletType.BANK -> colors.primaryAction
                        WalletType.EWALLET -> colors.savings
                        WalletType.CASH -> colors.warning
                    }
                    Column(
                        modifier = Modifier
                            .width(154.dp)
                            .fillMaxHeight()
                            .clip(tileShape)
                            .background(colors.elevatedSurface)
                            .border(BorderStroke(0.75.dp, colors.divider), tileShape)
                            .candyPressable(onClick = { onSelectWallet(wallet) }, onClickLabel = "Manage ${wallet.name}")
                            .padding(14.dp)
                            .privacySafeAmountSemantics(
                                label = "${wallet.name}, ${tags.joinToString(", ")}",
                                isMasked = privacy.isAnyMaskActive,
                                visibleFormattedAmount = balance
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.11f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = walletIcon(wallet.type),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = wallet.name,
                            style = typography.transactionDescription,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tags.joinToString(" · "),
                            style = typography.caption,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        CandyMoneyText(balance, typography.cardBalance.copy(fontSize = 17.sp), colors.primaryText)
                    }
                }
                if (!isSamplePreview) {
                    Column(
                        modifier = Modifier
                            .width(108.dp)
                            .fillMaxHeight()
                            .clip(tileShape)
                            .background(colors.baseSurface.copy(alpha = 0.72f))
                            .border(BorderStroke(0.75.dp, colors.divider), tileShape)
                            .candyPressable(onClick = onAddWallet, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_add_wallet))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.primaryAction,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_add_wallet),
                            style = typography.caption.copy(fontFamily = typography.cardTitle.fontFamily),
                            color = colors.primaryAction,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            // Wallet "pockets": a swipeable row of distinct candy cards.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                activeWallets.take(6).forEachIndexed { idx, wallet ->
                    val tone = walletTone(wallet.accentToken)
                    val tags = walletTags(wallet)
                    val balance = maskedBalance(wallet.balanceSen)
                    CandyBubbleCard(
                        tone = tone,
                        decor = CandyDecor.Corner,
                        modifier = Modifier
                            .width(156.dp)
                            .fillMaxHeight()
                            .privacySafeAmountSemantics("${wallet.name}, ${tags.joinToString(", ")}", privacy.isAnyMaskActive, balance),
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onSelectWallet(wallet) },
                        onClickLabel = "Manage ${wallet.name}"
                    ) {
                        CandyIconBlob(walletIcon(wallet.type), tone, size = 36.dp, tilt = if (idx % 2 == 0) -7f else 6f, solid = true)
                        Spacer(Modifier.height(12.dp))
                        Text(wallet.name, style = typography.transactionDescription, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tags.joinToString(" · "), style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        CandyMoneyText(balance, typography.cardBalance.copy(fontSize = 18.sp), colors.primaryText)
                    }
                }
                if (!isSamplePreview) {
                    val dash = colors.secondaryText.copy(alpha = 0.45f)
                    Column(
                        modifier = Modifier
                            .width(112.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .drawBehind {
                                drawRoundRect(
                                    color = dash,
                                    cornerRadius = CornerRadius(26.dp.toPx()),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                                    )
                                )
                            }
                            .candyPressable(onClick = onAddWallet, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_add_wallet))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CandyIconBlob(Icons.Rounded.Add, CandyTone.Coral, size = 40.dp, solid = true)
                        Spacer(Modifier.height(8.dp))
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_add_wallet), style = typography.caption, color = colors.primaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactWalletRowItem(
    wallet: Wallet,
    onClick: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current
    val tone = walletTone(wallet.accentToken)
    val tags = walletTags(wallet)
    val formattedBalance = maskedBalance(wallet.balanceSen)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .candyPressable(onClick = onClick, onClickLabel = "Manage ${wallet.name}")
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .privacySafeAmountSemantics(
                label = "${wallet.name}, ${tags.joinToString(", ")}",
                isMasked = privacy.isAnyMaskActive,
                visibleFormattedAmount = formattedBalance
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CandyIconBlob(walletIcon(wallet.type), tone, size = 38.dp, tilt = -5f, solid = true)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(wallet.name, style = typography.transactionDescription, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tags.joinToString(" · "), style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        CandyMoneyText(formattedBalance, typography.transactionAmount, colors.primaryText, minorScale = 0.72f)
    }
}

@Composable
private fun SpatialRecentTransactionsPreviewSection(
    transactions: List<FinanceTransaction>,
    walletsById: Map<Long, Wallet>,
    isSamplePreview: Boolean,
    onSelectTransaction: (FinanceTransaction) -> Unit,
    onViewAllActivity: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current

    val isLiquidGlass = LocalVisualTheme.current.isClean
    Column(verticalArrangement = Arrangement.spacedBy(if (isLiquidGlass) 4.dp else 10.dp)) {
        HomeSectionHeader(
            title = if (isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_recent_activity_sample_b988) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_recent_activity_72d5),
            actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_view_all_931e),
            onAction = onViewAllActivity
        )
        if (isLiquidGlass) {
            Column(modifier = Modifier.fillMaxWidth()) {
                transactions.forEachIndexed { idx, tx ->
                    if (idx > 0) {
                        HorizontalDivider(color = colors.divider, thickness = 0.75.dp)
                    }
                    val walletName = walletsById[tx.walletId]?.name ?: "Wallet"
                    val targetName = tx.targetWalletId?.let { walletsById[it]?.name }
                    val iconKey = CategoryIconMapper.inferIconKeyFromName(tx.category, tx.type)
                    val amountColor = when (tx.type) {
                        TransactionType.INCOME -> colors.income
                        TransactionType.EXPENSE -> colors.expense
                        TransactionType.TRANSFER -> colors.savings
                    }
                    val formattedAmount = if (privacy.isAnyMaskActive) {
                        PrivacyMask.MASKED_MYR
                    } else {
                        when (tx.type) {
                            TransactionType.INCOME -> MyrFormatter.format(tx.amountSen, includePlusSign = true)
                            TransactionType.EXPENSE -> MyrFormatter.format(-tx.amountSen)
                            TransactionType.TRANSFER -> MyrFormatter.format(tx.amountSen)
                        }
                    }
                    val subtitle = if (tx.type == TransactionType.TRANSFER && targetName != null) {
                        "$walletName → $targetName"
                    } else {
                        "${tx.category} · $walletName"
                    }
                    val dateLabel = DateTimeFormatters.formatDateOnly(tx.occurredAtEpochMs)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .candyPressable(onClick = { onSelectTransaction(tx) }, onClickLabel = "Inspect ${tx.title}")
                            .padding(vertical = 10.dp, horizontal = 2.dp)
                            .privacySafeAmountSemantics(
                                label = "${tx.title}, $subtitle, $dateLabel",
                                isMasked = privacy.isAnyMaskActive,
                                visibleFormattedAmount = formattedAmount
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val txIconTint = when (tx.type) {
                            TransactionType.INCOME -> colors.income
                            TransactionType.TRANSFER -> colors.savings
                            TransactionType.EXPENSE -> colors.primaryText
                        }
                        val txIconBg = when (tx.type) {
                            TransactionType.INCOME -> colors.income.copy(alpha = if (colors.isDark) 0.18f else 0.11f)
                            TransactionType.TRANSFER -> colors.savings.copy(alpha = if (colors.isDark) 0.18f else 0.11f)
                            TransactionType.EXPENSE -> colors.baseSurface
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(txIconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconMapper.iconFor(iconKey, tx.type),
                                contentDescription = null,
                                tint = txIconTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = typography.transactionDescription, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(subtitle, style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            CandyMoneyText(formattedAmount, typography.transactionAmount.copy(fontSize = 16.sp), amountColor, minorScale = 0.72f)
                            Text(dateLabel, style = typography.caption, color = colors.secondaryText, maxLines = 1)
                        }
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.75.dp)
            }
            return
        }
        SpatialGlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = SpatialGlassTier.Standard,
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
        ) {
            transactions.forEachIndexed { idx, tx ->
                val walletName = walletsById[tx.walletId]?.name ?: "Wallet"
                val targetName = tx.targetWalletId?.let { walletsById[it]?.name }
                val iconKey = CategoryIconMapper.inferIconKeyFromName(tx.category, tx.type)
                val tone = when (tx.type) {
                    TransactionType.INCOME -> CandyTone.Mint
                    TransactionType.EXPENSE -> CandyTone.Coral
                    TransactionType.TRANSFER -> CandyTone.Sunny
                }
                val amountColor = when (tx.type) {
                    TransactionType.INCOME -> colors.income
                    TransactionType.EXPENSE -> colors.expense
                    TransactionType.TRANSFER -> colors.savings
                }
                val formattedAmount = if (privacy.isAnyMaskActive) {
                    PrivacyMask.MASKED_MYR
                } else {
                    when (tx.type) {
                        TransactionType.INCOME -> MyrFormatter.format(tx.amountSen, includePlusSign = true)
                        TransactionType.EXPENSE -> MyrFormatter.format(-tx.amountSen)
                        TransactionType.TRANSFER -> MyrFormatter.format(tx.amountSen)
                    }
                }
                val subtitle = if (tx.type == TransactionType.TRANSFER && targetName != null) {
                    "$walletName → $targetName"
                } else {
                    "${tx.category} · $walletName"
                }
                val dateLabel = DateTimeFormatters.formatDateOnly(tx.occurredAtEpochMs)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .candyPressable(onClick = { onSelectTransaction(tx) }, onClickLabel = "Inspect ${tx.title}")
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .privacySafeAmountSemantics(
                            label = "${tx.title}, $subtitle, $dateLabel",
                            isMasked = privacy.isAnyMaskActive,
                            visibleFormattedAmount = formattedAmount
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CandyIconBlob(
                        icon = CategoryIconMapper.iconFor(iconKey, tx.type),
                        tone = tone,
                        size = 44.dp,
                        tilt = if (idx % 2 == 0) -6f else 5f
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.title, style = typography.transactionDescription, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        CandyMoneyText(formattedAmount, typography.transactionAmount.copy(fontSize = 16.sp), amountColor, minorScale = 0.72f)
                        Text(dateLabel, style = typography.caption, color = colors.secondaryText, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllWalletsBottomSheet(
    activeWallets: List<Wallet>,
    archivedWallets: List<Wallet>,
    isSamplePreview: Boolean,
    onSelectWallet: (Wallet) -> Unit,
    onAddWallet: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography

    SpatialGlassBottomSheetSurface(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_all_wallets),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_all_wallets_body),
        onDismissRequest = onDismiss
    ) {
        if (!isSamplePreview) {
            SpatialGlassButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_add_new_wallet),
                onClick = onAddWallet,
                variant = SpatialButtonVariant.Primary,
                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )
            // Room for the button's soft shadow before the first section title.
            Spacer(Modifier.height(if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) 20.dp else 14.dp))
        }

        val isLiquidGlass = LocalVisualTheme.current.isClean
        if (activeWallets.isNotEmpty()) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_active_wallets_x_b537, activeWallets.size),
                style = typography.cardTitle,
                color = colors.primaryText,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            if (isLiquidGlass) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    activeWallets.forEachIndexed { idx, wallet ->
                        if (idx > 0) {
                            HorizontalDivider(color = colors.divider, thickness = 0.75.dp)
                        }
                        CompactWalletRowItem(
                            wallet = wallet,
                            onClick = { onSelectWallet(wallet) }
                        )
                    }
                }
            } else {
                SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = SpatialGlassTier.Standard,
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    activeWallets.forEachIndexed { idx, wallet ->
                        if (idx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colors.divider
                            )
                        }
                        CompactWalletRowItem(
                            wallet = wallet,
                            onClick = { onSelectWallet(wallet) }
                        )
                    }
                }
            }
        }

        if (archivedWallets.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_archived_wallets_x_7d39, archivedWallets.size),
                style = typography.cardTitle,
                color = colors.secondaryText,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            if (isLiquidGlass) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    archivedWallets.forEachIndexed { idx, wallet ->
                        if (idx > 0) {
                            HorizontalDivider(color = colors.divider, thickness = 0.75.dp)
                        }
                        CompactWalletRowItem(
                            wallet = wallet,
                            onClick = { onSelectWallet(wallet) }
                        )
                    }
                }
            } else {
                SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = SpatialGlassTier.Subtle,
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    archivedWallets.forEachIndexed { idx, wallet ->
                        if (idx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colors.divider
                            )
                        }
                        CompactWalletRowItem(
                            wallet = wallet,
                            onClick = { onSelectWallet(wallet) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpatialIncomeExpenseSummarySection(
    incomeSen: Long,
    expenseSen: Long,
    onOpenActivity: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val netSen = incomeSen - expenseSen

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SpatialBentoSummaryRow(
            leftMetric = SpatialBentoMetricItem(
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_income_label),
                amountSen = incomeSen,
                accentColor = colors.income,
                isBalanceMask = true,
                onClick = onOpenActivity
            ),
            rightMetric = SpatialBentoMetricItem(
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_expense_label),
                amountSen = expenseSen,
                accentColor = colors.expense,
                isBalanceMask = true,
                onClick = onOpenActivity
            )
        )
        SpatialGlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = SpatialGlassTier.Subtle,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            onClick = onOpenActivity,
            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_activity_ledger)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_net_flow),
                    style = typography.caption,
                    color = colors.secondaryText
                )
                val privacy = LocalPrivacySettings.current
                val netText = if (privacy.isAnyMaskActive) {
                    PrivacyMask.MASKED_MYR
                } else {
                    MyrFormatter.format(netSen, includePlusSign = netSen > 0L)
                }
                Text(
                    text = netText,
                    style = typography.transactionAmount,
                    color = if (netSen >= 0L) colors.income else colors.expense
                )
            }
        }
    }
}

@Composable
private fun SpatialAutomationReviewCallout(
    pendingCount: Int,
    onClick: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    SpatialGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = SpatialGlassTier.Elevated,
        accentTint = colors.coral,
        onClick = onClick,
        onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_smart_automation)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isVerdeLight = LocalVisualTheme.current.isMatte && !colors.isDark
            val badgeBg = if (isVerdeLight) com.diniy.duit.core.ui.theme.LocalMatteTokens.current.accent else colors.coral.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
            val badgeTint = if (isVerdeLight) com.diniy.duit.core.ui.theme.LocalMatteTokens.current.onAccent else colors.coral
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoMode,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_auto_review_pending, pendingCount),
                    style = typography.cardTitle,
                    color = colors.primaryText
                )
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_auto_review_sub),
                    style = typography.caption,
                    color = colors.secondaryText
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SpatialHomeBudgetProgressSection(
    overview: com.diniy.duit.domain.calculator.BudgetPeriodOverview,
    onOpenBudgets: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val itemsToShow = buildList {
        overview.overallBudget?.let { add(it) }
        addAll(overview.categoryBudgets.take(if (overview.overallBudget != null) 1 else 2))
    }
    if (itemsToShow.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.home_budget_progress_title),
            subtitle = overview.periodLabel,
            actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_view_all_931e),
            onAction = onOpenBudgets
        )
        SpatialGlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = SpatialGlassTier.Standard,
            onClick = onOpenBudgets,
            onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_view_all_931e)
        ) {
            itemsToShow.forEachIndexed { idx, progress ->
                if (idx > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.divider)
                }
                val barColor = when (progress.warningLevel) {
                    com.diniy.duit.domain.model.BudgetWarningLevel.EXCEEDED -> colors.expense
                    com.diniy.duit.domain.model.BudgetWarningLevel.AT_LIMIT_100,
                    com.diniy.duit.domain.model.BudgetWarningLevel.APPROACHING_80 -> colors.warning
                    com.diniy.duit.domain.model.BudgetWarningLevel.SAFE -> colors.primaryAction
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = progress.budget.name.ifBlank { progress.budget.categoryName },
                            style = typography.transactionDescription,
                            color = colors.primaryText,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(
                                com.diniy.duit.R.string.home_spent_of_limit,
                                maskedBalance(progress.spentSen),
                                maskedBalance(progress.limitSen)
                            ),
                            style = typography.caption.copy(fontFeatureSettings = "tnum"),
                            color = colors.secondaryText
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress.progressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = barColor,
                        trackColor = colors.baseSurface
                    )
                }
            }
        }
    }
}

@Preview(name = "Home Sample Light", showBackground = true)
@Composable
private fun HomeDashboardLightPreview() {
    DuitTheme(themeMode = ThemeMode.LIGHT) {
        PrismaticBackground {
            HomeScreen(
                uiState = HomeUiState(
                    isLoading = false,
                    isSamplePreview = true,
                    themeMode = ThemeMode.LIGHT,
                    summary = SamplePreviewData.summary,
                    wallets = SamplePreviewData.wallets,
                    transactions = SamplePreviewData.transactions,
                    upcomingCommitments = SamplePreviewData.commitments
                ),
                contentPadding = PaddingValues(16.dp),
                onSelectTheme = {},
                onToggleSamplePreview = {},
                onAddWallet = { _, _, _, _, _, _, _, _ -> },
                onSelectWallet = {},
                onOpenTransactionEditor = {},
                onDismissError = {},
                onOpenCommissionCalculator = {}
            )
        }
    }
}

@Preview(name = "Home Sample Dark", showBackground = true)
@Composable
private fun HomeDashboardDarkPreview() {
    DuitTheme(themeMode = ThemeMode.DARK) {
        PrismaticBackground {
            HomeScreen(
                uiState = HomeUiState(
                    isLoading = false,
                    isSamplePreview = true,
                    themeMode = ThemeMode.DARK,
                    summary = SamplePreviewData.summary,
                    wallets = SamplePreviewData.wallets,
                    transactions = SamplePreviewData.transactions,
                    upcomingCommitments = SamplePreviewData.commitments
                ),
                contentPadding = PaddingValues(16.dp),
                onSelectTheme = {},
                onToggleSamplePreview = {},
                onAddWallet = { _, _, _, _, _, _, _, _ -> },
                onSelectWallet = {},
                onOpenTransactionEditor = {},
                onDismissError = {},
                onOpenCommissionCalculator = {}
            )
        }
    }
}

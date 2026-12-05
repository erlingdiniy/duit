package com.diniy.duit.feature.planning

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.text.style.TextOverflow
import com.diniy.duit.core.ui.components.candyToneFor
import com.diniy.duit.core.ui.components.candyTone
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyMoneyText
import com.diniy.duit.core.ui.components.CandyStatusBadge
import com.diniy.duit.core.ui.components.CandySticker
import com.diniy.duit.core.ui.components.CandyProgressRing
import com.diniy.duit.core.ui.components.CandyDecor
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.candyPressable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.state.maskedAmount
import com.diniy.duit.core.ui.state.maskedBalance
import com.diniy.duit.core.ui.components.FeatureFirstTimeGuideCard
import com.diniy.duit.core.ui.components.GlassCardTier
import com.diniy.duit.core.ui.components.PrismaticBadge
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticEmptyStateCard
import com.diniy.duit.core.ui.components.PrismaticErrorBanner
import com.diniy.duit.core.ui.components.PrismaticGlassCard
import com.diniy.duit.core.ui.components.PrismaticLoadingCard
import com.diniy.duit.core.ui.components.SamplePreviewBanner
import com.diniy.duit.core.ui.theme.LocalPrismaticGlass
import com.diniy.duit.core.util.DateTimeFormatters
import com.diniy.duit.domain.calculator.BudgetPeriodOverview
import com.diniy.duit.domain.calculator.BudgetProgress
import com.diniy.duit.domain.calculator.CompanyCommissionEstimate
import com.diniy.duit.domain.calculator.OverallSavingsOverview
import com.diniy.duit.domain.calculator.SavingsGoalProgress
import com.diniy.duit.domain.model.Budget
import com.diniy.duit.domain.model.BudgetPeriodType
import com.diniy.duit.domain.model.CommissionPayment
import com.diniy.duit.domain.model.CommissionRecord
import com.diniy.duit.domain.model.CommissionRuleVersion
import com.diniy.duit.domain.model.CommissionSource
import com.diniy.duit.domain.model.CommissionStatus
import com.diniy.duit.domain.model.Commitment
import com.diniy.duit.domain.model.CommitmentStatus
import com.diniy.duit.domain.model.DailySalesRecord
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.DebtRecord
import com.diniy.duit.domain.model.ObligationType
import com.diniy.duit.domain.model.PayLaterPlan
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.ReportingPeriodMode
import com.diniy.duit.domain.model.SalaryCycle
import com.diniy.duit.domain.model.SavingsGoal
import com.diniy.duit.domain.model.SavingsGoalStatus
import com.diniy.duit.feature.budgets.BudgetDetailSheet
import com.diniy.duit.feature.budgets.BudgetEditorSheet
import com.diniy.duit.feature.budgets.BudgetOverviewCard
import com.diniy.duit.feature.budgets.BudgetPeriodNavigator
import com.diniy.duit.feature.budgets.BudgetProgressCard
import com.diniy.duit.feature.budgets.BudgetWarningCalloutCard
import com.diniy.duit.feature.budgets.PlanningSectionPillBar
import com.diniy.duit.feature.budgets.PlanningSectionTab
import com.diniy.duit.feature.obligations.CommitmentDetailSheet
import com.diniy.duit.feature.obligations.CommitmentEditorSheet
import com.diniy.duit.feature.obligations.CommitmentObligationCard
import com.diniy.duit.feature.obligations.DebtDetailSheet
import com.diniy.duit.feature.obligations.DebtEditorSheet
import com.diniy.duit.feature.obligations.DebtRecordCard
import com.diniy.duit.feature.obligations.ObligationsOverviewGrid
import com.diniy.duit.feature.obligations.PayLaterDetailSheet
import com.diniy.duit.feature.obligations.PayLaterEditorSheet
import com.diniy.duit.feature.obligations.PayLaterPlanCard
import com.diniy.duit.feature.savings.SavingsActionMode
import com.diniy.duit.feature.savings.SavingsActionSheet
import com.diniy.duit.feature.savings.SavingsGoalDetailSheet
import com.diniy.duit.feature.savings.SavingsGoalEditorSheet
import com.diniy.duit.feature.savings.SavingsIconMapper
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanningScreen(
    uiState: PlanningUiState,
    contentPadding: PaddingValues,
    onShiftMonth: (Long) -> Unit,
    onSelectPeriodMode: (ReportingPeriodMode) -> Unit,
    onSaveSalaryCycle: (SalaryCycle, (String) -> Unit, () -> Unit) -> Unit,
    onDeleteSalaryCycle: (Long) -> Unit,
    onSaveDailySales: (DailySalesRecord, (String) -> Unit, () -> Unit) -> Unit,
    onDeleteDailySales: (Long) -> Unit,
    onSaveRuleVersion: (CommissionRuleVersion, (String) -> Unit, () -> Unit) -> Unit,
    onCreateSource: (String, PrismaticAccentToken, (String) -> Unit, () -> Unit) -> Unit,
    onRenameSource: (Long, String, PrismaticAccentToken, (String) -> Unit, () -> Unit) -> Unit,
    onToggleArchiveSource: (Long, Boolean) -> Unit,
    onSaveCommission: (CommissionRecord, () -> Unit, (String) -> Unit) -> Unit,
    onDeleteCommission: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onRecordPayment: (CommissionPayment, Boolean, () -> Unit, (String) -> Unit) -> Unit,
    onDeletePayment: (Long, (String) -> Unit) -> Unit,
    onSaveSavingsGoal: (SavingsGoal, () -> Unit, (String) -> Unit) -> Unit,
    onCompleteSavingsGoal: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onArchiveSavingsGoal: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onDeleteSavingsGoal: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onAllocateToGoal: (Long, Long, Long, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onTransferToProtectedAndAllocate: (Long, Long, Long, Long, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onWithdrawFromGoal: (Long, Long, Long, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onTransferGoalToSpending: (Long, Long, Long, Long, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onReassignGoalAllocation: (Long, Long, Long, Long, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onSelectBudgetPeriodType: (BudgetPeriodType) -> Unit,
    onShiftBudgetPeriod: (Int) -> Unit,
    onSaveBudget: (Budget, () -> Unit, (String) -> Unit) -> Unit,
    onSetBudgetArchived: (Long, Boolean, () -> Unit, (String) -> Unit) -> Unit,
    onDeleteBudget: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onCopyPreviousMonthBudgets: (() -> Unit, (String) -> Unit) -> Unit,
    onSaveCommitmentDetail: (Commitment, () -> Unit, (String) -> Unit) -> Unit,
    challenges: com.diniy.duit.feature.savings.challenges.SavingsChallengesBinding? = null,
    taxPocket: com.diniy.duit.feature.tax.TaxPocketBinding? = null,
    onSetCommitmentArchived: (Long, Boolean, () -> Unit, (String) -> Unit) -> Unit,
    onDeleteCommitment: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onRecordCommitmentPayment: (Long, Long, Long, String, Long, String, () -> Unit, (String) -> Unit) -> Unit,
    onOpenNextCommitmentOccurrence: (Long, () -> Unit, (String) -> Unit) -> Unit = { _, _, _ -> },
    onSavePayLaterPlan: (PayLaterPlan, () -> Unit, (String) -> Unit) -> Unit,
    onSetPayLaterArchived: (Long, Boolean, () -> Unit, (String) -> Unit) -> Unit,
    onDeletePayLaterPlan: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onRecordPayLaterPayment: (Long, Long, Long, String, Long, String, () -> Unit, (String) -> Unit) -> Unit,
    onSaveDebt: (DebtRecord, () -> Unit, (String) -> Unit) -> Unit,
    onSetDebtArchived: (Long, Boolean, () -> Unit, (String) -> Unit) -> Unit,
    onDeleteDebt: (Long, () -> Unit, (String) -> Unit) -> Unit,
    onRecordDebtSettlement: (Long, Long, Long, String, Long, String, () -> Unit, (String) -> Unit) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenFinancialPreferences: () -> Unit = {},
    requestCommissionSection: Boolean = false,
    /** False hides commission tools only; salary cycles and all records stay as they are. */
    commissionEnabled: Boolean = true,
    onConsumeCommissionSection: () -> Unit = {},
    onEnablePreview: () -> Unit,
    onExitPreview: () -> Unit,
    onDismissError: () -> Unit,
    requestedSectionTab: PlanningSectionTab? = null,
    onConsumeRequestedSectionTab: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalPrismaticGlass.current
    var selectedSectionTab by rememberSaveable { mutableStateOf(PlanningSectionTab.GOALS) }
    androidx.compose.runtime.LaunchedEffect(requestedSectionTab) {
        if (requestedSectionTab != null) {
            selectedSectionTab = requestedSectionTab
            onConsumeRequestedSectionTab()
        }
    }
    var showCycleSheet by rememberSaveable { mutableStateOf(false) }
    val celebrate = com.diniy.duit.core.ui.components.LocalCandyCelebrate.current
    // v1.1.1 (public edition): success feedback for money actions that had none. Personal edition unchanged.
    val celebratePublic: (String) -> Unit = { if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) celebrate(it) }
    // Phase 7B: one Bills & Commitments section visible at a time (less scrolling).
    var billsSection by rememberSaveable { mutableStateOf(BillsSection.BILLS) }
    androidx.compose.runtime.LaunchedEffect(requestCommissionSection) {
        if (requestCommissionSection) {
            selectedSectionTab = PlanningSectionTab.COMMITMENTS
            billsSection = BillsSection.INCOME
            onConsumeCommissionSection()
        }
    }
    var showDailySalesSheet by rememberSaveable { mutableStateOf(false) }
    var showRuleEditorSheet by rememberSaveable { mutableStateOf(false) }
    var showSourcesSheet by rememberSaveable { mutableStateOf(false) }
    var showCommissionEditor by rememberSaveable { mutableStateOf(false) }
    var editingCommissionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var payingCommissionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showGoalEditor by rememberSaveable { mutableStateOf(false) }
    var editingGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var inspectedGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var actionSheetMode by rememberSaveable { mutableStateOf<SavingsActionMode?>(null) }
    var actionGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showInactiveGoals by rememberSaveable { mutableStateOf(false) }
    var showChallenges by rememberSaveable { mutableStateOf(false) }
    var showTaxPocket by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(selectedSectionTab, billsSection) {
        val feature = when (selectedSectionTab) {
            PlanningSectionTab.GOALS -> com.diniy.duit.analytics.AnalyticsFeature.SAVINGS_GOALS
            PlanningSectionTab.BUDGETS -> com.diniy.duit.analytics.AnalyticsFeature.BUDGETS
            PlanningSectionTab.COMMITMENTS -> if (billsSection == BillsSection.INCOME && commissionEnabled) {
                com.diniy.duit.analytics.AnalyticsFeature.COMMISSION_TRACKING
            } else {
                com.diniy.duit.analytics.AnalyticsFeature.BILLS_AND_DEBT
            }
        }
        com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(feature)
    }
    androidx.compose.runtime.LaunchedEffect(showChallenges) {
        if (showChallenges) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.SAVINGS_CHALLENGES)
        }
    }
    androidx.compose.runtime.LaunchedEffect(showTaxPocket) {
        if (showTaxPocket) {
            com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(com.diniy.duit.analytics.AnalyticsFeature.MY_TAX_POCKET)
        }
    }
    var openChallengeId by rememberSaveable { mutableStateOf<Long?>(null) }
    // null = closed, 0 = new challenge, otherwise the id being edited.
    var editingChallengeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showBudgetEditor by rememberSaveable { mutableStateOf(false) }
    var editingBudgetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var inspectedBudgetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showBudgetHistory by rememberSaveable { mutableStateOf(false) }
    var showCommitmentEditor by rememberSaveable { mutableStateOf(false) }
    var editingCommitmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var inspectedCommitmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showArchivedCommitments by rememberSaveable { mutableStateOf(false) }
    var showPayLaterEditor by rememberSaveable { mutableStateOf(false) }
    var editingPayLaterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var inspectedPayLaterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showArchivedPayLater by rememberSaveable { mutableStateOf(false) }
    var showDebtEditor by rememberSaveable { mutableStateOf(false) }
    var editingDebtId by rememberSaveable { mutableStateOf<Long?>(null) }
    var inspectedDebtId by rememberSaveable { mutableStateOf<Long?>(null) }
    var debtFilterDirection by rememberSaveable { mutableStateOf<DebtDirection?>(null) }
    var showArchivedDebts by rememberSaveable { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(
        enabled = com.diniy.duit.core.ui.state.LocalIsTabActive.current && !showTaxPocket && (
            showChallenges ||
                onBack != null ||
                selectedSectionTab != PlanningSectionTab.GOALS ||
                billsSection != BillsSection.BILLS
            )
    ) {
        when {
            selectedSectionTab == PlanningSectionTab.GOALS && showChallenges -> showChallenges = false
            onBack != null -> onBack()
            selectedSectionTab == PlanningSectionTab.COMMITMENTS && billsSection != BillsSection.BILLS -> billsSection = BillsSection.BILLS
            else -> selectedSectionTab = PlanningSectionTab.GOALS
        }
    }

    if (showTaxPocket && taxPocket != null) {
        com.diniy.duit.feature.tax.MyTaxPocketScreen(
            binding = taxPocket,
            onClose = { showTaxPocket = false }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "planning_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    com.diniy.duit.core.ui.components.SpatialGlassIconButton(
                        icon = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_back),
                        onClick = onBack
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.nav_planning),
                        style = com.diniy.duit.core.ui.theme.SpatialTheme.typography.screenHeading,
                        color = com.diniy.duit.core.ui.theme.SpatialTheme.colors.primaryText,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_savings_budgets_bills),
                        style = com.diniy.duit.core.ui.theme.SpatialTheme.typography.supportingInfo,
                        color = com.diniy.duit.core.ui.theme.SpatialTheme.colors.secondaryText,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                // Phase 11G: shared Mint Bubble button (opens money preferences, as before)
                com.diniy.duit.core.ui.components.CandyMintIconButton(
                    icon = androidx.compose.material.icons.Icons.Rounded.Tune,
                    contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_money_preferences),
                    onClick = onOpenFinancialPreferences,
                    pressedTilt = 0f
                )
            }
        }

        // Second row: cycle selector + Categories (scrolls sideways instead of wrapping on small screens)
        item(key = "planning_header_controls", contentType = "header_controls") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.diniy.duit.core.ui.components.SpatialGlassPill(
                    label = uiState.activeCycle?.label ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_salary_cycles),
                    accentColor = com.diniy.duit.core.ui.theme.SpatialTheme.colors.aqua,
                    onClick = { showCycleSheet = true }
                )
                com.diniy.duit.core.ui.components.SpatialGlassPill(
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_categories),
                    accentColor = com.diniy.duit.core.ui.theme.SpatialTheme.colors.lavender,
                    onClick = onOpenCategories
                )
            }
        }

        item(key = "planning_tabs", contentType = "pill_tabs") {
            PlanningSectionPillBar(
                selectedTab = selectedSectionTab,
                onSelectTab = { selectedSectionTab = it }
            )
        }

        if (taxPocket != null) {
            item(key = "my_tax_pocket_shortcut", contentType = "shortcut_card") {
                val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
                val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
                val isLiquidGlass = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean
                if (isLiquidGlass) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .candyPressable(
                                onClick = { showTaxPocket = true },
                                onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_my_tax_pocket_37a7)
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.income.copy(alpha = if (colors.isDark) 0.16f else 0.11f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_my_tax_pocket),
                                style = typography.transactionDescription,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_tax_relief_receipts),
                                style = typography.caption,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.secondaryText.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    HorizontalDivider(color = colors.divider)
                } else {
                    CandyBubbleCard(
                        tone = CandyTone.Mint,
                        decor = CandyDecor.Corner,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { showTaxPocket = true },
                        onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_my_tax_pocket_37a7)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CandyIconBlob(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                tone = CandyTone.Mint,
                                size = 38.dp,
                                tilt = -4f,
                                solid = true
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_my_tax_pocket),
                                    style = typography.transactionDescription,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_tax_relief_receipts),
                                    style = typography.caption,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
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
            }
        }

        item(key = "preview_banner", contentType = "banner") {
            AnimatedVisibility(visible = uiState.isSamplePreview) {
                SamplePreviewBanner(onExitPreview = onExitPreview)
            }
        }

        if (uiState.errorMessage != null) {
            item(key = "error", contentType = "error") {
                PrismaticErrorBanner(
                    message = uiState.errorMessage,
                    onDismiss = onDismissError
                )
            }
        }

        if (uiState.isLoading) {
            item(key = "loading", contentType = "loading") { PrismaticLoadingCard() }
        } else {
            when (selectedSectionTab) {
                PlanningSectionTab.GOALS -> {
                    // Public edition: Savings shows Goals or Challenges (plans on goals; progress = real deposits).
                    if (challenges != null) item(key = "savings_view_toggle", contentType = "toggle") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.diniy.duit.core.ui.components.SpatialGlassPill(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_goals), selected = !showChallenges, onClick = { showChallenges = false })
                            com.diniy.duit.core.ui.components.SpatialGlassPill(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_challenges), selected = showChallenges, onClick = { showChallenges = true })
                        }
                    }
                    if (challenges != null && showChallenges) {
                        item(key = "savings_challenges", contentType = "challenges") {
                            com.diniy.duit.feature.savings.challenges.SavingsChallengesSection(
                                state = challenges.state,
                                isPreview = uiState.isSamplePreview,
                                onCreate = { editingChallengeId = 0L },
                                onOpen = { openChallengeId = it },
                                onRetry = challenges.onRetry
                            )
                        }
                    } else {
                    // 0. Savings Goals & Protected Savings Section
                    item(key = "savings_header", contentType = "section_heading") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_savings_goals_sample_d5f2) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_savings_goals_f9bd),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (!uiState.isSamplePreview) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (uiState.savingsGoals.any { it.status == SavingsGoalStatus.ACTIVE }) {
                                        PrismaticButton(
                                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_move_funds),
                                            onClick = {
                                                actionGoalId = null
                                                actionSheetMode = SavingsActionMode.ALLOCATE
                                            },
                                            variant = PrismaticButtonVariant.Ghost
                                        )
                                    }
                                    PrismaticButton(
                                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_new_goal),
                                        onClick = {
                                            editingGoalId = null
                                            showGoalEditor = true
                                        },
                                        variant = PrismaticButtonVariant.Secondary
                                    )
                                }
                            }
                        }
                    }

                    item(key = "savings_overview_card", contentType = "savings_overview") {
                        SavingsOverviewDashboardCard(overview = uiState.savingsOverview)
                    }

                    val activeGoalProgress = uiState.savingsGoalProgressList.filter {
                        it.goal.status == SavingsGoalStatus.ACTIVE
                    }
                    val inactiveGoalProgress = uiState.savingsGoalProgressList.filter {
                        it.goal.status != SavingsGoalStatus.ACTIVE
                    }

                    if (activeGoalProgress.isEmpty() && inactiveGoalProgress.isEmpty()) {
                        item(key = "savings_empty", contentType = "empty") {
                            FeatureFirstTimeGuideCard(
                                icon = Icons.Rounded.Savings,
                                title = androidx.compose.ui.res.stringResource(R.string.guide_savings_title),
                                description = androidx.compose.ui.res.stringResource(R.string.guide_savings_desc),
                                highlights = listOf(
                                    androidx.compose.ui.res.stringResource(R.string.guide_savings_h1),
                                    androidx.compose.ui.res.stringResource(R.string.guide_savings_h2)
                                ),
                                actionLabel = if (!uiState.isSamplePreview) androidx.compose.ui.res.stringResource(R.string.t_create_goal_8327) else null,
                                onAction = if (!uiState.isSamplePreview) {
                                    {
                                        editingGoalId = null
                                        showGoalEditor = true
                                    }
                                } else null,
                                tone = CandyTone.Sunny
                            )
                        }
                    } else {
                        items(
                            items = activeGoalProgress,
                            key = { "savings_goal_${it.goal.id}" },
                            contentType = { "savings_goal_row" }
                        ) { goalProgress ->
                            SavingsGoalCard(
                                progress = goalProgress,
                                isPreview = uiState.isSamplePreview,
                                onInspect = { inspectedGoalId = goalProgress.goal.id },
                                onQuickAdd = {
                                    actionGoalId = goalProgress.goal.id
                                    actionSheetMode = SavingsActionMode.ALLOCATE
                                }
                            )
                        }

                        if (inactiveGoalProgress.isNotEmpty()) {
                            item(key = "inactive_goals_toggle", contentType = "toggle") {
                                PrismaticButton(
                                    text = if (showInactiveGoals) {
                                        "Hide Completed & Archived (${inactiveGoalProgress.size})"
                                    } else {
                                        "Show Completed & Archived (${inactiveGoalProgress.size})"
                                    },
                                    onClick = { showInactiveGoals = !showInactiveGoals },
                                    variant = PrismaticButtonVariant.Ghost
                                )
                            }
                            if (showInactiveGoals) {
                                items(
                                    items = inactiveGoalProgress,
                                    key = { "savings_goal_${it.goal.id}" },
                                    contentType = { "savings_goal_row" }
                                ) { goalProgress ->
                                    SavingsGoalCard(
                                        progress = goalProgress,
                                        isPreview = uiState.isSamplePreview,
                                        onInspect = { inspectedGoalId = goalProgress.goal.id },
                                        onQuickAdd = null
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                PlanningSectionTab.BUDGETS -> {
                    item(key = "budgets_header", contentType = "section_heading") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_budgets_sample_f898) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_budgets_c13c),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (!uiState.isSamplePreview) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (uiState.budgetPeriodType == BudgetPeriodType.MONTHLY &&
                                        uiState.previousMonthHasBudgets &&
                                        uiState.budgetOverview.overallBudget == null &&
                                        uiState.budgetOverview.categoryBudgets.isEmpty()
                                    ) {
                                        PrismaticButton(
                                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_copy_last_month),
                                            onClick = { onCopyPreviousMonthBudgets({}, {}) },
                                            variant = PrismaticButtonVariant.Ghost
                                        )
                                    }
                                    PrismaticButton(
                                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_new_budget),
                                        onClick = {
                                            editingBudgetId = null
                                            showBudgetEditor = true
                                        },
                                        variant = PrismaticButtonVariant.Secondary
                                    )
                                }
                            }
                        }
                    }

                    item(key = "budget_period_nav", contentType = "controls") {
                        BudgetPeriodNavigator(
                            periodType = uiState.budgetPeriodType,
                            selectedMonth = uiState.budgetSelectedMonth,
                            selectedCycle = uiState.budgetSelectedCycle,
                            salaryCycles = uiState.salaryCycles,
                            onSelectPeriodType = onSelectBudgetPeriodType,
                            onShiftPeriod = onShiftBudgetPeriod
                        )
                    }

                    if (uiState.budgetOverview.exceededCount > 0 ||
                        uiState.budgetOverview.warningCount100 > 0 ||
                        uiState.budgetOverview.warningCount80 > 0
                    ) {
                        item(key = "budget_warning_banner", contentType = "warning") {
                            BudgetWarningCalloutCard(overview = uiState.budgetOverview)
                        }
                    }

                    item(key = "budget_overview_card", contentType = "budget_overview") {
                        BudgetOverviewCard(overview = uiState.budgetOverview)
                    }

                    val overall = uiState.budgetOverview.overallBudget
                    val categoryBudgets = uiState.budgetOverview.categoryBudgets
                    val periodBudgets = buildList {
                        if (overall != null) add(overall)
                        addAll(categoryBudgets)
                    }

                    if (periodBudgets.isEmpty()) {
                        item(key = "budgets_empty", contentType = "empty") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FeatureFirstTimeGuideCard(
                                    icon = Icons.Rounded.PieChart,
                                    title = androidx.compose.ui.res.stringResource(R.string.guide_budget_title),
                                    description = androidx.compose.ui.res.stringResource(R.string.guide_budget_desc),
                                    highlights = listOf(
                                        androidx.compose.ui.res.stringResource(R.string.guide_budget_h1),
                                        androidx.compose.ui.res.stringResource(R.string.guide_budget_h2)
                                    ),
                                    actionLabel = if (!uiState.isSamplePreview) androidx.compose.ui.res.stringResource(R.string.t_create_budget_3cf8) else null,
                                    onAction = if (!uiState.isSamplePreview) {
                                        {
                                            editingBudgetId = null
                                            showBudgetEditor = true
                                        }
                                    } else null,
                                    tone = CandyTone.Coral
                                )
                                if (!uiState.isSamplePreview) {
                                    PrismaticButton(
                                        text = androidx.compose.ui.res.stringResource(R.string.t_view_sample_74dc),
                                        onClick = onEnablePreview,
                                        variant = PrismaticButtonVariant.Ghost,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = periodBudgets,
                            key = { "budget_row_${it.budget.id}" },
                            contentType = { "budget_row" }
                        ) { progress ->
                            BudgetProgressCard(
                                progress = progress,
                                categories = uiState.categories,
                                showPeriodTag = false,
                                onClick = { inspectedBudgetId = progress.budget.id }
                            )
                        }
                    }

                    if (uiState.budgetHistory.isNotEmpty()) {
                        item(key = "budget_history_toggle", contentType = "toggle") {
                            PrismaticButton(
                                text = if (showBudgetHistory) {
                                    "Hide History & Archived (${uiState.budgetHistory.size})"
                                } else {
                                    "Show History & Archived (${uiState.budgetHistory.size})"
                                },
                                onClick = { showBudgetHistory = !showBudgetHistory },
                                variant = PrismaticButtonVariant.Ghost
                            )
                        }
                        if (showBudgetHistory) {
                            items(
                                items = uiState.budgetHistory,
                                key = { "budget_hist_${it.budget.id}" },
                                contentType = { "budget_row" }
                            ) { progress ->
                                BudgetProgressCard(
                                    progress = progress,
                                    categories = uiState.categories,
                                    showPeriodTag = true,
                                    onClick = { inspectedBudgetId = progress.budget.id }
                                )
                            }
                        }
                    }
                }

                PlanningSectionTab.COMMITMENTS -> {
                    // 1. Obligations Overview Cards
                    item(key = "obligations_overview", contentType = "overview") {
                        ObligationsOverviewGrid(overview = uiState.obligationsOverview)
                    }

                    item(key = "bills_sections", contentType = "filter_chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BillsSection.entries.forEach { section ->
                                com.diniy.duit.core.ui.components.SpatialGlassPill(
                                    label = if (section == BillsSection.INCOME && !commissionEnabled) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_salary_only) else com.diniy.duit.core.locale.tr(section.label),
                                    selected = billsSection == section,
                                    onClick = { billsSection = section }
                                )
                            }
                        }
                    }

                    if (billsSection == BillsSection.BILLS) {

                    // 2. Monthly & Fixed Commitments
                    item(key = "commitments_title", contentType = "section_heading") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_commitments_sample_c126) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_monthly_commitments_db8d),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (!uiState.isSamplePreview) {
                                PrismaticButton(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_109b9),
                                    onClick = {
                                        editingCommitmentId = null
                                        showCommitmentEditor = true
                                    },
                                    variant = PrismaticButtonVariant.Secondary
                                )
                            }
                        }
                    }

                    val activeCommitments = uiState.commitmentSummaries.filter { !it.commitment.isArchived }
                    val archivedCommitments = uiState.commitmentSummaries.filter { it.commitment.isArchived }

                    if (activeCommitments.isEmpty()) {
                        item(key = "commitments_empty", contentType = "empty") {
                            FeatureFirstTimeGuideCard(
                                icon = Icons.Rounded.CalendarToday,
                                title = androidx.compose.ui.res.stringResource(R.string.guide_bills_title),
                                description = androidx.compose.ui.res.stringResource(R.string.guide_bills_desc),
                                highlights = listOf(
                                    androidx.compose.ui.res.stringResource(R.string.guide_bills_h1),
                                    androidx.compose.ui.res.stringResource(R.string.guide_bills_h2)
                                ),
                                actionLabel = if (!uiState.isSamplePreview) androidx.compose.ui.res.stringResource(R.string.t_add_commitment_0f04) else null,
                                onAction = if (!uiState.isSamplePreview) {
                                    {
                                        editingCommitmentId = null
                                        showCommitmentEditor = true
                                    }
                                } else null,
                                tone = CandyTone.Sky
                            )
                        }
                    } else {
                        items(
                            items = activeCommitments,
                            key = { "plan_commitment_${it.commitment.id}" },
                            contentType = { "commitment_row" }
                        ) { summary ->
                            CommitmentObligationCard(
                                summary = summary,
                                onClick = { inspectedCommitmentId = summary.commitment.id }
                            )
                        }
                    }

                    if (archivedCommitments.isNotEmpty()) {
                        item(key = "archived_commitments_toggle", contentType = "toggle") {
                            PrismaticButton(
                                text = if (showArchivedCommitments) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_hide_archived_commitments, archivedCommitments.size)
                                else "Show Archived Commitments (${archivedCommitments.size})",
                                onClick = { showArchivedCommitments = !showArchivedCommitments },
                                variant = PrismaticButtonVariant.Ghost
                            )
                        }
                        if (showArchivedCommitments) {
                            items(
                                items = archivedCommitments,
                                key = { "arch_commitment_${it.commitment.id}" },
                                contentType = { "commitment_row" }
                            ) { summary ->
                                CommitmentObligationCard(
                                    summary = summary,
                                    onClick = { inspectedCommitmentId = summary.commitment.id }
                                )
                            }
                        }
                    }

                    }

                    if (billsSection == BillsSection.PAYLATER) {
                    // 3. PayLater & Instalments
                    item(key = "paylater_title", contentType = "section_heading") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_paylater_instalments_sample_912c) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_paylater_instalments_312d),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (!uiState.isSamplePreview) {
                                PrismaticButton(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_plan),
                                    onClick = {
                                        editingPayLaterId = null
                                        showPayLaterEditor = true
                                    },
                                    variant = PrismaticButtonVariant.Secondary
                                )
                            }
                        }
                    }

                    val activePayLater = uiState.payLaterSummaries.filter { !it.plan.isArchived }
                    val archivedPayLater = uiState.payLaterSummaries.filter { it.plan.isArchived }

                    if (activePayLater.isEmpty()) {
                        item(key = "paylater_empty", contentType = "empty") {
                            FeatureFirstTimeGuideCard(
                                icon = Icons.Rounded.CreditCard,
                                title = androidx.compose.ui.res.stringResource(R.string.guide_paylater_title),
                                description = androidx.compose.ui.res.stringResource(R.string.guide_paylater_desc),
                                highlights = listOf(
                                    androidx.compose.ui.res.stringResource(R.string.guide_paylater_h1),
                                    androidx.compose.ui.res.stringResource(R.string.guide_paylater_h2)
                                ),
                                actionLabel = if (!uiState.isSamplePreview) androidx.compose.ui.res.stringResource(R.string.t_add_plan_47b2) else null,
                                onAction = if (!uiState.isSamplePreview) {
                                    {
                                        editingPayLaterId = null
                                        showPayLaterEditor = true
                                    }
                                } else null,
                                tone = CandyTone.Peach
                            )
                        }
                    } else {
                        items(
                            items = activePayLater,
                            key = { "paylater_${it.plan.id}" },
                            contentType = { "paylater_row" }
                        ) { summary ->
                            PayLaterPlanCard(
                                summary = summary,
                                onClick = { inspectedPayLaterId = summary.plan.id }
                            )
                        }
                    }

                    if (archivedPayLater.isNotEmpty()) {
                        item(key = "archived_paylater_toggle", contentType = "toggle") {
                            PrismaticButton(
                                text = if (showArchivedPayLater) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_hide_archived_paylater, archivedPayLater.size)
                                else "Show Archived PayLater (${archivedPayLater.size})",
                                onClick = { showArchivedPayLater = !showArchivedPayLater },
                                variant = PrismaticButtonVariant.Ghost
                            )
                        }
                        if (showArchivedPayLater) {
                            items(
                                items = archivedPayLater,
                                key = { "arch_paylater_${it.plan.id}" },
                                contentType = { "paylater_row" }
                            ) { summary ->
                                PayLaterPlanCard(
                                    summary = summary,
                                    onClick = { inspectedPayLaterId = summary.plan.id }
                                )
                            }
                        }
                    }

                    }

                    if (billsSection == BillsSection.DEBTS) {
                    // 4. Debt Tracker (I Owe & Owed to Me)
                    item(key = "debts_title", contentType = "section_heading") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_debt_tracker_sample_210b) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_debt_tracker_e0ff),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (!uiState.isSamplePreview) {
                                PrismaticButton(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_debt),
                                    onClick = {
                                        editingDebtId = null
                                        showDebtEditor = true
                                    },
                                    variant = PrismaticButtonVariant.Secondary
                                )
                            }
                        }
                    }

                    item(key = "debt_direction_filters", contentType = "filter_chips") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = debtFilterDirection == null,
                                onClick = { debtFilterDirection = null },
                                label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_all)) }
                            )
                            FilterChip(
                                selected = debtFilterDirection == DebtDirection.I_OWE,
                                onClick = { debtFilterDirection = DebtDirection.I_OWE },
                                label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_i_owe)) }
                            )
                            FilterChip(
                                selected = debtFilterDirection == DebtDirection.OWED_TO_ME,
                                onClick = { debtFilterDirection = DebtDirection.OWED_TO_ME },
                                label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_owed_to_me)) }
                            )
                        }
                    }

                    val activeDebts = uiState.debtSummaries.filter {
                        !it.debt.isArchived && (debtFilterDirection == null || it.debt.direction == debtFilterDirection)
                    }
                    val archivedDebts = uiState.debtSummaries.filter { it.debt.isArchived }

                    if (activeDebts.isEmpty()) {
                        item(key = "debts_empty", contentType = "empty") {
                            FeatureFirstTimeGuideCard(
                                icon = Icons.Rounded.Handshake,
                                title = androidx.compose.ui.res.stringResource(R.string.guide_debts_title),
                                description = androidx.compose.ui.res.stringResource(R.string.guide_debts_desc),
                                highlights = listOf(
                                    androidx.compose.ui.res.stringResource(R.string.guide_debts_h1),
                                    androidx.compose.ui.res.stringResource(R.string.guide_debts_h2)
                                ),
                                actionLabel = if (!uiState.isSamplePreview) androidx.compose.ui.res.stringResource(R.string.t_add_debt_0b99) else null,
                                onAction = if (!uiState.isSamplePreview) {
                                    {
                                        editingDebtId = null
                                        showDebtEditor = true
                                    }
                                } else null,
                                tone = CandyTone.Mint
                            )
                        }
                    } else {
                        items(
                            items = activeDebts,
                            key = { "debt_${it.debt.id}" },
                            contentType = { "debt_row" }
                        ) { summary ->
                            DebtRecordCard(
                                summary = summary,
                                onClick = { inspectedDebtId = summary.debt.id }
                            )
                        }
                    }

                    if (archivedDebts.isNotEmpty()) {
                        item(key = "archived_debts_toggle", contentType = "toggle") {
                            PrismaticButton(
                                text = if (showArchivedDebts) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_hide_archived_debts, archivedDebts.size)
                                else "Show Archived Debts (${archivedDebts.size})",
                                onClick = { showArchivedDebts = !showArchivedDebts },
                                variant = PrismaticButtonVariant.Ghost
                            )
                        }
                        if (showArchivedDebts) {
                            items(
                                items = archivedDebts,
                                key = { "arch_debt_${it.debt.id}" },
                                contentType = { "debt_row" }
                            ) { summary ->
                                DebtRecordCard(
                                    summary = summary,
                                    onClick = { inspectedDebtId = summary.debt.id }
                                )
                            }
                        }
                    }

                    }

                    if (billsSection == BillsSection.INCOME) {
                    // 5. Salary Cycle & Commission Tools (Moved out of Goals; kept accessible in Commitments)
                    item(key = "salary_cycle_card", contentType = "salary_cycle") {
                        SmartSalaryCycleCard(
                            periodMode = uiState.periodMode,
                            activeCycle = uiState.activeCycle,
                            report = uiState.periodCashflow,
                            onManageCycles = { showCycleSheet = true }
                        )
                    }

                    if (commissionEnabled) {
                    item(key = "period_controls", contentType = "controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonthSelectorCard(
                                selectedMonth = uiState.selectedMonth,
                                onPreviousMonth = { onShiftMonth(-1) },
                                onNextMonth = { onShiftMonth(1) }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReportingPeriodMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = uiState.periodMode == mode,
                                        onClick = { onSelectPeriodMode(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Daily Sales & GP Tracker Card
                    item(key = "daily_sales_card", contentType = "daily_sales") {
                        DailySalesSummaryCard(
                            selectedMonth = uiState.selectedMonth,
                            estimate = uiState.commissionEstimate,
                            loggedDaysCount = uiState.monthDailySalesRecords.size,
                            onOpenDailyTracker = { showDailySalesSheet = true }
                        )
                    }

                    // Company Commission Calculator (Memo Rules + Estimated vs Actual Verification)
                    item(key = "company_commission_card", contentType = "company_commission") {
                        CompanyCommissionMemoCard(
                            estimate = uiState.commissionEstimate,
                            actualGrossSen = uiState.companyActualGrossSen,
                            actualNetSen = uiState.companyActualNetSen,
                            deductionsEntered = uiState.companyDeductionsEntered,
                            epfSen = uiState.companyEpfSen,
                            socsoSen = uiState.companySocsoSen,
                            eisSen = uiState.companyEisSen,
                            onEditRules = { showRuleEditorSheet = true }
                        )
                    }

                    // Multi-Source Commission Tracking
                    item(key = "commissions_header", contentType = "section_heading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isSamplePreview) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_commissions_sample_df08) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_multi_source_commissions_8b91),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                PrismaticButton(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_sources),
                                    onClick = { showSourcesSheet = true },
                                    variant = PrismaticButtonVariant.Ghost
                                )
                                PrismaticButton(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add),
                                    onClick = {
                                        editingCommissionId = null
                                        showCommissionEditor = true
                                    },
                                    variant = PrismaticButtonVariant.Ghost
                                )
                            }
                        }
                    }

                    if (uiState.commissions.isEmpty()) {
                        item(key = "commissions_empty", contentType = "empty") {
                            PrismaticEmptyStateCard(
                                iconRes = R.drawable.ic_solar_calculator,
                                title = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_no_commission_recorded_yet_ead8) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_track_company_lenovo_asus_acer_pay_1a7d),
                                message = if (com.diniy.duit.BuildConfig.PUBLIC_EDITION) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_record_commission_from_any_source__3a08)
                                else "Record irregular or partial commissions from any source. Only actual net payouts received credit your wallet.",
                                actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_commission_c235),
                                onActionClick = {
                                    editingCommissionId = null
                                    showCommissionEditor = true
                                },
                                secondaryActionLabel = if (!uiState.isSamplePreview) "View Sample" else null,
                                onSecondaryActionClick = if (!uiState.isSamplePreview) onEnablePreview else null
                            )
                        }
                    } else {
                        items(
                            items = uiState.commissions,
                            key = { "comm_rec_${it.id}" },
                            contentType = { "commission_row" }
                        ) { record ->
                            MultiSourceCommissionCard(
                                record = record,
                                isPreview = uiState.isSamplePreview,
                                onEdit = {
                                    editingCommissionId = record.id
                                    showCommissionEditor = true
                                },
                                onRecordPayment = {
                                    payingCommissionId = record.id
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

    if (showCycleSheet) {
        SalaryCycleSheet(
            cycles = uiState.salaryCycles,
            onSaveCycle = onSaveSalaryCycle,
            onDeleteCycle = onDeleteSalaryCycle,
            onDismiss = { showCycleSheet = false }
        )
    }

    if (showDailySalesSheet) {
        DailySalesSheet(
            records = uiState.dailySalesRecords,
            onSaveRecord = onSaveDailySales,
            onDeleteRecord = onDeleteDailySales,
            onDismiss = { showDailySalesSheet = false }
        )
    }

    if (showRuleEditorSheet) {
        CommissionRuleEditorSheet(
            currentRule = uiState.commissionEstimate.ruleVersion,
            ruleVersions = uiState.ruleVersions,
            onSaveRuleVersion = onSaveRuleVersion,
            onDismiss = { showRuleEditorSheet = false }
        )
    }

    if (showSourcesSheet) {
        CommissionSourcesSheet(
            sources = uiState.commissionSources,
            onCreateSource = onCreateSource,
            onRenameSource = onRenameSource,
            onToggleArchive = onToggleArchiveSource,
            onDismiss = { showSourcesSheet = false }
        )
    }

    if (showCommissionEditor) {
        val editingRecord = editingCommissionId?.let { id ->
            uiState.commissions.firstOrNull { it.id == id }
        }
        CommissionRecordEditorSheet(
            sources = uiState.commissionSources,
            selectedMonth = uiState.selectedMonth,
            existingRecord = editingRecord,
            defaultCompanyEstimatedSen = uiState.commissionEstimate.estimatedGrossCommissionSen,
            onSave = { record, onError ->
                onSaveCommission(
                    record,
                    {
                        showCommissionEditor = false
                        editingCommissionId = null
                        celebratePublic("Commission saved")
                    },
                    onError
                )
            },
            onDelete = { id, onError ->
                onDeleteCommission(
                    id,
                    {
                        showCommissionEditor = false
                        editingCommissionId = null
                    },
                    onError
                )
            },
            onDismiss = {
                showCommissionEditor = false
                editingCommissionId = null
            }
        )
    }

    payingCommissionId?.let { cId ->
        val commission = uiState.commissions.firstOrNull { it.id == cId }
        if (commission != null) {
            val payments = uiState.commissionPayments.filter { it.commissionId == cId }
            RecordCommissionPaymentSheet(
                commission = commission,
                payments = payments,
                wallets = uiState.wallets,
                onRecordPayment = { payment, markFull, onError ->
                    onRecordPayment(
                        payment,
                        markFull,
                        { payingCommissionId = null; celebratePublic("Payout recorded") },
                        onError
                    )
                },
                onDeletePayment = onDeletePayment,
                onDismiss = { payingCommissionId = null }
            )
        }
    }

    if (showGoalEditor) {
        val editingGoal = editingGoalId?.let { id ->
            uiState.savingsGoals.firstOrNull { it.id == id }
        }
        SavingsGoalEditorSheet(
            existingGoal = editingGoal,
            onSave = { goal, onError ->
                onSaveSavingsGoal(
                    goal,
                    {
                        showGoalEditor = false
                        editingGoalId = null
                        celebrate("Goal saved")
                    },
                    onError
                )
            },
            onDismiss = {
                showGoalEditor = false
                editingGoalId = null
            }
        )
    }

    inspectedGoalId?.let { gId ->
        val goalProgress = uiState.savingsGoalProgressList.firstOrNull { it.goal.id == gId }
        if (goalProgress != null) {
            SavingsGoalDetailSheet(
                progress = goalProgress,
                wallets = uiState.wallets,
                movements = uiState.savingsMovements,
                isPreview = uiState.isSamplePreview,
                onEdit = {
                    inspectedGoalId = null
                    editingGoalId = gId
                    showGoalEditor = true
                },
                onAction = { mode ->
                    inspectedGoalId = null
                    actionGoalId = gId
                    actionSheetMode = mode
                },
                onComplete = { id, onError ->
                    onCompleteSavingsGoal(
                        id,
                        { inspectedGoalId = null },
                        onError
                    )
                },
                onArchive = { id, onError ->
                    onArchiveSavingsGoal(
                        id,
                        { inspectedGoalId = null },
                        onError
                    )
                },
                onDelete = { id, onError ->
                    onDeleteSavingsGoal(
                        id,
                        { inspectedGoalId = null },
                        onError
                    )
                },
                onDismiss = { inspectedGoalId = null }
            )
        }
    }

    if (challenges != null) {
        openChallengeId?.let { id ->
            val item = challenges.state.items.firstOrNull { it.challenge.id == id }
            if (item == null) openChallengeId = null else com.diniy.duit.feature.savings.challenges.ChallengeDetail(
                item = item,
                safeToSpendSen = challenges.safeToSpendSen,
                isPreview = uiState.isSamplePreview,
                onClose = { openChallengeId = null },
                onSaveToGoal = { goalId ->
                    // The existing goal deposit flow records the real movement; the challenge only reads it.
                    openChallengeId = null
                    actionGoalId = goalId
                    actionSheetMode = SavingsActionMode.ALLOCATE
                },
                onSkip = { challenges.onSetSkipped(id, it, true) },
                onUnskip = { challenges.onSetSkipped(id, it, false) },
                onSetPaused = { challenges.onSetPaused(item.challenge, it) },
                onEdit = { openChallengeId = null; editingChallengeId = id },
                onDelete = { challenges.onDelete(id) { openChallengeId = null } }
            )
        }
        editingChallengeId?.let { id ->
            com.diniy.duit.feature.savings.challenges.ChallengeEditor(
                existing = challenges.state.items.firstOrNull { it.challenge.id == id }?.challenge,
                activeGoals = challenges.state.activeGoals,
                onClose = { editingChallengeId = null },
                onSave = challenges.onSave
            )
        }
    }

    actionSheetMode?.let { mode ->
        SavingsActionSheet(
            initialMode = mode,
            initialGoalId = actionGoalId,
            goals = uiState.savingsGoals,
            allocations = uiState.savingsAllocations,
            wallets = uiState.wallets,
            onAllocate = { goalId, walletId, amountSen, note, submissionId, onError ->
                onAllocateToGoal(
                    goalId,
                    walletId,
                    amountSen,
                    note,
                    submissionId,
                    {
                        actionSheetMode = null
                        celebrate("Added to your goal")
                    },
                    onError
                )
            },
            onTransferAndAllocate = { goalId, sourceWalletId, protectedWalletId, amountSen, note, submissionId, onError ->
                onTransferToProtectedAndAllocate(
                    goalId,
                    sourceWalletId,
                    protectedWalletId,
                    amountSen,
                    note,
                    submissionId,
                    {
                        actionSheetMode = null
                        celebrate("Added to your goal")
                    },
                    onError
                )
            },
            onWithdraw = { goalId, walletId, amountSen, note, submissionId, onError ->
                onWithdrawFromGoal(
                    goalId,
                    walletId,
                    amountSen,
                    note,
                    submissionId,
                    { actionSheetMode = null; celebratePublic("Moved back to your wallet") },
                    onError
                )
            },
            onTransferToSpending = { goalId, protectedWalletId, spendingWalletId, amountSen, note, submissionId, onError ->
                onTransferGoalToSpending(
                    goalId,
                    protectedWalletId,
                    spendingWalletId,
                    amountSen,
                    note,
                    submissionId,
                    { actionSheetMode = null; celebratePublic("Moved to spending") },
                    onError
                )
            },
            onReassign = { fromGoalId, toGoalId, walletId, amountSen, note, submissionId, onError ->
                onReassignGoalAllocation(
                    fromGoalId,
                    toGoalId,
                    walletId,
                    amountSen,
                    note,
                    submissionId,
                    { actionSheetMode = null; celebratePublic("Funds reassigned") },
                    onError
                )
            },
            onDismiss = { actionSheetMode = null }
        )
    }

    if (showBudgetEditor) {
        val editingBudget = editingBudgetId?.let { id ->
            uiState.budgets.firstOrNull { it.id == id }
        }
        BudgetEditorSheet(
            existingBudget = editingBudget,
            initialPeriodType = uiState.budgetPeriodType,
            initialYearMonth = uiState.budgetSelectedMonth,
            initialCycleId = uiState.budgetSelectedCycle?.id,
            salaryCycles = uiState.salaryCycles,
            categories = uiState.categories,
            suggestedIncomeSen = uiState.periodCashflow.incomeSen.takeIf { it > 0L },
            onSave = { budget, onError ->
                onSaveBudget(
                    budget,
                    {
                        showBudgetEditor = false
                        editingBudgetId = null
                        celebrate("Budget saved")
                    },
                    onError
                )
            },
            onDismiss = {
                showBudgetEditor = false
                editingBudgetId = null
            }
        )
    }

    inspectedBudgetId?.let { bId ->
        val progress = uiState.budgetOverview.overallBudget?.takeIf { it.budget.id == bId }
            ?: uiState.budgetOverview.categoryBudgets.firstOrNull { it.budget.id == bId }
            ?: uiState.budgetHistory.firstOrNull { it.budget.id == bId }
        if (progress != null) {
            BudgetDetailSheet(
                progress = progress,
                categories = uiState.categories,
                isPreview = uiState.isSamplePreview,
                onEdit = {
                    inspectedBudgetId = null
                    editingBudgetId = bId
                    showBudgetEditor = true
                },
                onToggleArchive = { id, archived, onError ->
                    onSetBudgetArchived(
                        id,
                        archived,
                        { inspectedBudgetId = null },
                        onError
                    )
                },
                onDelete = { id, onError ->
                    onDeleteBudget(
                        id,
                        { inspectedBudgetId = null },
                        onError
                    )
                },
                onDismiss = { inspectedBudgetId = null }
            )
        }
    }

    if (showCommitmentEditor) {
        val editingCommitment = editingCommitmentId?.let { id -> uiState.commitments.firstOrNull { it.id == id } }
        CommitmentEditorSheet(
            existing = editingCommitment,
            categories = uiState.categories,
            onSave = { item, onError ->
                onSaveCommitmentDetail(item, { showCommitmentEditor = false; editingCommitmentId = null; celebrate("Bill saved") }, onError)
            },
            onDismiss = { showCommitmentEditor = false; editingCommitmentId = null }
        )
    }

    inspectedCommitmentId?.let { cId ->
        val summary = uiState.commitmentSummaries.firstOrNull { it.commitment.id == cId }
        if (summary != null) {
            CommitmentDetailSheet(
                summary = summary,
                wallets = uiState.wallets,
                payments = uiState.obligationPayments.filter {
                    it.obligationType == ObligationType.COMMITMENT && it.obligationId == cId
                },
                isPreview = uiState.isSamplePreview,
                onRecordPayment = { id, wId, amt, note, paidAt, subId, onError ->
                    onRecordCommitmentPayment(id, wId, amt, note, paidAt, subId, {
                        inspectedCommitmentId = null
                        celebrate("Payment recorded")
                    }, onError)
                },
                onOpenNextOccurrence = { id, onError ->
                    onOpenNextCommitmentOccurrence(id, { inspectedCommitmentId = null }, onError)
                },
                onEdit = {
                    inspectedCommitmentId = null
                    editingCommitmentId = cId
                    showCommitmentEditor = true
                },
                onToggleArchive = { id, archived, onError ->
                    onSetCommitmentArchived(id, archived, { inspectedCommitmentId = null }, onError)
                },
                onDelete = { id, onError ->
                    onDeleteCommitment(id, { inspectedCommitmentId = null }, onError)
                },
                onDismiss = { inspectedCommitmentId = null }
            )
        }
    }

    if (showPayLaterEditor) {
        val editingPlan = editingPayLaterId?.let { id -> uiState.payLaterSummaries.firstOrNull { it.plan.id == id }?.plan }
        PayLaterEditorSheet(
            existing = editingPlan,
            onSave = { plan, onError ->
                onSavePayLaterPlan(plan, { showPayLaterEditor = false; editingPayLaterId = null; celebrate("PayLater plan saved") }, onError)
            },
            onDismiss = { showPayLaterEditor = false; editingPayLaterId = null }
        )
    }

    inspectedPayLaterId?.let { pId ->
        val summary = uiState.payLaterSummaries.firstOrNull { it.plan.id == pId }
        if (summary != null) {
            PayLaterDetailSheet(
                summary = summary,
                wallets = uiState.wallets,
                payments = uiState.obligationPayments.filter {
                    it.obligationType == ObligationType.PAYLATER && it.obligationId == pId
                },
                isPreview = uiState.isSamplePreview,
                onRecordPayment = { id, wId, amt, note, paidAt, subId, onError ->
                    onRecordPayLaterPayment(id, wId, amt, note, paidAt, subId, { inspectedPayLaterId = null; celebratePublic("Payment recorded") }, onError)
                },
                onEdit = {
                    inspectedPayLaterId = null
                    editingPayLaterId = pId
                    showPayLaterEditor = true
                },
                onToggleArchive = { id, archived, onError ->
                    onSetPayLaterArchived(id, archived, { inspectedPayLaterId = null }, onError)
                },
                onDelete = { id, onError ->
                    onDeletePayLaterPlan(id, { inspectedPayLaterId = null }, onError)
                },
                onDismiss = { inspectedPayLaterId = null }
            )
        }
    }

    if (showDebtEditor) {
        val editingDebt = editingDebtId?.let { id -> uiState.debtSummaries.firstOrNull { it.debt.id == id }?.debt }
        DebtEditorSheet(
            existing = editingDebt,
            onSave = { debt, onError ->
                onSaveDebt(debt, { showDebtEditor = false; editingDebtId = null; celebrate("Debt saved") }, onError)
            },
            onDismiss = { showDebtEditor = false; editingDebtId = null }
        )
    }

    inspectedDebtId?.let { dId ->
        val summary = uiState.debtSummaries.firstOrNull { it.debt.id == dId }
        if (summary != null) {
            DebtDetailSheet(
                summary = summary,
                wallets = uiState.wallets,
                payments = uiState.obligationPayments.filter {
                    it.obligationType == ObligationType.DEBT && it.obligationId == dId
                },
                isPreview = uiState.isSamplePreview,
                onRecordSettlement = { id, wId, amt, note, paidAt, subId, onError ->
                    onRecordDebtSettlement(id, wId, amt, note, paidAt, subId, { inspectedDebtId = null; celebratePublic("Repayment recorded") }, onError)
                },
                onEdit = {
                    inspectedDebtId = null
                    editingDebtId = dId
                    showDebtEditor = true
                },
                onToggleArchive = { id, archived, onError ->
                    onSetDebtArchived(id, archived, { inspectedDebtId = null }, onError)
                },
                onDelete = { id, onError ->
                    onDeleteDebt(id, { inspectedDebtId = null }, onError)
                },
                onDismiss = { inspectedDebtId = null }
            )
        }
    }
}

@Composable
private fun SavingsOverviewDashboardCard(
    overview: OverallSavingsOverview
) {
    val glass = LocalPrismaticGlass.current
    PrismaticGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = GlassCardTier.Elevated,
        accentTint = glass.skyBlueAccent,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_total_protected_savings),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = maskedBalance(overview.totalProtectedSavingsSen),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            PrismaticBadge(
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_active_a237, overview.activeGoalsCount),
                containerColor = glass.skyBlueContainer,
                contentColor = glass.onSkyBlueContainer
            )
        }

        Spacer(Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { overview.overallProgressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50)),
            color = glass.skyBlueAccent,
            trackColor = glass.glassSurfaceMuted,
            strokeCap = StrokeCap.Round
        )

        Spacer(Modifier.height(10.dp))

        val isLargeFontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
        if (isLargeFontScale) {
            // Avoid mid-word wrapping in tight 3-column metrics at >=1.5x font scale.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_allocated_to_goals), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(maskedBalance(overview.totalAllocatedToGoalsSen), style = MaterialTheme.typography.titleSmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_unlinked_vaults), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(maskedBalance(overview.unallocatedProtectedWalletSen), style = MaterialTheme.typography.titleSmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_goal_progress), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(overview.overallProgressPercentDisplay, style = MaterialTheme.typography.titleSmall, color = glass.positiveText)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Equal columns wrap their labels instead of overlapping at large font sizes.
                Column(Modifier.weight(1f)) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_allocated_to_goals), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(maskedBalance(overview.totalAllocatedToGoalsSen), style = MaterialTheme.typography.titleSmall)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_unlinked_vaults), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(maskedBalance(overview.unallocatedProtectedWalletSen), style = MaterialTheme.typography.titleSmall)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_goal_progress), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(overview.overallProgressPercentDisplay, style = MaterialTheme.typography.titleSmall, color = glass.positiveText)
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalCard(
    progress: SavingsGoalProgress,
    isPreview: Boolean,
    onInspect: () -> Unit,
    onQuickAdd: (() -> Unit)?
) {
    val colors = com.diniy.duit.core.ui.theme.SpatialTheme.colors
    val typography = com.diniy.duit.core.ui.theme.SpatialTheme.typography
    val goal = progress.goal
    val tone = candyToneFor(goal.accentToken)
    val t = candyTone(tone)

    // Candy Bubble goal card: progress ring around the goal icon + percent sticker.
    CandyBubbleCard(
        tone = tone,
        decor = CandyDecor.Corner,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        onClick = onInspect,
        onClickLabel = "Inspect ${goal.name}"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CandyProgressRing(fraction = progress.progressFraction, tone = tone, size = 58.dp, stroke = 7.dp) {
                Icon(
                    imageVector = SavingsIconMapper.iconFor(goal.iconKey),
                    contentDescription = null,
                    tint = t.ink,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.name,
                    style = typography.cardTitle,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                CandyMoneyText(maskedBalance(progress.savedSen), typography.cardBalance, colors.primaryText)
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_of_x_c747, (maskedBalance(goal.targetAmountSen))),
                    style = typography.caption,
                    color = colors.secondaryText
                )
            }
            Spacer(Modifier.width(8.dp))
            when (goal.status) {
                SavingsGoalStatus.ACTIVE -> CandySticker(
                    text = if (progress.overfundedSen > 0L) "${progress.progressPercentDisplay} +" else progress.progressPercentDisplay,
                    tone = tone,
                    tilt = 5f
                )
                SavingsGoalStatus.COMPLETED -> CandySticker(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_completed), tone = CandyTone.Mint, tilt = 5f)
                SavingsGoalStatus.ARCHIVED -> CandyStatusBadge("Archived", CandyTone.Neutral)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusSubtext = buildString {
                if (progress.overfundedSen > 0L) {
                    append("Overfunded by ${maskedBalance(progress.overfundedSen)}")
                } else if (progress.remainingSen == 0L) {
                    append("Goal reached")
                } else {
                    append("${maskedBalance(progress.remainingSen)} left")
                }
                if (progress.suggestedMonthlySen != null && progress.suggestedMonthlySen > 0L) {
                    append(" · ${maskedBalance(progress.suggestedMonthlySen)}/mo")
                } else if (goal.targetDateEpochDay == null) {
                    append(" · Flexible deadline")
                }
            }
            Text(
                text = statusSubtext,
                style = typography.supportingInfo,
                color = t.ink,
                modifier = Modifier.weight(1f)
            )
            if (!isPreview && onQuickAdd != null && goal.status == SavingsGoalStatus.ACTIVE) {
                Spacer(Modifier.width(8.dp))
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_funds),
                    onClick = onQuickAdd,
                    variant = PrismaticButtonVariant.Secondary
                )
            }
        }
    }
}

@Composable
private fun MonthSelectorCard(
    selectedMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val label = "${selectedMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${selectedMonth.year}"
    PrismaticGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = GlassCardTier.Standard,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_previous_month))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_next_month))
            }
        }
    }
}

@Composable
private fun SmartSalaryCycleCard(
    periodMode: ReportingPeriodMode,
    activeCycle: SalaryCycle?,
    report: com.diniy.duit.domain.calculator.PeriodCashflowReport,
    onManageCycles: () -> Unit
) {
    val glass = LocalPrismaticGlass.current

    PrismaticGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = GlassCardTier.Elevated,
        accentTint = glass.skyBlueAccent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (periodMode == ReportingPeriodMode.SALARY_CYCLE) {
                        activeCycle?.label ?: "No Active Salary Cycle"
                    } else {
                        report.periodLabel
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val dateSubtitle = if (periodMode == ReportingPeriodMode.SALARY_CYCLE && activeCycle != null) {
                    if (activeCycle.isOpenEnded) {
                        "Started ${DateTimeFormatters.formatEpochDay(activeCycle.startDateEpochDay)} · Active until next salary"
                    } else {
                        "${DateTimeFormatters.formatEpochDay(activeCycle.startDateEpochDay)} – ${DateTimeFormatters.formatEpochDay(activeCycle.endDateEpochDay)}"
                    }
                } else if (periodMode == ReportingPeriodMode.CALENDAR_MONTH) {
                    "${DateTimeFormatters.formatCompactEpochDay(report.startEpochDay)} – ${report.endEpochDay?.let { DateTimeFormatters.formatEpochDay(it) } ?: "Present"}"
                } else {
                    "Starts when you record Salary with 'Save & Start New Cycle'"
                }
                Text(
                    text = dateSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PrismaticButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_cycles),
                onClick = onManageCycles,
                variant = PrismaticButtonVariant.Ghost
            )
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = glass.glassBorderSubtle)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_received_salary),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = maskedBalance(report.receivedSalarySen),
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.positiveText
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = androidx.compose.ui.res.stringResource(if (periodMode == ReportingPeriodMode.SALARY_CYCLE) com.diniy.duit.R.string.ui_cycle_spending else com.diniy.duit.R.string.ui_month_spending),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = maskedBalance(report.expenseSen),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun DailySalesSummaryCard(
    selectedMonth: YearMonth,
    estimate: CompanyCommissionEstimate,
    loggedDaysCount: Int,
    onOpenDailyTracker: () -> Unit
) {
    val glass = LocalPrismaticGlass.current
    val targetSen = estimate.ruleVersion.minMonthlySalesSen.coerceAtLeast(1L)
    val progress = ((estimate.monthlySalesSen.coerceAtMost(targetSen) * 100L) / targetSen).toInt() / 100f

    PrismaticGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = GlassCardTier.Standard,
        accentTint = glass.aquaAccent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_daily_sales_gp_tracker),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_day_s_logged_in_x_x_59b9, loggedDaysCount, (selectedMonth.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)), selectedMonth.year),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PrismaticBadge(
                label = if (estimate.isSalesThresholdMet) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_eligible_3e7a) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_below_min_7935),
                containerColor = if (estimate.isSalesThresholdMet) glass.aquaContainer else glass.peachContainer,
                contentColor = if (estimate.isSalesThresholdMet) glass.onAquaContainer else glass.onPeachContainer
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_monthly_sales), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(maskedAmount(estimate.monthlySalesSen), style = MaterialTheme.typography.titleMedium)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_monthly_gp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(maskedAmount(estimate.monthlyGrossProfitSen), style = MaterialTheme.typography.titleMedium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_gp_margin), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(estimate.gpMarginPercentDisplay, style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(glass.glassSurfaceMuted)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (estimate.isSalesThresholdMet) glass.aquaAccent else glass.peachAccent)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_minimum_target_x_d184, (maskedBalance(estimate.ruleVersion.minMonthlySalesSen))),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        PrismaticButton(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_log_or_edit_daily_sales),
            onClick = onOpenDailyTracker,
            variant = PrismaticButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompanyCommissionMemoCard(
    estimate: CompanyCommissionEstimate,
    actualGrossSen: Long,
    actualNetSen: Long,
    deductionsEntered: Boolean,
    epfSen: Long,
    socsoSen: Long,
    eisSen: Long,
    onEditRules: () -> Unit
) {
    val glass = LocalPrismaticGlass.current
    val differenceSen = actualGrossSen - estimate.estimatedGrossCommissionSen

    PrismaticGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = GlassCardTier.Elevated,
        accentTint = glass.lavenderAccent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_company_commission_estimator),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = estimate.ruleVersion.ruleName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PrismaticButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_rules),
                onClick = onEditRules,
                variant = PrismaticButtonVariant.Ghost
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_estimated_gross_commission),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = maskedBalance(estimate.estimatedGrossCommissionSen),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = buildString {
                append("Salary Cost ${maskedBalance(estimate.salaryCostSen)}")
                append(" · Baseline ${maskedBalance(estimate.baselineSen)}")
                if (estimate.appliedRateBps > 0) {
                    append(" · Rate ${MyrFormatter.formatBpsAsPercent(estimate.appliedRateBps)}")
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (estimate.isNegativeBaselineAssumptionApplied) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_assumption_negative_baseline_is_esti),
                style = MaterialTheme.typography.bodySmall,
                color = glass.cautionText
            )
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = glass.glassBorderSubtle)
        Spacer(Modifier.height(12.dp))

        Text(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_estimated_vs_actual_company),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ins_actual_gross), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = if (actualGrossSen > 0L) maskedBalance(actualGrossSen) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_not_received_5b03),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ins_actual_net), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = when {
                        actualNetSen <= 0L -> "Unavailable"
                        !deductionsEntered -> "${maskedBalance(actualNetSen)} (no ded.)"
                        else -> maskedBalance(actualNetSen)
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_difference), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = if (actualGrossSen > 0L) maskedBalance(differenceSen, includePlusSign = true) else "—",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
        if (deductionsEntered) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_payslip_deductions_epf_x_socso_x_e_9b21, (maskedBalance(epfSen)), (maskedBalance(socsoSen)), (maskedBalance(eisSen))),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(Modifier.height(6.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_net_deductions_epf_socso_eis_unavail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MultiSourceCommissionCard(
    record: CommissionRecord,
    isPreview: Boolean,
    onEdit: () -> Unit,
    onRecordPayment: () -> Unit
) {
    val glass = LocalPrismaticGlass.current
    val (statusBg, statusFg) = when (record.status) {
        CommissionStatus.UNKNOWN -> glass.glassSurfaceMuted to MaterialTheme.colorScheme.onSurfaceVariant
        CommissionStatus.PENDING -> glass.peachContainer to glass.onPeachContainer
        CommissionStatus.PARTIALLY_RECEIVED -> glass.skyBlueContainer to glass.onSkyBlueContainer
        CommissionStatus.RECEIVED -> glass.aquaContainer to glass.onAquaContainer
    }

    PrismaticGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = GlassCardTier.Standard,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        append(record.sourceLabel)
                        if (record.yearMonth.isNotBlank()) append(" · ${record.yearMonth}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PrismaticBadge(
                label = record.status.displayName,
                containerColor = statusBg,
                contentColor = statusFg
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_expected_est), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val expected = record.estimatedGrossSen ?: record.amountSen
                Text(
                    text = if (expected > 0L) maskedBalance(expected) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_variable_19de),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ins_actual_gross), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = maskedBalance(record.actualGrossSen),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_net_received), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = maskedBalance(record.receivedNetSen),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (record.receivedNetSen > 0L) glass.positiveText else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (record.adjustmentNote.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_note_x_baf3, record.adjustmentNote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!isPreview) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_edit),
                    onClick = onEdit,
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_record_payment),
                    onClick = onRecordPayment,
                    variant = PrismaticButtonVariant.Primary,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

/** Phase 7B: sub-sections of the Bills & Commitments tab. */
private enum class BillsSection(val label: String) {
    BILLS("Bills"),
    PAYLATER("PayLater"),
    DEBTS("Debts"),
    INCOME("Salary & commission")
}

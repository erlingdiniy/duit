package com.diniy.duit.feature.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassIconButton
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.SpatialGlassSection
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.motion.DuitStaggeredEntrance
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.hub.DebtPayoffPlanner
import com.diniy.duit.domain.hub.LoanCalculator
import com.diniy.duit.domain.hub.MalaysiaStatutory
import com.diniy.duit.domain.hub.PlanningCalculators
import com.diniy.duit.domain.model.FinancialSpaceMode
import com.diniy.duit.feature.settings.SettingsPageScaffold

@Immutable
data class ExploreCallbacks(
    val onOpenBudgets: () -> Unit = {},
    val onOpenSavings: () -> Unit = {},
    val onOpenCommitments: () -> Unit = {},
    val onOpenInsights: () -> Unit = {},
    val onOpenReceiptVault: (() -> Unit)? = null,
    val onOpenTaxPocket: (() -> Unit)? = null,
    val onOpenCalendar: (() -> Unit)? = null,
    val onOpenWallets: () -> Unit = {}
)

/** Every tool listed here is fully working; nothing is a placeholder. */
enum class HubTool(
    val group: String,
    val title: String,
    val subtitle: String,
    val isExternalDestination: Boolean = false
) {
    // 1. Manage
    BUDGETS("Money Management", "Budgets", "Category spending limits and monthly progress", isExternalDestination = true),
    SAVINGS_GOALS("Money Management", "Savings Goals", "Goals, protected vaults and savings challenges", isExternalDestination = true),
    COMMITMENTS("Money Management", "Bills & Monthly Payments", "Recurring bills, due dates and PayLater plans", isExternalDestination = true),
    CARDS("Money Management", "Wallets & Cards", "Debit, credit and prepaid cards: statements, limits, cashback and points"),
    DEBT_DASHBOARD("Money Management", "Debts", "All your debts and PayLater in one place, with a debt-free date"),
    EMERGENCY_FUND("Money Management", "Emergency Fund Planner", "Target and how long it takes to get there"),

    // 2. Automate
    AUTOMATION("Smart Tools", "Automatic Tracking", "Detect bank and e-wallet payments, then confirm them in Payments to Review"),
    SCAN_RECEIPT("Smart Tools", "Scan Receipt", "Read a receipt on this phone, check it, then save or record it"),
    RECEIPT_VAULT("Smart Tools", "Receipt Vault", "Saved receipts linked to expenses and tax reliefs", isExternalDestination = true),
    IMPORT_CSV("Smart Tools", "Import Bank Statement", "CSV or Excel: preview, map columns, skip duplicates, then import"),
    MONEY_CALENDAR("Smart Tools", "Money Calendar", "Daily balance timeline, due dates and reminders", isExternalDestination = true),
    AUTO_BACKUP("Smart Tools", "Automatic Backup", "Encrypted backups to a folder you choose, including Google Drive"),
    DEVICE_SYNC("Smart Tools", "Device Sync (Beta)", "Keep your own phones in step through an encrypted file, with conflict checks"),

    // 3. Understand
    INSIGHTS_OVERVIEW("Money Insights", "Spending Insights", "Spending breakdown, income trends and money personality", isExternalDestination = true),
    HEALTH("Money Insights", "Money Health", "Score, 30-day Future Balance, unusual spending and subscriptions"),
    ASSISTANT("Money Insights", "Financial Assistant", "Ask about your spending, income, net worth and more"),
    MONTHLY_REPLAY("Money Insights", "Spending Recap & Reports", "Weekly, monthly and yearly review with PDF and Excel export"),

    // 4. Wealth
    NET_WORTH("Wealth", "Net Worth & Assets", "EPF, ASB, Tabung Haji, investments, property and more"),
    FINANCIAL_FREEDOM("Wealth", "Financial Freedom", "Your FI number and a projected timeline"),
    DEBT_PAYOFF("Wealth", "Debt Snowball vs Avalanche", "Payoff order, months and interest for each method"),
    HOUSING_LOAN("Wealth", "Housing & Personal Loan", "Reducing-balance instalment and total interest"),
    CAR_LOAN("Wealth", "Car Loan (Hire Purchase)", "Flat-rate instalment used by Malaysian car loans"),
    AFFORDABILITY("Wealth", "Can I Afford It?", "How much loan your income can carry"),

    // 5. Malaysian Finance
    TAX_POCKET("Malaysian Finance", "My Tax Pocket", "Tax relief receipts and YA estimates", isExternalDestination = true),
    SALARY("Malaysian Finance", "Salary Calculator", "Take-home pay after EPF, SOCSO, EIS and PCB"),
    MTD("Malaysian Finance", "PCB / MTD Calculator", "LHDN computerised formula with year-to-date figures"),
    INCOME_TAX("Malaysian Finance", "Income Tax Estimator", "Resident tax for YA 2025 with reliefs and rebate"),
    PTPTN("Malaysian Finance", "PTPTN Payoff", "How long until your PTPTN is settled, and the ujrah paid"),
    ROAD_TAX("Malaysian Finance", "Road Tax", "Peninsular private car road tax by engine cc"),
    ZAKAT("Malaysian Finance", "Zakat Calculator", "2.5% once your amount reaches the gold nisab"),

    // 6. Life & Business
    BUSINESS("Life & Business", "Business Mode", "Separate business spaces: invoices, quotations, stock, P&L and cash flow"),
    SHARED_FINANCE("Life & Business", "Shared Finance (Beta)", "Shared expenses with family or housemates: in-person invites, no server"),
    LIFE("Life & Business", "Life & Family", "Wishlist, event budgets, group expenses, no-spend challenge, journal"),
    LIFE_GOALS("Life & Business", "Raya, Wedding & Haji Planner", "How much to save each month for a big life event"),
    BILL_SPLIT("Life & Business", "Bill Split", "Split a bill with service charge and SST, equally or by share")
}

private val EstimatorToolSet = setOf(
    HubTool.SALARY,
    HubTool.MTD,
    HubTool.ROAD_TAX,
    HubTool.PTPTN,
    HubTool.INCOME_TAX,
    HubTool.ZAKAT,
    HubTool.HOUSING_LOAN,
    HubTool.CAR_LOAN,
    HubTool.AFFORDABILITY,
    HubTool.DEBT_PAYOFF,
    HubTool.EMERGENCY_FUND,
    HubTool.FINANCIAL_FREEDOM,
    HubTool.LIFE_GOALS,
    HubTool.BILL_SPLIT
)

/** Feature-adoption bucket for each tool; calculators roll up into their module. */
val HubTool.analyticsFeature: com.diniy.duit.analytics.AnalyticsFeature?
    get() = when (this) {
        HubTool.BUDGETS -> com.diniy.duit.analytics.AnalyticsFeature.BUDGETS
        HubTool.SAVINGS_GOALS -> com.diniy.duit.analytics.AnalyticsFeature.SAVINGS_GOALS
        HubTool.COMMITMENTS -> com.diniy.duit.analytics.AnalyticsFeature.BILLS_AND_DEBT
        HubTool.RECEIPT_VAULT -> com.diniy.duit.analytics.AnalyticsFeature.RECEIPT_VAULT
        HubTool.INSIGHTS_OVERVIEW -> com.diniy.duit.analytics.AnalyticsFeature.INSIGHTS
        HubTool.TAX_POCKET -> com.diniy.duit.analytics.AnalyticsFeature.MY_TAX_POCKET
        HubTool.MONEY_CALENDAR -> com.diniy.duit.analytics.AnalyticsFeature.MONEY_CALENDAR
        HubTool.HEALTH -> com.diniy.duit.analytics.AnalyticsFeature.FINANCIAL_HEALTH
        HubTool.NET_WORTH -> com.diniy.duit.analytics.AnalyticsFeature.WEALTH
        HubTool.BUSINESS -> com.diniy.duit.analytics.AnalyticsFeature.BUSINESS_MODE
        HubTool.AUTO_BACKUP, HubTool.DEVICE_SYNC -> com.diniy.duit.analytics.AnalyticsFeature.BACKUP_AND_RESTORE
        HubTool.CARDS -> com.diniy.duit.analytics.AnalyticsFeature.SMART_CARDS
        HubTool.SCAN_RECEIPT -> com.diniy.duit.analytics.AnalyticsFeature.RECEIPT_OCR
        HubTool.IMPORT_CSV -> com.diniy.duit.analytics.AnalyticsFeature.STATEMENT_IMPORT
        HubTool.ASSISTANT -> com.diniy.duit.analytics.AnalyticsFeature.FINANCIAL_ASSISTANT
        HubTool.MONTHLY_REPLAY -> com.diniy.duit.analytics.AnalyticsFeature.FINANCIAL_REPLAY
        HubTool.SHARED_FINANCE -> com.diniy.duit.analytics.AnalyticsFeature.SHARED_FINANCE
        HubTool.AUTOMATION -> com.diniy.duit.analytics.AnalyticsFeature.SMART_AUTOMATION
        HubTool.SALARY, HubTool.MTD, HubTool.ROAD_TAX, HubTool.PTPTN, HubTool.INCOME_TAX, HubTool.ZAKAT ->
            com.diniy.duit.analytics.AnalyticsFeature.MALAYSIAN_FINANCE
        HubTool.DEBT_DASHBOARD, HubTool.DEBT_PAYOFF -> com.diniy.duit.analytics.AnalyticsFeature.BILLS_AND_DEBT
        HubTool.EMERGENCY_FUND, HubTool.FINANCIAL_FREEDOM, HubTool.LIFE_GOALS -> com.diniy.duit.analytics.AnalyticsFeature.SAVINGS_GOALS
        HubTool.LIFE, HubTool.BILL_SPLIT, HubTool.HOUSING_LOAN, HubTool.CAR_LOAN, HubTool.AFFORDABILITY -> null
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinancialHubScreen(
    onBack: (() -> Unit)? = null,
    initialTool: HubTool? = null,
    contentPadding: PaddingValues? = null,
    favorites: Set<String> = emptySet(),
    onToggleFavorite: ((String) -> Unit)? = null,
    activeSpace: FinancialSpaceMode = FinancialSpaceMode.PERSONAL,
    onSelectSpace: ((FinancialSpaceMode) -> Unit)? = null,
    callbacks: ExploreCallbacks = ExploreCallbacks()
) {
    var tool by rememberSaveable { mutableStateOf(initialTool) }
    var selectedGroup by rememberSaveable { mutableStateOf<ExploreGroup?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val open = tool
    LaunchedEffect(open) {
        open?.analyticsFeature?.let { com.diniy.duit.analytics.UsageAnalytics.logFeatureUsed(it) }
    }
    if (open != null) {
        // Opened straight into one tool (from Settings or carousel): Back leaves cleanly.
        HubToolScreen(
            tool = open,
            contentPadding = contentPadding,
            onBack = { if (initialTool != null && onBack != null) onBack() else tool = null }
        )
        return
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography

    var pendingAutomationCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(context) {
        val app = context.applicationContext as? DuitApplication ?: return@LaunchedEffect
        app.container.automationRepository.observePending().collect { list ->
            pendingAutomationCount = list.size
        }
    }

    val openTool: (HubTool) -> Unit = { target ->
        when (target) {
            HubTool.BUDGETS -> {
                target.analyticsFeature?.let(com.diniy.duit.analytics.UsageAnalytics::logFeatureUsed)
                callbacks.onOpenBudgets()
            }
            HubTool.SAVINGS_GOALS -> {
                target.analyticsFeature?.let(com.diniy.duit.analytics.UsageAnalytics::logFeatureUsed)
                callbacks.onOpenSavings()
            }
            HubTool.COMMITMENTS -> {
                target.analyticsFeature?.let(com.diniy.duit.analytics.UsageAnalytics::logFeatureUsed)
                callbacks.onOpenCommitments()
            }
            HubTool.INSIGHTS_OVERVIEW -> {
                target.analyticsFeature?.let(com.diniy.duit.analytics.UsageAnalytics::logFeatureUsed)
                callbacks.onOpenInsights()
            }
            HubTool.RECEIPT_VAULT -> {
                target.analyticsFeature?.let(com.diniy.duit.analytics.UsageAnalytics::logFeatureUsed)
                callbacks.onOpenReceiptVault?.invoke()
            }
            HubTool.TAX_POCKET -> {
                target.analyticsFeature?.let(com.diniy.duit.analytics.UsageAnalytics::logFeatureUsed)
                callbacks.onOpenTaxPocket?.invoke()
            }
            HubTool.MONEY_CALENDAR -> {
                target.analyticsFeature?.let(com.diniy.duit.analytics.UsageAnalytics::logFeatureUsed)
                callbacks.onOpenCalendar?.invoke()
            }
            else -> tool = target
        }
    }

    val availableTools = remember(callbacks, onBack) {
        val isEmbeddedExplore = onBack == null
        HubTool.entries.filter { candidate ->
            when (candidate) {
                HubTool.RECEIPT_VAULT -> callbacks.onOpenReceiptVault != null
                HubTool.TAX_POCKET -> callbacks.onOpenTaxPocket != null
                HubTool.MONEY_CALENDAR -> callbacks.onOpenCalendar != null
                HubTool.BUDGETS,
                HubTool.SAVINGS_GOALS,
                HubTool.COMMITMENTS,
                HubTool.INSIGHTS_OVERVIEW -> isEmbeddedExplore
                else -> true
            }
        }
    }

    // Personal Explore groups exclude HubTool.CARDS to avoid duplicating Tab 2 (Wallets & Cards),
    // while keeping CARDS discoverable via Universal Search and pinned Favorites.
    val personalGroupTools = remember(availableTools) {
        availableTools.filter { it != HubTool.CARDS }.groupBy { it.exploreGroup }
    }

    val spaceScopedTools = remember(availableTools, activeSpace) {
        when (activeSpace) {
            FinancialSpaceMode.PERSONAL -> availableTools
            FinancialSpaceMode.BUSINESS -> availableTools.filter {
                it in setOf(
                    HubTool.BUSINESS,
                    HubTool.SCAN_RECEIPT,
                    HubTool.RECEIPT_VAULT,
                    HubTool.IMPORT_CSV,
                    HubTool.CARDS,
                    HubTool.MONTHLY_REPLAY,
                    HubTool.TAX_POCKET,
                    HubTool.SALARY,
                    HubTool.MTD,
                    HubTool.INCOME_TAX
                )
            }
            FinancialSpaceMode.SHARED -> availableTools.filter {
                it in setOf(
                    HubTool.SHARED_FINANCE,
                    HubTool.BILL_SPLIT,
                    HubTool.LIFE,
                    HubTool.LIFE_GOALS
                )
            }
        }
    }

    val searchMatches = remember(availableTools, query, context) {
        val q = query.trim()
        if (q.isBlank()) emptyList() else ExploreSearchIndex.search(q, availableTools, context)
    }

    val favoriteTools = remember(availableTools, favorites) {
        if (favorites.isEmpty()) emptyList() else availableTools.filter { it.name in favorites }
    }

    val activeGroup = if (activeSpace == FinancialSpaceMode.PERSONAL && query.isBlank()) selectedGroup else null
    val effectiveOnBack: (() -> Unit)? = when {
        activeGroup != null -> ({ selectedGroup = null })
        onBack != null -> onBack
        else -> null
    }
    val screenTitle = when {
        activeGroup != null -> stringResource(activeGroup.titleRes)
        onBack == null -> stringResource(R.string.nav_explore)
        else -> stringResource(R.string.st_financial_hub)
    }
    val screenSubtitle = when {
        activeGroup != null -> stringResource(activeGroup.subtitleRes)
        onBack == null -> stringResource(R.string.ex_all_tools_subtitle)
        else -> stringResource(R.string.t_calculators_and_malaysian_money_tool)
    }

    SettingsPageScaffold(
        title = screenTitle,
        subtitle = screenSubtitle,
        onBack = effectiveOnBack,
        contentPaddingOverride = contentPadding
    ) {
        if (onSelectSpace != null && activeGroup == null) {
            item(key = "hub_space_switcher", contentType = "space_switcher") {
                DuitStaggeredEntrance(index = 0) {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FinancialSpaceMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    FinancialSpaceMode.PERSONAL -> com.diniy.duit.core.locale.tr("Personal")
                                    FinancialSpaceMode.BUSINESS -> com.diniy.duit.core.locale.tr("Business")
                                    FinancialSpaceMode.SHARED -> com.diniy.duit.core.locale.tr("Shared")
                                }
                                SpatialGlassPill(
                                    label = label,
                                    modifier = Modifier.weight(1f),
                                    selected = activeSpace == mode,
                                    onClick = {
                                        selectedGroup = null
                                        onSelectSpace(mode)
                                    }
                                )
                            }
                        }
                        if (activeSpace != FinancialSpaceMode.PERSONAL) {
                            val ctaLabel = when (activeSpace) {
                                FinancialSpaceMode.BUSINESS -> stringResource(R.string.ex_open_business_mode)
                                FinancialSpaceMode.SHARED -> stringResource(R.string.ex_open_shared_finance)
                                FinancialSpaceMode.PERSONAL -> ""
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (spaceScopedTools.size == 1) {
                                        stringResource(R.string.ex_space_tools_count_one)
                                    } else {
                                        stringResource(R.string.ex_space_tools_count, spaceScopedTools.size)
                                    },
                                    style = typography.caption,
                                    color = colors.secondaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                PrismaticButton(
                                    text = ctaLabel,
                                    onClick = {
                                        tool = if (activeSpace == FinancialSpaceMode.BUSINESS) {
                                            HubTool.BUSINESS
                                        } else {
                                            HubTool.SHARED_FINANCE
                                        }
                                    },
                                    variant = PrismaticButtonVariant.Primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "hub_search", contentType = "search") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrismaticTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(R.string.t_search_tools),
                    placeholder = stringResource(R.string.ex_search_placeholder),
                    modifier = Modifier.weight(1f)
                )
                if (query.isNotEmpty()) {
                    SpatialGlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.ex_clear_search),
                        onClick = { query = "" }
                    )
                }
            }
        }

        if (query.isNotBlank()) {
            if (searchMatches.isEmpty()) {
                item(key = "hub_empty", contentType = "empty_state") {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Subtle) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.f_no_tools_match_x_aeb3, query),
                                style = typography.cardTitle,
                                color = colors.primaryText
                            )
                            Text(
                                text = stringResource(R.string.ex_search_empty_hint),
                                style = typography.supportingInfo,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            } else {
                item(key = "hub_search_results", contentType = "group_card") {
                    SpatialGlassSection(title = stringResource(R.string.ex_search_results_count, searchMatches.size)) {
                        SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                            searchMatches.forEach { t ->
                                val groupName = stringResource(t.exploreGroup.titleRes)
                                HubRow(
                                    title = com.diniy.duit.core.locale.tr(t.title),
                                    subtitle = "$groupName · ${com.diniy.duit.core.locale.tr(t.subtitle)}",
                                    onClick = { openTool(t) },
                                    isFavorite = if (onToggleFavorite != null) t.name in favorites else null,
                                    onToggleFavorite = onToggleFavorite?.let { toggle -> { toggle(t.name) } }
                                )
                            }
                        }
                    }
                }
            }
        } else if (activeGroup != null) {
            if (activeGroup == ExploreGroup.MORE_TOOLS) {
                MoreToolsSubgroup.entries.forEachIndexed { idx, subgroup ->
                    val subTools = personalGroupTools[ExploreGroup.MORE_TOOLS]
                        .orEmpty()
                        .filter { it.moreToolsSubgroup == subgroup }
                    if (subTools.isNotEmpty()) {
                        item(key = "hub_sub_${subgroup.name}", contentType = "group_card") {
                            DuitStaggeredEntrance(index = idx, entranceKey = activeGroup) {
                                SpatialGlassSection(title = stringResource(subgroup.titleRes)) {
                                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                                        subTools.forEach { t ->
                                            HubRow(
                                                title = com.diniy.duit.core.locale.tr(t.title),
                                                subtitle = com.diniy.duit.core.locale.tr(t.subtitle),
                                                onClick = { openTool(t) },
                                                isFavorite = if (onToggleFavorite != null) t.name in favorites else null,
                                                onToggleFavorite = onToggleFavorite?.let { toggle -> { toggle(t.name) } }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val groupTools = personalGroupTools[activeGroup].orEmpty()
                if (activeGroup == ExploreGroup.AUTOMATE) {
                    item(key = "hub_automate_review_shortcut", contentType = "group_card") {
                        DuitStaggeredEntrance(index = 0, entranceKey = activeGroup) {
                            SpatialGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                tier = SpatialGlassTier.Standard,
                                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                val reviewSub = if (pendingAutomationCount > 0) {
                                    stringResource(R.string.ex_payments_to_review_pending, pendingAutomationCount)
                                } else {
                                    stringResource(R.string.ex_payments_to_review_sub)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .candyPressable(
                                            onClick = { openTool(HubTool.AUTOMATION) },
                                            onClickLabel = stringResource(R.string.ex_payments_to_review)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CandyIconBlob(icon = Icons.Rounded.Inbox, tone = CandyTone.Sunny, size = 40.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.ex_payments_to_review),
                                            style = typography.transactionDescription,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = reviewSub,
                                            style = typography.caption,
                                            color = if (pendingAutomationCount > 0) colors.primaryAction else colors.secondaryText
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "hub_group_tools_${activeGroup.name}", contentType = "group_card") {
                    DuitStaggeredEntrance(index = 1, entranceKey = activeGroup) {
                        SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                            groupTools.forEach { t ->
                                HubRow(
                                    title = com.diniy.duit.core.locale.tr(t.title),
                                    subtitle = com.diniy.duit.core.locale.tr(t.subtitle),
                                    onClick = { openTool(t) },
                                    isFavorite = if (onToggleFavorite != null) t.name in favorites else null,
                                    onToggleFavorite = onToggleFavorite?.let { toggle -> { toggle(t.name) } }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (favoriteTools.isNotEmpty()) {
                item(key = "hub_favorites", contentType = "group_card") {
                    DuitStaggeredEntrance(index = 1) {
                        SpatialGlassSection(title = stringResource(R.string.ex_favorites)) {
                            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                                favoriteTools.forEach { t ->
                                    HubRow(
                                        title = com.diniy.duit.core.locale.tr(t.title),
                                        subtitle = com.diniy.duit.core.locale.tr(t.subtitle),
                                        onClick = { openTool(t) },
                                        isFavorite = true,
                                        onToggleFavorite = onToggleFavorite?.let { toggle -> { toggle(t.name) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeSpace == FinancialSpaceMode.PERSONAL) {
                ExploreGroup.entries.forEachIndexed { idx, group ->
                    val count = personalGroupTools[group].orEmpty().size
                    if (count > 0) {
                        item(key = "explore_group_${group.name}", contentType = "explore_group_card") {
                            DuitStaggeredEntrance(index = idx + 2) {
                                ExploreGroupCard(
                                    group = group,
                                    toolCount = count,
                                    onClick = { selectedGroup = group }
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "space_tools_${activeSpace.name}", contentType = "group_card") {
                    DuitStaggeredEntrance(index = 2) {
                        SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                            spaceScopedTools.forEach { t ->
                                HubRow(
                                    title = com.diniy.duit.core.locale.tr(t.title),
                                    subtitle = com.diniy.duit.core.locale.tr(t.subtitle),
                                    onClick = { openTool(t) },
                                    isFavorite = if (onToggleFavorite != null) t.name in favorites else null,
                                    onToggleFavorite = onToggleFavorite?.let { toggle -> { toggle(t.name) } }
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "hub_note", contentType = "note") {
            Text(
                stringResource(
                    R.string.ui_hub_statutory_note,
                    stringResource(R.string.ui_hub_statutory_ruleset)
                ),
                style = typography.caption,
                color = colors.secondaryText
            )
        }
    }
}

@Composable
private fun ExploreGroupCard(
    group: ExploreGroup,
    toolCount: Int,
    onClick: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val title = stringResource(group.titleRes)
    val subtitle = stringResource(group.subtitleRes)
    val (icon, tone) = when (group) {
        ExploreGroup.MANAGE -> Icons.Rounded.AccountBalanceWallet to CandyTone.Coral
        ExploreGroup.UNDERSTAND -> Icons.Rounded.Insights to CandyTone.Mint
        ExploreGroup.AUTOMATE -> Icons.Rounded.AutoMode to CandyTone.Sunny
        ExploreGroup.MORE_TOOLS -> Icons.Rounded.Widgets to CandyTone.Sky
    }

    SpatialGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tier = SpatialGlassTier.Standard,
        onClick = onClick,
        onClickLabel = stringResource(R.string.ui_open_x, title)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CandyIconBlob(icon = icon, tone = tone, size = 44.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = typography.cardTitle,
                        color = colors.primaryText
                    )
                    Text(
                        text = if (toolCount == 1) {
                            stringResource(R.string.ex_group_count_pill_one)
                        } else {
                            stringResource(R.string.ex_group_count_pill, toolCount)
                        },
                        style = typography.caption,
                        color = colors.secondaryText
                    )
                }
                Text(
                    text = subtitle,
                    style = typography.supportingInfo,
                    color = colors.secondaryText
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun HubRow(
    title: String,
    subtitle: String,
    isFavorite: Boolean? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val openLabel = stringResource(R.string.ui_open_x, title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .candyPressable(onClick = onClick, onClickLabel = openLabel)
            .padding(start = 14.dp, end = if (onToggleFavorite != null) 6.dp else 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = SpatialTheme.typography.transactionDescription, color = SpatialTheme.colors.primaryText)
            Text(subtitle, style = SpatialTheme.typography.caption, color = SpatialTheme.colors.secondaryText)
        }
        if (onToggleFavorite != null && isFavorite != null) {
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.ex_unpin_tool else R.string.ex_pin_tool,
                        title
                    ),
                    tint = if (isFavorite) SpatialTheme.colors.primaryAction else SpatialTheme.colors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ---------------- Tool pages ----------------

@Composable
private fun HubToolScreen(
    tool: HubTool,
    contentPadding: PaddingValues? = null,
    onBack: () -> Unit
) {
    SettingsPageScaffold(
        title = com.diniy.duit.core.locale.tr(tool.title),
        subtitle = com.diniy.duit.core.locale.tr(tool.subtitle),
        onBack = onBack,
        contentPaddingOverride = contentPadding
    ) {
        when (tool) {
            HubTool.HEALTH -> healthTool()
            HubTool.NET_WORTH -> netWorthTool()
            HubTool.AUTOMATION -> automationTool()
            HubTool.MONTHLY_REPLAY -> replayTool()
            HubTool.BILL_SPLIT -> billSplitTool()
            HubTool.IMPORT_CSV -> csvImportTool()
            HubTool.LIFE_GOALS -> lifeGoalsTool()
            HubTool.MTD -> mtdTool()
            HubTool.BUSINESS -> businessTool()
            HubTool.ASSISTANT -> assistantTool()
            HubTool.SCAN_RECEIPT -> receiptScanTool()
            HubTool.CARDS -> smartCardsTool()
            HubTool.AUTO_BACKUP -> autoBackupTool()
            HubTool.DEVICE_SYNC -> deviceSyncTool()
            HubTool.SHARED_FINANCE -> sharedFinanceTool()
            HubTool.DEBT_DASHBOARD -> debtDashboardTool()
            HubTool.LIFE -> lifeTool()
            HubTool.ROAD_TAX -> roadTaxTool()
            HubTool.PTPTN -> ptptnTool()
            HubTool.SALARY -> salaryTool()
            HubTool.INCOME_TAX -> incomeTaxTool()
            HubTool.ZAKAT -> zakatTool()
            HubTool.HOUSING_LOAN -> loanTool(flat = false)
            HubTool.CAR_LOAN -> loanTool(flat = true)
            HubTool.AFFORDABILITY -> affordabilityTool()
            HubTool.DEBT_PAYOFF -> debtTool()
            HubTool.EMERGENCY_FUND -> emergencyTool()
            HubTool.FINANCIAL_FREEDOM -> freedomTool()
            HubTool.BUDGETS,
            HubTool.SAVINGS_GOALS,
            HubTool.COMMITMENTS,
            HubTool.RECEIPT_VAULT,
            HubTool.INSIGHTS_OVERVIEW,
            HubTool.TAX_POCKET,
            HubTool.MONEY_CALENDAR -> Unit
        }
        if (tool in EstimatorToolSet) item(key = "tool_disclaimer") {
            Text(
                "Estimate only, not financial advice. Nothing here is saved or changes your records.",
                style = SpatialTheme.typography.caption,
                color = SpatialTheme.colors.secondaryText
            )
        }
    }
}

internal fun sen(raw: String): Long? = if (raw.isBlank()) null else MyrFormatter.parseToSen(raw)

/** "4.25" (%) -> 425 bps, reusing the 2-decimal money parser. */
internal fun bps(raw: String): Int? = sen(raw)?.takeIf { it <= 100_00 }?.toInt()

internal fun int(raw: String, range: IntRange): Int? = raw.trim().toIntOrNull()?.takeIf { it in range }

@Composable
internal fun PercentField(value: String, onChange: (String) -> Unit, label: String) {
    PrismaticTextField(
        value = value,
        onValueChange = { v -> if (v.isEmpty() || Regex("""\d{0,3}(\.\d{0,2})?""").matches(v)) onChange(v) },
        label = label,
        suffixText = "%",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
internal fun CountField(value: String, onChange: (String) -> Unit, label: String, suffix: String) {
    PrismaticTextField(
        value = value,
        onValueChange = { v -> if (v.length <= 4 && v.all { it.isDigit() }) onChange(v) },
        label = label,
        suffixText = suffix,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
internal fun InputsCard(content: @Composable () -> Unit) {
    SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
internal fun ResultCard(title: String, rows: List<Pair<String, String>>, note: String? = null) {
    val colors = SpatialTheme.colors
    val type = SpatialTheme.typography
    SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = type.cardTitle, color = colors.primaryText, modifier = Modifier.semantics { heading() })
        rows.forEachIndexed { i, (label, value) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = if (i == 0) 8.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = type.supportingInfo, color = colors.secondaryText, modifier = Modifier.weight(1f).padding(end = 8.dp))
                Text(value, style = type.transactionAmount, color = colors.primaryText)
            }
        }
        if (note != null) Text(note, style = type.caption, color = colors.secondaryText, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
internal fun NeedInput(text: String = "Fill in the fields above to see the result.") {
    Text(text, style = SpatialTheme.typography.supportingInfo, color = SpatialTheme.colors.secondaryText)
}

internal fun rm(sen: Long) = MyrFormatter.format(sen)

@androidx.compose.runtime.Composable
internal fun rmMasked(sen: Long): String = com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(
    sen,
    com.diniy.duit.core.ui.state.LocalPrivacySettings.current
)

@androidx.compose.runtime.Composable
internal fun rmBalance(sen: Long): String = com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(
    sen,
    com.diniy.duit.core.ui.state.LocalPrivacySettings.current
)

internal fun pct(bps: Int): String {
    val abs = kotlin.math.abs(bps.toLong())
    val sign = if (bps < 0) "-" else ""
    return "$sign${abs / 100}.${(abs % 100).toString().padStart(2, '0')}%"
}
internal fun duration(months: Int) = when {
    months < 12 -> "$months mo"
    months % 12 == 0 -> "${months / 12} yr"
    else -> "${months / 12} yr ${months % 12} mo"
}

private fun LazyListScope.salaryTool() = item(key = "salary") {
    var gross by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(gross, { gross = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_monthly_gross_salary_71cd))
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_pcb_uses_lhdn_s_computerised_mtd_for))
        }
        val g = sen(gross)
        if (g == null || g == 0L) NeedInput() else {
            val s = MalaysiaStatutory.salary(g)
            ResultCard(
                "Take-home pay ${rmMasked(s.netSen)}",
                listOf(
                    "Gross" to rmMasked(s.grossSen),
                    "EPF (you, 11%)" to "-${rmMasked(s.epf.employeeSen)}",
                    "SOCSO (you)" to "-${rmMasked(s.perkeso.socsoEmployeeSen)}",
                    "EIS (you)" to "-${rmMasked(s.perkeso.eisEmployeeSen)}",
                    "PCB (MTD)" to "-${rmMasked(s.pcbSen)}",
                    "Employer EPF" to rmMasked(s.epf.employerSen),
                    "Employer SOCSO + EIS" to rmMasked(s.perkeso.socsoEmployerSen + s.perkeso.eisEmployerSen),
                    "Total employer cost" to rmMasked(s.employerCostSen)
                ),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_malaysian_employee_under_60_ep_0002)
            )
        }
    }
}

private fun LazyListScope.incomeTaxTool() = item(key = "tax") {
    var income by rememberSaveable { mutableStateOf("") }
    var epf by rememberSaveable { mutableStateOf("") }
    var reliefs by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(income, { income = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_yearly_income_941a))
            PrismaticMoneyField(epf, { epf = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_your_epf_contributions_this_ye_a2f0), supportingText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_relief_capped_at_rm4_000_df95))
            PrismaticMoneyField(reliefs, { reliefs = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_other_reliefs_you_qualify_for_b1c9))
        }
        val i = sen(income)
        if (i == null) NeedInput() else {
            val t = MalaysiaStatutory.incomeTax(i, sen(epf) ?: 0, sen(reliefs) ?: 0)
            ResultCard(
                "Tax payable ${rmMasked(t.taxPayableSen)}",
                listOf(
                    "Chargeable income" to rmMasked(t.chargeableIncomeSen),
                    "Tax before rebate" to rmMasked(t.taxBeforeRebateSen),
                    "RM400 rebate" to "-${rmMasked(t.rebateSen)}",
                    "Budget per month (÷12)" to rmMasked(t.monthlyPcbEstimateSen),
                    "Effective rate" to pct(t.effectiveRateBps)
                ),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_resident_individual_ya_2025_ra_4792)
            )
        }
    }
}

private fun LazyListScope.zakatTool() = item(key = "zakat") {
    var amount by rememberSaveable { mutableStateOf("") }
    var gold by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(amount, { amount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_zakatable_savings_or_income_2eaf))
            PrismaticMoneyField(gold, { gold = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_gold_price_per_gram_bed8), supportingText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_use_the_price_your_state_zakat_2bfe))
        }
        val a = sen(amount)
        val g = sen(gold)
        if (a == null || g == null || g == 0L) NeedInput() else {
            val z = MalaysiaStatutory.zakat(a, g)
            ResultCard(
                if (z.reachesNisab) "Zakat due ${rmMasked(z.zakatSen)}" else "Below nisab",
                listOf("Nisab (85 g gold)" to rmMasked(z.nisabSen), "Your amount" to rmMasked(a), "Zakat (2.5%)" to rmMasked(z.zakatSen)),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_rulings_differ_by_state_and_ty_ffb8)
            )
        }
    }
}

private fun LazyListScope.loanTool(flat: Boolean) = item(key = "loan_$flat") {
    var principal by rememberSaveable { mutableStateOf("") }
    var rate by rememberSaveable { mutableStateOf("") }
    var years by rememberSaveable { mutableStateOf(if (flat) "9" else "35") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(principal, { principal = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_loan_amount_61b3))
            PercentField(rate, { rate = it }, if (flat) "Flat rate per year" else "Interest / profit rate per year")
            CountField(years, { years = it }, "Tenure", "years")
        }
        val p = sen(principal)
        val r = bps(rate)
        val y = int(years, 1..40)
        if (p == null || r == null || y == null) NeedInput() else {
            val res = if (flat) LoanCalculator.flatRate(p, r, y * 12) else LoanCalculator.reducingBalance(p, r, y * 12)
            ResultCard(
                "Monthly ${rmMasked(res.monthlyPaymentSen)}",
                listOf("Loan" to rmMasked(p), "Total interest" to rmMasked(res.totalInterestSen), "Total paid" to rmMasked(res.totalPaidSen), "Payments" to "${y * 12}"),
                note = if (flat) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_flat_rate_charges_interest_on__8b55) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_reducing_balance_interest_is_c_2ad1)
            )
            if (!flat) {
                val first = LoanCalculator.schedule(p, r, y * 12).take(1).firstOrNull()
                if (first != null) ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_first_payment_split_3267), listOf(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_interest_3a12) to rmMasked(first.interestSen), androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_principal_f3b8) to rmMasked(first.principalSen)))
            }
        }
    }
}

private fun LazyListScope.affordabilityTool() = item(key = "afford") {
    var income by rememberSaveable { mutableStateOf("") }
    var commitments by rememberSaveable { mutableStateOf("") }
    var dsr by rememberSaveable { mutableStateOf("60") }
    var rate by rememberSaveable { mutableStateOf("") }
    var years by rememberSaveable { mutableStateOf("35") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(income, { income = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_monthly_net_income_e5c4))
            PrismaticMoneyField(commitments, { commitments = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_existing_monthly_commitments_c988))
            PercentField(dsr, { dsr = it }, "Max debt service ratio (DSR)")
            PercentField(rate, { rate = it }, "Interest / profit rate per year")
            CountField(years, { years = it }, "Tenure", "years")
        }
        val i = sen(income)
        val d = bps(dsr)
        val r = bps(rate)
        val y = int(years, 1..40)
        if (i == null || d == null || r == null || y == null) NeedInput() else {
            val (instalment, principal) = LoanCalculator.affordability(i, sen(commitments) ?: 0, d, r, y * 12)
            ResultCard(
                "Up to ${rmMasked(principal)}",
                listOf("Max new instalment" to rmMasked(instalment), "DSR used" to pct(d)),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_banks_set_their_own_dsr_limits_c299)
            )
        }
    }
}

private fun LazyListScope.debtTool() = item(key = "debt") {
    val names = remember { Array(3) { mutableStateOf("") } }
    val balances = remember { Array(3) { mutableStateOf("") } }
    val rates = remember { Array(3) { mutableStateOf("") } }
    val mins = remember { Array(3) { mutableStateOf("") } }
    var budget by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in 0 until 3) {
            InputsCard {
                PrismaticTextField(names[i].value, { names[i].value = it.take(24) }, "Debt ${i + 1} name")
                PrismaticMoneyField(balances[i].value, { balances[i].value = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_balance_90ee))
                PercentField(rates[i].value, { rates[i].value = it }, "Rate per year")
                PrismaticMoneyField(mins[i].value, { mins[i].value = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_minimum_monthly_payment_283f))
            }
        }
        InputsCard { PrismaticMoneyField(budget, { budget = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_total_you_can_pay_each_month_a06a)) }
        val debts = (0 until 3).mapNotNull { i ->
            val b = sen(balances[i].value) ?: return@mapNotNull null
            if (b == 0L) return@mapNotNull null
            DebtPayoffPlanner.Debt(names[i].value.ifBlank { "Debt ${i + 1}" }, b, bps(rates[i].value) ?: 0, sen(mins[i].value) ?: 0)
        }
        val total = sen(budget)
        if (debts.isEmpty() || total == null) NeedInput() else if (total < debts.sumOf { it.minimumPaymentSen }) {
            NeedInput("Your monthly amount is below the total of the minimum payments.")
        } else {
            DebtPayoffPlanner.Strategy.entries.forEach { s ->
                val plan = DebtPayoffPlanner.plan(debts, total, s)
                val label = if (s == DebtPayoffPlanner.Strategy.SNOWBALL) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_snowball_smallest_first_36f7) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_avalanche_highest_rate_first_1137)
                if (!plan.feasible) {
                    ResultCard(label, listOf(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_result_5faa) to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_not_paid_off_in_50_years_f24e)), note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_interest_grows_faster_than_you_5abb))
                } else {
                    ResultCard(
                        label,
                        listOf("Debt-free in" to duration(plan.months), "Total interest" to rmMasked(plan.totalInterestSen)),
                        note = "Order: " + plan.payoffOrder.joinToString(" → ")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.emergencyTool() = item(key = "emergency") {
    var essentials by rememberSaveable { mutableStateOf("") }
    var months by rememberSaveable { mutableStateOf("6") }
    var current by rememberSaveable { mutableStateOf("") }
    var saving by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(essentials, { essentials = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_monthly_essential_spending_446c))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("3", "6", "12").forEach { m ->
                    val label = if (m == "1") {
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_months_one)
                    } else {
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_months_8074, m)
                    }
                    com.diniy.duit.core.ui.components.SpatialGlassPill(
                        label = label,
                        selected = months == m,
                        onClick = { months = m }
                    )
                }
            }
            PrismaticMoneyField(current, { current = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_already_saved_328b))
            PrismaticMoneyField(saving, { saving = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_you_can_save_each_month_4f3a))
        }
        val e = sen(essentials)
        if (e == null || e == 0L) NeedInput() else {
            val ef = PlanningCalculators.emergencyFund(e, months.toInt(), sen(current) ?: 0, sen(saving) ?: 0)
            ResultCard(
                "Target ${rmMasked(ef.targetSen)}",
                listOf(
                    "Still needed" to rmMasked(ef.gapSen),
                    "Time to reach" to (ef.monthsToTarget?.let { if (it == 0) "Reached" else duration(it) } ?: "Add a monthly saving")
                )
            )
        }
    }
}

private fun LazyListScope.freedomTool() = item(key = "freedom") {
    var expenses by rememberSaveable { mutableStateOf("") }
    var swr by rememberSaveable { mutableStateOf("4") }
    var current by rememberSaveable { mutableStateOf("") }
    var monthly by rememberSaveable { mutableStateOf("") }
    var ret by rememberSaveable { mutableStateOf("5") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(expenses, { expenses = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_yearly_spending_in_retirement_95a4))
            PercentField(swr, { swr = it }, "Safe withdrawal rate")
            PrismaticMoneyField(current, { current = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_invested_today_c260))
            PrismaticMoneyField(monthly, { monthly = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_monthly_investing_44d8))
            PercentField(ret, { ret = it }, "Expected yearly return")
        }
        val e = sen(expenses)
        val w = bps(swr)?.takeIf { it > 0 }
        val r = bps(ret)
        if (e == null || w == null || r == null) NeedInput() else {
            val fi = PlanningCalculators.financialFreedom(e, w, sen(current) ?: 0, sen(monthly) ?: 0, r)
            ResultCard(
                "FI number ${rmMasked(fi.targetSen)}",
                listOf("Projected time" to (fi.monthsToTarget?.let { duration(it) } ?: "Over 100 years")),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_projection_based_on_the_return_35d1)
            )
        }
    }
}

package com.diniy.duit.feature.hub

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.FeatureFirstTimeGuideCard
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassSection
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.data.local.entity.AssetEntity
import com.diniy.duit.domain.automation.AutomationMode
import com.diniy.duit.domain.automation.Direction
import com.diniy.duit.domain.automation.Providers
import com.diniy.duit.domain.intelligence.FinancialIntelligence
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.wealth.AssetType
import com.diniy.duit.domain.wealth.NetWorthCalculator
import com.diniy.duit.notifications.DuitNotificationListener
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
private fun container() = (LocalContext.current.applicationContext as DuitApplication).container

@Composable
private fun money(sen: Long): String = PrivacyMask.formatBalance(sen, LocalPrivacySettings.current)

private fun Modifier.androidxSemantics(label: String): Modifier = this.then(Modifier.semantics { contentDescription = label })

@Composable
internal fun Caption(text: String) =
    Text(text, style = SpatialTheme.typography.caption, color = SpatialTheme.colors.secondaryText)

// ---------------- Financial Health ----------------

/** Scheduled debt repayments plus one PayLater instalment per open plan. Shared by Home and the Health screen. */
internal fun monthlyRepaymentsSen(debts: List<com.diniy.duit.domain.model.DebtRecord>, payLater: List<com.diniy.duit.domain.model.PayLaterPlan>): Long =
    debts.filter { !it.isArchived && it.direction == DebtDirection.I_OWE && it.paidSen < it.originalAmountSen }.sumOf { it.scheduledRepaymentSen ?: 0L } +
        payLater.filter { !it.isArchived && it.instalmentCount > 0 && it.paidSen < it.purchaseAmountSen + it.feeOrInterestSen }
            .sumOf { (it.purchaseAmountSen + it.feeOrInterestSen) / it.instalmentCount }

internal fun LazyListScope.healthTool() = item(key = "health") {
    val c = container()
    val wallets by c.walletRepository.observeActiveWallets().collectAsState(initial = emptyList())
    val txs by c.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    val payLater by c.obligationRepository.observePayLaterPlans().collectAsState(initial = emptyList())
    val allocations by c.savingsRepository.observeSavingsAllocations().collectAsState(initial = emptyList())
    val now = remember { System.currentTimeMillis() }
    val liquid = com.diniy.duit.domain.calculator.FinanceSummaryCalculator.calculate(
        wallets = wallets,
        transactions = emptyList(),
        commitments = emptyList(),
        commissions = emptyList(),
        savingsAllocations = allocations
    ).liquidSpendableBalanceSen
    val monthlyDebt = monthlyRepaymentsSen(debts, payLater)
    val score = remember(txs, liquid, monthlyDebt) { FinancialIntelligence.healthScore(txs, liquid, monthlyDebt, now) }
    val forecast = remember(txs, liquid, monthlyDebt) { FinancialIntelligence.cashFlowForecast(txs, liquid, monthlyDebt, now) }
    val anomalies = remember(txs) { FinancialIntelligence.anomalies(txs, LocalDate.now()) }
    val recurring = remember(txs) { FinancialIntelligence.recurring(txs) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val lastAnswer = if (forecast.endSen >= 0L) {
            stringResource(R.string.guide_health_will_last_yes, money(forecast.endSen))
        } else {
            stringResource(R.string.guide_health_will_last_no, money(-forecast.endSen))
        }
        FeatureFirstTimeGuideCard(
            icon = Icons.Rounded.Favorite,
            title = stringResource(R.string.guide_health_qa_title),
            description = lastAnswer,
            highlights = listOf(
                "${stringResource(R.string.guide_health_actual_today)}: ${money(forecast.startSen)}",
                "${stringResource(R.string.guide_health_projected_30d)}: ${money(forecast.endSen)}",
                stringResource(R.string.guide_health_note_actual_vs_proj)
            ),
            tone = if (forecast.endSen >= 0L) CandyTone.Mint else CandyTone.Coral
        )
        if (!score.hasEnoughData) {
            ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_health_score_6036), listOf(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_status_bae7) to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_not_enough_history_7917)), note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_record_at_least_30_days_of_inc_1d8c))
        } else {
            ResultCard(
                "Health Score ${score.score} / 100",
                score.factors.map { it.name to "${it.points} / ${it.maxPoints}" },
                note = score.factors.joinToString("\n") { "• ${it.explanation}" }
            )
        }
        ResultCard(
            "Next 30 days (projection)",
            listOf(
                "Everyday money today" to money(forecast.startSen),
                "Average daily net" to money(forecast.avgDailyNetSen),
                "Known repayments" to money(monthlyDebt),
                "Projected in 30 days" to money(forecast.endSen)
            ),
            note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_a_trend_projection_from_your_l_f51a)
        )
        if (anomalies.isEmpty()) {
            ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_unusual_spending_33c1), listOf(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_this_month_1b47) to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_nothing_unusual_93ef)))
        } else {
            ResultCard(
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_unusual_spending_33c1),
                anomalies.take(5).map { it.category to "${money(it.thisMonthSen)} vs ${money(it.usualSen)}" },
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_categories_over_150_of_your_3__a28f)
            )
        }
        if (recurring.isEmpty()) {
            ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_recurring_subscriptions_81ec), listOf(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_found_bbba) to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_none_yet_80e9)), note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_payments_with_the_same_name_se_8733))
        } else {
            ResultCard(
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_recurring_subscriptions_81ec),
                recurring.take(8).map { (if (it.isSubscription) "${it.title} · subscription" else it.title) to "${money(it.typicalSen)}/mo" },
                note = "Monthly total ${money(recurring.sumOf { it.typicalSen })}. Next dates are estimates."
            )
        }
    }
}

// ---------------- Net Worth ----------------

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.netWorthTool() = item(key = "networth") {
    val c = container()
    val scope = rememberCoroutineScope()
    val wallets by c.walletRepository.observeWallets().collectAsState(initial = emptyList())
    val assets by c.wealthRepository.observeAssets().collectAsState(initial = emptyList())
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    val payLater by c.obligationRepository.observePayLaterPlans().collectAsState(initial = emptyList())
    val cardRows by c.cardRepository.dao.observeCards().collectAsState(initial = emptyList())
    val cardEntryRows by c.cardRepository.dao.observeEntries().collectAsState(initial = emptyList())
    val (cardOwed, cardDebtIds) = cardLiabilities(cardRows, cardEntryRows)
    val nw = NetWorthCalculator.compute(wallets, assets, debts, payLater, cardOwed, cardDebtIds)

    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(AssetType.EPF.name) }
    var value by rememberSaveable { mutableStateOf("") }
    var invested by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun edit(a: AssetEntity?) {
        editingId = a?.id; name = a?.name.orEmpty(); type = a?.type ?: AssetType.EPF.name
        value = a?.let { MyrFormatter.formatInputValue(it.valueSen) }.orEmpty()
        invested = a?.investedSen?.let { MyrFormatter.formatInputValue(it) }.orEmpty()
        error = null; showForm = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (assets.isEmpty() && !showForm) {
            FeatureFirstTimeGuideCard(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                title = stringResource(R.string.guide_networth_title),
                description = stringResource(R.string.guide_networth_desc),
                highlights = listOf(
                    stringResource(R.string.guide_networth_h1),
                    stringResource(R.string.guide_networth_h2),
                    stringResource(R.string.guide_networth_h3)
                ),
                tone = CandyTone.Mint
            )
        }
        ResultCard(
            "Net worth ${money(nw.netWorthSen)}",
            listOf(
                "Wallets" to money(nw.cashSen),
                "Assets" to money(nw.assetsSen),
                "Owed to you" to money(nw.receivablesSen),
                "Debts & PayLater" to (if (nw.liabilitiesSen > 0) "-" else "") + money(nw.liabilitiesSen),
                "Unrealised gain" to money(nw.unrealisedGainSen)
            ),
            note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_assets_are_values_you_enter_wa_8825)
        )
        val valuations by c.wealthRepository.observeValuations().collectAsState(initial = emptyList())
        val history = remember(valuations, assets) { com.diniy.duit.domain.wealth.AssetHistory.series(valuations, assets.map { it.id }.toSet()) }
        if (history.size >= 2) {
            val colors = SpatialTheme.colors
            SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_assets_over_time), style = SpatialTheme.typography.cardTitle, color = colors.primaryText)
                val max = history.maxOf { it.second }.coerceAtLeast(1L)
                val min = history.minOf { it.second }
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(120.dp).padding(top = 10.dp)
                    .androidxSemantics("Asset value from ${money(history.first().second)} to ${money(history.last().second)}")) {
                    val span = (max - min).coerceAtLeast(1L).toFloat()
                    val pts = history.mapIndexed { i, (_, v) -> androidx.compose.ui.geometry.Offset(size.width * i / (history.size - 1), size.height - size.height * ((v - min) / span) * 0.9f - size.height * 0.05f) }
                    pts.zipWithNext { a2, b2 -> drawLine(colors.primaryAction, a2, b2, strokeWidth = 4f, cap = androidx.compose.ui.graphics.StrokeCap.Round) }
                    pts.forEach { drawCircle(colors.primaryAction, 5f, it) }
                }
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_x_from_the_values_you_entered_wa_1064, (java.time.LocalDate.ofEpochDay(history.first().first)), (java.time.LocalDate.ofEpochDay(history.last().first))))
            }
        }
        nw.byGroupSen.forEach { (group, total) ->
            SpatialGlassSection(title = "$group · ${money(total)}") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                    assets.filter { AssetType.from(it.type).group == group }.forEach { a ->
                        val gain = a.investedSen?.let { a.valueSen - it }
                        HubRow(a.name, "${AssetType.from(a.type).label} · ${money(a.valueSen)}" + (gain?.let { " · gain ${money(it)}" } ?: "")) { edit(a) }
                    }
                }
            }
        }
        if (!showForm) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_asset), onClick = { edit(null) }, modifier = Modifier.fillMaxWidth())
        } else {
            InputsCard {
                Text(if (editingId == null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_new_asset_002f) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_update_asset_8e75), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                PrismaticTextField(name, { name = it.take(60) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_name_e_g_kwsp_akaun_1_9d8a))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssetType.entries.forEach { t ->
                        PrismaticButton(
                            text = t.label,
                            onClick = { type = t.name },
                            variant = if (type == t.name) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost
                        )
                    }
                }
                PrismaticMoneyField(value, { value = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_current_value_ed27))
                PrismaticMoneyField(invested, { invested = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_total_put_in_optional_543a), supportingText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_used_to_show_gain_or_loss_1230))
                error?.let { Text(it, color = SpatialTheme.colors.coral, style = SpatialTheme.typography.caption) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_save), modifier = Modifier.weight(1f), onClick = {
                        val v = sen(value)
                        if (name.isBlank() || v == null) { error = "Enter a name and a value."; return@PrismaticButton }
                        scope.launch {
                            runCatching { c.wealthRepository.saveAsset(editingId, name, AssetType.from(type), v, sen(invested), "") }
                                .onSuccess { showForm = false }.onFailure { error = it.message }
                        }
                    })
                    if (editingId != null) {
                        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_delete), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = {
                            val id = editingId ?: return@PrismaticButton
                            scope.launch { c.wealthRepository.deleteAsset(id); showForm = false }
                        })
                    }
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = { showForm = false })
                }
            }
        }
        val flows by c.wealthRepository.observeCashflows().collectAsState(initial = emptyList())
        val focus = assets.firstOrNull { it.id == editingId }
        if (showForm && focus != null) {
            val mine = flows.filter { it.assetId == focus.id }
            val r = com.diniy.duit.domain.wealth.InvestmentReturns.summary(mine, focus.valueSen, java.time.LocalDate.now().toEpochDay())
            ResultCard("Returns · ${focus.name}", listOf(
                "Put in" to money(r.contributedSen), "Taken out" to money(r.withdrawnSen), "Dividends" to money(r.dividendsSen),
                "Gain" to money(r.gainSen), "Total return" to (r.totalReturnBps?.let { pct(it) } ?: "—"),
                "Annual Investment Return (XIRR)" to (r.xirrBps?.let { pct(it) } ?: "—"), "Dividend yield (12 months)" to (r.yieldBps?.let { pct(it) } ?: "—")
            ), note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_from_the_money_you_record_belo_d62e))
            var flowKind by rememberSaveable(focus.id) { mutableStateOf("CONTRIBUTION") }
            var flowAmount by rememberSaveable(focus.id) { mutableStateOf("") }
            var flowDate by rememberSaveable(focus.id) { mutableStateOf(java.time.LocalDate.now().toString()) }
            InputsCard {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CONTRIBUTION" to "Put in", "WITHDRAWAL" to "Took out", "DIVIDEND" to "Dividend").forEach { (k, l) ->
                        PrismaticButton(text = l, modifier = Modifier.weight(1f), onClick = { flowKind = k }, variant = if (flowKind == k) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
                    }
                }
                PrismaticMoneyField(flowAmount, { flowAmount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_amount_43dc))
                PrismaticTextField(flowDate, { flowDate = it.take(10) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_date_yyyy_mm_dd_d59d))
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add), modifier = Modifier.fillMaxWidth(), onClick = {
                    val amt = sen(flowAmount); val d = runCatching { java.time.LocalDate.parse(flowDate) }.getOrNull()
                    if (amt == null || d == null) { error = "Enter an amount and a valid date."; return@PrismaticButton }
                    scope.launch { runCatching { c.wealthRepository.addCashflow(focus.id, flowKind, amt, d.toEpochDay(), "") }.onSuccess { flowAmount = "" }.onFailure { error = it.message } }
                })
                mine.sortedByDescending { it.epochDay }.take(10).forEach { fl ->
                    HubRow("${fl.kind.lowercase().replaceFirstChar { ch -> ch.uppercase() }} · ${money(fl.amountSen)}", "${java.time.LocalDate.ofEpochDay(fl.epochDay)} · tap to delete") { scope.launch { c.wealthRepository.deleteCashflow(fl.id) } }
                }
            }
        }
        Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_duit_does_not_connect_to_kwsp_pnb_ta))
    }
}

// ---------------- Smart Automation ----------------

private fun hasNotificationAccess(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    val me = ComponentName(context, DuitNotificationListener::class.java)
    return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.automationTool() = item(key = "automation") {
    val c = container()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = c.automationRepository
    val mode by repo.mode.collectAsState()
    val pending by repo.observePending().collectAsState(initial = emptyList())
    val rules by repo.observeRules().collectAsState(initial = emptyList())
    val wallets by c.walletRepository.observeActiveWallets().collectAsState(initial = emptyList())
    val categories by c.categoryRepository.observeCategories().collectAsState(initial = emptyList())
    var access by remember { mutableStateOf(hasNotificationAccess(context)) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { access = hasNotificationAccess(context) } }

    var showSupportedApps by rememberSaveable { mutableStateOf(false) }
    var ruleKeyword by rememberSaveable { mutableStateOf("") }
    var ruleCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var ruleWalletId by rememberSaveable { mutableStateOf<Long?>(null) }
    var ruleMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var ruleIsError by rememberSaveable { mutableStateOf(false) }
    val expenseCategories = remember(categories) { categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!access && pending.isEmpty()) {
            FeatureFirstTimeGuideCard(
                icon = Icons.Rounded.AutoMode,
                title = stringResource(R.string.guide_auto_title),
                description = stringResource(R.string.guide_auto_desc),
                highlights = listOf(
                    stringResource(R.string.guide_auto_h1),
                    stringResource(R.string.guide_auto_h2),
                    stringResource(R.string.guide_auto_h3)
                ),
                tone = CandyTone.Sunny
            )
        }
        // Plain-language privacy reassurance (distinct from standard app notifications)
        InputsCard {
            Text(
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_intro_title),
                style = SpatialTheme.typography.cardTitle,
                color = SpatialTheme.colors.primaryText
            )
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_intro_body))
        }

        // Step 1: Supported banks & e-wallets (collapsible to avoid wall-of-text clutter)
        InputsCard {
            Text(
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_step1_apps_title),
                style = SpatialTheme.typography.cardTitle,
                color = SpatialTheme.colors.primaryText
            )
            PrismaticButton(
                text = if (showSupportedApps) {
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_step2_hide)
                } else {
                    androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_step2_show, Providers.all.size)
                },
                variant = PrismaticButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showSupportedApps = !showSupportedApps }
            )
            com.diniy.duit.core.ui.motion.DuitExpandableVisibility(visible = showSupportedApps) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Providers.all.forEach { p ->
                        val status = if (p.formatValidated) "Format checked" else "Beta · always reviewed unless Auto is on"
                        Caption("${p.displayName} · $status")
                    }
                }
            }
        }

        // Step 2: Enable Notification Access (separate Android settings authorization)
        InputsCard {
            Text(
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_step2_access_title),
                style = SpatialTheme.typography.cardTitle,
                color = SpatialTheme.colors.primaryText
            )
            Caption(
                if (access) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_notification_access_is_on_35b5)
                else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_notification_access_is_off_duit_ca_c9be)
            )
            PrismaticButton(
                text = if (access) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_manage_notification_access_d410)
                else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_allow_notification_access_05f8),
                variant = if (access) PrismaticButtonVariant.Secondary else PrismaticButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth(),
                onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            )
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_only_notifications_from_the_apps_bel))
        }

        // Step 3: Recording preference
        InputsCard {
            Text(
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_step3_mode_title),
                style = SpatialTheme.typography.cardTitle,
                color = SpatialTheme.colors.primaryText
            )
            AutomationMode.entries.forEach { m ->
                PrismaticButton(
                    text = m.label,
                    onClick = { repo.setMode(m) },
                    variant = if (mode == m) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Caption(mode.description)
        }

        // Step 4: Payments to review
        val allCards by c.cardRepository.dao.observeCards().collectAsState(initial = emptyList())
        SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_step4_review_title, pending.size)) {
            if (pending.isEmpty()) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_nothing_to_review))
            pending.forEach { item ->
                var walletIndex by rememberSaveable(item.id) {
                    mutableStateOf(wallets.indexOfFirst { it.id == item.suggestedWalletId }.coerceAtLeast(0))
                }
                val type = if (item.direction == Direction.INCOME.name) TransactionType.INCOME else TransactionType.EXPENSE
                val typed = categories.filter { it.type == type && !it.isArchived }
                var categoryId by rememberSaveable(item.id) { mutableStateOf(item.suggestedCategoryId) }
                var actionError by remember(item.id) { mutableStateOf<String?>(null) }
                val matchedCard = item.cardId?.let { cid -> allCards.firstOrNull { it.id == cid } }
                val isCreditCardItem = matchedCard?.kind == com.diniy.duit.domain.cards.CardKind.CREDIT && item.kind in setOf("PAYMENT", "REFUND")
                SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sign = if (type == TransactionType.INCOME) "+" else "-"
                        Text("$sign${money(item.amountSen)} · ${item.merchant.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_unknown_merchant_c395) }}", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_x_confidence_x_d8ac, (com.diniy.duit.domain.automation.Kind.entries.firstOrNull { it.name == item.kind }?.label ?: "Payment"), (Providers.forKey(item.providerKey)?.displayName ?: if (item.providerKey == com.diniy.duit.wear.WearBridge.PROVIDER_KEY) "Wear OS" else item.providerKey), item.confidence))
                        if (matchedCard != null) {
                            Caption("${matchedCard.name} · ••••${matchedCard.last4}")
                        }
                        val wallet = wallets.getOrNull(walletIndex)
                        if (!isCreditCardItem) {
                            PrismaticButton(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_wallet_x_38ad, (wallet?.name ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_a_wallet_first_cfc5))),
                                variant = PrismaticButtonVariant.Ghost,
                                enabled = wallets.size > 1,
                                onClick = { walletIndex = (walletIndex + 1) % wallets.size },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            typed.forEach { cat ->
                                PrismaticButton(
                                    text = cat.name,
                                    onClick = { categoryId = cat.id },
                                    variant = if (categoryId == cat.id) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost
                                )
                            }
                        }
                        actionError?.let {
                            Text(it, style = SpatialTheme.typography.caption, color = SpatialTheme.colors.expense)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrismaticButton(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_record),
                                enabled = isCreditCardItem || wallet != null,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    actionError = null
                                    val wId = wallet?.id ?: 0L
                                    if (!isCreditCardItem && wId <= 0L) return@PrismaticButton
                                    scope.launch {
                                        runCatching { repo.accept(item.id, wId, categoryId) }
                                            .onFailure { err ->
                                                actionError = err.message ?: "Could not record this payment."
                                            }
                                    }
                                }
                            )
                            PrismaticButton(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_dismiss),
                                variant = PrismaticButtonVariant.Ghost,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    actionError = null
                                    scope.launch {
                                        runCatching { repo.dismiss(item.id) }
                                            .onFailure { err ->
                                                actionError = err.message ?: "Could not dismiss item."
                                            }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Transaction Rules (custom + learned)
        InputsCard {
            Text(
                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_rule_add_title),
                style = SpatialTheme.typography.cardTitle,
                color = SpatialTheme.colors.primaryText
            )
            PrismaticTextField(
                value = ruleKeyword,
                onValueChange = { ruleKeyword = it.take(40); ruleMessage = null },
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_rule_keyword_label),
                placeholder = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_rule_keyword_hint)
            )
            if (expenseCategories.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    expenseCategories.take(10).forEach { cat ->
                        PrismaticButton(
                            text = cat.name,
                            onClick = { ruleCategoryId = if (ruleCategoryId == cat.id) null else cat.id },
                            variant = if (ruleCategoryId == cat.id) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost
                        )
                    }
                }
            }
            if (wallets.isNotEmpty()) {
                val chosenRuleWallet = wallets.firstOrNull { it.id == ruleWalletId }
                PrismaticButton(
                    text = chosenRuleWallet?.let {
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_wallet_x_38ad, it.name)
                    } ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_rule_any_wallet),
                    variant = PrismaticButtonVariant.Ghost,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val idx = wallets.indexOfFirst { it.id == ruleWalletId }
                        ruleWalletId = if (idx < 0) wallets.first().id else if (idx + 1 >= wallets.size) null else wallets[idx + 1].id
                    }
                )
            }
            ruleMessage?.let { msg ->
                Text(
                    text = msg,
                    style = SpatialTheme.typography.caption,
                    color = if (ruleIsError) SpatialTheme.colors.expense else SpatialTheme.colors.income
                )
            }
            val savedLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_rule_saved)
            PrismaticButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.auto_rule_save),
                variant = PrismaticButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        runCatching { repo.saveUserRule(ruleKeyword, ruleCategoryId, ruleWalletId) }
                            .onSuccess {
                                ruleKeyword = ""
                                ruleIsError = false
                                ruleMessage = savedLabel
                            }
                            .onFailure { err ->
                                ruleIsError = true
                                ruleMessage = err.message ?: "Enter at least 2 characters"
                            }
                    }
                }
            )
        }

        if (rules.isNotEmpty()) {
            SpatialGlassSection(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_rules)) {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                    rules.forEach { r ->
                        val cat = categories.firstOrNull { it.id == r.categoryId }?.name ?: "No category"
                        HubRow("\"${r.matchText}\" → $cat", if (r.source == "USER") "Your rule · tap to delete" else "Learned from your choices · tap to delete") {
                            scope.launch { repo.deleteRule(r.id) }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Bill Split ----------------

internal fun LazyListScope.billSplitTool() = item(key = "split") {
    var subtotal by rememberSaveable { mutableStateOf("") }
    var service by rememberSaveable { mutableStateOf("10") }
    var sst by rememberSaveable { mutableStateOf("6") }
    var people by rememberSaveable { mutableStateOf("2") }
    // shortcut: only the first 6 people get an editable share; others count as 1. Upgrade to a per-person list if needed.
    val shares = remember { androidx.compose.runtime.mutableStateListOf(*Array(20) { "1" }) }
    val n = people.toIntOrNull()?.coerceIn(1, 20) ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(subtotal, { subtotal = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_bill_before_charges_91af))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { PrismaticTextField(service, { v -> if (Regex("""\d{0,2}(\.\d{0,2})?""").matches(v)) service = v }, "Service %") }
                Column(Modifier.weight(1f)) { PrismaticTextField(sst, { v -> if (Regex("""\d{0,2}(\.\d{0,2})?""").matches(v)) sst = v }, "SST %") }
            }
            PrismaticTextField(people, { v -> if (v.length <= 2 && v.all { it.isDigit() }) people = v }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_people_1_20_859c))
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_shares_1_each_splits_equally_give_so))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until minOf(n, 6)).forEach { i ->
                    Column(Modifier.weight(1f)) {
                        PrismaticTextField(shares[i], { v -> if (v.length <= 1 && v.all { it.isDigit() }) shares[i] = v }, "P${i + 1}")
                    }
                }
            }
        }
        val s = sen(subtotal)
        val weights = (0 until n).map { shares.getOrNull(it)?.toIntOrNull() ?: 0 }
        if (s == null || n == 0 || weights.sum() == 0) NeedInput() else {
            val r = com.diniy.duit.domain.hub.BillSplitter.split(s, sen(service)?.toInt() ?: 0, sen(sst)?.toInt() ?: 0, weights)
            ResultCard(
                "Total ${money(r.totalSen)}",
                listOf("Service charge" to money(r.serviceSen), "SST" to money(r.taxSen)) +
                    r.sharesSen.mapIndexed { i, v -> "Person ${i + 1}" to money(v) },
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_sst_is_charged_on_the_bill_plu_08ac)
            )
        }
    }
}

// ---------------- CSV import ----------------

private const val MAX_CSV_BYTES = 10 * 1024 * 1024

internal fun LazyListScope.csvImportTool() = item(key = "csv") {
    val c = container()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wallets by c.walletRepository.observeActiveWallets().collectAsState(initial = emptyList())
    val existing by c.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val categories by c.categoryRepository.observeCategories().collectAsState(initial = emptyList())
    var rows by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var mapping by remember { mutableStateOf<com.diniy.duit.domain.importer.CsvImport.Mapping?>(null) }
    var walletIndex by rememberSaveable { mutableStateOf(0) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pdfNote by remember { mutableStateOf<String?>(null) }
    val zone = remember { java.time.ZoneId.systemDefault() }

    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        message = null
        runCatching {
            context.contentResolver.openInputStream(uri)!!.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    require(out.size() <= MAX_CSV_BYTES) { "File is larger than 10 MB." }
                }
                out.toByteArray()
            }
        }.onSuccess { bytes ->
            busy = true
            scope.launch {
                runCatching {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        when {
                            bytes.size > 4 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "%PDF" -> {
                                val f = java.io.File(context.cacheDir, "statement-import.pdf").apply { writeBytes(bytes) }
                                try {
                                    val r = com.diniy.duit.core.ocr.StatementPdf.extract(context, f)
                                    val note = "Read ${r.pages} page(s)" + if (r.ocrPages > 0) ", ${r.ocrPages} scanned page(s) with on-device OCR. Check every row." else "."
                                    note to com.diniy.duit.domain.importer.StatementTextParser.rows(r.text, java.time.LocalDate.now().year)
                                } finally { f.delete() }
                            }
                            com.diniy.duit.domain.importer.XlsxReader.isXlsx(bytes) -> null to com.diniy.duit.domain.importer.XlsxReader.read(bytes)
                            else -> null to com.diniy.duit.domain.importer.CsvImport.parse(String(bytes, Charsets.UTF_8))
                        }
                    }
                }.onSuccess { (note, parsed) ->
                    pdfNote = note
                    rows = parsed
                    mapping = parsed.firstOrNull()?.let { com.diniy.duit.domain.importer.CsvImport.guessMapping(it) }
                    if (parsed.size < 2) message = context.getString(com.diniy.duit.R.string.t_no_transactions_found_in_this_file_acda)
                }.onFailure {
                    android.util.Log.w("DuitImport", "Statement import failed", it)
                    message = it.message?.takeIf { m -> m.isNotBlank() } ?: "Couldn't read this file (${it.javaClass.simpleName})."
                }
                busy = false
            }
        }.onFailure { message = it.message ?: "Couldn't read this file." }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_pick_a_csv_excel_xlsx_or_pdf_stateme))
            PrismaticButton(text = if (rows.isEmpty()) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_choose_statement_file_b297) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_choose_another_file_6235), modifier = Modifier.fillMaxWidth(),
                onClick = { picker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/pdf")) })
            val wallet = wallets.getOrNull(walletIndex)
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_into_wallet_x_4e79, (wallet?.name ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_a_wallet_first_cfc5))), variant = PrismaticButtonVariant.Ghost, enabled = wallets.size > 1,
                modifier = Modifier.fillMaxWidth(), onClick = { walletIndex = (walletIndex + 1) % wallets.size })
            if (busy && rows.isEmpty()) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reading_the_file_on_this_phone))
            pdfNote?.let { Caption(it) }
            message?.let { Text(it, style = SpatialTheme.typography.supportingInfo, color = SpatialTheme.colors.primaryText) }
        }
        val header = rows.firstOrNull()
        val m = mapping
        if (header != null && m != null) {
            InputsCard {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_columns), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                val noneLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_none_6eef)
                fun label(i: Int) = if (i < 0) noneLabel else header.getOrNull(i)?.ifBlank { "Column ${i + 1}" } ?: "None"
                fun next(i: Int) = if (i + 1 >= header.size) -1 else i + 1
                listOf<Triple<String, Int, (Int) -> com.diniy.duit.domain.importer.CsvImport.Mapping>>(
                    Triple("Date", m.dateCol) { v -> m.copy(dateCol = v) },
                    Triple(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_description_55f8), m.descriptionCol) { v -> m.copy(descriptionCol = v) },
                    Triple("Amount (+/-)", m.amountCol) { v -> m.copy(amountCol = v) },
                    Triple("Money out", m.debitCol) { v -> m.copy(debitCol = v) },
                    Triple("Money in", m.creditCol) { v -> m.copy(creditCol = v) }
                ).forEach { (role, col, set) ->
                    PrismaticButton(text = "$role: ${label(col)}", variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { mapping = set(next(col)) })
                }
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_tap_a_role_to_change_its_column_use_))
            }
            val wallet = wallets.getOrNull(walletIndex)
            if (m.isValid && wallet != null) {
                val preview = remember(rows, m, existing, wallet.id) {
                    com.diniy.duit.domain.importer.CsvImport.buildPreview(rows, m, hasHeader = true, existing = existing, walletId = wallet.id, zone = zone)
                }
                val ok = preview.filter { it.status == com.diniy.duit.domain.importer.CsvImport.Status.OK }
                val previewPrivacy = LocalPrivacySettings.current
                ResultCard(
                    "Preview",
                    listOf(
                        "Ready to import" to ok.size.toString(),
                        "Duplicates skipped" to preview.count { it.status == com.diniy.duit.domain.importer.CsvImport.Status.DUPLICATE }.toString(),
                        "Unclear rows skipped" to preview.count { it.status == com.diniy.duit.domain.importer.CsvImport.Status.INVALID }.toString(),
                        "Money in" to money(ok.filter { it.type == TransactionType.INCOME }.sumOf { it.amountSen }),
                        "Money out" to money(ok.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountSen })
                    ),
                    note = preview.take(12).joinToString("\n") { r ->
                        val amt = if (r.status == com.diniy.duit.domain.importer.CsvImport.Status.INVALID) "" else " ${if (r.type == TransactionType.INCOME) "+" else "-"}${PrivacyMask.formatBalance(r.amountSen, previewPrivacy)}"
                        "#${r.index} ${r.date ?: "?"} ${r.description.take(24)}$amt" + if (r.reason.isNotEmpty()) " · ${r.reason}" else ""
                    }
                )
                val importedNote = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_imported_from_csv_c3af)
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_import_x_transactions_e6b7, ok.size), enabled = ok.isNotEmpty() && !busy, isLoading = busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    scope.launch {
                        var done = 0
                        var failed = 0
                        var lastError: String? = null
                        ok.forEach { r ->
                            val type = r.type ?: run { failed++; return@forEach }
                            val catName = com.diniy.duit.domain.automation.MerchantCategorizer.keywordCategory(r.description)
                            val cat = categories.firstOrNull { it.name == catName && it.type == type && !it.isArchived }
                            val at = com.diniy.duit.domain.importer.CsvImport.occurredAt(r.date!!, zone)
                            runCatching {
                                c.transactionRepository.recordTransaction(
                                    com.diniy.duit.domain.model.FinanceTransaction(
                                        id = 0L, walletId = wallet.id, targetWalletId = null, type = type, amountSen = r.amountSen,
                                        category = cat?.name ?: if (type == TransactionType.INCOME) "Other Income" else "Other Expense",
                                        title = r.description, note = importedNote, commitmentId = null, occurredAtEpochMs = at,
                                        createdAtEpochMs = System.currentTimeMillis(), categoryId = cat?.id, submissionId = "csv:${r.key}"
                                    )
                                )
                            }.onSuccess { done++ }
                                .onFailure { err ->
                                    failed++
                                    lastError = err.message
                                }
                        }
                        busy = false
                        val baseMsg = context.getString(com.diniy.duit.R.string.f_imported_x_of_x_wallet_balance_upd_9389, done, ok.size)
                        message = if (failed > 0) {
                            "$baseMsg ($failed failed${lastError?.let { ": $it" }.orEmpty()})"
                        } else {
                            baseMsg
                        }
                        if (failed == 0) {
                            rows = emptyList(); mapping = null
                        }
                    }
                })
            }
        }
    }
}

// ---------------- Life goal planner ----------------

internal fun LazyListScope.lifeGoalsTool() = item(key = "lifegoals") {
    var preset by rememberSaveable { mutableStateOf("Hari Raya") }
    var target by rememberSaveable { mutableStateOf("") }
    var saved by rememberSaveable { mutableStateOf("") }
    var months by rememberSaveable { mutableStateOf("12") }
    val notes = mapOf(
        "Hari Raya" to "Think duit raya, baju raya, travel back home, open house and kuih.",
        "Wedding" to "Think hantaran, mas kahwin, venue, catering, photographer and outfits.",
        "Haji & Umrah" to "Check Tabung Haji and licensed agents for current package prices; add personal spending money."
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                notes.keys.forEach { k ->
                    PrismaticButton(text = k, onClick = { preset = k }, modifier = Modifier.weight(1f),
                        variant = if (preset == k) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
                }
            }
            Caption(notes[preset].orEmpty())
            PrismaticMoneyField(target, { target = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_total_you_ll_need_0441))
            PrismaticMoneyField(saved, { saved = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_already_saved_328b))
            PrismaticTextField(months, { v -> if (v.length <= 3 && v.all { it.isDigit() }) months = v }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_months_until_then_c892))
        }
        val t = sen(target)
        val m = months.toIntOrNull()?.takeIf { it in 1..240 }
        if (t == null || m == null) NeedInput() else {
            val monthly = com.diniy.duit.domain.hub.PlanningCalculators.monthlyToReach(t, sen(saved) ?: 0, m)
            ResultCard(
                "Save ${money(monthly)} a month",
                listOf("Goal" to money(t), "Still needed" to money((t - (sen(saved) ?: 0)).coerceAtLeast(0)), "Months" to m.toString()),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_tip_create_a_savings_goal_in_p_0f3b)
            )
        }
    }
}

package com.diniy.duit.feature.hub

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.export.ReportDoc
import com.diniy.duit.core.export.ReportFiles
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
import com.diniy.duit.data.local.entity.LifeItemEntity
import com.diniy.duit.domain.assistant.FinancialAssistant
import com.diniy.duit.domain.hub.DebtPayoffPlanner
import com.diniy.duit.domain.hub.MonthlyReplay
import com.diniy.duit.domain.life.LifeCalculators
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.wealth.NetWorthCalculator
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
private fun money(sen: Long) = PrivacyMask.formatBalance(sen, LocalPrivacySettings.current)

// ---------------- Replay (week / month / year) ----------------

internal fun LazyListScope.replayTool() = item(key = "replay") {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val context = LocalContext.current
    val txs by c.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    var span by rememberSaveable { mutableStateOf(MonthlyReplay.Span.MONTH.name) }
    var offset by rememberSaveable { mutableStateOf(0) }
    val today = remember { LocalDate.now() }
    val range = MonthlyReplay.range(MonthlyReplay.Span.valueOf(span), offset, today)
    val r = remember(txs, range) { MonthlyReplay.buildRange(txs, range, today) }
    val colors = SpatialTheme.colors
    val prevLabel = stringResource(
        when (range.span) {
            MonthlyReplay.Span.WEEK -> R.string.replay_prev_week
            MonthlyReplay.Span.MONTH -> R.string.replay_prev_month
            MonthlyReplay.Span.YEAR -> R.string.replay_prev_year
        }
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("WEEK" to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_weekly_158f), "MONTH" to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_monthly_d31e), "YEAR" to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_yearly_7622)).forEach { (k, l) ->
                PrismaticButton(text = l, modifier = Modifier.weight(1f), onClick = { span = k; offset = 0 }, variant = if (span == k) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_previous), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), enabled = offset < 60, onClick = { offset++ })
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_next), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), enabled = offset > 0, onClick = { offset-- })
        }
        val changeLine = r.expenseChangePct?.let { pct ->
            when {
                pct < 0 -> stringResource(R.string.replay_qa_spend_less, (-pct).toString(), prevLabel)
                pct > 0 -> stringResource(R.string.replay_qa_spend_more, pct.toString(), prevLabel)
                else -> stringResource(R.string.replay_qa_spend_same, prevLabel)
            }
        }
        val biggestLine = r.topCategories.firstOrNull()?.let { (cat, amt) ->
            stringResource(R.string.replay_qa_biggest, cat, money(amt))
        }
        if (r.transactionCount == 0) {
            FeatureFirstTimeGuideCard(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.guide_replay_title),
                description = stringResource(R.string.guide_replay_desc),
                highlights = listOf(
                    stringResource(R.string.guide_replay_h1),
                    stringResource(R.string.guide_replay_h2)
                ),
                tone = CandyTone.Sky
            )
        } else if (changeLine != null || biggestLine != null) {
            InputsCard {
                Text(
                    text = stringResource(R.string.replay_qa_title),
                    style = SpatialTheme.typography.cardTitle,
                    color = colors.primaryText
                )
                changeLine?.let { Caption(it) }
                biggestLine?.let { Caption(it) }
            }
        }
        val vsText = stringResource(R.string.replay_vs_prev, prevLabel)
        val deltaText = r.expenseChangePct?.let {
            if (it <= 0) stringResource(R.string.replay_pct_less, -it)
            else stringResource(R.string.replay_pct_more, it)
        } ?: "—"
        val summary = listOf(
            "Income" to money(r.incomeSen), "Spending" to money(r.expenseSen), "Net" to money(r.netSen),
            "Saved" to (r.savingsRatePct?.let { "$it%" } ?: "—"),
            vsText to deltaText,
            "No-spend days" to r.noSpendDays.toString(), "Transactions" to r.transactionCount.toString()
        )
        ResultCard(range.label, summary, note = if (r.transactionCount == 0) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_no_records_in_this_period_yet_99a0) else null)
        if (r.topCategories.isNotEmpty()) ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_top_categories_3996), r.topCategories.map { it.first to money(it.second) },
            note = r.biggestExpense?.let { "Biggest expense: ${it.title.ifBlank { it.category }}, ${money(it.amountSen)}" })
        if (range.span == MonthlyReplay.Span.YEAR) {
            val months = MonthlyReplay.monthlyTotals(txs, range.start.year)
            val max = (months.maxOrNull() ?: 0L).coerceAtLeast(1L)
            SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_spending_by_month), style = SpatialTheme.typography.cardTitle, color = colors.primaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
                    months.forEachIndexed { i, v ->
                        val monthSemantics = if (LocalPrivacySettings.current.isAnyMaskActive) {
                            context.getString(com.diniy.duit.R.string.f_month_x_x_d7fb, (i + 1), PrivacyMask.MASKED_MYR)
                        } else {
                            context.getString(com.diniy.duit.R.string.f_month_x_x_d7fb, (i + 1), MyrFormatter.format(v))
                        }
                        Column(Modifier.weight(1f).semantics { contentDescription = monthSemantics }) {
                            Box(Modifier.fillMaxWidth().height(80.dp)) {
                                Box(Modifier.fillMaxWidth().height((80f * v / max).dp.coerceAtLeast(2.dp)).align(androidx.compose.ui.Alignment.BottomCenter)
                                    .clip(RoundedCornerShape(4.dp)).background(colors.primaryAction.copy(alpha = if (v == 0L) 0.12f else 0.85f)))
                            }
                            Text("JFMAMJJASOND"[i].toString(), style = SpatialTheme.typography.caption, color = colors.secondaryText)
                        }
                    }
                }
            }
        } else {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_spending_heatmap), style = SpatialTheme.typography.cardTitle, color = colors.primaryText)
                val max = (r.dailyExpenseSen.maxOrNull() ?: 0L).coerceAtLeast(1L)
                val firstDow = range.start.dayOfWeek.value - 1
                val cells = List(firstDow) { -1L } + r.dailyExpenseSen
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
                    cells.chunked(7).forEach { week ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (0 until 7).forEach { i ->
                                val v = week.getOrNull(i) ?: -1L
                                Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(6.dp))
                                    .background(if (v < 0) Color.Transparent else colors.primaryAction.copy(alpha = if (v <= 0) 0.08f else 0.25f + 0.75f * (v.toFloat() / max))))
                            }
                        }
                    }
                }
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_darker_more_spending_that_day_empty_))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val doc = ReportDoc("duit. ${range.label}", listOf("${range.start} to ${range.end}", "Transfers between your own wallets are excluded."),
                listOf(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_summary_12b7) to summary.map { (a, b) -> a to b }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_top_categories_3996) to r.topCategories.map { it.first to money(it.second) }))
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_pdf_report), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.weight(1f), enabled = r.transactionCount > 0,
                onClick = { ReportFiles.exportAndShare(context, doc, "duit-${range.span.name.lowercase()}-${range.start}", pdf = true) })
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_excel_a08e), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.weight(1f), enabled = r.transactionCount > 0,
                onClick = { ReportFiles.exportAndShare(context, doc, "duit-${range.span.name.lowercase()}-${range.start}", pdf = false) })
        }
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_share_summary_no_amounts), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), enabled = r.transactionCount > 0, onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, MonthlyReplay.shareText(r).replaceFirst(Regex("""^My .*? money replay"""), "My ${range.label} money replay"))
            context.startActivity(Intent.createChooser(send, "Share replay").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        })
        if (LocalPrivacySettings.current.isAnyMaskActive) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_amounts_are_hidden_on_screen_pdf_and))
    }
}

// ---------------- Financial Assistant ----------------

internal fun LazyListScope.assistantTool() = item(key = "assistant") {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val txs by c.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val wallets by c.walletRepository.observeWallets().collectAsState(initial = emptyList())
    val assets by c.wealthRepository.observeAssets().collectAsState(initial = emptyList())
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    val payLater by c.obligationRepository.observePayLaterPlans().collectAsState(initial = emptyList())
    val categories by c.categoryRepository.observeCategories().collectAsState(initial = emptyList())
    val cardRows by c.cardRepository.dao.observeCards().collectAsState(initial = emptyList())
    val cardEntryRows by c.cardRepository.dao.observeEntries().collectAsState(initial = emptyList())
    val (cardOwed, cardDebtIds) = cardLiabilities(cardRows, cardEntryRows)
    var question by rememberSaveable { mutableStateOf("") }
    val history = remember { mutableStateListOf<Pair<String, String>>() }
    val privacy = LocalPrivacySettings.current
    fun ask(q: String) {
        if (q.isBlank()) return
        val ctx = FinancialAssistant.Context(
            txs, wallets.filter { !it.isArchived && it.isIncludedInTotalBalance }.sumOf { it.balanceSen },
            NetWorthCalculator.compute(wallets, assets, debts, payLater, cardOwed, cardDebtIds), categories.map { it.name }.distinct(), LocalDate.now()
        )
        val a = FinancialAssistant.answer(q, ctx).text
        history.add(0, q to if (privacy.isAnyMaskActive) a.replace(Regex("""-?RM [\d,]+\.\d{2}"""), PrivacyMask.MASKED_MYR) else a)
        question = ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticTextField(question, { question = it.take(160) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_ask_about_your_money_1edd))
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_ask), enabled = question.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = { ask(question) })
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_answers_come_only_from_records_on_th))
        }
        if (history.isEmpty()) {
            FinancialAssistant.SUPPORTED.take(5).forEach { s -> HubRow(s.substringBefore(" / "), androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_tap_to_ask_802f)) { ask(s.substringBefore(" / ")) } }
        }
        history.forEach { (q, a) ->
            SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(q, style = SpatialTheme.typography.caption, color = SpatialTheme.colors.secondaryText)
                Text(a, style = SpatialTheme.typography.supportingInfo, color = SpatialTheme.colors.primaryText, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

// ---------------- Debt dashboard (from saved debts and PayLater) ----------------

internal fun LazyListScope.debtDashboardTool() = item(key = "debtdash") {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    val payLater by c.obligationRepository.observePayLaterPlans().collectAsState(initial = emptyList())
    val rates = remember { mutableStateMapOf() }
    var extra by rememberSaveable { mutableStateOf("") }
    val owe = debts.filter { !it.isArchived && it.direction == DebtDirection.I_OWE && it.originalAmountSen > it.paidSen }
    val pl = payLater.filter { !it.isArchived && it.purchaseAmountSen + it.feeOrInterestSen > it.paidSen }
    val rows = owe.map { Triple("debt-${it.id}", "${it.title.ifBlank { it.counterpartyName }} (debt)", it.originalAmountSen - it.paidSen) to (it.scheduledRepaymentSen ?: 0L) } +
        pl.map { Triple("pl-${it.id}", "${it.title} · ${it.providerName}", it.purchaseAmountSen + it.feeOrInterestSen - it.paidSen) to (it.purchaseAmountSen + it.feeOrInterestSen) / it.instalmentCount.coerceAtLeast(1) }
    val total = rows.sumOf { it.first.third }
    val minimums = rows.sumOf { it.second }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ResultCard(
            "You owe ${money(total)}",
            listOf("Debts" to money(owe.sumOf { it.originalAmountSen - it.paidSen }), "PayLater" to money(pl.sumOf { it.purchaseAmountSen + it.feeOrInterestSen - it.paidSen }), "Monthly repayments" to money(minimums), "Open accounts" to rows.size.toString()),
            note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_from_your_planning_bills_recor_4423)
        )
        if (rows.isEmpty()) {
            FeatureFirstTimeGuideCard(
                icon = Icons.Rounded.CreditScore,
                title = stringResource(R.string.guide_debtdash_title),
                description = stringResource(R.string.guide_debtdash_desc),
                highlights = listOf(
                    stringResource(R.string.guide_debtdash_h1),
                    stringResource(R.string.guide_debtdash_h2)
                ),
                tone = CandyTone.Coral
            )
        } else {
            InputsCard {
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_optional_add_each_yearly_rate_duit_d))
                rows.forEach { (r, _) -> PercentField(rates[r.first] ?: "", { rates[r.first] = it }, r.second) }
                PrismaticMoneyField(extra, { extra = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_extra_you_can_pay_each_month_caa5))
            }
            val budget = minimums + (sen(extra) ?: 0)
            val plan = rows.map { (r, min) -> DebtPayoffPlanner.Debt(r.second, r.third, bps(rates[r.first] ?: "") ?: 0, min) }
            if (budget <= 0) NeedInput("Set a monthly repayment on your debts, or enter an extra amount.") else DebtPayoffPlanner.Strategy.entries.forEach { s ->
                val p = DebtPayoffPlanner.plan(plan, budget, s)
                ResultCard(
                    if (s == DebtPayoffPlanner.Strategy.SNOWBALL) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_snowball_smallest_first_36f7) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_avalanche_highest_rate_first_1137),
                    if (p.feasible) listOf("Debt-free in" to duration(p.months), "Debt-free by" to LocalDate.now().plusMonths(p.months.toLong()).let { "${it.month.name.lowercase().replaceFirstChar { c -> c.uppercase() }} ${it.year}" }, "Interest" to money(p.totalInterestSen))
                    else listOf(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_result_5faa) to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_not_paid_off_in_50_years_f24e)),
                    note = if (p.feasible) "Order: " + p.payoffOrder.joinToString(" → ") else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_repayments_don_t_cover_the_int_be74)
                )
            }
        }
    }
}

private fun mutableStateMapOf() = androidx.compose.runtime.mutableStateMapOf<String, String>()

// ---------------- Life & Family ----------------

private enum class LifeTab(val kind: String, val label: String) { WISH("WISHLIST", "Wishlist"), EVENT("EVENT", "Event & travel"), GROUP("GROUP", "Group expenses"), NOSPEND("NO_SPEND", "No-spend"), JOURNAL("JOURNAL", "Journal") }

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.lifeTool() = item(key = "life") {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val repo = c.lifeRepository
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(LifeTab.WISH.name) }
    val t = LifeTab.valueOf(tab)
    val items by repo.dao.observeItems(t.kind).collectAsState(initial = emptyList())
    val entries by repo.dao.observeEntries().collectAsState(initial = emptyList())
    val txs by c.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var members by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableStateOf("7") }
    var error by remember { mutableStateOf<String?>(null) }
    val today = LocalDate.now()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LifeTab.entries.forEach { x -> PrismaticButton(text = com.diniy.duit.core.locale.tr(x.label), onClick = { tab = x.name }, variant = if (tab == x.name) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost) }
        }
        InputsCard {
            PrismaticTextField(title, { title = it.take(80) }, when (t) { LifeTab.WISH -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_what_do_you_want_9b4b); LifeTab.EVENT -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_event_or_trip_name_becc); LifeTab.GROUP -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_group_name_e_g_langkawi_trip_5470); LifeTab.NOSPEND -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_challenge_name_ea21); LifeTab.JOURNAL -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_how_do_you_feel_about_money_to_e0d2) })
            if (t == LifeTab.WISH || t == LifeTab.EVENT) PrismaticMoneyField(amount, { amount = it }, if (t == LifeTab.WISH) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_price_3e82) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_budget_7aeb))
            if (t == LifeTab.GROUP) PrismaticTextField(members, { members = it.take(200) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_members_separated_by_commas_4ff5))
            if (t == LifeTab.NOSPEND) CountField(days, { days = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_length_3bad), androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_days_5548))
            error?.let { Text(it, color = SpatialTheme.colors.expense, style = SpatialTheme.typography.caption) }
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add), enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                val names = members.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                if (t == LifeTab.GROUP && names.size < 2) { error = "Add at least two members."; return@PrismaticButton }
                val len = int(days, 1..365) ?: 7
                scope.launch {
                    runCatching {
                        repo.saveItem(LifeItemEntity(0, t.kind, title, sen(amount), if (t == LifeTab.NOSPEND) today.toEpochDay() else null,
                            if (t == LifeTab.NOSPEND) today.plusDays(len - 1L).toEpochDay() else null, names.joinToString(","), if (t == LifeTab.WISH) "WANT" else "ACTIVE", "", 0))
                    }.onSuccess { title = ""; amount = ""; members = ""; error = null }.onFailure { error = it.message }
                }
            })
        }
        items.forEach { item ->
            val mine = entries.filter { it.itemId == item.id }
            SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.title, style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                    when (t) {
                        LifeTab.WISH -> {
                            val saved = mine.sumOf { it.amountSen }
                            val price = item.amountSen ?: 0
                            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_saved_x_of_x_x_9f48, (money(saved)), (money(price)), (item.status.lowercase())) + if (price > saved && item.status == "WANT") " · wait 30 days before buying to avoid impulse spending" else "")
                            LifeEntryRow(item.id, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_add_to_savings_7a91), false)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_bought), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = { scope.launch { repo.saveItem(item.copy(status = "BOUGHT")) } })
                                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_skip_it), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = { scope.launch { repo.saveItem(item.copy(status = "SKIPPED")) } })
                            }
                        }
                        LifeTab.EVENT -> {
                            val spent = mine.sumOf { it.amountSen }
                            val budget = item.amountSen ?: 0
                            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_spent_x_of_x_b24c, (money(spent)), (money(budget))) + if (spent > budget) "over by ${money(spent - budget)}" else "left ${money(budget - spent)}")
                            mine.take(5).forEach { e -> Caption("• ${e.note.ifBlank { androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_expense) }} ${money(e.amountSen)}") }
                            LifeEntryRow(item.id, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_add_expense_d835), false)
                        }
                        LifeTab.GROUP -> {
                            val names = item.members.split(",").filter { it.isNotBlank() }
                            val settle = runCatching { LifeCalculators.settleUp(names, mine.map { it.person to it.amountSen }) }.getOrDefault(emptyList())
                            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_total_x_x_231d, (money(mine.sumOf { it.amountSen })), (names.joinToString(", "))))
                            settle.forEach { s -> Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_pays_x_x_677a, s.from, s.to, (money(s.amountSen)))) }
                            if (settle.isEmpty() && mine.isNotEmpty()) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_all_settled))
                            LifeEntryRow(item.id, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_add_expense_d835), true, names)
                        }
                        LifeTab.NOSPEND -> {
                            val start = LocalDate.ofEpochDay(item.startEpochDay ?: today.toEpochDay())
                            val end = LocalDate.ofEpochDay(item.endEpochDay ?: today.toEpochDay())
                            val r = LifeCalculators.noSpend(txs, start, end, today)
                            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_no_spend_days_of_x_so_far_x_day__1493, r.noSpendDays, r.elapsedDays, r.totalDays, start, end))
                        }
                        LifeTab.JOURNAL -> Caption(LocalDate.ofEpochDay(item.createdAtEpochMs / 86_400_000L).toString())
                    }
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_delete), variant = PrismaticButtonVariant.Ghost, onClick = { scope.launch { repo.dao.deleteItem(item.id) } })
                }
            }
        }
        Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_life_family_records_stay_on_this_pho))
    }
}

@Composable
private fun LifeEntryRow(itemId: Long, label: String, withPayer: Boolean, members: List<String> = emptyList()) {
    val repo = (LocalContext.current.applicationContext as DuitApplication).container.lifeRepository
    val scope = rememberCoroutineScope()
    var amount by rememberSaveable(itemId) { mutableStateOf("") }
    var note by rememberSaveable(itemId) { mutableStateOf("") }
    var payer by rememberSaveable(itemId) { mutableStateOf(0) }
    PrismaticMoneyField(amount, { amount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_amount_43dc))
    if (!withPayer) PrismaticTextField(note, { note = it.take(80) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_note_optional_4e39))
    if (withPayer && members.isNotEmpty()) PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_paid_by_x_dffc, (members[payer % members.size])), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { payer = (payer + 1) % members.size })
    PrismaticButton(text = label, variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), onClick = {
        val a = sen(amount) ?: return@PrismaticButton
        scope.launch { repo.addEntry(itemId, a, if (withPayer) members.getOrElse(payer % members.size.coerceAtLeast(1)) { "" } else "", note, LocalDate.now().toEpochDay()); amount = ""; note = "" }
    })
}

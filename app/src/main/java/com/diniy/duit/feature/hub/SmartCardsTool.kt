package com.diniy.duit.feature.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.FeatureFirstTimeGuideCard
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.cards.EntryKind
import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.feature.cards.CardAppearanceEditorSheet
import com.diniy.duit.feature.cards.PremiumBankCardFace
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

private val CardColors = listOf(0xFF1B1F3B, 0xFF0F5132, 0xFF7A1F2B, 0xFF3A2D6B, 0xFF0B4F6C, 0xFF2B2B2B, 0xFFB8860B, 0xFF5E6A4C)
private val Networks = listOf("VISA", "MASTERCARD", "AMEX", "UNIONPAY", "MYDEBIT", "OTHER")

/** Total credit-card outstanding and the debts those cards replace, for net worth everywhere. */
internal fun cardLiabilities(cards: List<CardEntity>, entries: List<CardEntryEntity>): Pair<Long, Set<Long>> {
    val credit = cards.filter { it.kind == CardKind.CREDIT && !it.isArchived }
    return credit.sumOf { c -> CardLedger.outstandingSen(entries.filter { it.cardId == c.id }) } to credit.mapNotNull { it.linkedDebtId }.toSet()
}

@Composable
private fun money(sen: Long) = PrivacyMask.formatBalance(sen, LocalPrivacySettings.current)

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.smartCardsTool() = item(key = "cards") {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val repo = c.cardRepository
    val scope = rememberCoroutineScope()
    val appSettings by c.userPreferencesRepository.observeAppSettings().collectAsState(initial = AppSettingsSnapshot())
    val cards by repo.dao.observeCards().collectAsState(initial = emptyList())
    val entries by repo.dao.observeEntries().collectAsState(initial = emptyList())
    val wallets by c.walletRepository.observeActiveWallets().collectAsState(initial = emptyList())
    val categories by c.categoryRepository.observeCategories().collectAsState(initial = emptyList())
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    var editing by rememberSaveable { mutableStateOf<Long?>(null) } // -1 = new
    var openCard by rememberSaveable { mutableStateOf<Long?>(null) }
    var customizingCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var savingCard by androidx.compose.runtime.remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val today = LocalDate.now()
    val monthStart = today.withDayOfMonth(1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (cards.isEmpty() && editing == null) {
            FeatureFirstTimeGuideCard(
                icon = Icons.Rounded.CreditCard,
                title = stringResource(R.string.guide_cards_title),
                description = stringResource(R.string.guide_cards_desc),
                highlights = listOf(
                    stringResource(R.string.guide_cards_h1),
                    stringResource(R.string.guide_cards_h2),
                    stringResource(R.string.guide_cards_h3)
                ),
                tone = CandyTone.Sky
            )
        }
        // Reminders first: payments due and cards expiring soon.
        val reminders = cards.mapNotNull { card ->
            val es = entries.filter { it.cardId == card.id }
            val st = CardLedger.statement(card, es, today)
            val exp = CardLedger.monthsToExpiry(card, today)
            listOfNotNull(
                st?.takeIf { it.remainingStatementSen > 0 }?.let { "${card.name}: pay at least ${money(it.remainingMinimumSen)} (full ${money(it.remainingStatementSen)}) by ${it.dueDate}" },
                exp?.takeIf { it in 0..2 }?.let { "${card.name} expires ${if (it == 0) "this month" else "in $it month(s)"}" },
                exp?.takeIf { it < 0 }?.let { "${card.name} has expired" }
            )
        }.flatten()
        if (reminders.isNotEmpty()) ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_reminders_ae8c), emptyList(), note = reminders.joinToString("\n") { "• $it" })

        if (editing != null) {
            androidx.compose.runtime.key(editing) {
                CardForm(
                    cards.firstOrNull { it.id == editing },
                    wallets.map { it.id to it.name },
                    debts.filter { !it.isArchived && it.direction == DebtDirection.I_OWE }.map { it.id to it.title.ifBlank { it.counterpartyName } },
                    isSaving = savingCard,
                    onSave = { card ->
                        if (savingCard) return@CardForm
                        savingCard = true
                        scope.launch {
                            try {
                                runCatching { repo.saveCard(card) }
                                    .onSuccess { editing = null; error = null }
                                    .onFailure { error = it.message }
                            } finally {
                                savingCard = false
                            }
                        }
                    },
                    onCancel = { if (!savingCard) { editing = null; error = null } },
                    error = error
                )
            }
        } else {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_card), modifier = Modifier.fillMaxWidth(), onClick = { editing = -1L; error = null })
        }

        if (cards.isNotEmpty()) {
            ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_this_month_by_card_9c9b), cards.map { card ->
                val es = entries.filter { it.cardId == card.id }
                val now = CardLedger.spendingSen(es, monthStart, today)
                val last = CardLedger.spendingSen(es, monthStart.minusMonths(1), monthStart.minusDays(1))
                "${card.name} •••• ${card.last4}" to "${money(now)}" + if (last > 0) " (last month ${money(last)})" else ""
            }, note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_spending_purchases_minus_refun_f0b3))
        }

        cards.forEach { card ->
            val es = entries.filter { it.cardId == card.id }
            val wallet = wallets.firstOrNull { it.id == card.walletId }
            val outstanding = CardLedger.outstandingSen(es)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumBankCardFace(
                    card = card,
                    cardEntries = es,
                    linkedWallet = wallet,
                    isDefault = card.id == appSettings.defaultCardId,
                    onClick = { customizingCardId = card.id; error = null }
                )
                val rows = mutableListOf<Pair<String, String>>()
                if (card.kind == CardKind.CREDIT) {
                    rows += "Outstanding" to money(outstanding)
                    CardLedger.availableCreditSen(card, es)?.let { rows += "Available credit" to money(it) }
                    CardLedger.statement(card, es, today)?.let { st ->
                        rows += "Statement (${st.lastStatementDate})" to money(st.statementBalanceSen)
                        rows += "Minimum due" to money(st.minimumDueSen)
                        rows += "Paid since statement" to money(st.paidSinceStatementSen)
                        rows += "Due date" to st.dueDate.toString()
                        rows += "Next statement" to st.nextStatementDate.toString()
                    }
                    CardLedger.costsSen(es).takeIf { it > 0 }?.let { rows += "Fees & interest paid" to money(it) }
                } else {
                    rows += "Balance (from ${wallet?.name ?: "wallet"})" to (wallet?.let { money(it.balanceSen) } ?: "—")
                }
                rows += "Spent this month" to money(CardLedger.spendingSen(es, monthStart, today))
                CardLedger.limitUsageBps(card, es, today)?.let { rows += "Your monthly limit used" to pct(it) }
                CardLedger.cashbackSen(es).takeIf { it > 0 }?.let { rows += "Cashback earned" to money(it) }
                CardLedger.points(es).takeIf { it > 0 }?.let { rows += "Reward points" to it.toString() }
                ResultCard("${card.name} •••• ${card.last4}", rows, note = if ((CardLedger.limitUsageBps(card, es, today) ?: 0) >= 10_000) "You've reached your own monthly limit for this card." else null)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrismaticButton(text = if (openCard == card.id) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_close_bbfa) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_add_history_e6ea), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.weight(1f), onClick = { openCard = if (openCard == card.id) null else card.id })
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_edit), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = { editing = card.id; error = null })
                }
                PrismaticButton(
                    text = stringResource(R.string.card_customize_look),
                    variant = PrismaticButtonVariant.Ghost,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { customizingCardId = card.id; error = null }
                )
                if (openCard == card.id) {
                    CardEntryForm(
                        card = card,
                        wallets = wallets.map { it.id to it.name },
                        expenseCategories = categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }.map { it.id to it.name },
                        incomeCategories = categories.filter { it.type == TransactionType.INCOME && !it.isArchived }.map { it.id to it.name }
                    ) { kind, amount, merchant, cat, payFrom, submissionId ->
                        runCatching {
                            error = null
                            repo.record(
                                cardId = card.id,
                                kind = kind,
                                amount = amount,
                                merchant = merchant,
                                category = cat?.second.orEmpty(),
                                epochDay = today.toEpochDay(),
                                occurredAtEpochMs = java.time.LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                                submissionId = submissionId,
                                payFromWalletId = payFrom,
                                categoryId = cat?.first
                            )
                            Unit
                        }.onFailure { error = it.message }
                    }
                    error?.let { Text(it, color = SpatialTheme.colors.expense, style = SpatialTheme.typography.caption) }
                    es.sortedByDescending { it.epochDay }.take(20).forEach { e ->
                        val k = EntryKind.of(e.kind)
                        HubRow("${k?.label ?: e.kind} · ${if (k == EntryKind.POINTS) "${e.amount} pts" else money(e.amount)}", "${LocalDate.ofEpochDay(e.epochDay)}${if (e.merchant.isNotBlank()) " · ${e.merchant}" else ""}${if (e.submissionId?.startsWith("auto:") == true) " · from notification" else ""}") {}
                    }
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_archive_card), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { scope.launch { repo.archive(card); openCard = null } })
                }
            }
        }
    }

    customizingCardId?.let { targetId ->
        val card = cards.firstOrNull { it.id == targetId }
        if (card != null) {
            val es = entries.filter { it.cardId == card.id }
            val wallet = wallets.firstOrNull { it.id == card.walletId }
            val isDefault = card.id == appSettings.defaultCardId
            CardAppearanceEditorSheet(
                card = card,
                cardEntries = es,
                linkedWallet = wallet,
                isDefault = isDefault,
                onDismiss = { customizingCardId = null }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardForm(existing: CardEntity?, wallets: List<Pair<Long, String>>, debts: List<Pair<Long, String>>, isSaving: Boolean, onSave: (CardEntity) -> Unit, onCancel: () -> Unit, error: String?) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var kind by rememberSaveable(existing?.id) { mutableStateOf(existing?.kind ?: CardKind.CREDIT) }
    var bank by rememberSaveable(existing?.id) { mutableStateOf(existing?.bank ?: "") }
    var network by rememberSaveable(existing?.id) { mutableStateOf(existing?.network ?: "VISA") }
    var last4 by rememberSaveable(existing?.id) { mutableStateOf(existing?.last4 ?: "") }
    var expiry by rememberSaveable(existing?.id) { mutableStateOf(existing?.let { e -> if (e.expiryMonth != null && e.expiryYear != null) "%02d/%02d".format(e.expiryMonth, e.expiryYear % 100) else "" } ?: "") }
    var color by rememberSaveable(existing?.id) { mutableStateOf(existing?.colorArgb ?: CardColors.first()) }
    var walletIndex by rememberSaveable(existing?.id) { mutableStateOf(wallets.indexOfFirst { it.first == existing?.walletId }) }
    var debtIndex by rememberSaveable(existing?.id) { mutableStateOf(debts.indexOfFirst { it.first == existing?.linkedDebtId }) }
    var limit by rememberSaveable(existing?.id) { mutableStateOf(existing?.creditLimitSen?.let { MyrFormatter.formatInputValue(it) } ?: "") }
    var stmtDay by rememberSaveable(existing?.id) { mutableStateOf(existing?.statementDay?.toString() ?: "") }
    var dueDays by rememberSaveable(existing?.id) { mutableStateOf((existing?.dueDays ?: 20).toString()) }
    var minPct by rememberSaveable(existing?.id) { mutableStateOf(pct(existing?.minPaymentBps ?: 500).removeSuffix("%")) }
    var monthly by rememberSaveable(existing?.id) { mutableStateOf(existing?.monthlyLimitSen?.let { MyrFormatter.formatInputValue(it) } ?: "") }
    var cashback by rememberSaveable(existing?.id) { mutableStateOf(pct(existing?.cashbackBps ?: 0).removeSuffix("%")) }
    InputsCard {
        Text(if (existing == null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_new_card_cf9c) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_edit_card_2077), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(CardKind.CREDIT to "Credit", CardKind.DEBIT to "Debit", CardKind.PREPAID to "Prepaid").forEach { (k, l) ->
                PrismaticButton(text = l, modifier = Modifier.weight(1f), onClick = { kind = k }, variant = if (kind == k) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
            }
        }
        Caption(
            androidx.compose.ui.res.stringResource(
                when (kind) {
                    CardKind.CREDIT -> com.diniy.duit.R.string.card_desc_credit
                    CardKind.PREPAID -> com.diniy.duit.R.string.card_desc_prepaid
                    else -> com.diniy.duit.R.string.card_desc_debit
                }
            )
        )
        PrismaticTextField(name, { name = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_card_name_e_g_travel_card_a440))
        PrismaticTextField(bank, { bank = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_bank_or_issuer_b545))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Networks.forEach { n -> PrismaticButton(text = n.lowercase().replaceFirstChar { it.uppercase() }, onClick = { network = n }, variant = if (network == n) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { PrismaticTextField(last4, { v -> if (v.length <= 4 && v.all { it.isDigit() }) last4 = v }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_last_4_digits_fa05), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword)) }
            Column(Modifier.weight(1f)) { PrismaticTextField(expiry, { v -> if (v.length <= 5 && v.all { it.isDigit() || it == '/' }) expiry = v }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_expiry_mm_yy_a335)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            CardColors.forEach { col ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickableWithLabel("Card colour") { color = col },
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(col))
                            .border(if (color == col) 3.dp else 0.dp, SpatialTheme.colors.primaryText, CircleShape)
                    )
                }
            }
        }
        if (kind != CardKind.CREDIT) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_spends_from_x_85ab, (wallets.getOrNull(walletIndex)?.second ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_choose_wallet_01a4))), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), enabled = wallets.isNotEmpty(),
                onClick = { walletIndex = (walletIndex + 1) % wallets.size })
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_the_card_uses_this_wallet_s_balance_))
        } else {
            PrismaticMoneyField(limit, { limit = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_credit_limit_8240))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { CountField(stmtDay, { stmtDay = it }, "Statement day", "") }
                Column(Modifier.weight(1f)) { CountField(dueDays, { dueDays = it }, "Due after", androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_days_5548)) }
            }
            PercentField(minPct, { minPct = it }, "Minimum payment (min RM50)")
            if (debts.isNotEmpty()) {
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_replaces_debt_record_x_ff76, (debts.getOrNull(debtIndex)?.second ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_none_6eef))), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(),
                    onClick = { debtIndex = if (debtIndex + 1 >= debts.size) -1 else debtIndex + 1 })
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_if_you_already_track_this_card_as_a_))
            }
        }
        PrismaticMoneyField(monthly, { monthly = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_my_monthly_limit_optional_trac_efd6))
        PercentField(cashback, { cashback = it }, "Cashback rate (optional)")
        error?.let { Text(it, color = SpatialTheme.colors.expense, style = SpatialTheme.typography.caption) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_save), enabled = !isSaving, isLoading = isSaving, modifier = Modifier.weight(1f), onClick = {
                val (mm, yy) = expiry.split("/").let { p -> p.getOrNull(0)?.toIntOrNull() to p.getOrNull(1)?.toIntOrNull()?.let { if (it < 100) 2000 + it else it } }
                onSave(CardEntity(existing?.id ?: 0, name.trim(), kind, bank.trim(), network, last4, mm, yy, color,
                    if (kind == CardKind.CREDIT) null else wallets.getOrNull(walletIndex)?.first,
                    if (kind == CardKind.CREDIT) debts.getOrNull(debtIndex)?.first else null,
                    if (kind == CardKind.CREDIT) sen(limit) else null, if (kind == CardKind.CREDIT) stmtDay.toIntOrNull() else null,
                    if (kind == CardKind.CREDIT) dueDays.toIntOrNull() ?: 20 else null, bps(minPct) ?: 500, 5_000,
                    sen(monthly)?.takeIf { it > 0 }, bps(cashback) ?: 0, false, existing?.createdAtEpochMs ?: 0,
                    appearanceJson = existing?.appearanceJson))
            })
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel), enabled = !isSaving, variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = onCancel)
        }
    }
}

@Composable
private fun Modifier.clickableWithLabel(label: String, onClick: () -> Unit): Modifier = this.then(Modifier.candyPressable(onClick = onClick, onClickLabel = label))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardEntryForm(
    card: CardEntity,
    wallets: List<Pair<Long, String>>,
    expenseCategories: List<Pair<Long, String>>,
    incomeCategories: List<Pair<Long, String>>,
    onAdd: suspend (EntryKind, Long, String, Pair<Long, String>?, Long?, String) -> Result<Unit>
) {
    val kinds = if (card.kind == CardKind.CREDIT) listOf(EntryKind.PURCHASE, EntryKind.REPAYMENT, EntryKind.REFUND, EntryKind.FEE, EntryKind.INTEREST, EntryKind.CASHBACK, EntryKind.POINTS)
        else listOf(EntryKind.PURCHASE, EntryKind.REFUND, EntryKind.FEE, EntryKind.CASHBACK, EntryKind.POINTS)
    var kind by rememberSaveable(card.id) { mutableStateOf(EntryKind.PURCHASE.name) }
    var amount by rememberSaveable(card.id) { mutableStateOf("") }
    var merchant by rememberSaveable(card.id) { mutableStateOf("") }
    var catIndex by rememberSaveable(card.id) { mutableStateOf(-1) }
    var walletIndex by rememberSaveable(card.id) { mutableStateOf(0) }
    var draftSubmissionId by rememberSaveable(card.id) { mutableStateOf(java.util.UUID.randomUUID().toString()) }
    var isRecording by androidx.compose.runtime.remember(card.id) { mutableStateOf(false) }
    val formScope = rememberCoroutineScope()
    val k = EntryKind.valueOf(kind)
    val isIncomeKind = k == EntryKind.REFUND || k == EntryKind.CASHBACK
    val activeCategories = if (isIncomeKind) incomeCategories else expenseCategories
    val safeCatIndex = if (catIndex in activeCategories.indices) catIndex else -1
    InputsCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            kinds.forEach { x ->
                PrismaticButton(
                    text = x.label,
                    onClick = { kind = x.name; catIndex = -1 },
                    variant = if (kind == x.name) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost
                )
            }
        }
        if (k == EntryKind.POINTS) PrismaticTextField(amount, { v -> if (v.length <= 9 && v.all { it.isDigit() }) amount = v }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_points_earned_0569))
        else PrismaticMoneyField(amount, { amount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_amount_43dc))
        if (k == EntryKind.PURCHASE || k == EntryKind.REFUND || k == EntryKind.CASHBACK || k == EntryKind.FEE || k == EntryKind.INTEREST) {
            if (k == EntryKind.PURCHASE || k == EntryKind.REFUND) {
                PrismaticTextField(merchant, { merchant = it.take(60) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_merchant_0ed5))
            }
            val defaultCatLabel = if (isIncomeKind) "Refund / Cashback" else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_other_expense_dac9)
            PrismaticButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_category_x_515e, (activeCategories.getOrNull(safeCatIndex)?.second ?: defaultCatLabel)),
                variant = PrismaticButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth(),
                enabled = activeCategories.isNotEmpty(),
                onClick = { catIndex = if (safeCatIndex + 1 >= activeCategories.size) -1 else safeCatIndex + 1 }
            )
        }
        if (k == EntryKind.REPAYMENT) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_paid_from_x_882b, (wallets.getOrNull(walletIndex)?.second ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_a_wallet_2011))), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), enabled = wallets.size > 1,
                onClick = { walletIndex = (walletIndex + 1) % wallets.size })
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_this_takes_the_money_out_of_that_wal))
        }
        if (card.kind != CardKind.CREDIT && k != EntryKind.POINTS) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_recorded_on_the_linked_wallet_so_its))
        PrismaticButton(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_add_x_b61b, (k.label.lowercase())),
            enabled = !isRecording,
            isLoading = isRecording,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val a = if (k == EntryKind.POINTS) amount.toLongOrNull() else sen(amount)
                if (a == null || a <= 0 || isRecording) return@PrismaticButton
                isRecording = true
                formScope.launch {
                    val result = onAdd(
                        k,
                        a,
                        merchant,
                        activeCategories.getOrNull(safeCatIndex),
                        if (k == EntryKind.REPAYMENT) wallets.getOrNull(walletIndex)?.first else null,
                        "card_entry:$draftSubmissionId"
                    )
                    isRecording = false
                    if (result.isSuccess) {
                        amount = ""
                        merchant = ""
                        draftSubmissionId = java.util.UUID.randomUUID().toString()
                    }
                }
            }
        )
    }
}

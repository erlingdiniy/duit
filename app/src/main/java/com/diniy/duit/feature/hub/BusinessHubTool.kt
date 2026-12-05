package com.diniy.duit.feature.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.data.local.entity.BizDocumentEntity
import com.diniy.duit.domain.business.BusinessAccounting
import com.diniy.duit.domain.business.DocKind
import com.diniy.duit.domain.business.DocStatus
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private enum class BizTab(val label: String) { OVERVIEW("Overview"), DOCUMENTS("Invoices & Docs"), CONTACTS("Customers & Suppliers"), ITEMS("Stock"), CASH("Cash Flow") }

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.businessTool() = item(key = "business") {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val repo = c.businessRepository
    val scope = rememberCoroutineScope()
    val spaces by repo.dao.observeSpaces().collectAsState(initial = emptyList())
    var spaceId by rememberSaveable { mutableStateOf<Long?>(null) }
    var tab by rememberSaveable { mutableStateOf(BizTab.OVERVIEW.name) }
    var error by remember { mutableStateOf<String?>(null) }
    val space = spaces.firstOrNull { it.id == spaceId } ?: spaces.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (spaces.isEmpty() || spaceId == -1L) {
            if (spaces.isEmpty()) {
                FeatureFirstTimeGuideCard(
                    icon = Icons.Rounded.Storefront,
                    title = stringResource(R.string.guide_biz_title),
                    description = stringResource(R.string.guide_biz_desc),
                    highlights = listOf(
                        stringResource(R.string.guide_biz_h1),
                        stringResource(R.string.guide_biz_h2),
                        stringResource(R.string.guide_biz_h3)
                    ),
                    tone = CandyTone.Sunny
                )
            } else {
                Caption(stringResource(R.string.t_business_spaces_keep_business_money_))
            }
            NewSpaceForm(onCreate = { name, reg, sst -> scope.launch { runCatching { spaceId = repo.saveSpace(null, name, reg, sst) }.onFailure { error = it.message } } })
            if (spaces.isNotEmpty()) PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { spaceId = null })
        } else if (space != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                spaces.forEach { s -> PrismaticButton(text = s.name, onClick = { spaceId = s.id }, variant = if (s.id == space.id) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost) }
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_space), variant = PrismaticButtonVariant.Ghost, onClick = { spaceId = -1L })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BizTab.entries.forEach { t -> PrismaticButton(text = com.diniy.duit.core.locale.tr(t.label), onClick = { tab = t.name }, variant = if (tab == t.name) PrismaticButtonVariant.Secondary else PrismaticButtonVariant.Ghost) }
            }
            error?.let { Text(it, color = SpatialTheme.colors.expense, style = SpatialTheme.typography.supportingInfo) }
            val onError: (Throwable) -> Unit = { error = it.message ?: "Something went wrong" }
            when (BizTab.valueOf(tab)) {
                BizTab.OVERVIEW -> BizOverview(space.id, space.name)
                BizTab.DOCUMENTS -> BizDocuments(space.id, space.name, space.defaultTaxBps, onError)
                BizTab.CONTACTS -> BizContacts(space.id, onError)
                BizTab.ITEMS -> BizItems(space.id, onError)
                BizTab.CASH -> BizCash(space.id, onError)
            }
        }
    }
}

@Composable
private fun NewSpaceForm(onCreate: (String, String, Int) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var reg by rememberSaveable { mutableStateOf("") }
    var sst by rememberSaveable { mutableStateOf("") }
    InputsCard {
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_new_business_space), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
        PrismaticTextField(name, { name = it.take(60) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_business_name_a8e3))
        PrismaticTextField(reg, { reg = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_ssm_registration_no_optional_b022))
        PercentField(sst, { sst = it }, "SST on invoices (leave empty if not registered)")
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_create_space), enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = { onCreate(name, reg, bps(sst) ?: 0) })
    }
}

private fun today() = LocalDate.now().toEpochDay()

@Composable
private fun BizOverview(spaceId: Long, spaceName: String) {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val repo = c.businessRepository
    val context = LocalContext.current
    val docs by repo.dao.observeDocuments(spaceId).collectAsState(initial = emptyList())
    val entries by repo.dao.observeEntries(spaceId).collectAsState(initial = emptyList())
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    val month = YearMonth.now().minusMonths(monthOffset.toLong())
    val st by produceState<BusinessAccounting.Statement?>(null, docs, entries, month) {
        val costs = docs.filter { it.kind == DocKind.INVOICE }.associate { it.id to repo.invoiceCost(it) }
        value = BusinessAccounting.statement(docs, entries, month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay(), today()) { costs[it.id] ?: 0L }
    }
    val s = st ?: return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_previous), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = { monthOffset++ })
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_next), variant = PrismaticButtonVariant.Ghost, enabled = monthOffset > 0, modifier = Modifier.weight(1f), onClick = { monthOffset-- })
    }
    val privacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
    val maskBal: (Long) -> String = { com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(it, privacy) }
    val maskAmt: (Long) -> String = { com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(it, privacy) }
    val label = "${month.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${month.year}"
    val pl = listOf(
        "Revenue (excl. SST)" to maskAmt(s.revenueSen),
        "Cost of sales" to maskAmt(s.costOfSalesSen),
        "Gross profit" to maskAmt(s.grossProfitSen),
        "Gross margin" to (s.grossMarginBps?.let { pct(it) } ?: "—"),
        "Expenses" to maskAmt(s.expensesSen),
        "Net profit" to maskAmt(s.netProfitSen)
    )
    val cash = listOf("Cash in" to maskAmt(s.cashInSen), "Cash out" to maskAmt(s.cashOutSen), "Net cash" to maskAmt(s.netCashSen))
    val balances = listOf(
        "Customers owe you" to maskBal(s.receivableSen),
        "You owe suppliers & claims" to maskBal(s.payableSen),
        "Overdue invoices" to s.overdueInvoices.toString(),
        "SST charged this month" to maskAmt(s.sstCollectedSen)
    )
    ResultCard("Profit & Loss · $label", pl, note = "Accrual basis: invoices and bills count on their date. Cost of sales uses each stock item's cost.")
    ResultCard("Cash flow · $label", cash, note = "Cash basis: money actually received and paid.")
    ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_balances_today_1e46), balances)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val doc = ReportDoc("$spaceName — $label", listOf("Business report", "Generated ${LocalDate.now()}"), listOf("Profit & Loss" to pl, "Cash flow" to cash, "Balances" to balances))
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_pdf_d613), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.weight(1f), onClick = { ReportFiles.exportAndShare(context, doc, "duit-business-$month", pdf = true) })
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_excel_a08e), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.weight(1f), onClick = { ReportFiles.exportAndShare(context, doc, "duit-business-$month", pdf = false) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BizDocuments(spaceId: Long, spaceName: String, defaultTaxBps: Int, onError: (Throwable) -> Unit) {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val repo = c.businessRepository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val docs by repo.dao.observeDocuments(spaceId).collectAsState(initial = emptyList())
    val parties by repo.dao.observeParties(spaceId).collectAsState(initial = emptyList())
    val items by repo.dao.observeItems(spaceId).collectAsState(initial = emptyList())
    var creating by rememberSaveable { mutableStateOf(false) }
    var kind by rememberSaveable { mutableStateOf(DocKind.INVOICE) }
    var partyIndex by rememberSaveable { mutableStateOf(-1) }
    var dueDays by rememberSaveable { mutableStateOf("14") }
    var tax by rememberSaveable { mutableStateOf(if (defaultTaxBps > 0) pct(defaultTaxBps).removeSuffix("%") else "") }
    val descs = remember { androidx.compose.runtime.mutableStateListOf("", "", "") }
    val qtys = remember { androidx.compose.runtime.mutableStateListOf("1", "1", "1") }
    val prices = remember { androidx.compose.runtime.mutableStateListOf("", "", "") }
    val itemIds = remember { androidx.compose.runtime.mutableStateListOf<Long?>(null, null, null) }
    var payFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var payAmount by rememberSaveable { mutableStateOf("") }

    if (!creating) {
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_new_invoice_quotation_bill_or_claim), modifier = Modifier.fillMaxWidth(), onClick = { creating = true })
    } else {
        InputsCard {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(DocKind.INVOICE to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_invoice_f9f3), DocKind.QUOTATION to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_quotation_5a23), DocKind.BILL to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_supplier_bill_5899), DocKind.CLAIM to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_expense_claim_afee)).forEach { (k, l) ->
                    PrismaticButton(text = l, onClick = { kind = k }, variant = if (kind == k) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
                }
            }
            val wanted = if (kind == DocKind.BILL) "SUPPLIER" else "CUSTOMER"
            val choices = parties.filter { it.kind == wanted }
            PrismaticButton(
                text = (if (wanted == "SUPPLIER") "Supplier: " else "Customer: ") + (choices.getOrNull(partyIndex)?.name ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_none_6eef)),
                variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), enabled = choices.isNotEmpty(),
                onClick = { partyIndex = if (partyIndex + 1 >= choices.size) -1 else partyIndex + 1 }
            )
            (0 until 3).forEach { i ->
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_line_x_6376, (i + 1)), style = SpatialTheme.typography.caption, color = SpatialTheme.colors.secondaryText)
                if (kind == DocKind.INVOICE || kind == DocKind.QUOTATION) {
                    val it = items.firstOrNull { x -> x.id == itemIds[i] }
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_from_stock_x_93c1, (it?.name ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_no_free_text_a1ad))), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), enabled = items.isNotEmpty(), onClick = {
                        val idx = items.indexOfFirst { x -> x.id == itemIds[i] }
                        val next = items.getOrNull(idx + 1)
                        itemIds[i] = next?.id
                        if (next != null) { descs[i] = next.name; prices[i] = MyrFormatter.formatInputValue(next.priceSen) }
                    })
                }
                PrismaticTextField(descs[i], { descs[i] = it.take(120) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_description_55f8))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) { PrismaticTextField(qtys[i], { v -> if (Regex("""\d{0,5}(\.\d{0,3})?""").matches(v)) qtys[i] = v }, "Qty") }
                    Column(Modifier.weight(2f)) { PrismaticMoneyField(prices[i], { prices[i] = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_unit_price_3c6c)) }
                }
            }
            if (kind == DocKind.INVOICE || kind == DocKind.QUOTATION) PercentField(tax, { tax = it }, "SST")
            if (kind != DocKind.QUOTATION) CountField(dueDays, { dueDays = it }, "Due in", androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_days_5548))
            val lines = (0 until 3).mapNotNull { i ->
                val p = sen(prices[i]) ?: return@mapNotNull null
                val q = qtys[i].toBigDecimalOrNull()?.movePointRight(3)?.toLong()?.takeIf { it > 0 } ?: return@mapNotNull null
                if (descs[i].isBlank()) null else BusinessAccounting.LineInput(descs[i], q, p, itemIds[i])
            }
            val taxBps = if (kind == DocKind.INVOICE || kind == DocKind.QUOTATION) bps(tax) ?: 0 else 0
            val bizPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
            if (lines.isNotEmpty()) {
                val t = BusinessAccounting.totals(lines, taxBps)
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_subtotal_x_sst_x_total_x_2089, (com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(t.subtotalSen, bizPrivacy)), (com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(t.taxSen, bizPrivacy)), (com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(t.totalSen, bizPrivacy))))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_save), enabled = lines.isNotEmpty(), modifier = Modifier.weight(1f), onClick = {
                    scope.launch {
                        runCatching {
                            repo.createDocument(spaceId, kind, choices.getOrNull(partyIndex)?.id, today(),
                                if (kind == DocKind.QUOTATION) null else today() + (dueDays.toLongOrNull() ?: 0), lines, taxBps, "")
                        }.onSuccess { creating = false; (0 until 3).forEach { descs[it] = ""; prices[it] = ""; qtys[it] = "1"; itemIds[it] = null } }.onFailure(onError)
                    }
                })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = { creating = false })
            }
        }
    }

    if (docs.isEmpty()) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_no_documents_yet))
    val docsPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
    val docAmt: (Long) -> String = { com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(it, docsPrivacy) }
    val docBal: (Long) -> String = { com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(it, docsPrivacy) }
    docs.take(50).forEach { d ->
        val party = parties.firstOrNull { it.id == d.partyId }?.name.orEmpty()
        SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${d.number} · ${docAmt(d.totalSen)}", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                val owed = d.totalSen - d.paidSen
                Caption(listOfNotNull(party.ifBlank { null }, LocalDate.ofEpochDay(d.issueEpochDay).toString(), d.status.lowercase().replaceFirstChar { it.uppercase() },
                    if (d.kind != DocKind.QUOTATION && d.status == DocStatus.OPEN) "owed ${docBal(owed)}" else null).joinToString(" · "))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val pdfTotalLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_total_b259)
                    val pdfDocTitle = when (d.kind) {
                        DocKind.INVOICE -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_invoice_f9f3)
                        DocKind.QUOTATION -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_quotation_5a23)
                        DocKind.BILL -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_supplier_bill_5899)
                        else -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_expense_claim_afee)
                    }
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_pdf_d613), variant = PrismaticButtonVariant.Ghost, onClick = {
                        scope.launch {
                            val lines = repo.dao.linesFor(d.id)
                            val rows = lines.map { l -> "${l.description} × ${l.quantityMilli.toBigDecimal().movePointLeft(3).stripTrailingZeros().toPlainString()} @ ${docAmt(l.unitPriceSen)}" to docAmt(l.lineTotalSen) }
                            val totals = listOf("Subtotal" to docAmt(d.subtotalSen), "SST" to docAmt(d.taxSen), pdfTotalLabel to docAmt(d.totalSen), "Paid" to docAmt(d.paidSen), "Balance due" to docBal(d.totalSen - d.paidSen))
                            ReportFiles.exportAndShare(context, ReportDoc("$pdfDocTitle ${d.number}", listOfNotNull(spaceName, party.ifBlank { null }?.let { "To: $it" }, "Date: ${LocalDate.ofEpochDay(d.issueEpochDay)}", d.dueEpochDay?.let { "Due: ${LocalDate.ofEpochDay(it)}" }), listOf("Items" to rows, "Totals" to totals)), d.number, pdf = true)
                        }
                    })
                    if (d.kind != DocKind.QUOTATION && d.status == DocStatus.OPEN) PrismaticButton(text = if (d.kind == DocKind.INVOICE) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_record_payment_86e5) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_pay_80c3), variant = PrismaticButtonVariant.Secondary, onClick = { payFor = d.id; payAmount = MyrFormatter.formatInputValue(d.totalSen - d.paidSen) })
                    if (d.kind == DocKind.QUOTATION && d.status == DocStatus.OPEN) PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_convert_to_invoice), variant = PrismaticButtonVariant.Secondary, onClick = { scope.launch { runCatching { repo.convertQuotation(d.id, today(), today() + 14) }.onFailure(onError) } })
                    if (d.status != DocStatus.VOID && d.paidSen == 0L) PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_void), variant = PrismaticButtonVariant.Ghost, onClick = { scope.launch { runCatching { repo.voidDocument(d.id) }.onFailure(onError) } })
                }
                if (payFor == d.id) {
                    PrismaticMoneyField(payAmount, { payAmount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_amount_43dc))
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_confirm), modifier = Modifier.fillMaxWidth(), onClick = {
                        val a = sen(payAmount) ?: return@PrismaticButton
                        scope.launch { runCatching { repo.recordPayment(d.id, a, today()) }.onSuccess { payFor = null }.onFailure(onError) }
                    })
                }
            }
        }
    }
}

@Composable
private fun BizContacts(spaceId: Long, onError: (Throwable) -> Unit) {
    val repo = (LocalContext.current.applicationContext as DuitApplication).container.businessRepository
    val scope = rememberCoroutineScope()
    val parties by repo.dao.observeParties(spaceId).collectAsState(initial = emptyList())
    var name by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var supplier by rememberSaveable { mutableStateOf(false) }
    InputsCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_customer), modifier = Modifier.weight(1f), onClick = { supplier = false }, variant = if (!supplier) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_supplier), modifier = Modifier.weight(1f), onClick = { supplier = true }, variant = if (supplier) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
        }
        PrismaticTextField(name, { name = it.take(80) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_name_709a))
        PrismaticTextField(contact, { contact = it.take(120) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_phone_or_email_optional_7e96))
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add), enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch { runCatching { repo.saveParty(spaceId, null, if (supplier) "SUPPLIER" else "CUSTOMER", name, contact) }.onSuccess { name = ""; contact = "" }.onFailure(onError) }
        })
    }
    listOf("CUSTOMER" to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_customers_035e), "SUPPLIER" to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_suppliers_6f76)).forEach { (k, title) ->
        val list = parties.filter { it.kind == k }
        if (list.isNotEmpty()) SpatialGlassSection(title = title) {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth()) { list.forEach { p -> HubRow(p.name, p.contact.ifBlank { "—" }) {} } }
        }
    }
}

@Composable
private fun BizItems(spaceId: Long, onError: (Throwable) -> Unit) {
    val repo = (LocalContext.current.applicationContext as DuitApplication).container.businessRepository
    val scope = rememberCoroutineScope()
    val items by repo.dao.observeItems(spaceId).collectAsState(initial = emptyList())
    var name by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var stock by rememberSaveable { mutableStateOf("") }
    var editId by rememberSaveable { mutableStateOf<Long?>(null) }
    InputsCard {
        PrismaticTextField(name, { name = it.take(80) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_item_name_b56b))
        PrismaticMoneyField(cost, { cost = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_cost_per_unit_4f9a))
        PrismaticMoneyField(price, { price = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_selling_price_7657))
        PrismaticTextField(stock, { v -> if (Regex("""\d{0,6}(\.\d{0,3})?""").matches(v)) stock = v }, "Stock on hand")
        PrismaticButton(text = if (editId == null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_add_item_5bcf) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_save_item_3748), enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch {
                runCatching { repo.saveItem(spaceId, editId, name, sen(cost) ?: 0, sen(price) ?: 0, stock.toBigDecimalOrNull()?.movePointRight(3)?.toLong() ?: 0) }
                    .onSuccess { name = ""; cost = ""; price = ""; stock = ""; editId = null }.onFailure(onError)
            }
        })
    }
    val itemsPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
    items.forEach { i ->
        val margin = if (i.priceSen > 0) pct(((i.priceSen - i.costSen) * 10_000 / i.priceSen).toInt()) else "—"
        val costText = com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(i.costSen, itemsPrivacy)
        val priceText = com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(i.priceSen, itemsPrivacy)
        HubRow(i.name, "Stock ${i.stockMilli.toBigDecimal().movePointLeft(3).stripTrailingZeros().toPlainString()} · cost $costText · price $priceText · margin $margin" + if (i.stockMilli <= 0) " · out of stock" else "") {
            editId = i.id; name = i.name; cost = MyrFormatter.formatInputValue(i.costSen); price = MyrFormatter.formatInputValue(i.priceSen)
            stock = i.stockMilli.toBigDecimal().movePointLeft(3).stripTrailingZeros().toPlainString()
        }
    }
}

@Composable
private fun BizCash(spaceId: Long, onError: (Throwable) -> Unit) {
    val repo = (LocalContext.current.applicationContext as DuitApplication).container.businessRepository
    val scope = rememberCoroutineScope()
    val entries by repo.dao.observeEntries(spaceId).collectAsState(initial = emptyList())
    val items by repo.dao.observeItems(spaceId).collectAsState(initial = emptyList())
    var sale by rememberSaveable { mutableStateOf(true) }
    var amount by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var itemIndex by rememberSaveable { mutableStateOf(-1) }
    var qty by rememberSaveable { mutableStateOf("1") }
    InputsCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_cash_sale), modifier = Modifier.weight(1f), onClick = { sale = true }, variant = if (sale) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_expense), modifier = Modifier.weight(1f), onClick = { sale = false }, variant = if (!sale) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
        }
        if (sale) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_item_x_d8dc, (items.getOrNull(itemIndex)?.name ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_none_6eef))), variant = PrismaticButtonVariant.Ghost, enabled = items.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
                onClick = { itemIndex = if (itemIndex + 1 >= items.size) -1 else itemIndex + 1; items.getOrNull(itemIndex)?.let { amount = MyrFormatter.formatInputValue(it.priceSen) } })
            if (itemIndex >= 0) PrismaticTextField(qty, { v -> if (Regex("""\d{0,5}(\.\d{0,3})?""").matches(v)) qty = v }, "Quantity")
        } else {
            PrismaticTextField(category, { category = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_category_e_g_rent_supplies_fue_31be))
        }
        PrismaticMoneyField(amount, { amount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_amount_43dc))
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_record), modifier = Modifier.fillMaxWidth(), onClick = {
            val a = sen(amount) ?: return@PrismaticButton
            scope.launch {
                runCatching {
                    if (sale) repo.cashSale(spaceId, items.getOrNull(itemIndex)?.id, qty.toBigDecimalOrNull()?.movePointRight(3)?.toLong() ?: 1_000, a, today(), "")
                    else repo.cashExpense(spaceId, category, a, today(), "")
                }.onSuccess { amount = "" }.onFailure(onError)
            }
        })
    }
    val cashPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
    entries.take(30).forEach { e ->
        HubRow("${e.kind.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }} · ${com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(e.amountSen, cashPrivacy)}", "${LocalDate.ofEpochDay(e.epochDay)} · ${e.category}${if (e.note.isNotBlank()) " · ${e.note}" else ""}") {}
    }
}

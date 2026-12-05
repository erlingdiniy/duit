package com.diniy.duit.domain.business

import com.diniy.duit.data.local.entity.BizDocumentEntity
import com.diniy.duit.data.local.entity.BizEntryEntity
import java.math.BigDecimal
import java.math.RoundingMode

object DocKind { const val INVOICE = "INVOICE"; const val QUOTATION = "QUOTATION"; const val BILL = "BILL"; const val CLAIM = "CLAIM" }
object DocStatus { const val OPEN = "OPEN"; const val PAID = "PAID"; const val ACCEPTED = "ACCEPTED"; const val VOID = "VOID" }
object EntryKind { const val CASH_SALE = "CASH_SALE"; const val CASH_EXPENSE = "CASH_EXPENSE"; const val RECEIPT = "RECEIPT"; const val PAYMENT = "PAYMENT" }

/**
 * Small-business accounting for Business Spaces. Money is Long sen; quantities are thousandths of a unit.
 * Revenue and expenses are accrual (by document date, excluding SST, which is collected for the government);
 * cash flow is cash basis (receipts and payments by payment date). Not a statutory or e-invoicing system.
 */
object BusinessAccounting {
    data class LineInput(val description: String, val quantityMilli: Long, val unitPriceSen: Long, val itemId: Long? = null)
    data class Totals(val lineTotalsSen: List<Long>, val subtotalSen: Long, val taxSen: Long, val totalSen: Long)

    fun lineTotal(quantityMilli: Long, unitPriceSen: Long): Long {
        val v = BigDecimal(quantityMilli).multiply(BigDecimal(unitPriceSen)).divide(BigDecimal(1_000), 0, RoundingMode.HALF_UP)
        require(v <= BigDecimal(Long.MAX_VALUE) && v >= BigDecimal(Long.MIN_VALUE)) { "Line amount is too large" }
        return v.toLong()
    }

    fun totals(lines: List<LineInput>, taxBps: Int): Totals {
        require(taxBps in 0..10_000)
        require(lines.all { it.quantityMilli > 0 && it.unitPriceSen >= 0 }) { "Quantity must be above zero" }
        val lt = lines.map { lineTotal(it.quantityMilli, it.unitPriceSen) }
        val subBD = lt.fold(BigDecimal.ZERO) { acc, v -> acc.add(BigDecimal(v)) }
        require(subBD <= BigDecimal(Long.MAX_VALUE)) { "Subtotal is too large" }
        val taxBD = subBD.multiply(BigDecimal(taxBps)).divide(BigDecimal(10_000), 0, RoundingMode.HALF_UP)
        val totalBD = subBD.add(taxBD)
        require(totalBD <= BigDecimal(Long.MAX_VALUE)) { "Total is too large" }
        return Totals(lt, subBD.toLong(), taxBD.toLong(), totalBD.toLong())
    }

    data class Statement(
        val revenueSen: Long,
        val costOfSalesSen: Long,
        val expensesSen: Long,
        val cashInSen: Long,
        val cashOutSen: Long,
        val receivableSen: Long,
        val payableSen: Long,
        val overdueInvoices: Int,
        val sstCollectedSen: Long
    ) {
        val grossProfitSen: Long get() = revenueSen - costOfSalesSen
        val netProfitSen: Long get() = grossProfitSen - expensesSen
        val netCashSen: Long get() = cashInSen - cashOutSen
        /** Gross margin in basis points, null without revenue. */
        val grossMarginBps: Int? get() = if (revenueSen <= 0) null else {
            BigDecimal(grossProfitSen).multiply(BigDecimal(10_000))
                .divide(BigDecimal(revenueSen), 0, RoundingMode.DOWN)
                .toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        }
    }

    /**
     * [invoiceCostSen] gives the cost of goods for an invoice (from its stock lines); receivables and payables are
     * balances as at [toEpochDay], independent of the period start.
     */
    fun statement(
        docs: List<BizDocumentEntity>,
        entries: List<BizEntryEntity>,
        fromEpochDay: Long,
        toEpochDay: Long,
        todayEpochDay: Long,
        invoiceCostSen: (BizDocumentEntity) -> Long
    ): Statement {
        val live = docs.filter { it.status != DocStatus.VOID && it.issueEpochDay <= toEpochDay }
        val inPeriod = live.filter { it.issueEpochDay >= fromEpochDay }
        val invoices = inPeriod.filter { it.kind == DocKind.INVOICE }
        val costs = inPeriod.filter { it.kind == DocKind.BILL || it.kind == DocKind.CLAIM }
        val periodEntries = entries.filter { it.epochDay in fromEpochDay..toEpochDay }
        val cashSales = periodEntries.filter { it.kind == EntryKind.CASH_SALE }
        val cashExpenses = periodEntries.filter { it.kind == EntryKind.CASH_EXPENSE }
        return Statement(
            revenueSen = invoices.sumOf { it.subtotalSen } + cashSales.sumOf { it.amountSen },
            costOfSalesSen = invoices.sumOf(invoiceCostSen) + cashSales.sumOf { it.costSen },
            expensesSen = costs.sumOf { it.subtotalSen + it.taxSen } + cashExpenses.sumOf { it.amountSen },
            cashInSen = periodEntries.filter { it.kind == EntryKind.RECEIPT || it.kind == EntryKind.CASH_SALE }.sumOf { it.amountSen },
            cashOutSen = periodEntries.filter { it.kind == EntryKind.PAYMENT || it.kind == EntryKind.CASH_EXPENSE }.sumOf { it.amountSen },
            receivableSen = live.filter { it.kind == DocKind.INVOICE }.sumOf { (it.totalSen - it.paidSen).coerceAtLeast(0) },
            payableSen = live.filter { it.kind == DocKind.BILL || it.kind == DocKind.CLAIM }.sumOf { (it.totalSen - it.paidSen).coerceAtLeast(0) },
            overdueInvoices = live.count { it.kind == DocKind.INVOICE && it.paidSen < it.totalSen && (it.dueEpochDay ?: Long.MAX_VALUE) < todayEpochDay },
            sstCollectedSen = invoices.sumOf { it.taxSen }
        )
    }

    fun prefix(kind: String) = when (kind) { DocKind.INVOICE -> "INV"; DocKind.QUOTATION -> "QUO"; DocKind.BILL -> "BILL"; else -> "CLM" }
}

package com.diniy.duit.domain.hub

import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayAndSplitTest {

    @Test fun billSplitAddsUpExactly() {
        // RM100 + 10% service + 6% SST on (100 + 10) = RM116.60, split 3 ways
        val r = BillSplitter.split(10_000, 1_000, 600, listOf(1, 1, 1))
        assertEquals(1_000L, r.serviceSen)
        assertEquals(660L, r.taxSen)
        assertEquals(11_660L, r.totalSen)
        assertEquals(listOf(3_887L, 3_887L, 3_886L), r.sharesSen)
        assertEquals(r.totalSen, r.sharesSen.sum())

        val weighted = BillSplitter.split(10_001, 0, 0, listOf(2, 1, 0))
        assertEquals(10_001L, weighted.sharesSen.sum())
        assertEquals(0L, weighted.sharesSen[2])
    }

    private fun tx(date: LocalDate, type: TransactionType, sen: Long, cat: String = "Food") = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli().let {
        FinanceTransaction(0, 1, null, type, sen, cat, "t", "", null, it, it)
    }

    @Test fun monthlyReplaySummarisesAndIgnoresTransfers() {
        val txs = listOf(
            tx(LocalDate.of(2026, 11, 3), TransactionType.INCOME, 500_000),
            tx(LocalDate.of(2026, 11, 3), TransactionType.EXPENSE, 20_000, "Food"),
            tx(LocalDate.of(2026, 11, 10), TransactionType.EXPENSE, 80_000, "Bills"),
            tx(LocalDate.of(2026, 11, 10), TransactionType.TRANSFER, 999_999),
            tx(LocalDate.of(2026, 10, 5), TransactionType.EXPENSE, 200_000)
        )
        val r = MonthlyReplay.build(txs, YearMonth.of(2026, 11), LocalDate.of(2026, 12, 2), ZoneOffset.UTC)
        assertEquals(500_000L, r.incomeSen)
        assertEquals(100_000L, r.expenseSen)
        assertEquals("Bills", r.topCategories.first().first)
        assertEquals(28, r.noSpendDays)
        assertEquals(-50, r.expenseChangePct)
        assertEquals(80, r.savingsRatePct)
        val share = MonthlyReplay.shareText(r)
        assertTrue(share.contains("80%"))
        assertFalse("no amounts in share text", share.contains("RM"))

        val current = MonthlyReplay.build(txs, YearMonth.of(2026, 12), LocalDate.of(2026, 12, 2), ZoneOffset.UTC)
        assertEquals(2, current.noSpendDays)
    }

    @Test fun rangeReplayMatchesMonthlyAndCoversWeekAndYear() {
        val txs = listOf(
            tx(LocalDate.of(2026, 11, 3), TransactionType.EXPENSE, 20_000),
            tx(LocalDate.of(2026, 11, 10), TransactionType.EXPENSE, 80_000, "Bills"),
            tx(LocalDate.of(2026, 1, 10), TransactionType.EXPENSE, 5_000)
        )
        val today = LocalDate.of(2026, 12, 2)
        val m = MonthlyReplay.range(MonthlyReplay.Span.MONTH, 1, today)
        assertEquals(MonthlyReplay.build(txs, YearMonth.of(2026, 11), today, ZoneOffset.UTC), MonthlyReplay.buildRange(txs, m, today, ZoneOffset.UTC))
        val w = MonthlyReplay.range(MonthlyReplay.Span.WEEK, 0, LocalDate.of(2026, 11, 12))
        assertEquals(LocalDate.of(2026, 11, 9), w.start)
        assertEquals(80_000L, MonthlyReplay.buildRange(txs, w, LocalDate.of(2026, 11, 12), ZoneOffset.UTC).expenseSen)
        val y = MonthlyReplay.buildRange(txs, MonthlyReplay.range(MonthlyReplay.Span.YEAR, 0, today), today, ZoneOffset.UTC)
        assertEquals(105_000L, y.expenseSen)
        assertEquals(365, y.dailyExpenseSen.size)
        assertEquals(listOf(5_000L, 0, 0, 0, 0, 0, 0, 0, 0, 0, 100_000L, 0), MonthlyReplay.monthlyTotals(txs, 2026, ZoneOffset.UTC))
    }
}

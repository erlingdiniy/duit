package com.diniy.duit.domain.automation

import com.diniy.duit.domain.assistant.FinancialAssistant
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.wealth.NetWorthSummary
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantTest {
    private val today = LocalDate.of(2026, 12, 15)
    private fun tx(d: LocalDate, type: TransactionType, sen: Long, cat: String, title: String = cat) = d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli().let {
        FinanceTransaction(0, 1, null, type, sen, cat, title, "", null, it, it)
    }
    private val ctx = FinancialAssistant.Context(
        listOf(
            tx(today.minusDays(1), TransactionType.EXPENSE, 4_500, "Food & Dining", "Nasi lemak"),
            tx(today.minusDays(2), TransactionType.EXPENSE, 30_000, "Bills & Utilities", "TNB"),
            tx(today.minusDays(3), TransactionType.TRANSFER, 99_900, "Transfer"),
            tx(today.minusDays(4), TransactionType.INCOME, 500_000, "Salary"),
            tx(today.minusMonths(1), TransactionType.EXPENSE, 7_000, "Food & Dining")
        ),
        totalBalanceSen = 123_456,
        netWorth = NetWorthSummary(100_000, 50_000, 0, 20_000, emptyMap(), 0),
        categories = listOf("Food & Dining", "Bills & Utilities", "Salary"),
        today = today, zone = ZoneOffset.UTC
    )

    @Test fun answersSupportedQuestionsFromRecords() {
        assertTrue(FinancialAssistant.answer("How much did I spend this month?", ctx).text.contains("RM 345.00"))
        assertTrue(FinancialAssistant.answer("berapa saya belanja food bulan lepas", ctx).text.contains("RM 70.00"))
        assertTrue(FinancialAssistant.answer("biggest expense this month", ctx).text.contains("TNB"))
        assertTrue(FinancialAssistant.answer("nilai bersih saya", ctx).text.contains("RM 1,300.00"))
        assertTrue(FinancialAssistant.answer("savings rate", ctx).text.contains("93%"))
        assertTrue(FinancialAssistant.answer("baki saya", ctx).text.contains("RM 1,234.56"))
    }

    @Test fun unsupportedGetsHelpNotAGuess() {
        val a = FinancialAssistant.answer("Should I buy Bitcoin?", ctx)
        assertFalse(a.understood)
        assertTrue(a.text.contains("I can answer"))
    }
}

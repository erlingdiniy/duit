package com.diniy.duit.domain.automation

import com.diniy.duit.domain.intelligence.FinancialIntelligence
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationAndIntelligenceTest {
    private val tng = "my.com.tngdigital.ewallet"

    @Test fun parsesExpenseAndIncome() {
        val p = NotificationParser.parse(tng, "Payment successful", "You paid RM1,234.50 to Lotus's Kepong on 2 Dec.")!!
        assertEquals(Direction.EXPENSE, p.direction)
        assertEquals(123_450L, p.amountSen)
        assertEquals("Lotus's Kepong", p.merchant)

        val i = NotificationParser.parse(tng, null, "You've received RM50.00 from AHMAD BIN ALI.")!!
        assertEquals(Direction.INCOME, i.direction)
        assertEquals(5_000L, i.amountSen)
    }

    @Test fun rejectsSensitiveUnclearAndUnknown() {
        assertNull(NotificationParser.parse(tng, "OTP", "Your OTP for RM20.00 payment is 123456"))
        assertNull(NotificationParser.parse(tng, null, "Use TAC 555 to approve RM10"))
        assertNull(NotificationParser.parse(tng, null, "Big sale this weekend! Save up to RM50"))
        assertEquals(Kind.REFUND, NotificationParser.parse(tng, null, "Refund of payment RM10.00")?.kind)
        assertNull(NotificationParser.parse(tng, null, "Payment received or sent RM10.00")) // both directions -> unclear
        assertNull(NotificationParser.parse("com.whatsapp", null, "You paid RM10.00 to Ali"))
    }

    @Test fun fingerprintIsStablePerMinute() {
        val p = NotificationParser.parse(tng, null, "You paid RM5.00 to KK Mart.")!!
        assertEquals(NotificationParser.fingerprint(p, 60_000), NotificationParser.fingerprint(p, 119_999))
        assertNotEquals(NotificationParser.fingerprint(p, 60_000), NotificationParser.fingerprint(p, 120_000))
    }

    @Test fun categorizerPrefersUserRules() {
        val rules = listOf(
            MerchantCategorizer.Rule("zus", 1, null, isUser = false),
            MerchantCategorizer.Rule("zus coffee", 2, null, isUser = true)
        )
        assertEquals(2L, MerchantCategorizer.ruleFor("ZUS Coffee KLCC", rules)?.categoryId)
        assertEquals("Food & Dining", MerchantCategorizer.keywordCategory("GrabFood order"))
        assertEquals("Transport", MerchantCategorizer.keywordCategory("Petronas Jalan Ipoh"))
        assertNull(MerchantCategorizer.keywordCategory("Unknown Sdn Bhd"))
    }

    private val day = 86_400_000L
    private val now = LocalDate.of(2026, 12, 2).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun tx(daysAgo: Int, type: TransactionType, sen: Long, title: String = "x", category: String = "Food") = FinanceTransaction(
        0, 1, null, type, sen, category, title, "", null, now - daysAgo * day, now - daysAgo * day
    )

    @Test fun healthScoreNeedsHistoryAndExplainsFactors() {
        assertFalse(FinancialIntelligence.healthScore(listOf(tx(2, TransactionType.EXPENSE, 100)), 0, 0, now).hasEnoughData)
        val txs = (0..2).flatMap { m -> listOf(tx(m * 30 + 1, TransactionType.INCOME, 500_000), tx(m * 30 + 2, TransactionType.EXPENSE, 300_000)) }
        val h = FinancialIntelligence.healthScore(txs, liquidSen = 2_000_000, monthlyDebtPaymentsSen = 50_000, nowMs = now)
        assertTrue(h.hasEnoughData)
        assertEquals(4, h.factors.size)
        assertEquals(h.factors.sumOf { it.points }, h.score)
        assertTrue(h.score in 0..100)
    }

    @Test fun transfersAreIgnoredInForecast() {
        val f = FinancialIntelligence.cashFlowForecast(listOf(tx(5, TransactionType.TRANSFER, 900_000)), 100_000, 10_000, now)
        assertEquals(0L, f.avgDailyNetSen)
        assertEquals(90_000L, f.endSen)
    }

    @Test fun recurringAndAnomalies() {
        val subs = (0..3).map { tx(it * 30 + 1, TransactionType.EXPENSE, 5_490, title = "Netflix") }
        val r = FinancialIntelligence.recurring(subs, ZoneOffset.UTC).single()
        assertTrue(r.isSubscription)
        assertEquals(4, r.occurrences)

        val history = (1..3).map { tx(it * 31, TransactionType.EXPENSE, 20_000, category = "Shopping") } +
            tx(1, TransactionType.EXPENSE, 60_000, category = "Shopping")
        val a = FinancialIntelligence.anomalies(history, LocalDate.of(2026, 12, 2), ZoneOffset.UTC).single()
        assertEquals("Shopping", a.category)
    }

    @Test fun assetHistoryCarriesLatestValues() {
        fun v(a: Long, d: Long, sen: Long) = com.diniy.duit.data.local.entity.AssetValuationEntity(0, a, d, sen)
        val s = com.diniy.duit.domain.wealth.AssetHistory.series(listOf(v(1, 10, 100), v(2, 12, 50), v(1, 15, 130), v(3, 16, 999)), setOf(1L, 2L))
        assertEquals(listOf(10L to 100L, 12L to 150L, 15L to 180L), s)
    }
}

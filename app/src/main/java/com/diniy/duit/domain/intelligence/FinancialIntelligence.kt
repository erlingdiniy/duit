package com.diniy.duit.domain.intelligence

import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Explainable, rule-based intelligence over the user's own records. No AI model, no network.
 * Transfers are always ignored so moving money between wallets is never counted as income or spending.
 */
object FinancialIntelligence {

    data class Factor(val name: String, val points: Int, val maxPoints: Int, val explanation: String)
    data class HealthScore(val score: Int, val factors: List<Factor>, val hasEnoughData: Boolean)

    private const val DAY_MS = 86_400_000L

    private fun window(txs: List<FinanceTransaction>, nowMs: Long, days: Int) =
        txs.filter { it.type != TransactionType.TRANSFER && it.occurredAtEpochMs in (nowMs - days * DAY_MS)..nowMs }

    /** Average monthly (30-day) amount over the last [days]. */
    private fun monthly(sumSen: Long, days: Int): Long =
        BigDecimal(sumSen).multiply(BigDecimal(30)).divide(BigDecimal(days), 0, RoundingMode.HALF_UP).toLong()

    /**
     * Four factors of 25 points: savings rate, emergency cushion, debt load, and spending steadiness.
     * Needs at least 30 days of history; otherwise [HealthScore.hasEnoughData] is false.
     */
    fun healthScore(
        txs: List<FinanceTransaction>,
        liquidSen: Long,
        monthlyDebtPaymentsSen: Long,
        nowMs: Long
    ): HealthScore {
        val last90 = window(txs, nowMs, 90)
        val oldest = last90.minOfOrNull { it.occurredAtEpochMs }
        val days = if (oldest == null) 0 else ((nowMs - oldest) / DAY_MS).toInt().coerceIn(1, 90)
        if (days < 30) return HealthScore(0, emptyList(), false)
        val income = monthly(last90.filter { it.type == TransactionType.INCOME }.sumOf { it.amountSen }, days)
        val expense = monthly(last90.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountSen }, days)

        val savingsRateBps = if (income <= 0L) {
            0
        } else {
            BigDecimal(income - expense).multiply(BigDecimal(10_000))
                .divide(BigDecimal(income), 0, RoundingMode.DOWN)
                .toLong().coerceIn(-1_000_000L, 1_000_000L).toInt()
        }
        val savingsPts = when { savingsRateBps >= 2_000 -> 25; savingsRateBps >= 1_000 -> 18; savingsRateBps > 0 -> 10; else -> 0 }

        val cushionTenths = if (expense <= 0L) {
            60
        } else {
            BigDecimal(liquidSen.coerceAtLeast(0L)).multiply(BigDecimal(10))
                .divide(BigDecimal(expense), 0, RoundingMode.DOWN)
                .toLong().coerceIn(0L, 1_000_000L).toInt()
        }
        val cushionPts = when { cushionTenths >= 60 -> 25; cushionTenths >= 30 -> 18; cushionTenths >= 10 -> 10; else -> 3 }

        val debtBps = if (income <= 0L) {
            if (monthlyDebtPaymentsSen > 0L) 10_000 else 0
        } else {
            BigDecimal(monthlyDebtPaymentsSen.coerceAtLeast(0L)).multiply(BigDecimal(10_000))
                .divide(BigDecimal(income), 0, RoundingMode.DOWN)
                .toLong().coerceIn(0L, 1_000_000L).toInt()
        }
        val debtPts = when { debtBps <= 1_500 -> 25; debtBps <= 3_000 -> 18; debtBps <= 5_000 -> 10; else -> 3 }

        val months = (0 until 3).map { m ->
            window(txs, nowMs - m * 30 * DAY_MS, 30).filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountSen }
        }
        val avg = months.average()
        val swing = if (avg <= 0.0) 0.0 else (months.max() - months.min()) / avg
        val steadyPts = when { swing <= 0.25 -> 25; swing <= 0.5 -> 18; swing <= 1.0 -> 10; else -> 5 }

        val factors = listOf(
            Factor("Savings rate", savingsPts, 25, "You keep ${savingsRateBps.coerceAtLeast(0) / 100}% of your income. 20% or more earns full points."),
            Factor("Emergency cushion", cushionPts, 25, "Your everyday money covers ${cushionTenths / 10}.${cushionTenths % 10} months of spending. 6 months earns full points."),
            Factor("Debt load", debtPts, 25, "Debt repayments take ${debtBps / 100}% of income. 15% or less earns full points."),
            Factor("Spending steadiness", steadyPts, 25, "Monthly spending changed by ${(swing * 100).toInt()}% over 3 months. Steadier spending scores higher.")
        )
        return HealthScore(factors.sumOf { it.points }, factors, true)
    }

    data class Forecast(val startSen: Long, val endSen: Long, val avgDailyNetSen: Long, val lowestSen: Long, val days: Int)

    /** Trend projection: today's balance plus the average daily net of the last 90 days, minus known upcoming bills. */
    fun cashFlowForecast(txs: List<FinanceTransaction>, liquidSen: Long, upcomingBillsSen: Long, nowMs: Long, days: Int = 30): Forecast {
        val last90 = window(txs, nowMs, 90)
        val net = last90.fold(BigDecimal.ZERO) { acc, t ->
            val v = BigDecimal(t.amountSen)
            if (t.type == TransactionType.INCOME) acc.add(v) else acc.subtract(v)
        }
        val dailyNetBD = net.divide(BigDecimal(90), 0, RoundingMode.HALF_UP)
        val dailyNet = dailyNetBD.toLongSaturating()
        val end = BigDecimal(liquidSen)
            .add(BigDecimal(dailyNet).multiply(BigDecimal(days)))
            .subtract(BigDecimal(upcomingBillsSen))
            .toLongSaturating()
        val startAfterBills = BigDecimal(liquidSen).subtract(BigDecimal(upcomingBillsSen)).toLongSaturating()
        return Forecast(liquidSen, end, dailyNet, minOf(startAfterBills, end), days)
    }

    private fun BigDecimal.toLongSaturating(): Long = when {
        this > BigDecimal(Long.MAX_VALUE) -> Long.MAX_VALUE
        this < BigDecimal(Long.MIN_VALUE) -> Long.MIN_VALUE
        else -> toLong()
    }

    data class Anomaly(val category: String, val thisMonthSen: Long, val usualSen: Long)

    /** Categories where this month's spending is over 150% of the 3-month average and at least RM50 higher. */
    fun anomalies(txs: List<FinanceTransaction>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Anomaly> {
        val expenses = txs.filter { it.type == TransactionType.EXPENSE }
        fun monthOf(t: FinanceTransaction) = Instant.ofEpochMilli(t.occurredAtEpochMs).atZone(zone).toLocalDate().withDayOfMonth(1)
        val thisMonth = today.withDayOfMonth(1)
        val prev = (1..3).map { thisMonth.minusMonths(it.toLong()) }.toSet()
        val byCat = expenses.groupBy { it.category.ifBlank { "Other" } }
        return byCat.mapNotNull { (cat, list) ->
            val current = list.filter { monthOf(it) == thisMonth }.sumOf { it.amountSen }
            val usual = list.filter { monthOf(it) in prev }.sumOf { it.amountSen } / 3
            if (usual > 0 && current > usual &&
                BigInteger.valueOf(current).multiply(BigInteger.valueOf(2L)) > BigInteger.valueOf(usual).multiply(BigInteger.valueOf(3L)) &&
                current - usual >= 5_000
            ) Anomaly(cat, current, usual) else null
        }.sortedByDescending { it.thisMonthSen - it.usualSen }
    }

    data class Recurring(val title: String, val typicalSen: Long, val occurrences: Int, val isSubscription: Boolean, val nextExpected: LocalDate)

    private val subscriptionNames = listOf("netflix", "spotify", "youtube", "icloud", "apple", "google one", "google storage", "disney", "hbo", "viu", "astro", "unifi", "chatgpt", "openai", "canva", "adobe", "microsoft", "prime video", "iqiyi")

    /**
     * Expenses with the same title seen 3+ times, roughly monthly (25-35 days apart) with amounts within 10%.
     * Known streaming / cloud names are flagged as subscriptions.
     */
    fun recurring(txs: List<FinanceTransaction>, zone: ZoneId = ZoneId.systemDefault()): List<Recurring> =
        txs.filter { it.type == TransactionType.EXPENSE && it.title.isNotBlank() }
            .groupBy { it.title.lowercase().trim() }
            .mapNotNull { (key, list) ->
                if (list.size < 3) return@mapNotNull null
                val sorted = list.sortedBy { it.occurredAtEpochMs }
                val dates = sorted.map { Instant.ofEpochMilli(it.occurredAtEpochMs).atZone(zone).toLocalDate() }
                val gaps = dates.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }
                if (gaps.any { it !in 25..35 }) return@mapNotNull null
                val amounts = sorted.map { it.amountSen }
                if (amounts.max() * 10 > amounts.min() * 11) return@mapNotNull null
                Recurring(
                    title = sorted.last().title,
                    typicalSen = amounts.last(),
                    occurrences = list.size,
                    isSubscription = subscriptionNames.any { key.contains(it) },
                    nextExpected = dates.last().plusDays(gaps.average().toLong())
                )
            }.sortedByDescending { it.typicalSen }
}

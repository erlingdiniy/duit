package com.diniy.duit.domain.hub

import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

object BillSplitter {
    data class Result(val subtotalSen: Long, val serviceSen: Long, val taxSen: Long, val totalSen: Long, val sharesSen: List<Long>)

    /**
     * Malaysian restaurant bill: service charge on the subtotal, then SST on (subtotal + service).
     * Split by weights (1 each = equal). Remainder sen go to the first people, so the shares always add up to the total.
     */
    fun split(subtotalSen: Long, serviceBps: Int, sstBps: Int, weights: List<Int>): Result {
        require(subtotalSen >= 0 && serviceBps >= 0 && sstBps >= 0)
        require(weights.isNotEmpty() && weights.all { it >= 0 } && weights.sum() > 0) { "Add at least one person" }
        val maxLong = BigInteger.valueOf(Long.MAX_VALUE)
        val service = percentOf(subtotalSen, serviceBps)
        val subPlusService = BigInteger.valueOf(subtotalSen).add(BigInteger.valueOf(service))
            .min(maxLong).toLong()
        val tax = percentOf(subPlusService, sstBps)
        val totalBI = BigInteger.valueOf(subtotalSen).add(BigInteger.valueOf(service)).add(BigInteger.valueOf(tax))
        require(totalBI <= maxLong) { "Bill total is too large" }
        val total = totalBI.toLong()
        val weightSum = weights.fold(0L) { acc, w -> acc + w.toLong() }
        val weightBI = BigInteger.valueOf(weightSum)
        val base = weights.map { totalBI.multiply(BigInteger.valueOf(it.toLong())).divide(weightBI).toLong() }
        var remainder = total - base.sum()
        val shares = base.mapIndexed { i, s -> if (remainder > 0 && weights[i] > 0) { remainder--; s + 1 } else s }
        return Result(subtotalSen, service, tax, total, shares)
    }
}

object MonthlyReplay {
    data class Replay(
        val month: YearMonth,
        val incomeSen: Long,
        val expenseSen: Long,
        val topCategories: List<Pair<String, Long>>,
        val biggestExpense: FinanceTransaction?,
        val noSpendDays: Int,
        val dailyExpenseSen: List<Long>,
        val previousExpenseSen: Long,
        val transactionCount: Int
    ) {
        val netSen: Long get() = incomeSen - expenseSen
        /** Spending change vs last month in whole percent, null when last month had no spending. */
        val expenseChangePct: Int? get() = if (previousExpenseSen <= 0) null else {
            BigDecimal(expenseSen).subtract(BigDecimal(previousExpenseSen))
                .multiply(BigDecimal(100))
                .divide(BigDecimal(previousExpenseSen), 0, RoundingMode.DOWN)
                .toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        }
        /** Savings rate in whole percent, null when there was no income. */
        val savingsRatePct: Int? get() = if (incomeSen <= 0) null else {
            BigDecimal(netSen).multiply(BigDecimal(100))
                .divide(BigDecimal(incomeSen), 0, RoundingMode.DOWN)
                .toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        }
    }

    enum class Span { WEEK, MONTH, YEAR }

    data class Range(val span: Span, val start: LocalDate, val end: LocalDate, val label: String)

    /** The [offset]-th previous week (Mon-Sun), month or year, counting back from [today]. */
    fun range(span: Span, offset: Int, today: LocalDate): Range = when (span) {
        Span.WEEK -> today.with(java.time.DayOfWeek.MONDAY).minusWeeks(offset.toLong()).let { Range(span, it, it.plusDays(6), "Week of $it") }
        Span.MONTH -> YearMonth.from(today).minusMonths(offset.toLong()).let { Range(span, it.atDay(1), it.atEndOfMonth(), "${it.month.name.lowercase().replaceFirstChar { c -> c.uppercase() }} ${it.year}") }
        Span.YEAR -> today.minusYears(offset.toLong()).let { Range(span, it.withDayOfYear(1), it.withDayOfYear(it.lengthOfYear()), "${it.year} Wrapped") }
    }

    private fun previous(r: Range): Range = when (r.span) {
        Span.WEEK -> Range(r.span, r.start.minusWeeks(1), r.end.minusWeeks(1), "")
        Span.MONTH -> YearMonth.from(r.start).minusMonths(1).let { Range(r.span, it.atDay(1), it.atEndOfMonth(), "") }
        Span.YEAR -> Range(r.span, r.start.minusYears(1), r.start.minusDays(1), "")
    }

    /** Same as [build] for any week, month or year. dailyExpenseSen has one entry per day of the range. */
    fun buildRange(txs: List<FinanceTransaction>, r: Range, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Replay {
        fun date(t: FinanceTransaction) = Instant.ofEpochMilli(t.occurredAtEpochMs).atZone(zone).toLocalDate()
        val real = txs.filter { it.type != TransactionType.TRANSFER }
        fun inRange(t: FinanceTransaction, a: LocalDate, b: LocalDate) = date(t).let { !it.isBefore(a) && !it.isAfter(b) }
        val inR = real.filter { inRange(it, r.start, r.end) }
        val expenses = inR.filter { it.type == TransactionType.EXPENSE }
        val days = (r.end.toEpochDay() - r.start.toEpochDay() + 1).toInt()
        val daily = LongArray(days)
        expenses.forEach { daily[(date(it).toEpochDay() - r.start.toEpochDay()).toInt()] += it.amountSen }
        val lastIdx = when { today.isBefore(r.start) -> 0; today.isAfter(r.end) -> days; else -> (today.toEpochDay() - r.start.toEpochDay() + 1).toInt() }
        val prev = previous(r)
        return Replay(
            month = YearMonth.from(r.start),
            incomeSen = inR.filter { it.type == TransactionType.INCOME }.sumOf { it.amountSen },
            expenseSen = expenses.sumOf { it.amountSen },
            topCategories = expenses.groupBy { it.category.ifBlank { "Other" } }.mapValues { (_, v) -> v.sumOf { it.amountSen } }
                .entries.sortedByDescending { it.value }.take(3).map { it.key to it.value },
            biggestExpense = expenses.maxByOrNull { it.amountSen },
            noSpendDays = (0 until lastIdx).count { daily[it] == 0L },
            dailyExpenseSen = daily.toList(),
            previousExpenseSen = real.filter { it.type == TransactionType.EXPENSE && inRange(it, prev.start, prev.end) }.sumOf { it.amountSen },
            transactionCount = inR.size
        )
    }

    /** Monthly spending totals for a year (12 entries), used by Yearly Wrapped. */
    fun monthlyTotals(txs: List<FinanceTransaction>, year: Int, zone: ZoneId = ZoneId.systemDefault()): List<Long> {
        val out = LongArray(12)
        txs.filter { it.type == TransactionType.EXPENSE }.forEach { t ->
            val d = Instant.ofEpochMilli(t.occurredAtEpochMs).atZone(zone).toLocalDate()
            if (d.year == year) out[d.monthValue - 1] += t.amountSen
        }
        return out.toList()
    }

    /** Transfers are excluded. Days after [today] in the current month are not counted as no-spend days. */
    fun build(txs: List<FinanceTransaction>, month: YearMonth, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Replay {
        fun date(t: FinanceTransaction) = Instant.ofEpochMilli(t.occurredAtEpochMs).atZone(zone).toLocalDate()
        val real = txs.filter { it.type != TransactionType.TRANSFER }
        val inMonth = real.filter { YearMonth.from(date(it)) == month }
        val expenses = inMonth.filter { it.type == TransactionType.EXPENSE }
        val daily = LongArray(month.lengthOfMonth())
        expenses.forEach { daily[date(it).dayOfMonth - 1] += it.amountSen }
        val lastDay = when {
            month.isAfter(YearMonth.from(today)) -> 0
            month == YearMonth.from(today) -> today.dayOfMonth
            else -> month.lengthOfMonth()
        }
        val previous = month.minusMonths(1)
        return Replay(
            month = month,
            incomeSen = inMonth.filter { it.type == TransactionType.INCOME }.sumOf { it.amountSen },
            expenseSen = expenses.sumOf { it.amountSen },
            topCategories = expenses.groupBy { it.category.ifBlank { "Other" } }.mapValues { (_, v) -> v.sumOf { it.amountSen } }
                .entries.sortedByDescending { it.value }.take(3).map { it.key to it.value },
            biggestExpense = expenses.maxByOrNull { it.amountSen },
            noSpendDays = (0 until lastDay).count { daily[it] == 0L },
            dailyExpenseSen = daily.toList(),
            previousExpenseSen = real.filter { it.type == TransactionType.EXPENSE && YearMonth.from(date(it)) == previous }.sumOf { it.amountSen },
            transactionCount = inMonth.size
        )
    }

    /** Share text with percentages only, never amounts, so a shared summary leaks no balances. */
    fun shareText(r: Replay): String = buildString {
        append("My ${r.month.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${r.month.year} money replay on duit.\n")
        r.savingsRatePct?.let { append("• Saved $it% of my income\n") }
        r.expenseChangePct?.let { append(if (it <= 0) "• Spent ${-it}% less than last month\n" else "• Spent $it% more than last month\n") }
        append("• ${r.noSpendDays} no-spend days\n")
        r.topCategories.firstOrNull()?.let { append("• Top category: ${it.first}\n") }
    }
}

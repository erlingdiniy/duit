package com.diniy.duit.domain.assistant

import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.domain.intelligence.FinancialIntelligence
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.wealth.NetWorthSummary
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Rule-based assistant over the user's own records (English and Bahasa Melayu keywords). No AI model and no network:
 * it only answers the question types listed in [SUPPORTED]; anything else gets that list back, never a guess.
 */
object FinancialAssistant {
    val SUPPORTED = listOf(
        "How much did I spend this month? / Berapa saya belanja bulan ini?",
        "How much did I spend on food last month?",
        "What was my biggest expense this week?",
        "How much income this year? / Pendapatan tahun ini?",
        "What is my net worth? / Nilai bersih saya?",
        "What is my balance? / Baki saya?",
        "How much debt do I have? / Hutang saya?",
        "What subscriptions do I have? / Langganan saya?",
        "What is my savings rate this month?"
    )

    data class Context(
        val transactions: List<FinanceTransaction>,
        val totalBalanceSen: Long,
        val netWorth: NetWorthSummary,
        val categories: List<String>,
        val today: LocalDate,
        val zone: ZoneId = ZoneId.systemDefault()
    )

    data class Answer(val text: String, val understood: Boolean)

    private fun has(q: String, vararg words: String) = words.any { q.contains(it) }

    private data class Period(val label: String, val start: LocalDate, val end: LocalDate)

    private fun period(q: String, today: LocalDate): Period = when {
        has(q, "today", "hari ini") -> Period("today", today, today)
        has(q, "last week", "minggu lepas") -> today.with(DayOfWeek.MONDAY).minusWeeks(1).let { Period("last week", it, it.plusDays(6)) }
        has(q, "this week", "minggu ini") -> Period("this week", today.with(DayOfWeek.MONDAY), today)
        has(q, "last month", "bulan lepas") -> today.minusMonths(1).let { Period("last month", it.withDayOfMonth(1), it.withDayOfMonth(it.lengthOfMonth())) }
        has(q, "last year", "tahun lepas") -> today.minusYears(1).let { Period("last year", it.withDayOfYear(1), it.withDayOfYear(it.lengthOfYear())) }
        has(q, "this year", "tahun ini") -> Period("this year", today.withDayOfYear(1), today)
        else -> Period("this month", today.withDayOfMonth(1), today)
    }

    fun answer(question: String, ctx: Context): Answer {
        val q = question.lowercase().trim()
        if (q.isEmpty()) return help()
        val p = period(q, ctx.today)
        fun date(t: FinanceTransaction) = Instant.ofEpochMilli(t.occurredAtEpochMs).atZone(ctx.zone).toLocalDate()
        val inPeriod = ctx.transactions.filter { t -> t.type != TransactionType.TRANSFER && date(t).let { !it.isBefore(p.start) && !it.isAfter(p.end) } }
        val expenses = inPeriod.filter { it.type == TransactionType.EXPENSE }
        val fmt = MyrFormatter::format
        return when {
            has(q, "net worth", "nilai bersih", "kekayaan", "harta bersih") ->
                Answer("Your net worth is ${fmt(ctx.netWorth.netWorthSen, false, false)}: wallets ${fmt(ctx.netWorth.cashSen, false, false)}, assets ${fmt(ctx.netWorth.assetsSen, false, false)}, minus debts ${fmt(ctx.netWorth.liabilitiesSen, false, false)}. Asset values are the ones you entered.", true)
            has(q, "debt", "hutang", "owe") ->
                Answer("You owe ${fmt(ctx.netWorth.liabilitiesSen, false, false)} across debts and PayLater still unpaid.", true)
            has(q, "subscription", "langganan", "recurring", "berulang") -> {
                val r = FinancialIntelligence.recurring(ctx.transactions, ctx.zone)
                if (r.isEmpty()) Answer("I haven't found repeating monthly payments yet. They show up after 3 similar payments about a month apart.", true)
                else Answer("Repeating payments: " + r.take(6).joinToString("; ") { "${it.title} ${fmt(it.typicalSen, false, false)}" } + ". Total about ${fmt(r.sumOf { it.typicalSen }, false, false)} a month.", true)
            }
            has(q, "balance", "baki", "how much do i have", "berapa duit") ->
                Answer("Your total balance across wallets counted in Total Balance is ${fmt(ctx.totalBalanceSen, false, false)}.", true)
            has(q, "savings rate", "kadar simpanan", "save", "simpan") -> {
                val inc = inPeriod.filter { it.type == TransactionType.INCOME }.sumOf { it.amountSen }
                val exp = expenses.sumOf { it.amountSen }
                if (inc <= 0) Answer("No income recorded ${p.label}, so there is no savings rate yet.", true)
                else Answer("${p.label.replaceFirstChar { it.uppercase() }} you kept ${(inc - exp) * 100 / inc}% of your income (${fmt(inc - exp, false, false)} of ${fmt(inc, false, false)}).", true)
            }
            has(q, "biggest", "largest", "terbesar", "paling besar", "paling mahal") -> {
                val b = expenses.maxByOrNull { it.amountSen }
                if (b == null) Answer("No spending recorded ${p.label}.", true)
                else Answer("Your biggest expense ${p.label} was ${b.title.ifBlank { b.category }} (${b.category}), ${fmt(b.amountSen, false, false)} on ${date(b)}.", true)
            }
            has(q, "income", "pendapatan", "earn", "gaji", "salary", "masuk") ->
                Answer("Income ${p.label}: ${fmt(inPeriod.filter { it.type == TransactionType.INCOME }.sumOf { it.amountSen }, false, false)}.", true)
            has(q, "spend", "spent", "belanja", "expense", "perbelanjaan", "habis") -> {
                val cat = ctx.categories.sortedByDescending { it.length }.firstOrNull { c -> q.contains(c.lowercase()) || c.lowercase().split(" ", "&").any { w -> w.length > 3 && q.contains(w) } }
                if (cat != null) Answer("You spent ${fmt(expenses.filter { it.category.equals(cat, true) }.sumOf { it.amountSen }, false, false)} on $cat ${p.label}.", true)
                else Answer("You spent ${fmt(expenses.sumOf { it.amountSen }, false, false)} ${p.label} across ${expenses.size} ${if (expenses.size == 1) "expense" else "expenses"}. Transfers between your wallets are not counted.", true)
            }
            else -> help()
        }
    }

    private fun help() = Answer("I can answer questions about your own records, for example:\n• " + SUPPORTED.joinToString("\n• "), false)
}

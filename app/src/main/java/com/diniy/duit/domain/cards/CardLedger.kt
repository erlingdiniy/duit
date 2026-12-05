package com.diniy.duit.domain.cards

import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

object CardKind { const val DEBIT = "DEBIT"; const val CREDIT = "CREDIT"; const val PREPAID = "PREPAID" }

enum class EntryKind(val label: String, val outstandingSign: Int) {
    PURCHASE("Purchase", +1),
    REFUND("Refund", -1),
    FEE("Fee", +1),
    INTEREST("Interest", +1),
    CASHBACK("Cashback", -1),
    REPAYMENT("Repayment", -1),
    TRANSFER("Transfer", 0),
    POINTS("Reward points", 0);

    companion object { fun of(name: String) = entries.firstOrNull { it.name == name } }
}

/**
 * Card maths. Money is Long sen. Rules:
 * - Credit outstanding = purchases + fees + interest - refunds - cashback - repayments (never below zero).
 * - Spending = purchases - refunds (fees/interest are costs shown separately; transfers and repayments are not spending).
 * - Debit/prepaid balances are the linked wallet's balance; nothing here adds to it.
 */
object CardLedger {
    fun outstandingSen(entries: List<CardEntryEntity>, asOfEpochDay: Long = Long.MAX_VALUE): Long =
        entries.filter { it.epochDay <= asOfEpochDay }.sumOf { (EntryKind.of(it.kind)?.outstandingSign ?: 0) * it.amount }.coerceAtLeast(0)

    fun spendingSen(entries: List<CardEntryEntity>, from: LocalDate, to: LocalDate): Long {
        val inRange = entries.filter { it.epochDay in from.toEpochDay()..to.toEpochDay() }
        return (inRange.filter { it.kind == EntryKind.PURCHASE.name }.sumOf { it.amount } -
            inRange.filter { it.kind == EntryKind.REFUND.name }.sumOf { it.amount }).coerceAtLeast(0)
    }

    fun points(entries: List<CardEntryEntity>) = entries.filter { it.kind == EntryKind.POINTS.name }.sumOf { it.amount }
    fun cashbackSen(entries: List<CardEntryEntity>) = entries.filter { it.kind == EntryKind.CASHBACK.name }.sumOf { it.amount }
    fun costsSen(entries: List<CardEntryEntity>) = entries.filter { it.kind == EntryKind.FEE.name || it.kind == EntryKind.INTEREST.name }.sumOf { it.amount }

    data class Statement(
        val lastStatementDate: LocalDate,
        val nextStatementDate: LocalDate,
        val dueDate: LocalDate,
        val statementBalanceSen: Long,
        val minimumDueSen: Long,
        val paidSinceStatementSen: Long,
        val remainingMinimumSen: Long,
        val remainingStatementSen: Long
    )

    /** Most recent statement cut on or before [today] (statement day clamped to the month length). */
    fun statement(card: CardEntity, entries: List<CardEntryEntity>, today: LocalDate): Statement? {
        if (card.kind != CardKind.CREDIT) return null
        val day = card.statementDay ?: return null
        fun cut(ym: YearMonth) = ym.atDay(minOf(day, ym.lengthOfMonth()))
        val thisMonth = cut(YearMonth.from(today))
        val last = if (!thisMonth.isAfter(today)) thisMonth else cut(YearMonth.from(today).minusMonths(1))
        val next = cut(YearMonth.from(last).plusMonths(1))
        val due = last.plusDays((card.dueDays ?: 20).toLong())
        val stmtBal = outstandingSen(entries, last.toEpochDay())
        val minDue = if (stmtBal == 0L) 0L else minOf(stmtBal, maxOf(card.minPaymentFloorSen,
            BigDecimal(stmtBal).multiply(BigDecimal(card.minPaymentBps)).divide(BigDecimal(10_000), 0, RoundingMode.CEILING).toLong()))
        val paid = entries.filter { it.kind == EntryKind.REPAYMENT.name && it.epochDay > last.toEpochDay() }.sumOf { it.amount }
        return Statement(last, next, due, stmtBal, minDue, paid, (minDue - paid).coerceAtLeast(0), (stmtBal - paid).coerceAtLeast(0))
    }

    fun availableCreditSen(card: CardEntity, entries: List<CardEntryEntity>): Long? =
        card.creditLimitSen?.let { (it - outstandingSen(entries)).coerceAtLeast(0) }

    /** Months until expiry (0 = expires this month, negative = expired), null when no expiry stored. */
    fun monthsToExpiry(card: CardEntity, today: LocalDate): Int? {
        val m = card.expiryMonth ?: return null
        val y = card.expiryYear ?: return null
        return (y * 12 + m) - (today.year * 12 + today.monthValue)
    }

    fun limitUsageBps(card: CardEntity, entries: List<CardEntryEntity>, today: LocalDate): Int? {
        val limit = card.monthlyLimitSen?.takeIf { it > 0 } ?: return null
        return (spendingSen(entries, today.withDayOfMonth(1), today) * 10_000 / limit).toInt()
    }

    private val last4Rx = Regex("""(?i)(?:ending(?:\s+in)?|berakhir(?:\s+dengan)?|last\s*4|[*xX•·]{2,}|(?:card|kad|debit|credit|kredit)(?:\s+(?:no\.?|number|nombor|ending(?:\s+in)?|berakhir(?:\s+dengan)?))?)\s*[-:#*xX•·]{0,6}\s*(\d{4})\b(?![.,]\d)""")

    /** Card digits mentioned in a notification, only when the text clearly refers to a card. */
    fun last4In(text: String): String? {
        for (match in last4Rx.findAll(text)) {
            val start = match.groups[1]?.range?.first ?: continue
            val before = text.substring(0, start).trimEnd()
            if (before.endsWith("RM", ignoreCase = true) ||
                before.endsWith("MYR", ignoreCase = true) ||
                before.endsWith("$")
            ) {
                continue
            }
            return match.groupValues[1]
        }
        return null
    }

    /** Exactly one active card with those digits, else null (never guess between cards). */
    fun match(cards: List<CardEntity>, last4: String?): CardEntity? =
        last4?.let { d -> cards.filter { !it.isArchived && it.last4 == d }.singleOrNull() }

    fun isValidLast4(s: String) = s.length == 4 && s.all { it.isDigit() }
}

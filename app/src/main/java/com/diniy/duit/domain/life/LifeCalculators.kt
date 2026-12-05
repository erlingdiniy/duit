package com.diniy.duit.domain.life

import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object LifeCalculators {
    data class Transfer(val from: String, val to: String, val amountSen: Long)

    /**
     * Group expense settle-up: every expense is shared equally by all members (remainder sen go to the first
     * members), then debtors pay creditors greedily. Transfers always balance to zero.
     */
    fun settleUp(members: List<String>, expenses: List<Pair<String, Long>>): List<Transfer> {
        require(members.isNotEmpty())
        val distinctMembers = members.distinct()
        val balance = distinctMembers.associateWith { 0L }.toMutableMap()
        expenses.forEach { (payer, amount) ->
            require(payer in balance) { "$payer is not in the group" }
            require(amount >= 0L) { "Expense amount cannot be negative" }
            balance[payer] = Math.addExact(balance.getValue(payer), amount)
            val share = amount / distinctMembers.size
            var rest = amount - share * distinctMembers.size
            distinctMembers.forEach { m ->
                val delta = share + (if (rest > 0) { rest--; 1L } else 0L)
                balance[m] = Math.subtractExact(balance.getValue(m), delta)
            }
        }
        val creditors = balance.filter { it.value > 0 }.map { it.key to it.value }.sortedByDescending { it.second }.toMutableList()
        val debtors = balance.filter { it.value < 0 }.map { it.key to -it.value }.sortedByDescending { it.second }.toMutableList()
        val out = mutableListOf<Transfer>()
        var i = 0; var j = 0
        val c = creditors.map { it.second }.toLongArray(); val d = debtors.map { it.second }.toLongArray()
        while (i < debtors.size && j < creditors.size) {
            val pay = minOf(d[i], c[j])
            if (pay > 0) out += Transfer(debtors[i].first, creditors[j].first, pay)
            d[i] -= pay; c[j] -= pay
            if (d[i] == 0L) i++
            if (c[j] == 0L) j++
        }
        return out
    }

    data class NoSpend(val totalDays: Int, val elapsedDays: Int, val noSpendDays: Int, val spentDays: List<LocalDate>)

    /** Days in [start]..[end] (up to today) with no expense at all. Transfers don't count as spending. */
    fun noSpend(txs: List<FinanceTransaction>, start: LocalDate, end: LocalDate, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): NoSpend {
        require(!end.isBefore(start))
        val last = minOf(end, today)
        val spent = txs.filter { it.type == TransactionType.EXPENSE }
            .map { Instant.ofEpochMilli(it.occurredAtEpochMs).atZone(zone).toLocalDate() }
            .filter { !it.isBefore(start) && !it.isAfter(last) }.toSortedSet().toList()
        val elapsed = if (last.isBefore(start)) 0 else (last.toEpochDay() - start.toEpochDay() + 1).toInt()
        return NoSpend((end.toEpochDay() - start.toEpochDay() + 1).toInt(), elapsed, elapsed - spent.size, spent)
    }
}

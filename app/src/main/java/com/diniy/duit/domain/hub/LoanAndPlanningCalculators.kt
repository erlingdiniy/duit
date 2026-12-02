package com.diniy.duit.domain.hub

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Loan, debt-payoff and planning calculators. Money is Long sen, rates are annual basis points.
 * BigDecimal is used only for the intermediate compound-interest maths; every result is rounded to the sen.
 */
object LoanCalculator {
    private val MC = MathContext(34)

    data class LoanResult(val monthlyPaymentSen: Long, val totalPaidSen: Long, val totalInterestSen: Long)

    /** Reducing-balance (housing, personal financing): P*r / (1 - (1+r)^-n). */
    fun reducingBalance(principalSen: Long, annualRateBps: Int, months: Int): LoanResult {
        require(principalSen >= 0 && annualRateBps >= 0 && months > 0)
        val payment = if (annualRateBps == 0) {
            divRound(principalSen, months.toLong()).let { if (it * months < principalSen) it + 1 else it }
        } else {
            val r = BigDecimal(annualRateBps).divide(BigDecimal(120_000), MC)
            val factor = BigDecimal.ONE.add(r).pow(months, MC)
            BigDecimal(principalSen).multiply(r).multiply(factor)
                .divide(factor.subtract(BigDecimal.ONE), MC)
                .setScale(0, RoundingMode.HALF_UP).toLong()
        }
        val total = payment * months
        return LoanResult(payment, total, (total - principalSen).coerceAtLeast(0))
    }

    /** Flat-rate hire purchase (Malaysian car loans): interest = P * rate * years. */
    fun flatRate(principalSen: Long, annualRateBps: Int, months: Int): LoanResult {
        require(principalSen >= 0 && annualRateBps >= 0 && months > 0)
        val interest = BigDecimal(principalSen).multiply(BigDecimal(annualRateBps)).multiply(BigDecimal(months))
            .divide(BigDecimal(120_000), 0, RoundingMode.HALF_UP).toLong()
        val total = principalSen + interest
        val monthly = BigDecimal(total).divide(BigDecimal(months), 0, RoundingMode.CEILING).toLong()
        return LoanResult(monthly, monthly * months, monthly * months - principalSen)
    }

    data class Row(val month: Int, val paymentSen: Long, val interestSen: Long, val principalSen: Long, val balanceSen: Long)

    /** Month-by-month reducing-balance schedule; the last payment absorbs rounding so the balance ends at 0. */
    fun schedule(principalSen: Long, annualRateBps: Int, months: Int): List<Row> {
        val payment = reducingBalance(principalSen, annualRateBps, months).monthlyPaymentSen
        var balance = principalSen
        return (1..months).map { m ->
            val interest = percentOf(balance, annualRateBps).let { divRound(it, 12) }
            val pay = if (m == months) balance + interest else minOf(payment, balance + interest)
            val principal = pay - interest
            balance -= principal
            Row(m, pay, interest, principal, balance)
        }
    }

    /**
     * Largest reducing-balance loan whose instalment fits: income * dsr - existing commitments.
     * Banks set their own DSR limits; 60-70% is a common range, so this stays an estimate.
     */
    fun affordability(monthlyNetIncomeSen: Long, existingCommitmentsSen: Long, dsrBps: Int, annualRateBps: Int, months: Int): Pair<Long, Long> {
        val maxInstalment = (percentOf(monthlyNetIncomeSen, dsrBps) - existingCommitmentsSen).coerceAtLeast(0)
        if (maxInstalment == 0L) return 0L to 0L
        val principal = if (annualRateBps == 0) maxInstalment * months else {
            val r = BigDecimal(annualRateBps).divide(BigDecimal(120_000), MC)
            val factor = BigDecimal.ONE.add(r).pow(months, MC)
            BigDecimal(maxInstalment).multiply(factor.subtract(BigDecimal.ONE))
                .divide(r.multiply(factor), MC).setScale(0, RoundingMode.DOWN).toLong()
        }
        return maxInstalment to principal
    }
}

/** PTPTN: ujrah (fee) charged yearly on the outstanding balance; paid down by a fixed monthly amount. */
object PtptnCalculator {
    data class Result(val months: Int?, val totalUjrahSen: Long)

    fun payoff(balanceSen: Long, ujrahBps: Int, monthlyPaymentSen: Long): Result {
        require(balanceSen >= 0 && ujrahBps >= 0 && monthlyPaymentSen >= 0)
        var bal = balanceSen
        var fees = 0L
        var month = 0
        while (bal > 0 && month < 600) {
            if (month % 12 == 0) { val fee = percentOf(bal, ujrahBps); bal += fee; fees += fee }
            bal -= minOf(monthlyPaymentSen, bal)
            month++
            if (monthlyPaymentSen == 0L) break
        }
        return Result(if (bal <= 0) month else null, fees)
    }
}

object DebtPayoffPlanner {
    enum class Strategy { SNOWBALL, AVALANCHE }

    data class Debt(val name: String, val balanceSen: Long, val annualRateBps: Int, val minimumPaymentSen: Long)
    data class Result(val months: Int, val totalInterestSen: Long, val payoffOrder: List<String>, val feasible: Boolean)

    const val MAX_MONTHS = 600

    /**
     * Monthly simulation: interest accrues, minimums are paid, then all spare budget goes to the target debt
     * (smallest balance for snowball, highest rate for avalanche). Infeasible when the budget can't beat interest.
     */
    fun plan(debts: List<Debt>, monthlyBudgetSen: Long, strategy: Strategy): Result {
        val balances = debts.map { it.balanceSen }.toLongArray()
        val order = mutableListOf<String>()
        var interestTotal = 0L
        var month = 0
        debts.forEachIndexed { i, d -> if (balances[i] <= 0) order += d.name }
        while (balances.any { it > 0 } && month < MAX_MONTHS) {
            month++
            debts.forEachIndexed { i, d ->
                if (balances[i] > 0) {
                    val interest = divRound(percentOf(balances[i], d.annualRateBps), 12)
                    balances[i] += interest
                    interestTotal += interest
                }
            }
            var budget = monthlyBudgetSen
            debts.forEachIndexed { i, d ->
                val pay = minOf(d.minimumPaymentSen, balances[i], budget)
                balances[i] -= pay
                budget -= pay
            }
            while (budget > 0) {
                val target = debts.indices.filter { balances[it] > 0 }.let { open ->
                    when (strategy) {
                        Strategy.SNOWBALL -> open.minByOrNull { balances[it] }
                        Strategy.AVALANCHE -> open.maxWithOrNull(compareBy<Int> { debts[it].annualRateBps }.thenBy { -balances[it] })
                    }
                } ?: break
                val pay = minOf(budget, balances[target])
                balances[target] -= pay
                budget -= pay
            }
            debts.forEachIndexed { i, d -> if (balances[i] <= 0 && d.name !in order) order += d.name }
        }
        val feasible = balances.all { it <= 0 }
        return Result(month, interestTotal, order, feasible)
    }
}

object PlanningCalculators {

    /** Emergency fund target and months to reach it at the given monthly saving (null if never). */
    data class EmergencyFund(val targetSen: Long, val gapSen: Long, val monthsToTarget: Int?)

    fun emergencyFund(monthlyEssentialsSen: Long, coverMonths: Int, currentSen: Long, monthlySavingSen: Long): EmergencyFund {
        require(coverMonths in 1..24)
        val target = monthlyEssentialsSen * coverMonths
        val gap = (target - currentSen).coerceAtLeast(0)
        val months = when {
            gap == 0L -> 0
            monthlySavingSen <= 0 -> null
            else -> ((gap + monthlySavingSen - 1) / monthlySavingSen).toInt()
        }
        return EmergencyFund(target, gap, months)
    }

    data class FreedomResult(val targetSen: Long, val monthsToTarget: Int?, val projectedAtTargetSen: Long)

    /**
     * Financial freedom number = annual expenses / safe withdrawal rate. Growth compounds monthly at
     * annual return / 12. A projection, not a promise: returns are assumptions the user enters.
     */
    fun financialFreedom(annualExpensesSen: Long, withdrawalRateBps: Int, currentSen: Long, monthlyContributionSen: Long, annualReturnBps: Int): FreedomResult {
        require(withdrawalRateBps > 0)
        val target = BigDecimal(annualExpensesSen).multiply(BigDecimal(10_000))
            .divide(BigDecimal(withdrawalRateBps), 0, RoundingMode.CEILING).toLong()
        var balance = currentSen
        var month = 0
        while (balance < target && month < 1_200) {
            balance += divRound(percentOf(balance, annualReturnBps), 12) + monthlyContributionSen
            month++
        }
        return FreedomResult(target, if (balance >= target) month else null, balance)
    }

    /** Monthly saving needed to reach [targetSen] in [months], rounded up to the sen. */
    fun monthlyToReach(targetSen: Long, currentSen: Long, months: Int): Long {
        require(months > 0)
        val gap = (targetSen - currentSen).coerceAtLeast(0)
        return (gap + months - 1) / months
    }

    /** Future value of a monthly contribution plan after [months]. */
    fun futureValue(currentSen: Long, monthlyContributionSen: Long, annualReturnBps: Int, months: Int): Long {
        var balance = currentSen
        repeat(months) { balance += divRound(percentOf(balance, annualReturnBps), 12) + monthlyContributionSen }
        return balance
    }
}

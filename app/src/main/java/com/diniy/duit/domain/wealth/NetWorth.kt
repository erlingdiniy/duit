package com.diniy.duit.domain.wealth

import com.diniy.duit.data.local.entity.AssetEntity
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.DebtRecord
import com.diniy.duit.domain.model.PayLaterPlan
import com.diniy.duit.domain.model.Wallet

enum class AssetType(val label: String, val group: String) {
    EPF("EPF / KWSP", "Retirement"),
    PRS("PRS", "Retirement"),
    ASB("ASB / ASM", "Malaysian savings"),
    TABUNG_HAJI("Tabung Haji", "Malaysian savings"),
    SSPN("SSPN", "Malaysian savings"),
    FIXED_DEPOSIT("Fixed deposit", "Malaysian savings"),
    STOCK("Stocks", "Investments"),
    ETF("ETF", "Investments"),
    UNIT_TRUST("Unit trust", "Investments"),
    GOLD("Gold", "Investments"),
    CRYPTO("Crypto", "Investments"),
    PROPERTY("Property", "Physical"),
    VEHICLE("Vehicle", "Physical"),
    OTHER("Other", "Other");

    companion object {
        fun from(name: String): AssetType = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

data class NetWorthSummary(
    /** Wallets that count toward Total Balance (not archived). */
    val cashSen: Long,
    val assetsSen: Long,
    /** Money other people owe the user. */
    val receivablesSen: Long,
    val liabilitiesSen: Long,
    val byGroupSen: Map<String, Long>,
    val unrealisedGainSen: Long
) {
    val totalAssetsSen: Long get() = cashSen + assetsSen + receivablesSen
    val netWorthSen: Long get() = totalAssetsSen - liabilitiesSen
}

/**
 * Wallet balances, manual assets and the existing debt / PayLater records are each counted exactly once:
 * assets never hold wallet money, and liabilities come only from what is still unpaid.
 */
object NetWorthCalculator {
    fun compute(
        wallets: List<Wallet>, assets: List<AssetEntity>, debts: List<DebtRecord>, payLater: List<PayLaterPlan>,
        creditCardOutstandingSen: Long = 0L, debtIdsReplacedByCards: Set<Long> = emptySet()
    ): NetWorthSummary {
        val cash = wallets.filter { !it.isArchived && it.isIncludedInTotalBalance }.sumOf { it.balanceSen }
        val active = assets.filter { !it.isArchived }
        // A debt that a credit card now tracks is counted once, through the card.
        val openDebts = debts.filter { !it.isArchived && it.id !in debtIdsReplacedByCards }
        val owe = openDebts.filter { it.direction == DebtDirection.I_OWE }.sumOf { (it.originalAmountSen - it.paidSen).coerceAtLeast(0) }
        val owed = openDebts.filter { it.direction == DebtDirection.OWED_TO_ME }.sumOf { (it.originalAmountSen - it.paidSen).coerceAtLeast(0) }
        val payLaterOwed = payLater.filter { !it.isArchived }
            .sumOf { (it.purchaseAmountSen + it.feeOrInterestSen - it.paidSen).coerceAtLeast(0) }
        return NetWorthSummary(
            cashSen = cash,
            assetsSen = active.sumOf { it.valueSen },
            receivablesSen = owed,
            liabilitiesSen = owe + payLaterOwed + creditCardOutstandingSen,
            byGroupSen = active.groupBy { AssetType.from(it.type).group }.mapValues { (_, v) -> v.sumOf { it.valueSen } },
            unrealisedGainSen = active.filter { it.investedSen != null }.sumOf { it.valueSen - it.investedSen!! }
        )
    }
}

/** Asset value over time from manual valuations: for each valuation day, the latest known value of every asset. */
object AssetHistory {
    fun series(valuations: List<com.diniy.duit.data.local.entity.AssetValuationEntity>, activeAssetIds: Set<Long>): List<Pair<Long, Long>> {
        val latest = mutableMapOf<Long, Long>()
        return valuations.filter { it.assetId in activeAssetIds }.sortedBy { it.epochDay }.groupBy { it.epochDay }.map { (day, vs) ->
            vs.forEach { latest[it.assetId] = it.valueSen }
            day to latest.values.sum()
        }
    }
}

/**
 * Investment returns from the user's own records. Money stays Long sen; only the rate solver uses Double
 * (a rate is not money). XIRR is null when it can't be solved (e.g. no money in, or fewer than 2 dated flows).
 */
object InvestmentReturns {
    data class Summary(val contributedSen: Long, val withdrawnSen: Long, val dividendsSen: Long, val valueSen: Long,
                       val gainSen: Long, val totalReturnBps: Int?, val xirrBps: Int?, val dividendsLast12mSen: Long, val yieldBps: Int?)

    fun summary(flows: List<com.diniy.duit.data.local.entity.AssetCashflowEntity>, valueSen: Long, todayEpochDay: Long): Summary {
        val c = flows.filter { it.kind == "CONTRIBUTION" }.sumOf { it.amountSen }
        val w = flows.filter { it.kind == "WITHDRAWAL" }.sumOf { it.amountSen }
        val d = flows.filter { it.kind == "DIVIDEND" }.sumOf { it.amountSen }
        val gain = valueSen + w + d - c
        val d12 = flows.filter { it.kind == "DIVIDEND" && it.epochDay in (todayEpochDay - 364)..todayEpochDay }.sumOf { it.amountSen }
        val dated = flows.map { it.epochDay to if (it.kind == "CONTRIBUTION") -it.amountSen else it.amountSen } + (todayEpochDay to valueSen)
        val totalReturnBps = if (c > 0) {
            java.math.BigDecimal(gain).multiply(java.math.BigDecimal(10_000))
                .divide(java.math.BigDecimal(c), 0, java.math.RoundingMode.DOWN)
                .toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        } else null
        val yieldBps = if (valueSen > 0) {
            java.math.BigDecimal(d12).multiply(java.math.BigDecimal(10_000))
                .divide(java.math.BigDecimal(valueSen), 0, java.math.RoundingMode.DOWN)
                .toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        } else null
        return Summary(c, w, d, valueSen, gain, totalReturnBps, xirrBps(dated), d12, yieldBps)
    }

    /** Annualised internal rate of return by bisection on the NPV (days / 365). */
    fun xirrBps(flows: List<Pair<Long, Long>>): Int? {
        if (flows.size < 2 || flows.none { it.second < 0 } || flows.none { it.second > 0 }) return null
        val t0 = flows.minOf { it.first }
        if (t0 == flows.maxOf { it.first }) return null
        fun npv(r: Double) = flows.sumOf { (day, sen) -> sen / Math.pow(1 + r, (day - t0) / 365.0) }
        var lo = -0.9999; var hi = 10.0
        if (npv(lo) * npv(hi) > 0) return null
        repeat(200) { val mid = (lo + hi) / 2; if (npv(lo) * npv(mid) <= 0) hi = mid else lo = mid }
        return Math.round((lo + hi) / 2 * 10_000).toInt()
    }
}

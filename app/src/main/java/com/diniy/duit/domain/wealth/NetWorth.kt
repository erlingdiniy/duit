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

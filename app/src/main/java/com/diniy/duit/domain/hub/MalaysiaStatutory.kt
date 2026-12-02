package com.diniy.duit.domain.hub

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Malaysian statutory estimates. Money is Long sen; rates are basis points (1% = 100 bps).
 * Every result is an ESTIMATE: KWSP/PERKESO publish banded tables and LHDN's MTD (PCB) formula
 * has more inputs than modelled here. Rules are versioned by effective year so later years can be added.
 */
object MalaysiaStatutory {

    /** Rule set label shown in the UI next to each estimate. */
    const val RULESET_LABEL = "YA 2025 tax · EPF 2025 · PERKESO from Oct 2024"

    // ---------- EPF / KWSP (Third Schedule approximation) ----------

    data class EpfResult(val employeeSen: Long, val employerSen: Long)

    /**
     * Employee 11%. Employer 13% for wages up to RM5,000, otherwise 12% (Malaysian employees under 60).
     * shortcut: wage is rounded up to the next RM20 band (<= RM5,000) or RM100 band (above) and each
     * share is rounded up to the next ringgit, which mirrors the Third Schedule but is not the table itself.
     */
    fun epf(monthlyWageSen: Long, employeeRateBps: Int = 1_100): EpfResult {
        require(monthlyWageSen >= 0) { "Wage cannot be negative" }
        if (monthlyWageSen == 0L) return EpfResult(0, 0)
        val bandSen = if (monthlyWageSen <= 500_000L) 2_000L else 10_000L
        val bandWage = ceilTo(monthlyWageSen, bandSen)
        val employerBps = if (monthlyWageSen <= 500_000L) 1_300 else 1_200
        return EpfResult(
            employeeSen = ceilTo(percentOf(bandWage, employeeRateBps), 100L),
            employerSen = ceilTo(percentOf(bandWage, employerBps), 100L)
        )
    }

    // ---------- SOCSO (Act 4) and EIS (Act 800) ----------

    data class PerkesoResult(
        val socsoEmployeeSen: Long,
        val socsoEmployerSen: Long,
        val eisEmployeeSen: Long,
        val eisEmployerSen: Long
    )

    /** PERKESO wage ceiling RM6,000 from 1 Oct 2024. */
    const val PERKESO_CEILING_SEN = 600_000L

    /**
     * Contributions use the RM100 wage band midpoint (e.g. RM5,900.01-6,000 -> RM5,950), capped at the ceiling band.
     * SOCSO employee 0.5%, employer 1.75% (first category, under 60); EIS 0.2% each side.
     * shortcut: PERKESO's printed table rounds some rows to 5 sen; upgrade to the full table if exact payslips are needed.
     */
    fun perkeso(monthlyWageSen: Long): PerkesoResult {
        require(monthlyWageSen >= 0) { "Wage cannot be negative" }
        if (monthlyWageSen == 0L) return PerkesoResult(0, 0, 0, 0)
        val capped = minOf(monthlyWageSen, PERKESO_CEILING_SEN)
        val assumed = ceilTo(capped, 10_000L) - 5_000L
        return PerkesoResult(
            socsoEmployeeSen = percentOf(assumed, 50),
            socsoEmployerSen = percentOf(assumed, 175),
            eisEmployeeSen = percentOf(assumed, 20),
            eisEmployerSen = percentOf(assumed, 20)
        )
    }

    // ---------- Income tax (resident individual, YA 2025) ----------

    /** Upper bound of each band in sen (null = no limit) and its rate in bps. */
    private val TAX_BANDS_YA2025: List<Pair<Long?, Int>> = listOf(
        500_000L to 0,
        2_000_000L to 100,
        3_500_000L to 300,
        5_000_000L to 600,
        7_000_000L to 1_100,
        10_000_000L to 1_900,
        40_000_000L to 2_500,
        60_000_000L to 2_600,
        200_000_000L to 2_800,
        null to 3_000
    )

    const val INDIVIDUAL_RELIEF_SEN = 900_000L
    const val EPF_RELIEF_CAP_SEN = 400_000L
    const val REBATE_SEN = 40_000L
    const val REBATE_THRESHOLD_SEN = 3_500_000L

    fun taxOnChargeableIncome(chargeableSen: Long): Long {
        require(chargeableSen >= 0)
        var remaining = chargeableSen
        var lower = 0L
        var tax = 0L
        for ((upper, bps) in TAX_BANDS_YA2025) {
            if (remaining <= 0L) break
            val width = if (upper == null) remaining else minOf(remaining, upper - lower)
            tax += percentOf(width, bps)
            remaining -= width
            if (upper != null) lower = upper
        }
        return tax
    }

    data class IncomeTaxResult(
        val chargeableIncomeSen: Long,
        val taxBeforeRebateSen: Long,
        val rebateSen: Long,
        val taxPayableSen: Long,
        val monthlyPcbEstimateSen: Long,
        val effectiveRateBps: Int
    )

    /**
     * Resident individual estimate: annual income minus RM9,000 individual relief, EPF relief (capped RM4,000)
     * and any other reliefs the user enters. RM400 rebate when chargeable income is RM35,000 or less.
     * Monthly PCB here is annual tax / 12, a simplification of LHDN's MTD formula.
     */
    fun incomeTax(annualIncomeSen: Long, annualEpfSen: Long = 0, otherReliefsSen: Long = 0): IncomeTaxResult {
        require(annualIncomeSen >= 0 && annualEpfSen >= 0 && otherReliefsSen >= 0)
        val reliefs = INDIVIDUAL_RELIEF_SEN + minOf(annualEpfSen, EPF_RELIEF_CAP_SEN) + otherReliefsSen
        val chargeable = (annualIncomeSen - reliefs).coerceAtLeast(0)
        val gross = taxOnChargeableIncome(chargeable)
        val rebate = if (chargeable <= REBATE_THRESHOLD_SEN) minOf(gross, REBATE_SEN) else 0L
        val payable = gross - rebate
        val effective = if (annualIncomeSen == 0L) 0 else
            BigDecimal(payable).multiply(BigDecimal(10_000)).divide(BigDecimal(annualIncomeSen), 0, RoundingMode.HALF_UP).toInt()
        return IncomeTaxResult(chargeable, gross, rebate, payable, divRound(payable, 12), effective)
    }

    // ---------- Salary (take-home) ----------

    data class SalaryResult(
        val grossSen: Long,
        val epf: EpfResult,
        val perkeso: PerkesoResult,
        val pcbSen: Long,
        val netSen: Long,
        val employerCostSen: Long
    )

    fun salary(monthlyGrossSen: Long, otherAnnualReliefsSen: Long = 0): SalaryResult {
        val epf = epf(monthlyGrossSen)
        val perkeso = perkeso(monthlyGrossSen)
        val tax = incomeTax(monthlyGrossSen * 12, epf.employeeSen * 12, otherAnnualReliefsSen)
        val net = monthlyGrossSen - epf.employeeSen - perkeso.socsoEmployeeSen - perkeso.eisEmployeeSen - tax.monthlyPcbEstimateSen
        val employerCost = monthlyGrossSen + epf.employerSen + perkeso.socsoEmployerSen + perkeso.eisEmployerSen
        return SalaryResult(monthlyGrossSen, epf, perkeso, tax.monthlyPcbEstimateSen, net, employerCost)
    }

    // ---------- Zakat ----------

    data class ZakatResult(val nisabSen: Long, val reachesNisab: Boolean, val zakatSen: Long)

    /**
     * Nisab = 85 g of gold at the price the user enters (state zakat bodies publish their own nisab).
     * Zakat = 2.5% of the zakatable amount once it reaches nisab.
     */
    fun zakat(zakatableSen: Long, goldPricePerGramSen: Long): ZakatResult {
        require(zakatableSen >= 0 && goldPricePerGramSen >= 0)
        val nisab = goldPricePerGramSen * 85
        val reaches = nisab > 0 && zakatableSen >= nisab
        return ZakatResult(nisab, reaches, if (reaches) percentOf(zakatableSen, 250) else 0L)
    }
}

/** amount * bps / 10_000, rounded half-up to the sen. */
internal fun percentOf(amountSen: Long, bps: Int): Long =
    BigDecimal(amountSen).multiply(BigDecimal(bps)).divide(BigDecimal(10_000), 0, RoundingMode.HALF_UP).toLong()

internal fun divRound(amountSen: Long, by: Long): Long =
    BigDecimal(amountSen).divide(BigDecimal(by), 0, RoundingMode.HALF_UP).toLong()

internal fun ceilTo(value: Long, step: Long): Long = ((value + step - 1) / step) * step

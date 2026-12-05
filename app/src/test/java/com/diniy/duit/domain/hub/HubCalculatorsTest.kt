package com.diniy.duit.domain.hub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HubCalculatorsTest {

    @Test fun incomeTaxBandsYa2025() {
        assertEquals(0L, MalaysiaStatutory.taxOnChargeableIncome(500_000))
        assertEquals(15_000L, MalaysiaStatutory.taxOnChargeableIncome(2_000_000))
        // RM2.5m: RM528,400 up to RM2m + 30% of RM500k
        assertEquals(67_840_000L, MalaysiaStatutory.taxOnChargeableIncome(250_000_000))
    }

    @Test fun incomeTaxWithReliefsAndRebate() {
        val mid = MalaysiaStatutory.incomeTax(6_000_000, annualEpfSen = 660_000)
        assertEquals(4_700_000L, mid.chargeableIncomeSen)
        assertEquals(132_000L, mid.taxPayableSen)
        assertEquals(0L, mid.rebateSen)
        assertEquals(11_000L, mid.monthlyPcbEstimateSen)

        val low = MalaysiaStatutory.incomeTax(3_900_000)
        assertEquals(3_000_000L, low.chargeableIncomeSen)
        assertEquals(40_000L, low.rebateSen)
        assertEquals(5_000L, low.taxPayableSen)

        assertEquals(0L, MalaysiaStatutory.incomeTax(1_000_000).taxPayableSen)
    }

    @Test fun epfBandsAndEmployerRate() {
        assertEquals(MalaysiaStatutory.EpfResult(33_000, 39_000), MalaysiaStatutory.epf(300_000))
        assertEquals(MalaysiaStatutory.EpfResult(33_300, 39_300), MalaysiaStatutory.epf(301_000))
        assertEquals(MalaysiaStatutory.EpfResult(66_000, 72_000), MalaysiaStatutory.epf(600_000))
        assertEquals(MalaysiaStatutory.EpfResult(0, 0), MalaysiaStatutory.epf(0))
    }

    @Test fun perkesoCappedAtCeiling() {
        val atCeiling = MalaysiaStatutory.perkeso(600_000)
        assertEquals(2_975L, atCeiling.socsoEmployeeSen)
        assertEquals(10_413L, atCeiling.socsoEmployerSen)
        assertEquals(1_190L, atCeiling.eisEmployeeSen)
        assertEquals(atCeiling, MalaysiaStatutory.perkeso(1_000_000))
    }

    @Test fun salaryNetAddsUp() {
        val s = MalaysiaStatutory.salary(500_000)
        assertEquals(
            s.grossSen - s.epf.employeeSen - s.perkeso.socsoEmployeeSen - s.perkeso.eisEmployeeSen - s.pcbSen,
            s.netSen
        )
        assertTrue(s.employerCostSen > s.grossSen)
    }

    @Test fun zakatNisab() {
        val z = MalaysiaStatutory.zakat(5_000_000, goldPricePerGramSen = 40_000)
        assertEquals(3_400_000L, z.nisabSen)
        assertEquals(125_000L, z.zakatSen)
        assertFalse(MalaysiaStatutory.zakat(3_000_000, 40_000).reachesNisab)
    }

    @Test fun reducingBalanceLoan() {
        val r = LoanCalculator.reducingBalance(10_000_000, 400, 360)
        assertEquals(47_742L, r.monthlyPaymentSen)
        val schedule = LoanCalculator.schedule(10_000_000, 400, 360)
        assertEquals(0L, schedule.last().balanceSen)
        assertEquals(10_000_000L, schedule.sumOf { it.principalSen })
        assertEquals(50_000L, LoanCalculator.reducingBalance(600_000, 0, 12).monthlyPaymentSen)
    }

    @Test fun flatRateHirePurchase() {
        val r = LoanCalculator.flatRate(5_000_000, 300, 108)
        assertEquals(58_797L, r.monthlyPaymentSen)
        assertTrue(r.totalPaidSen >= 6_350_000)
    }

    @Test fun affordabilityRoundTrips() {
        val (instalment, principal) = LoanCalculator.affordability(800_000, 100_000, 6_000, 400, 420)
        assertEquals(380_000L, instalment)
        assertTrue(LoanCalculator.reducingBalance(principal, 400, 420).monthlyPaymentSen <= instalment)
    }

    @Test fun avalancheNeverCostsMoreInterest() {
        val debts = listOf(
            DebtPayoffPlanner.Debt("Card", 500_000, 1_800, 15_000),
            DebtPayoffPlanner.Debt("PTPTN", 2_000_000, 100, 20_000),
            DebtPayoffPlanner.Debt("PayLater", 80_000, 0, 10_000)
        )
        val snow = DebtPayoffPlanner.plan(debts, 100_000, DebtPayoffPlanner.Strategy.SNOWBALL)
        val ava = DebtPayoffPlanner.plan(debts, 100_000, DebtPayoffPlanner.Strategy.AVALANCHE)
        assertTrue(snow.feasible && ava.feasible)
        assertEquals("PayLater", snow.payoffOrder.first())
        assertTrue(ava.totalInterestSen <= snow.totalInterestSen)
        assertFalse(DebtPayoffPlanner.plan(listOf(DebtPayoffPlanner.Debt("X", 10_000_000, 3_600, 100)), 100, DebtPayoffPlanner.Strategy.AVALANCHE).feasible)
    }

    @Test fun planningCalculators() {
        val ef = PlanningCalculators.emergencyFund(300_000, 6, 500_000, 50_000)
        assertEquals(1_800_000L, ef.targetSen)
        assertEquals(26, ef.monthsToTarget)
        assertNull(PlanningCalculators.emergencyFund(300_000, 6, 0, 0).monthsToTarget)

        val fi = PlanningCalculators.financialFreedom(4_800_000, 400, 0, 500_000, 0)
        assertEquals(120_000_000L, fi.targetSen)
        assertEquals(240, fi.monthsToTarget)
    }

    @Test fun monthlyToReachRoundsUp() {
        assertEquals(83_334L, PlanningCalculators.monthlyToReach(1_000_000, 0, 12))
        assertEquals(0L, PlanningCalculators.monthlyToReach(1_000, 5_000, 3))
    }

    @Test fun mtdMatchesComputerisedFormula() {
        // RM5,000 from January, EPF RM550: P = 4,450 + 4,686.36 x 11 - 9,000 = RM47,000 (EPF relief spread to RM4,000)
        val jan = MalaysiaStatutory.mtd(500_000, 55_000, monthsRemainingAfterThis = 11)
        assertTrue(kotlin.math.abs(jan.chargeableEstimateSen - 4_700_000L) <= 100)
        assertEquals(11_000L, jan.mtdSen)
        // December with RM1,210 already deducted: 1,320 - 1,210 = RM110 left
        val dec = MalaysiaStatutory.mtd(500_000, 0, 0, ytdGrossSen = 5_500_000, ytdEpfSen = 400_000, ytdMtdPaidSen = 121_000)
        assertEquals(11_000L, dec.mtdSen)
        // Low income: under RM10 is not deducted
        val low = MalaysiaStatutory.mtd(300_000, 33_000, 11)
        assertEquals(0L, low.mtdSen)
        // Category 2 pays less than Category 1 on the same pay
        assertTrue(MalaysiaStatutory.mtd(800_000, 88_000, 11, category = MalaysiaStatutory.MtdCategory.SPOUSE_NOT_WORKING).mtdSen <
            MalaysiaStatutory.mtd(800_000, 88_000, 11).mtdSen)
        assertEquals(0L, MalaysiaStatutory.mtd(800_000, 88_000, 11).mtdSen % 5)
    }

    @Test fun roadTaxAndPtptn() {
        assertEquals(9_000L, MalaysiaStatutory.roadTaxPeninsularSaloon(1_598))
        assertEquals(28_000L + 199 * 50, MalaysiaStatutory.roadTaxPeninsularSaloon(1_999))
        assertEquals(2_000L, MalaysiaStatutory.roadTaxPeninsularSaloon(998))
        val p = PtptnCalculator.payoff(1_200_000, 100, 20_000)
        assertTrue(p.months!! in 60..63)
        assertTrue(p.totalUjrahSen > 0)
        assertNull(PtptnCalculator.payoff(1_000, 100, 0).months)
        // Quick 1-month settlement should not incur phantom month-0 annual ujrah.
        val oneMonth = PtptnCalculator.payoff(20_000L, 100, 20_000L)
        assertEquals(1, oneMonth.months)
        assertEquals(0L, oneMonth.totalUjrahSen)

        // Large inputs saturate instead of overflowing Long negative.
        assertEquals(Long.MAX_VALUE, MalaysiaStatutory.zakat(Long.MAX_VALUE, Long.MAX_VALUE / 10L).nisabSen)
        assertEquals(Long.MAX_VALUE, PlanningCalculators.emergencyFund(Long.MAX_VALUE / 2L, 6, 0L, 1_000_000L).targetSen)
    }
}

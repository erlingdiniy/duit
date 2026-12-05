package com.diniy.duit.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetCalculator503020Test {

    @Test
    fun splitUsesExactLongSenAndPreservesSum() {
        val exact = BudgetCalculator.compute503020SplitSen(500_000L) // RM 5,000.00
        assertEquals(250_000L, exact.needsSen)
        assertEquals(150_000L, exact.wantsSen)
        assertEquals(100_000L, exact.savingsSen)
        assertEquals(exact.monthlyIncomeSen, exact.needsSen + exact.wantsSen + exact.savingsSen)

        // Odd sen amount: remainder flows cleanly to savings so sum still equals monthlyIncomeSen
        val odd = BudgetCalculator.compute503020SplitSen(123_457L)
        assertEquals(odd.monthlyIncomeSen, odd.needsSen + odd.wantsSen + odd.savingsSen)

        // Negative input clamps safely to 0
        val negative = BudgetCalculator.compute503020SplitSen(-500L)
        assertEquals(0L, negative.monthlyIncomeSen)
        assertEquals(0L, negative.needsSen)
        assertEquals(0L, negative.wantsSen)
        assertEquals(0L, negative.savingsSen)
    }
}

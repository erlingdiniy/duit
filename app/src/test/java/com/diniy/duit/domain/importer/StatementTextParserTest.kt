package com.diniy.duit.domain.importer

import org.junit.Assert.assertEquals
import org.junit.Test

class StatementTextParserTest {
    @Test fun usesRunningBalanceThenMarkersAndLeavesUnclearBlank() {
        val text = """
            ACCOUNT STATEMENT (synthetic sample)
            Date        Description                 Amount        Balance
            BALANCE B/F                                            1,000.00
            02/11/2026  GRAB KUALA LUMPUR            12.50          987.50
            03/11/2026  SALARY NOV                3,000.00        3,987.50
            04/11/2026  TNB BILL                    150.00 DR
            05 Nov      DUITNOW FROM ALI             50.00 CR
            06/11/2026  ADJUSTMENT                    9.99
        """.trimIndent()
        val rows = StatementTextParser.rows(text, 2026)
        assertEquals(listOf("Date", "Description", "Amount"), rows[0])
        assertEquals(listOf("02/11/2026", "GRAB KUALA LUMPUR", "-12.50"), rows[1])
        assertEquals("3000.00", rows[2][2])
        assertEquals("-150.00", rows[3][2])
        assertEquals("50.00", rows[4][2])
        assertEquals("", rows[5][2])
        // Feeds straight into the CSV preview.
        val preview = CsvImport.buildPreview(rows, CsvImport.guessMapping(rows[0]), true, emptyList(), 1, java.time.ZoneOffset.UTC)
        assertEquals(listOf(CsvImport.Status.OK, CsvImport.Status.OK, CsvImport.Status.OK, CsvImport.Status.OK, CsvImport.Status.INVALID), preview.map { it.status })
        assertEquals(java.time.LocalDate.of(2026, 11, 5), preview[3].date)
    }

    @Test fun newestFirstStatementUsesChronologicalRunningBalanceSigns() {
        val text = """
            03/11/2026  SALARY NOV                3,000.00        3,987.50
            02/11/2026  GRAB KUALA LUMPUR            12.50          987.50
            BALANCE B/F                                            1,000.00
        """.trimIndent()
        val rows = StatementTextParser.rows(text, 2026)
        assertEquals(listOf("03/11/2026", "SALARY NOV", "3000.00"), rows[1])
        assertEquals(listOf("02/11/2026", "GRAB KUALA LUMPUR", "-12.50"), rows[2])
    }
}

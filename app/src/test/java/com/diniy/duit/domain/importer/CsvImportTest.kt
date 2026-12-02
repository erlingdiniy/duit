package com.diniy.duit.domain.importer

import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CsvImportTest {
    private val csv = "﻿Date,Description,Debit,Credit,Balance\r\n" +
        "02/11/2026,\"GRAB, KL\",12.50,,987.50\r\n" +
        "03/11/2026,SALARY NOV,,\"3,000.00\",3987.50\r\n" +
        "04/11/2026,Mystery,,,3987.50\r\n" +
        "bad-date,Coffee,5.00,,3982.50\r\n" +
        "05/11/2026,ZUS,15.90,,3966.60\r\n"

    @Test fun parsesQuotesAndAmounts() {
        val rows = CsvImport.parse(csv)
        assertEquals(6, rows.size)
        assertEquals("GRAB, KL", rows[1][1])
        assertEquals(-1_250L, CsvImport.parseAmount("12.50 DR"))
        assertEquals(-1_250L, CsvImport.parseAmount("(12.50)"))
        assertEquals(300_000L, CsvImport.parseAmount("RM 3,000.00"))
        assertNull(CsvImport.parseAmount("abc"))
        assertEquals(LocalDate.of(2026, 11, 2), CsvImport.parseDate("2 Nov 2026"))
        assertEquals(LocalDate.of(2026, 11, 2), CsvImport.parseDate("2026-11-02"))
    }

    @Test fun previewMarksInvalidAndDuplicates() {
        val rows = CsvImport.parse(csv)
        val mapping = CsvImport.guessMapping(rows.first())
        assertEquals(CsvImport.Mapping(0, 1, -1, 2, 3), mapping)
        val zone = ZoneOffset.ofHours(8)
        val existingAt = CsvImport.occurredAt(LocalDate.of(2026, 11, 5), zone)
        val existing = listOf(FinanceTransaction(9, 1, null, TransactionType.EXPENSE, 1_590, "Food", "ZUS", "", null, existingAt, existingAt))
        val preview = CsvImport.buildPreview(rows, mapping, true, existing, walletId = 1, zone = zone)
        assertEquals(listOf(CsvImport.Status.OK, CsvImport.Status.OK, CsvImport.Status.INVALID, CsvImport.Status.INVALID, CsvImport.Status.DUPLICATE), preview.map { it.status })
        assertEquals(TransactionType.EXPENSE, preview[0].type)
        assertEquals(TransactionType.INCOME, preview[1].type)
        assertEquals(300_000L, preview[1].amountSen)
        // Same file again gives the same keys, so a second import is idempotent.
        assertEquals(preview.map { it.key }, CsvImport.buildPreview(rows, mapping, true, existing, 1, zone).map { it.key })
    }
}

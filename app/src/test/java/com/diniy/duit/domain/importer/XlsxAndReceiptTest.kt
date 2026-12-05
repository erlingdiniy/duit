package com.diniy.duit.domain.importer

import com.diniy.duit.core.export.ReportDoc
import com.diniy.duit.core.export.ReportFiles
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XlsxAndReceiptTest {
    private fun xlsx(sheet: String, shared: String?): ByteArray = ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { z ->
            fun put(n: String, t: String) { z.putNextEntry(ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() }
            put("xl/workbook.xml", "<workbook/>")
            shared?.let { put("xl/sharedStrings.xml", it) }
            put("xl/worksheets/sheet1.xml", sheet)
        }
    }.toByteArray()

    @Test fun readsSharedStringsNumbersAndExcelDates() {
        val shared = """<sst><si><t>Date</t></si><si><t>Description</t></si><si><t>Amount</t></si><si><r><t>GRAB</t></r><r><t> KL</t></r></si></sst>"""
        val sheet = """<worksheet><sheetData>
            <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="s"><v>2</v></c></row>
            <row r="2"><c r="A2"><v>46358</v></c><c r="B2" t="s"><v>3</v></c><c r="C2"><v>-12.5</v></c></row>
            <row r="3"><c r="A3" t="inlineStr"><is><t>03/11/2026</t></is></c><c r="C3"><v>3000</v></c></row>
        </sheetData></worksheet>"""
        val rows = XlsxReader.read(xlsx(sheet, shared))
        assertEquals(listOf("Date", "Description", "Amount"), rows[0])
        assertEquals("GRAB KL", rows[1][1])
        assertEquals("", rows[2][1])
        assertEquals(LocalDate.of(2026, 12, 2), CsvImport.parseDate(rows[1][0]))
        assertEquals(-1_250L, CsvImport.parseAmount(rows[1][2]))
        val m = CsvImport.guessMapping(rows[0])
        assertEquals(2, m.amountCol)
    }

    @Test fun ourOwnExcelExportReadsBack() {
        val out = ByteArrayOutputStream()
        ReportFiles.writeXlsx(ReportDoc("T", emptyList(), listOf("S" to listOf("a" to "RM 1.00"))), out)
        assertEquals(listOf("T", ""), XlsxReader.read(out.toByteArray()).first())
    }

    @Test fun receiptTextParsing() {
        val text = """
            TAX INVOICE
            KEDAI RUNCIT ALI SDN BHD
            Reg No. 123456-X
            Jalan Ipoh, KL
            Date: 02/12/2026 14:31
            Milo 1kg        25.90
            Roti            3.50
            SUBTOTAL        29.40
            SST 6%           1.76
            Rounding        -0.01
            TOTAL       RM 31.15
            CASH            50.00
            CHANGE          18.85
        """.trimIndent()
        val r = ReceiptTextParser.parse(text)
        assertEquals("KEDAI RUNCIT ALI SDN BHD", r.merchant)
        assertEquals(3_115L, r.totalSen)
        assertEquals(LocalDate.of(2026, 12, 2), r.date)
        assertEquals(100, r.confidence)
        assertNull(ReceiptTextParser.parse("blurry\n???").totalSen)
    }

    @Test fun skipsExtremeColumnReferencesWithoutOom() {
        val shared = """<sst><si><t>Date</t></si><si><t>Amount</t></si></sst>"""
        val sheet = """<worksheet><sheetData>
            <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="ZZZZZZ1"><v>ignored</v></c></row>
            <row r="2"><c r="A2" t="inlineStr"><is><t>03/11/2026</t></is></c><c r="B2"><v>12.50</v></c></row>
        </sheetData></worksheet>"""
        val rows = XlsxReader.read(xlsx(sheet, shared))
        assertEquals(listOf("Date", "Amount"), rows[0])
        assertEquals(listOf("03/11/2026", "12.50"), rows[1])
    }
}

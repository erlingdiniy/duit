package com.diniy.duit.core.export

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportFilesTest {
    @Test fun xlsxHasWorkbookSheetsAndNumericAmounts() {
        val out = ByteArrayOutputStream()
        ReportFiles.writeXlsx(ReportDoc("Report <A&B>", listOf("Dec 2026"), listOf("P&L" to listOf("Revenue" to "RM 1,250.50", "Loss" to "-RM 12.00", "Note" to "n/a"))), out)
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { z ->
            while (true) { val e = z.nextEntry ?: break; entries[e.name] = z.readBytes().toString(Charsets.UTF_8) }
        }
        assertTrue(entries.keys.containsAll(listOf("[Content_Types].xml", "xl/workbook.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml")))
        val sheet2 = entries.getValue("xl/worksheets/sheet2.xml")
        assertTrue(sheet2.contains("<v>1250.50</v>"))
        assertTrue(sheet2.contains("<v>-12.00</v>"))
        assertTrue(entries.getValue("xl/worksheets/sheet1.xml").contains("Report &lt;A&amp;B&gt;"))
        assertTrue(entries.getValue("xl/workbook.xml").contains("name=\"P&amp;L\""))
    }
}

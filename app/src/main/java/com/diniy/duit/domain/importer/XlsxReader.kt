package com.diniy.duit.domain.importer

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Reads the first worksheet of an .xlsx file into rows of strings (no third-party library).
 * Shared strings, inline strings and numbers are supported; dates stored as Excel serial numbers are left
 * as numbers and converted by [CsvImport.parseDate].
 */
object XlsxReader {
    private const val MAX_PART_BYTES = 20 * 1024 * 1024

    fun isXlsx(bytes: ByteArray) = bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()

    fun read(bytes: ByteArray): List<List<String>> {
        val parts = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (e.name == "xl/sharedStrings.xml" || e.name == "xl/workbook.xml" || e.name.startsWith("xl/worksheets/sheet")) {
                    val data = zip.readBytes()
                    require(data.size <= MAX_PART_BYTES) { "Spreadsheet is too large" }
                    parts[e.name] = data
                }
            }
        }
        val sheetName = parts.keys.filter { it.startsWith("xl/worksheets/sheet") }.minByOrNull { it.filter(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE }
            ?: throw IllegalArgumentException("No worksheet found")
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            // No external entities: the file is untrusted input.
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            isExpandEntityReferences = false
        }
        fun doc(b: ByteArray) = factory.newDocumentBuilder().parse(ByteArrayInputStream(b)).documentElement
        val shared = parts["xl/sharedStrings.xml"]?.let { b ->
            val si = doc(b).getElementsByTagName("si")
            (0 until si.length).map { i -> (si.item(i) as Element).getElementsByTagName("t").let { t -> (0 until t.length).joinToString("") { t.item(it).textContent } } }
        } ?: emptyList()
        val rows = doc(parts.getValue(sheetName)).getElementsByTagName("row")
        return (0 until rows.length).map { r ->
            val cells = (rows.item(r) as Element).getElementsByTagName("c")
            val out = sortedMapOf<Int, String>()
            for (i in 0 until cells.length) {
                val c = cells.item(i) as Element
                val col = c.getAttribute("r").takeWhile { it.isLetter() }.fold(0) { acc, ch -> acc * 26 + (ch.uppercaseChar() - 'A' + 1) } - 1
                val v = c.getElementsByTagName("v").item(0)?.textContent
                val text = when (c.getAttribute("t")) {
                    "s" -> v?.toIntOrNull()?.let { shared.getOrNull(it) }
                    "inlineStr" -> c.getElementsByTagName("t").item(0)?.textContent
                    else -> v
                }.orEmpty()
                out[if (col >= 0) col else i] = text.trim()
            }
            val width = (out.keys.maxOrNull() ?: -1) + 1
            List(width) { out[it].orEmpty() }
        }.filter { row -> row.any { it.isNotEmpty() } }
    }
}

/** Pulls merchant, total and date out of OCR text. Results always go to a review form; nothing is saved silently. */
object ReceiptTextParser {
    data class Result(val merchant: String, val totalSen: Long?, val date: java.time.LocalDate?, val confidence: Int)

    private val amount = Regex("""(?:RM|MYR)?\s?(\d{1,3}(?:,\d{3})*\.\d{2}|\d+\.\d{2})""", RegexOption.IGNORE_CASE)
    private val totalLine = Regex("""(?i)\b(grand total|total due|amount due|net total|total|jumlah besar|jumlah|amaun)\b""")
    private val notTotal = Regex("""(?i)\b(sub ?total|subtotal|total qty|total items|item count|rounding|change|baki|cash|tunai|tendered|discount)\b""")
    private val skipMerchant = Regex("""(?i)(receipt|resit|tax invoice|invoice|tel|fax|gst|sst|reg|no\.|www|http|@|^\d|address|jalan|lot )""")
    private val dateRx = Regex("""\b(\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4}|\d{4}-\d{1,2}-\d{1,2}|\d{1,2}\s+[A-Za-z]{3}\s+\d{2,4})\b""")

    fun parse(text: String): Result {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val merchant = lines.take(6).firstOrNull { l -> l.count { it.isLetter() } >= 3 && !skipMerchant.containsMatchIn(l) }.orEmpty().take(60)
        fun amountsIn(l: String) = amount.findAll(l).mapNotNull { com.diniy.duit.core.currency.MyrFormatter.parseToSen(it.groupValues[1]) }.toList()
        val totalCandidates = lines.withIndex().filter { (_, l) -> totalLine.containsMatchIn(l) && !notTotal.containsMatchIn(l) }
            .mapNotNull { (i, l) -> (amountsIn(l).lastOrNull() ?: lines.getOrNull(i + 1)?.let { amountsIn(it).lastOrNull() }) }
        val total = totalCandidates.lastOrNull()
        val date = dateRx.findAll(text).mapNotNull { CsvImport.parseDate(it.value) }.firstOrNull()
        var conf = 20
        if (merchant.isNotEmpty()) conf += 20
        if (total != null) conf += 40
        if (date != null) conf += 20
        return Result(merchant, total, date, conf)
    }
}

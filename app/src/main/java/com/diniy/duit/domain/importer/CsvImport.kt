package com.diniy.duit.domain.importer

import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

/**
 * Bank-statement CSV import. Nothing is written until the user confirms the preview; rows that are unclear are
 * marked INVALID with a reason and never imported, and rows matching an existing transaction are marked DUPLICATE.
 */
object CsvImport {

    /** RFC 4180-ish parser: quoted fields, escaped quotes, commas or semicolons, CRLF. */
    fun parse(text: String): List<List<String>> {
        val delimiter = if (text.lineSequence().firstOrNull()?.count { it == ';' } ?: 0 > (text.lineSequence().firstOrNull()?.count { it == ',' } ?: 0)) ';' else ','
        val rows = mutableListOf<List<String>>()
        var field = StringBuilder()
        var row = mutableListOf<String>()
        var inQuotes = false
        var i = 0
        val s = text.removePrefix("﻿")
        while (i < s.length) {
            val ch = s[i]
            when {
                inQuotes && ch == '"' && i + 1 < s.length && s[i + 1] == '"' -> { field.append('"'); i++ }
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == delimiter -> { row.add(field.toString().trim()); field = StringBuilder() }
                !inQuotes && (ch == '\n' || ch == '\r') -> {
                    if (ch == '\r' && i + 1 < s.length && s[i + 1] == '\n') i++
                    row.add(field.toString().trim()); field = StringBuilder()
                    if (row.any { it.isNotEmpty() }) rows.add(row)
                    row = mutableListOf()
                }
                else -> field.append(ch)
            }
            i++
        }
        row.add(field.toString().trim())
        if (row.any { it.isNotEmpty() }) rows.add(row)
        return rows
    }

    data class Mapping(
        val dateCol: Int,
        val descriptionCol: Int,
        /** Single signed amount column (negative = expense), or -1 when debit/credit columns are used. */
        val amountCol: Int = -1,
        val debitCol: Int = -1,
        val creditCol: Int = -1
    ) {
        val isValid: Boolean get() = dateCol >= 0 && descriptionCol >= 0 && (amountCol >= 0 || debitCol >= 0 || creditCol >= 0)
    }

    /** Guesses columns from header names (English and Malay). */
    fun guessMapping(header: List<String>): Mapping {
        fun find(vararg keys: String) = header.indexOfFirst { h -> keys.any { h.lowercase().contains(it) } }
        return Mapping(
            dateCol = find("date", "tarikh"),
            descriptionCol = find("description", "details", "keterangan", "transaction", "narration", "merchant", "butiran"),
            amountCol = find("amount", "amaun", "jumlah"),
            debitCol = find("debit", "withdrawal", "pengeluaran", "money out"),
            creditCol = find("credit", "deposit", "kredit", "money in")
        ).let { if (it.amountCol >= 0 && (it.debitCol >= 0 || it.creditCol >= 0)) it.copy(amountCol = -1) else it }
    }

    private val dateFormats: List<DateTimeFormatter> = listOf(
        "d/M/yyyy", "d-M-yyyy", "yyyy-M-d", "d.M.yyyy", "d MMM yyyy", "d-MMM-yyyy", "d MMM yy", "d/M/yy", "yyyy/M/d"
    ).map { DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it).toFormatter(Locale.ENGLISH) }

    fun parseDate(raw: String): LocalDate? {
        // Excel stores dates as serial day numbers (1 = 1900-01-01, with the 1900 leap-year quirk).
        raw.trim().toDoubleOrNull()?.takeIf { it in 20_000.0..80_000.0 }?.let { return LocalDate.of(1899, 12, 30).plusDays(it.toLong()) }
        val v = raw.trim().substringBefore(' ').takeIf { !raw.trim().contains(Regex("[A-Za-z]")) } ?: raw.trim()
        for (f in dateFormats) runCatching { return LocalDate.parse(v, f) }
        return null
    }

    /** Signed sen: "1,234.50", "-12.00", "(12.00)", "RM 12.00 DR", "12.00 CR". Returns null when unclear. */
    fun parseAmount(raw: String): Long? {
        var v = raw.trim().uppercase().replace("MYR", "").replace("RM", "").replace(" ", "")
        if (v.isEmpty()) return null
        var negative = false
        if (v.startsWith("(") && v.endsWith(")")) { negative = true; v = v.substring(1, v.length - 1) }
        if (v.endsWith("DR")) { negative = true; v = v.removeSuffix("DR") }
        if (v.endsWith("CR")) v = v.removeSuffix("CR")
        if (v.startsWith("-")) { negative = !negative; v = v.substring(1) }
        if (v.startsWith("+")) v = v.substring(1)
        if (v.endsWith("-")) { negative = !negative; v = v.dropLast(1) }
        val sen = MyrFormatter.parseToSen(v) ?: return null
        return if (negative) -sen else sen
    }

    enum class Status { OK, DUPLICATE, INVALID }

    data class Row(
        val index: Int,
        val date: LocalDate?,
        val description: String,
        val type: TransactionType?,
        val amountSen: Long,
        val status: Status,
        val reason: String,
        /** Stable key so importing the same file twice never creates the same transaction twice. */
        val key: String
    )

    fun buildPreview(rows: List<List<String>>, mapping: Mapping, hasHeader: Boolean, existing: List<FinanceTransaction>, walletId: Long, zone: ZoneId): List<Row> {
        val existingKeys = existing.filter { it.walletId == walletId && it.type != TransactionType.TRANSFER }
            .map { Triple(it.type, it.amountSen, Instant.ofEpochMilli(it.occurredAtEpochMs).atZone(zone).toLocalDate()) }.toSet()
        val body = if (hasHeader) rows.drop(1) else rows
        val seen = mutableSetOf<String>()
        return body.mapIndexed { i, cells ->
            fun cell(c: Int) = cells.getOrNull(c)?.trim().orEmpty()
            val date = parseDate(cell(mapping.dateCol))
            val desc = cell(mapping.descriptionCol).take(80)
            val signed: Long? = when {
                mapping.amountCol >= 0 -> parseAmount(cell(mapping.amountCol))
                else -> {
                    val debit = cell(mapping.debitCol).takeIf { it.isNotBlank() }?.let { parseAmount(it)?.let { a -> -kotlin.math.abs(a) } }
                    val credit = cell(mapping.creditCol).takeIf { it.isNotBlank() }?.let { parseAmount(it)?.let { a -> kotlin.math.abs(a) } }
                    when {
                        debit != null && debit != 0L && (credit == null || credit == 0L) -> debit
                        credit != null && credit != 0L && (debit == null || debit == 0L) -> credit
                        else -> null
                    }
                }
            }
            // shortcut: identical rows in one file count as duplicates; bank CSVs usually differ by running balance.
            val key = sha("$walletId|${cells.joinToString("\u001F")}")
            val type = signed?.let { if (it < 0) TransactionType.EXPENSE else TransactionType.INCOME }
            val amount = signed?.let { kotlin.math.abs(it) } ?: 0L
            val (status, reason) = when {
                date == null -> Status.INVALID to "Date not recognised"
                signed == null || amount == 0L -> Status.INVALID to "Amount not clear"
                desc.isBlank() -> Status.INVALID to "No description"
                !seen.add(key) -> Status.DUPLICATE to "Same row appears twice in this file"
                Triple(type, amount, date) in existingKeys -> Status.DUPLICATE to "Matches a transaction already in this wallet"
                else -> Status.OK to ""
            }
            Row(i + 1, date, desc, type, amount, status, reason, key)
        }
    }

    /** Noon local time, so the stored date never shifts across midnight in any timezone. */
    fun occurredAt(date: LocalDate, zone: ZoneId): Long = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(32)
}

package com.diniy.duit.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Record-level three-way merge of two ledgers that share sync ids (schema v19), against the base both last agreed on
 * (the sync file this device last wrote or read).
 *
 * Per record (matched by syncId) and per column:
 * - changed on one side only -> that side wins;
 * - changed on both -> running totals ([COUNTERS]) add both deltas (local + remote - base) so two devices' spending
 *   on one wallet is never lost; timestamps take the later value; anything else is last-writer-wins by the record's
 *   updatedAtMs and is listed as a conflict;
 * - deleted on one side and untouched on the other -> deleted; deleted on one side but edited on the other -> kept
 *   (data is never dropped silently) and listed.
 * References between rows are compared and re-linked through sync ids, never raw local ids.
 */
object RecordMerge {

    /** Parent-before-child order (same as restore); undeclared nullable references are re-linked in a second pass. */
    val ORDER = listOf(
        "wallets", "categories", "salary_cycles", "commission_sources", "savings_goals", "commitments", "paylater_plans",
        "debts", "commissions", "budgets", "transactions", "savings_wallet_allocations", "savings_movements",
        "obligation_payments", "commission_payments", "commission_rule_versions", "daily_sales_records", "money_reminders",
        "savings_challenges", "challenge_skipped_slots", "challenge_stickers", "receipts", "earned_milestones",
        "tax_relief_entries", "assets", "asset_valuations", "automation_inbox", "automation_rules", "biz_spaces",
        "biz_parties", "biz_items", "biz_documents", "biz_lines", "biz_entries", "life_items", "life_entries", "cards",
        "card_entries", "asset_cashflows"
    )

    private const val OBLIGATION = "<obligation>"

    /** column -> parent table, for every column holding another row's local id (declared FK or not). */
    val REFS: Map<String, Map<String, String>> = mapOf(
        "transactions" to mapOf("walletId" to "wallets", "targetWalletId" to "wallets", "commitmentId" to "commitments", "categoryId" to "categories"),
        "salary_cycles" to mapOf("salaryTransactionId" to "transactions"),
        "commitments" to mapOf("walletId" to "wallets", "salaryCycleId" to "salary_cycles", "categoryId" to "categories"),
        "commissions" to mapOf("linkedTransactionId" to "transactions", "sourceId" to "commission_sources"),
        "commission_payments" to mapOf("commissionId" to "commissions", "sourceId" to "commission_sources", "walletId" to "wallets", "linkedTransactionId" to "transactions"),
        "savings_wallet_allocations" to mapOf("goalId" to "savings_goals", "walletId" to "wallets"),
        "savings_movements" to mapOf("goalId" to "savings_goals", "sourceWalletId" to "wallets", "targetWalletId" to "wallets", "relatedGoalId" to "savings_goals", "linkedTransactionId" to "transactions"),
        "budgets" to mapOf("categoryId" to "categories", "salaryCycleId" to "salary_cycles"),
        "obligation_payments" to mapOf("obligationId" to OBLIGATION, "walletId" to "wallets", "linkedTransactionId" to "transactions"),
        "savings_challenges" to mapOf("goalId" to "savings_goals"),
        "challenge_skipped_slots" to mapOf("challengeId" to "savings_challenges"),
        "challenge_stickers" to mapOf("challengeId" to "savings_challenges"),
        "receipts" to mapOf("transactionId" to "transactions"),
        "tax_relief_entries" to mapOf("receiptId" to "receipts"),
        "asset_valuations" to mapOf("assetId" to "assets"),
        "automation_inbox" to mapOf("suggestedCategoryId" to "categories", "suggestedWalletId" to "wallets", "transactionId" to "transactions", "cardId" to "cards"),
        "automation_rules" to mapOf("categoryId" to "categories", "walletId" to "wallets"),
        "biz_parties" to mapOf("spaceId" to "biz_spaces"),
        "biz_items" to mapOf("spaceId" to "biz_spaces"),
        "biz_documents" to mapOf("partyId" to "biz_parties", "spaceId" to "biz_spaces"),
        "biz_lines" to mapOf("documentId" to "biz_documents", "itemId" to "biz_items"),
        "biz_entries" to mapOf("documentId" to "biz_documents", "spaceId" to "biz_spaces"),
        "life_entries" to mapOf("itemId" to "life_items"),
        "cards" to mapOf("walletId" to "wallets", "linkedDebtId" to "debts"),
        "card_entries" to mapOf("cardId" to "cards", "transactionId" to "transactions"),
        "asset_cashflows" to mapOf("assetId" to "assets")
    )

    /** Running totals that the app adjusts by deltas: concurrent changes add up instead of overwriting. */
    val COUNTERS: Map<String, Set<String>> = mapOf(
        "wallets" to setOf("balanceSen"),
        "commitments" to setOf("paidSen"),
        "paylater_plans" to setOf("paidSen"),
        "debts" to setOf("paidSen"),
        "savings_wallet_allocations" to setOf("allocatedSen"),
        "biz_items" to setOf("stockMilli"),
        "biz_documents" to setOf("paidSen")
    )

    /** Bookkeeping timestamps: the later one wins without being reported as a conflict. */
    private val LATEST = setOf("updatedAtEpochMs")

    private val LABEL_COLUMNS = listOf("name", "title", "label", "merchant", "matchText", "milestoneKey")

    // ---------- reading ----------

    private data class Rec(val table: String, val rowId: Long, val syncId: String, val updatedAtMs: Long, val deleted: Boolean)
    private class Row(val rowId: Long, val values: Map<String, Any?>)

    private class Side(db: SupportSQLiteDatabase) {
        val byRow = HashMap<Pair<String, Long>, Rec>()
        val bySync = HashMap<String, Rec>()
        val rows = HashMap<String, Map<String, Row>>() // table -> syncId -> row

        init {
            db.query("SELECT tableName, rowId, syncId, updatedAtMs, deleted FROM sync_records").use { c ->
                while (c.moveToNext()) {
                    val r = Rec(c.getString(0), c.getLong(1), c.getString(2), c.getLong(3), c.getInt(4) != 0)
                    byRow[r.table to r.rowId] = r; bySync[r.syncId] = r
                }
            }
            ORDER.forEach { t ->
                val out = HashMap<String, Row>()
                db.query("SELECT rowid AS __rid, * FROM `$t`").use { c ->
                    while (c.moveToNext()) {
                        val rowId = c.getLong(0)
                        val values = LinkedHashMap<String, Any?>()
                        for (i in 1 until c.columnCount) values[c.getColumnName(i)] = read(c, i)
                        val raw = values
                        // Rows without a sync id (shouldn't happen with triggers) are invisible to the merge.
                        val rec = byRow[t to rowId] ?: continue
                        out[rec.syncId] = Row(rowId, translate(t, raw))
                    }
                }
                rows[t] = out
            }
        }

        private fun translate(table: String, values: Map<String, Any?>): Map<String, Any?> {
            val refs = REFS[table].orEmpty()
            return values.filterKeys { !(it == "id" && table in AUTO_ID) }.mapValues { (col, v) ->
                val parent = refs[col] ?: return@mapValues v
                if (v == null) return@mapValues null
                val p = if (parent == OBLIGATION) obligationTable(values["obligationType"]) else parent
                bySync(p, v as Long)
            }
        }

        private fun bySync(parent: String?, id: Long): String =
            parent?.let { byRow[it to id] }?.let { "sid:${it.syncId}" } ?: "raw:$id"
    }

    private fun read(c: Cursor, i: Int): Any? = when (c.getType(i)) {
        Cursor.FIELD_TYPE_NULL -> null
        Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
        Cursor.FIELD_TYPE_BLOB -> "blob:" + c.getBlob(i).joinToString("") { "%02x".format(it) }
        else -> c.getString(i)
    }

    private fun obligationTable(type: Any?): String? = when (type) {
        "COMMITMENT" -> "commitments"; "PAYLATER" -> "paylater_plans"; "DEBT" -> "debts"; else -> null
    }

    /** Tables whose `id` is an AUTOINCREMENT row id: it is local and never compared or copied. */
    private val AUTO_ID = ORDER.toSet() - "challenge_skipped_slots"

    // ---------- planning ----------

    data class Insert(val table: String, val syncId: String, val values: Map<String, Any?>, val updatedAtMs: Long, val replacesTombstone: Boolean)
    data class Update(val table: String, val rowId: Long, val changes: Map<String, Any?>)
    data class Delete(val table: String, val rowId: Long)

    data class Plan(
        val inserts: List<Insert>,
        val updates: List<Update>,
        val deletes: List<Delete>,
        /** Human-readable notes for the preview: concurrent edits resolved by last-writer-wins, kept-not-deleted rows. */
        val conflicts: List<String>
    ) {
        val isEmpty get() = inserts.isEmpty() && updates.isEmpty() && deletes.isEmpty()
        fun countsByTable(): Map<String, Triple<Int, Int, Int>> = ORDER.associateWith { t ->
            Triple(inserts.count { it.table == t }, updates.count { it.table == t }, deletes.count { it.table == t })
        }.filterValues { it != Triple(0, 0, 0) }
    }

    fun plan(local: SupportSQLiteDatabase, remote: SupportSQLiteDatabase, base: SupportSQLiteDatabase): Plan {
        val l = Side(local); val r = Side(remote); val b = Side(base)
        val inserts = mutableListOf<Insert>(); val updates = mutableListOf<Update>(); val deletes = mutableListOf<Delete>()
        val conflicts = mutableListOf<String>()

        ORDER.forEach { t ->
            val lr = l.rows.getValue(t); val rr = r.rows.getValue(t); val br = b.rows.getValue(t)
            val ids = LinkedHashSet<String>().apply { addAll(rr.keys); addAll(lr.keys); r.bySync.values.filter { it.table == t && it.deleted }.forEach { add(it.syncId) } }
            for (sid in ids) {
                val lRow = lr[sid]; val rRow = rr[sid]; val bRow = br[sid]
                val lRec = l.bySync[sid]; val rRec = r.bySync[sid]
                when {
                    lRow != null && rRow != null -> {
                        val changes = mergeColumns(t, lRow.values, rRow.values, bRow?.values, (rRec?.updatedAtMs ?: 0) > (lRec?.updatedAtMs ?: 0), conflicts, label(lRow.values))
                        if (changes.isNotEmpty()) updates += Update(t, lRow.rowId, changes)
                    }
                    lRow == null && rRow != null -> when {
                        lRec?.deleted == true && bRow != null && rRow.values == bRow.values -> Unit // deleted here, untouched there
                        lRec?.deleted == true -> {
                            conflicts += "${pretty(t)} \"${label(rRow.values)}\": deleted on this device but changed on the other. Kept."
                            inserts += Insert(t, sid, rRow.values, rRec?.updatedAtMs ?: 0, replacesTombstone = true)
                        }
                        else -> inserts += Insert(t, sid, rRow.values, rRec?.updatedAtMs ?: 0, replacesTombstone = false)
                    }
                    lRow != null && rRow == null && rRec?.deleted == true -> {
                        if (bRow != null && lRow.values == bRow.values) deletes += Delete(t, lRow.rowId)
                        else conflicts += "${pretty(t)} \"${label(lRow.values)}\": deleted on the other device but changed here. Kept."
                    }
                    else -> Unit // only here (new or unknown there): stays; both deleted or absent: nothing
                }
            }
        }
        return Plan(inserts, updates, deletes, conflicts)
    }

    private fun mergeColumns(
        t: String, lv: Map<String, Any?>, rv: Map<String, Any?>, bv: Map<String, Any?>?, remoteNewer: Boolean,
        conflicts: MutableList<String>, label: String
    ): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        for ((col, lVal) in lv) {
            val rVal = rv[col]
            if (lVal == rVal) continue
            val bVal = if (bv != null && col in bv) bv[col] else Unset
            when {
                bVal != Unset && lVal == bVal -> out[col] = rVal
                bVal != Unset && rVal == bVal -> Unit
                col in COUNTERS[t].orEmpty() && bVal is Long && lVal is Long && rVal is Long -> out[col] = lVal + rVal - bVal
                col in LATEST && lVal is Long && rVal is Long -> if (rVal > lVal) out[col] = rVal
                else -> {
                    if (remoteNewer) out[col] = rVal
                    conflicts += "${pretty(t)} \"$label\" $col: changed on both devices. Kept the ${if (remoteNewer) "other device's" else "this device's"} (newer) value."
                }
            }
        }
        return out
    }

    private object Unset

    private fun label(v: Map<String, Any?>): String =
        LABEL_COLUMNS.firstNotNullOfOrNull { (v[it] as? String)?.takeIf(String::isNotBlank) }?.take(40) ?: "item"

    private fun pretty(t: String) = t.replace('_', ' ').replaceFirstChar { it.uppercase() }

    // ---------- applying ----------

    class Result(val inserted: Int, val updated: Int, val deleted: Int, val skipped: List<String>)

    /** Applies [plan] to [db]. Call inside one transaction: any exception must roll the whole merge back. */
    fun apply(db: SupportSQLiteDatabase, plan: Plan): Result {
        val skipped = mutableListOf<String>()
        val notNull = HashMap<String, Set<String>>()
        fun required(t: String) = notNull.getOrPut(t) {
            buildSet { db.query("PRAGMA table_info(`$t`)").use { c -> while (c.moveToNext()) if (c.getInt(c.getColumnIndexOrThrow("notnull")) != 0) add(c.getString(c.getColumnIndexOrThrow("name"))) } }
        }
        fun localRow(sid: String): Long? = db.query("SELECT rowId FROM sync_records WHERE syncId = ? AND deleted = 0", arrayOf(sid)).use { if (it.moveToFirst()) it.getLong(0) else null }
        val deferred = mutableListOf<Triple<String, Long, Pair<String, String>>>() // table, rowId, column to sid

        /** Turns sync-id references back into this device's row ids. null = the row can't be stored. */
        fun resolve(t: String, rowId: Long?, values: Map<String, Any?>, label: String): ContentValues? {
            val cv = ContentValues()
            for ((col, v) in values) {
                val s = v as? String
                when {
                    s != null && s.startsWith("sid:") && col in REFS[t].orEmpty() -> {
                        val id = localRow(s.removePrefix("sid:"))
                        when {
                            id != null -> cv.put(col, id)
                            col !in required(t) -> { cv.putNull(col); deferred += Triple(t, rowId ?: -1, col to s.removePrefix("sid:")) }
                            else -> { skipped += "${pretty(t)} \"$label\": what it belongs to no longer exists here."; return null }
                        }
                    }
                    s != null && s.startsWith("raw:") && col in REFS[t].orEmpty() ->
                        if (col in required(t)) { skipped += "${pretty(t)} \"$label\": broken link on the other device."; return null } else cv.putNull(col)
                    v == null -> cv.putNull(col)
                    v is Long -> cv.put(col, v)
                    v is Double -> cv.put(col, v)
                    s != null && s.startsWith("blob:") -> cv.put(col, s.removePrefix("blob:").chunked(2).map { it.toInt(16).toByte() }.toByteArray())
                    else -> cv.put(col, v.toString())
                }
            }
            return cv
        }

        var ins = 0; var upd = 0; var del = 0
        plan.deletes.forEach { d -> del += db.delete(d.table, "rowid = ?", arrayOf(d.rowId)) }
        plan.inserts.forEach { i ->
            val before = deferred.size
            val cv = resolve(i.table, null, i.values, label(i.values)) ?: return@forEach
            if (i.replacesTombstone) db.execSQL("DELETE FROM sync_records WHERE syncId = ? AND deleted = 1", arrayOf(i.syncId))
            val rowId = try { db.insert(i.table, SQLiteDatabase.CONFLICT_ABORT, cv) } catch (e: SQLiteConstraintException) { -1L }
            if (rowId < 0) { skipped += "${pretty(i.table)} \"${label(i.values)}\": a matching item already exists here."; return@forEach }
            for (k in before until deferred.size) deferred[k] = deferred[k].copy(second = rowId)
            db.execSQL("UPDATE sync_records SET syncId = ?, updatedAtMs = ? WHERE tableName = ? AND rowId = ?", arrayOf(i.syncId, i.updatedAtMs, i.table, rowId))
            ins++
        }
        plan.updates.forEach { u ->
            val cv = resolve(u.table, u.rowId, u.changes, "item") ?: return@forEach
            try { upd += db.update(u.table, SQLiteDatabase.CONFLICT_ABORT, cv, "rowid = ?", arrayOf(u.rowId)) }
            catch (e: SQLiteConstraintException) { skipped += "${pretty(u.table)}: an edit clashed with an existing item and was not applied." }
        }
        // Second pass: links to rows that were inserted later in this merge (e.g. salary cycle -> its transaction).
        deferred.filter { it.second >= 0 }.forEach { (t, rowId, link) ->
            localRow(link.second)?.let { id -> db.update(t, SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply { put(link.first, id) }, "rowid = ?", arrayOf(rowId)) }
        }
        return Result(ins, upd, del, skipped)
    }
}

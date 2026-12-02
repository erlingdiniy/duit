package com.diniy.duit.data.local

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Keeps `sync_records` in step with the ledger through SQLite triggers, so no DAO or repository has to remember it.
 * - insert: new random syncId; an existing record keeps its syncId. Room's REPLACE upsert may fire the delete
 *   trigger first (when recursive triggers are on), so a tombstone for the same row id is revived, not replaced.
 *   shortcut: challenge_skipped_slots has no AUTOINCREMENT, so a row id reused after deleting its newest row revives
 *   the old id; give that table its own id column before record-level merge touches it.
 * - update: bumps updatedAtMs.
 * - delete (including FK cascades): marks a tombstone.
 * Triggers are created with IF NOT EXISTS on every open, so fresh installs, migrations and restores all have them.
 * Trigger names carry a version (v1): change the SQL by adding v2 names and dropping the v1 ones.
 */
object SyncRecords {
    /** Every ledger table a device would share. notification_history is device-local and not tracked. */
    val TABLES = listOf(
        "wallets", "categories", "salary_cycles", "commitments", "commission_sources", "commissions",
        "commission_payments", "commission_rule_versions", "daily_sales_records", "savings_goals",
        "savings_wallet_allocations", "savings_movements", "budgets", "paylater_plans", "debts", "obligation_payments",
        "transactions", "money_reminders", "savings_challenges", "challenge_skipped_slots", "challenge_stickers",
        "receipts", "earned_milestones", "tax_relief_entries", "assets", "asset_valuations", "automation_inbox",
        "automation_rules", "biz_spaces", "biz_parties", "biz_items", "biz_documents", "biz_lines", "biz_entries",
        "life_items", "life_entries", "cards", "card_entries", "asset_cashflows"
    )

    private const val NOW = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"
    private const val NEW_ID = "lower(hex(randomblob(16)))"

    /** One cheap query on a normal open; the full CREATE set only when a trigger is missing (new install, upgrade). */
    fun ensureTriggers(db: SupportSQLiteDatabase) {
        val have = db.query("SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger' AND name LIKE 'sync_v1_%'").use { it.moveToFirst(); it.getInt(0) }
        if (have != TABLES.size * 3) installTriggers(db)
    }

    fun installTriggers(db: SupportSQLiteDatabase) {
        TABLES.forEach { t ->
            // Not INSERT OR IGNORE: inside a trigger, the outer statement's conflict policy wins, so Room's
            // INSERT OR REPLACE would turn it into a replace and hand the row a new id.
            val ensure = "INSERT INTO sync_records(tableName, rowId, syncId, updatedAtMs, deleted) SELECT '$t', NEW.rowid, $NEW_ID, $NOW, 0 " +
                "WHERE NOT EXISTS (SELECT 1 FROM sync_records WHERE tableName = '$t' AND rowId = NEW.rowid)"
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS `sync_v1_ins_$t` AFTER INSERT ON `$t` BEGIN " +
                    "$ensure; " +
                    "UPDATE sync_records SET updatedAtMs = $NOW, deleted = 0 " +
                    "WHERE tableName = '$t' AND rowId = NEW.rowid; END"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS `sync_v1_upd_$t` AFTER UPDATE ON `$t` BEGIN " +
                    "$ensure; " +
                    "UPDATE sync_records SET updatedAtMs = $NOW WHERE tableName = '$t' AND rowId = NEW.rowid; END"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS `sync_v1_del_$t` AFTER DELETE ON `$t` BEGIN " +
                    "UPDATE sync_records SET deleted = 1, updatedAtMs = $NOW WHERE tableName = '$t' AND rowId = OLD.rowid; END"
            )
        }
    }

    /** Gives every existing row a syncId (migration from v18). Rows that already have one are left alone. */
    fun backfill(db: SupportSQLiteDatabase) {
        TABLES.forEach { t ->
            db.execSQL("INSERT OR IGNORE INTO sync_records(tableName, rowId, syncId, updatedAtMs, deleted) SELECT '$t', rowid, $NEW_ID, $NOW, 0 FROM `$t`")
        }
    }
}

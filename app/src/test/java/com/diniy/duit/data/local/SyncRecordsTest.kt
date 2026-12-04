package com.diniy.duit.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.backup.BackupCryptoEngine
import com.diniy.duit.backup.BackupFormatException
import com.diniy.duit.backup.BackupSerializer
import com.diniy.duit.backup.PortablePreferencesBackup
import com.diniy.duit.backup.PortablePrivacyPreferences
import com.diniy.duit.data.local.entity.ChallengeSkippedSlotEntity
import com.diniy.duit.data.local.entity.SyncRecordEntity
import com.diniy.duit.data.local.entity.WalletEntity
import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.notifications.NotificationSettingsSnapshot
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.WalletType
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncRecordsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val prefs = PortablePreferencesBackup(AppSettingsSnapshot(), NotificationSettingsSnapshot(), PortablePrivacyPreferences())
    private val schemaDir = "schemas/com.diniy.duit.data.local.DuitDatabase"

    private fun memoryDb() = Room.inMemoryDatabaseBuilder(ctx, DuitDatabase::class.java)
        .addCallback(DuitDatabase.SYNC_TRIGGERS_CALLBACK).allowMainThreadQueries()
        .setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build() // inline: no Room work left running after close()

    private fun wallet(name: String, id: Long = 0) = WalletEntity(id = id, name = name, type = WalletType.BANK, balanceSen = 100,
        isExcludedFromSafeToSpend = false, accentToken = PrismaticAccentToken.AQUA, createdAtEpochMs = 1, updatedAtEpochMs = 1)

    private fun DuitDatabase.records(table: String = "wallets") = runBlocking { backupDao().getAllSyncRecords().filter { it.tableName == table } }

    /** A new table must be either tracked or deliberately excluded here, so sync can't silently miss it. */
    @Test fun everyLedgerTableIsTracked() {
        val tables = JSONObject(File("$schemaDir/21.json").readText()).getJSONObject("database").getJSONArray("entities")
            .let { a -> (0 until a.length()).map { a.getJSONObject(it).getString("tableName") } }.toSet()
        assertEquals(tables - setOf("notification_history", "sync_records"), SyncRecords.TABLES.toSet())
    }

    @Test fun migration18to19BackfillsUniqueIds_andTriggersKeepIdentity() = runBlocking {
        val name = "mig_18_19_${UUID.randomUUID()}.db"
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        val entities = JSONObject(File("$schemaDir/18.json").readText()).getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { s ->
            s.version = 18
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i); val t = e.getString("tableName")
                s.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", t))
                e.optJSONArray("indices")?.let { ix -> for (j in 0 until ix.length()) s.execSQL(ix.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", t)) }
            }
            s.execSQL("INSERT INTO wallets (id, name, type, balanceSen, isExcludedFromSafeToSpend, accentToken, createdAtEpochMs, updatedAtEpochMs, isIncludedInTotalBalance, isArchived) VALUES (1, 'Cash', 'CASH', 5000, 0, 'AQUA', 1, 1, 1, 0)")
            s.execSQL("INSERT INTO wallets (id, name, type, balanceSen, isExcludedFromSafeToSpend, accentToken, createdAtEpochMs, updatedAtEpochMs, isIncludedInTotalBalance, isArchived) VALUES (2, 'MAE', 'BANK', 9000, 0, 'AQUA', 1, 1, 1, 0)")
        }
        val db = Room.databaseBuilder(ctx, DuitDatabase::class.java, name).addMigrations(DuitDatabase.MIGRATION_18_19, DuitDatabase.MIGRATION_19_20, DuitDatabase.MIGRATION_20_21)
            .addCallback(DuitDatabase.SYNC_TRIGGERS_CALLBACK).allowMainThreadQueries()
        .setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build() // inline: no Room work left running after close()
        try {
            val backfilled = db.records()
            assertEquals(listOf(1L, 2L), backfilled.map { it.rowId })
            assertTrue(backfilled.all { Regex("[0-9a-f]{32}").matches(it.syncId) && !it.deleted })
            assertNotEquals(backfilled[0].syncId, backfilled[1].syncId)
            val cashId = backfilled[0].syncId

            // Update and Room's REPLACE upsert keep the id; insert adds one; delete leaves a tombstone.
            db.openHelper.writableDatabase.execSQL("UPDATE wallets SET balanceSen = 6000 WHERE id = 1")
            db.walletDao().upsert(wallet("Cash renamed", id = 1))
            assertEquals(cashId, db.records().first { it.rowId == 1L }.syncId)
            val newId = db.walletDao().upsert(wallet("TNG"))
            assertEquals(3, db.records().size)
            db.openHelper.writableDatabase.execSQL("DELETE FROM wallets WHERE id = 2")
            assertTrue(db.records().first { it.rowId == 2L }.deleted)
            assertFalse(db.records().first { it.rowId == newId }.deleted)
        } finally { db.close(); file.delete() }
    }

    @Test fun backupRestoreKeepsSyncIds_olderBackupsGetFreshOnes() = runBlocking {
        val source = memoryDb(); val target = memoryDb(); val legacy = memoryDb()
        try {
            source.walletDao().upsert(wallet("Cash"))
            source.walletDao().upsert(wallet("MAE"))
            val snapshot = source.backupDao().exportFullSnapshot()
            assertEquals(2, snapshot.syncRecords.size)

            val bytes = BackupCryptoEngine.encrypt(BackupSerializer.encodePayload(snapshot, prefs, createdAtEpochMs = 1), "Pass1234".toCharArray())
            val bundle = BackupSerializer.decodePayload(BackupCryptoEngine.inspectEnvelope(bytes), BackupCryptoEngine.decrypt(bytes, "Pass1234".toCharArray()))
            assertEquals(BackupCryptoEngine.CURRENT_DB_SCHEMA_VERSION, bundle.header.dbSchemaVersion)
            assertEquals(snapshot.syncRecords, bundle.ledger.syncRecords)

            target.walletDao().upsert(wallet("Old data on this phone"))
            target.backupDao().replaceAllLedgerDataAtomically(bundle.ledger)
            assertEquals(snapshot.syncRecords, target.backupDao().getAllSyncRecords())

            legacy.backupDao().replaceAllLedgerDataAtomically(bundle.ledger.copy(syncRecords = emptyList()))
            val fresh = legacy.records()
            assertEquals(2, fresh.size)
            assertTrue(fresh.none { it.deleted } && fresh.map { it.syncId }.intersect(snapshot.syncRecords.map { it.syncId }.toSet()).isEmpty())

            // Erasing all data also forgets the bookkeeping.
            legacy.backupDao().deleteAllLedgerDataAtomically()
            assertTrue(legacy.backupDao().getAllSyncRecords().isEmpty())
        } finally { source.close(); target.close(); legacy.close() }
    }

    @Test(expected = BackupFormatException::class)
    fun damagedSyncRecordsAreRejected() {
        val dup = SyncRecordEntity("wallets", 1, "a".repeat(32), 1, false)
        val payload = BackupSerializer.encodePayload(
            com.diniy.duit.data.local.dao.LedgerDatabaseSnapshot(
                wallets = listOf(wallet("Cash", id = 1)), categories = emptyList(), salaryCycles = emptyList(), commitments = emptyList(),
                commissionSources = emptyList(), commissions = emptyList(), commissionPayments = emptyList(), commissionRuleVersions = emptyList(),
                dailySalesRecords = emptyList(), savingsGoals = emptyList(), savingsAllocations = emptyList(), savingsMovements = emptyList(),
                budgets = emptyList(), payLaterPlans = emptyList(), debts = emptyList(), obligationPayments = emptyList(), transactions = emptyList(),
                notificationHistory = emptyList(), syncRecords = listOf(dup, dup.copy(rowId = 2))
            ), prefs, createdAtEpochMs = 1)
        val bytes = BackupCryptoEngine.encrypt(payload, "Pass1234".toCharArray())
        BackupSerializer.decodePayload(BackupCryptoEngine.inspectEnvelope(bytes), BackupCryptoEngine.decrypt(bytes, "Pass1234".toCharArray()))
    }

    @Test fun migration19to20PreservesSkippedSlotsSyncId_andAutoincrementPreventsTombstoneRevival() = runBlocking {
        val name = "mig_19_20_${UUID.randomUUID()}.db"
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        val entities = JSONObject(File("$schemaDir/19.json").readText()).getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { s ->
            s.version = 19
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i); val t = e.getString("tableName")
                s.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", t))
                e.optJSONArray("indices")?.let { ix -> for (j in 0 until ix.length()) s.execSQL(ix.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", t)) }
            }
            s.execSQL("INSERT INTO savings_goals (id, name, targetAmountSen, targetDateEpochDay, description, iconKey, accentToken, status, createdAtEpochMs, updatedAtEpochMs) VALUES (1, 'Tabung', 10000, NULL, '', 'savings', 'AQUA', 'ACTIVE', 1, 1)")
            s.execSQL("INSERT INTO savings_challenges (id, goalId, type, baseAmountSen, startEpochDay, slotCount, intervalDays, randomSeed, isPaused, createdAtEpochMs, updatedAtEpochMs) VALUES (1, 1, 'FIXED', 500, 1, 10, 7, 1, 0, 1, 1)")
            s.execSQL("INSERT INTO challenge_skipped_slots (challengeId, slotIndex) VALUES (1, 2)")
            s.execSQL("INSERT INTO sync_records (tableName, rowId, syncId, updatedAtMs, deleted) VALUES ('challenge_skipped_slots', 1, '11112222333344445555666677778888', 100, 0)")
        }
        val db = Room.databaseBuilder(ctx, DuitDatabase::class.java, name).addMigrations(DuitDatabase.MIGRATION_19_20, DuitDatabase.MIGRATION_20_21)
            .addCallback(DuitDatabase.SYNC_TRIGGERS_CALLBACK).allowMainThreadQueries()
            .setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build()
        try {
            val before = db.records("challenge_skipped_slots")
            assertEquals(1, before.size)
            assertEquals("11112222333344445555666677778888", before.single().syncId)
            assertFalse(before.single().deleted)
            assertEquals(1L, before.single().rowId)

            // Delete newest skipped slot, then insert a new one: AUTOINCREMENT must allocate id = 2 and a brand new syncId.
            db.savingsChallengeDao().deleteSkippedSlot(1L, 2)
            assertTrue(db.records("challenge_skipped_slots").single { it.rowId == 1L }.deleted)

            db.savingsChallengeDao().insertSkippedSlot(ChallengeSkippedSlotEntity(1L, 5))
            val after = db.records("challenge_skipped_slots")
            assertEquals(2, after.size)
            val oldRec = after.first { it.rowId == 1L }
            val newRec = after.first { it.rowId == 2L }
            assertTrue(oldRec.deleted)
            assertEquals("11112222333344445555666677778888", oldRec.syncId)
            assertFalse(newRec.deleted)
            assertNotEquals(oldRec.syncId, newRec.syncId)

            // Legacy v19 backup (challengeSkippedSlots missing "id") restores cleanly into v20.
            val legacySnapshot = db.backupDao().exportFullSnapshot().let { snap ->
                snap.copy(challengeSkippedSlots = listOf(ChallengeSkippedSlotEntity(1L, 7, id = 0L)))
            }
            val legacyJson = JSONObject(BackupSerializer.encodePayload(legacySnapshot, prefs, createdAtEpochMs = 1, dbSchemaVersion = 19))
            val legacySlots = legacyJson.getJSONObject("ledger").getJSONArray("challengeSkippedSlots")
            legacySlots.getJSONObject(0).remove("id")
            val bytes = BackupCryptoEngine.encrypt(legacyJson.toString(), "Pass1234".toCharArray(), dbSchemaVersion = 19)
            val bundle = BackupSerializer.decodePayload(BackupCryptoEngine.inspectEnvelope(bytes), BackupCryptoEngine.decrypt(bytes, "Pass1234".toCharArray()))
            assertEquals(1, bundle.ledger.challengeSkippedSlots.size)
            assertEquals(0L, bundle.ledger.challengeSkippedSlots.single().id)
            val target = memoryDb()
            try {
                target.backupDao().replaceAllLedgerDataAtomically(bundle.ledger)
                assertEquals(7, target.backupDao().getAllChallengeSkippedSlots().single().slotIndex)
            } finally { target.close() }
        } finally { db.close(); file.delete() }
    }
}

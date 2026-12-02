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
        val tables = JSONObject(File("$schemaDir/19.json").readText()).getJSONObject("database").getJSONArray("entities")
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
        val db = Room.databaseBuilder(ctx, DuitDatabase::class.java, name).addMigrations(DuitDatabase.MIGRATION_18_19)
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
            assertEquals(19, bundle.header.dbSchemaVersion)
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
}

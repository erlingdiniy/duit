package com.diniy.duit.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.data.local.DuitDatabase
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RecordMergeTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private fun db() = Room.inMemoryDatabaseBuilder(ctx, DuitDatabase::class.java)
        .addCallback(DuitDatabase.SYNC_TRIGGERS_CALLBACK).allowMainThreadQueries()
        .setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build() // inline: no Room work left running after close()

    private lateinit var a: DuitDatabase
    private lateinit var b: DuitDatabase
    private lateinit var base: DuitDatabase

    private fun DuitDatabase.sql(q: String) = openHelper.writableDatabase.execSQL(q)
    private fun DuitDatabase.long(q: String): Long = openHelper.writableDatabase.query(q).use { it.moveToFirst(); it.getLong(0) }
    private fun DuitDatabase.str(q: String): String = openHelper.writableDatabase.query(q).use { it.moveToFirst(); it.getString(0) }
    private fun copy(from: DuitDatabase, to: DuitDatabase) = runBlocking { to.backupDao().replaceAllLedgerDataAtomically(from.backupDao().exportFullSnapshot()) }
    private fun wallet(d: DuitDatabase, name: String, sen: Long) =
        d.sql("INSERT INTO wallets (name, type, balanceSen, isExcludedFromSafeToSpend, accentToken, createdAtEpochMs, updatedAtEpochMs, isIncludedInTotalBalance, isArchived) VALUES ('$name', 'BANK', $sen, 0, 'AQUA', 1, 1, 1, 0)")
    private fun spend(d: DuitDatabase, walletName: String, sen: Long, title: String) {
        val w = d.long("SELECT id FROM wallets WHERE name = '$walletName'")
        d.sql("INSERT INTO transactions (walletId, type, amountSen, category, title, note, occurredAtEpochMs, createdAtEpochMs) VALUES ($w, 'EXPENSE', $sen, 'Food', '$title', '', 1, 1)")
        d.sql("UPDATE wallets SET balanceSen = balanceSen - $sen WHERE id = $w")
    }
    private fun merge(local: DuitDatabase, remote: DuitDatabase, b: DuitDatabase = base): RecordMerge.Result {
        val w = local.openHelper.writableDatabase
        return local.runInTransaction<RecordMerge.Result> { RecordMerge.apply(w, RecordMerge.plan(w, remote.openHelper.writableDatabase, b.openHelper.writableDatabase)) }
    }

    @Before fun setUp() {
        a = db(); b = db(); base = db()
        wallet(a, "MAE", 10_000)
        a.sql("INSERT INTO commitments (title, amountSen, dueDateEpochDay, status, isRecurring, category, frequency, paidSen, note, isArchived, createdAtEpochMs, updatedAtEpochMs) VALUES ('Netflix', 5500, 1, 'UPCOMING', 1, 'Bills', 'MONTHLY', 0, '', 0, 1, 1)")
        a.sql("INSERT INTO commitments (title, amountSen, dueDateEpochDay, status, isRecurring, category, frequency, paidSen, note, isArchived, createdAtEpochMs, updatedAtEpochMs) VALUES ('Gym', 9000, 1, 'UPCOMING', 1, 'Bills', 'MONTHLY', 0, '', 0, 1, 1)")
        copy(a, b); copy(a, base) // both devices synced the same file
    }

    @After fun tearDown() { a.close(); b.close(); base.close() }

    @Test fun spendingOnBothDevicesAddsUp_andNewRowsAreRelinked() {
        spend(a, "MAE", 1_000, "Nasi lemak")
        spend(b, "MAE", 500, "Teh tarik")
        wallet(b, "TNG", 3_000)
        spend(b, "TNG", 200, "Parking")
        // B's TNG gets row id 2; A creates its own id 2 first, so a raw-id copy would attach Parking to the wrong wallet.
        wallet(a, "Cash", 700)

        val aBefore = db(); copy(a, aBefore)
        val res = merge(a, b)
        assertTrue(res.skipped.toString(), res.skipped.isEmpty())
        assertEquals(8_500L, a.long("SELECT balanceSen FROM wallets WHERE name = 'MAE'"))
        assertEquals(2_800L, a.long("SELECT balanceSen FROM wallets WHERE name = 'TNG'"))
        assertEquals("TNG", a.str("SELECT w.name FROM transactions t JOIN wallets w ON w.id = t.walletId WHERE t.title = 'Parking'"))
        assertEquals(3L, a.long("SELECT COUNT(*) FROM transactions"))
        // Imported rows keep the other device's sync id.
        assertEquals(b.str("SELECT s.syncId FROM sync_records s JOIN wallets w ON s.tableName = 'wallets' AND s.rowId = w.id WHERE w.name = 'TNG'"),
            a.str("SELECT s.syncId FROM sync_records s JOIN wallets w ON s.tableName = 'wallets' AND s.rowId = w.id WHERE w.name = 'TNG'"))

        // The other device merging the same two change sets (A as it was) reaches the same balances.
        merge(b, aBefore)
        assertEquals(8_500L, b.long("SELECT balanceSen FROM wallets WHERE name = 'MAE'"))
        assertEquals(3L, b.long("SELECT COUNT(*) FROM wallets"))
        aBefore.close()
    }

    @Test fun mergingAgainWithTheNewBaseChangesNothing() {
        spend(a, "MAE", 1_000, "Nasi lemak")
        spend(b, "MAE", 500, "Teh tarik")
        merge(a, b)
        // After a merge the base becomes the remote file: no counter is applied twice.
        val again = RecordMerge.plan(a.openHelper.writableDatabase, b.openHelper.writableDatabase, b.openHelper.writableDatabase)
        assertTrue(again.toString(), again.isEmpty)
        assertEquals(8_500L, a.long("SELECT balanceSen FROM wallets WHERE name = 'MAE'"))
    }

    @Test fun oneSidedEditWins_bothSidedEditIsReported() {
        b.sql("UPDATE commitments SET amountSen = 6000 WHERE title = 'Netflix'")
        a.sql("UPDATE wallets SET name = 'Maybank' WHERE name = 'MAE'")
        Thread.sleep(5)
        b.sql("UPDATE wallets SET name = 'MAE Main' WHERE name = 'MAE'")
        val plan = RecordMerge.plan(a.openHelper.writableDatabase, b.openHelper.writableDatabase, base.openHelper.writableDatabase)
        assertEquals(1, plan.conflicts.size)
        merge(a, b)
        assertEquals(6_000L, a.long("SELECT amountSen FROM commitments WHERE title = 'Netflix'"))
        assertEquals("MAE Main", a.str("SELECT name FROM wallets")) // B edited later
    }

    @Test fun deletesPropagate_butAnEditedRowIsNeverDropped() {
        b.sql("DELETE FROM commitments WHERE title = 'Gym'")
        b.sql("DELETE FROM commitments WHERE title = 'Netflix'")
        a.sql("UPDATE commitments SET note = 'shared with sis' WHERE title = 'Netflix'")
        val plan = RecordMerge.plan(a.openHelper.writableDatabase, b.openHelper.writableDatabase, base.openHelper.writableDatabase)
        assertEquals(plan.conflicts.toString(), 1, plan.conflicts.size)
        merge(a, b)
        assertEquals(1L, a.long("SELECT COUNT(*) FROM commitments"))
        assertEquals("Netflix", a.str("SELECT title FROM commitments"))
        assertEquals(1L, a.long("SELECT COUNT(*) FROM sync_records WHERE tableName = 'commitments' AND deleted = 1"))
    }

    @Test fun locallyDeletedButRemotelyEditedComesBack() {
        a.sql("DELETE FROM commitments WHERE title = 'Gym'")
        b.sql("UPDATE commitments SET amountSen = 9500 WHERE title = 'Gym'")
        merge(a, b)
        assertEquals(9_500L, a.long("SELECT amountSen FROM commitments WHERE title = 'Gym'"))
        assertEquals(0L, a.long("SELECT COUNT(*) FROM sync_records s WHERE s.tableName = 'commitments' AND s.deleted = 1"))
    }

    @Test fun polymorphicAndLateLinksFollowTheRightRows() {
        fun debt(d: DuitDatabase, title: String) = d.sql("INSERT INTO debts (direction, counterpartyName, title, originalAmountSen, paidSen, accentToken, note, isArchived, createdAtEpochMs, updatedAtEpochMs) VALUES ('I_OWE', 'Ali', '$title', 50000, 0, 'AQUA', '', 0, 1, 1)")
        debt(a, "Laptop") // takes debt id 1 on A
        debt(b, "Car")    // also id 1 on B, a different debt
        val bDebt = b.long("SELECT id FROM debts WHERE title = 'Car'")
        val bWallet = b.long("SELECT id FROM wallets WHERE name = 'MAE'")
        b.sql("INSERT INTO obligation_payments (obligationType, obligationId, walletId, amountSen, paidAtEpochMs, note) VALUES ('DEBT', $bDebt, $bWallet, 10000, 1, '')")
        b.sql("UPDATE debts SET paidSen = 10000 WHERE id = $bDebt")
        // Salary cycle row comes before transactions in the merge order but points at one: linked in the second pass.
        spend(b, "MAE", 100, "Salary marker")
        val tx = b.long("SELECT id FROM transactions WHERE title = 'Salary marker'")
        b.sql("INSERT INTO salary_cycles (label, startDateEpochDay, endDateEpochDay, paydayEpochDay, baseSalarySen, committedBudgetSen, isActive, receivedSalarySen, salaryTransactionId, isOpenEnded) VALUES ('Dec', 1, 30, 1, 500000, 0, 1, 500000, $tx, 0)")
        spend(a, "MAE", 50, "Earlier") // shifts A's transaction ids

        val res = merge(a, b)
        assertTrue(res.skipped.toString(), res.skipped.isEmpty())
        assertEquals("Car", a.str("SELECT d.title FROM obligation_payments p JOIN debts d ON d.id = p.obligationId"))
        assertEquals(10_000L, a.long("SELECT paidSen FROM debts WHERE title = 'Car'"))
        assertEquals("Salary marker", a.str("SELECT t.title FROM salary_cycles c JOIN transactions t ON t.id = c.salaryTransactionId"))
    }

    /** Every column that holds another row's id must be known to the merge, and parents must come first. */
    @Test fun referenceMapCoversTheSchema() {
        val entities = JSONObject(File("schemas/com.diniy.duit.data.local.DuitDatabase/20.json").readText()).getJSONObject("database").getJSONArray("entities")
        val pos = RecordMerge.ORDER.withIndex().associate { it.value to it.index }
        assertEquals(com.diniy.duit.data.local.SyncRecords.TABLES.toSet(), RecordMerge.ORDER.toSet())
        for (i in 0 until entities.length()) {
            val e = entities.getJSONObject(i); val t = e.getString("tableName")
            if (t !in pos) continue
            val fields = e.getJSONArray("fields").let { f -> (0 until f.length()).map { f.getJSONObject(it).getString("columnName") } }
            fields.filter { it.endsWith("Id") && it != "submissionId" }.forEach { col ->
                assertTrue("$t.$col is not in RecordMerge.REFS", RecordMerge.REFS[t]?.containsKey(col) == true)
            }
            e.optJSONArray("foreignKeys")?.let { fks ->
                for (j in 0 until fks.length()) {
                    val parent = fks.getJSONObject(j).getString("table")
                    assertTrue("$parent must come before $t", pos.getValue(parent) < pos.getValue(t))
                }
            }
        }
    }
}

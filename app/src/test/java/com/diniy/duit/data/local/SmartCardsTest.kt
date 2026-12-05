package com.diniy.duit.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.WalletEntity
import com.diniy.duit.data.repository.AutomationRepository
import com.diniy.duit.data.repository.CardRepository
import com.diniy.duit.data.repository.OfflineFirstFinanceRepository
import com.diniy.duit.domain.automation.AutomationMode
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.cards.EntryKind
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.domain.wealth.NetWorthCalculator
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmartCardsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private fun db() = Room.inMemoryDatabaseBuilder(ctx, DuitDatabase::class.java).allowMainThreadQueries().build()
    private fun card(kind: String, last4: String, walletId: Long? = null) = CardEntity(0, "My $kind", kind, "Maybank", "VISA", last4, 12, 2027, 0xFF101010,
        walletId, null, if (kind == CardKind.CREDIT) 500_000 else null, if (kind == CardKind.CREDIT) 15 else null, 20, 500, 5_000, 100_000, 100, false, 0)
    private val day = LocalDate.of(2026, 12, 2)

    @Test fun statementMinimumDueAndAvailableCredit() {
        val c = card(CardKind.CREDIT, "1234").copy(id = 1)
        fun e(k: EntryKind, a: Long, d: LocalDate) = com.diniy.duit.data.local.entity.CardEntryEntity(0, 1, k.name, a, "", "", d.toEpochDay(), null, null, 0)
        val es = listOf(e(EntryKind.PURCHASE, 200_000, LocalDate.of(2026, 11, 10)), e(EntryKind.FEE, 5_000, LocalDate.of(2026, 11, 12)),
            e(EntryKind.REFUND, 20_000, LocalDate.of(2026, 11, 14)), e(EntryKind.PURCHASE, 30_000, LocalDate.of(2026, 11, 20)),
            e(EntryKind.REPAYMENT, 9_000, LocalDate.of(2026, 11, 25)), e(EntryKind.POINTS, 777, LocalDate.of(2026, 11, 20)))
        val st = CardLedger.statement(c, es, day)!!
        assertEquals(LocalDate.of(2026, 11, 15), st.lastStatementDate)
        assertEquals(LocalDate.of(2026, 12, 5), st.dueDate)
        assertEquals(185_000L, st.statementBalanceSen)          // 2000 + 50 - 200
        assertEquals(9_250L, st.minimumDueSen)                  // 5% of 1,850 = 92.50 (> RM50 floor)
        assertEquals(250L, st.remainingMinimumSen)              // RM90 repaid after the statement
        assertEquals(206_000L, CardLedger.outstandingSen(es))
        assertEquals(294_000L, CardLedger.availableCreditSen(c, es))
        assertEquals(777L, CardLedger.points(es))
        assertEquals(210_000L, CardLedger.spendingSen(es, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
        assertEquals(12, CardLedger.monthsToExpiry(c, day))
    }

    @Test fun last4MatchingNeverGuesses() {
        assertEquals("4821", CardLedger.last4In("Card ending 4821: RM12.00 at KFC"))
        assertEquals("9001", CardLedger.last4In("Transaksi kad debit ****9001 RM5.00"))
        assertNull(CardLedger.last4In("Card purchase RM45.60 at SHELL"))
        val a = card(CardKind.CREDIT, "4821").copy(id = 1); val b = card(CardKind.DEBIT, "4821", 1).copy(id = 2)
        assertNull("two cards share digits", CardLedger.match(listOf(a, b), "4821"))
        assertEquals(1L, CardLedger.match(listOf(a, b.copy(last4 = "1111")), "4821")?.id)
    }

    @Test fun debitUsesWalletOnly_creditIsLiability_repaymentIsCashOutflow_noDoubleCount() = runBlocking {
        val db = db()
        try {
            val fin = OfflineFirstFinanceRepository(db); fin.ensureDefaultCategoriesSeeded()
            val w = db.walletDao().upsert(WalletEntity(name = "Bank", type = WalletType.BANK, balanceSen = 100_000, isExcludedFromSafeToSpend = false,
                accentToken = PrismaticAccentToken.AQUA, createdAtEpochMs = 1, updatedAtEpochMs = 1))
            val repo = CardRepository(db, fin)
            try { repo.saveCard(card(CardKind.DEBIT, "12a4", w)); fail("bad last4 accepted") } catch (_: IllegalArgumentException) {}
            try { repo.saveCard(card(CardKind.DEBIT, "1234")); fail("debit without wallet accepted") } catch (_: IllegalArgumentException) {}
            val debit = repo.saveCard(card(CardKind.DEBIT, "1111", w))
            val credit = repo.saveCard(card(CardKind.CREDIT, "2222"))
            repo.record(debit, EntryKind.PURCHASE, 2_000, "KFC", "Food & Dining", day.toEpochDay(), 1, "s1")
            assertEquals(-1L, repo.record(debit, EntryKind.PURCHASE, 2_000, "KFC", "Food & Dining", day.toEpochDay(), 1, "s1"))
            repo.record(credit, EntryKind.PURCHASE, 50_000, "Lazada", "Shopping", day.toEpochDay(), 1)
            repo.record(credit, EntryKind.REPAYMENT, 20_000, "", "", day.toEpochDay(), 1, payFromWalletId = w)
            assertEquals(100_000L - 2_000 - 20_000, db.walletDao().observeAll().first().single().balanceSen)
            assertEquals(2, db.transactionDao().observeAll().first().size) // debit purchase + repayment; credit purchase not in ledger
            val creditEntries = db.cardDao().entriesFor(credit)
            val nw = NetWorthCalculator.compute(fin.observeWallets().first(), emptyList(), fin.observeDebts().first(), emptyList(), CardLedger.outstandingSen(creditEntries))
            assertEquals(78_000L - 30_000L, nw.netWorthSen)
            val snap = db.backupDao().exportFullSnapshot()
            assertEquals(2, snap.cards.size); assertEquals(3, snap.cardEntries.size)
            assertTrue(snap.cards.none { it.last4.length != 4 })
        } finally { db.close() }
    }

    @Test fun automationMatchesCreditCardFromNotification() = runBlocking {
        val db = db()
        try {
            val fin = OfflineFirstFinanceRepository(db); fin.ensureDefaultCategoriesSeeded()
            db.walletDao().upsert(WalletEntity(name = "Bank", type = WalletType.BANK, balanceSen = 10_000, isExcludedFromSafeToSpend = false,
                accentToken = PrismaticAccentToken.AQUA, createdAtEpochMs = 1, updatedAtEpochMs = 1))
            val cardId = CardRepository(db, fin).saveCard(card(CardKind.CREDIT, "4821"))
            val auto = AutomationRepository(ctx, db, fin, fin); auto.setMode(AutomationMode.SUGGEST)
            val id = auto.ingest("com.cimb.cimbocto", null, "Card ending 4821 purchase RM45.60 at SHELL BANGSAR was successful.", 1_000_000L)!!
            assertEquals(cardId, db.automationDao().get(id)!!.cardId)
            auto.accept(id, db.walletDao().observeAll().first().single().id, null)
            assertEquals(10_000L, db.walletDao().observeAll().first().single().balanceSen) // wallet untouched
            assertEquals(4_560L, CardLedger.outstandingSen(db.cardDao().entriesFor(cardId)))
        } finally { db.close() }
    }

    @Test fun migration16to17() = runBlocking {
        val name = "mig_16_17_${UUID.randomUUID()}.db"
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        val entities = JSONObject(File("schemas/com.diniy.duit.data.local.DuitDatabase/16.json").readText()).getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { s ->
            s.version = 16
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i); val t = e.getString("tableName")
                s.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", t))
                e.optJSONArray("indices")?.let { ix -> for (j in 0 until ix.length()) s.execSQL(ix.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", t)) }
            }
            s.execSQL("INSERT INTO wallets VALUES (1, 'Main', 'CASH', 5000, 0, 'CORAL', 1, 1, 1, 0)")
        }
        val m = Room.databaseBuilder(ctx, DuitDatabase::class.java, name).addMigrations(DuitDatabase.MIGRATION_16_17, DuitDatabase.MIGRATION_17_18, DuitDatabase.MIGRATION_18_19, DuitDatabase.MIGRATION_19_20, DuitDatabase.MIGRATION_20_21).allowMainThreadQueries().build()
        try {
            assertEquals(5_000L, m.walletDao().observeAll().first().single().balanceSen)
            assertTrue(m.cardDao().activeCards().isEmpty())
        } finally { m.close(); file.delete() }
    }

    @Test fun migration20to21PreservesCardsAndAddsAppearanceColumn() = runBlocking {
        val name = "mig_20_21_${UUID.randomUUID()}.db"
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        val entities = JSONObject(File("schemas/com.diniy.duit.data.local.DuitDatabase/20.json").readText()).getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { s ->
            s.version = 20
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i); val t = e.getString("tableName")
                s.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", t))
                e.optJSONArray("indices")?.let { ix -> for (j in 0 until ix.length()) s.execSQL(ix.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", t)) }
            }
            s.execSQL("INSERT INTO wallets VALUES (1, 'Bank', 'BANK', 25000, 0, 'AQUA', 1, 1, 1, 0)")
            s.execSQL("INSERT INTO cards VALUES (7, 'Maybank Debit', 'DEBIT', 'Maybank', 'VISA', '4812', 12, 2028, 4280291874, 1, NULL, NULL, NULL, NULL, 500, 5000, NULL, 0, 0, 1)")
        }
        val m = Room.databaseBuilder(ctx, DuitDatabase::class.java, name).addMigrations(DuitDatabase.MIGRATION_20_21).allowMainThreadQueries().build()
        try {
            val migrated = m.cardDao().activeCards().single()
            assertEquals("Maybank Debit", migrated.name)
            assertEquals("4812", migrated.last4)
            assertEquals(null, migrated.appearanceJson)
        } finally { m.close(); file.delete() }
    }

    @Test fun last4InRejectsCurrencyAmountsAndYears() {
        assertEquals("4821", com.diniy.duit.domain.cards.CardLedger.last4In("Card ending 4821: RM12.00 at KFC"))
        assertEquals("9001", com.diniy.duit.domain.cards.CardLedger.last4In("Transaksi kad debit ****9001 RM5.00"))
        assertEquals(null, com.diniy.duit.domain.cards.CardLedger.last4In("Card purchase RM45.60 at SHELL"))
        assertEquals(null, com.diniy.duit.domain.cards.CardLedger.last4In("Credit card payment RM 1234.00 at TNB on 02/11/2026"))
        assertEquals(null, com.diniy.duit.domain.cards.CardLedger.last4In("Debit purchase RM 50.00 year 2026"))
        assertEquals(null, com.diniy.duit.domain.cards.CardLedger.last4In("Ref No. 1234 RM 50.00"))
    }
}

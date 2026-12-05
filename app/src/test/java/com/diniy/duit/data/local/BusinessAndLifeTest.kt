package com.diniy.duit.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.data.local.entity.LifeItemEntity
import com.diniy.duit.data.repository.BusinessRepository
import com.diniy.duit.data.repository.LifeRepository
import com.diniy.duit.domain.business.BusinessAccounting
import com.diniy.duit.domain.business.DocKind
import com.diniy.duit.domain.business.DocStatus
import com.diniy.duit.domain.life.LifeCalculators
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BusinessAndLifeTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private fun memoryDb() = Room.inMemoryDatabaseBuilder(ctx, DuitDatabase::class.java).allowMainThreadQueries().build()

    @Test fun totalsRoundPerLineAndTaxOnSubtotal() {
        val t = BusinessAccounting.totals(listOf(
            BusinessAccounting.LineInput("Kek", 1_500, 3_333), // 1.5 x RM33.33 = RM49.995 -> RM50.00
            BusinessAccounting.LineInput("Delivery", 1_000, 1_000)
        ), taxBps = 600)
        assertEquals(listOf(5_000L, 1_000L), t.lineTotalsSen)
        assertEquals(360L, t.taxSen)
        assertEquals(6_360L, t.totalSen)
    }

    @Test fun invoiceLifecycle_stock_payments_statement_andIsolation() = runBlocking {
        val db = memoryDb()
        try {
            val repo = BusinessRepository(db)
            val space = repo.saveSpace(null, "Kedai Kek Ana", "", 0)
            val other = repo.saveSpace(null, "Freelance", "", 0)
            val cust = repo.saveParty(space, null, "CUSTOMER", "Puan Siti", "")
            val item = repo.saveItem(space, null, "Kek coklat", costSen = 2_000, priceSen = 5_000, stockMilli = 10_000)
            val inv = repo.createDocument(space, DocKind.INVOICE, cust, 20_000, 20_010,
                listOf(BusinessAccounting.LineInput("Kek coklat", 2_000, 5_000, item)), 0, "")
            assertEquals(8_000L, db.bizDao().getItem(item)!!.stockMilli)
            repo.recordPayment(inv, 4_000, 20_005)
            try { repo.recordPayment(inv, 7_000, 20_006); fail("over-payment must fail") } catch (_: IllegalArgumentException) {}
            repo.recordPayment(inv, 6_000, 20_006)
            assertEquals(DocStatus.PAID, db.bizDao().getDocument(inv)!!.status)
            repo.cashExpense(space, "Bahan", 1_500, 20_001, "")
            repo.cashSale(space, item, 1_000, 5_000, 20_002, "")
            assertEquals(7_000L, db.bizDao().getItem(item)!!.stockMilli)

            val docs = db.bizDao().observeDocuments(space).first()
            val entries = db.bizDao().observeEntries(space).first()
            val st = BusinessAccounting.statement(docs, entries, 20_000, 20_030, 20_030) { d -> runBlocking { repo.invoiceCost(d) } }
            assertEquals(15_000L, st.revenueSen)
            assertEquals(6_000L, st.costOfSalesSen)
            assertEquals(1_500L, st.expensesSen)
            assertEquals(7_500L, st.netProfitSen)
            assertEquals(15_000L, st.cashInSen)
            assertEquals(0L, st.receivableSen)
            // Other space and the personal ledger stay empty.
            assertTrue(db.bizDao().observeDocuments(other).first().isEmpty())
            assertTrue(db.transactionDao().observeAll().first().isEmpty())

            val q = repo.createDocument(space, DocKind.QUOTATION, cust, 20_010, null, listOf(BusinessAccounting.LineInput("Kek", 1_000, 9_000)), 0, "")
            val inv2 = repo.convertQuotation(q, 20_011, 20_020)
            assertEquals("INV-0002", db.bizDao().getDocument(inv2)!!.number)
            repo.voidDocument(inv2)
            assertEquals(DocStatus.VOID, db.bizDao().getDocument(inv2)!!.status)
            assertEquals(2, db.backupDao().exportFullSnapshot().bizSpaces.size)
        } finally { db.close() }
    }

    @Test fun settleUpBalances() {
        val t = LifeCalculators.settleUp(listOf("Aina", "Badrul", "Chong"), listOf("Aina" to 9_000L, "Badrul" to 3_000L))
        // Each owes RM40: Aina +50, Badrul -10, Chong -40
        assertEquals(listOf(LifeCalculators.Transfer("Chong", "Aina", 4_000), LifeCalculators.Transfer("Badrul", "Aina", 1_000)), t)
        val odd = LifeCalculators.settleUp(listOf("A", "B", "C"), listOf("A" to 100L))
        assertEquals(66L, odd.sumOf { it.amountSen })
        val negRejected = runCatching { LifeCalculators.settleUp(listOf("A", "B"), listOf("A" to -100L)) }
        assertTrue(negRejected.isFailure)
    }

    @Test fun noSpendCountsOnlyExpenses() {
        val zone = ZoneOffset.UTC
        fun tx(d: LocalDate, type: TransactionType) = d.atStartOfDay().toInstant(zone).toEpochMilli().let { FinanceTransaction(0, 1, null, type, 100, "x", "x", "", null, it, it) }
        val start = LocalDate.of(2026, 12, 1)
        val r = LifeCalculators.noSpend(listOf(tx(start, TransactionType.EXPENSE), tx(start.plusDays(1), TransactionType.TRANSFER)), start, start.plusDays(6), start.plusDays(2), zone)
        assertEquals(7, r.totalDays)
        assertEquals(3, r.elapsedDays)
        assertEquals(2, r.noSpendDays)
    }

    @Test fun lifeItemsAndMigration15to16() = runBlocking {
        val db = memoryDb()
        try {
            val life = LifeRepository(db)
            val id = life.saveItem(LifeItemEntity(0, "WISHLIST", "iPad", 250_000, null, null, "", "WANT", "", 0))
            life.addEntry(id, 50_000, "", "saved", 20_000)
            assertEquals(1, db.lifeDao().observeEntries().first().size)
        } finally { db.close() }

        val name = "mig_15_16_${UUID.randomUUID()}.db"
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        val entities = JSONObject(File("schemas/com.diniy.duit.data.local.DuitDatabase/15.json").readText()).getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { s ->
            s.version = 15
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i); val t = e.getString("tableName")
                s.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", t))
                e.optJSONArray("indices")?.let { ix -> for (j in 0 until ix.length()) s.execSQL(ix.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", t)) }
            }
            s.execSQL("INSERT INTO automation_inbox (providerKey, direction, amountSen, merchant, postedAtEpochMs, fingerprint, status, confidence, createdAtEpochMs) VALUES ('TNG','EXPENSE',100,'x',1,'f','PENDING',50,1)")
        }
        val migrated = Room.databaseBuilder(ctx, DuitDatabase::class.java, name).addMigrations(DuitDatabase.MIGRATION_15_16, DuitDatabase.MIGRATION_16_17, DuitDatabase.MIGRATION_17_18, DuitDatabase.MIGRATION_18_19, DuitDatabase.MIGRATION_19_20, DuitDatabase.MIGRATION_20_21).allowMainThreadQueries().build()
        try {
            assertEquals("PAYMENT", migrated.automationDao().observePending().first().single().kind)
            assertTrue(BusinessRepository(migrated).saveSpace(null, "Biz", "", 800) > 0)
        } finally { migrated.close(); file.delete() }
    }
}

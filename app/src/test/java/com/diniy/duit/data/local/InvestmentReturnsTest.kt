package com.diniy.duit.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.data.local.entity.AssetCashflowEntity
import com.diniy.duit.data.repository.WealthRepository
import com.diniy.duit.domain.wealth.AssetType
import com.diniy.duit.domain.wealth.InvestmentReturns
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InvestmentReturnsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private fun f(kind: String, sen: Long, day: Long) = AssetCashflowEntity(0, 1, kind, sen, day, "")

    @Test fun xirrAndDividends() {
        assertEquals(1_000, InvestmentReturns.xirrBps(listOf(0L to -1_000_000L, 365L to 1_100_000L)))
        val s = InvestmentReturns.summary(listOf(f("CONTRIBUTION", 1_000_000, 0), f("DIVIDEND", 50_000, 300)), 1_050_000, 365)
        assertEquals(100_000L, s.gainSen)
        assertEquals(1_000, s.totalReturnBps)
        assertEquals(476, s.yieldBps) // 500 / 10,500
        assertTrue(s.xirrBps!! in 1_000..1_010)
        assertNull(InvestmentReturns.xirrBps(listOf(0L to 1_000L)))
        // Same-day inflows and outflows cannot form an annualised rate -> null instead of -9999 bps.
        assertNull(InvestmentReturns.xirrBps(listOf(100L to -50_000L, 100L to 60_000L)))
        // Future-dated dividends (> todayEpochDay) must not inflate trailing 12-month yield.
        val futureFiltered = InvestmentReturns.summary(
            listOf(f("CONTRIBUTION", 100_000, 10), f("DIVIDEND", 5_000, 100), f("DIVIDEND", 99_000, 500)),
            100_000,
            todayEpochDay = 365
        )
        assertEquals(5_000L, futureFiltered.dividendsLast12mSen)
    }

    @Test fun migration17to18KeepsAssets_andCashflowsBackUp() = runBlocking {
        val name = "mig_17_18_${UUID.randomUUID()}.db"
        val file = ctx.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        val entities = JSONObject(File("schemas/com.diniy.duit.data.local.DuitDatabase/17.json").readText()).getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { s ->
            s.version = 17
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i); val t = e.getString("tableName")
                s.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", t))
                e.optJSONArray("indices")?.let { ix -> for (j in 0 until ix.length()) s.execSQL(ix.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", t)) }
            }
            s.execSQL("INSERT INTO assets VALUES (1, 'ASB', 'ASB', 1000000, 900000, '', 0, 1, 1)")
        }
        val db = Room.databaseBuilder(ctx, DuitDatabase::class.java, name).addMigrations(DuitDatabase.MIGRATION_17_18, DuitDatabase.MIGRATION_18_19, DuitDatabase.MIGRATION_19_20, DuitDatabase.MIGRATION_20_21).allowMainThreadQueries().build()
        try {
            val repo = WealthRepository(db)
            assertEquals(1, repo.observeAssets().first().size)
            repo.addCashflow(1, "DIVIDEND", 45_000, 20_000, "ASB 2026")
            assertEquals(1, db.backupDao().exportFullSnapshot().assetCashflows.size)
        } finally { db.close(); file.delete() }
    }
}

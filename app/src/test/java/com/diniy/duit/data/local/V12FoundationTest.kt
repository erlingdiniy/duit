package com.diniy.duit.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.backup.BackupSerializer
import com.diniy.duit.data.local.entity.WalletEntity
import com.diniy.duit.data.repository.AutomationRepository
import com.diniy.duit.data.repository.OfflineFirstFinanceRepository
import com.diniy.duit.data.repository.WealthRepository
import com.diniy.duit.domain.automation.AutomationMode
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.domain.wealth.AssetType
import com.diniy.duit.domain.wealth.NetWorthCalculator
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V12FoundationTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private fun memoryDb(): DuitDatabase =
        Room.inMemoryDatabaseBuilder(ctx, DuitDatabase::class.java).allowMainThreadQueries().build()

    private suspend fun wallet(db: DuitDatabase, balanceSen: Long): Long = db.walletDao().upsert(
        WalletEntity(name = "Bank", type = WalletType.BANK, balanceSen = balanceSen, isExcludedFromSafeToSpend = false,
            accentToken = PrismaticAccentToken.AQUA, createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
    )

    @Test
    fun migration14to15_keepsData_andCreatesV12Tables() = runBlocking {
        val dbName = "mig_14_15_${UUID.randomUUID()}.db"
        val dbFile = ctx.getDatabasePath(dbName).also { it.parentFile?.mkdirs() }
        val entities = JSONObject(File("schemas/com.diniy.duit.data.local.DuitDatabase/14.json").readText())
            .getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.version = 14
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i)
                val table = e.getString("tableName")
                sqlite.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", table))
                e.optJSONArray("indices")?.let { idx ->
                    for (j in 0 until idx.length()) sqlite.execSQL(idx.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            sqlite.execSQL("INSERT INTO wallets VALUES (1, 'Main', 'CASH', 153800, 0, 'CORAL', 1, 1, 1, 0)")
        }
        val migrated = Room.databaseBuilder(ctx, DuitDatabase::class.java, dbName)
            .addMigrations(DuitDatabase.MIGRATION_14_15, DuitDatabase.MIGRATION_15_16, DuitDatabase.MIGRATION_16_17, DuitDatabase.MIGRATION_17_18, DuitDatabase.MIGRATION_18_19, DuitDatabase.MIGRATION_19_20, DuitDatabase.MIGRATION_20_21).allowMainThreadQueries().build()
        try {
            assertEquals(153_800L, migrated.walletDao().observeAll().first().single().balanceSen)
            val wealth = WealthRepository(migrated)
            wealth.saveAsset(null, "EPF", AssetType.EPF, 5_000_000, null, "")
            assertEquals(1, wealth.observeAssets().first().size)
            assertEquals(1, wealth.observeValuations().first().size)
        } finally {
            migrated.close()
            dbFile.delete()
        }
    }

    @Test
    fun automationInbox_dedupes_recordsOnce_learnsRule_andSurvivesBackup() = runBlocking {
        val db = memoryDb()
        try {
            val finance = OfflineFirstFinanceRepository(db)
            finance.ensureDefaultCategoriesSeeded()
            val walletId = wallet(db, 100_000)
            val repo = AutomationRepository(ctx, db, finance, finance)
            repo.setMode(AutomationMode.OFF)
            assertNull(repo.ingest("my.com.tngdigital.ewallet", "Payment", "You paid RM12.50 to ZUS Coffee.", 1_000_000L))

            repo.setMode(AutomationMode.SUGGEST)
            val id = repo.ingest("my.com.tngdigital.ewallet", "Payment", "You paid RM12.50 to ZUS Coffee.", 1_000_000L)
            assertNotNull(id)
            assertNull("duplicate notification", repo.ingest("my.com.tngdigital.ewallet", "Payment", "You paid RM12.50 to ZUS Coffee.", 1_010_000L))
            assertNull("OTP must be ignored", repo.ingest("my.com.tngdigital.ewallet", "OTP", "Your OTP is 123456 for RM10.00", 1_000_000L))
            assertNull("unknown app ignored", repo.ingest("com.whatsapp", "Ali", "paid RM5 to you", 1_000_000L))

            val pending = repo.observePending().first().single()
            val food = finance.observeCategories().first().first { it.name == "Food & Dining" }
            assertEquals(food.id, pending.suggestedCategoryId)

            repo.accept(id!!, walletId, food.id)
            assertTrue(repo.observePending().first().isEmpty())
            assertEquals(100_000L - 1_250L, db.walletDao().observeAll().first().single().balanceSen)
            assertEquals(1, db.transactionDao().observeAll().first().size)
            assertEquals("zus coffee", repo.observeRules().first().single().matchText)

            val snapshot = db.backupDao().exportFullSnapshot()
            assertEquals(1, snapshot.automationInbox.size)
            assertEquals(1, snapshot.automationRules.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun netWorth_countsWalletsAssetsAndDebtsOnce() = runBlocking {
        val db = memoryDb()
        try {
            val finance = OfflineFirstFinanceRepository(db)
            wallet(db, 200_000)
            WealthRepository(db).saveAsset(null, "ASB", AssetType.ASB, 1_000_000, 800_000, "")
            val nw = NetWorthCalculator.compute(
                finance.observeWallets().first(), db.assetDao().observeActive().first(),
                finance.observeDebts().first(), finance.observePayLaterPlans().first()
            )
            assertEquals(1_200_000L, nw.netWorthSen)
            assertEquals(200_000L, nw.unrealisedGainSen)
        } finally {
            db.close()
        }
    }

    @Test
    fun backupJson_roundTripsV15Tables() = runBlocking {
        val db = memoryDb()
        try {
            WealthRepository(db).saveAsset(null, "Gold", AssetType.GOLD, 300_000, 250_000, "10g")
            val snapshot = db.backupDao().exportFullSnapshot()
            val prefs = com.diniy.duit.backup.PortablePreferencesBackup(
                com.diniy.duit.domain.model.AppSettingsSnapshot(),
                com.diniy.duit.notifications.NotificationSettingsSnapshot(),
                com.diniy.duit.backup.PortablePrivacyPreferences()
            )
            val bytes = com.diniy.duit.backup.BackupCryptoEngine.encrypt(BackupSerializer.encodePayload(snapshot, prefs, createdAtEpochMs = 1L), "Secret123!".toCharArray())
            val restored = BackupSerializer.decodePayload(
                com.diniy.duit.backup.BackupCryptoEngine.inspectEnvelope(bytes),
                com.diniy.duit.backup.BackupCryptoEngine.decrypt(bytes, "Secret123!".toCharArray())
            ).ledger
            assertEquals(snapshot.assets, restored.assets)
            assertEquals(snapshot.assetValuations, restored.assetValuations)
        } finally {
            db.close()
        }
    }

    @Test
    fun automation_blocksUnvalidatedAutoRecord_linksDebitCardAndLearnsCreditRule() = runBlocking {
        val db = memoryDb()
        val finance = OfflineFirstFinanceRepository(db)
        val repo = AutomationRepository(ctx, db, finance, finance)
        try {
            finance.ensureDefaultCategoriesSeeded()
            val walletId = wallet(db, 100_000L)
            val food = finance.observeCategories().first().first { it.name == "Food & Dining" }
            repo.clearLocalState()

            // Even in AUTO mode with a matching user rule, Beta (formatValidated = false) providers must wait in review.
            repo.setMode(AutomationMode.AUTO)
            repo.saveUserRule("zus coffee", food.id, walletId)
            val autoBlockedId = repo.ingest(
                "my.com.tngdigital.ewallet",
                "Payment Successful",
                "You have paid RM15.00 to ZUS Coffee.",
                2_000_000L
            )
            assertNotNull(autoBlockedId)
            assertEquals(1, repo.observePending().first().size)
            assertTrue(db.transactionDao().observeAll().first().isEmpty())

            // Accepting a debit card notification creates one wallet outflow AND one linked card entry, once.
            val cardRepo = com.diniy.duit.data.repository.CardRepository(db, finance)
            val debitCardId = cardRepo.saveCard(
                com.diniy.duit.data.local.entity.CardEntity(
                    name = "MAE Debit",
                    kind = com.diniy.duit.domain.cards.CardKind.DEBIT,
                    bank = "Maybank",
                    network = "VISA",
                    last4 = "4812",
                    expiryMonth = 12,
                    expiryYear = 2029,
                    colorArgb = 0xFF000000L,
                    walletId = walletId,
                    linkedDebtId = null,
                    creditLimitSen = null,
                    statementDay = null,
                    dueDays = null,
                    minPaymentBps = 500,
                    minPaymentFloorSen = 5000L,
                    monthlyLimitSen = null,
                    cashbackBps = 0,
                    isArchived = false,
                    createdAtEpochMs = 1L
                )
            )
            val debitInboxId = repo.ingest(
                "com.maybank2u.life",
                "Card payment",
                "Paid RM22.00 to Shell Malaysia using card ending 4812.",
                3_000_000L
            )
            assertNotNull(debitInboxId)
            val debitTxId = repo.accept(debitInboxId!!, walletId, food.id, learn = true)
            assertTrue(debitTxId > 0L)
            assertEquals(100_000L - 2_200L, db.walletDao().observeAll().first().single().balanceSen)
            val debitEntries = db.cardDao().entriesFor(debitCardId)
            assertEquals(1, debitEntries.size)
            assertEquals(debitTxId, debitEntries.single().transactionId)
            assertEquals(debitTxId, db.automationDao().get(debitInboxId)?.transactionId)

            // Accepting a credit card notification works without a wallet and still learns merchant rule when learn = true.
            val creditCardId = cardRepo.saveCard(
                com.diniy.duit.data.local.entity.CardEntity(
                    name = "Rewards Credit",
                    kind = com.diniy.duit.domain.cards.CardKind.CREDIT,
                    bank = "CIMB",
                    network = "MASTERCARD",
                    last4 = "9001",
                    expiryMonth = 10,
                    expiryYear = 2030,
                    colorArgb = 0xFF222222L,
                    walletId = null,
                    linkedDebtId = null,
                    creditLimitSen = 500_000L,
                    statementDay = 15,
                    dueDays = 20,
                    minPaymentBps = 500,
                    minPaymentFloorSen = 5000L,
                    monthlyLimitSen = null,
                    cashbackBps = 0,
                    isArchived = false,
                    createdAtEpochMs = 1L
                )
            )
            val creditInboxId = repo.ingest(
                "com.cimb.cimbocto",
                "Card payment",
                "Paid RM30.00 to Uniqlo using card ending 9001.",
                4_000_000L
            )
            assertNotNull(creditInboxId)
            val creditTxId = repo.accept(creditInboxId!!, 0L, food.id, learn = true)
            assertEquals(0L, creditTxId)
            assertEquals(1, db.cardDao().entriesFor(creditCardId).size)
            assertNotNull(db.automationDao().ruleFor("uniqlo"))

            // Clearing companion automation state resets mode to OFF and empties prefs.
            repo.clearLocalState()
            assertEquals(AutomationMode.OFF, repo.mode.value)
        } finally {
            repo.clearLocalState()
            db.close()
        }
    }
}

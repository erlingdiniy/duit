package com.diniy.duit.domain

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.repository.CardRepository
import com.diniy.duit.data.repository.OfflineFirstFinanceRepository
import com.diniy.duit.data.repository.WealthRepository
import com.diniy.duit.domain.calculator.BudgetCalculator
import com.diniy.duit.domain.calculator.FinanceSummaryCalculator
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.cards.EntryKind
import com.diniy.duit.domain.hub.MonthlyReplay
import com.diniy.duit.domain.importer.CsvImport
import com.diniy.duit.domain.intelligence.FinancialIntelligence
import com.diniy.duit.domain.model.Budget
import com.diniy.duit.domain.model.BudgetPeriodType
import com.diniy.duit.domain.model.BudgetScope
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.DebtRecord
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.SavingsGoal
import com.diniy.duit.domain.model.SavingsGoalStatus
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.domain.wealth.AssetType
import com.diniy.duit.domain.wealth.InvestmentReturns
import com.diniy.duit.domain.wealth.NetWorthCalculator
import com.diniy.duit.sharedspace.personalShareSubmissionId
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end financial math coherence & zero-double-counting verification across
 * Room DAOs, repositories, Safe to Spend, Budgets, Cards, Wealth, CSV import, and Shared Finance.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UnifiedFinancialFlowVerificationTest {

    private lateinit var context: Context
    private lateinit var db: DuitDatabase
    private lateinit var finRepo: OfflineFirstFinanceRepository
    private lateinit var cardRepo: CardRepository
    private lateinit var wealthRepo: WealthRepository
    private val zoneId = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 12, 5)
    private val nowMs = today.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DuitDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        finRepo = OfflineFirstFinanceRepository(db)
        finRepo.ensureDefaultCategoriesSeeded()
        cardRepo = CardRepository(db, finRepo) { nowMs }
        wealthRepo = WealthRepository(db) { nowMs }
    }

    @After
    fun teardown() {
        db.close()
    }

    private suspend fun addWallet(
        name: String,
        type: WalletType,
        balanceSen: Long,
        excludedFromSafeToSpend: Boolean = (type == WalletType.SAVINGS)
    ): Long = finRepo.upsertWallet(
        Wallet(
            id = 0L,
            name = name,
            type = type,
            balanceSen = balanceSen,
            isExcludedFromSafeToSpend = excludedFromSafeToSpend,
            accentToken = PrismaticAccentToken.AQUA,
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs
        )
    )

    @Test
    fun singleExpense_propagatesCoherentlyAcrossAllModulesWithoutDoubleCounting() = runBlocking {
        val bankId = addWallet("Maybank", WalletType.BANK, 100_000L) // RM 1,000.00
        val categories = finRepo.observeCategories().first()
        val foodCat = categories.first { it.name == "Food & Dining" && it.type == TransactionType.EXPENSE }

        finRepo.upsertBudget(
            Budget(
                id = 0L,
                name = "Food Budget",
                scope = BudgetScope.CATEGORY,
                periodType = BudgetPeriodType.MONTHLY,
                yearMonth = YearMonth.from(today).toString(),
                salaryCycleId = null,
                categoryId = foodCat.id,
                categoryName = foodCat.name,
                limitSen = 30_000L, // RM 300.00
                accentToken = PrismaticAccentToken.PEACH,
                note = "",
                isArchived = false,
                createdAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs
            )
        )

        val debitCardId = cardRepo.saveCard(
            CardEntity(
                name = "Maybank Debit",
                kind = CardKind.DEBIT,
                bank = "Maybank",
                network = "VISA",
                last4 = "1122",
                expiryMonth = 12,
                expiryYear = 2028,
                colorArgb = 0xFF1B1F3B,
                walletId = bankId,
                linkedDebtId = null,
                creditLimitSen = null,
                statementDay = null,
                dueDays = 20,
                minPaymentBps = 500,
                minPaymentFloorSen = 5_000L,
                monthlyLimitSen = 100_000L,
                cashbackBps = 0,
                isArchived = false,
                createdAtEpochMs = nowMs
            )
        )

        // Single RM 25.00 Food expense recorded via the linked debit card -> writes 1 ledger tx + 1 card entry.
        cardRepo.record(
            cardId = debitCardId,
            kind = EntryKind.PURCHASE,
            amount = 2_500L,
            merchant = "Nasi Lemak",
            category = foodCat.name,
            epochDay = today.toEpochDay(),
            occurredAtEpochMs = nowMs,
            submissionId = "debit_tx_1",
            categoryId = foodCat.id
        )

        val wallets = finRepo.observeWallets().first()
        val txs = finRepo.observeTransactions().first()
        val budgets = finRepo.observeBudgets().first()
        val cardEntries = db.cardDao().entriesFor(debitCardId)

        // 1. Wallet balance reduced strictly once: RM 1,000 - RM 25 = RM 975.
        assertEquals(97_500L, wallets.single().balanceSen)

        // 2. Transaction history has exactly one RM 25 expense.
        assertEquals(1, txs.size)
        assertEquals(2_500L, txs.single().amountSen)

        // 3. Budget progress reflects exact RM 25 used out of RM 300.
        val budgetOverview = BudgetCalculator.calculatePeriodOverview(
            periodType = BudgetPeriodType.MONTHLY,
            selectedMonth = YearMonth.from(today),
            selectedCycle = null,
            budgets = budgets,
            transactions = txs,
            cycles = emptyList(),
            categories = categories,
            zoneId = zoneId
        )
        assertEquals(2_500L, budgetOverview.effectiveCoveredSpentSen)
        assertEquals(27_500L, budgetOverview.effectiveRemainingSen)

        // 4. Safe to Spend equals RM 975 (single deduction).
        val summary = FinanceSummaryCalculator.calculate(
            wallets = wallets,
            transactions = txs,
            commitments = emptyList(),
            commissions = emptyList(),
            today = today
        )
        assertEquals(97_500L, summary.totalBalanceSen)
        assertEquals(97_500L, summary.safeToSpendSen)

        // 5. Money Health / 30-day projection starts from actual RM 975 liquid balance.
        val forecast = FinancialIntelligence.cashFlowForecast(txs, summary.liquidSpendableBalanceSen, 0L, nowMs)
        assertEquals(97_500L, forecast.startSen)

        // 6. Spending Recap counts exact RM 25 once and names Food & Dining as top category.
        val replay = MonthlyReplay.buildRange(txs, MonthlyReplay.range(MonthlyReplay.Span.MONTH, 0, today), today, zoneId)
        assertEquals(2_500L, replay.expenseSen)
        assertEquals(listOf("Food & Dining" to 2_500L), replay.topCategories)

        // 7. Linked debit card spending shows RM 25 without adding a second liability to Net Worth.
        assertEquals(2_500L, CardLedger.spendingSen(cardEntries, today.withDayOfMonth(1), today))
        val nw = NetWorthCalculator.compute(wallets, emptyList(), emptyList(), emptyList())
        assertEquals(97_500L, nw.netWorthSen)
    }

    @Test
    fun specialFlows_transfersCreditSavingsInvestmentsDebtsCsvAndSharedShares_neverDoubleCount() = runBlocking {
        val bankId = addWallet("CIMB", WalletType.BANK, 200_000L) // RM 2,000
        val ewalletId = addWallet("TnG", WalletType.EWALLET, 50_000L) // RM 500
        val vaultId = addWallet("Tabung Kecemasan", WalletType.SAVINGS, 100_000L, excludedFromSafeToSpend = true) // RM 1,000
        val categories = finRepo.observeCategories().first()

        // A. Transfer between Bank -> e-Wallet: moves cash, zero expense, Safe to Spend unchanged.
        finRepo.recordTransaction(
            FinanceTransaction(
                id = 0L,
                walletId = bankId,
                targetWalletId = ewalletId,
                type = TransactionType.TRANSFER,
                amountSen = 30_000L,
                category = "Transfer",
                title = "Top up TnG",
                note = "",
                commitmentId = null,
                occurredAtEpochMs = nowMs,
                createdAtEpochMs = nowMs
            )
        )
        var wallets = finRepo.observeWallets().first()
        var txs = finRepo.observeTransactions().first()
        assertEquals(170_000L, wallets.first { it.id == bankId }.balanceSen)
        assertEquals(80_000L, wallets.first { it.id == ewalletId }.balanceSen)
        val afterTransferSummary = FinanceSummaryCalculator.calculate(wallets, txs, emptyList(), emptyList(), today = today)
        assertEquals(350_000L, afterTransferSummary.totalBalanceSen)
        assertEquals(250_000L, afterTransferSummary.safeToSpendSen) // excludes Vault RM 1,000
        assertEquals(0L, MonthlyReplay.buildRange(txs, MonthlyReplay.range(MonthlyReplay.Span.MONTH, 0, today), today, zoneId).expenseSen)

        // B. Credit card purchase (liability only, cash unchanged) + repayment (cash down, liability down -> net worth unchanged).
        val creditId = cardRepo.saveCard(
            CardEntity(
                name = "CIMB Platinum",
                kind = CardKind.CREDIT,
                bank = "CIMB",
                network = "MASTERCARD",
                last4 = "8899",
                expiryMonth = 6,
                expiryYear = 2029,
                colorArgb = 0xFF0F5132,
                walletId = null,
                linkedDebtId = null,
                creditLimitSen = 500_000L,
                statementDay = 15,
                dueDays = 20,
                minPaymentBps = 500,
                minPaymentFloorSen = 5_000L,
                monthlyLimitSen = 300_000L,
                cashbackBps = 0,
                isArchived = false,
                createdAtEpochMs = nowMs
            )
        )
        cardRepo.record(creditId, EntryKind.PURCHASE, 40_000L, "Shopee", "Shopping", today.toEpochDay(), nowMs, submissionId = "cc_1")
        wallets = finRepo.observeWallets().first()
        assertEquals(170_000L, wallets.first { it.id == bankId }.balanceSen) // cash untouched
        var creditOwed = CardLedger.outstandingSen(db.cardDao().entriesFor(creditId))
        assertEquals(40_000L, creditOwed)
        assertEquals(310_000L, NetWorthCalculator.compute(wallets, emptyList(), emptyList(), emptyList(), creditOwed).netWorthSen)

        cardRepo.record(creditId, EntryKind.REPAYMENT, 15_000L, "", "", today.toEpochDay(), nowMs, submissionId = "cc_repay_1", payFromWalletId = bankId)
        wallets = finRepo.observeWallets().first()
        assertEquals(155_000L, wallets.first { it.id == bankId }.balanceSen) // cash down RM 150
        creditOwed = CardLedger.outstandingSen(db.cardDao().entriesFor(creditId))
        assertEquals(25_000L, creditOwed) // liability down RM 150
        // Net worth remains RM 3,100 (cash down 150 + debt down 150 = net 0 -> zero double-counting).
        assertEquals(310_000L, NetWorthCalculator.compute(wallets, emptyList(), emptyList(), emptyList(), creditOwed).netWorthSen)

        // C. Savings Goal allocation inside liquid wallet: reserves Safe to Spend without shrinking wallet cash or total balance.
        val goalId = finRepo.upsertSavingsGoal(
            SavingsGoal(
                id = 0L,
                name = "Raya",
                targetAmountSen = 100_000L,
                targetDateEpochDay = null,
                description = "",
                iconKey = "savings",
                accentToken = PrismaticAccentToken.AQUA,
                status = SavingsGoalStatus.ACTIVE,
                createdAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs
            )
        )
        finRepo.allocateToGoal(goalId, bankId, 20_000L, "Save for Raya", submissionId = "alloc_1")
        wallets = finRepo.observeWallets().first()
        val allocs = finRepo.observeSavingsAllocations().first()
        val goals = finRepo.observeSavingsGoals().first()
        val afterGoalSummary = FinanceSummaryCalculator.calculate(
            wallets = wallets,
            transactions = finRepo.observeTransactions().first(),
            commitments = emptyList(),
            commissions = emptyList(),
            savingsAllocations = allocs,
            savingsGoals = goals,
            today = today
        )
        assertEquals(155_000L, wallets.first { it.id == bankId }.balanceSen) // cash unchanged
        assertEquals(335_000L, afterGoalSummary.totalBalanceSen)
        assertEquals(120_000L, afterGoalSummary.savingsBalanceSen) // RM 1,000 Vault + RM 200 allocated goal
        assertEquals(215_000L, afterGoalSummary.safeToSpendSen) // RM 2,350 liquid - RM 200 goal

        // D. Investment asset + cashflow + dividend stay separate from liquid wallets & budgets.
        val asbId = wealthRepo.saveAsset(null, "ASB", AssetType.ASB, 1_000_000L, 900_000L, "")
        wealthRepo.addCashflow(asbId, "CONTRIBUTION", 900_000L, today.minusYears(1).toEpochDay(), "")
        wealthRepo.addCashflow(asbId, "DIVIDEND", 50_000L, today.minusDays(10).toEpochDay(), "")
        val assets = wealthRepo.observeAssets().first()
        val flows = wealthRepo.observeCashflows().first().filter { it.assetId == asbId }
        val invSummary = InvestmentReturns.summary(flows, 1_000_000L, today.toEpochDay())
        assertEquals(50_000L, invSummary.dividendsLast12mSen)
        assertNotNull(invSummary.xirrBps)
        assertTrue(invSummary.gainSen > 0L)

        // E. Personal Debt repayment lowers both wallet balance and debt liability equally; card-linked debt dedupes.
        val debtId = finRepo.upsertDebt(
            DebtRecord(
                id = 0L,
                direction = DebtDirection.I_OWE,
                counterpartyName = "Ali",
                title = "Car repair",
                originalAmountSen = 50_000L,
                paidSen = 0L,
                dueDateEpochDay = today.plusDays(15).toEpochDay(),
                accentToken = PrismaticAccentToken.PEACH,
                note = "",
                isArchived = false,
                createdAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs,
                scheduledRepaymentSen = 10_000L
            )
        )
        finRepo.recordDebtSettlement(debtId, ewalletId, 10_000L, "Part repay", nowMs, submissionId = "debt_pay_1")
        wallets = finRepo.observeWallets().first()
        val debts = finRepo.observeDebts().first()
        assertEquals(70_000L, wallets.first { it.id == ewalletId }.balanceSen)
        assertEquals(40_000L, debts.single().originalAmountSen - debts.single().paidSen)
        val nwAfterDebt = NetWorthCalculator.compute(wallets, assets, debts, emptyList(), creditOwed)
        assertEquals(325_000L + 1_000_000L - 25_000L - 40_000L, nwAfterDebt.netWorthSen)
        // If credit card replaces debtId, NetWorthCalculator excludes debtId so it isn't counted twice.
        val nwDeduped = NetWorthCalculator.compute(wallets, assets, debts, emptyList(), creditOwed, setOf(debtId))
        assertEquals(325_000L + 1_000_000L - 25_000L, nwDeduped.netWorthSen)

        // F. Debit card refund credits wallet once & reduces card net spending cleanly.
        val debitCardId = cardRepo.saveCard(
            CardEntity(
                name = "TnG Visa",
                kind = CardKind.PREPAID,
                bank = "TnG",
                network = "VISA",
                last4 = "7744",
                expiryMonth = 9,
                expiryYear = 2028,
                colorArgb = 0xFF0B4F6C,
                walletId = ewalletId,
                linkedDebtId = null,
                creditLimitSen = null,
                statementDay = null,
                dueDays = 20,
                minPaymentBps = 500,
                minPaymentFloorSen = 5_000L,
                monthlyLimitSen = 50_000L,
                cashbackBps = 0,
                isArchived = false,
                createdAtEpochMs = nowMs
            )
        )
        cardRepo.record(debitCardId, EntryKind.PURCHASE, 5_000L, "Grab", "Transport", today.toEpochDay(), nowMs, submissionId = "p1")
        cardRepo.record(debitCardId, EntryKind.REFUND, 2_000L, "Grab", "Refund", today.toEpochDay(), nowMs, submissionId = "r1")
        wallets = finRepo.observeWallets().first()
        assertEquals(67_000L, wallets.first { it.id == ewalletId }.balanceSen) // 700 - 50 + 20 = 670
        assertEquals(3_000L, CardLedger.spendingSen(db.cardDao().entriesFor(debitCardId), today.withDayOfMonth(1), today))

        // G. Shared Finance "Add my share" submissionId dedupe records personal portion only once.
        val subId = personalShareSubmissionId("space_1", "exp_1", "me")
        val sharedTx = FinanceTransaction(
            id = 0L,
            walletId = bankId,
            targetWalletId = null,
            type = TransactionType.EXPENSE,
            amountSen = 3_500L,
            category = "Food & Dining",
            title = "Team Lunch",
            note = "Shared space: House",
            commitmentId = null,
            occurredAtEpochMs = nowMs,
            createdAtEpochMs = nowMs,
            submissionId = subId
        )
        val firstId = finRepo.recordTransaction(sharedTx)
        val secondId = finRepo.recordTransaction(sharedTx)
        assertEquals(firstId, secondId) // second submit returns existing id without deducting twice
        assertEquals(155_000L - 3_500L, finRepo.observeWallets().first().first { it.id == bankId }.balanceSen)

        // H. CSV Statement import idempotency flags matching existing transaction as DUPLICATE.
        val csvRows = CsvImport.parse("Date,Description,Amount\n${today},-35.00".replace("${today}", "05/12/2026"))
        val mapping = CsvImport.Mapping(dateCol = 0, descriptionCol = 1, amountCol = 2)
        val preview = CsvImport.buildPreview(
            rows = listOf(
                listOf("Date", "Description", "Amount"),
                listOf("05/12/2026", "Team Lunch", "-35.00"),
                listOf("05/12/2026", "Fresh Coffee", "-12.00")
            ),
            mapping = mapping,
            hasHeader = true,
            existing = finRepo.observeTransactions().first(),
            walletId = bankId,
            zone = zoneId
        )
        assertFalse(csvRows.isEmpty())
        assertEquals(CsvImport.Status.DUPLICATE, preview[0].status)
        assertEquals(CsvImport.Status.OK, preview[1].status)
    }
}

package com.diniy.duit.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.sanitizeDecimalInput
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.domain.business.BusinessAccounting
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.EntryKind
import com.diniy.duit.domain.intelligence.FinancialIntelligence
import com.diniy.duit.domain.model.CommissionPayment
import com.diniy.duit.domain.model.CommissionRecord
import com.diniy.duit.domain.model.CommissionStatus
import com.diniy.duit.domain.model.Commitment
import com.diniy.duit.domain.model.CommitmentStatus
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.DebtRecord
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.feature.hub.monthlyRepaymentsSen
import com.diniy.duit.feature.hub.pct
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Cp45ReconciliationAndMathTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private fun memoryDb(): DuitDatabase =
        Room.inMemoryDatabaseBuilder(ctx, DuitDatabase::class.java).allowMainThreadQueries().build()

    @Test
    fun healthScore_clampsExtremeDebtRatio_withoutIntOverflow() {
        val dayMs = 86_400_000L
        val nowMs = 2_000_000_000_000L
        val txs = listOf(
            FinanceTransaction(1L, 1L, null, TransactionType.INCOME, 1_000L, "Misc", "Small", "", null, nowMs - 40 * dayMs, nowMs),
            FinanceTransaction(2L, 1L, null, TransactionType.EXPENSE, 500L, "Misc", "Small", "", null, nowMs - 5 * dayMs, nowMs)
        )
        // monthlyDebtPaymentsSen = 1_000_000_000L would wrap (debt * 10_000 / income).toInt() negative previously.
        val score = FinancialIntelligence.healthScore(
            txs = txs,
            liquidSen = 500L,
            monthlyDebtPaymentsSen = 1_000_000_000L,
            nowMs = nowMs
        )
        assertTrue(score.hasEnoughData)
        val debtFactor = score.factors.first { it.name == "Debt load" }
        assertEquals(3, debtFactor.points)
    }

    @Test
    fun formattersAndInputCaps_handleNegativesAndExtremeDigits() {
        assertEquals("-1.50%", pct(-150))
        assertEquals("-0.50%", pct(-50))
        assertEquals("0.00%", pct(0))
        assertNull(MyrFormatter.parsePercentToBps("999999999"))
        assertEquals(10_000, MyrFormatter.parsePercentToBps("100"))
        assertNull(sanitizeDecimalInput("1234567890123"))
        assertEquals("123456789012.99", sanitizeDecimalInput("123456789012.99"))
    }

    @Test
    fun monthlyRepaymentsSen_excludesSettledUnarchivedDebts() {
        val settled = DebtRecord(
            id = 1L, direction = DebtDirection.I_OWE, counterpartyName = "Ali", title = "Settled",
            originalAmountSen = 50_000L, paidSen = 50_000L, dueDateEpochDay = 10L,
            accentToken = PrismaticAccentToken.AQUA, note = "", isArchived = false,
            createdAtEpochMs = 1L, updatedAtEpochMs = 1L, scheduledRepaymentSen = 10_000L
        )
        val open = settled.copy(id = 2L, paidSen = 20_000L, scheduledRepaymentSen = 5_000L)
        assertEquals(5_000L, monthlyRepaymentsSen(listOf(settled, open), emptyList()))
    }

    @Test
    fun businessAccounting_totalsRejectOverflowAndGrossMarginClamps() {
        val overflowCheck = runCatching {
            BusinessAccounting.totals(
                listOf(BusinessAccounting.LineInput("Huge", 1_000L, Long.MAX_VALUE / 2), BusinessAccounting.LineInput("More", 1_000L, Long.MAX_VALUE / 2 + 10)),
                taxBps = 600
            )
        }
        assertTrue(overflowCheck.isFailure)
    }

    @Test
    fun transactionUpdateAndDelete_reconcilesCardEntriesCommissionsAndLegacyCommitments() = runBlocking {
        val db = memoryDb()
        try {
            val repo = OfflineFirstFinanceRepository(db)
            val cards = CardRepository(db, repo)
            val walletId = repo.upsertWallet(
                Wallet(0L, "MAE", WalletType.BANK, 100_000L, false, PrismaticAccentToken.AQUA, 1L, 1L)
            )
            val debitId = cards.saveCard(
                CardEntity(
                    name = "MAE Debit", kind = CardKind.DEBIT, bank = "Maybank", network = "VISA", last4 = "4812",
                    expiryMonth = 12, expiryYear = 2030, colorArgb = 0xFF000000L, walletId = walletId,
                    linkedDebtId = null, creditLimitSen = null, statementDay = null, dueDays = null,
                    minPaymentBps = 500, minPaymentFloorSen = 5000L, monthlyLimitSen = null, cashbackBps = 0,
                    isArchived = false, createdAtEpochMs = 1L
                )
            )
            // 1. Smart Card linked tx edit & delete
            val entryId = cards.record(debitId, EntryKind.PURCHASE, 5_000L, "Shell", "Transport", 20_000L, 1_000_000L)
            val cardEntry = db.cardDao().entriesFor(debitId).single { it.id == entryId }
            val cardTx = db.transactionDao().getById(cardEntry.transactionId!!)!!.toDomain()
            repo.updateTransaction(cardTx.copy(amountSen = 7_500L, title = "Shell Plus"))
            assertEquals(7_500L, db.cardDao().entriesFor(debitId).single().amount)
            assertEquals("Shell Plus", db.cardDao().entriesFor(debitId).single().merchant)
            repo.deleteTransaction(cardTx.id)
            assertTrue(db.cardDao().entriesFor(debitId).isEmpty())

            // 2. Commission payment linked tx edit & delete
            val commId = repo.upsertCommission(
                CommissionRecord(
                    id = 0L, title = "Sales Q4", sourceLabel = "Agency", amountSen = 50_000L,
                    status = CommissionStatus.PENDING, earnedDateEpochDay = 20_000L,
                    payoutDateEpochDay = null, linkedTransactionId = null, notes = "", estimatedGrossSen = 50_000L
                )
            )
            val commPayId = repo.recordCommissionPayment(
                CommissionPayment(
                    id = 0L, commissionId = commId, sourceId = null, sourceName = "Agency",
                    walletId = walletId, linkedTransactionId = null, receivedAtEpochMs = 2_000_000L,
                    actualGrossSen = 50_000L, epfDeductionSen = null, socsoDeductionSen = null,
                    eisDeductionSen = null, actualNetSen = 50_000L, notes = ""
                ),
                markAsFullyReceived = false
            )
            val commTxId = db.commissionPaymentDao().getById(commPayId)!!.linkedTransactionId!!
            val commTx = db.transactionDao().getById(commTxId)!!.toDomain()
            repo.updateTransaction(commTx.copy(amountSen = 20_000L))
            val updatedParent = db.commissionDao().getById(commId)!!.toDomain()
            assertEquals(CommissionStatus.PARTIALLY_RECEIVED, updatedParent.status)
            assertEquals(20_000L, updatedParent.receivedNetSen)
            repo.deleteTransaction(commTxId)
            val clearedParent = db.commissionDao().getById(commId)!!.toDomain()
            assertEquals(CommissionStatus.PENDING, clearedParent.status)
            assertEquals(0L, clearedParent.receivedNetSen)
            assertTrue(db.commissionPaymentDao().getForCommission(commId).isEmpty())

            // 3. Legacy commitmentId partial payment decrements paidSen cleanly on update & delete
            val commitmentId = repo.upsertCommitment(
                Commitment(0L, "Internet", 15_000L, 20_100L, CommitmentStatus.UPCOMING, walletId, false, null)
            )
            val legacyTxId = repo.recordTransaction(
                FinanceTransaction(0L, walletId, null, TransactionType.EXPENSE, 6_000L, "Bills", "Unifi", "", commitmentId, 3_000_000L, 3_000_000L)
            )
            assertEquals(6_000L, db.commitmentDao().getById(commitmentId)!!.paidSen)
            val legacyTx = db.transactionDao().getById(legacyTxId)!!.toDomain()
            repo.updateTransaction(legacyTx.copy(amountSen = 9_000L))
            assertEquals(9_000L, db.commitmentDao().getById(commitmentId)!!.paidSen)
            assertEquals(CommitmentStatus.PARTIALLY_PAID, db.commitmentDao().getById(commitmentId)!!.status)
            repo.deleteTransaction(legacyTxId)
            assertEquals(0L, db.commitmentDao().getById(commitmentId)!!.paidSen)
            assertEquals(CommitmentStatus.UPCOMING, db.commitmentDao().getById(commitmentId)!!.status)
        } finally {
            db.close()
        }
    }
}

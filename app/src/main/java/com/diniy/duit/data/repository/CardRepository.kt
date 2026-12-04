package com.diniy.duit.data.repository

import androidx.room.withTransaction
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.cards.EntryKind
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType

/**
 * Smart Cards. Debit/prepaid money moves only through the linked wallet's ledger (one balance, never two).
 * Credit purchases live in card_entries (the card's liability); repaying a credit card is the cash outflow
 * recorded on the paying wallet, so the personal ledger stays cash-based and nothing is counted twice.
 */
class CardRepository(
    private val database: DuitDatabase,
    private val transactions: TransactionRepository,
    private val clock: () -> Long = System::currentTimeMillis
) {
    val dao = database.cardDao()

    suspend fun saveCard(card: CardEntity): Long {
        require(card.name.isNotBlank() && card.name.length <= 40) { "Name must be 1-40 characters" }
        require(card.kind in setOf(CardKind.DEBIT, CardKind.CREDIT, CardKind.PREPAID))
        require(CardLedger.isValidLast4(card.last4)) { "Enter exactly the last 4 digits" }
        require(card.expiryMonth == null || card.expiryMonth in 1..12) { "Expiry month must be 1-12" }
        require(card.expiryYear == null || card.expiryYear in 2000..2100)
        require(card.statementDay == null || card.statementDay in 1..28) { "Statement day must be 1-28" }
        require(card.creditLimitSen == null || card.creditLimitSen >= 0)
        require(card.kind == CardKind.CREDIT || card.walletId != null) { "Link a wallet: debit and prepaid cards spend from it" }
        val saved = dao.upsertCard(card.copy(createdAtEpochMs = if (card.id == 0L) clock() else card.createdAtEpochMs))
        return if (saved == -1L) card.id else saved
    }

    suspend fun archive(card: CardEntity) = dao.upsertCard(card.copy(isArchived = true))

    suspend fun updateAppearance(cardId: Long, colorArgb: Long, appearanceJson: String?) {
        val current = requireNotNull(dao.getCard(cardId)) { "Card not found" }
        dao.upsertCard(current.copy(colorArgb = colorArgb, appearanceJson = appearanceJson))
    }

    suspend fun referencedArtworkFileNames(): Set<String> =
        dao.allCards().mapNotNull {
            com.diniy.duit.domain.cards.CardAppearanceSpec.fromJsonOrNull(it.appearanceJson)?.imageFileName
        }.toSet()

    /**
     * Records one card movement. [payFromWalletId] is required for credit-card repayments (the wallet the money
     * leaves). Returns the card entry id, or -1 when [submissionId] was already recorded.
     */
    suspend fun record(
        cardId: Long, kind: EntryKind, amount: Long, merchant: String, category: String, epochDay: Long, occurredAtEpochMs: Long,
        submissionId: String? = null, payFromWalletId: Long? = null, categoryId: Long? = null, noteOverride: String? = null
    ): Long = database.withTransaction {
        require(amount > 0) { "Amount must be above zero" }
        val card = requireNotNull(dao.getCard(cardId)) { "Card not found" }
        if (submissionId != null && dao.entriesFor(cardId).any { it.submissionId == submissionId }) return@withTransaction -1L
        val cardNote = if (noteOverride.isNullOrBlank()) "Card •••• ${card.last4}" else "Card •••• ${card.last4} · ${noteOverride.trim()}"
        val ledgerTx: Long? = when {
            kind == EntryKind.POINTS -> null
            card.kind != CardKind.CREDIT -> {
                val wallet = requireNotNull(card.walletId) { "This card has no linked wallet" }
                if (kind == EntryKind.TRANSFER) null else {
                    val income = kind == EntryKind.REFUND || kind == EntryKind.CASHBACK
                    transactions.recordTransaction(FinanceTransaction(0, wallet, null, if (income) TransactionType.INCOME else TransactionType.EXPENSE, amount,
                        category.ifBlank { if (income) "Refund" else "Other Expense" }, merchant.ifBlank { card.name }, cardNote, null,
                        occurredAtEpochMs, clock(), categoryId, submissionId?.let { "card:$it" }))
                }
            }
            kind == EntryKind.REPAYMENT -> {
                val wallet = requireNotNull(payFromWalletId) { "Choose the wallet you paid from" }
                transactions.recordTransaction(FinanceTransaction(0, wallet, null, TransactionType.EXPENSE, amount, "Credit card repayment",
                    "${card.name} repayment", cardNote, null, occurredAtEpochMs, clock(), null, submissionId?.let { "card:$it" }))
            }
            else -> null
        }
        dao.insertEntry(CardEntryEntity(0, cardId, kind.name, amount, merchant.trim().take(60), category.take(40), epochDay, ledgerTx, submissionId, clock()))
    }
}

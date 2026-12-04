package com.diniy.duit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Schema v17 (duit. 12): Smart Cards. Only the last four digits are ever stored: no full number, CVV, PIN or
 * credentials. Debit/prepaid cards point at an existing wallet (the wallet keeps the only balance); credit cards
 * keep their own small ledger in card_entries, which is the single source of the card's outstanding balance.
 */
@Entity(
    tableName = "cards",
    foreignKeys = [ForeignKey(entity = WalletEntity::class, parentColumns = ["id"], childColumns = ["walletId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index(value = ["walletId"]), Index(value = ["last4"])]
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** DEBIT, CREDIT, PREPAID. */
    val kind: String,
    val bank: String,
    /** VISA, MASTERCARD, AMEX, UNIONPAY, MYDEBIT, OTHER. */
    val network: String,
    val last4: String,
    val expiryMonth: Int?,
    val expiryYear: Int?,
    /** ARGB colour for the card face. */
    val colorArgb: Long,
    val walletId: Long?,
    /** Existing debt record this credit card replaces in net worth (so it is never counted twice). */
    val linkedDebtId: Long?,
    val creditLimitSen: Long?,
    /** Day of month the statement is cut (1-28). */
    val statementDay: Int?,
    /** Days from statement date to payment due date. */
    val dueDays: Int?,
    /** Minimum payment rate in bps and floor in sen (e.g. 5% or RM50). */
    val minPaymentBps: Int,
    val minPaymentFloorSen: Long,
    /** Tracking-only monthly limit inside duit.; the bank does not enforce it. */
    val monthlyLimitSen: Long?,
    val cashbackBps: Int,
    val isArchived: Boolean,
    val createdAtEpochMs: Long,
    /** Optional JSON-encoded [CardAppearanceSpec] for custom styles and app-private card artwork. */
    val appearanceJson: String? = null
)

@Entity(
    tableName = "card_entries",
    foreignKeys = [ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["cardId", "epochDay"]), Index(value = ["transactionId"]), Index(value = ["submissionId"], unique = true)]
)
data class CardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cardId: Long,
    /** PURCHASE, REFUND, FEE, INTEREST, CASHBACK, REPAYMENT, TRANSFER, POINTS. */
    val kind: String,
    /** Money in sen; for POINTS this is the number of reward points. */
    val amount: Long,
    val merchant: String,
    val category: String,
    val epochDay: Long,
    /** Ledger transaction for debit/prepaid spending or for the wallet side of a repayment. */
    val transactionId: Long?,
    /** Idempotency key (e.g. auto:<fingerprint>) so the same purchase is never recorded twice. */
    val submissionId: String?,
    val createdAtEpochMs: Long
)

/** Schema v18: money put into or taken out of an asset, and dividends received, for returns and XIRR. */
@Entity(
    tableName = "asset_cashflows",
    foreignKeys = [ForeignKey(entity = AssetEntity::class, parentColumns = ["id"], childColumns = ["assetId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["assetId", "epochDay"])]
)
data class AssetCashflowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val assetId: Long,
    /** CONTRIBUTION, WITHDRAWAL, DIVIDEND. */
    val kind: String,
    val amountSen: Long,
    val epochDay: Long,
    val note: String
)

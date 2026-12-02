package com.diniy.duit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Schema v15 (duit. 12). Assets are things the user owns that are NOT wallets (EPF, ASB, gold, property...),
 * so net worth never counts a wallet balance twice. Liabilities stay in the existing debts / paylater tables.
 */
@Entity(tableName = "assets", indices = [Index(value = ["isArchived", "type"])])
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** [com.diniy.duit.domain.wealth.AssetType] name. */
    val type: String,
    val valueSen: Long,
    /** What the user put in (cost basis); null when unknown. */
    val investedSen: Long?,
    val note: String,
    val isArchived: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

/** One manual valuation per asset per day, used for history charts. */
@Entity(
    tableName = "asset_valuations",
    foreignKeys = [ForeignKey(entity = AssetEntity::class, parentColumns = ["id"], childColumns = ["assetId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["assetId", "epochDay"], unique = true)]
)
data class AssetValuationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val assetId: Long,
    val epochDay: Long,
    val valueSen: Long
)

/**
 * A money movement detected from a bank / e-wallet notification, waiting for review.
 * Privacy: the raw notification text is never stored, only the parsed fields and a one-way fingerprint.
 */
@Entity(
    tableName = "automation_inbox",
    indices = [Index(value = ["fingerprint"], unique = true), Index(value = ["status", "postedAtEpochMs"])]
)
data class AutomationInboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val providerKey: String,
    /** EXPENSE or INCOME. */
    val direction: String,
    val amountSen: Long,
    val merchant: String,
    val postedAtEpochMs: Long,
    /** SHA-256 of provider + amount + merchant + minute; blocks duplicate notifications. */
    val fingerprint: String,
    /** PENDING, ACCEPTED, DISMISSED. */
    val status: String,
    val suggestedCategoryId: Long?,
    val suggestedWalletId: Long?,
    val transactionId: Long?,
    /** 0-100. */
    val confidence: Int,
    val createdAtEpochMs: Long,
    /** [com.diniy.duit.domain.automation.Kind] name (schema v16). */
    @androidx.room.ColumnInfo(defaultValue = "PAYMENT")
    val kind: String = "PAYMENT",
    /** Card matched from "card ending 1234" in the notification (schema v17); only when exactly one card matches. */
    val cardId: Long? = null
)

/** "If the merchant contains [matchText], use this category / wallet." USER rules win over LEARNED ones. */
@Entity(tableName = "automation_rules", indices = [Index(value = ["matchText"], unique = true)])
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Lower-case merchant fragment. */
    val matchText: String,
    val categoryId: Long?,
    val walletId: Long?,
    /** USER or LEARNED. */
    val source: String,
    val isEnabled: Boolean,
    val createdAtEpochMs: Long
)

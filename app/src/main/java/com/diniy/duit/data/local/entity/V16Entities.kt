package com.diniy.duit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Schema v16 (duit. 12): Business Spaces and Life & Family records.
 * Business data lives only in biz_* tables, so it can never mix with the personal ledger (wallets/transactions).
 */

@Entity(tableName = "biz_spaces")
data class BizSpaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val registrationNo: String,
    /** SST rate applied to new invoices (bps); 0 when not registered. */
    val defaultTaxBps: Int,
    val isArchived: Boolean,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "biz_parties",
    foreignKeys = [ForeignKey(entity = BizSpaceEntity::class, parentColumns = ["id"], childColumns = ["spaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["spaceId", "kind"])]
)
data class BizPartyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val spaceId: Long,
    /** CUSTOMER or SUPPLIER. */
    val kind: String,
    val name: String,
    val contact: String,
    val note: String
)

@Entity(
    tableName = "biz_items",
    foreignKeys = [ForeignKey(entity = BizSpaceEntity::class, parentColumns = ["id"], childColumns = ["spaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["spaceId"])]
)
data class BizItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val spaceId: Long,
    val name: String,
    val costSen: Long,
    val priceSen: Long,
    /** Stock in thousandths of a unit (1 unit = 1000), so fractional quantities stay exact. */
    val stockMilli: Long,
    val isArchived: Boolean
)

@Entity(
    tableName = "biz_documents",
    foreignKeys = [
        ForeignKey(entity = BizSpaceEntity::class, parentColumns = ["id"], childColumns = ["spaceId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BizPartyEntity::class, parentColumns = ["id"], childColumns = ["partyId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index(value = ["spaceId", "kind", "number"], unique = true), Index(value = ["partyId"]), Index(value = ["spaceId", "issueEpochDay"])]
)
data class BizDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val spaceId: Long,
    /** INVOICE, QUOTATION, BILL (from a supplier) or CLAIM (expense claim). */
    val kind: String,
    val number: String,
    val partyId: Long?,
    val issueEpochDay: Long,
    val dueEpochDay: Long?,
    /** OPEN, PAID, VOID (quotations: OPEN, ACCEPTED, VOID). */
    val status: String,
    val subtotalSen: Long,
    val taxBps: Int,
    val taxSen: Long,
    val totalSen: Long,
    val paidSen: Long,
    val note: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "biz_lines",
    foreignKeys = [
        ForeignKey(entity = BizDocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BizItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index(value = ["documentId"]), Index(value = ["itemId"])]
)
data class BizLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val documentId: Long,
    val itemId: Long?,
    val description: String,
    val quantityMilli: Long,
    val unitPriceSen: Long,
    val lineTotalSen: Long
)

/** Cash movements: payments received/made against documents, and quick cash sales/expenses. */
@Entity(
    tableName = "biz_entries",
    foreignKeys = [
        ForeignKey(entity = BizSpaceEntity::class, parentColumns = ["id"], childColumns = ["spaceId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BizDocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["spaceId", "epochDay"]), Index(value = ["documentId"])]
)
data class BizEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val spaceId: Long,
    /** CASH_SALE, CASH_EXPENSE, RECEIPT (money in for an invoice), PAYMENT (money out for a bill or claim). */
    val kind: String,
    val documentId: Long?,
    val category: String,
    val amountSen: Long,
    /** Cost of goods for cash sales from stock, so margin is exact. */
    val costSen: Long,
    val epochDay: Long,
    val note: String,
    val createdAtEpochMs: Long
)

/** Life & Family: wishlist items, journal notes, event/travel budgets, group expenses and no-spend challenges. */
@Entity(tableName = "life_items", indices = [Index(value = ["kind", "status"])])
data class LifeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** WISHLIST, JOURNAL, EVENT, GROUP, NO_SPEND. */
    val kind: String,
    val title: String,
    val amountSen: Long?,
    val startEpochDay: Long?,
    val endEpochDay: Long?,
    /** Comma-separated member names for GROUP; free text otherwise. */
    val members: String,
    val status: String,
    val note: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "life_entries",
    foreignKeys = [ForeignKey(entity = LifeItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["itemId"])]
)
data class LifeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long,
    val amountSen: Long,
    /** Who paid (GROUP); empty otherwise. */
    val person: String,
    val note: String,
    val epochDay: Long
)

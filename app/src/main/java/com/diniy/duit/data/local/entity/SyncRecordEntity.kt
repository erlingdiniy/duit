package com.diniy.duit.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * Schema v19 (duit. 12): a stable, device-independent identity for every ledger row, kept by SQLite triggers
 * (see [com.diniy.duit.data.local.SyncRecords]). Rows keep their local auto-increment ids; [syncId] is what two
 * devices can agree on. [deleted] rows are tombstones so a merge can tell "deleted here" from "never existed".
 * Holds no financial data: table name, local row id, a random id and a timestamp.
 */
@Entity(
    tableName = "sync_records",
    primaryKeys = ["tableName", "rowId"],
    indices = [Index(value = ["syncId"], unique = true)]
)
data class SyncRecordEntity(
    val tableName: String,
    val rowId: Long,
    /** 32 lowercase hex chars (128 random bits). */
    val syncId: String,
    val updatedAtMs: Long,
    val deleted: Boolean
)

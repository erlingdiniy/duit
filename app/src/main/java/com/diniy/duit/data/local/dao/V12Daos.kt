package com.diniy.duit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.diniy.duit.data.local.entity.AssetEntity
import com.diniy.duit.data.local.entity.AssetValuationEntity
import com.diniy.duit.data.local.entity.AutomationInboxEntity
import com.diniy.duit.data.local.entity.AutomationRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets WHERE isArchived = 0 ORDER BY valueSen DESC")
    fun observeActive(): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun get(id: Long): AssetEntity?

    @Upsert
    suspend fun upsert(asset: AssetEntity): Long

    @Query("DELETE FROM assets WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putValuation(valuation: AssetValuationEntity)

    @Query("SELECT * FROM asset_valuations ORDER BY epochDay ASC")
    fun observeValuations(): Flow<List<AssetValuationEntity>>

    @Query("SELECT * FROM asset_cashflows ORDER BY epochDay ASC, id ASC")
    fun observeCashflows(): Flow<List<com.diniy.duit.data.local.entity.AssetCashflowEntity>>

    @Insert suspend fun insertCashflow(flow: com.diniy.duit.data.local.entity.AssetCashflowEntity): Long

    @Query("DELETE FROM asset_cashflows WHERE id = :id") suspend fun deleteCashflow(id: Long)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_inbox WHERE status = 'PENDING' ORDER BY postedAtEpochMs DESC")
    fun observePending(): Flow<List<AutomationInboxEntity>>

    @Query("SELECT * FROM automation_inbox ORDER BY postedAtEpochMs DESC LIMIT 200")
    fun observeRecent(): Flow<List<AutomationInboxEntity>>

    @Query("SELECT * FROM automation_inbox WHERE id = :id")
    suspend fun get(id: Long): AutomationInboxEntity?

    /** Returns -1 when the fingerprint already exists (duplicate notification). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(item: AutomationInboxEntity): Long

    @Query("UPDATE automation_inbox SET status = :status, transactionId = :transactionId WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, transactionId: Long?)

    @Query("DELETE FROM automation_inbox WHERE status != 'PENDING' AND createdAtEpochMs < :beforeEpochMs")
    suspend fun pruneReviewed(beforeEpochMs: Long)

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1")
    suspend fun enabledRules(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rules ORDER BY source DESC, matchText ASC")
    fun observeRules(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules WHERE matchText = :matchText")
    suspend fun ruleFor(matchText: String): AutomationRuleEntity?

    @Upsert
    suspend fun upsertRule(rule: AutomationRuleEntity): Long

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteRule(id: Long)
}

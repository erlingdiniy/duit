package com.diniy.duit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM cards WHERE isArchived = 0 ORDER BY kind, name COLLATE NOCASE")
    fun observeCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE isArchived = 0") suspend fun activeCards(): List<CardEntity>

    @Query("SELECT * FROM cards") suspend fun allCards(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE id = :id") suspend fun getCard(id: Long): CardEntity?

    @Upsert suspend fun upsertCard(card: CardEntity): Long

    @Query("SELECT * FROM card_entries ORDER BY epochDay DESC, id DESC")
    fun observeEntries(): Flow<List<CardEntryEntity>>

    @Query("SELECT * FROM card_entries WHERE cardId = :cardId ORDER BY epochDay ASC, id ASC")
    suspend fun entriesFor(cardId: Long): List<CardEntryEntity>

    /** -1 when the submissionId already exists (duplicate). */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertEntry(entry: CardEntryEntity): Long

    @Query("DELETE FROM card_entries WHERE id = :id") suspend fun deleteEntry(id: Long)
}

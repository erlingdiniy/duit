package com.diniy.duit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.diniy.duit.data.local.entity.BizDocumentEntity
import com.diniy.duit.data.local.entity.BizEntryEntity
import com.diniy.duit.data.local.entity.BizItemEntity
import com.diniy.duit.data.local.entity.BizLineEntity
import com.diniy.duit.data.local.entity.BizPartyEntity
import com.diniy.duit.data.local.entity.BizSpaceEntity
import com.diniy.duit.data.local.entity.LifeEntryEntity
import com.diniy.duit.data.local.entity.LifeItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BizDao {
    @Query("SELECT * FROM biz_spaces WHERE isArchived = 0 ORDER BY id ASC")
    fun observeSpaces(): Flow<List<BizSpaceEntity>>

    @Upsert suspend fun upsertSpace(space: BizSpaceEntity): Long

    @Query("DELETE FROM biz_spaces WHERE id = :id") suspend fun deleteSpace(id: Long)

    @Query("SELECT * FROM biz_parties WHERE spaceId = :spaceId ORDER BY name COLLATE NOCASE")
    fun observeParties(spaceId: Long): Flow<List<BizPartyEntity>>

    @Upsert suspend fun upsertParty(party: BizPartyEntity): Long

    @Query("DELETE FROM biz_parties WHERE id = :id") suspend fun deleteParty(id: Long)

    @Query("SELECT * FROM biz_items WHERE spaceId = :spaceId AND isArchived = 0 ORDER BY name COLLATE NOCASE")
    fun observeItems(spaceId: Long): Flow<List<BizItemEntity>>

    @Query("SELECT * FROM biz_items WHERE id = :id") suspend fun getItem(id: Long): BizItemEntity?

    @Upsert suspend fun upsertItem(item: BizItemEntity): Long

    @Query("UPDATE biz_items SET stockMilli = stockMilli + :deltaMilli WHERE id = :id")
    suspend fun adjustStock(id: Long, deltaMilli: Long)

    @Query("SELECT * FROM biz_documents WHERE spaceId = :spaceId ORDER BY issueEpochDay DESC, id DESC")
    fun observeDocuments(spaceId: Long): Flow<List<BizDocumentEntity>>

    @Query("SELECT * FROM biz_documents WHERE id = :id") suspend fun getDocument(id: Long): BizDocumentEntity?

    @Query("SELECT COUNT(*) FROM biz_documents WHERE spaceId = :spaceId AND kind = :kind")
    suspend fun countDocuments(spaceId: Long, kind: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertDocument(doc: BizDocumentEntity): Long

    @Upsert suspend fun updateDocument(doc: BizDocumentEntity)

    @Insert suspend fun insertLines(lines: List<BizLineEntity>)

    @Query("SELECT * FROM biz_lines WHERE documentId = :documentId ORDER BY id ASC")
    suspend fun linesFor(documentId: Long): List<BizLineEntity>

    @Query("SELECT * FROM biz_entries WHERE spaceId = :spaceId ORDER BY epochDay DESC, id DESC")
    fun observeEntries(spaceId: Long): Flow<List<BizEntryEntity>>

    @Insert suspend fun insertEntry(entry: BizEntryEntity): Long

    @Query("DELETE FROM biz_entries WHERE id = :id") suspend fun deleteEntry(id: Long)

    @Transaction
    suspend fun createDocument(doc: BizDocumentEntity, lines: List<BizLineEntity>): Long {
        val id = insertDocument(doc)
        insertLines(lines.map { it.copy(documentId = id) })
        return id
    }
}

@Dao
interface LifeDao {
    @Query("SELECT * FROM life_items WHERE kind = :kind ORDER BY createdAtEpochMs DESC")
    fun observeItems(kind: String): Flow<List<LifeItemEntity>>

    @Query("SELECT * FROM life_items WHERE id = :id") suspend fun getItem(id: Long): LifeItemEntity?

    @Upsert suspend fun upsertItem(item: LifeItemEntity): Long

    @Query("DELETE FROM life_items WHERE id = :id") suspend fun deleteItem(id: Long)

    @Query("SELECT * FROM life_entries ORDER BY epochDay DESC, id DESC")
    fun observeEntries(): Flow<List<LifeEntryEntity>>

    @Insert suspend fun insertEntry(entry: LifeEntryEntity): Long

    @Query("DELETE FROM life_entries WHERE id = :id") suspend fun deleteEntry(id: Long)
}

package com.example.core.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY lastOpenedAt DESC")
    fun observeAll(): Flow<List<DocumentRecord>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DocumentRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: DocumentRecord): Long

    @Update
    suspend fun update(doc: DocumentRecord)

    @Delete
    suspend fun delete(doc: DocumentRecord)

    @Query("UPDATE documents SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("UPDATE documents SET lastOpenedAt = :time WHERE id = :id")
    suspend fun touchOpened(id: Long, time: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET name = :newName, folder = :folder WHERE id = :id")
    suspend fun updateMeta(id: Long, newName: String, folder: String)
}

@Dao
interface SignatureDao {
    @Query("SELECT * FROM signatures ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SignatureProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: SignatureProfile): Long

    @Delete
    suspend fun delete(profile: SignatureProfile)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE documentId = :docId ORDER BY pageIndex ASC")
    fun observeForDocument(docId: Long): Flow<List<DocumentBookmark>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: DocumentBookmark): Long

    @Delete
    suspend fun delete(bookmark: DocumentBookmark)
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiMessageEntity): Long

    @Query("DELETE FROM ai_messages")
    suspend fun clearAll()
}

package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentDocumentDao {
  @Query("SELECT * FROM recent_documents ORDER BY lastOpenedAt DESC")
  fun observeRecentDocuments(): Flow<List<RecentDocumentEntity>>

  @Query("SELECT * FROM recent_documents WHERE uriString = :uriString LIMIT 1")
  suspend fun getDocument(uriString: String): RecentDocumentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDocument(document: RecentDocumentEntity)

  @Query("UPDATE recent_documents SET lastReadPage = :pageIndex, lastOpenedAt = :openedAt WHERE uriString = :uriString")
  suspend fun updateLastReadPage(uriString: String, pageIndex: Int, openedAt: Long)

  @Query("DELETE FROM recent_documents WHERE uriString = :uriString")
  suspend fun deleteDocument(uriString: String)
}

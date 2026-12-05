package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_documents")
data class RecentDocumentEntity(
  @PrimaryKey val uriString: String,
  val title: String,
  val pageCount: Int,
  val lastReadPage: Int,
  val lastOpenedAt: Long,
)

package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [RecentDocumentEntity::class], version = 1, exportSchema = false)
abstract class NoirFolioDatabase : RoomDatabase() {
  abstract fun recentDocumentDao(): RecentDocumentDao

  companion object {
    @Volatile
    private var INSTANCE: NoirFolioDatabase? = null

    fun getInstance(context: Context): NoirFolioDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          NoirFolioDatabase::class.java,
          "noirfolio.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}

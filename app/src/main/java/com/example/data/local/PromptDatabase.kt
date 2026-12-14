package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PromptEntity::class], version = 1, exportSchema = false)
abstract class PromptDatabase : RoomDatabase() {
  abstract fun promptDao(): PromptDao

  companion object {
    private const val DATABASE_NAME = "promptforge_local.db"

    @Volatile private var instance: PromptDatabase? = null

    fun getInstance(context: Context): PromptDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                PromptDatabase::class.java,
                DATABASE_NAME,
              )
              .build()
              .also { instance = it }
        }
    }
  }
}

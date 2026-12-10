package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    LevelProgressEntity::class,
    DailyCompletionEntity::class,
    AchievementEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class MalixDatabase : RoomDatabase() {
  abstract fun malixDao(): MalixDao

  companion object {
    @Volatile
    private var INSTANCE: MalixDatabase? = null

    fun getInstance(context: Context): MalixDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MalixDatabase::class.java,
          "malix_arrow_db",
        ).build().also { INSTANCE = it }
      }
  }
}

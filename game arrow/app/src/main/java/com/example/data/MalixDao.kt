package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MalixDao {

  @Query("SELECT * FROM level_progress ORDER BY levelId ASC")
  fun observeLevelProgress(): Flow<List<LevelProgressEntity>>

  @Query("SELECT * FROM level_progress WHERE levelId = :levelId LIMIT 1")
  suspend fun getLevelProgress(levelId: Int): LevelProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLevelProgress(entity: LevelProgressEntity)

  @Query("SELECT * FROM daily_completions ORDER BY dateKey DESC")
  fun observeDailyCompletions(): Flow<List<DailyCompletionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyCompletion(entity: DailyCompletionEntity)

  @Query("SELECT * FROM achievements")
  fun observeAchievements(): Flow<List<AchievementEntity>>

  @Query("SELECT * FROM achievements WHERE id = :id LIMIT 1")
  suspend fun getAchievement(id: String): AchievementEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAchievement(entity: AchievementEntity)

  @Query("DELETE FROM level_progress")
  suspend fun clearLevels()

  @Query("DELETE FROM daily_completions")
  suspend fun clearDaily()

  @Query("DELETE FROM achievements")
  suspend fun clearAchievements()
}

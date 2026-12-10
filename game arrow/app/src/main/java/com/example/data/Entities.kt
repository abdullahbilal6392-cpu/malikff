package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
  @PrimaryKey val levelId: Int,
  val stars: Int,
  val bestMoves: Int,
  val bestScore: Int,
  val completedAt: Long,
)

@Entity(tableName = "daily_completions")
data class DailyCompletionEntity(
  @PrimaryKey val dateKey: String,
  val moves: Int,
  val score: Int,
  val completedAt: Long,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
  @PrimaryKey val id: String,
  val progress: Int,
  val target: Int,
  val unlockedAt: Long?,
)

data class AchievementDef(
  val id: String,
  val title: String,
  val description: String,
  val target: Int,
  val rewardHints: Int,
)

object AchievementCatalog {
  val all: List<AchievementDef> = listOf(
    AchievementDef(
      id = "first_flight",
      title = "First Flight",
      description = "Clear your very first Malix Arrow puzzle.",
      target = 1,
      rewardHints = 1,
    ),
    AchievementDef(
      id = "tactician_5",
      title = "Sharp Tactician",
      description = "Earn 3 stars on 5 different levels.",
      target = 5,
      rewardHints = 2,
    ),
    AchievementDef(
      id = "chapter_1_clear",
      title = "Sky Navigator",
      description = "Complete 10 levels in Chapter 1.",
      target = 10,
      rewardHints = 2,
    ),
    AchievementDef(
      id = "clockwork_25",
      title = "Clockwork Precision",
      description = "Perform 25 smart 90° rotations.",
      target = 25,
      rewardHints = 1,
    ),
    AchievementDef(
      id = "keysmith",
      title = "Master Keysmith",
      description = "Complete 5 levels in Chapter 3 (Platinum).",
      target = 5,
      rewardHints = 2,
    ),
    AchievementDef(
      id = "prism_architect",
      title = "Prism Architect",
      description = "Complete 5 levels in Chapter 4 (Master).",
      target = 5,
      rewardHints = 2,
    ),
    AchievementDef(
      id = "daily_streak_3",
      title = "Daily Challenger",
      description = "Complete 3 Daily Challenges.",
      target = 3,
      rewardHints = 2,
    ),
    AchievementDef(
      id = "score_5000",
      title = "Grand Strategist",
      description = "Reach 5,000 cumulative campaign points.",
      target = 5000,
      rewardHints = 3,
    ),
  )
}

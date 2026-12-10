package com.example.data

import com.example.game.LevelCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.math.max

class GameRepository(
  private val dao: MalixDao,
  val prefs: PlayerPreferencesRepository,
) {
  val levelProgress: Flow<List<LevelProgressEntity>> = dao.observeLevelProgress()
  val dailyCompletions: Flow<List<DailyCompletionEntity>> = dao.observeDailyCompletions()
  val achievements: Flow<List<AchievementEntity>> = dao.observeAchievements()

  suspend fun recordLevelWin(
    levelId: Int,
    stars: Int,
    moves: Int,
    score: Int,
  ): List<AchievementDef> {
    val now = System.currentTimeMillis()
    val existing = dao.getLevelProgress(levelId)
    val merged = LevelProgressEntity(
      levelId = levelId,
      stars = max(existing?.stars ?: 0, stars),
      bestMoves = if (existing == null) moves else minOf(existing.bestMoves, moves),
      bestScore = max(existing?.bestScore ?: 0, score),
      completedAt = now,
    )
    dao.upsertLevelProgress(merged)

    // Bonus hint the first time a player earns 3 stars on a level.
    if ((existing?.stars ?: 0) < 3 && stars == 3) {
      prefs.addHints(1)
    }

    return evaluateAchievements()
  }

  suspend fun recordDailyWin(
    dateKey: String,
    moves: Int,
    score: Int,
  ): List<AchievementDef> {
    val now = System.currentTimeMillis()
    dao.upsertDailyCompletion(
      DailyCompletionEntity(
        dateKey = dateKey,
        moves = moves,
        score = score,
        completedAt = now,
      )
    )
    prefs.addHints(1)
    return evaluateAchievements()
  }

  suspend fun recordRotation(): List<AchievementDef> {
    prefs.incrementRotations()
    return evaluateAchievements()
  }

  suspend fun evaluateAchievements(): List<AchievementDef> {
    val allLevels = dao.observeLevelProgress().first()
    val allDaily = dao.observeDailyCompletions().first()
    val rotations = prefs.state.value.totalRotations
    val totalScore = allLevels.sumOf { it.bestScore } + allDaily.sumOf { it.score }

    val ch1Done = allLevels.count { it.levelId in 1..50 }
    val ch3Done = allLevels.count { it.levelId in 101..150 }
    val ch4Done = allLevels.count { it.levelId in 151..200 }
    val threeStarCount = allLevels.count { it.stars >= 3 }

    val progressMap = mapOf(
      "first_flight" to allLevels.size.coerceAtMost(1),
      "tactician_5" to threeStarCount,
      "chapter_1_clear" to ch1Done,
      "clockwork_25" to rotations,
      "keysmith" to ch3Done,
      "prism_architect" to ch4Done,
      "daily_streak_3" to allDaily.size,
      "score_5000" to totalScore,
    )

    val newlyUnlocked = mutableListOf<AchievementDef>()
    val now = System.currentTimeMillis()
    for (def in AchievementCatalog.all) {
      val progress = (progressMap[def.id] ?: 0).coerceAtMost(def.target)
      val existing = dao.getAchievement(def.id)
      val wasUnlocked = existing?.unlockedAt != null
      val isUnlockedNow = progress >= def.target
      val unlockedAt = existing?.unlockedAt ?: if (isUnlockedNow) now else null
      dao.upsertAchievement(
        AchievementEntity(
          id = def.id,
          progress = progress,
          target = def.target,
          unlockedAt = unlockedAt,
        )
      )
      if (!wasUnlocked && isUnlockedNow) {
        prefs.addHints(def.rewardHints)
        newlyUnlocked.add(def)
      }
    }
    return newlyUnlocked
  }

  suspend fun resetAllProgress() {
    dao.clearLevels()
    dao.clearDaily()
    dao.clearAchievements()
    prefs.resetAllPreferences()
  }

  fun totalCampaignLevels(): Int = LevelCatalog.levels.size
}

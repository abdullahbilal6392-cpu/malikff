package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ads.AdManager
import com.example.audio.SoundEngine
import com.example.data.AchievementCatalog
import com.example.data.AchievementDef
import com.example.data.AchievementEntity
import com.example.data.DailyCompletionEntity
import com.example.data.GameRepository
import com.example.data.LevelProgressEntity
import com.example.data.PlayerPrefsState
import com.example.game.AgeGroup
import com.example.game.LevelCatalog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AchievementUiItem(
  val def: AchievementDef,
  val progress: Int,
  val unlocked: Boolean,
)

data class AppDashboardState(
  val prefs: PlayerPrefsState = PlayerPrefsState(),
  val levelProgressMap: Map<Int, LevelProgressEntity> = emptyMap(),
  val dailyCompletions: List<DailyCompletionEntity> = emptyList(),
  val achievements: List<AchievementUiItem> = emptyList(),
  val todayDateKey: String = currentDateKey(),
  val todayDailyCompleted: Boolean = false,
  val totalStars: Int = 0,
  val maxStars: Int = LevelCatalog.levels.size * 3,
  val totalScore: Int = 0,
  val recommendedLevelId: Int = 1,
)

fun currentDateKey(): String =
  SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

class MainViewModel(
  private val repository: GameRepository,
  private val soundEngine: SoundEngine,
  private val adManager: AdManager,
) : ViewModel() {

  val dashboardState: StateFlow<AppDashboardState> = combine(
    repository.prefs.state,
    repository.levelProgress,
    repository.dailyCompletions,
    repository.achievements,
  ) { prefs, levels, dailies, achList ->
    val progressMap = levels.associateBy { it.levelId }
    val achMap = achList.associateBy { it.id }
    val achItems = AchievementCatalog.all.map { def ->
      val entity = achMap[def.id]
      AchievementUiItem(
        def = def,
        progress = entity?.progress ?: 0,
        unlocked = entity?.unlockedAt != null,
      )
    }

    val todayKey = currentDateKey()
    val todayDone = dailies.any { it.dateKey == todayKey }
    val totalStars = levels.sumOf { it.stars }
    val totalScore = levels.sumOf { it.bestScore } + dailies.sumOf { it.score }

    // Recommend next uncompleted level starting from the player's age-group default tier, or next overall
    val tierStartId = when (prefs.ageGroup.defaultTier) {
      com.example.game.DifficultyTier.STARTER -> 1
      com.example.game.DifficultyTier.CLASSIC -> 51
      com.example.game.DifficultyTier.TACTICIAN -> 101
      com.example.game.DifficultyTier.MASTER -> 151
      com.example.game.DifficultyTier.GRANDMASTER -> 201
    }
    val nextFromTier = LevelCatalog.levels
      .filter { it.id >= tierStartId }
      .firstOrNull { !progressMap.containsKey(it.id) }
      ?.id
    val nextOverall = LevelCatalog.levels
      .firstOrNull { !progressMap.containsKey(it.id) }
      ?.id
    val recommended = nextFromTier ?: nextOverall ?: 1

    AppDashboardState(
      prefs = prefs,
      levelProgressMap = progressMap,
      dailyCompletions = dailies,
      achievements = achItems,
      todayDateKey = todayKey,
      todayDailyCompleted = todayDone,
      totalStars = totalStars,
      totalScore = totalScore,
      recommendedLevelId = recommended,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = AppDashboardState(prefs = repository.prefs.state.value),
  )

  fun completeOnboarding(nickname: String, ageGroup: AgeGroup) {
    soundEngine.playUnlock()
    repository.prefs.completeOnboarding(nickname, ageGroup)
    val prefs = repository.prefs.state.value
    adManager.updateConsentAndAge(ageGroup, prefs.nonPersonalizedAdsOnly, prefs.reducedAdsMode)
  }

  fun updateProfile(nickname: String, ageGroup: AgeGroup) {
    soundEngine.playTap()
    repository.prefs.updateProfile(nickname, ageGroup)
    val prefs = repository.prefs.state.value
    adManager.updateConsentAndAge(ageGroup, prefs.nonPersonalizedAdsOnly, prefs.reducedAdsMode)
  }

  fun setSfx(enabled: Boolean) {
    repository.prefs.setSfxEnabled(enabled)
    val p = repository.prefs.state.value
    soundEngine.updateSettings(enabled, p.musicEnabled)
    if (enabled) soundEngine.playTap()
  }

  fun setMusic(enabled: Boolean) {
    repository.prefs.setMusicEnabled(enabled)
    val p = repository.prefs.state.value
    soundEngine.updateSettings(p.sfxEnabled, enabled)
    soundEngine.playTap()
  }

  fun setHaptics(enabled: Boolean) {
    repository.prefs.setHapticsEnabled(enabled)
    soundEngine.playTap()
  }

  fun setDarkMode(enabled: Boolean) {
    repository.prefs.setDarkModeEnabled(enabled)
    soundEngine.playTap()
  }

  fun setPathPreview(enabled: Boolean) {
    repository.prefs.setPathPreviewEnabled(enabled)
    soundEngine.playTap()
  }

  fun setNonPersonalizedAds(enabled: Boolean) {
    repository.prefs.setNonPersonalizedAdsOnly(enabled)
    val p = repository.prefs.state.value
    adManager.updateConsentAndAge(p.ageGroup, enabled, p.reducedAdsMode)
    soundEngine.playTap()
  }

  fun setReducedAds(enabled: Boolean) {
    repository.prefs.setReducedAdsMode(enabled)
    val p = repository.prefs.state.value
    adManager.updateConsentAndAge(p.ageGroup, p.nonPersonalizedAdsOnly, enabled)
    soundEngine.playTap()
  }

  fun resetAllProgress() {
    soundEngine.playTap()
    viewModelScope.launch {
      repository.resetAllProgress()
    }
  }

  class Factory(
    private val repository: GameRepository,
    private val soundEngine: SoundEngine,
    private val adManager: AdManager,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      MainViewModel(repository, soundEngine, adManager) as T
  }
}

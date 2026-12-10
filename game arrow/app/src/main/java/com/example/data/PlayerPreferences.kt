package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.game.AgeGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlayerPrefsState(
  val isOnboarded: Boolean = false,
  val nickname: String = "",
  val ageGroup: AgeGroup = AgeGroup.AGE_18_PLUS,
  val sfxEnabled: Boolean = true,
  val musicEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val darkModeEnabled: Boolean = false,
  val pathPreviewEnabled: Boolean = true,
  val nonPersonalizedAdsOnly: Boolean = false,
  val reducedAdsMode: Boolean = false,
  val hintsRemaining: Int = 3,
  val totalRotations: Int = 0,
)

class PlayerPreferencesRepository(context: Context) {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences("malix_arrow_prefs", Context.MODE_PRIVATE)

  private val _state = MutableStateFlow(load())
  val state: StateFlow<PlayerPrefsState> = _state.asStateFlow()

  private fun load(): PlayerPrefsState =
    PlayerPrefsState(
      isOnboarded = prefs.getBoolean(KEY_ONBOARDED, false),
      nickname = prefs.getString(KEY_NICKNAME, "") ?: "",
      ageGroup = AgeGroup.fromId(prefs.getString(KEY_AGE_GROUP, null)),
      sfxEnabled = prefs.getBoolean(KEY_SFX, true),
      musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
      hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
      darkModeEnabled = prefs.getBoolean(KEY_DARK_MODE, false),
      pathPreviewEnabled = prefs.getBoolean(KEY_PATH_PREVIEW, true),
      nonPersonalizedAdsOnly = prefs.getBoolean(KEY_NPA, false),
      reducedAdsMode = prefs.getBoolean(KEY_REDUCED_ADS, false),
      hintsRemaining = prefs.getInt(KEY_HINTS, 3),
      totalRotations = prefs.getInt(KEY_ROTATIONS, 0),
    )

  fun completeOnboarding(nickname: String, ageGroup: AgeGroup) {
    val cleanNick = nickname.trim().take(16)
    val npaDefault = ageGroup.isChildDirected || ageGroup.isUnderAgeOfConsent
    prefs.edit {
      putBoolean(KEY_ONBOARDED, true)
      putString(KEY_NICKNAME, cleanNick)
      putString(KEY_AGE_GROUP, ageGroup.id)
      putBoolean(KEY_PATH_PREVIEW, ageGroup.defaultPathPreview)
      putBoolean(KEY_NPA, npaDefault)
    }
    _state.update {
      it.copy(
        isOnboarded = true,
        nickname = cleanNick,
        ageGroup = ageGroup,
        pathPreviewEnabled = ageGroup.defaultPathPreview,
        nonPersonalizedAdsOnly = npaDefault,
      )
    }
  }

  fun updateProfile(nickname: String, ageGroup: AgeGroup) {
    val cleanNick = nickname.trim().take(16)
    prefs.edit {
      putString(KEY_NICKNAME, cleanNick)
      putString(KEY_AGE_GROUP, ageGroup.id)
    }
    _state.update { it.copy(nickname = cleanNick, ageGroup = ageGroup) }
  }

  fun setSfxEnabled(enabled: Boolean) {
    prefs.edit { putBoolean(KEY_SFX, enabled) }
    _state.update { it.copy(sfxEnabled = enabled) }
  }

  fun setMusicEnabled(enabled: Boolean) {
    prefs.edit { putBoolean(KEY_MUSIC, enabled) }
    _state.update { it.copy(musicEnabled = enabled) }
  }

  fun setHapticsEnabled(enabled: Boolean) {
    prefs.edit { putBoolean(KEY_HAPTICS, enabled) }
    _state.update { it.copy(hapticsEnabled = enabled) }
  }

  fun setDarkModeEnabled(enabled: Boolean) {
    prefs.edit { putBoolean(KEY_DARK_MODE, enabled) }
    _state.update { it.copy(darkModeEnabled = enabled) }
  }

  fun setPathPreviewEnabled(enabled: Boolean) {
    prefs.edit { putBoolean(KEY_PATH_PREVIEW, enabled) }
    _state.update { it.copy(pathPreviewEnabled = enabled) }
  }

  fun setNonPersonalizedAdsOnly(enabled: Boolean) {
    prefs.edit { putBoolean(KEY_NPA, enabled) }
    _state.update { it.copy(nonPersonalizedAdsOnly = enabled) }
  }

  fun setReducedAdsMode(enabled: Boolean) {
    prefs.edit { putBoolean(KEY_REDUCED_ADS, enabled) }
    _state.update { it.copy(reducedAdsMode = enabled) }
  }

  fun consumeHint(): Boolean {
    val current = _state.value.hintsRemaining
    if (current <= 0) return false
    val next = current - 1
    prefs.edit { putInt(KEY_HINTS, next) }
    _state.update { it.copy(hintsRemaining = next) }
    return true
  }

  fun addHints(amount: Int) {
    if (amount <= 0) return
    val next = (_state.value.hintsRemaining + amount).coerceAtMost(99)
    prefs.edit { putInt(KEY_HINTS, next) }
    _state.update { it.copy(hintsRemaining = next) }
  }

  fun incrementRotations(): Int {
    val next = _state.value.totalRotations + 1
    prefs.edit { putInt(KEY_ROTATIONS, next) }
    _state.update { it.copy(totalRotations = next) }
    return next
  }

  fun resetAllPreferences() {
    prefs.edit { clear() }
    _state.value = load()
  }

  private companion object {
    const val KEY_ONBOARDED = "onboarded"
    const val KEY_NICKNAME = "nickname"
    const val KEY_AGE_GROUP = "age_group"
    const val KEY_SFX = "sfx_enabled"
    const val KEY_MUSIC = "music_enabled"
    const val KEY_HAPTICS = "haptics_enabled"
    const val KEY_DARK_MODE = "dark_mode_enabled"
    const val KEY_PATH_PREVIEW = "path_preview_enabled"
    const val KEY_NPA = "npa_only"
    const val KEY_REDUCED_ADS = "reduced_ads"
    const val KEY_HINTS = "hints_remaining"
    const val KEY_ROTATIONS = "total_rotations"
  }
}

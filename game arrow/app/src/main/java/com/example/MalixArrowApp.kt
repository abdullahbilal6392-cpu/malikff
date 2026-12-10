package com.example

import android.app.Application
import com.example.ads.AdManager
import com.example.audio.SoundEngine
import com.example.data.GameRepository
import com.example.data.MalixDatabase
import com.example.data.PlayerPreferencesRepository

class MalixArrowApp : Application() {

  lateinit var database: MalixDatabase
    private set

  lateinit var preferencesRepository: PlayerPreferencesRepository
    private set

  lateinit var gameRepository: GameRepository
    private set

  lateinit var soundEngine: SoundEngine
    private set

  lateinit var adManager: AdManager
    private set

  override fun onCreate() {
    super.onCreate()
    database = MalixDatabase.getInstance(this)
    preferencesRepository = PlayerPreferencesRepository(this)
    gameRepository = GameRepository(database.malixDao(), preferencesRepository)
    soundEngine = SoundEngine()
    adManager = AdManager(this)

    val prefs = preferencesRepository.state.value
    soundEngine.updateSettings(prefs.sfxEnabled, prefs.musicEnabled)
  }
}

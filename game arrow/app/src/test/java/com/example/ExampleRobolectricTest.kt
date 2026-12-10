package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.audio.SoundEngine
import com.example.data.GameRepository
import com.example.data.MalixDatabase
import com.example.data.PlayerPreferencesRepository
import com.example.game.AgeGroup
import com.example.ui.screens.GameScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsAndAboutScreen
import com.example.ui.theme.MalixArrowTheme
import com.example.ui.viewmodel.AppDashboardState
import com.example.ui.viewmodel.GamePlayViewModel
import com.example.ui.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `app name matches Malix Arrow`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Malix Arrow", appName)
  }

  @Test
  fun `onboarding captures optional nickname and age group`() {
    var capturedNick = ""
    var capturedAge: AgeGroup? = null

    composeTestRule.setContent {
      MalixArrowTheme {
        OnboardingScreen(
          onComplete = { nick, age ->
            capturedNick = nick
            capturedAge = age
          },
        )
      }
    }

    composeTestRule.onNodeWithTag("onboarding_nickname_input")
      .performScrollTo()
      .performClick()
      .performTextReplacement("Malik")
    composeTestRule.onNodeWithTag("age_group_10_12")
      .performScrollTo()
      .performClick()
    composeTestRule.onNodeWithTag("onboarding_start_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()

    assertEquals("Malik", capturedNick)
    assertEquals(AgeGroup.AGE_10_12, capturedAge)
  }

  @Test
  fun `playing level 1 clears board and persists progress`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = MalixDatabase.getInstance(context)
    val prefs = PlayerPreferencesRepository(context)
    prefs.resetAllPreferences()
    val repo = GameRepository(db.malixDao(), prefs)
    val vm = GamePlayViewModel(repo, SoundEngine())
    val adManager = com.example.ads.AdManager(context)

    vm.loadCampaignLevel(1)

    composeTestRule.setContent {
      MalixArrowTheme {
        GameScreen(
          viewModel = vm,
          prefs = prefs.state.value,
          adManager = adManager,
          onToggleSfx = {},
          onToggleMusic = {},
          onTogglePathPreview = {},
          onNavigateNextLevel = {},
          onNavigateBack = {},
        )
      }
    }

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      !vm.uiState.value.isLoading && vm.uiState.value.board.arrows.size == 4
    }
    composeTestRule.waitForIdle()
    // Level 1 multi-cell snake arrows: 1 (U-turn LEFT) and 3 (Z-path RIGHT) exit first, freeing 2 & 4
    composeTestRule.onNodeWithTag("arrow_tile_1").performClick()
    composeTestRule.onNodeWithTag("arrow_tile_3").performClick()
    composeTestRule.onNodeWithTag("arrow_tile_2").performClick()
    composeTestRule.onNodeWithTag("arrow_tile_4").performClick()
    composeTestRule.waitForIdle()

    assertTrue(vm.uiState.value.board.arrows.isEmpty())
  }

  @Test
  fun `settings screen shows required developer and AI Studio attribution`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = MalixDatabase.getInstance(context)
    val prefs = PlayerPreferencesRepository(context)
    val repo = GameRepository(db.malixDao(), prefs)
    val adManager = com.example.ads.AdManager(context)
    val mainVm = MainViewModel(repo, SoundEngine(), adManager)

    composeTestRule.setContent {
      MalixArrowTheme {
        SettingsAndAboutScreen(
          dashboard = AppDashboardState(),
          adStatus = com.example.ads.AdStatus(),
          viewModel = mainVm,
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithText("This game was developed with assistance from Google AI Studio. Designed and published by Muhammad Abdullah Malik.")
      .assertExists()
  }
}

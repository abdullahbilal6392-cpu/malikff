package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsAndAboutScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MalixArrowTheme
import com.example.ui.viewmodel.GamePlayViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.currentDateKey

object Routes {
  const val SPLASH = "splash"
  const val ONBOARDING = "onboarding"
  const val HOME = "home"
  const val LEVELS = "levels/{chapter}"
  const val GAME_CAMPAIGN = "game/campaign/{levelId}"
  const val GAME_DAILY = "game/daily/{dateKey}"
  const val ACHIEVEMENTS = "achievements"
  const val HOW_TO_PLAY = "how_to_play"
  const val SETTINGS = "settings"

  fun levelsRoute(chapter: Int) = "levels/$chapter"
  fun campaignGameRoute(levelId: Int) = "game/campaign/$levelId"
  fun dailyGameRoute(dateKey: String) = "game/daily/$dateKey"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val app = application as MalixArrowApp

    setContent {
      MalixArrowRoot(app = app)
    }
  }
}

@Composable
fun MalixArrowRoot(app: MalixArrowApp) {
  val mainViewModel: MainViewModel = viewModel(
    factory = MainViewModel.Factory(app.gameRepository, app.soundEngine, app.adManager),
  )
  val gameViewModel: GamePlayViewModel = viewModel(
    factory = GamePlayViewModel.Factory(app.gameRepository, app.soundEngine),
  )

  val dashboard by mainViewModel.dashboardState.collectAsStateWithLifecycle()
  val adStatus by app.adManager.status.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          app.soundEngine.onAppForegroundChanged(true)
          gameViewModel.onLifecycleActive(true)
        }
        Lifecycle.Event.ON_PAUSE -> {
          app.soundEngine.onAppForegroundChanged(false)
          gameViewModel.onLifecycleActive(false)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(dashboard.prefs.isOnboarded, dashboard.prefs.reducedAdsMode) {
    val prefs = dashboard.prefs
    if (prefs.isOnboarded && !prefs.reducedAdsMode) {
      app.adManager.initialize(
        ageGroup = prefs.ageGroup,
        nonPersonalized = prefs.nonPersonalizedAdsOnly,
        reducedAds = prefs.reducedAdsMode,
        onDemand = false,
      )
    }
  }

  MalixArrowTheme(darkTheme = dashboard.prefs.darkModeEnabled) {
    val navController = rememberNavController()

    NavHost(
      navController = navController,
      startDestination = Routes.SPLASH,
    ) {
      composable(Routes.SPLASH) {
        SplashScreen(
          onContinue = {
            val dest = if (dashboard.prefs.isOnboarded) Routes.HOME else Routes.ONBOARDING
            navController.navigate(dest) {
              popUpTo(Routes.SPLASH) { inclusive = true }
            }
          },
        )
      }

      composable(Routes.ONBOARDING) {
        OnboardingScreen(
          onComplete = { nick, ageGroup ->
            mainViewModel.completeOnboarding(nick, ageGroup)
            navController.navigate(Routes.HOME) {
              popUpTo(Routes.ONBOARDING) { inclusive = true }
            }
          },
        )
      }

      composable(Routes.HOME) {
        HomeScreen(
          dashboard = dashboard,
          adManager = app.adManager,
          onPlayLevel = { levelId ->
            navController.navigate(Routes.campaignGameRoute(levelId))
          },
          onPlayDaily = {
            navController.navigate(Routes.dailyGameRoute(currentDateKey()))
          },
          onOpenChapter = { ch ->
            navController.navigate(Routes.levelsRoute(ch))
          },
          onOpenHowToPlay = { navController.navigate(Routes.HOW_TO_PLAY) },
          onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
          onOpenSettings = { navController.navigate(Routes.SETTINGS) },
        )
      }

      composable(
        route = Routes.LEVELS,
        arguments = listOf(navArgument("chapter") { type = NavType.IntType }),
      ) { entry ->
        val chapter = entry.arguments?.getInt("chapter") ?: 1
        LevelSelectScreen(
          initialChapter = chapter,
          dashboard = dashboard,
          onSelectLevel = { levelId ->
            navController.navigate(Routes.campaignGameRoute(levelId))
          },
          onBack = { navController.popBackStack() },
        )
      }

      composable(
        route = Routes.GAME_CAMPAIGN,
        arguments = listOf(navArgument("levelId") { type = NavType.IntType }),
      ) { entry ->
        val levelId = entry.arguments?.getInt("levelId") ?: 1
        LaunchedEffect(levelId) {
          gameViewModel.loadCampaignLevel(levelId)
        }
        GameScreen(
          viewModel = gameViewModel,
          prefs = dashboard.prefs,
          adManager = app.adManager,
          onToggleSfx = mainViewModel::setSfx,
          onToggleMusic = mainViewModel::setMusic,
          onTogglePathPreview = mainViewModel::setPathPreview,
          onNavigateNextLevel = { nextId ->
            navController.navigate(Routes.campaignGameRoute(nextId)) {
              popUpTo(Routes.GAME_CAMPAIGN) { inclusive = true }
            }
          },
          onNavigateBack = { navController.popBackStack() },
        )
      }

      composable(
        route = Routes.GAME_DAILY,
        arguments = listOf(navArgument("dateKey") { type = NavType.StringType }),
      ) { entry ->
        val dateKey = entry.arguments?.getString("dateKey") ?: currentDateKey()
        LaunchedEffect(dateKey) {
          gameViewModel.loadDailyLevel(dateKey)
        }
        GameScreen(
          viewModel = gameViewModel,
          prefs = dashboard.prefs,
          adManager = app.adManager,
          onToggleSfx = mainViewModel::setSfx,
          onToggleMusic = mainViewModel::setMusic,
          onTogglePathPreview = mainViewModel::setPathPreview,
          onNavigateNextLevel = { navController.popBackStack() },
          onNavigateBack = { navController.popBackStack() },
        )
      }

      composable(Routes.ACHIEVEMENTS) {
        AchievementsScreen(
          dashboard = dashboard,
          onBack = { navController.popBackStack() },
        )
      }

      composable(Routes.HOW_TO_PLAY) {
        HowToPlayScreen(onBack = { navController.popBackStack() })
      }

      composable(Routes.SETTINGS) {
        SettingsAndAboutScreen(
          dashboard = dashboard,
          adStatus = adStatus,
          viewModel = mainViewModel,
          onBack = { navController.popBackStack() },
        )
      }
    }
  }
}

package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdManager
import com.example.data.PlayerPrefsState
import com.example.game.DifficultyTier
import com.example.game.LevelCatalog
import com.example.game.PuzzleEngine
import androidx.compose.ui.graphics.Color
import com.example.ui.components.PuzzleBoard
import com.example.ui.theme.LocalMalixColors
import com.example.ui.viewmodel.GamePlayUiState
import com.example.ui.viewmodel.GamePlayViewModel
import kotlinx.coroutines.launch

@Composable
fun GameScreen(
  viewModel: GamePlayViewModel,
  prefs: PlayerPrefsState,
  adManager: AdManager,
  onToggleSfx: (Boolean) -> Unit,
  onToggleMusic: (Boolean) -> Unit,
  onTogglePathPreview: (Boolean) -> Unit,
  onNavigateNextLevel: (Int) -> Unit,
  onNavigateBack: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current
  val activity = context as? Activity
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var zoomScale by remember(uiState.level.id) { mutableFloatStateOf(1f) }

  LaunchedEffect(uiState.shakeNonce) {
    if (uiState.shakeNonce > 0 && prefs.hapticsEnabled) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    containerColor = MaterialTheme.colorScheme.background,
    modifier = Modifier.fillMaxSize(),
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .safeDrawingPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      BoxWithConstraints(
        modifier = Modifier
          .widthIn(max = 960.dp)
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        val isWide = maxWidth > 680.dp && maxWidth > maxHeight

        if (isWide) {
          Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier.weight(0.44f),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              GameTopBar(
                uiState = uiState,
                hintsRemaining = prefs.hintsRemaining,
                onBack = onNavigateBack,
                onPause = { viewModel.setPaused(true) },
              )
              BoardStatusPill(uiState = uiState)
              StatusBannerCard(uiState.statusBanner)
              GameControlsDock(
                uiState = uiState,
                hintsRemaining = prefs.hintsRemaining,
                zoomScale = zoomScale,
                onZoomChange = { zoomScale = it },
                onSetRotateMode = viewModel::setRotateMode,
                onUndo = viewModel::undo,
                onHint = viewModel::requestHint,
                onRestart = viewModel::restart,
              )
            }
            Box(
              modifier = Modifier.weight(0.56f),
              contentAlignment = Alignment.Center,
            ) {
              if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.testTag("board_loading"))
              } else {
                PuzzleBoard(
                  board = uiState.board,
                  isRotateMode = uiState.isRotateMode,
                  pathPreviewEnabled = prefs.pathPreviewEnabled,
                  selectedArrowId = uiState.selectedArrowId,
                  hintedAction = uiState.hintedAction,
                  shakeArrowId = uiState.shakeArrowId,
                  shakeNonce = uiState.shakeNonce,
                  blockedPos = uiState.blockedPos,
                  flyingArrow = uiState.flyingArrow,
                  isWon = uiState.isWon,
                  zoomScale = zoomScale,
                  onArrowTap = viewModel::onArrowTapped,
                  onRotateBadgeTap = viewModel::onRotateBadgeTapped,
                  onFlyingAnimationComplete = viewModel::clearFlyingArrow,
                  modifier = Modifier.widthIn(max = 480.dp),
                )
              }
            }
          }
        } else {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              GameTopBar(
                uiState = uiState,
                hintsRemaining = prefs.hintsRemaining,
                onBack = onNavigateBack,
                onPause = { viewModel.setPaused(true) },
              )
              BoardStatusPill(uiState = uiState)
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.testTag("board_loading"))
              } else {
                PuzzleBoard(
                  board = uiState.board,
                  isRotateMode = uiState.isRotateMode,
                  pathPreviewEnabled = prefs.pathPreviewEnabled,
                  selectedArrowId = uiState.selectedArrowId,
                  hintedAction = uiState.hintedAction,
                  shakeArrowId = uiState.shakeArrowId,
                  shakeNonce = uiState.shakeNonce,
                  blockedPos = uiState.blockedPos,
                  flyingArrow = uiState.flyingArrow,
                  isWon = uiState.isWon,
                  zoomScale = zoomScale,
                  onArrowTap = viewModel::onArrowTapped,
                  onRotateBadgeTap = viewModel::onRotateBadgeTapped,
                  onFlyingAnimationComplete = viewModel::clearFlyingArrow,
                  modifier = Modifier.widthIn(max = 440.dp),
                )
              }
            }

            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              StatusBannerCard(uiState.statusBanner)
              GameControlsDock(
                uiState = uiState,
                hintsRemaining = prefs.hintsRemaining,
                zoomScale = zoomScale,
                onZoomChange = { zoomScale = it },
                onSetRotateMode = viewModel::setRotateMode,
                onUndo = viewModel::undo,
                onHint = viewModel::requestHint,
                onRestart = viewModel::restart,
              )
            }
          }
        }
      }
    }
  }

  // Pause Overlay Dialog
  if (uiState.isPaused && !uiState.isWon && !uiState.isGameOver) {
    AlertDialog(
      onDismissRequest = { viewModel.setPaused(false) },
      title = { Text("Game Paused", style = MaterialTheme.typography.headlineSmall) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = if (uiState.isDaily) "Daily Clear" else "Level ${uiState.level.id}: ${uiState.level.title}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Sound Effects", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = prefs.sfxEnabled, onCheckedChange = onToggleSfx)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Ambient Music", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = prefs.musicEnabled, onCheckedChange = onToggleMusic)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Path Preview Helper", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = prefs.pathPreviewEnabled, onCheckedChange = onTogglePathPreview)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { viewModel.setPaused(false) },
          modifier = Modifier.testTag("pause_resume_button"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Resume")
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = {
              viewModel.setPaused(false)
              viewModel.restart()
            },
            modifier = Modifier.testTag("pause_restart_button"),
          ) { Text("Restart") }
          TextButton(
            onClick = {
              viewModel.setPaused(false)
              onNavigateBack()
            },
            modifier = Modifier.testTag("pause_exit_button"),
          ) { Text("Menu") }
        }
      },
    )
  }

  // Game Over Dialog (when 3 hearts are depleted)
  if (uiState.isGameOver) {
    val malixColors = LocalMalixColors.current
    AlertDialog(
      onDismissRequest = {},
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.HeartBroken,
            contentDescription = null,
            tint = malixColors.heartRed,
            modifier = Modifier.size(30.dp),
          )
          Text("Out of Hearts", style = MaterialTheme.typography.headlineSmall)
        }
      },
      text = {
        Text(
          "You hit 3 blocked arrows on ${uiState.level.title}. Retry from the start or watch an optional rewarded ad for +1 Heart to keep going!"
        )
      },
      confirmButton = {
        Button(
          onClick = viewModel::restart,
          modifier = Modifier.testTag("gameover_retry_button"),
        ) {
          Icon(Icons.Rounded.RestartAlt, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Retry Level")
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextButton(
            onClick = {
              adManager.showRewardedForHints(
                activity = activity,
                onRewardGranted = { viewModel.grantSecondChanceHeart() },
                onUnavailable = { message ->
                  scope.launch { snackbarHostState.showSnackbar(message) }
                },
              )
            },
            modifier = Modifier.testTag("gameover_second_chance_button"),
          ) {
            Text("Ad +1 Heart")
          }
          TextButton(onClick = onNavigateBack) {
            Text("Menu")
          }
        }
      },
    )
  }

  // Out of Hints Dialog with Optional Rewarded Ad
  if (uiState.showOutOfHintsDialog) {
    AlertDialog(
      onDismissRequest = viewModel::dismissOutOfHintsDialog,
      title = { Text("Need More Hints?") },
      text = {
        Text(
          "You have 0 hints left. Watch an optional short rewarded video to unlock +2 hints, or earn free hints by earning 3 stars and completing Daily Challenges!"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.dismissOutOfHintsDialog()
            adManager.showRewardedForHints(
              activity = activity,
              onRewardGranted = { bonus -> viewModel.grantRewardedHints(bonus) },
              onUnavailable = { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
              },
            )
          },
          modifier = Modifier.testTag("watch_rewarded_ad_button"),
        ) {
          Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Watch Ad (+2 Hints)")
        }
      },
      dismissButton = {
        TextButton(onClick = viewModel::dismissOutOfHintsDialog) { Text("No Thanks") }
      },
    )
  }

  // Victory Dialog
  if (uiState.isWon) {
    val nextLevelExists = !uiState.isDaily && uiState.level.id < LevelCatalog.levels.size
    val malixColors = LocalMalixColors.current

    AlertDialog(
      onDismissRequest = {},
      title = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_victory_trophy),
            contentDescription = "Victory Trophy",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(84.dp)
              .clip(RoundedCornerShape(20.dp)),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = if (uiState.isDaily) "Daily Cleared!" else "Board Cleared!",
            style = MaterialTheme.typography.headlineSmall,
          )
        }
      },
      text = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (s in 1..3) {
              Icon(
                imageVector = if (s <= uiState.earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = "Star $s",
                tint = if (s <= uiState.earnedStars) malixColors.starGold else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(36.dp),
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SCORE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${uiState.earnedScore}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("MOVES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${uiState.moves}/${uiState.level.parMoves}", style = MaterialTheme.typography.titleLarge)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TIME", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatElapsed(uiState.elapsedSeconds), style = MaterialTheme.typography.titleLarge)
              }
            }
          }
          if (uiState.newlyUnlockedAchievements.isNotEmpty()) {
            Text(
              text = "Unlocked: ${uiState.newlyUnlockedAchievements.joinToString { it.title }}",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = malixColors.keyArrow,
            )
          }
        }
      },
      confirmButton = {
        if (nextLevelExists) {
          Button(
            onClick = {
              adManager.maybeShowInterstitialAfterLevel(activity) {
                onNavigateNextLevel(uiState.level.id + 1)
              }
            },
            modifier = Modifier.testTag("victory_next_button"),
          ) {
            Text("Next Level")
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
          }
        } else {
          Button(
            onClick = {
              adManager.maybeShowInterstitialAfterLevel(activity) {
                onNavigateBack()
              }
            },
            modifier = Modifier.testTag("victory_menu_button"),
          ) { Text("Back to Hub") }
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = viewModel::restart,
            modifier = Modifier.testTag("victory_replay_button"),
          ) { Text("Replay") }
          if (nextLevelExists) {
            TextButton(onClick = onNavigateBack) { Text("Menu") }
          }
        }
      },
    )
  }
}

@Composable
private fun GameTopBar(
  uiState: GamePlayUiState,
  hintsRemaining: Int,
  onBack: () -> Unit,
  onPause: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    IconButton(
      onClick = onBack,
      modifier = Modifier
        .size(48.dp)
        .testTag("game_back_button"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .padding(horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = uiState.level.title,
        style = MaterialTheme.typography.headlineSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = if (uiState.isDaily) {
          "Daily • ${uiState.level.shape.displayName} • ${formatElapsed(uiState.elapsedSeconds)}"
        } else {
          "Level ${uiState.level.id} • ${uiState.level.shape.displayName} • ${formatElapsed(uiState.elapsedSeconds)}"
        },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lightbulb,
            contentDescription = "Hints remaining",
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "$hintsRemaining",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
      Spacer(Modifier.width(4.dp))
      IconButton(
        onClick = onPause,
        modifier = Modifier
          .size(48.dp)
          .testTag("game_pause_button"),
      ) {
        Icon(Icons.Rounded.Pause, contentDescription = "Pause game")
      }
    }
  }
}

/**
 * Floating status pill above the dot-matrix grid matching the reference layout:
 * [ ↗ Remaining ]  [ ♥ ♥ ♥ ]  [ Difficulty ]
 */
@Composable
private fun BoardStatusPill(uiState: GamePlayUiState) {
  val malixColors = LocalMalixColors.current
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    shadowElevation = 3.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.testTag("board_status_pill"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.NearMe,
            contentDescription = "Arrows remaining",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = "${uiState.board.arrows.size}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (i in 1..PuzzleEngine.MAX_HEARTS) {
          val filled = i <= uiState.heartsRemaining
          Icon(
            imageVector = if (filled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (filled) "Heart active" else "Heart lost",
            tint = if (filled) malixColors.heartRed else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      val rankColor = when (uiState.level.tier) {
        DifficultyTier.STARTER -> Color(0xFFB45309)
        DifficultyTier.CLASSIC -> Color(0xFFD97706)
        DifficultyTier.TACTICIAN -> Color(0xFF0284C7)
        DifficultyTier.MASTER -> Color(0xFF7C3AED)
        DifficultyTier.GRANDMASTER -> Color(0xFFE11D48)
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = rankColor.copy(alpha = 0.14f),
      ) {
        Text(
          text = uiState.level.tier.shortBadge,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = rankColor,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
private fun StatusBannerCard(message: String?) {
  AnimatedVisibility(
    visible = !message.isNullOrBlank(),
    enter = fadeIn(),
    exit = fadeOut(),
  ) {
    Card(
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
      ),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = message ?: "",
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
      )
    }
  }
}

@Composable
private fun GameControlsDock(
  uiState: GamePlayUiState,
  hintsRemaining: Int,
  zoomScale: Float,
  onZoomChange: (Float) -> Unit,
  onSetRotateMode: (Boolean) -> Unit,
  onUndo: () -> Unit,
  onHint: () -> Unit,
  onRestart: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Only show Rotate toggle on levels that actually contain Gold Rotatable arrows — keeps standard levels 1-tap simple!
    if (uiState.hasRotatableArrows) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val slideSelected = !uiState.isRotateMode
        Button(
          onClick = { onSetRotateMode(false) },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (slideSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (slideSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
          ),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("mode_slide_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Slide Out", style = MaterialTheme.typography.labelLarge)
        }

        Button(
          onClick = { onSetRotateMode(true) },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (!slideSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (!slideSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
          ),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("mode_rotate_button"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Rotate 90°", style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    // Zoom selector for shaped and dense grids (9x9 up to 21x21 / 100 arrows)
    if (uiState.board.rows >= 9) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.ZoomIn,
          contentDescription = "Board zoom",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        val zoomOptions = if (uiState.board.rows >= 15) {
          listOf(1f to "1×", 1.5f to "1.5×", 2f to "2×", 2.5f to "2.5×")
        } else {
          listOf(1f to "1×", 1.5f to "1.5×", 2f to "2×")
        }
        zoomOptions.forEach { (scale, label) ->
          val active = kotlin.math.abs(zoomScale - scale) < 0.05f
          Surface(
            onClick = { onZoomChange(scale) },
            shape = RoundedCornerShape(12.dp),
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
              .padding(horizontal = 4.dp)
              .testTag("zoom_${label}"),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onUndo,
        enabled = uiState.history.isNotEmpty() && !uiState.isWon && !uiState.isGameOver,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("game_undo_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Undo")
      }

      FilledTonalButton(
        onClick = onHint,
        enabled = !uiState.isWon && !uiState.isGameOver,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("game_hint_button"),
      ) {
        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(if (hintsRemaining > 0) "Hint ($hintsRemaining)" else "Get Hint")
      }

      OutlinedButton(
        onClick = onRestart,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("game_restart_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Reset")
      }
    }
  }
}

private fun formatElapsed(seconds: Int): String {
  val m = seconds / 60
  val s = seconds % 60
  return "%02d:%02d".format(m, s)
}

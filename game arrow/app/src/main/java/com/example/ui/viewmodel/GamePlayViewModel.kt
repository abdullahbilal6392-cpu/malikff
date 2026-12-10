package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.AchievementDef
import com.example.data.GameRepository
import com.example.game.ArrowKind
import com.example.game.ArrowTile
import com.example.game.BlockReason
import com.example.game.BoardState
import com.example.game.DailyPuzzleGenerator
import com.example.game.Direction
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.MoveOutcome
import com.example.game.PuzzleEngine
import com.example.game.PuzzleLevel
import com.example.game.PuzzleSolver
import com.example.game.RayStep
import com.example.game.SolverAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FlyingArrowAnim(
  val arrow: ArrowTile,
  val path: List<RayStep>,
  val exitDirection: Direction,
  val timestamp: Long = System.currentTimeMillis(),
)

data class GamePlayUiState(
  val level: PuzzleLevel = LevelCatalog.levelById(1),
  val isLoading: Boolean = false,
  val isDaily: Boolean = false,
  val dailyDateKey: String? = null,
  val board: BoardState = LevelCatalog.levelById(1).initialBoard,
  val history: List<BoardState> = emptyList(),
  val moves: Int = 0,
  val mistakes: Int = 0,
  val heartsRemaining: Int = PuzzleEngine.MAX_HEARTS,
  val elapsedSeconds: Int = 0,
  val isPaused: Boolean = false,
  val isWon: Boolean = false,
  val isGameOver: Boolean = false,
  val isRotateMode: Boolean = false,
  val hasRotatableArrows: Boolean = false,
  val selectedArrowId: Int? = null,
  val flyingArrow: FlyingArrowAnim? = null,
  val shakeArrowId: Int? = null,
  val shakeNonce: Int = 0,
  val blockedPos: GridPos? = null,
  val statusBanner: String? = null,
  val hintedAction: SolverAction? = null,
  val showOutOfHintsDialog: Boolean = false,
  val earnedStars: Int = 0,
  val earnedScore: Int = 0,
  val newlyUnlockedAchievements: List<AchievementDef> = emptyList(),
)

class GamePlayViewModel(
  private val repository: GameRepository,
  private val soundEngine: SoundEngine,
) : ViewModel() {

  private val _uiState = MutableStateFlow(GamePlayUiState())
  val uiState: StateFlow<GamePlayUiState> = _uiState.asStateFlow()

  private var timerJob: Job? = null
  private var loadJob: Job? = null
  private var isResumed = true

  fun loadCampaignLevel(levelId: Int) {
    loadJob?.cancel()
    _uiState.update { it.copy(isLoading = true) }
    loadJob = viewModelScope.launch {
      val level = withContext(Dispatchers.Default) {
        LevelCatalog.levelById(levelId)
      }
      startLevel(level = level, isDaily = false, dateKey = null)
    }
  }

  fun loadDailyLevel(dateKey: String) {
    loadJob?.cancel()
    _uiState.update { it.copy(isLoading = true) }
    loadJob = viewModelScope.launch {
      val tier = repository.prefs.state.value.ageGroup.defaultTier
      val level = withContext(Dispatchers.Default) {
        DailyPuzzleGenerator.generateForDate(dateKey, tier)
      }
      startLevel(level = level, isDaily = true, dateKey = dateKey)
    }
  }

  private fun startLevel(level: PuzzleLevel, isDaily: Boolean, dateKey: String?) {
    val hasRot = level.initialBoard.arrows.any { it.kind == ArrowKind.ROTATABLE }
    _uiState.value = GamePlayUiState(
      level = level,
      isLoading = false,
      isDaily = isDaily,
      dailyDateKey = dateKey,
      board = level.initialBoard,
      heartsRemaining = PuzzleEngine.MAX_HEARTS,
      hasRotatableArrows = hasRot,
      statusBanner = level.tutorialTip,
    )
    startTimer()
  }

  private fun startTimer() {
    timerJob?.cancel()
    timerJob = viewModelScope.launch {
      while (true) {
        delay(1000L)
        val current = _uiState.value
        if (isResumed && !current.isLoading && !current.isPaused && !current.isWon && !current.isGameOver) {
          _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
        }
      }
    }
  }

  fun onLifecycleActive(active: Boolean) {
    isResumed = active
  }

  fun setPaused(paused: Boolean) {
    soundEngine.playTap()
    _uiState.update { it.copy(isPaused = paused) }
  }

  fun setRotateMode(rotateMode: Boolean) {
    soundEngine.playTap()
    _uiState.update { it.copy(isRotateMode = rotateMode, statusBanner = null) }
  }

  fun onArrowTapped(arrowId: Int) {
    val state = _uiState.value
    if (state.isLoading || state.isPaused || state.isWon || state.isGameOver) return
    val arrow = state.board.arrows.firstOrNull { it.id == arrowId } ?: return

    if (state.isRotateMode) {
      if (arrow.kind == ArrowKind.ROTATABLE) {
        performRotation(arrowId)
      } else {
        soundEngine.playBlocked()
        _uiState.update {
          it.copy(
            shakeArrowId = arrowId,
            shakeNonce = it.shakeNonce + 1,
            selectedArrowId = arrowId,
            statusBanner = "Only Gold arrows rotate 90°. Switch to Slide Out to move this arrow.",
          )
        }
      }
      return
    }

    performSlide(arrowId)
  }

  fun onRotateBadgeTapped(arrowId: Int) {
    val state = _uiState.value
    if (state.isLoading || state.isPaused || state.isWon || state.isGameOver) return
    performRotation(arrowId)
  }

  private fun performRotation(arrowId: Int) {
    val state = _uiState.value
    when (val outcome = PuzzleEngine.rotateArrow(state.board, arrowId)) {
      is MoveOutcome.Rotated -> {
        soundEngine.playRotate()
        _uiState.update {
          it.copy(
            board = outcome.newBoard,
            history = (it.history + state.board).takeLast(30),
            moves = it.moves + 1,
            selectedArrowId = arrowId,
            blockedPos = null,
            hintedAction = null,
            statusBanner = null,
          )
        }
        viewModelScope.launch { repository.recordRotation() }
      }
      else -> Unit
    }
  }

  private fun performSlide(arrowId: Int) {
    val state = _uiState.value
    when (val outcome = PuzzleEngine.trySlideArrow(state.board, arrowId)) {
      is MoveOutcome.Exited -> {
        if (outcome.unlockedLocks) soundEngine.playUnlock() else soundEngine.playSlide()
        val anim = FlyingArrowAnim(
          arrow = outcome.arrow,
          path = outcome.path,
          exitDirection = outcome.exitDirection,
        )
        val won = PuzzleEngine.isCleared(outcome.newBoard)
        val nextMoves = state.moves + 1
        _uiState.update {
          it.copy(
            board = outcome.newBoard,
            history = (it.history + state.board).takeLast(30),
            moves = nextMoves,
            selectedArrowId = null,
            flyingArrow = anim,
            blockedPos = null,
            hintedAction = null,
            statusBanner = if (outcome.unlockedLocks) "Emerald Key cleared! Coral locks unlocked!" else null,
          )
        }
        if (won) {
          handleVictory(nextMoves)
        }
      }
      is MoveOutcome.Blocked -> {
        soundEngine.playBlocked()
        val nextMistakes = state.mistakes + 1
        val nextHearts = (state.heartsRemaining - 1).coerceAtLeast(0)
        val gameOver = nextHearts == 0

        val msg = when (outcome.reason) {
          BlockReason.LOCKED -> "Padlocked! Clear all Emerald Key arrows first."
          BlockReason.STONE ->
            if (outcome.arrow.kind == ArrowKind.ROTATABLE) {
              "Path blocked by slate! Tap Rotate 90° to turn."
            } else {
              "Path blocked by a slate obstacle."
            }
          BlockReason.ARROW ->
            if (outcome.arrow.kind == ArrowKind.ROTATABLE) {
              "Blocked by another arrow—clear the lane or rotate 90°."
            } else {
              "Blocked! Clear the arrow ahead first."
            }
          BlockReason.LOOP -> "Mirror loop detected! Clear another arrow first."
        }
        _uiState.update {
          it.copy(
            mistakes = nextMistakes,
            heartsRemaining = nextHearts,
            isGameOver = gameOver,
            selectedArrowId = arrowId,
            shakeArrowId = arrowId,
            shakeNonce = it.shakeNonce + 1,
            blockedPos = outcome.blockerPos,
            statusBanner = msg,
          )
        }
      }
      else -> Unit
    }
  }

  private fun handleVictory(finalMoves: Int) {
    val snapshot = _uiState.value
    val stars = PuzzleEngine.calculateStars(snapshot.level.parMoves, finalMoves, snapshot.mistakes)
    val score = PuzzleEngine.calculateScore(
      parMoves = snapshot.level.parMoves,
      actualMoves = finalMoves,
      mistakes = snapshot.mistakes,
      elapsedSeconds = snapshot.elapsedSeconds,
      tier = snapshot.level.tier,
    )
    viewModelScope.launch {
      delay(340L)
      soundEngine.playWin()
      val unlocked = if (snapshot.isDaily && snapshot.dailyDateKey != null) {
        repository.recordDailyWin(snapshot.dailyDateKey, finalMoves, score)
      } else {
        repository.recordLevelWin(snapshot.level.id, stars, finalMoves, score)
      }
      _uiState.update {
        it.copy(
          isWon = true,
          earnedStars = stars,
          earnedScore = score,
          newlyUnlockedAchievements = unlocked,
        )
      }
    }
  }

  fun grantSecondChanceHeart() {
    soundEngine.playUnlock()
    _uiState.update {
      it.copy(
        isGameOver = false,
        heartsRemaining = 1,
        blockedPos = null,
        statusBanner = "Second Chance! +1 Heart restored.",
      )
    }
  }

  fun undo() {
    val state = _uiState.value
    if (state.history.isEmpty() || state.isPaused || state.isWon || state.isGameOver) return
    soundEngine.playTap()
    val prev = state.history.last()
    _uiState.update {
      it.copy(
        board = prev,
        history = it.history.dropLast(1),
        moves = (it.moves - 1).coerceAtLeast(0),
        blockedPos = null,
        hintedAction = null,
        statusBanner = null,
      )
    }
  }

  fun restart() {
    soundEngine.playTap()
    val state = _uiState.value
    startLevel(state.level, state.isDaily, state.dailyDateKey)
  }

  /**
   * Instant O(N) hint finder that checks directly-slideable arrows and 1-2 turn rotables first,
   * avoiding expensive full-tree BFS on 50–100 arrow boards.
   */
  fun requestHint() {
    val state = _uiState.value
    if (state.isLoading || state.isPaused || state.isWon || state.isGameOver) return
    if (state.hintedAction != null) return

    if (repository.prefs.state.value.hintsRemaining <= 0) {
      soundEngine.playBlocked()
      _uiState.update { it.copy(showOutOfHintsDialog = true) }
      return
    }

    viewModelScope.launch {
      val nextMove = withContext(Dispatchers.Default) {
        findFastHint(state.board)
      }
      if (nextMove != null && repository.prefs.consumeHint()) {
        soundEngine.playUnlock()
        val tip = when (nextMove) {
          is SolverAction.Slide -> "Hint: Tap the glowing cyan arrow to launch it!"
          is SolverAction.Rotate -> "Hint: Rotate the highlighted Gold arrow 90°!"
        }
        _uiState.update {
          it.copy(
            hintedAction = nextMove,
            selectedArrowId = nextMove.arrowId,
            isRotateMode = nextMove is SolverAction.Rotate,
            statusBanner = tip,
          )
        }
      } else {
        _uiState.update {
          it.copy(statusBanner = "No direct move found—try Undoing or rotating a Gold arrow.")
        }
      }
    }
  }

  private fun findFastHint(board: BoardState): SolverAction? {
    // 1. Check immediately exitable arrows (prefers KEY arrows first so locks clear cleanly)
    val sorted = board.arrows.sortedBy { if (it.kind == ArrowKind.KEY) 0 else 1 }
    for (arrow in sorted) {
      if (PuzzleEngine.canSlide(board, arrow)) {
        return SolverAction.Slide(arrow.id)
      }
    }
    // 2. Check if rotating any ROTATABLE arrow 1-3 turns gives it an immediate exit
    for (arrow in board.arrows) {
      if (arrow.kind == ArrowKind.ROTATABLE) {
        var cur = arrow
        repeat(3) {
          cur = cur.copy(direction = cur.direction.rotateClockwise())
          if (PuzzleEngine.canSlide(board, cur)) {
            return SolverAction.Rotate(arrow.id)
          }
        }
      }
    }
    // 3. Fallback to bounded BFS only on smaller boards
    if (board.arrows.size <= 16) {
      return PuzzleSolver.solve(board, maxVisited = 3_000)?.firstOrNull()
    }
    return null
  }

  fun dismissOutOfHintsDialog() {
    _uiState.update { it.copy(showOutOfHintsDialog = false) }
  }

  fun grantRewardedHints(amount: Int) {
    repository.prefs.addHints(amount)
    soundEngine.playUnlock()
    _uiState.update {
      it.copy(
        showOutOfHintsDialog = false,
        statusBanner = "+$amount Hints unlocked! Tap Hint anytime.",
      )
    }
  }

  fun clearFlyingArrow() {
    _uiState.update { it.copy(flyingArrow = null) }
  }

  class Factory(
    private val repository: GameRepository,
    private val soundEngine: SoundEngine,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      GamePlayViewModel(repository, soundEngine) as T
  }
}

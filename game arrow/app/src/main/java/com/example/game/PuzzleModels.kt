package com.example.game

enum class Direction(val dr: Int, val dc: Int, val degrees: Float, val symbol: String) {
  UP(-1, 0, 270f, "↑"),
  RIGHT(0, 1, 0f, "→"),
  DOWN(1, 0, 90f, "↓"),
  LEFT(0, -1, 180f, "←");

  fun rotateClockwise(): Direction =
    when (this) {
      UP -> RIGHT
      RIGHT -> DOWN
      DOWN -> LEFT
      LEFT -> UP
    }
}

enum class ArrowKind {
  STANDARD,
  ROTATABLE,
  KEY,
  LOCKED,
}

enum class MirrorType {
  /** '/' mirror: RIGHT<->UP, LEFT<->DOWN */
  SLASH,
  /** '\' mirror: RIGHT<->DOWN, LEFT<->UP */
  BACKSLASH;

  fun deflect(incoming: Direction): Direction =
    when (this) {
      SLASH ->
        when (incoming) {
          Direction.RIGHT -> Direction.UP
          Direction.UP -> Direction.RIGHT
          Direction.LEFT -> Direction.DOWN
          Direction.DOWN -> Direction.LEFT
        }
      BACKSLASH ->
        when (incoming) {
          Direction.RIGHT -> Direction.DOWN
          Direction.DOWN -> Direction.RIGHT
          Direction.LEFT -> Direction.UP
          Direction.UP -> Direction.LEFT
        }
    }
}

data class GridPos(val row: Int, val col: Int)

/**
 * Represents either a multi-cell continuous snake arrow (tail -> ... -> head)
 * or a single-cell pivoting arrow on the dot-matrix grid.
 */
data class ArrowTile(
  val id: Int,
  val cells: List<GridPos>,
  val direction: Direction,
  val kind: ArrowKind = ArrowKind.STANDARD,
) {
  constructor(
    id: Int,
    row: Int,
    col: Int,
    direction: Direction,
    kind: ArrowKind = ArrowKind.STANDARD,
  ) : this(id = id, cells = listOf(GridPos(row, col)), direction = direction, kind = kind)

  val head: GridPos
    get() = cells.last()

  val tail: GridPos
    get() = cells.first()

  val row: Int
    get() = head.row

  val col: Int
    get() = head.col

  fun occupies(pos: GridPos): Boolean = pos in cells
}

data class BoardState(
  val rows: Int,
  val cols: Int,
  val arrows: List<ArrowTile>,
  val stones: Set<GridPos> = emptySet(),
  val mirrors: Map<GridPos, MirrorType> = emptyMap(),
  val activeCells: Set<GridPos>? = null,
) {
  fun hasRemainingKeys(): Boolean = arrows.any { it.kind == ArrowKind.KEY }

  fun arrowAt(pos: GridPos): ArrowTile? = arrows.firstOrNull { it.occupies(pos) }

  fun inBounds(pos: GridPos): Boolean = pos.row in 0 until rows && pos.col in 0 until cols

  fun isActiveCell(pos: GridPos): Boolean = activeCells == null || pos in activeCells
}

data class RayStep(val pos: GridPos, val direction: Direction)

sealed interface RayResult {
  data class Exit(val path: List<RayStep>, val exitDirection: Direction) : RayResult

  data class Blocked(
    val path: List<RayStep>,
    val blockerPos: GridPos?,
    val reason: BlockReason,
  ) : RayResult
}

enum class BlockReason {
  ARROW,
  STONE,
  LOCKED,
  LOOP,
}

sealed interface MoveOutcome {
  data class Exited(
    val newBoard: BoardState,
    val arrow: ArrowTile,
    val path: List<RayStep>,
    val exitDirection: Direction,
    val unlockedLocks: Boolean,
  ) : MoveOutcome

  data class Rotated(val newBoard: BoardState, val arrow: ArrowTile) : MoveOutcome

  data class Blocked(
    val arrow: ArrowTile,
    val blockerPos: GridPos?,
    val reason: BlockReason,
  ) : MoveOutcome

  data object NotRotatable : MoveOutcome
}

enum class DifficultyTier(
  val displayName: String,
  val shortBadge: String,
  val chapterNumber: Int,
  val scoreMultiplier: Float,
) {
  STARTER("Bronze", "Bronze", 1, 1.0f),
  CLASSIC("Gold", "Gold", 2, 1.25f),
  TACTICIAN("Platinum", "Platinum", 3, 1.5f),
  MASTER("Master", "Master", 4, 1.75f),
  GRANDMASTER("Grandmaster", "Grandmaster", 5, 2.0f),
}

enum class AgeGroup(
  val id: String,
  val label: String,
  val subtitle: String,
  val defaultTier: DifficultyTier,
  val isChildDirected: Boolean,
  val isUnderAgeOfConsent: Boolean,
  val defaultPathPreview: Boolean,
) {
  AGE_6_9(
    id = "6_9",
    label = "6–9",
    subtitle = "Gentle guided start & clear visual trails",
    defaultTier = DifficultyTier.STARTER,
    isChildDirected = true,
    isUnderAgeOfConsent = true,
    defaultPathPreview = true,
  ),
  AGE_10_12(
    id = "10_12",
    label = "10–12",
    subtitle = "Balanced puzzles & smart tactical hints",
    defaultTier = DifficultyTier.CLASSIC,
    isChildDirected = true,
    isUnderAgeOfConsent = true,
    defaultPathPreview = true,
  ),
  AGE_13_17(
    id = "13_17",
    label = "13–17",
    subtitle = "Tactician grids & daily streak challenges",
    defaultTier = DifficultyTier.TACTICIAN,
    isChildDirected = false,
    isUnderAgeOfConsent = true,
    defaultPathPreview = false,
  ),
  AGE_18_PLUS(
    id = "18_plus",
    label = "18+",
    subtitle = "Full campaign & prism master labyrinths",
    defaultTier = DifficultyTier.MASTER,
    isChildDirected = false,
    isUnderAgeOfConsent = false,
    defaultPathPreview = false,
  );

  companion object {
    fun fromId(id: String?): AgeGroup = entries.firstOrNull { it.id == id } ?: AGE_18_PLUS
  }
}

data class PuzzleLevel(
  val id: Int,
  val chapter: Int,
  val title: String,
  val subtitle: String,
  val tier: DifficultyTier,
  val shape: BoardShape = BoardShape.SQUARE,
  val parMoves: Int,
  val tutorialTip: String? = null,
  val initialBoard: BoardState,
)

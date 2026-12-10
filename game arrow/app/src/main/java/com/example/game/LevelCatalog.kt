package com.example.game

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlin.random.Random

data class LevelMeta(
  val id: Int,
  val chapter: Int,
  val title: String,
  val subtitle: String,
  val tier: DifficultyTier,
  val shape: BoardShape,
  val gridSize: Int,
  val targetArrows: Int,
  val parMoves: Int,
  val tutorialTip: String? = null,
)

/**
 * 250-level progressive campaign organized in 5 divisions (Bronze -> Gold -> Platinum -> Master -> Grandmaster),
 * 50 levels each. Arrow counts scale smoothly from 4 arrows (Level 1) up to 100 arrows (Level 250),
 * with progressive board silhouettes (Diamond, Cross, Heart, Crescent Moon, Butterfly, Owl, Windmill, Crown, Rocket, Hourglass, Citadel).
 */
object LevelCatalog {

  const val TOTAL_LEVELS = 250

  private val boardCache = ConcurrentHashMap<Int, PuzzleLevel>()

  val metadata: List<LevelMeta> by lazy {
    (1..TOTAL_LEVELS).map { id -> createMeta(id) }
  }

  /**
   * Backward-compatible accessor for metadata-backed level summaries.
   * For active gameplay, always call [levelById] on a background thread or cache.
   */
  val levels: List<LevelMeta>
    get() = metadata

  private fun shapeForLevel(id: Int): BoardShape =
    when (id) {
      in 1..10 -> BoardShape.SQUARE
      in 11..22 -> BoardShape.DIAMOND
      in 23..36 -> BoardShape.CROSS
      in 37..50 -> BoardShape.HEART
      in 51..66 -> BoardShape.MOON_STARS
      in 67..83 -> BoardShape.BUTTERFLY
      in 84..100 -> BoardShape.CAT_OWL
      in 101..116 -> BoardShape.WINDMILL
      in 117..133 -> BoardShape.CROWN
      in 134..150 -> BoardShape.ROCKET
      in 151..166 -> BoardShape.HOURGLASS
      in 167..183 -> BoardShape.CAT_OWL
      in 184..200 -> BoardShape.WINDMILL
      in 201..216 -> BoardShape.MOON_STARS
      in 217..233 -> BoardShape.BUTTERFLY
      else -> BoardShape.FORTRESS_MAZE
    }

  private fun createMeta(id: Int): LevelMeta {
    val chapter = ((id - 1) / 50) + 1
    val indexInChapter = (id - 1) % 50 // 0..49
    val progress = indexInChapter / 49f
    val shape = shapeForLevel(id)

    val tier = when (chapter) {
      1 -> DifficultyTier.STARTER
      2 -> DifficultyTier.CLASSIC
      3 -> DifficultyTier.TACTICIAN
      4 -> DifficultyTier.MASTER
      else -> DifficultyTier.GRANDMASTER
    }

    val (gridSize, targetArrows) = when (chapter) {
      1 -> {
        val g = when (shape) {
          BoardShape.SQUARE -> 5
          BoardShape.DIAMOND -> 7
          BoardShape.CROSS -> 7
          else -> 9 // HEART
        }
        val a = (4 + (10 * progress).roundToInt()) // 4 -> 14 arrows
        g to a
      }
      2 -> {
        val g = when (shape) {
          BoardShape.MOON_STARS -> if (indexInChapter < 8) 10 else 11
          BoardShape.BUTTERFLY -> 11
          else -> 12 // CAT_OWL
        }
        val a = (16 + (14 * progress).roundToInt()) // 16 -> 30 arrows
        g to a
      }
      3 -> {
        val g = when (shape) {
          BoardShape.WINDMILL -> 13
          BoardShape.CROWN -> 14
          else -> 15 // ROCKET
        }
        val a = (32 + (18 * progress).roundToInt()) // 32 -> 50 arrows
        g to a
      }
      4 -> {
        val g = when (shape) {
          BoardShape.HOURGLASS -> 16
          BoardShape.CAT_OWL -> 17
          else -> 18 // WINDMILL
        }
        val a = (52 + (22 * progress).roundToInt()) // 52 -> 74 arrows
        g to a
      }
      else -> {
        val g = when {
          id == TOTAL_LEVELS -> 21
          shape == BoardShape.MOON_STARS -> 19
          shape == BoardShape.BUTTERFLY -> 20
          else -> 20 // FORTRESS_MAZE
        }
        val a = if (id == TOTAL_LEVELS) 100 else (76 + (23 * progress).roundToInt()) // 76 -> 100 arrows
        g to a
      }
    }

    val customTitle = when (id) {
      1 -> "Clear the Board"
      2 -> "Corner Weave"
      3 -> "Golden Pivot"
      11 -> "Diamond Cut"
      23 -> "Vault Cross"
      37 -> "Heart Chamber"
      50 -> "Bronze Finale"
      51 -> "Crescent Moon"
      67 -> "Butterfly Wings"
      84 -> "Owl Silhouette"
      100 -> "Gold Finale"
      101 -> "Windmill Maze"
      117 -> "Royal Crown"
      134 -> "Rocket Launch"
      150 -> "Platinum Finale"
      151 -> "Hourglass Trap"
      167 -> "Master Owl Maze"
      200 -> "Master Finale"
      201 -> "Lunar Labyrinth"
      250 -> "Grandmaster Finale"
      else -> "${shape.displayName} #$id"
    }

    val tip = when (id) {
      1 -> "Tap any arrow with a clear path to the edge."
      3 -> "Gold arrows rotate 90°! Tap Rotate 90° or the corner ↻ badge."
      11 -> "New Shape: Diamond! Arrows inside the silhouette launch into open air."
      51 -> "Gold Division: Crescent Moon & Star maze!"
      101 -> "Platinum Division: Emerald Key arrows unlock Coral Padlocked arrows!"
      151 -> "Master Division: Crystal Prisms (/ and \\) bend sliding arrows 90°!"
      250 -> "Final Challenge: 100 arrows inside the Citadel! Use Zoom if needed."
      else -> null
    }

    return LevelMeta(
      id = id,
      chapter = chapter,
      title = customTitle,
      subtitle = "${shape.displayName} • $targetArrows arrows",
      tier = tier,
      shape = shape,
      gridSize = gridSize,
      targetArrows = targetArrows,
      parMoves = targetArrows + if (chapter >= 2) 2 else 0,
      tutorialTip = tip,
    )
  }

  fun metaById(id: Int): LevelMeta = metadata.getOrElse((id - 1).coerceIn(0, TOTAL_LEVELS - 1)) { metadata.first() }

  fun levelById(id: Int): PuzzleLevel {
    val safeId = id.coerceIn(1, TOTAL_LEVELS)
    boardCache[safeId]?.let { return it }

    val meta = metaById(safeId)
    val level = when (safeId) {
      1 -> PuzzleLevel(
        id = 1,
        chapter = 1,
        title = meta.title,
        subtitle = meta.subtitle,
        tier = meta.tier,
        shape = meta.shape,
        parMoves = 4,
        tutorialTip = meta.tutorialTip,
        initialBoard = BoardState(
          rows = 5,
          cols = 5,
          arrows = listOf(
            snake(1, 1 to 1, 1 to 2, 0 to 2, 0 to 1, 0 to 0, dir = Direction.LEFT),
            snake(2, 3 to 0, 2 to 0, 1 to 0, dir = Direction.UP),
            snake(3, 4 to 2, 3 to 2, 3 to 3, 2 to 3, 2 to 4, dir = Direction.RIGHT),
            snake(4, 4 to 1, 3 to 1, 2 to 1, dir = Direction.UP),
          ),
        ),
      )
      2 -> PuzzleLevel(
        id = 2,
        chapter = 1,
        title = meta.title,
        subtitle = meta.subtitle,
        tier = meta.tier,
        shape = meta.shape,
        parMoves = 5,
        tutorialTip = "Watch where each arrowhead points before tapping!",
        initialBoard = BoardState(
          rows = 5,
          cols = 5,
          arrows = listOf(
            snake(1, 0 to 1, 0 to 2, 0 to 3, 1 to 3, dir = Direction.DOWN),
            snake(2, 2 to 1, 1 to 1, 1 to 2, dir = Direction.RIGHT),
            snake(3, 3 to 1, 3 to 2, 2 to 2, 2 to 3, 2 to 4, dir = Direction.RIGHT),
            snake(4, 4 to 4, 4 to 3, 4 to 2, 4 to 1, dir = Direction.LEFT),
            snake(5, 2 to 0, 3 to 0, 4 to 0, dir = Direction.DOWN),
          ),
        ),
      )
      3 -> PuzzleLevel(
        id = 3,
        chapter = 1,
        title = meta.title,
        subtitle = meta.subtitle,
        tier = meta.tier,
        shape = meta.shape,
        parMoves = 5,
        tutorialTip = meta.tutorialTip,
        initialBoard = BoardState(
          rows = 5,
          cols = 5,
          arrows = listOf(
            ArrowTile(1, 1, 2, Direction.RIGHT, ArrowKind.ROTATABLE),
            snake(2, 3 to 2, 2 to 2, dir = Direction.UP),
            snake(3, 1 to 0, 1 to 1, 0 to 1, dir = Direction.UP),
            snake(4, 4 to 1, 4 to 2, 4 to 3, 3 to 3, 3 to 4, dir = Direction.RIGHT),
          ),
          stones = setOf(GridPos(1, 4)),
        ),
      )
      else -> generateLazyBoard(meta)
    }

    boardCache[safeId] = level
    return level
  }

  private fun generateLazyBoard(meta: LevelMeta): PuzzleLevel {
    val id = meta.id
    val hasRot = id >= 12 && meta.chapter <= 3 && (id % 3 == 0)
    val rotCount = if (hasRot) 1 else 0
    val hasKeys = meta.chapter == 3 && (id % 2 == 1)
    val hasMirrors = meta.chapter >= 4 && (id % 2 == 1)
    val stoneCount = when (meta.chapter) {
      1 -> if (id >= 10) 1 else 0
      2 -> 1
      3 -> 2
      else -> 2
    }

    val mask = meta.shape.activeMask(meta.gridSize, meta.gridSize)
    val snakeTarget = (meta.targetArrows - rotCount).coerceAtLeast(3)
    var bestBoard: BoardState? = null

    val dynamicMaxLen = when {
      meta.targetArrows >= 85 -> 2
      meta.targetArrows >= 55 -> 3
      meta.targetArrows >= 25 -> 4
      else -> 5
    }

    for (attempt in 0 until 10) {
      val candidate = SnakeBoardBuilder.buildConstructiveBoard(
        rows = meta.gridSize,
        cols = meta.gridSize,
        targetSnakes = snakeTarget,
        stoneCount = if (meta.id == TOTAL_LEVELS) 0 else stoneCount,
        rotatableCount = rotCount,
        keyCount = if (hasKeys) 1 else 0,
        lockCount = if (hasKeys) 2 else 0,
        mirrorCount = if (hasMirrors) 2 else 0,
        random = Random(id.toLong() * 104_729L + attempt * 7919L),
        maxSnakeLen = dynamicMaxLen,
        allowedCells = mask,
      ) ?: continue

      if (bestBoard == null || candidate.arrows.size > bestBoard.arrows.size) {
        bestBoard = candidate
      }
      if (candidate.arrows.size >= meta.targetArrows) {
        bestBoard = candidate
        break
      }
    }

    val finalBoard = bestBoard ?: BoardState(
      rows = meta.gridSize,
      cols = meta.gridSize,
      arrows = listOf(
        snake(1, 1 to 2, 0 to 2, 0 to 1, 0 to 0, dir = Direction.LEFT),
        snake(2, 3 to 0, 2 to 0, 1 to 0, dir = Direction.UP),
        snake(3, 3 to 2, 2 to 2, 2 to 3, 2 to 4, dir = Direction.RIGHT),
      ),
      activeCells = mask,
    )

    return PuzzleLevel(
      id = meta.id,
      chapter = meta.chapter,
      title = meta.title,
      subtitle = "${meta.shape.displayName} • ${finalBoard.arrows.size} arrows",
      tier = meta.tier,
      shape = meta.shape,
      parMoves = finalBoard.arrows.size + rotCount * 2,
      tutorialTip = meta.tutorialTip,
      initialBoard = finalBoard,
    )
  }

  private fun snake(
    id: Int,
    vararg coords: Pair<Int, Int>,
    dir: Direction,
    kind: ArrowKind = ArrowKind.STANDARD,
  ) = ArrowTile(
    id = id,
    cells = coords.map { (r, c) -> GridPos(r, c) },
    direction = dir,
    kind = kind,
  )
}

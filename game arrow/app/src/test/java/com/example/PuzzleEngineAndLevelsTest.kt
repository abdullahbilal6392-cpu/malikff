package com.example

import com.example.game.ArrowKind
import com.example.game.ArrowTile
import com.example.game.BlockReason
import com.example.game.BoardState
import com.example.game.DailyPuzzleGenerator
import com.example.game.DifficultyTier
import com.example.game.Direction
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.MirrorType
import com.example.game.MoveOutcome
import com.example.game.PuzzleEngine
import com.example.game.PuzzleSolver
import com.example.game.RayResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleEngineAndLevelsTest {

  @Test
  fun `all 250 campaign levels scale up to 100 arrows and are solvable`() {
    assertEquals(250, LevelCatalog.TOTAL_LEVELS)
    assertEquals(250, LevelCatalog.levels.size)

    val unsolvable = mutableListOf<String>()
    for (id in 1..LevelCatalog.TOTAL_LEVELS) {
      val level = LevelCatalog.levelById(id)
      val outside = level.initialBoard.arrows.any { a -> a.cells.any { !level.initialBoard.isActiveCell(it) } }
      if (outside || !isSolvableFast(level.initialBoard)) {
        unsolvable.add("Level ${level.id} (${level.title}, arrows=${level.initialBoard.arrows.size}, outside=$outside)")
      }
    }
    assertTrue(
      "Unsolvable or out-of-shape levels found: ${unsolvable.joinToString()}",
      unsolvable.isEmpty(),
    )

    // Verify 50-level chapter scaling reaches 100 arrows on the final level
    val ch1Start = LevelCatalog.levelById(1).initialBoard.arrows.size
    val ch2Start = LevelCatalog.levelById(51).initialBoard.arrows.size
    val ch3Start = LevelCatalog.levelById(101).initialBoard.arrows.size
    val ch4Start = LevelCatalog.levelById(151).initialBoard.arrows.size
    val ch5Start = LevelCatalog.levelById(201).initialBoard.arrows.size
    val finale = LevelCatalog.levelById(250).initialBoard.arrows.size

    assertTrue("Ch1 start ($ch1Start) < Ch2 ($ch2Start)", ch1Start < ch2Start)
    assertTrue("Ch2 start ($ch2Start) < Ch3 ($ch3Start)", ch2Start < ch3Start)
    assertTrue("Ch3 start ($ch3Start) < Ch4 ($ch4Start)", ch3Start < ch4Start)
    assertTrue("Ch4 start ($ch4Start) < Ch5 ($ch5Start)", ch4Start < ch5Start)
    assertEquals(100, finale)
  }

  @Test
  fun `daily puzzle generator produces solvable boards across dates and tiers`() {
    val dates = listOf("2026-12-10", "2026-12-11", "2026-12-25", "2027-01-01", "2027-02-14")
    for (date in dates) {
      for (tier in DifficultyTier.entries) {
        val puzzle = DailyPuzzleGenerator.generateForDate(date, tier)
        assertTrue("Daily puzzle for $date ($tier) must be solvable", isSolvableFast(puzzle.initialBoard))
      }
    }
  }

  private fun isSolvableFast(initial: BoardState): Boolean {
    if (initial.arrows.size <= 14) {
      val exact = PuzzleSolver.solve(initial, maxVisited = 20_000)
      if (exact != null && exact.isNotEmpty()) return true
    }

    var cur = initial
    val maxSteps = initial.arrows.size * 5 + 20
    var steps = 0
    while (!PuzzleEngine.isCleared(cur) && steps < maxSteps) {
      steps++
      val keyArrow = cur.arrows.firstOrNull { it.kind == ArrowKind.KEY && PuzzleEngine.canSlide(cur, it) }
      val slideArrow = keyArrow ?: cur.arrows.firstOrNull { PuzzleEngine.canSlide(cur, it) }
      if (slideArrow != null) {
        val out = PuzzleEngine.trySlideArrow(cur, slideArrow.id) as? MoveOutcome.Exited ?: return false
        cur = out.newBoard
        continue
      }

      var rotatedAndSlid = false
      for (rot in cur.arrows.filter { it.kind == ArrowKind.ROTATABLE }) {
        var tempBoard = cur
        for (turn in 1..3) {
          val rOut = PuzzleEngine.rotateArrow(tempBoard, rot.id) as? MoveOutcome.Rotated ?: break
          tempBoard = rOut.newBoard
          val turnedArrow = tempBoard.arrows.first { it.id == rot.id }
          if (PuzzleEngine.canSlide(tempBoard, turnedArrow)) {
            val slideOut = PuzzleEngine.trySlideArrow(tempBoard, rot.id) as? MoveOutcome.Exited ?: break
            cur = slideOut.newBoard
            rotatedAndSlid = true
            break
          }
        }
        if (rotatedAndSlid) break
      }

      if (!rotatedAndSlid) {
        return PuzzleSolver.solve(cur, maxVisited = 8_000) != null
      }
    }
    return PuzzleEngine.isCleared(cur)
  }

  @Test
  fun `rotatable arrow turns 90 degrees clockwise and unlocks exit`() {
    val board = BoardState(
      rows = 3,
      cols = 3,
      arrows = listOf(ArrowTile(1, 1, 1, Direction.UP, ArrowKind.ROTATABLE)),
      stones = setOf(GridPos(0, 1)),
    )
    val blocked = PuzzleEngine.trySlideArrow(board, 1)
    assertTrue(blocked is MoveOutcome.Blocked)
    assertEquals(BlockReason.STONE, (blocked as MoveOutcome.Blocked).reason)

    val rotated = PuzzleEngine.rotateArrow(board, 1)
    assertTrue(rotated is MoveOutcome.Rotated)
    val nextBoard = (rotated as MoveOutcome.Rotated).newBoard
    val exited = PuzzleEngine.trySlideArrow(nextBoard, 1)
    assertTrue(exited is MoveOutcome.Exited)
    assertTrue(PuzzleEngine.isCleared((exited as MoveOutcome.Exited).newBoard))
  }

  @Test
  fun `key arrow unlocks coral locked arrow upon exiting`() {
    val board = BoardState(
      rows = 4,
      cols = 4,
      arrows = listOf(
        ArrowTile(1, 1, 1, Direction.UP, ArrowKind.KEY),
        ArrowTile(2, 2, 2, Direction.RIGHT, ArrowKind.LOCKED),
      ),
    )
    val lockedAttempt = PuzzleEngine.trySlideArrow(board, 2)
    assertTrue(lockedAttempt is MoveOutcome.Blocked)
    assertEquals(BlockReason.LOCKED, (lockedAttempt as MoveOutcome.Blocked).reason)

    val keyExit = PuzzleEngine.trySlideArrow(board, 1) as MoveOutcome.Exited
    assertTrue(keyExit.unlockedLocks)

    val unlockedExit = PuzzleEngine.trySlideArrow(keyExit.newBoard, 2)
    assertTrue(unlockedExit is MoveOutcome.Exited)
  }

  @Test
  fun `crystal mirrors bend sliding arrow path by 90 degrees`() {
    val board = BoardState(
      rows = 4,
      cols = 4,
      arrows = listOf(ArrowTile(1, 2, 0, Direction.RIGHT)),
      stones = setOf(GridPos(2, 3)),
      mirrors = mapOf(GridPos(2, 2) to MirrorType.SLASH),
    )
    val ray = PuzzleEngine.traceRay(board, board.arrows.first())
    assertTrue(ray is RayResult.Exit)
    assertEquals(Direction.UP, (ray as RayResult.Exit).exitDirection)
  }

  @Test
  fun `multi-cell snake body blocks intersecting arrows until snake exits`() {
    val snakeA = ArrowTile(
      id = 1,
      cells = listOf(GridPos(0, 1), GridPos(0, 2), GridPos(1, 2)),
      direction = Direction.DOWN,
    )
    val snakeB = ArrowTile(
      id = 2,
      cells = listOf(GridPos(2, 0), GridPos(1, 0)),
      direction = Direction.UP,
    )
    val snakeC = ArrowTile(
      id = 3,
      cells = listOf(GridPos(0, 0), GridPos(1, 1)),
      direction = Direction.LEFT,
    )
    // Test: snakeB at (1,0) pointing UP is blocked by a horizontal snake spanning (0,0)->(0,1)
    val blockerSnake = ArrowTile(
      id = 4,
      cells = listOf(GridPos(0, 1), GridPos(0, 0)),
      direction = Direction.LEFT,
    )
    val board = BoardState(rows = 4, cols = 4, arrows = listOf(snakeB, blockerSnake))

    val blocked = PuzzleEngine.trySlideArrow(board, 2)
    assertTrue(blocked is MoveOutcome.Blocked)
    assertEquals(GridPos(0, 0), (blocked as MoveOutcome.Blocked).blockerPos)

    val blockerOut = PuzzleEngine.trySlideArrow(board, 4) as MoveOutcome.Exited
    val snakeBOut = PuzzleEngine.trySlideArrow(blockerOut.newBoard, 2)
    assertTrue(snakeBOut is MoveOutcome.Exited)
    assertTrue(PuzzleEngine.isCleared((snakeBOut as MoveOutcome.Exited).newBoard))
  }
}

package com.example.game

import kotlin.math.max

object PuzzleEngine {

  const val MAX_HEARTS = 3

  fun traceRay(board: BoardState, arrow: ArrowTile): RayResult {
    if (arrow.kind == ArrowKind.LOCKED && board.hasRemainingKeys()) {
      return RayResult.Blocked(
        path = listOf(RayStep(arrow.head, arrow.direction)),
        blockerPos = arrow.head,
        reason = BlockReason.LOCKED,
      )
    }

    val steps = mutableListOf(RayStep(arrow.head, arrow.direction))
    val visited = HashSet<Triple<Int, Int, Direction>>()
    visited.add(Triple(arrow.head.row, arrow.head.col, arrow.direction))

    var curRow = arrow.head.row
    var curCol = arrow.head.col
    var curDir = arrow.direction

    while (true) {
      val nextPos = GridPos(curRow + curDir.dr, curCol + curDir.dc)
      if (!board.inBounds(nextPos)) {
        return RayResult.Exit(path = steps, exitDirection = curDir)
      }

      if (nextPos in board.stones) {
        return RayResult.Blocked(
          path = steps,
          blockerPos = nextPos,
          reason = BlockReason.STONE,
        )
      }

      val blockingArrow = board.arrowAt(nextPos)
      if (blockingArrow != null) {
        return RayResult.Blocked(
          path = steps,
          blockerPos = nextPos,
          reason = BlockReason.ARROW,
        )
      }

      val mirror = board.mirrors[nextPos]
      val nextDir = mirror?.deflect(curDir) ?: curDir
      val stateKey = Triple(nextPos.row, nextPos.col, nextDir)
      if (!visited.add(stateKey)) {
        return RayResult.Blocked(
          path = steps,
          blockerPos = nextPos,
          reason = BlockReason.LOOP,
        )
      }

      steps.add(RayStep(nextPos, nextDir))
      curRow = nextPos.row
      curCol = nextPos.col
      curDir = nextDir
    }
  }

  fun canSlide(board: BoardState, arrow: ArrowTile): Boolean =
    traceRay(board, arrow) is RayResult.Exit

  fun trySlideArrow(board: BoardState, arrowId: Int): MoveOutcome {
    val arrow = board.arrows.firstOrNull { it.id == arrowId }
      ?: return MoveOutcome.Blocked(
        arrow = ArrowTile(arrowId, 0, 0, Direction.RIGHT),
        blockerPos = null,
        reason = BlockReason.ARROW,
      )

    return when (val ray = traceRay(board, arrow)) {
      is RayResult.Exit -> {
        val hadKeys = board.hasRemainingKeys()
        val remainingArrows = board.arrows.filterNot { it.id == arrowId }
        val newBoard = board.copy(arrows = remainingArrows)
        val unlockedLocks = hadKeys && !newBoard.hasRemainingKeys() &&
          remainingArrows.any { it.kind == ArrowKind.LOCKED }
        MoveOutcome.Exited(
          newBoard = newBoard,
          arrow = arrow,
          path = ray.path,
          exitDirection = ray.exitDirection,
          unlockedLocks = unlockedLocks,
        )
      }
      is RayResult.Blocked -> {
        MoveOutcome.Blocked(
          arrow = arrow,
          blockerPos = ray.blockerPos,
          reason = ray.reason,
        )
      }
    }
  }

  fun rotateArrow(board: BoardState, arrowId: Int): MoveOutcome {
    val arrow = board.arrows.firstOrNull { it.id == arrowId } ?: return MoveOutcome.NotRotatable
    if (arrow.kind != ArrowKind.ROTATABLE) {
      return MoveOutcome.NotRotatable
    }
    val rotated = arrow.copy(direction = arrow.direction.rotateClockwise())
    val updatedArrows = board.arrows.map { if (it.id == arrowId) rotated else it }
    return MoveOutcome.Rotated(
      newBoard = board.copy(arrows = updatedArrows),
      arrow = rotated,
    )
  }

  fun isCleared(board: BoardState): Boolean = board.arrows.isEmpty()

  fun calculateStars(parMoves: Int, actualMoves: Int, mistakes: Int): Int =
    when {
      actualMoves <= parMoves && mistakes == 0 -> 3
      actualMoves <= parMoves + 3 && mistakes <= 1 -> 2
      else -> 1
    }

  fun calculateScore(
    parMoves: Int,
    actualMoves: Int,
    mistakes: Int,
    elapsedSeconds: Int,
    tier: DifficultyTier,
  ): Int {
    val base = 500
    val efficiencyBonus = max(0, (parMoves - actualMoves + 4) * 60)
    val accuracyBonus = max(0, (3 - mistakes) * 80)
    val speedBonus = max(0, (90 - elapsedSeconds) * 3)
    return ((base + efficiencyBonus + accuracyBonus + speedBonus) * tier.scoreMultiplier).toInt()
  }
}

package com.example.game

import java.util.PriorityQueue

sealed interface SolverAction {
  val arrowId: Int

  data class Slide(override val arrowId: Int) : SolverAction

  data class Rotate(override val arrowId: Int) : SolverAction
}

object PuzzleSolver {

  private data class SearchNode(
    val board: BoardState,
    val actions: List<SolverAction>,
    val priority: Int,
  ) : Comparable<SearchNode> {
    override fun compareTo(other: SearchNode): Int = priority.compareTo(other.priority)
  }

  /**
   * Finds a valid winning sequence of [SolverAction]s from [initialBoard], or null if unsolvable.
   * Uses Best-First Search weighted by remaining arrows and move count for sub-15ms responses.
   */
  fun solve(initialBoard: BoardState, maxVisited: Int = 25_000): List<SolverAction>? {
    if (initialBoard.arrows.isEmpty()) return emptyList()

    val visited = HashSet<String>(1024)
    val queue = PriorityQueue<SearchNode>()
    visited.add(stateKey(initialBoard))
    queue.add(SearchNode(initialBoard, emptyList(), initialBoard.arrows.size * 4))

    var explored = 0
    while (queue.isNotEmpty() && explored < maxVisited) {
      val current = queue.poll() ?: break
      explored++

      // Prioritize sliding arrows that can exit immediately.
      for (arrow in current.board.arrows) {
        if (PuzzleEngine.canSlide(current.board, arrow)) {
          val outcome = PuzzleEngine.trySlideArrow(current.board, arrow.id)
          if (outcome is MoveOutcome.Exited) {
            val nextActions = current.actions + SolverAction.Slide(arrow.id)
            if (outcome.newBoard.arrows.isEmpty()) {
              return nextActions
            }
            val key = stateKey(outcome.newBoard)
            if (visited.add(key)) {
              val heuristic = outcome.newBoard.arrows.size * 4 + nextActions.size
              queue.add(SearchNode(outcome.newBoard, nextActions, heuristic))
            }
          }
        }
      }

      // Explore 90-degree rotations for rotatable arrows.
      for (arrow in current.board.arrows) {
        if (arrow.kind == ArrowKind.ROTATABLE) {
          val outcome = PuzzleEngine.rotateArrow(current.board, arrow.id)
          if (outcome is MoveOutcome.Rotated) {
            val key = stateKey(outcome.newBoard)
            if (visited.add(key)) {
              val nextActions = current.actions + SolverAction.Rotate(arrow.id)
              val canImmediatelySlide = PuzzleEngine.canSlide(outcome.newBoard, outcome.arrow)
              val bonus = if (canImmediatelySlide) -2 else 1
              val heuristic = outcome.newBoard.arrows.size * 4 + nextActions.size + bonus
              queue.add(SearchNode(outcome.newBoard, nextActions, heuristic))
            }
          }
        }
      }
    }
    return null
  }

  fun findNextHint(board: BoardState): SolverAction? = solve(board)?.firstOrNull()

  private fun stateKey(board: BoardState): String {
    if (board.arrows.isEmpty()) return "EMPTY"
    val sb = StringBuilder(board.arrows.size * 6)
    for (a in board.arrows) {
      sb.append(a.id).append(':').append(a.direction.ordinal).append(',')
    }
    return sb.toString()
  }
}

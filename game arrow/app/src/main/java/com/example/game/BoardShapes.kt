package com.example.game

import kotlin.math.abs
import kotlin.math.sqrt

enum class BoardShape(val displayName: String) {
  SQUARE("Classic Grid"),
  DIAMOND("Diamond"),
  CROSS("Vault Cross"),
  HEART("Heart"),
  MOON_STARS("Crescent Moon"),
  BUTTERFLY("Butterfly"),
  CAT_OWL("Owl Mask"),
  WINDMILL("Windmill"),
  CROWN("Royal Crown"),
  ROCKET("Rocket"),
  HOURGLASS("Hourglass"),
  FORTRESS_MAZE("Citadel"),
  ;

  fun activeMask(rows: Int, cols: Int): Set<GridPos>? {
    if (this == SQUARE) return null
    val cells = LinkedHashSet<GridPos>(rows * cols)
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        val pos = GridPos(r, c)
        val nx = ((c + 0.5f) / cols.toFloat()) * 2f - 1f
        val ny = ((r + 0.5f) / rows.toFloat()) * 2f - 1f
        if (containsNormalized(nx, ny, rows)) {
          cells.add(pos)
        }
      }
    }
    return cells
  }

  private fun containsNormalized(nx: Float, ny: Float, gridSize: Int): Boolean {
    return when (this) {
      SQUARE -> true
      DIAMOND -> abs(nx) + abs(ny) <= 1.06f
      CROSS -> abs(nx) <= 0.44f || abs(ny) <= 0.44f
      HEART -> {
        val x = nx * 1.15f
        val y = (-ny) * 1.15f + 0.16f
        val a = x * x + y * y - 0.78f
        (a * a * a) - (x * x * y * y * y) <= 0.02f
      }
      MOON_STARS -> {
        val mx = nx - 0.14f
        val my = ny - 0.04f
        val inOuter = sqrt(mx * mx + my * my) <= 0.86f
        val cutX = nx - 0.48f
        val cutY = ny + 0.10f
        val inCut = sqrt(cutX * cutX + cutY * cutY) <= 0.56f
        val inMoon = inOuter && !inCut
        val star1 = abs(nx + 0.56f) + abs(ny + 0.52f) <= 0.24f
        val star2 = abs(nx + 0.24f) + abs(ny + 0.72f) <= 0.18f
        inMoon || star1 || star2
      }
      BUTTERFLY -> {
        val body = abs(nx) <= 0.18f && abs(ny) <= 0.78f
        val ax = abs(nx)
        val upperWing = ((ax - 0.52f) / 0.46f).let { it * it } +
          ((ny + 0.30f) / 0.50f).let { it * it } <= 1.05f
        val lowerWing = ((ax - 0.42f) / 0.40f).let { it * it } +
          ((ny - 0.38f) / 0.44f).let { it * it } <= 1.05f
        body || upperWing || lowerWing
      }
      CAT_OWL -> {
        val ax = abs(nx)
        val headBody = (nx * nx) / 0.84f + ((ny - 0.12f) * (ny - 0.12f)) / 0.78f <= 1.0f
        val earSpan = (0.94f - (-ny)) * 0.65f
        val ears = ny <= -0.35f && ny >= -0.94f && abs(ax - 0.52f) <= earSpan.coerceAtLeast(0.14f)
        // Subtle owl eyes cutout on medium/large grids so arrows wind around the eyes
        val isEyeCutout = gridSize >= 12 &&
          abs(ny + 0.12f) <= 0.11f &&
          abs(ax - 0.34f) <= 0.11f
        (headBody || ears) && !isEyeCutout
      }
      WINDMILL -> {
        val cy = ny + 0.22f
        val hub = sqrt(nx * nx + cy * cy) <= 0.28f
        val blade1 = abs(nx - cy) <= 0.22f && abs(nx + cy) <= 1.18f
        val blade2 = abs(nx + cy) <= 0.22f && abs(nx - cy) <= 1.18f
        val towerWidth = 0.22f + ((ny + 0.05f).coerceAtLeast(0f)) * 0.24f
        val tower = ny >= -0.05f && ny <= 0.94f && abs(nx) <= towerWidth
        hub || blade1 || blade2 || tower
      }
      CROWN -> {
        val band = ny in 0.16f..0.82f && abs(nx) <= 0.88f
        val centerPeak = ny in -0.78f..0.22f && abs(nx) <= (0.14f + (ny + 0.78f) * 0.28f)
        val leftPeak = ny in -0.56f..0.22f && abs(nx + 0.60f) <= (0.12f + (ny + 0.56f) * 0.28f)
        val rightPeak = ny in -0.56f..0.22f && abs(nx - 0.60f) <= (0.12f + (ny + 0.56f) * 0.28f)
        band || centerPeak || leftPeak || rightPeak
      }
      ROCKET -> {
        val nose = ny in -0.92f..(-0.20f) && abs(nx) <= ((ny + 0.96f) * 0.58f)
        val fuselage = ny in -0.22f..0.64f && abs(nx) <= 0.42f
        val fins = ny in 0.18f..0.82f && abs(nx) in 0.36f..0.88f && (ny - 0.18f) >= (abs(nx) - 0.36f) * 0.75f
        val flame = ny in 0.62f..0.94f && abs(nx) <= (0.28f - (ny - 0.62f) * 0.45f)
        nose || fuselage || fins || flame
      }
      HOURGLASS -> {
        abs(nx) <= (abs(ny) * 0.86f + 0.22f).coerceAtMost(0.92f) && abs(ny) <= 0.94f
      }
      FORTRESS_MAZE -> {
        val octagon = abs(nx) <= 0.96f && abs(ny) <= 0.96f && (abs(nx) + abs(ny)) <= 1.56f
        val centerCourt = abs(nx) <= 0.10f && abs(ny) <= 0.10f
        octagon && !centerCourt
      }
    }
  }
}

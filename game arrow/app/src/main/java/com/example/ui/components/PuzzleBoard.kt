package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.ArrowKind
import com.example.game.ArrowTile
import com.example.game.BoardState
import com.example.game.GridPos
import com.example.game.MirrorType
import com.example.game.PuzzleEngine
import com.example.game.RayResult
import com.example.game.SolverAction
import com.example.ui.theme.LocalMalixColors
import com.example.ui.viewmodel.FlyingArrowAnim
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun PuzzleBoard(
  board: BoardState,
  isRotateMode: Boolean,
  pathPreviewEnabled: Boolean,
  selectedArrowId: Int?,
  hintedAction: SolverAction?,
  shakeArrowId: Int?,
  shakeNonce: Int,
  blockedPos: GridPos?,
  flyingArrow: FlyingArrowAnim?,
  isWon: Boolean,
  zoomScale: Float = 1f,
  onArrowTap: (Int) -> Unit,
  onRotateBadgeTap: (Int) -> Unit,
  onFlyingAnimationComplete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalMalixColors.current
  val hasRemainingKeys = remember(board.arrows) { board.hasRemainingKeys() }

  // Keep latest callbacks & board without restarting pointerInput on every move!
  val latestBoard by rememberUpdatedState(board)
  val latestOnArrowTap by rememberUpdatedState(onArrowTap)

  val infiniteTransition = rememberInfiniteTransition(label = "hintPulse")
  val hintPulse by infiniteTransition.animateFloat(
    initialValue = 0.45f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(650),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "hintAlpha",
  )

  val flyProgress = remember { Animatable(0f) }
  var activeFly by remember { mutableStateOf<FlyingArrowAnim?>(null) }

  LaunchedEffect(flyingArrow?.timestamp) {
    if (flyingArrow != null) {
      activeFly = flyingArrow
      flyProgress.snapTo(0f)
      flyProgress.animateTo(1f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
      activeFly = null
      onFlyingAnimationComplete()
    }
  }

  val victoryBurst = remember { Animatable(0f) }
  LaunchedEffect(isWon) {
    if (isWon) {
      victoryBurst.snapTo(0f)
      victoryBurst.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
    }
  }

  val shakeAnim = remember { Animatable(0f) }
  LaunchedEffect(shakeNonce) {
    if (shakeArrowId != null && shakeNonce > 0) {
      val amp = 9f
      shakeAnim.snapTo(0f)
      shakeAnim.animateTo(-amp, tween(35))
      shakeAnim.animateTo(amp, tween(40))
      shakeAnim.animateTo(-amp * 0.5f, tween(35))
      shakeAnim.animateTo(0f, tween(40))
    }
  }

  val previewArrow = remember(board, hintedAction, selectedArrowId, pathPreviewEnabled) {
    val targetId = hintedAction?.arrowId ?: if (pathPreviewEnabled) selectedArrowId else null
    targetId?.let { id -> board.arrows.firstOrNull { it.id == id } }
  }
  val previewRay = remember(board, previewArrow) {
    previewArrow?.let { PuzzleEngine.traceRay(board, it) }
  }

  // Smooth clockwise angles for 1-cell rotatable arrows
  val animatedAngles = mutableMapOf<Int, Float>()
  board.arrows.forEach { arrow ->
    if (arrow.kind == ArrowKind.ROTATABLE) {
      var targetAngle by remember(arrow.id) { mutableFloatStateOf(arrow.direction.degrees) }
      var lastDir by remember(arrow.id) { mutableStateOf(arrow.direction) }
      if (arrow.direction != lastDir) {
        var diff = arrow.direction.degrees - lastDir.degrees
        if (diff <= -180f) diff += 360f
        if (diff > 180f) diff -= 360f
        if (arrow.direction == lastDir.rotateClockwise()) {
          targetAngle += 90f
        } else {
          targetAngle += diff
        }
        lastDir = arrow.direction
      }
      val ang by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
        label = "rot_${arrow.id}",
      )
      animatedAngles[arrow.id] = ang
    }
  }

  val hScroll = rememberScrollState()
  val vScroll = rememberScrollState()

  BoxWithConstraints(
    modifier = modifier
      .aspectRatio(1f)
      .clip(RoundedCornerShape(24.dp))
      .background(colors.boardBackground)
      .border(1.5.dp, colors.cellBorder, RoundedCornerShape(24.dp))
      .testTag("puzzle_board"),
  ) {
    val baseSizeDp = minOf(maxWidth, maxHeight)
    val zoomedSizeDp = baseSizeDp * zoomScale.coerceIn(1f, 2.6f)
    val padDp = 12.dp
    val innerSizeDp = (zoomedSizeDp - padDp * 2).coerceAtLeast(100.dp)

    val density = LocalDensity.current
    val boardPx = with(density) { innerSizeDp.toPx() }
    val padPx = with(density) { padDp.toPx() }
    val cellW = boardPx / board.cols
    val cellH = boardPx / board.rows
    val cellSizeDp = innerSizeDp / maxOf(board.rows, board.cols)

    val latestCellW by rememberUpdatedState(cellW)
    val latestCellH by rememberUpdatedState(cellH)

    fun dotCenter(pos: GridPos, extraX: Float = 0f): Offset =
      Offset(
        x = padPx + (pos.col + 0.5f) * cellW + extraX,
        y = padPx + (pos.row + 0.5f) * cellH,
      )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(
          if (zoomScale > 1.01f) {
            Modifier
              .horizontalScroll(hScroll)
              .verticalScroll(vScroll)
          } else {
            Modifier
          }
        ),
    ) {
      Box(modifier = Modifier.size(zoomedSizeDp)) {
        // Single authoritative touch handler — never restarts across moves!
        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
              detectTapGestures { offset ->
                val curBoard = latestBoard
                val cw = latestCellW
                val ch = latestCellH
                if (cw <= 0f || ch <= 0f) return@detectTapGestures

                val col = ((offset.x - padPx) / cw).toInt().coerceIn(0, curBoard.cols - 1)
                val row = ((offset.y - padPx) / ch).toInt().coerceIn(0, curBoard.rows - 1)
                var tapped = curBoard.arrowAt(GridPos(row, col))

                // Forgiving nearest-dot fallback for thin lines on dense 12x12–17x17 grids
                if (tapped == null) {
                  val fx = (offset.x - padPx) / cw
                  val fy = (offset.y - padPx) / ch
                  var bestDist = 0.72f
                  for (dr in -1..1) {
                    for (dc in -1..1) {
                      val nr = (row + dr).coerceIn(0, curBoard.rows - 1)
                      val nc = (col + dc).coerceIn(0, curBoard.cols - 1)
                      val cand = curBoard.arrowAt(GridPos(nr, nc)) ?: continue
                      val dx = fx - (nc + 0.5f)
                      val dy = fy - (nr + 0.5f)
                      val d = kotlin.math.sqrt(dx * dx + dy * dy)
                      if (d < bestDist) {
                        bestDist = d
                        tapped = cand
                      }
                    }
                  }
                }

                tapped?.let { latestOnArrowTap(it.id) }
              }
            },
        ) {
          val dotRadius = (cellW * 0.075f).coerceIn(1.8f, 7.5f)
          val strokeWidth = (cellW * 0.18f).coerceIn(3.6f, 15f)
          val headRadius = (strokeWidth * 1.48f).coerceIn(5.8f, 22f)

          // 1. Soft silhouette backing & dot-matrix strictly inside board.activeCells
          val isShaped = board.activeCells != null
          for (r in 0 until board.rows) {
            for (c in 0 until board.cols) {
              val pos = GridPos(r, c)
              val active = board.isActiveCell(pos)
              val center = dotCenter(pos)

              if (active) {
                if (isShaped) {
                  drawRoundRect(
                    color = colors.cellBorder.copy(alpha = 0.35f),
                    topLeft = Offset(center.x - cellW * 0.48f, center.y - cellH * 0.48f),
                    size = Size(cellW * 0.96f, cellH * 0.96f),
                    cornerRadius = CornerRadius(cellW * 0.18f, cellW * 0.18f),
                  )
                }
                drawCircle(color = colors.gridDot, radius = dotRadius, center = center)
              }

              if (pos in board.stones) {
                val s = cellW * 0.48f
                drawRoundRect(
                  color = colors.stoneTile,
                  topLeft = Offset(center.x - s / 2f, center.y - s / 2f),
                  size = Size(s, s),
                  cornerRadius = CornerRadius(s * 0.25f, s * 0.25f),
                )
              }

              val mirror = board.mirrors[pos]
              if (mirror != null) {
                val s = cellW * 0.56f
                drawRoundRect(
                  color = colors.prismTile,
                  topLeft = Offset(center.x - s / 2f, center.y - s / 2f),
                  size = Size(s, s),
                  cornerRadius = CornerRadius(s * 0.25f, s * 0.25f),
                )
                val half = s * 0.34f
                val p1 = if (mirror == MirrorType.SLASH) Offset(center.x - half, center.y + half) else Offset(center.x - half, center.y - half)
                val p2 = if (mirror == MirrorType.SLASH) Offset(center.x + half, center.y - half) else Offset(center.x + half, center.y + half)
                drawLine(colors.prismBeam, p1, p2, strokeWidth = strokeWidth * 0.7f, cap = StrokeCap.Round)
              }

              if (blockedPos == pos) {
                drawCircle(color = colors.blockedPulse.copy(alpha = 0.35f), radius = cellW * 0.38f, center = center)
                drawCircle(color = colors.blockedPulse, radius = cellW * 0.38f, center = center, style = Stroke(width = 3.5f))
              }
            }
          }

          // 2. Dotted Path Preview Ray
          if (previewRay != null) {
            val steps = when (previewRay) {
              is RayResult.Exit -> previewRay.path
              is RayResult.Blocked -> previewRay.path
            }
            val rayColor = if (previewRay is RayResult.Exit) {
              colors.keyArrow.copy(alpha = 0.85f)
            } else {
              colors.blockedPulse.copy(alpha = 0.78f)
            }
            if (steps.isNotEmpty()) {
              val rayPath = Path()
              val first = dotCenter(steps.first().pos)
              rayPath.moveTo(first.x, first.y)
              for (i in 1 until steps.size) {
                val pt = dotCenter(steps[i].pos)
                rayPath.lineTo(pt.x, pt.y)
              }
              if (previewRay is RayResult.Exit) {
                val last = steps.last().pos
                rayPath.lineTo(
                  padPx + (last.col + 0.5f + previewRay.exitDirection.dc * 0.75f) * cellW,
                  padPx + (last.row + 0.5f + previewRay.exitDirection.dr * 0.75f) * cellH,
                )
              }
              drawPath(
                path = rayPath,
                color = rayColor,
                style = Stroke(
                  width = (strokeWidth * 0.48f).coerceAtLeast(3f),
                  cap = StrokeCap.Round,
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                ),
              )
            }
          }

          // 3. Draw every active Snake / Pivot Arrow
          for (arrow in board.arrows) {
            val isShaking = shakeArrowId == arrow.id
            val xShake = if (isShaking) shakeAnim.value else 0f
            val isHinted = hintedAction?.arrowId == arrow.id
            val isSelected = selectedArrowId == arrow.id
            val isLocked = arrow.kind == ArrowKind.LOCKED && hasRemainingKeys

            val baseColor = when (arrow.kind) {
              ArrowKind.STANDARD -> colors.standardArrow
              ArrowKind.ROTATABLE -> colors.rotatableArrow
              ArrowKind.KEY -> colors.keyArrow
              ArrowKind.LOCKED -> if (isLocked) colors.lockedArrow.copy(alpha = 0.65f) else colors.lockedArrow
            }

            if (isHinted) {
              drawSnakeHighlightHalo(arrow, xShake, colors.hintHighlight.copy(alpha = hintPulse), strokeWidth * 1.9f, ::dotCenter)
            } else if (isSelected || (isRotateMode && arrow.kind == ArrowKind.ROTATABLE)) {
              drawSnakeHighlightHalo(arrow, xShake, baseColor.copy(alpha = 0.22f), strokeWidth * 1.9f, ::dotCenter)
            }

            if (arrow.cells.size == 1) {
              val angle = animatedAngles[arrow.id] ?: arrow.direction.degrees
              val center = dotCenter(arrow.head, xShake)
              val rad = angle * (PI / 180.0)
              val cosA = cos(rad).toFloat()
              val sinA = sin(rad).toFloat()
              val len = cellW * 0.30f
              val start = Offset(center.x - cosA * len, center.y - sinA * len)
              val tip = Offset(center.x + cosA * len, center.y + sinA * len)

              if (arrow.kind == ArrowKind.ROTATABLE) {
                drawCircle(
                  color = baseColor.copy(alpha = 0.25f),
                  radius = cellW * 0.40f,
                  center = center,
                  style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)),
                )
              }

              drawLine(color = baseColor, start = start, end = tip, strokeWidth = strokeWidth, cap = StrokeCap.Round)
              drawTriangleHead(tip = tip, angleRad = rad.toFloat(), size = headRadius, color = baseColor)
            } else {
              val path = Path()
              val pts = arrow.cells.map { dotCenter(it, xShake) }
              path.moveTo(pts.first().x, pts.first().y)
              for (i in 1 until pts.size) {
                path.lineTo(pts[i].x, pts[i].y)
              }
              val headPt = pts.last()
              val tipExtend = Offset(
                headPt.x + arrow.direction.dc * (cellW * 0.14f),
                headPt.y + arrow.direction.dr * (cellH * 0.14f),
              )
              path.lineTo(tipExtend.x, tipExtend.y)

              drawPath(
                path = path,
                color = baseColor,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
              )
              val angleRad = (arrow.direction.degrees * (PI / 180.0)).toFloat()
              drawTriangleHead(tip = tipExtend, angleRad = angleRad, size = headRadius, color = baseColor)
            }
          }

          // 4. Flying snake exit animation via PathMeasure
          activeFly?.let { anim ->
            val t = flyProgress.value
            val flyColor = when (anim.arrow.kind) {
              ArrowKind.STANDARD -> colors.standardArrow
              ArrowKind.ROTATABLE -> colors.rotatableArrow
              ArrowKind.KEY -> colors.keyArrow
              ArrowKind.LOCKED -> colors.lockedArrow
            }
            val railPts = buildList {
              anim.arrow.cells.forEach { add(dotCenter(it)) }
              anim.path.drop(1).forEach { add(dotCenter(it.pos)) }
              val lastPos = anim.path.last().pos
              add(
                Offset(
                  padPx + (lastPos.col + 0.5f + anim.exitDirection.dc * 1.8f) * cellW,
                  padPx + (lastPos.row + 0.5f + anim.exitDirection.dr * 1.8f) * cellH,
                )
              )
            }
            if (railPts.size >= 2) {
              val fullRail = Path().apply {
                moveTo(railPts.first().x, railPts.first().y)
                for (i in 1 until railPts.size) lineTo(railPts[i].x, railPts[i].y)
              }
              val bodyLen = if (anim.arrow.cells.size == 1) {
                cellW * 0.6f
              } else {
                val bodyOnly = Path().apply {
                  val bodyPts = anim.arrow.cells.map { dotCenter(it) }
                  moveTo(bodyPts.first().x, bodyPts.first().y)
                  for (i in 1 until bodyPts.size) lineTo(bodyPts[i].x, bodyPts[i].y)
                }
                PathMeasure().apply { setPath(bodyOnly, false) }.length
              }
              val pm = PathMeasure().apply { setPath(fullRail, false) }
              val totalLen = pm.length
              val startDist = (t * totalLen).coerceIn(0f, totalLen)
              val stopDist = (startDist + bodyLen).coerceIn(0f, totalLen)
              if (stopDist > startDist) {
                val seg = Path()
                pm.getSegment(startDist, stopDist, seg, true)
                drawPath(
                  path = seg,
                  color = flyColor.copy(alpha = (1f - t * 0.65f).coerceIn(0f, 1f)),
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                val tipPos = pm.getPosition(stopDist)
                val tangent = pm.getTangent(stopDist)
                drawTriangleHead(
                  tip = tipPos,
                  angleRad = atan2(tangent.y, tangent.x),
                  size = headRadius,
                  color = flyColor.copy(alpha = (1f - t * 0.65f).coerceIn(0f, 1f)),
                )
              }
            }
          }

          // 5. Victory Confetti Burst
          if (isWon && victoryBurst.value > 0f && victoryBurst.value < 1f) {
            val p = victoryBurst.value
            val center = Offset(size.width / 2f, size.height / 2f)
            val palette = listOf(colors.rotatableArrow, colors.keyArrow, colors.hintHighlight, colors.prismBeam)
            val rng = Random(42)
            for (i in 0 until 28) {
              val angle = rng.nextFloat() * (2f * PI.toFloat())
              val dist = (0.25f + rng.nextFloat() * 0.65f) * size.minDimension * p
              val radius = (1f - p) * 10f + 3f
              val pt = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
              drawCircle(color = palette[i % palette.size].copy(alpha = 1f - p), radius = radius, center = pt)
            }
          }
        }

        // Semantic accessibility + test nodes ONLY (no .clickable stealing raw pointer events from Canvas!)
        board.arrows.forEach { arrow ->
          val head = arrow.head
          val tail = arrow.tail
          val headX = (padPx + head.col * cellW).roundToInt()
          val headY = (padPx + head.row * cellH).roundToInt()

          Box(
            modifier = Modifier
              .offset { IntOffset(headX, headY) }
              .size(cellSizeDp)
              .semantics {
                contentDescription = "${arrow.kind.name.lowercase()} arrow facing ${arrow.direction.name.lowercase()}"
                onClick {
                  onArrowTap(arrow.id)
                  true
                }
              }
              .testTag("arrow_tile_${arrow.id}"),
          )

          val badgeSize = (cellSizeDp * 0.38f).coerceIn(16.dp, 22.dp)
          when (arrow.kind) {
            ArrowKind.ROTATABLE -> {
              val bx = (padPx + (head.col + 0.62f) * cellW).roundToInt()
              val by = (padPx + (head.row + 0.04f) * cellH).roundToInt()
              Box(
                modifier = Modifier
                  .offset { IntOffset(bx, by) }
                  .size(badgeSize)
                  .clip(CircleShape)
                  .background(colors.rotatableArrow)
                  .clickable { onRotateBadgeTap(arrow.id) }
                  .testTag("rotate_badge_${arrow.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rotate 90 degrees", tint = Color.White, modifier = Modifier.fillMaxSize(0.76f))
              }
            }
            ArrowKind.KEY -> {
              val bx = (padPx + (tail.col + 0.56f) * cellW).roundToInt()
              val by = (padPx + (tail.row + 0.56f) * cellH).roundToInt()
              Box(
                modifier = Modifier
                  .offset { IntOffset(bx, by) }
                  .size(badgeSize)
                  .clip(CircleShape)
                  .background(colors.keyArrow),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.Key, contentDescription = "Key arrow", tint = Color.White, modifier = Modifier.fillMaxSize(0.74f))
              }
            }
            ArrowKind.LOCKED -> {
              val isLocked = hasRemainingKeys
              val bx = (padPx + (tail.col + 0.56f) * cellW).roundToInt()
              val by = (padPx + (tail.row + 0.56f) * cellH).roundToInt()
              Box(
                modifier = Modifier
                  .offset { IntOffset(bx, by) }
                  .size(badgeSize)
                  .clip(CircleShape)
                  .background(colors.lockedArrow),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                  contentDescription = if (isLocked) "Locked" else "Unlocked",
                  tint = Color.White,
                  modifier = Modifier.fillMaxSize(0.72f),
                )
              }
            }
            ArrowKind.STANDARD -> Unit
          }
        }
      }
    }
  }
}

private inline fun DrawScope.drawSnakeHighlightHalo(
  arrow: ArrowTile,
  xShake: Float,
  color: Color,
  width: Float,
  dotCenter: (GridPos, Float) -> Offset,
) {
  if (arrow.cells.size == 1) {
    drawCircle(color = color, radius = width * 0.85f, center = dotCenter(arrow.head, xShake))
  } else {
    val pts = arrow.cells.map { dotCenter(it, xShake) }
    val p = Path().apply {
      moveTo(pts.first().x, pts.first().y)
      for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    }
    drawPath(
      path = p,
      color = color,
      style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}

private fun DrawScope.drawTriangleHead(
  tip: Offset,
  angleRad: Float,
  size: Float,
  color: Color,
) {
  val forward = Offset(cos(angleRad), sin(angleRad))
  val perp = Offset(-forward.y, forward.x)
  val tipApex = Offset(tip.x + forward.x * size * 0.72f, tip.y + forward.y * size * 0.72f)
  val baseCenter = Offset(tip.x - forward.x * size * 0.36f, tip.y - forward.y * size * 0.36f)
  val leftWing = Offset(baseCenter.x + perp.x * size * 0.70f, baseCenter.y + perp.y * size * 0.70f)
  val rightWing = Offset(baseCenter.x - perp.x * size * 0.70f, baseCenter.y - perp.y * size * 0.70f)

  val tri = Path().apply {
    moveTo(tipApex.x, tipApex.y)
    lineTo(leftWing.x, leftWing.y)
    lineTo(rightWing.x, rightWing.y)
    close()
  }
  drawPath(path = tri, color = color)
}

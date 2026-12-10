package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val MidnightNavy = Color(0xFF0F172A)
val SlateSurface = Color(0xFF1E293B)
val SlateElevated = Color(0xFF283548)
val SlateBorder = Color(0xFF334155)

val IvoryBackground = Color(0xFFF8FAFC)
val IvorySurface = Color(0xFFFFFFFF)
val IvoryElevated = Color(0xFFF1F5F9)
val IvoryBorder = Color(0xFFE2E8F0)

val ElectricCyan = Color(0xFF22D3EE)
val DeepCyan = Color(0xFF0891B2)
val WarmGold = Color(0xFFFBBF24)
val DeepGold = Color(0xFFD97706)
val CoralRose = Color(0xFFFB7185)
val DeepCoral = Color(0xFFE11D48)
val EmeraldMint = Color(0xFF34D399)
val DeepEmerald = Color(0xFF059669)
val PrismViolet = Color(0xFFA78BFA)
val DeepViolet = Color(0xFF7C3AED)

@Immutable
data class MalixColors(
  val boardBackground: Color,
  val gridDot: Color,
  val cellBorder: Color,
  val standardArrow: Color,
  val rotatableArrow: Color,
  val keyArrow: Color,
  val lockedArrow: Color,
  val stoneTile: Color,
  val stoneHighlight: Color,
  val prismTile: Color,
  val prismBeam: Color,
  val hintHighlight: Color,
  val blockedPulse: Color,
  val heartRed: Color,
  val starGold: Color,
  val subtleText: Color,
)

val DarkMalixColors = MalixColors(
  boardBackground = Color(0xFF0B1220),
  gridDot = Color(0xFF334155),
  cellBorder = Color(0xFF1E293B),
  standardArrow = Color(0xFFE2E8F0),
  rotatableArrow = Color(0xFFF59E0B),
  keyArrow = Color(0xFF10B981),
  lockedArrow = Color(0xFFF43F5E),
  stoneTile = Color(0xFF475569),
  stoneHighlight = Color(0xFF64748B),
  prismTile = Color(0xFF2E1065),
  prismBeam = Color(0xFFC084FC),
  hintHighlight = Color(0xFF38BDF8),
  blockedPulse = Color(0xFFEF4444),
  heartRed = Color(0xFFF43F5E),
  starGold = Color(0xFFFBBF24),
  subtleText = Color(0xFF94A3B8),
)

val LightMalixColors = MalixColors(
  boardBackground = Color(0xFFFFFFFF),
  gridDot = Color(0xFFCBD5E1),
  cellBorder = Color(0xFFE2E8F0),
  standardArrow = Color(0xFF0F172A),
  rotatableArrow = Color(0xFFD97706),
  keyArrow = Color(0xFF059669),
  lockedArrow = Color(0xFFE11D48),
  stoneTile = Color(0xFF475569),
  stoneHighlight = Color(0xFF94A3B8),
  prismTile = Color(0xFFEDE9FE),
  prismBeam = Color(0xFF7C3AED),
  hintHighlight = Color(0xFF0284C7),
  blockedPulse = Color(0xFFDC2626),
  heartRed = Color(0xFFEF4444),
  starGold = Color(0xFFF59E0B),
  subtleText = Color(0xFF64748B),
)

val LocalMalixColors = staticCompositionLocalOf { LightMalixColors }

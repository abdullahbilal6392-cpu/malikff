package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = ElectricCyan,
  onPrimary = MidnightNavy,
  primaryContainer = Color(0xFF0E3A4A),
  onPrimaryContainer = Color(0xFFA5F3FC),
  secondary = WarmGold,
  onSecondary = MidnightNavy,
  secondaryContainer = Color(0xFF422E06),
  onSecondaryContainer = Color(0xFFFDE68A),
  tertiary = PrismViolet,
  onTertiary = MidnightNavy,
  tertiaryContainer = Color(0xFF2E1065),
  onTertiaryContainer = Color(0xFFEDE9FE),
  background = MidnightNavy,
  onBackground = Color(0xFFF8FAFC),
  surface = SlateSurface,
  onSurface = Color(0xFFF8FAFC),
  surfaceVariant = SlateElevated,
  onSurfaceVariant = Color(0xFF94A3B8),
  outline = SlateBorder,
  error = CoralRose,
  onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
  primary = DeepCyan,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFCFFAFE),
  onPrimaryContainer = Color(0xFF083344),
  secondary = DeepGold,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFFEF3C7),
  onSecondaryContainer = Color(0xFF451A03),
  tertiary = DeepViolet,
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFEDE9FE),
  onTertiaryContainer = Color(0xFF2E1065),
  background = IvoryBackground,
  onBackground = MidnightNavy,
  surface = IvorySurface,
  onSurface = MidnightNavy,
  surfaceVariant = IvoryElevated,
  onSurfaceVariant = Color(0xFF475569),
  outline = IvoryBorder,
  error = DeepCoral,
  onError = Color.White,
)

val MalixShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MalixArrowTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkMalixColors else LightMalixColors

  CompositionLocalProvider(LocalMalixColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = MalixTypography,
      shapes = MalixShapes,
      content = content,
    )
  }
}

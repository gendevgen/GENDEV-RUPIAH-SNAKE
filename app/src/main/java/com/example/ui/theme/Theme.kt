package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RupiahSnakeColorScheme = darkColorScheme(
  primary = EmeraldPrimary,
  onPrimary = TextDark,
  primaryContainer = EmeraldDark,
  onPrimaryContainer = TextPrimary,
  secondary = GoldSecondary,
  onSecondary = TextDark,
  secondaryContainer = GoldDark,
  onSecondaryContainer = TextPrimary,
  tertiary = CoralTertiary,
  onTertiary = TextDark,
  background = ArcadeNavyDeep,
  onBackground = TextPrimary,
  surface = ArcadeNavySurface,
  onSurface = TextPrimary,
  surfaceVariant = ArcadeNavyCard,
  onSurfaceVariant = TextSecondary,
  outline = ArcadeNavyBorder,
  error = DangerRed,
  onError = TextPrimary,
)

private val ArcadeShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun RupiahSnakeTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = RupiahSnakeColorScheme,
    typography = Typography,
    shapes = ArcadeShapes,
    content = content,
  )
}

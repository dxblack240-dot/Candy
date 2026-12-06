package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SugarPopDarkColorScheme = darkColorScheme(
  primary = BerryPink,
  onPrimary = Color.White,
  primaryContainer = BerryPinkDark,
  onPrimaryContainer = Color.White,
  secondary = MintBurst,
  onSecondary = PlumNight,
  secondaryContainer = MintBurstDark,
  onSecondaryContainer = Color.White,
  tertiary = SunGold,
  onTertiary = PlumNight,
  tertiaryContainer = SunGoldDark,
  onTertiaryContainer = Color.White,
  background = PlumNight,
  onBackground = Color.White,
  surface = PlumDeep,
  onSurface = Color.White,
  surfaceVariant = PlumCard,
  onSurfaceVariant = Color(0xFFE5D4FA),
  error = DangerCoral,
  onError = Color.White,
)

private val SugarPopLightColorScheme = lightColorScheme(
  primary = BerryPink,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFFFD8E7),
  onPrimaryContainer = BerryPinkDark,
  secondary = MintBurst,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFC9FFF0),
  onSecondaryContainer = MintBurstDark,
  tertiary = SunGold,
  onTertiary = PlumNight,
  tertiaryContainer = Color(0xFFFFF0C2),
  onTertiaryContainer = SunGoldDark,
  background = CreamSurface,
  onBackground = TextDark,
  surface = CreamCard,
  onSurface = TextDark,
  surfaceVariant = SoftLavender,
  onSurfaceVariant = TextMuted,
  error = DangerCoral,
  onError = Color.White,
)

val SugarPopShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
  extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun SugarPopTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) SugarPopDarkColorScheme else SugarPopLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = SugarPopTypography,
    shapes = SugarPopShapes,
    content = content,
  )
}

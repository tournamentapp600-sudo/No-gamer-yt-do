package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArenaDarkColorScheme =
  darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = RoyalPurple,
    onPrimaryContainer = TextPrimary,
    secondary = VioletLight,
    onSecondary = Color.White,
    tertiary = CyanAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = BorderStroke,
    error = CrimsonDanger,
    onError = Color.White,
  )

val ArenaShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun TournamentArenaTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ArenaDarkColorScheme,
    typography = Typography,
    shapes = ArenaShapes,
    content = content,
  )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme =
  darkColorScheme(
    primary = ElectricMint,
    onPrimary = OnElectricMint,
    primaryContainer = ElectricMintContainer,
    onPrimaryContainer = ElectricMint,
    secondary = NeonCoral,
    onSecondary = AlabasterText,
    secondaryContainer = NeonCoralContainer,
    onSecondaryContainer = OnNeonCoral,
    tertiary = VioletPulse,
    onTertiary = AlabasterText,
    tertiaryContainer = VioletPulseContainer,
    onTertiaryContainer = AlabasterText,
    background = StudioObsidian,
    onBackground = AlabasterText,
    surface = StudioSurface,
    onSurface = AlabasterText,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutline,
    error = ErrorCrimson,
    onError = StudioObsidian,
  )

private val StudioShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun PresetDropTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = StudioDarkColorScheme,
    typography = Typography,
    shapes = StudioShapes,
    content = content,
  )
}

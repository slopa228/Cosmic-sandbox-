package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CosmicDarkColorScheme = darkColorScheme(
    primary = CosmicCyan,
    onPrimary = SpaceAbyss,
    primaryContainer = SpacePanelElevated,
    onPrimaryContainer = StarlightWhite,
    secondary = CosmicViolet,
    onSecondary = StarlightWhite,
    secondaryContainer = SpacePanel,
    onSecondaryContainer = StarlightWhite,
    tertiary = CosmicMagenta,
    onTertiary = StarlightWhite,
    background = SpaceAbyss,
    onBackground = StarlightWhite,
    surface = SpaceSurface,
    onSurface = StarlightWhite,
    surfaceVariant = SpacePanel,
    onSurfaceVariant = NebulaMuted,
    outline = SpaceBorder,
    outlineVariant = SpacePanelElevated,
    error = DeadRed,
    onError = StarlightWhite
)

private val CosmicShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CosmicSandboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = AppTypography,
        shapes = CosmicShapes,
        content = content
    )
}

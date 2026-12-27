package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FuriaAbisalColorScheme = darkColorScheme(
    primary = BioCyan,
    onPrimary = AbyssDeep,
    primaryContainer = OceanCardBright,
    onPrimaryContainer = TextPrimary,
    secondary = SunGold,
    onSecondary = AbyssDeep,
    secondaryContainer = OceanCard,
    onSecondaryContainer = SunGold,
    tertiary = GemAmethyst,
    onTertiary = AbyssDeep,
    background = AbyssDeep,
    onBackground = TextPrimary,
    surface = OceanSurface,
    onSurface = TextPrimary,
    surfaceVariant = OceanCard,
    onSurfaceVariant = TextSecondary,
    error = CoralDanger,
    onError = TextPrimary,
    outline = BorderGlow
)

private val FuriaAbisalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun FuriaAbisalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FuriaAbisalColorScheme,
        typography = AppTypography,
        shapes = FuriaAbisalShapes,
        content = content
    )
}

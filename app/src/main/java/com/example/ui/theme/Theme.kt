package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DilzzDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = ObsidianVoid,
    primaryContainer = ObsidianSurfaceElevated,
    onPrimaryContainer = CyanElectric,
    secondary = VioletVivid,
    onSecondary = TextPrimary,
    secondaryContainer = VioletDeep.copy(alpha = 0.3f),
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldGranted,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderLight,
    outlineVariant = SlateDisabled,
    error = RoseBlocked,
    onError = TextPrimary
)

val DilzzShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DilzzXyXitTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DilzzDarkColorScheme,
        typography = AppTypography,
        shapes = DilzzShapes,
        content = content
    )
}

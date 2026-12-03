package com.dilzzxyxit.control.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ControlDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = ObsidianVoid,
    primaryContainer = ObsidianSurfaceElevated,
    onPrimaryContainer = CyanElectric,
    secondary = VioletVivid,
    onSecondary = TextPrimary,
    secondaryContainer = VioletDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldLive,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = RoseBlocked,
    onError = TextPrimary,
    outline = CyanElectric.copy(alpha = 0.3f)
)

private val ControlShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DilzzControlTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ControlDarkColorScheme,
        typography = ControlTypography,
        shapes = ControlShapes,
        content = content
    )
}

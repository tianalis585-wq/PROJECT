package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass optical rendering is active on Android 10 (API 29) and above,
 * falling back cleanly to high-contrast Midnight Obsidian surfaces on older OS versions.
 */
fun isLiquidGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

@Composable
fun ObsidianAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glassSupported = isLiquidGlassSupported()
    val infiniteTransition = rememberInfiniteTransition(label = "obsidian_ambient")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, ObsidianDeep, Color(0xFF05070D))
                )
            )
    ) {
        if (glassSupported) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cyanCenter = Offset(
                    x = size.width * (0.14f + 0.14f * drift),
                    y = size.height * (0.08f + 0.06f * drift)
                )
                val violetCenter = Offset(
                    x = size.width * (0.90f - 0.16f * drift),
                    y = size.height * (0.38f - 0.06f * drift)
                )
                val indigoCenter = Offset(
                    x = size.width * (0.30f + 0.20f * (1f - drift)),
                    y = size.height * 0.88f
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyanElectric.copy(alpha = 0.17f),
                            CyanGlow.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = cyanCenter,
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = cyanCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VioletVivid.copy(alpha = 0.16f),
                            VioletDeep.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = violetCenter,
                        radius = size.width * 0.84f
                    ),
                    radius = size.width * 0.84f,
                    center = violetCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = indigoCenter,
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = indigoCenter
                )
            }
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentGlow: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glassSupported = isLiquidGlassSupported()
    val containerBrush = if (glassSupported) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A2238).copy(alpha = 0.56f),
                ObsidianSurface.copy(alpha = 0.66f),
                Color(0xFF0A0E1A).copy(alpha = 0.78f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(ObsidianSurface, ObsidianSurface)
        )
    }

    val borderBrush = if (glassSupported) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                (accentGlow ?: CyanElectric).copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(SlateDisabled, SlateDisabled)
        )
    }

    Box(
        modifier = modifier
            .then(
                if (glassSupported && accentGlow != null) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentGlow.copy(alpha = 0.09f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, 0f),
                                radius = size.maxDimension * 0.85f
                            ),
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(brush = containerBrush, shape = shape)
            .drawBehind {
                if (glassSupported) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f),
                                (accentGlow ?: CyanElectric).copy(alpha = 0.26f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(24.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 24.dp.toPx(), 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun LiquidGlassBadge(
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF161D33).copy(alpha = 0.72f),
    borderColor: Color = CyanElectric.copy(alpha = 0.42f),
    cornerRadius: Dp = 50.dp,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = if (isLiquidGlassSupported()) containerColor else ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

@Composable
fun LiquidGlassActionButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable RowScope.() -> Unit
) {
    val glassSupported = isLiquidGlassSupported()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cta_press_scale"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "cta_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )

    val backgroundBrush = when {
        !enabled -> Brush.horizontalGradient(
            colors = listOf(
                SlateDisabled.copy(alpha = 0.44f),
                SlateDisabled.copy(alpha = 0.30f)
            )
        )
        glassSupported -> Brush.horizontalGradient(
            colors = listOf(
                CyanElectric,
                Color(0xFF60A5FA),
                VioletVivid
            )
        )
        else -> Brush.horizontalGradient(
            colors = listOf(CyanGlow, VioletDeep)
        )
    }

    val borderBrush = if (enabled) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.75f),
                CyanElectric.copy(alpha = 0.55f),
                VioletVivid.copy(alpha = 0.55f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                SlateDisabled.copy(alpha = 0.55f),
                SlateDisabled.copy(alpha = 0.35f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .minimumInteractiveComponentSize()
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(brush = backgroundBrush, shape = shape)
            .drawBehind {
                if (enabled && glassSupported) {
                    val sweepStart = size.width * (shimmerOffset - 0.25f)
                    val sweepEnd = size.width * (shimmerOffset + 0.25f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            start = Offset(sweepStart, 0f),
                            end = Offset(sweepEnd, size.height)
                        )
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

package com.example.ui.theme

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fluid iOS 26 spring physics mandated across Bee Surf:
 * dampingRatio = 0.72f, stiffness = 380f.
 */
fun <T> liquidGlassSpring(): SpringSpec<T> = spring(
    dampingRatio = 0.72f,
    stiffness = 380f
)

/**
 * Applies real-time Android 12+ RenderEffect blur to a surface or backdrop layer.
 */
fun Modifier.backdropBlur(radiusDp: Dp): Modifier = this.graphicsLayer {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusDp > 0.dp) {
        val radiusPx = radiusDp.toPx().coerceAtLeast(1f)
        renderEffect = AndroidRenderEffect
            .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    }
}

/**
 * Unified Apple iOS 26 + Material 3 "Liquid Glass" Backdrop Modifier:
 * Applies frosted blur, calibrated translucent luminance, specular rim border,
 * and top-edge highlight. Intended for glass backdrop layers rather than text/icon children.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 10.dp,
    tintOverride: Color? = null,
    alphaMultiplier: Float = 1f,
    paletteOverride: LiquidGlassPalette? = null
): Modifier = composed {
    val palette = paletteOverride ?: LocalLiquidGlassPalette.current
    val effectiveBlurDp = if (palette.blurRadiusDp > 0.dp) {
        palette.blurRadiusDp.coerceIn(10.dp, 24.dp)
    } else {
        14.dp
    }

    val safeAlpha = alphaMultiplier.coerceIn(0.2f, 1.25f)
    val baseTop = tintOverride ?: palette.glassTopSheen
    val baseMid = tintOverride ?: palette.glassBody
    val baseBottom = tintOverride ?: palette.glassBottomAmbient

    val topSheen = baseTop.copy(
        alpha = (baseTop.alpha * safeAlpha).coerceIn(if (palette.isDark) 0.24f else 0.52f, 0.94f)
    )
    val midBody = baseMid.copy(
        alpha = (baseMid.alpha * safeAlpha).coerceIn(if (palette.isDark) 0.30f else 0.60f, 0.96f)
    )
    val bottomAmbient = baseBottom.copy(
        alpha = (baseBottom.alpha * safeAlpha).coerceIn(if (palette.isDark) 0.36f else 0.66f, 0.98f)
    )

    val luminanceBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to topSheen,
            0.40f to midBody,
            1.0f to bottomAmbient
        )
    )

    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to palette.rimTopLeftHighlight,
            0.50f to palette.rimMidEdge,
            1.0f to palette.rimBottomRightFade
        ),
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    val frostFactor = (effectiveBlurDp.value / 24f).coerceIn(0f, 1f)

    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = palette.ambientShadow,
            spotColor = palette.ambientShadow,
            clip = false
        )
        .clip(shape)
        .graphicsLayer {
            clip = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effectiveBlurDp > 0.dp) {
                val blurPx = effectiveBlurDp.toPx().coerceAtLeast(1f)
                renderEffect = AndroidRenderEffect
                    .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        }
        .background(brush = luminanceBrush, shape = shape)
        .drawBehind {
            val causticTopAlpha = if (palette.isDark) {
                (0.14f + frostFactor * 0.10f).coerceIn(0.12f, 0.26f)
            } else {
                (0.26f + frostFactor * 0.14f).coerceIn(0.22f, 0.42f)
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = causticTopAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (size.height * 0.28f).coerceAtLeast(1f)
                )
            )
        }
        .border(width = 1.dp, brush = rimBrush, shape = shape)
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 10.dp,
    tintOverride: Color? = null,
    alphaMultiplier: Float = 1f,
    paletteOverride: LiquidGlassPalette? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .liquidGlass(
                    shape = shape,
                    elevation = elevation,
                    tintOverride = tintOverride,
                    alphaMultiplier = alphaMultiplier,
                    paletteOverride = paletteOverride
                )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .liquidGlass(shape = CircleShape, elevation = 8.dp, tintOverride = tintOverride)
        )
        Box(
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

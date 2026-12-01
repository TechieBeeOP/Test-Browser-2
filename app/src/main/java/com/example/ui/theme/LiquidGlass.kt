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
 * Applies real-time Android 12+ RenderEffect blur to a backdrop surface (e.g. wallpaper layer)
 * so floating Liquid Glass cards and bars refract real diffused light behind them.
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
 * Authentic Apple iOS 26 "Liquid Glass" Surface Modifier:
 * 1. Soft ambient elevation shadow calibrated to Day/Night mode.
 * 2. Multi-stop vertical luminance gradient calibrated to the user's Glass Translucency slider
 *    (smoky 22-28% crystal glass in Dark Mode; milky crystal frost in Day Mode).
 * 3. Diagonal 1.dp silver-white specular rim border (bright top-left highlight fading to subtle edge).
 * 4. Top-edge optical specular caustic band drawn behind content.
 *
 * NOTE: Never stack `liquidGlass` inside another `liquidGlass` container;
 * inner active pills use clean tinted/solid high-contrast capsules instead.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 10.dp,
    tintOverride: Color? = null,
    alphaMultiplier: Float = 1f,
    paletteOverride: LiquidGlassPalette? = null
): Modifier = composed {
    val palette = paletteOverride ?: LocalLiquidGlassPalette.current
    val topSheen = (tintOverride ?: palette.glassTopSheen).copy(
        alpha = ((tintOverride ?: palette.glassTopSheen).alpha * alphaMultiplier).coerceIn(0f, 1f)
    )
    val midBody = (tintOverride ?: palette.glassBody).copy(
        alpha = ((tintOverride ?: palette.glassBody).alpha * alphaMultiplier).coerceIn(0f, 1f)
    )
    val bottomAmbient = (tintOverride ?: palette.glassBottomAmbient).copy(
        alpha = ((tintOverride ?: palette.glassBottomAmbient).alpha * alphaMultiplier).coerceIn(0f, 1f)
    )

    val luminanceBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to topSheen,
            0.35f to midBody,
            1.0f to bottomAmbient
        )
    )

    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to palette.rimTopLeftHighlight,
            0.48f to palette.rimMidEdge,
            1.0f to palette.rimBottomRightFade
        ),
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    val frostFactor = (palette.blurRadiusDp.value / 30f).coerceIn(0f, 1f)

    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = palette.ambientShadow,
            spotColor = palette.ambientShadow,
            clip = false
        )
        .clip(shape)
        .background(brush = luminanceBrush, shape = shape)
        .drawBehind {
            // Subtle top-edge optical specular caustic band scaled by blur/frost feel
            val causticTopAlpha = if (palette.isDark) {
                (0.14f + frostFactor * 0.14f).coerceIn(0.10f, 0.30f)
            } else {
                (0.32f + frostFactor * 0.24f).coerceIn(0.25f, 0.60f)
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = causticTopAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (size.height * 0.30f).coerceAtLeast(1f)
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
    Box(
        modifier = modifier.liquidGlass(
            shape = shape,
            elevation = elevation,
            tintOverride = tintOverride,
            alphaMultiplier = alphaMultiplier,
            paletteOverride = paletteOverride
        ),
        contentAlignment = contentAlignment,
        content = content
    )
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
            .liquidGlass(shape = CircleShape, elevation = 8.dp, tintOverride = tintOverride)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

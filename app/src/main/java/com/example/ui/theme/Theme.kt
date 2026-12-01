package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val glassTopSheen: Color,
    val glassBody: Color,
    val glassBottomAmbient: Color,
    val rimTopLeftHighlight: Color,
    val rimMidEdge: Color,
    val rimBottomRightFade: Color,
    val ambientShadow: Color,
    val activeCapsuleFill: Color,
    val activeCapsuleContent: Color,
    val inactiveIconTint: Color,
    val cardInnerSurface: Color,
    val positiveAccent: Color,
    val negativeAccent: Color,
    val translucency: Float = 0.26f,
    val blurRadiusDp: Dp = 18.dp
)

/**
 * Dynamically builds the Day (milky-white crystal) or Night (true smoky 22-28% translucent iOS glass)
 * Liquid Glass palette calibrated by user Translucency (0f..1f) and Blur Intensity (0..30dp).
 */
fun buildLiquidGlassPalette(
    isDark: Boolean,
    translucency: Float = 0.26f,
    blurRadiusDp: Float = 18f
): LiquidGlassPalette {
    val t = translucency.coerceIn(0f, 1f)
    val blur = blurRadiusDp.coerceIn(0f, 30f).dp
    return if (isDark) {
        // True smoky iOS 26 Dark Liquid Glass:
        // At default t = 0.26f -> body alpha ~0.24-0.28 (translucent smoky crystal, NOT heavy solid black)
        // with crisp silver-white crystal specular borders.
        val bodyAlpha = (0.10f + t * 0.62f).coerceIn(0.08f, 0.78f)
        val topAlpha = (bodyAlpha + 0.08f).coerceIn(0.14f, 0.84f)
        val bottomAlpha = (bodyAlpha + 0.04f).coerceIn(0.10f, 0.80f)
        val innerAlpha = (bodyAlpha * 0.92f).coerceIn(0.14f, 0.66f)
        LiquidGlassPalette(
            isDark = true,
            glassTopSheen = Color(0xFF1F2A3F).copy(alpha = topAlpha),
            glassBody = Color(0xFF111827).copy(alpha = bodyAlpha),
            glassBottomAmbient = Color(0xFF0A101E).copy(alpha = bottomAlpha),
            // Crisp silver-white crystal borders
            rimTopLeftHighlight = Color(0xB8F8FAFC),
            rimMidEdge = Color(0x52E2E8F0),
            rimBottomRightFade = Color(0x28CBD5E1),
            ambientShadow = Color(0x45000000),
            activeCapsuleFill = Color(0xFFF8FAFC),
            activeCapsuleContent = Color(0xFF090C16),
            inactiveIconTint = Color(0xFFFFFFFF),
            cardInnerSurface = Color(0xFF1B2438).copy(alpha = innerAlpha),
            positiveAccent = TickerPositiveNight,
            negativeAccent = TickerNegativeNight,
            translucency = t,
            blurRadiusDp = blur
        )
    } else {
        // Milky-white translucent crystal glass in Light/Day mode:
        // At default t = 0.26f -> luminous ~0.68-0.78 milky frost; smoothly responds across 0..100%.
        val bodyAlpha = (0.48f + t * 0.44f).coerceIn(0.36f, 0.92f)
        val topAlpha = (bodyAlpha + 0.14f).coerceIn(0.50f, 0.96f)
        val bottomAlpha = (bodyAlpha - 0.06f).coerceIn(0.32f, 0.88f)
        val innerAlpha = (0.64f + t * 0.26f).coerceIn(0.55f, 0.92f)
        LiquidGlassPalette(
            isDark = false,
            glassTopSheen = Color(0xFFFFFFFF).copy(alpha = topAlpha),
            glassBody = Color(0xFFF8FAFC).copy(alpha = bodyAlpha),
            glassBottomAmbient = Color(0xFFE8F0FA).copy(alpha = bottomAlpha),
            rimTopLeftHighlight = Color(0xFAFFFFFF),
            rimMidEdge = Color(0x88FFFFFF),
            rimBottomRightFade = Color(0x2E0F172A),
            ambientShadow = Color(0x1E0F172A),
            activeCapsuleFill = Color(0xFF0F172A),
            activeCapsuleContent = Color(0xFFFFFFFF),
            inactiveIconTint = Color(0xFF1E293B),
            cardInnerSurface = Color(0xFFFFFFFF).copy(alpha = innerAlpha),
            positiveAccent = TickerPositiveDay,
            negativeAccent = TickerNegativeDay,
            translucency = t,
            blurRadiusDp = blur
        )
    }
}

val LocalLiquidGlassPalette = staticCompositionLocalOf {
    buildLiquidGlassPalette(isDark = true, translucency = 0.26f, blurRadiusDp = 18f)
}

private val BeeSurfLightColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = DayOnPrimary,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = DaySecondary,
    onSecondary = DayOnSecondary,
    secondaryContainer = DaySecondaryContainer,
    onSecondaryContainer = DayOnSecondaryContainer,
    tertiary = DayTertiary,
    onTertiary = DayOnTertiary,
    background = DayBackground,
    onBackground = DayOnBackground,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = DayOnSurfaceMuted,
    error = DayError,
    onError = DayOnError,
    outline = DayOutline
)

private val BeeSurfDarkColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    onSecondary = NightOnSecondary,
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = NightOnSecondaryContainer,
    tertiary = NightTertiary,
    onTertiary = NightOnTertiary,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceMuted,
    error = NightError,
    onError = NightOnError,
    outline = NightOutline
)

@Composable
fun BeeSurfTheme(
    darkTheme: Boolean,
    glassTranslucency: Float = 0.26f,
    glassBlurDp: Float = 18f,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BeeSurfDarkColorScheme else BeeSurfLightColorScheme
    val glassPalette = remember(darkTheme, glassTranslucency, glassBlurDp) {
        buildLiquidGlassPalette(
            isDark = darkTheme,
            translucency = glassTranslucency,
            blurRadiusDp = glassBlurDp
        )
    }

    CompositionLocalProvider(LocalLiquidGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BeeSurfTypography,
            content = content
        )
    }
}

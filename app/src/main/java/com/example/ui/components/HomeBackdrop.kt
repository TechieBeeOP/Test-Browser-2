package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BrowserPreferences
import com.example.data.local.WallpaperMode
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.backdropBlur
import java.io.File

/**
 * Dual-mode Home Screen Backdrop:
 * 1. Built-in Day/Night dynamic ambient mesh gradients (Pearl/Champagne vs Obsidian/Indigo/Amber).
 * 2. Automatic Bing Daily scenic wallpaper with crossfade + live RenderEffect Blur Intensity (0-30dp).
 * 3. Custom gallery photo picked via Android Photo Picker with adjustable Liquid Glass ambient mesh overlay.
 */
@Composable
fun HomeBackdrop(
    prefs: BrowserPreferences,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val isDark = palette.isDark

    Box(modifier = modifier.fillMaxSize()) {
        // Rich ambient mesh base so transitions, minimal wallpaper mode, and offline launches glow smoothly
        AmbientMeshGradientCanvas(isDark = isDark, modifier = Modifier.fillMaxSize())

        val imageModel: Any? = when (prefs.wallpaperMode) {
            WallpaperMode.BING_DAILY -> prefs.bingWallpaperUrl.takeIf { it.isNotBlank() }
            WallpaperMode.CUSTOM_GALLERY -> prefs.customWallpaperPath
                .takeIf { it.isNotBlank() && File(it).exists() }
                ?.let { File(it) }
            WallpaperMode.GRADIENT -> null
        }

        Crossfade(
            targetState = imageModel,
            animationSpec = tween(durationMillis = 550),
            label = "home_wallpaper_crossfade"
        ) { model ->
            if (model != null) {
                // Directly honors the Appearance Settings "Blur Intensity" (0-30dp) slider
                val blurDp = (prefs.glassBlurDp * 0.55f + prefs.glassOverlayIntensity * 8f)
                    .coerceIn(0f, 30f).dp
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .backdropBlur(blurDp)
                    )
                    // Ambient glass diffusion scrim keeping Day/Night typography crisp over any wallpaper
                    val scrimAlpha = (0.14f + prefs.glassOverlayIntensity * 0.38f).coerceIn(0.12f, 0.62f)
                    val topTint = if (isDark) Color(0xFF070A12).copy(alpha = scrimAlpha)
                    else Color(0xFFF8FAFC).copy(alpha = scrimAlpha)
                    val bottomTint = if (isDark) Color(0xFF0A0F1D).copy(alpha = (scrimAlpha + 0.14f).coerceAtMost(0.76f))
                    else Color(0xFFEBF1FA).copy(alpha = (scrimAlpha + 0.12f).coerceAtMost(0.74f))

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(topTint, bottomTint)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun AmbientMeshGradientCanvas(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (isDark) {
            // Luminous Smoked Obsidian + Sapphire + Violet + Warm Amber glow so 22-28% translucent dark glass shimmers
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0E1B),
                        Color(0xFF10182E),
                        Color(0xFF080C17)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x5E2563EB), Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.16f),
                    radius = w * 0.88f
                ),
                radius = w * 0.88f,
                center = Offset(w * 0.16f, h * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x47F59E0B), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.28f),
                    radius = w * 0.74f
                ),
                radius = w * 0.74f,
                center = Offset(w * 0.88f, h * 0.28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x428B5CF6), Color.Transparent),
                    center = Offset(w * 0.34f, h * 0.82f),
                    radius = w * 0.80f
                ),
                radius = w * 0.80f,
                center = Offset(w * 0.34f, h * 0.82f)
            )
        } else {
            // Frosted Pearl Crystal + Morning Mist Sky + Soft Warm Champagne
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF4F8FE),
                        Color(0xFFEAF1FB),
                        Color(0xFFE2EAF6)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x5260A5FA), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.14f),
                    radius = w * 0.84f
                ),
                radius = w * 0.84f,
                center = Offset(w * 0.14f, h * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4AFBBF24), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.24f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.88f, h * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x36A78BFA), Color.Transparent),
                    center = Offset(w * 0.28f, h * 0.82f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.28f, h * 0.82f)
            )
        }
    }
}

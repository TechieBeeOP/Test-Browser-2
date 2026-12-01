package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLiquidGlassPalette

// Official Google Brand Colors
private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC05)
private val GoogleGreen = Color(0xFF34A853)

/**
 * Authentic 4-color Google 'G' vector logo drawn via multi-segment arcs and crossbar.
 */
@Composable
fun GoogleGIcon(modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.21f
        val inset = strokeW * 0.62f
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Butt)

        // Red top-left to top-right arc
        drawArc(
            color = GoogleRed,
            startAngle = -148f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow left arc
        drawArc(
            color = GoogleYellow,
            startAngle = 148f,
            sweepAngle = 66f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green bottom arc
        drawArc(
            color = GoogleGreen,
            startAngle = 42f,
            sweepAngle = 108f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue lower-right arc
        drawArc(
            color = GoogleBlue,
            startAngle = -6f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue horizontal 'G' crossbar
        val midY = size.height * 0.50f
        drawLine(
            color = GoogleBlue,
            start = Offset(size.width * 0.50f, midY),
            end = Offset(size.width - inset * 0.45f, midY),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Authentic 4-color Google Lens camera viewfinder vector icon.
 */
@Composable
fun GoogleLensIcon(modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = size.minDimension * 0.115f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pad = sw * 1.15f
        val r = w * 0.24f

        // Red top-left curved bracket + top camera cap bump
        val redPath = Path().apply {
            moveTo(pad, h * 0.48f)
            lineTo(pad, pad + r + h * 0.06f)
            quadraticTo(pad, pad + h * 0.06f, pad + r, pad + h * 0.06f)
            lineTo(w * 0.36f, pad + h * 0.06f)
            lineTo(w * 0.41f, pad)
            lineTo(w * 0.59f, pad)
        }
        drawPath(redPath, color = GoogleRed, style = stroke)

        // Blue top-right curved bracket
        val bluePath = Path().apply {
            moveTo(w * 0.59f, pad)
            lineTo(w * 0.64f, pad + h * 0.06f)
            lineTo(w - pad - r, pad + h * 0.06f)
            quadraticTo(w - pad, pad + h * 0.06f, w - pad, pad + r + h * 0.06f)
            lineTo(w - pad, h * 0.48f)
        }
        drawPath(bluePath, color = GoogleBlue, style = stroke)

        // Yellow bottom-left curved bracket
        val yellowPath = Path().apply {
            moveTo(pad, h * 0.56f)
            lineTo(pad, h - pad - r)
            quadraticTo(pad, h - pad, pad + r, h - pad)
            lineTo(w * 0.54f, h - pad)
        }
        drawPath(yellowPath, color = GoogleYellow, style = stroke)

        // Center blue circular lens
        drawCircle(
            color = GoogleBlue,
            radius = w * 0.165f,
            center = Offset(w * 0.50f, h * 0.53f)
        )

        // Bottom-right green dot
        drawCircle(
            color = GoogleGreen,
            radius = w * 0.095f,
            center = Offset(w * 0.77f, h * 0.77f)
        )
    }
}

/**
 * Authentic 4-color Google Voice Microphone vector icon.
 */
@Composable
fun GoogleMicIcon(modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = size.minDimension * 0.11f

        // Blue rounded capsule mic head
        val capW = w * 0.30f
        val capH = h * 0.48f
        drawRoundRect(
            color = GoogleBlue,
            topLeft = Offset((w - capW) / 2f, h * 0.10f),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
        )

        // Cradle arc: Yellow left half, Red right half
        val cradleW = w * 0.58f
        val cradleH = h * 0.46f
        val cradleTopLeft = Offset((w - cradleW) / 2f, h * 0.25f)
        val cradleStroke = Stroke(width = sw, cap = StrokeCap.Round)

        drawArc(
            color = GoogleYellow,
            startAngle = 128f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = cradleTopLeft,
            size = Size(cradleW, cradleH),
            style = cradleStroke
        )
        drawArc(
            color = GoogleRed,
            startAngle = 0f,
            sweepAngle = 132f,
            useCenter = false,
            topLeft = cradleTopLeft,
            size = Size(cradleW, cradleH),
            style = cradleStroke
        )

        // Green vertical stem
        drawLine(
            color = GoogleGreen,
            start = Offset(w * 0.50f, h * 0.72f),
            end = Offset(w * 0.50f, h * 0.90f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Glowing 4-point Gemini-inspired sparkle emblem for the Center Action Orb.
 */
@Composable
fun CenterOrbSparkleIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.44f
        val inner = r * 0.26f

        val starPath = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + inner * 0.35f, cy - inner * 0.35f, cx + r, cy)
            quadraticTo(cx + inner * 0.35f, cy + inner * 0.35f, cx, cy + r)
            quadraticTo(cx - inner * 0.35f, cy + inner * 0.35f, cx - r, cy)
            quadraticTo(cx - inner * 0.35f, cy - inner * 0.35f, cx, cy - r)
            close()
        }
        drawPath(starPath, color = tint)

        // Small accent satellite dot top-right
        drawCircle(
            color = tint.copy(alpha = 0.85f),
            radius = size.minDimension * 0.08f,
            center = Offset(cx + r * 0.72f, cy - r * 0.68f)
        )
    }
}

// =========================================================================
// Iconly / Solar Icons System — 1.5dp Curved-Outline & Two-Tone Pastel Icons
// =========================================================================

enum class SolarIconType {
    HOME,
    SEARCH,
    APPS,
    SETTINGS,
    PROFILE,
    LOCK,
    REFRESH,
    NEW_TAB,
    VIDEO_GRABBER,
    EXTENSIONS,
    MENU,
    DOWNLOADS,
    HISTORY,
    BOOKMARK,
    WALLET,
    CAST,
    WALLPAPER,
    SHARE,
    DESKTOP,
    THEME_MOON,
    THEME_SUN,
    MARKET,
    SHIELD,
    STAR,
    GEMINI,
    MUSE_AI,
    CLOCK,
    CALENDAR,
    WEATHER,
    FOLDER,
    EDIT,
    INFO,
    CLOUD_SYNC
}

enum class PastelTone {
    SOFT_BLUE,
    WARM_AMBER,
    CORAL,
    MINT_GREEN,
    LAVENDER
}

/**
 * Ultra-clean Iconly / Solar Icons curved-outline vector icon (1.5dp stroke, smooth squircle curves, rounded caps).
 */
@Composable
fun SolarOutlineIcon(
    type: SolarIconType,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    strokeWidth: Dp = 1.5.dp,
    twoToneFill: Color = Color.Transparent
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawSolarGlyph(
            type = type,
            strokeColor = tint,
            fillColor = twoToneFill,
            stroke = stroke
        )
    }
}

/**
 * Two-tone pastel-filled Iconly / Solar Icon nested inside a soft rounded-square pastel container
 * that adapts harmoniously to Day and Night Liquid Glass themes.
 */
@Composable
fun SolarPastelIconBox(
    type: SolarIconType,
    tone: PastelTone,
    modifier: Modifier = Modifier,
    boxSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 14.dp
) {
    val isDark = LocalLiquidGlassPalette.current.isDark
    val (bgColor, strokeColor, fillColor) = when (tone) {
        PastelTone.SOFT_BLUE -> if (isDark) {
            Triple(Color(0xFF172C4B), Color(0xFF7DD3FC), Color(0x4538BDF8))
        } else {
            Triple(Color(0xFFE0F2FE), Color(0xFF0284C7), Color(0x3838BDF8))
        }
        PastelTone.WARM_AMBER -> if (isDark) {
            Triple(Color(0xFF3F2B0D), Color(0xFFFCD34D), Color(0x45F59E0B))
        } else {
            Triple(Color(0xFFFEF3C7), Color(0xFFD97706), Color(0x3DF59E0B))
        }
        PastelTone.CORAL -> if (isDark) {
            Triple(Color(0xFF421A26), Color(0xFFFDA4AF), Color(0x45FB7185))
        } else {
            Triple(Color(0xFFFFE4E6), Color(0xFFE11D48), Color(0x38FB7185))
        }
        PastelTone.MINT_GREEN -> if (isDark) {
            Triple(Color(0xFF12362B), Color(0xFF6EE7B7), Color(0x4534D399))
        } else {
            Triple(Color(0xFFDCFCE7), Color(0xFF059669), Color(0x3834D399))
        }
        PastelTone.LAVENDER -> if (isDark) {
            Triple(Color(0xFF2B1E4E), Color(0xFFC4B5FD), Color(0x45A78BFA))
        } else {
            Triple(Color(0xFFEDE9FE), Color(0xFF7C3AED), Color(0x38A78BFA))
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .background(bgColor)
            .border(
                width = 0.8.dp,
                color = strokeColor.copy(alpha = if (isDark) 0.28f else 0.18f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        SolarOutlineIcon(
            type = type,
            tint = strokeColor,
            twoToneFill = fillColor,
            strokeWidth = 1.6.dp,
            modifier = Modifier.size(iconSize)
        )
    }
}

private fun DrawScope.drawSolarGlyph(
    type: SolarIconType,
    strokeColor: Color,
    fillColor: Color,
    stroke: Stroke
) {
    val w = size.width
    val h = size.height
    val hasFill = fillColor.alpha > 0f

    when (type) {
        SolarIconType.HOME -> {
            val house = Path().apply {
                moveTo(w * 0.16f, h * 0.45f)
                quadraticTo(w * 0.16f, h * 0.36f, w * 0.23f, h * 0.30f)
                lineTo(w * 0.43f, h * 0.15f)
                quadraticTo(w * 0.50f, h * 0.10f, w * 0.57f, h * 0.15f)
                lineTo(w * 0.77f, h * 0.30f)
                quadraticTo(w * 0.84f, h * 0.36f, w * 0.84f, h * 0.45f)
                lineTo(w * 0.84f, h * 0.74f)
                quadraticTo(w * 0.84f, h * 0.86f, w * 0.72f, h * 0.86f)
                lineTo(w * 0.28f, h * 0.86f)
                quadraticTo(w * 0.16f, h * 0.86f, w * 0.16f, h * 0.74f)
                close()
            }
            if (hasFill) drawPath(house, color = fillColor)
            drawPath(house, color = strokeColor, style = stroke)
            drawLine(
                color = strokeColor,
                start = Offset(w * 0.40f, h * 0.67f),
                end = Offset(w * 0.60f, h * 0.67f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        SolarIconType.SEARCH -> {
            val center = Offset(w * 0.45f, h * 0.45f)
            val radius = w * 0.30f
            if (hasFill) drawCircle(fillColor, radius = radius, center = center)
            drawCircle(strokeColor, radius = radius, center = center, style = stroke)
            drawLine(
                color = strokeColor,
                start = Offset(w * 0.68f, h * 0.68f),
                end = Offset(w * 0.86f, h * 0.86f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        SolarIconType.APPS -> {
            val sq = w * 0.31f
            val cr = CornerRadius(w * 0.10f, w * 0.10f)
            val positions = listOf(
                Offset(w * 0.14f, h * 0.14f),
                Offset(w * 0.55f, h * 0.14f),
                Offset(w * 0.14f, h * 0.55f),
                Offset(w * 0.55f, h * 0.55f)
            )
            positions.forEachIndexed { idx, pos ->
                if (hasFill && (idx == 0 || idx == 3)) {
                    drawRoundRect(fillColor, topLeft = pos, size = Size(sq, sq), cornerRadius = cr)
                }
                drawRoundRect(strokeColor, topLeft = pos, size = Size(sq, sq), cornerRadius = cr, style = stroke)
            }
        }

        SolarIconType.SETTINGS -> {
            val cx = w / 2f
            val cy = h / 2f
            val outer = Path().apply {
                val rOut = w * 0.39f
                val rIn = w * 0.30f
                val steps = 12
                for (i in 0 until steps) {
                    val angle = Math.toRadians((i * 30.0) - 90.0)
                    val nextAngle = Math.toRadians(((i + 1) * 30.0) - 90.0)
                    val midAngle = (angle + nextAngle) / 2.0
                    val rad = if (i % 2 == 0) rOut else rIn
                    val x = cx + (rad * kotlin.math.cos(angle)).toFloat()
                    val y = cy + (rad * kotlin.math.sin(angle)).toFloat()
                    val ctrlR = (rOut + rIn) * 0.52f
                    val ctrlX = cx + (ctrlR * kotlin.math.cos(midAngle)).toFloat()
                    val ctrlY = cy + (ctrlR * kotlin.math.sin(midAngle)).toFloat()
                    if (i == 0) moveTo(x, y)
                    val nextRad = if ((i + 1) % 2 == 0) rOut else rIn
                    val nx = cx + (nextRad * kotlin.math.cos(nextAngle)).toFloat()
                    val ny = cy + (nextRad * kotlin.math.sin(nextAngle)).toFloat()
                    quadraticTo(ctrlX, ctrlY, nx, ny)
                }
                close()
            }
            if (hasFill) drawPath(outer, color = fillColor)
            drawPath(outer, color = strokeColor, style = stroke)
            drawCircle(strokeColor, radius = w * 0.14f, center = Offset(cx, cy), style = stroke)
        }

        SolarIconType.PROFILE -> {
            if (hasFill) drawCircle(fillColor, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.31f))
            drawCircle(strokeColor, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.31f), style = stroke)
            val shoulders = Path().apply {
                moveTo(w * 0.20f, h * 0.80f)
                quadraticTo(w * 0.20f, h * 0.60f, w * 0.50f, h * 0.60f)
                quadraticTo(w * 0.80f, h * 0.60f, w * 0.80f, h * 0.80f)
                quadraticTo(w * 0.80f, h * 0.86f, w * 0.72f, h * 0.86f)
                lineTo(w * 0.28f, h * 0.86f)
                quadraticTo(w * 0.20f, h * 0.86f, w * 0.20f, h * 0.80f)
                close()
            }
            if (hasFill) drawPath(shoulders, color = fillColor)
            drawPath(shoulders, color = strokeColor, style = stroke)
        }

        SolarIconType.LOCK -> {
            val bodyTopLeft = Offset(w * 0.20f, h * 0.44f)
            val bodySize = Size(w * 0.60f, h * 0.44f)
            val cr = CornerRadius(w * 0.14f, w * 0.14f)
            if (hasFill) drawRoundRect(fillColor, bodyTopLeft, bodySize, cr)
            drawRoundRect(strokeColor, bodyTopLeft, bodySize, cr, style = stroke)
            val shackle = Path().apply {
                moveTo(w * 0.33f, h * 0.44f)
                lineTo(w * 0.33f, h * 0.31f)
                arcTo(
                    rect = Rect(w * 0.33f, h * 0.14f, w * 0.67f, h * 0.48f),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                lineTo(w * 0.67f, h * 0.44f)
            }
            drawPath(shackle, color = strokeColor, style = stroke)
            drawCircle(strokeColor, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.66f))
        }

        SolarIconType.REFRESH -> {
            val arcRect = Size(w * 0.68f, h * 0.68f)
            val tl = Offset(w * 0.16f, h * 0.16f)
            drawArc(
                color = strokeColor,
                startAngle = -55f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = tl,
                size = arcRect,
                style = stroke
            )
            val arrow = Path().apply {
                moveTo(w * 0.68f, h * 0.14f)
                lineTo(w * 0.78f, h * 0.30f)
                lineTo(w * 0.60f, h * 0.31f)
            }
            drawPath(arrow, color = strokeColor, style = stroke)
        }

        SolarIconType.NEW_TAB -> {
            val tl = Offset(w * 0.16f, h * 0.16f)
            val sz = Size(w * 0.68f, h * 0.68f)
            val cr = CornerRadius(w * 0.20f, w * 0.20f)
            if (hasFill) drawRoundRect(fillColor, tl, sz, cr)
            drawRoundRect(strokeColor, tl, sz, cr, style = stroke)
            drawLine(strokeColor, Offset(w * 0.50f, h * 0.33f), Offset(w * 0.50f, h * 0.67f), stroke.width, StrokeCap.Round)
            drawLine(strokeColor, Offset(w * 0.33f, h * 0.50f), Offset(w * 0.67f, h * 0.50f), stroke.width, StrokeCap.Round)
        }

        SolarIconType.VIDEO_GRABBER -> {
            val tl = Offset(w * 0.13f, h * 0.18f)
            val sz = Size(w * 0.74f, h * 0.64f)
            val cr = CornerRadius(w * 0.18f, w * 0.18f)
            if (hasFill) drawRoundRect(fillColor, tl, sz, cr)
            drawRoundRect(strokeColor, tl, sz, cr, style = stroke)
            val play = Path().apply {
                moveTo(w * 0.43f, h * 0.37f)
                lineTo(w * 0.63f, h * 0.50f)
                lineTo(w * 0.43f, h * 0.63f)
                close()
            }
            if (hasFill) drawPath(play, color = strokeColor)
            else drawPath(play, color = strokeColor, style = stroke)
        }

        SolarIconType.EXTENSIONS -> {
            val tl = Offset(w * 0.18f, h * 0.26f)
            val sz = Size(w * 0.58f, h * 0.58f)
            val cr = CornerRadius(w * 0.16f, w * 0.16f)
            if (hasFill) drawRoundRect(fillColor, tl, sz, cr)
            drawRoundRect(strokeColor, tl, sz, cr, style = stroke)
            // Top & right puzzle nubs
            drawCircle(strokeColor, radius = w * 0.09f, center = Offset(w * 0.47f, h * 0.18f), style = stroke)
            drawCircle(strokeColor, radius = w * 0.09f, center = Offset(w * 0.83f, h * 0.55f), style = stroke)
        }

        SolarIconType.MENU -> {
            drawLine(strokeColor, Offset(w * 0.18f, h * 0.30f), Offset(w * 0.82f, h * 0.30f), stroke.width, StrokeCap.Round)
            drawLine(strokeColor, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), stroke.width, StrokeCap.Round)
            drawLine(strokeColor, Offset(w * 0.18f, h * 0.70f), Offset(w * 0.82f, h * 0.70f), stroke.width, StrokeCap.Round)
        }

        SolarIconType.DOWNLOADS -> {
            val tray = Path().apply {
                moveTo(w * 0.18f, h * 0.62f)
                lineTo(w * 0.18f, h * 0.74f)
                quadraticTo(w * 0.18f, h * 0.84f, w * 0.28f, h * 0.84f)
                lineTo(w * 0.72f, h * 0.84f)
                quadraticTo(w * 0.82f, h * 0.84f, w * 0.82f, h * 0.74f)
                lineTo(w * 0.82f, h * 0.62f)
            }
            drawPath(tray, color = strokeColor, style = stroke)
            drawLine(strokeColor, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.64f), stroke.width, StrokeCap.Round)
            val tip = Path().apply {
                moveTo(w * 0.35f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.65f)
                lineTo(w * 0.65f, h * 0.50f)
            }
            drawPath(tip, color = strokeColor, style = stroke)
        }

        SolarIconType.HISTORY -> {
            if (hasFill) drawCircle(fillColor, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f))
            drawCircle(strokeColor, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            val hands = Path().apply {
                moveTo(w * 0.50f, h * 0.31f)
                lineTo(w * 0.50f, h * 0.52f)
                lineTo(w * 0.65f, h * 0.60f)
            }
            drawPath(hands, color = strokeColor, style = stroke)
        }

        SolarIconType.BOOKMARK -> {
            val ribbon = Path().apply {
                moveTo(w * 0.25f, h * 0.22f)
                quadraticTo(w * 0.25f, h * 0.14f, w * 0.34f, h * 0.14f)
                lineTo(w * 0.66f, h * 0.14f)
                quadraticTo(w * 0.75f, h * 0.14f, w * 0.75f, h * 0.22f)
                lineTo(w * 0.75f, h * 0.84f)
                lineTo(w * 0.50f, h * 0.70f)
                lineTo(w * 0.25f, h * 0.84f)
                close()
            }
            if (hasFill) drawPath(ribbon, color = fillColor)
            drawPath(ribbon, color = strokeColor, style = stroke)
        }

        SolarIconType.WALLET -> {
            val tl = Offset(w * 0.14f, h * 0.22f)
            val sz = Size(w * 0.72f, h * 0.56f)
            val cr = CornerRadius(w * 0.16f, w * 0.16f)
            if (hasFill) drawRoundRect(fillColor, tl, sz, cr)
            drawRoundRect(strokeColor, tl, sz, cr, style = stroke)
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(w * 0.58f, h * 0.42f),
                size = Size(w * 0.28f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                style = stroke
            )
            drawCircle(strokeColor, radius = w * 0.045f, center = Offset(w * 0.68f, h * 0.51f))
        }

        SolarIconType.CAST -> {
            val frame = Path().apply {
                moveTo(w * 0.14f, h * 0.36f)
                lineTo(w * 0.14f, h * 0.24f)
                quadraticTo(w * 0.14f, h * 0.16f, w * 0.24f, h * 0.16f)
                lineTo(w * 0.76f, h * 0.16f)
                quadraticTo(w * 0.86f, h * 0.16f, w * 0.86f, h * 0.26f)
                lineTo(w * 0.86f, h * 0.74f)
                quadraticTo(w * 0.86f, h * 0.84f, w * 0.76f, h * 0.84f)
                lineTo(w * 0.60f, h * 0.84f)
            }
            drawPath(frame, color = strokeColor, style = stroke)
            drawArc(strokeColor, -90f, 90f, false, Offset(-w * 0.06f, h * 0.52f), Size(w * 0.56f, h * 0.56f), style = stroke)
            drawArc(strokeColor, -90f, 90f, false, Offset(w * 0.04f, h * 0.64f), Size(w * 0.34f, h * 0.34f), style = stroke)
            drawCircle(strokeColor, radius = w * 0.045f, center = Offset(w * 0.18f, h * 0.82f))
        }

        SolarIconType.WALLPAPER -> {
            val tl = Offset(w * 0.15f, h * 0.15f)
            val sz = Size(w * 0.70f, h * 0.70f)
            val cr = CornerRadius(w * 0.18f, w * 0.18f)
            if (hasFill) drawRoundRect(fillColor, tl, sz, cr)
            drawRoundRect(strokeColor, tl, sz, cr, style = stroke)
            drawCircle(strokeColor, radius = w * 0.075f, center = Offset(w * 0.36f, h * 0.36f))
            val hill = Path().apply {
                moveTo(w * 0.18f, h * 0.74f)
                quadraticTo(w * 0.44f, h * 0.48f, w * 0.60f, h * 0.62f)
                quadraticTo(w * 0.70f, h * 0.52f, w * 0.84f, h * 0.70f)
            }
            drawPath(hill, color = strokeColor, style = stroke)
        }

        SolarIconType.SHARE -> {
            val tray = Path().apply {
                moveTo(w * 0.18f, h * 0.58f)
                lineTo(w * 0.18f, h * 0.74f)
                quadraticTo(w * 0.18f, h * 0.84f, w * 0.28f, h * 0.84f)
                lineTo(w * 0.72f, h * 0.84f)
                quadraticTo(w * 0.82f, h * 0.84f, w * 0.82f, h * 0.74f)
                lineTo(w * 0.82f, h * 0.58f)
            }
            drawPath(tray, color = strokeColor, style = stroke)
            drawLine(strokeColor, Offset(w * 0.50f, h * 0.62f), Offset(w * 0.50f, h * 0.18f), stroke.width, StrokeCap.Round)
            val arrow = Path().apply {
                moveTo(w * 0.35f, h * 0.32f)
                lineTo(w * 0.50f, h * 0.17f)
                lineTo(w * 0.65f, h * 0.32f)
            }
            drawPath(arrow, color = strokeColor, style = stroke)
        }

        SolarIconType.DESKTOP -> {
            val tl = Offset(w * 0.14f, h * 0.18f)
            val sz = Size(w * 0.72f, h * 0.48f)
            val cr = CornerRadius(w * 0.14f, w * 0.14f)
            if (hasFill) drawRoundRect(fillColor, tl, sz, cr)
            drawRoundRect(strokeColor, tl, sz, cr, style = stroke)
            drawLine(strokeColor, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.82f), stroke.width, StrokeCap.Round)
            drawLine(strokeColor, Offset(w * 0.34f, h * 0.82f), Offset(w * 0.66f, h * 0.82f), stroke.width, StrokeCap.Round)
        }

        SolarIconType.THEME_MOON -> {
            val moon = Path().apply {
                moveTo(w * 0.64f, h * 0.18f)
                arcTo(
                    rect = Rect(w * 0.18f, h * 0.18f, w * 0.82f, h * 0.82f),
                    startAngleDegrees = -50f,
                    sweepAngleDegrees = 250f,
                    forceMoveTo = true
                )
                quadraticTo(w * 0.44f, h * 0.54f, w * 0.64f, h * 0.18f)
                close()
            }
            if (hasFill) drawPath(moon, color = fillColor)
            drawPath(moon, color = strokeColor, style = stroke)
        }

        SolarIconType.THEME_SUN -> {
            if (hasFill) drawCircle(fillColor, radius = w * 0.21f, center = Offset(w * 0.50f, h * 0.50f))
            drawCircle(strokeColor, radius = w * 0.21f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            for (i in 0 until 8) {
                val angle = Math.toRadians(i * 45.0)
                val sx = w * 0.50f + (w * 0.31f * kotlin.math.cos(angle)).toFloat()
                val sy = h * 0.50f + (h * 0.31f * kotlin.math.sin(angle)).toFloat()
                val ex = w * 0.50f + (w * 0.40f * kotlin.math.cos(angle)).toFloat()
                val ey = h * 0.50f + (h * 0.40f * kotlin.math.sin(angle)).toFloat()
                drawLine(strokeColor, Offset(sx, sy), Offset(ex, ey), stroke.width, StrokeCap.Round)
            }
        }

        SolarIconType.MARKET -> {
            val chart = Path().apply {
                moveTo(w * 0.16f, h * 0.68f)
                lineTo(w * 0.38f, h * 0.46f)
                lineTo(w * 0.54f, h * 0.58f)
                lineTo(w * 0.84f, h * 0.26f)
            }
            drawPath(chart, color = strokeColor, style = stroke)
            val head = Path().apply {
                moveTo(w * 0.68f, h * 0.26f)
                lineTo(w * 0.84f, h * 0.26f)
                lineTo(w * 0.84f, h * 0.42f)
            }
            drawPath(head, color = strokeColor, style = stroke)
        }

        SolarIconType.SHIELD -> {
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.80f, h * 0.25f)
                lineTo(w * 0.80f, h * 0.50f)
                quadraticTo(w * 0.80f, h * 0.74f, w * 0.50f, h * 0.86f)
                quadraticTo(w * 0.20f, h * 0.74f, w * 0.20f, h * 0.50f)
                lineTo(w * 0.20f, h * 0.25f)
                close()
            }
            if (hasFill) drawPath(shield, color = fillColor)
            drawPath(shield, color = strokeColor, style = stroke)
        }

        SolarIconType.STAR -> {
            val cx = w / 2f
            val cy = h / 2f
            val rOuter = w * 0.39f
            val rInner = w * 0.19f
            val star = Path().apply {
                for (i in 0 until 10) {
                    val angle = Math.toRadians((i * 36.0) - 90.0)
                    val r = if (i % 2 == 0) rOuter else rInner
                    val x = cx + (r * kotlin.math.cos(angle)).toFloat()
                    val y = cy + (r * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            if (hasFill) drawPath(star, color = fillColor)
            drawPath(star, color = strokeColor, style = stroke)
        }

        SolarIconType.GEMINI -> {
            val cx = w / 2f
            val cy = h / 2f
            val r = w * 0.38f
            val inner = r * 0.28f
            val spark = Path().apply {
                moveTo(cx, cy - r)
                quadraticTo(cx + inner * 0.35f, cy - inner * 0.35f, cx + r, cy)
                quadraticTo(cx + inner * 0.35f, cy + inner * 0.35f, cx, cy + r)
                quadraticTo(cx - inner * 0.35f, cy + inner * 0.35f, cx - r, cy)
                quadraticTo(cx - inner * 0.35f, cy - inner * 0.35f, cx, cy - r)
                close()
            }
            if (hasFill) drawPath(spark, color = fillColor)
            drawPath(spark, color = strokeColor, style = stroke)
            drawCircle(strokeColor, radius = w * 0.055f, center = Offset(w * 0.78f, h * 0.24f))
        }

        SolarIconType.MUSE_AI -> {
            // Stylized Meta-inspired infinity loop + neural spark
            val loop = Path().apply {
                moveTo(w * 0.50f, h * 0.50f)
                cubicTo(w * 0.36f, h * 0.22f, w * 0.14f, h * 0.26f, w * 0.14f, h * 0.50f)
                cubicTo(w * 0.14f, h * 0.74f, w * 0.36f, h * 0.78f, w * 0.50f, h * 0.50f)
                cubicTo(w * 0.64f, h * 0.22f, w * 0.86f, h * 0.26f, w * 0.86f, h * 0.50f)
                cubicTo(w * 0.86f, h * 0.74f, w * 0.64f, h * 0.78f, w * 0.50f, h * 0.50f)
            }
            if (hasFill) drawPath(loop, color = fillColor)
            drawPath(loop, color = strokeColor, style = stroke)
        }

        SolarIconType.CLOCK -> {
            if (hasFill) drawCircle(fillColor, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f))
            drawCircle(strokeColor, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            val hands = Path().apply {
                moveTo(w * 0.50f, h * 0.28f)
                lineTo(w * 0.50f, h * 0.52f)
                lineTo(w * 0.66f, h * 0.58f)
            }
            drawPath(hands, color = strokeColor, style = stroke)
        }

        SolarIconType.CALENDAR -> {
            val tl = Offset(w * 0.15f, h * 0.22f)
            val sz = Size(w * 0.70f, h * 0.64f)
            val cr = CornerRadius(w * 0.16f, w * 0.16f)
            if (hasFill) drawRoundRect(fillColor, tl, sz, cr)
            drawRoundRect(strokeColor, tl, sz, cr, style = stroke)
            drawLine(strokeColor, Offset(w * 0.16f, h * 0.42f), Offset(w * 0.84f, h * 0.42f), stroke.width, StrokeCap.Round)
            drawLine(strokeColor, Offset(w * 0.34f, h * 0.13f), Offset(w * 0.34f, h * 0.27f), stroke.width, StrokeCap.Round)
            drawLine(strokeColor, Offset(w * 0.66f, h * 0.13f), Offset(w * 0.66f, h * 0.27f), stroke.width, StrokeCap.Round)
        }

        SolarIconType.WEATHER -> {
            // Sun peeking behind curved cloud
            drawCircle(strokeColor, radius = w * 0.15f, center = Offset(w * 0.66f, h * 0.32f), style = stroke)
            val cloud = Path().apply {
                moveTo(w * 0.26f, h * 0.76f)
                lineTo(w * 0.72f, h * 0.76f)
                quadraticTo(w * 0.84f, h * 0.76f, w * 0.84f, h * 0.63f)
                quadraticTo(w * 0.84f, h * 0.50f, w * 0.70f, h * 0.50f)
                quadraticTo(w * 0.66f, h * 0.34f, w * 0.48f, h * 0.36f)
                quadraticTo(w * 0.32f, h * 0.38f, w * 0.30f, h * 0.52f)
                quadraticTo(w * 0.16f, h * 0.52f, w * 0.16f, h * 0.64f)
                quadraticTo(w * 0.16f, h * 0.76f, w * 0.26f, h * 0.76f)
                close()
            }
            if (hasFill) drawPath(cloud, color = fillColor)
            drawPath(cloud, color = strokeColor, style = stroke)
        }

        SolarIconType.FOLDER -> {
            val folder = Path().apply {
                moveTo(w * 0.14f, h * 0.28f)
                quadraticTo(w * 0.14f, h * 0.20f, w * 0.23f, h * 0.20f)
                lineTo(w * 0.42f, h * 0.20f)
                lineTo(w * 0.50f, h * 0.30f)
                lineTo(w * 0.77f, h * 0.30f)
                quadraticTo(w * 0.86f, h * 0.30f, w * 0.86f, h * 0.38f)
                lineTo(w * 0.86f, h * 0.72f)
                quadraticTo(w * 0.86f, h * 0.82f, w * 0.76f, h * 0.82f)
                lineTo(w * 0.24f, h * 0.82f)
                quadraticTo(w * 0.14f, h * 0.82f, w * 0.14f, h * 0.72f)
                close()
            }
            if (hasFill) drawPath(folder, color = fillColor)
            drawPath(folder, color = strokeColor, style = stroke)
        }

        SolarIconType.EDIT -> {
            val pen = Path().apply {
                moveTo(w * 0.20f, h * 0.80f)
                lineTo(w * 0.26f, h * 0.58f)
                lineTo(w * 0.66f, h * 0.18f)
                quadraticTo(w * 0.72f, h * 0.12f, w * 0.79f, h * 0.19f)
                lineTo(w * 0.81f, h * 0.21f)
                quadraticTo(w * 0.88f, h * 0.28f, w * 0.82f, h * 0.34f)
                lineTo(w * 0.42f, h * 0.74f)
                close()
            }
            if (hasFill) drawPath(pen, color = fillColor)
            drawPath(pen, color = strokeColor, style = stroke)
        }

        SolarIconType.INFO -> {
            if (hasFill) drawCircle(fillColor, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f))
            drawCircle(strokeColor, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            drawCircle(strokeColor, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.34f))
            drawLine(strokeColor, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.50f, h * 0.68f), stroke.width, StrokeCap.Round)
        }

        SolarIconType.CLOUD_SYNC -> {
            val cloud = Path().apply {
                moveTo(w * 0.26f, h * 0.74f)
                lineTo(w * 0.73f, h * 0.74f)
                quadraticTo(w * 0.86f, h * 0.74f, w * 0.86f, h * 0.60f)
                quadraticTo(w * 0.86f, h * 0.47f, w * 0.72f, h * 0.46f)
                quadraticTo(w * 0.68f, h * 0.26f, w * 0.49f, h * 0.26f)
                quadraticTo(w * 0.32f, h * 0.26f, w * 0.28f, h * 0.44f)
                quadraticTo(w * 0.14f, h * 0.46f, w * 0.14f, h * 0.60f)
                quadraticTo(w * 0.14f, h * 0.74f, w * 0.26f, h * 0.74f)
                close()
            }
            if (hasFill) drawPath(cloud, color = fillColor)
            drawPath(cloud, color = strokeColor, style = stroke)
        }
    }
}

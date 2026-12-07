package com.herbarium.app.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.domain.GardenDay
import com.herbarium.app.ui.theme.herb
import kotlin.math.min

/**
 * A medicine jar that fills or drains with the category budget. The fill level is animated
 * with a spring and read in the draw phase; the jar itself is a handful of primitives.
 */
@Composable
fun MedicineJar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp,
    animate: Boolean = true,
    showLabel: Boolean = true,
) {
    val level = remember { Animatable(if (animate) 0f else fraction.coerceIn(0f, 1f)) }
    LaunchedEffect(fraction, animate) {
        val target = fraction.coerceIn(0f, 1f)
        if (animate) {
            level.animateTo(target, spring(dampingRatio = 0.8f, stiffness = 240f))
        } else {
            level.snapTo(target)
        }
    }
    val colors = herb
    Canvas(modifier.size(size)) {
        drawJar(level.value, color, colors.isDark, colors.border, colors.card, colors.ink, showLabel)
    }
}

private fun DrawScope.drawJar(
    level: Float,
    tint: Color,
    dark: Boolean,
    border: Color,
    paper: Color,
    ink: Color,
    showLabel: Boolean,
) {
    val w = size.width
    val h = size.height
    val s = min(w, h)
    val bodyLeft = w * 0.11f
    val bodyRight = w * 0.89f
    val bodyTop = h * 0.20f
    val bodyBottom = h * 0.94f
    val radius = CornerRadius(s * 0.10f)
    val outline = if (dark) paper.copy(alpha = 0.35f) else border

    // cork
    drawRoundRect(
        color = Color(0xFFC98B5E),
        topLeft = Offset(w * 0.33f, h * 0.055f),
        size = Size(w * 0.34f, h * 0.085f),
        cornerRadius = CornerRadius(s * 0.03f),
    )
    drawRoundRect(
        color = Color(0xFF8E5B36),
        topLeft = Offset(w * 0.33f, h * 0.115f),
        size = Size(w * 0.34f, h * 0.028f),
        cornerRadius = CornerRadius(s * 0.015f),
    )

    // glass body
    drawRoundRect(
        color = paper.copy(alpha = if (dark) 0.25f else 0.9f),
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyRight - bodyLeft, bodyBottom - bodyTop),
        cornerRadius = radius,
    )

    // liquid clipped to the jar interior
    val innerTop = bodyTop + (bodyBottom - bodyTop) * (1f - level)
    clipRect(
        left = bodyLeft + s * 0.03f,
        top = bodyTop + s * 0.03f,
        right = bodyRight - s * 0.03f,
        bottom = bodyBottom - s * 0.03f,
    ) {
        drawRoundRect(
            color = tint.copy(alpha = if (dark) 0.55f else 0.45f),
            topLeft = Offset(bodyLeft, innerTop),
            size = Size(bodyRight - bodyLeft, bodyBottom - innerTop),
            cornerRadius = radius,
        )
        // a few bubbles, seeded by level so they move as the jar fills
        val bubbleAlpha = 0.30f
        val bubbleColor = Color.White.copy(alpha = bubbleAlpha)
        val n = (level * 5).toInt()
        for (i in 0 until n) {
            val fx = bodyLeft + (bodyRight - bodyLeft) * (0.24f + (i * 0.19f) % 0.55f)
            val fy = bodyBottom - (bodyBottom - innerTop) * (0.15f + (i * 0.27f) % 0.7f)
            drawCircle(bubbleColor, s * (0.012f + (i % 3) * 0.006f), Offset(fx, fy))
        }
    }

    // label
    if (showLabel) {
        drawRoundRect(
            color = if (dark) Color(0xFF3A3038) else Color(0xFFFFF7EA),
            topLeft = Offset(w * 0.23f, h * 0.55f),
            size = Size(w * 0.54f, h * 0.20f),
            cornerRadius = CornerRadius(s * 0.035f),
        )
        drawLine(
            color = tint.copy(alpha = 0.75f),
            start = Offset(w * 0.30f, h * 0.615f),
            end = Offset(w * 0.70f, h * 0.615f),
            strokeWidth = s * 0.026f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint.copy(alpha = 0.45f),
            start = Offset(w * 0.34f, h * 0.675f),
            end = Offset(w * 0.66f, h * 0.675f),
            strokeWidth = s * 0.020f,
            cap = StrokeCap.Round,
        )
    }

    // shine
    drawRoundRect(
        color = Color.White.copy(alpha = if (dark) 0.10f else 0.35f),
        topLeft = Offset(w * 0.19f, h * 0.27f),
        size = Size(w * 0.07f, h * 0.55f),
        cornerRadius = CornerRadius(s * 0.035f),
    )

    // outline
    drawRoundRect(
        color = outline,
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyRight - bodyLeft, bodyBottom - bodyTop),
        cornerRadius = radius,
        style = Stroke(width = s * 0.018f),
    )
    // neck rim
    drawLine(
        color = outline,
        start = Offset(w * 0.28f, h * 0.175f),
        end = Offset(w * 0.72f, h * 0.175f),
        strokeWidth = s * 0.022f,
        cap = StrokeCap.Round,
    )
}

/**
 * Seven-day herb garden. Plants spring up as the streak grows. Growth is read in the draw
 * phase, so a changing streak re-targets one Animatable instead of recomposing the row.
 */
@Composable
fun HerbGarden(
    garden: List<GardenDay>,
    modifier: Modifier = Modifier,
    height: Dp = 92.dp,
) {
    val active = garden.count { it.active }
    val growth = remember { Animatable(0f) }
    LaunchedEffect(active) {
        growth.animateTo(active.toFloat(), spring(dampingRatio = 0.68f, stiffness = 110f))
    }
    val colors = herb
    Canvas(modifier) {
        if (garden.isEmpty()) return@Canvas
        val slot = size.width / garden.size
        val groundY = size.height * 0.86f
        // soil line
        drawLine(
            color = colors.border.copy(alpha = 0.8f),
            start = Offset(size.width * 0.02f, groundY + size.height * 0.02f),
            end = Offset(size.width * 0.98f, groundY + size.height * 0.02f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        garden.forEachIndexed { index, day ->
            val cx = slot * index + slot / 2f
            val potW = slot * 0.46f
            val potH = size.height * 0.15f
            // pot
            drawRoundRect(
                color = if (day.isToday) colors.accent else Color(0xFFC97B5A),
                topLeft = Offset(cx - potW / 2f, groundY - potH),
                size = Size(potW, potH),
                cornerRadius = CornerRadius(potW * 0.18f),
            )
            drawLine(
                color = Color(0xFF8E5B36).copy(alpha = 0.6f),
                start = Offset(cx - potW * 0.34f, groundY - potH * 0.82f),
                end = Offset(cx + potW * 0.34f, groundY - potH * 0.82f),
                strokeWidth = 1.dp.toPx(),
            )
            val appear = (growth.value - index).coerceIn(0f, 1f)
            if (appear <= 0.01f) {
                // seed dot
                drawCircle(colors.mutedForeground.copy(alpha = 0.35f), potW * 0.06f, Offset(cx, groundY - potH * 0.3f))
                return@forEachIndexed
            }
            val maxStem = size.height * (0.36f + (index % 3) * 0.045f)
            val stemH = maxStem * appear
            val base = Offset(cx, groundY - potH)
            val top = Offset(cx, base.y - stemH)
            drawLine(
                color = Color(0xFF4C8A5D),
                start = base,
                end = top,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val leafR = slot * 0.16f
            val leafAlpha = (appear * 0.9f).coerceIn(0f, 1f)
            drawOval(
                color = Color(0xFF6FAE7A).copy(alpha = leafAlpha),
                topLeft = Offset(cx - leafR * 1.7f, base.y - stemH * 0.55f),
                size = Size(leafR * 1.6f, leafR * 0.8f),
            )
            drawOval(
                color = Color(0xFF8CC98E).copy(alpha = leafAlpha),
                topLeft = Offset(cx + leafR * 0.1f, base.y - stemH * 0.75f),
                size = Size(leafR * 1.6f, leafR * 0.8f),
            )
            if (appear > 0.85f && day.active) {
                val flowerColor = if (day.isToday) colors.pink else Color(0xFFF5C96B)
                drawCircle(flowerColor, slot * 0.09f, top)
                drawCircle(Color.White.copy(alpha = 0.9f), slot * 0.035f, top)
            }
        }
    }
}

/** A tiny decorative sprig used in headers and empty states. */
@Composable
fun HerbSprig(modifier: Modifier = Modifier, color: Color = herb.primary) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawLine(
            color = color.copy(alpha = 0.8f),
            start = Offset(w * 0.5f, h * 0.95f),
            end = Offset(w * 0.5f, h * 0.12f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawOval(color.copy(alpha = 0.75f), topLeft = Offset(w * 0.16f, h * 0.42f), size = Size(w * 0.30f, h * 0.15f))
        drawOval(color.copy(alpha = 0.85f), topLeft = Offset(w * 0.54f, h * 0.28f), size = Size(w * 0.30f, h * 0.15f))
        drawOval(color.copy(alpha = 0.65f), topLeft = Offset(w * 0.18f, h * 0.66f), size = Size(w * 0.26f, h * 0.13f))
    }
}

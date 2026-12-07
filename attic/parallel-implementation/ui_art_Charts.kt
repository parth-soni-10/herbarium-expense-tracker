package com.herbarium.app.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.domain.DayBar
import com.herbarium.app.ui.theme.herb
import kotlin.math.min

/**
 * Custom donut chart. Sweep progress is a single Animatable read inside the draw scope:
 * animating the chart never recomposes its parent or centre label.
 */
@Composable
fun DonutChart(
    values: List<Float>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 20.dp,
    center: @Composable BoxScope.() -> Unit = {},
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(values) {
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 120f))
    }
    val palette = remember(colors) { colors }
    val track = herb.muted
    val stroke = remember(strokeWidth) { Stroke(width = strokeWidth.value) }
    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }

    Box(modifier, content = {
        Canvas(Modifier.fillMaxSize()) {
            val diameter = min(size.width, size.height) - strokePx
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokePx),
            )

            val total = values.sum()
            if (total <= 0f) return@Canvas
            var angle = -90f
            val sweepTotal = 360f * progress.value
            for (i in values.indices) {
                val share = values[i] / total
                val sweep = share * sweepTotal
                if (sweep <= 0.4f) continue
                drawArc(
                    color = palette[i % palette.size],
                    startAngle = angle + 1.4f,
                    sweepAngle = (sweep - 2.8f).coerceAtLeast(0.6f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokePx, cap = StrokeCap.Round),
                )
                angle += sweep
            }
        }
        center()
    })
}

/**
 * Weekly bars. Bars grow with a spring; growth progress lives in the draw phase.
 * Weekday labels are laid out once as text below the canvas (no text drawing in Canvas).
 */
@Composable
fun WeeklyBars(
    bars: List<DayBar>,
    modifier: Modifier = Modifier,
    color: Color = herb.primary,
    todayColor: Color = herb.accent,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(bars) {
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 150f))
    }
    val track = herb.muted
    val colors = herb
    Canvas(modifier) {
        if (bars.isEmpty()) return@Canvas
        val gap = size.width * 0.022f
        val slot = size.width / bars.size
        val barW = slot * 0.52f
        val baseY = size.height - 2f
        val maxH = size.height * 0.84f

        // baseline
        drawLine(
            color = colors.border,
            start = Offset(0f, baseY),
            end = Offset(size.width, baseY),
            strokeWidth = 1.dp.toPx(),
        )

        bars.forEachIndexed { index, bar ->
            val cx = slot * index + slot / 2f
            val x = cx - barW / 2f
            // faint track
            drawRoundRect(
                color = track.copy(alpha = 0.55f),
                topLeft = Offset(x, baseY - maxH * 0.04f),
                size = Size(barW, maxH * 0.04f),
                cornerRadius = CornerRadius(barW / 2f),
            )
            val h = (maxH * bar.fraction * progress.value).coerceAtLeast(0f)
            if (h > 1f) {
                val paint = if (bar.isToday) todayColor else color.copy(alpha = 0.88f)
                drawRoundRect(
                    color = paint,
                    topLeft = Offset(x, baseY - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f),
                )
                // soft highlight
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.18f),
                    topLeft = Offset(x + barW * 0.18f, baseY - h + barW * 0.2f),
                    size = Size(barW * 0.16f, (h - barW * 0.35f).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(barW * 0.08f),
                )
            }
            if (bar.isToday) {
                drawCircle(
                    color = todayColor,
                    radius = 2.4.dp.toPx(),
                    center = Offset(cx, baseY + 8.dp.toPx()),
                )
            }
        }
    }
}

/** Small horizontal sparkline used on the planned-vs-spent summary card. */
@Composable
fun TrendLine(
    points: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = herb.primary,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 110f))
    }
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val max = points.max().coerceAtLeast(0.0001f)
        val stepX = size.width / (points.size - 1)
        val visible = (size.width * progress.value)
        var prevX = 0f
        var prevY = size.height - (points[0] / max) * size.height * 0.82f
        for (i in 1 until points.size) {
            val x = stepX * i
            if (x > visible) break
            val y = size.height - (points[i] / max) * size.height * 0.82f
            drawLine(color, Offset(prevX, prevY), Offset(x, y), 2.dp.toPx(), StrokeCap.Round)
            prevX = x
            prevY = y
        }
        drawCircle(color, 3.5.dp.toPx(), Offset(prevX, prevY))
    }
}

package com.herbarium.app.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.domain.DayBar
import com.herbarium.app.ui.theme.herb

@Immutable
data class DonutSlice(val color: Color, val value: Float)

/**
 * Donut chart drawn on Canvas. The whole chart animates with one spring value read in the
 * draw phase, so 120Hz reveals cost no recompositions.
 */
@Composable
fun DonutChart(
    segments: List<DonutSlice>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 22.dp,
    trackColor: Color = herb.muted,
    center: @Composable () -> Unit = {},
    contentDescription: String? = null,
) {
    val reveal = remember { Animatable(0f) }
    val emptyDot = herb.muted
    LaunchedEffect(segments) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 140f))
    }
    val desc = contentDescription
    Box(
        modifier.then(
            if (desc != null) Modifier.semantics { this.contentDescription = desc } else Modifier,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke),
            )
            if (segments.isEmpty()) {
                // stitching dots on an empty jar
                for (i in 0 until 12) {
                    drawArc(
                        color = emptyDot,
                        startAngle = -90f + i * 30f,
                        sweepAngle = 14f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                return@Canvas
            }
            var start = -90f
            val gap = 3f
            for (slice in segments) {
                val sweep = slice.value * 360f * reveal.value
                if (sweep > gap + 1f) {
                    drawArc(
                        color = slice.color,
                        startAngle = start + gap / 2f,
                        sweepAngle = sweep - gap,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Butt),
                    )
                }
                start += slice.value * 360f
            }
        }
        center()
    }
}

/**
 * Seven-day bar chart. Bars spring up from zero with a slight cascade; today's bar gets
 * the lantern accent. Labels are composables, not Canvas text, so they inherit typography
 * and font fallback for free.
 */
@Composable
fun WeeklyBars(
    bars: List<DayBar>,
    modifier: Modifier = Modifier,
    barColor: Color = herb.primary,
    todayColor: Color = herb.accent,
    labels: Boolean = true,
    contentDescription: String? = null,
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(bars) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 210f))
    }
    val muted = herb.mutedForeground
    val track = herb.border.copy(alpha = 0.5f)
    val desc = contentDescription
    androidx.compose.foundation.layout.Column(
        modifier
            .fillMaxWidth()
            .then(if (desc != null) Modifier.semantics { this.contentDescription = desc } else Modifier),
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(if (labels) 104.dp else 130.dp)
                .padding(horizontal = 2.dp),
        ) {
            if (bars.isEmpty()) return@Canvas
            val count = bars.size
            val slot = size.width / count
            val barWidth = slot * 0.46f
            val baseY = size.height - 2.dp.toPx()
            drawLine(
                color = track,
                start = Offset(0f, baseY),
                end = Offset(size.width, baseY),
                strokeWidth = 1.dp.toPx(),
            )
            bars.forEachIndexed { index, bar ->
                val cascade = (reveal.value - index * 0.045f).coerceIn(0f, 1f)
                val cx = slot * index + slot / 2f
                val left = cx - barWidth / 2f
                val available = size.height - 12.dp.toPx()
                val raw = bar.fraction * cascade
                if (bar.amountMinor <= 0L) {
                    drawCircle(
                        color = track,
                        radius = 2.5.dp.toPx(),
                        center = Offset(cx, baseY - 2.dp.toPx()),
                    )
                } else {
                    val h = (available * raw).coerceAtLeast(6.dp.toPx())
                    drawRoundRect(
                        color = if (bar.isToday) todayColor else barColor.copy(alpha = 0.62f),
                        topLeft = Offset(left, baseY - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                    if (bar.isToday) {
                        drawCircle(
                            color = todayColor.copy(alpha = 0.25f),
                            radius = barWidth * 0.72f,
                            center = Offset(cx, baseY - h - barWidth * 0.4f),
                        )
                    }
                }
            }
        }
        if (labels) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                bars.forEach { bar ->
                    androidx.compose.material3.Text(
                        text = bar.label,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = if (bar.isToday) herb.foreground else muted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * A compact sparkline-ish monthly trend strip (used on the history screen header).
 * Pure draw-phase animation, no allocations beyond the draw loop's primitives.
 */
@Composable
fun MonthSparkline(
    values: List<Long>,
    modifier: Modifier = Modifier,
    color: Color = herb.primary,
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(values) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(650, easing = LinearEasing))
    }
    val track = herb.border.copy(alpha = 0.45f)
    androidx.compose.foundation.layout.Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .drawBehind {
                if (values.size < 2) return@drawBehind
                val peak = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
                val stepX = size.width / (values.size - 1)
                drawLine(track, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                var prev = Offset(0f, size.height - (values[0].toFloat() / peak) * size.height)
                for (i in 1 until values.size) {
                    val p = (reveal.value * (values.size - 1)).coerceAtLeast(i.toFloat() - 1f)
                    val weight = (p - (i - 1)).coerceIn(0f, 1f)
                    val target = Offset(
                        stepX * i,
                        size.height - (values[i].toFloat() / peak) * size.height,
                    )
                    val end = Offset(
                        prev.x + (target.x - prev.x) * weight,
                        prev.y + (target.y - prev.y) * weight,
                    )
                    drawLine(color, prev, end, 2.5.dp.toPx(), StrokeCap.Round)
                    prev = end
                    if (weight < 1f) break
                }
            },
    )
}

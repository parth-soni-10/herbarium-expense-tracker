package com.herbarium.app.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb
import kotlin.math.roundToInt

/**
 * shadcn "Slider" drawn on Canvas: springy thumb, tap-to-seek, horizontal drag.
 * Width is captured as a single int state; no layout reads in the draw loop.
 */
@Composable
fun HerbSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    color: Color = herb.primary,
    enabled: Boolean = true,
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val start = valueRange.start
    val span = (valueRange.endInclusive - start).coerceAtLeast(0.0001f)
    val fraction = ((value - start) / span).coerceIn(0f, 1f)
    val colors = herb

    fun update(x: Float) {
        if (!enabled) return
        val f = (x / widthPx).coerceIn(0f, 1f)
        onValueChange(start + f * span)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(enabled, span, start) {
                detectTapGestures { update(it.x) }
            }
            .pointerInput(enabled, span, start) {
                detectHorizontalDragGestures(
                    onDragStart = { update(it.x) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        update(change.position.x)
                    },
                )
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                setProgress { target ->
                    onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                    true
                }
            }
            .drawBehind {
                val h = size.height
                val trackH = 8.dp.toPx()
                val top = (h - trackH) / 2f
                val radius = CornerRadius(trackH / 2f)
                drawRoundRect(
                    color = colors.muted,
                    topLeft = Offset(0f, top),
                    size = Size(size.width, trackH),
                    cornerRadius = radius,
                )
                val activeW = size.width * fraction
                if (activeW > 0f) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(0f, top),
                        size = Size(activeW, trackH),
                        cornerRadius = radius,
                    )
                }
                val thumbR = 10.dp.toPx()
                val cx = (size.width * fraction).coerceIn(thumbR, size.width - thumbR)
                drawCircle(color = colors.card, radius = thumbR + 2.5.dp.toPx(), center = Offset(cx, h / 2f))
                drawCircle(color = color, radius = thumbR, center = Offset(cx, h / 2f))
                drawCircle(color = Color.White.copy(alpha = 0.75f), radius = thumbR * 0.35f, center = Offset(cx, h / 2f - thumbR * 0.25f))
            },
    )
}

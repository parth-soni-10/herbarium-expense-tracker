package com.herbarium.app.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

/**
 * Warm parchment backdrop with a faint fibre texture and two soft lantern glows.
 * Everything is static and drawn once per resize, so it costs nothing per frame.
 */
@Composable
fun ParchmentBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = herb
    Box(
        modifier
            .fillMaxSize()
            .background(colors.background)
            .drawBehind {
                // warm corner glows
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.glow.copy(alpha = if (colors.isDark) 0.22f else 0.5f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.width * 0.7f,
                    ),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.lavender.copy(alpha = if (colors.isDark) 0.10f else 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.55f),
                        radius = size.width * 0.55f,
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.92f, size.height * 0.55f),
                )
                // paper grain
                val step = 26.dp.toPx()
                val dot = 0.9.dp.toPx()
                var y = step * 0.5f
                var row = 0
                while (y < size.height) {
                    var x = step * (if (row % 2 == 0) 0.5f else 0f)
                    while (x < size.width) {
                        drawCircle(
                            color = colors.foreground.copy(alpha = if (colors.isDark) 0.035f else 0.028f),
                            radius = dot,
                            center = Offset(x, y),
                        )
                        x += step
                    }
                    y += step
                    row++
                }
            },
    ) {
        content()
    }
}

/** Cute hanging paper lantern, used in headers and as a theme illustration. */
@Composable
fun PaperLantern(
    modifier: Modifier = Modifier,
    diameter: Dp = 44.dp,
    tint: Color = herb.orange,
    lit: Boolean = true,
) {
    val colors = herb
    Canvas(modifier.size(diameter)) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        if (lit) {
            drawCircle(colors.yellow.copy(alpha = 0.20f), s * 0.44f, Offset(w * 0.5f, h * 0.46f))
            drawCircle(colors.yellow.copy(alpha = 0.12f), s * 0.30f, Offset(w * 0.5f, h * 0.46f))
        }
        drawLine(colors.mutedForeground.copy(alpha = 0.5f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.16f), 1.2.dp.toPx())
        drawRoundRect(
            color = colors.ink.copy(alpha = 0.5f),
            topLeft = Offset(w * 0.30f, h * 0.14f),
            size = Size(w * 0.40f, h * 0.075f),
            cornerRadius = CornerRadius(s * 0.02f),
        )
        drawOval(
            color = tint.copy(alpha = if (lit) 0.92f else 0.55f),
            topLeft = Offset(w * 0.18f, h * 0.19f),
            size = Size(w * 0.64f, h * 0.62f),
        )
        // ribs
        drawLine(colors.ink.copy(alpha = 0.20f), Offset(w * 0.5f, h * 0.20f), Offset(w * 0.5f, h * 0.80f), 1.dp.toPx())
        drawLine(colors.ink.copy(alpha = 0.14f), Offset(w * 0.30f, h * 0.27f), Offset(w * 0.30f, h * 0.74f), 1.dp.toPx())
        drawLine(colors.ink.copy(alpha = 0.14f), Offset(w * 0.70f, h * 0.27f), Offset(w * 0.70f, h * 0.74f), 1.dp.toPx())
        if (lit) {
            drawOval(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.28f, h * 0.26f),
                size = Size(w * 0.14f, h * 0.34f),
            )
        }
        drawRoundRect(
            color = colors.ink.copy(alpha = 0.5f),
            topLeft = Offset(w * 0.30f, h * 0.79f),
            size = Size(w * 0.40f, h * 0.07f),
            cornerRadius = CornerRadius(s * 0.02f),
        )
        drawLine(colors.yellow, Offset(w * 0.5f, h * 0.86f), Offset(w * 0.5f, h * 0.96f), 1.6.dp.toPx(), StrokeCap.Round)
        drawLine(colors.yellow, Offset(w * 0.44f, h * 0.96f), Offset(w * 0.56f, h * 0.96f), 1.6.dp.toPx(), StrokeCap.Round)
    }
}

/** Barely-there dotted divider used between dashboard sections. */
@Composable
fun DottedRule(modifier: Modifier = Modifier, color: Color = herb.border) {
    Canvas(modifier) {
        val y = size.height / 2f
        val gap = 7.dp.toPx()
        val r = 1.2.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawCircle(color.copy(alpha = 0.8f), r, Offset(x, y))
            x += gap
        }
    }
}

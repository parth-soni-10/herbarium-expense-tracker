package com.herbarium.app.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

/**
 * The streak garden: seven little pots that sprout as the streak grows.
 * One spring drives the growth of every plant; the values are read during draw.
 */
@Composable
fun HerbGarden(
    streak: Int,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val colors = herb
    val reveal = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(streak) {
        if (animate) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 150f))
        } else {
            reveal.snapTo(1f)
        }
    }
    val soil = Color(0xFF8E5B3A)
    val pot = Color(0xFFC98A5E)
    val leaf = if (colors.isDark) Color(0xFF7CC796) else Color(0xFF4C9A6A)
    val leafLight = if (colors.isDark) Color(0xFFA3DCB7) else Color(0xFF6FAE7A)
    val flower = colors.pink
    val pollen = colors.yellow
    val seed = colors.mutedForeground
    val glow = colors.yellow.copy(alpha = 0.22f)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(86.dp),
    ) {
        val count = 7
        val slot = size.width / count
        val baseY = size.height * 0.78f
        for (i in 0 until count) {
            val cx = slot * i + slot / 2f
            val active = i < streak.coerceAtMost(7)
            val growth = if (active) {
                (reveal.value * (0.72f + i * 0.04f)).coerceIn(0f, 1f)
            } else 0f

            if (active && i == streak.coerceAtMost(7) - 1) {
                drawCircle(glow, slot * 0.42f, Offset(cx, baseY - slot * 0.32f))
            }

            // pot
            drawRoundRect(
                color = pot,
                topLeft = Offset(cx - slot * 0.26f, baseY),
                size = Size(slot * 0.52f, slot * 0.30f),
                cornerRadius = CornerRadius(slot * 0.07f),
            )
            drawRoundRect(
                color = soil,
                topLeft = Offset(cx - slot * 0.23f, baseY),
                size = Size(slot * 0.46f, slot * 0.08f),
                cornerRadius = CornerRadius(slot * 0.03f),
            )

            if (growth > 0.02f) {
                val stemH = (slot * 0.62f) * growth
                val stemTop = baseY - stemH
                drawLine(
                    color = leaf,
                    start = Offset(cx, baseY - 2f),
                    end = Offset(cx, stemTop),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                val leafY1 = baseY - stemH * 0.42f
                val leafY2 = baseY - stemH * 0.66f
                val leafW = slot * 0.22f * (0.6f + growth * 0.4f)
                drawOval(
                    color = leafLight,
                    topLeft = Offset(cx - leafW, leafY1 - leafW * 0.24f),
                    size = Size(leafW, leafW * 0.48f),
                )
                drawOval(
                    color = leafLight,
                    topLeft = Offset(cx + leafW * 0.04f, leafY2 - leafW * 0.24f),
                    size = Size(leafW, leafW * 0.48f),
                )
                if (i == 6 || i == streak.coerceAtMost(7) - 1) {
                    val fr = slot * 0.13f * growth
                    if (fr > 0.5f) {
                        val fy = stemTop - fr * 0.4f
                        drawCircle(flower, fr, Offset(cx - fr * 0.9f, fy))
                        drawCircle(flower, fr, Offset(cx + fr * 0.9f, fy))
                        drawCircle(flower, fr, Offset(cx, fy - fr * 1.2f))
                        drawCircle(flower, fr * 0.9f, Offset(cx, fy + fr * 0.9f))
                        drawCircle(pollen, fr * 0.68f, Offset(cx, fy))
                    }
                }
            } else {
                drawCircle(seed, 2.2.dp.toPx(), Offset(cx, baseY - 3.dp.toPx()))
            }
        }
    }
}

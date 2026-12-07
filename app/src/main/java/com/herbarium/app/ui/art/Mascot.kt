package com.herbarium.app.ui.art

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.theme.herb

/**
 * Lian, the chibi apothecary. Original vector art drawn with Canvas primitives only:
 * no bitmaps, no image library, no per-frame allocations. Blink and bob are read in the
 * draw phase so the mascot can breathe at 120Hz without recomposing anything around it.
 */
@Composable
fun MascotLian(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    animated: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "mascot")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob",
    )
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4600
                1f at 0
                1f at 4050
                0.06f at 4150
                0.06f at 4250
                1f at 4350
            },
        ),
        label = "blink",
    )
    val dark = herb.isDark
    val bobAmount = if (animated) bob else 0.5f
    val eyeOpen = if (animated) blink else 1f
    Canvas(
        modifier
            .size(size)
            .graphicsLayer {
                translationY = (bobAmount - 0.5f) * 5.dp.toPx()
            },
    ) {
        drawLian(mood = mood, eyeOpen = eyeOpen, dark = dark)
    }
}

private val skin = Color(0xFFFFE7CF)
private val hair = Color(0xFF4B3442)
private val hairLight = Color(0xFF6C4A5E)
private val robe = Color(0xFF3E8E78)
private val robeDark = Color(0xFF2E6F5E)
private val apron = Color(0xFFFFF7EA)
private val blush = Color(0xFFF49CB1)
private val bag = Color(0xFFB97B4D)
private val bagDark = Color(0xFF8E5B36)
private val gold = Color(0xFFF5C96B)
private val petalPink = Color(0xFFF2A6B8)
private val herbGreen = Color(0xFF6FAE7A)
private val herbDark = Color(0xFF4C8A5D)
private val ink = Color(0xFF3A2A33)

private fun DrawScope.drawLian(mood: MascotMood, eyeOpen: Float, dark: Boolean) {
    val w = size.width
    val h = size.height
    val s = minOf(w, h)
    val cx = w / 2f
    val outline = if (dark) Color(0xFFF6EBDD).copy(alpha = 0.9f) else ink
    val headR = s * 0.175f
    val headY = h * 0.36f
    val stroke = s * 0.014f

    // soft ground shadow
    drawOval(
        color = outline.copy(alpha = 0.10f),
        topLeft = Offset(cx - s * 0.20f, h * 0.93f),
        size = Size(s * 0.40f, s * 0.055f),
    )

    // body / robe
    drawRoundRect(
        color = robe,
        topLeft = Offset(cx - s * 0.165f, headY + headR * 0.85f),
        size = Size(s * 0.33f, h * 0.40f),
        cornerRadius = CornerRadius(s * 0.10f),
    )
    drawRoundRect(
        color = robeDark,
        topLeft = Offset(cx - s * 0.165f, h * 0.80f),
        size = Size(s * 0.33f, h * 0.075f),
        cornerRadius = CornerRadius(s * 0.04f),
    )
    // apron
    drawRoundRect(
        color = apron,
        topLeft = Offset(cx - s * 0.095f, headY + headR * 1.15f),
        size = Size(s * 0.19f, h * 0.26f),
        cornerRadius = CornerRadius(s * 0.045f),
    )
    // tiny herb sprig on apron
    drawLine(herbDark, Offset(cx, headY + headR * 1.62f), Offset(cx, headY + headR * 1.92f), stroke, StrokeCap.Round)
    drawOval(herbGreen, topLeft = Offset(cx - s * 0.045f, headY + headR * 1.66f), size = Size(s * 0.048f, s * 0.026f))
    drawOval(herbGreen, topLeft = Offset(cx + s * 0.004f, headY + headR * 1.78f), size = Size(s * 0.042f, s * 0.024f))

    // arms
    drawOval(robe, topLeft = Offset(cx - s * 0.225f, headY + headR * 1.15f), size = Size(s * 0.075f, s * 0.19f))
    drawOval(robe, topLeft = Offset(cx + s * 0.15f, headY + headR * 1.15f), size = Size(s * 0.075f, s * 0.19f))
    drawCircle(skin, radius = s * 0.032f, center = Offset(cx - s * 0.188f, headY + headR * 1.15f + s * 0.19f))
    drawCircle(skin, radius = s * 0.032f, center = Offset(cx + s * 0.188f, headY + headR * 1.15f + s * 0.19f))

    // satchel strap and bag
    drawLine(bagDark, Offset(cx - s * 0.13f, headY + headR * 1.0f), Offset(cx + s * 0.13f, h * 0.86f), s * 0.022f, StrokeCap.Round)
    drawRoundRect(
        color = bag,
        topLeft = Offset(cx + s * 0.075f, h * 0.82f),
        size = Size(s * 0.135f, s * 0.10f),
        cornerRadius = CornerRadius(s * 0.028f),
    )
    drawLine(bagDark, Offset(cx + s * 0.09f, h * 0.845f), Offset(cx + s * 0.195f, h * 0.845f), s * 0.012f, StrokeCap.Round)
    // herbs poking from satchel
    drawLine(herbDark, Offset(cx + s * 0.12f, h * 0.82f), Offset(cx + s * 0.10f, h * 0.77f), s * 0.012f, StrokeCap.Round)
    drawOval(herbGreen, topLeft = Offset(cx + s * 0.088f, h * 0.755f), size = Size(s * 0.038f, s * 0.024f))
    drawLine(herbDark, Offset(cx + s * 0.16f, h * 0.82f), Offset(cx + s * 0.18f, h * 0.765f), s * 0.012f, StrokeCap.Round)
    drawOval(herbGreen, topLeft = Offset(cx + s * 0.166f, h * 0.755f), size = Size(s * 0.04f, s * 0.022f))

    // back hair
    drawCircle(hair, radius = headR * 1.14f, center = Offset(cx, headY - headR * 0.06f))
    // buns
    drawCircle(hair, radius = headR * 0.44f, center = Offset(cx - headR * 1.02f, headY - headR * 0.52f))
    drawCircle(hair, radius = headR * 0.44f, center = Offset(cx + headR * 1.02f, headY - headR * 0.52f))
    drawCircle(hairLight, radius = headR * 0.20f, center = Offset(cx - headR * 1.12f, headY - headR * 0.62f))

    // face
    drawCircle(skin, radius = headR, center = Offset(cx, headY + headR * 0.04f))
    drawCircle(outline.copy(alpha = 0.12f), radius = headR, center = Offset(cx, headY + headR * 0.04f), style = Stroke(stroke * 0.6f))

    // fringe scallops
    drawCircle(hair, radius = headR * 0.42f, center = Offset(cx - headR * 0.55f, headY - headR * 0.56f))
    drawCircle(hair, radius = headR * 0.46f, center = Offset(cx - headR * 0.02f, headY - headR * 0.66f))
    drawCircle(hair, radius = headR * 0.40f, center = Offset(cx + headR * 0.57f, headY - headR * 0.54f))

    // hairpin: peach blossom on the right bun
    val pinX = cx + headR * 1.15f
    val pinY = headY - headR * 0.62f
    val petal = headR * 0.115f
    drawCircle(petalPink, petal, Offset(pinX, pinY - petal * 1.5f))
    drawCircle(petalPink, petal, Offset(pinX + petal * 1.4f, pinY - petal * 0.4f))
    drawCircle(petalPink, petal, Offset(pinX + petal * 0.9f, pinY + petal * 1.2f))
    drawCircle(petalPink, petal, Offset(pinX - petal * 0.9f, pinY + petal * 1.2f))
    drawCircle(petalPink, petal, Offset(pinX - petal * 1.4f, pinY - petal * 0.4f))
    drawCircle(gold, petal * 0.7f, Offset(pinX, pinY))

    // eyes
    val eyeY = headY + headR * 0.14f
    val eyeX = headR * 0.40f
    val eyeR = headR * 0.115f
    when (mood) {
        MascotMood.PROUD -> {
            drawArc(
                color = outline,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - eyeX - eyeR, eyeY - eyeR),
                size = Size(eyeR * 2, eyeR * 1.7f),
                style = Stroke(stroke * 1.1f, cap = StrokeCap.Round),
            )
            drawArc(
                color = outline,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx + eyeX - eyeR, eyeY - eyeR),
                size = Size(eyeR * 2, eyeR * 1.7f),
                style = Stroke(stroke * 1.1f, cap = StrokeCap.Round),
            )
        }
        MascotMood.SLEEPY -> {
            drawArc(
                color = outline,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - eyeX - eyeR, eyeY - eyeR * 0.5f),
                size = Size(eyeR * 2, eyeR * 1.4f),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = outline,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx + eyeX - eyeR, eyeY - eyeR * 0.5f),
                size = Size(eyeR * 2, eyeR * 1.4f),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        else -> {
            val open = if (mood == MascotMood.WORRIED) 1.16f else 1f
            val eh = eyeR * 2f * eyeOpen.coerceAtLeast(0.08f) * open
            drawOval(outline, topLeft = Offset(cx - eyeX - eyeR, eyeY - eh / 2), size = Size(eyeR * 2, eh))
            drawOval(outline, topLeft = Offset(cx + eyeX - eyeR, eyeY - eh / 2), size = Size(eyeR * 2, eh))
            if (eyeOpen > 0.4f) {
                drawCircle(Color.White, eyeR * 0.30f, Offset(cx - eyeX - eyeR * 0.25f, eyeY - eh * 0.18f))
                drawCircle(Color.White, eyeR * 0.30f, Offset(cx + eyeX - eyeR * 0.25f, eyeY - eh * 0.18f))
            }
        }
    }

    // brows for worry
    if (mood == MascotMood.WORRIED) {
        drawLine(outline, Offset(cx - eyeX - eyeR, eyeY - eyeR * 2.2f), Offset(cx - eyeX + eyeR, eyeY - eyeR * 1.55f), stroke, StrokeCap.Round)
        drawLine(outline, Offset(cx + eyeX + eyeR, eyeY - eyeR * 2.2f), Offset(cx + eyeX - eyeR, eyeY - eyeR * 1.55f), stroke, StrokeCap.Round)
    }

    // blush
    drawCircle(blush.copy(alpha = 0.55f), headR * 0.15f, Offset(cx - eyeX * 1.55f, eyeY + headR * 0.34f))
    drawCircle(blush.copy(alpha = 0.55f), headR * 0.15f, Offset(cx + eyeX * 1.55f, eyeY + headR * 0.34f))

    // mouth
    val mouthY = eyeY + headR * 0.44f
    when (mood) {
        MascotMood.PROUD -> {
            drawArc(
                color = outline,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - headR * 0.17f, mouthY - headR * 0.08f),
                size = Size(headR * 0.34f, headR * 0.26f),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            drawOval(blush, topLeft = Offset(cx - headR * 0.06f, mouthY + headR * 0.075f), size = Size(headR * 0.12f, headR * 0.07f))
        }
        MascotMood.WORRIED -> {
            drawArc(
                color = outline,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - headR * 0.11f, mouthY + headR * 0.02f),
                size = Size(headR * 0.22f, headR * 0.14f),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            // little worry drop
            drawOval(
                color = Color(0xFF8FC7D8).copy(alpha = 0.85f),
                topLeft = Offset(cx + headR * 0.78f, headY - headR * 0.32f),
                size = Size(headR * 0.13f, headR * 0.20f),
            )
        }
        MascotMood.SLEEPY -> {
            drawOval(
                color = outline,
                topLeft = Offset(cx - headR * 0.08f, mouthY - headR * 0.02f),
                size = Size(headR * 0.16f, headR * 0.17f),
            )
            drawCircle(Color(0xFFF2A6B8), headR * 0.05f, Offset(cx, mouthY + headR * 0.10f))
        }
        else -> {
            drawArc(
                color = outline,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - headR * 0.16f, mouthY - headR * 0.06f),
                size = Size(headR * 0.32f, headR * 0.20f),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }

    // sparkles / sleep bubbles
    when (mood) {
        MascotMood.PROUD -> {
            drawSparkle(Offset(cx + s * 0.27f, headY - headR * 1.2f), s * 0.032f, gold)
            drawSparkle(Offset(cx - s * 0.30f, headY - headR * 0.7f), s * 0.022f, petalPink)
        }
        MascotMood.HAPPY -> drawSparkle(Offset(cx + s * 0.29f, headY - headR * 0.95f), s * 0.024f, gold)
        MascotMood.SLEEPY -> {
            drawLine(outline.copy(alpha = 0.7f), Offset(cx + s * 0.23f, headY - headR * 1.1f), Offset(cx + s * 0.29f, headY - headR * 1.1f), stroke * 0.8f, StrokeCap.Round)
            drawLine(outline.copy(alpha = 0.7f), Offset(cx + s * 0.29f, headY - headR * 1.1f), Offset(cx + s * 0.23f, headY - headR * 1.0f), stroke * 0.8f, StrokeCap.Round)
            drawLine(outline.copy(alpha = 0.7f), Offset(cx + s * 0.23f, headY - headR * 1.0f), Offset(cx + s * 0.29f, headY - headR * 1.0f), stroke * 0.8f, StrokeCap.Round)
        }
        else -> Unit
    }
}

private fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    val inner = r * 0.28f
    drawLine(color, Offset(center.x, center.y - r), Offset(center.x, center.y + r), r * 0.5f, StrokeCap.Round)
    drawLine(color, Offset(center.x - r, center.y), Offset(center.x + r, center.y), r * 0.5f, StrokeCap.Round)
    drawCircle(color, inner, center)
}

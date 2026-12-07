package com.herbarium.app.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.util.HighFrameRateWhile
import com.herbarium.app.util.rememberMaxRefreshRate
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** App-level trigger for the petal celebration. Only a counter changes on play. */
@Stable
class CelebrationController {
    var key by mutableIntStateOf(0)
        private set

    fun play() {
        key += 1
    }
}

val LocalCelebration = staticCompositionLocalOf { CelebrationController() }

/**
 * Full-screen overlay of falling petals and sparkles. 64 particles are generated once and
 * every position is derived from a single Animatable in the draw phase: no per-frame
 * recomposition, no allocations, no images.
 */
@Composable
fun CelebrationOverlay(
    controller: CelebrationController,
    modifier: Modifier = Modifier,
) {
    if (controller.key == 0) return
    val maxRate = rememberMaxRefreshRate()
    var running by remember { mutableStateOf(false) }
    HighFrameRateWhile(active = running, maxRefreshRate = maxRate)
    PetalCelebration(
        playKey = controller.key,
        modifier = modifier.fillMaxSize(),
        onStarted = { running = true },
        onFinished = { running = false },
    )
}

/**
 * Counter-driven variant used by the app root: bumping [trigger] plays one burst and
 * [onFinished] clears the counter so the canvas is removed when the petals land.
 */
@Composable
fun CelebrationOverlay(
    trigger: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (trigger <= 0) return
    val maxRate = rememberMaxRefreshRate()
    var running by remember { mutableStateOf(false) }
    HighFrameRateWhile(active = running, maxRefreshRate = maxRate)
    PetalCelebration(
        playKey = trigger,
        modifier = modifier.fillMaxSize(),
        onStarted = { running = true },
        onFinished = {
            running = false
            onFinished()
        },
    )
}

@Immutable
private data class Petal(
    val x: Float,
    val y: Float,
    val delay: Float,
    val size: Float,
    val sway: Float,
    val phase: Float,
    val colorIndex: Int,
    val sparkle: Boolean,
    val spin: Float,
)

@Composable
fun PetalCelebration(
    playKey: Int,
    modifier: Modifier = Modifier,
    onStarted: () -> Unit = {},
    onFinished: () -> Unit = {},
) {
    val progress = remember { Animatable(0f) }
    val colors = herb
    val palette = remember(
        colors.pink, colors.lavender, colors.yellow, colors.orange, colors.teal, colors.primary,
    ) {
        listOf(colors.pink, colors.lavender, colors.yellow, colors.orange, colors.teal, colors.primary)
    }
    val particles = remember {
        val random = Random(41)
        List(70) { index ->
            Petal(
                x = random.nextFloat(),
                y = random.nextFloat() * 0.35f,
                delay = random.nextFloat() * 0.28f,
                size = 3f + random.nextFloat() * 5f,
                sway = 0.6f + random.nextFloat() * 1.8f,
                phase = random.nextFloat() * 6.28f,
                colorIndex = random.nextInt(palette.size),
                sparkle = index % 4 == 0,
                spin = 0.5f + random.nextFloat() * 2f,
            )
        }
    }
    LaunchedEffect(playKey) {
        if (playKey == 0) return@LaunchedEffect
        onStarted()
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1900, easing = LinearOutSlowInEasing))
        onFinished()
    }
    Canvas(modifier) {
        val p0 = progress.value
        if (p0 <= 0f || p0 >= 1f) return@Canvas
        val w = size.width
        val h = size.height
        for (petal in particles) {
            val t = ((p0 - petal.delay) / (1f - petal.delay)).coerceIn(0f, 1f)
            if (t <= 0f || t >= 1f) continue
            val alpha = (sin(t * PI).toFloat() * 0.95f).coerceIn(0f, 1f)
            val x = w * petal.x + sin(t * petal.sway * 6.28f + petal.phase) * w * 0.055f
            val y = -h * 0.08f + t * h * 1.12f
            val color = palette[petal.colorIndex].copy(alpha = alpha)
            if (petal.sparkle) {
                val r = petal.size * 1.6f * (0.7f + 0.3f * sin(t * 12f))
                drawLine(color, Offset(x - r, y), Offset(x + r, y), 1.3.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(x, y - r), Offset(x, y + r), 1.3.dp.toPx(), StrokeCap.Round)
            } else {
                val s = petal.size
                val wobble = (sin(t * petal.spin * 9f + petal.phase) * 0.35f + 1f)
                drawOval(
                    color = color,
                    topLeft = Offset(x - s, y - s * 0.45f),
                    size = Size(s * 2f * wobble, s * 1.1f),
                )
            }
        }
    }
}

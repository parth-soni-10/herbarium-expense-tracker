package com.herbarium.app.ui.debug

import android.os.SystemClock
import android.view.Choreographer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb
import kotlin.math.max

@Immutable
private data class FrameStats(
    val fps: Int = 0,
    val jankFrames: Int = 0,
    val worstMs: Float = 0f,
    val budgetMs: Float = 8.33f,
)

/**
 * Debug-only frame-rate and jank overlay.
 *
 * Uses Choreographer frame timestamps directly (the same source as the platform's frame
 * accounting), aggregates twice a second, and only then triggers recomposition. This keeps
 * the monitor from becoming the jank it is trying to measure.
 */
@Composable
fun FrameStatsOverlay(modifier: Modifier = Modifier) {
    val colors = herb
    var stats by remember { mutableStateOf(FrameStats(budgetMs = 1000f / 120f)) }

    DisposableEffect(Unit) {
        val choreographer = Choreographer.getInstance()
        var lastFrameNs = 0L
        var frames = 0
        var jank = 0
        var worst = 0f
        var windowStart = SystemClock.uptimeMillis()
        var firstFrameNs = 0L

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (firstFrameNs == 0L) {
                    firstFrameNs = frameTimeNanos
                    lastFrameNs = frameTimeNanos
                } else {
                    val deltaMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
                    lastFrameNs = frameTimeNanos
                    // A janky frame misses its deadline by more than half a budget.
                    val budget = 1000f / 120f
                    if (deltaMs > budget * 1.5f) jank++
                    worst = max(worst, deltaMs)
                    frames++
                }
                val now = SystemClock.uptimeMillis()
                val elapsed = now - windowStart
                if (elapsed >= 500L) {
                    val elapsedFrameNs = frameTimeNanos - firstFrameNs
                    val measuredFps = if (elapsedFrameNs > 0) {
                        (frames * 1_000_000_000.0 / elapsedFrameNs).toInt()
                    } else 0
                    stats = FrameStats(
                        fps = measuredFps,
                        jankFrames = jank,
                        worstMs = worst,
                        budgetMs = 1000f / 120f,
                    )
                    frames = 0
                    jank = 0
                    worst = 0f
                    windowStart = now
                    firstFrameNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose {
            choreographer.removeFrameCallback(callback)
        }
    }

    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.foreground.copy(alpha = 0.82f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${stats.fps} fps · ${stats.jankFrames} jank · ${"%.1f".format(stats.worstMs)} ms",
            style = MaterialTheme.typography.labelSmall,
            color = colors.background,
        )
    }
}

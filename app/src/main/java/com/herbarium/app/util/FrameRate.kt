package com.herbarium.app.util

import android.app.Activity
import android.content.Context
import android.os.Build
import android.view.Display
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Display refresh-rate helpers.
 *
 * Strategy for 120Hz+:
 * 1. At startup pin the window to the highest-refresh display mode (the only way to force
 *    some panels out of their 60Hz default), keeping the highest resolution among equals.
 * 2. While a celebration / physics animation is on screen, request the maximum frame rate
 *    from the window's surface via View.setRequestedFrameRate (API 30+). This is the public
 *    surface-level equivalent of Surface.setFrameRate(frameRate, FRAME_RATE_COMPATIBILITY_FIXED_SOURCE),
 *    and on API 31+ the platform promotes it to FrameRateCategory.HIGH internally.
 * 3. Everything degrades silently to 60Hz panels (we simply use the max mode available).
 */
object FrameRate {

    fun maxRefreshRate(context: Context): Float {
        val display = displayOf(context) ?: return 60f
        return display.supportedModes.maxOfOrNull { it.refreshRate } ?: display.refreshRate
    }

    @Suppress("DEPRECATION")
    private fun displayOf(context: Context): Display? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display
        } else {
            @Suppress("DEPRECATION")
            (context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay
        }
    }.getOrNull()

    /** Pins the window to the fastest supported display mode. Call before setContent. */
    fun applyMaxDisplayMode(activity: Activity) {
        val display = displayOf(activity) ?: return
        val modes = runCatching { display.supportedModes }.getOrNull().orEmpty()
        if (modes.isEmpty()) return
        val best = modes
            .filter { it.refreshRate > 0f }
            .maxWithOrNull(
                compareBy<Display.Mode> { it.refreshRate }
                    .thenBy { it.physicalWidth.toLong() * it.physicalHeight }
            ) ?: return

        runCatching {
            val attrs = activity.window.attributes
            attrs.preferredDisplayModeId = best.modeId
            attrs.preferredRefreshRate = best.refreshRate
            activity.window.attributes = attrs
        }
    }
}

/**
 * Requests the maximum supported frame rate while [active]. The request is dropped as soon as
 * the animation finishes so the panel can fall back to its low-power refresh rate.
 * Reading nothing from composition: this only talks to the view system.
 */
@Composable
fun HighFrameRateWhile(active: Boolean, maxRefreshRate: Float) {
    val view = LocalView.current
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    DisposableEffect(active, view) {
        if (active) runCatching { view.setRequestedFrameRate(maxRefreshRate) }
        onDispose {
            runCatching { view.setRequestedFrameRate(0f) }
        }
    }
}

/** Convenience for non-composable call sites (e.g. celebration start). */
fun requestFrameRate(view: View, rate: Float) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { view.setRequestedFrameRate(rate) }
    }
}

@Composable
fun rememberMaxRefreshRate(): Float {
    val context = LocalView.current.context
    return remember(context) { FrameRate.maxRefreshRate(context) }
}

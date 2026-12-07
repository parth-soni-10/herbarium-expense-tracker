package com.herbarium.macrobenchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TARGET = "com.herbarium.app"

/**
 * Scrolls the home feed repeatedly. Read the FrameTimingMetric output as:
 *   jank% = frames whose frameOverrunMs > 0 / total frames
 * Target: under 1% at the display's max refresh rate.
 */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun homeScroll() = rule.measureRepeated(
        packageName = TARGET,
        metrics = listOf(FrameTimingMetric()),
        iterations = 6,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.Partial(
            baselineProfileMode = BaselineProfileMode.Require,
        ),
        setupBlock = {
            pressHome()
            startActivityAndWait()
            Thread.sleep(800)
        },
    ) {
        val list = device.findObject(By.res("home_list")) ?: return@measureRepeated
        repeat(4) {
            list.fling(Direction.DOWN)
            Thread.sleep(350)
        }
        repeat(4) {
            list.fling(Direction.UP)
            Thread.sleep(350)
        }
    }
}

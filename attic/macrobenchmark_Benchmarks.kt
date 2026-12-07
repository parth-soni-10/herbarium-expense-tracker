package com.herbarium.macrobenchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkRule
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.measureRepeated
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold-start and frame-timing benchmarks.
 *
 * Run on a device:
 *   ./gradlew :macrobenchmark:connectedBenchmarkAndroidTest
 *
 * For 120Hz jank, run on a device that reports 120Hz and read the frameOverrunMs
 * percentiles: every overrun is a missed 8.3ms deadline.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartup() = rule.measureRepeated(
        packageName = "com.herbarium.app",
        metrics = listOf(StartupTimingMetric(), FrameTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.COLD,
        compilationMode = CompilationMode.Partial(),
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
        device.wait(Until.hasObject(By.desc("Add an expense")), 6_000)
        device.waitForIdle()
    }

    @Test
    fun coldStartupNoCompilationWarmup() = rule.measureRepeated(
        packageName = "com.herbarium.app",
        metrics = listOf(StartupTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.COLD,
        compilationMode = CompilationMode.None(),
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
        device.wait(Until.hasObject(By.desc("Add an expense")), 6_000)
    }
}

@RunWith(AndroidJUnit4::class)
class JankBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollHomeAndTabs() = rule.measureRepeated(
        packageName = "com.herbarium.app",
        metrics = listOf(FrameTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.Partial(),
        setupBlock = {
            startActivityAndWait()
            device.wait(Until.hasObject(By.desc("Add an expense")), 6_000)
            device.waitForIdle()
        },
    ) {
        repeat(3) {
            device.findObject(By.scrollable(true))?.fling(Direction.DOWN)
            device.waitForIdle()
        }
        device.findObject(By.desc("Ledger"))?.click()
        device.waitForIdle()
        repeat(3) {
            device.findObject(By.scrollable(true))?.fling(Direction.DOWN)
            device.waitForIdle()
        }
        device.findObject(By.desc("Rewards"))?.click()
        device.waitForIdle()
        repeat(2) {
            device.findObject(By.scrollable(true))?.fling(Direction.DOWN)
            device.waitForIdle()
        }
        device.findObject(By.desc("Home"))?.click()
        device.waitForIdle()
    }

    @Test
    fun openAddSheetAndNavigate() = rule.measureRepeated(
        packageName = "com.herbarium.app",
        metrics = listOf(FrameTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.Partial(),
        setupBlock = {
            startActivityAndWait()
            device.wait(Until.hasObject(By.desc("Add an expense")), 6_000)
        },
    ) {
        repeat(3) {
            device.findObject(By.desc("Add an expense"))?.click()
            device.waitForIdle()
            device.pressBack()
            device.waitForIdle()
        }
    }
}

package com.herbarium.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the baseline + startup profile by walking the real app:
 * cold start, quick-add, ledger scroll, rewards gallery and settings.
 *
 * Run on a device/emulator with:
 *   ./gradlew :app:generateBaselineProfile
 *
 * Uses explicit swipes instead of fling objects so an in-flight animation can never hand
 * UIAutomator a stale node.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = "com.herbarium.app",
        includeInStartupProfile = true,
    ) {
        val width = device.displayWidth
        val height = device.displayHeight

        fun settle() {
            device.waitForIdle()
            Thread.sleep(450)
        }

        fun tap(description: String) {
            repeat(3) {
                val found = runCatching {
                    device.wait(Until.findObject(By.desc(description)), 4_000)
                }.getOrNull()
                if (found != null) {
                    val clicked = runCatching { found.click() }.isSuccess
                    if (clicked) {
                        settle()
                        return
                    }
                }
                Thread.sleep(350)
            }
        }

        fun tapText(label: String) {
            repeat(3) {
                val found = runCatching {
                    device.wait(Until.findObject(By.text(label)), 4_000)
                }.getOrNull()
                if (found != null) {
                    val clicked = runCatching { found.click() }.isSuccess
                    if (clicked) {
                        settle()
                        return
                    }
                }
                Thread.sleep(350)
            }
        }

        fun scrollDown(times: Int = 1) {
            repeat(times) {
                device.swipe(
                    width / 2,
                    (height * 0.78f).toInt(),
                    width / 2,
                    (height * 0.28f).toInt(),
                    18,
                )
                settle()
            }
        }

        pressHome()
        startActivityAndWait()
        device.wait(Until.hasObject(By.desc("Add an expense")), 10_000)
        settle()

        // Quick-add: open, scroll the keypad area, back.
        tap("Add an expense")
        scrollDown(2)
        device.pressBack()
        settle()

        // Ledger + search + filters.
        tap("Ledger")
        scrollDown(3)

        // Rewards cabinet + gallery.
        tap("Rewards")
        scrollDown(2)

        // Settings.
        tap("Settings")
        scrollDown(2)
        tapText("Accounts & gift cards")
        scrollDown(1)
        device.pressBack()
        settle()
        tapText("Recurring payments")
        scrollDown(1)
        device.pressBack()
        settle()

        // Home, one more scroll for the chart cards.
        tap("Home")
        scrollDown(2)
    }
}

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
 * cold start, quick-add, empty ledger and cabinet, sample data, reward claims, gallery
 * and settings.
 *
 * Run on a device/emulator with:
 *   ./gradlew :app:generateReleaseBaselineProfile
 *
 * The walk clears the app data first, so every run starts on a fresh ledger: empty screens
 * come first, then "Pour in sample herbs" gives the cabinet badges to claim.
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

        fun tapText(label: String): Boolean {
            repeat(3) {
                val found = runCatching {
                    device.wait(Until.findObject(By.text(label)), 4_000)
                }.getOrNull()
                if (found != null) {
                    val clicked = runCatching { found.click() }.isSuccess
                    if (clicked) {
                        settle()
                        return true
                    }
                }
                Thread.sleep(350)
            }
            return false
        }

        fun findText(label: String) = runCatching { device.findObject(By.text(label)) }.getOrNull()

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

        fun scrollUp(times: Int = 1) {
            repeat(times) {
                device.swipe(
                    width / 2,
                    (height * 0.28f).toInt(),
                    width / 2,
                    (height * 0.78f).toInt(),
                    18,
                )
                settle()
            }
        }

        /** Taps a row that may sit below the fold, scrolling until it shows. */
        fun tapDownTo(label: String, maxScrolls: Int = 6): Boolean {
            repeat(maxScrolls + 1) { step ->
                val found = findText(label)
                if (found != null && runCatching { found.click() }.isSuccess) {
                    settle()
                    return true
                }
                if (step < maxScrolls) scrollDown(1)
            }
            return false
        }

        /** Claims the first claimable reward card on screen, scrolling to look for one. */
        fun claimOneReward(): Boolean {
            repeat(5) {
                val claim = findText("Claim")
                if (claim != null && runCatching { claim.click() }.isSuccess) {
                    settle()
                    return true
                }
                scrollDown(1)
            }
            return false
        }

        /** Taps a button by text prefix, climbing up the list until it shows. */
        fun tapUpToStartsWith(prefix: String, maxScrolls: Int = 6): Boolean {
            for (step in 0..maxScrolls) {
                val found = runCatching { device.findObject(By.textStartsWith(prefix)) }.getOrNull()
                if (found != null && runCatching { found.click() }.isSuccess) {
                    settle()
                    return true
                }
                if (step < maxScrolls) scrollUp(1)
            }
            return false
        }

        // A stale ledger on this device would leave the cabinet with nothing to claim.
        device.executeShellCommand("pm clear $packageName")
        Thread.sleep(800)

        pressHome()
        startActivityAndWait()
        device.wait(Until.hasObject(By.desc("Add an expense")), 10_000)
        settle()

        // Quick-add: open, scroll the keypad area, back.
        tap("Add an expense")
        scrollDown(2)
        device.pressBack()
        settle()

        // Empty ledger and empty cabinet first, so the fresh-install screens get profiled.
        tap("Ledger")
        scrollDown(3)
        tap("Rewards")
        scrollDown(2)

        // Pour in sample herbs, so the ledger, badges and rewards have something to show.
        tap("Settings")
        if (tapDownTo("Pour in sample herbs", maxScrolls = 8)) {
            Thread.sleep(1_200)
            settle()
        }
        tap("Home")
        settle()

        // Rewards: claim one claimable reward from its card, then the rest with Claim all.
        tap("Rewards")
        claimOneReward()
        if (!tapUpToStartsWith("Claim all")) {
            tapUpToStartsWith("Claim 1 reward", maxScrolls = 2)
        }
        Thread.sleep(900)
        settle()
        scrollDown(2)

        // Settings, including the name dialog at the top of the list. The list can remember
        // the spot left by the seeding step, so climb back to the top first.
        tap("Settings")
        scrollUp(8)
        if (tapText("Your name")) {
            settle()
            device.pressBack()
            settle()
        }
        if (tapDownTo("Accounts & gift cards")) {
            scrollDown(1)
            device.pressBack()
            settle()
        }
        if (tapDownTo("Recurring payments")) {
            scrollDown(1)
            device.pressBack()
            settle()
        }

        // Home, then the medicine jars page and the drawer rows.
        tap("Home")
        scrollDown(2)
        tapText("Tend them")
        scrollDown(1)
        device.pressBack()
        settle()
    }
}

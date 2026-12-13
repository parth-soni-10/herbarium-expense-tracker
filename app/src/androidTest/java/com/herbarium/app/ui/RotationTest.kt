package com.herbarium.app.ui

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.EXTRA_OPEN
import com.herbarium.app.MainActivity
import com.herbarium.app.OpenTarget
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A turn of the phone must not lose a half-typed entry or restart the app.
 * Run on a clean install so a developer PIN cannot intercept the launch.
 */
@RunWith(AndroidJUnit4::class)
class RotationTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun aTypedAmountSurvivesATurn() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(EXTRA_OPEN, OpenTarget.ADD.route)

        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            waitForText("HOW MUCH?")
            compose.onNodeWithText("1").performClick()
            compose.onNodeWithText("2").performClick()
            compose.onNodeWithText("3").performClick()
            compose.onNodeWithText("123").assertExists()

            lateinit var before: MainActivity
            scenario.onActivity { before = it }
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            awaitOrientation(scenario, Configuration.ORIENTATION_LANDSCAPE)

            compose.waitForIdle()
            compose.onNodeWithText("123").assertExists()

            var after: MainActivity? = null
            scenario.onActivity { after = it }
            assertSame("The phone turned and the app restarted", before, after)
            assertFalse("The app was closing after the turn", before.isFinishing)

            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            awaitOrientation(scenario, Configuration.ORIENTATION_PORTRAIT)
            compose.waitForIdle()
            compose.onNodeWithText("123").assertExists()
        }
    }

    private fun waitForText(text: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun awaitOrientation(scenario: ActivityScenario<MainActivity>, wanted: Int) {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            var current = Configuration.ORIENTATION_UNDEFINED
            scenario.onActivity { current = it.resources.configuration.orientation }
            if (current == wanted) return
            Thread.sleep(100)
        }
        fail("The screen did not turn within 15 seconds.")
    }
}

package com.herbarium.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.EXTRA_OPEN
import com.herbarium.app.MainActivity
import com.herbarium.app.OpenTarget
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Back must always leave a screen that a notification opened. Run on a clean install,
 * because a developer PIN would intercept the launch.
 */
@RunWith(AndroidJUnit4::class)
class NotificationBackTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private fun appIntent(target: OpenTarget? = null): Intent =
        Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply { if (target != null) putExtra(EXTRA_OPEN, target.route) }

    private fun waitForText(text: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun pressBack(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
    }

    /** Delivers the notification tap the way Android does: the running activity gets it. */
    private fun openFromNotification(target: OpenTarget) {
        ApplicationProvider.getApplicationContext<Context>().startActivity(appIntent(target))
    }

    @Test
    fun coldStartInboxGoesBackHome() {
        ActivityScenario.launch<MainActivity>(appIntent(OpenTarget.INBOX)).use { scenario ->
            waitForText("Lantern notes")
            pressBack(scenario)
            waitForText("Quick log")
        }
    }

    @Test
    fun coldStartBillGoesBackHome() {
        ActivityScenario.launch<MainActivity>(appIntent(OpenTarget.RECURRING)).use { scenario ->
            waitForText("Recurring payments")
            pressBack(scenario)
            waitForText("Quick log")
        }
    }

    @Test
    fun alreadyOpenReturnsToThePreviousScreen() {
        ActivityScenario.launch<MainActivity>(appIntent()).use { scenario ->
            waitForText("Quick log")

            openFromNotification(OpenTarget.INBOX)
            waitForText("Lantern notes")

            openFromNotification(OpenTarget.RECURRING)
            waitForText("Recurring payments")

            pressBack(scenario)
            waitForText("Lantern notes")

            pressBack(scenario)
            waitForText("Quick log")
        }
    }
}

package com.herbarium.app.ui

import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Home and the Medicine jars page must show the same budget total, and Monthly must name
 * the calendar month instead of the paced sentence. Run on a clean install so the default
 * drawers and the default Monthly setting are in place.
 */
@RunWith(AndroidJUnit4::class)
class HomeBudgetTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private fun launchHome(): ActivityScenario<MainActivity> {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return ActivityScenario.launch(intent)
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun homeAndBudgetShowTheSameBudgetTotal() {
        // The default drawers add up to 2,850,000 minor units: ₹28,500.00.
        launchHome().use {
            waitForText("Quick log")
            waitForText("₹28,500.00", substring = true)
            compose.onNodeWithText("/ ₹28,500.00", substring = true)
                .performScrollTo()
                .assertExists()
                .performClick()

            waitForText("The drawers")
            compose.onNodeWithText("of ₹28,500.00 across 8 drawers").assertExists()
        }
    }

    @Test
    fun monthlyModeDoesNotShowThePacedSentence() {
        launchHome().use {
            waitForText("Quick log")
            waitForText("A calendar month")
            val paced = compose
                .onAllNodesWithText("A paced window, not a calendar month")
                .fetchSemanticsNodes()
            assertTrue("Monthly must not show the paced sentence", paced.isEmpty())
        }
    }
}

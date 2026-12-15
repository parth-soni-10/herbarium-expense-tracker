package com.herbarium.app.ui

import android.content.Intent
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Money screen has two actions in its top bar. On a phone the heading keeps its
 * width and the actions sit under it, so the title and subtitle are not cut off.
 */
@RunWith(AndroidJUnit4::class)
class AccountsHeaderTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun theMoneyHeadingIsNotSqueezedByItsTwoActions() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .setAction("com.herbarium.app.ACCOUNTS")

        ActivityScenario.launch<MainActivity>(intent).use {
            compose.waitUntil(15_000) {
                compose.onAllNodesWithText("Money & gift cards").fetchSemanticsNodes().isNotEmpty()
            }
            val title = compose.onNodeWithText("Money & gift cards").getUnclippedBoundsInRoot()
            val newButton = compose.onNodeWithText("New").getUnclippedBoundsInRoot()
            assertTrue(
                "The actions must sit under the heading on a phone",
                newButton.top >= title.bottom,
            )
            compose.onNodeWithText("AIB, cards, cash and every loaded gift card").assertExists()
        }
    }
}

package com.herbarium.app.ui

import android.content.Intent
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.EXTRA_OPEN
import com.herbarium.app.MainActivity
import com.herbarium.app.OpenTarget
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The primary button on the Add entry screen must sit above the system navigation bar,
 * with both gesture and 3-button navigation.
 */
@RunWith(AndroidJUnit4::class)
class AddScreenInsetsTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun theSaveButtonClearsTheNavigationBar() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(EXTRA_OPEN, OpenTarget.ADD.route)

        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            compose.waitUntil(15_000) {
                compose.onAllNodesWithText("Enter an amount").fetchSemanticsNodes().isNotEmpty()
            }
            val root = compose.onRoot().getUnclippedBoundsInRoot()
            val button = compose.onNodeWithText("Enter an amount").getUnclippedBoundsInRoot()
            var navigationBarBottomPx = 0
            scenario.onActivity { activity ->
                val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
                navigationBarBottomPx = insets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
            }
            val navigationBarBottomDp = with(compose.density) { navigationBarBottomPx.toDp() }
            assertTrue(
                "The save button must sit above the navigation bar " +
                    "(button bottom=${button.bottom}, root bottom=${root.bottom}, navigation bar=${navigationBarBottomDp})",
                button.bottom <= root.bottom - navigationBarBottomDp,
            )
        }
    }
}

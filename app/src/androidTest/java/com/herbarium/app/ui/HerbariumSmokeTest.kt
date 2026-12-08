package com.herbarium.app.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A small device smoke test. It launches the real activity, waits for the home
 * shelf and checks that the Scribble route opens. Run it on a clean install so
 * a developer PIN cannot intercept the launch.
 */
@RunWith(AndroidJUnit4::class)
class HerbariumSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeRendersAndScribbleOpens() {
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(3_000)
        rule.onNodeWithText("Quick log").assertExists()

        rule.onNodeWithText("Scribble it").performClick()
        rule.mainClock.advanceTimeBy(1_500)
        rule.onNodeWithText("Scribble an entry").assertExists()
        rule.onNodeWithText("What I heard").assertExists()
    }
}

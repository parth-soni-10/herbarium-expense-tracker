package com.herbarium.app.ui.common

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomBarInsetsTest {

    @Test
    fun contentPaddingAddsTheNavigationBarToTheFloatingBarHeight() {
        assertEquals(122.dp, floatingBarContentPadding(0.dp))
        assertEquals(146.dp, floatingBarContentPadding(24.dp))
        assertEquals(170.dp, floatingBarContentPadding(48.dp))
    }

    @Test
    fun contentClearsTheWholeFloatingBarFootprint() {
        listOf(0.dp, 24.dp, 48.dp, 96.dp).forEach { inset ->
            assertTrue(
                "Content must end above the bar at inset $inset",
                floatingBarContentPadding(inset) > floatingBarFootprint(inset),
            )
        }
    }
}

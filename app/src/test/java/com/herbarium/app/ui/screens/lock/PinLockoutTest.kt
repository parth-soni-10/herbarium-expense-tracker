package com.herbarium.app.ui.screens.lock

import org.junit.Assert.assertEquals
import org.junit.Test

class PinLockoutTest {

    @Test
    fun theFirstFourWrongPinsHaveNoWait() {
        assertEquals(0L, pinLockoutMillis(0))
        assertEquals(0L, pinLockoutMillis(1))
        assertEquals(0L, pinLockoutMillis(4))
    }

    @Test
    fun theWaitGrowsAndStopsAtFiveMinutes() {
        assertEquals(30_000L, pinLockoutMillis(5))
        assertEquals(60_000L, pinLockoutMillis(6))
        assertEquals(120_000L, pinLockoutMillis(7))
        assertEquals(240_000L, pinLockoutMillis(8))
        assertEquals(300_000L, pinLockoutMillis(9))
        assertEquals(300_000L, pinLockoutMillis(20))
    }
}

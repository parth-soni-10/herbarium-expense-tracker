package com.herbarium.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Every notification the app posts stores an [OpenTarget] route in [EXTRA_OPEN].
 * The app must open the matching screen for each one.
 */
class OpenTargetTest {

    @Test
    fun dailyAndTestRemindersOpenTheInbox() {
        assertEquals(OpenTarget.INBOX, OpenTarget.fromExtra("inbox"))
    }

    @Test
    fun billReminderOpensRecurring() {
        assertEquals(OpenTarget.RECURRING, OpenTarget.fromExtra("recurring"))
    }

    @Test
    fun eachNotificationRouteRoundTrips() {
        listOf(OpenTarget.INBOX, OpenTarget.RECURRING).forEach { target ->
            assertEquals(target, OpenTarget.fromExtra(target.route))
        }
    }

    @Test
    fun unknownOrMissingExtraOpensNothing() {
        assertNull(OpenTarget.fromExtra(null))
        assertNull(OpenTarget.fromExtra(""))
        assertNull(OpenTarget.fromExtra("home"))
        assertNull(OpenTarget.fromExtra("recuring"))
    }
}

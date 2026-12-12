package com.herbarium.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomChallengesTest {

    private fun capChallenge(endEpoch: Long = 200L, targetMinor: Long = 50_000L) = CustomChallenge(
        id = 1L,
        title = "No takeaway",
        description = "Stay under a cap",
        emoji = "🎯",
        kind = CustomChallengeKind.CATEGORY_CAP,
        goal = 1,
        categoryId = 1L,
        targetMinor = targetMinor,
        startEpoch = 100L,
        endEpoch = endEpoch,
        reward = 100,
        createdAt = 0L,
    )

    private fun expense(amountMinor: Long, epochDay: Long, categoryId: Long = 1L) = Expense(
        id = 1L,
        amountMinor = amountMinor,
        categoryId = categoryId,
        note = "",
        epochDay = epochDay,
        createdAt = 0L,
    )

    @Test
    fun aCapCannotBeClaimedBeforeTheWindowEnds() {
        val progress = CustomChallenges.progress(
            challenge = capChallenge(endEpoch = 200L),
            expenses = listOf(expense(10_000L, 120L)),
            today = 150L,
            claims = emptySet(),
        )
        assertEquals(0, progress.progress)
        assertFalse(progress.claimable)
    }

    @Test
    fun aCapPaysOnceTheWindowClosedUnderTheLimit() {
        val progress = CustomChallenges.progress(
            challenge = capChallenge(endEpoch = 200L),
            expenses = listOf(expense(40_000L, 120L), expense(5_000L, 190L)),
            today = 200L,
            claims = emptySet(),
        )
        assertEquals(1, progress.progress)
        assertTrue(progress.claimable)
    }

    @Test
    fun aCapStaysUnmetWhenTheLimitWasBroken() {
        val progress = CustomChallenges.progress(
            challenge = capChallenge(endEpoch = 200L),
            expenses = listOf(expense(60_000L, 120L)),
            today = 205L,
            claims = emptySet(),
        )
        assertEquals(0, progress.progress)
        assertFalse(progress.claimable)
    }

    @Test
    fun incomeDoesNotCountAgainstTheCap() {
        val progress = CustomChallenges.progress(
            challenge = capChallenge(endEpoch = 200L),
            expenses = listOf(
                expense(10_000L, 120L),
                expense(90_000L, 130L).copy(isIncome = true),
            ),
            today = 200L,
            claims = emptySet(),
        )
        assertEquals(1, progress.progress)
    }

    @Test
    fun aClaimedCapIsNoLongerClaimable() {
        val progress = CustomChallenges.progress(
            challenge = capChallenge(endEpoch = 200L),
            expenses = emptyList(),
            today = 200L,
            claims = setOf("custom-1"),
        )
        assertTrue(progress.complete)
        assertFalse(progress.claimable)
    }
}

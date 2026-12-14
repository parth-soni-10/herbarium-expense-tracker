package com.herbarium.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SpendRangeTest {

    /** Ten days, one of them income, so a total can drop it. */
    private val expenses = (0 until 10).map { index ->
        Expense(
            id = index + 1L,
            amountMinor = (index + 1) * 1_000L,
            categoryId = if (index % 2 == 0) 1L else 2L,
            note = "",
            epochDay = index.toLong(),
            createdAt = 0L,
            isIncome = index == 4,
        )
    }

    private fun reference(start: Long, endExclusive: Long): Long =
        expenses
            .filter { !it.isIncome && it.epochDay in start until endExclusive }
            .sumOf { it.amountMinor }

    @Test
    fun everySumInTheAppGivesTheOldTotalForEveryRange() {
        for (start in 0L..10L) {
            for (end in start..11L) {
                val expected = reference(start, end)
                val label = "range [$start, $end)"
                assertEquals(label, expected, SpendRange.nonIncomeTotal(expenses, start, end))
                assertEquals(label, expected, Insights.spentInRange(expenses, start, end))
                assertEquals(label, expected, SpendRange.nonIncomeByCategory(expenses, start, end).values.sum())
                assertEquals(
                    label,
                    expected,
                    Planning.spentInWindow(
                        expenses,
                        PeriodWindow(start, end, "test", (end - start).toInt()),
                    ),
                )
            }
        }
    }

    @Test
    fun incomeNeverCounts() {
        assertEquals(0L, SpendRange.nonIncomeTotal(expenses, 4L, 5L))
        // Day 3 is 4,000 and day 4 is income, so only 4,000 counts.
        assertEquals(4_000L, SpendRange.nonIncomeTotal(expenses, 3L, 5L))
    }

    @Test
    fun theEndDayIsNotInsideTheRange() {
        assertEquals(1_000L, SpendRange.nonIncomeTotal(expenses, 0L, 1L))
        assertEquals(6_000L, SpendRange.nonIncomeTotal(expenses, 0L, 3L))
    }
}

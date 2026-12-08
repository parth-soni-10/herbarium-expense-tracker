package com.herbarium.app.domain

import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickEntryParserTest {

    private val categories = listOf(
        Category(1, "Food", "🍲", 0, 900_000, 0, false),
        Category(2, "Bills", "💡", 3, 450_000, 3, false),
    )

    private val accounts = listOf(
        Account(1, "AIB", AccountKind.BANK, 0, "", 0),
        Account(2, "Revolut", AccountKind.BANK, 0, "", 1),
    )

    @Test
    fun parsesAmountCategoryAndAccount() {
        val parsed = QuickEntryParser.parse(
            input = "lidl groceries 4.47 revolut",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertEquals(447L, parsed.amountMinor)
        assertEquals(1L, parsed.categoryId)
        assertEquals(2L, parsed.accountId)
        assertEquals(20_000L, parsed.epochDay)
        assertEquals(null, parsed.error)
    }

    @Test
    fun parsesSalaryAsIncome() {
        val parsed = QuickEntryParser.parse(
            input = "salary 3200 aib",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertEquals(320_000L, parsed.amountMinor)
        assertTrue(parsed.isIncome)
        assertEquals(1L, parsed.accountId)
    }

    @Test
    fun acceptsCommaDecimalAndYesterday() {
        val parsed = QuickEntryParser.parse(
            input = "coffee 4,47 revolut yesterday",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertEquals(447L, parsed.amountMinor)
        assertEquals(19_999L, parsed.epochDay)
    }

    @Test
    fun reportsMissingAmount() {
        val parsed = QuickEntryParser.parse(
            input = "just a thought",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertNotNull(parsed.error)
        assertEquals(0L, parsed.amountMinor)
    }

    @Test
    fun monthlyWindowPacesTheBudget() {
        val today = Dates.todayEpochDay()
        val window = Planning.window(today, BudgetPeriod.MONTHLY, 1)
        assertTrue(window.days in 28..31)
        assertTrue(window.daysLeft >= 1)
        val safe = Planning.safeToSpend(31_000L, PeriodWindow(today - 1, today + 31, "test", 31))
        assertEquals(1_000L, safe)
    }

    @Test
    fun payCycleStartsOnPayday() {
        val today = Dates.daysFromCivil(2026, 3, 20)
        val window = Planning.window(today, BudgetPeriod.PAY_CYCLE, 25)
        assertEquals(Dates.daysFromCivil(2026, 3, 25), window.endEpoch)
        assertEquals(Dates.daysFromCivil(2026, 2, 25), window.startEpoch)
    }
}

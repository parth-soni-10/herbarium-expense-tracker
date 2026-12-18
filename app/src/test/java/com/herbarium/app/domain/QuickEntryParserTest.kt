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
        Category(3, "Fun", "🎟️", 5, 0, 5, false),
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
    fun parsesCommaThousandsBeforeDecimal() {
        val grouped = QuickEntryParser.parse(
            input = "lidl 1,234.56",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertEquals(123_456L, grouped.amountMinor)
        assertEquals(null, grouped.error)

        val whole = QuickEntryParser.parse(
            input = "rent 12,345",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertEquals(1_234_500L, whole.amountMinor)
    }

    @Test
    fun aliasesMatchWholeWordsOnly() {
        // "refund" contains "fun" as letters, but it is not the Fun drawer.
        val refund = QuickEntryParser.parse(
            input = "refund 12.50",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertTrue(refund.isIncome)
        assertEquals(null, refund.categoryId)

        val funEntry = QuickEntryParser.parse(
            input = "fun 12.50",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertEquals(3L, funEntry.categoryId)
    }

    @Test
    fun stripsMatchedTokensByWordBoundary() {
        val parsed = QuickEntryParser.parse(
            input = "maib 10 aib",
            categories = categories,
            accounts = accounts,
            currency = Currency.EUR,
            today = 20_000L,
        )
        assertEquals(1L, parsed.accountId)
        assertEquals("Maib", parsed.note)
    }

    @Test
    fun zeroDecimalCurrencyRejectsCents() {
        val bad = QuickEntryParser.parse(
            input = "tea 500.50",
            categories = categories,
            accounts = accounts,
            currency = Currency.JPY,
            today = 20_000L,
        )
        assertNotNull(bad.error)
        assertEquals(0L, bad.amountMinor)

        val good = QuickEntryParser.parse(
            input = "tea 500",
            categories = categories,
            accounts = accounts,
            currency = Currency.JPY,
            today = 20_000L,
        )
        assertEquals(50_000L, good.amountMinor)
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

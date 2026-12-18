package com.herbarium.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    @Test
    fun formatGroupsThousandsAndKeepsTwoDecimals() {
        assertEquals("₹1,234.56", Money.format(123_456, Currency.INR))
        assertEquals("₹0.05", Money.format(5, Currency.INR))
        assertEquals("₹1,000.00", Money.format(100_000, Currency.INR))
    }

    @Test
    fun formatKeepsTheSignOutsideTheSymbol() {
        assertEquals("-₹12.00", Money.format(-1_200, Currency.INR))
        assertEquals("-1,234.56", Money.format(-123_456, Currency.INR, showSymbol = false))
    }

    @Test
    fun formatSurvivesTheSmallestLong() {
        assertEquals("₹0.00", Money.format(Long.MIN_VALUE, Currency.INR))
        assertEquals("₹0.00", Money.formatShort(Long.MIN_VALUE, Currency.INR))
    }

    @Test
    fun yenUsesCentsInternallySoTheKeypadAndTheLedgerAgree() {
        // Typing 500 stores 50_000 cents, and every screen shows 500 yen.
        assertEquals(50_000L, Money.parseToMinor("500"))
        assertEquals("¥500", Money.format(50_000, Currency.JPY))
        assertEquals("500", Money.centsToInput(50_000))
        assertEquals("¥500", Money.formatShort(50_000, Currency.JPY))
    }

    @Test
    fun zeroDecimalCurrencyRejectsFractionalInput() {
        assertEquals(null, Money.parseToMinor("500.50", Currency.JPY))
        assertEquals(null, Money.parseToMinor("500.00", Currency.JPY))
        assertEquals(50_000L, Money.parseToMinor("500", Currency.JPY))
        assertEquals("500", Money.sanitizeAmount("500.50", currency = Currency.JPY))
        assertEquals("500", Money.keypadAmount("500", ".", currency = Currency.JPY))
        assertEquals("5005", Money.keypadAmount("500", "5", currency = Currency.JPY))
    }

    @Test
    fun formatShortSwitchesUnitAtTheRightBoundary() {
        assertEquals("₹999.99", Money.formatShort(99_999, Currency.INR))
        assertEquals("₹1k", Money.formatShort(100_000, Currency.INR))
        assertEquals("₹1.2k", Money.formatShort(123_456, Currency.INR))
        assertEquals("₹999.9k", Money.formatShort(99_999_900, Currency.INR))
        // Ten lakh used to print as "₹1.0k".
        assertEquals("₹1m", Money.formatShort(100_000_000, Currency.INR))
        assertEquals("₹1.2m", Money.formatShort(123_400_000, Currency.INR))
    }

    @Test
    fun parseToMinorAcceptsSeparatorsAndRoundsHalfUp() {
        assertEquals(123_456L, Money.parseToMinor("1,234.56"))
        assertEquals(1_235L, Money.parseToMinor("12.345"))
        assertEquals(1_200L, Money.parseToMinor(" 12.00 "))
        assertEquals(null, Money.parseToMinor(""))
        assertEquals(null, Money.parseToMinor("abc"))
    }

    @Test
    fun sanitizeAmountRejectsLettersAndExtraDots() {
        assertEquals("123.45", Money.sanitizeAmount("12a3.4b5"))
        assertEquals("1.23", Money.sanitizeAmount("1.2.3"))
        assertEquals("", Money.sanitizeAmount("abc"))
        assertEquals("0.", Money.sanitizeAmount("."))
        assertEquals("", Money.sanitizeAmount(""))
    }

    @Test
    fun sanitizeAmountCapsTheLength() {
        assertEquals("123456789", Money.sanitizeAmount("1234567890123"))
        assertEquals("123456789.99", Money.sanitizeAmount("1234567890.999"))
    }

    @Test
    fun theKeypadAndTheSplitFieldAcceptTheSameText() {
        val inputs = listOf("12", "12.345", "1.2.3", "abc", "0.", "9.999", "1234567890.999", " 4.50 ")
        for (input in inputs) {
            var typed = ""
            for (key in input) typed = Money.keypadAmount(typed, key.toString())
            assertEquals(input, Money.sanitizeAmount(input), typed)
        }
        assertEquals("12.3", Money.keypadAmount("12.34", "⌫"))
        assertEquals("0.", Money.keypadAmount("", "."))
        assertEquals("5", Money.keypadAmount("0", "5"))
    }

    @Test
    fun plainHasNoGroupingSoCsvRowsKeepFiveColumns() {
        assertEquals("1234.56", Money.plain(123_456, Currency.INR))
        assertEquals("-1234.56", Money.plain(-123_456, Currency.INR))
        assertEquals("500", Money.plain(50_000, Currency.JPY))
        assertEquals(false, Money.plain(1_000_000, Currency.INR).contains(','))
    }
}

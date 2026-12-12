package com.herbarium.app.data.repo

import com.herbarium.app.util.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    private val exporter = CsvExporter()

    @Test
    fun largeAmountsKeepTheFiveColumnShape() {
        val line = exporter.line("2026-12-12", "Food", 123_456, Currency.INR, "Lunch")
        assertEquals("2026-12-12,Food,1234.56,INR,Lunch", line)
        assertEquals(5, line.split(',').size)
    }

    @Test
    fun notesWithCommasQuotesAndNewlinesAreQuoted() {
        assertEquals("\"tea, milk\"", exporter.escape("tea, milk"))
        assertEquals("\"say \"\"hi\"\"\"", exporter.escape("say \"hi\""))
        assertEquals("\"a\nb\"", exporter.escape("a\nb"))
        assertEquals("plain", exporter.escape("plain"))
        assertEquals("", exporter.escape(""))
    }

    @Test
    fun aQuotedNoteCannotBreakTheRow() {
        val line = exporter.line("2026-12-12", "Food", 500, Currency.INR, "buns, tea")
        assertTrue(line.endsWith(",\"buns, tea\""))
    }

    @Test
    fun zeroDecimalCurrencyIsWrittenWithoutDecimals() {
        assertEquals("2026-12-12,Food,500,JPY,tea", exporter.line("2026-12-12", "Food", 50_000, Currency.JPY, "tea"))
    }
}

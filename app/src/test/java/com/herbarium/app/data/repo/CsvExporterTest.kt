package com.herbarium.app.data.repo

import com.herbarium.app.util.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    private val exporter = CsvExporter()

    @Test
    fun largeAmountsKeepTheSixColumnShape() {
        val line = exporter.line("2026-12-12", "Food", 123_456, Currency.INR, "Lunch")
        assertEquals("2026-12-12,Food,1234.56,INR,Lunch,0", line)
        assertEquals(6, line.split(',').size)
    }

    @Test
    fun anIncomeRowSaysSoInTheLastColumn() {
        val line = exporter.line("2026-12-12", "Salary", 500_000, Currency.INR, "Payday", isIncome = true)
        assertEquals("2026-12-12,Salary,5000.00,INR,Payday,1", line)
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
        assertTrue(line.endsWith(",\"buns, tea\",0"))
    }

    @Test
    fun formulaStartsArePrefixedWithAnApostrophe() {
        assertEquals("'=1+1", exporter.escape("=1+1"))
        assertEquals("'+cmd", exporter.escape("+cmd"))
        assertEquals("'-2+3", exporter.escape("-2+3"))
        assertEquals("'@SUM(A1)", exporter.escape("@SUM(A1)"))
        assertEquals("' =SUM(A1)", exporter.escape(" =SUM(A1)"))
        assertEquals("\"'=a,b\"", exporter.escape("=a,b"))
        assertEquals("plain", exporter.escape("plain"))
    }

    @Test
    fun zeroDecimalCurrencyIsWrittenWithoutDecimals() {
        assertEquals(
            "2026-12-12,Food,500,JPY,tea,0",
            exporter.line("2026-12-12", "Food", 50_000, Currency.JPY, "tea"),
        )
    }
}

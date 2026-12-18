package com.herbarium.app.data.repo

import com.herbarium.app.util.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvImporterTest {

    private val exporter = CsvExporter()
    private val importer = CsvImporter()

    @Test
    fun anExportedIncomeRowReadsBackAsIncome() {
        val line = exporter.line("2026-12-12", "Salary", 123_456, Currency.INR, "Payday", isIncome = true)
        val entry = importer.parse(CsvExporter.HEADER + "\n" + line + "\n").single()
        assertEquals("2026-12-12", com.herbarium.app.util.Dates.format(entry.epochDay, "yyyy-MM-dd"))
        assertEquals("Salary", entry.categoryName)
        assertEquals(123_456L, entry.amountMinor)
        assertEquals("Payday", entry.note)
        assertTrue(entry.isIncome)
    }

    @Test
    fun anOlderFileWithoutTheIncomeColumnStillReads() {
        val old = "date,category,amount,currency,note\n2026-12-12,Food,500,INR,tea\n"
        val entry = importer.parse(old).single()
        assertEquals(50_000L, entry.amountMinor)
        assertEquals("tea", entry.note)
        assertEquals(false, entry.isIncome)
    }

    @Test
    fun aBlankIncomeIsZero() {
        val csv = "date,category,amount,note,income\n2026-12-12,Food,5.00,tea,\n"
        assertEquals(false, importer.parse(csv).single().isIncome)
    }

    @Test
    fun aQuotedNoteKeepsItsCommasAndQuotes() {
        val line = exporter.line("2026-12-12", "Food", 500, Currency.INR, "buns, \"tea\"")
        val entry = importer.parse(CsvExporter.HEADER + "\r\n" + line + "\r\n").single()
        assertEquals("buns, \"tea\"", entry.note)
        assertEquals(500L, entry.amountMinor)
    }

    @Test
    fun aByteOrderMarkAndBadRowsDoNotStopTheGoodOnes() {
        val csv = "\uFEFF" + CsvExporter.HEADER + "\n" +
            "not-a-date,Food,5.00,INR,tea,0\n" +
            "2026-12-12,Food,abc,INR,tea,0\n" +
            "2026-12-12,Food,5.00,INR,tea,0\n"
        val entries = importer.parse(csv)
        assertEquals(1, entries.size)
        assertEquals("tea", entries.single().note)
    }

    @Test
    fun aFileThatIsNotAHerbariumCsvIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            importer.parse("name,age\nMei,20\n")
        }
    }

    @Test
    fun aMatchingCurrencyColumnImportsAndOlderFilesWithoutItStillRead() {
        val csv = CsvExporter.HEADER + "\n2026-12-12,Food,12.50,INR,tea,0\n"
        assertEquals(1, importer.parse(csv, Currency.INR).size)

        val old = "date,category,amount,note,income\n2026-12-12,Food,12.50,tea,0\n"
        assertEquals(1_250L, importer.parse(old, Currency.INR).single().amountMinor)
    }

    @Test
    fun aCurrencyMismatchIsRefused() {
        val csv = CsvExporter.HEADER + "\n2026-12-12,Food,12.50,USD,tea,0\n"
        val error = assertThrows(CsvCurrencyMismatchException::class.java) {
            importer.parse(csv, Currency.INR)
        }
        assertEquals("USD", error.found)
        assertEquals(Currency.INR, error.expected)
    }

    @Test
    fun aZeroDecimalCurrencyRejectsFractionalAmount() {
        val csv = CsvExporter.HEADER + "\n2026-12-12,Food,500.50,JPY,tea,0\n"
        assertTrue(importer.parse(csv, Currency.JPY).isEmpty())
    }

    @Test
    fun anEmptyFileIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { importer.parse("") }
        assertThrows(IllegalArgumentException::class.java) { importer.parse("\uFEFF") }
        assertThrows(IllegalArgumentException::class.java) { importer.parse("\r\n\n") }
    }
}

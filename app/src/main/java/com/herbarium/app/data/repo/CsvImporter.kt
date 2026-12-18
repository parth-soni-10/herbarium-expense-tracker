package com.herbarium.app.data.repo

import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

/** The file names a different currency than the app is set to. */
class CsvCurrencyMismatchException(val found: String, val expected: Currency) :
    IllegalArgumentException("CSV currency $found does not match ${expected.code}.")

/** One row read from a Herbarium CSV file. */
data class CsvEntry(
    val epochDay: Long,
    val categoryName: String,
    val amountMinor: Long,
    val note: String,
    val isIncome: Boolean,
)

/**
 * Reads the file that [CsvExporter] writes. Columns are found by their header name,
 * so an older file with five columns still reads; a missing income is not income.
 */
class CsvImporter {

    fun parse(text: String, expectedCurrency: Currency? = null): List<CsvEntry> {
        val rows = records(text.removePrefix("\uFEFF"))
        require(rows.isNotEmpty()) { "This is not a Herbarium CSV file." }
        val header = rows.first().map { it.trim().removePrefix("\uFEFF").lowercase() }
        val dateAt = header.indexOf("date")
        val categoryAt = header.indexOf("category")
        val amountAt = header.indexOf("amount")
        require(dateAt >= 0 && categoryAt >= 0 && amountAt >= 0) {
            "This is not a Herbarium CSV file."
        }
        val currencyAt = header.indexOf("currency")
        val noteAt = header.indexOf("note")
        val incomeAt = header.indexOf("income")
        return rows.drop(1).mapNotNull { row ->
            val date = row.getOrNull(dateAt)?.let { Dates.parseIsoDate(it) } ?: return@mapNotNull null
            val category = row.getOrNull(categoryAt)?.trim().orEmpty()
            if (category.isEmpty()) return@mapNotNull null
            val currencyText = row.getOrNull(currencyAt)?.trim().orEmpty()
            val rowCurrency = currencyText.takeIf { it.isNotEmpty() }?.let { code ->
                Currency.entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            }
            if (currencyText.isNotEmpty() && expectedCurrency != null &&
                !currencyText.equals(expectedCurrency.code, ignoreCase = true)
            ) {
                throw CsvCurrencyMismatchException(currencyText.uppercase(), expectedCurrency)
            }
            if (currencyText.isNotEmpty() && rowCurrency == null) {
                throw CsvCurrencyMismatchException(currencyText.uppercase(), expectedCurrency ?: Currency.INR)
            }
            val amount = row.getOrNull(amountAt)?.let {
                Money.parseToMinor(it, expectedCurrency ?: rowCurrency)
            } ?: return@mapNotNull null
            if (amount <= 0L) return@mapNotNull null
            CsvEntry(
                epochDay = date,
                categoryName = category,
                amountMinor = amount,
                note = row.getOrNull(noteAt).orEmpty(),
                isIncome = row.getOrNull(incomeAt).isIncomeFlag(),
            )
        }
    }

    private fun String?.isIncomeFlag(): Boolean =
        this?.trim()?.lowercase() in setOf("1", "true", "yes", "income", "credit")

    /** RFC 4180 style records: a quoted field keeps its commas, quotes and newlines. */
    internal fun records(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (quoted) {
                when {
                    c == '"' && i + 1 < text.length && text[i + 1] == '"' -> {
                        field.append('"')
                        i++
                    }
                    c == '"' -> quoted = false
                    else -> field.append(c)
                }
            } else {
                when (c) {
                    '"' -> quoted = true
                    ',' -> {
                        row.add(field.toString())
                        field.clear()
                    }
                    '\n' -> {
                        row.add(field.toString())
                        field.clear()
                        if (row.any { it.isNotEmpty() }) rows.add(row)
                        row = ArrayList()
                    }
                    '\r' -> Unit
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            if (row.any { it.isNotEmpty() }) rows.add(row)
        }
        return rows
    }
}

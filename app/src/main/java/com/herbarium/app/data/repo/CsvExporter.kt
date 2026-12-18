package com.herbarium.app.data.repo

import android.content.ContentResolver
import android.net.Uri
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CsvExporter {

    companion object {
        const val HEADER = "date,category,amount,currency,note,income"
    }

    suspend fun write(
        resolver: ContentResolver,
        uri: Uri,
        rows: List<ExpenseUi>,
        currency: Currency,
    ): Int? = withContext(Dispatchers.IO) {
        // A URI that opens no stream is not an empty export, so it must not look like one.
        val stream = resolver.openOutputStream(uri) ?: return@withContext null
        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write("\uFEFF")
            writer.write(HEADER + "\n")
            for (row in rows) {
                writer.write(
                    line(
                        date = Dates.format(row.epochDay, "yyyy-MM-dd"),
                        category = row.categoryName,
                        amountMinor = row.amountMinor,
                        currency = currency,
                        note = row.note,
                        isIncome = row.isIncome,
                    ),
                )
                writer.write("\n")
            }
        }
        rows.size
    }

    /** One row, pure so a test can check it without a device. */
    internal fun line(
        date: String,
        category: String,
        amountMinor: Long,
        currency: Currency,
        note: String,
        isIncome: Boolean = false,
    ): String = buildString {
        append(date)
        append(',')
        append(escape(category))
        append(',')
        // No grouping: a comma inside an unquoted amount splits the row into extra columns.
        append(Money.plain(amountMinor, currency))
        append(',')
        append(currency.code)
        append(',')
        append(escape(note))
        append(',')
        // Last column on purpose: an older file reads the same five columns before it.
        append(if (isIncome) "1" else "0")
    }

    internal fun escape(value: String): String {
        if (value.isEmpty()) return ""
        // A spreadsheet treats a leading formula sign as code, so keep it as text.
        val firstMeaningful = value.firstOrNull { !it.isWhitespace() }
        val safe = if (firstMeaningful == '=' || firstMeaningful == '+' || firstMeaningful == '-' || firstMeaningful == '@') {
            "'$value"
        } else {
            value
        }
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return safe
        return buildString(safe.length + 8) {
            append('"')
            for (c in safe) {
                if (c == '"') append("\"\"") else append(c)
            }
            append('"')
        }
    }
}

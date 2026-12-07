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

    suspend fun write(
        resolver: ContentResolver,
        uri: Uri,
        rows: List<ExpenseUi>,
        currency: Currency,
    ): Int = withContext(Dispatchers.IO) {
        val stream = resolver.openOutputStream(uri) ?: return@withContext 0
        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write("\uFEFF")
            writer.write("date,category,amount,currency,note\n")
            for (row in rows) {
                writer.write(Dates.format(row.epochDay, "yyyy-MM-dd"))
                writer.write(",")
                writer.write(escape(row.categoryName))
                writer.write(",")
                writer.write(Money.format(row.amountMinor, currency, showSymbol = false))
                writer.write(",")
                writer.write(currency.code)
                writer.write(",")
                writer.write(escape(row.note))
                writer.write("\n")
            }
        }
        rows.size
    }

    private fun escape(value: String): String {
        if (value.isEmpty()) return ""
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        return buildString(value.length + 8) {
            append('"')
            for (c in value) {
                if (c == '"') append("\"\"") else append(c)
            }
            append('"')
        }
    }
}

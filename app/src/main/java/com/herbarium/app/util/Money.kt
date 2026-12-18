package com.herbarium.app.util

import java.math.BigDecimal
import java.math.RoundingMode

enum class Currency(val code: String, val symbol: String, val decimals: Int = 2) {
    INR("INR", "₹"),
    USD("USD", "$"),
    EUR("EUR", "€"),
    GBP("GBP", "£"),
    JPY("JPY", "¥", 0),
    CNY("CNY", "¥"),
    AUD("AUD", "A$"),
    CAD("CAD", "C$"),
    SGD("SGD", "S$"),
    AED("AED", "د.إ"),
    ;

    companion object {
        fun fromCode(code: String?): Currency = entries.firstOrNull { it.code == code } ?: INR
    }
}

object Money {

    /**
     * Every amount is stored in hundredths of a unit, whatever the currency. A currency
     * with no minor unit only changes how the number is printed, never what it means,
     * so the keypad, the formatter and the parser always agree.
     */
    private const val MINOR_PER_UNIT = 100L

    private fun absOf(minor: Long): Long = if (minor == Long.MIN_VALUE) 0L else kotlin.math.abs(minor)

    fun format(minor: Long, currency: Currency, showSymbol: Boolean = true): String {
        val negative = minor < 0
        val abs = absOf(minor)
        val whole = abs / MINOR_PER_UNIT
        val fraction = abs % MINOR_PER_UNIT
        val grouped = group(whole)
        val body = if (currency.decimals == 0) {
            grouped
        } else {
            "$grouped.${fraction.toString().padStart(2, '0')}"
        }
        val sign = if (negative && abs != 0L) "-" else ""
        return if (showSymbol) "$sign${currency.symbol}$body" else "$sign$body"
    }

    /** The amount as a plain decimal with no grouping and no symbol, for files. */
    fun plain(minor: Long, currency: Currency): String {
        val negative = minor < 0
        val abs = absOf(minor)
        val whole = abs / MINOR_PER_UNIT
        val body = if (currency.decimals == 0) {
            whole.toString()
        } else {
            "$whole.${(abs % MINOR_PER_UNIT).toString().padStart(2, '0')}"
        }
        return if (negative) "-$body" else body
    }

    fun formatShort(minor: Long, currency: Currency): String {
        val abs = absOf(minor)
        val symbol = currency.symbol
        val sign = if (minor < 0) "-" else ""
        val major = abs / MINOR_PER_UNIT
        return when {
            major >= 1_000_000 -> {
                val millions = major / 1_000_000
                val tenths = (major % 1_000_000) / 100_000
                if (tenths == 0L) "$sign$symbol${millions}m" else "$sign$symbol$millions.${tenths}m"
            }
            major >= 1_000 -> {
                val thousands = major / 1_000
                val tenths = (major % 1_000) / 100
                if (tenths == 0L) "$sign$symbol${thousands}k" else "$sign$symbol$thousands.${tenths}k"
            }
            else -> format(minor, currency)
        }
    }

    fun group(value: Long): String {
        val raw = value.toString()
        if (raw.length <= 3) return raw
        val out = StringBuilder(raw.length + raw.length / 3)
        var count = 0
        for (i in raw.lastIndex downTo 0) {
            out.append(raw[i])
            count++
            if (count % 3 == 0 && i != 0) out.append(',')
        }
        return out.reverse().toString()
    }

    /**
     * Accepts "12", "12.5", "12.50", "1,234.56" and returns minor units, or null.
     * A zero-decimal currency rejects a fractional value instead of dropping its cents.
     */
    fun parseToMinor(text: String, currency: Currency? = null): Long? {
        val cleaned = text.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        if (currency?.decimals == 0 && cleaned.contains('.')) return null
        return runCatching {
            BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        }.getOrNull()
    }

    /**
     * Keeps a typed amount to digits and one decimal point, so a number field cannot hold
     * letters, a second point or an endless string. A zero-decimal currency keeps whole
     * digits only.
     */
    fun sanitizeAmount(raw: String, maxWholeDigits: Int = 9, currency: Currency? = null): String {
        if (currency?.decimals == 0) {
            return raw.substringBefore('.').filter { it.isDigit() }.take(maxWholeDigits)
        }
        val kept = raw.filter { it.isDigit() || it == '.' }
        val firstDot = kept.indexOf('.')
        val body = if (firstDot < 0) {
            kept
        } else {
            kept.substring(0, firstDot) + "." + kept.substring(firstDot + 1).replace(".", "")
        }
        val whole = body.substringBefore('.').take(maxWholeDigits)
        val fraction = body.substringAfter('.', "").take(2)
        return if (body.contains('.')) "${whole.ifEmpty { "0" }}.$fraction" else whole
    }

    /**
     * One keypress on the amount keypad, through the same rule as [sanitizeAmount].
     * The split field uses [sanitizeAmount] itself, so both fields accept the same text.
     */
    fun keypadAmount(
        current: String,
        key: String,
        maxWholeDigits: Int = 9,
        currency: Currency? = null,
    ): String = when (key) {
        "⌫" -> sanitizeAmount(current.dropLast(1), maxWholeDigits, currency)
        else -> {
            // A leading zero is replaced by the first digit, as the old keypad did.
            val grown = if (current == "0" && key != ".") key else current + key
            sanitizeAmount(grown, maxWholeDigits, currency)
        }
    }

    fun centsToInput(minor: Long): String {
        if (minor == 0L) return ""
        val negative = minor < 0
        val abs = absOf(minor)
        val whole = abs / MINOR_PER_UNIT
        val fraction = abs % MINOR_PER_UNIT
        val body = if (fraction == 0L) whole.toString() else "$whole.${fraction.toString().padStart(2, '0')}"
        return if (negative) "-$body" else body
    }
}

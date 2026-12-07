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

    fun format(minor: Long, currency: Currency, showSymbol: Boolean = true): String {
        val negative = minor < 0
        val abs = if (minor == Long.MIN_VALUE) 0L else kotlin.math.abs(minor)
        val divisor = if (currency.decimals == 0) 1L else 100L
        val whole = abs / divisor
        val fraction = abs % 100
        val grouped = group(whole)
        val body = if (currency.decimals == 0) {
            grouped
        } else {
            "$grouped.${fraction.toString().padStart(2, '0')}"
        }
        val sign = if (negative) "-" else ""
        return if (showSymbol) "$sign${currency.symbol}$body" else "$sign$body"
    }

    fun formatShort(minor: Long, currency: Currency): String {
        val abs = kotlin.math.abs(minor)
        val symbol = currency.symbol
        val sign = if (minor < 0) "-" else ""
        val major = abs / 100
        return when {
            major >= 1_000_000 -> "$sign$symbol${major / 1_000_000}.${(major % 1_000_000) / 100_000}k"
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

    /** Accepts "12", "12.5", "12.50", "1,234.56" and returns minor units, or null. */
    fun parseToMinor(text: String): Long? {
        val cleaned = text.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return runCatching {
            BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        }.getOrNull()
    }

    fun centsToInput(minor: Long): String {
        if (minor == 0L) return ""
        val negative = minor < 0
        val abs = kotlin.math.abs(minor)
        val whole = abs / 100
        val fraction = abs % 100
        val body = if (fraction == 0L) whole.toString() else "$whole.${fraction.toString().padStart(2, '0')}"
        return if (negative) "-$body" else body
    }
}

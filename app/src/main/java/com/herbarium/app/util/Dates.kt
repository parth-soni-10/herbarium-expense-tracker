package com.herbarium.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Calendar helpers built on plain Calendar + a civil-date algorithm instead of java.time,
 * which avoids the ~300 KB core-library desugaring payload on minSdk 24.
 */
object Dates {

    fun todayEpochDay(): Long = epochDayOf(System.currentTimeMillis())

    fun epochDayOf(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return daysFromCivil(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun daysFromCivil(y0: Int, m: Int, d: Int): Long {
        val y = if (m <= 2) y0 - 1 else y0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }

    /** @return [year, month 1-12, day] */
    fun civilFromDays(epochDay: Long): IntArray {
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        return intArrayOf((y + if (m <= 2) 1 else 0).toInt(), m.toInt(), d.toInt())
    }

    /** ISO weekday index: Monday = 0 ... Sunday = 6. */
    fun weekdayIndex(epochDay: Long): Int = (((epochDay + 3) % 7) + 7).toInt() % 7

    fun weekStart(epochDay: Long): Long = epochDay - weekdayIndex(epochDay)

    fun monthStart(epochDay: Long): Long {
        val c = civilFromDays(epochDay)
        return daysFromCivil(c[0], c[1], 1)
    }

    fun monthEndExclusive(epochDay: Long): Long {
        val c = civilFromDays(epochDay)
        return if (c[1] == 12) {
            daysFromCivil(c[0] + 1, 1, 1)
        } else {
            daysFromCivil(c[0], c[1] + 1, 1)
        }
    }

    fun prevMonthStart(epochDay: Long): Long {
        val c = civilFromDays(monthStart(epochDay) - 1)
        return daysFromCivil(c[0], c[1], 1)
    }

    fun daysInMonth(epochDay: Long): Int =
        (monthEndExclusive(epochDay) - monthStart(epochDay)).toInt()

    fun addMonths(epochDay: Long, months: Int): Long {
        val c = civilFromDays(monthStart(epochDay))
        var y = c[0]
        var m = c[1] + months
        while (m > 12) { m -= 12; y += 1 }
        while (m < 1) { m += 12; y -= 1 }
        return daysFromCivil(y, m, 1)
    }

    fun date(epochDay: Long): Date {
        val c = civilFromDays(epochDay)
        return Calendar.getInstance().apply {
            clear()
            set(c[0], c[1] - 1, c[2], 12, 0, 0)
        }.time
    }

    fun format(epochDay: Long, pattern: String): String =
        SimpleDateFormat(pattern, Locale.getDefault()).format(date(epochDay))

    fun formatTime(millis: Long): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

    fun weekdayShort(epochDay: Long): String =
        SimpleDateFormat("EEE", Locale.getDefault()).format(date(epochDay))

    fun monthYear(epochDay: Long): String =
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(date(epochDay))

    fun dayMonth(epochDay: Long): String =
        SimpleDateFormat("d MMM", Locale.getDefault()).format(date(epochDay))

    fun fullDate(epochDay: Long): String =
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(date(epochDay))

    fun friendlyDay(epochDay: Long, today: Long = todayEpochDay()): String = when (epochDay) {
        today -> "Today"
        today - 1 -> "Yesterday"
        today + 1 -> "Tomorrow"
        else -> format(epochDay, "EEE, d MMM")
    }

    /** Stable key for the Monday-based week containing [epochDay]. */
    fun weekKey(epochDay: Long): String = "W${weekStart(epochDay)}"

    fun weekLabel(epochDay: Long): String =
        "Week of ${format(weekStart(epochDay), "d MMM")}"

    fun monthKey(epochDay: Long): String {
        val c = civilFromDays(epochDay)
        return "${c[0]}-${c[1].toString().padStart(2, '0')}"
    }

    fun greeting(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String = when {
        hourOfDay < 5 -> "Up with the moon"
        hourOfDay < 12 -> "Good morning"
        hourOfDay < 17 -> "Good afternoon"
        hourOfDay < 21 -> "Good evening"
        else -> "Night lanterns lit"
    }
}

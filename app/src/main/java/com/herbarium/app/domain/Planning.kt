package com.herbarium.app.domain

import androidx.compose.runtime.Immutable
import com.herbarium.app.util.Dates
import kotlin.math.max

enum class BudgetPeriod(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    FORTNIGHTLY("Fortnightly"),
    PAY_CYCLE("Pay cycle"),
}

@Immutable
data class PeriodWindow(
    val startEpoch: Long,
    val endEpoch: Long,
    val label: String,
    val days: Int,
) {
    val daysLeft: Int get() = max(1, (endEpoch - Dates.todayEpochDay()).toInt())
}

object Planning {

    fun window(today: Long, period: BudgetPeriod, paydayDay: Int): PeriodWindow = when (period) {
        BudgetPeriod.MONTHLY -> {
            val start = Dates.monthStart(today)
            val end = Dates.monthEndExclusive(today)
            PeriodWindow(start, end, Dates.monthYear(today), (end - start).toInt())
        }
        BudgetPeriod.WEEKLY -> {
            val start = Dates.weekStart(today)
            PeriodWindow(start, start + 7, "This week", 7)
        }
        BudgetPeriod.FORTNIGHTLY -> {
            val start = Dates.weekStart(today)
            PeriodWindow(start, start + 14, "This fortnight", 14)
        }
        BudgetPeriod.PAY_CYCLE -> {
            val payday = paydayDay.coerceIn(1, 28)
            val c = Dates.civilFromDays(today)
            val thisMonthPayday = Dates.daysFromCivil(c[0], c[1], payday)
            val start: Long
            val end: Long
            if (today >= thisMonthPayday) {
                start = thisMonthPayday
                val nextMonth = Dates.daysFromCivil(c[0], c[1], 1)
                val next = Dates.civilFromDays(Dates.monthEndExclusive(nextMonth))
                end = Dates.daysFromCivil(next[0], next[1], payday)
            } else {
                val prevMonthFirst = Dates.prevMonthStart(today)
                val prev = Dates.civilFromDays(prevMonthFirst)
                start = Dates.daysFromCivil(prev[0], prev[1], payday)
                end = thisMonthPayday
            }
            PeriodWindow(start, end, "Pay cycle", (end - start).toInt())
        }
    }

    fun scaledBudget(monthlyBudgetMinor: Long, window: PeriodWindow): Long {
        if (monthlyBudgetMinor <= 0L) return 0L
        val daysInMonth = 30.44
        return (monthlyBudgetMinor * (window.days / daysInMonth)).toLong()
    }

    fun safeToSpend(remainingMinor: Long, window: PeriodWindow): Long =
        if (remainingMinor <= 0L) 0L else remainingMinor / window.daysLeft

    fun spentInWindow(expenses: List<Expense>, window: PeriodWindow): Long {
        var sum = 0L
        for (e in expenses) {
            if (!e.isIncome && e.epochDay >= window.startEpoch && e.epochDay < window.endEpoch) sum += e.amountMinor
        }
        return sum
    }
}

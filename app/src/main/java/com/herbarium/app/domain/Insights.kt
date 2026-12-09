package com.herbarium.app.domain

import com.herbarium.app.data.db.CategoryEntity
import com.herbarium.app.data.db.ExpenseEntity
import com.herbarium.app.util.Dates
import kotlin.math.max

fun CategoryEntity.toDomain() = Category(
    id = id,
    name = name,
    emoji = emoji,
    paletteIndex = paletteIndex,
    budgetMinor = budgetMinor,
    sortOrder = sortOrder,
    isCustom = isCustom,
)

fun ExpenseEntity.toDomain() = Expense(
    id = id,
    amountMinor = amountMinor,
    categoryId = categoryId,
    note = note,
    epochDay = epochDay,
    createdAt = createdAt,
    accountId = accountId,
    giftCardLast4 = giftCardLast4,
    isIncome = isIncome,
)

fun Expense.toUi(category: Category?) = ExpenseUi(
    id = id,
    amountMinor = amountMinor,
    categoryId = categoryId,
    categoryName = category?.name ?: "Other",
    emoji = category?.emoji ?: "🫙",
    paletteIndex = category?.paletteIndex ?: 7,
    note = note,
    epochDay = epochDay,
    createdAt = createdAt,
)

/** Pure aggregation helpers. All inputs are plain lists so this is safe off the main thread. */
object Insights {

    fun spentInRange(expenses: List<Expense>, start: Long, endExclusive: Long): Long {
        var total = 0L
        for (e in expenses) if (!e.isIncome && e.epochDay >= start && e.epochDay < endExclusive) total += e.amountMinor
        return total
    }

    fun entriesInRange(expenses: List<Expense>, start: Long, endExclusive: Long): Int {
        var count = 0
        for (e in expenses) if (e.epochDay >= start && e.epochDay < endExclusive) count++
        return count
    }

    fun byCategory(
        expenses: List<Expense>,
        categories: List<Category>,
        start: Long,
        endExclusive: Long,
    ): List<CategorySpend> {
        if (categories.isEmpty()) return emptyList()
        val totals = HashMap<Long, Long>(categories.size)
        var grand = 0L
        for (e in expenses) {
            if (!e.isIncome && e.epochDay in start until endExclusive) {
                totals[e.categoryId] = (totals[e.categoryId] ?: 0L) + e.amountMinor
                grand += e.amountMinor
            }
        }
        if (grand == 0L) return emptyList()
        val byId = categories.associateBy { it.id }
        val out = ArrayList<CategorySpend>(totals.size)
        totals.forEach { (id, amount) ->
            val category = byId[id] ?: return@forEach
            out += CategorySpend(category, amount, amount.toFloat() / grand)
        }
        out.sortByDescending { it.spentMinor }
        return out
    }

    fun jars(
        expenses: List<Expense>,
        categories: List<Category>,
        start: Long,
        endExclusive: Long,
    ): List<BudgetJar> {
        val spent = HashMap<Long, Long>()
        for (e in expenses) {
            if (!e.isIncome && e.epochDay in start until endExclusive) {
                spent[e.categoryId] = (spent[e.categoryId] ?: 0L) + e.amountMinor
            }
        }
        return categories.filter { it.budgetMinor > 0 }.map { c ->
            val used = spent[c.id] ?: 0L
            BudgetJar(
                category = c,
                spentMinor = used,
                fraction = (used.toFloat() / c.budgetMinor).coerceIn(0f, 1f),
                remainingMinor = c.budgetMinor - used,
            )
        }.sortedByDescending { it.fraction }
    }

    fun weekBars(expenses: List<Expense>, today: Long): List<DayBar> {
        val start = Dates.weekStart(today)
        val totals = LongArray(7)
        for (e in expenses) {
            val index = (e.epochDay - start).toInt()
            if (!e.isIncome && index in 0..6) totals[index] += e.amountMinor
        }
        val peak = max(1L, totals.maxOrNull() ?: 1L)
        return List(7) { i ->
            val day = start + i
            DayBar(
                epochDay = day,
                label = Dates.weekdayShort(day).take(2),
                amountMinor = totals[i],
                isToday = day == today,
                fraction = (totals[i].toFloat() / peak).coerceIn(0f, 1f),
            )
        }
    }

    fun rangeBars(expenses: List<Expense>, start: Long, days: Int): List<DayBar> {
        val totals = LongArray(days)
        for (e in expenses) {
            val index = (e.epochDay - start).toInt()
            if (!e.isIncome && index in 0 until days) totals[index] += e.amountMinor
        }
        val peak = max(1L, totals.maxOrNull() ?: 1L)
        return List(days) { i ->
            val day = start + i
            DayBar(
                epochDay = day,
                label = Dates.weekdayShort(day).take(2),
                amountMinor = totals[i],
                isToday = day == Dates.todayEpochDay(),
                fraction = (totals[i].toFloat() / peak).coerceIn(0f, 1f),
            )
        }
    }

    /** Consecutive days with at least one entry, ending today (or yesterday if today is blank). */
    fun streak(expenses: List<Expense>, today: Long): Int {
        if (expenses.isEmpty()) return 0
        val days = HashSet<Long>(minOf(expenses.size, 1024))
        for (e in expenses) days += e.epochDay
        var cursor = if (days.contains(today)) today else today - 1
        var count = 0
        while (days.contains(cursor) && count < 4000) {
            count++
            cursor--
        }
        return count
    }

    fun garden(streak: Int, today: Long): List<GardenDay> = List(7) { index ->
        GardenDay(index = index, active = index < streak.coerceAtMost(7), isToday = index == 6)
    }

    fun noSpendDaysThisMonth(expenses: List<Expense>, today: Long): Int {
        val start = Dates.monthStart(today)
        val yesterday = today - 1
        if (yesterday < start) return 0
        val spendDays = HashSet<Long>()
        for (e in expenses) if (!e.isIncome && e.epochDay in start..yesterday) spendDays += e.epochDay
        var count = 0
        var day = start
        while (day <= yesterday) {
            if (!spendDays.contains(day)) count++
            day++
        }
        return count
    }

    fun monthStats(expenses: List<Expense>, categories: List<Category>, today: Long): MonthStats {
        val start = Dates.monthStart(today)
        val end = Dates.monthEndExclusive(today)
        val spent = spentInRange(expenses, start, end)
        val budget = categories.sumOf { it.budgetMinor }
        val entries = entriesInRange(expenses, start, end)
        val daysElapsed = (today - start + 1).toInt().coerceAtLeast(1)
        return MonthStats(
            spentMinor = spent,
            budgetMinor = budget,
            entries = entries,
            averagePerDay = spent / daysElapsed,
            daysLeft = (end - today - 1).toInt().coerceAtLeast(0),
            remainingMinor = budget - spent,
            spentTodayMinor = spentInRange(expenses, today, today + 1),
        )
    }

    fun lastMonthStats(
        expenses: List<Expense>,
        categories: List<Category>,
        today: Long,
    ): Pair<Long, Long> {
        val start = Dates.prevMonthStart(today)
        val end = Dates.monthStart(today)
        return spentInRange(expenses, start, end) to categories.sumOf { it.budgetMinor }
    }

    fun mood(stats: MonthStats, streak: Int, todayHasEntry: Boolean): MascotMood {
        if (stats.budgetMinor <= 0) return if (todayHasEntry) MascotMood.HAPPY else MascotMood.SLEEPY
        val used = stats.spentMinor.toFloat() / stats.budgetMinor
        return when {
            streak >= 3 && used < 0.7f -> MascotMood.PROUD
            used >= 0.92f -> MascotMood.WORRIED
            !todayHasEntry -> MascotMood.SLEEPY
            used < 0.55f -> MascotMood.PROUD
            else -> MascotMood.HAPPY
        }
    }

    fun monthlyTotal(bars: List<DayBar>): Long = bars.sumOf { it.amountMinor }
}

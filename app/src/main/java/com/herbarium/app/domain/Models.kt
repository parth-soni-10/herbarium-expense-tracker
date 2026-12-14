package com.herbarium.app.domain

import androidx.compose.runtime.Immutable

@Immutable
data class Category(
    val id: Long,
    val name: String,
    val emoji: String,
    val paletteIndex: Int,
    val budgetMinor: Long,
    val sortOrder: Int,
    val isCustom: Boolean,
)

/**
 * The default drawer that catches records when another drawer goes away.
 * Found by name, because its id only happens to be 8 in the seed.
 */
const val OTHER_CATEGORY_NAME = "Other"

/**
 * The drawer that takes over when [deletedId] goes away: Other first, else the first
 * other one. Null when nothing else is left.
 */
fun newHomeFor(categories: List<Category>, deletedId: Long): Category? =
    categories.firstOrNull {
        it.id != deletedId && it.name.trim().equals(OTHER_CATEGORY_NAME, ignoreCase = true)
    } ?: categories.firstOrNull { it.id != deletedId }

@Immutable
data class Expense(
    val id: Long,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String,
    val epochDay: Long,
    val createdAt: Long,
    val accountId: Long = 1L,
    val giftCardLast4: String = "",
    val isIncome: Boolean = false,
)

@Immutable
data class ExpenseUi(
    val id: Long,
    val amountMinor: Long,
    val categoryId: Long,
    val categoryName: String,
    val emoji: String,
    val paletteIndex: Int,
    val note: String,
    val epochDay: Long,
    val createdAt: Long,
    val isIncome: Boolean = false,
)

@Immutable
data class CategorySpend(
    val category: Category,
    val spentMinor: Long,
    val share: Float,
)

@Immutable
data class BudgetJar(
    val category: Category,
    val spentMinor: Long,
    val fraction: Float,
    val remainingMinor: Long,
)

@Immutable
data class DayBar(
    val epochDay: Long,
    val label: String,
    val amountMinor: Long,
    val isToday: Boolean,
    val fraction: Float,
)

@Immutable
data class GardenDay(
    val index: Int,
    val active: Boolean,
    val isToday: Boolean,
)

enum class MascotMood { HAPPY, PROUD, WORRIED, SLEEPY }

@Immutable
data class MonthStats(
    val spentMinor: Long = 0,
    val budgetMinor: Long = 0,
    val entries: Int = 0,
    val averagePerDay: Long = 0,
    val daysLeft: Int = 0,
    val remainingMinor: Long = 0,
    val spentTodayMinor: Long = 0,
)

@Immutable
data class TrackerSnapshot(
    val entries: Int = 0,
    val streak: Int = 0,
    val notesCount: Int = 0,
    val noSpendDaysThisMonth: Int = 0,
    val lastMonthUnderBudget: Boolean = false,
    val collectiblesUnlocked: Int = 0,
    val totalPoints: Int = 0,
    val challengesCompleted: Int = 0,
    val lastMonthSpent: Long = 0,
    val lastMonthBudget: Long = 0,
)

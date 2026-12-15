package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.BudgetJar
import com.herbarium.app.domain.BudgetPeriod
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.CategorySpend
import com.herbarium.app.domain.DayBar
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.domain.GardenDay
import com.herbarium.app.domain.Insights
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.domain.MonthStats
import com.herbarium.app.domain.Planning
import com.herbarium.app.domain.toUi
import com.herbarium.app.ui.screens.home.WeeklyDigest
import com.herbarium.app.ui.screens.home.weeklyDigest
import com.herbarium.app.util.Dates
import com.herbarium.app.util.addressedTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

@Immutable
data class HomeUiState(
    val loading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val points: Int = 0,
    val streak: Int = 0,
    val month: MonthStats = MonthStats(),
    val categories: List<Category> = emptyList(),
    val spends: List<CategorySpend> = emptyList(),
    val weekBars: List<DayBar> = emptyList(),
    val recent: List<ExpenseUi> = emptyList(),
    val jars: List<BudgetJar> = emptyList(),
    val garden: List<GardenDay> = emptyList(),
    val quickCategories: List<Category> = emptyList(),
    val topCategory: CategorySpend? = null,
    val mood: MascotMood = MascotMood.HAPPY,
    val speech: String = "",
    val todayHasEntry: Boolean = false,
    val safeToSpendMinor: Long = 0L,
    val periodLabel: String = "",
    val budgetPeriod: BudgetPeriod = BudgetPeriod.MONTHLY,
    val periodBudgetMinor: Long = 0L,
    val periodSpentMinor: Long = 0L,
    val unreadNotifications: Int = 0,
    val digest: WeeklyDigest = WeeklyDigest(spentMinor = 0L, previousMinor = 0L, entries = 0, top = null),
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.settingsRepository.settings,
        container.rewardRepository.points,
        container.notificationDao.observeUnread(),
    ) { expenses, categories, settings, points, unread ->
        build(expenses, categories, settings, points, unread)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun build(
        expenses: List<com.herbarium.app.domain.Expense>,
        categories: List<Category>,
        settings: UserSettings,
        points: Int,
        unread: Int,
    ): HomeUiState {
        val today = Dates.todayEpochDay()
        val window = Planning.window(today, settings.budgetPeriod, settings.paydayDay)
        val monthBudget = categories.sumOf { it.budgetMinor }
        // Monthly is the calendar month, so its budget is not scaled. Paced modes still
        // scale the monthly budget to pace safe-to-spend across their window.
        val periodBudget = if (settings.budgetPeriod == BudgetPeriod.MONTHLY) {
            monthBudget
        } else {
            Planning.scaledBudget(monthBudget, window)
        }
        val periodSpent = Planning.spentInWindow(expenses, window)
        val month = Insights.monthStats(expenses, categories, today)
        val spends = Insights.byCategory(expenses, categories, Dates.monthStart(today), Dates.monthEndExclusive(today))
        val jars = Insights.jars(expenses, categories, Dates.monthStart(today), Dates.monthEndExclusive(today))
        val bars = Insights.weekBars(expenses, today)
        val streak = Insights.streak(expenses, today)
        val todayHasEntry = expenses.any { it.epochDay == today }
        val mood = Insights.mood(month, streak, todayHasEntry)
        val byId = categories.associateBy { it.id }
        val recent = expenses.take(5).map { it.toUi(byId[it.categoryId]) }
        val quick = ArrayList<Category>(4)
        val pinned = settings.pinnedCategoryIds.split(',').mapNotNull { it.toLongOrNull() }.toHashSet()
        for (category in categories) {
            if (quick.size >= 4) break
            if (category.id in pinned) quick += category
        }
        for (spend in spends) {
            if (quick.size >= 4) break
            if (quick.none { it.id == spend.category.id }) quick += spend.category
        }
        for (category in categories) {
            if (quick.size >= 4) break
            if (quick.none { it.id == category.id }) quick += category
        }
        val seed = (today * 17 + points).toInt()
        return HomeUiState(
            loading = false,
            settings = settings,
            points = points,
            streak = streak,
            month = month,
            categories = categories,
            spends = spends,
            weekBars = bars,
            recent = recent,
            jars = jars,
            garden = Insights.garden(streak, today),
            quickCategories = quick,
            topCategory = spends.firstOrNull(),
            mood = mood,
            speech = addressedTo(
                container.voice.forMood(mood, streak, seed, settings.voiceTone),
                settings.userName,
            ),
            todayHasEntry = todayHasEntry,
            safeToSpendMinor = Planning.safeToSpend(periodBudget - periodSpent, window),
            periodLabel = window.label,
            budgetPeriod = settings.budgetPeriod,
            periodBudgetMinor = periodBudget,
            periodSpentMinor = periodSpent,
            unreadNotifications = unread,
            digest = weeklyDigest(expenses, categories, today),
        )
    }
}

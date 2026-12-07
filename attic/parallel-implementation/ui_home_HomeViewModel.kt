package com.herbarium.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.BudgetJar
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.CategorySpend
import com.herbarium.app.domain.Collectible
import com.herbarium.app.domain.DayBar
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.domain.GardenDay
import com.herbarium.app.domain.Insights
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.domain.MonthStats
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.domain.toUi
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

@Immutable
data class HomeUiState(
    val loading: Boolean = true,
    val currency: Currency = Currency.INR,
    val monthLabel: String = "",
    val stats: MonthStats = MonthStats(),
    val byCategory: List<CategorySpend> = emptyList(),
    val jars: List<BudgetJar> = emptyList(),
    val weekBars: List<DayBar> = emptyList(),
    val garden: List<GardenDay> = emptyList(),
    val streak: Int = 0,
    val points: Int = 0,
    val mood: MascotMood = MascotMood.HAPPY,
    val speech: String = "",
    val recent: List<ExpenseUi> = emptyList(),
    val quickCategories: List<Category> = emptyList(),
    val todayHasEntry: Boolean = false,
    val nextCollectible: Collectible? = null,
    val pointsToNext: Int = 0,
    val budgetUsed: Float = 0f,
    val entriesThisMonth: Int = 0,
) {
    val budgetRemaining: Long get() = stats.remainingMinor
}

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val todayFlow = flow {
        while (true) {
            emit(Dates.todayEpochDay())
            delay(60_000L)
        }
    }.distinctUntilChanged()

    val state: StateFlow<HomeUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.settingsRepository.settings,
        container.rewardRepository.points,
        todayFlow,
    ) { expenses, categories, settings, points, today ->
        buildState(expenses, categories, settings.currency, points, today)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun buildState(
        domain: List<com.herbarium.app.domain.Expense>,
        categories: List<Category>,
        currency: Currency,
        points: Int,
        today: Long,
    ): HomeUiState {
        val byId = categories.associateBy { it.id }
        val expensesUi = domain.map { it.toUi(byId[it.categoryId]) }
        val stats = Insights.monthStats(domain, categories, today)
        val spent = Insights.byCategory(domain, categories, Dates.monthStart(today), Dates.monthEndExclusive(today))
        val jars = Insights.jars(domain, categories, Dates.monthStart(today), Dates.monthEndExclusive(today))
        val streak = Insights.streak(domain, today)
        val todayHasEntry = domain.any { it.epochDay == today }
        val mood = Insights.mood(stats, streak, todayHasEntry)
        val seed = (today * 131 + points + domain.size).toInt()
        val voice = container.voice
        val speech = when {
            domain.isEmpty() -> voice.greeting(seed)
            else -> voice.forMood(mood, streak, seed)
        }
        val monthStart = Dates.monthStart(today)
        val usage = HashMap<Long, Int>(categories.size)
        for (e in domain) {
            if (e.epochDay >= monthStart) usage[e.categoryId] = (usage[e.categoryId] ?: 0) + 1
        }
        val quick = categories
            .sortedByDescending { usage[it.id] ?: 0 }
            .take(4)
        val next = RewardCatalog.nextCollectible(points)
        val budgetUsed = if (stats.budgetMinor > 0) {
            (stats.spentMinor.toFloat() / stats.budgetMinor).coerceIn(0f, 1f)
        } else 0f
        return HomeUiState(
            loading = false,
            currency = currency,
            monthLabel = Dates.monthYear(today),
            stats = stats,
            byCategory = spent,
            jars = jars,
            weekBars = Insights.weekBars(domain, today),
            garden = Insights.garden(streak, today),
            streak = streak,
            points = points,
            mood = mood,
            speech = speech,
            recent = expensesUi.take(4),
            quickCategories = quick,
            todayHasEntry = todayHasEntry,
            nextCollectible = next,
            pointsToNext = ((next?.threshold ?: points) - points).coerceAtLeast(0),
            budgetUsed = budgetUsed,
            entriesThisMonth = stats.entries,
        )
    }
}

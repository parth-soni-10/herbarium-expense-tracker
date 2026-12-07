package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.Expense
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.domain.toUi
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ExpenseDayGroup(
    val epochDay: Long,
    val label: String,
    val totalMinor: Long,
    val items: List<ExpenseUi>,
)

@Immutable
data class MonthOption(val start: Long, val label: String)

@Immutable
data class HistoryUiState(
    val query: String = "",
    val categoryFilter: Long = 0L,
    val monthFilter: Long = 0L,
    val categories: List<Category> = emptyList(),
    val months: List<MonthOption> = emptyList(),
    val groups: List<ExpenseDayGroup> = emptyList(),
    val totalMinor: Long = 0L,
    val count: Int = 0,
    val allCount: Int = 0,
    val currency: Currency = Currency.INR,
    val loading: Boolean = true,
)

private data class Filters(val query: String, val category: Long, val month: Long)

class HistoryViewModel(private val container: AppContainer) : ViewModel() {

    private val query = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow(0L)
    private val monthFilter = MutableStateFlow(0L)

    private val filters = combine(query, categoryFilter, monthFilter) { q, c, m -> Filters(q, c, m) }

    private val _events = MutableSharedFlow<HistoryEvent>(extraBufferCapacity = 3)
    val events: SharedFlow<HistoryEvent> = _events

    val state: StateFlow<HistoryUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.settingsRepository.settings,
        filters,
    ) { expenses, categories, settings, filter ->
        build(expenses, categories, settings, filter)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setQuery(value: String) {
        query.value = value
    }

    fun setCategory(id: Long) {
        categoryFilter.value = id
    }

    fun setMonth(start: Long) {
        monthFilter.value = start
    }

    fun delete(expense: ExpenseUi) {
        viewModelScope.launch {
            container.expenseRepository.delete(expense.id)
            _events.emit(
                HistoryEvent(
                    message = container.voice.action((expense.id + expense.amountMinor).toInt()),
                    emoji = "🧺",
                ),
            )
        }
    }

    private fun build(
        expenses: List<Expense>,
        categories: List<Category>,
        settings: UserSettings,
        filter: Filters,
    ): HistoryUiState {
        val byId = categories.associateBy { it.id }
        val months = expenses
            .asSequence()
            .map { Dates.monthStart(it.epochDay) }
            .distinct()
            .sortedDescending()
            .take(24)
            .map { MonthOption(it, Dates.monthYear(it)) }
            .toList()

        val queryLower = filter.query.trim().lowercase()
        val monthStart = filter.month
        val monthEnd = if (monthStart > 0L) Dates.monthEndExclusive(monthStart) else Long.MAX_VALUE

        val filtered = ArrayList<Expense>(expenses.size)
        for (expense in expenses) {
            if (filter.category != 0L && expense.categoryId != filter.category) continue
            if (monthStart > 0L && (expense.epochDay < monthStart || expense.epochDay >= monthEnd)) continue
            if (queryLower.isNotEmpty()) {
                val categoryName = byId[expense.categoryId]?.name ?: ""
                if (!expense.note.lowercase().contains(queryLower) &&
                    !categoryName.lowercase().contains(queryLower)
                ) continue
            }
            filtered += expense
        }

        val grouped = LinkedHashMap<Long, ArrayList<ExpenseUi>>()
        var total = 0L
        for (expense in filtered) {
            total += expense.amountMinor
            grouped.getOrPut(expense.epochDay) { ArrayList(3) } += expense.toUi(byId[expense.categoryId])
        }
        val today = Dates.todayEpochDay()
        val groups = grouped.map { (day, items) ->
            ExpenseDayGroup(
                epochDay = day,
                label = Dates.friendlyDay(day, today),
                totalMinor = items.sumOf { it.amountMinor },
                items = items,
            )
        }

        return HistoryUiState(
            query = filter.query,
            categoryFilter = filter.category,
            monthFilter = filter.month,
            categories = categories,
            months = months,
            groups = groups,
            totalMinor = total,
            count = filtered.size,
            allCount = expenses.size,
            currency = settings.currency,
            loading = false,
        )
    }
}

@Immutable
data class HistoryEvent(val message: String, val emoji: String)

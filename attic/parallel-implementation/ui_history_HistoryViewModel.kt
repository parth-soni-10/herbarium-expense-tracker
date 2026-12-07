package com.herbarium.app.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Category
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
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HistoryFilters(
    val query: String = "",
    val categoryId: Long? = null,
    val thisMonthOnly: Boolean = false,
)

@Immutable
data class HistoryUiState(
    val currency: Currency = Currency.INR,
    val categories: List<Category> = emptyList(),
    val rows: List<ExpenseUi> = emptyList(),
    val totalMinor: Long = 0,
    val filters: HistoryFilters = HistoryFilters(),
    val monthLabel: String = "",
    val loading: Boolean = true,
)

class HistoryViewModel(private val container: AppContainer) : ViewModel() {

    private val filters = MutableStateFlow(HistoryFilters())
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val state: StateFlow<HistoryUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.settingsRepository.settings,
        filters,
        MutableStateFlow(Dates.todayEpochDay()),
    ) { expenses, categories, settings, currentFilters, today ->
        val byId = categories.associateBy { it.id }
        val monthStart = Dates.monthStart(today)
        val monthEnd = Dates.monthEndExclusive(today)
        val query = currentFilters.query.trim().lowercase()
        val filtered = ArrayList<ExpenseUi>(expenses.size)
        var total = 0L
        for (expense in expenses) {
            if (currentFilters.thisMonthOnly && (expense.epochDay < monthStart || expense.epochDay >= monthEnd)) continue
            if (currentFilters.categoryId != null && expense.categoryId != currentFilters.categoryId) continue
            val category = byId[expense.categoryId]
            if (query.isNotEmpty()) {
                val haystack = (expense.note + " " + (category?.name ?: "")).lowercase()
                if (!haystack.contains(query)) continue
            }
            filtered += expense.toUi(category)
            total += expense.amountMinor
        }
        HistoryUiState(
            currency = settings.currency,
            categories = categories,
            rows = filtered,
            totalMinor = total,
            filters = currentFilters,
            monthLabel = Dates.monthYear(today),
            loading = false,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setQuery(value: String) {
        filters.value = filters.value.copy(query = value)
    }

    fun setCategory(id: Long?) {
        filters.value = filters.value.copy(
            categoryId = if (filters.value.categoryId == id) null else id,
        )
    }

    fun toggleMonthOnly() {
        filters.value = filters.value.copy(thisMonthOnly = !filters.value.thisMonthOnly)
    }

    fun delete(expenseId: Long) {
        viewModelScope.launch {
            container.expenseRepository.delete(expenseId)
            _events.tryEmit(container.voice.action(expenseId.toInt()))
        }
    }
}

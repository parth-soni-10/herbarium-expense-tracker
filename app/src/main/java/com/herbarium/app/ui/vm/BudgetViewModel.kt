package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.BudgetJar
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.Insights
import com.herbarium.app.domain.MonthStats
import com.herbarium.app.domain.CategorySpend
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class BudgetUiState(
    val categories: List<Category> = emptyList(),
    val month: MonthStats = MonthStats(),
    val jars: List<BudgetJar> = emptyList(),
    val spends: List<CategorySpend> = emptyList(),
    val currency: Currency = Currency.INR,
    val loading: Boolean = true,
)

class BudgetViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 3)
    val events: SharedFlow<String> = _events

    val state: StateFlow<BudgetUiState> = combine(
        container.expenseRepository.categories,
        container.expenseRepository.expenses,
        container.settingsRepository.settings,
    ) { categories, expenses, settings ->
        val today = Dates.todayEpochDay()
        val start = Dates.monthStart(today)
        val end = Dates.monthEndExclusive(today)
        BudgetUiState(
            categories = categories,
            month = Insights.monthStats(expenses, categories, today),
            jars = Insights.jars(expenses, categories, start, end),
            spends = Insights.byCategory(expenses, categories, start, end),
            currency = settings.currency,
            loading = false,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetUiState())

    fun setBudget(categoryId: Long, minor: Long) {
        viewModelScope.launch {
            container.expenseRepository.setBudget(categoryId, minor)
            _events.emit(container.voice.action((categoryId + minor).toInt()))
        }
    }

    fun addCategory(name: String, emoji: String, minor: Long, paletteIndex: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            container.expenseRepository.addCategory(name, emoji, minor, paletteIndex)
            _events.emit("A new drawer, smelling of cedar.")
        }
    }

    fun restoreDefaultDrawers() {
        viewModelScope.launch {
            val names = container.expenseRepository.restoreDefaultDrawers()
            _events.emit(
                when {
                    names.isEmpty() -> "Every default drawer is already here."
                    names.size == 1 -> "${names.first()} is back. Nothing else moved."
                    else -> "${names.size} drawers are back. Nothing else moved."
                },
            )
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            val newHome = container.expenseRepository.deleteCategory(categoryId)
            _events.emit(
                if (newHome == null) {
                    "One drawer stays. It catches everything else."
                } else {
                    "Drawer removed. Entries tucked into $newHome."
                },
            )
        }
    }
}

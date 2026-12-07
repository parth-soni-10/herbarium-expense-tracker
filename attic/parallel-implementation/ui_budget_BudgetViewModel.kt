package com.herbarium.app.ui.budget

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.BudgetJar
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.Insights
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class BudgetUiState(
    val currency: Currency = Currency.INR,
    val categories: List<Category> = emptyList(),
    val jars: List<BudgetJar> = emptyList(),
    val totalBudgetMinor: Long = 0,
    val totalSpentMinor: Long = 0,
    val monthLabel: String = "",
    val loading: Boolean = true,
)

class BudgetViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val state: StateFlow<BudgetUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.settingsRepository.settings,
    ) { expenses, categories, settings ->
        val today = Dates.todayEpochDay()
        val start = Dates.monthStart(today)
        val end = Dates.monthEndExclusive(today)
        BudgetUiState(
            currency = settings.currency,
            categories = categories,
            jars = Insights.jars(expenses, categories, start, end),
            totalBudgetMinor = categories.sumOf { it.budgetMinor },
            totalSpentMinor = Insights.spentInRange(expenses, start, end),
            monthLabel = Dates.monthYear(today),
            loading = false,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetUiState())

    fun setBudget(categoryId: Long, minor: Long) {
        viewModelScope.launch {
            container.expenseRepository.setBudget(categoryId, minor)
            _events.tryEmit(container.voice.action(categoryId.toInt()))
        }
    }

    fun addCategory(name: String, emoji: String, budgetMinor: Long, paletteIndex: Int) {
        if (name.isBlank()) {
            _events.tryEmit("Give the new drawer a name first.")
            return
        }
        viewModelScope.launch {
            container.expenseRepository.addCategory(name, emoji, budgetMinor, paletteIndex)
            _events.tryEmit(container.voice.action(name.length))
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            container.expenseRepository.deleteCategory(categoryId)
            _events.tryEmit("Drawer removed. Its entries moved to Other.")
        }
    }
}

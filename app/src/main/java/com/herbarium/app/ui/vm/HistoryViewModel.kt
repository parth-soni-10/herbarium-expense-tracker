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
    val runningMinor: Long,
    val items: List<ExpenseUi>,
)

@Immutable
data class MonthOption(val start: Long, val label: String)

@Immutable
data class AccountOption(val id: Long, val label: String)

@Immutable
data class HistoryUiState(
    val query: String = "",
    val categoryFilter: Long = 0L,
    val monthFilter: Long = 0L,
    val accountFilter: Long = 0L,
    val typeFilter: Int = 0,
    val categories: List<Category> = emptyList(),
    val months: List<MonthOption> = emptyList(),
    val accounts: List<AccountOption> = emptyList(),
    val groups: List<ExpenseDayGroup> = emptyList(),
    val totalMinor: Long = 0L,
    val count: Int = 0,
    val allCount: Int = 0,
    val currency: Currency = Currency.INR,
    val loading: Boolean = true,
)

private data class Filters(
    val query: String,
    val category: Long,
    val month: Long,
    val account: Long,
    val type: Int,
)

class HistoryViewModel(private val container: AppContainer) : ViewModel() {

    private val query = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow(0L)
    private val monthFilter = MutableStateFlow(0L)
    private val accountFilter = MutableStateFlow(0L)
    private val typeFilter = MutableStateFlow(0)

    private val filters = combine(
        query,
        categoryFilter,
        monthFilter,
        accountFilter,
        typeFilter,
    ) { q, c, m, a, t -> Filters(q, c, m, a, t) }

    private val _events = MutableSharedFlow<HistoryEvent>(extraBufferCapacity = 3)
    val events: SharedFlow<HistoryEvent> = _events

    val state: StateFlow<HistoryUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.settingsRepository.settings,
        container.accountsRepository.accounts,
        filters,
    ) { expenses, categories, settings, accounts, filter ->
        build(expenses, categories, settings, accounts, filter)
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

    fun setAccount(id: Long) {
        accountFilter.value = id
    }

    fun setType(type: Int) {
        typeFilter.value = type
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
        accounts: List<com.herbarium.app.domain.Account>,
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
        val accountOptions = listOf(AccountOption(0L, "All accounts")) +
            accounts.map { AccountOption(it.id, "${it.emoji} ${it.name}") }

        val queryLower = filter.query.trim().lowercase()
        val monthStart = filter.month
        val monthEnd = if (monthStart > 0L) Dates.monthEndExclusive(monthStart) else Long.MAX_VALUE

        val filtered = ArrayList<Expense>(expenses.size)
        for (expense in expenses) {
            if (filter.category != 0L && expense.categoryId != filter.category) continue
            if (filter.account != 0L && expense.accountId != filter.account) continue
            if (filter.type == 1 && expense.isIncome) continue
            if (filter.type == 2 && !expense.isIncome) continue
            if (monthStart > 0L && (expense.epochDay < monthStart || expense.epochDay >= monthEnd)) continue
            if (queryLower.isNotEmpty()) {
                val categoryName = byId[expense.categoryId]?.name ?: ""
                if (!expense.note.lowercase().contains(queryLower) &&
                    !categoryName.lowercase().contains(queryLower)
                ) continue
            }
            filtered += expense
        }

        // Cumulative net across all entries, so the balance beside each day reflects the
        // ledger's running position rather than only that day's spending.
        val runningByDay = LinkedHashMap<Long, Long>()
        var running = 0L
        for (expense in expenses.sortedBy { it.epochDay }) {
            running += if (expense.isIncome) expense.amountMinor else -expense.amountMinor
            runningByDay[expense.epochDay] = running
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
                runningMinor = runningByDay[day] ?: 0L,
                items = items,
            )
        }

        return HistoryUiState(
            query = filter.query,
            categoryFilter = filter.category,
            monthFilter = filter.month,
            accountFilter = filter.account,
            typeFilter = filter.type,
            categories = categories,
            months = months,
            accounts = accountOptions,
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

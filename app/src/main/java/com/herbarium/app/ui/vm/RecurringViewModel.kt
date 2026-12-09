package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.Frequency
import com.herbarium.app.domain.Recurring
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
data class RecurringRow(
    val item: Recurring,
    val category: Category?,
    val account: Account?,
    val nextLabel: String,
    val overdue: Boolean,
    val dueSoon: Boolean,
)

@Immutable
data class RecurringSuggestion(
    val title: String,
    val amountMinor: Long,
    val categoryId: Long,
    val accountId: Long,
    val note: String,
    val seen: Int,
    val frequency: Frequency,
)

@Immutable
data class RecurringUiState(
    val currency: Currency = Currency.INR,
    val rows: List<RecurringRow> = emptyList(),
    val suggestions: List<RecurringSuggestion> = emptyList(),
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val overdueCount: Int = 0,
    val dueSoonCount: Int = 0,
    val monthlyEstimateMinor: Long = 0,
    val loading: Boolean = true,
)

sealed interface RecurringEvent {
    data class Paid(val title: String, val message: String) : RecurringEvent
    data class Message(val text: String) : RecurringEvent
}

class RecurringViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<RecurringEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<RecurringEvent> = _events

    val state: StateFlow<RecurringUiState> = combine(
        container.recurringRepository.items,
        container.expenseRepository.categories,
        container.accountsRepository.accounts,
        container.settingsRepository.settings,
        container.expenseRepository.expenses,
    ) { items, categories, accounts, settings, expenses ->
        val today = Dates.todayEpochDay()
        val categoryById = categories.associateBy { it.id }
        val accountById = accounts.associateBy { it.id }
        val rows = items.map { item ->
            RecurringRow(
                item = item,
                category = categoryById[item.categoryId],
                account = accountById[item.accountId],
                nextLabel = Dates.friendlyDay(item.nextEpochDay, today),
                overdue = item.isOverdue(today),
                dueSoon = item.isDueSoon(today, 3),
            )
        }
        RecurringUiState(
            currency = settings.currency,
            rows = rows,
            suggestions = suggestions(expenses, items),
            categories = categories,
            accounts = accounts,
            overdueCount = rows.count { it.overdue },
            dueSoonCount = rows.count { it.dueSoon && !it.overdue },
            monthlyEstimateMinor = monthlyEstimate(items),
            loading = false,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecurringUiState())

    /**
     * Looks for the same note and drawer showing up in two different months. Kept deliberately
     * conservative: no notes, income and one-off amounts never become suggestions.
     */
    private fun suggestions(
        expenses: List<com.herbarium.app.domain.Expense>,
        existing: List<Recurring>,
    ): List<RecurringSuggestion> {
        val taken = existing.map { it.title.trim().lowercase() }.toHashSet()
        return expenses
            .asSequence()
            .filter { !it.isIncome && it.note.trim().length >= 3 && it.amountMinor > 0L }
            .groupBy { it.note.trim().lowercase() to it.categoryId }
            .values
            .mapNotNull { group ->
                if (group.size < 2) return@mapNotNull null
                val days = group.map { it.epochDay }.sorted()
                if (days.last() - days.first() < 18L) return@mapNotNull null
                val latest = group.maxByOrNull { it.epochDay } ?: return@mapNotNull null
                val title = latest.note.trim()
                if (title.lowercase() in taken) return@mapNotNull null
                val average = group.sumOf { it.amountMinor } / group.size
                RecurringSuggestion(
                    title = title.take(40),
                    amountMinor = average,
                    categoryId = latest.categoryId,
                    accountId = latest.accountId,
                    note = latest.note,
                    seen = group.size,
                    frequency = Frequency.MONTHLY,
                )
            }
            .sortedByDescending { it.seen }
            .take(3)
            .toList()
    }

    private fun monthlyEstimate(items: List<Recurring>): Long {
        var monthly = 0L
        for (item in items) {
            if (!item.isActive) continue
            monthly += when (item.frequency) {
                Frequency.DAILY -> item.amountMinor * 30
                Frequency.WEEKLY -> item.amountMinor * 4
                Frequency.FORTNIGHTLY -> item.amountMinor * 2
                Frequency.MONTHLY -> item.amountMinor
                Frequency.YEARLY -> item.amountMinor / 12
            }
        }
        return monthly
    }

    fun save(
        id: Long,
        title: String,
        amountMinor: Long,
        categoryId: Long,
        accountId: Long,
        frequency: Frequency,
        nextEpochDay: Long,
        note: String,
        createdAt: Long,
    ) {
        if (title.isBlank() || amountMinor <= 0L || categoryId <= 0L || accountId <= 0L) {
            viewModelScope.launch { _events.emit(RecurringEvent.Message("Add a name, amount, drawer and account.")) }
            return
        }
        viewModelScope.launch {
            val dayOfMonth = Dates.civilFromDays(nextEpochDay)[2]
            container.recurringRepository.save(
                Recurring(
                    id = id,
                    title = title,
                    amountMinor = amountMinor,
                    categoryId = categoryId,
                    accountId = accountId,
                    frequency = frequency,
                    dayOfMonth = dayOfMonth,
                    nextEpochDay = nextEpochDay,
                    note = note,
                    isActive = true,
                    createdAt = createdAt,
                ),
            )
            container.reminders.scheduleBillCheck()
            _events.emit(RecurringEvent.Message(if (id == 0L) "Added to the bill shelf." else "Schedule updated."))
        }
    }

    fun pay(id: Long) {
        viewModelScope.launch {
            val result = container.recurringRepository.pay(id)
            if (result == null) {
                _events.emit(RecurringEvent.Message("That payment could not be written."))
            } else {
                _events.emit(
                    RecurringEvent.Paid(
                        result.title,
                        "Paid ${result.title}. Next is ${Dates.friendlyDay(result.nextEpochDay)}.",
                    ),
                )
            }
        }
    }

    fun skip(id: Long) {
        viewModelScope.launch {
            val next = container.recurringRepository.skip(id)
            _events.emit(
                RecurringEvent.Message(
                    if (next != null) "Skipped. Next is ${Dates.friendlyDay(next)}." else "Could not find that bill.",
                ),
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            container.recurringRepository.delete(id)
            _events.emit(RecurringEvent.Message("Removed from the shelf. Its past entries stay."))
        }
    }
}

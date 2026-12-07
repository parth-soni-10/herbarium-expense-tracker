package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.Category
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class AddUiState(
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val currency: Currency = Currency.INR,
    val amount: String = "",
    val selectedCategoryId: Long = 0L,
    val selectedAccountId: Long = 0L,
    val note: String = "",
    val epochDay: Long = Dates.todayEpochDay(),
    val editingId: Long = 0L,
    val loaded: Boolean = false,
    val saving: Boolean = false,
    val haptics: Boolean = true,
)

sealed interface AddEvent {
    data class Saved(val isNew: Boolean, val message: String) : AddEvent
    data object Invalid : AddEvent
}

class AddViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(AddUiState())
    val state: StateFlow<AddUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<AddEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<AddEvent> = _events

    init {
        viewModelScope.launch {
            container.expenseRepository.categories.collect { categories ->
                _state.update { current ->
                    val selected = current.selectedCategoryId.takeIf { id -> categories.any { it.id == id } }
                        ?: categories.firstOrNull()?.id ?: 0L
                    current.copy(categories = categories, selectedCategoryId = selected)
                }
            }
        }
        viewModelScope.launch {
            container.settingsRepository.settings.collect { settings ->
                _state.update {
                    it.copy(
                        currency = settings.currency,
                        haptics = settings.haptics,
                        selectedAccountId = if (it.selectedAccountId <= 0L) settings.lastAccountId else it.selectedAccountId,
                    )
                }
            }
        }
        viewModelScope.launch {
            container.accountsRepository.accounts.collect { accounts ->
                _state.update { current ->
                    val selected = current.selectedAccountId.takeIf { id -> accounts.any { it.id == id } }
                        ?: accounts.firstOrNull()?.id ?: 1L
                    current.copy(accounts = accounts, selectedAccountId = selected)
                }
            }
        }
    }

    fun load(expenseId: Long) {
        if (expenseId <= 0L || _state.value.loaded) return
        viewModelScope.launch {
            val expense = container.expenseRepository.byId(expenseId) ?: return@launch
            _state.update {
                it.copy(
                    amount = Money.centsToInput(expense.amountMinor),
                    selectedCategoryId = expense.categoryId,
                    selectedAccountId = expense.accountId,
                    note = expense.note,
                    epochDay = expense.epochDay,
                    editingId = expense.id,
                    loaded = true,
                )
            }
        }
    }

    fun selectCategory(categoryId: Long) {
        if (categoryId <= 0L) return
        _state.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun selectAccount(accountId: Long) {
        if (accountId <= 0L) return
        _state.update { it.copy(selectedAccountId = accountId) }
    }

    fun preselectAccount(accountId: Long) {
        if (accountId <= 0L) return
        _state.update { if (it.editingId == 0L) it.copy(selectedAccountId = accountId) else it }
    }

    fun preselect(categoryId: Long) {
        if (categoryId <= 0L) return
        _state.update { if (it.editingId == 0L) it.copy(selectedCategoryId = categoryId) else it }
    }

    fun key(key: String) {
        val current = _state.value.amount
        val next = when (key) {
            "⌫" -> current.dropLast(1)
            "." -> if (current.contains('.')) current else if (current.isEmpty()) "0." else "$current."
            else -> {
                val decimals = current.substringAfter('.', "").length
                if (current.contains('.') && decimals >= 2) current
                else if (!current.contains('.') && current.replace(".", "").length >= 7) current
                else if (current == "0") key else current + key
            }
        }
        _state.update { it.copy(amount = next) }
    }

    fun setNote(note: String) = _state.update { it.copy(note = note.take(120)) }

    fun shiftDate(days: Long) {
        _state.update {
            val today = Dates.todayEpochDay()
            val next = (it.epochDay + days).coerceAtMost(today)
            it.copy(epochDay = next)
        }
    }

    fun save() {
        val current = _state.value
        val minor = Money.parseToMinor(current.amount) ?: 0L
        if (minor <= 0L || current.selectedCategoryId <= 0L || current.saving) {
            viewModelScope.launch { _events.emit(AddEvent.Invalid) }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val account = current.accounts.firstOrNull { it.id == current.selectedAccountId }
            val result = container.expenseRepository.save(
                id = current.editingId,
                amountMinor = minor,
                categoryId = current.selectedCategoryId,
                note = current.note,
                epochDay = current.epochDay,
                accountId = current.selectedAccountId,
                giftCardLast4 = account?.last4 ?: "",
            )
            container.settingsRepository.setLastAccount(current.selectedAccountId)
            _state.update { it.copy(saving = false) }
            if (result.id > 0L) {
                val message = if (result.isNew) {
                    container.voice.log((minor + current.epochDay).toInt())
                } else {
                    container.voice.action((minor + current.epochDay).toInt())
                }
                _events.emit(AddEvent.Saved(result.isNew, message))
            } else {
                _events.emit(AddEvent.Invalid)
            }
        }
    }
}

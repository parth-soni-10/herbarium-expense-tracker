package com.herbarium.app.ui.add

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Category
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class AddUiState(
    val categories: List<Category> = emptyList(),
    val currency: Currency = Currency.INR,
    val amountText: String = "",
    val categoryId: Long? = null,
    val note: String = "",
    val epochDay: Long = Dates.todayEpochDay(),
    val editing: Boolean = false,
    val saving: Boolean = false,
    val ready: Boolean = false,
) {
    val amountMinor: Long get() = Money.parseToMinor(amountText) ?: 0L
    val canSave: Boolean get() = amountMinor > 0 && categoryId != null && !saving
}

sealed interface AddEvent {
    data class Saved(val isNew: Boolean, val celebration: Boolean, val message: String) : AddEvent
    data class Problem(val message: String) : AddEvent
}

class AddViewModel(private val container: AppContainer) : ViewModel() {

    private val draft = MutableStateFlow(AddUiState())
    private val _events = MutableSharedFlow<AddEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<AddEvent> = _events.asSharedFlow()

    private var editingId: Long? = null
    private var preselectedCategory: Long? = null
    private var loaded = false

    val state: StateFlow<AddUiState> = combine(
        draft,
        container.expenseRepository.categories,
        container.settingsRepository.settings,
    ) { d, categories, settings ->
        val available = categories
        var category = d.categoryId
        if (category == null || available.none { it.id == category }) {
            category = preselectedCategory
                ?.takeIf { id -> available.any { it.id == id } }
                ?: available.firstOrNull()?.id
        }
        d.copy(
            categories = available,
            currency = settings.currency,
            categoryId = category,
            ready = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddUiState())

    fun preselect(categoryId: Long?) {
        if (categoryId == null || editingId != null) return
        preselectedCategory = categoryId
        draft.update { it.copy(categoryId = categoryId) }
    }

    fun load(expenseId: Long) {
        if (loaded || expenseId <= 0L) return
        loaded = true
        viewModelScope.launch {
            val expense = container.expenseRepository.byId(expenseId) ?: return@launch
            editingId = expense.id
            draft.update {
                it.copy(
                    amountText = Money.centsToInput(expense.amountMinor),
                    categoryId = expense.categoryId,
                    note = expense.note,
                    epochDay = expense.epochDay,
                    editing = true,
                )
            }
        }
    }

    fun pressDigit(digit: Char) {
        draft.update { s ->
            if (s.amountText.length >= 8) return@update s
            val text = s.amountText
            if (digit == '0' && text == "0") return@update s
            val next = when {
                text == "0" -> digit.toString()
                else -> text + digit
            }
            s.copy(amountText = next)
        }
    }

    fun pressDecimal() {
        draft.update { s ->
            if (s.currency.decimals == 0) return@update s
            if (s.amountText.contains('.')) return@update s
            s.copy(amountText = if (s.amountText.isEmpty()) "0." else s.amountText + ".")
        }
    }

    fun backspace() {
        draft.update { s ->
            s.copy(amountText = s.amountText.dropLast(1))
        }
    }

    fun clearAmount() {
        draft.update { it.copy(amountText = "") }
    }

    fun selectCategory(id: Long) {
        draft.update { it.copy(categoryId = id) }
    }

    fun setNote(note: String) {
        draft.update { it.copy(note = note.take(140)) }
    }

    fun shiftDate(days: Int) {
        draft.update { s ->
            val today = Dates.todayEpochDay()
            val next = (s.epochDay + days).coerceIn(today - 730, today)
            s.copy(epochDay = next)
        }
    }

    fun today() {
        draft.update { it.copy(epochDay = Dates.todayEpochDay()) }
    }

    fun save() {
        val snapshot = state.value
        if (snapshot.amountMinor <= 0) {
            _events.tryEmit(AddEvent.Problem("Add an amount first, then I will tuck it away."))
            return
        }
        val categoryId = snapshot.categoryId
        if (categoryId == null) {
            _events.tryEmit(AddEvent.Problem("Pick a drawer for this expense."))
            return
        }
        if (snapshot.saving) return
        draft.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                container.expenseRepository.save(
                    id = editingId ?: 0L,
                    amountMinor = snapshot.amountMinor,
                    categoryId = categoryId,
                    note = snapshot.note,
                    epochDay = snapshot.epochDay,
                )
            }
            draft.update { it.copy(saving = false) }
            if (result.id > 0L) {
                val seed = (snapshot.amountMinor + snapshot.epochDay).toInt()
                val message = if (result.isNew) {
                    container.voice.log(seed)
                } else {
                    container.voice.action(seed)
                }
                val celebrate = result.isNew && snapshot.amountMinor >= 100_000
                _events.tryEmit(AddEvent.Saved(result.isNew, celebrate, message))
            } else {
                _events.tryEmit(AddEvent.Problem("That did not save. The drawer is stuck, try once more?"))
            }
        }
    }
}

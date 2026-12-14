package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.ParsedEntry
import com.herbarium.app.domain.QuickEntryParser
import com.herbarium.app.util.Currency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ScribbleUiState(
    val text: String = "",
    val parsed: ParsedEntry = ParsedEntry(),
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val currency: Currency = Currency.INR,
    val saving: Boolean = false,
) {
    val canSave: Boolean get() = parsed.amountMinor > 0 && parsed.categoryId != null && parsed.accountId != null
}

sealed interface ScribbleEvent {
    data class Saved(val message: String) : ScribbleEvent
    data class Problem(val message: String) : ScribbleEvent
}

class ScribbleViewModel(private val container: AppContainer) : ViewModel() {

    private data class Draft(val text: String = "", val chosenCategoryId: Long? = null)

    private val draft = MutableStateFlow(Draft())
    private val saving = MutableStateFlow(false)
    private val _events = MutableSharedFlow<ScribbleEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ScribbleEvent> = _events

    val state: StateFlow<ScribbleUiState> = combine(
        draft,
        container.expenseRepository.categories,
        container.accountsRepository.accounts,
        container.settingsRepository.settings,
        saving,
    ) { draft, categories, accounts, settings, isSaving ->
        val text = draft.text
        val availableAccounts = accounts.filter { !it.isArchived }
        val parsed = if (text.isBlank()) {
            ParsedEntry()
        } else {
            QuickEntryParser.parse(text, categories, availableAccounts, settings.currency)
        }
        val withDefaults = parsed.copy(
            categoryId = draft.chosenCategoryId
                ?: parsed.categoryId
                ?: categories.firstOrNull { it.id == settings.lastCategoryId }?.id
                ?: categories.firstOrNull()?.id,
            accountId = parsed.accountId
                ?: availableAccounts.firstOrNull { it.id == settings.lastAccountId }?.id
                ?: availableAccounts.firstOrNull()?.id,
        )
        ScribbleUiState(
            text = text,
            parsed = withDefaults,
            categories = categories,
            accounts = availableAccounts,
            currency = settings.currency,
            saving = isSaving,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScribbleUiState())

    /** The text updates the preview, but a drawer picked by hand stays picked. */
    fun setText(value: String) = draft.update { it.copy(text = value.take(300)) }

    fun chooseCategory(categoryId: Long) = draft.update { it.copy(chosenCategoryId = categoryId) }

    fun save() {
        val current = state.value
        val parsed = current.parsed
        if (parsed.amountMinor <= 0L || parsed.categoryId == null) {
            viewModelScope.launch { _events.emit(ScribbleEvent.Problem("Add an amount and a drawer.")) }
            return
        }
        saving.value = true
        viewModelScope.launch {
            val account = current.accounts.firstOrNull { it.id == parsed.accountId }
            val result = container.expenseRepository.save(
                id = 0L,
                amountMinor = parsed.amountMinor,
                categoryId = parsed.categoryId,
                note = parsed.note,
                epochDay = parsed.epochDay,
                accountId = parsed.accountId ?: 1L,
                giftCardLast4 = account?.last4 ?: "",
                isIncome = parsed.isIncome,
            )
            saving.value = false
            if (result.id > 0L) {
                container.settingsRepository.setLastAccount(parsed.accountId ?: 1L)
                container.settingsRepository.setLastCategory(parsed.categoryId)
                val message = container.voice.log((parsed.amountMinor + parsed.epochDay).toInt())
                container.notificationDao.insert(
                    com.herbarium.app.data.db.NotificationEntity(
                        title = if (parsed.isIncome) "Income scribbled in" else "Scribble tucked in",
                        body = message,
                        kind = "ledger",
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                _events.emit(ScribbleEvent.Saved(message))
            } else {
                _events.emit(ScribbleEvent.Problem("The ledger did not accept that one."))
            }
        }
    }
}

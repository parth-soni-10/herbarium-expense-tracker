package com.herbarium.app.ui.vm

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.data.prefs.ThemeMode
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Category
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
import kotlinx.coroutines.withContext

@Immutable
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val categories: List<Category> = emptyList(),
    val expenseCount: Int = 0,
    val busy: Boolean = false,
)

sealed interface SettingsEvent {
    data class Message(val text: String, val emoji: String = "🌿") : SettingsEvent
    data class Exported(val count: Int) : SettingsEvent
    data class PinResult(val success: Boolean, val message: String) : SettingsEvent
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val busy = MutableStateFlow(false)

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SettingsEvent> = _events

    val state: StateFlow<SettingsUiState> = combine(
        container.settingsRepository.settings,
        container.expenseRepository.categories,
        container.expenseRepository.expenses,
        busy,
    ) { settings, categories, expenses, isBusy ->
        SettingsUiState(settings, categories, expenses.size, isBusy)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { container.settingsRepository.setTheme(mode) }
    }

    fun setCurrency(currency: Currency) {
        viewModelScope.launch { container.settingsRepository.setCurrency(currency) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setHaptics(enabled) }
    }

    fun setReminders(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                container.settingsRepository.setReminders(enabled, hour, minute)
                if (enabled) container.reminders.schedule(hour, minute) else container.reminders.cancel()
            }
            _events.emit(SettingsEvent.Message(container.voice.action(hour + if (enabled) 1 else 0), "🔔"))
        }
    }

    fun setBillReminders(enabled: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                container.settingsRepository.setBillReminders(enabled)
                if (enabled) container.reminders.scheduleBillCheck() else container.reminders.cancelBillCheck()
            }
            _events.emit(
                SettingsEvent.Message(
                    if (enabled) "Bill reminders on. I will watch the calendar." else "Bill reminders off. The ledger keeps them.",
                    "🧾",
                ),
            )
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { container.settingsRepository.setPin(pin) }
            container.sessionUnlocked.value = true
            _events.emit(SettingsEvent.PinResult(true, container.voice.action(pin.length * 7)))
        }
    }

    fun changePin(current: String, newPin: String) {
        viewModelScope.launch {
            val settings = state.value.settings
            val ok = withContext(Dispatchers.IO) {
                if (!container.settingsRepository.verifyPin(current, settings)) {
                    false
                } else {
                    container.settingsRepository.setPin(newPin)
                    true
                }
            }
            if (!ok) {
                _events.emit(SettingsEvent.PinResult(false, "That does not match the current PIN."))
                return@launch
            }
            _events.emit(SettingsEvent.PinResult(true, "PIN updated. The door is snug."))
        }
    }

    fun removePin(current: String) {
        viewModelScope.launch {
            val settings = state.value.settings
            val ok = withContext(Dispatchers.IO) {
                if (!container.settingsRepository.verifyPin(current, settings)) {
                    false
                } else {
                    container.settingsRepository.clearPin()
                    true
                }
            }
            if (!ok) {
                _events.emit(SettingsEvent.PinResult(false, "That does not match the current PIN."))
                return@launch
            }
            container.sessionUnlocked.value = true
            _events.emit(SettingsEvent.Message("PIN removed. The apothecary is open.", "🔓"))
        }
    }

    fun lockNow() {
        container.sessionUnlocked.value = false
    }

    fun export(resolver: ContentResolver, uri: Uri) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val categories = container.expenseRepository.categoriesNow().associateBy { it.id }
                    val rows = container.expenseRepository.allForExport().map { it.toUi(categories[it.categoryId]) }
                    container.csvExporter.write(resolver, uri, rows, state.value.settings.currency)
                }
            }
            busy.value = false
            result.onSuccess { count ->
                _events.emit(SettingsEvent.Exported(count))
            }.onFailure {
                _events.emit(SettingsEvent.Message("The export stumbled. Try another folder.", "😅"))
            }
        }
    }

    fun seedSamples() {
        viewModelScope.launch {
            busy.value = true
            withContext(Dispatchers.IO) {
                container.expenseRepository.seedSamples(Dates.todayEpochDay())
                container.settingsRepository.markSeeded()
            }
            busy.value = false
            _events.emit(SettingsEvent.Message(container.voice.log(91), "🌱"))
        }
    }

    fun clearSamples() {
        viewModelScope.launch {
            busy.value = true
            withContext(Dispatchers.IO) { container.expenseRepository.clearExpenses() }
            busy.value = false
            _events.emit(SettingsEvent.Message("The sample herbs are swept away.", "🧹"))
        }
    }

    fun resetEverything() {
        viewModelScope.launch {
            busy.value = true
            runCatching {
                container.rewardRepository.reset()
                container.recurringRepository.clear()
                container.accountsRepository.reset()
                container.settingsRepository.setSeeded(false)
            }
            busy.value = false
            _events.emit(SettingsEvent.Message(container.voice.action(404), "🫙"))
        }
    }
}

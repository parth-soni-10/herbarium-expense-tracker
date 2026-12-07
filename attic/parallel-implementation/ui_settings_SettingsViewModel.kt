package com.herbarium.app.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.data.prefs.ThemeMode
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.toUi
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
import kotlinx.coroutines.withContext

@Immutable
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val entries: Int = 0,
    val loading: Boolean = true,
)

@Immutable
data class SettingsMessage(val text: String, val emoji: String = "🌿")

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<SettingsMessage>(extraBufferCapacity = 4)
    val events: SharedFlow<SettingsMessage> = _events.asSharedFlow()

    val state: StateFlow<SettingsUiState> = combine(
        container.settingsRepository.settings,
        container.expenseRepository.expenses,
    ) { settings, expenses ->
        SettingsUiState(settings = settings, entries = expenses.size, loading = false)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setCurrency(currency: Currency) {
        viewModelScope.launch {
            container.settingsRepository.setCurrency(currency)
            _events.tryEmit(SettingsMessage("Currency set to ${currency.code} ${currency.symbol}"))
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch {
            container.settingsRepository.setTheme(mode)
            _events.tryEmit(SettingsMessage("Theme saved. ${if (mode == ThemeMode.DARK) "Lanterns lit." else "Sunlight it is."}", "🏮"))
        }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setHaptics(enabled) }
    }

    fun setReminders(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            container.settingsRepository.setReminders(enabled, hour, minute)
            withContext(Dispatchers.IO) {
                if (enabled) container.reminders.schedule(hour, minute) else container.reminders.cancel()
            }
            val hh = ((hour + 11) % 12 + 1).toString()
            val ampm = if (hour < 12) "am" else "pm"
            _events.tryEmit(
                SettingsMessage(
                    if (enabled) "Reminders on at $hh:${
                        minute.toString().padStart(2, '0')
                    } $ampm. I will whisper." else "Reminders off. The lantern will wait.",
                    if (enabled) "🔔" else "🌙",
                ),
            )
        }
    }

    fun setPin(pin: String) {
        if (pin.length < 4) {
            _events.tryEmit(SettingsMessage("Use at least 4 digits for the door.", "🔐"))
            return
        }
        viewModelScope.launch {
            container.settingsRepository.setPin(pin)
            container.sessionUnlocked.value = true
            _events.tryEmit(SettingsMessage(container.voice.action(pin.length), "🔐"))
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            container.settingsRepository.clearPin()
            container.sessionUnlocked.value = true
            _events.tryEmit(SettingsMessage("The PIN is gone. The door swings open.", "🌿"))
        }
    }

    fun exportCsv(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            val rows = withContext(Dispatchers.IO) {
                val categories = container.expenseRepository.categoriesNow().associateBy { it.id }
                container.expenseRepository.allForExport().map { it.toUi(categories[it.categoryId]) }
            }
            if (rows.isEmpty()) {
                _events.tryEmit(SettingsMessage("Nothing to export yet. Log a tiny expense first.", "🍃"))
                return@launch
            }
            val count = runCatching {
                container.csvExporter.write(
                    resolver = resolver,
                    uri = uri,
                    rows = rows,
                    currency = state.value.settings.currency,
                )
            }.getOrElse {
                _events.tryEmit(SettingsMessage("The export basket tipped over. Try again.", "🧺"))
                return@launch
            }
            _events.tryEmit(SettingsMessage("Exported $count herbs to CSV.", "📜"))
        }
    }

    fun seedSamples() {
        viewModelScope.launch {
            val count = container.expenseRepository.seedSamples(Dates.todayEpochDay())
            container.settingsRepository.markSeeded()
            _events.tryEmit(SettingsMessage("Tucked $count sample entries into the ledger.", "🌱"))
        }
    }

    fun clearExpenses() {
        viewModelScope.launch {
            container.expenseRepository.clearExpenses()
            _events.tryEmit(SettingsMessage("All entries swept away. A clean counter.", "🧹"))
        }
    }

    fun resetEverything() {
        viewModelScope.launch {
            container.rewardRepository.reset()
            container.sessionUnlocked.value = true
            _events.tryEmit(SettingsMessage("A fresh apothecary. All jars washed and re-labelled.", "🍶"))
        }
    }
}

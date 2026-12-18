package com.herbarium.app.ui.vm

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.data.prefs.ThemeMode
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.data.prefs.VoiceTone
import com.herbarium.app.data.prefs.normalizeUserName
import com.herbarium.app.data.repo.CsvCurrencyMismatchException
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.BudgetPeriod
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.defaultAccountId
import com.herbarium.app.domain.CollectibleKind
import com.herbarium.app.domain.RewardCatalog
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
import kotlinx.coroutines.flow.first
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
    val unlockedOutfits: List<String> = emptyList(),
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
        container.rewardRepository.unlocks,
    ) { settings, categories, expenses, isBusy, unlocks ->
        SettingsUiState(
            settings = settings,
            categories = categories,
            expenseCount = expenses.size,
            busy = isBusy,
            unlockedOutfits = RewardCatalog.collectibles
                .filter { it.kind == CollectibleKind.OUTFIT && it.id in unlocks }
                .map { it.id },
        )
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

    fun setUserName(name: String) {
        val clean = normalizeUserName(name)
        viewModelScope.launch {
            container.settingsRepository.setUserName(clean)
            _events.emit(SettingsEvent.Message("Hello, $clean.", "🌿"))
        }
    }

    fun setMascot(name: String, tone: VoiceTone, outfit: String) {
        viewModelScope.launch {
            container.settingsRepository.setMascot(name, tone, outfit)
            _events.emit(SettingsEvent.Message("Maomao has a new look. Hello, $name.", "🌿"))
        }
    }

    fun setBudgetPeriod(period: BudgetPeriod, paydayDay: Int) {
        viewModelScope.launch {
            container.settingsRepository.setBudgetPeriod(period, paydayDay)
            _events.emit(SettingsEvent.Message("Budget window set to ${period.label}.", "🫙"))
        }
    }

    fun togglePinnedCategory(categoryId: Long) {
        val current = state.value.settings.pinnedCategoryIds
            .split(',')
            .mapNotNull { it.toLongOrNull() }
            .toMutableSet()
        if (!current.add(categoryId)) current.remove(categoryId)
        viewModelScope.launch {
            container.settingsRepository.setPinnedCategories(current.joinToString(","))
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val current = state.value.settings
            val seed = Dates.todayEpochDay().toInt()
            val shown = withContext(Dispatchers.IO) {
                container.reminders.notifyNow(
                    name = current.mascotName,
                    line = container.voice.reminder(seed),
                )
            }
            // Say so when Android blocks the note, instead of claiming it was sent.
            _events.emit(
                if (shown) {
                    SettingsEvent.Message("A test note is on its way.", "🔔")
                } else {
                    SettingsEvent.Message(
                        "Notifications are off for Herbarium. Allow them in your phone settings, then try again.",
                        "🌙",
                    )
                },
            )
        }
    }

    fun exportBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { container.backupRepository.exportJson() }
                val written = withContext(Dispatchers.IO) {
                    val stream = resolver.openOutputStream(uri) ?: return@withContext false
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                    true
                }
                // A picker can hand back a URI that opens no stream. Say so; do not
                // tell the person a backup exists when nothing was written.
                if (!written) {
                    _events.emit(SettingsEvent.Message("The backup was not written. Pick another folder.", "💾"))
                    return@runCatching
                }
                _events.emit(SettingsEvent.Message("Backup written. Keep it somewhere safe.", "💾"))
            }.onFailure {
                _events.emit(SettingsEvent.Message("The backup was not written. Pick another folder.", "💾"))
            }
        }
    }

    fun importBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                } ?: error("empty")
                // The restore writes into the account in use when it starts: the last one
                // used, or the first one shown when none was used yet (never a seed id).
                val accountId = state.value.settings.lastAccountId.takeIf { it > 0L }
                    ?: defaultAccountId(container.accountsRepository.accounts.first())
                val result = withContext(Dispatchers.IO) {
                    container.backupRepository.importJson(text, targetAccountId = accountId)
                }
                // A restore that could not read a row must say so, by table name.
                val lost = if (result.dropped.isEmpty()) {
                    ""
                } else {
                    " ${result.droppedTotal} rows could not be read and were left out: " +
                        result.dropped.entries.joinToString(", ") { "${it.key} ${it.value}" } + "."
                }
                _events.emit(
                    SettingsEvent.Message(
                        "Backup merged: ${result.added} added, ${result.skipped} kept.$lost",
                        "🧺",
                    ),
                )
            }.onFailure {
                _events.emit(SettingsEvent.Message("That file is not a Herbarium backup.", "🍵"))
            }
        }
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
                    container.settingsRepository.setBiometricEnabled(false)
                    true
                }
            }
            if (!ok) {
                _events.emit(SettingsEvent.PinResult(false, "That does not match the current PIN."))
                return@launch
            }
            container.sessionUnlocked.value = true
            // A PIN result closes the dialog; a plain message would leave it open.
            _events.emit(SettingsEvent.PinResult(true, "PIN removed. The apothecary is open."))
        }
    }

    fun lockNow() {
        container.sessionUnlocked.value = false
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setBiometricEnabled(enabled)
            _events.emit(
                SettingsEvent.Message(
                    if (enabled) {
                        "Fingerprint is on. A touch opens the door."
                    } else {
                        "Fingerprint is off. The PIN still opens the door."
                    },
                    if (enabled) "👆" else "🔢",
                ),
            )
        }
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
                // A null count means the file could not be opened, so nothing was written.
                if (count == null) {
                    _events.emit(SettingsEvent.Message("The export did not write a file. Try another folder.", "😅"))
                } else {
                    _events.emit(SettingsEvent.Exported(count))
                }
            }.onFailure {
                _events.emit(SettingsEvent.Message("The export did not write a file. Try another folder.", "😅"))
            }
        }
    }

    fun importCsv(resolver: ContentResolver, uri: Uri) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            val result = runCatching {
                val text = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                } ?: error("empty")
                val currency = state.value.settings.currency
                val entries = container.csvImporter.parse(text, currency)
                withContext(Dispatchers.IO) {
                    container.expenseRepository.importCsv(entries, state.value.settings.lastAccountId)
                }
            }
            busy.value = false
            result.onSuccess { count ->
                _events.emit(
                    SettingsEvent.Message(
                        "CSV merged: ${count.added} added, ${count.skipped} kept.",
                        "📜",
                    ),
                )
            }.onFailure { error ->
                val message = if (error is CsvCurrencyMismatchException) {
                    "This CSV uses ${error.found}, but your currency is ${error.expected.code}. Nothing was imported."
                } else {
                    "That file is not a Herbarium CSV."
                }
                _events.emit(SettingsEvent.Message(message, "🍵"))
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

    fun resetEverything() {
        viewModelScope.launch {
            busy.value = true
            runCatching {
                container.wipeRecords()
                container.settingsRepository.setSeeded(false)
            }
            busy.value = false
            _events.emit(SettingsEvent.Message(container.voice.action(404), "🫙"))
        }
    }
}

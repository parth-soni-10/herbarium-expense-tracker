package com.herbarium.app.ui.screens.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.BuildConfig
import com.herbarium.app.data.prefs.DEFAULT_USER_NAME
import com.herbarium.app.data.prefs.ThemeMode
import com.herbarium.app.data.prefs.VoiceTone
import com.herbarium.app.data.prefs.capUserName
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.BudgetPeriod
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.CollectibleKind
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.isTightWidth
import com.herbarium.app.ui.screens.update.UpdatePanel
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.Chevron
import com.herbarium.app.ui.components.ChevronDirection
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.HerbSwitch
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.Label
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.components.Separator
import com.herbarium.app.ui.components.StickerChip
import com.herbarium.app.ui.security.BiometricUnlock
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.SettingsEvent
import com.herbarium.app.ui.vm.SettingsViewModel
import com.herbarium.app.ui.vm.settingsViewModelFactory
import com.herbarium.app.util.CrashRecorder
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates

private enum class PinMode { NONE, SET, CHANGE, REMOVE }

@Composable
fun SettingsScreen(
    container: AppContainer,
    onAccounts: () -> Unit,
    onRecurring: () -> Unit,
) {
    val vm: SettingsViewModel = viewModel(factory = settingsViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val readFailed by container.settingsRepository.readFailed.collectAsStateWithLifecycle()
    val updateState by container.updateRepository.state.collectAsStateWithLifecycle()
    val settings = state.settings
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val colors = herb

    var pinMode by remember { mutableStateOf(PinMode.NONE) }
    var confirmReset by remember { mutableStateOf(false) }
    var pendingEnableReminder by remember { mutableStateOf(false) }
    var pendingEnableBills by remember { mutableStateOf(false) }
    var mascotOpen by remember { mutableStateOf(false) }
    var nameOpen by remember { mutableStateOf(false) }
    var suggestionOpen by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (pendingEnableReminder) {
            pendingEnableReminder = false
            if (granted) {
                vm.setReminders(true, settings.reminderHour, settings.reminderMinute)
            } else {
                toaster.show("No notifications then. The lanterns will wait.", "🌙")
            }
        }
        if (pendingEnableBills) {
            pendingEnableBills = false
            if (granted) {
                vm.setBillReminders(true)
            } else {
                toaster.show("Bill reminders need notification permission.", "🌙")
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) vm.export(context.contentResolver, uri)
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) vm.exportBackup(context.contentResolver, uri)
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) vm.importBackup(context.contentResolver, uri)
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) vm.importCsv(context.contentResolver, uri)
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is SettingsEvent.Message -> toaster.show(event.text, event.emoji)
                is SettingsEvent.Exported -> toaster.show(
                    "Packed ${event.count} entries into the scroll. Ready to travel.",
                    "📜",
                )
                is SettingsEvent.PinResult -> {
                    toaster.show(event.message, if (event.success) "🔒" else "🍵")
                    if (event.success) pinMode = PinMode.NONE
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        HerbTopBar(
            title = "Settings",
            subtitle = "The apothecary's little control room",
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (readFailed) {
                // A failed read keeps the last good settings, so say so instead of
                // showing an empty ledger of preferences.
                item(key = "settings_read_error") {
                    HerbCard(contentPadding = 14.dp) {
                        Text(
                            "Your settings could not be read",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.foreground,
                        )
                        Text(
                            "The app is using the last copy it had, so your PIN and currency are unchanged. Open the app again to try another read.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            item(key = "you") {
                SettingsSection(title = "You") {
                    SettingsActionRow(
                        title = "Your name",
                        subtitle = settings.userName,
                    ) { nameOpen = true }
                }
            }

            item(key = "mascot") {
                SettingsSection(title = "Maomao") {
                    SettingsActionRow(
                        title = "Name, voice & outfit",
                        subtitle = "${settings.mascotName} · ${settings.voiceTone.name.lowercase()} · ${
                            settings.mascotOutfit.ifBlank { "everyday robe" }
                        }",
                    ) { mascotOpen = true }
                }
            }

            item(key = "quicklog") {
                SettingsSection(title = "Quick log") {
                    Text(
                        "Pin a few drawers to the home shelf. Long lists stay in the budget page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    val pinned = settings.pinnedCategoryIds
                        .split(',')
                        .mapNotNull { it.toLongOrNull() }
                        .toHashSet()
                    PinChips(
                        categories = state.categories,
                        pinned = pinned,
                        onToggle = vm::togglePinnedCategory,
                    )
                }
            }

            item(key = "appearance") {
                SettingsSection(title = "Appearance") {
                    SettingsRow(title = "Theme", subtitle = "Light, dark, or your phone's pick") {
                        Select(
                            items = ThemeMode.entries,
                            selected = settings.themeMode,
                            onSelect = vm::setTheme,
                            labelOf = {
                                when (it) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light mode"
                                    ThemeMode.DARK -> "Dark mode"
                                }
                            },
                            modifier = Modifier.width(156.dp),
                        )
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsRow(
                        title = "Soft haptics",
                        subtitle = "A tiny pat when an entry is tucked in",
                    ) {
                        HerbSwitch(
                            checked = settings.haptics,
                            onCheckedChange = vm::setHaptics,
                        )
                    }
                }
            }

            item(key = "money") {
                SettingsSection(title = "Money") {
                    SettingsRow(title = "Currency", subtitle = "Used across the ledger") {
                        Select(
                            items = Currency.entries,
                            selected = settings.currency,
                            onSelect = vm::setCurrency,
                            labelOf = { "${it.code} · ${it.symbol}" },
                            modifier = Modifier.width(140.dp),
                        )
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsRow(
                        title = "Budget window",
                        subtitle = "The safe-to-spend pace and jar window",
                    ) {
                        Select(
                            items = BudgetPeriod.entries,
                            selected = settings.budgetPeriod,
                            onSelect = { vm.setBudgetPeriod(it, settings.paydayDay) },
                            labelOf = { it.label },
                            modifier = Modifier.width(134.dp),
                        )
                    }
                    if (settings.budgetPeriod == BudgetPeriod.PAY_CYCLE) {
                        Separator(Modifier.padding(vertical = 8.dp))
                        SettingsRow(title = "Payday", subtitle = "Day of the month") {
                            Select(
                                items = (1..28).toList(),
                                selected = settings.paydayDay,
                                onSelect = { vm.setBudgetPeriod(settings.budgetPeriod, it) },
                                labelOf = { "Day $it" },
                                modifier = Modifier.width(108.dp),
                            )
                        }
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Accounts & gift cards",
                        subtitle = "AIB, Revolut, cash and gift-card balances",
                    ) { onAccounts() }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Recurring payments",
                        subtitle = "Rent, subscriptions and paydays",
                    ) { onRecurring() }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsRow(
                        title = "Bill reminders",
                        subtitle = "A quiet heads-up three days before a bill",
                    ) {
                        HerbSwitch(
                            checked = settings.billReminders,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    vm.setBillReminders(false)
                                } else if (
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    pendingEnableBills = true
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setBillReminders(true)
                                }
                            },
                        )
                    }
                }
            }

            item(key = "security") {
                SettingsSection(title = "Security") {
                    SettingsRow(
                        title = "PIN lock",
                        subtitle = if (settings.pinEnabled) "The door is snug." else "A 4-8 digit door for the apothecary.",
                    ) {
                        HerbSwitch(
                            checked = settings.pinEnabled,
                            onCheckedChange = { enabled ->
                                pinMode = if (enabled) PinMode.SET else PinMode.REMOVE
                            },
                        )
                    }
                    if (settings.pinEnabled) {
                        Separator(Modifier.padding(vertical = 8.dp))
                        SettingsActionRow("Change PIN") { pinMode = PinMode.CHANGE }
                        SettingsActionRow("Lock now") { vm.lockNow() }
                        Separator(Modifier.padding(vertical = 8.dp))
                        val fingerprintReady = BiometricUnlock.isAvailable(context)
                        SettingsRow(
                            title = "Fingerprint unlock",
                            subtitle = if (fingerprintReady) {
                                "A touch opens the apothecary instead of the PIN."
                            } else {
                                "Set up a fingerprint in your phone settings first."
                            },
                        ) {
                            HerbSwitch(
                                checked = settings.biometricEnabled && fingerprintReady,
                                enabled = fingerprintReady,
                                onCheckedChange = { vm.setBiometricEnabled(it) },
                            )
                        }
                    }
                }
            }

            item(key = "reminders") {
                SettingsSection(title = "Reminders") {
                    SettingsRow(
                        title = "Daily nudge",
                        subtitle = "A gentle note from Maomao, at your hour",
                    ) {
                        HerbSwitch(
                            checked = settings.remindersEnabled,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    vm.setReminders(false, settings.reminderHour, settings.reminderMinute)
                                } else if (
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    pendingEnableReminder = true
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setReminders(true, settings.reminderHour, settings.reminderMinute)
                                }
                            },
                        )
                    }
                    if (settings.remindersEnabled) {
                        Separator(Modifier.padding(vertical = 8.dp))
                        SettingsRow(
                            title = "Time",
                            subtitle = "After the lanterns are lit",
                        ) {
                            val hours = (6..22).toList()
                            Select(
                                items = hours,
                                selected = settings.reminderHour,
                                onSelect = { hour -> vm.setReminders(true, hour, 0) },
                                labelOf = ::hourLabel,
                                modifier = Modifier.width(124.dp),
                            )
                        }
                        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
                        if (!exactAllowed) {
                            Separator(Modifier.padding(vertical = 8.dp))
                            SettingsActionRow(
                                title = "Allow exact timing",
                                subtitle = "Android may delay the nudge without this permission",
                            ) {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            Uri.parse("package:${context.packageName}"),
                                        ),
                                    )
                                }
                            }
                        }
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Re-arm schedule",
                        subtitle = "Refresh the alarm after changing system permissions",
                    ) {
                        vm.setReminders(
                            settings.remindersEnabled,
                            settings.reminderHour,
                            settings.reminderMinute,
                        )
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Send a test note",
                        subtitle = "Checks notification permission and the channel",
                    ) { vm.sendTestNotification() }
                }
            }

            item(key = "data") {
                SettingsSection(title = "Data") {
                    Text(
                        "Everything stays on this phone. Automatic cloud backup is off, so export a file before you change phones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    SettingsActionRow(
                        title = "Export backup",
                        subtitle = "Versioned JSON of every drawer, bill and treasure",
                    ) {
                        backupExportLauncher.launch("herbarium-backup-${Dates.todayEpochDay()}.json")
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Merge a backup",
                        subtitle = "Adds missing records without wiping this ledger",
                    ) {
                        backupImportLauncher.launch(arrayOf("application/json", "text/plain"))
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Export CSV",
                        subtitle = "A scroll of every entry, ready for a spreadsheet",
                    ) {
                        exportLauncher.launch("herbarium-${Dates.format(Dates.todayEpochDay(), "yyyy-MM-dd")}.csv")
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Merge a CSV",
                        subtitle = "Adds entries from a Herbarium CSV without wiping this ledger",
                    ) {
                        csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
                    }
                    if (!settings.seeded) {
                        Separator(Modifier.padding(vertical = 8.dp))
                        SettingsActionRow(
                            title = "Pour in sample herbs",
                            subtitle = "A demo month of entries, for looking around",
                        ) { vm.seedSamples() }
                    }
                    Separator(Modifier.padding(vertical = 8.dp))
                    SettingsActionRow(
                        title = "Reset everything",
                        subtitle = if (state.expenseCount == 1) {
                            "1 entry · budgets · points"
                        } else {
                            "${state.expenseCount} entries · budgets · points"
                        },
                        destructive = true,
                    ) { confirmReset = true }
                }
            }

            item(key = "crashes") {
                SettingsSection(title = "Crash notes") {
                    var crashNote by remember { mutableStateOf(CrashRecorder.read(context)) }
                    Text(
                        "Kept on this phone only. Herbarium sends nothing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    val note = crashNote
                    if (note == null) {
                        Text(
                            "No crash notes. That is good news.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    } else {
                        Text(
                            text = crashSummary(note),
                            modifier = Modifier.padding(bottom = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.foreground,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Separator(Modifier.padding(vertical = 8.dp))
                        SettingsActionRow(
                            title = "Share crash note",
                            subtitle = "Sends the text to an app you pick",
                        ) {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Herbarium crash note")
                                putExtra(Intent.EXTRA_TEXT, note)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(share, "Herbarium crash note"),
                                )
                            }
                        }
                        Separator(Modifier.padding(vertical = 8.dp))
                        SettingsActionRow(
                            title = "Clear crash note",
                            subtitle = "Forgets the last crash on this phone",
                        ) {
                            CrashRecorder.clear(context)
                            crashNote = null
                        }
                    }
                }
            }

            item(key = "suggestions") {
                SettingsSection(title = "Suggestions") {
                    Text(
                        "Tell me what to fix or add. A note leaves the phone only when you tap Send.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    SettingsActionRow(
                        title = "Send a suggestion",
                        subtitle = "Short, plain words are enough",
                    ) { suggestionOpen = true }
                }
            }

            item(key = "update") {
                SettingsSection(title = "App update") {
                    UpdatePanel(container = container, state = updateState)
                }
            }

            item(key = "about") {
                SettingsSection(title = "About") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Herbarium",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.foreground,
                            )
                            Badge(
                                text = "v${BuildConfig.VERSION_NAME}",
                                variant = BadgeVariant.Outline,
                            )
                        }
                        Text(
                            text = "A little apothecary for your pennies. No accounts, no analytics, no ads. Your ledger stays on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                        Text(
                            text = "Maomao and every treasure are drawn live with Compose Canvas, not copied from any show.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                        Text(
                            text = "Made with herbs, tea and Kotlin.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                        )
                    }
                }
            }

            item(key = "version") {
                Text(
                    text = "ledger data stays on this device · updates come from GitHub",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    when (pinMode) {
        PinMode.SET -> SetPinDialog(
            onDismiss = { pinMode = PinMode.NONE },
            onConfirm = { pin -> vm.setPin(pin) },
        )
        PinMode.CHANGE -> ChangePinDialog(
            onDismiss = { pinMode = PinMode.NONE },
            onConfirm = { current, next -> vm.changePin(current, next) },
        )
        PinMode.REMOVE -> RemovePinDialog(
            onDismiss = { pinMode = PinMode.NONE },
            onConfirm = { current -> vm.removePin(current) },
        )
        PinMode.NONE -> Unit
    }

    if (confirmReset) {
        HerbDialog(
            title = "Start a clean ledger?",
            onDismiss = { confirmReset = false },
            confirmText = "Reset",
            confirmVariant = ButtonVariant.Destructive,
            onConfirm = {
                confirmReset = false
                vm.resetEverything()
            },
        ) {
            Text(
                text = "All entries, budgets, points and treasures will return to their first-day state. Currency, PIN, your name and reminders stay.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }

    if (nameOpen) {
        NameDialog(
            current = settings.userName,
            onDismiss = { nameOpen = false },
            onSave = { name ->
                vm.setUserName(name)
                nameOpen = false
            },
        )
    }

    if (suggestionOpen) {
        SuggestionDialog(onDismiss = { suggestionOpen = false })
    }

    if (mascotOpen) {
        MascotDialog(
            settings = settings,
            unlockedOutfits = state.unlockedOutfits,
            onDismiss = { mascotOpen = false },
            onSave = { name, tone, outfit ->
                vm.setMascot(name, tone, outfit)
                mascotOpen = false
            },
        )
    }
}

@Composable
private fun NameDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(current) }
    HerbDialog(
        title = "What should we call you?",
        onDismiss = onDismiss,
        confirmText = "Save",
        onConfirm = { onSave(name) },
    ) {
        Label("Your name")
        Input(value = name, onValueChange = { name = capUserName(it) }, placeholder = DEFAULT_USER_NAME)
        Text(
            "This greets you on the home page. The ledger stays on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MascotDialog(
    settings: com.herbarium.app.data.prefs.UserSettings,
    unlockedOutfits: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, VoiceTone, String) -> Unit,
) {
    var name by remember { mutableStateOf(settings.mascotName) }
    var tone by remember { mutableStateOf(settings.voiceTone) }
    var outfit by remember { mutableStateOf(settings.mascotOutfit) }
    val outfits = buildList {
        add("" to "Everyday robe")
        RewardCatalog.collectibles
            .filter { it.kind == CollectibleKind.OUTFIT && (it.id in unlockedOutfits || it.id == settings.mascotOutfit) }
            .forEach { add(it.id to it.name) }
    }
    HerbDialog(
        title = "Maomao's little mirror",
        onDismiss = onDismiss,
        confirmText = "Save",
        onConfirm = { onSave(name, tone, outfit) },
    ) {
        Label("Name")
        Input(value = name, onValueChange = { name = it.take(24) }, placeholder = "Maomao")
        Label("Voice")
        Select(
            items = VoiceTone.entries,
            selected = tone,
            onSelect = { tone = it },
            labelOf = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
        )
        Label("Outfit")
        Select(
            items = outfits,
            selected = outfits.firstOrNull { it.first == outfit } ?: outfits.first(),
            onSelect = { outfit = it.first },
            labelOf = { it.second },
        )
        if (unlockedOutfits.isEmpty()) {
            Text(
                "Unlock outfits in the reward cabinet as your herb points grow.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinChips(
    categories: List<Category>,
    pinned: Set<Long>,
    onToggle: (Long) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        categories.forEach { category ->
            StickerChip(
                text = category.name,
                selected = category.id in pinned,
                onClick = { onToggle(category.id) },
                emoji = category.emoji,
            )
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            text = title,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = herb.mutedForeground,
        )
        HerbCard(contentPadding = 16.dp, content = content)
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        if (isTightWidth(maxWidth, base = 280.dp)) {
            // A narrow card puts the control under the words instead of squeezing both.
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = herb.foreground,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = herb.mutedForeground,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    trailing()
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = herb.foreground,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = herb.mutedForeground,
                        )
                    }
                }
                trailing()
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (destructive) herb.destructive else herb.foreground,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = herb.mutedForeground,
                )
            }
        }
        Chevron(
            direction = ChevronDirection.Right,
            color = herb.mutedForeground,
            size = 14.dp,
        )
    }
}

@Composable
private fun SetPinDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val valid = pin.length >= 4 && pin == repeat
    HerbDialog(
        title = "Set a PIN",
        onDismiss = onDismiss,
        confirmText = "Set PIN",
        onConfirm = {
            if (valid) onConfirm(pin) else error = true
        },
    ) {
        Label("PIN (4-8 digits)")
        Input(
            value = pin,
            onValueChange = { value -> pin = value.filter { it.isDigit() }.take(8); error = false },
            placeholder = "····",
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
        Label("One more time")
        Input(
            value = repeat,
            onValueChange = { value -> repeat = value.filter { it.isDigit() }.take(8); error = false },
            placeholder = "····",
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
        if (error) {
            Text(
                text = if (pin.length < 4) "At least four digits, please." else "The digits do not match yet.",
                style = MaterialTheme.typography.labelSmall,
                color = herb.destructive,
            )
        }
        Text(
            text = "Stored as a salted hash on this device only.",
            style = MaterialTheme.typography.labelSmall,
            color = herb.mutedForeground,
        )
    }
}

@Composable
private fun ChangePinDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    HerbDialog(
        title = "Change PIN",
        onDismiss = onDismiss,
        confirmText = "Update",
        onConfirm = { if (current.length >= 4 && next.length >= 4) onConfirm(current, next) },
    ) {
        Label("Current PIN")
        Input(
            value = current,
            onValueChange = { current = it.filter { c -> c.isDigit() }.take(8) },
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
        Label("New PIN")
        Input(
            value = next,
            onValueChange = { next = it.filter { c -> c.isDigit() }.take(8) },
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
    }
}

@Composable
private fun RemovePinDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var current by remember { mutableStateOf("") }
    HerbDialog(
        title = "Open the door?",
        onDismiss = onDismiss,
        confirmText = "Remove PIN",
        confirmVariant = ButtonVariant.Destructive,
        onConfirm = { if (current.length >= 4) onConfirm(current) },
    ) {
        Text(
            text = "Enter the current PIN to remove the lock.",
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
        )
        Input(
            value = current,
            onValueChange = { current = it.filter { c -> c.isDigit() }.take(8) },
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
    }
}

private fun crashSummary(note: String): String {
    val lines = note.lineSequence().filter { it.isNotBlank() }.toList()
    val whenLine = lines.firstOrNull { it.startsWith("When:") }
        ?.removePrefix("When:")
        ?.trim()
    val errorLine = lines.firstOrNull { line ->
        (line.contains("Exception") || line.contains("Error")) &&
            (line.startsWith("java.") || line.startsWith("android.") || line.startsWith("kotlin."))
    }
    return buildString {
        if (whenLine != null) append("Last crash: $whenLine")
        if (errorLine != null) {
            if (isNotEmpty()) append('\n')
            append(errorLine)
        }
    }.ifBlank { note.take(240) }
}

private fun hourLabel(hour: Int): String {
    val suffix = if (hour < 12) "AM" else "PM"
    val display = when {
        hour % 12 == 0 -> 12
        else -> hour % 12
    }
    return "$display:00 $suffix"
}

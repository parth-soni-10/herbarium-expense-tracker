package com.herbarium.app.di

import android.content.Context
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.prefs.SettingsRepository
import com.herbarium.app.data.repo.CsvExporter
import com.herbarium.app.data.repo.CsvImporter
import com.herbarium.app.data.repo.AccountsRepository
import com.herbarium.app.data.repo.BackupRepository
import com.herbarium.app.data.repo.ChallengeRepository
import com.herbarium.app.data.repo.ExpenseRepository
import com.herbarium.app.data.repo.NotificationRepository
import com.herbarium.app.data.repo.RecurringRepository
import com.herbarium.app.data.repo.RewardRepository
import com.herbarium.app.data.repo.UndoRepository
import com.herbarium.app.data.update.UpdateRepository
import com.herbarium.app.util.MascotVoice
import com.herbarium.app.work.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manual dependency injection: one container per Application, created in [com.herbarium.app.HerbariumApp].
 * No reflection, no graph, no Hilt.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Long-lived, process-scoped work only (never UI). */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: HerbariumDatabase = HerbariumDatabase.build(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val rewardRepository = RewardRepository(database, appScope)
    val undoRepository = UndoRepository(database)
    val expenseRepository = ExpenseRepository(database, rewardRepository, undoRepository)
    val accountsRepository = AccountsRepository(database, undoRepository)
    val recurringRepository = RecurringRepository(database, expenseRepository, undoRepository)
    val notificationRepository = NotificationRepository(database)
    val updateRepository = UpdateRepository(appContext, notificationRepository, appScope)
    val challengeRepository = ChallengeRepository(database)
    val backupRepository = BackupRepository(database)
    val csvExporter = CsvExporter()
    val csvImporter = CsvImporter()
    val voice = MascotVoice(appContext.resources)
    val reminders = ReminderScheduler(appContext)

    /** In-memory only: cold start always begins locked when a PIN exists. */
    val sessionUnlocked = MutableStateFlow(false)

    /** Flips once settings + database are warm; the splash screen waits for it. */
    val startupReady = MutableStateFlow(false)

    /** Monotonic confetti trigger observed by the root overlay. */
    val celebration = MutableStateFlow(0)

    fun celebrate() {
        celebration.value += 1
    }

    /**
     * Erases every record for a fresh start: entries, budgets, points, accounts, bills,
     * lantern notes and custom quests. It leaves the PIN and the seed flag alone; each
     * caller clears those itself.
     */
    suspend fun wipeRecords() = withContext(Dispatchers.IO) {
        rewardRepository.reset()
        recurringRepository.clear()
        accountsRepository.reset()
        notificationRepository.clear()
        challengeRepository.clear()
    }

    init {
        // Warm the database (open + seed) and settings off the main thread, then release the splash.
        appScope.launch {
            runCatching { database.openHelper.writableDatabase }
            val settings = runCatching { settingsRepository.settings.first() }.getOrNull()
            if (settings?.billReminders == true) {
                runCatching { reminders.scheduleBillCheck() }
            }
            if (settings?.remindersEnabled == true) {
                runCatching {
                    reminders.schedule(settings.reminderHour, settings.reminderMinute)
                }
            }
            startupReady.value = true
        }
    }
}

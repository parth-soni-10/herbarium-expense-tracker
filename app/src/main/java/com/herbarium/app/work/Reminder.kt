package com.herbarium.app.work

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.herbarium.app.EXTRA_OPEN
import com.herbarium.app.HerbariumApp
import com.herbarium.app.MainActivity
import com.herbarium.app.OpenTarget
import com.herbarium.app.R
import com.herbarium.app.data.db.NotificationEntity
import com.herbarium.app.data.prefs.SettingsRepository
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.di.AppContainer
import com.herbarium.app.util.MascotVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    /**
     * Exact daily reminder. AlarmManager is the primary clock because WorkManager is
     * deliberately inexact and can drift under Doze. The old periodic work is cancelled
     * so an upgraded install cannot post the same nudge twice.
     */
    fun schedule(hour: Int, minute: Int) {
        ensureChannel()
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME) }
        scheduleNextAlarm(hour, minute)
    }

    fun scheduleNextAlarm(hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val pending = alarmPendingIntent()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (exact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    target.timeInMillis,
                    pending,
                )
            } else {
                // Without the exact-alarm grant Android still allows a battery-friendly
                // alarm; it can land a little after the chosen minute.
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    target.timeInMillis,
                    pending,
                )
            }
        }
    }

    fun cancel() {
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME) }
        runCatching {
            context.getSystemService(AlarmManager::class.java)?.cancel(alarmPendingIntent())
        }
    }

    /**
     * Immediate test notification. Returns false when Android would drop it, so Settings
     * can say so instead of claiming a note was sent.
     */
    fun notifyNow(name: String, line: String): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        ensureChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = context.getSystemService(NotificationManager::class.java)
                ?.getNotificationChannel(CHANNEL_ID)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        return post(name, line, TEST_NOTIFICATION_ID)
    }

    /** Posts the real daily reminder. Called by the alarm receiver. */
    fun postDaily(name: String, line: String): Boolean = post(name, line, NOTIFICATION_ID)

    private fun post(name: String, line: String, notificationId: Int): Boolean {
        ensureChannel()
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN, OpenTarget.INBOX.route)
        }
        val pending = PendingIntent.getActivity(
            context,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$name says")
            .setContentText(line)
            .setStyle(NotificationCompat.BigTextStyle().bigText(line))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        return runCatching { manager.notify(notificationId, notification) }.isSuccess
    }

    private fun alarmPendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        ALARM_REQUEST,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Daily 09:00 check for recurring bills that are due or overdue. */
    fun scheduleBillCheck(hour: Int = 9, minute: Int = 0) {
        ensureBillChannel()
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val delay = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        val request = PeriodicWorkRequestBuilder<BillReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.NONE)
            .addTag(BILL_TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(BILL_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancelBillCheck() {
        WorkManager.getInstance(context).cancelUniqueWork(BILL_WORK_NAME)
    }

    fun ensureBillChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(BILL_CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                BILL_CHANNEL_ID,
                context.getString(R.string.bill_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.bill_channel_desc)
            },
        )
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            },
        )
    }

    companion object {
        const val CHANNEL_ID = "herbarium_reminders"
        const val BILL_CHANNEL_ID = "herbarium_bills"
        const val WORK_NAME = "herbarium-daily-reminder"
        const val BILL_WORK_NAME = "herbarium-bill-check"
        const val TAG = "herbarium-reminder"
        const val BILL_TAG = "herbarium-bill-reminder"
        const val NOTIFICATION_ID = 1101
        const val BILL_NOTIFICATION_ID = 1102
        const val TEST_NOTIFICATION_ID = 1103
        const val ALARM_REQUEST = 4
    }
}

/**
 * Alarm entry point. The receiver survives the app being closed; it posts the
 * normal system notification, writes the in-app inbox copy and schedules tomorrow.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as? HerbariumApp)?.container
                val settings = runCatching {
                    container?.settingsRepository?.settings?.first()
                }.getOrNull() ?: return@launch
                if (!settings.remindersEnabled) return@launch
                DailyReminder.deliver(context, settings, container)
                container?.reminders?.scheduleNextAlarm(settings.reminderHour, settings.reminderMinute)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Re-arms the daily alarm and the bill check after reboot or a clock change. */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as? HerbariumApp)?.container ?: return@launch
                val settings = runCatching { container.settingsRepository.settings.first() }.getOrNull()
                    ?: return@launch
                if (settings.remindersEnabled) {
                    container.reminders.schedule(settings.reminderHour, settings.reminderMinute)
                }
                if (settings.billReminders) {
                    container.reminders.scheduleBillCheck()
                }
            } finally {
                pending.finish()
            }
        }
    }
}

internal object DailyReminder {

    suspend fun deliver(context: Context, settings: UserSettings, container: AppContainer?) {
        val daySeed = com.herbarium.app.util.Dates.todayEpochDay().toInt()
        val line = container?.voice?.reminder(daySeed)
            ?: MascotVoice(context.resources).reminder(daySeed)
        val scheduler = container?.reminders ?: ReminderScheduler(context)
        scheduler.postDaily(settings.mascotName, line)
        runCatching {
            container?.notificationDao?.insert(
                NotificationEntity(
                    title = "${settings.mascotName} says",
                    body = line,
                    kind = "reminder",
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }
}

/**
 * Legacy worker retained so a periodic job enqueued by an older build can still
 * finish cleanly after the upgrade. New installs use the alarm receiver instead.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? HerbariumApp)?.container
        val settings = container?.settingsRepository?.settings?.first()
            ?: SettingsRepository(applicationContext).settings.first()
        if (!settings.remindersEnabled) return Result.success()
        DailyReminder.deliver(applicationContext, settings, container)
        (container?.reminders ?: ReminderScheduler(applicationContext))
            .scheduleNextAlarm(settings.reminderHour, settings.reminderMinute)
        return Result.success()
    }
}

/**
 * Checks recurring bills due in the next three days. The notification is
 * aggregate and only appears when something is actually due, so enabling the
 * toggle cannot produce a daily empty nudge.
 */
class BillReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? HerbariumApp)?.container
            ?: return Result.success()
        val settings = container.settingsRepository.settings.first()
        if (!settings.billReminders) return Result.success()
        val today = com.herbarium.app.util.Dates.todayEpochDay()
        val due = runCatching { container.recurringRepository.dueSoon(today, 3) }.getOrDefault(emptyList())
        if (due.isEmpty()) return Result.success()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
            ?: return Result.success()
        container.reminders.ensureBillChannel()

        val overdue = due.count { it.nextEpochDay < today }
        val names = due.take(4).joinToString(", ") { it.title }
        val line = when {
            overdue > 0 -> "$overdue overdue, and ${due.size - overdue} coming up: $names"
            due.size == 1 -> "${due.first().title} is due soon."
            else -> "${due.size} bills coming up: $names"
        }
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN, OpenTarget.RECURRING.route)
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.BILL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(applicationContext.getString(R.string.bill_notification_title))
            .setContentText(line)
            .setStyle(NotificationCompat.BigTextStyle().bigText(line))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        runCatching { manager.notify(ReminderScheduler.BILL_NOTIFICATION_ID, notification) }
        container.notificationDao.insert(
            NotificationEntity(
                title = applicationContext.getString(R.string.bill_notification_title),
                body = line,
                kind = "bill",
                createdAt = System.currentTimeMillis(),
            ),
        )
        return Result.success()
    }
}

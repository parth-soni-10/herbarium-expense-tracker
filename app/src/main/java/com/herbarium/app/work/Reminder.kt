package com.herbarium.app.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.herbarium.app.EXTRA_OPEN
import com.herbarium.app.MainActivity
import com.herbarium.app.R
import com.herbarium.app.data.prefs.SettingsRepository
import com.herbarium.app.util.MascotVoice
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    fun schedule(hour: Int, minute: Int) {
        ensureChannel()
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val delay = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.NONE)
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Immediate test notification, useful from Settings and for verifying permission. */
    fun notifyNow(name: String, line: String) {
        ensureChannel()
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN, "inbox")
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
            .build()
        runCatching { manager.notify(TEST_NOTIFICATION_ID, notification) }
    }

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
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext).settings.first()
        if (!settings.remindersEnabled) return Result.success()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
            ?: return Result.success()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    ReminderScheduler.CHANNEL_ID,
                    applicationContext.getString(R.string.notification_channel),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }

        val daySeed = (System.currentTimeMillis() / 86_400_000L).toInt()
        val line = MascotVoice(applicationContext.resources).reminder(daySeed)
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN, "inbox")
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${settings.mascotName} says")
            .setContentText(line)
            .setStyle(NotificationCompat.BigTextStyle().bigText(line))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        runCatching { manager.notify(ReminderScheduler.NOTIFICATION_ID, notification) }
        val container = (applicationContext as? com.herbarium.app.HerbariumApp)?.container
        runCatching {
            container?.notificationRepository?.add("${settings.mascotName} says", line, "reminder")
        }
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
        val container = (applicationContext as? com.herbarium.app.HerbariumApp)?.container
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
            putExtra(EXTRA_OPEN, "recurring")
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
        container.notificationRepository.add(applicationContext.getString(R.string.bill_notification_title), line, "bill")
        return Result.success()
    }
}

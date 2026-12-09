package com.herbarium.app.data.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.IntentCompat
import java.io.File
import java.io.FileInputStream

/** Hands a verified APK to Android's package installer as a self-update session. */
object ApkInstaller {

    const val EXTRA_APK_PATH = "com.herbarium.app.extra.UPDATE_APK_PATH"

    fun install(context: Context, apk: File) {
        val app = context.applicationContext
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL,
        ).apply {
            setAppPackageName(app.packageName)
            setSize(apk.length())
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0L, apk.length()).use { output ->
                    FileInputStream(apk).use { input -> input.copyTo(output) }
                    session.fsync(output)
                }
                val result = Intent(app, UpdateInstallReceiver::class.java)
                    .putExtra(EXTRA_APK_PATH, apk.absolutePath)
                var flags = PendingIntent.FLAG_UPDATE_CURRENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    flags = flags or PendingIntent.FLAG_MUTABLE
                }
                val pending = PendingIntent.getBroadcast(app, sessionId, result, flags)
                session.commit(pending.intentSender)
            }
        } catch (error: Throwable) {
            runCatching { installer.abandonSession(sessionId) }
            throw error
        }
    }
}

/**
 * Android sends the session result here. A successful install deletes the cached APK
 * immediately; a cancelled one keeps it for a retry, and the app also sweeps old files
 * on the next launch.
 */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            // Android hands the confirmation screen back to the app. Without this the
            // session waits forever and no dialog ever appears.
            val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(confirm) }
            }
            return
        }
        if (status != PackageInstaller.STATUS_SUCCESS) return
        val path = intent.getStringExtra(ApkInstaller.EXTRA_APK_PATH) ?: return
        val updatesDir = File(context.cacheDir, "updates").canonicalFile
        val apk = runCatching { File(path).canonicalFile }.getOrNull() ?: return
        if (apk.parentFile == updatesDir) apk.delete()
    }
}

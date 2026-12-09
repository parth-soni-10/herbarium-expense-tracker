package com.herbarium.app.util

import android.content.Context
import android.os.Build
import android.util.Log
import com.herbarium.app.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Keeps the last crash on this phone as plain text.
 *
 * Herbarium has no crash service and sends nothing anywhere. When a crash happens the
 * app writes one short note (time, build, device and stack trace) to its own files
 * folder. Settings shows that note and lets the user share it by hand, if they want to.
 */
object CrashRecorder {

    private const val DIR_NAME = "crashes"
    private const val FILE_NAME = "last-crash.txt"

    /** Guards against a second failure while the note is being written. */
    private val writing = AtomicBoolean(false)

    /**
     * Writes a note for any crash that reaches the default handler, then hands the
     * thread back to Android's own handler so the crash still counts and the process
     * still stops.
     */
    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread, error) }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                System.exit(1)
            }
        }
    }

    /** The note from the last crash, or null when the app has not crashed since it was cleared. */
    fun lastCrash(context: Context): File? =
        File(File(context.filesDir, DIR_NAME), FILE_NAME).takeIf { it.isFile }

    /** The full text of the last note, or null when there is none. */
    fun read(context: Context): String? = lastCrash(context)
        ?.let { file -> runCatching { file.readText() }.getOrNull() }
        ?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        runCatching { lastCrash(context)?.delete() }
    }

    private fun write(context: Context, thread: Thread, error: Throwable) {
        if (!writing.compareAndSet(false, true)) return
        try {
            val dir = File(context.filesDir, DIR_NAME)
            if (!dir.isDirectory && !dir.mkdirs()) return
            File(dir, FILE_NAME).writeText(buildReport(thread, error))
        } catch (failure: Throwable) {
            Log.e("HerbariumCrash", "Could not save the crash note", failure)
        } finally {
            writing.set(false)
        }
    }

    private fun buildReport(thread: Thread, error: Throwable): String {
        val whenTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val trace = StringWriter().also { buffer ->
            PrintWriter(buffer).use { error.printStackTrace(it) }
        }
        return buildString {
            appendLine("Herbarium crash note")
            appendLine("When: $whenTime")
            appendLine("Build: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Thread: ${thread.name}")
            appendLine()
            append(trace.toString())
        }
    }
}

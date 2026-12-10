package com.herbarium.app.data.feedback

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.herbarium.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Sends a suggestion to the owner of the app.
 *
 * With a Google Form id and field id in [BuildConfig], the note goes to that form
 * (free, no Cloudflare). A form that only takes signed-in people cannot answer us, so
 * the dialog offers the pre-filled GitHub issue instead. Without a form, the note opens
 * as that issue too. Nothing is sent until the user taps Send.
 */
object SuggestionSender {

    /** The form refused the note. A 401 or 403 means it only takes signed-in people. */
    class RejectedException(val status: Int) : IOException("The form answered $status.")

    fun isConfigured(): Boolean = SuggestionComposer.isFormReady(
        BuildConfig.SUGGESTION_FORM_ID,
        BuildConfig.SUGGESTION_ENTRY_ID,
    )

    /** App, Android and phone, so a bug can be reproduced. No ledger data. */
    fun diagnostics(): String = buildString {
        append("App ").append(BuildConfig.VERSION_NAME).append(" (").append(BuildConfig.VERSION_CODE).append(")\n")
        append("Android ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
        append("Phone ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
    }

    suspend fun send(text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = SuggestionComposer.formBody(
                BuildConfig.SUGGESTION_ENTRY_ID,
                SuggestionComposer.message(text, diagnostics()),
            )
            val connection = (
                URL(SuggestionComposer.formUrl(BuildConfig.SUGGESTION_FORM_ID)).openConnection()
                    as HttpURLConnection
                ).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                requestMethod = "POST"
                doOutput = true
                instanceFollowRedirects = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty("User-Agent", "Herbarium-Android")
            }
            try {
                connection.outputStream.use { output ->
                    output.write(body.toByteArray(Charsets.UTF_8))
                }
                val code = connection.responseCode
                if (code !in 200..399) throw RejectedException(code)
            } finally {
                connection.disconnect()
            }
        }
    }

    /** Opens the GitHub issue page with the note filled in. */
    fun openIssuePage(context: Context, text: String): Boolean = runCatching {
        val url = SuggestionComposer.issueUrl(
            SuggestionComposer.issueTitle(text),
            text,
            diagnostics(),
        )
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)
}

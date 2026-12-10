package com.herbarium.app.ui.screens.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.herbarium.app.data.feedback.SuggestionComposer
import com.herbarium.app.data.feedback.SuggestionSender
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Textarea
import com.herbarium.app.ui.theme.herb
import kotlinx.coroutines.launch

/** A short note to the maker of the app. Sent only when the user taps Send. */
@Composable
fun SuggestionDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val colors = herb
    val formReady = SuggestionSender.isConfigured()

    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // A form that only takes signed-in people cannot answer us. Fall back to GitHub.
    var formClosed by remember { mutableStateOf(false) }
    val configured = formReady && !formClosed

    HerbDialog(
        title = "Send a suggestion",
        onDismiss = onDismiss,
        confirmText = when {
            sending -> "Sending…"
            configured -> "Send"
            else -> "Open GitHub"
        },
        onConfirm = confirm@{
            if (sending) return@confirm
            if (text.trim().length < 3) {
                error = "A few words, please."
                return@confirm
            }
            if (!configured) {
                if (SuggestionSender.openIssuePage(context, text)) {
                    onDismiss()
                } else {
                    error = "No browser opened. Try again on a phone with a browser."
                }
                return@confirm
            }
            sending = true
            error = null
            scope.launch {
                val result = SuggestionSender.send(text)
                sending = false
                result
                    .onSuccess {
                        onDismiss()
                        toaster.show("Thank you. Your note is on its way.", "📮")
                    }
                    .onFailure { cause ->
                        val status = (cause as? SuggestionSender.RejectedException)?.status
                        error = if (status == 401 || status == 403) {
                            formClosed = true
                            "The suggestion box is closed. Tap Open GitHub to send the note instead."
                        } else {
                            "The note did not go through. Check the connection and try again."
                        }
                    }
            }
        },
    ) {
        Textarea(
            value = text,
            onValueChange = { if (it.length <= SuggestionComposer.MAX_CHARS) text = it },
            placeholder = "What should be better? Plain words are fine.",
            minHeight = 120.dp,
        )
        Text(
            text = if (configured) {
                "The note also carries the app version, Android version and phone model. It goes only when you tap Send."
            } else {
                "This build sends the note as a GitHub issue. You need a GitHub account to post it. The note also carries the app version, Android version and phone model."
            },
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
        )
        if (text.isNotEmpty()) {
            Text(
                text = "${text.length} of ${SuggestionComposer.MAX_CHARS}",
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
        }
        error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.accent,
            )
        }
    }
}

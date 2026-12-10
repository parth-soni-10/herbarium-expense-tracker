package com.herbarium.app.data.feedback

import java.net.URLEncoder

/**
 * Builds the suggestion text, the Google Form request and the GitHub fallback link.
 * Pure functions only, so the request can be unit tested without a device.
 */
object SuggestionComposer {

    const val MAX_CHARS = 2000
    const val REPO_URL = "https://github.com/parth-soni-10/herbarium-expense-tracker"

    /** The note, plus a short footer so the problem can be reproduced. */
    fun message(text: String, diagnostics: String): String {
        val note = text.trim().take(MAX_CHARS)
        if (diagnostics.isBlank()) return note
        return "$note\n\n---\n$diagnostics"
    }

    fun formUrl(formId: String): String =
        "https://docs.google.com/forms/d/e/$formId/formResponse"

    /** The body Google Forms expects: one entry.<id> field, URL encoded. */
    fun formBody(entryId: String, message: String): String =
        "entry.${encode(entryId)}=${encode(message)}"

    /** A GitHub issue page with the note already filled in. Needs a GitHub account to post. */
    fun issueUrl(title: String, text: String, diagnostics: String): String =
        "$REPO_URL/issues/new?title=${encode(title)}&body=${encode(message(text, diagnostics))}"

    fun issueTitle(text: String): String {
        val firstLine = text.trim().lineSequence().firstOrNull().orEmpty().take(60)
        return if (firstLine.isBlank()) "Suggestion" else "Suggestion: $firstLine"
    }

    fun isFormReady(formId: String, entryId: String): Boolean =
        formId.isNotBlank() && entryId.isNotBlank()

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}

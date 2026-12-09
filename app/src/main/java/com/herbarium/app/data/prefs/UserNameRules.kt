package com.herbarium.app.data.prefs

/** What the app calls the user until they pick a name in Settings. */
const val DEFAULT_USER_NAME = "ledger-keeper"

/** Longest name the home header and the settings row can show without crowding. */
const val USER_NAME_MAX_LENGTH = 24

/**
 * Cuts [raw] to [USER_NAME_MAX_LENGTH] without leaving half of an emoji behind.
 */
fun capUserName(raw: String): String {
    val cut = raw.take(USER_NAME_MAX_LENGTH)
    return if (cut.isNotEmpty() && cut.last().isHighSurrogate()) cut.dropLast(1) else cut
}

/**
 * The stored form of a name: trimmed, capped, and never blank.
 */
fun normalizeUserName(raw: String): String =
    capUserName(raw.trim()).trim().ifBlank { DEFAULT_USER_NAME }

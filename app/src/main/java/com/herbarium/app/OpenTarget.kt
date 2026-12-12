package com.herbarium.app

/**
 * A screen that a notification, a launcher shortcut or a share can ask the app to open.
 *
 * The route names match the destinations in `MainNav`. Notifications store one in
 * [EXTRA_OPEN]; the app opens it on top of where the user was, so Back always works.
 */
enum class OpenTarget(val route: String) {
    INBOX("inbox"),
    RECURRING("recurring"),
    ADD("add"),
    SCRIBBLE("scribble"),
    REWARDS("rewards"),
    ACCOUNTS("accounts");

    companion object {
        /** The target stored in a notification's [EXTRA_OPEN] extra, or null for an unknown value. */
        fun fromExtra(value: String?): OpenTarget? = values().firstOrNull { it.route == value }
    }
}

/**
 * One request to open a screen. [key] changes with every request, so the same screen
 * can open again after the user goes back (for example two reminders in a row).
 */
data class OpenRequest(val route: String, val key: Long)

package com.herbarium.app.ui.screens.lock

/** Four wrong PINs are free; the fifth starts a growing wait. */
internal const val PIN_FREE_ATTEMPTS = 4

/** Wait after a failed PIN. The delay doubles from 30 s and stops at 5 minutes. */
internal fun pinLockoutMillis(failedAttempts: Int): Long {
    if (failedAttempts <= PIN_FREE_ATTEMPTS) return 0L
    val steps = (failedAttempts - PIN_FREE_ATTEMPTS - 1).coerceAtMost(4)
    return (30_000L shl steps).coerceAtMost(300_000L)
}

package com.herbarium.app.data.prefs

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Keeps the last settings that were read without an error.
 *
 * A failed read used to look like a fresh install: the PIN went away and the currency
 * fell back to INR. Here an error answers with the last good settings, keeps the PIN
 * that was set in this session, and raises [readFailed] so a screen can say so.
 */
class SettingsCache {

    private val _readFailed = MutableStateFlow(false)

    /** True from a failed read until the next read that succeeds. */
    val readFailed: StateFlow<Boolean> = _readFailed.asStateFlow()

    private var lastGood: UserSettings? = null
    private var pinHash: String? = null
    private var pinSalt: String? = null

    /** Called when a PIN is written, so a later error cannot pretend there is none. */
    fun rememberPin(hash: String?, salt: String?) {
        pinHash = hash
        pinSalt = salt
    }

    /** Decodes one read. A decode that throws keeps the last good settings. */
    fun read(decode: () -> UserSettings): UserSettings = try {
        val settings = decode()
        lastGood = settings
        pinHash = settings.pinHash
        pinSalt = settings.pinSalt
        _readFailed.value = false
        settings
    } catch (error: Exception) {
        fail()
    }

    /** The read itself failed: a corrupt file or a stream that threw. */
    fun fail(): UserSettings {
        _readFailed.value = true
        return current()
    }

    /** The best settings available: the last good read, with the PIN this session knows. */
    fun current(): UserSettings {
        val good = lastGood ?: return UserSettings(pinHash = pinHash, pinSalt = pinSalt)
        if (good.pinHash == pinHash && good.pinSalt == pinSalt) return good
        return good.copy(pinHash = pinHash, pinSalt = pinSalt)
    }
}

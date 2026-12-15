package com.herbarium.app.data.prefs

import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsReadTest {

    private val pinHash = "aGFzaA=="
    private val pinSalt = "c2FsdA=="

    private fun settings(currency: com.herbarium.app.util.Currency, pin: Boolean) = UserSettings(
        currency = currency,
        pinHash = if (pin) pinHash else null,
        pinSalt = if (pin) pinSalt else null,
    )

    /** A missing settings file reads as empty preferences: a fresh install, no error. */
    @Test
    fun aMissingFileGivesTheDefaultsAndNoError() {
        val cache = SettingsCache()
        val read = cache.read { decodeSettings(emptyPreferences()) }

        assertEquals(com.herbarium.app.util.Currency.INR, read.currency)
        assertFalse(read.pinEnabled)
        assertFalse(cache.readFailed.value)
    }

    /** A corrupt file throws. The PIN and the currency must survive it. */
    @Test
    fun aCorruptFileKeepsTheLastGoodSettings() {
        val cache = SettingsCache()
        val good = cache.read { settings(com.herbarium.app.util.Currency.EUR, pin = true) }
        assertEquals(com.herbarium.app.util.Currency.EUR, good.currency)

        val afterError = cache.read { throw IOException("The settings file is corrupt") }

        assertTrue(cache.readFailed.value)
        assertEquals(com.herbarium.app.util.Currency.EUR, afterError.currency)
        assertEquals(pinHash, afterError.pinHash)
        assertEquals(pinSalt, afterError.pinSalt)
        assertTrue("the PIN must stay on", afterError.pinEnabled)
    }

    /** A file that cannot be read at all still cannot turn the PIN off. */
    @Test
    fun anErrorBeforeAnyGoodReadKeepsThePinThisSessionSet() {
        val cache = SettingsCache()
        cache.rememberPin(pinHash, pinSalt)

        val afterError = cache.fail()

        assertTrue(cache.readFailed.value)
        assertTrue(afterError.pinEnabled)
        // No good read yet, so everything else is the plain default.
        assertEquals(com.herbarium.app.util.Currency.INR, afterError.currency)
    }

    /** A good read clears the flag, so the warning does not outlive the problem. */
    @Test
    fun aGoodReadAfterAnErrorClearsTheFlag() {
        val cache = SettingsCache()
        cache.read { throw IOException("corrupt") }
        assertTrue(cache.readFailed.value)

        cache.read { settings(com.herbarium.app.util.Currency.GBP, pin = false) }

        assertFalse(cache.readFailed.value)
    }

    /** Removing the PIN must not be undone by the cache. */
    @Test
    fun aRemovedPinStaysRemoved() {
        val cache = SettingsCache()
        cache.read { settings(com.herbarium.app.util.Currency.EUR, pin = true) }
        cache.rememberPin(null, null)

        val afterError = cache.read { throw IOException("corrupt") }

        assertNull(afterError.pinHash)
        assertNull(afterError.pinSalt)
        assertFalse(afterError.pinEnabled)
        assertEquals(com.herbarium.app.util.Currency.EUR, afterError.currency)
    }
}

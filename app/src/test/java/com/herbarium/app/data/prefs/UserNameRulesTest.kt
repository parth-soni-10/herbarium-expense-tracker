package com.herbarium.app.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class UserNameRulesTest {

    @Test
    fun `trims surrounding space`() {
        assertEquals("Parth", normalizeUserName("  Parth  "))
    }

    @Test
    fun `blank falls back to the default name`() {
        assertEquals(DEFAULT_USER_NAME, normalizeUserName("   "))
        assertEquals(DEFAULT_USER_NAME, normalizeUserName(""))
    }

    @Test
    fun `caps a long name at the limit`() {
        val long = "a".repeat(USER_NAME_MAX_LENGTH + 8)
        assertEquals(USER_NAME_MAX_LENGTH, normalizeUserName(long).length)
    }

    @Test
    fun `never cuts an emoji in half`() {
        val emoji = "\uD83C\uDF3F"
        val raw = "a".repeat(USER_NAME_MAX_LENGTH - 1) + emoji
        val clean = normalizeUserName(raw)
        assertEquals("a".repeat(USER_NAME_MAX_LENGTH - 1), clean)
        assertEquals(USER_NAME_MAX_LENGTH - 1, clean.length)
    }

    @Test
    fun `keeps an emoji that fits`() {
        val clean = normalizeUserName("Parth \uD83C\uDF3F")
        assertEquals("Parth \uD83C\uDF3F", clean)
    }
}

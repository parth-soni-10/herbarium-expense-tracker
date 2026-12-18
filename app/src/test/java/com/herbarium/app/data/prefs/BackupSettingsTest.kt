package com.herbarium.app.data.prefs

import com.herbarium.app.domain.BudgetPeriod
import com.herbarium.app.util.Currency
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class BackupSettingsTest {

    private val settings = UserSettings(
        currency = Currency.EUR,
        themeMode = ThemeMode.DARK,
        pinHash = "secret-hash",
        pinSalt = "secret-salt",
        remindersEnabled = true,
        reminderHour = 8,
        reminderMinute = 15,
        billReminders = false,
        lastAccountId = 9L,
        lastCategoryId = 7L,
        haptics = false,
        biometricEnabled = true,
        seeded = true,
        userName = "Mei",
        mascotName = "Tofu",
        voiceTone = VoiceTone.PLAYFUL,
        mascotOutfit = "robe",
        budgetPeriod = BudgetPeriod.WEEKLY,
        paydayDay = 10,
        pinnedCategoryIds = "1,2",
    )

    @Test
    fun theBlockHasPortableSettingsAndNoPinOrDeviceKeys() {
        val block = settingsBlock(settings)
        assertEquals(1, block.getInt("version"))
        assertEquals("EUR", block.getString("currency"))
        assertEquals("DARK", block.getString("theme"))
        assertEquals("Mei", block.getString("userName"))
        assertEquals("1,2", block.getString("pinnedCategoryIds"))

        val keys = block.keys().asSequence().toSet()
        assertFalse("pinHash" in keys)
        assertFalse("pinSalt" in keys)
        assertFalse("biometricEnabled" in keys)
        assertFalse("seeded" in keys)
        assertFalse("lastAccountId" in keys)
        assertFalse("lastCategoryId" in keys)
        assertFalse(block.toString().contains("secret-hash"))
        assertFalse(block.toString().contains("secret-salt"))
    }

    @Test
    fun aBackupRoundTripRestoresPortableSettingsAndKeepsPinAndDeviceKeys() {
        val block = settingsBlock(settings)
        val parsed = parseBackupSettings(JSONObject().put("settings", block))!!
        val target = UserSettings(
            currency = Currency.INR,
            themeMode = ThemeMode.LIGHT,
            pinHash = "phone-hash",
            pinSalt = "phone-salt",
            biometricEnabled = false,
            seeded = false,
            lastAccountId = 1L,
            lastCategoryId = 1L,
            userName = "Old name",
        )

        val merged = target.withBackupSettings(parsed)

        assertEquals(Currency.EUR, merged.currency)
        assertEquals(ThemeMode.DARK, merged.themeMode)
        assertEquals(true, merged.remindersEnabled)
        assertEquals(8, merged.reminderHour)
        assertEquals(15, merged.reminderMinute)
        assertEquals(false, merged.billReminders)
        assertEquals(false, merged.haptics)
        assertEquals("Mei", merged.userName)
        assertEquals("Tofu", merged.mascotName)
        assertEquals(VoiceTone.PLAYFUL, merged.voiceTone)
        assertEquals("robe", merged.mascotOutfit)
        assertEquals(BudgetPeriod.WEEKLY, merged.budgetPeriod)
        assertEquals(10, merged.paydayDay)
        assertEquals("1,2", merged.pinnedCategoryIds)

        // Device and PIN keys stay with the phone that imports the file.
        assertEquals("phone-hash", merged.pinHash)
        assertEquals("phone-salt", merged.pinSalt)
        assertFalse(merged.biometricEnabled)
        assertFalse(merged.seeded)
        assertEquals(1L, merged.lastAccountId)
        assertEquals(1L, merged.lastCategoryId)
    }

    @Test
    fun anOldBackupWithoutSettingsLeavesSettingsAlone() {
        assertNull(parseBackupSettings(JSONObject("""{"app":"Herbarium","version":3}""")))
    }

    @Test
    fun anUnsupportedSettingsBlockVersionIsIgnored() {
        val block = settingsBlock(settings).put("version", 2)
        assertNull(parseBackupSettings(JSONObject().put("settings", block)))
    }

    @Test
    fun badFieldsAndInjectedPinKeysKeepCurrentValues() {
        val root = JSONObject(
            """
            {
              "settings": {
                "version": 1,
                "currency": "NOPE",
                "theme": "NOPE",
                "reminderHour": 99,
                "reminderMinute": -1,
                "paydayDay": 40,
                "voiceTone": "LOUD",
                "budgetPeriod": "YEARLY",
                "userName": "   ",
                "pinHash": "evil-hash",
                "pinSalt": "evil-salt"
              }
            }
            """.trimIndent(),
        )
        val parsed = parseBackupSettings(root)!!
        val current = UserSettings(currency = Currency.INR, themeMode = ThemeMode.LIGHT, userName = "Mei")
        val merged = current.withBackupSettings(parsed)

        assertEquals(Currency.INR, merged.currency)
        assertEquals(ThemeMode.LIGHT, merged.themeMode)
        assertEquals(20, merged.reminderHour)
        assertEquals(0, merged.reminderMinute)
        assertEquals(25, merged.paydayDay)
        assertEquals(VoiceTone.GENTLE, merged.voiceTone)
        assertEquals(BudgetPeriod.MONTHLY, merged.budgetPeriod)
        assertEquals("Mei", merged.userName)
        assertNull(merged.pinHash)
        assertNull(merged.pinSalt)
    }
}

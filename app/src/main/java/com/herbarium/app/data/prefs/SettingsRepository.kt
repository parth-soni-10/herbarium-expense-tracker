package com.herbarium.app.data.prefs

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.herbarium.app.domain.BudgetPeriod
import com.herbarium.app.util.Currency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.herbariumDataStore by preferencesDataStore(name = "herbarium_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class VoiceTone { GENTLE, PLAYFUL, QUIET }

@androidx.compose.runtime.Immutable
data class UserSettings(
    val currency: Currency = Currency.INR,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val billReminders: Boolean = true,
    /** 0 until an account is used: the app then picks the first account shown. */
    val lastAccountId: Long = 0L,
    val lastCategoryId: Long = 1L,
    val haptics: Boolean = true,
    val biometricEnabled: Boolean = false,
    val seeded: Boolean = false,
    val userName: String = DEFAULT_USER_NAME,
    val mascotName: String = "Maomao",
    val voiceTone: VoiceTone = VoiceTone.GENTLE,
    val mascotOutfit: String = "",
    val budgetPeriod: BudgetPeriod = BudgetPeriod.MONTHLY,
    val paydayDay: Int = 25,
    val pinnedCategoryIds: String = "",
) {
    val pinEnabled: Boolean get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val currency = stringPreferencesKey("currency")
        val theme = stringPreferencesKey("theme")
        val pinHash = stringPreferencesKey("pin_hash")
        val pinSalt = stringPreferencesKey("pin_salt")
        val reminders = booleanPreferencesKey("reminders")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val billReminders = booleanPreferencesKey("bill_reminders")
        val lastAccountId = longPreferencesKey("last_account_id")
        val lastCategoryId = longPreferencesKey("last_category_id")
        val haptics = booleanPreferencesKey("haptics")
        val biometric = booleanPreferencesKey("biometric_unlock")
        val userName = stringPreferencesKey("user_name")
        val mascotName = stringPreferencesKey("mascot_name")
        val voiceTone = stringPreferencesKey("voice_tone")
        val mascotOutfit = stringPreferencesKey("mascot_outfit")
        val budgetPeriod = stringPreferencesKey("budget_period")
        val paydayDay = intPreferencesKey("payday_day")
        val pinnedCategories = stringPreferencesKey("pinned_categories")
        val seeded = booleanPreferencesKey("seeded")
    }

    val settings: Flow<UserSettings> = context.herbariumDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            UserSettings(
                currency = Currency.fromCode(prefs[Keys.currency]),
                themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.theme] ?: "LIGHT") }
                    .getOrDefault(ThemeMode.LIGHT),
                pinHash = prefs[Keys.pinHash],
                pinSalt = prefs[Keys.pinSalt],
                remindersEnabled = prefs[Keys.reminders] ?: false,
                reminderHour = prefs[Keys.reminderHour] ?: 20,
                reminderMinute = prefs[Keys.reminderMinute] ?: 0,
                billReminders = prefs[Keys.billReminders] ?: true,
                lastAccountId = prefs[Keys.lastAccountId] ?: 0L,
                lastCategoryId = prefs[Keys.lastCategoryId] ?: 1L,
                haptics = prefs[Keys.haptics] ?: true,
                biometricEnabled = prefs[Keys.biometric] ?: false,
                seeded = prefs[Keys.seeded] ?: false,
                userName = normalizeUserName(prefs[Keys.userName].orEmpty()),
                mascotName = prefs[Keys.mascotName] ?: "Maomao",
                voiceTone = runCatching { VoiceTone.valueOf(prefs[Keys.voiceTone] ?: "GENTLE") }
                    .getOrDefault(VoiceTone.GENTLE),
                mascotOutfit = prefs[Keys.mascotOutfit] ?: "",
                budgetPeriod = runCatching { BudgetPeriod.valueOf(prefs[Keys.budgetPeriod] ?: "MONTHLY") }
                    .getOrDefault(BudgetPeriod.MONTHLY),
                paydayDay = (prefs[Keys.paydayDay] ?: 25).coerceIn(1, 28),
                pinnedCategoryIds = prefs[Keys.pinnedCategories] ?: "",
            )
        }
        .flowOn(Dispatchers.IO)

    suspend fun setCurrency(currency: Currency) = edit { it[Keys.currency] = currency.code }

    suspend fun setTheme(theme: ThemeMode) = edit { it[Keys.theme] = theme.name }

    suspend fun setReminders(enabled: Boolean, hour: Int, minute: Int) = edit {
        it[Keys.reminders] = enabled
        it[Keys.reminderHour] = hour
        it[Keys.reminderMinute] = minute
    }

    suspend fun setHaptics(enabled: Boolean) = edit { it[Keys.haptics] = enabled }

    suspend fun setBiometricEnabled(enabled: Boolean) = edit { it[Keys.biometric] = enabled }

    suspend fun setLastAccount(accountId: Long) = edit { it[Keys.lastAccountId] = accountId }

    suspend fun setLastCategory(categoryId: Long) = edit { it[Keys.lastCategoryId] = categoryId }

    suspend fun setUserName(name: String) = edit {
        it[Keys.userName] = normalizeUserName(name)
    }

    suspend fun setMascot(name: String, tone: VoiceTone, outfit: String) = edit {
        it[Keys.mascotName] = name.trim().ifBlank { "Maomao" }.take(24)
        it[Keys.voiceTone] = tone.name
        it[Keys.mascotOutfit] = outfit
    }

    suspend fun setBudgetPeriod(period: BudgetPeriod, paydayDay: Int) = edit {
        it[Keys.budgetPeriod] = period.name
        it[Keys.paydayDay] = paydayDay.coerceIn(1, 28)
    }

    suspend fun setPinnedCategories(ids: String) = edit { it[Keys.pinnedCategories] = ids }

    suspend fun setBillReminders(enabled: Boolean) = edit { it[Keys.billReminders] = enabled }

    suspend fun markSeeded() = edit { it[Keys.seeded] = true }

    suspend fun setSeeded(value: Boolean) = edit { it[Keys.seeded] = value }

    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltText = Base64.encodeToString(salt, Base64.NO_WRAP)
        edit {
            it[Keys.pinSalt] = saltText
            it[Keys.pinHash] = hashPin(pin, salt)
        }
    }

    suspend fun clearPin() = edit {
        it.remove(Keys.pinHash)
        it.remove(Keys.pinSalt)
    }

    fun verifyPin(pin: String, settings: UserSettings): Boolean {
        val salt = settings.pinSalt ?: return false
        val expected = settings.pinHash ?: return false
        val actual = hashPin(pin, Base64.decode(salt, Base64.NO_WRAP))
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            actual.toByteArray(Charsets.UTF_8),
        )
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.herbariumDataStore.edit(block)
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        // PBKDF2-HMAC-SHA1 is available on every supported API level (10+).
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(spec).encoded
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}

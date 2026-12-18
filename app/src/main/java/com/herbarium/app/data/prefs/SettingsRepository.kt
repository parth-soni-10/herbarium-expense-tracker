package com.herbarium.app.data.prefs

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.herbarium.app.domain.BudgetPeriod
import com.herbarium.app.util.Currency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.io.IOException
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

internal object SettingsKeys {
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

/** One stored set of settings. Missing keys are the first-launch defaults. */
internal fun decodeSettings(prefs: Preferences): UserSettings = UserSettings(
    currency = Currency.fromCode(prefs[SettingsKeys.currency]),
    themeMode = runCatching { ThemeMode.valueOf(prefs[SettingsKeys.theme] ?: "LIGHT") }
        .getOrDefault(ThemeMode.LIGHT),
    pinHash = prefs[SettingsKeys.pinHash],
    pinSalt = prefs[SettingsKeys.pinSalt],
    remindersEnabled = prefs[SettingsKeys.reminders] ?: false,
    reminderHour = prefs[SettingsKeys.reminderHour] ?: 20,
    reminderMinute = prefs[SettingsKeys.reminderMinute] ?: 0,
    billReminders = prefs[SettingsKeys.billReminders] ?: true,
    lastAccountId = prefs[SettingsKeys.lastAccountId] ?: 0L,
    lastCategoryId = prefs[SettingsKeys.lastCategoryId] ?: 1L,
    haptics = prefs[SettingsKeys.haptics] ?: true,
    biometricEnabled = prefs[SettingsKeys.biometric] ?: false,
    seeded = prefs[SettingsKeys.seeded] ?: false,
    userName = normalizeUserName(prefs[SettingsKeys.userName].orEmpty()),
    mascotName = prefs[SettingsKeys.mascotName] ?: "Maomao",
    voiceTone = runCatching { VoiceTone.valueOf(prefs[SettingsKeys.voiceTone] ?: "GENTLE") }
        .getOrDefault(VoiceTone.GENTLE),
    mascotOutfit = prefs[SettingsKeys.mascotOutfit] ?: "",
    budgetPeriod = runCatching { BudgetPeriod.valueOf(prefs[SettingsKeys.budgetPeriod] ?: "MONTHLY") }
        .getOrDefault(BudgetPeriod.MONTHLY),
    paydayDay = (prefs[SettingsKeys.paydayDay] ?: 25).coerceIn(1, 28),
    pinnedCategoryIds = prefs[SettingsKeys.pinnedCategories] ?: "",
)

class SettingsRepository(private val context: Context) {

    private val cache = SettingsCache()

    /** True while the last read failed, so a screen can say it is using a kept copy. */
    val readFailed: StateFlow<Boolean> = cache.readFailed

    val settings: Flow<UserSettings> = context.herbariumDataStore.data
        .map { prefs -> cache.read { decodeSettings(prefs) } }
        .catch { error ->
            if (error is IOException) {
                // A corrupt or unreadable file must not look like a fresh install: the
                // last good settings come back, PIN included, and the flag goes up.
                emit(cache.fail())
            } else {
                throw error
            }
        }
        .flowOn(Dispatchers.IO)

    suspend fun setCurrency(currency: Currency) = edit { it[SettingsKeys.currency] = currency.code }

    suspend fun setTheme(theme: ThemeMode) = edit { it[SettingsKeys.theme] = theme.name }

    suspend fun setReminders(enabled: Boolean, hour: Int, minute: Int) = edit {
        it[SettingsKeys.reminders] = enabled
        it[SettingsKeys.reminderHour] = hour
        it[SettingsKeys.reminderMinute] = minute
    }

    suspend fun setHaptics(enabled: Boolean) = edit { it[SettingsKeys.haptics] = enabled }

    suspend fun setBiometricEnabled(enabled: Boolean) = edit { it[SettingsKeys.biometric] = enabled }

    suspend fun setLastAccount(accountId: Long) = edit { it[SettingsKeys.lastAccountId] = accountId }

    suspend fun setLastCategory(categoryId: Long) = edit { it[SettingsKeys.lastCategoryId] = categoryId }

    suspend fun setUserName(name: String) = edit {
        it[SettingsKeys.userName] = normalizeUserName(name)
    }

    suspend fun setMascot(name: String, tone: VoiceTone, outfit: String) = edit {
        it[SettingsKeys.mascotName] = name.trim().ifBlank { "Maomao" }.take(24)
        it[SettingsKeys.voiceTone] = tone.name
        it[SettingsKeys.mascotOutfit] = outfit
    }

    suspend fun setBudgetPeriod(period: BudgetPeriod, paydayDay: Int) = edit {
        it[SettingsKeys.budgetPeriod] = period.name
        it[SettingsKeys.paydayDay] = paydayDay.coerceIn(1, 28)
    }

    suspend fun setPinnedCategories(ids: String) = edit { it[SettingsKeys.pinnedCategories] = ids }

    suspend fun setBillReminders(enabled: Boolean) = edit { it[SettingsKeys.billReminders] = enabled }

    suspend fun markSeeded() = edit { it[SettingsKeys.seeded] = true }

    suspend fun setSeeded(value: Boolean) = edit { it[SettingsKeys.seeded] = value }

    /** Applies only the portable settings in [backup]; PIN and device keys stay as they are. */
    suspend fun applyBackupSettings(backup: BackupSettings) {
        val merged = settings.first().withBackupSettings(backup)
        edit { prefs ->
            prefs[SettingsKeys.currency] = merged.currency.code
            prefs[SettingsKeys.theme] = merged.themeMode.name
            prefs[SettingsKeys.reminders] = merged.remindersEnabled
            prefs[SettingsKeys.reminderHour] = merged.reminderHour
            prefs[SettingsKeys.reminderMinute] = merged.reminderMinute
            prefs[SettingsKeys.billReminders] = merged.billReminders
            prefs[SettingsKeys.haptics] = merged.haptics
            prefs[SettingsKeys.userName] = merged.userName
            prefs[SettingsKeys.mascotName] = merged.mascotName
            prefs[SettingsKeys.voiceTone] = merged.voiceTone.name
            prefs[SettingsKeys.mascotOutfit] = merged.mascotOutfit
            prefs[SettingsKeys.budgetPeriod] = merged.budgetPeriod.name
            prefs[SettingsKeys.paydayDay] = merged.paydayDay
            prefs[SettingsKeys.pinnedCategories] = merged.pinnedCategoryIds
        }
    }

    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltText = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = hashPin(pin, salt)
        edit {
            it[SettingsKeys.pinSalt] = saltText
            it[SettingsKeys.pinHash] = hash
        }
        // A read that fails later must not hide a PIN that was just set.
        cache.rememberPin(hash, saltText)
    }

    suspend fun clearPin() {
        edit {
            it.remove(SettingsKeys.pinHash)
            it.remove(SettingsKeys.pinSalt)
        }
        cache.rememberPin(null, null)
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

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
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

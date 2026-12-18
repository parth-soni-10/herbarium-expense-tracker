package com.herbarium.app.data.prefs

import com.herbarium.app.domain.BudgetPeriod
import com.herbarium.app.util.Currency
import org.json.JSONObject

internal const val SETTINGS_BLOCK_VERSION = 1

/**
 * Portable settings carried in a backup. PIN data, biometric unlock, seed state and
 * last-used ids are device keys and are never read from or written to a backup.
 * A null field means the file did not have a usable value, so the phone keeps its own.
 */
data class BackupSettings(
    val currency: Currency? = null,
    val themeMode: ThemeMode? = null,
    val remindersEnabled: Boolean? = null,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val billReminders: Boolean? = null,
    val haptics: Boolean? = null,
    val userName: String? = null,
    val mascotName: String? = null,
    val voiceTone: VoiceTone? = null,
    val mascotOutfit: String? = null,
    val budgetPeriod: BudgetPeriod? = null,
    val paydayDay: Int? = null,
    val pinnedCategoryIds: String? = null,
)

internal fun settingsBlock(settings: UserSettings): JSONObject = JSONObject().apply {
    put("version", SETTINGS_BLOCK_VERSION)
    put("currency", settings.currency.code)
    put("theme", settings.themeMode.name)
    put("remindersEnabled", settings.remindersEnabled)
    put("reminderHour", settings.reminderHour)
    put("reminderMinute", settings.reminderMinute)
    put("billReminders", settings.billReminders)
    put("haptics", settings.haptics)
    put("userName", settings.userName)
    put("mascotName", settings.mascotName)
    put("voiceTone", settings.voiceTone.name)
    put("mascotOutfit", settings.mascotOutfit)
    put("budgetPeriod", settings.budgetPeriod.name)
    put("paydayDay", settings.paydayDay)
    put("pinnedCategoryIds", settings.pinnedCategoryIds)
}

/**
 * Reads the optional settings block. A missing block, a different block version, or
 * an individual bad field gives null, so the current setting stays in place.
 */
internal fun parseBackupSettings(root: JSONObject): BackupSettings? {
    val block = root.optJSONObject("settings") ?: return null
    val version = (block.opt("version") as? Number)?.toInt() ?: return null
    if (version != SETTINGS_BLOCK_VERSION) return null

    fun string(key: String): String? =
        if (block.has(key) && !block.isNull(key)) block.opt(key) as? String else null

    fun boolean(key: String): Boolean? =
        if (block.has(key) && !block.isNull(key)) block.opt(key) as? Boolean else null

    fun int(key: String): Int? = (block.opt(key) as? Number)?.toInt()

    return BackupSettings(
        currency = string("currency")?.let { code ->
            Currency.entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
        },
        themeMode = string("theme")?.let { name ->
            ThemeMode.entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        },
        remindersEnabled = boolean("remindersEnabled"),
        reminderHour = int("reminderHour")?.takeIf { it in 0..23 },
        reminderMinute = int("reminderMinute")?.takeIf { it in 0..59 },
        billReminders = boolean("billReminders"),
        haptics = boolean("haptics"),
        userName = string("userName")?.takeIf { it.isNotBlank() }?.let(::normalizeUserName),
        mascotName = string("mascotName")?.trim()?.take(24)?.takeIf { it.isNotBlank() },
        voiceTone = string("voiceTone")?.let { name ->
            VoiceTone.entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        },
        mascotOutfit = string("mascotOutfit"),
        budgetPeriod = string("budgetPeriod")?.let { name ->
            BudgetPeriod.entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        },
        paydayDay = int("paydayDay")?.takeIf { it in 1..28 },
        pinnedCategoryIds = string("pinnedCategoryIds"),
    )
}

/**
 * Merge rule: an imported portable setting wins when the backup has a valid value;
 * every other setting, and every device or PIN key, keeps its current value.
 */
internal fun UserSettings.withBackupSettings(backup: BackupSettings): UserSettings = copy(
    currency = backup.currency ?: currency,
    themeMode = backup.themeMode ?: themeMode,
    remindersEnabled = backup.remindersEnabled ?: remindersEnabled,
    reminderHour = backup.reminderHour ?: reminderHour,
    reminderMinute = backup.reminderMinute ?: reminderMinute,
    billReminders = backup.billReminders ?: billReminders,
    haptics = backup.haptics ?: haptics,
    userName = backup.userName ?: userName,
    mascotName = backup.mascotName ?: mascotName,
    voiceTone = backup.voiceTone ?: voiceTone,
    mascotOutfit = backup.mascotOutfit ?: mascotOutfit,
    budgetPeriod = backup.budgetPeriod ?: budgetPeriod,
    paydayDay = backup.paydayDay ?: paydayDay,
    pinnedCategoryIds = backup.pinnedCategoryIds ?: pinnedCategoryIds,
)

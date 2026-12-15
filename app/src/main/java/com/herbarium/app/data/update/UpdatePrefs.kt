package com.herbarium.app.data.update

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

private val Context.updateDataStore by preferencesDataStore(name = "herbarium_update")

/** The stored side of the update check: the release seen, its deadline and the last error. */
internal class UpdatePrefs(context: Context) {

    private val store = context.applicationContext.updateDataStore

    data class Snapshot(
        val release: ReleaseInfo?,
        val firstSeenAt: Long,
        val notifiedKey: String?,
        val lastCheckedAt: Long,
        val lastError: String,
    )

    suspend fun read(): Snapshot {
        val values = store.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .first()
        return Snapshot(
            release = ReleaseInfo.fromJson(values[Keys.release]),
            firstSeenAt = values[Keys.firstSeen] ?: 0L,
            notifiedKey = values[Keys.notified],
            lastCheckedAt = values[Keys.lastCheck] ?: 0L,
            lastError = values[Keys.lastError].orEmpty(),
        )
    }

    suspend fun saveRelease(release: ReleaseInfo, firstSeenAt: Long, checkedAt: Long) = edit { values ->
        values[Keys.release] = release.toJson()
        values[Keys.firstSeen] = firstSeenAt
        values[Keys.lastCheck] = checkedAt
        values.remove(Keys.lastError)
    }

    /** Keeps the failure so a restart still shows it instead of claiming the build is current. */
    suspend fun saveLastCheck(at: Long, error: String) = edit { values ->
        values[Keys.lastCheck] = at
        values[Keys.lastError] = error
    }

    suspend fun markNotified(key: String) = edit { values -> values[Keys.notified] = key }

    /** No newer build: forget any stored release and keep the time of this good check. */
    suspend fun clearRelease(checkedAt: Long? = null) = edit { values ->
        values.remove(Keys.release)
        values.remove(Keys.firstSeen)
        values.remove(Keys.notified)
        values.remove(Keys.lastError)
        if (checkedAt != null) values[Keys.lastCheck] = checkedAt
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) = store.edit(block)

    private object Keys {
        val release = stringPreferencesKey("release_json")
        val firstSeen = longPreferencesKey("first_seen_at")
        val notified = stringPreferencesKey("notified_key")
        val lastCheck = longPreferencesKey("last_checked_at")
        val lastError = stringPreferencesKey("last_check_error")
    }
}

package com.herbarium.app.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.herbarium.app.BuildConfig
import com.herbarium.app.data.db.NotificationDao
import com.herbarium.app.data.db.NotificationEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Owns the GitHub update check, the seven-day deadline and the download/install flow.
 *
 * The first launch that sees a newer release writes the release and the first-seen time.
 * The app stays usable for a week; after that [UpdateState.blocked] is true until the
 * installed app has the same or a higher version code than the release.
 */
class UpdateRepository(
    context: Context,
    private val notificationDao: NotificationDao,
    private val scope: CoroutineScope,
) {
    private val context = context.applicationContext
    private val prefs = UpdatePrefs(this.context)
    private val client = GitHubReleases()
    private val checkGate = Mutex()

    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var updateJob: Job? = null

    init {
        scope.launch {
            if (BuildConfig.PREVIEW) {
                // A preview build has its own app id, so a stable APK cannot install over it.
                _state.value = UpdateState(ready = true, notice = UpdatePolicy.PREVIEW_NOTICE)
                cleanupOldDownloads()
            } else {
                bootstrap()
            }
        }
    }

    fun checkNow() {
        scope.launch { runCheck(force = true) }
    }

    /** Re-evaluates the week on every foreground return and retries a stale check. */
    fun onResume() {
        _state.update { state ->
            val pending = state.pending
            state.copy(
                blocked = pending != null &&
                    UpdatePolicy.isBlocked(pending.firstSeenAt, System.currentTimeMillis()),
            )
        }
        scope.launch { runCheck(force = false) }
    }

    /**
     * Starts the download and install. Returns false when Android still needs permission
     * to install apps, so the caller can open the matching settings screen.
     */
    fun startUpdate(): Boolean {
        val current = _state.value
        val pending = current.pending ?: return true
        if (current.busy) return true
        if (!canInstallUpdates()) {
            _state.update {
                it.copy(
                    needsPermission = true,
                    notice = "Android needs permission to install the update. Allow it, then tap Update now again.",
                )
            }
            return false
        }
        if (updateJob?.isActive == true) return true
        _state.update { it.copy(needsPermission = false, notice = null) }
        updateJob = scope.launch { performUpdate(pending) }
        return true
    }

    fun canInstallUpdates(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }

    private suspend fun bootstrap() {
        val snapshot = runCatching { prefs.read() }.getOrNull()
            ?: UpdatePrefs.Snapshot(null, 0L, null, 0L, "")
        val now = System.currentTimeMillis()
        val installedVersionCode = BuildConfig.VERSION_CODE.toLong()
        var release = snapshot.release
        var firstSeen = snapshot.firstSeenAt

        if (release != null && !UpdatePolicy.isNewer(release.versionCode, installedVersionCode)) {
            release = null
            firstSeen = 0L
            runCatching { prefs.clearRelease() }
        }
        if (release != null && firstSeen <= 0L) {
            firstSeen = now
            runCatching { prefs.saveRelease(release, firstSeen, snapshot.lastCheckedAt) }
        }

        val pending = release?.let { PendingUpdate(it, firstSeen) }
        _state.value = UpdateState(
            ready = true,
            pending = pending,
            blocked = pending != null && UpdatePolicy.isBlocked(pending.firstSeenAt, now),
            checkError = snapshot.lastError.ifBlank { null },
            lastCheckedAt = snapshot.lastCheckedAt,
        )

        cleanupOldDownloads()
        runCheck(force = false)
    }

    private suspend fun runCheck(force: Boolean) {
        if (BuildConfig.PREVIEW) return
        if (!checkGate.tryLock()) return
        try {
            val current = _state.value
            if (current.downloading) return
            val now = System.currentTimeMillis()
            if (
                !force &&
                current.lastCheckedAt > 0L &&
                now - current.lastCheckedAt < UpdatePolicy.CHECK_INTERVAL_MS
            ) {
                return
            }

            _state.update { it.copy(checking = true, notice = null, checkError = null) }
            val installedVersionCode = BuildConfig.VERSION_CODE.toLong()
            val result = client.check(installedVersionCode)
            val checkedAt = System.currentTimeMillis()

            when (result) {
                is ReleaseCheck.Available -> {
                    val release = result.release
                    val snapshot = runCatching { prefs.read() }.getOrNull()
                    val firstSeen = _state.value.pending
                        ?.takeIf { it.release.key == release.key }
                        ?.firstSeenAt
                        ?: snapshot
                            ?.takeIf { it.release?.key == release.key && it.firstSeenAt > 0L }
                            ?.firstSeenAt
                        ?: checkedAt
                    runCatching { prefs.saveRelease(release, firstSeen, checkedAt) }
                    announce(release, snapshot?.notifiedKey)

                    val pending = PendingUpdate(release, firstSeen)
                    _state.update {
                        it.copy(
                            ready = true,
                            checking = false,
                            pending = pending,
                            blocked = UpdatePolicy.isBlocked(firstSeen, checkedAt),
                            checkError = null,
                            lastCheckedAt = checkedAt,
                        )
                    }
                }

                is ReleaseCheck.Current -> {
                    runCatching { prefs.clearRelease(checkedAt) }
                    _state.update {
                        it.copy(
                            ready = true,
                            checking = false,
                            pending = null,
                            blocked = false,
                            checkError = null,
                            progress = 0f,
                            lastCheckedAt = checkedAt,
                        )
                    }
                }

                is ReleaseCheck.Failed -> {
                    runCatching { prefs.saveLastCheck(checkedAt, result.message) }
                    val pending = _state.value.pending
                    _state.update {
                        it.copy(
                            ready = true,
                            checking = false,
                            checkError = result.message,
                            lastCheckedAt = checkedAt,
                            blocked = pending != null &&
                                UpdatePolicy.isBlocked(pending.firstSeenAt, checkedAt),
                        )
                    }
                }
            }
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            val checkedAt = System.currentTimeMillis()
            runCatching { prefs.saveLastCheck(checkedAt, "Could not check for updates.") }
            _state.update {
                it.copy(
                    ready = true,
                    checking = false,
                    checkError = "Could not check for updates.",
                    lastCheckedAt = checkedAt,
                )
            }
        } finally {
            checkGate.unlock()
            _state.update { if (it.checking) it.copy(checking = false) else it }
        }
    }

    private suspend fun announce(release: ReleaseInfo, notifiedKey: String?) {
        if (notifiedKey == release.key) return
        val date = UpdateFormat.date(release.publishedAt, "d MMM")
        val added = runCatching {
            notificationDao.insert(
                NotificationEntity(
                    title = "A new Herbarium build is ready",
                    body = "A stable build was published $date. Install it from Settings → App update within 7 days.",
                    kind = "update",
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }.isSuccess
        if (added) runCatching { prefs.markNotified(release.key) }
    }

    private suspend fun performUpdate(pending: PendingUpdate) {
        val release = pending.release
        val apk = File(downloadDir(), "herbarium-${release.key.hashCode()}.apk")
        _state.update {
            it.copy(
                downloading = true,
                progress = 0f,
                notice = null,
                checkError = null,
                needsPermission = false,
            )
        }

        val downloaded = try {
            if (!apk.isFile || apk.length() != release.apkSize || !apkMatches(apk, release)) {
                apk.delete()
                download(release, apk)
            }
            apk
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            apk.delete()
            _state.update {
                it.copy(
                    downloading = false,
                    installing = false,
                    progress = 0f,
                    notice = friendlyDownloadError(error),
                )
            }
            return
        }

        if (!apkMatches(downloaded, release)) {
            downloaded.delete()
            _state.update {
                it.copy(
                    downloading = false,
                    installing = false,
                    progress = 0f,
                    notice = "This update does not match your app, so it was removed. Nothing was installed and your ledger is unchanged.",
                )
            }
            return
        }

        _state.update { it.copy(downloading = false, progress = 1f, installing = true) }
        val install = runCatching { ApkInstaller.install(context, downloaded) }
        if (install.isFailure) {
            val needsPermission = !canInstallUpdates()
            _state.update {
                it.copy(
                    installing = false,
                    needsPermission = needsPermission,
                    notice = if (needsPermission) {
                        "Android needs permission to install the update. Allow it, then tap Update now again."
                    } else {
                        "Android could not start the install. Your ledger is safe. Try again."
                    },
                )
            }
        } else {
            _state.update {
                it.copy(
                    installing = false,
                    notice = "Finish the install in Android's dialog. The downloaded file is deleted once it installs.",
                )
            }
        }
    }

    private suspend fun download(release: ReleaseInfo, target: File) = withContext(Dispatchers.IO) {
        val dir = target.parentFile ?: throw UpdateFailure("The download folder is missing.")
        if (!dir.isDirectory && !dir.mkdirs()) {
            throw UpdateFailure("Herbarium could not make room for the download.")
        }
        val part = File(dir, target.name + ".part")
        part.delete()

        val connection = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 30_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "Herbarium-Android")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw UpdateFailure("GitHub answered $code.")
            val total = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSize
            if (total > UpdatePolicy.MAX_APK_BYTES) {
                throw UpdateFailure("The update file looks too large.")
            }
            connection.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        read += count
                        if (read > UpdatePolicy.MAX_APK_BYTES) {
                            throw UpdateFailure("The update file looks too large.")
                        }
                        if (total > 0L) {
                            val progress = (read.toFloat() / total).coerceIn(0f, 0.99f)
                            _state.update {
                                if (it.downloading) it.copy(progress = progress) else it
                            }
                        }
                    }
                    if (total > 0L && read != total) {
                        throw UpdateFailure("The download stopped early. Try again.")
                    }
                }
            }
        } finally {
            connection.disconnect()
        }

        if (!part.renameTo(target)) {
            part.copyTo(target, overwrite = true)
            part.delete()
        }
        _state.update { it.copy(progress = 1f) }
    }

    private suspend fun cleanupOldDownloads() = withContext(Dispatchers.IO) {
        val installedAt = installedAt()
        val now = System.currentTimeMillis()
        downloadDir().listFiles()?.forEach { file ->
            val replaced = installedAt > 0L && file.lastModified() <= installedAt
            val stale = now - file.lastModified() > UpdatePolicy.STALE_DOWNLOAD_MS
            if (replaced || stale) runCatching { file.delete() }
        }
    }

    private fun installedAt(): Long = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    }.getOrDefault(0L)

    private fun downloadDir(): File = File(context.cacheDir, "updates")

    private fun apkMatches(apk: File, release: ReleaseInfo): Boolean = runCatching {
        val archive = context.packageManager
            .getPackageArchiveInfo(apk.absolutePath, signatureFlags)
            ?: return@runCatching false
        if (archive.packageName != context.packageName) return@runCatching false
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (versionCode != release.versionCode) return@runCatching false
        val remote = archive.signatureDigests()
        val local = context.packageManager
            .getPackageInfo(context.packageName, signatureFlags)
            .signatureDigests()
        remote.isNotEmpty() && remote == local
    }.getOrDefault(false)

    private val signatureFlags: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun PackageInfo.signatureDigests(): Set<String> {
        val certificates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = signingInfo ?: return emptySet()
            val signers = if (info.apkContentsSigners.isNotEmpty()) {
                info.apkContentsSigners
            } else {
                info.signingCertificateHistory
            }
            signers.map { it.toByteArray() }
        } else {
            signatures?.map { it.toByteArray() }.orEmpty()
        }
        return certificates.mapTo(HashSet()) { bytes ->
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { byte -> "%02x".format(byte) }
        }
    }

    private fun friendlyDownloadError(error: Throwable): String =
        if (error is UpdateFailure) {
            error.message ?: "The download did not finish. Try again."
        } else {
            "Could not download the update. Check the connection and try again."
        }

    private class UpdateFailure(message: String) : IOException(message)
}

private val Context.updateDataStore by preferencesDataStore(name = "herbarium_update")

private class UpdatePrefs(context: Context) {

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

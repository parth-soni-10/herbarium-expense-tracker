package com.herbarium.app.data.update

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** A stable GitHub release that carries an installable APK. */
data class ReleaseInfo(
    val key: String,
    val versionCode: Long,
    val publishedAt: Long,
    val apkUrl: String,
    val apkSize: Long,
    val pageUrl: String,
    val notes: String = "",
) {
    fun toJson(): String = JSONObject().apply {
        put("key", key)
        put("versionCode", versionCode)
        put("publishedAt", publishedAt)
        put("apkUrl", apkUrl)
        put("apkSize", apkSize)
        put("pageUrl", pageUrl)
        put("notes", notes)
    }.toString()

    companion object {
        fun fromJson(raw: String?): ReleaseInfo? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val json = JSONObject(raw)
                val key = json.optString("key")
                val versionCode = json.optLong("versionCode")
                val publishedAt = json.optLong("publishedAt")
                val apkUrl = json.optString("apkUrl")
                val pageUrl = json.optString("pageUrl")
                if (
                    key.isBlank() ||
                    versionCode <= 0L ||
                    publishedAt <= 0L ||
                    !apkUrl.startsWith("https://") ||
                    !pageUrl.startsWith("https://")
                ) {
                    null
                } else {
                    ReleaseInfo(
                        key = key,
                        versionCode = versionCode,
                        publishedAt = publishedAt,
                        apkUrl = apkUrl,
                        apkSize = json.optLong("apkSize").coerceAtLeast(0L),
                        pageUrl = pageUrl,
                        notes = json.optString("notes").trim().take(UpdatePolicy.MAX_NOTES),
                    )
                }
            }.getOrNull()
        }
    }
}

/** A release noticed on an earlier launch, with the day the app first saw it. */
data class PendingUpdate(
    val release: ReleaseInfo,
    val firstSeenAt: Long,
) {
    val deadlineAt: Long get() = UpdatePolicy.deadline(firstSeenAt)
}

data class UpdateState(
    val ready: Boolean = false,
    val checking: Boolean = false,
    val pending: PendingUpdate? = null,
    val blocked: Boolean = false,
    val checkError: String? = null,
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val installing: Boolean = false,
    val needsPermission: Boolean = false,
    val notice: String? = null,
    val lastCheckedAt: Long = 0L,
) {
    val busy: Boolean get() = downloading || installing
}

sealed interface ReleaseCheck {
    data class Available(val release: ReleaseInfo) : ReleaseCheck
    data object Current : ReleaseCheck
    data class Failed(val message: String) : ReleaseCheck
}

/** The small version file: the code, plus the couple of lines written for users. */
data class VersionInfo(
    val versionCode: Long,
    val notes: String = "",
)

/** The release fields that are available before the small version file is read. */
data class ReleaseCandidate(
    val releaseId: Long,
    val publishedAt: Long,
    val apkUrl: String,
    val apkSize: Long,
    val pageUrl: String,
    val versionUrl: String,
)

sealed interface ParsedRelease {
    data class Found(val candidate: ReleaseCandidate) : ParsedRelease
    data object NoVersion : ParsedRelease
    data class Failed(val message: String) : ParsedRelease
}

object UpdatePolicy {
    /** Release notes are short; anything longer is cut so the panel stays tidy. */
    const val MAX_NOTES = 400

    /** Shown instead of an update when this build is a preview. */
    const val PREVIEW_NOTICE =
        "Preview build. Updates are off here, so install the stable APK from the release page when you are done."

    /** One week from the first launch that saw a new release. */
    const val GRACE_MS = 7L * 24 * 60 * 60 * 1000
    const val CHECK_INTERVAL_MS = 60L * 60 * 1000
    const val MAX_APK_BYTES = 100L * 1024 * 1024
    const val STALE_DOWNLOAD_MS = 7L * 24 * 60 * 60 * 1000

    const val API_URL =
        "https://api.github.com/repos/parth-soni-10/herbarium-expense-tracker/releases/tags/stable-latest"
    const val PAGE_URL =
        "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/tag/stable-latest"
    const val APK_ASSET = "herbarium-stable.apk"
    const val VERSION_ASSET = "version.json"

    /**
     * A release is an update only when its version code is above the installed
     * build's version code. Upload and install times do not matter.
     */
    fun isNewer(releaseVersionCode: Long, installedVersionCode: Long): Boolean =
        releaseVersionCode > installedVersionCode

    fun deadline(firstSeenAt: Long): Long = firstSeenAt + GRACE_MS

    fun isBlocked(firstSeenAt: Long, now: Long): Boolean = now >= deadline(firstSeenAt)

    /** Whole or partial days left, rounded up, so the first day reads as seven. */
    fun daysLeft(firstSeenAt: Long, now: Long): Int {
        val millis = deadline(firstSeenAt) - now
        if (millis <= 0L) return 0
        return ((millis + 24L * 60 * 60 * 1000 - 1) / (24L * 60 * 60 * 1000)).toInt()
    }
}

object UpdateFormat {
    fun date(millis: Long, pattern: String = "d MMM yyyy"): String =
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}

/** Reads the small slice of the GitHub release payload the app needs. */
object ReleaseJson {

    /**
     * Finds the APK and the release's small [UpdatePolicy.VERSION_ASSET] file.
     * A release without the version file is reported as [ParsedRelease.NoVersion],
     * so older releases stay usable.
     */
    fun parseCandidate(body: String): ParsedRelease {
        val json = runCatching { JSONObject(body) }.getOrNull()
            ?: return ParsedRelease.Failed("GitHub sent a reply Herbarium did not understand.")

        val assets = json.optJSONArray("assets")
            ?: return ParsedRelease.Failed("The latest release has no files yet.")
        var apk: JSONObject? = null
        var version: JSONObject? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            when (asset.optString("name")) {
                UpdatePolicy.APK_ASSET -> apk = asset
                UpdatePolicy.VERSION_ASSET -> version = asset
            }
        }
        if (apk == null) return ParsedRelease.Failed("The latest release has no APK yet.")

        val apkUrl = apk.optString("browser_download_url")
        if (!apkUrl.startsWith("https://github.com/")) {
            return ParsedRelease.Failed("The update link did not come from GitHub.")
        }

        val publishedAt = parseIso(apk.optString("updated_at"))
            ?: parseIso(json.optString("updated_at"))
            ?: return ParsedRelease.Failed("The release has no publish time.")

        val size = apk.optLong("size").coerceAtLeast(0L)
        if (size > UpdatePolicy.MAX_APK_BYTES) {
            return ParsedRelease.Failed("The update file looks too large.")
        }
        val pageUrl = json.optString("html_url")
            .takeIf { it.startsWith("https://github.com/") }
            ?: UpdatePolicy.PAGE_URL

        if (version == null) return ParsedRelease.NoVersion
        val versionUrl = version.optString("browser_download_url")
        if (!versionUrl.startsWith("https://github.com/")) {
            return ParsedRelease.Failed("The update version link did not come from GitHub.")
        }

        return ParsedRelease.Found(
            ReleaseCandidate(
                releaseId = json.optLong("id"),
                publishedAt = publishedAt,
                apkUrl = apkUrl,
                apkSize = size,
                pageUrl = pageUrl,
                versionUrl = versionUrl,
            ),
        )
    }

    fun parseVersion(body: String): VersionInfo? = runCatching {
        val json = JSONObject(body)
        val code = json.optLong("versionCode")
        if (code <= 0L) {
            null
        } else {
            VersionInfo(code, json.optString("notes").trim().take(UpdatePolicy.MAX_NOTES))
        }
    }.getOrNull()

    fun parseVersionCode(body: String): Long? = parseVersion(body)?.versionCode

    /** Builds the release only when its version code is above the installed app. */
    fun check(
        candidate: ReleaseCandidate,
        versionCode: Long,
        installedVersionCode: Long,
        notes: String = "",
    ): ReleaseCheck {
        if (versionCode <= 0L) {
            return ReleaseCheck.Failed("The latest release has no version information.")
        }
        if (!UpdatePolicy.isNewer(versionCode, installedVersionCode)) return ReleaseCheck.Current
        return ReleaseCheck.Available(
            ReleaseInfo(
                key = "gh-${candidate.releaseId}-$versionCode",
                versionCode = versionCode,
                publishedAt = candidate.publishedAt,
                apkUrl = candidate.apkUrl,
                apkSize = candidate.apkSize,
                pageUrl = candidate.pageUrl,
                notes = notes.trim().take(UpdatePolicy.MAX_NOTES),
            ),
        )
    }

    fun parseIso(raw: String): Long? {
        if (raw.isBlank()) return null
        return runCatching {
            val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            format.parse(raw)?.time
        }.getOrNull()
    }
}

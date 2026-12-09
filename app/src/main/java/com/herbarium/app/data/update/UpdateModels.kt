package com.herbarium.app.data.update

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** A stable GitHub release that carries an installable APK. */
data class ReleaseInfo(
    val key: String,
    val publishedAt: Long,
    val apkUrl: String,
    val apkSize: Long,
    val pageUrl: String,
) {
    fun toJson(): String = JSONObject().apply {
        put("key", key)
        put("publishedAt", publishedAt)
        put("apkUrl", apkUrl)
        put("apkSize", apkSize)
        put("pageUrl", pageUrl)
    }.toString()

    companion object {
        fun fromJson(raw: String?): ReleaseInfo? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val json = JSONObject(raw)
                val key = json.optString("key")
                val publishedAt = json.optLong("publishedAt")
                val apkUrl = json.optString("apkUrl")
                val pageUrl = json.optString("pageUrl")
                if (
                    key.isBlank() ||
                    publishedAt <= 0L ||
                    !apkUrl.startsWith("https://") ||
                    !pageUrl.startsWith("https://")
                ) {
                    null
                } else {
                    ReleaseInfo(
                        key = key,
                        publishedAt = publishedAt,
                        apkUrl = apkUrl,
                        apkSize = json.optLong("apkSize").coerceAtLeast(0L),
                        pageUrl = pageUrl,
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

object UpdatePolicy {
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

    /**
     * The release asset is uploaded after the APK is built, so it is newer than the
     * install time of that same build. A newer upload means a new build to install.
     */
    fun isNewer(publishedAt: Long, installedAt: Long): Boolean = publishedAt > installedAt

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

    fun parse(body: String, installedAt: Long): ReleaseCheck {
        val json = runCatching { JSONObject(body) }.getOrNull()
            ?: return ReleaseCheck.Failed("GitHub sent a reply Herbarium did not understand.")

        val assets = json.optJSONArray("assets")
            ?: return ReleaseCheck.Failed("The latest release has no files yet.")
        var apk: JSONObject? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            if (asset.optString("name") == UpdatePolicy.APK_ASSET) {
                apk = asset
                break
            }
        }
        if (apk == null) return ReleaseCheck.Failed("The latest release has no APK yet.")

        val apkUrl = apk.optString("browser_download_url")
        if (!apkUrl.startsWith("https://github.com/")) {
            return ReleaseCheck.Failed("The update link did not come from GitHub.")
        }

        val publishedAt = parseIso(apk.optString("updated_at"))
            ?: parseIso(json.optString("updated_at"))
            ?: return ReleaseCheck.Failed("The release has no publish time.")
        if (!UpdatePolicy.isNewer(publishedAt, installedAt)) return ReleaseCheck.Current

        val size = apk.optLong("size").coerceAtLeast(0L)
        if (size > UpdatePolicy.MAX_APK_BYTES) {
            return ReleaseCheck.Failed("The update file looks too large.")
        }
        val pageUrl = json.optString("html_url")
            .takeIf { it.startsWith("https://github.com/") }
            ?: UpdatePolicy.PAGE_URL
        val releaseId = json.optLong("id")
        return ReleaseCheck.Available(
            ReleaseInfo(
                key = "gh-$releaseId-$publishedAt",
                publishedAt = publishedAt,
                apkUrl = apkUrl,
                apkSize = size,
                pageUrl = pageUrl,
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

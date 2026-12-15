package com.herbarium.app.data.update

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class UpdateFailure(message: String) : IOException(message)

/**
 * Downloads one release APK into [target] and reports the progress it reaches, so the
 * caller keeps ownership of the visible state.
 */
internal suspend fun downloadRelease(
    release: ReleaseInfo,
    target: File,
    onProgress: (Float) -> Unit,
) = withContext(Dispatchers.IO) {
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
                        onProgress((read.toFloat() / total).coerceIn(0f, 0.99f))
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
    onProgress(1f)
}

internal fun friendlyDownloadError(error: Throwable): String =
    if (error is UpdateFailure) {
        error.message ?: "The download did not finish. Try again."
    } else {
        "Could not download the update. Check the connection and try again."
    }

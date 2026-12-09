package com.herbarium.app.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The only network flow in Herbarium: ask the public GitHub release endpoint for the
 * stable build and read its small version file. No account, no token and no ledger
 * data leaves the device.
 */
class GitHubReleases(private val apiUrl: String = UpdatePolicy.API_URL) {

    suspend fun check(installedVersionCode: Long): ReleaseCheck = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 12_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Herbarium-Android")
            }
            when (val code = connection.responseCode) {
                404 -> ReleaseCheck.Current
                403, 429 -> ReleaseCheck.Failed("GitHub is busy. Try again in a little while.")
                !in 200..299 -> ReleaseCheck.Failed("GitHub answered $code.")
                else -> {
                    val body = connection.inputStream
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                    when (val parsed = ReleaseJson.parseCandidate(body)) {
                        is ParsedRelease.Failed -> ReleaseCheck.Failed(parsed.message)
                        is ParsedRelease.NoVersion -> ReleaseCheck.Current
                        is ParsedRelease.Found -> {
                            val version = fetchVersion(parsed.candidate.versionUrl)
                            if (version == null) {
                                ReleaseCheck.Failed("The latest release has no version information.")
                            } else {
                                ReleaseJson.check(
                                    parsed.candidate,
                                    version.versionCode,
                                    installedVersionCode,
                                    version.notes,
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: IOException) {
            ReleaseCheck.Failed("Could not reach GitHub. Check the connection.")
        } catch (_: Exception) {
            ReleaseCheck.Failed("Could not check for updates.")
        } finally {
            connection?.disconnect()
        }
    }

    /** Reads the version code and the release notes from the small release asset. */
    private fun fetchVersion(url: String): VersionInfo? {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Herbarium-Android")
            }
            if (connection.responseCode !in 200..299) return null
            if (connection.contentLengthLong > 4_096L) return null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = CharArray(1_024)
                val text = StringBuilder()
                var total = 0
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 4_096) return null
                    text.append(buffer, 0, count)
                }
                text.toString()
            }
            return ReleaseJson.parseVersion(body)
        } finally {
            connection?.disconnect()
        }
    }
}

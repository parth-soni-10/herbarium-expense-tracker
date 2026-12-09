package com.herbarium.app.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The only network request in Herbarium: ask the public GitHub release endpoint for the
 * stable build. No account, no token and no ledger data leaves the device.
 */
class GitHubReleases(private val apiUrl: String = UpdatePolicy.API_URL) {

    suspend fun check(installedAt: Long): ReleaseCheck = withContext(Dispatchers.IO) {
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
                    ReleaseJson.parse(body, installedAt)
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
}

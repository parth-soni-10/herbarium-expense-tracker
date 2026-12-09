package com.herbarium.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {

    private val day = 24L * 60 * 60 * 1000

    private val releaseJson = """
        {
          "id": 472454923,
          "html_url": "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/tag/stable-latest",
          "updated_at": "2026-12-08T13:32:08Z",
          "assets": [
            {
              "id": 850600766,
              "name": "herbarium-stable.aab",
              "size": 4280204,
              "updated_at": "2026-12-08T13:32:08Z",
              "browser_download_url": "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/download/stable-latest/herbarium-stable.aab"
            },
            {
              "id": 850600765,
              "name": "herbarium-stable.apk",
              "size": 1807288,
              "updated_at": "2026-12-08T13:32:06Z",
              "browser_download_url": "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/download/stable-latest/herbarium-stable.apk"
            }
          ]
        }
    """.trimIndent()

    private val releasedAt = requireNotNull(ReleaseJson.parseIso("2026-12-08T13:32:06Z"))

    @Test
    fun newerAssetMeansAnUpdate() {
        assertTrue(UpdatePolicy.isNewer(releasedAt, releasedAt - 1))
        assertFalse(UpdatePolicy.isNewer(releasedAt, releasedAt))
        assertFalse(UpdatePolicy.isNewer(releasedAt, releasedAt + day))
    }

    @Test
    fun deadlineIsSevenDaysFromFirstSeen() {
        val firstSeen = 1_000_000L
        assertEquals(firstSeen + 7 * day, UpdatePolicy.deadline(firstSeen))
        assertFalse(UpdatePolicy.isBlocked(firstSeen, firstSeen + 7 * day - 1))
        assertTrue(UpdatePolicy.isBlocked(firstSeen, firstSeen + 7 * day))
        assertTrue(UpdatePolicy.isBlocked(firstSeen, firstSeen + 30 * day))
    }

    @Test
    fun daysLeftRoundsUpAndStopsAtZero() {
        val firstSeen = 0L
        assertEquals(7, UpdatePolicy.daysLeft(firstSeen, 0L))
        assertEquals(7, UpdatePolicy.daysLeft(firstSeen, day - 1))
        assertEquals(1, UpdatePolicy.daysLeft(firstSeen, 7 * day - 1))
        assertEquals(0, UpdatePolicy.daysLeft(firstSeen, 7 * day))
    }

    @Test
    fun parsesTheStableApkAsset() {
        val check = ReleaseJson.parse(releaseJson, releasedAt - day)
        assertTrue(check is ReleaseCheck.Available)
        val release = (check as ReleaseCheck.Available).release
        assertEquals(1_807_288L, release.apkSize)
        assertTrue(release.apkUrl.endsWith("/herbarium-stable.apk"))
        assertEquals(releasedAt, release.publishedAt)
        assertEquals(
            "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/tag/stable-latest",
            release.pageUrl,
        )
        assertTrue(release.key.startsWith("gh-472454923-"))
    }

    @Test
    fun currentBuildHasNoUpdate() {
        assertTrue(ReleaseJson.parse(releaseJson, releasedAt) is ReleaseCheck.Current)
        assertTrue(ReleaseJson.parse(releaseJson, releasedAt + day) is ReleaseCheck.Current)
    }

    @Test
    fun rejectsAReleaseWithoutTheApk() {
        val noAssets = """{"id":1,"updated_at":"2026-12-08T13:32:08Z","assets":[]}"""
        assertTrue(ReleaseJson.parse(noAssets, 0L) is ReleaseCheck.Failed)
    }

    @Test
    fun rejectsANonGithubDownloadLink() {
        val unsafe = """
            {
              "id": 1,
              "updated_at": "2026-12-08T13:32:08Z",
              "assets": [{
                "name": "herbarium-stable.apk",
                "size": 100,
                "updated_at": "2026-12-08T13:32:06Z",
                "browser_download_url": "http://example.com/herbarium-stable.apk"
              }]
            }
        """.trimIndent()
        assertTrue(ReleaseJson.parse(unsafe, 0L) is ReleaseCheck.Failed)
    }

    @Test
    fun cachedReleaseRoundTripsThroughJson() {
        val check = ReleaseJson.parse(releaseJson, releasedAt - day) as ReleaseCheck.Available
        assertEquals(check.release, ReleaseInfo.fromJson(check.release.toJson()))
    }
}

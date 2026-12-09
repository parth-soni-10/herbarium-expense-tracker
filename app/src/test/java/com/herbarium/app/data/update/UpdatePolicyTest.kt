package com.herbarium.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
            },
            {
              "id": 850600767,
              "name": "version.json",
              "size": 20,
              "updated_at": "2026-12-08T13:32:09Z",
              "browser_download_url": "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/download/stable-latest/version.json"
            }
          ]
        }
    """.trimIndent()

    private val apkOnlyJson = """
        {
          "id": 1,
          "html_url": "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/tag/stable-latest",
          "updated_at": "2026-12-08T13:32:08Z",
          "assets": [
            {
              "name": "herbarium-stable.apk",
              "size": 1807288,
              "updated_at": "2026-12-08T13:32:06Z",
              "browser_download_url": "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/download/stable-latest/herbarium-stable.apk"
            }
          ]
        }
    """.trimIndent()

    private val releasedAt = requireNotNull(ReleaseJson.parseIso("2026-12-08T13:32:06Z"))

    private fun candidate(body: String = releaseJson): ReleaseCandidate =
        (ReleaseJson.parseCandidate(body) as ParsedRelease.Found).candidate

    @Test
    fun higherVersionCodeMeansAnUpdate() {
        assertTrue(UpdatePolicy.isNewer(5L, 4L))
        assertFalse(UpdatePolicy.isNewer(4L, 4L))
        assertFalse(UpdatePolicy.isNewer(3L, 4L))
    }

    @Test
    fun installAfterAReleaseStillGetsThePrompt() {
        // Only version codes decide this. No upload time or install time is used.
        assertTrue(
            ReleaseJson.check(candidate(), versionCode = 5L, installedVersionCode = 4L)
                is ReleaseCheck.Available,
        )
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
    fun parsesTheStableApkAndVersionAssets() {
        val candidate = candidate()
        assertEquals(1_807_288L, candidate.apkSize)
        assertTrue(candidate.apkUrl.endsWith("/herbarium-stable.apk"))
        assertTrue(candidate.versionUrl.endsWith("/version.json"))
        assertEquals(releasedAt, candidate.publishedAt)
        assertEquals(
            "https://github.com/parth-soni-10/herbarium-expense-tracker/releases/tag/stable-latest",
            candidate.pageUrl,
        )

        val release = (
            ReleaseJson.check(candidate, versionCode = 5L, installedVersionCode = 4L)
                as ReleaseCheck.Available
            ).release
        assertEquals(5L, release.versionCode)
        assertEquals("gh-472454923-5", release.key)
    }

    @Test
    fun currentBuildHasNoUpdate() {
        val candidate = candidate()
        assertTrue(ReleaseJson.check(candidate, 4L, 4L) is ReleaseCheck.Current)
        assertTrue(ReleaseJson.check(candidate, 3L, 4L) is ReleaseCheck.Current)
    }

    @Test
    fun rejectsAReleaseWithoutTheApk() {
        val noAssets = """{"id":1,"updated_at":"2026-12-08T13:32:08Z","assets":[]}"""
        assertTrue(ReleaseJson.parseCandidate(noAssets) is ParsedRelease.Failed)
    }

    @Test
    fun releaseWithoutTheVersionFileHasNoVersion() {
        assertTrue(ReleaseJson.parseCandidate(apkOnlyJson) is ParsedRelease.NoVersion)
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
        assertTrue(ReleaseJson.parseCandidate(unsafe) is ParsedRelease.Failed)
    }

    @Test
    fun readsVersionCodeMetadata() {
        assertEquals(7L, ReleaseJson.parseVersionCode("""{"versionCode":7}"""))
        assertNull(ReleaseJson.parseVersionCode("""{"versionCode":0}"""))
        assertNull(ReleaseJson.parseVersionCode("not json"))
    }

    @Test
    fun readsTheUserFacingNotes() {
        val version = ReleaseJson.parseVersion(
            """{"versionCode":8,"notes":"A calmer week.\nFaster start."}""",
        )
        assertEquals(8L, version?.versionCode)
        assertEquals("A calmer week.\nFaster start.", version?.notes)
        assertNull(ReleaseJson.parseVersion("""{"notes":"no code"}"""))
        assertEquals("", ReleaseJson.parseVersion("""{"versionCode":8}""")?.notes)
    }

    @Test
    fun notesReachTheReleaseAndSurviveTheCache() {
        val release = (
            ReleaseJson.check(candidate(), 5L, 4L, notes = "A calmer week.")
                as ReleaseCheck.Available
            ).release
        assertEquals("A calmer week.", release.notes)
        assertEquals(release, ReleaseInfo.fromJson(release.toJson()))
    }

    @Test
    fun cachedReleaseRoundTripsThroughJson() {
        val check = ReleaseJson.check(candidate(), 5L, 4L) as ReleaseCheck.Available
        assertEquals(check.release, ReleaseInfo.fromJson(check.release.toJson()))
    }
}

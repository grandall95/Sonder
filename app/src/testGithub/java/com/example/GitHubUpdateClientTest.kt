package com.example

import com.example.data.update.GitHubUpdateClient
import com.example.data.update.VersionComparator
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateClientTest {

    @Test
    fun versionComparator_parsesAndOrdersSemVerAccurately() {
        assertTrue(VersionComparator.isNewer("v0.1.2", "0.1.1"))
        assertTrue(VersionComparator.isNewer("0.2.0", "0.1.99"))
        assertTrue(VersionComparator.isNewer("1.0.0", "0.99.99"))
        assertFalse(VersionComparator.isNewer("0.1.2", "v0.1.2"))
        assertFalse(VersionComparator.isNewer("0.1.1", "0.1.2"))
        assertTrue(VersionComparator.isNewer("0.1.3", "0.1.3-beta.2"))
        assertTrue(VersionComparator.isNewer("0.1.3-beta.2", "0.1.3-beta.1"))
        assertTrue(VersionComparator.isNewer("0.1.3-alpha.1", "0.1.2"))
        assertFalse(VersionComparator.isNewer("not-a-version", "0.1.2"))
        assertNull(VersionComparator.parse("bad_tag"))
    }

    @Test
    fun gitHubUpdateClient_validatesHttpsAndSanitizesFilenames() {
        assertTrue(GitHubUpdateClient.isAllowedHttpsUrl("https://github.com/grandall95/Sonder/releases"))
        assertFalse(GitHubUpdateClient.isAllowedHttpsUrl("http://github.com/grandall95/Sonder/releases"))
        assertFalse(GitHubUpdateClient.isAllowedHttpsUrl("file:///sdcard/evil.apk"))
        assertFalse(GitHubUpdateClient.isAllowedHttpsUrl(""))
        assertEquals(
            "Sonder-v0.1.2-19-github.apk",
            GitHubUpdateClient.sanitizeFileName("../../Sonder-v0.1.2-19-github.apk")
        )
        assertEquals("my_release.apk", GitHubUpdateClient.sanitizeFileName("my release"))
    }

    @Test
    fun gitHubUpdateClient_strictlyMatchesGithubApkAssetNamingScheme() {
        assertTrue(GitHubUpdateClient.isExpectedGithubApkAsset("Sonder-v0.1.1-18-github.apk"))
        assertTrue(GitHubUpdateClient.isExpectedGithubApkAsset("Sonder-v0.1.2-19-github.apk"))
        assertTrue(GitHubUpdateClient.isExpectedGithubApkAsset("Sonder-v0.1.3-beta.1-20-github.apk"))

        assertFalse(GitHubUpdateClient.isExpectedGithubApkAsset("Sonder-0.1.2-universal-release.apk"))
        assertFalse(GitHubUpdateClient.isExpectedGithubApkAsset("Sonder-0.1.2-debug.apk"))
        assertFalse(GitHubUpdateClient.isExpectedGithubApkAsset("sonder-v0.1.2-19-github.apk"))
        assertFalse(GitHubUpdateClient.isExpectedGithubApkAsset("Sonder-v0.1.2-19-play.aab"))
        assertFalse(GitHubUpdateClient.isExpectedGithubApkAsset("Sonder-v0.1.2-19-github.apk.sha256"))
    }

    @Test
    fun gitHubUpdateClient_selectsLatestMatchingReleaseAndExtractsSha256() {
        val sampleSha = "a1b2c3d4e5f60718293a4b5c6d7e8f90123456789abcdef0123456789abcdef0"
        val releases = JSONArray().apply {
            // Draft release (ignored)
            put(JSONObject().apply {
                put("tag_name", "v0.9.9")
                put("draft", true)
                put("prerelease", false)
                put("assets", JSONArray().put(JSONObject().apply {
                    put("name", "Sonder-v0.9.9-99-github.apk")
                    put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.9.9/Sonder-v0.9.9-99-github.apk")
                    put("size", 12345L)
                }))
            })
            // Non-matching asset release (strictly ignored even though version is higher)
            put(JSONObject().apply {
                put("tag_name", "v0.5.0")
                put("draft", false)
                put("prerelease", false)
                put("assets", JSONArray().put(JSONObject().apply {
                    put("name", "Sonder-0.5.0-universal-release.apk")
                    put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.5.0/universal.apk")
                    put("size", 12345L)
                }))
            })
            // Pre-release v0.1.3-beta.1 with matching asset & SHA-256 in body
            put(JSONObject().apply {
                put("tag_name", "v0.1.3-beta.1")
                put("draft", false)
                put("prerelease", true)
                put("body", "Beta build\nSHA-256: $sampleSha")
                put("assets", JSONArray().put(JSONObject().apply {
                    put("name", "Sonder-v0.1.3-beta.1-20-github.apk")
                    put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.1.3-beta.1/Sonder-v0.1.3-beta.1-20-github.apk")
                    put("size", 20000L)
                }))
            })
            // Stable v0.1.2 with non-matching debug APK and matching github APK + asset digest
            put(JSONObject().apply {
                put("tag_name", "v0.1.2")
                put("draft", false)
                put("prerelease", false)
                put("assets", JSONArray().apply {
                    put(JSONObject().apply {
                        put("name", "Sonder-0.1.2-debug.apk")
                        put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.1.2/debug.apk")
                        put("size", 30000L)
                    })
                    put(JSONObject().apply {
                        put("name", "Sonder-v0.1.2-19-github.apk")
                        put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.1.2/Sonder-v0.1.2-19-github.apk")
                        put("size", 25000L)
                        put("digest", "sha256:$sampleSha")
                    })
                })
            })
        }

        val stableOnly = GitHubUpdateClient.selectLatestUpdate(
            releasesJson = releases,
            currentVersionName = "0.1.1",
            includePreReleases = false
        )
        assertNotNull(stableOnly)
        assertEquals("0.1.2", stableOnly?.versionName)
        assertEquals("Sonder-v0.1.2-19-github.apk", stableOnly?.assetFileName)
        assertEquals(sampleSha, stableOnly?.sha256Hex)

        val withPre = GitHubUpdateClient.selectLatestUpdate(
            releasesJson = releases,
            currentVersionName = "0.1.1",
            includePreReleases = true
        )
        assertNotNull(withPre)
        assertEquals("0.1.3-beta.1", withPre?.versionName)
        assertEquals("Sonder-v0.1.3-beta.1-20-github.apk", withPre?.assetFileName)
        assertEquals(sampleSha, withPre?.sha256Hex)

        val alreadyNewest = GitHubUpdateClient.selectLatestUpdate(
            releasesJson = releases,
            currentVersionName = "0.1.2",
            includePreReleases = false
        )
        assertNull(alreadyNewest)
    }
}

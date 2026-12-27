package com.example

import com.example.data.local.PreferencesRepository
import com.example.data.model.AppUiStyle
import com.example.data.model.GlassStyleConfig
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.SettingsSection
import com.example.data.model.UpdateChannel
import com.example.data.update.GitHubUpdateClient
import com.example.data.update.InstallerDetector
import com.example.data.update.VersionComparator
import com.example.ui.theme.metricsForUiStyle
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV012UnitTest {

    @Test
    fun versionComparator_parsesAndOrdersSemVerAccurately() {
        assertTrue(VersionComparator.isNewer("v0.0.12", "0.0.11"))
        assertTrue(VersionComparator.isNewer("0.1.0", "0.0.99"))
        assertTrue(VersionComparator.isNewer("1.0.0", "0.99.99"))
        assertFalse(VersionComparator.isNewer("0.0.12", "v0.0.12"))
        assertFalse(VersionComparator.isNewer("0.0.11", "0.0.12"))
        // Stable beats pre-release of same version
        assertTrue(VersionComparator.isNewer("0.0.13", "0.0.13-beta.2"))
        assertTrue(VersionComparator.isNewer("0.0.13-beta.2", "0.0.13-beta.1"))
        assertFalse(VersionComparator.isNewer("not-a-version", "0.0.12"))
        assertNull(VersionComparator.parse("bad_tag"))
    }

    @Test
    fun versionComparator_preReleaseOfNewerVersionIsNewerThanOlderStable() {
        assertTrue(VersionComparator.isNewer("0.0.13-alpha.1", "0.0.12"))
    }

    @Test
    fun installerDetector_routesPlayStoreAndExternalSourcesCorrectly() {
        assertEquals(UpdateChannel.PLAY_STORE, InstallerDetector.channelForInstaller("com.android.vending"))
        assertEquals(UpdateChannel.GITHUB, InstallerDetector.channelForInstaller(null))
        assertEquals(UpdateChannel.GITHUB, InstallerDetector.channelForInstaller("com.google.android.packageinstaller"))
        assertEquals(UpdateChannel.GITHUB, InstallerDetector.channelForInstaller("com.github.android"))
    }

    @Test
    fun gitHubUpdateClient_validatesHttpsAndSanitizesFilenames() {
        assertTrue(GitHubUpdateClient.isAllowedHttpsUrl("https://github.com/grandall95/Sonder/releases"))
        assertFalse(GitHubUpdateClient.isAllowedHttpsUrl("http://github.com/grandall95/Sonder/releases"))
        assertFalse(GitHubUpdateClient.isAllowedHttpsUrl("file:///sdcard/evil.apk"))
        assertFalse(GitHubUpdateClient.isAllowedHttpsUrl(""))
        assertEquals("Sonder-0.0.12.apk", GitHubUpdateClient.sanitizeFileName("../../Sonder-0.0.12.apk"))
        assertEquals("my_release.apk", GitHubUpdateClient.sanitizeFileName("my release"))
    }

    @Test
    fun gitHubUpdateClient_selectsLatestReleaseAndExtractsSha256() {
        val sampleSha = "a1b2c3d4e5f60718293a4b5c6d7e8f90123456789abcdef0123456789abcdef0"
        val releases = JSONArray().apply {
            // Draft release (should always be ignored)
            put(JSONObject().apply {
                put("tag_name", "v0.0.99")
                put("draft", true)
                put("prerelease", false)
                put("assets", JSONArray().put(JSONObject().apply {
                    put("name", "Sonder-0.0.99-universal.apk")
                    put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.0.99/Sonder.apk")
                    put("size", 12345L)
                }))
            })
            // Pre-release v0.0.13-beta.1
            put(JSONObject().apply {
                put("tag_name", "v0.0.13-beta.1")
                put("draft", false)
                put("prerelease", true)
                put("body", "Beta build\nSHA-256: $sampleSha")
                put("assets", JSONArray().put(JSONObject().apply {
                    put("name", "Sonder-0.0.13-beta.1-release.apk")
                    put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.0.13-beta.1/Sonder.apk")
                    put("size", 20000L)
                }))
            })
            // Stable v0.0.12 with asset digest
            put(JSONObject().apply {
                put("tag_name", "v0.0.12")
                put("draft", false)
                put("prerelease", false)
                put("assets", JSONArray().apply {
                    put(JSONObject().apply {
                        put("name", "Sonder-0.0.12-debug.apk")
                        put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.0.12/debug.apk")
                        put("size", 30000L)
                    })
                    put(JSONObject().apply {
                        put("name", "Sonder-0.0.12-universal-release.apk")
                        put("browser_download_url", "https://github.com/grandall95/Sonder/releases/download/v0.0.12/universal.apk")
                        put("size", 25000L)
                        put("digest", "sha256:$sampleSha")
                    })
                })
            })
        }

        val stableOnly = GitHubUpdateClient.selectLatestUpdate(
            releasesJson = releases,
            currentVersionName = "0.0.11",
            includePreReleases = false
        )
        assertNotNull(stableOnly)
        assertEquals("0.0.12", stableOnly?.versionName)
        assertEquals("Sonder-0.0.12-universal-release.apk", stableOnly?.assetFileName)
        assertEquals(sampleSha, stableOnly?.sha256Hex)

        val withPre = GitHubUpdateClient.selectLatestUpdate(
            releasesJson = releases,
            currentVersionName = "0.0.11",
            includePreReleases = true
        )
        assertNotNull(withPre)
        assertEquals("0.0.13-beta.1", withPre?.versionName)
        assertEquals(sampleSha, withPre?.sha256Hex)

        val alreadyNewest = GitHubUpdateClient.selectLatestUpdate(
            releasesJson = releases,
            currentVersionName = "0.0.12",
            includePreReleases = false
        )
        assertNull(alreadyNewest)
    }

    @Test
    fun glassStyleConfig_clampsAndRoundTripsJson() {
        val raw = GlassStyleConfig(
            transparency = 0.05f,
            blurIntensity = 5.0f,
            refractionStrength = -1.0f,
            specularHighlight = 0.77f,
            tintStrength = 0.42f
        )
        val clamped = raw.clamped()
        assertEquals(GlassStyleConfig.MIN_TRANSPARENCY, clamped.transparency, 0.001f)
        assertEquals(GlassStyleConfig.MAX_BLUR, clamped.blurIntensity, 0.001f)
        assertEquals(0f, clamped.refractionStrength, 0.001f)

        val encoded = PreferencesRepository.encodeGlassStyleConfigObject(clamped)
        val decoded = PreferencesRepository.decodeGlassStyleConfigObject(encoded, AppUiStyle.LIQUID_GLASS)
        assertEquals(clamped.transparency, decoded.transparency, 0.001f)
        assertEquals(clamped.blurIntensity, decoded.blurIntensity, 0.001f)
        assertEquals(clamped.refractionStrength, decoded.refractionStrength, 0.001f)
        assertEquals(clamped.specularHighlight, decoded.specularHighlight, 0.001f)
        assertEquals(clamped.tintStrength, decoded.tintStrength, 0.001f)
    }

    @Test
    fun uiStyles_exposeAllFourStylesWithDistinctMetrics() {
        assertEquals(4, AppUiStyle.entries.size)
        assertFalse(AppUiStyle.MATERIAL_3.isGlassStyle)
        assertFalse(AppUiStyle.ONE_UI.isGlassStyle)
        assertTrue(AppUiStyle.FROSTED_GLASS.isGlassStyle)
        assertTrue(AppUiStyle.LIQUID_GLASS.isGlassStyle)
        assertTrue(metricsForUiStyle(AppUiStyle.ONE_UI).cardCornerRadius > metricsForUiStyle(AppUiStyle.MATERIAL_3).cardCornerRadius)
        assertTrue(SettingsSection.entries.contains(SettingsSection.CUSTOM_ITEMS))
    }

    @Test
    fun releaseNotes_v012IsFirstAndPlayNotesUnder500Chars() {
        val latest = ReleaseNotesRegistry.allVersions.first()
        assertEquals("0.0.12", latest.versionName)
        assertEquals(12, latest.versionCode)
        assertTrue(latest.sections.isNotEmpty())
        assertTrue(
            "Google Play notes length ${ReleaseNotesRegistry.GOOGLE_PLAY_V012_NOTES.length} exceeds 500 chars",
            ReleaseNotesRegistry.GOOGLE_PLAY_V012_NOTES.length <= 500
        )
    }
}

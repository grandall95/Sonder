package com.example

import com.example.data.local.PreferencesRepository
import com.example.data.model.AppUiStyle
import com.example.data.model.GlassStyleConfig
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.SettingsSection
import com.example.ui.theme.metricsForUiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV012UnitTest {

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
    fun releaseNotes_v0012EntryAndPlayNotesUnder500Chars() {
        val v0012 = ReleaseNotesRegistry.currentVersion("0.0.12")
        assertEquals("0.0.12", v0012.versionName)
        assertEquals(12, v0012.versionCode)
        assertTrue(v0012.sections.isNotEmpty())
        assertTrue(
            "Google Play notes length ${ReleaseNotesRegistry.GOOGLE_PLAY_V012_NOTES.length} exceeds 500 chars",
            ReleaseNotesRegistry.GOOGLE_PLAY_V012_NOTES.length <= 500
        )
    }
}

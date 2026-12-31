package com.example

import com.example.data.model.ReleaseNotesRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV011BetaUnitTest {

    @Test
    fun releaseNotesV011AreCurrentAndPlayNotesWithinLimit() {
        val latest = ReleaseNotesRegistry.currentVersion("0.1.1")
        assertEquals("0.1.1", latest.versionName)
        assertEquals(18, latest.versionCode)
        assertTrue(latest.summary.isNotBlank())
        assertTrue(latest.sections.isNotEmpty())
        assertTrue(
            "Google Play v0.1.1 notes must be <= 500 chars, was ${ReleaseNotesRegistry.GOOGLE_PLAY_V011_BETA_NOTES.length}",
            ReleaseNotesRegistry.GOOGLE_PLAY_V011_BETA_NOTES.length <= 500
        )
    }

    @Test
    fun releaseNotesV011ContainAllThreeVisualFixes() {
        val latest = ReleaseNotesRegistry.currentVersion("0.1.1")
        val allTitles = latest.sections.flatMap { it.items }.map { it.title }
        assertTrue(allTitles.any { it.contains("New Entry", ignoreCase = true) })
        assertTrue(allTitles.any { it.contains("Background", ignoreCase = true) })
        assertTrue(allTitles.any { it.contains("Edge-to-Edge", ignoreCase = true) })
    }
}

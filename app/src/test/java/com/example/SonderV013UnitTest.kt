package com.example

import com.example.data.model.ReleaseNotesRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV013UnitTest {

    @Test
    fun releaseNotesV013AreFirstAndIncrementVersion() {
        val latest = ReleaseNotesRegistry.currentVersion("0.1.3")
        assertEquals("0.1.3", latest.versionName)
        assertEquals(20, latest.versionCode)
        assertTrue(latest.summary.isNotBlank())
        assertTrue(latest.sections.isNotEmpty())
        assertTrue(ReleaseNotesRegistry.GOOGLE_PLAY_V013_BETA_NOTES.contains("0.1.3"))
        assertTrue(ReleaseNotesRegistry.GOOGLE_PLAY_V013_BETA_NOTES.contains("20"))
    }
}

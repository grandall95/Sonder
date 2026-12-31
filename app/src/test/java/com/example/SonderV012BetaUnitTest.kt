package com.example

import com.example.data.model.ReleaseNotesRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV012BetaUnitTest {

    @Test
    fun releaseNotesV012AreFirstAndDescribeFlavorSplit() {
        val latest = ReleaseNotesRegistry.allVersions.first()
        assertEquals("0.1.2", latest.versionName)
        assertEquals(19, latest.versionCode)
        assertTrue(latest.summary.isNotBlank())
        assertTrue(latest.sections.isNotEmpty())

        val allTitles = latest.sections.flatMap { it.items }.map { it.title }
        assertTrue(allTitles.any { it.contains("Flavor Split", ignoreCase = true) })
        assertTrue(allTitles.any { it.contains("Asset Matching", ignoreCase = true) })
    }
}

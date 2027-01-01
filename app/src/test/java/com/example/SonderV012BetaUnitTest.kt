package com.example

import com.example.data.model.ReleaseNotesRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV012BetaUnitTest {

    @Test
    fun releaseNotesV012DescribeFlavorSplit() {
        val v012 = ReleaseNotesRegistry.allVersions.first { it.versionName == "0.1.2" }
        assertEquals("0.1.2", v012.versionName)
        assertEquals(19, v012.versionCode)
        assertTrue(v012.summary.isNotBlank())
        assertTrue(v012.sections.isNotEmpty())

        val allTitles = v012.sections.flatMap { it.items }.map { it.title }
        assertTrue(allTitles.any { it.contains("Flavor Split", ignoreCase = true) })
        assertTrue(allTitles.any { it.contains("Asset Matching", ignoreCase = true) })
    }
}

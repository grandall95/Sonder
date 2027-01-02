package com.example

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.example.data.model.ReleaseNotesRegistry
import com.example.ui.theme.oneUiCardContainerColor
import com.example.ui.theme.oneUiSubCardContainerColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV014UnitTest {

    @Test
    fun releaseNotesV014AreFirstAndPlayNotesWithinLimit() {
        val latest = ReleaseNotesRegistry.allVersions.first { it.versionName == "0.1.4" }
        assertEquals("0.1.4", latest.versionName)
        assertEquals(21, latest.versionCode)
        assertTrue(latest.summary.isNotBlank())
        assertTrue(latest.sections.isNotEmpty())
        assertTrue(ReleaseNotesRegistry.GOOGLE_PLAY_V014_BETA_NOTES.contains("0.1.4"))
        assertTrue(ReleaseNotesRegistry.GOOGLE_PLAY_V014_BETA_NOTES.contains("21"))
        assertTrue(
            "Google Play v0.1.4 notes must be <= 500 chars, was ${ReleaseNotesRegistry.GOOGLE_PLAY_V014_BETA_NOTES.length}",
            ReleaseNotesRegistry.GOOGLE_PLAY_V014_BETA_NOTES.length <= 500
        )
    }

    @Test
    fun oneUiCardAndSubCardColorsAreAlwaysOpaque() {
        val schemes = listOf(
            false to lightColorScheme(),
            true to darkColorScheme()
        )
        for ((isDark, scheme) in schemes) {
            val trueBlackOptions = if (isDark) listOf(false, true) else listOf(false)
            for (trueBlack in trueBlackOptions) {
                for (accented in listOf(false, true)) {
                    val cardColor = oneUiCardContainerColor(
                        scheme = scheme,
                        isDark = isDark,
                        trueBlack = trueBlack,
                        accented = accented
                    )
                    assertEquals(
                        "OneUI card must be opaque (isDark=$isDark, trueBlack=$trueBlack, accented=$accented)",
                        1f,
                        cardColor.alpha,
                        0.0001f
                    )
                    for (error in listOf(false, true)) {
                        val subCardColor = oneUiSubCardContainerColor(
                            scheme = scheme,
                            isDark = isDark,
                            trueBlack = trueBlack,
                            accented = accented,
                            error = error
                        )
                        assertEquals(
                            "OneUI sub-card must be opaque (isDark=$isDark, trueBlack=$trueBlack, accented=$accented, error=$error)",
                            1f,
                            subCardColor.alpha,
                            0.0001f
                        )
                    }
                }
            }
        }
    }
}

package com.example

import com.example.data.ai.WellnessAiEngine
import com.example.data.export.ReportPdfGenerator
import com.example.data.export.WellnessReportPayload
import com.example.data.model.AppUiStyle
import com.example.data.model.CustomAiProvider
import com.example.data.model.ExportContentType
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.SettingsSection
import com.example.data.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV016UnitTest {

    @Test
    fun byokProvidersExposeValidTermsAndPrivacyLinks() {
        val namedProviders = listOf(
            CustomAiProvider.GEMINI,
            CustomAiProvider.OPENAI,
            CustomAiProvider.GROK,
            CustomAiProvider.GROQ,
            CustomAiProvider.OPENROUTER
        )
        namedProviders.forEach { provider ->
            assertTrue("${provider.name} should report hasLegalLinks", provider.hasLegalLinks)
            assertTrue(
                "${provider.name} termsOfUseUrl must use https://",
                provider.termsOfUseUrl.startsWith("https://")
            )
            assertTrue(
                "${provider.name} privacyPolicyUrl must use https://",
                provider.privacyPolicyUrl.startsWith("https://")
            )
        }
        assertFalse(CustomAiProvider.OPENAI_COMPATIBLE.hasLegalLinks)
        assertEquals("", CustomAiProvider.OPENAI_COMPATIBLE.termsOfUseUrl)
        assertEquals("", CustomAiProvider.OPENAI_COMPATIBLE.privacyPolicyUrl)
    }

    @Test
    fun personalizationFormatterHandlesBlankAndProvidedNames() {
        assertEquals("", PersonalizationFormatter.sanitizeUserName("   "))
        assertEquals("Alex Rivera", PersonalizationFormatter.sanitizeUserName("  Alex   Rivera  "))
        assertEquals(
            PersonalizationFormatter.MAX_USER_NAME_LENGTH,
            PersonalizationFormatter.sanitizeUserName("A".repeat(64)).length
        )

        assertEquals("Good morning.", PersonalizationFormatter.formatGreeting("Good morning", ""))
        assertEquals("Good morning.", PersonalizationFormatter.formatGreeting("Good morning", "   "))
        assertEquals("Good evening, Alex.", PersonalizationFormatter.formatGreeting("Good evening", "Alex"))

        assertEquals(
            "Mood trends, contributing factors, bi-weekly screenings & self-care.",
            PersonalizationFormatter.formatInsightsSubtitle("")
        )
        assertEquals(
            "Mood trends, contributing factors, bi-weekly screenings & self-care for Alex.",
            PersonalizationFormatter.formatInsightsSubtitle("Alex")
        )
    }

    @Test
    fun userPreferencesEffectiveAiUserNameRespectsToggle() {
        val anonymous = UserPreferences()
        assertFalse(anonymous.hasUserName)
        assertEquals("", anonymous.effectiveAiUserName)

        val shared = UserPreferences(userName = "Alex", shareNameWithAi = true)
        assertTrue(shared.hasUserName)
        assertEquals("Alex", shared.effectiveAiUserName)

        val privateLocal = UserPreferences(userName = "Alex", shareNameWithAi = false)
        assertTrue(privateLocal.hasUserName)
        assertEquals("", privateLocal.effectiveAiUserName)
    }

    @Test
    fun aiPromptsIncludeUserNameOnlyWhenProvided() {
        val withoutName = WellnessAiEngine.buildPreviewableDefaultJournalPrompt(
            aiName = "Sonder",
            allowEmojis = true,
            userName = ""
        )
        assertFalse(withoutName.contains("The user's name is"))

        val withName = WellnessAiEngine.buildPreviewableDefaultJournalPrompt(
            aiName = "Sonder",
            allowEmojis = true,
            userName = "Alex"
        )
        assertTrue(withName.contains("The user's name is Alex."))

        val systemWithName = WellnessAiEngine.buildJournalSystemPrompt(
            aiName = "Sonder",
            userName = "Alex"
        )
        assertTrue(systemWithName.contains("The user's name is Alex."))
    }

    @Test
    fun markdownReportsIncludePreparedForOnlyWhenNameProvided() {
        val basePayload = WellnessReportPayload(
            contentType = ExportContentType.JOURNAL_AND_MOODS,
            rangeLabel = "Last 7 Days",
            dateRangeDisplay = "Dec 23, 2026 to Dec 29, 2026",
            exportedAtMillis = 1798500000000L,
            checkIns = emptyList(),
            dailyEntries = emptyList(),
            chatMessagesByDate = emptyMap(),
            assessments = emptyList(),
            userName = ""
        )
        assertFalse(ReportPdfGenerator.generateMarkdown(basePayload).contains("Prepared for:"))
        assertTrue(
            ReportPdfGenerator.generateMarkdown(basePayload.copy(userName = "Alex"))
                .contains("- **Prepared for:** Alex")
        )

        val screeningsPayload = basePayload.copy(contentType = ExportContentType.SCREENINGS_ONLY)
        assertFalse(ReportPdfGenerator.generateMarkdown(screeningsPayload).contains("Prepared for:"))
        assertTrue(
            ReportPdfGenerator.generateMarkdown(screeningsPayload.copy(userName = "Alex"))
                .contains("- **Prepared for:** Alex")
        )
    }

    @Test
    fun uiStyleGatingMatchesAndroidSdkLevels() {
        // Android 9 (API 28)
        assertTrue(AppUiStyle.MATERIAL_3.isSupportedOn(28))
        assertTrue(AppUiStyle.ONE_UI.isSupportedOn(28))
        assertFalse(AppUiStyle.FROSTED_GLASS.isSupportedOn(28))
        assertFalse(AppUiStyle.LIQUID_GLASS.isSupportedOn(28))
        assertEquals(AppUiStyle.MATERIAL_3, AppUiStyle.fromNameSupported("FROSTED_GLASS", 28))
        assertEquals(AppUiStyle.MATERIAL_3, AppUiStyle.fromNameSupported("LIQUID_GLASS", 28))
        assertEquals("Requires Android 12 or higher", AppUiStyle.FROSTED_GLASS.unavailableReason(28))
        assertEquals("Requires Android 13 or higher", AppUiStyle.LIQUID_GLASS.unavailableReason(28))

        // Android 12 (API 31)
        assertTrue(AppUiStyle.FROSTED_GLASS.isSupportedOn(31))
        assertFalse(AppUiStyle.LIQUID_GLASS.isSupportedOn(31))
        assertNull(AppUiStyle.FROSTED_GLASS.unavailableReason(31))
        assertEquals(AppUiStyle.FROSTED_GLASS, AppUiStyle.fromNameSupported("FROSTED_GLASS", 31))
        assertEquals(AppUiStyle.MATERIAL_3, AppUiStyle.fromNameSupported("LIQUID_GLASS", 31))

        // Android 13 (API 33+)
        assertTrue(AppUiStyle.FROSTED_GLASS.isSupportedOn(33))
        assertTrue(AppUiStyle.LIQUID_GLASS.isSupportedOn(33))
        assertNull(AppUiStyle.LIQUID_GLASS.unavailableReason(33))
        assertEquals(AppUiStyle.LIQUID_GLASS, AppUiStyle.fromNameSupported("LIQUID_GLASS", 33))
    }

    @Test
    fun settingsSectionPlacesPersonalizationAfterAiEngine() {
        val aiIndex = SettingsSection.entries.indexOf(SettingsSection.AI_ENGINE)
        val persIndex = SettingsSection.entries.indexOf(SettingsSection.PERSONALIZATION)
        assertEquals(aiIndex + 1, persIndex)
    }

    @Test
    fun releaseNotesV016ArePresentAndPlayNotesWithinLimit() {
        val v016 = ReleaseNotesRegistry.allVersions.first { it.versionName == "0.0.16" }
        assertEquals("0.0.16", v016.versionName)
        assertEquals(16, v016.versionCode)
        assertTrue(v016.summary.isNotBlank())
        assertTrue(
            "Google Play v0.0.16 notes must be <= 500 chars, was ${ReleaseNotesRegistry.GOOGLE_PLAY_V016_NOTES.length}",
            ReleaseNotesRegistry.GOOGLE_PLAY_V016_NOTES.length <= 500
        )
    }
}

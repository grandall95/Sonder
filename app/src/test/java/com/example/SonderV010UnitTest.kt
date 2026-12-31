package com.example

import com.example.data.ai.AiReportFormatter
import com.example.data.model.AutoBackupSettings
import com.example.data.model.AutoExportSettings
import com.example.data.model.AutoSetupValidation
import com.example.data.model.ExportFormat
import com.example.data.model.OnboardingEligibility
import com.example.data.model.OnboardingStep
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV010UnitTest {

    @Test
    fun releaseNotesV010AreCurrentAndPlayNotesWithinLimit() {
        val v010 = ReleaseNotesRegistry.allVersions.first { it.versionName == "0.1.0" }
        assertEquals("0.1.0", v010.versionName)
        assertEquals(17, v010.versionCode)
        assertTrue(v010.summary.isNotBlank())
        assertTrue(v010.sections.isNotEmpty())
        assertTrue(
            "Google Play v0.1.0 notes must be <= 500 chars, was ${ReleaseNotesRegistry.GOOGLE_PLAY_V010_BETA_NOTES.length}",
            ReleaseNotesRegistry.GOOGLE_PLAY_V010_BETA_NOTES.length <= 500
        )
    }

    @Test
    fun onboardingHasEightStepsAndFreshInstallEligibilityWorks() {
        assertEquals(8, OnboardingStep.entries.size)
        assertEquals(OnboardingStep.WELCOME, OnboardingStep.entries.first())
        assertEquals(OnboardingStep.SUMMARY, OnboardingStep.entries.last())
        assertFalse(UserPreferences().onboardingCompleted)

        // Fresh install -> auto show
        assertTrue(
            OnboardingEligibility.shouldAutoShow(
                onboardingCompleted = false,
                lastSeenReleaseNotesVersionCode = 0,
                totalExistingRecords = 0
            )
        )
        // Already completed -> never auto show
        assertFalse(
            OnboardingEligibility.shouldAutoShow(
                onboardingCompleted = true,
                lastSeenReleaseNotesVersionCode = 0,
                totalExistingRecords = 0
            )
        )
        // Upgrading user who already saw an older version's release notes -> skip
        assertFalse(
            OnboardingEligibility.shouldAutoShow(
                onboardingCompleted = false,
                lastSeenReleaseNotesVersionCode = 16,
                totalExistingRecords = 0
            )
        )
        // Upgrading user with existing logs -> skip
        assertFalse(
            OnboardingEligibility.shouldAutoShow(
                onboardingCompleted = false,
                lastSeenReleaseNotesVersionCode = 0,
                totalExistingRecords = 3
            )
        )
    }

    @Test
    fun aiReportFormatterIncludesMetadataRespectsPrivacyToggleAndRedactsSecrets() {
        val target = AiReportFormatter.AiReportTarget(
            contentType = "Conversational Reply",
            engineLabel = "Sonder (Gemini 4 Helium)",
            promptUsed = "SYSTEM: You are Sonder. Key sk-1234567890abcdef123456",
            sentContextData = "Mood: Steady (3/5), Feeling: Calm, Bearer my_secret_token_value",
            aiResponseText = "Here is a calm reflection."
        )

        val withData = AiReportFormatter.formatReport(
            target = target,
            includeContextData = true,
            userComments = "Felt a bit generic.",
            appVersionName = "0.1.0",
            appVersionCode = 17,
            buildHash = "abc1234",
            androidVersion = "Android 15 (API 35)",
            deviceModel = "Google Pixel 9"
        )
        assertEquals("sonder.ai-reporting@gagerandall.page", withData.recipientEmail)
        assertTrue(withData.subject.contains("0.1.0"))
        assertTrue(withData.subject.contains("#17"))
        assertTrue(withData.fullBody.contains("App Version: 0.1.0"))
        assertTrue(withData.fullBody.contains("Version Code: 17"))
        assertTrue(withData.fullBody.contains("Build #: abc1234"))
        assertTrue(withData.fullBody.contains("Felt a bit generic."))
        assertTrue(withData.fullBody.contains("Here is a calm reflection."))
        assertTrue(withData.fullBody.contains("SYSTEM: You are Sonder."))
        assertTrue(withData.fullBody.contains("Mood: Steady (3/5)"))
        assertFalse(withData.fullBody.contains("sk-1234567890abcdef123456"))
        assertFalse(withData.fullBody.contains("my_secret_token_value"))
        assertTrue(withData.fullBody.contains("[REDACTED_API_KEY]"))
        assertTrue(withData.fullBody.contains("[REDACTED]"))
        assertFalse(withData.wasTruncatedForMailto)

        val withoutData = AiReportFormatter.formatReport(
            target = target,
            includeContextData = false,
            userComments = "",
            appVersionName = "0.1.0",
            appVersionCode = 17,
            buildHash = "N/A",
            androidVersion = "Android 15 (API 35)",
            deviceModel = "Google Pixel 9"
        )
        assertFalse(withoutData.fullBody.contains("Mood: Steady (3/5)"))
        assertFalse(withoutData.fullBody.contains("SYSTEM: You are Sonder."))
        assertTrue(withoutData.fullBody.contains("(Excluded by user preference for privacy.)"))
    }

    @Test
    fun aiReportFormatterTruncatesOversizedMailtoBody() {
        val hugeTarget = AiReportFormatter.AiReportTarget(
            contentType = "AI Trend Analysis",
            engineLabel = "Sonder (Gemini Nano)",
            promptUsed = "P".repeat(9_000),
            sentContextData = "D".repeat(9_000),
            aiResponseText = "R".repeat(500)
        )
        val report = AiReportFormatter.formatReport(
            target = hugeTarget,
            includeContextData = true,
            userComments = "Too long",
            appVersionName = "0.1.0",
            appVersionCode = 17,
            buildHash = "abc1234",
            androidVersion = "Android 15 (API 35)",
            deviceModel = "Pixel"
        )
        assertTrue(report.wasTruncatedForMailto)
        assertTrue(report.mailtoBody.length <= AiReportFormatter.MAX_MAILTO_BODY_CHARS)
        assertTrue(report.fullBody.length > AiReportFormatter.MAX_MAILTO_BODY_CHARS)
    }

    @Test
    fun nanoAvailabilitySelectableFlagMatchesSupportStates() {
        assertTrue(com.example.data.ai.NanoAvailability.Available.isSelectable)
        assertTrue(com.example.data.ai.NanoAvailability.Downloadable.isSelectable)
        assertTrue(com.example.data.ai.NanoAvailability.Downloading(1024L).isSelectable)
        assertFalse(com.example.data.ai.NanoAvailability.Checking.isSelectable)
        assertFalse(com.example.data.ai.NanoAvailability.Unavailable("Not supported").isSelectable)
    }

    @Test
    fun screeningReminderDefaultsOffOnFreshInstall() {
        assertFalse(ScreeningReminderSchedule().enabled)
        assertFalse(UserPreferences().screeningReminder.enabled)
        assertFalse(UserPreferences().notificationPermissionRequested)
        assertEquals(0, UserPreferences().activeReminderCount)
    }

    @Test
    fun autoBackupValidationChecksFolderAndPassphrase() {
        val emptyEncrypted = AutoBackupSettings(folderUriString = "", encrypted = true)
        assertFalse(AutoSetupValidation.isBackupReady(emptyEncrypted, hasSavedPassphrase = false))
        assertEquals(
            listOf("choose a backup folder", "set a backup passphrase"),
            AutoSetupValidation.missingBackupRequirements(emptyEncrypted, hasSavedPassphrase = false)
        )

        val folderOnlyEncrypted = emptyEncrypted.copy(folderUriString = "content://tree/backup")
        assertFalse(AutoSetupValidation.isBackupReady(folderOnlyEncrypted, hasSavedPassphrase = false))
        assertEquals(
            listOf("set a backup passphrase"),
            AutoSetupValidation.missingBackupRequirements(folderOnlyEncrypted, hasSavedPassphrase = false)
        )
        assertTrue(AutoSetupValidation.isBackupReady(folderOnlyEncrypted, hasSavedPassphrase = true))

        val folderOnlyUnencrypted = folderOnlyEncrypted.copy(encrypted = false)
        assertTrue(AutoSetupValidation.isBackupReady(folderOnlyUnencrypted, hasSavedPassphrase = false))
        assertTrue(AutoSetupValidation.missingBackupRequirements(folderOnlyUnencrypted, hasSavedPassphrase = false).isEmpty())
    }

    @Test
    fun autoExportValidationChecksFolderFormatAndPdfPassphrase() {
        val mdNoFolder = AutoExportSettings(format = ExportFormat.MARKDOWN, folderUriString = "")
        assertFalse(AutoSetupValidation.isExportReady(mdNoFolder, hasSavedPdfPassphrase = false))
        assertEquals(
            listOf("choose a destination folder"),
            AutoSetupValidation.missingExportRequirements(mdNoFolder, hasSavedPdfPassphrase = false)
        )

        val mdReady = mdNoFolder.copy(folderUriString = "content://tree/exports", passwordProtectPdf = true)
        assertTrue(AutoSetupValidation.isExportReady(mdReady, hasSavedPdfPassphrase = false))

        val pdfUnprotected = AutoExportSettings(
            format = ExportFormat.PDF,
            passwordProtectPdf = false,
            folderUriString = "content://tree/exports"
        )
        assertTrue(AutoSetupValidation.isExportReady(pdfUnprotected, hasSavedPdfPassphrase = false))

        val pdfProtected = pdfUnprotected.copy(passwordProtectPdf = true)
        assertFalse(AutoSetupValidation.isExportReady(pdfProtected, hasSavedPdfPassphrase = false))
        assertEquals(
            listOf("set a PDF passphrase"),
            AutoSetupValidation.missingExportRequirements(pdfProtected, hasSavedPdfPassphrase = false)
        )
        assertTrue(AutoSetupValidation.isExportReady(pdfProtected, hasSavedPdfPassphrase = true))
    }
}

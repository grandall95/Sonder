package com.example

import com.example.data.assessments.Assessments
import com.example.data.export.ReportPdfGenerator
import com.example.data.export.WellnessReportPayload
import com.example.data.model.AssessmentQuestions
import com.example.data.model.AssessmentType
import com.example.data.model.ExportContentType
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.reminder.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GithubAssessmentsTest {

    @Test
    fun githubAssessmentsFacade_exposesFullScreeningFeature() {
        assertTrue(Assessments.isAvailable)
        assertEquals(ExportContentType.entries, Assessments.availableExportContentTypes)
        assertTrue(Assessments.shouldScheduleAutoExport(ExportContentType.SCREENINGS_ONLY))
        assertTrue(Assessments.isScreeningReminderAction(ReminderScheduler.TYPE_SCREENING))
        assertTrue(Assessments.isScreeningReminderAction(ReminderScheduler.TYPE_BIWEEKLY))
        assertFalse(Assessments.shouldSkipNotification(ReminderScheduler.TYPE_SCREENING))
        assertEquals("PHQ-9", Assessments.labelFor(AssessmentType.PHQ9))
        assertEquals("GAD-7", Assessments.labelFor(AssessmentType.GAD7))
        assertEquals(9, Assessments.itemsFor(AssessmentType.PHQ9).size)
        assertEquals(7, Assessments.itemsFor(AssessmentType.GAD7).size)
        assertEquals("Moderately Severe", Assessments.severityBand(AssessmentType.PHQ9, 15))
        assertEquals("Severe", Assessments.severityBand(AssessmentType.GAD7, 15))
        assertTrue(AssessmentQuestions.shouldShowSupportResources(AssessmentType.PHQ9, listOf(0, 0, 0, 0, 0, 0, 0, 0, 1), 1))
        assertTrue(Assessments.extraCredits().any { it.name.contains("PHQ-9") && it.name.contains("GAD-7") })
    }

    @Test
    fun githubInsightsSubtitleAndScreeningsMarkdownIncludeExpectedContent() {
        assertEquals(
            "Mood trends, contributing factors, bi-weekly screenings & self-care.",
            PersonalizationFormatter.formatInsightsSubtitle("")
        )
        assertEquals(
            "Mood trends, contributing factors, bi-weekly screenings & self-care for Alex.",
            PersonalizationFormatter.formatInsightsSubtitle("Alex")
        )

        val screeningsPayload = WellnessReportPayload(
            contentType = ExportContentType.SCREENINGS_ONLY,
            rangeLabel = "Last 7 Days",
            dateRangeDisplay = "Dec 23, 2026 to Dec 29, 2026",
            exportedAtMillis = 1798500000000L,
            checkIns = emptyList(),
            dailyEntries = emptyList(),
            chatMessagesByDate = emptyMap(),
            assessments = emptyList(),
            userName = ""
        )
        val withoutName = ReportPdfGenerator.generateMarkdown(screeningsPayload)
        assertTrue(withoutName.contains("PHQ-9"))
        assertFalse(withoutName.contains("Prepared for:"))
        assertTrue(
            ReportPdfGenerator.generateMarkdown(screeningsPayload.copy(userName = "Alex"))
                .contains("- **Prepared for:** Alex")
        )
    }

    @Test
    fun githubReleaseNotesV013MentionChannelSplitAndAssessments() {
        val latest = ReleaseNotesRegistry.currentVersion("0.1.3")
        assertEquals("0.1.3", latest.versionName)
        assertEquals(20, latest.versionCode)
        assertTrue(latest.summary.contains("PHQ-9"))
        assertTrue(latest.summary.contains("GAD-7"))
    }
}

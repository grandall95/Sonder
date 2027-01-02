package com.example

import com.example.data.ai.LocalPatternSnapshot
import com.example.data.assessments.Assessments
import com.example.data.export.ReportPdfGenerator
import com.example.data.export.WellnessReportPayload
import com.example.data.model.AssessmentType
import com.example.data.model.ExportContentType
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.ReminderCategory
import com.example.data.reminder.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class PlayAssessmentsTest {

    @Test
    fun playAssessmentsFacade_reportsFeatureUnavailableAndExposesNoClinicalContent() {
        assertFalse(Assessments.isAvailable)
        assertEquals(listOf(ExportContentType.JOURNAL_AND_MOODS), Assessments.availableExportContentTypes)
        assertEquals(
            listOf(ReminderCategory.TEMP_CHECK, ReminderCategory.EVENING),
            Assessments.availableReminderCategories
        )
        assertFalse(Assessments.shouldScheduleAutoExport(ExportContentType.SCREENINGS_ONLY))
        assertFalse(Assessments.isScreeningReminderAction(ReminderScheduler.TYPE_SCREENING))
        assertFalse(Assessments.isScreeningReminderAction(ReminderScheduler.TYPE_BIWEEKLY))
        assertTrue(Assessments.shouldSkipNotification(ReminderScheduler.TYPE_SCREENING))
        assertTrue(Assessments.shouldSkipNotification(ReminderScheduler.TYPE_BIWEEKLY))
        assertEquals("", Assessments.labelFor(AssessmentType.PHQ9))
        assertEquals("", Assessments.fullNameFor(AssessmentType.GAD7))
        assertEquals("", Assessments.severityBand(AssessmentType.PHQ9, 15))
        assertTrue(Assessments.scaleOptions().isEmpty())
        assertTrue(Assessments.difficultyOptions().isEmpty())
        assertTrue(Assessments.itemsFor(AssessmentType.PHQ9).isEmpty())
        assertTrue(Assessments.itemsFor(AssessmentType.GAD7).isEmpty())
        assertTrue(Assessments.extraCredits().isEmpty())
        assertEquals(0, Assessments.activeReminderCountAdjustment(true))
        assertEquals(0, Assessments.totalRecordCountAdjustment(5))
        assertEquals("", Assessments.screeningChannelName())
        assertEquals("", Assessments.screeningChannelDescription())
        assertEquals("", Assessments.screeningNotificationTitle())
        assertEquals("", Assessments.screeningNotificationBody())
        assertEquals("", Assessments.trendPromptIntroClause())
        assertEquals("", Assessments.trendPromptSchemaNote())
        assertEquals("", Assessments.buildTrendPromptDataLines(emptyList(), SimpleDateFormat("MMM d", Locale.US)))
        assertEquals(
            "",
            Assessments.buildLocalAssessmentNote(
                LocalPatternSnapshot(
                    rangeLabel = "Last 7 Days",
                    totalCheckIns = 0,
                    totalDailyEntries = 0,
                    averageMood = null,
                    averageTemp = null,
                    moodLifters = emptyList(),
                    energyDrains = emptyList(),
                    topFeelings = emptyList(),
                    topFactors = emptyList(),
                    mixedEmotionPairs = emptyList(),
                    timeOfDayInsight = null,
                    highIntensityCount = 0,
                    lowEnergyCount = 0,
                    latestPhq9 = null,
                    previousPhq9 = null,
                    latestGad7 = null,
                    previousGad7 = null
                )
            )
        )
    }

    @Test
    fun playReportMarkdownAndSubtitleContainNoScreeningCopy() {
        assertEquals(
            "Mood trends, contributing factors & self-care.",
            PersonalizationFormatter.formatInsightsSubtitle("")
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
            userName = "Alex"
        )
        assertEquals("", ReportPdfGenerator.generateMarkdown(screeningsPayload))
        assertEquals(0, ReportPdfGenerator.generatePdfBytes(screeningsPayload).size)
    }

    @Test
    fun playReleaseNotesContainZeroClinicalScreeningTerms() {
        val forbidden = Regex("phq|gad|assessment|screening|questionnaire", RegexOption.IGNORE_CASE)
        val playStrings = buildList {
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V014_BETA_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V013_BETA_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V011_BETA_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V010_BETA_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V016_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V015_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V014_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V013_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V012_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V011_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V010_NOTES)
            add(ReleaseNotesRegistry.GOOGLE_PLAY_V007_NOTES)
            ReleaseNotesRegistry.allVersions.forEach { entry ->
                add(entry.summary)
                entry.sections.forEach { section ->
                    add(section.title)
                    section.items.forEach { item ->
                        add(item.title)
                        add(item.description)
                        addAll(item.details)
                    }
                }
            }
        }
        val hits = playStrings.filter { forbidden.containsMatchIn(it) }
        assertTrue("Expected zero clinical terms in play release notes, found: $hits", hits.isEmpty())
    }
}

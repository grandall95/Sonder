package com.example

import com.example.data.export.ReportPdfGenerator
import com.example.data.export.WellnessReportPayload
import com.example.data.local.PromptCatalogEngine
import com.example.data.model.AiEngineMode
import com.example.data.model.AiEngineSource
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.ExportContentType
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalStyle
import com.example.data.model.ScreeningReminderFrequency
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.TemperatureCheck
import com.example.data.model.TemperatureReminderItem
import com.example.data.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class SonderV005UnitTest {

    @Test
    fun screeningSchedule_futureStartDate_returnsStartDateAtConfiguredTime() {
        val schedule = ScreeningReminderSchedule(
            enabled = true,
            hour = 9,
            minute = 30,
            startDateIso = "2026-06-15",
            frequency = ScreeningReminderFrequency.BIWEEKLY
        )
        val now = LocalDateTime.of(2026, 6, 1, 8, 0)
        val next = schedule.computeNextOccurrence(now)
        assertEquals(LocalDateTime.of(2026, 6, 15, 9, 30), next)
    }

    @Test
    fun screeningSchedule_biweeklyPastStart_advancesByFourteenDayCadence() {
        val schedule = ScreeningReminderSchedule(
            enabled = true,
            hour = 10,
            minute = 0,
            startDateIso = "2026-01-01",
            frequency = ScreeningReminderFrequency.BIWEEKLY
        )
        val now = LocalDateTime.of(2026, 1, 16, 9, 0)
        val next = schedule.computeNextOccurrence(now)
        assertEquals(LocalDateTime.of(2026, 1, 29, 10, 0), next)
    }

    @Test
    fun screeningSchedule_monthlyEndOfMonth_clampsCleanlyToCalendarMonth() {
        val schedule = ScreeningReminderSchedule(
            enabled = true,
            hour = 18,
            minute = 15,
            startDateIso = "2026-01-31",
            frequency = ScreeningReminderFrequency.MONTHLY
        )
        val now = LocalDateTime.of(2026, 2, 1, 12, 0)
        val next = schedule.computeNextOccurrence(now)
        assertEquals(LocalDateTime.of(2026, 2, 28, 18, 15), next)
    }

    @Test
    fun screeningSchedule_customDaysAndWeeks_computeExactIntervals() {
        val customDays = ScreeningReminderSchedule(
            enabled = true,
            hour = 11,
            minute = 0,
            startDateIso = "2026-03-01",
            frequency = ScreeningReminderFrequency.CUSTOM_DAYS,
            customIntervalValue = 5
        )
        assertEquals(
            LocalDateTime.of(2026, 3, 11, 11, 0),
            customDays.computeNextOccurrence(LocalDateTime.of(2026, 3, 7, 12, 0))
        )

        val customWeeks = ScreeningReminderSchedule(
            enabled = true,
            hour = 14,
            minute = 45,
            startDateIso = "2026-03-01",
            frequency = ScreeningReminderFrequency.CUSTOM_WEEKS,
            customIntervalValue = 3
        )
        assertEquals(
            LocalDateTime.of(2026, 3, 22, 14, 45),
            customWeeks.computeNextOccurrence(LocalDateTime.of(2026, 3, 2, 10, 0))
        )
    }

    @Test
    fun promptCatalog_surfacesRecommendedCategoryOnlyWhenCheckInDataExists() {
        val withoutData = PromptCatalogEngine.buildGroupedPrompts(
            dayChecks = emptyList(),
            dayEntry = null
        )
        assertTrue(withoutData.isNotEmpty())
        assertFalse(withoutData.first().isRecommended)

        val check = TemperatureCheck(
            id = "c1",
            dateKey = LocalDate.now().toString(),
            loggedAtMillis = System.currentTimeMillis(),
            moodLevel = 2,
            temperature = 8,
            feelings = listOf("Anxious", "Overwhelmed"),
            factors = listOf("Work", "Sleep"),
            note = "Tight deadline"
        )
        val withData = PromptCatalogEngine.buildGroupedPrompts(
            dayChecks = listOf(check),
            dayEntry = null
        )
        assertTrue(withData.first().isRecommended)
        assertTrue(withData.first().prompts.isNotEmpty())
    }

    @Test
    fun userPreferences_aiOffAndActiveReminderCount_workAsExpected() {
        val prefsOff = UserPreferences(
            aiEngineMode = AiEngineMode.OFF,
            tempReminders = listOf(
                TemperatureReminderItem("t1", 9, 0, enabled = true, label = "Morning"),
                TemperatureReminderItem("t2", 14, 0, enabled = false, label = "Afternoon"),
                TemperatureReminderItem("t3", 19, 0, enabled = true, label = "Evening")
            ),
            eveningReminderEnabled = true,
            screeningReminder = ScreeningReminderSchedule(enabled = true)
        )
        assertFalse(prefsOff.isAiEnabled)
        assertEquals(
            3 + com.example.data.assessments.Assessments.activeReminderCountAdjustment(true),
            prefsOff.activeReminderCount
        )
        assertFalse(AiEngineMode.selectableEngines.contains(AiEngineMode.OFF))
    }

    @Test
    fun aiModelLabelFormatter_formatsSimpleModelNamesAndSpeakerLabels() {
        assertEquals(
            "Gemini 4 Hydrogen",
            AiModelLabelFormatter.formatCustomModelId("gemini-4-hydrogen")
        )
        assertEquals(
            "Sonder (Gemini 4 Hydrogen)",
            AiModelLabelFormatter.formatSpeakerLabel(
                aiName = "Sonder",
                modelLabel = AiModelLabelFormatter.simpleModelName(AiEngineSource.CUSTOM_BYOK, "gemini-4-hydrogen"),
                engineSource = AiEngineSource.CUSTOM_BYOK
            )
        )
        assertEquals(
            "Atlas (Gemini Nano)",
            AiModelLabelFormatter.formatSpeakerLabel(
                aiName = "Atlas",
                modelLabel = "",
                engineSource = AiEngineSource.ON_DEVICE_NANO
            )
        )
        assertEquals(
            "Sonder (Smart Local Guide)",
            AiModelLabelFormatter.formatSpeakerLabel(
                aiName = "   ",
                modelLabel = "",
                engineSource = AiEngineSource.LOCAL_ADAPTIVE
            )
        )
        assertEquals(
            "GPT OSS 20B",
            AiModelLabelFormatter.formatCustomModelId("openai/gpt-oss-20b")
        )
        assertEquals(
            "Muse Ember 1.1",
            AiModelLabelFormatter.formatCustomModelId("meta/muse-ember-1.1:free")
        )
    }

    @Test
    fun markdownExport_usesCustomAiNameAndPerMessageModelLabels() {
        val dateKey = "2026-06-15"
        val entry = JournalEntry(
            id = "je_1",
            dateKey = dateKey,
            style = JournalStyle.CONVERSATIONAL,
            title = "Evening Check",
            createdAtMillis = 1_781_500_000_000L,
            updatedAtMillis = 1_781_500_000_000L
        )
        val messages = listOf(
            JournalChatMessage(
                id = "m1",
                entryId = "je_1",
                dateKey = dateKey,
                role = "model",
                engineSource = AiEngineSource.ON_DEVICE_NANO,
                modelLabel = "Gemini Nano",
                text = "First turn",
                createdAtMillis = 1_781_500_001_000L
            ),
            JournalChatMessage(
                id = "m2",
                entryId = "je_1",
                dateKey = dateKey,
                role = "model",
                engineSource = AiEngineSource.CUSTOM_BYOK,
                modelLabel = "Gemini 4 Hydrogen",
                text = "Second turn",
                createdAtMillis = 1_781_500_002_000L
            )
        )
        val payload = WellnessReportPayload(
            contentType = ExportContentType.JOURNAL_AND_MOODS,
            rangeLabel = "Last 7 Days",
            dateRangeDisplay = "Jun 9 – Jun 15, 2026",
            exportedAtMillis = 1_781_500_003_000L,
            checkIns = emptyList(),
            dailyEntries = emptyList(),
            journalEntriesByDate = mapOf(dateKey to listOf(entry)),
            chatMessagesByDate = mapOf(dateKey to messages),
            assessments = emptyList(),
            aiAssistantName = "Lyra"
        )
        val md = ReportPdfGenerator.generateMarkdown(payload)
        assertTrue(md.contains("> **Lyra (Gemini Nano):** First turn"))
        assertTrue(md.contains("> **Lyra (Gemini 4 Hydrogen):** Second turn"))
    }
}

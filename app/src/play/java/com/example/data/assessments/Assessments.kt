package com.example.data.assessments

import android.app.AlarmManager
import android.content.Context
import com.example.data.ai.LocalPatternSnapshot
import com.example.data.export.WellnessReportPayload
import com.example.data.model.AssessmentType
import com.example.data.model.ExportContentType
import com.example.data.model.NotificationSoundSettings
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.ReminderCategory
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.WellnessAssessment
import com.example.data.reminder.ReminderScheduler
import com.example.ui.screens.OpenSourceCredit
import java.text.SimpleDateFormat
import java.time.LocalDateTime

/**
 * Play-channel implementation reporting clinical instruments unavailable, suppressing
 * legacy alarms/exports, and keeping all user-facing copy focused on journaling & mood tracking.
 */
object Assessments {
    val isAvailable: Boolean = false

    val availableExportContentTypes: List<ExportContentType> =
        listOf(ExportContentType.JOURNAL_AND_MOODS)

    val availableReminderCategories: List<ReminderCategory> =
        listOf(ReminderCategory.TEMP_CHECK, ReminderCategory.EVENING)

    fun labelFor(type: AssessmentType): String = ""

    fun fullNameFor(type: AssessmentType): String = ""

    fun severityBand(type: AssessmentType, score: Int): String = ""

    fun scaleOptions(): List<Pair<Int, String>> = emptyList()

    fun difficultyOptions(): List<Pair<Int, String>> = emptyList()

    fun itemsFor(type: AssessmentType): List<String> = emptyList()

    fun shouldScheduleAutoExport(contentType: ExportContentType): Boolean =
        contentType == ExportContentType.JOURNAL_AND_MOODS

    fun exportTypeLabel(contentType: ExportContentType): String = "Journal & Moods"

    fun exportTypeReportSlug(contentType: ExportContentType): String = "Journal_Moods"

    fun exportTypeDescription(contentType: ExportContentType): String =
        "Exports your temperature checks, end-of-day moods, feelings, factors, and journal reflections."

    fun exportShareSubject(contentType: ExportContentType): String =
        "Sonder Journal & Moods Report"

    fun exportMatchingSummary(
        type: ExportContentType,
        assessments: List<WellnessAssessment>,
        startMillis: Long,
        endMillis: Long
    ): String = ""

    fun autoExportCardTitle(contentType: ExportContentType): String =
        "Automated Export: Journal & Moods"

    fun autoExportOtherLabel(contentType: ExportContentType): String = ""

    fun activeAutoExportCount(journalAutoEnabled: Boolean, screeningsAutoEnabled: Boolean): Int =
        if (journalAutoEnabled) 1 else 0

    fun generateScreeningsPdf(payload: WellnessReportPayload): ByteArray = ByteArray(0)

    fun generateScreeningsMarkdown(payload: WellnessReportPayload): String = ""

    fun isScreeningReminderAction(action: String): Boolean = false

    fun shouldSkipNotification(type: String): Boolean =
        type == ReminderScheduler.TYPE_SCREENING || type == ReminderScheduler.TYPE_BIWEEKLY

    fun scheduleScreeningReminder(
        context: Context,
        schedule: ScreeningReminderSchedule,
        afterTime: LocalDateTime = LocalDateTime.now(),
        soundSettings: NotificationSoundSettings = NotificationSoundSettings()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(
            ReminderScheduler.buildPendingIntent(
                context,
                ReminderScheduler.TYPE_BIWEEKLY,
                ReminderScheduler.REQ_SCREENING
            )
        )
        alarmManager.cancel(
            ReminderScheduler.buildPendingIntent(
                context,
                ReminderScheduler.TYPE_SCREENING,
                ReminderScheduler.REQ_SCREENING
            )
        )
    }

    fun reminderCategoryLabel(category: ReminderCategory): String = when (category) {
        ReminderCategory.TEMP_CHECK -> "Temperature Checks"
        ReminderCategory.EVENING -> "End-of-Day Reflection"
        ReminderCategory.SCREENING -> ""
    }

    fun reminderNotificationChannelDescription(): String =
        "Gentle reminders for emotional temperature checks and evening reflections."

    fun screeningChannelName(): String = ""

    fun screeningChannelDescription(): String = ""

    fun screeningNotificationTitle(): String = ""

    fun screeningNotificationBody(): String = ""

    fun screeningReminderUpdatedMessage(nextCheckIn: String): String = ""

    fun screeningReminderPausedMessage(): String = ""

    fun activeReminderCountAdjustment(screeningEnabled: Boolean): Int = 0

    fun remindersSectionDescription(): String =
        "Set gentle check-in and reflection reminders."

    fun buildLocalAssessmentNote(snapshot: LocalPatternSnapshot): String = ""

    fun buildSnapshotPromptLines(snapshot: LocalPatternSnapshot): String = ""

    fun buildTrendPromptDataLines(
        assessments: List<WellnessAssessment>,
        dateFmt: SimpleDateFormat
    ): String = ""

    fun trendPromptIntroClause(): String = ""

    fun trendPromptSchemaNote(): String = ""

    fun emptyTrendMessage(): String =
        "Log a check-in first so Sonder can analyze your trends."

    fun insightsSubtitle(userName: String?): String {
        val clean = PersonalizationFormatter.sanitizeUserName(userName)
        return if (clean.isBlank()) {
            "Mood trends, contributing factors & self-care."
        } else {
            "Mood trends, contributing factors & self-care for $clean."
        }
    }

    fun insightsAiOffCopy(): String =
        "This feature relies on AI to synthesize patterns and self-care suggestions. Your mood charts and check-in frequencies continue to work normally without AI."

    fun insightsAiPromptCopy(days: Int): String =
        "Analyze your mood smileys, feelings, and factors from the last $days days to receive personalized self-care guidance."

    fun aiOffDescription(): String =
        "Turns off all AI features. Open-Ended and Prompt-Based journaling, check-ins, and charts remain fully active."

    fun aiOffSettingsSubtitle(): String =
        "Off — AI features are disabled. Open-Ended and Prompt-Based journaling, check-ins, and charts remain fully active."

    fun settingsPrivacySummary(): String =
        "Your check-ins and journals stay privately on your phone with zero cloud sign-in."

    fun onboardingWelcomePrivacyText(): String =
        "Your emotional check-ins and journals live privately on your device with zero cloud sign-in or telemetry."

    fun onboardingChecklistReminderLabel(): String = "Check-in & reflection reminders"

    fun onboardingAiOffSubtitle(): String =
        "100% manual & offline. Open-Ended, Prompt-Based journaling, check-ins, and charts work fully without AI."

    fun onboardingMissingExportMessage(missing: List<String>): String = ""

    fun backupDescriptionText(): String =
        "A Sonder backup captures all your temperature checks, end-of-day reflections, AI journal conversations, custom feelings/factors, themes, reminders, and AI model settings."

    fun backupRestoreDescriptionText(): String =
        "Move effortlessly to a new device by selecting a .sonderbackup file (or legacy .sonderkeys file). Restores your preferences, check-ins, journals, custom items, and API keys if included."

    fun backupLocalCountSummary(dailyCount: Int, assessmentsCount: Int, customCount: Int): String =
        "$dailyCount daily log(s) · $customCount custom item(s)"

    fun backupPreviewRecordBreakdown(
        totalRecords: Int,
        checkInsCount: Int,
        journalEntriesCount: Int,
        dailyEntriesCount: Int,
        chatMessagesCount: Int,
        assessmentsCount: Int
    ): String =
        "$totalRecords records ($checkInsCount checks, $journalEntriesCount journal entries, $dailyEntriesCount daily logs, $chatMessagesCount messages)"

    fun totalRecordCountAdjustment(assessmentsCount: Int): Int = 0

    internal fun extraCredits(): List<OpenSourceCredit> = emptyList()
}

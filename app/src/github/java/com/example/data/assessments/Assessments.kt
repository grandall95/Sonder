package com.example.data.assessments

import android.app.AlarmManager
import android.content.Context
import com.example.data.ai.LocalPatternSnapshot
import com.example.data.export.ScreeningsReportRenderer
import com.example.data.export.WellnessReportPayload
import com.example.data.model.AssessmentQuestions
import com.example.data.model.AssessmentType
import com.example.data.model.ExportContentType
import com.example.data.model.NotificationSoundSettings
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.ReminderCategory
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.WellnessAssessment
import com.example.data.reminder.NotificationSoundManager
import com.example.data.reminder.ReminderScheduler
import com.example.ui.screens.OpenSourceCredit
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.util.Date

/**
 * GitHub-channel implementation exposing PHQ-9 & GAD-7 assessments, screening reminders,
 * screening report exports, AI notes, and channel-specific copy.
 */
object Assessments {
    val isAvailable: Boolean = true

    val availableExportContentTypes: List<ExportContentType> = ExportContentType.entries

    val availableReminderCategories: List<ReminderCategory> = ReminderCategory.entries

    fun labelFor(type: AssessmentType): String = when (type) {
        AssessmentType.PHQ9 -> "PHQ-9"
        AssessmentType.GAD7 -> "GAD-7"
    }

    fun fullNameFor(type: AssessmentType): String = when (type) {
        AssessmentType.PHQ9 -> "Patient Health Questionnaire-9"
        AssessmentType.GAD7 -> "Generalized Anxiety Disorder-7"
    }

    fun severityBand(type: AssessmentType, score: Int): String =
        AssessmentQuestions.severityBand(type, score)

    fun scaleOptions(): List<Pair<Int, String>> = AssessmentQuestions.scaleOptions

    fun difficultyOptions(): List<Pair<Int, String>> = AssessmentQuestions.difficultyOptions

    fun itemsFor(type: AssessmentType): List<String> = AssessmentQuestions.itemsFor(type)

    fun shouldScheduleAutoExport(contentType: ExportContentType): Boolean = true

    fun exportTypeLabel(contentType: ExportContentType): String = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "Journal & Moods"
        ExportContentType.SCREENINGS_ONLY -> "PHQ-9 & GAD-7"
    }

    fun exportTypeReportSlug(contentType: ExportContentType): String = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "Journal_Moods"
        ExportContentType.SCREENINGS_ONLY -> "PHQ9_GAD7"
    }

    fun exportTypeDescription(contentType: ExportContentType): String = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS ->
            "Exports your temperature checks, end-of-day moods, feelings, factors, and journal reflections (excludes PHQ-9/GAD-7 screenings)."
        ExportContentType.SCREENINGS_ONLY ->
            "Exports a PHQ-9 & GAD-7 screening report showing each test's exact 14-day prior reflection period, scores, severity band, and item responses."
    }

    fun exportShareSubject(contentType: ExportContentType): String = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "Sonder Journal & Moods Report"
        ExportContentType.SCREENINGS_ONLY -> "Sonder PHQ-9 & GAD-7 Screening Report"
    }

    fun exportMatchingSummary(
        type: ExportContentType,
        assessments: List<WellnessAssessment>,
        startMillis: Long,
        endMillis: Long
    ): String {
        if (type != ExportContentType.SCREENINGS_ONLY) return ""
        val matching = assessments.filter { it.completedAtMillis in startMillis..endMillis }
        val phqCount = matching.count { it.type == AssessmentType.PHQ9 }
        val gadCount = matching.count { it.type == AssessmentType.GAD7 }
        return "$phqCount PHQ-9 · $gadCount GAD-7 screening${if (matching.size == 1) "" else "s"}"
    }

    fun autoExportCardTitle(contentType: ExportContentType): String = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "Automated Export: Journal & Moods"
        ExportContentType.SCREENINGS_ONLY -> "Automated Export: PHQ-9 & GAD-7"
    }

    fun autoExportOtherLabel(contentType: ExportContentType): String = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "PHQ-9 & GAD-7"
        ExportContentType.SCREENINGS_ONLY -> "Journal & Moods"
    }

    fun activeAutoExportCount(journalAutoEnabled: Boolean, screeningsAutoEnabled: Boolean): Int =
        listOf(journalAutoEnabled, screeningsAutoEnabled).count { it }

    fun generateScreeningsPdf(payload: WellnessReportPayload): ByteArray =
        ScreeningsReportRenderer.generatePdf(payload)

    fun generateScreeningsMarkdown(payload: WellnessReportPayload): String =
        ScreeningsReportRenderer.generateMarkdown(payload)

    fun isScreeningReminderAction(action: String): Boolean =
        action == ReminderScheduler.TYPE_SCREENING || action == ReminderScheduler.TYPE_BIWEEKLY

    fun shouldSkipNotification(type: String): Boolean = false

    fun scheduleScreeningReminder(
        context: Context,
        schedule: ScreeningReminderSchedule,
        afterTime: LocalDateTime = LocalDateTime.now(),
        soundSettings: NotificationSoundSettings = NotificationSoundSettings()
    ) {
        ReminderScheduler.ensureNotificationChannel(context)
        NotificationSoundManager.ensureChannelFor(context, ReminderCategory.SCREENING, soundSettings)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel both new and legacy screening pending intents first
        alarmManager.cancel(
            ReminderScheduler.buildPendingIntent(
                context,
                ReminderScheduler.TYPE_BIWEEKLY,
                ReminderScheduler.REQ_SCREENING
            )
        )
        val pendingIntent = ReminderScheduler.buildPendingIntent(
            context,
            ReminderScheduler.TYPE_SCREENING,
            ReminderScheduler.REQ_SCREENING
        )

        if (!schedule.enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerMillis = schedule.nextOccurrenceMillis(now = afterTime)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            pendingIntent
        )
    }

    fun reminderCategoryLabel(category: ReminderCategory): String = when (category) {
        ReminderCategory.TEMP_CHECK -> "Temperature Checks"
        ReminderCategory.EVENING -> "End-of-Day Reflection"
        ReminderCategory.SCREENING -> "PHQ-9 & GAD-7"
    }

    fun reminderNotificationChannelDescription(): String =
        "Gentle reminders for emotional temperature checks, evening reflections, and PHQ-9/GAD-7 wellness check-ins."

    fun screeningChannelName(): String = "PHQ-9 & GAD-7 Screening Reminders"

    fun screeningChannelDescription(): String =
        "Scheduled reminders for PHQ-9 and GAD-7 check-ins."

    fun screeningNotificationTitle(): String = "PHQ-9 & GAD-7 wellness check-in"

    fun screeningNotificationBody(): String =
        "Your scheduled PHQ-9 and GAD-7 check-in is ready whenever you have a few minutes."

    fun screeningReminderUpdatedMessage(nextCheckIn: String): String =
        "PHQ-9 & GAD-7 reminder updated · Next: $nextCheckIn"

    fun screeningReminderPausedMessage(): String =
        "PHQ-9 & GAD-7 reminder paused."

    fun activeReminderCountAdjustment(screeningEnabled: Boolean): Int =
        if (screeningEnabled) 1 else 0

    fun remindersSectionDescription(): String =
        "Set gentle check-in and screening reminders."

    fun buildLocalAssessmentNote(snapshot: LocalPatternSnapshot): String = buildString {
        val phq = snapshot.latestPhq9
        val gad = snapshot.latestGad7
        if (phq == null && gad == null) {
            append("Complete your bi-weekly PHQ-9 and GAD-7 check-ins to track longer-term wellbeing trends alongside daily moods.")
        } else {
            phq?.let {
                val delta = snapshot.previousPhq9?.let { prev ->
                    val d = it.totalScore - prev.totalScore
                    when {
                        d < 0 -> " (${-d} pts lower than last screening)"
                        d > 0 -> " (+$d pts vs last screening)"
                        else -> " (steady vs last screening)"
                    }
                }.orEmpty()
                append("PHQ-9: ${it.totalScore}/27 (${it.severityBand})$delta. ")
            }
            gad?.let {
                val delta = snapshot.previousGad7?.let { prev ->
                    val d = it.totalScore - prev.totalScore
                    when {
                        d < 0 -> " (${-d} pts lower than last screening)"
                        d > 0 -> " (+$d pts vs last screening)"
                        else -> " (steady vs last screening)"
                    }
                }.orEmpty()
                append("GAD-7: ${it.totalScore}/21 (${it.severityBand})$delta. ")
            }
            append("Screenings are for personal reflection only and do not constitute a medical diagnosis.")
        }
    }.trim()

    fun buildSnapshotPromptLines(snapshot: LocalPatternSnapshot): String = buildString {
        snapshot.latestPhq9?.let { phq ->
            val delta = snapshot.previousPhq9?.let { " (delta ${phq.totalScore - it.totalScore})" }.orEmpty()
            appendLine("- Latest PHQ-9: ${phq.totalScore}/27 (${phq.severityBand})$delta")
        }
        snapshot.latestGad7?.let { gad ->
            val delta = snapshot.previousGad7?.let { " (delta ${gad.totalScore - it.totalScore})" }.orEmpty()
            appendLine("- Latest GAD-7: ${gad.totalScore}/21 (${gad.severityBand})$delta")
        }
    }

    fun buildTrendPromptDataLines(
        assessments: List<WellnessAssessment>,
        dateFmt: SimpleDateFormat
    ): String = buildString {
        if (assessments.isNotEmpty()) {
            appendLine("Bi-weekly PHQ-9 / GAD-7 screenings:")
            assessments.take(6).forEach { a ->
                appendLine("- ${dateFmt.format(Date(a.completedAtMillis))}: ${a.type.label} = ${a.totalScore}/${a.type.maxScore} (${a.severityBand})")
            }
        }
    }

    fun trendPromptIntroClause(): String = ", and any PHQ-9/GAD-7 scores"

    fun trendPromptSchemaNote(): String =
        "\n                      \"assessmentNote\": \"gentle non-diagnostic note on PHQ-9 / GAD-7 scores\","

    fun emptyTrendMessage(): String =
        "Log a check-in or screening first so Sonder can analyze your trends."

    fun insightsSubtitle(userName: String?): String {
        val clean = PersonalizationFormatter.sanitizeUserName(userName)
        return if (clean.isBlank()) {
            "Mood trends, contributing factors, bi-weekly screenings & self-care."
        } else {
            "Mood trends, contributing factors, bi-weekly screenings & self-care for $clean."
        }
    }

    fun insightsAiOffCopy(): String =
        "This feature relies on AI to synthesize patterns and self-care suggestions. Your mood charts, check-in frequencies, and PHQ-9/GAD-7 screenings continue to work normally without AI."

    fun insightsAiPromptCopy(days: Int): String =
        "Analyze your mood smileys, feelings, factors, and screenings from the last $days days to receive personalized self-care guidance."

    fun aiOffDescription(): String =
        "Turns off all AI features. Open-Ended and Prompt-Based journaling, check-ins, charts, and screenings remain fully active."

    fun aiOffSettingsSubtitle(): String =
        "Off — AI features are disabled. Open-Ended and Prompt-Based journaling, check-ins, charts, and screenings remain fully active."

    fun settingsPrivacySummary(): String =
        "Your check-ins, journals, and screenings stay privately on your phone with zero cloud sign-in."

    fun onboardingWelcomePrivacyText(): String =
        "Your emotional check-ins, journals, and PHQ-9/GAD-7 screenings live privately on your device with zero cloud sign-in or telemetry."

    fun onboardingChecklistReminderLabel(): String = "Check-in & screening reminders"

    fun onboardingAiOffSubtitle(): String =
        "100% manual & offline. Open-Ended, Prompt-Based journaling, check-ins, charts, and screenings work fully without AI."

    fun onboardingMissingExportMessage(missing: List<String>): String =
        "Finish PHQ-9 & GAD-7 export setup (${missing.joinToString(", ")}) or turn it off to continue."

    fun backupDescriptionText(): String =
        "A Sonder backup captures all your temperature checks, end-of-day reflections, AI journal conversations, PHQ-9 & GAD-7 screenings, custom feelings/factors, themes, reminders, and AI model settings."

    fun backupRestoreDescriptionText(): String =
        "Move effortlessly to a new device by selecting a .sonderbackup file (or legacy .sonderkeys file). Restores your preferences, check-ins, journals, screenings, custom items, and API keys if included."

    fun backupLocalCountSummary(dailyCount: Int, assessmentsCount: Int, customCount: Int): String =
        "$dailyCount daily log(s) · $assessmentsCount PHQ-9/GAD-7 screening(s) · $customCount custom item(s)"

    fun backupPreviewRecordBreakdown(
        totalRecords: Int,
        checkInsCount: Int,
        journalEntriesCount: Int,
        dailyEntriesCount: Int,
        chatMessagesCount: Int,
        assessmentsCount: Int
    ): String =
        "$totalRecords records ($checkInsCount checks, $journalEntriesCount journal entries, $dailyEntriesCount daily logs, $chatMessagesCount messages, $assessmentsCount screenings)"

    fun totalRecordCountAdjustment(assessmentsCount: Int): Int = assessmentsCount

    internal fun extraCredits(): List<OpenSourceCredit> = listOf(
        OpenSourceCredit(
            name = "PHQ-9 & GAD-7 Screening Instruments",
            license = "Public Domain",
            description = "Developed by Drs. Robert L. Spitzer, Janet B.W. Williams, Kurt Kroenke, and colleagues. Used for personal self-reflection only."
        )
    )
}

package com.example.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.markdown.MarkdownBlock
import com.example.data.markdown.MarkdownInline
import com.example.data.markdown.MarkdownParser
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AssessmentQuestions
import com.example.data.model.AssessmentType
import com.example.data.model.DailyEntry
import com.example.data.model.ExportContentType
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalStyle
import com.example.data.model.MoodSmiley
import com.example.data.model.TemperatureCheck
import com.example.data.model.WellnessAssessment
import com.example.data.model.screeningPeriodLabel
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WellnessReportPayload(
    val contentType: ExportContentType,
    val rangeLabel: String,
    val dateRangeDisplay: String,
    val exportedAtMillis: Long,
    val checkIns: List<TemperatureCheck>,
    val dailyEntries: List<DailyEntry>,
    val journalEntriesByDate: Map<String, List<JournalEntry>> = emptyMap(),
    val chatMessagesByDate: Map<String, List<JournalChatMessage>>,
    val assessments: List<WellnessAssessment>,
    val aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
    val userName: String = ""
)

object ReportPdfGenerator {

    private const val PAGE_WIDTH = 595   // A4 width in pt
    private const val PAGE_HEIGHT = 842  // A4 height in pt
    private const val MARGIN = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private fun formatFullDate(millis: Long): String {
        val zone = ZoneId.systemDefault()
        val fmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().format(fmt)
    }

    private fun formatDateTime(millis: Long): String {
        val zone = ZoneId.systemDefault()
        val fmt = DateTimeFormatter.ofPattern("MMMM d, yyyy · h:mm a", Locale.getDefault())
        return Instant.ofEpochMilli(millis).atZone(zone).format(fmt)
    }

    private fun formatTime(millis: Long): String {
        val zone = ZoneId.systemDefault()
        val fmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
        return Instant.ofEpochMilli(millis).atZone(zone).format(fmt)
    }

    private fun formatDateKey(dateKey: String): String = runCatching {
        val fmt = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.getDefault())
        LocalDate.parse(dateKey).format(fmt)
    }.getOrDefault(dateKey)

    private fun formatExportSpeaker(msg: JournalChatMessage, aiName: String): String {
        return if (msg.role == "user") {
            "Me"
        } else {
            AiModelLabelFormatter.formatSpeakerLabel(
                aiName = aiName,
                modelLabel = msg.modelLabel,
                engineSource = msg.engineSource
            )
        }
    }

    fun generatePdfBytes(payload: WellnessReportPayload): ByteArray {
        return when (payload.contentType) {
            ExportContentType.JOURNAL_AND_MOODS -> generateJournalPdf(payload)
            ExportContentType.SCREENINGS_ONLY -> generateScreeningsPdf(payload)
        }
    }

    private fun generateJournalPdf(payload: WellnessReportPayload): ByteArray {
        val pdf = PdfDocument()
        val state = PageState(pdf, "Sonder Personal Mood & Journal Report · Confidential")
        val exportedDateStr = formatFullDate(payload.exportedAtMillis)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(payload.userName)
        val subtitle2 = if (cleanUserName.isNotBlank()) {
            "Prepared for $cleanUserName · Exported: $exportedDateStr"
        } else {
            "Exported: $exportedDateStr"
        }

        state.drawHeaderBanner(
            title = "Sonder Journal & Mood Report",
            subtitleLine1 = "Selected Period: ${payload.rangeLabel}",
            subtitleLine2 = subtitle2
        )

        val avgMood = if (payload.checkIns.isNotEmpty()) {
            String.format(Locale.US, "%.1f / 5", payload.checkIns.map { it.moodLevel }.average())
        } else if (payload.dailyEntries.isNotEmpty()) {
            String.format(Locale.US, "%.1f / 5", payload.dailyEntries.map { it.overallMoodLevel }.average())
        } else "—"

        val avgTemp = if (payload.checkIns.isNotEmpty()) {
            String.format(Locale.US, "%.1f / 10", payload.checkIns.map { it.temperature }.average())
        } else "—"

        val topFeelings = (payload.checkIns.flatMap { it.feelings } + payload.dailyEntries.flatMap { it.overallFeelings })
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(6)
            .joinToString(", ") { "${it.key} (${it.value})" }
            .ifBlank { "None logged in this period" }

        val topFactors = (payload.checkIns.flatMap { it.factors } + payload.dailyEntries.flatMap { it.factors })
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(6)
            .joinToString(", ") { "${it.key} (${it.value})" }
            .ifBlank { "None logged in this period" }

        val totalJournalEntries = payload.journalEntriesByDate.values.sumOf { it.size }
        state.drawSectionTitle("Overview")
        state.drawSummaryRow(
            listOf(
                "Avg Mood" to avgMood,
                "Avg Temp" to avgTemp,
                "Check-Ins" to "${payload.checkIns.size}",
                "Journal Entries" to "$totalJournalEntries"
            )
        )
        state.drawLabeledParagraph("Date Range Covered", payload.dateRangeDisplay)
        state.drawLabeledParagraph("Most Frequent Feelings", topFeelings)
        state.drawLabeledParagraph("Top Contributing Factors", topFactors)
        state.addGap(12f)

        val allDates = (
            payload.checkIns.map { it.dateKey } +
                payload.dailyEntries.map { it.dateKey } +
                payload.journalEntriesByDate.keys +
                payload.chatMessagesByDate.keys
            ).distinct().sortedDescending()

        state.drawSectionTitle("Daily Temperature Checks, Moods & Journal Entries")

        if (allDates.isEmpty()) {
            state.drawMutedNote("No mood check-ins or journal entries were recorded during this period.")
        } else {
            val checkInsByDate = payload.checkIns.groupBy { it.dateKey }
            val entriesByDate = payload.dailyEntries.associateBy { it.dateKey }

            allDates.forEach { dateKey ->
                state.ensureSpace(90f)
                state.drawDayHeader(formatDateKey(dateKey))

                val dayEntry = entriesByDate[dateKey]
                if (dayEntry != null) {
                    val mood = MoodSmiley.fromLevel(dayEntry.overallMoodLevel)
                    state.drawSubheading("End-of-Day Overall Mood: ${mood.label} (${mood.level}/5)")
                    if (dayEntry.overallFeelings.isNotEmpty()) {
                        state.drawLabeledParagraph("Overall Feelings", dayEntry.overallFeelings.joinToString(", "))
                    }
                    if (dayEntry.factors.isNotEmpty()) {
                        state.drawLabeledParagraph("Contributing Factors", dayEntry.factors.joinToString(", "))
                    }
                    if (dayEntry.reflectionNote.isNotBlank()) {
                        state.drawSublabelMarkdown("End-of-Day Note", dayEntry.reflectionNote)
                    }
                    if (dayEntry.aiSummary.isNotBlank()) {
                        state.drawSublabelMarkdown("Day Reflection Takeaway", dayEntry.aiSummary)
                    }
                }

                val moments = checkInsByDate[dateKey].orEmpty()
                if (moments.isNotEmpty()) {
                    state.drawSubheading("Temperature Checks (${moments.size})")
                    moments.forEach { check ->
                        val mood = MoodSmiley.fromLevel(check.moodLevel)
                        val tStr = formatTime(check.loggedAtMillis)
                        val header = "$tStr  ·  ${mood.label} (${check.moodLevel}/5)  ·  Intensity ${check.temperature}/10"
                        state.drawBulletLine(header, bold = true)
                        if (check.feelings.isNotEmpty()) {
                            state.drawIndentedText("Feelings: ${check.feelings.joinToString(", ")}")
                        }
                        if (check.factors.isNotEmpty()) {
                            state.drawIndentedText("Factors: ${check.factors.joinToString(", ")}")
                        }
                        if (check.note.isNotBlank()) {
                            state.drawMarkdownWithPrefix("Note: ", check.note, indent = 16f)
                        }
                    }
                }

                val dayJournals = payload.journalEntriesByDate[dateKey].orEmpty().sortedBy { it.createdAtMillis }
                val chats = payload.chatMessagesByDate[dateKey].orEmpty()
                val chatsByEntry = chats.groupBy { it.entryId }
                val renderedMessageIds = mutableSetOf<String>()

                if (dayJournals.isNotEmpty()) {
                    state.drawSubheading("Journal Entries (${dayJournals.size})")
                    dayJournals.forEach { journal ->
                        val heading = "${journal.title.ifBlank { journal.style.label }}  ·  ${journal.style.label}  ·  ${formatTime(journal.createdAtMillis)}"
                        state.drawBulletLine(heading, bold = true)
                        when (journal.style) {
                            JournalStyle.OPEN_ENDED -> {
                                if (journal.bodyText.isNotBlank()) {
                                    state.drawMarkdown(journal.bodyText, indent = 16f)
                                } else {
                                    state.drawMutedNote("  (No written content)")
                                }
                            }
                            JournalStyle.PROMPT_BASED -> {
                                if (journal.promptResponses.isEmpty()) {
                                    state.drawMutedNote("  (No prompts added)")
                                } else {
                                    journal.promptResponses.forEach { pr ->
                                        state.drawIndentedText("Prompt (${pr.category}): ${pr.promptText}")
                                        if (pr.answerText.isNotBlank()) {
                                            state.drawMarkdownWithPrefix("Response: ", pr.answerText, indent = 16f)
                                        }
                                    }
                                }
                            }
                            JournalStyle.CONVERSATIONAL -> {
                                val linked = chatsByEntry[journal.id].orEmpty()
                                if (linked.isEmpty()) {
                                    state.drawMutedNote("  (No messages recorded)")
                                } else {
                                    linked.forEach { msg ->
                                        renderedMessageIds.add(msg.id)
                                        val speaker = formatExportSpeaker(msg, payload.aiAssistantName)
                                        state.drawMarkdownWithPrefix("$speaker: ", msg.text, indent = 16f)
                                    }
                                }
                            }
                        }
                    }
                }

                val remainingChats = chats.filterNot { it.id in renderedMessageIds }
                if (remainingChats.isNotEmpty()) {
                    state.drawSubheading("Journal Conversation")
                    remainingChats.forEach { msg ->
                        val speaker = formatExportSpeaker(msg, payload.aiAssistantName)
                        state.drawMarkdownWithPrefix("$speaker: ", msg.text, indent = 16f)
                    }
                }

                state.drawDivider()
            }
        }

        state.finishCurrentPage()
        val out = ByteArrayOutputStream()
        pdf.writeTo(out)
        pdf.close()
        return out.toByteArray()
    }

    private fun generateScreeningsPdf(payload: WellnessReportPayload): ByteArray {
        val pdf = PdfDocument()
        val state = PageState(pdf, "Sonder PHQ-9 & GAD-7 Screenings Report · Confidential")
        val exportedDateStr = formatFullDate(payload.exportedAtMillis)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(payload.userName)
        val subtitle2 = if (cleanUserName.isNotBlank()) {
            "Prepared for $cleanUserName · Exported: $exportedDateStr"
        } else {
            "Exported: $exportedDateStr"
        }

        state.drawHeaderBanner(
            title = "PHQ-9 & GAD-7 Screenings Report",
            subtitleLine1 = "Selected Period: ${payload.rangeLabel}",
            subtitleLine2 = subtitle2
        )

        val phqList = payload.assessments.filter { it.type == AssessmentType.PHQ9 }
            .sortedByDescending { it.completedAtMillis }
        val gadList = payload.assessments.filter { it.type == AssessmentType.GAD7 }
            .sortedByDescending { it.completedAtMillis }

        val latestPhqLabel = phqList.firstOrNull()?.let { "${it.totalScore}/${it.type.maxScore}" } ?: "—"
        val latestGadLabel = gadList.firstOrNull()?.let { "${it.totalScore}/${it.type.maxScore}" } ?: "—"

        state.drawSectionTitle("Screening Summary")
        state.drawSummaryRow(
            listOf(
                "PHQ-9 Logs" to "${phqList.size}",
                "Latest PHQ-9" to latestPhqLabel,
                "GAD-7 Logs" to "${gadList.size}",
                "Latest GAD-7" to latestGadLabel
            )
        )
        state.drawLabeledParagraph("Report Selection", payload.dateRangeDisplay)
        state.drawMutedNote(
            "Self-Reflection Notice: Each PHQ-9 (depression) and GAD-7 (anxiety) screening reflects the 14 days prior to the date it was taken. These are personal reflection tools and do not constitute a medical diagnosis."
        )
        state.addGap(10f)

        state.drawSectionTitle("Completed Screenings")
        if (payload.assessments.isEmpty()) {
            state.drawMutedNote("No PHQ-9 or GAD-7 screenings were recorded during this date selection.")
        } else {
            val scaleLabels = AssessmentQuestions.scaleOptions.toMap()
            val difficultyLabels = AssessmentQuestions.difficultyOptions.toMap()
            val ordered = payload.assessments.sortedByDescending { it.completedAtMillis }

            ordered.forEach { assessment ->
                state.ensureSpace(110f)
                val takenDateTime = formatDateTime(assessment.completedAtMillis)
                val prior14Range = assessment.screeningPeriodLabel()
                val header = "${assessment.type.label} (${assessment.type.fullName})  ·  Taken $takenDateTime"
                state.drawDayHeader(header)
                state.drawLabeledParagraph("14-Day Reflection Period Covered", prior14Range)
                state.drawSubheading("Total Score: ${assessment.totalScore} / ${assessment.type.maxScore}  ·  ${assessment.severityBand}")

                assessment.difficultyAnswer?.let { diff ->
                    val diffLabel = difficultyLabels[diff] ?: "$diff/3"
                    state.drawLabeledParagraph("Reported Functional Impact", "$diffLabel ($diff/3)")
                }

                val questions = AssessmentQuestions.itemsFor(assessment.type)
                if (assessment.answers.isNotEmpty()) {
                    state.drawSubheading("Item-by-Item Responses (Over the 14 days prior: $prior14Range)")
                    assessment.answers.forEachIndexed { idx, score ->
                        val qText = questions.getOrNull(idx) ?: "Question ${idx + 1}"
                        val sLabel = scaleLabels[score] ?: "$score"
                        state.drawBulletLine("${idx + 1}. $qText — $sLabel ($score/3)")
                    }
                }
                state.drawDivider()
            }
        }

        state.finishCurrentPage()
        val out = ByteArrayOutputStream()
        pdf.writeTo(out)
        pdf.close()
        return out.toByteArray()
    }

    fun generateMarkdown(payload: WellnessReportPayload): String {
        return when (payload.contentType) {
            ExportContentType.JOURNAL_AND_MOODS -> generateJournalMarkdown(payload)
            ExportContentType.SCREENINGS_ONLY -> generateScreeningsMarkdown(payload)
        }
    }

    private fun generateJournalMarkdown(payload: WellnessReportPayload): String {
        val exportedDateStr = formatFullDate(payload.exportedAtMillis)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(payload.userName)
        return buildString {
            appendLine("# Sonder Journal & Mood Report")
            if (cleanUserName.isNotBlank()) {
                appendLine("- **Prepared for:** $cleanUserName")
            }
            appendLine("- **Selected Period:** ${payload.rangeLabel}")
            appendLine("- **Exported:** $exportedDateStr")
            appendLine()

            val allDates = (
                payload.checkIns.map { it.dateKey } +
                    payload.dailyEntries.map { it.dateKey } +
                    payload.journalEntriesByDate.keys +
                    payload.chatMessagesByDate.keys
                ).distinct().sortedDescending()
            val checkInsByDate = payload.checkIns.groupBy { it.dateKey }
            val entriesByDate = payload.dailyEntries.associateBy { it.dateKey }

            appendLine("## Daily Log")
            if (allDates.isEmpty()) {
                appendLine("No check-ins or journal entries recorded in this period.")
            }
            allDates.forEach { dateKey ->
                appendLine("### ${formatDateKey(dateKey)}")
                val entry = entriesByDate[dateKey]
                if (entry != null) {
                    val mood = MoodSmiley.fromLevel(entry.overallMoodLevel)
                    appendLine("**End-of-Day Overall Mood:** ${mood.label} (${mood.level}/5)")
                    if (entry.overallFeelings.isNotEmpty()) appendLine("- **Feelings:** ${entry.overallFeelings.joinToString(", ")}")
                    if (entry.factors.isNotEmpty()) appendLine("- **Factors:** ${entry.factors.joinToString(", ")}")
                    if (entry.reflectionNote.isNotBlank()) appendLine("- **Note:** ${entry.reflectionNote}")
                    if (entry.aiSummary.isNotBlank()) appendLine("- **Day Reflection Takeaway:** ${entry.aiSummary}")
                    appendLine()
                }
                val moments = checkInsByDate[dateKey].orEmpty()
                if (moments.isNotEmpty()) {
                    appendLine("**Temperature Checks:**")
                    moments.forEach { c ->
                        val mood = MoodSmiley.fromLevel(c.moodLevel)
                        appendLine("- **${formatTime(c.loggedAtMillis)}** · ${mood.label} (${c.moodLevel}/5) · Temp ${c.temperature}/10")
                        if (c.feelings.isNotEmpty()) appendLine("  - Feelings: ${c.feelings.joinToString(", ")}")
                        if (c.factors.isNotEmpty()) appendLine("  - Factors: ${c.factors.joinToString(", ")}")
                        if (c.note.isNotBlank()) appendLine("  - Note: ${c.note}")
                    }
                    appendLine()
                }
                val dayJournals = payload.journalEntriesByDate[dateKey].orEmpty().sortedBy { it.createdAtMillis }
                val chats = payload.chatMessagesByDate[dateKey].orEmpty()
                val chatsByEntry = chats.groupBy { it.entryId }
                val renderedMessageIds = mutableSetOf<String>()

                if (dayJournals.isNotEmpty()) {
                    appendLine("**Journal Entries (${dayJournals.size}):**")
                    dayJournals.forEach { journal ->
                        appendLine("#### ${journal.title.ifBlank { journal.style.label }} (${journal.style.label} · ${formatTime(journal.createdAtMillis)})")
                        when (journal.style) {
                            JournalStyle.OPEN_ENDED -> {
                                if (journal.bodyText.isNotBlank()) appendLine(journal.bodyText)
                            }
                            JournalStyle.PROMPT_BASED -> {
                                journal.promptResponses.forEach { pr ->
                                    appendLine("- **Prompt (${pr.category}):** ${pr.promptText}")
                                    if (pr.answerText.isNotBlank()) {
                                        appendLine("  - ${pr.answerText}")
                                    }
                                }
                            }
                            JournalStyle.CONVERSATIONAL -> {
                                chatsByEntry[journal.id].orEmpty().forEach { m ->
                                    renderedMessageIds.add(m.id)
                                    val speaker = formatExportSpeaker(m, payload.aiAssistantName)
                                    appendLine("> **$speaker:** ${m.text}")
                                }
                            }
                        }
                        appendLine()
                    }
                }

                val remainingChats = chats.filterNot { it.id in renderedMessageIds }
                if (remainingChats.isNotEmpty()) {
                    appendLine("**Journal Conversation:**")
                    remainingChats.forEach { m ->
                        val speaker = formatExportSpeaker(m, payload.aiAssistantName)
                        appendLine("> **$speaker:** ${m.text}")
                    }
                    appendLine()
                }
            }
        }
    }

    private fun generateScreeningsMarkdown(payload: WellnessReportPayload): String {
        val exportedDateStr = formatFullDate(payload.exportedAtMillis)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(payload.userName)
        val scaleLabels = AssessmentQuestions.scaleOptions.toMap()
        val difficultyLabels = AssessmentQuestions.difficultyOptions.toMap()

        return buildString {
            appendLine("# Sonder PHQ-9 & GAD-7 Screenings Report")
            if (cleanUserName.isNotBlank()) {
                appendLine("- **Prepared for:** $cleanUserName")
            }
            appendLine("- **Selected Period:** ${payload.rangeLabel}")
            appendLine("- **Exported:** $exportedDateStr")
            appendLine()
            appendLine("> Note: Each PHQ-9 and GAD-7 screening reflects the 14 days prior to the date taken. These are self-reflection tools and do not constitute a medical diagnosis.")
            appendLine()

            if (payload.assessments.isEmpty()) {
                appendLine("No PHQ-9 or GAD-7 screenings recorded in this date selection.")
            } else {
                payload.assessments.sortedByDescending { it.completedAtMillis }.forEach { a ->
                    val prior14Range = a.screeningPeriodLabel()
                    appendLine("## ${a.type.label} — ${a.totalScore}/${a.type.maxScore} (${a.severityBand})")
                    appendLine("- **Screening:** ${a.type.fullName}")
                    appendLine("- **Taken:** ${formatDateTime(a.completedAtMillis)}")
                    appendLine("- **14-Day Reflection Period Covered:** $prior14Range")
                    a.difficultyAnswer?.let { diff ->
                        appendLine("- **Functional Impact:** ${difficultyLabels[diff] ?: "$diff/3"} ($diff/3)")
                    }
                    val questions = AssessmentQuestions.itemsFor(a.type)
                    if (a.answers.isNotEmpty()) {
                        appendLine()
                        a.answers.forEachIndexed { idx, score ->
                            val qText = questions.getOrNull(idx) ?: "Question ${idx + 1}"
                            appendLine("${idx + 1}. $qText — **${scaleLabels[score] ?: score}** ($score/3)")
                        }
                    }
                    appendLine()
                }
            }
        }
    }

    private class PageState(
        private val pdf: PdfDocument,
        private val footerLabel: String
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas = Canvas()
        private var y = MARGIN

        private val sageDark = Color.parseColor("#2E4A39")
        private val sageSoft = Color.parseColor("#EBF2ED")
        private val inkPrimary = Color.parseColor("#1E221F")
        private val inkMuted = Color.parseColor("#5C635D")
        private val ruleColor = Color.parseColor("#D8DDD8")

        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE7DF")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageDark
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val dayHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val subheadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageDark
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ruleColor
            strokeWidth = 0.8f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            currentPage?.let {
                drawFooter()
                pdf.finishPage(it)
            }
            pageNumber++
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = pdf.startPage(pageInfo)
            currentPage = page
            canvas = page.canvas
            y = MARGIN
        }

        private fun drawFooter() {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkMuted
                textSize = 8f
            }
            canvas.drawText(footerLabel, MARGIN, PAGE_HEIGHT - 22f, footerPaint)
            val pageLabel = "Page $pageNumber"
            canvas.drawText(
                pageLabel,
                PAGE_WIDTH - MARGIN - footerPaint.measureText(pageLabel),
                PAGE_HEIGHT - 22f,
                footerPaint
            )
        }

        fun finishCurrentPage() {
            currentPage?.let {
                drawFooter()
                pdf.finishPage(it)
            }
            currentPage = null
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 48f) {
                startNewPage()
            }
        }

        fun addGap(dp: Float) {
            y += dp
        }

        fun drawHeaderBanner(title: String, subtitleLine1: String, subtitleLine2: String) {
            fillPaint.color = sageDark
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 78f)
            canvas.drawRoundRect(rect, 12f, 12f, fillPaint)
            canvas.drawText(title, MARGIN + 18f, y + 28f, titlePaint)
            val line1 = ellipsize(subtitleLine1, subtitlePaint, CONTENT_WIDTH - 36f)
            val line2 = ellipsize(subtitleLine2, subtitlePaint, CONTENT_WIDTH - 36f)
            canvas.drawText(line1, MARGIN + 18f, y + 47f, subtitlePaint)
            canvas.drawText(line2, MARGIN + 18f, y + 63f, subtitlePaint)
            y += 96f
        }

        private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            var end = text.length
            while (end > 4 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
                end--
            }
            return text.substring(0, end) + "…"
        }

        fun drawSectionTitle(title: String) {
            ensureSpace(28f)
            canvas.drawText(title, MARGIN, y, sectionPaint)
            y += 6f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 14f
        }

        fun drawSummaryRow(metrics: List<Pair<String, String>>) {
            ensureSpace(50f)
            val gap = 8f
            val cardW = (CONTENT_WIDTH - gap * (metrics.size - 1)) / metrics.size
            metrics.forEachIndexed { idx, (label, value) ->
                val left = MARGIN + idx * (cardW + gap)
                fillPaint.color = sageSoft
                canvas.drawRoundRect(RectF(left, y, left + cardW, y + 42f), 8f, 8f, fillPaint)
                canvas.drawText(value, left + 10f, y + 20f, dayHeaderPaint)
                canvas.drawText(label, left + 10f, y + 34f, mutedPaint)
            }
            y += 54f
        }

        fun drawDayHeader(title: String) {
            ensureSpace(26f)
            fillPaint.color = sageSoft
            canvas.drawRoundRect(RectF(MARGIN, y - 12f, PAGE_WIDTH - MARGIN, y + 8f), 6f, 6f, fillPaint)
            val clipped = ellipsize(title, dayHeaderPaint, CONTENT_WIDTH - 20f)
            canvas.drawText(clipped, MARGIN + 10f, y + 2f, dayHeaderPaint)
            y += 20f
        }

        fun drawSubheading(text: String) {
            ensureSpace(18f)
            drawWrappedText(text, MARGIN, CONTENT_WIDTH, subheadingPaint)
            y += 2f
        }

        fun drawLabeledParagraph(label: String, body: String) {
            drawWrappedText("$label: $body", MARGIN, CONTENT_WIDTH, bodyPaint)
            y += 4f
        }

        fun drawBulletLine(text: String, bold: Boolean = false) {
            drawWrappedText("• $text", MARGIN + 4f, CONTENT_WIDTH - 4f, if (bold) bodyBoldPaint else bodyPaint)
            y += 2f
        }

        fun drawIndentedText(text: String) {
            drawWrappedText(text, MARGIN + 16f, CONTENT_WIDTH - 16f, bodyPaint)
            y += 2f
        }

        fun drawMutedNote(text: String) {
            drawWrappedText(text, MARGIN, CONTENT_WIDTH, mutedPaint)
            y += 4f
        }

        fun drawDivider() {
            y += 6f
            ensureSpace(12f)
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 14f
        }

        fun drawSublabelMarkdown(label: String, markdown: String) {
            drawMarkdownWithPrefix("$label: ", markdown, indent = 0f)
            y += 2f
        }

        fun drawMarkdownWithPrefix(prefix: String, markdown: String, indent: Float) {
            val blocks = MarkdownParser.parse(markdown)
            if (blocks.isEmpty()) return
            val first = blocks.first()
            val prefixInline = MarkdownInline.Bold(listOf(MarkdownInline.Text(prefix)))
            val effectiveBlocks = if (first is MarkdownBlock.Paragraph) {
                listOf(MarkdownBlock.Paragraph(listOf(prefixInline) + first.inlines)) + blocks.drop(1)
            } else {
                drawWrappedText(prefix.trimEnd(), MARGIN + indent, CONTENT_WIDTH - indent, bodyBoldPaint)
                blocks
            }
            drawMarkdownBlocks(
                blocks = effectiveBlocks,
                x = MARGIN + indent,
                maxWidth = CONTENT_WIDTH - indent,
                baseSize = 9.5f,
                italicDefault = false
            )
            y += 2f
        }

        fun drawMarkdown(markdown: String, indent: Float) {
            val blocks = MarkdownParser.parse(markdown)
            if (blocks.isEmpty()) return
            drawMarkdownBlocks(
                blocks = blocks,
                x = MARGIN + indent,
                maxWidth = CONTENT_WIDTH - indent,
                baseSize = 9.5f,
                italicDefault = false
            )
            y += 2f
        }

        private data class StyledWordToken(
            val text: String,
            val bold: Boolean,
            val italic: Boolean,
            val code: Boolean,
            val link: Boolean,
            val trailingSpace: Boolean
        )

        private fun flattenInlinesToTokens(
            inlines: List<MarkdownInline>,
            bold: Boolean = false,
            italic: Boolean = false,
            link: Boolean = false
        ): List<StyledWordToken> {
            val tokens = mutableListOf<StyledWordToken>()
            fun pushRawText(raw: String, b: Boolean, itl: Boolean, isCode: Boolean, isLink: Boolean) {
                // Split preserving explicit newlines as "\n" sentinel tokens
                val parts = raw.split("\n")
                parts.forEachIndexed { lineIdx, segment ->
                    if (lineIdx > 0) {
                        tokens.add(StyledWordToken("\n", b, itl, isCode, isLink, false))
                    }
                    var cursor = 0
                    while (cursor < segment.length) {
                        while (cursor < segment.length && segment[cursor].isWhitespace()) cursor++
                        if (cursor >= segment.length) break
                        var end = cursor
                        while (end < segment.length && !segment[end].isWhitespace()) end++
                        val hasFollowingSpace = end < segment.length && segment[end].isWhitespace()
                        tokens.add(
                            StyledWordToken(
                                text = segment.substring(cursor, end),
                                bold = b,
                                italic = itl,
                                code = isCode,
                                link = isLink,
                                trailingSpace = hasFollowingSpace
                            )
                        )
                        cursor = end
                    }
                }
            }

            inlines.forEach { span ->
                when (span) {
                    is MarkdownInline.Text -> pushRawText(span.value, bold, italic, isCode = false, isLink = link)
                    is MarkdownInline.Bold -> tokens.addAll(flattenInlinesToTokens(span.children, bold = true, italic = italic, link = link))
                    is MarkdownInline.Italic -> tokens.addAll(flattenInlinesToTokens(span.children, bold = bold, italic = true, link = link))
                    is MarkdownInline.BoldItalic -> tokens.addAll(flattenInlinesToTokens(span.children, bold = true, italic = true, link = link))
                    is MarkdownInline.InlineCode -> pushRawText(span.code, bold, italic, isCode = true, isLink = link)
                    is MarkdownInline.Link -> {
                        val labelTokens = flattenInlinesToTokens(span.label, bold = bold, italic = italic, link = true)
                        if (labelTokens.isNotEmpty()) {
                            tokens.addAll(labelTokens)
                        } else {
                            pushRawText(span.url, bold, italic, isCode = false, isLink = true)
                        }
                    }
                }
            }
            return tokens
        }

        private fun makeSpanPaint(
            size: Float,
            bold: Boolean,
            italic: Boolean,
            code: Boolean,
            link: Boolean,
            color: Int
        ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = if (code) (size - 0.6f).coerceAtLeast(7.5f) else size
            this.color = if (link) sageDark else color
            isUnderlineText = link
            typeface = when {
                code -> Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
                bold && italic -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
                bold -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                italic -> Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                else -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }

        private fun drawRichInlines(
            inlines: List<MarkdownInline>,
            x: Float,
            maxWidth: Float,
            size: Float,
            defaultBold: Boolean = false,
            defaultItalic: Boolean = false,
            textColor: Int = inkPrimary
        ) {
            val tokens = flattenInlinesToTokens(inlines, bold = defaultBold, italic = defaultItalic)
            if (tokens.isEmpty()) return
            val lineHeight = size + 4.5f
            val codePadX = 2.5f

            val lines = mutableListOf<List<StyledWordToken>>()
            var currentLine = mutableListOf<StyledWordToken>()
            var currentWidth = 0f

            fun tokenWidth(tok: StyledWordToken, includeTrailingSpace: Boolean): Float {
                val p = makeSpanPaint(size, tok.bold, tok.italic, tok.code, tok.link, textColor)
                val core = p.measureText(tok.text) + if (tok.code) codePadX * 2 else 0f
                val space = if (includeTrailingSpace && tok.trailingSpace) p.measureText(" ") else 0f
                return core + space
            }

            tokens.forEach { tok ->
                if (tok.text == "\n") {
                    if (currentLine.isNotEmpty()) {
                        lines.add(currentLine)
                        currentLine = mutableListOf()
                        currentWidth = 0f
                    } else {
                        y += lineHeight * 0.4f
                    }
                    return@forEach
                }
                val needed = tokenWidth(tok, includeTrailingSpace = false)
                if (currentLine.isNotEmpty() && currentWidth + needed > maxWidth) {
                    lines.add(currentLine)
                    currentLine = mutableListOf(tok)
                    currentWidth = tokenWidth(tok, includeTrailingSpace = true)
                } else {
                    currentLine.add(tok)
                    currentWidth += tokenWidth(tok, includeTrailingSpace = true)
                }
            }
            if (currentLine.isNotEmpty()) {
                lines.add(currentLine)
            }

            lines.forEach { lineTokens ->
                ensureSpace(lineHeight)
                var drawX = x
                lineTokens.forEachIndexed { idx, tok ->
                    val p = makeSpanPaint(size, tok.bold, tok.italic, tok.code, tok.link, textColor)
                    val wordW = p.measureText(tok.text)
                    if (tok.code) {
                        fillPaint.color = Color.parseColor("#E6EAE7")
                        val bgRect = RectF(
                            drawX,
                            y - size + 0.5f,
                            drawX + wordW + codePadX * 2,
                            y + 2.8f
                        )
                        canvas.drawRoundRect(bgRect, 3f, 3f, fillPaint)
                        canvas.drawText(tok.text, drawX + codePadX, y, p)
                        drawX += wordW + codePadX * 2
                    } else {
                        canvas.drawText(tok.text, drawX, y, p)
                        drawX += wordW
                    }
                    if (idx < lineTokens.lastIndex) {
                        drawX += p.measureText(" ")
                    }
                }
                y += lineHeight
            }
        }

        private fun drawMarkdownBlocks(
            blocks: List<MarkdownBlock>,
            x: Float,
            maxWidth: Float,
            baseSize: Float,
            italicDefault: Boolean
        ) {
            blocks.forEachIndexed { idx, block ->
                if (idx > 0) {
                    y += 3.5f
                }
                when (block) {
                    is MarkdownBlock.Heading -> {
                        val hSize = when (block.level) {
                            1 -> baseSize + 4.5f
                            2 -> baseSize + 3f
                            3 -> baseSize + 1.8f
                            else -> baseSize + 0.8f
                        }
                        ensureSpace(hSize + 8f)
                        drawRichInlines(
                            inlines = block.inlines,
                            x = x,
                            maxWidth = maxWidth,
                            size = hSize,
                            defaultBold = true,
                            defaultItalic = false,
                            textColor = sageDark
                        )
                    }

                    is MarkdownBlock.Paragraph -> {
                        drawRichInlines(
                            inlines = block.inlines,
                            x = x,
                            maxWidth = maxWidth,
                            size = baseSize,
                            defaultBold = false,
                            defaultItalic = italicDefault,
                            textColor = inkPrimary
                        )
                    }

                    is MarkdownBlock.UnorderedList -> {
                        val bulletPaint = makeSpanPaint(baseSize, bold = true, italic = false, code = false, link = false, color = sageDark)
                        val markerWidth = 10f
                        block.items.forEach { itemInlines ->
                            ensureSpace(baseSize + 4.5f)
                            canvas.drawText("•", x + 2f, y, bulletPaint)
                            drawRichInlines(
                                inlines = itemInlines,
                                x = x + markerWidth,
                                maxWidth = (maxWidth - markerWidth).coerceAtLeast(40f),
                                size = baseSize,
                                defaultItalic = italicDefault
                            )
                        }
                    }

                    is MarkdownBlock.OrderedList -> {
                        val numPaint = makeSpanPaint(baseSize, bold = true, italic = false, code = false, link = false, color = sageDark)
                        block.items.forEach { item ->
                            val marker = "${item.number}."
                            val markerWidth = (numPaint.measureText(marker) + 5f).coerceAtLeast(14f)
                            ensureSpace(baseSize + 4.5f)
                            canvas.drawText(marker, x, y, numPaint)
                            drawRichInlines(
                                inlines = item.inlines,
                                x = x + markerWidth,
                                maxWidth = (maxWidth - markerWidth).coerceAtLeast(40f),
                                size = baseSize,
                                defaultItalic = italicDefault
                            )
                        }
                    }

                    is MarkdownBlock.Blockquote -> {
                        val startY = y - baseSize + 1f
                        val startPage = pageNumber
                        drawMarkdownBlocks(
                            blocks = block.blocks,
                            x = x + 11f,
                            maxWidth = (maxWidth - 11f).coerceAtLeast(40f),
                            baseSize = baseSize,
                            italicDefault = true
                        )
                        if (pageNumber == startPage) {
                            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = sageDark
                                strokeWidth = 2.2f
                            }
                            canvas.drawLine(x + 2f, startY, x + 2f, y - 3f, barPaint)
                        }
                    }

                    is MarkdownBlock.CodeBlock -> {
                        val codePaint = makeSpanPaint(
                            size = (baseSize - 0.8f).coerceAtLeast(7.5f),
                            bold = false,
                            italic = false,
                            code = true,
                            link = false,
                            color = inkPrimary
                        )
                        val lineH = codePaint.textSize + 4f
                        val codeLines = block.code.split("\n").ifEmpty { listOf("") }
                        val wrappedLines = mutableListOf<String>()
                        val innerWidth = (maxWidth - 16f).coerceAtLeast(40f)
                        codeLines.forEach { rawLine ->
                            if (rawLine.isEmpty()) {
                                wrappedLines.add("")
                            } else {
                                var remaining = rawLine
                                while (remaining.isNotEmpty()) {
                                    val count = codePaint.breakText(remaining, true, innerWidth, null).coerceAtLeast(1)
                                    wrappedLines.add(remaining.substring(0, count))
                                    remaining = remaining.substring(count)
                                }
                            }
                        }
                        val boxHeight = wrappedLines.size * lineH + 10f
                        ensureSpace(boxHeight.coerceAtMost(PAGE_HEIGHT - 120f))
                        val drawLinesCount = wrappedLines.size
                        val actualBoxHeight = drawLinesCount * lineH + 10f
                        fillPaint.color = Color.parseColor("#EFF2F0")
                        canvas.drawRoundRect(
                            RectF(x, y - baseSize + 1f, x + maxWidth, y - baseSize + 1f + actualBoxHeight),
                            5f,
                            5f,
                            fillPaint
                        )
                        var lineY = y + 2f
                        wrappedLines.forEach { line ->
                            if (lineY > PAGE_HEIGHT - 46f) {
                                startNewPage()
                                lineY = y
                            }
                            canvas.drawText(line, x + 8f, lineY, codePaint)
                            lineY += lineH
                        }
                        y = lineY + 2f
                    }

                    MarkdownBlock.HorizontalRule -> {
                        ensureSpace(10f)
                        canvas.drawLine(x, y - 3f, x + maxWidth, y - 3f, linePaint)
                        y += 5f
                    }
                }
            }
        }

        private fun drawWrappedText(text: String, x: Float, maxWidth: Float, paint: Paint) {
            val lineHeight = paint.textSize + 4.5f
            text.split("\n").forEach { paragraph ->
                val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isEmpty()) {
                    y += lineHeight * 0.5f
                    return@forEach
                }
                var currentLine = StringBuilder()
                words.forEach { word ->
                    val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        currentLine = StringBuilder(candidate)
                    } else {
                        if (currentLine.isNotEmpty()) {
                            ensureSpace(lineHeight)
                            canvas.drawText(currentLine.toString(), x, y, paint)
                            y += lineHeight
                        }
                        currentLine = StringBuilder(word)
                    }
                }
                if (currentLine.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText(currentLine.toString(), x, y, paint)
                    y += lineHeight
                }
            }
        }
    }
}

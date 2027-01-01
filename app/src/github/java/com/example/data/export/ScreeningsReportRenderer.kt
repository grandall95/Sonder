package com.example.data.export

import android.graphics.pdf.PdfDocument
import com.example.data.model.AssessmentQuestions
import com.example.data.model.AssessmentType
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.screeningPeriodLabel
import java.io.ByteArrayOutputStream

internal object ScreeningsReportRenderer {

    fun generatePdf(payload: WellnessReportPayload): ByteArray {
        val pdf = PdfDocument()
        val state = ReportPdfGenerator.PageState(pdf, "Sonder PHQ-9 & GAD-7 Screenings Report · Confidential")
        val exportedDateStr = ReportPdfGenerator.formatFullDate(payload.exportedAtMillis)
        val cleanUserName = PersonalizationFormatter.sanitizeUserName(payload.userName)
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
                val takenDateTime = ReportPdfGenerator.formatDateTime(assessment.completedAtMillis)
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
        val exportedDateStr = ReportPdfGenerator.formatFullDate(payload.exportedAtMillis)
        val cleanUserName = PersonalizationFormatter.sanitizeUserName(payload.userName)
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
                    appendLine("- **Taken:** ${ReportPdfGenerator.formatDateTime(a.completedAtMillis)}")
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
}

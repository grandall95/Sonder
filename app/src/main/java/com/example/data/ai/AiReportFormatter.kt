package com.example.data.ai

/**
 * Pure Kotlin formatter for AI content compliance reports sent to [AI_REPORT_EMAIL].
 * Never includes API keys or authorization headers; applies defensive redaction before output.
 */
object AiReportFormatter {

    const val AI_REPORT_EMAIL = "sonder.ai-reporting@gagerandall.page"
    const val MAX_MAILTO_BODY_CHARS = 12_000

    private val secretRedactionPatterns = listOf(
        Regex("""(Bearer\s+)[A-Za-z0-9\-._~+/]+=*""", RegexOption.IGNORE_CASE),
        Regex("""(sk-[A-Za-z0-9_\-]{12,})"""),
        Regex("""(AIza[0-9A-Za-z_\-]{20,})"""),
        Regex("""(xai-[A-Za-z0-9_\-]{12,})"""),
        Regex("""(gsk_[A-Za-z0-9_\-]{12,})"""),
        Regex("""(sk-or-[A-Za-z0-9_\-]{12,})""")
    )

    data class AiReportTarget(
        val contentType: String,
        val engineLabel: String,
        val promptUsed: String? = null,
        val sentContextData: String? = null,
        val aiResponseText: String
    )

    data class FormattedAiReport(
        val recipientEmail: String = AI_REPORT_EMAIL,
        val subject: String,
        val fullBody: String,
        val mailtoBody: String,
        val wasTruncatedForMailto: Boolean
    )

    fun redactPotentialSecrets(input: String): String {
        var result = input
        result = result.replace(secretRedactionPatterns[0]) { match ->
            "${match.groupValues[1]}[REDACTED]"
        }
        for (i in 1 until secretRedactionPatterns.size) {
            result = result.replace(secretRedactionPatterns[i], "[REDACTED_API_KEY]")
        }
        return result
    }

    fun formatReport(
        target: AiReportTarget,
        includeContextData: Boolean,
        userComments: String,
        appVersionName: String,
        appVersionCode: Int,
        buildHash: String,
        androidVersion: String,
        deviceModel: String
    ): FormattedAiReport {
        val cleanVersion = appVersionName.trim().ifBlank { "unknown" }
        val cleanBuild = buildHash.trim().ifBlank { "N/A" }
        val cleanEngine = target.engineLabel.trim().ifBlank { "Unknown AI Engine" }
        val cleanComments = userComments.trim()

        val subject = "Sonder AI Report — ${target.contentType} (v$cleanVersion / #$appVersionCode)"

        val fullBody = buildString {
            appendLine("Sonder AI-Generated Content Report")
            appendLine("==================================")
            appendLine()
            appendLine("App Version: $cleanVersion")
            appendLine("Version Code: $appVersionCode")
            appendLine("Build #: $cleanBuild")
            appendLine("Android: $androidVersion")
            appendLine("Device: $deviceModel")
            appendLine("Content Type: ${target.contentType}")
            appendLine("AI Engine / Model: $cleanEngine")
            appendLine()
            appendLine("--- User Comments (Optional) ---")
            appendLine(cleanComments.ifBlank { "(None provided)" })
            appendLine()
            appendLine("--- Flagged AI Response ---")
            appendLine(redactPotentialSecrets(target.aiResponseText.trim().ifBlank { "(Empty response)" }))
            appendLine()
            if (includeContextData) {
                appendLine("--- Prompt Used ---")
                appendLine(
                    redactPotentialSecrets(
                        target.promptUsed?.trim()?.takeIf { it.isNotBlank() }
                            ?: "(Prompt metadata was not captured for this earlier response.)"
                    )
                )
                appendLine()
                appendLine("--- Data Sent to AI ---")
                appendLine(
                    redactPotentialSecrets(
                        target.sentContextData?.trim()?.takeIf { it.isNotBlank() }
                            ?: "(No additional context payload was captured for this response.)"
                    )
                )
            } else {
                appendLine("--- Prompt & Data Sent to AI ---")
                appendLine("(Excluded by user preference for privacy.)")
            }
        }.trim()

        val truncated = fullBody.length > MAX_MAILTO_BODY_CHARS
        val mailtoBody = if (truncated) {
            val suffix = "\n\n[Truncated to fit email client limits. Full report was copied to clipboard — please paste here to replace or append.]"
            fullBody.take((MAX_MAILTO_BODY_CHARS - suffix.length).coerceAtLeast(256)) + suffix
        } else {
            fullBody
        }

        return FormattedAiReport(
            recipientEmail = AI_REPORT_EMAIL,
            subject = subject,
            fullBody = fullBody,
            mailtoBody = mailtoBody,
            wasTruncatedForMailto = truncated
        )
    }
}

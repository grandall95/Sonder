package com.example.data.ai

import android.util.Log
import com.example.data.model.AiEngineMode
import com.example.data.model.AiEngineSource
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.DailyEntry
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalStyle
import com.example.data.model.MoodSmiley
import com.example.data.model.OfflineMemoryState
import com.example.data.model.ReflectionFocus
import com.example.data.model.ResolvedCustomModelRequest
import com.example.data.model.TemperatureCheck
import com.example.data.model.TrendInsight
import com.example.data.model.WellnessAssessment
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel as NanoGenerativeModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "WellnessAiEngine"

sealed interface NanoAvailability {
    data object Checking : NanoAvailability
    data object Available : NanoAvailability
    data object Downloadable : NanoAvailability
    data class Downloading(val bytesDownloaded: Long) : NanoAvailability
    data class Unavailable(val reason: String) : NanoAvailability

    val isSelectable: Boolean
        get() = this is Available || this is Downloadable || this is Downloading
}

class AiEngineUnavailableException(
    message: String,
    val suggestNanoDownload: Boolean = false,
    val suggestCustomSetup: Boolean = false
) : Exception(message)

data class AiStreamChunk(
    val source: AiEngineSource,
    val accumulatedText: String,
    val modelLabel: String = "",
    val usedPromptId: String? = null,
    val resolvedFocus: ReflectionFocus? = null,
    val promptUsed: String? = null,
    val sentContextData: String? = null
)

data class DaySummaryOutcome(
    val source: AiEngineSource,
    val summary: String,
    val modelLabel: String = "",
    val promptUsed: String? = null,
    val sentContextData: String? = null
)

data class TrendAnalysisOutcome(
    val insight: TrendInsight,
    val usedAdviceIds: List<String> = emptyList()
)

/**
 * 100% local-first AI engine routing strictly across:
 * 1) On-device Gemini Nano (via Android AICore / ML Kit GenAI Prompt) when supported
 * 2) User-configured Bring Your Own Key (BYOK) providers via HTTPS REST
 */
class WellnessAiEngine {

    private var nanoClient: NanoGenerativeModel? = null

    private fun getNanoClient(): NanoGenerativeModel {
        return nanoClient ?: Generation.getClient().also { nanoClient = it }
    }

    fun close() {
        runCatching { nanoClient?.close() }
        nanoClient = null
    }

    suspend fun checkNanoStatus(): NanoAvailability = withContext(Dispatchers.IO) {
        try {
            when (getNanoClient().checkStatus()) {
                FeatureStatus.AVAILABLE -> NanoAvailability.Available
                FeatureStatus.DOWNLOADABLE -> NanoAvailability.Downloadable
                FeatureStatus.DOWNLOADING -> NanoAvailability.Downloading(0L)
                else -> NanoAvailability.Unavailable(
                    "Gemini Nano isn't supported on this device. Add a BYOK API key to enable AI features."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini Nano status check unavailable on this device: ${e.message}")
            NanoAvailability.Unavailable(
                "Gemini Nano requires an AICore-enabled device. Add a BYOK API key to enable AI features."
            )
        }
    }

    fun downloadNanoModel(): Flow<NanoAvailability> = flow {
        emit(NanoAvailability.Downloading(0L))
        try {
            getNanoClient().download().collect { status ->
                when (status) {
                    is DownloadStatus.DownloadStarted -> emit(NanoAvailability.Downloading(0L))
                    is DownloadStatus.DownloadProgress -> emit(NanoAvailability.Downloading(status.totalBytesDownloaded))
                    DownloadStatus.DownloadCompleted -> emit(NanoAvailability.Available)
                    is DownloadStatus.DownloadFailed -> emit(
                        NanoAvailability.Unavailable(
                            status.e.localizedMessage ?: "Failed to download Gemini Nano."
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Nano download failed", e)
            emit(NanoAvailability.Unavailable(e.localizedMessage ?: "Gemini Nano download failed."))
        }
    }

    private suspend fun resolveEngineSource(
        preference: AiEngineMode,
        customModelRequest: ResolvedCustomModelRequest?
    ): AiEngineSource {
        return when (preference) {
            AiEngineMode.OFF,
            AiEngineMode.LOCAL_OFFLINE_NO_NANO -> throw AiEngineUnavailableException(
                "AI features are turned off. Enable Gemini Nano (on supported devices) or configure a BYOK API key in Settings → AI Reflection Engine.",
                suggestCustomSetup = true
            )
            AiEngineMode.ON_DEVICE_ONLY -> {
                val nano = checkNanoStatus()
                when (nano) {
                    NanoAvailability.Available -> AiEngineSource.ON_DEVICE_NANO
                    NanoAvailability.Downloadable -> throw AiEngineUnavailableException(
                        "On-device Gemini Nano is available to download. Download it in Settings → AI Reflection Engine, or configure a BYOK API key.",
                        suggestNanoDownload = true,
                        suggestCustomSetup = true
                    )
                    else -> throw AiEngineUnavailableException(
                        "Gemini Nano is not available on this device. Configure a BYOK API key in Settings → AI Reflection Engine to use AI features.",
                        suggestCustomSetup = true
                    )
                }
            }
            AiEngineMode.AUTO_ON_DEVICE_FIRST -> {
                val nano = checkNanoStatus()
                when {
                    nano == NanoAvailability.Available -> AiEngineSource.ON_DEVICE_NANO
                    customModelRequest != null && customModelRequest.apiKey.isNotBlank() -> {
                        CustomAiModelClient.validateConfig(customModelRequest)
                        AiEngineSource.CUSTOM_BYOK
                    }
                    nano == NanoAvailability.Downloadable -> throw AiEngineUnavailableException(
                        "Download on-device Gemini Nano or add a BYOK API key in Settings → AI Reflection Engine.",
                        suggestNanoDownload = true,
                        suggestCustomSetup = true
                    )
                    else -> throw AiEngineUnavailableException(
                        "Gemini Nano is not available on this device and no BYOK API key is configured. Add a key in Settings → AI Reflection Engine.",
                        suggestCustomSetup = true
                    )
                }
            }
            AiEngineMode.CUSTOM_BYOK -> {
                val req = customModelRequest ?: throw AiEngineUnavailableException(
                    "Set up your custom AI provider and API key in Settings → AI Reflection Engine.",
                    suggestCustomSetup = true
                )
                CustomAiModelClient.validateConfig(req)
                AiEngineSource.CUSTOM_BYOK
            }
        }
    }

    companion object {
        const val DEFAULT_JOURNAL_SYSTEM_PROMPT_TEMPLATE: String =
            "You are {ai_name}, a warm, minimalist, deeply empathetic emotional reflection and journaling companion.\n" +
                "Your role:\n" +
                "- Honor the complexity of mixed human emotions (people often feel grateful and exhausted, or hopeful and anxious at the same time).\n" +
                "- Reference the specific feelings, cultural definitions, temperature shifts, and contributing factors the user logged today.\n" +
                "- Honor the user's selected reflection focus angle and strictly avoid repeating recently asked questions.\n" +
                "- Ask 1-2 thoughtful, fresh, open-ended, grounded reflective questions per turn—never overwhelm the user with walls of text.\n" +
                "- Keep responses concise (2 short paragraphs max), calm, non-judgmental, and supportive."

        const val SAFETY_FOOTER: String =
            "Never diagnose medical conditions or act as a licensed therapist. If the user expresses severe distress or self-harm thoughts, respond with gentle care and mention reaching out to a trusted person, healthcare professional, or 988 (US) / local crisis support."

        const val EMOJI_ALLOWED_DIRECTIVE: String =
            "Emoji guidance: Understand any emojis the user sends as genuine emotional cues. You may include emojis naturally and warmly in your reply, but use them sparingly (about 0–2 fitting emojis per response)—never clutter sentences or use playful emojis during distress, grief, or crisis moments."

        const val EMOJI_DISABLED_DIRECTIVE: String =
            "Emoji guidance: Understand any emojis the user sends, but do NOT include emojis in your own responses. Reply in calm, plain text only."

        fun buildUserNameDirective(userName: String): String {
            val clean = com.example.data.model.PersonalizationFormatter.sanitizeUserName(userName)
            return if (clean.isBlank()) {
                ""
            } else {
                "The user's name is $clean. Address them warmly by name naturally on occasion (never in every single sentence or awkwardly)."
            }
        }

        fun buildPreviewableDefaultJournalPrompt(
            aiName: String,
            allowEmojis: Boolean = true,
            userName: String = ""
        ): String {
            val cleanName = AiModelLabelFormatter.sanitizeAiName(aiName)
            val baseTemplate = DEFAULT_JOURNAL_SYSTEM_PROMPT_TEMPLATE
                .replace("{ai_name}", cleanName)
            val emojiRule = if (allowEmojis) EMOJI_ALLOWED_DIRECTIVE else EMOJI_DISABLED_DIRECTIVE
            val nameRule = buildUserNameDirective(userName)
            return buildString {
                appendLine(baseTemplate)
                if (nameRule.isNotBlank()) {
                    appendLine()
                    appendLine(nameRule)
                }
                appendLine()
                append(emojiRule)
            }.trim()
        }

        fun buildJournalSystemPrompt(
            aiName: String,
            allowEmojis: Boolean = true,
            customSystemPrompt: String = "",
            overrideSafetyFooter: Boolean = false,
            userName: String = ""
        ): String {
            val cleanName = AiModelLabelFormatter.sanitizeAiName(aiName)
            val baseTemplate = customSystemPrompt.trim()
                .ifBlank { DEFAULT_JOURNAL_SYSTEM_PROMPT_TEMPLATE }
                .replace("{ai_name}", cleanName)
            val emojiRule = if (allowEmojis) EMOJI_ALLOWED_DIRECTIVE else EMOJI_DISABLED_DIRECTIVE
            val nameRule = buildUserNameDirective(userName)
            return buildString {
                appendLine(baseTemplate)
                if (nameRule.isNotBlank()) {
                    appendLine()
                    appendLine(nameRule)
                }
                if (customSystemPrompt.isBlank() || !customSystemPrompt.contains("Emoji guidance:")) {
                    appendLine()
                    appendLine(emojiRule)
                }
                if (!overrideSafetyFooter || customSystemPrompt.isBlank()) {
                    appendLine()
                    append(SAFETY_FOOTER)
                }
            }.trim()
        }
    }

    fun streamJournalReply(
        preference: AiEngineMode,
        customModelRequest: ResolvedCustomModelRequest?,
        dayContextPrompt: String,
        dayEntry: DailyEntry?,
        dayChecks: List<TemperatureCheck>,
        feelingsWithDefinitions: List<Pair<String, String>>,
        history: List<JournalChatMessage>,
        recentModelQuestions: List<String>,
        selectedFocus: ReflectionFocus,
        patternSnapshot: LocalPatternSnapshot?,
        offlineMemory: OfflineMemoryState,
        userPrompt: String,
        aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
        allowEmojis: Boolean = true,
        userName: String = ""
    ): Flow<AiStreamChunk> = flow {
        val engine = resolveEngineSource(preference, customModelRequest)
        val cleanName = AiModelLabelFormatter.sanitizeAiName(aiAssistantName)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(userName)
        val nameRule = buildUserNameDirective(cleanUserName)
        val effectiveFocus = OfflineReflectionEngine.resolveEffectiveFocus(
            selected = selectedFocus,
            memory = offlineMemory,
            turnSeed = history.size + dayChecks.size
        )

        val antiRepeatBlock = buildAntiRepeatDirective(recentModelQuestions, effectiveFocus)

        when (engine) {
            AiEngineSource.LOCAL_ADAPTIVE, AiEngineSource.MANUAL -> {
                throw AiEngineUnavailableException(
                    "Smart Local Guide has been deprecated. Enable Gemini Nano or configure a BYOK API key in Settings → AI Reflection Engine.",
                    suggestCustomSetup = true
                )
            }

            AiEngineSource.ON_DEVICE_NANO -> {
                val nanoModelLabel = AiModelLabelFormatter.simpleModelName(AiEngineSource.ON_DEVICE_NANO)
                val userLabel = cleanUserName.ifBlank { "User" }
                val recentTurns = history.takeLast(4).joinToString("\n") { msg ->
                    val speaker = if (msg.role == "user") userLabel else cleanName
                    "$speaker: ${msg.text.take(300)}"
                }
                val emojiHint = if (allowEmojis) {
                    "Honor emojis from the user; you may use 0–2 subtle fitting emojis, never during distress."
                } else {
                    "Understand user emojis, but do not use emojis in your reply."
                }
                val compactPrompt = buildString {
                    appendLine("You are $cleanName, a warm, empathetic minimalist journaling guide.")
                    if (nameRule.isNotBlank()) {
                        appendLine(nameRule)
                    }
                    appendLine("Respond in 2-4 gentle sentences and end with ONE fresh, specific reflective question.")
                    appendLine(emojiHint)
                    appendLine(antiRepeatBlock)
                    appendLine()
                    appendLine(dayContextPrompt.take(950))
                    patternSnapshot?.toPromptBrief()?.take(450)?.let {
                        if (it.isNotBlank()) {
                            appendLine()
                            appendLine(it)
                        }
                    }
                    if (recentTurns.isNotBlank()) {
                        appendLine()
                        appendLine("Recent conversation:")
                        appendLine(recentTurns)
                    }
                    appendLine()
                    appendLine("$userLabel: $userPrompt")
                    append("$cleanName:")
                }
                val nanoSentContext = buildString {
                    appendLine(dayContextPrompt.take(950))
                    patternSnapshot?.toPromptBrief()?.take(450)?.let {
                        if (it.isNotBlank()) {
                            appendLine()
                            appendLine(it)
                        }
                    }
                    if (recentTurns.isNotBlank()) {
                        appendLine()
                        appendLine("Recent conversation:")
                        appendLine(recentTurns)
                    }
                    appendLine()
                    appendLine("$userLabel: $userPrompt")
                }.trim()
                val accumulated = StringBuilder()
                getNanoClient().generateContentStream(compactPrompt).collect { chunk ->
                    val delta = chunk.candidates.firstOrNull()?.text.orEmpty()
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        emit(
                            AiStreamChunk(
                                source = AiEngineSource.ON_DEVICE_NANO,
                                accumulatedText = accumulated.toString().trim(),
                                modelLabel = nanoModelLabel,
                                resolvedFocus = effectiveFocus,
                                promptUsed = compactPrompt,
                                sentContextData = nanoSentContext
                            )
                        )
                    }
                }
                if (accumulated.isBlank()) {
                    throw AiEngineUnavailableException(
                        "Gemini Nano returned an empty response. Please try again or configure a BYOK provider.",
                        suggestCustomSetup = true
                    )
                }
            }

            AiEngineSource.CUSTOM_BYOK -> {
                val req = requireNotNull(customModelRequest)
                val customModelLabel = AiModelLabelFormatter.simpleModelName(AiEngineSource.CUSTOM_BYOK, req.modelId)
                val customMessages = mutableListOf<CustomChatMessage>()
                customMessages.add(
                    CustomChatMessage(
                        role = "user",
                        content = buildString {
                            appendLine("Here is my emotional check-in context for today. Keep it in mind as we journal together:")
                            appendLine(dayContextPrompt)
                            patternSnapshot?.toPromptBrief()?.let {
                                appendLine()
                                appendLine(it)
                            }
                            appendLine()
                            appendLine(antiRepeatBlock)
                        }
                    )
                )
                customMessages.add(
                    CustomChatMessage(
                        role = "assistant",
                        content = "Thank you for sharing how today has felt. I'm here with you—take your time."
                    )
                )
                history.forEach { msg ->
                    val role = if (msg.role == "user") "user" else "assistant"
                    customMessages.add(CustomChatMessage(role = role, content = msg.text))
                }
                customMessages.add(CustomChatMessage(role = "user", content = userPrompt))

                val resolvedSystemPrompt = buildJournalSystemPrompt(
                    aiName = cleanName,
                    allowEmojis = allowEmojis,
                    customSystemPrompt = req.tuning.customSystemPrompt,
                    overrideSafetyFooter = req.tuning.overrideSafetyFooter,
                    userName = cleanUserName
                )
                val sentPayload = customMessages.joinToString("\n\n") { m ->
                    "${m.role.uppercase(Locale.US)}: ${m.content}"
                }

                CustomAiModelClient.streamChat(
                    config = req,
                    systemPrompt = resolvedSystemPrompt,
                    messages = customMessages
                ).collect { accumulatedText ->
                    emit(
                        AiStreamChunk(
                            source = AiEngineSource.CUSTOM_BYOK,
                            accumulatedText = accumulatedText,
                            modelLabel = customModelLabel,
                            resolvedFocus = effectiveFocus,
                            promptUsed = resolvedSystemPrompt,
                            sentContextData = sentPayload
                        )
                    )
                }
            }
        }
    }

    suspend fun summarizeDayJournal(
        preference: AiEngineMode,
        customModelRequest: ResolvedCustomModelRequest?,
        dayContextPrompt: String,
        dayEntry: DailyEntry?,
        dayChecks: List<TemperatureCheck>,
        dayJournalEntries: List<JournalEntry>,
        messages: List<JournalChatMessage>,
        aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
        userName: String = ""
    ): DaySummaryOutcome {
        val engine = resolveEngineSource(preference, customModelRequest)
        val cleanName = AiModelLabelFormatter.sanitizeAiName(aiAssistantName)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(userName)
        val nameRule = buildUserNameDirective(cleanUserName)
        if (engine == AiEngineSource.LOCAL_ADAPTIVE || engine == AiEngineSource.MANUAL) {
            throw AiEngineUnavailableException(
                "Smart Local Guide has been deprecated. Enable Gemini Nano or configure a BYOK API key.",
                suggestCustomSetup = true
            )
        }

        val combinedJournalContent = buildString {
            val userLabel = cleanUserName.ifBlank { "Me" }
            if (dayJournalEntries.isNotEmpty()) {
                val messagesByEntry = messages.groupBy { it.entryId }
                dayJournalEntries.sortedBy { it.createdAtMillis }.forEachIndexed { idx, entry ->
                    appendLine("Entry ${idx + 1} [${entry.style.label}] — ${entry.title.ifBlank { entry.style.label }}:")
                    when (entry.style) {
                        JournalStyle.OPEN_ENDED -> {
                            if (entry.bodyText.isNotBlank()) {
                                appendLine(entry.bodyText)
                            }
                        }
                        JournalStyle.PROMPT_BASED -> {
                            entry.promptResponses.forEach { pr ->
                                if (pr.answerText.isNotBlank()) {
                                    appendLine("Prompt: ${pr.promptText}")
                                    appendLine("Response: ${pr.answerText}")
                                }
                            }
                        }
                        JournalStyle.CONVERSATIONAL -> {
                            val entryMsgs = messagesByEntry[entry.id].orEmpty()
                            entryMsgs.forEach { msg ->
                                val speaker = if (msg.role == "user") userLabel else cleanName
                                appendLine("$speaker: ${msg.text}")
                            }
                        }
                    }
                    appendLine()
                }
            }
            val matchedIds = dayJournalEntries.map { it.id }.toSet()
            val unlinkedMessages = messages.filter { it.entryId.isBlank() || it.entryId !in matchedIds }
            if (unlinkedMessages.isNotEmpty()) {
                appendLine("Additional Conversation:")
                unlinkedMessages.forEach { msg ->
                    val speaker = if (msg.role == "user") userLabel else cleanName
                    appendLine("$speaker: ${msg.text}")
                }
            }
        }.trim()

        val truncatedCheckInContext = dayContextPrompt.take(900)
        val truncatedJournalContent = combinedJournalContent
            .ifBlank { "(No written journal entries yet—summarize from today's check-in context.)" }
            .take(if (engine == AiEngineSource.ON_DEVICE_NANO) 1800 else 6500)
        val sentData = buildString {
            appendLine("Today's check-in context:")
            appendLine(truncatedCheckInContext)
            appendLine()
            appendLine("Journal entries from this day:")
            append(truncatedJournalContent)
        }

        val prompt = """
            Distill all of today's journal entries and emotional check-ins into a calm, personal 2-3 sentence reflection takeaway written in second person ("You...") that synthesizes the core emotional themes, insights, and shifts from the entire day.${if (nameRule.isNotBlank()) "\n            $nameRule" else ""}

            Today's check-in context:
            $truncatedCheckInContext

            Journal entries from this day:
            $truncatedJournalContent
        """.trimIndent()

        return when (engine) {
            AiEngineSource.ON_DEVICE_NANO -> {
                val nanoModel = AiModelLabelFormatter.simpleModelName(AiEngineSource.ON_DEVICE_NANO)
                val response = getNanoClient().generateContent(prompt)
                val text = response.candidates.firstOrNull()?.text.orEmpty().trim()
                if (text.isBlank()) {
                    throw AiEngineUnavailableException(
                        "Gemini Nano returned an empty takeaway. Please try again or switch to a BYOK model.",
                        suggestCustomSetup = true
                    )
                } else {
                    DaySummaryOutcome(
                        source = AiEngineSource.ON_DEVICE_NANO,
                        summary = text,
                        modelLabel = nanoModel,
                        promptUsed = prompt,
                        sentContextData = sentData
                    )
                }
            }
            AiEngineSource.CUSTOM_BYOK -> {
                val req = requireNotNull(customModelRequest)
                val customLabel = AiModelLabelFormatter.simpleModelName(AiEngineSource.CUSTOM_BYOK, req.modelId)
                val systemPrompt = buildJournalSystemPrompt(cleanName, userName = cleanUserName)
                val text = CustomAiModelClient.completeText(
                    config = req,
                    systemPrompt = systemPrompt,
                    messages = listOf(CustomChatMessage("user", prompt)),
                    expectJson = false
                ).trim()
                DaySummaryOutcome(
                    source = AiEngineSource.CUSTOM_BYOK,
                    summary = text,
                    modelLabel = customLabel,
                    promptUsed = "SYSTEM:\n$systemPrompt\n\nUSER PROMPT:\n$prompt",
                    sentContextData = sentData
                )
            }
            else -> throw AiEngineUnavailableException(
                "AI features require Gemini Nano or a configured BYOK API key.",
                suggestCustomSetup = true
            )
        }
    }

    suspend fun analyzeTrendsAndSelfCare(
        preference: AiEngineMode,
        customModelRequest: ResolvedCustomModelRequest?,
        checkIns: List<TemperatureCheck>,
        dailyEntries: List<DailyEntry>,
        assessments: List<WellnessAssessment>,
        rangeLabel: String,
        offlineMemory: OfflineMemoryState,
        aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
        userName: String = ""
    ): TrendAnalysisOutcome {
        val engine = resolveEngineSource(preference, customModelRequest)
        val cleanName = AiModelLabelFormatter.sanitizeAiName(aiAssistantName)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(userName)
        val nameRule = buildUserNameDirective(cleanUserName)
        val localSnapshot = LocalPatternAnalyzer.analyze(checkIns, dailyEntries, assessments, rangeLabel)

        if (engine == AiEngineSource.LOCAL_ADAPTIVE || engine == AiEngineSource.MANUAL) {
            throw AiEngineUnavailableException(
                "Smart Local Guide has been deprecated. Enable Gemini Nano or configure a BYOK API key.",
                suggestCustomSetup = true
            )
        }

        val dataSummary = buildTrendPromptData(checkIns, dailyEntries, assessments, rangeLabel, localSnapshot)

        return when (engine) {
            AiEngineSource.ON_DEVICE_NANO -> {
                val truncatedTrendData = dataSummary.take(2200)
                val prompt = """
                    Analyze this personal emotional wellness log ($rangeLabel) using the computed correlations below.${if (nameRule.isNotBlank()) "\n                    $nameRule" else ""}
                    Offer fresh, concrete, non-generic observations and practical self-care ideas—do not give cliché advice like "just breathe" without tying it to the user's actual factors.
                    Format your response clearly with these exact section headers:
                    OVERVIEW:
                    (2 sentences)
                    PATTERNS:
                    - item 1
                    - item 2
                    FACTORS:
                    - item 1
                    - item 2
                    SELF-CARE:
                    - tip 1
                    - tip 2
                    - tip 3

                    Data:
                    $truncatedTrendData
                """.trimIndent()
                val raw = getNanoClient().generateContent(prompt).candidates.firstOrNull()?.text.orEmpty().trim()
                if (raw.isBlank()) {
                    throw AiEngineUnavailableException(
                        "Gemini Nano returned an empty trend analysis. Please try again or switch to a BYOK model.",
                        suggestCustomSetup = true
                    )
                }
                TrendAnalysisOutcome(
                    insight = parsePlainTextTrendInsight(raw, localSnapshot, offlineMemory, AiEngineSource.ON_DEVICE_NANO)
                        .copy(promptUsed = prompt, sentContextData = truncatedTrendData)
                )
            }
            AiEngineSource.CUSTOM_BYOK -> {
                val req = requireNotNull(customModelRequest)
                val customLabel = AiModelLabelFormatter.simpleModelName(AiEngineSource.CUSTOM_BYOK, req.modelId)
                val prompt = """
                    Analyze the user's emotional wellness history over $rangeLabel.${if (nameRule.isNotBlank()) "\n                    $nameRule" else ""}
                    Connect specific feelings, emotional temperature shifts, computed factor-to-mood deltas${com.example.data.assessments.Assessments.trendPromptIntroClause()} into thoughtful, compassionate, non-diagnostic trend insights and fresh, realistic personalized self-care advice.
                    Return strictly valid JSON with keys:
                    {
                      "overview": "2-3 sentence warm summary",
                      "emotionalPatterns": ["2 to 4 clear observations"],
                      "factorConnections": ["2 to 4 factor observations"],${com.example.data.assessments.Assessments.trendPromptSchemaNote()}
                      "selfCareAdvice": ["3 to 5 practical personalized self-care ideas"]
                    }

                    Wellness Data & Correlations:
                    $dataSummary
                """.trimIndent()
                val systemPrompt = buildString {
                    append("You are $cleanName, a compassionate emotional wellness analyst.")
                    if (nameRule.isNotBlank()) append(" $nameRule")
                    append(" Return strictly valid JSON matching the requested schema.")
                }
                val raw = CustomAiModelClient.completeText(
                    config = req,
                    systemPrompt = systemPrompt,
                    messages = listOf(CustomChatMessage("user", prompt)),
                    expectJson = true
                )
                val parsedJson = extractJsonObject(raw)
                val insight = if (parsedJson != null) {
                    val localFallback = OfflineReflectionEngine.generateLocalTrendInsight(localSnapshot, offlineMemory).insight
                    TrendInsight(
                        engineSource = AiEngineSource.CUSTOM_BYOK,
                        overview = parsedJson.optString("overview").trim().ifBlank { localFallback.overview },
                        emotionalPatterns = parsedJson.optJSONArray("emotionalPatterns").toStringList().ifEmpty { localFallback.emotionalPatterns },
                        factorConnections = parsedJson.optJSONArray("factorConnections").toStringList().ifEmpty { localFallback.factorConnections },
                        assessmentNote = if (com.example.data.assessments.Assessments.isAvailable) {
                            parsedJson.optString("assessmentNote").trim().ifBlank { localFallback.assessmentNote }
                        } else "",
                        selfCareAdvice = parsedJson.optJSONArray("selfCareAdvice").toStringList().ifEmpty { localFallback.selfCareAdvice },
                        customModelLabel = customLabel,
                        promptUsed = "SYSTEM:\n$systemPrompt\n\nUSER PROMPT:\n$prompt",
                        sentContextData = dataSummary
                    )
                } else {
                    parsePlainTextTrendInsight(
                        raw = raw,
                        snapshot = localSnapshot,
                        memory = offlineMemory,
                        source = AiEngineSource.CUSTOM_BYOK,
                        customModelLabel = customLabel
                    ).copy(
                        promptUsed = "SYSTEM:\n$systemPrompt\n\nUSER PROMPT:\n$prompt",
                        sentContextData = dataSummary
                    )
                }
                TrendAnalysisOutcome(insight = insight)
            }
            else -> throw AiEngineUnavailableException(
                "AI trend analysis requires Gemini Nano or a configured BYOK API key.",
                suggestCustomSetup = true
            )
        }
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val trimmed = raw.trim()
        runCatching { return JSONObject(trimmed) }
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return runCatching { JSONObject(trimmed.substring(start, end + 1)) }.getOrNull()
        }
        return null
    }

    private fun buildAntiRepeatDirective(
        recentModelQuestions: List<String>,
        effectiveFocus: ReflectionFocus
    ): String = buildString {
        appendLine("Active reflection focus: ${effectiveFocus.label} — ${effectiveFocus.subtitle}.")
        if (recentModelQuestions.isNotEmpty()) {
            appendLine("Do NOT repeat or closely paraphrase these recently asked questions:")
            recentModelQuestions.take(5).forEach { q ->
                appendLine("- ${q.take(140)}")
            }
        }
    }.trim()

    private fun parsePlainTextTrendInsight(
        raw: String,
        snapshot: LocalPatternSnapshot,
        memory: OfflineMemoryState,
        source: AiEngineSource = AiEngineSource.ON_DEVICE_NANO,
        customModelLabel: String? = null
    ): TrendInsight {
        var section = "OVERVIEW"
        val overview = StringBuilder()
        val patterns = mutableListOf<String>()
        val factors = mutableListOf<String>()
        val selfCare = mutableListOf<String>()

        raw.lines().forEach { line ->
            val t = line.trim()
            when {
                t.startsWith("OVERVIEW", ignoreCase = true) -> section = "OVERVIEW"
                t.startsWith("PATTERNS", ignoreCase = true) -> section = "PATTERNS"
                t.startsWith("FACTORS", ignoreCase = true) -> section = "FACTORS"
                t.startsWith("SELF-CARE", ignoreCase = true) || t.startsWith("SELF CARE", ignoreCase = true) -> section = "SELF-CARE"
                t.isNotEmpty() -> {
                    val cleaned = t.removePrefix("-").removePrefix("•").removePrefix("*").trim()
                    when (section) {
                        "OVERVIEW" -> overview.append(cleaned).append(" ")
                        "PATTERNS" -> if (cleaned.isNotBlank()) patterns.add(cleaned)
                        "FACTORS" -> if (cleaned.isNotBlank()) factors.add(cleaned)
                        "SELF-CARE" -> if (cleaned.isNotBlank()) selfCare.add(cleaned)
                    }
                }
            }
        }

        val localFallback = OfflineReflectionEngine.generateLocalTrendInsight(snapshot, memory).insight

        return TrendInsight(
            engineSource = source,
            overview = overview.toString().trim().ifBlank { localFallback.overview },
            emotionalPatterns = patterns.ifEmpty { localFallback.emotionalPatterns },
            factorConnections = factors.ifEmpty { localFallback.factorConnections },
            assessmentNote = localFallback.assessmentNote,
            selfCareAdvice = selfCare.ifEmpty { localFallback.selfCareAdvice },
            customModelLabel = customModelLabel
        )
    }

    private fun buildTrendPromptData(
        checkIns: List<TemperatureCheck>,
        dailyEntries: List<DailyEntry>,
        assessments: List<WellnessAssessment>,
        rangeLabel: String,
        snapshot: LocalPatternSnapshot
    ): String {
        val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        return buildString {
            appendLine(snapshot.toPromptBrief())
            appendLine()
            if (checkIns.isNotEmpty()) {
                val topFeelings = checkIns.flatMap { it.feelings }
                    .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(12)
                appendLine("Most frequent feelings: ${topFeelings.joinToString { "${it.key} (${it.value}x)" }}")
                val topFactors = checkIns.flatMap { it.factors }
                    .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(8)
                appendLine("Top contributing factors: ${topFactors.joinToString { "${it.key} (${it.value}x)" }}")

                appendLine("Recent check-in snapshots:")
                checkIns.take(18).forEach { c ->
                    appendLine(
                        "- ${c.dateKey}: mood=${MoodSmiley.fromLevel(c.moodLevel).label}(${c.moodLevel}/5), " +
                            "temp=${c.temperature}/10, feelings=[${c.feelings.take(6).joinToString()}], " +
                            "factors=[${c.factors.take(4).joinToString()}]" +
                            if (c.note.isNotBlank()) ", note=\"${c.note.take(100)}\"" else ""
                    )
                }
            }
            if (dailyEntries.isNotEmpty()) {
                appendLine("End-of-day reflections:")
                dailyEntries.take(10).forEach { d ->
                    appendLine(
                        "- ${d.dateKey}: overall=${MoodSmiley.fromLevel(d.overallMoodLevel).label}(${d.overallMoodLevel}/5), " +
                            "feelings=[${d.overallFeelings.take(6).joinToString()}], factors=[${d.factors.take(4).joinToString()}]" +
                            if (d.aiSummary.isNotBlank()) ", summary=\"${d.aiSummary.take(140)}\"" else ""
                    )
                }
            }
            val assessmentLines = com.example.data.assessments.Assessments.buildTrendPromptDataLines(assessments, dateFmt)
            if (assessmentLines.isNotBlank()) {
                append(assessmentLines)
            }
        }
    }
}

private fun org.json.JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return List(length()) { optString(it).trim() }.filter { it.isNotEmpty() }
}

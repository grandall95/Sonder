package com.example.data.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class MoodSmiley(val level: Int, val label: String, val shortHint: String) {
    LOW(1, "Low", "Rough or depleted"),
    HEAVY(2, "Heavy", "Down or strained"),
    STEADY(3, "Steady", "Neutral or balanced"),
    GOOD(4, "Good", "Warm or bright"),
    RADIANT(5, "Radiant", "Uplifted or thriving");

    companion object {
        fun fromLevel(level: Int): MoodSmiley =
            entries.firstOrNull { it.level == level } ?: STEADY
    }
}

enum class AssessmentType(val label: String, val fullName: String, val maxScore: Int) {
    PHQ9("PHQ-9", "Patient Health Questionnaire-9", 27),
    GAD7("GAD-7", "Generalized Anxiety Disorder-7", 21);

    companion object {
        fun fromName(raw: String): AssessmentType =
            entries.firstOrNull { it.name == raw } ?: PHQ9
    }
}

enum class AiEngineMode(val label: String, val description: String) {
    AUTO_ON_DEVICE_FIRST(
        "Auto (On-Device First)",
        "Uses on-device Gemini Nano when supported and downloaded on your device. Requires Gemini Nano or a BYOK key."
    ),
    ON_DEVICE_ONLY(
        "On-Device Gemini Nano",
        "Uses Android's local Gemini Nano model offline when available on this device."
    ),
    @Deprecated("Smart Local Guide was deprecated in v0.0.8. Use Gemini Nano or BYOK.")
    LOCAL_OFFLINE_NO_NANO(
        "Smart Local Guide (Deprecated)",
        "Deprecated in v0.0.8. AI stays off unless Gemini Nano is available or a BYOK API key is configured."
    ),
    CUSTOM_BYOK(
        "Custom AI Model (BYOK)",
        "Use your own API key and chosen model from Gemini, OpenAI, Grok, Groq, OpenRouter, or any OpenAI-compatible endpoint."
    ),
    OFF(
        "AI Disabled",
        "Turns off all AI features. Open-Ended and Prompt-Based journaling, check-ins, charts, and screenings remain fully active."
    );

    companion object {
        val selectableEngines: List<AiEngineMode> = listOf(
            AUTO_ON_DEVICE_FIRST,
            ON_DEVICE_ONLY,
            CUSTOM_BYOK
        )

        fun fromName(raw: String): AiEngineMode = when (raw) {
            LOCAL_OFFLINE_NO_NANO.name -> OFF
            else -> entries.firstOrNull { it.name == raw } ?: OFF
        }
    }
}

enum class AiEngineSource(val badgeLabel: String) {
    ON_DEVICE_NANO("On-Device · Gemini Nano"),
    LOCAL_ADAPTIVE("Offline · Smart Local Guide"),
    CUSTOM_BYOK("Custom AI Model"),
    MANUAL("Manual Note");

    companion object {
        fun fromName(raw: String): AiEngineSource =
            entries.firstOrNull { it.name == raw } ?: LOCAL_ADAPTIVE
    }
}

object AiModelLabelFormatter {
    const val DEFAULT_AI_NAME = "Sonder"
    const val MAX_AI_NAME_LENGTH = 32

    private val whitespaceRegex = Regex("\\s+")
    private val sizeTokenRegex = Regex("^\\d+(?:\\.\\d+)?[bBmM]$")
    private val alphaVersionRegex = Regex("^([a-zA-Z]{2,})(\\d+(?:\\.\\d+)?)$")
    private val oSeriesRegex = Regex("^[oO]\\d+[a-zA-Z]*$")

    fun sanitizeAiName(raw: String?): String =
        raw?.trim()
            ?.replace(whitespaceRegex, " ")
            ?.take(MAX_AI_NAME_LENGTH)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_AI_NAME

    fun simpleModelName(
        engineSource: AiEngineSource,
        rawModelId: String? = null
    ): String = when (engineSource) {
        AiEngineSource.ON_DEVICE_NANO -> "Gemini Nano"
        AiEngineSource.LOCAL_ADAPTIVE -> "Smart Local Guide"
        AiEngineSource.MANUAL -> "Manual Note"
        AiEngineSource.CUSTOM_BYOK -> formatCustomModelId(rawModelId)
    }

    fun formatCustomModelId(rawModelId: String?): String {
        val trimmed = rawModelId?.trim().orEmpty()
        if (trimmed.isBlank()) return "Custom AI"

        val withoutPrefix = trimmed
            .removePrefix("models/")
            .substringAfterLast('/')
            .substringBefore(':')
            .trim()
        if (withoutPrefix.isBlank()) return "Custom AI"

        val rawTokens = withoutPrefix
            .split('-', '_', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (rawTokens.isEmpty()) return "Custom AI"

        val filteredTokens = if (rawTokens.size > 1 && rawTokens.last().equals("latest", ignoreCase = true)) {
            rawTokens.dropLast(1)
        } else {
            rawTokens
        }

        val formatted = filteredTokens.flatMap { token ->
            val lower = token.lowercase(Locale.US)
            when {
                lower == "gpt" -> listOf("GPT")
                lower == "oss" -> listOf("OSS")
                lower == "ai" -> listOf("AI")
                lower == "llm" -> listOf("LLM")
                lower == "pplx" -> listOf("Perplexity")
                lower == "deepseek" -> listOf("DeepSeek")
                lower == "openai" -> listOf("OpenAI")
                lower == "xai" -> listOf("xAI")
                oSeriesRegex.matches(token) -> listOf(lower)
                sizeTokenRegex.matches(token) -> listOf(token.uppercase(Locale.US))
                else -> {
                    val alphaVer = alphaVersionRegex.matchEntire(token)
                    if (alphaVer != null) {
                        val word = formatSingleWord(alphaVer.groupValues[1])
                        val ver = alphaVer.groupValues[2]
                        listOf(word, ver)
                    } else {
                        listOf(formatSingleWord(token))
                    }
                }
            }
        }
        return formatted.joinToString(" ").ifBlank { "Custom AI" }
    }

    private fun formatSingleWord(word: String): String {
        val lower = word.lowercase(Locale.US)
        return when (lower) {
            "gpt" -> "GPT"
            "oss" -> "OSS"
            "ai" -> "AI"
            "pplx" -> "Perplexity"
            "deepseek" -> "DeepSeek"
            else -> lower.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
            }
        }
    }

    fun formatSpeakerLabel(
        aiName: String,
        modelLabel: String,
        engineSource: AiEngineSource
    ): String {
        val cleanName = sanitizeAiName(aiName)
        val cleanModel = modelLabel.trim().ifBlank { simpleModelName(engineSource) }
        return "$cleanName ($cleanModel)"
    }

    fun formatAgentModelLabel(
        aiName: String,
        engineSource: AiEngineSource,
        rawModelId: String? = null
    ): String = formatSpeakerLabel(
        aiName = aiName,
        modelLabel = simpleModelName(engineSource, rawModelId),
        engineSource = engineSource
    )
}

enum class CustomAiProvider(
    val displayName: String,
    val shortName: String,
    val defaultBaseUrl: String,
    val presetModels: List<String>,
    val isGeminiRest: Boolean = false,
    val requiresCustomBaseUrl: Boolean = false,
    val keyHint: String = "sk-...",
    val apiKeySignupUrl: String = "",
    val apiKeyLinkLabel: String = ""
) {
    GEMINI(
        displayName = "Google Gemini",
        shortName = "Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        presetModels = listOf(
            "gemini-4-helium",
            "gemini-3.8-flash",
            "gemini-3.6-flash"
        ),
        isGeminiRest = true,
        keyHint = "AIza...",
        apiKeySignupUrl = "https://aistudio.google.com/api-keys",
        apiKeyLinkLabel = "Create a Gemini API Key on Google AI Studio"
    ),
    OPENAI(
        displayName = "OpenAI",
        shortName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        presetModels = listOf(
            "gpt-6.2-sol",
            "gpt-6.1-terra",
            "gpt-oss-20b"
        ),
        keyHint = "sk-...",
        apiKeySignupUrl = "https://platform.openai.com/api-keys",
        apiKeyLinkLabel = "Create an OpenAI API Key on OpenAI Platform"
    ),
    GROK(
        displayName = "xAI Grok",
        shortName = "Grok",
        defaultBaseUrl = "https://api.x.ai/v1",
        presetModels = listOf(
            "grok-4.7",
            "grok-4-fast",
            "grok-3"
        ),
        keyHint = "xai-...",
        apiKeySignupUrl = "https://console.x.ai/",
        apiKeyLinkLabel = "Create a Grok API Key on xAI Console"
    ),
    GROQ(
        displayName = "Groq",
        shortName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        presetModels = listOf(
            "openai/gpt-oss-20b",
            "qwen/qwen3.8-27b",
            "meta-llama/llama-prompt-guard-2-22m"
        ),
        keyHint = "gsk_...",
        apiKeySignupUrl = "https://console.groq.com/keys",
        apiKeyLinkLabel = "Create a Groq API Key on Groq Console"
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        shortName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        presetModels = listOf(
            "meta/muse-ember-1.1:free",
            "perplexity/pplx-decider-flash-latest:free"
        ),
        keyHint = "sk-or-...",
        apiKeySignupUrl = "https://openrouter.ai/settings/keys",
        apiKeyLinkLabel = "Create an OpenRouter API Key"
    ),
    OPENAI_COMPATIBLE(
        displayName = "OpenAI-Compatible",
        shortName = "Compatible",
        defaultBaseUrl = "",
        presetModels = listOf("llama-3.3-70b-versatile", "deepseek-chat", "qwen-2.5-72b-instruct"),
        requiresCustomBaseUrl = true,
        keyHint = "API key (optional for some endpoints)"
    );

    companion object {
        fun fromName(raw: String): CustomAiProvider =
            entries.firstOrNull { it.name == raw } ?: GEMINI
    }
}

data class CustomProviderConfig(
    val provider: CustomAiProvider,
    val modelId: String = provider.presetModels.first(),
    val customBaseUrl: String = "",
    val hasApiKey: Boolean = false,
    val keyPreview: String = ""
) {
    val effectiveBaseUrl: String
        get() = if (provider.requiresCustomBaseUrl) customBaseUrl.trim().trimEnd('/') else provider.defaultBaseUrl

    val isReady: Boolean
        get() = modelId.isNotBlank() &&
            (!provider.requiresCustomBaseUrl || effectiveBaseUrl.startsWith("https://")) &&
            (hasApiKey || provider.requiresCustomBaseUrl)
}

data class ResolvedCustomModelRequest(
    val provider: CustomAiProvider,
    val modelId: String,
    val baseUrl: String,
    val apiKey: String
)

enum class SettingsSection(val title: String) {
    AI_ENGINE("AI Reflection Engine"),
    EXPORT_REPORTS("Export Reports"),
    BACKUP_RESTORE("Backup & Restore"),
    APPEARANCE("Appearance & Color Themes"),
    REMINDERS("Reminders"),
    PRIVACY_SECURITY("Privacy & Security"),
    RESOURCES("Support & Crisis Resources"),
    ABOUT("About")
}

enum class BackupRestoreConflictMode {
    MERGE,
    REPLACE_ALL
}

data class BackupEnvelopeHeader(
    val version: Int,
    val encrypted: Boolean,
    val includesApiKeys: Boolean,
    val createdAtMillis: Long,
    val checkInsCount: Int,
    val dailyEntriesCount: Int,
    val journalEntriesCount: Int = 0,
    val chatMessagesCount: Int,
    val assessmentsCount: Int,
    val customItemsCount: Int
)

enum class AutoBackupFrequency(val label: String, val shortDescription: String) {
    DAILY("Daily", "Every day"),
    WEEKLY("Weekly", "Every 7 days"),
    MONTHLY("Monthly", "Every 30 days"),
    CUSTOM_DAYS("Custom", "Every N days");

    fun effectiveIntervalDays(customDays: Int): Int = when (this) {
        DAILY -> 1
        WEEKLY -> 7
        MONTHLY -> 30
        CUSTOM_DAYS -> customDays.coerceIn(1, 365)
    }

    fun displayLabel(customDays: Int): String = when (this) {
        DAILY -> "Daily"
        WEEKLY -> "Weekly"
        MONTHLY -> "Monthly"
        CUSTOM_DAYS -> {
            val n = customDays.coerceIn(1, 365)
            if (n == 1) "Every day" else "Every $n days"
        }
    }

    companion object {
        fun fromName(raw: String): AutoBackupFrequency =
            entries.firstOrNull { it.name == raw } ?: WEEKLY
    }
}

enum class AutoBackupRetentionMode(val label: String) {
    KEEP_LAST_N("Keep recent backups"),
    KEEP_ALL("Keep all backups");

    companion object {
        fun fromName(raw: String): AutoBackupRetentionMode =
            entries.firstOrNull { it.name == raw } ?: KEEP_LAST_N
    }
}

data class AutoBackupSettings(
    val enabled: Boolean = false,
    val frequency: AutoBackupFrequency = AutoBackupFrequency.WEEKLY,
    val customIntervalDays: Int = 7,
    val folderUriString: String = "",
    val folderDisplayName: String = "",
    val encrypted: Boolean = true,
    val includeApiKeys: Boolean = false,
    val retentionMode: AutoBackupRetentionMode = AutoBackupRetentionMode.KEEP_LAST_N,
    val retentionCount: Int = 5,
    val notifyOnCompletion: Boolean = false,
    val lastRunAtMillis: Long? = null,
    val lastRunSuccess: Boolean? = null,
    val lastRunMessage: String = ""
) {
    val hasFolderSelected: Boolean
        get() = folderUriString.isNotBlank()

    val effectiveIntervalDays: Int
        get() = frequency.effectiveIntervalDays(customIntervalDays)

    val effectiveRetentionCount: Int
        get() = retentionCount.coerceIn(1, 100)

    fun summaryLabel(): String {
        if (!enabled) return "Off"
        val mode = if (encrypted) "Encrypted" else "Unencrypted"
        val freq = frequency.displayLabel(customIntervalDays)
        return "$freq · $mode"
    }
}

enum class AutoExportFrequency(val label: String, val shortDescription: String) {
    DAILY("Daily", "Every day"),
    WEEKLY("Weekly", "Every 7 days"),
    BI_WEEKLY("Bi-Weekly", "Every 14 days"),
    MONTHLY("Monthly", "Every 30 days"),
    CUSTOM_DAYS("Custom", "Every N days");

    fun effectiveIntervalDays(customDays: Int): Int = when (this) {
        DAILY -> 1
        WEEKLY -> 7
        BI_WEEKLY -> 14
        MONTHLY -> 30
        CUSTOM_DAYS -> customDays.coerceIn(1, 365)
    }

    fun displayLabel(customDays: Int): String = when (this) {
        DAILY -> "Daily"
        WEEKLY -> "Weekly"
        BI_WEEKLY -> "Bi-Weekly"
        MONTHLY -> "Monthly"
        CUSTOM_DAYS -> {
            val n = customDays.coerceIn(1, 365)
            if (n == 1) "Every day" else "Every $n days"
        }
    }

    companion object {
        fun fromName(raw: String): AutoExportFrequency =
            entries.firstOrNull { it.name == raw } ?: WEEKLY
    }
}

data class AutoExportSettings(
    val enabled: Boolean = false,
    val frequency: AutoExportFrequency = AutoExportFrequency.WEEKLY,
    val customIntervalDays: Int = 7,
    val dateWindowPreset: ExportPresetRange = ExportPresetRange.LAST_7_DAYS,
    val format: ExportFormat = ExportFormat.PDF,
    val passwordProtectPdf: Boolean = false,
    val folderUriString: String = "",
    val folderDisplayName: String = "",
    val retentionMode: AutoBackupRetentionMode = AutoBackupRetentionMode.KEEP_LAST_N,
    val retentionCount: Int = 5,
    val notifyOnCompletion: Boolean = false,
    val lastRunAtMillis: Long? = null,
    val lastRunSuccess: Boolean? = null,
    val lastRunMessage: String = ""
) {
    val hasFolderSelected: Boolean
        get() = folderUriString.isNotBlank()

    val effectiveIntervalDays: Int
        get() = frequency.effectiveIntervalDays(customIntervalDays)

    val effectiveRetentionCount: Int
        get() = retentionCount.coerceIn(1, 100)

    val isPdfProtectionActive: Boolean
        get() = format == ExportFormat.PDF && passwordProtectPdf

    fun summaryLabel(): String {
        if (!enabled) return "Off"
        val freq = frequency.displayLabel(customIntervalDays)
        val fmtLabel = if (isPdfProtectionActive) "Protected PDF" else format.extension.uppercase()
        return "$freq · $fmtLabel · ${dateWindowPreset.label}"
    }
}

enum class AppLockMethod(val label: String, val description: String) {
    NONE(
        "Off",
        "Open Sonder directly without a lock screen."
    ),
    DEVICE_SECURITY(
        "Device Security",
        "Use Fingerprint, Face Unlock, or your Device PIN / Pattern / Password."
    ),
    APP_PIN(
        "Sonder 4-Digit Passcode",
        "Unlock with a private 4-digit passcode stored locally on this device."
    ),
    DEVICE_AND_PIN(
        "Device Security + Passcode",
        "Prompts with Fingerprint / Face / Device PIN first, with your 4-digit passcode as fallback."
    );

    companion object {
        fun fromName(raw: String): AppLockMethod =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ReflectionFocus(val label: String, val subtitle: String) {
    AUTO("Auto · Fresh", "Automatically rotates reflection angles so prompts stay fresh"),
    UNPACK_FEELINGS("Unpack Feelings", "Explore the layers and definitions behind today's emotions"),
    FACTORS_AND_TRIGGERS("Factors & Triggers", "Look closely at what lifted or drained your energy"),
    BODY_AND_ENERGY("Body & Energy", "Notice physical tension, pacing, and emotional temperature"),
    PERSPECTIVE("Perspective", "Offer a gentler reframe and self-compassionate lens"),
    BOUNDARIES_NEXT_STEP("Next Step", "Find one small boundary or restorative move for tomorrow");

    companion object {
        val selectableAngles: List<ReflectionFocus> = listOf(
            UNPACK_FEELINGS,
            FACTORS_AND_TRIGGERS,
            BODY_AND_ENERGY,
            PERSPECTIVE,
            BOUNDARIES_NEXT_STEP
        )

        fun fromName(raw: String): ReflectionFocus =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

data class OfflineMemoryState(
    val usedPromptIds: List<String> = emptyList(),
    val usedAdviceIds: List<String> = emptyList(),
    val usedFocusNames: List<String> = emptyList()
)

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class ColorPaletteTheme(val label: String, val subtitle: String, val swatchHex: Long) {
    DYNAMIC_WALLPAPER("Wallpaper Dynamic", "Adapts to your Android 12+ wallpaper (Material You)", 0xFF5A736A),
    SAGE_CALM("Sage Calm", "Botanical sage & warm clay", 0xFF476953),
    WARM_TERRACOTTA("Warm Terracotta", "Earthy clay & sunlit ochre", 0xFFA45A45),
    OCEAN_SLATE("Ocean Slate", "Coastal teal & quiet mist", 0xFF3A6470),
    LAVENDER_DUSK("Lavender Dusk", "Dusty lavender & rose ash", 0xFF6B5B82),
    AMBER_SAND("Amber Sand", "Golden linen & olive moss", 0xFF987236);

    companion object {
        fun fromName(raw: String): ColorPaletteTheme =
            entries.firstOrNull { it.name == raw } ?: SAGE_CALM
    }
}

enum class CustomItemType {
    FEELING,
    FACTOR;

    companion object {
        fun fromName(raw: String): CustomItemType =
            entries.firstOrNull { it.name == raw } ?: FEELING
    }
}

enum class ExportFormat(val label: String, val mimeType: String, val extension: String) {
    PDF("PDF Report (Recommended)", "application/pdf", "pdf"),
    MARKDOWN("Markdown Text", "text/markdown", "md");

    companion object {
        fun fromName(raw: String): ExportFormat =
            entries.firstOrNull { it.name == raw } ?: PDF
    }
}

enum class ExportContentType(val label: String, val reportTypeSlug: String) {
    JOURNAL_AND_MOODS("Journal & Moods", "Journal_Moods"),
    SCREENINGS_ONLY("PHQ-9 & GAD-7", "PHQ9_GAD7")
}

enum class ExportPresetRange(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_14_DAYS("Last 14 Days"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Time");

    companion object {
        fun fromName(raw: String): ExportPresetRange =
            entries.firstOrNull { it.name == raw } ?: LAST_7_DAYS
    }
}

data class ResolvedExportWindow(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startKey: String,
    val endKey: String,
    val startMillis: Long,
    val endMillis: Long,
    val displayLabel: String,
    val dateRangeDisplay: String,
    val fileSlug: String
) {
    fun buildFileName(contentType: ExportContentType, format: ExportFormat): String =
        "Sonder_${contentType.reportTypeSlug}_Report_${fileSlug}.${format.extension}"
}

sealed interface ExportDateFilter {
    data class Preset(val preset: ExportPresetRange) : ExportDateFilter
    data class SingleDate(val date: LocalDate) : ExportDateFilter
    data class CustomRange(val startDate: LocalDate, val endDate: LocalDate) : ExportDateFilter

    fun resolve(
        today: LocalDate = LocalDate.now(),
        earliestAvailableDate: LocalDate? = null
    ): ResolvedExportWindow {
        val iso = DateTimeFormatter.ISO_LOCAL_DATE
        val mmDdYyyy = DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)
        val fullPretty = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())
        val zone = ZoneId.systemDefault()

        val result = when (this) {
            is Preset -> when (preset) {
                ExportPresetRange.TODAY -> {
                    val dateStr = today.format(fullPretty)
                    WindowParts(
                        start = today,
                        end = today,
                        displayLabel = "Today ($dateStr)",
                        dateRangeDisplay = dateStr,
                        slug = "Today_${today.format(mmDdYyyy)}"
                    )
                }
                ExportPresetRange.YESTERDAY -> {
                    val yest = today.minusDays(1)
                    val dateStr = yest.format(fullPretty)
                    WindowParts(
                        start = yest,
                        end = yest,
                        displayLabel = "Yesterday ($dateStr)",
                        dateRangeDisplay = dateStr,
                        slug = "Yesterday_${yest.format(mmDdYyyy)}"
                    )
                }
                ExportPresetRange.LAST_7_DAYS -> {
                    val s = today.minusDays(6)
                    val rangeStr = "${s.format(fullPretty)} to ${today.format(fullPretty)}"
                    WindowParts(
                        start = s,
                        end = today,
                        displayLabel = "Last 7 Days ($rangeStr)",
                        dateRangeDisplay = rangeStr,
                        slug = "Last_7_Days_${s.format(mmDdYyyy)}_to_${today.format(mmDdYyyy)}"
                    )
                }
                ExportPresetRange.LAST_14_DAYS -> {
                    val s = today.minusDays(13)
                    val rangeStr = "${s.format(fullPretty)} to ${today.format(fullPretty)}"
                    WindowParts(
                        start = s,
                        end = today,
                        displayLabel = "Last 14 Days ($rangeStr)",
                        dateRangeDisplay = rangeStr,
                        slug = "Last_14_Days_${s.format(mmDdYyyy)}_to_${today.format(mmDdYyyy)}"
                    )
                }
                ExportPresetRange.LAST_30_DAYS -> {
                    val s = today.minusDays(29)
                    val rangeStr = "${s.format(fullPretty)} to ${today.format(fullPretty)}"
                    WindowParts(
                        start = s,
                        end = today,
                        displayLabel = "Last 30 Days ($rangeStr)",
                        dateRangeDisplay = rangeStr,
                        slug = "Last_30_Days_${s.format(mmDdYyyy)}_to_${today.format(mmDdYyyy)}"
                    )
                }
                ExportPresetRange.ALL_TIME -> {
                    val effectiveStart = earliestAvailableDate?.takeIf { !it.isAfter(today) } ?: today
                    val rangeStr = if (effectiveStart == today) {
                        today.format(fullPretty)
                    } else {
                        "${effectiveStart.format(fullPretty)} to ${today.format(fullPretty)}"
                    }
                    val fileDatePart = if (effectiveStart == today) {
                        today.format(mmDdYyyy)
                    } else {
                        "${effectiveStart.format(mmDdYyyy)}_to_${today.format(mmDdYyyy)}"
                    }
                    WindowParts(
                        start = LocalDate.of(2000, 1, 1),
                        end = today,
                        displayLabel = "All Time ($rangeStr)",
                        dateRangeDisplay = rangeStr,
                        slug = "All_Time_$fileDatePart"
                    )
                }
            }
            is SingleDate -> {
                val dateStr = date.format(fullPretty)
                WindowParts(
                    start = date,
                    end = date,
                    displayLabel = "Specific Date ($dateStr)",
                    dateRangeDisplay = dateStr,
                    slug = "Specific_Date_${date.format(mmDdYyyy)}"
                )
            }
            is CustomRange -> {
                val orderedStart = if (startDate <= endDate) startDate else endDate
                val orderedEnd = if (startDate <= endDate) endDate else startDate
                val rangeStr = if (orderedStart == orderedEnd) {
                    orderedStart.format(fullPretty)
                } else {
                    "${orderedStart.format(fullPretty)} to ${orderedEnd.format(fullPretty)}"
                }
                val fileDatePart = if (orderedStart == orderedEnd) {
                    orderedStart.format(mmDdYyyy)
                } else {
                    "${orderedStart.format(mmDdYyyy)}_to_${orderedEnd.format(mmDdYyyy)}"
                }
                WindowParts(
                    start = orderedStart,
                    end = orderedEnd,
                    displayLabel = "Custom Range ($rangeStr)",
                    dateRangeDisplay = rangeStr,
                    slug = "Custom_Range_$fileDatePart"
                )
            }
        }

        val startMillis = if (this is Preset && preset == ExportPresetRange.ALL_TIME) {
            0L
        } else {
            result.start.atStartOfDay(zone).toInstant().toEpochMilli()
        }
        val endMillis = result.end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L

        return ResolvedExportWindow(
            startDate = result.start,
            endDate = result.end,
            startKey = result.start.format(iso),
            endKey = result.end.format(iso),
            startMillis = startMillis,
            endMillis = endMillis,
            displayLabel = result.displayLabel,
            dateRangeDisplay = result.dateRangeDisplay,
            fileSlug = result.slug
        )
    }

    private data class WindowParts(
        val start: LocalDate,
        val end: LocalDate,
        val displayLabel: String,
        val dateRangeDisplay: String,
        val slug: String
    )
}

/**
 * Computes the exact 14-day prior reflection range covered by a PHQ-9 or GAD-7 screening.
 * For example, taken on December 13, 2026 -> November 29, 2026 to December 13, 2026.
 */
fun WellnessAssessment.screeningPeriodDates(zone: ZoneId = ZoneId.systemDefault()): Pair<LocalDate, LocalDate> {
    val takenDate = Instant.ofEpochMilli(completedAtMillis).atZone(zone).toLocalDate()
    val startDate = takenDate.minusDays(14)
    return startDate to takenDate
}

fun WellnessAssessment.screeningPeriodLabel(zone: ZoneId = ZoneId.systemDefault()): String {
    val (start, end) = screeningPeriodDates(zone)
    val fmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())
    return "${start.format(fmt)} to ${end.format(fmt)}"
}

data class FeelingItem(
    val name: String,
    val origin: String = "",
    val definition: String = "",
    val isCustom: Boolean = false
)

data class TemperatureCheck(
    val id: String,
    val dateKey: String,
    val moodLevel: Int,
    val temperature: Int,
    val feelings: List<String>,
    val factors: List<String>,
    val note: String,
    val loggedAtMillis: Long
)

data class DailyEntry(
    val dateKey: String,
    val overallMoodLevel: Int,
    val overallFeelings: List<String>,
    val factors: List<String>,
    val reflectionNote: String,
    val aiSummary: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

enum class JournalStyle(val label: String, val subtitle: String, val requiresAi: Boolean) {
    CONVERSATIONAL(
        label = "Conversational",
        subtitle = "Guided back-and-forth reflection with Sonder AI",
        requiresAi = true
    ),
    OPEN_ENDED(
        label = "Open-Ended",
        subtitle = "Write freely about what you're feeling or whatever comes to mind",
        requiresAi = false
    ),
    PROMPT_BASED(
        label = "Prompt-Based",
        subtitle = "Pick curated prompts matched to your mood & check-ins",
        requiresAi = false
    );

    companion object {
        fun fromName(raw: String): JournalStyle =
            entries.firstOrNull { it.name == raw } ?: CONVERSATIONAL
    }
}

data class JournalPromptResponse(
    val promptId: String,
    val category: String,
    val promptText: String,
    val answerText: String = ""
)

data class JournalEntry(
    val id: String,
    val dateKey: String,
    val style: JournalStyle,
    val title: String = "",
    val bodyText: String = "",
    val promptResponses: List<JournalPromptResponse> = emptyList(),
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class JournalChatMessage(
    val id: String,
    val entryId: String = "",
    val dateKey: String,
    val role: String, // "user" or "model"
    val engineSource: AiEngineSource,
    val modelLabel: String = "",
    val text: String,
    val createdAtMillis: Long
)

data class WellnessAssessment(
    val id: String,
    val type: AssessmentType,
    val answers: List<Int>,
    val difficultyAnswer: Int?,
    val totalScore: Int,
    val severityBand: String,
    val completedAtMillis: Long
)

data class CustomItem(
    val id: String,
    val itemType: CustomItemType,
    val name: String,
    val definition: String,
    val createdAtMillis: Long
)

data class TrendInsight(
    val engineSource: AiEngineSource,
    val overview: String,
    val emotionalPatterns: List<String>,
    val factorConnections: List<String>,
    val assessmentNote: String,
    val selfCareAdvice: List<String>,
    val generatedAtMillis: Long = System.currentTimeMillis(),
    val customModelLabel: String? = null
)

data class TemperatureReminderItem(
    val id: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val label: String = ""
)

enum class ScreeningReminderFrequency(val label: String, val shortDescription: String) {
    WEEKLY("Weekly", "Every 7 days"),
    BIWEEKLY("Bi-Weekly", "Every 14 days"),
    MONTHLY("Monthly", "Once a month"),
    CUSTOM_DAYS("Custom (Days)", "Every N days"),
    CUSTOM_WEEKS("Custom (Weeks)", "Every N weeks");

    companion object {
        fun fromName(raw: String): ScreeningReminderFrequency =
            entries.firstOrNull { it.name == raw } ?: BIWEEKLY
    }
}

data class ScreeningReminderSchedule(
    val enabled: Boolean = true,
    val hour: Int = 10,
    val minute: Int = 0,
    val startDateIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val frequency: ScreeningReminderFrequency = ScreeningReminderFrequency.BIWEEKLY,
    val customIntervalValue: Int = 14
) {
    fun parsedStartDate(): LocalDate =
        runCatching { LocalDate.parse(startDateIso) }.getOrElse { LocalDate.now() }

    fun effectiveIntervalDays(): Int = when (frequency) {
        ScreeningReminderFrequency.WEEKLY -> 7
        ScreeningReminderFrequency.BIWEEKLY -> 14
        ScreeningReminderFrequency.MONTHLY -> 30
        ScreeningReminderFrequency.CUSTOM_DAYS -> customIntervalValue.coerceIn(1, 365)
        ScreeningReminderFrequency.CUSTOM_WEEKS -> (customIntervalValue.coerceIn(1, 52)) * 7
    }

    fun frequencyDisplayLabel(): String = when (frequency) {
        ScreeningReminderFrequency.WEEKLY -> "Weekly"
        ScreeningReminderFrequency.BIWEEKLY -> "Bi-Weekly (Every 14 days)"
        ScreeningReminderFrequency.MONTHLY -> "Monthly"
        ScreeningReminderFrequency.CUSTOM_DAYS -> {
            val n = customIntervalValue.coerceIn(1, 365)
            if (n == 1) "Every day" else "Every $n days"
        }
        ScreeningReminderFrequency.CUSTOM_WEEKS -> {
            val n = customIntervalValue.coerceIn(1, 52)
            if (n == 1) "Every week" else "Every $n weeks"
        }
    }

    /**
     * Computes the exact next upcoming check-in date & time strictly after [now].
     * Preserves true calendar-month cadence for MONTHLY and exact N-day / N-week cadence for others.
     */
    fun computeNextOccurrence(now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        val anchorDate = parsedStartDate()
        val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        var candidate = LocalDateTime.of(anchorDate, time)
        if (!candidate.isAfter(now)) {
            when (frequency) {
                ScreeningReminderFrequency.MONTHLY -> {
                    var monthsAdded = 1L
                    candidate = LocalDateTime.of(anchorDate.plusMonths(monthsAdded), time)
                    while (!candidate.isAfter(now) && monthsAdded < 2400L) {
                        monthsAdded++
                        candidate = LocalDateTime.of(anchorDate.plusMonths(monthsAdded), time)
                    }
                }
                else -> {
                    val stepDays = effectiveIntervalDays().toLong().coerceAtLeast(1L)
                    val daysBetween = java.time.temporal.ChronoUnit.DAYS.between(anchorDate, now.toLocalDate())
                    val jumps = if (daysBetween > 0) (daysBetween / stepDays) else 0L
                    candidate = LocalDateTime.of(anchorDate.plusDays(jumps * stepDays), time)
                    while (!candidate.isAfter(now)) {
                        candidate = candidate.plusDays(stepDays)
                    }
                }
            }
        }
        return candidate
    }

    fun nextOccurrenceMillis(
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long = computeNextOccurrence(now).atZone(zone).toInstant().toEpochMilli()

    fun formattedNextCheckIn(now: LocalDateTime = LocalDateTime.now()): String {
        val next = computeNextOccurrence(now)
        val fmt = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy 'at' h:mm a", Locale.getDefault())
        return next.format(fmt)
    }
}

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: ColorPaletteTheme = ColorPaletteTheme.SAGE_CALM,
    val aiEngineMode: AiEngineMode = AiEngineMode.OFF,
    val lastActiveAiEngineMode: AiEngineMode = AiEngineMode.AUTO_ON_DEVICE_FIRST,
    val aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
    val activeCustomProvider: CustomAiProvider = CustomAiProvider.GEMINI,
    val customProviders: Map<CustomAiProvider, CustomProviderConfig> = defaultCustomProviders(),
    val appLockMethod: AppLockMethod = AppLockMethod.NONE,
    val hasAppPinConfigured: Boolean = false,
    val hideContentInRecents: Boolean = true,
    val tempReminders: List<TemperatureReminderItem> = defaultTempReminders(),
    val eveningReminderEnabled: Boolean = false,
    val eveningReminderHour: Int = 20,
    val eveningReminderMinute: Int = 30,
    val screeningReminder: ScreeningReminderSchedule = ScreeningReminderSchedule(),
    val hasSavedBackupPassphrase: Boolean = false,
    val autoBackupSettings: AutoBackupSettings = AutoBackupSettings(),
    val hasSavedPdfPassphrase: Boolean = false,
    val journalAutoExportSettings: AutoExportSettings = AutoExportSettings(),
    val screeningsAutoExportSettings: AutoExportSettings = AutoExportSettings(),
    val lastSeenReleaseNotesVersionCode: Int = 0
) {
    fun autoExportSettingsFor(contentType: ExportContentType): AutoExportSettings = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> journalAutoExportSettings
        ExportContentType.SCREENINGS_ONLY -> screeningsAutoExportSettings
    }

    val hasAnyByokKey: Boolean
        get() = customProviders.values.any { it.hasApiKey }
    val resolvedAiName: String
        get() = AiModelLabelFormatter.sanitizeAiName(aiAssistantName)

    val isAiEnabled: Boolean
        get() = aiEngineMode != AiEngineMode.OFF

    val pinEnabled: Boolean
        get() = appLockMethod == AppLockMethod.APP_PIN || appLockMethod == AppLockMethod.DEVICE_AND_PIN

    val isAppLockEnabled: Boolean
        get() = appLockMethod != AppLockMethod.NONE

    val activeCustomConfig: CustomProviderConfig
        get() = customProviders[activeCustomProvider]
            ?: CustomProviderConfig(provider = activeCustomProvider)

    val activeReminderCount: Int
        get() = tempReminders.count { it.enabled } +
            (if (eveningReminderEnabled) 1 else 0) +
            (if (screeningReminder.enabled) 1 else 0)

    companion object {
        fun defaultCustomProviders(): Map<CustomAiProvider, CustomProviderConfig> =
            CustomAiProvider.entries.associateWith { CustomProviderConfig(provider = it) }

        fun defaultTempReminders(): List<TemperatureReminderItem> = listOf(
            TemperatureReminderItem(
                id = "temp_default_midday",
                hour = 13,
                minute = 0,
                enabled = false,
                label = "Midday Check-In"
            )
        )
    }
}

object DefaultContributingFactors {
    val standard: List<String> = listOf(
        "Work",
        "Health",
        "Relationships",
        "Sleep",
        "Weather",
        "Family",
        "Social",
        "Finances",
        "Exercise",
        "Rest",
        "Creativity",
        "News & Media",
        "Nutrition",
        "Commute",
        "Nature",
        "Solitude"
    )
}

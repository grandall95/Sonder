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

enum class AssessmentType(val maxScore: Int) {
    PHQ9(27),
    GAD7(21);

    val label: String
        get() = com.example.data.assessments.Assessments.labelFor(this)

    val fullName: String
        get() = com.example.data.assessments.Assessments.fullNameFor(this)

    companion object {
        fun fromName(raw: String): AssessmentType =
            entries.firstOrNull { it.name == raw } ?: PHQ9
    }
}

enum class AiEngineMode(val label: String, private val rawDescription: String) {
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
        ""
    );

    val description: String
        get() = if (this == OFF) {
            com.example.data.assessments.Assessments.aiOffDescription()
        } else {
            rawDescription
        }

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

object PersonalizationFormatter {
    const val MAX_USER_NAME_LENGTH = 32
    private val whitespaceRegex = Regex("\\s+")

    fun sanitizeUserName(raw: String?): String =
        raw?.trim()
            ?.replace(whitespaceRegex, " ")
            ?.take(MAX_USER_NAME_LENGTH)
            .orEmpty()

    fun formatGreeting(baseGreeting: String, userName: String?): String {
        val clean = sanitizeUserName(userName)
        return if (clean.isBlank()) "$baseGreeting." else "$baseGreeting, $clean."
    }

    fun formatInsightsSubtitle(userName: String?): String =
        com.example.data.assessments.Assessments.insightsSubtitle(userName)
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
    val apiKeyLinkLabel: String = "",
    val termsOfUseUrl: String = "",
    val privacyPolicyUrl: String = ""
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
        apiKeyLinkLabel = "Create a Gemini API Key on Google AI Studio",
        termsOfUseUrl = "https://aistudio.google.com/docs/terms",
        privacyPolicyUrl = "https://policies.google.com/privacy"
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
        apiKeyLinkLabel = "Create an OpenAI API Key on OpenAI Platform",
        termsOfUseUrl = "https://openai.com/policies/terms-of-use/",
        privacyPolicyUrl = "https://openai.com/policies/privacy-policy/"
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
        apiKeyLinkLabel = "Create a Grok API Key on xAI Console",
        termsOfUseUrl = "https://spacexsi.com/legal/terms-of-service",
        privacyPolicyUrl = "https://spacexsi.com/legal/privacy-policy"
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
        apiKeyLinkLabel = "Create a Groq API Key on Groq Console",
        termsOfUseUrl = "https://groq.com/terms-of-use",
        privacyPolicyUrl = "https://groq.com/privacy-policy"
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
        apiKeyLinkLabel = "Create an OpenRouter API Key",
        termsOfUseUrl = "https://openrouter.ai/terms",
        privacyPolicyUrl = "https://openrouter.ai/privacy"
    ),
    OPENAI_COMPATIBLE(
        displayName = "OpenAI-Compatible",
        shortName = "Compatible",
        defaultBaseUrl = "",
        presetModels = listOf("llama-3.3-70b-versatile", "deepseek-chat", "qwen-2.5-72b-instruct"),
        requiresCustomBaseUrl = true,
        keyHint = "API key (optional for some endpoints)"
    );

    val hasLegalLinks: Boolean
        get() = termsOfUseUrl.isNotBlank() || privacyPolicyUrl.isNotBlank()

    companion object {
        fun fromName(raw: String): CustomAiProvider =
            entries.firstOrNull { it.name == raw } ?: GEMINI
    }
}

enum class AiThinkingLevel(val label: String, val apiValue: String?) {
    DEFAULT("Default", null),
    OFF("Off", "off"),
    LOW("Low", "low"),
    MEDIUM("Medium", "medium"),
    HIGH("High", "high");

    companion object {
        fun fromName(raw: String?): AiThinkingLevel =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

data class ProviderTuningCapabilities(
    val supportsCustomPrompt: Boolean = true,
    val supportsTemperature: Boolean = true,
    val minTemperature: Float = 0f,
    val maxTemperature: Float = 2f,
    val supportsTopP: Boolean = true,
    val supportsMaxOutputTokens: Boolean = true,
    val supportsThinkingToggle: Boolean = false,
    val supportedThinkingLevels: List<AiThinkingLevel> = emptyList()
) {
    val supportsThinking: Boolean
        get() = supportsThinkingToggle || supportedThinkingLevels.isNotEmpty()
}

data class CustomProviderTuning(
    val customSystemPrompt: String = "",
    val overrideSafetyFooter: Boolean = false,
    val temperature: Float? = null,
    val topP: Float? = null,
    val maxOutputTokens: Int? = null,
    val thinkingEnabled: Boolean? = null,
    val thinkingLevel: AiThinkingLevel = AiThinkingLevel.DEFAULT
) {
    val activeOverrideCount: Int
        get() = (if (customSystemPrompt.isNotBlank()) 1 else 0) +
            (if (overrideSafetyFooter && customSystemPrompt.isNotBlank()) 1 else 0) +
            (if (temperature != null) 1 else 0) +
            (if (topP != null) 1 else 0) +
            (if (maxOutputTokens != null) 1 else 0) +
            (if (thinkingEnabled != null) 1 else 0) +
            (if (thinkingLevel != AiThinkingLevel.DEFAULT) 1 else 0)

    val isDefault: Boolean
        get() = activeOverrideCount == 0
}

val CustomAiProvider.tuningCapabilities: ProviderTuningCapabilities
    get() = when (this) {
        CustomAiProvider.GEMINI -> ProviderTuningCapabilities(
            supportsCustomPrompt = true,
            supportsTemperature = true,
            minTemperature = 0f,
            maxTemperature = 2f,
            supportsTopP = true,
            supportsMaxOutputTokens = true,
            supportsThinkingToggle = true,
            supportedThinkingLevels = listOf(
                AiThinkingLevel.DEFAULT,
                AiThinkingLevel.OFF,
                AiThinkingLevel.LOW,
                AiThinkingLevel.MEDIUM,
                AiThinkingLevel.HIGH
            )
        )
        CustomAiProvider.OPENAI -> ProviderTuningCapabilities(
            supportsCustomPrompt = true,
            supportsTemperature = true,
            minTemperature = 0f,
            maxTemperature = 2f,
            supportsTopP = true,
            supportsMaxOutputTokens = true,
            supportsThinkingToggle = false,
            supportedThinkingLevels = listOf(
                AiThinkingLevel.DEFAULT,
                AiThinkingLevel.LOW,
                AiThinkingLevel.MEDIUM,
                AiThinkingLevel.HIGH
            )
        )
        CustomAiProvider.GROK -> ProviderTuningCapabilities(
            supportsCustomPrompt = true,
            supportsTemperature = true,
            minTemperature = 0f,
            maxTemperature = 2f,
            supportsTopP = true,
            supportsMaxOutputTokens = true,
            supportsThinkingToggle = false,
            supportedThinkingLevels = listOf(
                AiThinkingLevel.DEFAULT,
                AiThinkingLevel.LOW,
                AiThinkingLevel.HIGH
            )
        )
        CustomAiProvider.GROQ -> ProviderTuningCapabilities(
            supportsCustomPrompt = true,
            supportsTemperature = true,
            minTemperature = 0f,
            maxTemperature = 2f,
            supportsTopP = true,
            supportsMaxOutputTokens = true,
            supportsThinkingToggle = false,
            supportedThinkingLevels = listOf(
                AiThinkingLevel.DEFAULT,
                AiThinkingLevel.LOW,
                AiThinkingLevel.MEDIUM,
                AiThinkingLevel.HIGH
            )
        )
        CustomAiProvider.OPENROUTER -> ProviderTuningCapabilities(
            supportsCustomPrompt = true,
            supportsTemperature = true,
            minTemperature = 0f,
            maxTemperature = 2f,
            supportsTopP = true,
            supportsMaxOutputTokens = true,
            supportsThinkingToggle = true,
            supportedThinkingLevels = listOf(
                AiThinkingLevel.DEFAULT,
                AiThinkingLevel.LOW,
                AiThinkingLevel.MEDIUM,
                AiThinkingLevel.HIGH
            )
        )
        CustomAiProvider.OPENAI_COMPATIBLE -> ProviderTuningCapabilities(
            supportsCustomPrompt = true,
            supportsTemperature = true,
            minTemperature = 0f,
            maxTemperature = 2f,
            supportsTopP = true,
            supportsMaxOutputTokens = true,
            supportsThinkingToggle = false,
            supportedThinkingLevels = emptyList()
        )
    }

data class CustomProviderConfig(
    val provider: CustomAiProvider,
    val modelId: String = provider.presetModels.first(),
    val customBaseUrl: String = "",
    val hasApiKey: Boolean = false,
    val keyPreview: String = "",
    val tuning: CustomProviderTuning = CustomProviderTuning()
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
    val apiKey: String,
    val tuning: CustomProviderTuning = CustomProviderTuning()
)

enum class SettingsSection(val title: String) {
    AI_ENGINE("AI Reflection Engine"),
    PERSONALIZATION("Personalization"),
    CUSTOM_ITEMS("Custom Feelings & Factors"),
    EXPORT_REPORTS("Export Reports"),
    BACKUP_RESTORE("Backup & Restore"),
    APPEARANCE("Appearance & Color Themes"),
    WIDGETS_SHORTCUTS("Widgets & Shortcuts"),
    REMINDERS("Reminders"),
    PRIVACY_SECURITY("Privacy & Security"),
    RESOURCES("Support & Crisis Resources"),
    ABOUT("About")
}

enum class OnboardingStep(val title: String, private val rawSubtitle: String) {
    WELCOME("Welcome to Sonder", "Private, calm, on-device wellness reflection."),
    PERSONALIZATION("Personalization", "Optionally customize your name and AI companion."),
    APPEARANCE("Appearance", "Choose your theme, color palette, and UI style."),
    AI_SETUP("AI Reflection Engine", "Keep AI off or configure Gemini Nano / BYOK."),
    REMINDERS("Reminders", ""),
    AUTO_BACKUPS("Backups & Exports", "Optionally configure local backups and scheduled reports."),
    APP_LOCK("App Lock & Privacy", "Protect your journal with biometrics or a passcode."),
    SUMMARY("All Set", "Review your preferences before starting.");

    val subtitle: String
        get() = if (this == REMINDERS) {
            com.example.data.assessments.Assessments.remindersSectionDescription()
        } else {
            rawSubtitle
        }
}

object AutoSetupValidation {
    fun missingBackupRequirements(
        settings: AutoBackupSettings,
        hasSavedPassphrase: Boolean
    ): List<String> = buildList {
        if (!settings.hasFolderSelected) add("choose a backup folder")
        if (settings.encrypted && !hasSavedPassphrase) add("set a backup passphrase")
    }

    fun isBackupReady(
        settings: AutoBackupSettings,
        hasSavedPassphrase: Boolean
    ): Boolean = missingBackupRequirements(settings, hasSavedPassphrase).isEmpty()

    fun missingExportRequirements(
        settings: AutoExportSettings,
        hasSavedPdfPassphrase: Boolean
    ): List<String> = buildList {
        if (!settings.hasFolderSelected) add("choose a destination folder")
        if (settings.isPdfProtectionActive && !hasSavedPdfPassphrase) add("set a PDF passphrase")
    }

    fun isExportReady(
        settings: AutoExportSettings,
        hasSavedPdfPassphrase: Boolean
    ): Boolean = missingExportRequirements(settings, hasSavedPdfPassphrase).isEmpty()
}

object OnboardingEligibility {
    fun shouldAutoShow(
        onboardingCompleted: Boolean,
        lastSeenReleaseNotesVersionCode: Int,
        totalExistingRecords: Int
    ): Boolean = !onboardingCompleted &&
        lastSeenReleaseNotesVersionCode == 0 &&
        totalExistingRecords == 0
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
    val retentionCount: Int = 7,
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
    val retentionMode: AutoBackupRetentionMode = AutoBackupRetentionMode.KEEP_ALL,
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

enum class HolidayThemeId(
    val displayName: String,
    val shortGreeting: String,
    val swatchHex: Long
) {
    NEW_YEARS("New Year's", "New Year's", 0xFF394A78),
    VALENTINES("Valentine's Day", "Valentine's", 0xFFA64A67),
    ST_PATRICKS("St. Patrick's Day", "St. Patrick's", 0xFF2D6E4E),
    EASTER("Easter", "Easter", 0xFF7B6399),
    FOURTH_OF_JULY("4th of July", "4th of July", 0xFF2A4B7C),
    HALLOWEEN("Halloween", "Halloween", 0xFFB85B25),
    THANKSGIVING("Thanksgiving", "Thanksgiving", 0xFFA35732),
    CHRISTMAS("Christmas", "Christmas", 0xFF265C43);

    companion object {
        fun fromNameOrNull(raw: String?): HolidayThemeId? =
            raw?.takeIf { it.isNotBlank() }?.let { name -> entries.firstOrNull { it.name == name } }
    }
}

enum class AppUiStyle(
    val label: String,
    val subtitle: String,
    val minSdkVersion: Int = 26,
    val requiredAndroidVersionLabel: String? = null
) {
    MATERIAL_3("Material 3", "Calm default Material You surfaces & motion"),
    ONE_UI("OneUI", "Squircle cards, flat tonal layers & thumb-friendly headers"),
    FROSTED_GLASS(
        "Frosted Glass",
        "Translucent tinted surfaces with soft blur",
        minSdkVersion = 31,
        requiredAndroidVersionLabel = "Android 12"
    ),
    LIQUID_GLASS(
        "Liquid Glass",
        "Fluid glass with specular rim & edge refraction",
        minSdkVersion = 33,
        requiredAndroidVersionLabel = "Android 13"
    );

    val isGlassStyle: Boolean
        get() = this == FROSTED_GLASS || this == LIQUID_GLASS

    fun isSupportedOn(sdkInt: Int): Boolean = sdkInt >= minSdkVersion

    fun resolveSupported(sdkInt: Int): AppUiStyle =
        if (isSupportedOn(sdkInt)) this else MATERIAL_3

    fun unavailableReason(sdkInt: Int): String? =
        if (!isSupportedOn(sdkInt) && requiredAndroidVersionLabel != null) {
            "Requires $requiredAndroidVersionLabel or higher"
        } else {
            null
        }

    companion object {
        fun fromName(raw: String?): AppUiStyle =
            entries.firstOrNull { it.name == raw } ?: MATERIAL_3

        fun fromNameSupported(raw: String?, sdkInt: Int): AppUiStyle =
            fromName(raw).resolveSupported(sdkInt)
    }
}

data class GlassStyleConfig(
    val transparency: Float = 0.72f,
    val blurIntensity: Float = 0.65f,
    val refractionStrength: Float = 0.50f,
    val specularHighlight: Float = 0.60f,
    val tintStrength: Float = 0.45f
) {
    fun clamped(): GlassStyleConfig = copy(
        transparency = transparency.coerceIn(MIN_TRANSPARENCY, MAX_TRANSPARENCY),
        blurIntensity = blurIntensity.coerceIn(MIN_BLUR, MAX_BLUR),
        refractionStrength = refractionStrength.coerceIn(0f, 1f),
        specularHighlight = specularHighlight.coerceIn(0f, 1f),
        tintStrength = tintStrength.coerceIn(0f, 1f)
    )

    companion object {
        const val MIN_TRANSPARENCY = 0.10f
        const val MAX_TRANSPARENCY = 0.95f
        const val MIN_BLUR = 0.0f
        const val MAX_BLUR = 1.00f

        fun defaultFor(style: AppUiStyle): GlassStyleConfig = when (style) {
            AppUiStyle.LIQUID_GLASS -> GlassStyleConfig(
                transparency = 0.22f,
                blurIntensity = 0.22f,
                refractionStrength = 0.78f,
                specularHighlight = 0.88f,
                tintStrength = 0.32f
            )
            AppUiStyle.FROSTED_GLASS -> GlassStyleConfig(
                transparency = 0.48f,
                blurIntensity = 0.78f,
                refractionStrength = 0.0f,
                specularHighlight = 0.68f,
                tintStrength = 0.42f
            )
            else -> GlassStyleConfig()
        }
    }
}

enum class UpdateChannel(val label: String) {
    PLAY_STORE("Google Play"),
    GITHUB("GitHub Releases")
}

data class AppUpdateInfo(
    val versionName: String,
    val versionCode: Int? = null,
    val tagName: String = "",
    val releaseTitle: String = "",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val assetFileName: String = "",
    val assetSizeBytes: Long = 0L,
    val sha256Hex: String? = null,
    val isPreRelease: Boolean = false,
    val htmlUrl: String = "https://github.com/grandall95/Sonder/releases",
    val playPriority: Int = 0,
    val playStalenessDays: Int = 0,
    val channel: UpdateChannel = UpdateChannel.GITHUB
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(val checkedAtMillis: Long, val channel: UpdateChannel) : AppUpdateUiState
    data class UpdateAvailable(val info: AppUpdateInfo) : AppUpdateUiState
    data class Downloading(
        val info: AppUpdateInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateUiState
    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val localApkPath: String? = null,
        val sha256Verified: Boolean = false,
        val isPlayFlexibleDownloaded: Boolean = false
    ) : AppUpdateUiState
    data class Error(val message: String, val channel: UpdateChannel) : AppUpdateUiState
}

sealed interface UpdateDownloadResult {
    data class Success(
        val localFilePath: String,
        val sha256Verified: Boolean,
        val computedSha256: String
    ) : UpdateDownloadResult
    data class Failure(val message: String) : UpdateDownloadResult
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

enum class ExportContentType {
    JOURNAL_AND_MOODS,
    SCREENINGS_ONLY;

    val label: String
        get() = com.example.data.assessments.Assessments.exportTypeLabel(this)

    val reportTypeSlug: String
        get() = com.example.data.assessments.Assessments.exportTypeReportSlug(this)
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
 * Computes the 14-day prior reflection range for a stored record.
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
    val isCustom: Boolean = false,
    val customItemId: String? = null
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
    val updatedAtMillis: Long,
    val aiSummaryPromptUsed: String? = null,
    val aiSummarySentData: String? = null,
    val aiSummaryEngineSource: String? = null,
    val aiSummaryModelLabel: String? = null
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
    val createdAtMillis: Long,
    val promptUsed: String? = null,
    val sentContextData: String? = null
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
    val customModelLabel: String? = null,
    val promptUsed: String? = null,
    val sentContextData: String? = null
)

enum class NotificationScheduleMode(val label: String) {
    DAILY("Daily"),
    CUSTOM_DAYS("Custom Days"),
    EVERY_N_DAYS("Every N Days");

    companion object {
        fun fromName(raw: String?): NotificationScheduleMode =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

data class DayTimeSlot(
    val hour: Int,
    val minute: Int
) {
    val safeHour: Int get() = hour.coerceIn(0, 23)
    val safeMinute: Int get() = minute.coerceIn(0, 59)

    fun toLocalTime(): LocalTime = LocalTime.of(safeHour, safeMinute)

    fun formatted(): String {
        val amPm = if (safeHour < 12) "AM" else "PM"
        val h12 = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", h12, safeMinute, amPm)
    }
}

data class NotificationScheduleConfig(
    val mode: NotificationScheduleMode = NotificationScheduleMode.DAILY,
    /** ISO DayOfWeek values: 1 = Monday .. 7 = Sunday. */
    val enabledDaysOfWeek: Set<Int> = ALL_DAYS_OF_WEEK,
    /** Optional per-day time overrides keyed by ISO DayOfWeek value (1..7). */
    val perDayTimes: Map<Int, DayTimeSlot> = emptyMap(),
    val intervalDays: Int = 1,
    val startDateIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
) {
    val normalizedDays: Set<Int>
        get() = enabledDaysOfWeek.filter { it in 1..7 }.toSet().ifEmpty { ALL_DAYS_OF_WEEK }

    val safeIntervalDays: Int
        get() = intervalDays.coerceIn(1, 365)

    fun parsedStartDate(): LocalDate =
        runCatching { LocalDate.parse(startDateIso) }.getOrElse { LocalDate.now() }

    fun timeForDay(isoDayOfWeek: Int, baseHour: Int, baseMinute: Int): DayTimeSlot {
        val override = perDayTimes[isoDayOfWeek]
        return if (override != null) {
            DayTimeSlot(override.safeHour, override.safeMinute)
        } else {
            DayTimeSlot(baseHour.coerceIn(0, 23), baseMinute.coerceIn(0, 59))
        }
    }

    /**
     * Computes the exact next occurrence strictly after [now].
     */
    fun computeNextOccurrence(
        baseHour: Int,
        baseMinute: Int,
        now: LocalDateTime = LocalDateTime.now()
    ): LocalDateTime {
        val fallbackTime = LocalTime.of(baseHour.coerceIn(0, 23), baseMinute.coerceIn(0, 59))
        return when (mode) {
            NotificationScheduleMode.DAILY -> {
                val todayCandidate = LocalDateTime.of(now.toLocalDate(), fallbackTime)
                if (todayCandidate.isAfter(now)) todayCandidate else todayCandidate.plusDays(1)
            }
            NotificationScheduleMode.CUSTOM_DAYS -> {
                val days = normalizedDays
                for (offset in 0..7) {
                    val date = now.toLocalDate().plusDays(offset.toLong())
                    val dow = date.dayOfWeek.value
                    if (dow in days) {
                        val slot = timeForDay(dow, baseHour, baseMinute)
                        val candidate = LocalDateTime.of(date, slot.toLocalTime())
                        if (candidate.isAfter(now)) return candidate
                    }
                }
                val fallbackDate = now.toLocalDate().plusDays(1)
                LocalDateTime.of(fallbackDate, timeForDay(fallbackDate.dayOfWeek.value, baseHour, baseMinute).toLocalTime())
            }
            NotificationScheduleMode.EVERY_N_DAYS -> {
                val anchor = parsedStartDate()
                val step = safeIntervalDays.toLong()
                var candidate = LocalDateTime.of(anchor, fallbackTime)
                if (!candidate.isAfter(now)) {
                    val daysBetween = java.time.temporal.ChronoUnit.DAYS.between(anchor, now.toLocalDate())
                    val jumps = if (daysBetween > 0) daysBetween / step else 0L
                    candidate = LocalDateTime.of(anchor.plusDays(jumps * step), fallbackTime)
                    while (!candidate.isAfter(now)) {
                        candidate = candidate.plusDays(step)
                    }
                }
                candidate
            }
        }
    }

    fun nextOccurrenceMillis(
        baseHour: Int,
        baseMinute: Int,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long = computeNextOccurrence(baseHour, baseMinute, now).atZone(zone).toInstant().toEpochMilli()

    fun summaryLabel(baseHour: Int, baseMinute: Int): String = when (mode) {
        NotificationScheduleMode.DAILY -> "Daily"
        NotificationScheduleMode.CUSTOM_DAYS -> {
            val days = normalizedDays
            val dayLabel = when {
                days == ALL_DAYS_OF_WEEK -> "Every day"
                days == WEEKDAYS -> "Weekdays"
                days == WEEKENDS -> "Weekends"
                else -> days.sorted().joinToString(", ") { shortDayLabel(it) }
            }
            val customCount = perDayTimes.count { it.key in days }
            if (customCount > 0) "$dayLabel · Custom times" else dayLabel
        }
        NotificationScheduleMode.EVERY_N_DAYS -> {
            val n = safeIntervalDays
            if (n == 1) "Daily" else "Every $n days"
        }
    }

    fun formattedNextOccurrence(
        baseHour: Int,
        baseMinute: Int,
        now: LocalDateTime = LocalDateTime.now()
    ): String {
        val next = computeNextOccurrence(baseHour, baseMinute, now)
        val fmt = DateTimeFormatter.ofPattern("EEE, MMM d 'at' h:mm a", Locale.getDefault())
        return next.format(fmt)
    }

    companion object {
        val ALL_DAYS_OF_WEEK: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
        val WEEKDAYS: Set<Int> = setOf(1, 2, 3, 4, 5)
        val WEEKENDS: Set<Int> = setOf(6, 7)

        fun shortDayLabel(isoDayOfWeek: Int): String = when (isoDayOfWeek) {
            1 -> "Mon"
            2 -> "Tue"
            3 -> "Wed"
            4 -> "Thu"
            5 -> "Fri"
            6 -> "Sat"
            7 -> "Sun"
            else -> ""
        }

        fun tinyDayLabel(isoDayOfWeek: Int): String = when (isoDayOfWeek) {
            1 -> "M"
            2 -> "T"
            3 -> "W"
            4 -> "T"
            5 -> "F"
            6 -> "S"
            7 -> "S"
            else -> ""
        }
    }
}

enum class ReminderCategory(val slug: String) {
    TEMP_CHECK("temp"),
    EVENING("evening"),
    SCREENING("screening");

    val label: String
        get() = com.example.data.assessments.Assessments.reminderCategoryLabel(this)

    companion object {
        fun fromName(raw: String?): ReminderCategory =
            entries.firstOrNull { it.name == raw } ?: TEMP_CHECK
    }
}

enum class BuiltInNotificationSound(
    val displayName: String,
    val description: String,
    val rawResName: String
) {
    MORNING_DEW("Morning Dew", "Bright rising octave bell", "notif_morning_dew"),
    WARM_CHIME("Warm Chime", "Warm mellow descending chime", "notif_warm_chime"),
    WOODEN_BLOCK("Wooden Block", "Crisp double marimba tap", "notif_wooden_block"),
    TIBETAN_BOWL("Tibetan Bowl", "Deep resonant harmonic ring", "notif_tibetan_bowl"),
    GENTLE_BREEZE("Gentle Breeze", "Light rising chime swell", "notif_gentle_breeze"),
    PAPER_LANTERN("Paper Lantern", "Delicate soft plucked interval", "notif_paper_lantern"),
    QUIET_STREAM("Quiet Stream", "Gentle flowing rising ripple", "notif_quiet_stream"),
    SUNBEAM("Sunbeam", "Warm three-note uplifting chime", "notif_sunbeam"),
    SOFT_PULSE("Soft Pulse", "Quick clean mid-tone pulse", "notif_soft_pulse"),
    TWILIGHT_BELL("Twilight Bell", "Slow resonant evening swell", "notif_twilight_bell");

    companion object {
        fun fromNameOrNull(raw: String?): BuiltInNotificationSound? =
            raw?.takeIf { it.isNotBlank() }?.let { n -> entries.firstOrNull { it.name == n } }
    }
}

enum class NotificationSoundType {
    SYSTEM_DEFAULT,
    BUILT_IN,
    CUSTOM_FILE;

    companion object {
        fun fromName(raw: String?): NotificationSoundType =
            entries.firstOrNull { it.name == raw } ?: SYSTEM_DEFAULT
    }
}

data class NotificationSoundSelection(
    val type: NotificationSoundType = NotificationSoundType.SYSTEM_DEFAULT,
    val builtInSound: BuiltInNotificationSound? = null,
    val customFileName: String = "",
    val customDisplayName: String = ""
) {
    val displayLabel: String
        get() = when (type) {
            NotificationSoundType.SYSTEM_DEFAULT -> "System Default"
            NotificationSoundType.BUILT_IN -> builtInSound?.displayName ?: "System Default"
            NotificationSoundType.CUSTOM_FILE -> customDisplayName.ifBlank { "Custom Sound" }
        }

    val channelSlug: String
        get() = when (type) {
            NotificationSoundType.SYSTEM_DEFAULT -> "sys_default"
            NotificationSoundType.BUILT_IN -> builtInSound?.rawResName ?: "sys_default"
            NotificationSoundType.CUSTOM_FILE -> {
                val safe = customFileName.replace(Regex("[^a-zA-Z0-9_]"), "_").take(28)
                if (safe.isBlank()) "sys_default" else "custom_$safe"
            }
        }

    companion object {
        val SystemDefault = NotificationSoundSelection(type = NotificationSoundType.SYSTEM_DEFAULT)

        fun builtIn(sound: BuiltInNotificationSound) = NotificationSoundSelection(
            type = NotificationSoundType.BUILT_IN,
            builtInSound = sound
        )

        fun custom(fileName: String, displayName: String) = NotificationSoundSelection(
            type = NotificationSoundType.CUSTOM_FILE,
            customFileName = fileName,
            customDisplayName = displayName
        )
    }
}

data class NotificationSoundSettings(
    val defaultSound: NotificationSoundSelection = NotificationSoundSelection.SystemDefault,
    val tempCheckSoundOverride: NotificationSoundSelection? = null,
    val eveningSoundOverride: NotificationSoundSelection? = null,
    val screeningSoundOverride: NotificationSoundSelection? = null
) {
    fun soundFor(category: ReminderCategory): NotificationSoundSelection = when (category) {
        ReminderCategory.TEMP_CHECK -> tempCheckSoundOverride ?: defaultSound
        ReminderCategory.EVENING -> eveningSoundOverride ?: defaultSound
        ReminderCategory.SCREENING -> screeningSoundOverride ?: defaultSound
    }

    fun overrideFor(category: ReminderCategory): NotificationSoundSelection? = when (category) {
        ReminderCategory.TEMP_CHECK -> tempCheckSoundOverride
        ReminderCategory.EVENING -> eveningSoundOverride
        ReminderCategory.SCREENING -> screeningSoundOverride
    }

    fun withOverride(
        category: ReminderCategory,
        override: NotificationSoundSelection?
    ): NotificationSoundSettings = when (category) {
        ReminderCategory.TEMP_CHECK -> copy(tempCheckSoundOverride = override)
        ReminderCategory.EVENING -> copy(eveningSoundOverride = override)
        ReminderCategory.SCREENING -> copy(screeningSoundOverride = override)
    }
}

data class TemperatureReminderItem(
    val id: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val label: String = "",
    val schedule: NotificationScheduleConfig = NotificationScheduleConfig()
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
    val enabled: Boolean = false,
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
    val uiStyle: AppUiStyle = AppUiStyle.MATERIAL_3,
    val glassStyleConfig: GlassStyleConfig = GlassStyleConfig(),
    val holidayThemesAutoEnabled: Boolean = true,
    val holidayThemeOverride: HolidayThemeId? = null,
    val amoledTrueBlackEnabled: Boolean = false,
    val amoledOverrideEnabled: Boolean = false,
    val includePreReleaseUpdates: Boolean = false,
    val lastUpdateCheckAtMillis: Long = 0L,
    val aiEngineMode: AiEngineMode = AiEngineMode.OFF,
    val lastActiveAiEngineMode: AiEngineMode = AiEngineMode.AUTO_ON_DEVICE_FIRST,
    val aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
    val userName: String = "",
    val shareNameWithAi: Boolean = true,
    val aiEmojiRepliesEnabled: Boolean = true,
    val activeCustomProvider: CustomAiProvider = CustomAiProvider.GEMINI,
    val customProviders: Map<CustomAiProvider, CustomProviderConfig> = defaultCustomProviders(),
    val appLockMethod: AppLockMethod = AppLockMethod.NONE,
    val hasAppPinConfigured: Boolean = false,
    val hideContentInRecents: Boolean = true,
    val tempReminders: List<TemperatureReminderItem> = defaultTempReminders(),
    val eveningReminderEnabled: Boolean = false,
    val eveningReminderHour: Int = 20,
    val eveningReminderMinute: Int = 30,
    val eveningReminderSchedule: NotificationScheduleConfig = NotificationScheduleConfig(),
    val screeningReminder: ScreeningReminderSchedule = ScreeningReminderSchedule(),
    val notificationSoundSettings: NotificationSoundSettings = NotificationSoundSettings(),
    val hasSavedBackupPassphrase: Boolean = false,
    val autoBackupSettings: AutoBackupSettings = AutoBackupSettings(),
    val hasSavedPdfPassphrase: Boolean = false,
    val journalAutoExportSettings: AutoExportSettings = AutoExportSettings(),
    val screeningsAutoExportSettings: AutoExportSettings = AutoExportSettings(),
    val lastSeenReleaseNotesVersionCode: Int = 0,
    val onboardingCompleted: Boolean = false,
    val notificationPermissionRequested: Boolean = false
) {
    fun autoExportSettingsFor(contentType: ExportContentType): AutoExportSettings = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> journalAutoExportSettings
        ExportContentType.SCREENINGS_ONLY -> screeningsAutoExportSettings
    }

    val hasAnyByokKey: Boolean
        get() = customProviders.values.any { it.hasApiKey }
    val resolvedAiName: String
        get() = AiModelLabelFormatter.sanitizeAiName(aiAssistantName)
    val resolvedUserName: String
        get() = PersonalizationFormatter.sanitizeUserName(userName)
    val hasUserName: Boolean
        get() = resolvedUserName.isNotBlank()
    val effectiveAiUserName: String
        get() = if (shareNameWithAi) resolvedUserName else ""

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
            com.example.data.assessments.Assessments.activeReminderCountAdjustment(screeningReminder.enabled)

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

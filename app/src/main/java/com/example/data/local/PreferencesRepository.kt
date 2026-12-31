package com.example.data.local

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiEngineMode
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AiThinkingLevel
import com.example.data.model.AppLockMethod
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUiStyle
import com.example.data.model.AutoBackupFrequency
import com.example.data.model.AutoBackupRetentionMode
import com.example.data.model.AutoBackupSettings
import com.example.data.model.AutoExportFrequency
import com.example.data.model.AutoExportSettings
import com.example.data.model.BuiltInNotificationSound
import com.example.data.model.ColorPaletteTheme
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomProviderConfig
import com.example.data.model.CustomProviderTuning
import com.example.data.model.DayTimeSlot
import com.example.data.model.ExportContentType
import com.example.data.model.ExportFormat
import com.example.data.model.ExportPresetRange
import com.example.data.model.GlassStyleConfig
import com.example.data.model.HolidayThemeId
import com.example.data.model.NotificationScheduleConfig
import com.example.data.model.NotificationScheduleMode
import com.example.data.model.NotificationSoundSelection
import com.example.data.model.NotificationSoundSettings
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.NotificationSoundType
import com.example.data.model.OfflineMemoryState
import com.example.data.model.ReminderCategory
import com.example.data.model.ResolvedCustomModelRequest
import com.example.data.model.ScreeningReminderFrequency
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.TemperatureReminderItem
import com.example.data.model.UserPreferences
import com.example.data.security.KeyCryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Context.sonderDataStore by preferencesDataStore(name = "sonder_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val AI_ENGINE_MODE = stringPreferencesKey("ai_engine_mode")
        val LAST_ACTIVE_AI_ENGINE_MODE = stringPreferencesKey("last_active_ai_engine_mode")
        val AI_ASSISTANT_NAME = stringPreferencesKey("ai_assistant_name")
        val ACTIVE_CUSTOM_PROVIDER = stringPreferencesKey("active_custom_provider")
        val APP_LOCK_METHOD = stringPreferencesKey("app_lock_method")
        val HIDE_CONTENT_IN_RECENTS = booleanPreferencesKey("hide_content_in_recents")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        // Legacy single temperature reminder keys (preserved for automatic migration)
        val TEMP_REMINDER_ENABLED = booleanPreferencesKey("temp_reminder_enabled")
        val TEMP_REMINDER_HOUR = intPreferencesKey("temp_reminder_hour")
        val TEMP_REMINDER_MINUTE = intPreferencesKey("temp_reminder_minute")
        // v0.0.5 Multiple temperature reminders JSON
        val TEMP_REMINDERS_JSON = stringPreferencesKey("temp_reminders_json")
        val EVENING_REMINDER_ENABLED = booleanPreferencesKey("evening_reminder_enabled")
        val EVENING_REMINDER_HOUR = intPreferencesKey("evening_reminder_hour")
        val EVENING_REMINDER_MINUTE = intPreferencesKey("evening_reminder_minute")
        // Legacy biweekly key + v0.0.5 combined PHQ-9 & GAD-7 custom schedule keys
        val BIWEEKLY_REMINDER_ENABLED = booleanPreferencesKey("biweekly_reminder_enabled")
        val SCREENING_REMINDER_ENABLED = booleanPreferencesKey("screening_reminder_enabled")
        val SCREENING_REMINDER_HOUR = intPreferencesKey("screening_reminder_hour")
        val SCREENING_REMINDER_MINUTE = intPreferencesKey("screening_reminder_minute")
        val SCREENING_REMINDER_START_DATE = stringPreferencesKey("screening_reminder_start_date")
        val SCREENING_REMINDER_FREQUENCY = stringPreferencesKey("screening_reminder_frequency")
        val SCREENING_REMINDER_CUSTOM_INTERVAL = intPreferencesKey("screening_reminder_custom_interval")

        val USED_PROMPT_IDS = stringPreferencesKey("used_prompt_ids")
        val USED_ADVICE_IDS = stringPreferencesKey("used_advice_ids")
        val USED_FOCUS_NAMES = stringPreferencesKey("used_focus_names")

        // v0.0.6 Saved Backup Passphrase & Automated Backups
        val BACKUP_PASSPHRASE_ENC = stringPreferencesKey("backup_passphrase_enc")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val AUTO_BACKUP_CUSTOM_INTERVAL_DAYS = intPreferencesKey("auto_backup_custom_interval_days")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val AUTO_BACKUP_FOLDER_NAME = stringPreferencesKey("auto_backup_folder_name")
        val AUTO_BACKUP_ENCRYPTED = booleanPreferencesKey("auto_backup_encrypted")
        val AUTO_BACKUP_INCLUDE_API_KEYS = booleanPreferencesKey("auto_backup_include_api_keys")
        val AUTO_BACKUP_RETENTION_MODE = stringPreferencesKey("auto_backup_retention_mode")
        val AUTO_BACKUP_RETENTION_COUNT = intPreferencesKey("auto_backup_retention_count")
        val AUTO_BACKUP_NOTIFY = booleanPreferencesKey("auto_backup_notify")
        val AUTO_BACKUP_LAST_RUN_AT = longPreferencesKey("auto_backup_last_run_at")
        val AUTO_BACKUP_LAST_RUN_SUCCESS = booleanPreferencesKey("auto_backup_last_run_success")
        val AUTO_BACKUP_LAST_RUN_MESSAGE = stringPreferencesKey("auto_backup_last_run_message")

        // v0.0.7 One-time first-launch Release Notes tracking
        val LAST_SEEN_RELEASE_NOTES_VERSION_CODE = intPreferencesKey("last_seen_release_notes_version_code")

        // v0.0.8 Dedicated Saved PDF Passphrase & Independent Automated Report Exports
        val PDF_PASSPHRASE_ENC = stringPreferencesKey("pdf_passphrase_enc")

        fun autoExportPrefix(contentType: ExportContentType): String = when (contentType) {
            ExportContentType.JOURNAL_AND_MOODS -> "auto_export_journal"
            ExportContentType.SCREENINGS_ONLY -> "auto_export_screenings"
        }

        fun autoExportEnabled(type: ExportContentType) = booleanPreferencesKey("${autoExportPrefix(type)}_enabled")
        fun autoExportFrequency(type: ExportContentType) = stringPreferencesKey("${autoExportPrefix(type)}_frequency")
        fun autoExportCustomDays(type: ExportContentType) = intPreferencesKey("${autoExportPrefix(type)}_custom_days")
        fun autoExportWindowPreset(type: ExportContentType) = stringPreferencesKey("${autoExportPrefix(type)}_window_preset")
        fun autoExportFormat(type: ExportContentType) = stringPreferencesKey("${autoExportPrefix(type)}_format")
        fun autoExportPasswordProtect(type: ExportContentType) = booleanPreferencesKey("${autoExportPrefix(type)}_password_protect")
        fun autoExportFolderUri(type: ExportContentType) = stringPreferencesKey("${autoExportPrefix(type)}_folder_uri")
        fun autoExportFolderName(type: ExportContentType) = stringPreferencesKey("${autoExportPrefix(type)}_folder_name")
        fun autoExportRetentionMode(type: ExportContentType) = stringPreferencesKey("${autoExportPrefix(type)}_retention_mode")
        fun autoExportRetentionCount(type: ExportContentType) = intPreferencesKey("${autoExportPrefix(type)}_retention_count")
        fun autoExportNotify(type: ExportContentType) = booleanPreferencesKey("${autoExportPrefix(type)}_notify")
        fun autoExportLastRunAt(type: ExportContentType) = longPreferencesKey("${autoExportPrefix(type)}_last_run_at")
        fun autoExportLastRunSuccess(type: ExportContentType) = booleanPreferencesKey("${autoExportPrefix(type)}_last_run_success")
        fun autoExportLastRunMessage(type: ExportContentType) = stringPreferencesKey("${autoExportPrefix(type)}_last_run_message")

        fun providerKeyEnc(provider: CustomAiProvider) =
            stringPreferencesKey("byok_key_enc_${provider.name.lowercase()}")

        fun providerKeyPreview(provider: CustomAiProvider) =
            stringPreferencesKey("byok_key_preview_${provider.name.lowercase()}")

        fun providerModel(provider: CustomAiProvider) =
            stringPreferencesKey("byok_model_${provider.name.lowercase()}")

        fun providerBaseUrl(provider: CustomAiProvider) =
            stringPreferencesKey("byok_url_${provider.name.lowercase()}")

        // v0.0.11 Holiday themes, True Black AMOLED, AI Emoji toggle, AI Tuning, Dynamic Schedules & Sounds
        val HOLIDAY_THEMES_AUTO_ENABLED = booleanPreferencesKey("holiday_themes_auto_enabled")
        val HOLIDAY_THEME_OVERRIDE = stringPreferencesKey("holiday_theme_override")
        val AMOLED_TRUE_BLACK_ENABLED = booleanPreferencesKey("amoled_true_black_enabled")
        val AMOLED_OVERRIDE_ENABLED = booleanPreferencesKey("amoled_override_enabled")
        val AI_EMOJI_REPLIES_ENABLED = booleanPreferencesKey("ai_emoji_replies_enabled")
        val EVENING_REMINDER_SCHEDULE_JSON = stringPreferencesKey("evening_reminder_schedule_json")
        val NOTIFICATION_SOUNDS_JSON = stringPreferencesKey("notification_sounds_json")

        // v0.0.12 UI Style, Glass Customization, and Updater Preferences
        val UI_STYLE = stringPreferencesKey("ui_style")
        val GLASS_STYLE_CONFIG_JSON = stringPreferencesKey("glass_style_config_json")
        val INCLUDE_PRE_RELEASE_UPDATES = booleanPreferencesKey("include_pre_release_updates")
        val LAST_UPDATE_CHECK_AT_MILLIS = longPreferencesKey("last_update_check_at_millis")

        // v0.0.16 Personalization Preferences
        val USER_NAME = stringPreferencesKey("user_name")
        val SHARE_NAME_WITH_AI = booleanPreferencesKey("share_name_with_ai")

        // v0.1.0 Onboarding
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val NOTIFICATION_PERMISSION_REQUESTED = booleanPreferencesKey("notification_permission_requested")

        fun providerTuningJson(provider: CustomAiProvider) =
            stringPreferencesKey("byok_tuning_json_${provider.name.lowercase()}")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sonderDataStore.data.map { prefs ->
        val hasPinHash = !prefs[Keys.PIN_HASH].isNullOrBlank()
        val legacyPinEnabled = (prefs[Keys.PIN_ENABLED] ?: false) && hasPinHash
        val resolvedLockMethod = prefs[Keys.APP_LOCK_METHOD]?.let { AppLockMethod.fromName(it) }
            ?: if (legacyPinEnabled) AppLockMethod.APP_PIN else AppLockMethod.NONE

        val customProviders = CustomAiProvider.entries.associateWith { provider ->
            val encKey = prefs[Keys.providerKeyEnc(provider)].orEmpty()
            val preview = prefs[Keys.providerKeyPreview(provider)].orEmpty()
            val savedModel = prefs[Keys.providerModel(provider)]
                ?.takeIf { it.isNotBlank() }
                ?: provider.presetModels.first()
            val savedUrl = prefs[Keys.providerBaseUrl(provider)].orEmpty()
            val tuning = decodeProviderTuning(prefs[Keys.providerTuningJson(provider)])
            CustomProviderConfig(
                provider = provider,
                modelId = savedModel,
                customBaseUrl = savedUrl,
                hasApiKey = encKey.isNotBlank(),
                keyPreview = preview,
                tuning = tuning
            )
        }

        val currentAiMode = AiEngineMode.fromName(
            prefs[Keys.AI_ENGINE_MODE] ?: AiEngineMode.OFF.name
        )
        val savedLastActive = prefs[Keys.LAST_ACTIVE_AI_ENGINE_MODE]
            ?.let { AiEngineMode.fromName(it) }
            ?.takeIf { it != AiEngineMode.OFF }
            ?: currentAiMode.takeIf { it != AiEngineMode.OFF }
            ?: AiEngineMode.AUTO_ON_DEVICE_FIRST

        // Resolve multiple temperature reminders, migrating seamlessly from v0.0.4 single reminder if needed
        val rawTempRemindersJson = prefs[Keys.TEMP_REMINDERS_JSON]
        val resolvedTempReminders = if (rawTempRemindersJson != null) {
            decodeTempReminders(rawTempRemindersJson)
        } else {
            val legacyEnabled = prefs[Keys.TEMP_REMINDER_ENABLED] ?: false
            val legacyHour = prefs[Keys.TEMP_REMINDER_HOUR] ?: 13
            val legacyMinute = prefs[Keys.TEMP_REMINDER_MINUTE] ?: 0
            listOf(
                TemperatureReminderItem(
                    id = "temp_default_midday",
                    hour = legacyHour.coerceIn(0, 23),
                    minute = legacyMinute.coerceIn(0, 59),
                    enabled = legacyEnabled,
                    label = defaultLabelForHour(legacyHour)
                )
            )
        }

        // Resolve combined PHQ-9 & GAD-7 schedule, migrating from legacy biweekly toggle if needed
        val screeningEnabled = prefs[Keys.SCREENING_REMINDER_ENABLED]
            ?: prefs[Keys.BIWEEKLY_REMINDER_ENABLED]
            ?: false
        val screeningStartDate = prefs[Keys.SCREENING_REMINDER_START_DATE]
            ?.takeIf { it.isNotBlank() }
            ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val screeningSchedule = ScreeningReminderSchedule(
            enabled = screeningEnabled,
            hour = (prefs[Keys.SCREENING_REMINDER_HOUR] ?: 10).coerceIn(0, 23),
            minute = (prefs[Keys.SCREENING_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            startDateIso = screeningStartDate,
            frequency = ScreeningReminderFrequency.fromName(
                prefs[Keys.SCREENING_REMINDER_FREQUENCY] ?: ScreeningReminderFrequency.BIWEEKLY.name
            ),
            customIntervalValue = (prefs[Keys.SCREENING_REMINDER_CUSTOM_INTERVAL] ?: 14).coerceIn(1, 365)
        )

        val hasBackupPassphrase = !prefs[Keys.BACKUP_PASSPHRASE_ENC].isNullOrBlank()
        val autoBackupSettings = AutoBackupSettings(
            enabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            frequency = AutoBackupFrequency.fromName(
                prefs[Keys.AUTO_BACKUP_FREQUENCY] ?: AutoBackupFrequency.WEEKLY.name
            ),
            customIntervalDays = (prefs[Keys.AUTO_BACKUP_CUSTOM_INTERVAL_DAYS] ?: 7).coerceIn(1, 365),
            folderUriString = prefs[Keys.AUTO_BACKUP_FOLDER_URI].orEmpty(),
            folderDisplayName = prefs[Keys.AUTO_BACKUP_FOLDER_NAME].orEmpty(),
            encrypted = prefs[Keys.AUTO_BACKUP_ENCRYPTED] ?: true,
            includeApiKeys = prefs[Keys.AUTO_BACKUP_INCLUDE_API_KEYS] ?: false,
            retentionMode = AutoBackupRetentionMode.fromName(
                prefs[Keys.AUTO_BACKUP_RETENTION_MODE] ?: AutoBackupRetentionMode.KEEP_LAST_N.name
            ),
            retentionCount = (prefs[Keys.AUTO_BACKUP_RETENTION_COUNT] ?: 7).coerceIn(1, 100),
            notifyOnCompletion = prefs[Keys.AUTO_BACKUP_NOTIFY] ?: false,
            lastRunAtMillis = prefs[Keys.AUTO_BACKUP_LAST_RUN_AT],
            lastRunSuccess = prefs[Keys.AUTO_BACKUP_LAST_RUN_SUCCESS],
            lastRunMessage = prefs[Keys.AUTO_BACKUP_LAST_RUN_MESSAGE].orEmpty()
        )

        val hasSavedPdfPassphrase = !prefs[Keys.PDF_PASSPHRASE_ENC].isNullOrBlank()
        fun readAutoExportSettings(type: ExportContentType): AutoExportSettings = AutoExportSettings(
            enabled = prefs[Keys.autoExportEnabled(type)] ?: false,
            frequency = AutoExportFrequency.fromName(
                prefs[Keys.autoExportFrequency(type)] ?: AutoExportFrequency.WEEKLY.name
            ),
            customIntervalDays = (prefs[Keys.autoExportCustomDays(type)] ?: 7).coerceIn(1, 365),
            dateWindowPreset = ExportPresetRange.fromName(
                prefs[Keys.autoExportWindowPreset(type)] ?: ExportPresetRange.LAST_7_DAYS.name
            ),
            format = ExportFormat.fromName(
                prefs[Keys.autoExportFormat(type)] ?: ExportFormat.PDF.name
            ),
            passwordProtectPdf = prefs[Keys.autoExportPasswordProtect(type)] ?: false,
            folderUriString = prefs[Keys.autoExportFolderUri(type)].orEmpty(),
            folderDisplayName = prefs[Keys.autoExportFolderName(type)].orEmpty(),
            retentionMode = AutoBackupRetentionMode.fromName(
                prefs[Keys.autoExportRetentionMode(type)] ?: AutoBackupRetentionMode.KEEP_ALL.name
            ),
            retentionCount = (prefs[Keys.autoExportRetentionCount(type)] ?: 5).coerceIn(1, 100),
            notifyOnCompletion = prefs[Keys.autoExportNotify(type)] ?: false,
            lastRunAtMillis = prefs[Keys.autoExportLastRunAt(type)],
            lastRunSuccess = prefs[Keys.autoExportLastRunSuccess(type)],
            lastRunMessage = prefs[Keys.autoExportLastRunMessage(type)].orEmpty()
        )

        val holidayOverride = HolidayThemeId.fromNameOrNull(prefs[Keys.HOLIDAY_THEME_OVERRIDE])
        val eveningSchedule = decodeScheduleConfig(prefs[Keys.EVENING_REMINDER_SCHEDULE_JSON])
        val soundSettings = decodeNotificationSoundSettings(prefs[Keys.NOTIFICATION_SOUNDS_JSON])

        val uiStyle = AppUiStyle.fromNameSupported(prefs[Keys.UI_STYLE], Build.VERSION.SDK_INT)
        val glassStyleConfig = decodeGlassStyleConfig(prefs[Keys.GLASS_STYLE_CONFIG_JSON], uiStyle)

        UserPreferences(
            themeMode = AppThemeMode.fromName(prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name),
            colorPalette = ColorPaletteTheme.fromName(prefs[Keys.COLOR_PALETTE] ?: ColorPaletteTheme.SAGE_CALM.name),
            uiStyle = uiStyle,
            glassStyleConfig = glassStyleConfig,
            holidayThemesAutoEnabled = prefs[Keys.HOLIDAY_THEMES_AUTO_ENABLED] ?: true,
            holidayThemeOverride = holidayOverride,
            amoledTrueBlackEnabled = prefs[Keys.AMOLED_TRUE_BLACK_ENABLED] ?: false,
            amoledOverrideEnabled = prefs[Keys.AMOLED_OVERRIDE_ENABLED] ?: false,
            includePreReleaseUpdates = prefs[Keys.INCLUDE_PRE_RELEASE_UPDATES] ?: false,
            lastUpdateCheckAtMillis = prefs[Keys.LAST_UPDATE_CHECK_AT_MILLIS] ?: 0L,
            aiEngineMode = currentAiMode,
            lastActiveAiEngineMode = savedLastActive,
            aiAssistantName = AiModelLabelFormatter.sanitizeAiName(prefs[Keys.AI_ASSISTANT_NAME]),
            userName = PersonalizationFormatter.sanitizeUserName(prefs[Keys.USER_NAME]),
            shareNameWithAi = prefs[Keys.SHARE_NAME_WITH_AI] ?: true,
            aiEmojiRepliesEnabled = prefs[Keys.AI_EMOJI_REPLIES_ENABLED] ?: true,
            activeCustomProvider = CustomAiProvider.fromName(
                prefs[Keys.ACTIVE_CUSTOM_PROVIDER] ?: CustomAiProvider.GEMINI.name
            ),
            customProviders = customProviders,
            appLockMethod = resolvedLockMethod,
            hasAppPinConfigured = hasPinHash,
            hideContentInRecents = prefs[Keys.HIDE_CONTENT_IN_RECENTS] ?: true,
            tempReminders = resolvedTempReminders,
            eveningReminderEnabled = prefs[Keys.EVENING_REMINDER_ENABLED] ?: false,
            eveningReminderHour = prefs[Keys.EVENING_REMINDER_HOUR] ?: 20,
            eveningReminderMinute = prefs[Keys.EVENING_REMINDER_MINUTE] ?: 30,
            eveningReminderSchedule = eveningSchedule,
            screeningReminder = screeningSchedule,
            notificationSoundSettings = soundSettings,
            hasSavedBackupPassphrase = hasBackupPassphrase,
            autoBackupSettings = autoBackupSettings,
            hasSavedPdfPassphrase = hasSavedPdfPassphrase,
            journalAutoExportSettings = readAutoExportSettings(ExportContentType.JOURNAL_AND_MOODS),
            screeningsAutoExportSettings = readAutoExportSettings(ExportContentType.SCREENINGS_ONLY),
            lastSeenReleaseNotesVersionCode = prefs[Keys.LAST_SEEN_RELEASE_NOTES_VERSION_CODE] ?: 0,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            notificationPermissionRequested = prefs[Keys.NOTIFICATION_PERMISSION_REQUESTED] ?: false
        )
    }

    val offlineMemoryFlow: Flow<OfflineMemoryState> = context.sonderDataStore.data.map { prefs ->
        OfflineMemoryState(
            usedPromptIds = parseCsv(prefs[Keys.USED_PROMPT_IDS]),
            usedAdviceIds = parseCsv(prefs[Keys.USED_ADVICE_IDS]),
            usedFocusNames = parseCsv(prefs[Keys.USED_FOCUS_NAMES])
        )
    }

    suspend fun getOfflineMemory(): OfflineMemoryState = offlineMemoryFlow.first()

    suspend fun recordOfflineUsage(
        promptId: String? = null,
        adviceIds: List<String> = emptyList(),
        focusName: String? = null
    ) {
        context.sonderDataStore.edit { prefs ->
            if (!promptId.isNullOrBlank()) {
                val updated = (parseCsv(prefs[Keys.USED_PROMPT_IDS]).filterNot { it == promptId } + promptId).takeLast(28)
                prefs[Keys.USED_PROMPT_IDS] = updated.joinToString(",")
            }
            if (adviceIds.isNotEmpty()) {
                val existing = parseCsv(prefs[Keys.USED_ADVICE_IDS]).filterNot { it in adviceIds }
                val updated = (existing + adviceIds).takeLast(24)
                prefs[Keys.USED_ADVICE_IDS] = updated.joinToString(",")
            }
            if (!focusName.isNullOrBlank()) {
                val updated = (parseCsv(prefs[Keys.USED_FOCUS_NAMES]).filterNot { it == focusName } + focusName).takeLast(8)
                prefs[Keys.USED_FOCUS_NAMES] = updated.joinToString(",")
            }
        }
    }

    private fun parseCsv(raw: String?): List<String> =
        raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.sonderDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setColorPalette(palette: ColorPaletteTheme) {
        context.sonderDataStore.edit { it[Keys.COLOR_PALETTE] = palette.name }
    }

    suspend fun setUiStyle(style: AppUiStyle) {
        val safeStyle = style.resolveSupported(Build.VERSION.SDK_INT)
        context.sonderDataStore.edit { prefs ->
            val previous = AppUiStyle.fromNameSupported(prefs[Keys.UI_STYLE], Build.VERSION.SDK_INT)
            prefs[Keys.UI_STYLE] = safeStyle.name
            if (safeStyle.isGlassStyle && previous != safeStyle && !prefs.contains(Keys.GLASS_STYLE_CONFIG_JSON)) {
                prefs[Keys.GLASS_STYLE_CONFIG_JSON] = encodeGlassStyleConfig(GlassStyleConfig.defaultFor(safeStyle))
            }
        }
    }

    suspend fun setGlassStyleConfig(config: GlassStyleConfig) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.GLASS_STYLE_CONFIG_JSON] = encodeGlassStyleConfig(config.clamped())
        }
    }

    suspend fun resetGlassStyleConfig(style: AppUiStyle) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.GLASS_STYLE_CONFIG_JSON] = encodeGlassStyleConfig(GlassStyleConfig.defaultFor(style))
        }
    }

    suspend fun setIncludePreReleaseUpdates(enabled: Boolean) {
        context.sonderDataStore.edit { it[Keys.INCLUDE_PRE_RELEASE_UPDATES] = enabled }
    }

    suspend fun setLastUpdateCheckAtMillis(timestampMillis: Long) {
        context.sonderDataStore.edit { it[Keys.LAST_UPDATE_CHECK_AT_MILLIS] = timestampMillis }
    }

    suspend fun setHolidayThemesAutoEnabled(enabled: Boolean) {
        context.sonderDataStore.edit { it[Keys.HOLIDAY_THEMES_AUTO_ENABLED] = enabled }
    }

    suspend fun setHolidayThemeOverride(override: HolidayThemeId?) {
        context.sonderDataStore.edit { prefs ->
            if (override == null) {
                prefs.remove(Keys.HOLIDAY_THEME_OVERRIDE)
            } else {
                prefs[Keys.HOLIDAY_THEME_OVERRIDE] = override.name
            }
        }
    }

    suspend fun setAmoledTrueBlackEnabled(enabled: Boolean) {
        context.sonderDataStore.edit { it[Keys.AMOLED_TRUE_BLACK_ENABLED] = enabled }
    }

    suspend fun setAmoledOverrideEnabled(enabled: Boolean) {
        context.sonderDataStore.edit { it[Keys.AMOLED_OVERRIDE_ENABLED] = enabled }
    }

    suspend fun setAiEmojiRepliesEnabled(enabled: Boolean) {
        context.sonderDataStore.edit { it[Keys.AI_EMOJI_REPLIES_ENABLED] = enabled }
    }

    suspend fun saveNotificationSoundSettings(settings: NotificationSoundSettings) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_SOUNDS_JSON] = encodeNotificationSoundSettings(settings)
        }
    }

    suspend fun setAiEngineMode(mode: AiEngineMode) {
        val safeMode = if (mode in AiEngineMode.selectableEngines) mode else AiEngineMode.OFF
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.AI_ENGINE_MODE] = safeMode.name
            if (safeMode != AiEngineMode.OFF) {
                prefs[Keys.LAST_ACTIVE_AI_ENGINE_MODE] = safeMode.name
            }
        }
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.sonderDataStore.edit { prefs ->
            if (enabled) {
                val restoreMode = prefs[Keys.LAST_ACTIVE_AI_ENGINE_MODE]
                    ?.let { AiEngineMode.fromName(it) }
                    ?.takeIf { it != AiEngineMode.OFF }
                    ?: AiEngineMode.AUTO_ON_DEVICE_FIRST
                prefs[Keys.AI_ENGINE_MODE] = restoreMode.name
            } else {
                val current = prefs[Keys.AI_ENGINE_MODE]?.let { AiEngineMode.fromName(it) }
                if (current != null && current != AiEngineMode.OFF) {
                    prefs[Keys.LAST_ACTIVE_AI_ENGINE_MODE] = current.name
                }
                prefs[Keys.AI_ENGINE_MODE] = AiEngineMode.OFF.name
            }
        }
    }

    suspend fun setAiAssistantName(name: String) {
        val sanitized = AiModelLabelFormatter.sanitizeAiName(name)
        context.sonderDataStore.edit { it[Keys.AI_ASSISTANT_NAME] = sanitized }
    }

    suspend fun setUserName(name: String) {
        val sanitized = PersonalizationFormatter.sanitizeUserName(name)
        context.sonderDataStore.edit { prefs ->
            if (sanitized.isBlank()) {
                prefs.remove(Keys.USER_NAME)
            } else {
                prefs[Keys.USER_NAME] = sanitized
            }
        }
    }

    suspend fun setShareNameWithAi(enabled: Boolean) {
        context.sonderDataStore.edit { it[Keys.SHARE_NAME_WITH_AI] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.sonderDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setNotificationPermissionRequested(requested: Boolean) {
        context.sonderDataStore.edit { it[Keys.NOTIFICATION_PERMISSION_REQUESTED] = requested }
    }

    suspend fun setActiveCustomProvider(provider: CustomAiProvider) {
        context.sonderDataStore.edit { it[Keys.ACTIVE_CUSTOM_PROVIDER] = provider.name }
    }

    suspend fun saveCustomProviderConfig(
        provider: CustomAiProvider,
        modelId: String,
        customBaseUrl: String,
        newApiKey: String?,
        activateImmediately: Boolean,
        tuning: CustomProviderTuning? = null
    ) {
        val cleanModel = modelId.trim().ifBlank { provider.presetModels.first() }
        val cleanUrl = customBaseUrl.trim().trimEnd('/')
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.providerModel(provider)] = cleanModel
            if (provider.requiresCustomBaseUrl) {
                prefs[Keys.providerBaseUrl(provider)] = cleanUrl
            }
            if (tuning != null) {
                prefs[Keys.providerTuningJson(provider)] = encodeProviderTuning(tuning)
            }
            if (newApiKey != null) {
                val trimmedKey = newApiKey.trim()
                if (trimmedKey.isNotEmpty()) {
                    prefs[Keys.providerKeyEnc(provider)] = KeyCryptoManager.encryptLocalSecret(trimmedKey)
                    prefs[Keys.providerKeyPreview(provider)] = KeyCryptoManager.maskKeyPreview(trimmedKey)
                }
            }
            if (activateImmediately) {
                prefs[Keys.ACTIVE_CUSTOM_PROVIDER] = provider.name
                prefs[Keys.AI_ENGINE_MODE] = AiEngineMode.CUSTOM_BYOK.name
                prefs[Keys.LAST_ACTIVE_AI_ENGINE_MODE] = AiEngineMode.CUSTOM_BYOK.name
            }
        }
    }

    suspend fun saveCustomProviderTuning(provider: CustomAiProvider, tuning: CustomProviderTuning) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.providerTuningJson(provider)] = encodeProviderTuning(tuning)
        }
    }

    suspend fun clearCustomProviderApiKey(provider: CustomAiProvider) {
        context.sonderDataStore.edit { prefs ->
            prefs.remove(Keys.providerKeyEnc(provider))
            prefs.remove(Keys.providerKeyPreview(provider))
        }
    }

    suspend fun getDecryptedApiKey(provider: CustomAiProvider): String {
        val prefs = context.sonderDataStore.data.first()
        return KeyCryptoManager.decryptLocalSecret(prefs[Keys.providerKeyEnc(provider)])
    }

    suspend fun resolveActiveCustomModelRequest(): ResolvedCustomModelRequest {
        val prefs = context.sonderDataStore.data.first()
        val provider = CustomAiProvider.fromName(
            prefs[Keys.ACTIVE_CUSTOM_PROVIDER] ?: CustomAiProvider.GEMINI.name
        )
        val modelId = prefs[Keys.providerModel(provider)]
            ?.takeIf { it.isNotBlank() }
            ?: provider.presetModels.first()
        val baseUrl = if (provider.requiresCustomBaseUrl) {
            prefs[Keys.providerBaseUrl(provider)].orEmpty().trim().trimEnd('/')
        } else {
            provider.defaultBaseUrl
        }
        val apiKey = KeyCryptoManager.decryptLocalSecret(prefs[Keys.providerKeyEnc(provider)])
        val tuning = decodeProviderTuning(prefs[Keys.providerTuningJson(provider)])
        return ResolvedCustomModelRequest(
            provider = provider,
            modelId = modelId,
            baseUrl = baseUrl,
            apiKey = apiKey,
            tuning = tuning
        )
    }

    suspend fun saveTempReminders(reminders: List<TemperatureReminderItem>) {
        val sorted = reminders.sortedWith(compareBy<TemperatureReminderItem> { it.hour }.thenBy { it.minute })
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.TEMP_REMINDERS_JSON] = encodeTempReminders(sorted)
            // Keep legacy keys in sync with first active reminder for safety
            val first = sorted.firstOrNull { it.enabled } ?: sorted.firstOrNull()
            prefs[Keys.TEMP_REMINDER_ENABLED] = sorted.any { it.enabled }
            if (first != null) {
                prefs[Keys.TEMP_REMINDER_HOUR] = first.hour
                prefs[Keys.TEMP_REMINDER_MINUTE] = first.minute
            }
        }
    }

    suspend fun setEveningReminder(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        schedule: NotificationScheduleConfig? = null
    ) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.EVENING_REMINDER_ENABLED] = enabled
            prefs[Keys.EVENING_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.EVENING_REMINDER_MINUTE] = minute.coerceIn(0, 59)
            if (schedule != null) {
                prefs[Keys.EVENING_REMINDER_SCHEDULE_JSON] = encodeScheduleConfig(schedule)
            }
        }
    }

    suspend fun saveScreeningReminder(schedule: ScreeningReminderSchedule) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.SCREENING_REMINDER_ENABLED] = schedule.enabled
            prefs[Keys.BIWEEKLY_REMINDER_ENABLED] = schedule.enabled
            prefs[Keys.SCREENING_REMINDER_HOUR] = schedule.hour.coerceIn(0, 23)
            prefs[Keys.SCREENING_REMINDER_MINUTE] = schedule.minute.coerceIn(0, 59)
            prefs[Keys.SCREENING_REMINDER_START_DATE] = schedule.startDateIso
            prefs[Keys.SCREENING_REMINDER_FREQUENCY] = schedule.frequency.name
            prefs[Keys.SCREENING_REMINDER_CUSTOM_INTERVAL] = schedule.customIntervalValue.coerceIn(1, 365)
        }
    }

    /**
     * Serializes all Sonder preferences and optionally decrypted BYOK API keys for backup export.
     */
    suspend fun exportPreferencesForBackup(includeApiKeys: Boolean): JSONObject {
        val current = preferencesFlow.first()
        val rawPrefs = context.sonderDataStore.data.first()
        val providersObj = JSONObject()
        CustomAiProvider.entries.forEach { provider ->
            val model = rawPrefs[Keys.providerModel(provider)].orEmpty().ifBlank { provider.presetModels.first() }
            val customUrl = rawPrefs[Keys.providerBaseUrl(provider)].orEmpty()
            val item = JSONObject().apply {
                put("modelId", model)
                put("customBaseUrl", customUrl)
                val tuning = decodeProviderTuning(rawPrefs[Keys.providerTuningJson(provider)])
                if (!tuning.isDefault) {
                    put("tuning", encodeProviderTuningObject(tuning))
                }
                if (includeApiKeys) {
                    val plainKey = KeyCryptoManager.decryptLocalSecret(rawPrefs[Keys.providerKeyEnc(provider)])
                    if (plainKey.isNotBlank()) {
                        put("apiKey", plainKey)
                    }
                }
            }
            providersObj.put(provider.name, item)
        }

        val tempRemindersArr = JSONArray().apply {
            current.tempReminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("hour", r.hour)
                    put("minute", r.minute)
                    put("enabled", r.enabled)
                    put("label", r.label)
                    put("schedule", encodeScheduleObject(r.schedule))
                })
            }
        }

        val screeningObj = JSONObject().apply {
            put("enabled", current.screeningReminder.enabled)
            put("hour", current.screeningReminder.hour)
            put("minute", current.screeningReminder.minute)
            put("startDateIso", current.screeningReminder.startDateIso)
            put("frequency", current.screeningReminder.frequency.name)
            put("customIntervalValue", current.screeningReminder.customIntervalValue)
        }

        return JSONObject().apply {
            put("themeMode", current.themeMode.name)
            put("colorPalette", current.colorPalette.name)
            put("uiStyle", current.uiStyle.name)
            put("glassStyleConfig", encodeGlassStyleConfigObject(current.glassStyleConfig))
            put("includePreReleaseUpdates", current.includePreReleaseUpdates)
            put("holidayThemesAutoEnabled", current.holidayThemesAutoEnabled)
            current.holidayThemeOverride?.let { put("holidayThemeOverride", it.name) }
            put("amoledTrueBlackEnabled", current.amoledTrueBlackEnabled)
            put("amoledOverrideEnabled", current.amoledOverrideEnabled)
            put("aiEngineMode", current.aiEngineMode.name)
            put("lastActiveAiEngineMode", current.lastActiveAiEngineMode.name)
            put("aiAssistantName", current.resolvedAiName)
            put("userName", current.resolvedUserName)
            put("shareNameWithAi", current.shareNameWithAi)
            put("onboardingCompleted", current.onboardingCompleted)
            put("aiEmojiRepliesEnabled", current.aiEmojiRepliesEnabled)
            put("activeCustomProvider", current.activeCustomProvider.name)
            put("hideContentInRecents", current.hideContentInRecents)
            put("tempReminders", tempRemindersArr)
            // Legacy fields retained for backward inspection readability
            val firstTemp = current.tempReminders.firstOrNull()
            put("tempReminderEnabled", current.tempReminders.any { it.enabled })
            put("tempReminderHour", firstTemp?.hour ?: 13)
            put("tempReminderMinute", firstTemp?.minute ?: 0)
            put("eveningReminderEnabled", current.eveningReminderEnabled)
            put("eveningReminderHour", current.eveningReminderHour)
            put("eveningReminderMinute", current.eveningReminderMinute)
            put("eveningReminderSchedule", encodeScheduleObject(current.eveningReminderSchedule))
            put("notificationSounds", encodeNotificationSoundSettingsObject(current.notificationSoundSettings))
            put("biweeklyReminderEnabled", current.screeningReminder.enabled)
            put("screeningReminder", screeningObj)
            put("usedPromptIds", rawPrefs[Keys.USED_PROMPT_IDS].orEmpty())
            put("usedAdviceIds", rawPrefs[Keys.USED_ADVICE_IDS].orEmpty())
            put("usedFocusNames", rawPrefs[Keys.USED_FOCUS_NAMES].orEmpty())
            put("autoBackupConfig", JSONObject().apply {
                put("frequency", current.autoBackupSettings.frequency.name)
                put("customIntervalDays", current.autoBackupSettings.customIntervalDays)
                put("encrypted", current.autoBackupSettings.encrypted)
                put("includeApiKeys", current.autoBackupSettings.includeApiKeys)
                put("retentionMode", current.autoBackupSettings.retentionMode.name)
                put("retentionCount", current.autoBackupSettings.retentionCount)
                put("notifyOnCompletion", current.autoBackupSettings.notifyOnCompletion)
            })
            put("customProviders", providersObj)
        }
    }

    /**
     * Restores all preferences and (if present in backup) re-encrypts BYOK API keys into this device's Keystore.
     * Supports both v0.0.5 backups (multiple temp reminders, custom screening schedule, AI off mode)
     * and v0.0.4 legacy backups seamlessly.
     */
    suspend fun restorePreferencesFromBackup(
        prefsObj: JSONObject,
        replaceAll: Boolean
    ): Int {
        var restoredKeyCount = 0
        context.sonderDataStore.edit { prefs ->
            if (prefsObj.has("themeMode")) {
                prefs[Keys.THEME_MODE] = AppThemeMode.fromName(prefsObj.optString("themeMode")).name
            }
            if (prefsObj.has("colorPalette")) {
                prefs[Keys.COLOR_PALETTE] = ColorPaletteTheme.fromName(prefsObj.optString("colorPalette")).name
            }
            if (prefsObj.has("uiStyle")) {
                prefs[Keys.UI_STYLE] = AppUiStyle.fromNameSupported(prefsObj.optString("uiStyle"), Build.VERSION.SDK_INT).name
            }
            prefsObj.optJSONObject("glassStyleConfig")?.let { glassObj ->
                prefs[Keys.GLASS_STYLE_CONFIG_JSON] =
                    encodeGlassStyleConfig(decodeGlassStyleConfigObject(glassObj))
            }
            if (prefsObj.has("includePreReleaseUpdates")) {
                prefs[Keys.INCLUDE_PRE_RELEASE_UPDATES] = prefsObj.optBoolean("includePreReleaseUpdates", false)
            }
            if (prefsObj.has("holidayThemesAutoEnabled")) {
                prefs[Keys.HOLIDAY_THEMES_AUTO_ENABLED] = prefsObj.optBoolean("holidayThemesAutoEnabled", true)
            }
            if (prefsObj.has("holidayThemeOverride")) {
                val parsed = HolidayThemeId.fromNameOrNull(prefsObj.optString("holidayThemeOverride"))
                if (parsed != null) {
                    prefs[Keys.HOLIDAY_THEME_OVERRIDE] = parsed.name
                } else {
                    prefs.remove(Keys.HOLIDAY_THEME_OVERRIDE)
                }
            } else if (replaceAll) {
                prefs.remove(Keys.HOLIDAY_THEME_OVERRIDE)
            }
            if (prefsObj.has("amoledTrueBlackEnabled")) {
                prefs[Keys.AMOLED_TRUE_BLACK_ENABLED] = prefsObj.optBoolean("amoledTrueBlackEnabled", false)
            }
            if (prefsObj.has("amoledOverrideEnabled")) {
                prefs[Keys.AMOLED_OVERRIDE_ENABLED] = prefsObj.optBoolean("amoledOverrideEnabled", false)
            }
            if (prefsObj.has("aiEmojiRepliesEnabled")) {
                prefs[Keys.AI_EMOJI_REPLIES_ENABLED] = prefsObj.optBoolean("aiEmojiRepliesEnabled", true)
            }
            prefsObj.optJSONObject("eveningReminderSchedule")?.let { schedObj ->
                prefs[Keys.EVENING_REMINDER_SCHEDULE_JSON] = encodeScheduleConfig(decodeScheduleObject(schedObj))
            }
            prefsObj.optJSONObject("notificationSounds")?.let { soundsObj ->
                prefs[Keys.NOTIFICATION_SOUNDS_JSON] =
                    encodeNotificationSoundSettings(decodeNotificationSoundSettingsObject(soundsObj))
            }
            if (prefsObj.has("aiEngineMode")) {
                val restoredMode = AiEngineMode.fromName(prefsObj.optString("aiEngineMode"))
                prefs[Keys.AI_ENGINE_MODE] = restoredMode.name
                if (restoredMode != AiEngineMode.OFF) {
                    prefs[Keys.LAST_ACTIVE_AI_ENGINE_MODE] = restoredMode.name
                }
            }
            if (prefsObj.has("lastActiveAiEngineMode")) {
                val lastActive = AiEngineMode.fromName(prefsObj.optString("lastActiveAiEngineMode"))
                if (lastActive != AiEngineMode.OFF) {
                    prefs[Keys.LAST_ACTIVE_AI_ENGINE_MODE] = lastActive.name
                }
            }
            if (prefsObj.has("aiAssistantName")) {
                prefs[Keys.AI_ASSISTANT_NAME] =
                    AiModelLabelFormatter.sanitizeAiName(prefsObj.optString("aiAssistantName"))
            }
            if (prefsObj.has("userName")) {
                val cleanName = PersonalizationFormatter.sanitizeUserName(prefsObj.optString("userName"))
                if (cleanName.isBlank()) {
                    prefs.remove(Keys.USER_NAME)
                } else {
                    prefs[Keys.USER_NAME] = cleanName
                }
            } else if (replaceAll) {
                prefs.remove(Keys.USER_NAME)
            }
            if (prefsObj.has("shareNameWithAi")) {
                prefs[Keys.SHARE_NAME_WITH_AI] = prefsObj.optBoolean("shareNameWithAi", true)
            } else if (replaceAll) {
                prefs[Keys.SHARE_NAME_WITH_AI] = true
            }
            if (prefsObj.has("onboardingCompleted")) {
                prefs[Keys.ONBOARDING_COMPLETED] = prefsObj.optBoolean("onboardingCompleted", true)
            }
            if (prefsObj.has("activeCustomProvider")) {
                prefs[Keys.ACTIVE_CUSTOM_PROVIDER] =
                    CustomAiProvider.fromName(prefsObj.optString("activeCustomProvider")).name
            }
            if (prefsObj.has("hideContentInRecents")) {
                prefs[Keys.HIDE_CONTENT_IN_RECENTS] = prefsObj.optBoolean("hideContentInRecents", true)
            }

            // Restore multiple temperature reminders (or fall back to v0.0.4 single temp reminder)
            val tempArr = prefsObj.optJSONArray("tempReminders")
            if (tempArr != null) {
                val parsed = decodeTempReminders(tempArr.toString())
                prefs[Keys.TEMP_REMINDERS_JSON] = encodeTempReminders(parsed)
                prefs[Keys.TEMP_REMINDER_ENABLED] = parsed.any { it.enabled }
            } else if (prefsObj.has("tempReminderEnabled")) {
                val en = prefsObj.optBoolean("tempReminderEnabled", false)
                val h = prefsObj.optInt("tempReminderHour", 13).coerceIn(0, 23)
                val m = prefsObj.optInt("tempReminderMinute", 0).coerceIn(0, 59)
                prefs[Keys.TEMP_REMINDER_ENABLED] = en
                prefs[Keys.TEMP_REMINDER_HOUR] = h
                prefs[Keys.TEMP_REMINDER_MINUTE] = m
                prefs[Keys.TEMP_REMINDERS_JSON] = encodeTempReminders(
                    listOf(
                        TemperatureReminderItem(
                            id = "temp_default_midday",
                            hour = h,
                            minute = m,
                            enabled = en,
                            label = defaultLabelForHour(h)
                        )
                    )
                )
            }

            if (prefsObj.has("eveningReminderEnabled")) {
                prefs[Keys.EVENING_REMINDER_ENABLED] = prefsObj.optBoolean("eveningReminderEnabled", false)
                prefs[Keys.EVENING_REMINDER_HOUR] = prefsObj.optInt("eveningReminderHour", 20).coerceIn(0, 23)
                prefs[Keys.EVENING_REMINDER_MINUTE] = prefsObj.optInt("eveningReminderMinute", 30).coerceIn(0, 59)
            }

            // Restore combined PHQ-9 & GAD-7 custom schedule (or fall back to v0.0.4 biweekly toggle)
            val screeningObj = prefsObj.optJSONObject("screeningReminder")
            if (screeningObj != null) {
                val en = screeningObj.optBoolean("enabled", true)
                prefs[Keys.SCREENING_REMINDER_ENABLED] = en
                prefs[Keys.BIWEEKLY_REMINDER_ENABLED] = en
                prefs[Keys.SCREENING_REMINDER_HOUR] = screeningObj.optInt("hour", 10).coerceIn(0, 23)
                prefs[Keys.SCREENING_REMINDER_MINUTE] = screeningObj.optInt("minute", 0).coerceIn(0, 59)
                val startIso = screeningObj.optString("startDateIso").takeIf {
                    runCatching { LocalDate.parse(it) }.isSuccess
                } ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                prefs[Keys.SCREENING_REMINDER_START_DATE] = startIso
                prefs[Keys.SCREENING_REMINDER_FREQUENCY] =
                    ScreeningReminderFrequency.fromName(screeningObj.optString("frequency")).name
                prefs[Keys.SCREENING_REMINDER_CUSTOM_INTERVAL] =
                    screeningObj.optInt("customIntervalValue", 14).coerceIn(1, 365)
            } else if (prefsObj.has("biweeklyReminderEnabled")) {
                val en = prefsObj.optBoolean("biweeklyReminderEnabled", true)
                prefs[Keys.BIWEEKLY_REMINDER_ENABLED] = en
                prefs[Keys.SCREENING_REMINDER_ENABLED] = en
            }

            if (prefsObj.has("usedPromptIds")) {
                prefs[Keys.USED_PROMPT_IDS] = prefsObj.optString("usedPromptIds")
            }
            if (prefsObj.has("usedAdviceIds")) {
                prefs[Keys.USED_ADVICE_IDS] = prefsObj.optString("usedAdviceIds")
            }
            if (prefsObj.has("usedFocusNames")) {
                prefs[Keys.USED_FOCUS_NAMES] = prefsObj.optString("usedFocusNames")
            }

            prefsObj.optJSONObject("autoBackupConfig")?.let { autoObj ->
                prefs[Keys.AUTO_BACKUP_FREQUENCY] =
                    AutoBackupFrequency.fromName(autoObj.optString("frequency")).name
                prefs[Keys.AUTO_BACKUP_CUSTOM_INTERVAL_DAYS] =
                    autoObj.optInt("customIntervalDays", 7).coerceIn(1, 365)
                prefs[Keys.AUTO_BACKUP_ENCRYPTED] = autoObj.optBoolean("encrypted", true)
                prefs[Keys.AUTO_BACKUP_INCLUDE_API_KEYS] = autoObj.optBoolean("includeApiKeys", false)
                prefs[Keys.AUTO_BACKUP_RETENTION_MODE] =
                    AutoBackupRetentionMode.fromName(autoObj.optString("retentionMode")).name
                prefs[Keys.AUTO_BACKUP_RETENTION_COUNT] =
                    autoObj.optInt("retentionCount", 5).coerceIn(1, 100)
                prefs[Keys.AUTO_BACKUP_NOTIFY] = autoObj.optBoolean("notifyOnCompletion", false)
            }

            val providersObj = prefsObj.optJSONObject("customProviders")
            if (providersObj != null) {
                CustomAiProvider.entries.forEach { provider ->
                    val item = providersObj.optJSONObject(provider.name)
                    if (item == null) {
                        if (replaceAll) {
                            prefs.remove(Keys.providerModel(provider))
                            prefs.remove(Keys.providerBaseUrl(provider))
                            prefs.remove(Keys.providerKeyEnc(provider))
                            prefs.remove(Keys.providerKeyPreview(provider))
                            prefs.remove(Keys.providerTuningJson(provider))
                        }
                        return@forEach
                    }
                    val modelId = item.optString("modelId").trim()
                    val customUrl = item.optString("customBaseUrl").trim().trimEnd('/')
                    val apiKey = item.optString("apiKey").trim()

                    if (modelId.isNotBlank()) {
                        prefs[Keys.providerModel(provider)] = modelId
                    }
                    val tuningObj = item.optJSONObject("tuning")
                    if (tuningObj != null) {
                        prefs[Keys.providerTuningJson(provider)] =
                            encodeProviderTuning(decodeProviderTuningObject(tuningObj))
                    } else if (replaceAll) {
                        prefs.remove(Keys.providerTuningJson(provider))
                    }
                    if (provider.requiresCustomBaseUrl) {
                        if (customUrl.isNotBlank()) {
                            prefs[Keys.providerBaseUrl(provider)] = customUrl
                        } else if (replaceAll) {
                            prefs.remove(Keys.providerBaseUrl(provider))
                        }
                    }
                    if (apiKey.isNotBlank()) {
                        prefs[Keys.providerKeyEnc(provider)] = KeyCryptoManager.encryptLocalSecret(apiKey)
                        prefs[Keys.providerKeyPreview(provider)] = KeyCryptoManager.maskKeyPreview(apiKey)
                        restoredKeyCount++
                    } else if (replaceAll && !prefsObj.optBoolean("_preserveExistingKeys", false)) {
                        if (item.has("apiKey")) {
                            prefs.remove(Keys.providerKeyEnc(provider))
                            prefs.remove(Keys.providerKeyPreview(provider))
                        }
                    }
                }
            }
        }
        return restoredKeyCount
    }

    suspend fun setAppLockMethod(method: AppLockMethod) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_METHOD] = method.name
            prefs[Keys.PIN_ENABLED] =
                method == AppLockMethod.APP_PIN || method == AppLockMethod.DEVICE_AND_PIN
        }
    }

    suspend fun setHideContentInRecents(enabled: Boolean) {
        context.sonderDataStore.edit { it[Keys.HIDE_CONTENT_IN_RECENTS] = enabled }
    }

    suspend fun setLastSeenReleaseNotesVersionCode(versionCode: Int) {
        context.sonderDataStore.edit { it[Keys.LAST_SEEN_RELEASE_NOTES_VERSION_CODE] = versionCode }
    }

    suspend fun setPin(pin: String, targetMethod: AppLockMethod = AppLockMethod.APP_PIN) {
        val saltHex = KeyCryptoManager.generateSaltHex(16)
        val hash = KeyCryptoManager.hashPinV2(pin, saltHex)
        context.sonderDataStore.edit {
            it[Keys.PIN_SALT] = saltHex
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_ENABLED] = true
            it[Keys.APP_LOCK_METHOD] = targetMethod.name
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.sonderDataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val expected = prefs[Keys.PIN_HASH] ?: return false
        val (matched, needsUpgrade) = KeyCryptoManager.verifyPinHash(pin, salt, expected)
        if (matched && needsUpgrade) {
            val newSalt = KeyCryptoManager.generateSaltHex(16)
            val newHash = KeyCryptoManager.hashPinV2(pin, newSalt)
            context.sonderDataStore.edit {
                it[Keys.PIN_SALT] = newSalt
                it[Keys.PIN_HASH] = newHash
            }
        }
        return matched
    }

    suspend fun clearPin() {
        context.sonderDataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it.remove(Keys.PIN_SALT)
            it.remove(Keys.PIN_HASH)
            val current = it[Keys.APP_LOCK_METHOD]?.let { name -> AppLockMethod.fromName(name) }
            it[Keys.APP_LOCK_METHOD] = when (current) {
                AppLockMethod.DEVICE_AND_PIN -> AppLockMethod.DEVICE_SECURITY.name
                else -> AppLockMethod.NONE.name
            }
        }
    }

    suspend fun saveBackupPassphrase(passphrase: String) {
        val clean = passphrase.trim()
        require(clean.length >= 8) { "Passphrase must be at least 8 characters." }
        val encrypted = KeyCryptoManager.encryptLocalSecret(clean)
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.BACKUP_PASSPHRASE_ENC] = encrypted
        }
    }

    suspend fun getDecryptedBackupPassphrase(): String {
        val prefs = context.sonderDataStore.data.first()
        return KeyCryptoManager.decryptLocalSecret(prefs[Keys.BACKUP_PASSPHRASE_ENC])
    }

    suspend fun verifySavedBackupPassphrase(candidate: String): Boolean {
        val saved = getDecryptedBackupPassphrase()
        if (saved.isBlank()) return false
        return saved == candidate.trim()
    }

    suspend fun clearBackupPassphrase() {
        context.sonderDataStore.edit { prefs ->
            prefs.remove(Keys.BACKUP_PASSPHRASE_ENC)
            if (prefs[Keys.AUTO_BACKUP_ENCRYPTED] != false) {
                prefs[Keys.AUTO_BACKUP_ENABLED] = false
            }
        }
    }

    suspend fun saveAutoBackupSettings(settings: AutoBackupSettings) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_ENABLED] = settings.enabled
            prefs[Keys.AUTO_BACKUP_FREQUENCY] = settings.frequency.name
            prefs[Keys.AUTO_BACKUP_CUSTOM_INTERVAL_DAYS] = settings.customIntervalDays.coerceIn(1, 365)
            prefs[Keys.AUTO_BACKUP_FOLDER_URI] = settings.folderUriString
            prefs[Keys.AUTO_BACKUP_FOLDER_NAME] = settings.folderDisplayName
            prefs[Keys.AUTO_BACKUP_ENCRYPTED] = settings.encrypted
            prefs[Keys.AUTO_BACKUP_INCLUDE_API_KEYS] = settings.includeApiKeys
            prefs[Keys.AUTO_BACKUP_RETENTION_MODE] = settings.retentionMode.name
            prefs[Keys.AUTO_BACKUP_RETENTION_COUNT] = settings.retentionCount.coerceIn(1, 100)
            prefs[Keys.AUTO_BACKUP_NOTIFY] = settings.notifyOnCompletion
        }
    }

    suspend fun setAutoBackupFolder(uriString: String, displayName: String) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_FOLDER_URI] = uriString
            prefs[Keys.AUTO_BACKUP_FOLDER_NAME] = displayName
        }
    }

    suspend fun recordAutoBackupResult(
        timestampMillis: Long,
        success: Boolean,
        message: String
    ) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_LAST_RUN_AT] = timestampMillis
            prefs[Keys.AUTO_BACKUP_LAST_RUN_SUCCESS] = success
            prefs[Keys.AUTO_BACKUP_LAST_RUN_MESSAGE] = message.take(240)
        }
    }

    // --- Dedicated Saved PDF Passphrase & Independent Automated Report Exports (v0.0.8) ---

    suspend fun savePdfPassphrase(passphrase: String) {
        val clean = passphrase.trim()
        require(clean.length >= 8) { "Passphrase must be at least 8 characters." }
        val encrypted = KeyCryptoManager.encryptLocalSecret(clean)
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.PDF_PASSPHRASE_ENC] = encrypted
        }
    }

    suspend fun copyBackupPassphraseToPdf(): Boolean {
        val backupPass = getDecryptedBackupPassphrase().trim()
        if (backupPass.length < 8) return false
        val encrypted = KeyCryptoManager.encryptLocalSecret(backupPass)
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.PDF_PASSPHRASE_ENC] = encrypted
        }
        return true
    }

    suspend fun getDecryptedPdfPassphrase(): String {
        val prefs = context.sonderDataStore.data.first()
        return KeyCryptoManager.decryptLocalSecret(prefs[Keys.PDF_PASSPHRASE_ENC])
    }

    suspend fun verifySavedPdfPassphrase(candidate: String): Boolean {
        val saved = getDecryptedPdfPassphrase()
        if (saved.isBlank()) return false
        return saved == candidate.trim()
    }

    suspend fun clearPdfPassphrase() {
        context.sonderDataStore.edit { prefs ->
            prefs.remove(Keys.PDF_PASSPHRASE_ENC)
            ExportContentType.entries.forEach { type ->
                val format = ExportFormat.fromName(prefs[Keys.autoExportFormat(type)] ?: ExportFormat.PDF.name)
                val pwProtected = prefs[Keys.autoExportPasswordProtect(type)] ?: false
                if (format == ExportFormat.PDF && pwProtected) {
                    prefs[Keys.autoExportEnabled(type)] = false
                }
            }
        }
    }

    suspend fun saveAutoExportSettings(contentType: ExportContentType, settings: AutoExportSettings) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.autoExportEnabled(contentType)] = settings.enabled
            prefs[Keys.autoExportFrequency(contentType)] = settings.frequency.name
            prefs[Keys.autoExportCustomDays(contentType)] = settings.customIntervalDays.coerceIn(1, 365)
            prefs[Keys.autoExportWindowPreset(contentType)] = settings.dateWindowPreset.name
            prefs[Keys.autoExportFormat(contentType)] = settings.format.name
            prefs[Keys.autoExportPasswordProtect(contentType)] = settings.passwordProtectPdf
            prefs[Keys.autoExportFolderUri(contentType)] = settings.folderUriString
            prefs[Keys.autoExportFolderName(contentType)] = settings.folderDisplayName
            prefs[Keys.autoExportRetentionMode(contentType)] = settings.retentionMode.name
            prefs[Keys.autoExportRetentionCount(contentType)] = settings.retentionCount.coerceIn(1, 100)
            prefs[Keys.autoExportNotify(contentType)] = settings.notifyOnCompletion
        }
    }

    suspend fun setAutoExportFolder(
        contentType: ExportContentType,
        uriString: String,
        displayName: String
    ) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.autoExportFolderUri(contentType)] = uriString
            prefs[Keys.autoExportFolderName(contentType)] = displayName
        }
    }

    suspend fun recordAutoExportResult(
        contentType: ExportContentType,
        timestampMillis: Long,
        success: Boolean,
        message: String
    ) {
        context.sonderDataStore.edit { prefs ->
            prefs[Keys.autoExportLastRunAt(contentType)] = timestampMillis
            prefs[Keys.autoExportLastRunSuccess(contentType)] = success
            prefs[Keys.autoExportLastRunMessage(contentType)] = message.take(240)
        }
    }

    companion object {
        fun defaultLabelForHour(hour: Int): String = when (hour) {
            in 5..11 -> "Morning Check-In"
            in 12..16 -> "Midday Check-In"
            in 17..20 -> "Evening Check-In"
            else -> "Night Check-In"
        }

        private fun encodeTempReminders(items: List<TemperatureReminderItem>): String {
            val arr = JSONArray()
            items.forEach { r ->
                arr.put(JSONObject().apply {
                    put("id", r.id)
                    put("hour", r.hour.coerceIn(0, 23))
                    put("minute", r.minute.coerceIn(0, 59))
                    put("enabled", r.enabled)
                    put("label", r.label)
                    put("schedule", encodeScheduleObject(r.schedule))
                })
            }
            return arr.toString()
        }

        private fun decodeTempReminders(raw: String): List<TemperatureReminderItem> = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim().ifBlank { "temp_rem_$i" }
                    val h = o.optInt("hour", 13).coerceIn(0, 23)
                    val m = o.optInt("minute", 0).coerceIn(0, 59)
                    val schedule = o.optJSONObject("schedule")?.let(::decodeScheduleObject)
                        ?: NotificationScheduleConfig()
                    add(
                        TemperatureReminderItem(
                            id = id,
                            hour = h,
                            minute = m,
                            enabled = o.optBoolean("enabled", true),
                            label = o.optString("label").ifBlank { defaultLabelForHour(h) },
                            schedule = schedule
                        )
                    )
                }
            }.sortedWith(compareBy<TemperatureReminderItem> { it.hour }.thenBy { it.minute })
        }.getOrDefault(UserPreferences.defaultTempReminders())

        fun encodeScheduleObject(config: NotificationScheduleConfig): JSONObject = JSONObject().apply {
            put("mode", config.mode.name)
            put("enabledDays", JSONArray(config.normalizedDays.sorted()))
            val timesObj = JSONObject()
            config.perDayTimes.forEach { (dow, slot) ->
                if (dow in 1..7) {
                    timesObj.put(
                        dow.toString(),
                        JSONObject().apply {
                            put("hour", slot.safeHour)
                            put("minute", slot.safeMinute)
                        }
                    )
                }
            }
            put("perDayTimes", timesObj)
            put("intervalDays", config.safeIntervalDays)
            put("startDateIso", config.startDateIso)
        }

        fun encodeScheduleConfig(config: NotificationScheduleConfig): String =
            encodeScheduleObject(config).toString()

        fun decodeScheduleObject(obj: JSONObject): NotificationScheduleConfig = runCatching {
            val mode = NotificationScheduleMode.fromName(obj.optString("mode"))
            val daysArr = obj.optJSONArray("enabledDays")
            val days = if (daysArr != null && daysArr.length() > 0) {
                buildSet {
                    for (i in 0 until daysArr.length()) {
                        val d = daysArr.optInt(i, -1)
                        if (d in 1..7) add(d)
                    }
                }.ifEmpty { NotificationScheduleConfig.ALL_DAYS_OF_WEEK }
            } else {
                NotificationScheduleConfig.ALL_DAYS_OF_WEEK
            }
            val timesObj = obj.optJSONObject("perDayTimes")
            val perDayTimes = buildMap {
                if (timesObj != null) {
                    val keys = timesObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val dow = key.toIntOrNull() ?: continue
                        if (dow !in 1..7) continue
                        val slotObj = timesObj.optJSONObject(key) ?: continue
                        put(
                            dow,
                            DayTimeSlot(
                                hour = slotObj.optInt("hour", 9).coerceIn(0, 23),
                                minute = slotObj.optInt("minute", 0).coerceIn(0, 59)
                            )
                        )
                    }
                }
            }
            val interval = obj.optInt("intervalDays", 1).coerceIn(1, 365)
            val startIso = obj.optString("startDateIso").takeIf {
                runCatching { LocalDate.parse(it) }.isSuccess
            } ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            NotificationScheduleConfig(
                mode = mode,
                enabledDaysOfWeek = days,
                perDayTimes = perDayTimes,
                intervalDays = interval,
                startDateIso = startIso
            )
        }.getOrDefault(NotificationScheduleConfig())

        private fun decodeScheduleConfig(raw: String?): NotificationScheduleConfig {
            if (raw.isNullOrBlank()) return NotificationScheduleConfig()
            return runCatching { decodeScheduleObject(JSONObject(raw)) }
                .getOrDefault(NotificationScheduleConfig())
        }

        private fun encodeSoundSelectionObject(sel: NotificationSoundSelection): JSONObject = JSONObject().apply {
            put("type", sel.type.name)
            sel.builtInSound?.let { put("builtInSound", it.name) }
            if (sel.customFileName.isNotBlank()) put("customFileName", sel.customFileName)
            if (sel.customDisplayName.isNotBlank()) put("customDisplayName", sel.customDisplayName)
        }

        private fun decodeSoundSelectionObject(obj: JSONObject): NotificationSoundSelection {
            val type = NotificationSoundType.fromName(obj.optString("type"))
            return when (type) {
                NotificationSoundType.SYSTEM_DEFAULT -> NotificationSoundSelection.SystemDefault
                NotificationSoundType.BUILT_IN -> {
                    val sound = BuiltInNotificationSound.fromNameOrNull(obj.optString("builtInSound"))
                    if (sound != null) NotificationSoundSelection.builtIn(sound)
                    else NotificationSoundSelection.SystemDefault
                }
                NotificationSoundType.CUSTOM_FILE -> {
                    val fileName = obj.optString("customFileName").trim()
                    val displayName = obj.optString("customDisplayName").trim()
                    if (fileName.isNotBlank()) NotificationSoundSelection.custom(fileName, displayName)
                    else NotificationSoundSelection.SystemDefault
                }
            }
        }

        fun encodeNotificationSoundSettingsObject(settings: NotificationSoundSettings): JSONObject = JSONObject().apply {
            put("defaultSound", encodeSoundSelectionObject(settings.defaultSound))
            settings.tempCheckSoundOverride?.let { put("tempCheck", encodeSoundSelectionObject(it)) }
            settings.eveningSoundOverride?.let { put("evening", encodeSoundSelectionObject(it)) }
            settings.screeningSoundOverride?.let { put("screening", encodeSoundSelectionObject(it)) }
        }

        fun encodeNotificationSoundSettings(settings: NotificationSoundSettings): String =
            encodeNotificationSoundSettingsObject(settings).toString()

        fun decodeNotificationSoundSettingsObject(obj: JSONObject): NotificationSoundSettings = runCatching {
            NotificationSoundSettings(
                defaultSound = obj.optJSONObject("defaultSound")?.let(::decodeSoundSelectionObject)
                    ?: NotificationSoundSelection.SystemDefault,
                tempCheckSoundOverride = obj.optJSONObject("tempCheck")?.let(::decodeSoundSelectionObject),
                eveningSoundOverride = obj.optJSONObject("evening")?.let(::decodeSoundSelectionObject),
                screeningSoundOverride = obj.optJSONObject("screening")?.let(::decodeSoundSelectionObject)
            )
        }.getOrDefault(NotificationSoundSettings())

        private fun decodeNotificationSoundSettings(raw: String?): NotificationSoundSettings {
            if (raw.isNullOrBlank()) return NotificationSoundSettings()
            return runCatching { decodeNotificationSoundSettingsObject(JSONObject(raw)) }
                .getOrDefault(NotificationSoundSettings())
        }

        fun encodeProviderTuningObject(tuning: CustomProviderTuning): JSONObject = JSONObject().apply {
            if (tuning.customSystemPrompt.isNotBlank()) {
                put("customSystemPrompt", tuning.customSystemPrompt)
            }
            if (tuning.overrideSafetyFooter) {
                put("overrideSafetyFooter", true)
            }
            tuning.temperature?.let { put("temperature", it.toDouble()) }
            tuning.topP?.let { put("topP", it.toDouble()) }
            tuning.maxOutputTokens?.let { put("maxOutputTokens", it) }
            tuning.thinkingEnabled?.let { put("thinkingEnabled", it) }
            if (tuning.thinkingLevel != AiThinkingLevel.DEFAULT) {
                put("thinkingLevel", tuning.thinkingLevel.name)
            }
        }

        fun encodeProviderTuning(tuning: CustomProviderTuning): String =
            encodeProviderTuningObject(tuning).toString()

        fun decodeProviderTuningObject(obj: JSONObject): CustomProviderTuning = runCatching {
            val temp = if (obj.has("temperature") && !obj.isNull("temperature")) {
                obj.optDouble("temperature").toFloat().coerceIn(0f, 2f)
            } else null
            val topP = if (obj.has("topP") && !obj.isNull("topP")) {
                obj.optDouble("topP").toFloat().coerceIn(0f, 1f)
            } else null
            val maxTok = if (obj.has("maxOutputTokens") && !obj.isNull("maxOutputTokens")) {
                obj.optInt("maxOutputTokens").takeIf { it > 0 }?.coerceIn(64, 65536)
            } else null
            val thinkingEnabled = if (obj.has("thinkingEnabled") && !obj.isNull("thinkingEnabled")) {
                obj.optBoolean("thinkingEnabled")
            } else null
            CustomProviderTuning(
                customSystemPrompt = obj.optString("customSystemPrompt"),
                overrideSafetyFooter = obj.optBoolean("overrideSafetyFooter", false),
                temperature = temp,
                topP = topP,
                maxOutputTokens = maxTok,
                thinkingEnabled = thinkingEnabled,
                thinkingLevel = AiThinkingLevel.fromName(obj.optString("thinkingLevel"))
            )
        }.getOrDefault(CustomProviderTuning())

        private fun decodeProviderTuning(raw: String?): CustomProviderTuning {
            if (raw.isNullOrBlank()) return CustomProviderTuning()
            return runCatching { decodeProviderTuningObject(JSONObject(raw)) }
                .getOrDefault(CustomProviderTuning())
        }

        fun encodeGlassStyleConfigObject(config: GlassStyleConfig): JSONObject {
            val safe = config.clamped()
            return JSONObject().apply {
                put("transparency", safe.transparency.toDouble())
                put("blurIntensity", safe.blurIntensity.toDouble())
                put("refractionStrength", safe.refractionStrength.toDouble())
                put("specularHighlight", safe.specularHighlight.toDouble())
                put("tintStrength", safe.tintStrength.toDouble())
            }
        }

        fun encodeGlassStyleConfig(config: GlassStyleConfig): String =
            encodeGlassStyleConfigObject(config).toString()

        fun decodeGlassStyleConfigObject(
            obj: JSONObject,
            fallbackStyle: AppUiStyle = AppUiStyle.MATERIAL_3
        ): GlassStyleConfig {
            val base = GlassStyleConfig.defaultFor(fallbackStyle)
            return GlassStyleConfig(
                transparency = obj.optDouble("transparency", base.transparency.toDouble()).toFloat(),
                blurIntensity = obj.optDouble("blurIntensity", base.blurIntensity.toDouble()).toFloat(),
                refractionStrength = obj.optDouble("refractionStrength", base.refractionStrength.toDouble()).toFloat(),
                specularHighlight = obj.optDouble("specularHighlight", base.specularHighlight.toDouble()).toFloat(),
                tintStrength = obj.optDouble("tintStrength", base.tintStrength.toDouble()).toFloat()
            ).clamped()
        }

        private fun decodeGlassStyleConfig(raw: String?, fallbackStyle: AppUiStyle): GlassStyleConfig {
            if (raw.isNullOrBlank()) return GlassStyleConfig.defaultFor(fallbackStyle)
            return runCatching { decodeGlassStyleConfigObject(JSONObject(raw), fallbackStyle) }
                .getOrDefault(GlassStyleConfig.defaultFor(fallbackStyle))
        }
    }
}

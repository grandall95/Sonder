package com.example.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.SonderRepository
import com.example.data.ai.AiEngineUnavailableException
import com.example.data.ai.CustomAiModelClient
import com.example.data.ai.LocalPatternAnalyzer
import com.example.data.ai.NanoAvailability
import com.example.data.ai.OfflineReflectionEngine
import com.example.data.ai.PartialStreamInterruptedException
import com.example.data.ai.WellnessAiEngine
import com.example.data.backup.AutoBackupEngine
import com.example.data.backup.AutoBackupExecutionResult
import com.example.data.backup.AutoBackupScheduler
import com.example.data.backup.BackupManager
import com.example.data.export.AutoExportExecutionResult
import com.example.data.export.AutoReportExportEngine
import com.example.data.export.AutoReportExportScheduler
import com.example.data.export.PdfEncryptor
import com.example.data.export.ReportPdfGenerator
import com.example.data.local.JournalPromptCategoryGroup
import com.example.data.local.PreferencesRepository
import com.example.data.local.PromptCatalogEngine
import com.example.data.model.AiEngineMode
import com.example.data.model.AiEngineSource
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AppLockMethod
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUiStyle
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AppUpdateUiState
import com.example.data.model.AssessmentType
import com.example.data.model.AutoBackupSettings
import com.example.data.model.AutoExportSettings
import com.example.data.model.BackupEnvelopeHeader
import com.example.data.model.BackupRestoreConflictMode
import com.example.data.model.ColorPaletteTheme
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomItem
import com.example.data.model.CustomItemType
import com.example.data.model.CustomProviderTuning
import com.example.data.model.DailyEntry
import com.example.data.model.DefaultContributingFactors
import com.example.data.model.ExportContentType
import com.example.data.model.ExportDateFilter
import com.example.data.model.ExportFormat
import com.example.data.model.FeelingItem
import com.example.data.model.GlassStyleConfig
import com.example.data.model.HolidayThemeId
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalStyle
import com.example.data.model.MoodSmiley
import com.example.data.model.NotificationScheduleConfig
import com.example.data.model.NotificationSoundSelection
import com.example.data.model.OfflineMemoryState
import com.example.data.model.OnboardingEligibility
import com.example.data.model.ReflectionFocus
import com.example.data.model.UpdateChannel
import com.example.data.update.GitHubDownloadResult
import com.example.data.update.GitHubUpdateClient
import com.example.data.update.InstallerDetector
import com.example.data.update.PlayStoreUpdateClient
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.InstallStatus
import com.example.data.model.ReminderCategory
import com.example.data.model.ResolvedCustomModelRequest
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.TemperatureCheck
import com.example.data.model.TemperatureReminderItem
import com.example.data.model.TrendInsight
import com.example.data.model.UserPreferences
import com.example.data.model.WellnessAssessment
import com.example.data.reminder.NotificationPermissionHelper
import com.example.data.reminder.NotificationPermissionStatus
import com.example.data.reminder.NotificationSoundManager
import com.example.data.reminder.ReminderScheduler
import com.example.data.security.DeviceAuthCapability
import com.example.data.security.DeviceSecurityHelper
import com.example.BuildConfig
import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "SonderViewModel"

data class PreparedExportFile(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class CustomTestResult(
    val success: Boolean,
    val message: String
)

data class SonderUiState(
    val todayKey: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    // Null = Journal Days Archive List (default); non-null = Selected Day Detail View
    val selectedJournalDateKey: String? = null,
    // Non-null = Open/Editing specific JournalEntry inside selectedJournalDateKey
    val activeJournalEntryId: String? = null,
    val allCheckIns: List<TemperatureCheck> = emptyList(),
    val allDailyEntries: List<DailyEntry> = emptyList(),
    val allJournalEntries: List<JournalEntry> = emptyList(),
    val allChatMessages: List<JournalChatMessage> = emptyList(),
    val allAssessments: List<WellnessAssessment> = emptyList(),
    val customItems: List<CustomItem> = emptyList(),
    val bundledFeelings: List<FeelingItem> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val offlineMemory: OfflineMemoryState = OfflineMemoryState(),
    val selectedReflectionFocus: ReflectionFocus = ReflectionFocus.AUTO,
    // App Security & Device Biometrics
    val isLocked: Boolean = false,
    val hasEvaluatedInitialLock: Boolean = false,
    val deviceAuthCapability: DeviceAuthCapability = DeviceAuthCapability(),
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMillis: Long = 0L,
    // On-Device & Custom BYOK AI
    val nanoAvailability: NanoAvailability = NanoAvailability.Checking,
    val isTestingCustomConnection: Boolean = false,
    val customTestResult: CustomTestResult? = null,
    val fetchedModelsByProvider: Map<CustomAiProvider, List<String>> = emptyMap(),
    val isFetchingModels: Boolean = false,
    val fetchModelsError: String? = null,
    // Backup & Restore
    val isBackupBusy: Boolean = false,
    // Journal AI chat & takeaway state
    val isStreamingReply: Boolean = false,
    val streamingReplyText: String = "",
    val streamingSource: AiEngineSource? = null,
    val streamingModelLabel: String = "",
    val journalAiError: String? = null,
    val journalSuggestNanoDownload: Boolean = false,
    val journalSuggestCustomSetup: Boolean = false,
    val isGeneratingSummary: Boolean = false,
    // Insights & Trends
    val trendWindowDays: Int = 14,
    val isAnalyzingTrends: Boolean = false,
    val trendInsight: TrendInsight? = null,
    val trendError: String? = null,
    val trendSuggestCustomSetup: Boolean = false,
    // Export & Feedback
    val isExporting: Boolean = false,
    val isJournalAutoExporting: Boolean = false,
    val isScreeningsAutoExporting: Boolean = false,
    // In-App Updates (v0.0.12)
    val updateChannel: UpdateChannel = UpdateChannel.GITHUB,
    val appUpdateState: AppUpdateUiState = AppUpdateUiState.Idle,
    // Onboarding (v0.1.0)
    val isOnboardingVisible: Boolean = false,
    val isOnboardingRerun: Boolean = false,
    val hasEvaluatedOnboarding: Boolean = false,
    // Notification Permission State
    val notificationPermissionStatus: NotificationPermissionStatus = NotificationPermissionStatus.GRANTED,
    val snackbarMessage: String? = null
) {
    val todayCheckIns: List<TemperatureCheck>
        get() = allCheckIns.filter { it.dateKey == todayKey }

    val todayDailyEntry: DailyEntry?
        get() = allDailyEntries.firstOrNull { it.dateKey == todayKey }

    val effectiveJournalDateKey: String
        get() = selectedJournalDateKey ?: todayKey

    val selectedJournalDailyEntry: DailyEntry?
        get() = allDailyEntries.firstOrNull { it.dateKey == effectiveJournalDateKey }

    val selectedJournalCheckIns: List<TemperatureCheck>
        get() = allCheckIns.filter { it.dateKey == effectiveJournalDateKey }

    val selectedDateJournalEntries: List<JournalEntry>
        get() = allJournalEntries
            .filter { it.dateKey == effectiveJournalDateKey }
            .sortedByDescending { it.createdAtMillis }

    val activeJournalEntry: JournalEntry?
        get() = activeJournalEntryId?.let { id -> allJournalEntries.firstOrNull { it.id == id } }

    val activeEntryMessages: List<JournalChatMessage>
        get() = activeJournalEntryId?.let { id ->
            allChatMessages.filter { it.entryId == id }.sortedBy { it.createdAtMillis }
        }.orEmpty()

    val journalEntryDates: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        allJournalEntries.map { it.dateKey }.distinct().sortedDescending()
    }

    val messagesByEntryId: Map<String, List<JournalChatMessage>> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        allChatMessages.groupBy { it.entryId }
    }

    fun promptGroupsForDate(dateKey: String): List<JournalPromptCategoryGroup> {
        val dayChecks = allCheckIns.filter { it.dateKey == dateKey }
        val dayEntry = allDailyEntries.firstOrNull { it.dateKey == dateKey }
        return PromptCatalogEngine.buildGroupedPrompts(
            dayChecks = dayChecks,
            dayEntry = dayEntry,
            recentChecksFallback = allCheckIns.take(5)
        )
    }

    val dynamicStarterPrompts: List<String>
        get() = OfflineReflectionEngine.generateStarterPrompts(
            focus = selectedReflectionFocus,
            dayEntry = selectedJournalDailyEntry,
            dayChecks = selectedJournalCheckIns,
            memory = offlineMemory
        )

    val customFeelings: List<CustomItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        customItems.filter { it.itemType == CustomItemType.FEELING }
    }

    val customFactors: List<CustomItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        customItems.filter { it.itemType == CustomItemType.FACTOR }
    }

    val allFeelingsCatalog: List<FeelingItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val custom = customFeelings.map {
            FeelingItem(
                name = it.name,
                definition = it.definition,
                isCustom = true,
                customItemId = it.id
            )
        }
        (custom + bundledFeelings).distinctBy { it.name.lowercase(Locale.US) }
    }

    val allContributingFactors: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val custom = customFactors.map { it.name }
        (DefaultContributingFactors.standard + custom).distinctBy { it.lowercase(Locale.US) }
    }

    val recentFeelings: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val events = buildList {
            allCheckIns.forEach { add(it.loggedAtMillis to it.feelings) }
            allDailyEntries.forEach { add(it.updatedAtMillis to it.overallFeelings) }
        }.sortedByDescending { it.first }
        events.flatMap { it.second }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
            .take(8)
    }

    val recentFactors: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val events = buildList {
            allCheckIns.forEach { add(it.loggedAtMillis to it.factors) }
            allDailyEntries.forEach { add(it.updatedAtMillis to it.factors) }
        }.sortedByDescending { it.first }
        events.flatMap { it.second }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
            .take(8)
    }

    val latestPhq9: WellnessAssessment?
        get() = allAssessments.firstOrNull { it.type == AssessmentType.PHQ9 }

    val latestGad7: WellnessAssessment?
        get() = allAssessments.firstOrNull { it.type == AssessmentType.GAD7 }

    val daysSinceLastPhq9: Int?
        get() = latestPhq9?.let {
            TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - it.completedAtMillis).toInt().coerceAtLeast(0)
        }

    val daysSinceLastGad7: Int?
        get() = latestGad7?.let {
            TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - it.completedAtMillis).toInt().coerceAtLeast(0)
        }

    val isPhq9Due: Boolean
        get() = (daysSinceLastPhq9 == null) || (daysSinceLastPhq9!! >= 14)

    val isGad7Due: Boolean
        get() = (daysSinceLastGad7 == null) || (daysSinceLastGad7!! >= 14)

    val configuredApiKeyCount: Int
        get() = preferences.customProviders.values.count { it.hasApiKey }

    val totalSavedRecordCount: Int
        get() = allCheckIns.size + allDailyEntries.size + allJournalEntries.size + allAssessments.size + customItems.size

    val activeCustomBadgeText: String
        get() {
            val cfg = preferences.activeCustomConfig
            return if (cfg.isReady) {
                AiModelLabelFormatter.formatAgentModelLabel(
                    aiName = preferences.resolvedAiName,
                    engineSource = AiEngineSource.CUSTOM_BYOK,
                    rawModelId = cfg.modelId
                )
            } else {
                "${preferences.resolvedAiName} (${cfg.provider.shortName} · Setup Required)"
            }
        }

    val activeSimpleModelLabel: String
        get() = when (preferences.aiEngineMode) {
            AiEngineMode.OFF,
            AiEngineMode.LOCAL_OFFLINE_NO_NANO -> "AI Off"
            AiEngineMode.ON_DEVICE_ONLY -> when (nanoAvailability) {
                NanoAvailability.Available -> AiModelLabelFormatter.simpleModelName(AiEngineSource.ON_DEVICE_NANO)
                is NanoAvailability.Downloading -> "Downloading Gemini Nano…"
                NanoAvailability.Checking -> "Checking Gemini Nano…"
                else -> "Gemini Nano Unavailable"
            }
            AiEngineMode.AUTO_ON_DEVICE_FIRST -> when (nanoAvailability) {
                NanoAvailability.Available -> AiModelLabelFormatter.simpleModelName(AiEngineSource.ON_DEVICE_NANO)
                is NanoAvailability.Downloading -> "Downloading Gemini Nano…"
                NanoAvailability.Checking -> "Checking Gemini Nano…"
                else -> {
                    val cfg = preferences.activeCustomConfig
                    if (cfg.isReady) {
                        AiModelLabelFormatter.simpleModelName(AiEngineSource.CUSTOM_BYOK, cfg.modelId)
                    } else {
                        "Setup Required"
                    }
                }
            }
            AiEngineMode.CUSTOM_BYOK -> {
                val cfg = preferences.activeCustomConfig
                if (cfg.isReady) {
                    AiModelLabelFormatter.simpleModelName(AiEngineSource.CUSTOM_BYOK, cfg.modelId)
                } else {
                    "Setup Required"
                }
            }
        }

    val activeConversationSpeakerLabel: String
        get() = if (!preferences.isAiEnabled) {
            "AI Off"
        } else {
            "${preferences.resolvedAiName} ($activeSimpleModelLabel)"
        }

    val activeAiBadgeText: String
        get() = activeConversationSpeakerLabel

    val activeTrendInsightBadgeText: String
        get() {
            if (!preferences.isAiEnabled) {
                return "AI Disabled · Re-enable in Settings to analyze trends"
            }
            val insight = trendInsight
            return if (insight != null) {
                AiModelLabelFormatter.formatSpeakerLabel(
                    aiName = preferences.resolvedAiName,
                    modelLabel = insight.customModelLabel.orEmpty(),
                    engineSource = insight.engineSource
                )
            } else {
                activeAiBadgeText
            }
        }
}

class SonderViewModel(private val application: Application) : ViewModel() {

    private val repository = SonderRepository(application)
    private val prefsRepository = PreferencesRepository(application)
    private val aiEngine = WellnessAiEngine()
    private val updateChannel: UpdateChannel = InstallerDetector.detectChannel(application)
    private val playUpdateClient: PlayStoreUpdateClient? =
        if (updateChannel == UpdateChannel.PLAY_STORE) runCatching { PlayStoreUpdateClient(application) }.getOrNull() else null
    private var hasSyncedInitialReminders = false
    private var hasRunAutoUpdateCheckThisSession = false
    private var githubDownloadJob: Job? = null
    private val githubDownloadCancelled = AtomicBoolean(false)

    private val playInstallStateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            val currentInfo = when (val cur = _uiState.value.appUpdateState) {
                is AppUpdateUiState.UpdateAvailable -> cur.info
                is AppUpdateUiState.Downloading -> cur.info
                else -> AppUpdateInfo(
                    versionName = "New version",
                    channel = UpdateChannel.PLAY_STORE
                )
            }
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateUiState.ReadyToInstall(
                        info = currentInfo,
                        isPlayFlexibleDownloaded = true
                    )
                )
            }
            showMessage("Update downloaded. Tap Restart in About to finish installing.")
        } else if (state.installStatus() == InstallStatus.DOWNLOADING) {
            val total = state.totalBytesToDownload().coerceAtLeast(0L)
            val downloaded = state.bytesDownloaded().coerceAtLeast(0L)
            val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 99) else 0
            val currentInfo = when (val cur = _uiState.value.appUpdateState) {
                is AppUpdateUiState.UpdateAvailable -> cur.info
                is AppUpdateUiState.Downloading -> cur.info
                else -> AppUpdateInfo(
                    versionName = "New version",
                    channel = UpdateChannel.PLAY_STORE
                )
            }
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateUiState.Downloading(
                        info = currentInfo,
                        progressPercent = pct,
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                )
            }
        }
    }

    private val _uiState = MutableStateFlow(
        SonderUiState(
            todayKey = repository.todayKey(),
            deviceAuthCapability = DeviceSecurityHelper.inspectCapability(application),
            updateChannel = updateChannel
        )
    )
    val uiState: StateFlow<SonderUiState> = _uiState.asStateFlow()

    val quickPickFeelings: List<FeelingItem>
        get() = repository.catalogRepository.resolveQuickPicks(_uiState.value.allFeelingsCatalog)

    init {
        observeLocalData()
        observeJournalData()
        observeOfflineMemory()
        loadBundledCatalog()
        refreshNanoStatus()
        refreshNotificationPermissionStatus()
        playUpdateClient?.registerListener(playInstallStateListener)
        viewModelScope.launch(Dispatchers.IO) {
            GitHubUpdateClient.cleanupStaleApks(application)
        }
    }

    private fun observeLocalData() {
        viewModelScope.launch {
            combine(
                repository.allCheckIns,
                repository.allDailyEntries,
                repository.allAssessments,
                repository.customItems,
                prefsRepository.preferencesFlow
            ) { checkIns, entries, assessments, customs, prefs ->
                FiveTuple(checkIns, entries, assessments, customs, prefs)
            }.collect { (checkIns, entries, assessments, customs, prefs) ->
                if (!hasSyncedInitialReminders) {
                    hasSyncedInitialReminders = true
                    runCatching { ReminderScheduler.syncAllReminders(application, prefs) }
                    runCatching { AutoBackupScheduler.syncSchedule(application, prefs.autoBackupSettings) }
                    runCatching {
                        AutoReportExportScheduler.syncAll(
                            application,
                            prefs.journalAutoExportSettings,
                            prefs.screeningsAutoExportSettings
                        )
                    }
                }
                val notifStatus = NotificationPermissionHelper.checkStatus(
                    context = application,
                    hasRequestedBefore = prefs.notificationPermissionRequested
                )
                _uiState.update { prev ->
                    val shouldLockInitially = !prev.hasEvaluatedInitialLock && prefs.isAppLockEnabled
                    val nextJournalCount = prev.allJournalEntries.size
                    val totalExistingRecords = checkIns.size + entries.size + assessments.size + nextJournalCount
                    val shouldShowOnboarding = if (!prev.hasEvaluatedOnboarding) {
                        OnboardingEligibility.shouldAutoShow(
                            onboardingCompleted = prefs.onboardingCompleted,
                            lastSeenReleaseNotesVersionCode = prefs.lastSeenReleaseNotesVersionCode,
                            totalExistingRecords = totalExistingRecords
                        )
                    } else {
                        prev.isOnboardingVisible
                    }
                    prev.copy(
                        todayKey = repository.todayKey(),
                        allCheckIns = checkIns,
                        allDailyEntries = entries,
                        allAssessments = assessments,
                        customItems = customs,
                        preferences = prefs,
                        notificationPermissionStatus = notifStatus,
                        isLocked = if (!prev.hasEvaluatedInitialLock) shouldLockInitially else prev.isLocked,
                        hasEvaluatedInitialLock = true,
                        isOnboardingVisible = shouldShowOnboarding,
                        hasEvaluatedOnboarding = true
                    )
                }
            }
        }
    }

    fun openOnboardingRerun() {
        _uiState.update {
            it.copy(isOnboardingVisible = true, isOnboardingRerun = true)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefsRepository.setOnboardingCompleted(true)
            _uiState.update {
                it.copy(isOnboardingVisible = false, isOnboardingRerun = false)
            }
        }
    }

    fun dismissOnboardingRerun() {
        val wasRerun = _uiState.value.isOnboardingRerun
        viewModelScope.launch {
            if (!wasRerun) {
                prefsRepository.setOnboardingCompleted(true)
            }
            _uiState.update {
                it.copy(isOnboardingVisible = false, isOnboardingRerun = false)
            }
        }
    }

    private fun observeJournalData() {
        viewModelScope.launch {
            combine(
                repository.allJournalEntries,
                repository.allChatMessages
            ) { entries, messages ->
                entries to messages
            }.collect { (entries, messages) ->
                _uiState.update { prev ->
                    val activeStillExists = prev.activeJournalEntryId == null ||
                        entries.any { it.id == prev.activeJournalEntryId }
                    val hideAutoOnboarding = entries.isNotEmpty() &&
                        prev.isOnboardingVisible &&
                        !prev.isOnboardingRerun
                    prev.copy(
                        allJournalEntries = entries,
                        allChatMessages = messages,
                        activeJournalEntryId = if (activeStillExists) prev.activeJournalEntryId else null,
                        isOnboardingVisible = if (hideAutoOnboarding) false else prev.isOnboardingVisible
                    )
                }
            }
        }
    }

    private fun observeOfflineMemory() {
        viewModelScope.launch {
            prefsRepository.offlineMemoryFlow.collect { memory ->
                _uiState.update { it.copy(offlineMemory = memory) }
            }
        }
    }

    private fun loadBundledCatalog() {
        viewModelScope.launch {
            val catalog = repository.loadBundledFeelings()
            _uiState.update { it.copy(bundledFeelings = catalog) }
        }
    }

    fun refreshDeviceAuthCapability() {
        _uiState.update {
            it.copy(deviceAuthCapability = DeviceSecurityHelper.inspectCapability(application))
        }
    }

    fun refreshNotificationPermissionStatus(hasRequestedOverride: Boolean? = null) {
        _uiState.update { prev ->
            val requested = hasRequestedOverride ?: prev.preferences.notificationPermissionRequested
            prev.copy(
                notificationPermissionStatus = NotificationPermissionHelper.checkStatus(
                    context = application,
                    hasRequestedBefore = requested
                )
            )
        }
    }

    fun markNotificationPermissionRequested() {
        viewModelScope.launch {
            prefsRepository.setNotificationPermissionRequested(true)
        }
    }

    fun refreshNanoStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(nanoAvailability = NanoAvailability.Checking) }
            val status = aiEngine.checkNanoStatus()
            _uiState.update { it.copy(nanoAvailability = status) }
            // Enforce v0.0.8 behavior: AI stays OFF unless Gemini Nano is available or a BYOK key is configured.
            val prefs = prefsRepository.preferencesFlow.first()
            val nanoReady = status == NanoAvailability.Available
            val hasByok = prefs.hasAnyByokKey
            if (prefs.aiEngineMode == AiEngineMode.LOCAL_OFFLINE_NO_NANO ||
                (prefs.aiEngineMode == AiEngineMode.ON_DEVICE_ONLY && !nanoReady) ||
                (prefs.aiEngineMode == AiEngineMode.AUTO_ON_DEVICE_FIRST && !nanoReady && !hasByok)
            ) {
                prefsRepository.setAiEngineMode(AiEngineMode.OFF)
            }
        }
    }

    fun downloadNanoModel() {
        viewModelScope.launch {
            aiEngine.downloadNanoModel().collect { status ->
                _uiState.update { it.copy(nanoAvailability = status) }
                if (status == NanoAvailability.Available) {
                    showMessage("Gemini Nano is ready for offline journaling.")
                }
            }
        }
    }

    // --- Journal Navigation & Multi-Style CRUD ---

    fun openJournalArchive() {
        _uiState.update {
            it.copy(
                selectedJournalDateKey = null,
                activeJournalEntryId = null,
                journalAiError = null
            )
        }
    }

    fun openJournalDate(dateKey: String) {
        _uiState.update {
            it.copy(
                selectedJournalDateKey = dateKey,
                activeJournalEntryId = null,
                journalAiError = null
            )
        }
    }

    fun openJournalEntry(entryId: String, dateKey: String) {
        _uiState.update {
            it.copy(
                selectedJournalDateKey = dateKey,
                activeJournalEntryId = entryId,
                journalAiError = null
            )
        }
    }

    fun closeJournalEntry() {
        _uiState.update {
            it.copy(
                activeJournalEntryId = null,
                journalAiError = null
            )
        }
    }

    fun createJournalEntry(
        dateKey: String,
        style: JournalStyle,
        title: String = "",
        onCreated: (JournalEntry) -> Unit = {}
    ) {
        if (style.requiresAi && !_uiState.value.preferences.isAiEnabled) {
            showMessage("AI is turned off. Re-enable AI in Settings to start a Conversational entry.")
            return
        }
        viewModelScope.launch {
            val created = repository.createJournalEntry(
                dateKey = dateKey,
                style = style,
                title = title
            )
            _uiState.update {
                it.copy(
                    selectedJournalDateKey = dateKey,
                    activeJournalEntryId = created.id,
                    journalAiError = null
                )
            }
            onCreated(created)
        }
    }

    fun updateJournalEntry(entry: JournalEntry, showToast: Boolean = true) {
        viewModelScope.launch {
            repository.updateJournalEntry(entry)
            if (showToast) {
                showMessage("Journal entry saved.")
            }
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteJournalEntry(entryId)
            _uiState.update { prev ->
                prev.copy(
                    activeJournalEntryId = if (prev.activeJournalEntryId == entryId) null else prev.activeJournalEntryId
                )
            }
            showMessage("Journal entry deleted.")
        }
    }

    fun setReflectionFocus(focus: ReflectionFocus) {
        _uiState.update { it.copy(selectedReflectionFocus = focus) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // --- Robust App Lock (Biometrics / Device Credential + Hardened PIN) ---

    fun lockIfEnabled() {
        if (_uiState.value.preferences.isAppLockEnabled) {
            _uiState.update { it.copy(isLocked = true) }
        }
    }

    fun unlock() {
        _uiState.update {
            it.copy(
                isLocked = false,
                pinFailedAttempts = 0,
                pinLockoutUntilMillis = 0L
            )
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val now = System.currentTimeMillis()
        if (now < _uiState.value.pinLockoutUntilMillis) return false
        val ok = prefsRepository.verifyPin(pin)
        if (ok) {
            _uiState.update { it.copy(pinFailedAttempts = 0, pinLockoutUntilMillis = 0L) }
        } else {
            _uiState.update { prev ->
                val attempts = prev.pinFailedAttempts + 1
                val lockout = if (attempts >= 5) System.currentTimeMillis() + 30_000L else 0L
                prev.copy(pinFailedAttempts = attempts, pinLockoutUntilMillis = lockout)
            }
        }
        return ok
    }

    fun setAppLockMethod(method: AppLockMethod) {
        viewModelScope.launch {
            prefsRepository.setAppLockMethod(method)
            val msg = when (method) {
                AppLockMethod.NONE -> "App Lock disabled."
                AppLockMethod.DEVICE_SECURITY -> "Device Security lock enabled."
                AppLockMethod.APP_PIN -> "4-digit Passcode lock enabled."
                AppLockMethod.DEVICE_AND_PIN -> "Device Security + Passcode fallback enabled."
            }
            showMessage(msg)
        }
    }

    fun setHideContentInRecents(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setHideContentInRecents(enabled)
        }
    }

    fun markReleaseNotesSeen(versionCode: Int) {
        viewModelScope.launch {
            prefsRepository.setLastSeenReleaseNotesVersionCode(versionCode)
        }
    }

    fun setPin(pin: String, targetMethod: AppLockMethod = AppLockMethod.APP_PIN) {
        viewModelScope.launch {
            prefsRepository.setPin(pin, targetMethod)
            showMessage(
                if (targetMethod == AppLockMethod.DEVICE_AND_PIN) {
                    "Device Security + 4-digit passcode saved."
                } else {
                    "4-digit passcode protection enabled."
                }
            )
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            prefsRepository.setAppLockMethod(AppLockMethod.NONE)
            _uiState.update { it.copy(isLocked = false) }
            showMessage("App Lock disabled.")
        }
    }

    // --- Custom AI Model (BYOK) & Live Model Discovery ---

    fun selectActiveCustomProvider(provider: CustomAiProvider) {
        viewModelScope.launch {
            val cfg = _uiState.value.preferences.customProviders[provider]
            val isConfigured = cfg?.hasApiKey == true ||
                (provider.requiresCustomBaseUrl && cfg?.customBaseUrl?.trim()?.startsWith("https://") == true)
            if (!isConfigured) {
                showMessage("Add an API key and save ${provider.shortName} before setting it as active.")
                return@launch
            }
            prefsRepository.setActiveCustomProvider(provider)
            _uiState.update { it.copy(customTestResult = null, fetchModelsError = null) }
        }
    }

    fun clearCustomTestResult() {
        _uiState.update { it.copy(customTestResult = null) }
    }

    fun clearFetchModelsError() {
        _uiState.update { it.copy(fetchModelsError = null) }
    }

    fun fetchProviderModels(
        provider: CustomAiProvider,
        customBaseUrl: String,
        enteredApiKey: String
    ) {
        if (_uiState.value.isFetchingModels) return
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingModels = true, fetchModelsError = null) }
            try {
                val effectiveKey = enteredApiKey.trim().ifEmpty {
                    prefsRepository.getDecryptedApiKey(provider)
                }
                val baseUrl = if (provider.requiresCustomBaseUrl) {
                    customBaseUrl.trim().trimEnd('/')
                } else {
                    provider.defaultBaseUrl
                }
                val result = CustomAiModelClient.fetchAvailableModels(
                    provider = provider,
                    baseUrl = baseUrl,
                    apiKey = effectiveKey
                )
                result.onSuccess { models ->
                    _uiState.update { prev ->
                        prev.copy(
                            fetchedModelsByProvider = prev.fetchedModelsByProvider + (provider to models),
                            fetchModelsError = null
                        )
                    }
                    showMessage("Loaded ${models.size} selectable model(s) for ${provider.displayName}.")
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(fetchModelsError = err.localizedMessage ?: "Couldn't load models from ${provider.displayName}.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(fetchModelsError = e.localizedMessage ?: "Couldn't load models.")
                }
            } finally {
                _uiState.update { it.copy(isFetchingModels = false) }
            }
        }
    }

    fun saveCustomProviderConfig(
        provider: CustomAiProvider,
        modelId: String,
        customBaseUrl: String,
        newApiKey: String?,
        activateImmediately: Boolean,
        tuning: CustomProviderTuning? = null
    ) {
        viewModelScope.launch {
            try {
                if (provider.requiresCustomBaseUrl) {
                    CustomAiModelClient.validateHttpsBaseUrl(customBaseUrl)
                }
                prefsRepository.saveCustomProviderConfig(
                    provider = provider,
                    modelId = modelId,
                    customBaseUrl = customBaseUrl,
                    newApiKey = newApiKey,
                    activateImmediately = activateImmediately,
                    tuning = tuning
                )
                _uiState.update {
                    it.copy(
                        journalSuggestCustomSetup = false,
                        trendSuggestCustomSetup = false,
                        customTestResult = null
                    )
                }
                val aiName = _uiState.value.preferences.resolvedAiName
                val cleanModelId = modelId.trim().ifBlank { provider.presetModels.first() }
                val cleanSimple = AiModelLabelFormatter.simpleModelName(AiEngineSource.CUSTOM_BYOK, cleanModelId)
                val suffix = if (activateImmediately) " activated." else " saved locally."
                showMessage("$aiName ($cleanSimple)$suffix")
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Couldn't save custom provider settings.")
            }
        }
    }

    fun clearCustomProviderApiKey(provider: CustomAiProvider) {
        viewModelScope.launch {
            prefsRepository.clearCustomProviderApiKey(provider)
            _uiState.update { prev ->
                prev.copy(
                    customTestResult = null,
                    fetchedModelsByProvider = prev.fetchedModelsByProvider - provider
                )
            }
            showMessage("Removed saved API key for ${provider.displayName}.")
        }
    }

    fun testCustomProviderConnection(
        provider: CustomAiProvider,
        modelId: String,
        customBaseUrl: String,
        enteredApiKey: String,
        tuning: CustomProviderTuning = CustomProviderTuning()
    ) {
        if (_uiState.value.isTestingCustomConnection) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingCustomConnection = true, customTestResult = null) }
            try {
                val effectiveKey = enteredApiKey.trim().ifEmpty {
                    prefsRepository.getDecryptedApiKey(provider)
                }
                val baseUrl = if (provider.requiresCustomBaseUrl) {
                    customBaseUrl.trim().trimEnd('/')
                } else {
                    provider.defaultBaseUrl
                }
                val req = ResolvedCustomModelRequest(
                    provider = provider,
                    modelId = modelId.trim().ifBlank { provider.presetModels.first() },
                    baseUrl = baseUrl,
                    apiKey = effectiveKey,
                    tuning = tuning
                )
                val res = CustomAiModelClient.testConnection(req)
                res.onSuccess { msg ->
                    _uiState.update { it.copy(customTestResult = CustomTestResult(true, msg)) }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            customTestResult = CustomTestResult(
                                false,
                                err.localizedMessage ?: "Connection test failed."
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        customTestResult = CustomTestResult(
                            false,
                            e.localizedMessage ?: "Connection test failed."
                        )
                    )
                }
            } finally {
                _uiState.update { it.copy(isTestingCustomConnection = false) }
            }
        }
    }

    // --- Unified Local Backup & Restore (.sonderbackup) ---

    suspend fun prepareFullBackupFile(
        encrypted: Boolean,
        passphrase: String?,
        includeApiKeys: Boolean,
        saveAsDefaultPassphrase: Boolean = false
    ): PreparedExportFile = withContext(Dispatchers.IO) {
        _uiState.update { it.copy(isBackupBusy = true) }
        try {
            if (encrypted && saveAsDefaultPassphrase && !passphrase.isNullOrBlank()) {
                prefsRepository.saveBackupPassphrase(passphrase)
            }
            val json = repository.createFullBackupJson(
                prefsRepository = prefsRepository,
                encrypted = encrypted,
                passphrase = passphrase,
                includeApiKeys = includeApiKeys
            )
            val stamp = LocalDate.now().format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))
            val modeSlug = if (encrypted) "Encrypted" else "Unencrypted"
            PreparedExportFile(
                fileName = "Sonder_Backup_${modeSlug}_${stamp}.sonderbackup",
                mimeType = "application/json",
                bytes = json.toByteArray(Charsets.UTF_8)
            )
        } finally {
            _uiState.update { it.copy(isBackupBusy = false) }
        }
    }

    suspend fun getSavedBackupPassphrase(): String =
        withContext(Dispatchers.IO) { prefsRepository.getDecryptedBackupPassphrase() }

    suspend fun verifySavedBackupPassphrase(candidate: String): Boolean =
        withContext(Dispatchers.IO) { prefsRepository.verifySavedBackupPassphrase(candidate) }

    fun saveDefaultBackupPassphrase(passphrase: String) {
        viewModelScope.launch {
            runCatching {
                prefsRepository.saveBackupPassphrase(passphrase)
            }.onSuccess {
                showMessage("Backup passphrase saved securely on this device.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Couldn't save backup passphrase.")
            }
        }
    }

    fun clearDefaultBackupPassphrase() {
        viewModelScope.launch {
            prefsRepository.clearBackupPassphrase()
            val updatedPrefs = prefsRepository.preferencesFlow.first()
            AutoBackupScheduler.syncSchedule(application, updatedPrefs.autoBackupSettings)
            showMessage("Saved backup passphrase removed.")
        }
    }

    fun updateAutoBackupSettings(settings: AutoBackupSettings) {
        viewModelScope.launch {
            val currentPrefs = prefsRepository.preferencesFlow.first()
            val normalized = if (settings.enabled && settings.encrypted && !currentPrefs.hasSavedBackupPassphrase) {
                settings.copy(enabled = false)
            } else {
                settings
            }
            prefsRepository.saveAutoBackupSettings(normalized)
            AutoBackupScheduler.syncSchedule(application, normalized)
            if (settings.enabled && settings.encrypted && !currentPrefs.hasSavedBackupPassphrase) {
                showMessage("Set a saved backup passphrase before enabling encrypted automated backups.")
            }
        }
    }

    fun setAutoBackupFolder(uriString: String, displayName: String) {
        viewModelScope.launch {
            prefsRepository.setAutoBackupFolder(uriString, displayName)
            val updatedPrefs = prefsRepository.preferencesFlow.first()
            AutoBackupScheduler.syncSchedule(application, updatedPrefs.autoBackupSettings)
            showMessage("Automated backup folder set to $displayName.")
        }
    }

    fun runAutoBackupNow() {
        if (_uiState.value.isBackupBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBackupBusy = true) }
            try {
                val result = withContext(Dispatchers.IO) {
                    AutoBackupEngine.runBackup(application, requireEnabled = false)
                }
                when (result) {
                    is AutoBackupExecutionResult.Success -> showMessage(result.message)
                    is AutoBackupExecutionResult.Skipped -> showMessage(result.reason)
                    is AutoBackupExecutionResult.Failure -> showMessage(result.reason)
                }
            } finally {
                _uiState.update { it.copy(isBackupBusy = false) }
            }
        }
    }

    fun inspectBackupFile(rawJson: String): Result<BackupEnvelopeHeader> = runCatching {
        BackupManager.inspectBackupHeader(rawJson)
    }

    fun restoreFullBackup(
        rawJson: String,
        passphrase: String?,
        conflictMode: BackupRestoreConflictMode
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBackupBusy = true) }
            try {
                val summary = withContext(Dispatchers.IO) {
                    repository.restoreFullBackup(
                        rawJson = rawJson,
                        passphrase = passphrase,
                        conflictMode = conflictMode,
                        prefsRepository = prefsRepository
                    )
                }
                val restoredPrefs = prefsRepository.preferencesFlow.first()
                ReminderScheduler.syncAllReminders(application, restoredPrefs)
                AutoBackupScheduler.syncSchedule(application, restoredPrefs.autoBackupSettings)
                AutoReportExportScheduler.syncAll(
                    application,
                    restoredPrefs.journalAutoExportSettings,
                    restoredPrefs.screeningsAutoExportSettings
                )

                val keyNote = if (summary.apiKeysRestored > 0) {
                    " & ${summary.apiKeysRestored} API key(s)"
                } else ""
                val modeLabel = if (conflictMode == BackupRestoreConflictMode.REPLACE_ALL) {
                    "Replaced device data with"
                } else {
                    "Merged"
                }
                showMessage("$modeLabel ${summary.totalRecords} record(s), preferences$keyNote.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Couldn't restore backup file. Check the file or passphrase.")
            } finally {
                _uiState.update { it.copy(isBackupBusy = false) }
            }
        }
    }

    // --- Check-Ins & Custom Items ---

    fun saveTemperatureCheck(
        moodLevel: Int,
        temperature: Int,
        feelings: List<String>,
        factors: List<String>,
        note: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveTemperatureCheck(
                moodLevel = moodLevel,
                temperature = temperature,
                feelings = feelings,
                factors = factors,
                note = note
            )
            showMessage("Temperature check saved.")
            onSaved()
        }
    }

    fun deleteTemperatureCheck(id: String) {
        viewModelScope.launch {
            repository.deleteTemperatureCheck(id)
            showMessage("Check-in removed.")
        }
    }

    fun saveEndOfDayCheckIn(
        overallMoodLevel: Int,
        overallFeelings: List<String>,
        factors: List<String>,
        reflectionNote: String,
        segueToAiJournal: Boolean,
        onComplete: (openedJournal: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val today = repository.todayKey()
            val entry = repository.saveEndOfDayEntry(
                dateKey = today,
                overallMoodLevel = overallMoodLevel,
                overallFeelings = overallFeelings,
                factors = factors,
                reflectionNote = reflectionNote
            )
            val canSegueAi = segueToAiJournal && _uiState.value.preferences.isAiEnabled
            if (canSegueAi) {
                val journalEntry = repository.createJournalEntry(
                    dateKey = today,
                    style = JournalStyle.CONVERSATIONAL,
                    title = "End-of-Day Reflection"
                )
                _uiState.update {
                    it.copy(
                        selectedJournalDateKey = today,
                        activeJournalEntryId = journalEntry.id,
                        journalAiError = null
                    )
                }
                onComplete(true)
                triggerEndOfDayJournalOpening(journalEntry.id, today, entry)
            } else {
                showMessage("End-of-day check-in saved.")
                onComplete(false)
            }
        }
    }

    private fun triggerEndOfDayJournalOpening(entryId: String, dateKey: String, entry: DailyEntry) {
        val state = _uiState.value
        if (state.isStreamingReply || !state.preferences.isAiEnabled) return

        val openingSeed = buildString {
            append("I just finished my end-of-day check-in. ")
            append("Overall my day felt ${MoodSmiley.fromLevel(entry.overallMoodLevel).label} (${entry.overallMoodLevel}/5). ")
            if (entry.overallFeelings.isNotEmpty()) {
                append("Key feelings: ${entry.overallFeelings.joinToString(", ")}. ")
            }
            if (entry.factors.isNotEmpty()) {
                append("Contributing factors: ${entry.factors.joinToString(", ")}. ")
            }
            if (entry.reflectionNote.isNotBlank()) {
                append("Note: \"${entry.reflectionNote}\". ")
            }
            append("Please acknowledge what stood out from today's temperature checks and feelings, and ask 1 or 2 gentle, meaningful journaling questions to help me reflect.")
        }

        viewModelScope.launch {
            val history = repository.getChatMessagesForEntry(entryId)
            val contextPrompt = buildDayContextPrompt(dateKey)
            streamModelResponse(
                entryId = entryId,
                dateKey = dateKey,
                contextPrompt = contextPrompt,
                history = history,
                userPrompt = openingSeed
            )
        }
    }

    fun sendJournalMessage(entryId: String, dateKey: String, userText: String) {
        val trimmed = userText.trim()
        val state = _uiState.value
        if (trimmed.isEmpty() || state.isStreamingReply) return
        if (!state.preferences.isAiEnabled) {
            showMessage("AI is turned off. Re-enable AI in Settings to continue this conversation.")
            return
        }

        viewModelScope.launch {
            val historyBefore = repository.getChatMessagesForEntry(entryId)
            repository.appendChatMessage(
                entryId = entryId,
                dateKey = dateKey,
                role = "user",
                engineSource = AiEngineSource.MANUAL,
                text = trimmed
            )
            val contextPrompt = buildDayContextPrompt(dateKey)
            streamModelResponse(
                entryId = entryId,
                dateKey = dateKey,
                contextPrompt = contextPrompt,
                history = historyBefore,
                userPrompt = trimmed
            )
        }
    }

    fun saveManualJournalNote(entryId: String, dateKey: String, noteText: String) {
        val trimmed = noteText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.appendChatMessage(
                entryId = entryId,
                dateKey = dateKey,
                role = "user",
                engineSource = AiEngineSource.MANUAL,
                text = trimmed
            )
            showMessage("Note saved locally.")
        }
    }

    private suspend fun streamModelResponse(
        entryId: String,
        dateKey: String,
        contextPrompt: String,
        history: List<JournalChatMessage>,
        userPrompt: String
    ) {
        val state = _uiState.value
        val dayEntry = state.allDailyEntries.firstOrNull { it.dateKey == dateKey }
        val dayChecks = state.allCheckIns.filter { it.dateKey == dateKey }
        val selectedFeelingNames = (dayEntry?.overallFeelings.orEmpty() + dayChecks.flatMap { it.feelings })
            .distinct()
            .take(10)
        val feelingsWithDefinitions = repository.catalogRepository.definitionsFor(
            selectedFeelingNames,
            state.allFeelingsCatalog
        )

        val recentMessages = repository.getRecentModelMessages(12)
        val recentQuestions = recentMessages.mapNotNull { msg ->
            msg.text.split("\n")
                .map { it.trim() }
                .lastOrNull { it.contains("?") }
                ?: msg.text.takeLast(120).takeIf { it.isNotBlank() }
        }.distinct().take(6)

        val cutoff14 = LocalDate.now().minusDays(13).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val recentPattern = LocalPatternAnalyzer.analyze(
            checkIns = state.allCheckIns.filter { it.dateKey >= cutoff14 },
            dailyEntries = state.allDailyEntries.filter { it.dateKey >= cutoff14 },
            assessments = state.allAssessments.take(4),
            rangeLabel = "Last 14 Days"
        )
        val offlineMemory = prefsRepository.getOfflineMemory()
        val customRequest = if (
            state.preferences.aiEngineMode == AiEngineMode.CUSTOM_BYOK ||
            (state.preferences.aiEngineMode == AiEngineMode.AUTO_ON_DEVICE_FIRST && state.preferences.activeCustomConfig.isReady)
        ) {
            prefsRepository.resolveActiveCustomModelRequest()
        } else null

        _uiState.update {
            it.copy(
                isStreamingReply = true,
                streamingReplyText = "",
                streamingSource = null,
                streamingModelLabel = "",
                journalAiError = null,
                journalSuggestNanoDownload = false,
                journalSuggestCustomSetup = false
            )
        }

        var finalSource = AiEngineSource.CUSTOM_BYOK
        var finalModelLabel = ""
        var finalText = ""
        var finalPromptUsed: String? = null
        var finalSentContextData: String? = null
        var usedPromptId: String? = null
        var resolvedFocus: ReflectionFocus? = null
        var alreadySaved = false

        suspend fun persistCapturedReply(textToSave: String): Boolean {
            if (alreadySaved || textToSave.isBlank()) return false
            val persistedModelLabel = finalModelLabel.ifBlank {
                AiModelLabelFormatter.simpleModelName(finalSource, customRequest?.modelId)
            }
            val savedMsg = repository.appendChatMessage(
                entryId = entryId,
                dateKey = dateKey,
                role = "model",
                engineSource = finalSource,
                modelLabel = persistedModelLabel,
                text = textToSave,
                promptUsed = finalPromptUsed,
                sentContextData = finalSentContextData
            )
            alreadySaved = true
            runCatching {
                prefsRepository.recordOfflineUsage(
                    promptId = usedPromptId,
                    focusName = resolvedFocus?.name
                )
            }
            // Wait briefly for Room Flow to emit the saved message so the bubble never flashes away
            withTimeoutOrNull(1200L) {
                _uiState.first { ui -> ui.allChatMessages.any { it.id == savedMsg.id } }
            }
            return true
        }

        try {
            aiEngine.streamJournalReply(
                preference = state.preferences.aiEngineMode,
                customModelRequest = customRequest,
                dayContextPrompt = contextPrompt,
                dayEntry = dayEntry,
                dayChecks = dayChecks,
                feelingsWithDefinitions = feelingsWithDefinitions,
                history = history,
                recentModelQuestions = recentQuestions,
                selectedFocus = state.selectedReflectionFocus,
                patternSnapshot = recentPattern,
                offlineMemory = offlineMemory,
                userPrompt = userPrompt,
                aiAssistantName = state.preferences.resolvedAiName,
                allowEmojis = state.preferences.aiEmojiRepliesEnabled,
                userName = state.preferences.effectiveAiUserName
            ).collect { chunk ->
                finalSource = chunk.source
                if (chunk.modelLabel.isNotBlank()) finalModelLabel = chunk.modelLabel
                finalText = chunk.accumulatedText
                if (chunk.promptUsed != null) finalPromptUsed = chunk.promptUsed
                if (chunk.sentContextData != null) finalSentContextData = chunk.sentContextData
                if (chunk.usedPromptId != null) usedPromptId = chunk.usedPromptId
                if (chunk.resolvedFocus != null) resolvedFocus = chunk.resolvedFocus
                _uiState.update {
                    it.copy(
                        streamingSource = chunk.source,
                        streamingModelLabel = chunk.modelLabel,
                        streamingReplyText = chunk.accumulatedText
                    )
                }
            }
            if (finalText.isNotBlank()) {
                persistCapturedReply(finalText)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PartialStreamInterruptedException) {
            val captured = e.partialText.ifBlank { finalText }
            Log.w(TAG, "Stream interrupted after receiving ${captured.length} chars; auto-saving reply", e)
            val saved = runCatching { persistCapturedReply(captured) }.getOrDefault(false)
            if (saved) {
                showMessage("Reply saved — connection ended early.")
            } else {
                _uiState.update {
                    it.copy(journalAiError = e.localizedMessage ?: "Connection ended before the reply finished.")
                }
            }
        } catch (e: AiEngineUnavailableException) {
            if (finalText.isNotBlank()) {
                val saved = runCatching { persistCapturedReply(finalText) }.getOrDefault(false)
                if (saved) {
                    showMessage("Reply saved — connection ended early.")
                    return
                }
            }
            _uiState.update {
                it.copy(
                    journalAiError = e.message,
                    journalSuggestNanoDownload = e.suggestNanoDownload,
                    journalSuggestCustomSetup = e.suggestCustomSetup
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Journal AI reply failed", e)
            if (finalText.isNotBlank()) {
                val saved = runCatching { persistCapturedReply(finalText) }.getOrDefault(false)
                if (saved) {
                    showMessage("Reply saved — connection ended early.")
                } else {
                    _uiState.update {
                        it.copy(journalAiError = e.localizedMessage ?: "Couldn't finish saving the reply.")
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        journalAiError = e.localizedMessage ?: "Couldn't generate a reflection reply right now."
                    )
                }
            }
        } finally {
            _uiState.update {
                it.copy(
                    isStreamingReply = false,
                    streamingReplyText = "",
                    streamingSource = null,
                    streamingModelLabel = ""
                )
            }
        }
    }

    /**
     * Generates or refreshes the day-level takeaway across ALL journal entries (Conversational,
     * Open-Ended, Prompt-Based) and check-in data recorded on [dateKey]. Can be invoked repeatedly
     * whenever entries are added, edited, or deleted.
     */
    fun generateDayTakeaway(dateKey: String) {
        val state = _uiState.value
        if (state.isGeneratingSummary) return
        if (!state.preferences.isAiEnabled) {
            showMessage("AI is turned off. Re-enable AI in Settings to save or update a day takeaway.")
            return
        }

        val dayEntries = state.allJournalEntries.filter { it.dateKey == dateKey }
        val dayMessages = state.allChatMessages.filter { it.dateKey == dateKey }
        val dayEntry = state.allDailyEntries.firstOrNull { it.dateKey == dateKey }
        val dayChecks = state.allCheckIns.filter { it.dateKey == dateKey }

        if (dayEntries.isEmpty() && dayMessages.isEmpty() && dayChecks.isEmpty() && dayEntry == null) {
            showMessage("Add a journal entry or check-in for this day first.")
            return
        }

        val hadExistingTakeaway = !dayEntry?.aiSummary.isNullOrBlank()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingSummary = true,
                    journalAiError = null,
                    journalSuggestCustomSetup = false
                )
            }
            try {
                val contextPrompt = buildDayContextPrompt(dateKey)
                val customRequest = if (
                    state.preferences.aiEngineMode == AiEngineMode.CUSTOM_BYOK ||
                    (state.preferences.aiEngineMode == AiEngineMode.AUTO_ON_DEVICE_FIRST && state.preferences.activeCustomConfig.isReady)
                ) {
                    prefsRepository.resolveActiveCustomModelRequest()
                } else null
                val outcome = aiEngine.summarizeDayJournal(
                    preference = state.preferences.aiEngineMode,
                    customModelRequest = customRequest,
                    dayContextPrompt = contextPrompt,
                    dayEntry = dayEntry,
                    dayChecks = dayChecks,
                    dayJournalEntries = dayEntries,
                    messages = dayMessages,
                    aiAssistantName = state.preferences.resolvedAiName,
                    userName = state.preferences.effectiveAiUserName
                )
                val simpleModel = outcome.modelLabel.ifBlank {
                    AiModelLabelFormatter.simpleModelName(outcome.source, customRequest?.modelId)
                }
                repository.updateDailyAiSummary(
                    dateKey = dateKey,
                    aiSummary = outcome.summary,
                    promptUsed = outcome.promptUsed,
                    sentContextData = outcome.sentContextData,
                    engineSource = outcome.source.name,
                    modelLabel = simpleModel
                )
                val sourceLabel = AiModelLabelFormatter.formatSpeakerLabel(
                    aiName = state.preferences.resolvedAiName,
                    modelLabel = simpleModel,
                    engineSource = outcome.source
                )
                val verb = if (hadExistingTakeaway) "Updated" else "Saved"
                showMessage("$verb day takeaway · $sourceLabel.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiEngineUnavailableException) {
                _uiState.update {
                    it.copy(
                        journalAiError = e.message,
                        journalSuggestNanoDownload = e.suggestNanoDownload,
                        journalSuggestCustomSetup = e.suggestCustomSetup
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Day takeaway generation failed", e)
                showMessage(e.localizedMessage ?: "Couldn't generate day takeaway.")
            } finally {
                _uiState.update { it.copy(isGeneratingSummary = false) }
            }
        }
    }

    private fun buildDayContextPrompt(dateKey: String): String {
        val state = _uiState.value
        val checks = state.allCheckIns.filter { it.dateKey == dateKey }
        val dayEntry = state.allDailyEntries.firstOrNull { it.dateKey == dateKey }
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

        val selectedFeelingNames = (
            dayEntry?.overallFeelings.orEmpty() + checks.flatMap { it.feelings }
            ).distinct().take(10)

        val definitions = repository.catalogRepository.definitionsFor(
            selectedFeelingNames,
            state.allFeelingsCatalog
        )

        return buildString {
            appendLine("Date: $dateKey")
            if (dayEntry != null) {
                val mood = MoodSmiley.fromLevel(dayEntry.overallMoodLevel)
                appendLine("End-of-Day Overall Mood: ${mood.label} (${mood.level}/5)")
                if (dayEntry.overallFeelings.isNotEmpty()) {
                    appendLine("Overall Feelings: ${dayEntry.overallFeelings.joinToString(", ")}")
                }
                if (dayEntry.factors.isNotEmpty()) {
                    appendLine("End-of-Day Factors: ${dayEntry.factors.joinToString(", ")}")
                }
                if (dayEntry.reflectionNote.isNotBlank()) {
                    appendLine("End-of-Day Note: ${dayEntry.reflectionNote}")
                }
            }
            if (checks.isNotEmpty()) {
                appendLine("In-the-moment Temperature Checks today (${checks.size}):")
                checks.forEach { c ->
                    val mood = MoodSmiley.fromLevel(c.moodLevel)
                    appendLine(
                        "- ${timeFmt.format(Date(c.loggedAtMillis))}: ${mood.label} (${c.moodLevel}/5), " +
                            "Intensity ${c.temperature}/10, feelings=[${c.feelings.joinToString()}], " +
                            "factors=[${c.factors.joinToString()}]" +
                            if (c.note.isNotBlank()) ", note=\"${c.note}\"" else ""
                    )
                }
            }
            if (definitions.isNotEmpty()) {
                appendLine("Definitions of feelings the user chose today (from their feelings lexicon):")
                definitions.forEach { (name, def) ->
                    if (def.isNotBlank()) {
                        appendLine("- $name: ${def.take(180)}")
                    }
                }
            }
        }
    }

    fun addCustomFeeling(name: String, definition: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val duplicate = _uiState.value.customFeelings.any { it.name.equals(cleanName, ignoreCase = true) }
        if (duplicate) {
            showMessage("A custom feeling named \"$cleanName\" already exists.")
            return
        }
        viewModelScope.launch {
            repository.addCustomItem(
                itemType = CustomItemType.FEELING,
                name = cleanName,
                definition = definition
            )
            showMessage("Added custom feeling \"$cleanName\".")
        }
    }

    fun updateCustomFeeling(id: String, name: String, definition: String) {
        viewModelScope.launch {
            repository.updateCustomItem(id = id, name = name, definition = definition)
                .onSuccess { updated ->
                    showMessage("Updated custom feeling \"${updated.name}\". Past logs stay unchanged.")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Couldn't update custom feeling.")
                }
        }
    }

    fun deleteCustomFeeling(id: String) {
        viewModelScope.launch {
            val label = _uiState.value.customFeelings.firstOrNull { it.id == id }?.name
            repository.deleteCustomItem(id)
            showMessage(
                if (label != null) "Deleted \"$label\". Past logs stay unchanged."
                else "Custom feeling deleted."
            )
        }
    }

    fun addCustomFactor(name: String, definition: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val duplicate = _uiState.value.customFactors.any { it.name.equals(cleanName, ignoreCase = true) }
        if (duplicate) {
            showMessage("A custom factor named \"$cleanName\" already exists.")
            return
        }
        viewModelScope.launch {
            repository.addCustomItem(
                itemType = CustomItemType.FACTOR,
                name = cleanName,
                definition = definition
            )
            showMessage("Added custom factor \"$cleanName\".")
        }
    }

    fun updateCustomFactor(id: String, name: String, definition: String) {
        viewModelScope.launch {
            repository.updateCustomItem(id = id, name = name, definition = definition)
                .onSuccess { updated ->
                    showMessage("Updated custom factor \"${updated.name}\". Past logs stay unchanged.")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Couldn't update custom factor.")
                }
        }
    }

    fun deleteCustomFactor(id: String) {
        viewModelScope.launch {
            val label = _uiState.value.customFactors.firstOrNull { it.id == id }?.name
            repository.deleteCustomItem(id)
            showMessage(
                if (label != null) "Deleted \"$label\". Past logs stay unchanged."
                else "Custom factor deleted."
            )
        }
    }

    // --- Assessments (PHQ-9 & GAD-7) ---

    fun saveAssessment(
        type: AssessmentType,
        answers: List<Int>,
        difficultyAnswer: Int?,
        onSaved: (WellnessAssessment) -> Unit
    ) {
        viewModelScope.launch {
            val saved = repository.saveAssessment(
                type = type,
                answers = answers,
                difficultyAnswer = difficultyAnswer
            )
            onSaved(saved)
        }
    }

    // --- Mood Trend Analysis & Personalized Self-Care ---

    fun setTrendWindowDays(days: Int) {
        _uiState.update { it.copy(trendWindowDays = days) }
    }

    fun analyzeTrendsAndSelfCare() {
        val state = _uiState.value
        if (state.isAnalyzingTrends) return
        if (!state.preferences.isAiEnabled) {
            showMessage("AI features are turned off. Re-enable AI in Settings to run trend analysis.")
            return
        }
        val days = state.trendWindowDays
        val cutoffKey = LocalDate.now().minusDays((days - 1).toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val windowCheckIns = state.allCheckIns.filter { it.dateKey >= cutoffKey }
        val windowEntries = state.allDailyEntries.filter { it.dateKey >= cutoffKey }

        if (windowCheckIns.isEmpty() && windowEntries.isEmpty() && state.allAssessments.isEmpty()) {
            showMessage("Log a check-in or screening first so Sonder can analyze your trends.")
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzingTrends = true,
                    trendError = null,
                    trendSuggestCustomSetup = false
                )
            }
            try {
                val memory = prefsRepository.getOfflineMemory()
                val customRequest = if (
                    state.preferences.aiEngineMode == AiEngineMode.CUSTOM_BYOK ||
                    (state.preferences.aiEngineMode == AiEngineMode.AUTO_ON_DEVICE_FIRST && state.preferences.activeCustomConfig.isReady)
                ) {
                    prefsRepository.resolveActiveCustomModelRequest()
                } else null
                val outcome = aiEngine.analyzeTrendsAndSelfCare(
                    preference = state.preferences.aiEngineMode,
                    customModelRequest = customRequest,
                    checkIns = windowCheckIns,
                    dailyEntries = windowEntries,
                    assessments = state.allAssessments.take(6),
                    rangeLabel = "Last $days Days",
                    offlineMemory = memory,
                    aiAssistantName = state.preferences.resolvedAiName,
                    userName = state.preferences.effectiveAiUserName
                )
                if (outcome.usedAdviceIds.isNotEmpty()) {
                    prefsRepository.recordOfflineUsage(adviceIds = outcome.usedAdviceIds)
                }
                _uiState.update { it.copy(trendInsight = outcome.insight) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiEngineUnavailableException) {
                _uiState.update {
                    it.copy(
                        trendError = e.message,
                        trendSuggestCustomSetup = e.suggestCustomSetup
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Trend analysis failed", e)
                _uiState.update {
                    it.copy(trendError = e.localizedMessage ?: "Couldn't complete trend analysis right now.")
                }
            } finally {
                _uiState.update { it.copy(isAnalyzingTrends = false) }
            }
        }
    }

    // --- Preferences, Themes, AI Master Toggle & Flexible Reminders ---

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setColorPalette(palette: ColorPaletteTheme) {
        if (palette == ColorPaletteTheme.DYNAMIC_WALLPAPER &&
            android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S
        ) return
        viewModelScope.launch { prefsRepository.setColorPalette(palette) }
    }

    fun setUiStyle(style: AppUiStyle) {
        if (!style.isSupportedOn(android.os.Build.VERSION.SDK_INT)) return
        viewModelScope.launch {
            prefsRepository.setUiStyle(style)
        }
    }

    fun setGlassStyleConfig(config: GlassStyleConfig) {
        val clamped = config.clamped()
        _uiState.update { it.copy(preferences = it.preferences.copy(glassStyleConfig = clamped)) }
        viewModelScope.launch { prefsRepository.setGlassStyleConfig(clamped) }
    }

    fun resetGlassStyleConfig() {
        val style = _uiState.value.preferences.uiStyle
        val defaults = GlassStyleConfig.defaultFor(style)
        _uiState.update { it.copy(preferences = it.preferences.copy(glassStyleConfig = defaults)) }
        viewModelScope.launch { prefsRepository.resetGlassStyleConfig(style) }
    }

    fun setIncludePreReleaseUpdates(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setIncludePreReleaseUpdates(enabled) }
    }

    /**
     * Silently checks for updates once per 24h after app unlock.
     * When up-to-date, displays no popup—only updates the About status badge.
     */
    fun maybeAutoCheckForUpdates() {
        if (hasRunAutoUpdateCheckThisSession) return
        val lastCheck = _uiState.value.preferences.lastUpdateCheckAtMillis
        val now = System.currentTimeMillis()
        val intervalMs = 24L * 60L * 60L * 1000L
        hasRunAutoUpdateCheckThisSession = true
        if (lastCheck > 0L && (now - lastCheck) < intervalMs) {
            _uiState.update {
                if (it.appUpdateState is AppUpdateUiState.Idle) {
                    it.copy(appUpdateState = AppUpdateUiState.UpToDate(lastCheck, updateChannel))
                } else it
            }
            return
        }
        checkForUpdatesInternal(manual = false)
    }

    fun checkForUpdatesManually() {
        checkForUpdatesInternal(manual = true)
    }

    private fun checkForUpdatesInternal(manual: Boolean) {
        if (_uiState.value.appUpdateState is AppUpdateUiState.Checking ||
            _uiState.value.appUpdateState is AppUpdateUiState.Downloading
        ) return

        _uiState.update { it.copy(appUpdateState = AppUpdateUiState.Checking) }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (updateChannel == UpdateChannel.PLAY_STORE && playUpdateClient != null) {
                playUpdateClient.checkForUpdate()
                    .onSuccess { playInfo ->
                        prefsRepository.setLastUpdateCheckAtMillis(now)
                        when {
                            playUpdateClient.isFlexibleDownloaded(playInfo) -> {
                                _uiState.update {
                                    it.copy(
                                        appUpdateState = AppUpdateUiState.ReadyToInstall(
                                            info = playUpdateClient.toDomainInfo(playInfo),
                                            isPlayFlexibleDownloaded = true
                                        )
                                    )
                                }
                            }
                            playUpdateClient.isUpdateAvailable(playInfo) -> {
                                val domainInfo = playUpdateClient.toDomainInfo(playInfo)
                                _uiState.update { it.copy(appUpdateState = AppUpdateUiState.UpdateAvailable(domainInfo)) }
                                showMessage("A newer version of Sonder is available on Google Play.")
                            }
                            else -> {
                                _uiState.update {
                                    it.copy(appUpdateState = AppUpdateUiState.UpToDate(now, UpdateChannel.PLAY_STORE))
                                }
                                if (manual) showMessage("You're on the newest version of Sonder.")
                            }
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                appUpdateState = AppUpdateUiState.Error(
                                    message = if (manual) {
                                        err.localizedMessage ?: "Couldn't check Google Play for updates right now."
                                    } else {
                                        "Background update check unavailable."
                                    },
                                    channel = UpdateChannel.PLAY_STORE
                                )
                            )
                        }
                    }
            } else {
                val includePre = _uiState.value.preferences.includePreReleaseUpdates
                GitHubUpdateClient.checkForUpdate(
                    currentVersionName = BuildConfig.VERSION_NAME,
                    includePreReleases = includePre
                ).onSuccess { updateInfo ->
                    prefsRepository.setLastUpdateCheckAtMillis(now)
                    if (updateInfo != null) {
                        _uiState.update { it.copy(appUpdateState = AppUpdateUiState.UpdateAvailable(updateInfo)) }
                        showMessage("Sonder v${updateInfo.versionName} is available on GitHub.")
                    } else {
                        _uiState.update {
                            it.copy(appUpdateState = AppUpdateUiState.UpToDate(now, UpdateChannel.GITHUB))
                        }
                        if (manual) showMessage("You're on the newest version (v${BuildConfig.VERSION_NAME}).")
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            appUpdateState = AppUpdateUiState.Error(
                                message = err.localizedMessage ?: "Couldn't reach GitHub Releases right now.",
                                channel = UpdateChannel.GITHUB
                            )
                        )
                    }
                }
            }
        }
    }

    fun startPlayUpdateFlow(
        activity: Activity,
        launcher: ActivityResultLauncher<IntentSenderRequest>
    ) {
        val started = playUpdateClient?.startUpdateFlow(activity, launcher) == true
        if (!started) {
            showMessage("Unable to launch Google Play update flow. Open the Play Store listing instead.")
        }
    }

    fun completePlayFlexibleUpdate() {
        playUpdateClient?.completeFlexibleUpdate()
    }

    fun onAppResumedForUpdates() {
        if (updateChannel != UpdateChannel.PLAY_STORE || playUpdateClient == null) return
        viewModelScope.launch {
            playUpdateClient.checkForUpdate().onSuccess { playInfo ->
                if (playUpdateClient.isFlexibleDownloaded(playInfo)) {
                    _uiState.update {
                        it.copy(
                            appUpdateState = AppUpdateUiState.ReadyToInstall(
                                info = playUpdateClient.toDomainInfo(playInfo),
                                isPlayFlexibleDownloaded = true
                            )
                        )
                    }
                }
            }
        }
    }

    fun downloadGitHubUpdate(info: AppUpdateInfo) {
        if (githubDownloadJob?.isActive == true) return
        githubDownloadCancelled.set(false)
        _uiState.update {
            it.copy(
                appUpdateState = AppUpdateUiState.Downloading(
                    info = info,
                    progressPercent = 0,
                    downloadedBytes = 0L,
                    totalBytes = info.assetSizeBytes
                )
            )
        }
        githubDownloadJob = viewModelScope.launch {
            when (
                val result = GitHubUpdateClient.downloadAndVerifyApk(
                    context = application,
                    updateInfo = info,
                    onProgress = { pct, downloaded, total ->
                        _uiState.update {
                            it.copy(
                                appUpdateState = AppUpdateUiState.Downloading(
                                    info = info,
                                    progressPercent = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = total
                                )
                            )
                        }
                    },
                    isCancelled = { githubDownloadCancelled.get() }
                )
            ) {
                is GitHubDownloadResult.Success -> {
                    _uiState.update {
                        it.copy(
                            appUpdateState = AppUpdateUiState.ReadyToInstall(
                                info = info,
                                localApkPath = result.apkFile.absolutePath,
                                sha256Verified = result.sha256Verified
                            )
                        )
                    }
                    showMessage(
                        if (result.sha256Verified) "Update verified (SHA-256) and ready to install."
                        else "Update downloaded and ready to install."
                    )
                }
                is GitHubDownloadResult.Failure -> {
                    _uiState.update {
                        if (githubDownloadCancelled.get()) {
                            it.copy(appUpdateState = AppUpdateUiState.UpdateAvailable(info))
                        } else {
                            it.copy(
                                appUpdateState = AppUpdateUiState.Error(
                                    message = result.message,
                                    channel = UpdateChannel.GITHUB
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun cancelGitHubDownload() {
        githubDownloadCancelled.set(true)
        githubDownloadJob?.cancel()
    }

    fun installDownloadedApk(context: Context, localApkPath: String) {
        if (!GitHubUpdateClient.canRequestPackageInstalls(context)) {
            val opened = GitHubUpdateClient.openUnknownAppSourcesSettings(context)
            showMessage(
                if (opened) "Allow Sonder to install updates, then return and tap Install."
                else "Enable \"Install unknown apps\" for Sonder in Android settings to install this update."
            )
            return
        }
        GitHubUpdateClient.launchApkInstaller(context, File(localApkPath))
            .onFailure { err ->
                showMessage(err.localizedMessage ?: "Couldn't open Android installer.")
            }
    }

    fun setHolidayThemesAutoEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHolidayThemesAutoEnabled(enabled) }
    }

    fun setHolidayThemeOverride(override: HolidayThemeId?) {
        viewModelScope.launch { prefsRepository.setHolidayThemeOverride(override) }
    }

    fun setAmoledTrueBlackEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAmoledTrueBlackEnabled(enabled) }
    }

    fun setAmoledOverrideEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAmoledOverrideEnabled(enabled) }
    }

    fun setAiEmojiRepliesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAiEmojiRepliesEnabled(enabled)
            showMessage(
                if (enabled) "AI emoji usage enabled (light & sparing)."
                else "AI replies will avoid emojis."
            )
        }
    }

    fun setAiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAiEnabled(enabled)
            _uiState.update {
                it.copy(
                    journalAiError = null,
                    trendError = null
                )
            }
            showMessage(
                if (enabled) "AI features enabled." else "All AI features turned off."
            )
        }
    }

    fun setAiEngineMode(mode: AiEngineMode) {
        viewModelScope.launch { prefsRepository.setAiEngineMode(mode) }
    }

    fun setAiAssistantName(name: String) {
        val sanitized = AiModelLabelFormatter.sanitizeAiName(name)
        viewModelScope.launch {
            prefsRepository.setAiAssistantName(sanitized)
            showMessage(
                if (sanitized == AiModelLabelFormatter.DEFAULT_AI_NAME) {
                    "AI name set to ${AiModelLabelFormatter.DEFAULT_AI_NAME}."
                } else {
                    "AI name updated to $sanitized."
                }
            )
        }
    }

    fun setUserName(name: String) {
        val sanitized = com.example.data.model.PersonalizationFormatter.sanitizeUserName(name)
        viewModelScope.launch {
            prefsRepository.setUserName(sanitized)
            showMessage(
                if (sanitized.isBlank()) {
                    "Personal name cleared."
                } else {
                    "Your name is saved as $sanitized."
                }
            )
        }
    }

    fun setShareNameWithAi(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setShareNameWithAi(enabled)
        }
    }

    fun addTempReminder(
        hour: Int,
        minute: Int,
        label: String,
        schedule: NotificationScheduleConfig = NotificationScheduleConfig()
    ) {
        viewModelScope.launch {
            val prefs = _uiState.value.preferences
            val cleanLabel = label.trim().ifBlank { PreferencesRepository.defaultLabelForHour(hour) }
            val newItem = TemperatureReminderItem(
                id = "temp_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59),
                enabled = true,
                label = cleanLabel,
                schedule = schedule
            )
            val updated = prefs.tempReminders + newItem
            prefsRepository.saveTempReminders(updated)
            ReminderScheduler.scheduleTemperatureReminders(application, updated, prefs.notificationSoundSettings)
            showMessage("Added temperature check reminder ($cleanLabel).")
        }
    }

    fun updateTempReminder(item: TemperatureReminderItem) {
        viewModelScope.launch {
            val prefs = _uiState.value.preferences
            val clean = item.copy(
                label = item.label.trim().ifBlank { PreferencesRepository.defaultLabelForHour(item.hour) }
            )
            val updated = prefs.tempReminders.map { if (it.id == clean.id) clean else it }
            prefsRepository.saveTempReminders(updated)
            ReminderScheduler.scheduleTemperatureReminders(application, updated, prefs.notificationSoundSettings)
            showMessage("Temperature check reminder updated.")
        }
    }

    fun toggleTempReminder(id: String, enabled: Boolean) {
        viewModelScope.launch {
            val prefs = _uiState.value.preferences
            val updated = prefs.tempReminders.map { if (it.id == id) it.copy(enabled = enabled) else it }
            prefsRepository.saveTempReminders(updated)
            ReminderScheduler.scheduleTemperatureReminders(application, updated, prefs.notificationSoundSettings)
            showMessage(if (enabled) "Temperature reminder enabled." else "Temperature reminder paused.")
        }
    }

    fun deleteTempReminder(id: String) {
        viewModelScope.launch {
            val prefs = _uiState.value.preferences
            val updated = prefs.tempReminders.filterNot { it.id == id }
            prefsRepository.saveTempReminders(updated)
            ReminderScheduler.scheduleTemperatureReminders(application, updated, prefs.notificationSoundSettings)
            showMessage("Temperature reminder removed.")
        }
    }

    fun updateEveningReminder(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        schedule: NotificationScheduleConfig = _uiState.value.preferences.eveningReminderSchedule
    ) {
        viewModelScope.launch {
            val soundSettings = _uiState.value.preferences.notificationSoundSettings
            prefsRepository.setEveningReminder(enabled, hour, minute, schedule)
            ReminderScheduler.scheduleEveningReminder(
                context = application,
                enabled = enabled,
                hour = hour,
                minute = minute,
                schedule = schedule,
                soundSettings = soundSettings
            )
            showMessage(if (enabled) "Evening reflection reminder updated." else "Evening reminder paused.")
        }
    }

    fun updateScreeningReminder(schedule: ScreeningReminderSchedule, showToast: Boolean = true) {
        viewModelScope.launch {
            val soundSettings = _uiState.value.preferences.notificationSoundSettings
            prefsRepository.saveScreeningReminder(schedule)
            ReminderScheduler.scheduleScreeningReminder(
                context = application,
                schedule = schedule,
                soundSettings = soundSettings
            )
            if (showToast) {
                showMessage(
                    if (schedule.enabled) {
                        "PHQ-9 & GAD-7 reminder updated · Next: ${schedule.formattedNextCheckIn()}"
                    } else {
                        "PHQ-9 & GAD-7 reminder paused."
                    }
                )
            }
        }
    }

    fun setDefaultNotificationSound(selection: NotificationSoundSelection) {
        viewModelScope.launch {
            val updated = _uiState.value.preferences.notificationSoundSettings.copy(defaultSound = selection)
            prefsRepository.saveNotificationSoundSettings(updated)
            NotificationSoundManager.pruneUnusedCustomFiles(application, updated)
            ReminderScheduler.ensureCategoryChannels(application, updated)
            showMessage("Default reminder sound set to ${selection.displayLabel}.")
        }
    }

    fun setCategoryNotificationSoundOverride(
        category: ReminderCategory,
        overrideSelection: NotificationSoundSelection?
    ) {
        viewModelScope.launch {
            val updated = _uiState.value.preferences.notificationSoundSettings
                .withOverride(category, overrideSelection)
            prefsRepository.saveNotificationSoundSettings(updated)
            NotificationSoundManager.pruneUnusedCustomFiles(application, updated)
            ReminderScheduler.ensureCategoryChannels(application, updated)
            val label = overrideSelection?.displayLabel ?: "Default"
            showMessage("${category.label} sound set to $label.")
        }
    }

    fun importCustomNotificationSound(
        sourceUri: Uri,
        targetCategory: ReminderCategory?
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                NotificationSoundManager.importCustomSound(application, sourceUri)
            }
            result.onSuccess { imported ->
                val current = _uiState.value.preferences.notificationSoundSettings
                val updated = if (targetCategory == null) {
                    current.copy(defaultSound = imported)
                } else {
                    current.withOverride(targetCategory, imported)
                }
                prefsRepository.saveNotificationSoundSettings(updated)
                NotificationSoundManager.pruneUnusedCustomFiles(application, updated)
                ReminderScheduler.ensureCategoryChannels(application, updated)
                showMessage("Imported \"${imported.displayLabel}\" as notification sound.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not import that audio file.")
            }
        }
    }

    // --- Dedicated Saved PDF Passphrase & Independent Automated Exports (v0.0.8) ---

    suspend fun getSavedPdfPassphrase(): String = prefsRepository.getDecryptedPdfPassphrase()

    suspend fun verifySavedPdfPassphrase(candidate: String): Boolean =
        prefsRepository.verifySavedPdfPassphrase(candidate)

    fun saveDefaultPdfPassphrase(passphrase: String) {
        viewModelScope.launch {
            try {
                prefsRepository.savePdfPassphrase(passphrase)
                showMessage("Saved default PDF passphrase (Keystore protected).")
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Couldn't save PDF passphrase.")
            }
        }
    }

    fun copyBackupPassphraseToPdf() {
        viewModelScope.launch {
            val copied = prefsRepository.copyBackupPassphraseToPdf()
            if (copied) {
                showMessage("PDF passphrase set to match your Saved Backup Passphrase.")
            } else {
                showMessage("No Saved Backup Passphrase found yet.")
            }
        }
    }

    fun clearDefaultPdfPassphrase() {
        viewModelScope.launch {
            prefsRepository.clearPdfPassphrase()
            val refreshed = prefsRepository.preferencesFlow.first()
            AutoReportExportScheduler.syncAll(
                application,
                refreshed.journalAutoExportSettings,
                refreshed.screeningsAutoExportSettings
            )
            showMessage("Removed saved PDF passphrase.")
        }
    }

    fun updateAutoExportSettings(contentType: ExportContentType, settings: AutoExportSettings) {
        viewModelScope.launch {
            if (settings.enabled && settings.isPdfProtectionActive) {
                val saved = prefsRepository.getDecryptedPdfPassphrase().trim()
                if (saved.length < PdfEncryptor.MIN_PASSPHRASE_LENGTH) {
                    showMessage("Set a Saved PDF Passphrase before enabling password-protected automated exports.")
                    return@launch
                }
            }
            prefsRepository.saveAutoExportSettings(contentType, settings)
            AutoReportExportScheduler.syncSchedule(application, contentType, settings)
            showMessage("${contentType.label} automated export settings updated.")
        }
    }

    fun setAutoExportFolder(contentType: ExportContentType, uriString: String, displayName: String) {
        viewModelScope.launch {
            prefsRepository.setAutoExportFolder(contentType, uriString, displayName)
            val updated = prefsRepository.preferencesFlow.first().autoExportSettingsFor(contentType)
            AutoReportExportScheduler.syncSchedule(application, contentType, updated)
            showMessage("${contentType.label} export folder set to \"$displayName\".")
        }
    }

    fun runAutoExportNow(contentType: ExportContentType) {
        val isBusy = when (contentType) {
            ExportContentType.JOURNAL_AND_MOODS -> _uiState.value.isJournalAutoExporting
            ExportContentType.SCREENINGS_ONLY -> _uiState.value.isScreeningsAutoExporting
        }
        if (isBusy) return
        viewModelScope.launch {
            _uiState.update {
                when (contentType) {
                    ExportContentType.JOURNAL_AND_MOODS -> it.copy(isJournalAutoExporting = true)
                    ExportContentType.SCREENINGS_ONLY -> it.copy(isScreeningsAutoExporting = true)
                }
            }
            try {
                val result = withContext(Dispatchers.IO) {
                    AutoReportExportEngine.runExport(application, contentType, requireEnabled = false)
                }
                when (result) {
                    is AutoExportExecutionResult.Success -> showMessage(result.message)
                    is AutoExportExecutionResult.Skipped -> showMessage(result.reason)
                    is AutoExportExecutionResult.Failure -> showMessage(result.reason)
                }
            } finally {
                _uiState.update {
                    when (contentType) {
                        ExportContentType.JOURNAL_AND_MOODS -> it.copy(isJournalAutoExporting = false)
                        ExportContentType.SCREENINGS_ONLY -> it.copy(isScreeningsAutoExporting = false)
                    }
                }
            }
        }
    }

    // --- Export (Separated Journal & Moods vs. PHQ-9 & GAD-7; Local Save & Share; Optional AES-256 PDF Protection) ---

    suspend fun prepareExportFile(
        filter: ExportDateFilter,
        contentType: ExportContentType,
        format: ExportFormat,
        passwordProtectPdf: Boolean = false,
        pdfPassphrase: String? = null,
        saveAsDefaultPdfPassphrase: Boolean = false
    ): PreparedExportFile = withContext(Dispatchers.IO) {
        _uiState.update { it.copy(isExporting = true) }
        try {
            val (window, payload) = repository.buildReportPayload(
                filter = filter,
                contentType = contentType,
                aiAssistantName = _uiState.value.preferences.resolvedAiName,
                userName = _uiState.value.preferences.resolvedUserName
            )
            val protectActive = format == ExportFormat.PDF && passwordProtectPdf
            val baseFileName = window.buildFileName(contentType, format)
            val fileName = if (protectActive && baseFileName.endsWith(".pdf", ignoreCase = true)) {
                baseFileName.dropLast(4) + "_Protected.pdf"
            } else {
                baseFileName
            }
            val bytes = when (format) {
                ExportFormat.PDF -> {
                    val rawPdf = ReportPdfGenerator.generatePdfBytes(payload)
                    if (protectActive) {
                        val cleanPass = pdfPassphrase?.trim().orEmpty()
                        require(cleanPass.length >= PdfEncryptor.MIN_PASSPHRASE_LENGTH) {
                            "PDF passphrase must be at least ${PdfEncryptor.MIN_PASSPHRASE_LENGTH} characters."
                        }
                        if (saveAsDefaultPdfPassphrase) {
                            prefsRepository.savePdfPassphrase(cleanPass)
                        }
                        PdfEncryptor.encryptPdfBytes(application, rawPdf, cleanPass)
                    } else {
                        rawPdf
                    }
                }
                ExportFormat.MARKDOWN -> ReportPdfGenerator.generateMarkdown(payload).toByteArray(Charsets.UTF_8)
            }
            PreparedExportFile(
                fileName = fileName,
                mimeType = format.mimeType,
                bytes = bytes
            )
        } finally {
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    suspend fun writeExportToCacheFile(prepared: PreparedExportFile): File = withContext(Dispatchers.IO) {
        val dir = File(application.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, prepared.fileName)
        file.writeBytes(prepared.bytes)
        file
    }

    override fun onCleared() {
        githubDownloadCancelled.set(true)
        githubDownloadJob?.cancel()
        playUpdateClient?.unregisterListener(playInstallStateListener)
        aiEngine.close()
        super.onCleared()
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SonderViewModel(application)
            }
        }
    }
}

private data class FiveTuple<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

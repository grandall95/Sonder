package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.backup.AutoBackupEngine
import com.example.data.model.AssessmentType
import com.example.data.model.BackupEnvelopeHeader
import com.example.data.model.ExportContentType
import com.example.data.model.ExportDateFilter
import com.example.ui.components.ReleaseNotesDialog
import com.example.data.model.ExportFormat
import com.example.data.model.ReminderCategory
import com.example.data.model.SettingsSection
import com.example.data.reminder.ReminderScheduler
import com.example.data.security.DeviceSecurityHelper
import com.example.data.security.findActivity
import com.example.data.security.findFragmentActivity
import com.example.ui.PreparedExportFile
import com.example.ui.SonderViewModel
import com.example.ui.components.PasscodeLockOverlay
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AiEngineSettingsScreen
import com.example.ui.screens.AppearanceSettingsScreen
import com.example.ui.screens.AssessmentScreen
import com.example.ui.screens.BackupConflictModeDialog
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CheckInMode
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.CustomAiModelScreen
import com.example.ui.screens.ExportReportsSettingsScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.PrivacySecuritySettingsScreen
import com.example.ui.screens.RemindersSettingsScreen
import com.example.ui.screens.ResourcesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.VaultPassphraseDialog
import com.example.ui.theme.SonderTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SonderTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagName: String
) {
    TODAY(R.string.nav_today, Icons.Filled.WbSunny, Icons.Outlined.WbSunny, "nav_tab_today"),
    JOURNAL(R.string.nav_journal, Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_tab_journal"),
    INSIGHTS(R.string.nav_insights, Icons.Filled.Insights, Icons.Outlined.Insights, "nav_tab_insights"),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
}

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data class CheckIn(val mode: CheckInMode) : ActiveOverlay
    data class Assessment(val type: AssessmentType) : ActiveOverlay
    data class SettingsDetail(
        val section: SettingsSection,
        val returnOverlay: ActiveOverlay = None
    ) : ActiveOverlay
    data class CustomAiConfig(val returnOverlay: ActiveOverlay = None) : ActiveOverlay
}

private data class PendingBackupRestore(
    val rawJson: String,
    val header: BackupEnvelopeHeader,
    val passphrase: String? = null
)

class MainActivity : FragmentActivity() {

    private val reminderActionFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        reminderActionFlow.value = intent?.getStringExtra(ReminderScheduler.EXTRA_TYPE)

        setContent {
            val viewModel: SonderViewModel = viewModel(
                factory = SonderViewModel.factory(application)
            )
            SonderAppRoot(
                viewModel = viewModel,
                reminderActionFlow = reminderActionFlow.asStateFlow(),
                onConsumeReminderAction = { reminderActionFlow.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(ReminderScheduler.EXTRA_TYPE)?.let { action ->
            reminderActionFlow.value = action
        }
    }
}

@Composable
private fun SonderAppRoot(
    viewModel: SonderViewModel,
    reminderActionFlow: StateFlow<String?>,
    onConsumeReminderAction: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingReminderAction by reminderActionFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(SonderTab.TODAY) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }
    var pendingDeviceExport by remember { mutableStateOf<PreparedExportFile?>(null) }
    var pendingBackupExport by remember { mutableStateOf<PreparedExportFile?>(null) }
    var pendingBackupRestore by remember { mutableStateOf<PendingBackupRestore?>(null) }
    var pendingAutoExportFolderType by remember { mutableStateOf<ExportContentType?>(null) }
    var pendingSoundImportCategory by remember { mutableStateOf<ReminderCategory?>(null) }
    var lockScreenAuthError by remember { mutableStateOf<String?>(null) }

    // Apply FLAG_SECURE whenever App Lock is active and Recents screen privacy is enabled
    LaunchedEffect(state.preferences.isAppLockEnabled, state.preferences.hideContentInRecents) {
        val activity = context.findActivity()
        if (state.preferences.isAppLockEnabled && state.preferences.hideContentInRecents) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    LaunchedEffect(pendingReminderAction) {
        val action = pendingReminderAction ?: return@LaunchedEffect
        when (action) {
            ReminderScheduler.TYPE_TEMP_CHECK ->
                activeOverlay = ActiveOverlay.CheckIn(CheckInMode.TEMPERATURE_CHECK)
            ReminderScheduler.TYPE_EVENING_CHECK ->
                activeOverlay = ActiveOverlay.CheckIn(CheckInMode.END_OF_DAY)
            ReminderScheduler.TYPE_SCREENING,
            ReminderScheduler.TYPE_BIWEEKLY -> {
                activeOverlay = ActiveOverlay.None
                currentTab = SonderTab.INSIGHTS
            }
        }
        onConsumeReminderAction()
    }

    // Lock app on background & refresh hardware biometric capabilities on resume
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lockScreenAuthError = null
                    viewModel.lockIfEnabled()
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshDeviceAuthCapability()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Snackbar feedback
    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // SAF CreateDocument launchers for Device report exports (PDF default + Markdown)
    val writePendingExportToUri: (android.net.Uri?) -> Unit = { uri ->
        val file = pendingDeviceExport
        pendingDeviceExport = null
        if (uri != null && file != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(file.bytes)
                        } ?: error("Unable to open output stream")
                    }.isSuccess
                }
                viewModel.showMessage(
                    if (ok) "Saved ${file.fileName} to your device."
                    else "Could not save file to that location."
                )
            }
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = writePendingExportToUri
    )

    val createMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
        onResult = writePendingExportToUri
    )

    // SAF CreateDocument / OpenDocument launchers for Unified Sonder Backups (.sonderbackup)
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val file = pendingBackupExport
        pendingBackupExport = null
        if (uri != null && file != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(file.bytes)
                        } ?: error("Unable to open output stream")
                    }.isSuccess
                }
                viewModel.showMessage(
                    if (ok) "Saved backup (${file.fileName})."
                    else "Could not save backup file to that location."
                )
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val rawText = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(8192)
                            var total = 0
                            val maxBytes = 20 * 1024 * 1024 // 20 MB cap
                            while (total < maxBytes) {
                                val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
                                if (read <= 0) break
                                out.write(buf, 0, read)
                                total += read
                            }
                            out.toString(Charsets.UTF_8.name())
                        }
                    }.getOrNull()
                }
                if (rawText.isNullOrBlank()) {
                    viewModel.showMessage("Could not read that backup file.")
                } else {
                    viewModel.inspectBackupFile(rawText)
                        .onSuccess { header ->
                            pendingBackupRestore = PendingBackupRestore(
                                rawJson = rawText,
                                header = header,
                                passphrase = null
                            )
                        }
                        .onFailure { err ->
                            viewModel.showMessage(err.localizedMessage ?: "Selected file is not a valid Sonder backup.")
                        }
                }
            }
        }
    }

    val pickAutoBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val tookPerm = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }.isSuccess
            if (tookPerm || AutoBackupEngine.hasPersistedWritePermission(context, uri)) {
                val displayName = AutoBackupEngine.resolveFolderDisplayName(context, uri)
                viewModel.setAutoBackupFolder(uri.toString(), displayName)
            } else {
                viewModel.showMessage("Could not obtain persistent write permission for that folder.")
            }
        }
    }

    val pickAutoExportFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val targetType = pendingAutoExportFolderType
        pendingAutoExportFolderType = null
        if (uri != null && targetType != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val tookPerm = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }.isSuccess
            if (tookPerm || AutoBackupEngine.hasPersistedWritePermission(context, uri)) {
                val displayName = AutoBackupEngine.resolveFolderDisplayName(context, uri)
                viewModel.setAutoExportFolder(targetType, uri.toString(), displayName)
            } else {
                viewModel.showMessage("Could not obtain persistent write permission for that folder.")
            }
        }
    }

    val pickCustomSoundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetCat = pendingSoundImportCategory
        pendingSoundImportCategory = null
        if (uri != null) {
            viewModel.importCustomNotificationSound(uri, targetCat)
        }
    }

    // Runtime notification permission for reminders on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.showMessage("Notification permission denied. Enable it in system settings to receive reminders.")
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun triggerDeviceSecurityAuth(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: ((String?) -> Unit)? = null
    ) {
        val fragmentActivity = context.findFragmentActivity()
        if (fragmentActivity == null) {
            val msg = "Unable to launch device security prompt right now."
            onError?.invoke(msg) ?: viewModel.showMessage(msg)
            return
        }
        DeviceSecurityHelper.authenticate(
            activity = fragmentActivity,
            title = title,
            subtitle = subtitle,
            onSuccess = {
                lockScreenAuthError = null
                onSuccess()
            },
            onCancelledOrError = { msg, cancelled ->
                if (onError != null) {
                    onError(if (cancelled) null else msg)
                } else if (!cancelled && !msg.isNullOrBlank()) {
                    viewModel.showMessage(msg)
                }
            }
        )
    }

    fun handleCreateBackup(
        encrypted: Boolean,
        passphrase: String?,
        includeApiKeys: Boolean,
        saveAsDefaultPassphrase: Boolean = false
    ) {
        scope.launch {
            try {
                val prepared = viewModel.prepareFullBackupFile(
                    encrypted = encrypted,
                    passphrase = passphrase,
                    includeApiKeys = includeApiKeys,
                    saveAsDefaultPassphrase = saveAsDefaultPassphrase
                )
                pendingBackupExport = prepared
                createBackupLauncher.launch(prepared.fileName)
            } catch (e: Exception) {
                viewModel.showMessage(e.localizedMessage ?: "Couldn't create backup file.")
            }
        }
    }

    fun handleDeviceExport(
        filter: ExportDateFilter,
        contentType: ExportContentType,
        format: ExportFormat,
        passwordProtectPdf: Boolean = false,
        pdfPassphrase: String? = null,
        saveAsDefaultPdfPassphrase: Boolean = false
    ) {
        scope.launch {
            try {
                val prepared = viewModel.prepareExportFile(
                    filter = filter,
                    contentType = contentType,
                    format = format,
                    passwordProtectPdf = passwordProtectPdf,
                    pdfPassphrase = pdfPassphrase,
                    saveAsDefaultPdfPassphrase = saveAsDefaultPdfPassphrase
                )
                pendingDeviceExport = prepared
                when (format) {
                    ExportFormat.PDF -> createPdfLauncher.launch(prepared.fileName)
                    ExportFormat.MARKDOWN -> createMarkdownLauncher.launch(prepared.fileName)
                }
            } catch (e: Exception) {
                viewModel.showMessage(e.localizedMessage ?: "Failed to generate export.")
            }
        }
    }

    fun handleShareExport(
        filter: ExportDateFilter,
        contentType: ExportContentType,
        format: ExportFormat,
        passwordProtectPdf: Boolean = false,
        pdfPassphrase: String? = null,
        saveAsDefaultPdfPassphrase: Boolean = false
    ) {
        scope.launch {
            try {
                val prepared = viewModel.prepareExportFile(
                    filter = filter,
                    contentType = contentType,
                    format = format,
                    passwordProtectPdf = passwordProtectPdf,
                    pdfPassphrase = pdfPassphrase,
                    saveAsDefaultPdfPassphrase = saveAsDefaultPdfPassphrase
                )
                val cachedFile = viewModel.writeExportToCacheFile(prepared)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    cachedFile
                )
                val subject = when (contentType) {
                    ExportContentType.JOURNAL_AND_MOODS -> "Sonder Journal & Moods Report"
                    ExportContentType.SCREENINGS_ONLY -> "Sonder PHQ-9 & GAD-7 Screening Report"
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = prepared.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share $subject"))
            } catch (e: Exception) {
                viewModel.showMessage(e.localizedMessage ?: "Could not share report.")
            }
        }
    }

    SonderTheme(
        themeMode = state.preferences.themeMode,
        palette = state.preferences.colorPalette,
        holidayThemesAutoEnabled = state.preferences.holidayThemesAutoEnabled,
        holidayThemeOverride = state.preferences.holidayThemeOverride,
        amoledTrueBlackEnabled = state.preferences.amoledTrueBlackEnabled
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val overlay = activeOverlay) {
                is ActiveOverlay.CheckIn -> {
                    CheckInScreen(
                        mode = overlay.mode,
                        state = state,
                        quickPickFeelings = viewModel.quickPickFeelings,
                        onAddCustomFeeling = viewModel::addCustomFeeling,
                        onAddCustomFactor = viewModel::addCustomFactor,
                        onSaveTemperatureCheck = { mood, temp, feelings, factors, note ->
                            viewModel.saveTemperatureCheck(mood, temp, feelings, factors, note) {
                                activeOverlay = ActiveOverlay.None
                            }
                        },
                        onSaveEndOfDay = { mood, feelings, factors, note, segueToJournal ->
                            viewModel.saveEndOfDayCheckIn(
                                overallMoodLevel = mood,
                                overallFeelings = feelings,
                                factors = factors,
                                reflectionNote = note,
                                segueToAiJournal = segueToJournal
                            ) { openedJournal ->
                                activeOverlay = ActiveOverlay.None
                                if (openedJournal) {
                                    currentTab = SonderTab.JOURNAL
                                }
                            }
                        },
                        onBack = { activeOverlay = ActiveOverlay.None }
                    )
                }

                is ActiveOverlay.Assessment -> {
                    val previous = if (overlay.type == AssessmentType.PHQ9) {
                        state.latestPhq9
                    } else {
                        state.latestGad7
                    }
                    AssessmentScreen(
                        type = overlay.type,
                        previousAssessment = previous,
                        onSubmit = { answers, diff, onSaved ->
                            viewModel.saveAssessment(overlay.type, answers, diff, onSaved)
                        },
                        onOpenResources = {
                            activeOverlay = ActiveOverlay.SettingsDetail(
                                section = SettingsSection.RESOURCES,
                                returnOverlay = overlay
                            )
                        },
                        onDone = {
                            activeOverlay = ActiveOverlay.None
                            currentTab = SonderTab.INSIGHTS
                        }
                    )
                }

                is ActiveOverlay.CustomAiConfig -> {
                    CustomAiModelScreen(
                        state = state,
                        onSelectProvider = viewModel::selectActiveCustomProvider,
                        onSaveProviderConfig = viewModel::saveCustomProviderConfig,
                        onClearProviderKey = viewModel::clearCustomProviderApiKey,
                        onFetchModels = viewModel::fetchProviderModels,
                        onTestConnection = viewModel::testCustomProviderConnection,
                        onClearTestResult = viewModel::clearCustomTestResult,
                        onClearFetchError = viewModel::clearFetchModelsError,
                        onShowMessage = viewModel::showMessage,
                        onBack = { activeOverlay = overlay.returnOverlay }
                    )
                }

                is ActiveOverlay.SettingsDetail -> {
                    val goBack = { activeOverlay = overlay.returnOverlay }
                    when (overlay.section) {
                        SettingsSection.AI_ENGINE -> AiEngineSettingsScreen(
                            state = state,
                            onToggleAiEnabled = viewModel::setAiEnabled,
                            onToggleAiEmojis = viewModel::setAiEmojiRepliesEnabled,
                            onSaveAiAssistantName = viewModel::setAiAssistantName,
                            onSelectAiMode = viewModel::setAiEngineMode,
                            onOpenCustomAiSubmenu = {
                                activeOverlay = ActiveOverlay.CustomAiConfig(returnOverlay = overlay)
                            },
                            onDownloadNano = viewModel::downloadNanoModel,
                            onRefreshNano = viewModel::refreshNanoStatus,
                            onBack = goBack
                        )

                        SettingsSection.EXPORT_REPORTS -> ExportReportsSettingsScreen(
                            state = state,
                            onExportToDevice = ::handleDeviceExport,
                            onShareExport = ::handleShareExport,
                            onGetSavedPdfPassphrase = viewModel::getSavedPdfPassphrase,
                            onVerifySavedPdfPassphrase = viewModel::verifySavedPdfPassphrase,
                            onSaveDefaultPdfPassphrase = viewModel::saveDefaultPdfPassphrase,
                            onCopyBackupPassphraseToPdf = viewModel::copyBackupPassphraseToPdf,
                            onClearDefaultPdfPassphrase = viewModel::clearDefaultPdfPassphrase,
                            onUpdateAutoExportSettings = viewModel::updateAutoExportSettings,
                            onPickAutoExportFolder = { contentType ->
                                pendingAutoExportFolderType = contentType
                                pickAutoExportFolderLauncher.launch(null)
                            },
                            onUseSameAutoExportFolder = viewModel::setAutoExportFolder,
                            onRunAutoExportNow = viewModel::runAutoExportNow,
                            onVerifyPin = viewModel::verifyPin,
                            onRequestDeviceSecurityAuth = { title, subtitle, onSuccess ->
                                triggerDeviceSecurityAuth(title, subtitle, onSuccess)
                            },
                            onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
                            onShowMessage = viewModel::showMessage,
                            onBack = goBack
                        )

                        SettingsSection.BACKUP_RESTORE -> BackupRestoreScreen(
                            state = state,
                            onCreateBackup = ::handleCreateBackup,
                            onPickBackupToRestore = {
                                openBackupLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                            },
                            onGetSavedPassphrase = viewModel::getSavedBackupPassphrase,
                            onVerifySavedPassphrase = viewModel::verifySavedBackupPassphrase,
                            onSaveDefaultPassphrase = viewModel::saveDefaultBackupPassphrase,
                            onClearDefaultPassphrase = viewModel::clearDefaultBackupPassphrase,
                            onUpdateAutoBackupSettings = viewModel::updateAutoBackupSettings,
                            onPickAutoBackupFolder = {
                                pickAutoBackupFolderLauncher.launch(null)
                            },
                            onRunAutoBackupNow = viewModel::runAutoBackupNow,
                            onVerifyPin = viewModel::verifyPin,
                            onRequestDeviceSecurityAuth = { title, subtitle, onSuccess ->
                                triggerDeviceSecurityAuth(title, subtitle, onSuccess)
                            },
                            onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
                            onShowMessage = viewModel::showMessage,
                            onBack = goBack
                        )

                        SettingsSection.APPEARANCE -> AppearanceSettingsScreen(
                            state = state,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onSelectColorPalette = viewModel::setColorPalette,
                            onToggleHolidayThemesAuto = viewModel::setHolidayThemesAutoEnabled,
                            onSelectHolidayThemeOverride = viewModel::setHolidayThemeOverride,
                            onToggleAmoledTrueBlack = viewModel::setAmoledTrueBlackEnabled,
                            onToggleAmoledOverride = viewModel::setAmoledOverrideEnabled,
                            onBack = goBack
                        )

                        SettingsSection.REMINDERS -> RemindersSettingsScreen(
                            state = state,
                            onAddTempReminder = { hour, minute, label, sched ->
                                requestNotificationPermissionIfNeeded()
                                viewModel.addTempReminder(hour, minute, label, sched)
                            },
                            onUpdateTempReminder = { item ->
                                if (item.enabled) requestNotificationPermissionIfNeeded()
                                viewModel.updateTempReminder(item)
                            },
                            onToggleTempReminder = { id, enabled ->
                                if (enabled) requestNotificationPermissionIfNeeded()
                                viewModel.toggleTempReminder(id, enabled)
                            },
                            onDeleteTempReminder = viewModel::deleteTempReminder,
                            onUpdateEveningReminder = { enabled, hour, minute, sched ->
                                if (enabled) requestNotificationPermissionIfNeeded()
                                viewModel.updateEveningReminder(enabled, hour, minute, sched)
                            },
                            onUpdateScreeningReminder = { schedule ->
                                if (schedule.enabled) requestNotificationPermissionIfNeeded()
                                viewModel.updateScreeningReminder(schedule)
                            },
                            onSelectDefaultSound = viewModel::setDefaultNotificationSound,
                            onSelectCategorySoundOverride = viewModel::setCategoryNotificationSoundOverride,
                            onPickCustomAudio = { categoryOrNull ->
                                pendingSoundImportCategory = categoryOrNull
                                pickCustomSoundLauncher.launch(arrayOf("audio/*"))
                            },
                            onBack = goBack
                        )

                        SettingsSection.PRIVACY_SECURITY -> PrivacySecuritySettingsScreen(
                            state = state,
                            onSelectAppLockMethod = viewModel::setAppLockMethod,
                            onSetPin = viewModel::setPin,
                            onDisableAppLock = viewModel::disableAppLock,
                            onToggleHideContentInRecents = viewModel::setHideContentInRecents,
                            onVerifyPin = viewModel::verifyPin,
                            onRequestDeviceSecurityAuth = { title, subtitle, onSuccess ->
                                triggerDeviceSecurityAuth(title, subtitle, onSuccess)
                            },
                            onBack = goBack
                        )

                        SettingsSection.RESOURCES -> ResourcesScreen(
                            onShowMessage = viewModel::showMessage,
                            onBack = goBack
                        )

                        SettingsSection.ABOUT -> AboutScreen(
                            onShowMessage = viewModel::showMessage,
                            onBack = goBack
                        )
                    }
                }

                ActiveOverlay.None -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            contentWindowInsets = WindowInsets.systemBars,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar {
                                        SonderTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.titleRes)
                                                    )
                                                },
                                                label = { Text(stringResource(tab.titleRes)) },
                                                modifier = Modifier.testTag(tab.testTagName)
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .consumeWindowInsets(innerPadding)
                            ) {
                                if (useRail) {
                                    NavigationRail {
                                        SonderTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.titleRes)
                                                    )
                                                },
                                                label = { Text(stringResource(tab.titleRes)) },
                                                modifier = Modifier.testTag(tab.testTagName)
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    when (currentTab) {
                                        SonderTab.TODAY -> TodayScreen(
                                            state = state,
                                            onStartTemperatureCheck = {
                                                activeOverlay = ActiveOverlay.CheckIn(CheckInMode.TEMPERATURE_CHECK)
                                            },
                                            onStartEndOfDayCheckIn = {
                                                activeOverlay = ActiveOverlay.CheckIn(CheckInMode.END_OF_DAY)
                                            },
                                            onOpenJournalToday = {
                                                viewModel.openJournalDate(state.todayKey)
                                                currentTab = SonderTab.JOURNAL
                                            },
                                            onStartAssessment = { type ->
                                                activeOverlay = ActiveOverlay.Assessment(type)
                                            },
                                            onDeleteCheckIn = viewModel::deleteTemperatureCheck,
                                            onOpenAiSettings = {
                                                activeOverlay = ActiveOverlay.SettingsDetail(SettingsSection.AI_ENGINE)
                                            }
                                        )

                                        SonderTab.JOURNAL -> JournalScreen(
                                            state = state,
                                            onOpenArchive = viewModel::openJournalArchive,
                                            onOpenDate = viewModel::openJournalDate,
                                            onOpenEntry = viewModel::openJournalEntry,
                                            onCloseEntry = viewModel::closeJournalEntry,
                                            onCreateEntry = { dateKey, style ->
                                                viewModel.createJournalEntry(dateKey = dateKey, style = style)
                                            },
                                            onUpdateEntry = viewModel::updateJournalEntry,
                                            onDeleteEntry = viewModel::deleteJournalEntry,
                                            onSelectReflectionFocus = viewModel::setReflectionFocus,
                                            onSendMessage = viewModel::sendJournalMessage,
                                            onSaveManualNote = viewModel::saveManualJournalNote,
                                            onGenerateDayTakeaway = viewModel::generateDayTakeaway,
                                            onDownloadNano = viewModel::downloadNanoModel,
                                            onOpenCustomAiSetup = {
                                                activeOverlay = ActiveOverlay.CustomAiConfig()
                                            },
                                            onOpenAiSettings = {
                                                activeOverlay = ActiveOverlay.SettingsDetail(SettingsSection.AI_ENGINE)
                                            }
                                        )

                                        SonderTab.INSIGHTS -> InsightsScreen(
                                            state = state,
                                            onSelectWindowDays = viewModel::setTrendWindowDays,
                                            onAnalyzeTrends = viewModel::analyzeTrendsAndSelfCare,
                                            onStartAssessment = { type ->
                                                activeOverlay = ActiveOverlay.Assessment(type)
                                            },
                                            onOpenCustomAiSetup = {
                                                activeOverlay = ActiveOverlay.CustomAiConfig()
                                            },
                                            onOpenAiSettings = {
                                                activeOverlay = ActiveOverlay.SettingsDetail(SettingsSection.AI_ENGINE)
                                            }
                                        )

                                        SonderTab.SETTINGS -> SettingsScreen(
                                            state = state,
                                            onOpenSection = { section ->
                                                activeOverlay = ActiveOverlay.SettingsDetail(section)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Global snackbar overlay when viewing full-screen detail overlays (e.g., Backup, Custom AI, Resources)
            if (activeOverlay != ActiveOverlay.None) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 16.dp),
                    contentAlignment = androidx.compose.ui.Alignment.BottomCenter
                ) {
                    SnackbarHost(hostState = snackbarHostState)
                }
            }

            // Backup Restore flow: 1) Passphrase prompt if encrypted -> 2) Merge vs. Replace All prompt
            pendingBackupRestore?.let { pending ->
                if (pending.header.encrypted && pending.passphrase == null) {
                    VaultPassphraseDialog(
                        title = "Decrypt Sonder Backup",
                        subtitle = "Enter the passphrase you set when creating this encrypted backup file.",
                        confirmLabel = "Continue",
                        requireConfirmation = false,
                        onConfirm = { enteredPassphrase ->
                            pendingBackupRestore = pending.copy(passphrase = enteredPassphrase)
                        },
                        onDismiss = { pendingBackupRestore = null }
                    )
                } else {
                    BackupConflictModeDialog(
                        header = pending.header,
                        onSelectMode = { conflictMode ->
                            val session = pending
                            pendingBackupRestore = null
                            viewModel.restoreFullBackup(
                                rawJson = session.rawJson,
                                passphrase = session.passphrase,
                                conflictMode = conflictMode
                            )
                        },
                        onDismiss = { pendingBackupRestore = null }
                    )
                }
            }

            if (
                state.hasEvaluatedInitialLock &&
                !state.isLocked &&
                pendingBackupRestore == null &&
                state.preferences.lastSeenReleaseNotesVersionCode < BuildConfig.VERSION_CODE
            ) {
                ReleaseNotesDialog(
                    onDismiss = {
                        viewModel.markReleaseNotesSeen(BuildConfig.VERSION_CODE)
                    }
                )
            }

            if (state.isLocked) {
                PasscodeLockOverlay(
                    lockMethod = state.preferences.appLockMethod,
                    deviceAuthCapability = state.deviceAuthCapability,
                    pinFailedAttempts = state.pinFailedAttempts,
                    pinLockoutUntilMillis = state.pinLockoutUntilMillis,
                    deviceAuthError = lockScreenAuthError,
                    onRequestDeviceAuth = {
                        triggerDeviceSecurityAuth(
                            title = "Unlock Sonder",
                            subtitle = "Authenticate with Fingerprint, Face, or your Device PIN",
                            onSuccess = { viewModel.unlock() },
                            onError = { err -> lockScreenAuthError = err }
                        )
                    },
                    onVerifyPin = viewModel::verifyPin,
                    onUnlocked = viewModel::unlock
                )
            }
        }
    }
}

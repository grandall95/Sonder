package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.model.ExportFormat
import com.example.data.model.ReminderCategory
import com.example.data.model.SettingsSection
import com.example.data.reminder.NotificationPermissionHelper
import com.example.data.reminder.NotificationPermissionStatus
import com.example.data.reminder.ReminderScheduler
import com.example.data.security.DeviceSecurityHelper
import com.example.data.security.findActivity
import com.example.data.security.findFragmentActivity
import com.example.ui.PreparedExportFile
import com.example.ui.SonderUiState
import com.example.ui.SonderViewModel
import com.example.ui.components.PasscodeLockOverlay
import com.example.ui.components.PredictiveBackOverlayContainer
import com.example.ui.components.ReleaseNotesDialog
import com.example.ui.components.SonderFloatingNavBottomClearance
import com.example.ui.components.SonderFloatingPillBar
import com.example.ui.components.SonderFloatingPillRail
import com.example.ui.components.SonderMotion
import com.example.ui.components.SonderNavDestination
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AiEngineSettingsScreen
import com.example.ui.screens.PersonalizationSettingsScreen
import com.example.ui.screens.AppearanceSettingsScreen
import com.example.ui.screens.ChannelAssessmentOverlayContent
import com.example.ui.screens.BackupConflictModeDialog
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CheckInMode
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.CustomAiModelScreen
import com.example.ui.screens.CustomItemsSettingsScreen
import com.example.ui.screens.ExportReportsSettingsScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.PrivacySecuritySettingsScreen
import com.example.ui.screens.RemindersSettingsScreen
import com.example.ui.screens.ResourcesScreen
import com.example.ui.screens.SettingsScreen
import com.example.navigation.SonderDeepLink
import com.example.navigation.SonderShortcutAction
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.VaultPassphraseDialog
import com.example.ui.screens.WidgetsShortcutsScreen
import com.example.ui.theme.LocalAmbientBackdropState
import com.example.ui.theme.LocalScreenBackdropState
import com.example.ui.theme.SonderAmbientBackdrop
import com.example.ui.theme.SonderTheme
import com.example.ui.theme.captureGlassBackdrop
import com.example.ui.theme.rememberGlassBackdropState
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

    val parentOverlay: ActiveOverlay
        get() = when (this) {
            is SettingsDetail -> returnOverlay
            is CustomAiConfig -> returnOverlay
            else -> None
        }
}

private data class PendingBackupRestore(
    val rawJson: String,
    val header: BackupEnvelopeHeader,
    val passphrase: String? = null
)

class MainActivity : FragmentActivity() {

    private val pendingShortcutActionFlow = MutableStateFlow<SonderShortcutAction?>(null)
    private val legacyReminderActionFlow = MutableStateFlow<String?>(null)

    private fun handleIncomingIntent(intent: Intent?) {
        val shortcutAction = SonderDeepLink.parseIntent(intent)
        if (shortcutAction != null) {
            pendingShortcutActionFlow.value = shortcutAction
            return
        }
        SonderDeepLink.extractLegacyReminderType(intent)?.let { legacyType ->
            legacyReminderActionFlow.value = legacyType
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val initialBarStyle = if (systemDark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }

        handleIncomingIntent(intent)

        setContent {
            val viewModel: SonderViewModel = viewModel(
                factory = SonderViewModel.factory(application)
            )
            SonderAppRoot(
                viewModel = viewModel,
                shortcutActionFlow = pendingShortcutActionFlow.asStateFlow(),
                onConsumeShortcutAction = { pendingShortcutActionFlow.value = null },
                legacyReminderActionFlow = legacyReminderActionFlow.asStateFlow(),
                onConsumeLegacyReminderAction = { legacyReminderActionFlow.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }
}

@Composable
private fun SonderAppRoot(
    viewModel: SonderViewModel,
    shortcutActionFlow: StateFlow<SonderShortcutAction?>,
    onConsumeShortcutAction: () -> Unit,
    legacyReminderActionFlow: StateFlow<String?>,
    onConsumeLegacyReminderAction: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingShortcutAction by shortcutActionFlow.collectAsStateWithLifecycle()
    val pendingLegacyReminderAction by legacyReminderActionFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val saveableStateHolder = rememberSaveableStateHolder()

    var currentTab by remember { mutableStateOf(SonderTab.TODAY) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }
    var newJournalTriggerId by remember { mutableStateOf(0) }
    var pendingDeviceExport by remember { mutableStateOf<PreparedExportFile?>(null) }
    var pendingBackupExport by remember { mutableStateOf<PreparedExportFile?>(null) }
    var pendingBackupRestore by remember { mutableStateOf<PendingBackupRestore?>(null) }
    var pendingAutoExportFolderType by remember { mutableStateOf<ExportContentType?>(null) }
    var pendingSoundImportCategory by remember { mutableStateOf<ReminderCategory?>(null) }
    var lockScreenAuthError by remember { mutableStateOf<String?>(null) }
    var pendingReminderEnableAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var onboardingStepIndex by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }

    // Persistent scroll states across tab switches and overlay push/pop (retains exact scroll offset)
    val todayListState = remember { LazyListState() }
    val journalArchiveListState = remember { LazyListState() }
    val insightsListState = remember { LazyListState() }
    val settingsListState = remember { LazyListState() }
    val settingsDetailListStates = remember { mutableMapOf<SettingsSection, LazyListState>() }

    // Google Play In-App Update launcher
    val playUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != android.app.Activity.RESULT_OK) {
            viewModel.showMessage("Update paused. You can resume anytime from Settings → About.")
        }
    }

    // Apply FLAG_SECURE whenever App Lock is active and Recents screen privacy is enabled
    LaunchedEffect(state.preferences.isAppLockEnabled, state.preferences.hideContentInRecents) {
        val activity = context.findActivity()
        if (state.preferences.isAppLockEnabled && state.preferences.hideContentInRecents) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Silent throttled (24h) background update check once app is unlocked
    LaunchedEffect(state.hasEvaluatedInitialLock, state.isLocked) {
        if (state.hasEvaluatedInitialLock && !state.isLocked) {
            viewModel.maybeAutoCheckForUpdates()
        }
    }

    fun navigateToShortcutAction(action: SonderShortcutAction) {
        when (action) {
            SonderShortcutAction.TODAY -> {
                activeOverlay = ActiveOverlay.None
                currentTab = SonderTab.TODAY
            }
            SonderShortcutAction.TEMP_CHECK -> {
                activeOverlay = ActiveOverlay.CheckIn(CheckInMode.TEMPERATURE_CHECK)
            }
            SonderShortcutAction.END_OF_DAY -> {
                activeOverlay = ActiveOverlay.CheckIn(CheckInMode.END_OF_DAY)
            }
            SonderShortcutAction.NEW_JOURNAL -> {
                activeOverlay = ActiveOverlay.None
                currentTab = SonderTab.JOURNAL
                newJournalTriggerId += 1
            }
            SonderShortcutAction.INSIGHTS -> {
                activeOverlay = ActiveOverlay.None
                currentTab = SonderTab.INSIGHTS
            }
        }
    }

    LaunchedEffect(
        pendingShortcutAction,
        state.hasEvaluatedInitialLock,
        state.isLocked,
        state.isOnboardingVisible
    ) {
        val action = pendingShortcutAction ?: return@LaunchedEffect
        if (!state.hasEvaluatedInitialLock || state.isLocked || state.isOnboardingVisible) return@LaunchedEffect
        navigateToShortcutAction(action)
        onConsumeShortcutAction()
    }

    LaunchedEffect(
        pendingLegacyReminderAction,
        state.hasEvaluatedInitialLock,
        state.isLocked,
        state.isOnboardingVisible
    ) {
        val action = pendingLegacyReminderAction ?: return@LaunchedEffect
        if (!state.hasEvaluatedInitialLock || state.isLocked || state.isOnboardingVisible) return@LaunchedEffect
        if (com.example.data.assessments.Assessments.isScreeningReminderAction(action)) {
            activeOverlay = ActiveOverlay.None
            currentTab = SonderTab.INSIGHTS
        }
        onConsumeLegacyReminderAction()
    }

    // Lock app on background & refresh hardware biometric capabilities / Play update status on resume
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
                    viewModel.refreshNotificationPermissionStatus()
                    viewModel.onAppResumedForUpdates()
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

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pendingAction = pendingReminderEnableAction
        pendingReminderEnableAction = null
        if (granted) {
            viewModel.refreshNotificationPermissionStatus(hasRequestedOverride = true)
            pendingAction?.invoke()
        } else {
            viewModel.refreshNotificationPermissionStatus(hasRequestedOverride = true)
            viewModel.showMessage("Notifications denied. Tap a reminder toggle to open Android Settings and enable them.")
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                viewModel.markNotificationPermissionRequested()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun requestNotificationPermissionAndThen(onGranted: () -> Unit) {
        val status = NotificationPermissionHelper.checkStatus(
            context = context,
            hasRequestedBefore = state.preferences.notificationPermissionRequested
        )
        when (status) {
            NotificationPermissionStatus.GRANTED -> {
                onGranted()
            }
            NotificationPermissionStatus.NOT_YET_REQUESTED -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pendingReminderEnableAction = onGranted
                    viewModel.markNotificationPermissionRequested()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onGranted()
                }
            }
            NotificationPermissionStatus.DENIED_OR_DISABLED -> {
                viewModel.refreshNotificationPermissionStatus()
                NotificationPermissionHelper.openNotificationSettings(context)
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
                val subject = com.example.data.assessments.Assessments.exportShareSubject(contentType)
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

    @Composable
    fun renderOverlayContent(overlay: ActiveOverlay) {
        when (overlay) {
            ActiveOverlay.None -> Unit
            is ActiveOverlay.CheckIn -> {
                CheckInScreen(
                    mode = overlay.mode,
                    state = state,
                    quickPickFeelings = viewModel.quickPickFeelings,
                    onAddCustomFeeling = viewModel::addCustomFeeling,
                    onUpdateCustomFeeling = viewModel::updateCustomFeeling,
                    onDeleteCustomFeeling = viewModel::deleteCustomFeeling,
                    onAddCustomFactor = viewModel::addCustomFactor,
                    onUpdateCustomFactor = viewModel::updateCustomFactor,
                    onDeleteCustomFactor = viewModel::deleteCustomFactor,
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
                ChannelAssessmentOverlayContent(
                    type = overlay.type,
                    state = state,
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
                        onOpenPersonalization = {
                            activeOverlay = ActiveOverlay.SettingsDetail(
                                section = SettingsSection.PERSONALIZATION,
                                returnOverlay = overlay
                            )
                        },
                        onSelectAiMode = viewModel::setAiEngineMode,
                        onOpenCustomAiSubmenu = {
                            activeOverlay = ActiveOverlay.CustomAiConfig(returnOverlay = overlay)
                        },
                        onDownloadNano = viewModel::downloadNanoModel,
                        onRefreshNano = viewModel::refreshNanoStatus,
                        onBack = goBack
                    )

                    SettingsSection.PERSONALIZATION -> PersonalizationSettingsScreen(
                        state = state,
                        onSaveUserName = viewModel::setUserName,
                        onToggleShareNameWithAi = viewModel::setShareNameWithAi,
                        onSaveAiAssistantName = viewModel::setAiAssistantName,
                        onBack = goBack
                    )

                    SettingsSection.CUSTOM_ITEMS -> {
                        val customListState = settingsDetailListStates.getOrPut(SettingsSection.CUSTOM_ITEMS) { LazyListState() }
                        CustomItemsSettingsScreen(
                            state = state,
                            onAddCustomFeeling = viewModel::addCustomFeeling,
                            onUpdateCustomFeeling = viewModel::updateCustomFeeling,
                            onDeleteCustomFeeling = viewModel::deleteCustomFeeling,
                            onAddCustomFactor = viewModel::addCustomFactor,
                            onUpdateCustomFactor = viewModel::updateCustomFactor,
                            onDeleteCustomFactor = viewModel::deleteCustomFactor,
                            listState = customListState,
                            onBack = goBack
                        )
                    }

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
                        onSelectUiStyle = viewModel::setUiStyle,
                        onUpdateGlassStyleConfig = viewModel::setGlassStyleConfig,
                        onResetGlassStyleConfig = viewModel::resetGlassStyleConfig,
                        onSelectColorPalette = viewModel::setColorPalette,
                        onToggleHolidayThemesAuto = viewModel::setHolidayThemesAutoEnabled,
                        onSelectHolidayThemeOverride = viewModel::setHolidayThemeOverride,
                        onToggleAmoledTrueBlack = viewModel::setAmoledTrueBlackEnabled,
                        onToggleAmoledOverride = viewModel::setAmoledOverrideEnabled,
                        onBack = goBack
                    )

                    SettingsSection.WIDGETS_SHORTCUTS -> {
                        val widgetsListState = settingsDetailListStates.getOrPut(SettingsSection.WIDGETS_SHORTCUTS) { LazyListState() }
                        WidgetsShortcutsScreen(
                            state = state,
                            onLaunchAction = ::navigateToShortcutAction,
                            onShowMessage = viewModel::showMessage,
                            listState = widgetsListState,
                            onBack = goBack
                        )
                    }

                    SettingsSection.REMINDERS -> RemindersSettingsScreen(
                        state = state,
                        onAddTempReminder = { hour, minute, label, sched ->
                            requestNotificationPermissionAndThen {
                                viewModel.addTempReminder(hour, minute, label, sched)
                            }
                        },
                        onUpdateTempReminder = { item ->
                            if (item.enabled) {
                                requestNotificationPermissionAndThen {
                                    viewModel.updateTempReminder(item)
                                }
                            } else {
                                viewModel.updateTempReminder(item)
                            }
                        },
                        onToggleTempReminder = { id, enabled ->
                            if (enabled) {
                                requestNotificationPermissionAndThen {
                                    viewModel.toggleTempReminder(id, true)
                                }
                            } else {
                                viewModel.toggleTempReminder(id, false)
                            }
                        },
                        onDeleteTempReminder = viewModel::deleteTempReminder,
                        onUpdateEveningReminder = { enabled, hour, minute, sched ->
                            if (enabled) {
                                requestNotificationPermissionAndThen {
                                    viewModel.updateEveningReminder(true, hour, minute, sched)
                                }
                            } else {
                                viewModel.updateEveningReminder(false, hour, minute, sched)
                            }
                        },
                        onUpdateScreeningReminder = { schedule ->
                            if (schedule.enabled) {
                                requestNotificationPermissionAndThen {
                                    viewModel.updateScreeningReminder(schedule)
                                }
                            } else {
                                viewModel.updateScreeningReminder(schedule)
                            }
                        },
                        onSelectDefaultSound = viewModel::setDefaultNotificationSound,
                        onSelectCategorySoundOverride = viewModel::setCategoryNotificationSoundOverride,
                        onPickCustomAudio = { categoryOrNull ->
                            pendingSoundImportCategory = categoryOrNull
                            pickCustomSoundLauncher.launch(arrayOf("audio/*"))
                        },
                        onOpenNotificationSettings = {
                            NotificationPermissionHelper.openNotificationSettings(context)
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

                    SettingsSection.ABOUT -> {
                        val aboutListState = settingsDetailListStates.getOrPut(SettingsSection.ABOUT) { LazyListState() }
                        AboutScreen(
                            updateChannel = state.updateChannel,
                            updateState = state.appUpdateState,
                            includePreReleases = state.preferences.includePreReleaseUpdates,
                            onToggleIncludePreReleases = viewModel::setIncludePreReleaseUpdates,
                            onCheckForUpdates = viewModel::checkForUpdatesManually,
                            onStartPlayUpdate = {
                                val activity = context.findActivity()
                                if (activity != null) {
                                    viewModel.startPlayUpdateFlow(activity, playUpdateLauncher)
                                } else {
                                    viewModel.showMessage("Could not launch Play update dialog right now.")
                                }
                            },
                            onCompletePlayFlexibleUpdate = viewModel::completePlayFlexibleUpdate,
                            onDownloadGitHubUpdate = viewModel::downloadGitHubUpdate,
                            onCancelGitHubDownload = viewModel::cancelGitHubDownload,
                            onInstallDownloadedApk = { path -> viewModel.installDownloadedApk(context, path) },
                            onRerunOnboarding = {
                                onboardingStepIndex = 0
                                activeOverlay = ActiveOverlay.None
                                viewModel.openOnboardingRerun()
                            },
                            onShowMessage = viewModel::showMessage,
                            listState = aboutListState,
                            onBack = goBack
                        )
                    }
                }
            }
        }
    }

    SonderTheme(
        themeMode = state.preferences.themeMode,
        palette = state.preferences.colorPalette,
        uiStyle = state.preferences.uiStyle,
        glassStyleConfig = state.preferences.glassStyleConfig,
        holidayThemesAutoEnabled = state.preferences.holidayThemesAutoEnabled,
        holidayThemeOverride = state.preferences.holidayThemeOverride,
        amoledTrueBlackEnabled = state.preferences.amoledTrueBlackEnabled
    ) {
        val reducedMotion = rememberReducedMotionEnabled()
        val isInJournalEditor = currentTab == SonderTab.JOURNAL && state.activeJournalEntry != null
        val navDestinations = SonderTab.entries.map { tab ->
            SonderNavDestination(
                id = tab.name,
                label = stringResource(tab.titleRes),
                selectedIcon = tab.selectedIcon,
                unselectedIcon = tab.unselectedIcon,
                testTag = tab.testTagName
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Base Tab Layer (kept permanently composed underneath overlays so exact scroll offsets persist & peek works)
            val isGlassStyle = state.preferences.uiStyle.isGlassStyle
            val ambientBackdropState = if (isGlassStyle) rememberGlassBackdropState() else null
            val screenBackdropState = if (isGlassStyle) rememberGlassBackdropState() else null

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Box(modifier = Modifier.fillMaxSize()) {
                    // Record ambient + tab screen content into screenBackdropState so floating pill bar/rail
                    // blur and refract the real scrolling cards & text underneath (never recording themselves).
                    val capturedMod = if (isGlassStyle && screenBackdropState != null) {
                        Modifier
                            .fillMaxSize()
                            .captureGlassBackdrop(screenBackdropState)
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Box(modifier = capturedMod) {
                        if (isGlassStyle && ambientBackdropState != null) {
                            SonderAmbientBackdrop(backdropState = ambientBackdropState)
                        }

                        androidx.compose.runtime.CompositionLocalProvider(
                            LocalAmbientBackdropState provides ambientBackdropState
                        ) {
                            Scaffold(
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                containerColor = if (isGlassStyle) Color.Transparent else MaterialTheme.colorScheme.background,
                                contentColor = MaterialTheme.colorScheme.onBackground
                            ) { _ ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(
                                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                                        )
                                ) {
                                    if (useRail) {
                                        // Reserve horizontal space for the floating rail rendered outside captureGlassBackdrop
                                        androidx.compose.foundation.layout.Spacer(
                                            modifier = Modifier.padding(start = 98.dp)
                                        )
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        AnimatedContent(
                                            targetState = currentTab,
                                            transitionSpec = {
                                                if (reducedMotion) {
                                                    fadeIn() togetherWith fadeOut()
                                                } else {
                                                    val forward = targetState.ordinal >= initialState.ordinal
                                                    (fadeIn(animationSpec = SonderMotion.FastSpringFloat) +
                                                        slideInHorizontally(animationSpec = SonderMotion.SpatialSpringIntOffset) { w ->
                                                            if (forward) w / 10 else -w / 10
                                                        }) togetherWith
                                                        (fadeOut(animationSpec = SonderMotion.FastSpringFloat) +
                                                            slideOutHorizontally(animationSpec = SonderMotion.SpatialSpringIntOffset) { w ->
                                                                if (forward) -w / 10 else w / 10
                                                            })
                                                }
                                            },
                                            label = "tab_fluid_transition"
                                        ) { tab ->
                                            saveableStateHolder.SaveableStateProvider(key = tab.name) {
                                                when (tab) {
                                                    SonderTab.TODAY -> TodayScreen(
                                                        state = state,
                                                        listState = todayListState,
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
                                                        archiveListState = journalArchiveListState,
                                                        newEntryTriggerId = newJournalTriggerId,
                                                        onConsumeNewEntryTrigger = { newJournalTriggerId = 0 },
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
                                                        },
                                                        onShowMessage = viewModel::showMessage
                                                    )

                                                    SonderTab.INSIGHTS -> InsightsScreen(
                                                        state = state,
                                                        listState = insightsListState,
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
                                                        },
                                                        onShowMessage = viewModel::showMessage
                                                    )

                                                    SonderTab.SETTINGS -> SettingsScreen(
                                                        state = state,
                                                        listState = settingsListState,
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
                    }

                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalScreenBackdropState provides screenBackdropState,
                        LocalAmbientBackdropState provides ambientBackdropState
                    ) {
                        // Floating pill rail (tablets/foldables >= 600dp), rendered outside captureGlassBackdrop
                        if (useRail) {
                            SonderFloatingPillRail(
                                destinations = navDestinations,
                                selectedIndex = currentTab.ordinal,
                                onSelectIndex = { idx -> currentTab = SonderTab.entries[idx] },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .windowInsetsPadding(WindowInsets.systemBars)
                            )
                        }

                        // Floating pill bottom navigation bar (phones < 600dp); hidden in overlays and active journal editors
                        AnimatedVisibility(
                            visible = !useRail && activeOverlay == ActiveOverlay.None && !isInJournalEditor,
                            enter = if (reducedMotion) {
                                fadeIn()
                            } else {
                                fadeIn(animationSpec = SonderMotion.FastSpringFloat) +
                                    slideInVertically(animationSpec = SonderMotion.SpatialSpringIntOffset) { it / 2 }
                            },
                            exit = if (reducedMotion) {
                                fadeOut()
                            } else {
                                fadeOut(animationSpec = SonderMotion.FastSpringFloat) +
                                    slideOutVertically(animationSpec = SonderMotion.SpatialSpringIntOffset) { it / 2 }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            SonderFloatingPillBar(
                                destinations = navDestinations,
                                selectedIndex = currentTab.ordinal,
                                onSelectIndex = { idx -> currentTab = SonderTab.entries[idx] }
                            )
                        }
                    }

                    // Snackbar positioned cleanly above floating pill navigation on tabs, or near bottom edge in editors/rail
                    if (activeOverlay == ActiveOverlay.None) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                                .padding(
                                    bottom = if (!useRail && !isInJournalEditor) {
                                        SonderFloatingNavBottomClearance - 12.dp
                                    } else {
                                        20.dp
                                    }
                                ),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            SnackbarHost(hostState = snackbarHostState)
                        }
                    }
                }
            }

            // 2. Layered Overlay Stack with real Predictive Back peek (shows parent overlay or base tab underneath!)
            if (activeOverlay != ActiveOverlay.None) {
                val parent = activeOverlay.parentOverlay
                if (parent != ActiveOverlay.None) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.example.ui.components.LocalOverlayHandlesBack provides true
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            renderOverlayContent(parent)
                        }
                    }
                }

                PredictiveBackOverlayContainer(
                    enabled = true,
                    onBack = { activeOverlay = activeOverlay.parentOverlay }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        renderOverlayContent(activeOverlay)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .padding(bottom = 16.dp),
                    contentAlignment = Alignment.BottomCenter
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
                state.isOnboardingVisible &&
                activeOverlay !is ActiveOverlay.CustomAiConfig
            ) {
                com.example.ui.screens.OnboardingScreen(
                    state = state,
                    isRerun = state.isOnboardingRerun,
                    onSaveUserName = viewModel::setUserName,
                    onToggleShareNameWithAi = viewModel::setShareNameWithAi,
                    onSaveAiAssistantName = viewModel::setAiAssistantName,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onSelectColorPalette = viewModel::setColorPalette,
                    onSelectUiStyle = viewModel::setUiStyle,
                    onToggleAmoledTrueBlack = viewModel::setAmoledTrueBlackEnabled,
                    onSelectAiMode = viewModel::setAiEngineMode,
                    onSaveByokConfig = { provider, modelId, customBaseUrl, newApiKey, activateImmediately ->
                        viewModel.saveCustomProviderConfig(
                            provider = provider,
                            modelId = modelId,
                            customBaseUrl = customBaseUrl,
                            newApiKey = newApiKey,
                            activateImmediately = activateImmediately,
                            tuning = null
                        )
                    },
                    onOpenFullAiSetup = {
                        activeOverlay = ActiveOverlay.CustomAiConfig(returnOverlay = ActiveOverlay.None)
                    },
                    onDownloadNano = viewModel::downloadNanoModel,
                    onToggleTempReminder = viewModel::toggleTempReminder,
                    onUpdateTempReminder = viewModel::updateTempReminder,
                    onUpdateEveningReminder = { enabled, hour, minute ->
                        viewModel.updateEveningReminder(enabled, hour, minute)
                    },
                    onUpdateScreeningReminder = { schedule ->
                        viewModel.updateScreeningReminder(schedule)
                    },
                    onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
                    onRequestNotificationEnable = { onGranted ->
                        requestNotificationPermissionAndThen(onGranted)
                    },
                    onOpenNotificationSettings = {
                        NotificationPermissionHelper.openNotificationSettings(context)
                    },
                    onUpdateAutoBackupSettings = viewModel::updateAutoBackupSettings,
                    onPickAutoBackupFolder = {
                        pickAutoBackupFolderLauncher.launch(null)
                    },
                    onSaveDefaultBackupPassphrase = viewModel::saveDefaultBackupPassphrase,
                    onUpdateAutoExportSettings = viewModel::updateAutoExportSettings,
                    onPickAutoExportFolder = { contentType ->
                        pendingAutoExportFolderType = contentType
                        pickAutoExportFolderLauncher.launch(null)
                    },
                    onUseSameAutoExportFolder = viewModel::setAutoExportFolder,
                    onSaveDefaultPdfPassphrase = viewModel::saveDefaultPdfPassphrase,
                    onCopyBackupPassphraseToPdf = viewModel::copyBackupPassphraseToPdf,
                    onSelectAppLockMethod = viewModel::setAppLockMethod,
                    onSetPin = viewModel::setPin,
                    onDisableAppLock = viewModel::disableAppLock,
                    onToggleHideContentInRecents = viewModel::setHideContentInRecents,
                    onRequestDeviceSecurityAuth = { title, subtitle, onSuccess ->
                        triggerDeviceSecurityAuth(title, subtitle, onSuccess)
                    },
                    onShowMessage = viewModel::showMessage,
                    onFinish = {
                        onboardingStepIndex = 0
                        activeOverlay = ActiveOverlay.None
                        viewModel.completeOnboarding()
                    },
                    onSkipOrClose = {
                        onboardingStepIndex = 0
                        activeOverlay = ActiveOverlay.None
                        viewModel.dismissOnboardingRerun()
                    },
                    currentStepIndex = onboardingStepIndex,
                    onStepIndexChange = { onboardingStepIndex = it },
                    onToggleAmoledOverride = viewModel::setAmoledOverrideEnabled,
                    onRefreshNano = viewModel::refreshNanoStatus
                )
            }

            if (
                state.hasEvaluatedInitialLock &&
                !state.isLocked &&
                !state.isOnboardingVisible &&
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

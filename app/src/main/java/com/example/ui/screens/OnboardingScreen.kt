package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.NanoAvailability
import com.example.data.model.AiEngineMode
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AppLockMethod
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUiStyle
import com.example.data.model.AutoBackupFrequency
import com.example.data.model.AutoBackupSettings
import com.example.data.model.AutoExportFrequency
import com.example.data.model.AutoExportSettings
import com.example.data.model.AutoSetupValidation
import com.example.data.model.ColorPaletteTheme
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomProviderConfig
import com.example.data.model.ExportContentType
import com.example.data.model.ExportFormat
import com.example.data.model.ExportPresetRange
import com.example.data.model.OnboardingStep
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.TemperatureReminderItem
import com.example.data.reminder.NotificationPermissionStatus
import com.example.ui.SonderUiState
import com.example.ui.components.SonderMotion
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.AmoledDisplayHelper
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalUiStyleMetrics
import com.example.ui.theme.SonderGlassBackdropHost
import com.example.ui.theme.SonderStyledCard
import com.example.ui.theme.SonderStyledSubCard
import java.util.Locale

@Composable
fun OnboardingScreen(
    state: SonderUiState,
    isRerun: Boolean,
    onSaveUserName: (String) -> Unit,
    onToggleShareNameWithAi: (Boolean) -> Unit,
    onSaveAiAssistantName: (String) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectColorPalette: (ColorPaletteTheme) -> Unit,
    onSelectUiStyle: (AppUiStyle) -> Unit,
    onToggleAmoledTrueBlack: (Boolean) -> Unit,
    onSelectAiMode: (AiEngineMode) -> Unit,
    onSaveByokConfig: (
        provider: CustomAiProvider,
        modelId: String,
        customBaseUrl: String,
        newApiKey: String?,
        activateImmediately: Boolean
    ) -> Unit,
    onOpenFullAiSetup: () -> Unit,
    onDownloadNano: () -> Unit,
    onToggleTempReminder: (id: String, enabled: Boolean) -> Unit,
    onUpdateTempReminder: (TemperatureReminderItem) -> Unit,
    onUpdateEveningReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onUpdateAutoBackupSettings: (AutoBackupSettings) -> Unit,
    onPickAutoBackupFolder: () -> Unit,
    onSaveDefaultBackupPassphrase: (String) -> Unit,
    onSelectAppLockMethod: (AppLockMethod) -> Unit,
    onSetPin: (pin: String, targetMethod: AppLockMethod) -> Unit,
    onDisableAppLock: () -> Unit,
    onToggleHideContentInRecents: (Boolean) -> Unit,
    onRequestDeviceSecurityAuth: (title: String, subtitle: String, onSuccess: () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onFinish: () -> Unit,
    onSkipOrClose: () -> Unit,
    currentStepIndex: Int? = null,
    onStepIndexChange: ((Int) -> Unit)? = null,
    onToggleAmoledOverride: (Boolean) -> Unit = {},
    onRefreshNano: () -> Unit = {},
    onRequestNotificationEnable: (onGranted: () -> Unit) -> Unit = { onGranted -> onGranted() },
    onOpenNotificationSettings: () -> Unit = {},
    onUpdateAutoExportSettings: (ExportContentType, AutoExportSettings) -> Unit = { _, _ -> },
    onPickAutoExportFolder: (ExportContentType) -> Unit = {},
    onUseSameAutoExportFolder: (ExportContentType, String, String) -> Unit = { _, _, _ -> },
    onSaveDefaultPdfPassphrase: (String) -> Unit = {},
    onCopyBackupPassphraseToPdf: () -> Unit = {}
) {
    val steps = OnboardingStep.entries
    var localStepIndex by rememberSaveable { mutableIntStateOf(0) }
    val stepIndex = (currentStepIndex ?: localStepIndex).coerceIn(0, steps.lastIndex)
    val setStepIndex: (Int) -> Unit = { next ->
        val clamped = next.coerceIn(0, steps.lastIndex)
        if (onStepIndexChange != null) onStepIndexChange(clamped) else localStepIndex = clamped
    }
    val currentStep = steps[stepIndex]
    val reducedMotion = rememberReducedMotionEnabled()
    val isGlass = LocalAppUiStyle.current.isGlassStyle

    var showBackupPassphraseDialog by remember { mutableStateOf(false) }
    var showPdfPassphraseDialog by remember { mutableStateOf(false) }
    var pinSetupTargetMethod by remember { mutableStateOf<AppLockMethod?>(null) }

    // Hoisted "intent to enable" flags for Step 6 so toggling ON guides prerequisite setup
    // and blocks Continue until complete (or turned back OFF).
    val prefs = state.preferences
    var wantsBackupEnabled by rememberSaveable { mutableStateOf(prefs.autoBackupSettings.enabled) }
    var wantsJournalExportEnabled by rememberSaveable { mutableStateOf(prefs.journalAutoExportSettings.enabled) }
    var wantsScreeningsExportEnabled by rememberSaveable { mutableStateOf(prefs.screeningsAutoExportSettings.enabled) }

    LaunchedEffect(wantsBackupEnabled, prefs.autoBackupSettings, prefs.hasSavedBackupPassphrase) {
        if (wantsBackupEnabled && !prefs.autoBackupSettings.enabled &&
            AutoSetupValidation.isBackupReady(prefs.autoBackupSettings, prefs.hasSavedBackupPassphrase)
        ) {
            onUpdateAutoBackupSettings(prefs.autoBackupSettings.copy(enabled = true))
        }
    }
    LaunchedEffect(wantsJournalExportEnabled, prefs.journalAutoExportSettings, prefs.hasSavedPdfPassphrase) {
        if (wantsJournalExportEnabled && !prefs.journalAutoExportSettings.enabled &&
            AutoSetupValidation.isExportReady(prefs.journalAutoExportSettings, prefs.hasSavedPdfPassphrase)
        ) {
            onUpdateAutoExportSettings(
                ExportContentType.JOURNAL_AND_MOODS,
                prefs.journalAutoExportSettings.copy(enabled = true)
            )
        }
    }
    LaunchedEffect(wantsScreeningsExportEnabled, prefs.screeningsAutoExportSettings, prefs.hasSavedPdfPassphrase) {
        if (wantsScreeningsExportEnabled && !prefs.screeningsAutoExportSettings.enabled &&
            AutoSetupValidation.isExportReady(prefs.screeningsAutoExportSettings, prefs.hasSavedPdfPassphrase)
        ) {
            onUpdateAutoExportSettings(
                ExportContentType.SCREENINGS_ONLY,
                prefs.screeningsAutoExportSettings.copy(enabled = true)
            )
        }
    }

    val backupMissing = if (wantsBackupEnabled) {
        AutoSetupValidation.missingBackupRequirements(prefs.autoBackupSettings, prefs.hasSavedBackupPassphrase)
    } else emptyList()
    val journalMissing = if (wantsJournalExportEnabled) {
        AutoSetupValidation.missingExportRequirements(prefs.journalAutoExportSettings, prefs.hasSavedPdfPassphrase)
    } else emptyList()
    val screeningsMissing = if (wantsScreeningsExportEnabled) {
        AutoSetupValidation.missingExportRequirements(prefs.screeningsAutoExportSettings, prefs.hasSavedPdfPassphrase)
    } else emptyList()

    val step6MissingHint = when {
        backupMissing.isNotEmpty() ->
            "Finish Automated Backups setup (${backupMissing.joinToString(", ")}) or turn it off to continue."
        journalMissing.isNotEmpty() ->
            "Finish Journal & Moods export setup (${journalMissing.joinToString(", ")}) or turn it off to continue."
        screeningsMissing.isNotEmpty() ->
            "Finish PHQ-9 & GAD-7 export setup (${screeningsMissing.joinToString(", ")}) or turn it off to continue."
        else -> null
    }
    val blockStep6Continue = currentStep == OnboardingStep.AUTO_BACKUPS && step6MissingHint != null

    BackHandler {
        if (stepIndex > 0) {
            setStepIndex(stepIndex - 1)
        } else if (isRerun) {
            onSkipOrClose()
        }
    }

    SonderGlassBackdropHost(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRerun) {
                                "Setup Guide · Step ${stepIndex + 1} of ${steps.size}"
                            } else {
                                "Step ${stepIndex + 1} of ${steps.size}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = onSkipOrClose,
                            modifier = Modifier.testTag("onboarding_skip_close_button")
                        ) {
                            if (isRerun) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Close")
                            } else {
                                Text("Skip setup")
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (stepIndex + 1).toFloat() / steps.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            },
            bottomBar = {
                Surface(
                    color = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (blockStep6Continue && step6MissingHint != null) {
                            Text(
                                text = step6MissingHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_step6_missing_hint")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (stepIndex > 0) {
                                OutlinedButton(
                                    onClick = { setStepIndex(stepIndex - 1) },
                                    modifier = Modifier
                                        .weight(0.4f)
                                        .height(52.dp)
                                        .testTag("onboarding_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Back")
                                }
                            }
                            Button(
                                enabled = !blockStep6Continue,
                                onClick = {
                                    if (stepIndex < steps.lastIndex) {
                                        setStepIndex(stepIndex + 1)
                                    } else {
                                        onFinish()
                                    }
                                },
                                modifier = Modifier
                                    .weight(if (stepIndex > 0) 0.6f else 1f)
                                    .height(52.dp)
                                    .testTag("onboarding_next_finish_button")
                            ) {
                                Text(
                                    when {
                                        stepIndex < steps.lastIndex -> "Continue"
                                        isRerun -> "Done"
                                        else -> "Get Started"
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (stepIndex < steps.lastIndex) {
                                        Icons.AutoMirrored.Filled.ArrowForward
                                    } else {
                                        Icons.Filled.Check
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn() togetherWith fadeOut()
                        } else {
                            val forward = targetState.ordinal >= initialState.ordinal
                            (fadeIn(animationSpec = SonderMotion.FastSpringFloat) +
                                slideInHorizontally(animationSpec = SonderMotion.SpatialSpringIntOffset) { w ->
                                    if (forward) w / 6 else -w / 6
                                }) togetherWith
                                (fadeOut(animationSpec = SonderMotion.FastSpringFloat) +
                                    slideOutHorizontally(animationSpec = SonderMotion.SpatialSpringIntOffset) { w ->
                                        if (forward) -w / 6 else w / 6
                                    })
                        }
                    },
                    label = "onboarding_step_transition"
                ) { step ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "header_${step.name}") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Text(
                                    text = step.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        when (step) {
                            OnboardingStep.WELCOME -> item { WelcomeStepContent(isRerun = isRerun) }
                            OnboardingStep.PERSONALIZATION -> item {
                                PersonalizationStepContent(
                                    state = state,
                                    onSaveUserName = onSaveUserName,
                                    onToggleShareNameWithAi = onToggleShareNameWithAi,
                                    onSaveAiAssistantName = onSaveAiAssistantName,
                                    onShowMessage = onShowMessage
                                )
                            }
                            OnboardingStep.APPEARANCE -> item {
                                AppearanceStepContent(
                                    state = state,
                                    onSelectThemeMode = onSelectThemeMode,
                                    onSelectColorPalette = onSelectColorPalette,
                                    onSelectUiStyle = onSelectUiStyle,
                                    onToggleAmoledTrueBlack = onToggleAmoledTrueBlack,
                                    onToggleAmoledOverride = onToggleAmoledOverride
                                )
                            }
                            OnboardingStep.AI_SETUP -> item {
                                AiSetupStepContent(
                                    state = state,
                                    onSelectAiMode = onSelectAiMode,
                                    onSaveByokConfig = onSaveByokConfig,
                                    onOpenFullAiSetup = onOpenFullAiSetup,
                                    onDownloadNano = onDownloadNano,
                                    onRefreshNano = onRefreshNano,
                                    onShowMessage = onShowMessage
                                )
                            }
                            OnboardingStep.REMINDERS -> item {
                                RemindersStepContent(
                                    state = state,
                                    onToggleTempReminder = onToggleTempReminder,
                                    onUpdateTempReminder = onUpdateTempReminder,
                                    onUpdateEveningReminder = onUpdateEveningReminder,
                                    onUpdateScreeningReminder = onUpdateScreeningReminder,
                                    onRequestNotificationEnable = onRequestNotificationEnable,
                                    onOpenNotificationSettings = onOpenNotificationSettings
                                )
                            }
                            OnboardingStep.AUTO_BACKUPS -> item {
                                AutoBackupsStepContent(
                                    state = state,
                                    wantsBackupEnabled = wantsBackupEnabled,
                                    onWantsBackupEnabledChange = { wantsBackupEnabled = it },
                                    wantsJournalExportEnabled = wantsJournalExportEnabled,
                                    onWantsJournalExportEnabledChange = { wantsJournalExportEnabled = it },
                                    wantsScreeningsExportEnabled = wantsScreeningsExportEnabled,
                                    onWantsScreeningsExportEnabledChange = { wantsScreeningsExportEnabled = it },
                                    onUpdateAutoBackupSettings = onUpdateAutoBackupSettings,
                                    onPickAutoBackupFolder = onPickAutoBackupFolder,
                                    onRequestSetBackupPassphrase = { showBackupPassphraseDialog = true },
                                    onUpdateAutoExportSettings = onUpdateAutoExportSettings,
                                    onPickAutoExportFolder = onPickAutoExportFolder,
                                    onUseSameAutoExportFolder = onUseSameAutoExportFolder,
                                    onRequestSetPdfPassphrase = { showPdfPassphraseDialog = true },
                                    onCopyBackupPassphraseToPdf = onCopyBackupPassphraseToPdf
                                )
                            }
                            OnboardingStep.APP_LOCK -> item {
                                AppLockStepContent(
                                    state = state,
                                    onSelectAppLockMethod = onSelectAppLockMethod,
                                    onRequestPinSetup = { target -> pinSetupTargetMethod = target },
                                    onDisableAppLock = onDisableAppLock,
                                    onToggleHideContentInRecents = onToggleHideContentInRecents,
                                    onRequestDeviceSecurityAuth = onRequestDeviceSecurityAuth
                                )
                            }
                            OnboardingStep.SUMMARY -> item {
                                SummaryStepContent(state = state)
                            }
                        }

                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (showBackupPassphraseDialog) {
        VaultPassphraseDialog(
            title = "Set Backup Passphrase",
            subtitle = "Encrypted automatically with Android Keystore AES-256-GCM. Remember this passphrase to restore encrypted backups.",
            confirmLabel = "Save Passphrase",
            requireConfirmation = true,
            onConfirm = { passphrase ->
                showBackupPassphraseDialog = false
                onSaveDefaultBackupPassphrase(passphrase)
            },
            onDismiss = { showBackupPassphraseDialog = false }
        )
    }

    if (showPdfPassphraseDialog) {
        VaultPassphraseDialog(
            title = "Set Saved PDF Passphrase",
            subtitle = "Used to AES-256 password-protect automated PDF reports (at least 8 characters).",
            confirmLabel = "Save Passphrase",
            requireConfirmation = true,
            onConfirm = { passphrase ->
                showPdfPassphraseDialog = false
                onSaveDefaultPdfPassphrase(passphrase)
            },
            onDismiss = { showPdfPassphraseDialog = false }
        )
    }

    pinSetupTargetMethod?.let { target ->
        OnboardingPinSetupDialog(
            title = "Set 4-Digit Passcode",
            onConfirm = { pin ->
                pinSetupTargetMethod = null
                onSetPin(pin, target)
            },
            onDismiss = { pinSetupTargetMethod = null }
        )
    }
}

@Composable
private fun WelcomeStepContent(isRerun: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SonderStyledCard(accented = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = if (isRerun) {
                        "Review & update your setup"
                    } else {
                        "100% On-Device · No Accounts Required"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (isRerun) {
                        "Your current preferences are prefilled throughout this guide. Adjust anything you like—changes apply immediately, and you can close anytime."
                    } else {
                        "Your emotional check-ins, journals, and PHQ-9/GAD-7 screenings live privately on your device with zero cloud sign-in or telemetry."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.disclaimer_app_general) + " " +
                        stringResource(R.string.disclaimer_screening_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "What we'll configure (takes ~1 minute):",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                listOf(
                    "Personalization (optional name & AI companion name)",
                    "Theme, color palette, and UI style",
                    "AI opt-in / opt-out (Gemini Nano or BYOK API keys)",
                    "Check-in & screening reminders",
                    "Automated backups, exports & optional App Lock"
                ).forEach { line ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalizationStepContent(
    state: SonderUiState,
    onSaveUserName: (String) -> Unit,
    onToggleShareNameWithAi: (Boolean) -> Unit,
    onSaveAiAssistantName: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val prefs = state.preferences
    var userNameDraft by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var aiNameDraft by remember(prefs.aiAssistantName) { mutableStateOf(prefs.resolvedAiName) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Your Name (Optional)", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Used gently in Today greetings, Insights, and exported reports. Leave blank to stay unnamed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = userNameDraft,
                    onValueChange = {
                        userNameDraft = it.take(PersonalizationFormatter.MAX_USER_NAME_LENGTH)
                    },
                    label = { Text("First name or nickname") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveUserName(userNameDraft)
                            onShowMessage(
                                if (userNameDraft.isBlank()) "Name cleared." else "Saved name: ${userNameDraft.trim()}."
                            )
                        }
                    ) { Text("Save Name") }
                    if (prefs.hasUserName || userNameDraft.isNotBlank()) {
                        TextButton(onClick = {
                            userNameDraft = ""
                            onSaveUserName("")
                        }) { Text("Clear") }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Share my name with AI", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Lets AI greet you naturally (included in prompts if using BYOK).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.shareNameWithAi,
                        onCheckedChange = onToggleShareNameWithAi
                    )
                }
            }
        }

        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("AI Companion Name", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = aiNameDraft,
                    onValueChange = {
                        aiNameDraft = it.take(AiModelLabelFormatter.MAX_AI_NAME_LENGTH)
                    },
                    label = { Text("Companion name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        onSaveAiAssistantName(aiNameDraft)
                        onShowMessage("Companion name updated.")
                    }) { Text("Save") }
                    TextButton(onClick = {
                        aiNameDraft = AiModelLabelFormatter.DEFAULT_AI_NAME
                        onSaveAiAssistantName(AiModelLabelFormatter.DEFAULT_AI_NAME)
                    }) { Text("Reset to Sonder") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AppearanceStepContent(
    state: SonderUiState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectColorPalette: (ColorPaletteTheme) -> Unit,
    onSelectUiStyle: (AppUiStyle) -> Unit,
    onToggleAmoledTrueBlack: (Boolean) -> Unit,
    onToggleAmoledOverride: (Boolean) -> Unit
) {
    val prefs = state.preferences
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val sdkInt = Build.VERSION.SDK_INT
    val supportsDynamic = sdkInt >= Build.VERSION_CODES.S
    val amoledSupport = remember(context) { AmoledDisplayHelper.detectAmoledSupport(context) }
    val amoledSwitchInteractive = amoledSupport.isLikelySupported || prefs.amoledOverrideEnabled
    val dynamicPrimaryColor = remember(supportsDynamic, isDark) {
        if (supportsDynamic) {
            if (isDark) dynamicDarkColorScheme(context).primary
            else dynamicLightColorScheme(context).primary
        } else null
    }
    val metrics = LocalUiStyleMetrics.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Theme Mode
        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = prefs.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, AppThemeMode.entries.size),
                            label = { Text(mode.label, maxLines = 1) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (amoledSwitchInteractive) 1f else 0.55f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "True Black Dark Mode (AMOLED)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (amoledSwitchInteractive) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            }
                        )
                        Text(
                            text = if (amoledSupport.isLikelySupported) {
                                amoledSupport.reason
                            } else {
                                "OLED/AMOLED display not confirmed on this device. Enable override below if your screen supports true black."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.amoledTrueBlackEnabled,
                        enabled = amoledSwitchInteractive,
                        onCheckedChange = onToggleAmoledTrueBlack,
                        modifier = Modifier.testTag("onboarding_amoled_true_black_switch")
                    )
                }

                if (!amoledSupport.isLikelySupported) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Show True Black Override",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Allow toggling #000000 backgrounds even though panel detection was uncertain.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.amoledOverrideEnabled,
                            onCheckedChange = { overrideOn ->
                                onToggleAmoledOverride(overrideOn)
                                if (!overrideOn && prefs.amoledTrueBlackEnabled) {
                                    onToggleAmoledTrueBlack(false)
                                }
                            },
                            modifier = Modifier.testTag("onboarding_amoled_override_switch")
                        )
                    }
                }
            }
        }

        // UI Style
        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("UI Style", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Updates live so you can preview immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppUiStyle.entries.forEach { style ->
                    val supported = style.isSupportedOn(sdkInt)
                    val selected = supported && prefs.uiStyle == style
                    val unavailableReason = style.unavailableReason(sdkInt)
                    SonderStyledSubCard(
                        accented = selected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (supported) 1f else 0.48f)
                            .clickable(enabled = supported) { onSelectUiStyle(style) }
                            .testTag("onboarding_ui_style_${style.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                enabled = supported,
                                onClick = { if (supported) onSelectUiStyle(style) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (supported) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    }
                                )
                                Text(
                                    text = unavailableReason ?: style.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Color Palette
        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Color Palette", style = MaterialTheme.typography.titleMedium)
                ColorPaletteTheme.entries.forEach { palette ->
                    val isDynamicItem = palette == ColorPaletteTheme.DYNAMIC_WALLPAPER
                    val supported = !isDynamicItem || supportsDynamic
                    val selected = supported && prefs.colorPalette == palette
                    val swatchColor = if (isDynamicItem && dynamicPrimaryColor != null) {
                        dynamicPrimaryColor
                    } else {
                        Color(palette.swatchHex)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(metrics.cardCornerRadius.coerceAtMost(14.dp)))
                            .alpha(if (supported) 1f else 0.48f)
                            .clickable(enabled = supported) { onSelectColorPalette(palette) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("onboarding_color_palette_${palette.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = palette.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (supported) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                }
                            )
                            Text(
                                text = if (!supported) "Requires Android 12 or higher" else palette.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiSetupStepContent(
    state: SonderUiState,
    onSelectAiMode: (AiEngineMode) -> Unit,
    onSaveByokConfig: (
        provider: CustomAiProvider,
        modelId: String,
        customBaseUrl: String,
        newApiKey: String?,
        activateImmediately: Boolean
    ) -> Unit,
    onOpenFullAiSetup: () -> Unit,
    onDownloadNano: () -> Unit,
    onRefreshNano: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = state.preferences
    var selectedProvider by remember(prefs.activeCustomProvider) { mutableStateOf(prefs.activeCustomProvider) }
    val providerCfg = prefs.customProviders[selectedProvider] ?: CustomProviderConfig(provider = selectedProvider)
    var modelInput by remember(selectedProvider, providerCfg.modelId) { mutableStateOf(providerCfg.modelId) }
    var baseUrlInput by remember(selectedProvider, providerCfg.customBaseUrl) { mutableStateOf(providerCfg.customBaseUrl) }
    var apiKeyDraft by remember(selectedProvider) { mutableStateOf("") }
    var showKey by remember(selectedProvider) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // AI Off Option
        AiChoiceCard(
            title = "Keep AI Off (Default)",
            subtitle = "100% manual & offline. Open-Ended, Prompt-Based journaling, check-ins, charts, and screenings work fully without AI.",
            icon = Icons.Outlined.Block,
            selected = prefs.aiEngineMode == AiEngineMode.OFF,
            onClick = { onSelectAiMode(AiEngineMode.OFF) }
        )

        // On-Device Gemini Nano Option (gated by live AICore availability check, matching Settings)
        val nano = state.nanoAvailability
        val nanoSelectable = nano.isSelectable
        val isNanoSelected = nanoSelectable && (
            prefs.aiEngineMode == AiEngineMode.ON_DEVICE_ONLY ||
                prefs.aiEngineMode == AiEngineMode.AUTO_ON_DEVICE_FIRST
            )
        val nanoStatusText = when (nano) {
            NanoAvailability.Checking -> "Checking AICore availability…"
            NanoAvailability.Available -> "Ready on this device — private offline AI."
            NanoAvailability.Downloadable -> "Supported on this device — tap Download to enable."
            is NanoAvailability.Downloading -> "Downloading Gemini Nano (${nano.bytesDownloaded / (1024 * 1024)} MB)…"
            is NanoAvailability.Unavailable -> nano.reason
        }
        SonderStyledCard(
            accented = isNanoSelected,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_ai_nano_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (nanoSelectable) 1f else 0.48f)
                        .clickable(enabled = nanoSelectable) {
                            onSelectAiMode(AiEngineMode.AUTO_ON_DEVICE_FIRST)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RadioButton(
                        selected = isNanoSelected,
                        enabled = nanoSelectable,
                        onClick = { if (nanoSelectable) onSelectAiMode(AiEngineMode.AUTO_ON_DEVICE_FIRST) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "On-Device Gemini Nano",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (nanoSelectable) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            }
                        )
                        Text(
                            text = nanoStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (nano is NanoAvailability.Checking || nano is NanoAvailability.Downloading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
                when (nano) {
                    NanoAvailability.Downloadable -> {
                        OutlinedButton(onClick = onDownloadNano, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download Gemini Nano")
                        }
                    }
                    is NanoAvailability.Unavailable -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onRefreshNano,
                                modifier = Modifier.testTag("onboarding_nano_recheck_button")
                            ) {
                                Text("Recheck")
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }

        // BYOK Option with Inline Setup
        val isByokSelected = prefs.aiEngineMode == AiEngineMode.CUSTOM_BYOK
        SonderStyledCard(
            accented = isByokSelected,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectAiMode(AiEngineMode.CUSTOM_BYOK) }
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RadioButton(
                        selected = isByokSelected,
                        onClick = { onSelectAiMode(AiEngineMode.CUSTOM_BYOK) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bring Your Own Key (BYOK)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Use your own API key from Gemini, OpenAI, Grok, Groq, OpenRouter, or an OpenAI-compatible endpoint.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Inline quick-setup when BYOK is chosen
                if (isByokSelected) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Online AI models MAY use shared data for training purposes under that provider's Terms & Privacy Policy. Prefer on-device Gemini Nano for maximum privacy.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomAiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = selectedProvider == provider,
                                onClick = { selectedProvider = provider },
                                label = { Text(provider.shortName) }
                            )
                        }
                    }

                    if (selectedProvider.hasLegalLinks) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedProvider.termsOfUseUrl.isNotBlank()) {
                                TextButton(onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(selectedProvider.termsOfUseUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }) {
                                    Text("Terms", style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                                }
                            }
                            if (selectedProvider.privacyPolicyUrl.isNotBlank()) {
                                TextButton(onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(selectedProvider.privacyPolicyUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }) {
                                    Text("Privacy Policy", style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }

                    if (selectedProvider.requiresCustomBaseUrl) {
                        OutlinedTextField(
                            value = baseUrlInput,
                            onValueChange = { baseUrlInput = it },
                            label = { Text("HTTPS Base URL") },
                            placeholder = { Text("https://api.example.com/v1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = {
                            Text(
                                if (providerCfg.hasApiKey) {
                                    "API Key (Saved: ${providerCfg.keyPreview})"
                                } else {
                                    "API Key (${selectedProvider.keyHint})"
                                }
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectedProvider.presetModels.forEach { preset ->
                            FilterChip(
                                selected = modelInput == preset,
                                onClick = { modelInput = preset },
                                label = { Text(preset, maxLines = 1) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val effectiveKey = apiKeyDraft.trim().ifBlank { null }
                                if (effectiveKey == null && !providerCfg.hasApiKey && !selectedProvider.requiresCustomBaseUrl) {
                                    onShowMessage("Enter an API key for ${selectedProvider.displayName}, or pick AI Off.")
                                } else {
                                    onSaveByokConfig(
                                        selectedProvider,
                                        modelInput.ifBlank { selectedProvider.presetModels.first() },
                                        baseUrlInput,
                                        effectiveKey,
                                        true
                                    )
                                    apiKeyDraft = ""
                                    onShowMessage("${selectedProvider.displayName} saved & activated.")
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Key")
                        }
                        OutlinedButton(onClick = onOpenFullAiSetup) {
                            Text("Full Setup")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiChoiceCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    SonderStyledCard(
        accented = selected,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Icon(icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindersStepContent(
    state: SonderUiState,
    onToggleTempReminder: (id: String, enabled: Boolean) -> Unit,
    onUpdateTempReminder: (TemperatureReminderItem) -> Unit,
    onUpdateEveningReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit,
    onRequestNotificationEnable: (onGranted: () -> Unit) -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    val prefs = state.preferences
    val primaryTemp = prefs.tempReminders.firstOrNull()
    val notificationsDenied =
        state.notificationPermissionStatus == NotificationPermissionStatus.DENIED_OR_DISABLED
    var editingTimeTarget by remember { mutableStateOf<String?>(null) }

    fun formatTime(hour: Int, minute: Int): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", h12, minute, amPm)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (notificationsDenied) {
            SonderStyledSubCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenNotificationSettings() }
                    .testTag("onboarding_notifications_denied_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Notifications are turned off in Android Settings · Tap to enable.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (primaryTemp != null) {
            OnboardingReminderCard(
                title = "Temperature Check-In",
                subtitle = "Daily at ${formatTime(primaryTemp.hour, primaryTemp.minute)} (tap to change)",
                checked = primaryTemp.enabled,
                enabled = !notificationsDenied,
                switchTestTag = "onboarding_temp_reminder_switch",
                onRowClick = {
                    if (notificationsDenied) onOpenNotificationSettings()
                    else editingTimeTarget = "temp"
                },
                onDisabledSwitchClick = onOpenNotificationSettings,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        onRequestNotificationEnable {
                            onToggleTempReminder(primaryTemp.id, true)
                        }
                    } else {
                        onToggleTempReminder(primaryTemp.id, false)
                    }
                }
            )
        }

        OnboardingReminderCard(
            title = "End-of-Day Reflection",
            subtitle = "Daily at ${formatTime(prefs.eveningReminderHour, prefs.eveningReminderMinute)} (tap to change)",
            checked = prefs.eveningReminderEnabled,
            enabled = !notificationsDenied,
            switchTestTag = "onboarding_evening_reminder_switch",
            onRowClick = {
                if (notificationsDenied) onOpenNotificationSettings()
                else editingTimeTarget = "evening"
            },
            onDisabledSwitchClick = onOpenNotificationSettings,
            onCheckedChange = { enabled ->
                if (enabled) {
                    onRequestNotificationEnable {
                        onUpdateEveningReminder(true, prefs.eveningReminderHour, prefs.eveningReminderMinute)
                    }
                } else {
                    onUpdateEveningReminder(false, prefs.eveningReminderHour, prefs.eveningReminderMinute)
                }
            }
        )

        OnboardingReminderCard(
            title = "PHQ-9 & GAD-7 Check-Ins",
            subtitle = "${prefs.screeningReminder.frequencyDisplayLabel()} at ${formatTime(prefs.screeningReminder.hour, prefs.screeningReminder.minute)}",
            checked = prefs.screeningReminder.enabled,
            enabled = !notificationsDenied,
            switchTestTag = "onboarding_screening_reminder_switch",
            onRowClick = {
                if (notificationsDenied) onOpenNotificationSettings()
                else editingTimeTarget = "screening"
            },
            onDisabledSwitchClick = onOpenNotificationSettings,
            onCheckedChange = { enabled ->
                if (enabled) {
                    onRequestNotificationEnable {
                        onUpdateScreeningReminder(prefs.screeningReminder.copy(enabled = true))
                    }
                } else {
                    onUpdateScreeningReminder(prefs.screeningReminder.copy(enabled = false))
                }
            }
        )

        Text(
            text = "You can add multiple reminders, custom weekday schedules, and custom sounds later in Settings → Reminders.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (editingTimeTarget != null) {
        val (initHour, initMin) = when (editingTimeTarget) {
            "temp" -> (primaryTemp?.hour ?: 13) to (primaryTemp?.minute ?: 0)
            "evening" -> prefs.eveningReminderHour to prefs.eveningReminderMinute
            else -> prefs.screeningReminder.hour to prefs.screeningReminder.minute
        }
        val pickerState = rememberTimePickerState(initialHour = initHour, initialMinute = initMin)
        AlertDialog(
            onDismissRequest = { editingTimeTarget = null },
            title = { Text("Choose Reminder Time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    when (editingTimeTarget) {
                        "temp" -> primaryTemp?.let {
                            onUpdateTempReminder(it.copy(hour = pickerState.hour, minute = pickerState.minute))
                        }
                        "evening" -> onUpdateEveningReminder(prefs.eveningReminderEnabled, pickerState.hour, pickerState.minute)
                        "screening" -> onUpdateScreeningReminder(
                            prefs.screeningReminder.copy(hour = pickerState.hour, minute = pickerState.minute)
                        )
                    }
                    editingTimeTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingTimeTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun OnboardingReminderCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    switchTestTag: String,
    onRowClick: () -> Unit,
    onDisabledSwitchClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.48f)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onRowClick)
                    .padding(end = 10.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (enabled) subtitle else "Notifications off · Tap to open Android Settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                Switch(
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(switchTestTag)
                )
                if (!enabled) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(onClick = onDisabledSwitchClick)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AutoBackupsStepContent(
    state: SonderUiState,
    wantsBackupEnabled: Boolean,
    onWantsBackupEnabledChange: (Boolean) -> Unit,
    wantsJournalExportEnabled: Boolean,
    onWantsJournalExportEnabledChange: (Boolean) -> Unit,
    wantsScreeningsExportEnabled: Boolean,
    onWantsScreeningsExportEnabledChange: (Boolean) -> Unit,
    onUpdateAutoBackupSettings: (AutoBackupSettings) -> Unit,
    onPickAutoBackupFolder: () -> Unit,
    onRequestSetBackupPassphrase: () -> Unit,
    onUpdateAutoExportSettings: (ExportContentType, AutoExportSettings) -> Unit,
    onPickAutoExportFolder: (ExportContentType) -> Unit,
    onUseSameAutoExportFolder: (ExportContentType, String, String) -> Unit,
    onRequestSetPdfPassphrase: () -> Unit,
    onCopyBackupPassphraseToPdf: () -> Unit
) {
    val prefs = state.preferences
    val auto = prefs.autoBackupSettings
    val hasBackupPassphrase = prefs.hasSavedBackupPassphrase
    val hasPdfPassphrase = prefs.hasSavedPdfPassphrase
    val journalCfg = prefs.journalAutoExportSettings
    val screeningsCfg = prefs.screeningsAutoExportSettings

    var backupExpanded by rememberSaveable { mutableStateOf(true) }
    var journalExpanded by rememberSaveable { mutableStateOf(wantsJournalExportEnabled || journalCfg.enabled) }
    var screeningsExpanded by rememberSaveable { mutableStateOf(wantsScreeningsExportEnabled || screeningsCfg.enabled) }

    val backupMissing = if (wantsBackupEnabled) {
        AutoSetupValidation.missingBackupRequirements(auto, hasBackupPassphrase)
    } else emptyList()

    fun applyBackupUpdate(candidate: AutoBackupSettings) {
        val effective = if (wantsBackupEnabled && AutoSetupValidation.isBackupReady(candidate, hasBackupPassphrase)) {
            candidate.copy(enabled = true)
        } else {
            candidate.copy(enabled = false)
        }
        onUpdateAutoBackupSettings(effective)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Card 1: Automated Backups (.sonderbackup)
        SonderStyledCard(
            accented = wantsBackupEnabled || auto.enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { backupExpanded = !backupExpanded }
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Automated Backups",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when {
                                    backupMissing.isNotEmpty() -> "Setup needed: ${backupMissing.joinToString(", ")}"
                                    auto.enabled -> auto.summaryLabel()
                                    else -> "Local .sonderbackup copies (optional)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (backupMissing.isNotEmpty()) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Icon(
                            imageVector = if (backupExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (backupExpanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = wantsBackupEnabled || auto.enabled,
                        onCheckedChange = { enable ->
                            onWantsBackupEnabledChange(enable)
                            if (enable) {
                                backupExpanded = true
                                if (AutoSetupValidation.isBackupReady(auto, hasBackupPassphrase)) {
                                    onUpdateAutoBackupSettings(auto.copy(enabled = true))
                                }
                            } else {
                                onUpdateAutoBackupSettings(auto.copy(enabled = false))
                            }
                        },
                        modifier = Modifier.testTag("onboarding_auto_backup_switch")
                    )
                }

                AnimatedVisibility(visible = backupExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        OutlinedButton(
                            onClick = onPickAutoBackupFolder,
                            border = if (wantsBackupEnabled && !auto.hasFolderSelected) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_auto_backup_folder_button")
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (auto.hasFolderSelected) {
                                    "Folder: ${auto.folderDisplayName.ifBlank { "Selected" }}"
                                } else {
                                    "Choose Backup Folder"
                                }
                            )
                        }

                        Text("Frequency", style = MaterialTheme.typography.labelLarge)
                        val freqs = listOf(AutoBackupFrequency.DAILY, AutoBackupFrequency.WEEKLY, AutoBackupFrequency.MONTHLY)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            freqs.forEachIndexed { idx, freq ->
                                SegmentedButton(
                                    selected = auto.frequency == freq,
                                    onClick = { applyBackupUpdate(auto.copy(frequency = freq)) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, freqs.size),
                                    label = { Text(freq.label, maxLines = 1) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text("Encrypt backups (AES-256)", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = if (hasBackupPassphrase) {
                                        "Saved passphrase configured."
                                    } else {
                                        "Set a passphrase before enabling encrypted backups."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (wantsBackupEnabled && auto.encrypted && !hasBackupPassphrase) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Switch(
                                checked = auto.encrypted,
                                onCheckedChange = { enc ->
                                    applyBackupUpdate(auto.copy(encrypted = enc))
                                },
                                modifier = Modifier.testTag("onboarding_auto_backup_encrypt_switch")
                            )
                        }

                        if (auto.encrypted) {
                            OutlinedButton(
                                onClick = onRequestSetBackupPassphrase,
                                border = if (wantsBackupEnabled && !hasBackupPassphrase) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                                } else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_auto_backup_passphrase_button")
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (hasBackupPassphrase) "Update Saved Passphrase" else "Set Backup Passphrase")
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Automated Export — Journal & Moods
        val journalFolderShortcuts = buildList {
            if (auto.hasFolderSelected && auto.folderUriString != journalCfg.folderUriString) {
                add(Triple("Use Backup Folder", auto.folderUriString, auto.folderDisplayName))
            }
            if (screeningsCfg.hasFolderSelected &&
                screeningsCfg.folderUriString != journalCfg.folderUriString &&
                screeningsCfg.folderUriString != auto.folderUriString
            ) {
                add(Triple("Use PHQ-9 & GAD-7 Folder", screeningsCfg.folderUriString, screeningsCfg.folderDisplayName))
            }
        }
        OnboardingAutoExportCard(
            title = "Automated Export: Journal & Moods",
            defaultSubtitle = "Scheduled PDF or Markdown journal reports",
            contentType = ExportContentType.JOURNAL_AND_MOODS,
            settings = journalCfg,
            wantsEnabled = wantsJournalExportEnabled,
            expanded = journalExpanded,
            onToggleExpanded = { journalExpanded = !journalExpanded },
            hasSavedBackupPassphrase = hasBackupPassphrase,
            hasSavedPdfPassphrase = hasPdfPassphrase,
            folderShortcuts = journalFolderShortcuts,
            onWantsEnabledChange = { enable ->
                onWantsJournalExportEnabledChange(enable)
                if (enable) {
                    journalExpanded = true
                    if (AutoSetupValidation.isExportReady(journalCfg, hasPdfPassphrase)) {
                        onUpdateAutoExportSettings(
                            ExportContentType.JOURNAL_AND_MOODS,
                            journalCfg.copy(enabled = true)
                        )
                    }
                } else {
                    onUpdateAutoExportSettings(
                        ExportContentType.JOURNAL_AND_MOODS,
                        journalCfg.copy(enabled = false)
                    )
                }
            },
            onUpdateSettings = { candidate ->
                val effective = if (wantsJournalExportEnabled &&
                    AutoSetupValidation.isExportReady(candidate, hasPdfPassphrase)
                ) {
                    candidate.copy(enabled = true)
                } else {
                    candidate.copy(enabled = false)
                }
                onUpdateAutoExportSettings(ExportContentType.JOURNAL_AND_MOODS, effective)
            },
            onPickFolder = { onPickAutoExportFolder(ExportContentType.JOURNAL_AND_MOODS) },
            onUseShortcutFolder = { uri, name ->
                onUseSameAutoExportFolder(ExportContentType.JOURNAL_AND_MOODS, uri, name)
            },
            onRequestSetPdfPassphrase = onRequestSetPdfPassphrase,
            onCopyBackupPassphraseToPdf = onCopyBackupPassphraseToPdf
        )

        // Card 3: Automated Export — PHQ-9 & GAD-7
        val screeningsFolderShortcuts = buildList {
            if (auto.hasFolderSelected && auto.folderUriString != screeningsCfg.folderUriString) {
                add(Triple("Use Backup Folder", auto.folderUriString, auto.folderDisplayName))
            }
            if (journalCfg.hasFolderSelected &&
                journalCfg.folderUriString != screeningsCfg.folderUriString &&
                journalCfg.folderUriString != auto.folderUriString
            ) {
                add(Triple("Use Journal Folder", journalCfg.folderUriString, journalCfg.folderDisplayName))
            }
        }
        OnboardingAutoExportCard(
            title = "Automated Export: PHQ-9 & GAD-7",
            defaultSubtitle = "Scheduled PDF or Markdown screening reports",
            contentType = ExportContentType.SCREENINGS_ONLY,
            settings = screeningsCfg,
            wantsEnabled = wantsScreeningsExportEnabled,
            expanded = screeningsExpanded,
            onToggleExpanded = { screeningsExpanded = !screeningsExpanded },
            hasSavedBackupPassphrase = hasBackupPassphrase,
            hasSavedPdfPassphrase = hasPdfPassphrase,
            folderShortcuts = screeningsFolderShortcuts,
            onWantsEnabledChange = { enable ->
                onWantsScreeningsExportEnabledChange(enable)
                if (enable) {
                    screeningsExpanded = true
                    if (AutoSetupValidation.isExportReady(screeningsCfg, hasPdfPassphrase)) {
                        onUpdateAutoExportSettings(
                            ExportContentType.SCREENINGS_ONLY,
                            screeningsCfg.copy(enabled = true)
                        )
                    }
                } else {
                    onUpdateAutoExportSettings(
                        ExportContentType.SCREENINGS_ONLY,
                        screeningsCfg.copy(enabled = false)
                    )
                }
            },
            onUpdateSettings = { candidate ->
                val effective = if (wantsScreeningsExportEnabled &&
                    AutoSetupValidation.isExportReady(candidate, hasPdfPassphrase)
                ) {
                    candidate.copy(enabled = true)
                } else {
                    candidate.copy(enabled = false)
                }
                onUpdateAutoExportSettings(ExportContentType.SCREENINGS_ONLY, effective)
            },
            onPickFolder = { onPickAutoExportFolder(ExportContentType.SCREENINGS_ONLY) },
            onUseShortcutFolder = { uri, name ->
                onUseSameAutoExportFolder(ExportContentType.SCREENINGS_ONLY, uri, name)
            },
            onRequestSetPdfPassphrase = onRequestSetPdfPassphrase,
            onCopyBackupPassphraseToPdf = onCopyBackupPassphraseToPdf
        )

        Text(
            text = "All backups and exports stay strictly in folders you choose. Fine-tune retention or run manual exports anytime in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OnboardingAutoExportCard(
    title: String,
    defaultSubtitle: String,
    contentType: ExportContentType,
    settings: AutoExportSettings,
    wantsEnabled: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    hasSavedBackupPassphrase: Boolean,
    hasSavedPdfPassphrase: Boolean,
    folderShortcuts: List<Triple<String, String, String>>,
    onWantsEnabledChange: (Boolean) -> Unit,
    onUpdateSettings: (AutoExportSettings) -> Unit,
    onPickFolder: () -> Unit,
    onUseShortcutFolder: (uriString: String, displayName: String) -> Unit,
    onRequestSetPdfPassphrase: () -> Unit,
    onCopyBackupPassphraseToPdf: () -> Unit
) {
    val tagPrefix = "onboarding_auto_export_${contentType.name.lowercase()}"
    val missing = if (wantsEnabled) {
        AutoSetupValidation.missingExportRequirements(settings, hasSavedPdfPassphrase)
    } else emptyList()

    SonderStyledCard(
        accented = wantsEnabled || settings.enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onToggleExpanded() }
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                missing.isNotEmpty() -> "Setup needed: ${missing.joinToString(", ")}"
                                settings.enabled -> settings.summaryLabel()
                                else -> defaultSubtitle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (missing.isNotEmpty()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = wantsEnabled || settings.enabled,
                    onCheckedChange = onWantsEnabledChange,
                    modifier = Modifier.testTag("${tagPrefix}_switch")
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedButton(
                        onClick = onPickFolder,
                        border = if (wantsEnabled && !settings.hasFolderSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${tagPrefix}_folder_button")
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (settings.hasFolderSelected) {
                                "Folder: ${settings.folderDisplayName.ifBlank { "Selected" }}"
                            } else {
                                "Choose Export Folder"
                            }
                        )
                    }

                    if (folderShortcuts.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            folderShortcuts.forEach { (label, uri, name) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onUseShortcutFolder(uri, name) },
                                    label = { Text(label, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Text("Format", style = MaterialTheme.typography.labelLarge)
                    val formats = listOf(ExportFormat.PDF, ExportFormat.MARKDOWN)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        formats.forEachIndexed { idx, fmt ->
                            SegmentedButton(
                                selected = settings.format == fmt,
                                onClick = { onUpdateSettings(settings.copy(format = fmt)) },
                                shape = SegmentedButtonDefaults.itemShape(idx, formats.size),
                                label = { Text(fmt.extension.uppercase(), maxLines = 1) }
                            )
                        }
                    }

                    Text("Frequency", style = MaterialTheme.typography.labelLarge)
                    val freqs = listOf(
                        AutoExportFrequency.DAILY,
                        AutoExportFrequency.WEEKLY,
                        AutoExportFrequency.BI_WEEKLY,
                        AutoExportFrequency.MONTHLY
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        freqs.forEach { freq ->
                            FilterChip(
                                selected = settings.frequency == freq,
                                onClick = { onUpdateSettings(settings.copy(frequency = freq)) },
                                label = { Text(freq.label, maxLines = 1) }
                            )
                        }
                    }

                    Text("Date Window", style = MaterialTheme.typography.labelLarge)
                    val windows = listOf(
                        ExportPresetRange.LAST_7_DAYS,
                        ExportPresetRange.LAST_14_DAYS,
                        ExportPresetRange.LAST_30_DAYS,
                        ExportPresetRange.ALL_TIME
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        windows.forEach { window ->
                            FilterChip(
                                selected = settings.dateWindowPreset == window,
                                onClick = { onUpdateSettings(settings.copy(dateWindowPreset = window)) },
                                label = { Text(window.label, maxLines = 1) }
                            )
                        }
                    }

                    if (settings.format == ExportFormat.PDF) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text("Password-Protect PDF (AES-256)", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = if (hasSavedPdfPassphrase) {
                                        "Saved PDF passphrase configured."
                                    } else {
                                        "Requires a saved PDF passphrase (8+ characters)."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (wantsEnabled && settings.isPdfProtectionActive && !hasSavedPdfPassphrase) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Switch(
                                checked = settings.passwordProtectPdf,
                                onCheckedChange = { protect ->
                                    onUpdateSettings(settings.copy(passwordProtectPdf = protect))
                                },
                                modifier = Modifier.testTag("${tagPrefix}_protect_switch")
                            )
                        }

                        if (settings.passwordProtectPdf) {
                            OutlinedButton(
                                onClick = onRequestSetPdfPassphrase,
                                border = if (wantsEnabled && !hasSavedPdfPassphrase) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                                } else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("${tagPrefix}_passphrase_button")
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (hasSavedPdfPassphrase) "Update Saved PDF Passphrase"
                                    else "Set PDF Passphrase"
                                )
                            }
                            if (hasSavedBackupPassphrase && !hasSavedPdfPassphrase) {
                                TextButton(
                                    onClick = onCopyBackupPassphraseToPdf,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("${tagPrefix}_use_backup_passphrase_button")
                                ) {
                                    Text("Use Backup Passphrase")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockStepContent(
    state: SonderUiState,
    onSelectAppLockMethod: (AppLockMethod) -> Unit,
    onRequestPinSetup: (AppLockMethod) -> Unit,
    onDisableAppLock: () -> Unit,
    onToggleHideContentInRecents: (Boolean) -> Unit,
    onRequestDeviceSecurityAuth: (title: String, subtitle: String, onSuccess: () -> Unit) -> Unit
) {
    val prefs = state.preferences
    val deviceCanAuth = state.deviceAuthCapability.isAvailable

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLockMethod.entries.forEach { method ->
                    val requiresDevice = method == AppLockMethod.DEVICE_SECURITY || method == AppLockMethod.DEVICE_AND_PIN
                    val enabled = !requiresDevice || deviceCanAuth
                    val selected = prefs.appLockMethod == method

                    SonderStyledSubCard(
                        accented = selected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (enabled) 1f else 0.45f)
                            .clickable(enabled = enabled) {
                                when (method) {
                                    AppLockMethod.NONE -> onDisableAppLock()
                                    AppLockMethod.DEVICE_SECURITY -> {
                                        onRequestDeviceSecurityAuth(
                                            "Enable Device Security Lock",
                                            "Verify your fingerprint, face, or screen lock."
                                        ) { onSelectAppLockMethod(AppLockMethod.DEVICE_SECURITY) }
                                    }
                                    AppLockMethod.APP_PIN -> onRequestPinSetup(AppLockMethod.APP_PIN)
                                    AppLockMethod.DEVICE_AND_PIN -> {
                                        onRequestDeviceSecurityAuth(
                                            "Enable Device Security + Passcode",
                                            "Verify your screen lock before setting a backup passcode."
                                        ) { onRequestPinSetup(AppLockMethod.DEVICE_AND_PIN) }
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(selected = selected, enabled = enabled, onClick = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(method.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (!enabled) "Requires a screen lock in Android Settings." else method.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (prefs.isAppLockEnabled) 1f else 0.48f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Hide Sonder in Recents",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (prefs.isAppLockEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            }
                        )
                        Text(
                            text = "Blurs preview in the app switcher when App Lock is enabled.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.hideContentInRecents,
                        enabled = prefs.isAppLockEnabled,
                        onCheckedChange = onToggleHideContentInRecents,
                        modifier = Modifier.testTag("onboarding_hide_recents_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStepContent(state: SonderUiState) {
    val prefs = state.preferences
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SonderStyledCard(accented = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryRow("Name", if (prefs.hasUserName) prefs.resolvedUserName else "Not set (optional)")
                SummaryRow("AI Companion", prefs.resolvedAiName)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SummaryRow("Theme", "${prefs.themeMode.label}${if (prefs.amoledTrueBlackEnabled) " · True Black" else ""}")
                SummaryRow("UI Style", prefs.uiStyle.label)
                SummaryRow("Color Palette", prefs.colorPalette.label)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SummaryRow("AI Engine", state.activeAiBadgeText)
                SummaryRow("Active Reminders", "${prefs.activeReminderCount} enabled")
                SummaryRow("Automated Backups", prefs.autoBackupSettings.summaryLabel())
                SummaryRow("Journal & Moods Export", prefs.journalAutoExportSettings.summaryLabel())
                SummaryRow("PHQ-9 & GAD-7 Export", prefs.screeningsAutoExportSettings.summaryLabel())
                SummaryRow("App Lock", prefs.appLockMethod.label)
            }
        }

        SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Text(
                    text = "You can adjust any preference anytime in Settings, or re-run this setup guide from Settings → About.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun OnboardingPinSetupDialog(
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(4)
                        error = null
                    },
                    label = { Text("4-digit passcode") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter(Char::isDigit).take(4)
                        error = null
                    },
                    label = { Text("Confirm passcode") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pin.length != 4 -> error = "Please enter exactly 4 digits."
                    pin != confirmPin -> error = "Passcodes don't match."
                    else -> onConfirm(pin)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

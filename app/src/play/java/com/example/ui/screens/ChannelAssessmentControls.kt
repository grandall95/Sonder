package com.example.ui.screens

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.AssessmentType
import com.example.data.model.AutoBackupSettings
import com.example.data.model.AutoExportSettings
import com.example.data.model.ExportContentType
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.UserPreferences
import com.example.data.model.WellnessAssessment
import com.example.ui.SonderUiState

@Composable
internal fun ChannelAssessmentOverlayContent(
    type: AssessmentType,
    state: SonderUiState,
    onSubmit: (answers: List<Int>, difficultyAnswer: Int?, onSaved: (WellnessAssessment) -> Unit) -> Unit,
    onOpenResources: () -> Unit,
    onDone: () -> Unit
) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onDone() }
}

internal fun LazyListScope.channelTodayAssessmentBannerItem(
    state: SonderUiState,
    onStartAssessment: (AssessmentType) -> Unit
) = Unit

internal fun LazyListScope.channelInsightsAssessmentHubItem(
    state: SonderUiState,
    onStartAssessment: (AssessmentType) -> Unit
) = Unit

internal fun LazyListScope.channelSettingsScreeningExportItem(
    state: SonderUiState,
    prefs: UserPreferences,
    onUpdateAutoExportSettings: (ExportContentType, AutoExportSettings) -> Unit,
    onPickAutoExportFolder: (ExportContentType) -> Unit,
    onUseSameAutoExportFolder: (ExportContentType, String, String) -> Unit,
    onSetPdfPassphraseShortcut: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRunAutoExportNow: (ExportContentType) -> Unit,
    onShowMessage: (String) -> Unit
) = Unit

internal fun LazyListScope.channelSettingsScreeningReminderItem(
    schedule: ScreeningReminderSchedule,
    startDatePretty: String,
    notificationsDenied: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit,
    onOpenTimePicker: () -> Unit,
    onOpenStartDatePicker: () -> Unit
) = Unit

@Composable
internal fun ChannelSettingsScreeningReminderPickers(
    schedule: ScreeningReminderSchedule,
    showTimePicker: Boolean,
    showStartDatePicker: Boolean,
    onDismissTimePicker: () -> Unit,
    onDismissStartDatePicker: () -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit
) = Unit

@Composable
internal fun channelOnboardingWelcomeDisclaimerText(): String =
    stringResource(R.string.disclaimer_app_general)

@Composable
internal fun ChannelOnboardingScreeningReminderRow(
    prefs: UserPreferences,
    notificationsDenied: Boolean,
    formattedTime: String,
    onOpenNotificationSettings: () -> Unit,
    onEditTime: () -> Unit,
    onRequestNotificationEnable: (onAllowed: () -> Unit) -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit
) = Unit

@Composable
internal fun ChannelOnboardingScreeningExportCard(
    prefs: UserPreferences,
    wantsScreeningsExportEnabled: Boolean,
    onWantsScreeningsExportEnabledChange: (Boolean) -> Unit,
    hasBackupPassphrase: Boolean,
    hasPdfPassphrase: Boolean,
    onUpdateAutoExportSettings: (ExportContentType, AutoExportSettings) -> Unit,
    onPickAutoExportFolder: (ExportContentType) -> Unit,
    onUseSameAutoExportFolder: (ExportContentType, String, String) -> Unit,
    onRequestSetPdfPassphrase: () -> Unit,
    onCopyBackupPassphraseToPdf: () -> Unit
) = Unit

internal fun channelOnboardingJournalShortcut(
    journalCfg: AutoExportSettings,
    screeningsCfg: AutoExportSettings,
    auto: AutoBackupSettings
): Triple<String, String, String>? = null

@Composable
internal fun ChannelOnboardingSummaryScreeningRow(prefs: UserPreferences) = Unit

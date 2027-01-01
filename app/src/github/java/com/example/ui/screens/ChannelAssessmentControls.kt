package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AssessmentType
import com.example.data.model.AutoBackupSettings
import com.example.data.model.AutoExportSettings
import com.example.data.model.AutoSetupValidation
import com.example.data.model.ExportContentType
import com.example.data.model.ScreeningReminderFrequency
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.UserPreferences
import com.example.data.model.WellnessAssessment
import com.example.ui.SonderUiState
import com.example.ui.components.AssessmentTrendChart
import com.example.ui.theme.SonderStyledCard
import com.example.ui.theme.SonderStyledSubCard
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ChannelAssessmentOverlayContent(
    type: AssessmentType,
    state: SonderUiState,
    onSubmit: (answers: List<Int>, difficultyAnswer: Int?, onSaved: (WellnessAssessment) -> Unit) -> Unit,
    onOpenResources: () -> Unit,
    onDone: () -> Unit
) {
    val previous = if (type == AssessmentType.PHQ9) state.latestPhq9 else state.latestGad7
    AssessmentScreen(
        type = type,
        previousAssessment = previous,
        onSubmit = onSubmit,
        onOpenResources = onOpenResources,
        onDone = onDone
    )
}

internal fun LazyListScope.channelTodayAssessmentBannerItem(
    state: SonderUiState,
    onStartAssessment: (AssessmentType) -> Unit
) {
    if (state.isPhq9Due || state.isGad7Due) {
        item {
            BiweeklyDueBanner(
                phq9Due = state.isPhq9Due,
                gad7Due = state.isGad7Due,
                onStartAssessment = onStartAssessment
            )
        }
    }
}

@Composable
private fun BiweeklyDueBanner(
    phq9Due: Boolean,
    gad7Due: Boolean,
    onStartAssessment: (AssessmentType) -> Unit
) {
    SonderStyledCard(
        accented = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("biweekly_assessment_due_banner")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bi-Weekly Wellness Check-In Due",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Track your two-week mood (PHQ-9) & anxiety (GAD-7) trends.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (phq9Due) {
                    Button(
                        onClick = { onStartAssessment(AssessmentType.PHQ9) },
                        modifier = Modifier.testTag("banner_start_phq9_button")
                    ) {
                        Text("Take PHQ-9")
                    }
                }
                if (gad7Due) {
                    FilledTonalButton(
                        onClick = { onStartAssessment(AssessmentType.GAD7) },
                        modifier = Modifier.testTag("banner_start_gad7_button")
                    ) {
                        Text("Take GAD-7")
                    }
                }
            }
            Text(
                text = stringResource(R.string.disclaimer_screening_short),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun LazyListScope.channelInsightsAssessmentHubItem(
    state: SonderUiState,
    onStartAssessment: (AssessmentType) -> Unit
) {
    item {
        SectionCard(title = "Bi-Weekly Screenings (PHQ-9 & GAD-7)") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AssessmentStatusTile(
                        type = AssessmentType.PHQ9,
                        latest = state.latestPhq9,
                        daysSince = state.daysSinceLastPhq9,
                        isDue = state.isPhq9Due,
                        onStart = { onStartAssessment(AssessmentType.PHQ9) },
                        modifier = Modifier.weight(1f)
                    )
                    AssessmentStatusTile(
                        type = AssessmentType.GAD7,
                        latest = state.latestGad7,
                        daysSince = state.daysSinceLastGad7,
                        isDue = state.isGad7Due,
                        onStart = { onStartAssessment(AssessmentType.GAD7) },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                AssessmentTrendChart(assessments = state.allAssessments)

                if (state.preferences.screeningReminder.enabled) {
                    Text(
                        text = "Next scheduled reminder: ${state.preferences.screeningReminder.formattedNextCheckIn()} (${state.preferences.screeningReminder.frequencyDisplayLabel()}).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "PHQ-9 and GAD-7 screenings are for personal reflection and are not medical diagnoses.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AssessmentStatusTile(
    type: AssessmentType,
    latest: WellnessAssessment?,
    daysSince: Int?,
    isDue: Boolean,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    SonderStyledSubCard(
        accented = isDue,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = type.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (latest != null) {
                Text(
                    text = "${latest.totalScore}/${type.maxScore} · ${latest.severityBand}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                val nextDays = (14 - (daysSince ?: 0)).coerceAtLeast(0)
                Text(
                    text = if (isDue) "Due now" else "Next in $nextDays days",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Not taken yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Due now",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            FilledTonalButton(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insights_take_${type.name.lowercase()}_button")
            ) {
                Text(if (latest == null) "Begin" else "Retake")
            }
        }
    }
}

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
) {
    item {
        AutoExportSectionCard(
            contentType = ExportContentType.SCREENINGS_ONLY,
            settings = prefs.screeningsAutoExportSettings,
            hasSavedPdfPassphrase = prefs.hasSavedPdfPassphrase,
            otherFolderUriString = prefs.journalAutoExportSettings.folderUriString,
            otherFolderDisplayName = prefs.journalAutoExportSettings.folderDisplayName,
            isBusy = state.isScreeningsAutoExporting,
            onUpdateSettings = { updated ->
                onUpdateAutoExportSettings(ExportContentType.SCREENINGS_ONLY, updated)
            },
            onPickFolder = { onPickAutoExportFolder(ExportContentType.SCREENINGS_ONLY) },
            onUseSameFolderAsOther = { uriStr, label ->
                onUseSameAutoExportFolder(ExportContentType.SCREENINGS_ONLY, uriStr, label)
            },
            onSetPdfPassphraseShortcut = onSetPdfPassphraseShortcut,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onRunExportNow = { onRunAutoExportNow(ExportContentType.SCREENINGS_ONLY) },
            onShowMessage = onShowMessage
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.channelSettingsScreeningReminderItem(
    schedule: ScreeningReminderSchedule,
    startDatePretty: String,
    notificationsDenied: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit,
    onOpenTimePicker: () -> Unit,
    onOpenStartDatePicker: () -> Unit
) {
    item {
        SettingsSectionCard(title = "PHQ-9 & GAD-7 Check-Ins") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (notificationsDenied) 0.48f else 1f)
                    .let { mod ->
                        if (notificationsDenied) mod.clickable { onOpenNotificationSettings() } else mod
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Scheduled Screening Reminder",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (notificationsDenied) {
                            "Notifications are off · Tap to open Android Settings."
                        } else {
                            "Combined reminder for your PHQ-9 & GAD-7 check-ins."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    Switch(
                        checked = schedule.enabled,
                        enabled = !notificationsDenied,
                        onCheckedChange = { enabled ->
                            onUpdateScreeningReminder(schedule.copy(enabled = enabled))
                        },
                        modifier = Modifier.testTag("screening_reminder_switch")
                    )
                    if (notificationsDenied) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { onOpenNotificationSettings() }
                        )
                    }
                }
            }

            SonderStyledSubCard(
                accented = schedule.enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("screening_next_checkin_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventRepeat,
                        contentDescription = null,
                        tint = if (schedule.enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (schedule.enabled) "Next Check-In" else "Schedule Paused",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (schedule.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = if (schedule.enabled) {
                                "${schedule.formattedNextCheckIn()} · ${schedule.frequencyDisplayLabel()}"
                            } else {
                                "Turn on above to activate your ${schedule.frequencyDisplayLabel().lowercase(Locale.getDefault())} reminder."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (schedule.enabled) 1f else 0.58f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SonderStyledSubCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTimePicker() }
                            .testTag("screening_reminder_time_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Time",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatReminderTime(schedule.hour, schedule.minute),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    SonderStyledSubCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenStartDatePicker() }
                            .testTag("screening_reminder_start_date_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Start Date",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = startDatePretty,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Frequency",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScreeningReminderFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = schedule.frequency == freq,
                                onClick = {
                                    val defaultInterval = when (freq) {
                                        ScreeningReminderFrequency.CUSTOM_DAYS ->
                                            schedule.customIntervalValue.coerceIn(1, 365)
                                        ScreeningReminderFrequency.CUSTOM_WEEKS ->
                                            schedule.customIntervalValue.coerceIn(1, 52)
                                        else -> schedule.customIntervalValue
                                    }
                                    onUpdateScreeningReminder(
                                        schedule.copy(
                                            frequency = freq,
                                            customIntervalValue = defaultInterval
                                        )
                                    )
                                },
                                label = { Text(freq.label) },
                                modifier = Modifier.testTag("screening_freq_${freq.name.lowercase()}")
                            )
                        }
                    }
                }

                if (schedule.frequency == ScreeningReminderFrequency.CUSTOM_DAYS ||
                    schedule.frequency == ScreeningReminderFrequency.CUSTOM_WEEKS
                ) {
                    val isWeeks = schedule.frequency == ScreeningReminderFrequency.CUSTOM_WEEKS
                    val maxVal = if (isWeeks) 52 else 365
                    val currentVal = schedule.customIntervalValue.coerceIn(1, maxVal)
                    val unitLabel = if (isWeeks) {
                        if (currentVal == 1) "week" else "weeks"
                    } else {
                        if (currentVal == 1) "day" else "days"
                    }
                    SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Repeat Interval",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Every $currentVal $unitLabel",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val updated = (currentVal - 1).coerceAtLeast(1)
                                        onUpdateScreeningReminder(schedule.copy(customIntervalValue = updated))
                                    },
                                    enabled = currentVal > 1,
                                    modifier = Modifier.testTag("screening_interval_minus")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease interval")
                                }
                                Text(
                                    text = "$currentVal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val updated = (currentVal + 1).coerceAtMost(maxVal)
                                        onUpdateScreeningReminder(schedule.copy(customIntervalValue = updated))
                                    },
                                    enabled = currentVal < maxVal,
                                    modifier = Modifier.testTag("screening_interval_plus")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase interval")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelSettingsScreeningReminderPickers(
    schedule: ScreeningReminderSchedule,
    showTimePicker: Boolean,
    showStartDatePicker: Boolean,
    onDismissTimePicker: () -> Unit,
    onDismissStartDatePicker: () -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit
) {
    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = schedule.hour,
            initialMinute = schedule.minute
        )
        AlertDialog(
            onDismissRequest = onDismissTimePicker,
            title = { Text("PHQ-9 & GAD-7 Reminder Time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateScreeningReminder(
                            schedule.copy(
                                hour = pickerState.hour,
                                minute = pickerState.minute,
                                enabled = true
                            )
                        )
                        onDismissTimePicker()
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = onDismissTimePicker) { Text("Cancel") }
            }
        )
    }

    if (showStartDatePicker) {
        val initialMillis = schedule.parsedStartDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = onDismissStartDatePicker,
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onUpdateScreeningReminder(
                                schedule.copy(
                                    startDateIso = picked.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                    enabled = true
                                )
                            )
                        }
                        onDismissStartDatePicker()
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = onDismissStartDatePicker) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
internal fun channelOnboardingWelcomeDisclaimerText(): String =
    stringResource(R.string.disclaimer_app_general) + " " +
        stringResource(R.string.disclaimer_screening_short)

@Composable
internal fun ChannelOnboardingScreeningReminderRow(
    prefs: UserPreferences,
    notificationsDenied: Boolean,
    formattedTime: String,
    onOpenNotificationSettings: () -> Unit,
    onEditTime: () -> Unit,
    onRequestNotificationEnable: (onAllowed: () -> Unit) -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit
) {
    OnboardingReminderCard(
        title = "PHQ-9 & GAD-7 Check-Ins",
        subtitle = "${prefs.screeningReminder.frequencyDisplayLabel()} at $formattedTime",
        checked = prefs.screeningReminder.enabled,
        enabled = !notificationsDenied,
        switchTestTag = "onboarding_screening_reminder_switch",
        onRowClick = {
            if (notificationsDenied) onOpenNotificationSettings()
            else onEditTime()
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
}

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
) {
    val auto = prefs.autoBackupSettings
    val journalCfg = prefs.journalAutoExportSettings
    val screeningsCfg = prefs.screeningsAutoExportSettings
    var screeningsExpanded by remember { mutableStateOf(wantsScreeningsExportEnabled || screeningsCfg.enabled) }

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
}

internal fun channelOnboardingJournalShortcut(
    journalCfg: AutoExportSettings,
    screeningsCfg: AutoExportSettings,
    auto: AutoBackupSettings
): Triple<String, String, String>? {
    return if (screeningsCfg.hasFolderSelected &&
        screeningsCfg.folderUriString != journalCfg.folderUriString &&
        screeningsCfg.folderUriString != auto.folderUriString
    ) {
        Triple("Use PHQ-9 & GAD-7 Folder", screeningsCfg.folderUriString, screeningsCfg.folderDisplayName)
    } else {
        null
    }
}

@Composable
internal fun ChannelOnboardingSummaryScreeningRow(prefs: UserPreferences) {
    SummaryRow("PHQ-9 & GAD-7 Export", prefs.screeningsAutoExportSettings.summaryLabel())
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AutoBackupRetentionMode
import com.example.data.model.AutoExportFrequency
import com.example.data.model.AutoExportSettings
import com.example.data.model.ExportContentType
import com.example.data.model.ExportFormat
import com.example.data.model.ExportPresetRange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedPdfPassphraseCard(
    hasSavedPdfPassphrase: Boolean,
    hasSavedBackupPassphrase: Boolean,
    onSetOrUpdatePassphrase: () -> Unit,
    onMatchBackupPassphrase: () -> Unit,
    onRemovePassphrase: () -> Unit
) {
    SettingsSectionCard(title = "Saved PDF Passphrase") {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (hasSavedPdfPassphrase) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (hasSavedPdfPassphrase) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (hasSavedPdfPassphrase) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                    contentDescription = null,
                    tint = if (hasSavedPdfPassphrase) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (hasSavedPdfPassphrase) {
                            "PDF Passphrase Set · Android Keystore Protected"
                        } else {
                            "No Saved PDF Passphrase"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (hasSavedPdfPassphrase) {
                            "Used automatically for password-protected automated PDF reports and offered as the default for on-demand PDFs. You can still choose a one-time passphrase anytime."
                        } else {
                            "Optional for on-demand PDF exports. Required only if you enable password protection for automated PDF report exports."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!hasSavedPdfPassphrase) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onSetOrUpdatePassphrase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("set_pdf_passphrase_button")
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set PDF Passphrase")
                }
                if (hasSavedBackupPassphrase) {
                    OutlinedButton(
                        onClick = onMatchBackupPassphrase,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("match_backup_pdf_passphrase_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Match Saved Backup Passphrase")
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onSetOrUpdatePassphrase,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("update_pdf_passphrase_button")
                    ) {
                        Text("Update Passphrase")
                    }
                    OutlinedButton(
                        onClick = onRemovePassphrase,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_pdf_passphrase_button")
                    ) {
                        Text("Remove")
                    }
                }
                if (hasSavedBackupPassphrase) {
                    OutlinedButton(
                        onClick = onMatchBackupPassphrase,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("match_backup_pdf_passphrase_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Update to Match Saved Backup Passphrase")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoExportSectionCard(
    contentType: ExportContentType,
    settings: AutoExportSettings,
    hasSavedPdfPassphrase: Boolean,
    otherFolderUriString: String,
    otherFolderDisplayName: String,
    isBusy: Boolean,
    onUpdateSettings: (AutoExportSettings) -> Unit,
    onPickFolder: () -> Unit,
    onUseSameFolderAsOther: (uriString: String, displayName: String) -> Unit,
    onSetPdfPassphraseShortcut: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRunExportNow: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val slug = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "journal"
        ExportContentType.SCREENINGS_ONLY -> "screenings"
    }
    val cardTitle = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "Automated Export: Journal & Moods"
        ExportContentType.SCREENINGS_ONLY -> "Automated Export: PHQ-9 & GAD-7"
    }
    val otherLabel = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> "PHQ-9 & GAD-7"
        ExportContentType.SCREENINGS_ONLY -> "Journal & Moods"
    }
    val canRunNow = settings.hasFolderSelected &&
        (!settings.isPdfProtectionActive || hasSavedPdfPassphrase)

    SettingsSectionCard(title = cardTitle) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Schedule ${contentType.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = if (settings.enabled) {
                        "Active · ${settings.summaryLabel()}"
                    } else {
                        "Independent schedule, format, folder, and date range."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.enabled,
                onCheckedChange = { enable ->
                    if (enable && !settings.hasFolderSelected) {
                        onShowMessage("Choose a destination folder for ${contentType.label} first.")
                        onPickFolder()
                    } else if (enable && settings.isPdfProtectionActive && !hasSavedPdfPassphrase) {
                        onShowMessage("Set a saved PDF passphrase before enabling password-protected automated exports.")
                        onSetPdfPassphraseShortcut()
                    } else {
                        onUpdateSettings(settings.copy(enabled = enable))
                    }
                },
                modifier = Modifier.testTag("auto_export_${slug}_enabled_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Destination Folder",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (settings.hasFolderSelected) {
                                settings.folderDisplayName.ifBlank { "Selected Folder" }
                            } else {
                                "No folder selected yet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.hasFolderSelected) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = onPickFolder,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auto_export_${slug}_pick_folder_button")
                    ) {
                        Text(if (settings.hasFolderSelected) "Change" else "Choose")
                    }
                }
            }

            if (otherFolderUriString.isNotBlank() && otherFolderUriString != settings.folderUriString) {
                TextButton(
                    onClick = { onUseSameFolderAsOther(otherFolderUriString, otherFolderDisplayName) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auto_export_${slug}_use_same_folder_button")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Use same folder as $otherLabel (${otherFolderDisplayName.ifBlank { "Selected Folder" }})")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Format", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ExportFormat.entries.forEachIndexed { idx, fmt ->
                    SegmentedButton(
                        selected = settings.format == fmt,
                        onClick = { onUpdateSettings(settings.copy(format = fmt)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = ExportFormat.entries.size
                        ),
                        label = { Text(if (fmt == ExportFormat.PDF) "PDF" else "Markdown") },
                        modifier = Modifier.testTag("auto_export_${slug}_format_${fmt.name.lowercase()}")
                    )
                }
            }
        }

        AnimatedVisibility(visible = settings.format == ExportFormat.PDF) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdateSettings(settings.copy(passwordProtectPdf = !settings.passwordProtectPdf))
                        }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Password-Protect PDF",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = "AES-256 encrypts each exported PDF with your Saved PDF Passphrase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.passwordProtectPdf,
                        onCheckedChange = { protect ->
                            onUpdateSettings(settings.copy(passwordProtectPdf = protect))
                        },
                        modifier = Modifier.testTag("auto_export_${slug}_password_protect_switch")
                    )
                }

                AnimatedVisibility(visible = settings.passwordProtectPdf && !hasSavedPdfPassphrase) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Password-protected automated PDFs require a saved PDF passphrase.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = onSetPdfPassphraseShortcut,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("auto_export_${slug}_set_passphrase_shortcut")
                            ) {
                                Text("Set Now")
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Frequency", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AutoExportFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = settings.frequency == freq,
                        onClick = { onUpdateSettings(settings.copy(frequency = freq)) },
                        label = { Text(freq.label) },
                        modifier = Modifier.testTag("auto_export_${slug}_freq_${freq.name.lowercase()}")
                    )
                }
            }
            AnimatedVisibility(visible = settings.frequency == AutoExportFrequency.CUSTOM_DAYS) {
                var customDaysDraft by remember(settings.customIntervalDays) {
                    mutableStateOf(settings.customIntervalDays.toString())
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Every", style = MaterialTheme.typography.bodyMedium)
                    IconButton(
                        onClick = {
                            val next = (settings.customIntervalDays - 1).coerceIn(1, 365)
                            customDaysDraft = next.toString()
                            onUpdateSettings(settings.copy(customIntervalDays = next))
                        },
                        enabled = settings.customIntervalDays > 1,
                        modifier = Modifier.testTag("auto_export_${slug}_custom_days_minus")
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease days")
                    }
                    OutlinedTextField(
                        value = customDaysDraft,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            customDaysDraft = digits
                            digits.toIntOrNull()?.let { parsed ->
                                if (parsed in 1..365) {
                                    onUpdateSettings(settings.copy(customIntervalDays = parsed))
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(84.dp)
                            .testTag("auto_export_${slug}_custom_days_input")
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.customIntervalDays + 1).coerceIn(1, 365)
                            customDaysDraft = next.toString()
                            onUpdateSettings(settings.copy(customIntervalDays = next))
                        },
                        enabled = settings.customIntervalDays < 365,
                        modifier = Modifier.testTag("auto_export_${slug}_custom_days_plus")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Increase days")
                    }
                    Text(
                        text = if (settings.customIntervalDays == 1) "day" else "days",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Entries Included (Date Window)", style = MaterialTheme.typography.labelLarge)
            Text(
                text = "Picked independently of export frequency. Defaults to Last 7 Days.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExportPresetRange.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.dateWindowPreset == preset,
                        onClick = { onUpdateSettings(settings.copy(dateWindowPreset = preset)) },
                        label = { Text(preset.label) },
                        modifier = Modifier.testTag("auto_export_${slug}_window_${preset.name.lowercase()}")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Report Retention", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(3, 5, 10).forEach { count ->
                    val selected = settings.retentionMode == AutoBackupRetentionMode.KEEP_LAST_N &&
                        settings.retentionCount == count
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdateSettings(
                                settings.copy(
                                    retentionMode = AutoBackupRetentionMode.KEEP_LAST_N,
                                    retentionCount = count
                                )
                            )
                        },
                        label = { Text("Keep $count") },
                        modifier = Modifier.testTag("auto_export_${slug}_keep_$count")
                    )
                }
                val isCustomCount = settings.retentionMode == AutoBackupRetentionMode.KEEP_LAST_N &&
                    settings.retentionCount !in setOf(3, 5, 10)
                FilterChip(
                    selected = isCustomCount,
                    onClick = {
                        val fallback = if (settings.retentionCount in setOf(3, 5, 10)) 7 else settings.retentionCount
                        onUpdateSettings(
                            settings.copy(
                                retentionMode = AutoBackupRetentionMode.KEEP_LAST_N,
                                retentionCount = fallback
                            )
                        )
                    },
                    label = {
                        Text(if (isCustomCount) "Keep ${settings.retentionCount}" else "Custom")
                    },
                    modifier = Modifier.testTag("auto_export_${slug}_keep_custom")
                )
                FilterChip(
                    selected = settings.retentionMode == AutoBackupRetentionMode.KEEP_ALL,
                    onClick = {
                        onUpdateSettings(
                            settings.copy(retentionMode = AutoBackupRetentionMode.KEEP_ALL)
                        )
                    },
                    label = { Text("Keep All") },
                    modifier = Modifier.testTag("auto_export_${slug}_retention_keep_all")
                )
            }
            AnimatedVisibility(visible = settings.retentionMode == AutoBackupRetentionMode.KEEP_LAST_N) {
                var retentionDraft by remember(settings.retentionCount) {
                    mutableStateOf(settings.retentionCount.toString())
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Keep past",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.retentionCount - 1).coerceIn(1, 100)
                            retentionDraft = next.toString()
                            onUpdateSettings(settings.copy(retentionCount = next))
                        },
                        enabled = settings.retentionCount > 1,
                        modifier = Modifier.testTag("auto_export_${slug}_retention_minus")
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease kept reports")
                    }
                    OutlinedTextField(
                        value = retentionDraft,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            retentionDraft = digits
                            digits.toIntOrNull()?.let { parsed ->
                                if (parsed in 1..100) {
                                    onUpdateSettings(settings.copy(retentionCount = parsed))
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(80.dp)
                            .testTag("auto_export_${slug}_retention_input")
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.retentionCount + 1).coerceIn(1, 100)
                            retentionDraft = next.toString()
                            onUpdateSettings(settings.copy(retentionCount = next))
                        },
                        enabled = settings.retentionCount < 100,
                        modifier = Modifier.testTag("auto_export_${slug}_retention_plus")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Increase kept reports")
                    }
                    Text(
                        text = if (settings.retentionCount == 1) "report" else "reports",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Completion Alert Notification",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Text(
                    text = "Silent by default. Turn on to be notified when this automated export finishes or fails.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.notifyOnCompletion,
                onCheckedChange = { enable ->
                    if (enable) onRequestNotificationPermission()
                    onUpdateSettings(settings.copy(notifyOnCompletion = enable))
                },
                modifier = Modifier.testTag("auto_export_${slug}_notify_switch")
            )
        }

        settings.lastRunAtMillis?.let { lastAt ->
            val timeLabel = remember(lastAt) {
                SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(lastAt))
            }
            val isOk = settings.lastRunSuccess == true
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isOk) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isOk) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isOk) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = if (isOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isOk) "Last Export · $timeLabel" else "Last Attempt Failed · $timeLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (settings.lastRunMessage.isNotBlank()) {
                            Text(
                                text = settings.lastRunMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = onRunExportNow,
            enabled = canRunNow && !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("auto_export_${slug}_run_now_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Exporting…")
            } else {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export ${contentType.label} Now")
            }
        }
    }
}

@Composable
fun PdfPassphraseChoiceDialog(
    onUseSaved: () -> Unit,
    onUseOneTime: () -> Unit,
    onUpdateSavedAndExport: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Password-Protected PDF", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "You have a saved PDF passphrase. Choose how to protect this report:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onUseSaved,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_export_use_saved_button")
                ) {
                    Text("Use Saved PDF Passphrase")
                }
                FilledTonalButton(
                    onClick = onUseOneTime,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_export_one_time_button")
                ) {
                    Text("Use One-Time Passphrase")
                }
                OutlinedButton(
                    onClick = onUpdateSavedAndExport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_export_update_saved_button")
                ) {
                    Text("Update Saved Passphrase & Export")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

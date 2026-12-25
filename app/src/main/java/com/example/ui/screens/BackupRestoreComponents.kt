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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AutoBackupFrequency
import com.example.data.model.AutoBackupRetentionMode
import com.example.data.model.AutoBackupSettings
import com.example.data.model.BackupEnvelopeHeader
import com.example.data.model.BackupRestoreConflictMode
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomatedBackupCard(
    settings: AutoBackupSettings,
    hasSavedPassphrase: Boolean,
    configuredApiKeyCount: Int,
    isBusy: Boolean,
    onUpdateSettings: (AutoBackupSettings) -> Unit,
    onPickFolder: () -> Unit,
    onSetPassphraseShortcut: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRunBackupNow: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val canEnableAutoBackup = settings.hasFolderSelected &&
        (!settings.encrypted || hasSavedPassphrase)

    SettingsSectionCard(title = "Automated Backups") {
        // Master toggle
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
                        text = "Schedule Automated Backups",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = if (settings.enabled) {
                        "Active · ${settings.summaryLabel()}"
                    } else {
                        "Automatically save .sonderbackup files to a folder you choose."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.enabled,
                onCheckedChange = { enable ->
                    if (enable && !settings.hasFolderSelected) {
                        onShowMessage("Choose a destination folder first.")
                        onPickFolder()
                    } else if (enable && settings.encrypted && !hasSavedPassphrase) {
                        onShowMessage("Set a saved backup passphrase before enabling encrypted automated backups.")
                        onSetPassphraseShortcut()
                    } else {
                        onUpdateSettings(settings.copy(enabled = enable))
                    }
                },
                modifier = Modifier.testTag("auto_backup_enabled_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Destination Folder Picker Row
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
                        text = "Backup Folder",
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
                    modifier = Modifier.testTag("auto_backup_pick_folder_button")
                ) {
                    Text(if (settings.hasFolderSelected) "Change" else "Choose")
                }
            }
        }

        // Frequency Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Frequency",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AutoBackupFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = settings.frequency == freq,
                        onClick = {
                            onUpdateSettings(settings.copy(frequency = freq))
                        },
                        label = { Text(freq.label) },
                        modifier = Modifier.testTag("auto_backup_freq_${freq.name.lowercase()}")
                    )
                }
            }
            AnimatedVisibility(visible = settings.frequency == AutoBackupFrequency.CUSTOM_DAYS) {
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
                    Text(
                        text = "Every",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.customIntervalDays - 1).coerceIn(1, 365)
                            customDaysDraft = next.toString()
                            onUpdateSettings(settings.copy(customIntervalDays = next))
                        },
                        enabled = settings.customIntervalDays > 1,
                        modifier = Modifier.testTag("auto_backup_custom_days_minus")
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
                            .testTag("auto_backup_custom_days_input")
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.customIntervalDays + 1).coerceIn(1, 365)
                            customDaysDraft = next.toString()
                            onUpdateSettings(settings.copy(customIntervalDays = next))
                        },
                        enabled = settings.customIntervalDays < 365,
                        modifier = Modifier.testTag("auto_backup_custom_days_plus")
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

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Backup Type (Encrypted vs Unencrypted)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Backup Type",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onUpdateSettings(settings.copy(encrypted = true))
                    }
                    .padding(vertical = 2.dp)
                    .testTag("auto_backup_type_encrypted"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = settings.encrypted,
                    onClick = { onUpdateSettings(settings.copy(encrypted = true)) }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Encrypted (Uses saved passphrase)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }

            AnimatedVisibility(visible = settings.encrypted && !hasSavedPassphrase) {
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
                            text = "Encrypted automated backups require a saved passphrase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = onSetPassphraseShortcut,
                            modifier = Modifier.testTag("auto_backup_set_passphrase_shortcut")
                        ) {
                            Text("Set Now")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onUpdateSettings(settings.copy(encrypted = false))
                    }
                    .padding(vertical = 2.dp)
                    .testTag("auto_backup_type_unencrypted"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = !settings.encrypted,
                    onClick = { onUpdateSettings(settings.copy(encrypted = false)) }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Unencrypted (Plain JSON)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }

        // Include API Keys Switch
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
                        Icons.Outlined.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Include AI API Keys",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Text(
                    text = if (configuredApiKeyCount > 0) {
                        "Include your $configuredApiKeyCount saved BYOK API key(s) in automated backups."
                    } else {
                        "No BYOK API keys currently saved on this device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.includeApiKeys,
                onCheckedChange = { onUpdateSettings(settings.copy(includeApiKeys = it)) },
                modifier = Modifier.testTag("auto_backup_include_api_keys_switch")
            )
        }

        AnimatedVisibility(visible = !settings.encrypted && settings.includeApiKeys) {
            UnencryptedApiKeysWarningBanner(
                tag = "auto_unencrypted_api_keys_warning"
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Retention Policy
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Backup Retention",
                style = MaterialTheme.typography.labelLarge
            )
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
                        modifier = Modifier.testTag("auto_backup_keep_$count")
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
                    modifier = Modifier.testTag("auto_backup_keep_custom")
                )
                FilterChip(
                    selected = settings.retentionMode == AutoBackupRetentionMode.KEEP_ALL,
                    onClick = {
                        onUpdateSettings(
                            settings.copy(retentionMode = AutoBackupRetentionMode.KEEP_ALL)
                        )
                    },
                    label = { Text("Keep All") },
                    modifier = Modifier.testTag("auto_backup_retention_keep_all")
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
                        modifier = Modifier.testTag("auto_backup_retention_minus")
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease kept backups")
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
                            .testTag("auto_backup_retention_input")
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.retentionCount + 1).coerceIn(1, 100)
                            retentionDraft = next.toString()
                            onUpdateSettings(settings.copy(retentionCount = next))
                        },
                        enabled = settings.retentionCount < 100,
                        modifier = Modifier.testTag("auto_backup_retention_plus")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Increase kept backups")
                    }
                    Text(
                        text = if (settings.retentionCount == 1) "backup" else "backups",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Optional Completion Alert Toggle (Silent by Default)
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
                    text = "Silent by default. Turn on to receive a notification when an automated backup completes or needs attention.",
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
                modifier = Modifier.testTag("auto_backup_notify_switch")
            )
        }

        // Last Run Status Summary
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
                            text = if (isOk) "Last Automated Backup · $timeLabel" else "Last Attempt Failed · $timeLabel",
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
            onClick = onRunBackupNow,
            enabled = canEnableAutoBackup && !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_backup_run_now_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Backing Up…")
            } else {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Back Up to Folder Now")
            }
        }
    }
}

@Composable
fun UnencryptedApiKeysWarningBanner(tag: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Security warning",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Warning: API Keys Will Not Be Encrypted",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Your AI API keys will be written in plain text inside this unencrypted backup and may be viewable by anyone who opens the file. Switch to Encrypted Backup above to protect your keys with a passphrase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
fun ManualBackupPassphraseChoiceDialog(
    onUseSaved: () -> Unit,
    onUseOneTime: () -> Unit,
    onUpdateSavedAndBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Encrypted Backup Passphrase", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "You have a saved backup passphrase. Choose how to encrypt this manual backup:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onUseSaved,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_backup_use_saved_button")
                ) {
                    Text("Use Saved Passphrase")
                }
                FilledTonalButton(
                    onClick = onUseOneTime,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_backup_one_time_button")
                ) {
                    Text("Use One-Time Passphrase")
                }
                OutlinedButton(
                    onClick = onUpdateSavedAndBackup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_backup_update_saved_button")
                ) {
                    Text("Update Saved Passphrase & Back Up")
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

@Composable
fun VerifySavedPassphraseDialog(
    title: String,
    subtitle: String,
    onVerifyPassphrase: suspend (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var passphrase by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        error = null
                    },
                    label = { Text("Current Passphrase") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (visible) "Hide passphrase" else "Show passphrase"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_saved_passphrase_input")
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = passphrase.trim()
                    if (trimmed.isEmpty()) {
                        error = "Enter your current passphrase."
                        return@Button
                    }
                    checking = true
                    scope.launch {
                        val matched = onVerifyPassphrase(trimmed)
                        checking = false
                        if (matched) {
                            onVerified()
                        } else {
                            error = "Incorrect passphrase. Try again."
                        }
                    }
                },
                enabled = !checking,
                modifier = Modifier.testTag("verify_saved_passphrase_confirm_button")
            ) {
                Text(if (checking) "Checking…" else "Verify")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun BackupConflictModeDialog(
    header: BackupEnvelopeHeader,
    onSelectMode: (BackupRestoreConflictMode) -> Unit,
    onDismiss: () -> Unit
) {
    val dateLabel = remember(header.createdAtMillis) {
        SimpleDateFormat("MMMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(header.createdAtMillis))
    }
    val totalRecords = header.checkInsCount + header.dailyEntriesCount +
        header.journalEntriesCount + header.chatMessagesCount + header.assessmentsCount + header.customItemsCount

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How Should Sonder Restore This Backup?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (header.encrypted) "Encrypted Backup" else "Unencrypted Backup",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Created: $dateLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$totalRecords records (${header.checkInsCount} checks, ${header.journalEntriesCount} journal entries, ${header.dailyEntriesCount} daily logs, ${header.chatMessagesCount} messages, ${header.assessmentsCount} screenings)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = if (header.includesApiKeys) {
                                "Includes saved AI API keys"
                            } else {
                                "Does not include AI API keys"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Choose how to handle existing data on this device:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { onSelectMode(BackupRestoreConflictMode.MERGE) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restore_mode_merge_button")
                ) {
                    Text("Merge with Existing Data")
                }

                OutlinedButton(
                    onClick = { onSelectMode(BackupRestoreConflictMode.REPLACE_ALL) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restore_mode_replace_all_button")
                ) {
                    Text("Replace All Existing Data")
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

@Composable
fun VaultPassphraseDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    requireConfirmation: Boolean,
    showSaveAsDefaultOption: Boolean = false,
    initialSaveAsDefault: Boolean = false,
    onConfirm: (String) -> Unit = {},
    onConfirmWithOption: ((passphrase: String, saveAsDefault: Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var saveAsDefault by remember { mutableStateOf(initialSaveAsDefault) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        error = null
                    },
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (visible) "Hide passphrase" else "Show passphrase"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_passphrase_input")
                )
                if (requireConfirmation) {
                    OutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = {
                            confirmPassphrase = it
                            error = null
                        },
                        label = { Text("Confirm Passphrase") },
                        singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_passphrase_confirm_input")
                    )
                }
                if (showSaveAsDefaultOption) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveAsDefault = !saveAsDefault }
                            .padding(vertical = 2.dp)
                            .testTag("vault_passphrase_save_default_checkbox"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = saveAsDefault,
                            onCheckedChange = { saveAsDefault = it }
                        )
                        Text(
                            text = "Save as default passphrase for future & automated backups",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = passphrase.trim()
                    when {
                        trimmed.length < 8 -> error = "Passphrase must be at least 8 characters."
                        requireConfirmation && trimmed != confirmPassphrase.trim() ->
                            error = "Passphrases do not match."
                        else -> {
                            onConfirmWithOption?.invoke(trimmed, saveAsDefault) ?: onConfirm(trimmed)
                        }
                    }
                },
                modifier = Modifier.testTag("vault_passphrase_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

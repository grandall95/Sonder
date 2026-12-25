package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AutoBackupSettings
import com.example.ui.SonderUiState
import com.example.ui.components.PinVerifyDialog
import kotlinx.coroutines.launch

private enum class PassphraseDialogIntent {
    NONE,
    SET_SAVED_PASSPHRASE,
    MANUAL_BACKUP_NEW_OR_ONE_TIME,
    MANUAL_BACKUP_UPDATE_SAVED
}

@Composable
fun BackupRestoreScreen(
    state: SonderUiState,
    onCreateBackup: (
        encrypted: Boolean,
        passphrase: String?,
        includeApiKeys: Boolean,
        saveAsDefaultPassphrase: Boolean
    ) -> Unit,
    onPickBackupToRestore: () -> Unit,
    onGetSavedPassphrase: suspend () -> String,
    onVerifySavedPassphrase: suspend (String) -> Boolean,
    onSaveDefaultPassphrase: (String) -> Unit,
    onClearDefaultPassphrase: () -> Unit,
    onUpdateAutoBackupSettings: (AutoBackupSettings) -> Unit,
    onPickAutoBackupFolder: () -> Unit,
    onRunAutoBackupNow: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onRequestDeviceSecurityAuth: (title: String, subtitle: String, onSuccess: () -> Unit) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val prefs = state.preferences
    val capability = state.deviceAuthCapability
    val configuredKeys = state.configuredApiKeyCount

    var useEncryption by remember { mutableStateOf(true) }
    var includeApiKeys by remember { mutableStateOf(false) }

    var passphraseDialogIntent by remember { mutableStateOf(PassphraseDialogIntent.NONE) }
    var showManualChoiceDialog by remember { mutableStateOf(false) }
    var showClearPassphraseConfirm by remember { mutableStateOf(false) }

    var pendingPinVerificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingPassphraseVerificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun verifyIdentityThen(reasonSubtitle: String, onVerified: () -> Unit) {
        when {
            capability.isAvailable -> {
                onRequestDeviceSecurityAuth(
                    "Verify Your Identity",
                    reasonSubtitle,
                    onVerified
                )
            }
            prefs.hasAppPinConfigured -> {
                pendingPinVerificationAction = onVerified
            }
            prefs.hasSavedBackupPassphrase -> {
                pendingPassphraseVerificationAction = onVerified
            }
            else -> onVerified()
        }
    }

    SettingsDetailScaffold(
        title = "Backup & Restore",
        subtitle = "Portable local & automated backups",
        onBack = onBack
    ) {
        // 1. Current Local Data Summary
        item {
            SettingsSectionCard(title = "What's on This Device") {
                Text(
                    text = "A Sonder backup captures all your temperature checks, end-of-day reflections, AI journal conversations, PHQ-9 & GAD-7 screenings, custom feelings/factors, themes, reminders, and AI model settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${state.allCheckIns.size} temperature check(s) · ${state.allJournalEntries.size} journal entr${if (state.allJournalEntries.size == 1) "y" else "ies"}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${state.allDailyEntries.size} daily log(s) · ${state.allAssessments.size} PHQ-9/GAD-7 screening(s) · ${state.customItems.size} custom item(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$configuredKeys saved AI API key${if (configuredKeys == 1) "" else "s"} (excluded from backups by default)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 2. Saved Backup Passphrase Card
        item {
            SettingsSectionCard(title = "Saved Backup Passphrase") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (prefs.hasSavedBackupPassphrase) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (prefs.hasSavedBackupPassphrase) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (prefs.hasSavedBackupPassphrase) {
                                Icons.Outlined.VerifiedUser
                            } else {
                                Icons.Outlined.Lock
                            },
                            contentDescription = null,
                            tint = if (prefs.hasSavedBackupPassphrase) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (prefs.hasSavedBackupPassphrase) {
                                    "Default Passphrase Set · Android Keystore Protected"
                                } else {
                                    "No Saved Passphrase"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (prefs.hasSavedBackupPassphrase) {
                                    "Reused automatically for encrypted manual and automated backups. You can still override it per manual backup."
                                } else {
                                    "Save a passphrase once to skip retyping it on future manual backups and unlock encrypted automated backups."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!prefs.hasSavedBackupPassphrase) {
                    FilledTonalButton(
                        onClick = { passphraseDialogIntent = PassphraseDialogIntent.SET_SAVED_PASSPHRASE },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("set_backup_passphrase_button")
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Set Backup Passphrase")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                verifyIdentityThen("Verify your identity before changing your saved backup passphrase.") {
                                    passphraseDialogIntent = PassphraseDialogIntent.SET_SAVED_PASSPHRASE
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("change_backup_passphrase_button")
                        ) {
                            Text("Update Passphrase")
                        }
                        OutlinedButton(
                            onClick = {
                                verifyIdentityThen("Verify your identity before removing your saved backup passphrase.") {
                                    showClearPassphraseConfirm = true
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("clear_backup_passphrase_button")
                        ) {
                            Text("Remove")
                        }
                    }
                }
            }
        }

        // 3. Manual Backup Card
        item {
            SettingsSectionCard(title = "Create Manual Backup") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { useEncryption = true }
                        .padding(vertical = 4.dp)
                        .testTag("backup_mode_encrypted"),
                    verticalAlignment = Alignment.Top
                ) {
                    RadioButton(
                        selected = useEncryption,
                        onClick = { useEncryption = true }
                    )
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Encrypted Backup (Recommended)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = if (prefs.hasSavedBackupPassphrase) {
                                "Protected with AES-256-GCM. Uses your saved passphrase, or choose a one-time or updated passphrase when creating."
                            } else {
                                "Protected with AES-256-GCM encryption using a passphrase you choose. Ideal for storing on a computer, USB drive, or personal storage."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { useEncryption = false }
                        .padding(vertical = 4.dp)
                        .testTag("backup_mode_unencrypted"),
                    verticalAlignment = Alignment.Top
                ) {
                    RadioButton(
                        selected = !useEncryption,
                        onClick = { useEncryption = false }
                    )
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Unencrypted Backup (Plain JSON)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Saves a readable JSON backup with no passphrase required. Store it carefully since anyone with the file can read it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Include AI API Keys",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = if (configuredKeys > 0) {
                                "Off by default. Turn on to include your $configuredKeys saved BYOK API key(s) in this backup."
                            } else {
                                "Off by default. No BYOK API keys are currently saved on this device."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeApiKeys,
                        onCheckedChange = { includeApiKeys = it },
                        modifier = Modifier.testTag("backup_include_api_keys_switch")
                    )
                }

                AnimatedVisibility(visible = !useEncryption && includeApiKeys) {
                    UnencryptedApiKeysWarningBanner(tag = "unencrypted_api_keys_warning")
                }

                Button(
                    onClick = {
                        if (!useEncryption) {
                            onCreateBackup(false, null, includeApiKeys, false)
                        } else if (prefs.hasSavedBackupPassphrase) {
                            showManualChoiceDialog = true
                        } else {
                            passphraseDialogIntent = PassphraseDialogIntent.MANUAL_BACKUP_NEW_OR_ONE_TIME
                        }
                    },
                    enabled = !state.isBackupBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_backup_button")
                ) {
                    if (state.isBackupBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preparing Backup…")
                    } else {
                        Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (useEncryption) {
                                "Create Encrypted Backup"
                            } else {
                                "Create Unencrypted Backup"
                            }
                        )
                    }
                }
            }
        }

        // 4. Automated Backups Card
        item {
            AutomatedBackupCard(
                settings = prefs.autoBackupSettings,
                hasSavedPassphrase = prefs.hasSavedBackupPassphrase,
                configuredApiKeyCount = configuredKeys,
                isBusy = state.isBackupBusy,
                onUpdateSettings = onUpdateAutoBackupSettings,
                onPickFolder = onPickAutoBackupFolder,
                onSetPassphraseShortcut = {
                    if (prefs.hasSavedBackupPassphrase) {
                        verifyIdentityThen("Verify your identity before changing your saved backup passphrase.") {
                            passphraseDialogIntent = PassphraseDialogIntent.SET_SAVED_PASSPHRASE
                        }
                    } else {
                        passphraseDialogIntent = PassphraseDialogIntent.SET_SAVED_PASSPHRASE
                    }
                },
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRunBackupNow = onRunAutoBackupNow,
                onShowMessage = onShowMessage
            )
        }

        // 5. Restore Backup Card
        item {
            SettingsSectionCard(title = "Restore from Backup") {
                Text(
                    text = "Move effortlessly to a new device by selecting a .sonderbackup file (or legacy .sonderkeys file). Restores your preferences, check-ins, journals, screenings, custom items, and API keys if included.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "You will be asked whether to Merge with existing device data or Replace All data before anything is overwritten.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                FilledTonalButton(
                    onClick = onPickBackupToRestore,
                    enabled = !state.isBackupBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restore_backup_button")
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Backup File to Restore")
                }
            }
        }
    }

    // Choice dialog when creating a manual encrypted backup and a saved passphrase already exists
    if (showManualChoiceDialog) {
        ManualBackupPassphraseChoiceDialog(
            onUseSaved = {
                showManualChoiceDialog = false
                scope.launch {
                    val saved = onGetSavedPassphrase()
                    if (saved.length >= 8) {
                        onCreateBackup(true, saved, includeApiKeys, false)
                    } else {
                        onShowMessage("Saved passphrase could not be read. Please set a new passphrase.")
                        passphraseDialogIntent = PassphraseDialogIntent.MANUAL_BACKUP_UPDATE_SAVED
                    }
                }
            },
            onUseOneTime = {
                showManualChoiceDialog = false
                passphraseDialogIntent = PassphraseDialogIntent.MANUAL_BACKUP_NEW_OR_ONE_TIME
            },
            onUpdateSavedAndBackup = {
                showManualChoiceDialog = false
                verifyIdentityThen("Verify your identity before updating your saved backup passphrase.") {
                    passphraseDialogIntent = PassphraseDialogIntent.MANUAL_BACKUP_UPDATE_SAVED
                }
            },
            onDismiss = { showManualChoiceDialog = false }
        )
    }

    // Passphrase entry / update dialog
    when (passphraseDialogIntent) {
        PassphraseDialogIntent.NONE -> Unit
        PassphraseDialogIntent.SET_SAVED_PASSPHRASE -> {
            VaultPassphraseDialog(
                title = if (prefs.hasSavedBackupPassphrase) "Update Backup Passphrase" else "Set Backup Passphrase",
                subtitle = "Choose a passphrase (at least 8 characters) to store securely in Android Keystore for future encrypted manual and automated backups.",
                confirmLabel = "Save Passphrase",
                requireConfirmation = true,
                onConfirm = { newPass ->
                    passphraseDialogIntent = PassphraseDialogIntent.NONE
                    onSaveDefaultPassphrase(newPass)
                },
                onDismiss = { passphraseDialogIntent = PassphraseDialogIntent.NONE }
            )
        }
        PassphraseDialogIntent.MANUAL_BACKUP_NEW_OR_ONE_TIME -> {
            val isOneTimeOverride = prefs.hasSavedBackupPassphrase
            VaultPassphraseDialog(
                title = if (isOneTimeOverride) "One-Time Backup Passphrase" else "Encrypt Sonder Backup",
                subtitle = if (isOneTimeOverride) {
                    "Enter a one-time passphrase (at least 8 characters) for this backup only. Your saved default passphrase will remain unchanged."
                } else {
                    "Set a recovery passphrase (at least 8 characters) to encrypt this backup file. Sonder cannot recover this passphrase if forgotten."
                },
                confirmLabel = "Encrypt & Save",
                requireConfirmation = true,
                showSaveAsDefaultOption = !isOneTimeOverride,
                initialSaveAsDefault = false,
                onConfirmWithOption = { passphrase, saveAsDefault ->
                    passphraseDialogIntent = PassphraseDialogIntent.NONE
                    onCreateBackup(true, passphrase, includeApiKeys, saveAsDefault)
                },
                onDismiss = { passphraseDialogIntent = PassphraseDialogIntent.NONE }
            )
        }
        PassphraseDialogIntent.MANUAL_BACKUP_UPDATE_SAVED -> {
            VaultPassphraseDialog(
                title = "Update Saved Passphrase & Back Up",
                subtitle = "Enter a new passphrase (at least 8 characters). This will permanently update your saved passphrase and encrypt this backup.",
                confirmLabel = "Update & Back Up",
                requireConfirmation = true,
                onConfirm = { newPass ->
                    passphraseDialogIntent = PassphraseDialogIntent.NONE
                    onCreateBackup(true, newPass, includeApiKeys, true)
                },
                onDismiss = { passphraseDialogIntent = PassphraseDialogIntent.NONE }
            )
        }
    }

    if (showClearPassphraseConfirm) {
        val autoEncryptedActive = prefs.autoBackupSettings.enabled && prefs.autoBackupSettings.encrypted
        AlertDialog(
            onDismissRequest = { showClearPassphraseConfirm = false },
            title = { Text("Remove Saved Passphrase?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    text = if (autoEncryptedActive) {
                        "Removing your saved passphrase will also pause encrypted automated backups until you set a new passphrase or switch automated backups to Unencrypted."
                    } else {
                        "You will be prompted to enter a passphrase whenever you create an encrypted backup."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearPassphraseConfirm = false
                        onClearDefaultPassphrase()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_passphrase_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearPassphraseConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingPinVerificationAction?.let { pendingAction ->
        PinVerifyDialog(
            title = "Verify Passcode",
            subtitle = "Enter your Sonder 4-digit passcode to update your saved backup passphrase.",
            onVerifyPin = onVerifyPin,
            onVerified = {
                pendingPinVerificationAction = null
                pendingAction()
            },
            onDismiss = { pendingPinVerificationAction = null }
        )
    }

    pendingPassphraseVerificationAction?.let { pendingAction ->
        VerifySavedPassphraseDialog(
            title = "Verify Current Passphrase",
            subtitle = "Enter your current saved backup passphrase before updating or removing it.",
            onVerifyPassphrase = onVerifySavedPassphrase,
            onVerified = {
                pendingPassphraseVerificationAction = null
                pendingAction()
            },
            onDismiss = { pendingPassphraseVerificationAction = null }
        )
    }
}

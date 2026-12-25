package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.SettingsSection
import com.example.ui.SonderUiState

@Composable
fun SettingsScreen(
    state: SonderUiState,
    onOpenSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val enabledReminderCount = prefs.activeReminderCount

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Manage your AI engine, reports, backups, themes, privacy, and support resources.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Local-only privacy summary banner
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "100% On-Device · No Accounts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Your check-ins, journals, and screenings stay privately on your phone with zero cloud sign-in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(SettingsSection.entries, key = { it.name }) { section ->
                val icon: ImageVector
                val subtitle: String
                val isResourceAccent = section == SettingsSection.RESOURCES

                when (section) {
                    SettingsSection.AI_ENGINE -> {
                        icon = Icons.Outlined.AutoAwesome
                        subtitle = state.activeAiBadgeText
                    }
                    SettingsSection.EXPORT_REPORTS -> {
                        icon = Icons.Outlined.Description
                        val activeAutoExports = listOf(
                            prefs.journalAutoExportSettings.enabled,
                            prefs.screeningsAutoExportSettings.enabled
                        ).count { it }
                        subtitle = if (activeAutoExports > 0) {
                            "PDF & Markdown · $activeAutoExports automated schedule${if (activeAutoExports == 1) "" else "s"} active"
                        } else {
                            "PDF & Markdown · Password-protect & auto-export"
                        }
                    }
                    SettingsSection.BACKUP_RESTORE -> {
                        icon = Icons.Outlined.Backup
                        val autoSummary = if (prefs.autoBackupSettings.enabled) {
                            "Auto: ${prefs.autoBackupSettings.summaryLabel()}"
                        } else {
                            "Encrypted or unencrypted backup"
                        }
                        subtitle = "${state.totalSavedRecordCount} saved records · $autoSummary"
                    }
                    SettingsSection.APPEARANCE -> {
                        icon = Icons.Outlined.Palette
                        subtitle = "${prefs.themeMode.label} · ${prefs.colorPalette.label}"
                    }
                    SettingsSection.REMINDERS -> {
                        icon = Icons.Outlined.Notifications
                        subtitle = if (enabledReminderCount == 0) {
                            "All reminders paused"
                        } else {
                            "$enabledReminderCount active reminder${if (enabledReminderCount == 1) "" else "s"}"
                        }
                    }
                    SettingsSection.PRIVACY_SECURITY -> {
                        icon = Icons.Outlined.Lock
                        subtitle = if (prefs.isAppLockEnabled) {
                            "Protected · ${prefs.appLockMethod.label}"
                        } else {
                            "App Lock off · Device biometrics & passcode"
                        }
                    }
                    SettingsSection.RESOURCES -> {
                        icon = Icons.Outlined.FavoriteBorder
                        subtitle = "Call or text 911, 988, Crisis Helpline & support directories"
                    }
                    SettingsSection.ABOUT -> {
                        icon = Icons.Outlined.Info
                        subtitle = "Developer, updates & open-source credits · v${BuildConfig.VERSION_NAME}"
                    }
                }

                SettingsHubRow(
                    title = section.title,
                    subtitle = subtitle,
                    icon = icon,
                    isAccent = isResourceAccent,
                    testTagName = "settings_hub_${section.name.lowercase()}",
                    onClick = { onOpenSection(section) }
                )
            }

            item(key = "settings_version_footer") {
                SettingsVersionFooter()
            }
        }
    }
}

@Composable
private fun SettingsHubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isAccent: Boolean,
    testTagName: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isAccent) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isAccent) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (isAccent) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isAccent) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

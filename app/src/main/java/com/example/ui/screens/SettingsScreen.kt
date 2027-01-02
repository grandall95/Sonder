package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import com.example.BuildConfig
import com.example.data.model.AppUpdateUiState
import com.example.data.model.SettingsSection
import com.example.ui.SonderUiState
import com.example.ui.components.SonderFloatingNavBottomClearance
import com.example.ui.theme.LocalUiStyleMetrics
import com.example.ui.theme.SonderStyledCard

@Composable
fun SettingsScreen(
    state: SonderUiState,
    onOpenSection: (SettingsSection) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val enabledReminderCount = prefs.activeReminderCount
    val metrics = LocalUiStyleMetrics.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = statusTop + if (metrics.useGenerousHeader) 28.dp else 20.dp,
                bottom = navBottom + SonderFloatingNavBottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "settings_header") {
                Column(
                    modifier = Modifier.padding(bottom = if (metrics.useGenerousHeader) 8.dp else 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Manage your AI engine, custom items, reports, backups, themes, privacy, and support resources.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Local-only privacy summary banner
            item(key = "settings_privacy_banner") {
                SonderStyledCard(
                    accented = true,
                    shape = RoundedCornerShape(metrics.cardCornerRadius),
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
                                text = com.example.data.assessments.Assessments.settingsPrivacySummary(),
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
                    SettingsSection.PERSONALIZATION -> {
                        icon = Icons.Outlined.Person
                        subtitle = if (prefs.hasUserName) {
                            "${prefs.resolvedUserName} · AI: ${prefs.resolvedAiName}"
                        } else {
                            "Optional name · AI: ${prefs.resolvedAiName}"
                        }
                    }
                    SettingsSection.CUSTOM_ITEMS -> {
                        icon = Icons.Outlined.Tag
                        subtitle = "${state.customFeelings.size} custom feeling${if (state.customFeelings.size == 1) "" else "s"} · ${state.customFactors.size} custom factor${if (state.customFactors.size == 1) "" else "s"}"
                    }
                    SettingsSection.EXPORT_REPORTS -> {
                        icon = Icons.Outlined.Description
                        val activeAutoExports = com.example.data.assessments.Assessments.activeAutoExportCount(
                            journalAutoEnabled = prefs.journalAutoExportSettings.enabled,
                            screeningsAutoEnabled = prefs.screeningsAutoExportSettings.enabled
                        )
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
                        subtitle = "${prefs.themeMode.label} · ${prefs.uiStyle.label} · ${prefs.colorPalette.label}"
                    }
                    SettingsSection.WIDGETS_SHORTCUTS -> {
                        icon = Icons.Outlined.Widgets
                        subtitle = "5 home widgets · 5 Quick Tiles · 4 App Shortcuts"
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
                        val updateHint = when (state.appUpdateState) {
                            is AppUpdateUiState.UpdateAvailable -> " · Update available"
                            is AppUpdateUiState.ReadyToInstall -> " · Ready to install"
                            is AppUpdateUiState.UpToDate -> " · Up to date"
                            else -> ""
                        }
                        subtitle = "Developer, updates & credits · v${BuildConfig.VERSION_NAME}$updateHint"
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
    val metrics = LocalUiStyleMetrics.current
    val shape = RoundedCornerShape(metrics.cardCornerRadius)
    SonderStyledCard(
        shape = shape,
        accented = isAccent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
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

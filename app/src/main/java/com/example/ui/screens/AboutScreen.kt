package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AppUpdateUiState
import com.example.data.model.UpdateChannel
import com.example.data.update.GITHUB_RELEASES_URL
import com.example.data.update.GitHubUpdateClient
import com.example.ui.components.ReleaseNotesDialog
import java.text.DateFormat
import java.util.Date

private const val DEVELOPER_WEBSITE_URL = "https://www.gagerandall.page/"

private data class OpenSourceCredit(
    val name: String,
    val license: String,
    val description: String
)

private val openSourceCredits = listOf(
    OpenSourceCredit(
        name = "Jetpack Compose & Material 3",
        license = "Apache License 2.0",
        description = "Declarative Android UI toolkit and Material Design 3 components by Google / AndroidX."
    ),
    OpenSourceCredit(
        name = "Google Play In-App Updates",
        license = "Google Play Terms",
        description = "Native Play Store update checks and Flexible/Immediate update flows via AppUpdateManager."
    ),
    OpenSourceCredit(
        name = "AndroidX Room, DataStore, Biometric & Lifecycle",
        license = "Apache License 2.0",
        description = "On-device SQLite persistence, preferences storage, biometric authentication, and lifecycle APIs."
    ),
    OpenSourceCredit(
        name = "Kotlin & Kotlinx Coroutines",
        license = "Apache License 2.0",
        description = "Kotlin programming language and structured concurrency library by JetBrains."
    ),
    OpenSourceCredit(
        name = "Square OkHttp",
        license = "Apache License 2.0",
        description = "Modern HTTPS client used for optional BYOK AI providers and native GitHub release checks."
    ),
    OpenSourceCredit(
        name = "Google ML Kit GenAI Prompt API",
        license = "Apache License 2.0",
        description = "On-device Gemini Nano inference integration via Android AICore."
    ),
    OpenSourceCredit(
        name = "Fraunces & Plus Jakarta Sans",
        license = "SIL Open Font License 1.1",
        description = "Open-source serif display and humanist sans-serif typography bundled locally."
    ),
    OpenSourceCredit(
        name = "PHQ-9 & GAD-7 Screening Instruments",
        license = "Public Domain",
        description = "Developed by Drs. Robert L. Spitzer, Janet B.W. Williams, Kurt Kroenke, and colleagues. Used for personal self-reflection only."
    )
)

@Composable
fun AboutScreen(
    updateChannel: UpdateChannel = UpdateChannel.GITHUB,
    updateState: AppUpdateUiState = AppUpdateUiState.Idle,
    includePreReleases: Boolean = false,
    onToggleIncludePreReleases: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onStartPlayUpdate: () -> Unit = {},
    onCompletePlayFlexibleUpdate: () -> Unit = {},
    onDownloadGitHubUpdate: (AppUpdateInfo) -> Unit = {},
    onCancelGitHubDownload: () -> Unit = {},
    onInstallDownloadedApk: (String) -> Unit = {},
    onRerunOnboarding: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    enableBackHandler: Boolean = true,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showReleaseNotes by remember { mutableStateOf(false) }

    fun openExternalUrl(url: String, fallbackMessage: String) {
        val launched = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
        if (!launched) {
            onShowMessage(fallbackMessage)
        }
    }

    fun openGooglePlayListing() {
        val packageName = context.packageName
        val marketOpened = runCatching {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(marketIntent)
        }.isSuccess
        if (!marketOpened) {
            openExternalUrl(
                url = "https://play.google.com/store/apps/details?id=$packageName",
                fallbackMessage = "Could not open Google Play on this device."
            )
        }
    }

    SettingsDetailScaffold(
        title = "About",
        subtitle = "Sonder · v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        listState = listState,
        enableBackHandler = enableBackHandler,
        onBack = onBack
    ) {
        // Developer Card
        item(key = "about_developer") {
            SettingsSectionCard(title = "Developer") {
                Text(
                    text = "Sonder is crafted as a calm, private, local-first companion for emotional check-ins, journaling, and personal reflection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                com.example.ui.theme.SonderStyledSubCard(
                    accented = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openExternalUrl(
                                url = DEVELOPER_WEBSITE_URL,
                                fallbackMessage = "Could not open browser for gagerandall.page."
                            )
                        }
                        .testTag("about_developer_link")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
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
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gage Randall",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "gagerandall.page",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open Gage Randall's website in browser",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Check for Updates Card
        item(key = "about_updates") {
            SettingsSectionCard(title = "Check for Updates") {
                // Active installer update status & actions
                com.example.ui.theme.SonderStyledSubCard(
                    accented = updateState is AppUpdateUiState.UpdateAvailable || updateState is AppUpdateUiState.ReadyToInstall,
                    error = updateState is AppUpdateUiState.Error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_update_status_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update Channel: ${updateChannel.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            UpdateStatusBadge(updateState = updateState)
                        }

                        when (updateState) {
                            is AppUpdateUiState.Idle -> Unit
                            is AppUpdateUiState.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Checking ${updateChannel.label} for a newer version…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is AppUpdateUiState.UpToDate -> {
                                val checkedText = remember(updateState.checkedAtMillis) {
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                        .format(Date(updateState.checkedAtMillis))
                                }
                                Text(
                                    text = "You're on the newest version · Last checked $checkedText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is AppUpdateUiState.UpdateAvailable -> {
                                val info = updateState.info
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "${info.releaseTitle.ifBlank { "Sonder v${info.versionName}" }}" +
                                            if (info.isPreRelease) " (Pre-release)" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (info.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = info.releaseNotes.take(400),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (updateChannel == UpdateChannel.PLAY_STORE) {
                                        Button(
                                            onClick = onStartPlayUpdate,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("about_start_play_update_button")
                                        ) {
                                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Update via Google Play")
                                        }
                                    } else {
                                        val sizeLabel = if (info.assetSizeBytes > 0L) {
                                            " (%.1f MB)".format(info.assetSizeBytes / (1024f * 1024f))
                                        } else ""
                                        Button(
                                            onClick = { onDownloadGitHubUpdate(info) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("about_download_github_update_button")
                                        ) {
                                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Download & Update v${info.versionName}$sizeLabel")
                                        }
                                    }
                                }
                            }
                            is AppUpdateUiState.Downloading -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Downloading v${updateState.info.versionName}… ${updateState.progressPercent}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    LinearProgressIndicator(
                                        progress = { updateState.progressPercent / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (updateChannel == UpdateChannel.GITHUB) {
                                        TextButton(onClick = onCancelGitHubDownload) {
                                            Text("Cancel download")
                                        }
                                    }
                                }
                            }
                            is AppUpdateUiState.ReadyToInstall -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (updateState.isPlayFlexibleDownloaded) {
                                        Text(
                                            text = "Google Play finished downloading the update. Restart Sonder to complete installation.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = onCompletePlayFlexibleUpdate,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("about_complete_play_update_button")
                                        ) {
                                            Text("Restart & Install Update")
                                        }
                                    } else if (updateState.localApkPath != null) {
                                        val canInstall = GitHubUpdateClient.canRequestPackageInstalls(context)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.VerifiedUser,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (updateState.sha256Verified) {
                                                    "SHA-256 verified · Ready to install v${updateState.info.versionName}"
                                                } else {
                                                    "Ready to install v${updateState.info.versionName}"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        if (!canInstall) {
                                            Text(
                                                text = "Permission required: allow Sonder to install updates from Android Settings.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { onInstallDownloadedApk(updateState.localApkPath) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("about_install_github_apk_button")
                                        ) {
                                            Text(if (canInstall) "Install Update" else "Allow & Install Update")
                                        }
                                    }
                                }
                            }
                            is AppUpdateUiState.Error -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = updateState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        if (updateChannel == UpdateChannel.GITHUB) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Include pre-releases",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "Receive beta/RC builds published on GitHub Releases.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = includePreReleases,
                                    onCheckedChange = onToggleIncludePreReleases,
                                    modifier = Modifier.testTag("about_include_prereleases_switch")
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onCheckForUpdates,
                            enabled = updateState !is AppUpdateUiState.Checking &&
                                updateState !is AppUpdateUiState.Downloading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_check_for_updates_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Check for Updates")
                        }
                    }
                }

                // Google Play Store Listing (always tappable)
                com.example.ui.theme.SonderStyledSubCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openGooglePlayListing() }
                        .testTag("about_updates_play_store")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Play",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Open Sonder's store listing to view or update.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open Google Play",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // GitHub Releases (now live & always tappable)
                com.example.ui.theme.SonderStyledSubCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openExternalUrl(
                                url = GITHUB_RELEASES_URL,
                                fallbackMessage = "Could not open browser for GitHub Releases."
                            )
                        }
                        .testTag("about_updates_github")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GitHub Releases",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "github.com/grandall95/Sonder/releases",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open GitHub Releases",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Release Notes (Current + Previous Versions)
                com.example.ui.theme.SonderStyledSubCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showReleaseNotes = true }
                        .testTag("about_release_notes_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NewReleases,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Release Notes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "See what's new in v${BuildConfig.VERSION_NAME} and earlier versions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Release Notes",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Open-Source Credits Card
        item(key = "about_credits") {
            SettingsSectionCard(title = "Open-Source Credits") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Built with open-source libraries, fonts, and public-domain wellness instruments:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    openSourceCredits.forEachIndexed { idx, credit ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = credit.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                com.example.ui.theme.SonderStyledSubCard(
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = credit.license,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = credit.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Setup Guide / Re-run Onboarding
        item(key = "about_rerun_onboarding") {
            SettingsSectionCard(title = "Setup Guide") {
                com.example.ui.theme.SonderStyledSubCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRerunOnboarding() }
                        .testTag("about_rerun_onboarding_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Re-run Onboarding",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Review and update theme, AI, reminders, backup, and lock settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Re-run Onboarding",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // General Wellness & Non-Diagnostic Disclaimer
        item(key = "about_wellness_disclaimer") {
            com.example.ui.theme.SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.disclaimer_app_general),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showReleaseNotes) {
        ReleaseNotesDialog(onDismiss = { showReleaseNotes = false })
    }
}

@Composable
private fun UpdateStatusBadge(updateState: AppUpdateUiState) {
    val (label, containerColor, contentColor, icon) = when (updateState) {
        is AppUpdateUiState.UpToDate -> Quad(
            "Newest version",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Outlined.CheckCircle
        )
        is AppUpdateUiState.UpdateAvailable -> Quad(
            "Update available",
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
            Icons.Outlined.SystemUpdate
        )
        is AppUpdateUiState.ReadyToInstall -> Quad(
            "Ready to install",
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
            Icons.Outlined.VerifiedUser
        )
        is AppUpdateUiState.Downloading -> Quad(
            "${updateState.progressPercent}%",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Outlined.Download
        )
        is AppUpdateUiState.Checking -> Quad(
            "Checking",
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            null
        )
        is AppUpdateUiState.Error -> Quad(
            "Unavailable",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Outlined.ErrorOutline
        )
        AppUpdateUiState.Idle -> return
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        modifier = Modifier.testTag("about_update_status_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

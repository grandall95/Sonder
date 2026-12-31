package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AppUpdateUiState
import com.example.data.update.AppUpdateManager

@Composable
internal fun ChannelUpdateAvailableAction(
    info: AppUpdateInfo,
    onStartPlayUpdate: () -> Unit,
    onDownloadGitHubUpdate: (AppUpdateInfo) -> Unit
) {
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

@Composable
internal fun ChannelDownloadingCancelAction(
    onCancelGitHubDownload: () -> Unit
) {
    TextButton(onClick = onCancelGitHubDownload) {
        Text("Cancel download")
    }
}

@Composable
internal fun ChannelReadyToInstallContent(
    updateState: AppUpdateUiState.ReadyToInstall,
    onCompletePlayFlexibleUpdate: () -> Unit,
    onInstallDownloadedApk: (String) -> Unit
) {
    val localApkPath = updateState.localApkPath ?: return
    val context = LocalContext.current
    val canInstall = AppUpdateManager.canInstallUpdates(context)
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
        onClick = { onInstallDownloadedApk(localApkPath) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("about_install_github_apk_button")
    ) {
        Text(if (canInstall) "Install Update" else "Allow & Install Update")
    }
}

@Composable
internal fun ChannelUpdateOptions(
    includePreReleases: Boolean,
    onToggleIncludePreReleases: (Boolean) -> Unit
) {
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

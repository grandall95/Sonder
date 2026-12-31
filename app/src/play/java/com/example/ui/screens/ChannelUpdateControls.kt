package com.example.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AppUpdateUiState

@Composable
internal fun ChannelUpdateAvailableAction(
    info: AppUpdateInfo,
    onStartPlayUpdate: () -> Unit,
    onDownloadGitHubUpdate: (AppUpdateInfo) -> Unit
) {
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
}

@Composable
internal fun ChannelDownloadingCancelAction(
    onCancelGitHubDownload: () -> Unit
) = Unit

@Composable
internal fun ChannelReadyToInstallContent(
    updateState: AppUpdateUiState.ReadyToInstall,
    onCompletePlayFlexibleUpdate: () -> Unit,
    onInstallDownloadedApk: (String) -> Unit
) {
    if (!updateState.isPlayFlexibleDownloaded) return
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
}

@Composable
internal fun ChannelUpdateOptions(
    includePreReleases: Boolean,
    onToggleIncludePreReleases: (Boolean) -> Unit
) = Unit

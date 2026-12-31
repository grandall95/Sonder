package com.example.data.update

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.data.model.AppUpdateInfo
import com.example.data.model.AppUpdateUiState
import com.example.data.model.UpdateChannel
import com.example.data.model.UpdateDownloadResult
import com.google.android.play.core.appupdate.AppUpdateInfo as PlayAppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager as PlayAppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private const val PLAY_STORE_PACKAGE = "com.android.vending"
private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.aistudio.sonder.kvnqmr"

/**
 * Play flavor implementation of [AppUpdateManager] backed exclusively by Google Play Core.
 * Exposes the exact same public API as the `github` flavor implementation with no self-update
 * APK downloader or install-unknown-apps code.
 */
class AppUpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val manager: PlayAppUpdateManager? = runCatching {
        AppUpdateManagerFactory.create(appContext)
    }.getOrNull()
    private var lastPlayInfo: PlayAppUpdateInfo? = null
    private var activeListener: InstallStateUpdatedListener? = null

    val channel: UpdateChannel = UpdateChannel.PLAY_STORE

    private fun isInstalledFromPlayStore(): Boolean {
        val installer = runCatching {
            val pm = appContext.packageManager
            val pkg = appContext.packageName
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(pkg).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(pkg)
            }
        }.getOrNull()
        return installer == PLAY_STORE_PACKAGE
    }

    fun registerListener(onStateChanged: (AppUpdateUiState) -> Unit) {
        val playManager = manager ?: return
        unregisterListener()
        val listener = InstallStateUpdatedListener { state ->
            when (state.installStatus()) {
                InstallStatus.DOWNLOADED -> {
                    val info = lastPlayInfo?.let(::toDomainInfo) ?: AppUpdateInfo(
                        versionName = "New version",
                        htmlUrl = PLAY_STORE_URL,
                        channel = UpdateChannel.PLAY_STORE
                    )
                    onStateChanged(
                        AppUpdateUiState.ReadyToInstall(
                            info = info,
                            isPlayFlexibleDownloaded = true
                        )
                    )
                }
                InstallStatus.DOWNLOADING -> {
                    val total = state.totalBytesToDownload().coerceAtLeast(0L)
                    val downloaded = state.bytesDownloaded().coerceAtLeast(0L)
                    val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 99) else 0
                    val info = lastPlayInfo?.let(::toDomainInfo) ?: AppUpdateInfo(
                        versionName = "New version",
                        htmlUrl = PLAY_STORE_URL,
                        channel = UpdateChannel.PLAY_STORE
                    )
                    onStateChanged(
                        AppUpdateUiState.Downloading(
                            info = info,
                            progressPercent = pct,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    )
                }
                else -> Unit
            }
        }
        activeListener = listener
        runCatching { playManager.registerListener(listener) }
    }

    fun unregisterListener() {
        val listener = activeListener ?: return
        activeListener = null
        runCatching { manager?.unregisterListener(listener) }
    }

    suspend fun cleanupStaleDownloads() = Unit

    suspend fun checkForUpdate(
        currentVersionName: String,
        includePreReleases: Boolean
    ): Result<AppUpdateInfo?> {
        val playInfo = fetchPlayUpdateInfo().getOrElse { return Result.failure(it) }
        return if (isUpdateAvailable(playInfo)) {
            Result.success(toDomainInfo(playInfo))
        } else {
            Result.success(null)
        }
    }

    suspend fun checkPendingInstall(): AppUpdateInfo? {
        if (!isInstalledFromPlayStore()) return null
        val playInfo = fetchPlayUpdateInfo().getOrNull() ?: return null
        return if (isFlexibleDownloaded(playInfo)) toDomainInfo(playInfo) else null
    }

    fun startStoreUpdateFlow(
        activity: Activity,
        launcher: ActivityResultLauncher<IntentSenderRequest>
    ): Boolean {
        val playManager = manager ?: return false
        val info = lastPlayInfo ?: return false
        val flowType = selectPreferredFlow(info) ?: return false
        return runCatching {
            val options = AppUpdateOptions.newBuilder(flowType).build()
            playManager.startUpdateFlowForResult(info, launcher, options)
        }.getOrDefault(false)
    }

    fun completePendingUpdate() {
        runCatching { manager?.completeUpdate() }
    }

    suspend fun downloadUpdate(
        updateInfo: AppUpdateInfo,
        onProgress: (progressPercent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): UpdateDownloadResult = UpdateDownloadResult.Failure(
        "Direct APK downloads are not available on Google Play builds."
    )

    fun canInstallUpdates(context: Context): Boolean = false

    fun openInstallPermissionSettings(context: Context): Boolean = false

    fun launchUpdateInstaller(context: Context, localApkPath: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Updates are installed via Google Play."))

    private suspend fun fetchPlayUpdateInfo(): Result<PlayAppUpdateInfo> {
        val playManager = manager
            ?: return Result.failure(IllegalStateException("Google Play updates unavailable on this device."))
        return suspendCancellableCoroutine { cont ->
            playManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    lastPlayInfo = info
                    if (cont.isActive) cont.resume(Result.success(info))
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) cont.resume(Result.failure(err))
                }
        }
    }

    private fun selectPreferredFlow(info: PlayAppUpdateInfo): Int? {
        val priority = info.updatePriority()
        val staleness = info.clientVersionStalenessDays() ?: 0
        val preferImmediate = priority >= 4 || staleness >= 7
        return when {
            preferImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> null
        }
    }

    private fun toDomainInfo(info: PlayAppUpdateInfo): AppUpdateInfo = AppUpdateInfo(
        versionName = "Build ${info.availableVersionCode()}",
        versionCode = info.availableVersionCode(),
        releaseTitle = "Google Play Update Available",
        playPriority = info.updatePriority(),
        playStalenessDays = info.clientVersionStalenessDays() ?: 0,
        htmlUrl = PLAY_STORE_URL,
        channel = UpdateChannel.PLAY_STORE
    )

    private fun isUpdateAvailable(info: PlayAppUpdateInfo): Boolean =
        info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
            info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS

    private fun isFlexibleDownloaded(info: PlayAppUpdateInfo): Boolean =
        info.installStatus() == InstallStatus.DOWNLOADED

    companion object {
        fun canInstallUpdates(context: Context): Boolean = false
    }
}

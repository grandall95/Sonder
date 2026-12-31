package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppUpdateInfo
import com.example.data.model.UpdateChannel
import com.example.data.model.UpdateDownloadResult
import com.example.data.update.AppUpdateManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayAppUpdateManagerTest {

    @Test
    fun playAppUpdateManager_reportsPlayStoreChannelAndDisablesSideloading() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = AppUpdateManager(context)

        assertEquals(UpdateChannel.PLAY_STORE, manager.channel)
        assertFalse(AppUpdateManager.canInstallUpdates(context))
        assertFalse(manager.canInstallUpdates(context))
        assertFalse(manager.openInstallPermissionSettings(context))

        val downloadResult = manager.downloadUpdate(
            updateInfo = AppUpdateInfo(versionName = "0.1.3", channel = UpdateChannel.PLAY_STORE),
            onProgress = { _, _, _ -> }
        )
        assertTrue(downloadResult is UpdateDownloadResult.Failure)

        val installResult = manager.launchUpdateInstaller(context, "/nonexistent/app.apk")
        assertTrue(installResult.isFailure)
    }
}

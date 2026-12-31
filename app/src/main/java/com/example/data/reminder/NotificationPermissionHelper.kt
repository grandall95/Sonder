package com.example.data.reminder

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

enum class NotificationPermissionStatus {
    GRANTED,
    NOT_YET_REQUESTED,
    DENIED_OR_DISABLED
}

/**
 * Pure helper for checking Android notification permission / system toggle status
 * and launching Sonder's Notification Settings page in stock Android Settings.
 */
object NotificationPermissionHelper {

    fun checkStatus(
        context: Context,
        hasRequestedBefore: Boolean
    ): NotificationPermissionStatus {
        val systemEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val runtimeGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            return when {
                runtimeGranted && systemEnabled -> NotificationPermissionStatus.GRANTED
                runtimeGranted && !systemEnabled -> NotificationPermissionStatus.DENIED_OR_DISABLED
                !hasRequestedBefore -> NotificationPermissionStatus.NOT_YET_REQUESTED
                else -> NotificationPermissionStatus.DENIED_OR_DISABLED
            }
        }

        return if (systemEnabled) {
            NotificationPermissionStatus.GRANTED
        } else {
            NotificationPermissionStatus.DENIED_OR_DISABLED
        }
    }

    fun openNotificationSettings(context: Context): Boolean {
        val notificationIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(notificationIntent) }.isSuccess
        if (opened) return true

        val detailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(detailsIntent) }.isSuccess
    }
}

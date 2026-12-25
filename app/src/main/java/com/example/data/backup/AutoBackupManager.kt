package com.example.data.backup

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.local.SonderDatabase
import com.example.data.model.AutoBackupRetentionMode
import com.example.data.model.AutoBackupSettings
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AutoBackupFileRef(
    val name: String,
    val lastModifiedMillis: Long,
    val deleteAction: () -> Boolean = { false }
)

sealed interface AutoBackupExecutionResult {
    data class Success(
        val fileName: String,
        val prunedCount: Int,
        val message: String
    ) : AutoBackupExecutionResult

    data class Skipped(val reason: String) : AutoBackupExecutionResult

    data class Failure(val reason: String) : AutoBackupExecutionResult
}

object AutoBackupEngine {
    private const val TAG = "AutoBackupEngine"
    const val AUTO_BACKUP_PREFIX = "Sonder_AutoBackup_"
    const val AUTO_BACKUP_EXTENSION = ".sonderbackup"
    private const val BACKUP_MIME_TYPE = "application/x-sonder-backup"
    private const val CHANNEL_ID = "sonder_auto_backups"
    private const val NOTIFICATION_ID = 9401

    private val fileStampFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss", Locale.US)

    fun buildAutoBackupFileName(
        encrypted: Boolean,
        now: LocalDateTime = LocalDateTime.now()
    ): String {
        val modeSlug = if (encrypted) "Encrypted" else "Unencrypted"
        val stamp = now.format(fileStampFormatter)
        return "${AUTO_BACKUP_PREFIX}${modeSlug}_${stamp}${AUTO_BACKUP_EXTENSION}"
    }

    fun isAutoBackupFileName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        return name.startsWith(AUTO_BACKUP_PREFIX) &&
            (name.endsWith(AUTO_BACKUP_EXTENSION) || name.endsWith("${AUTO_BACKUP_EXTENSION}.json"))
    }

    /**
     * Pure selection helper for pruning automated backups.
     * Sorts newest-first by [AutoBackupFileRef.lastModifiedMillis] then [AutoBackupFileRef.name] descending,
     * and returns only the oldest items exceeding [retentionCount].
     */
    fun selectFilesToPrune(
        files: List<AutoBackupFileRef>,
        retentionMode: AutoBackupRetentionMode,
        retentionCount: Int
    ): List<AutoBackupFileRef> {
        if (retentionMode == AutoBackupRetentionMode.KEEP_ALL) return emptyList()
        val keepCount = retentionCount.coerceIn(1, 100)
        val eligible = files.filter { isAutoBackupFileName(it.name) }
        if (eligible.size <= keepCount) return emptyList()
        val sortedNewestFirst = eligible.sortedWith(
            compareByDescending<AutoBackupFileRef> { it.lastModifiedMillis }
                .thenByDescending { it.name }
        )
        return sortedNewestFirst.drop(keepCount)
    }

    fun hasPersistedWritePermission(context: Context, treeUri: Uri): Boolean {
        return context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == treeUri && perm.isWritePermission
        }
    }

    fun resolveFolderDisplayName(context: Context, treeUri: Uri): String {
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val docName = doc?.name?.trim().orEmpty()
        if (docName.isNotBlank()) return docName
        val lastSeg = treeUri.lastPathSegment.orEmpty()
        return lastSeg.substringAfter(':', lastSeg).ifBlank { "Selected Folder" }
    }

    suspend fun runBackup(
        context: Context,
        requireEnabled: Boolean
    ): AutoBackupExecutionResult {
        val appContext = context.applicationContext
        val prefsRepository = PreferencesRepository(appContext)
        val prefs = prefsRepository.preferencesFlow.first()
        val settings = prefs.autoBackupSettings

        if (requireEnabled && !settings.enabled) {
            return AutoBackupExecutionResult.Skipped("Automated backups are turned off.")
        }

        if (!settings.hasFolderSelected) {
            val msg = "No backup folder selected. Choose a folder in Backup & Restore."
            prefsRepository.recordAutoBackupResult(System.currentTimeMillis(), false, msg)
            maybePostNotification(appContext, settings, isSuccess = false, detail = msg)
            return AutoBackupExecutionResult.Failure(msg)
        }

        val treeUri = runCatching { Uri.parse(settings.folderUriString) }.getOrNull()
        if (treeUri == null || !hasPersistedWritePermission(appContext, treeUri)) {
            val msg = "Folder write permission was lost. Please re-select your backup folder."
            prefsRepository.recordAutoBackupResult(System.currentTimeMillis(), false, msg)
            maybePostNotification(appContext, settings, isSuccess = false, detail = msg)
            return AutoBackupExecutionResult.Failure(msg)
        }

        val passphrase: String? = if (settings.encrypted) {
            val saved = prefsRepository.getDecryptedBackupPassphrase()
            if (saved.length < 8) {
                val msg = "Encrypted automated backup requires a saved passphrase."
                prefsRepository.recordAutoBackupResult(System.currentTimeMillis(), false, msg)
                maybePostNotification(appContext, settings, isSuccess = false, detail = msg)
                return AutoBackupExecutionResult.Failure(msg)
            }
            saved
        } else {
            null
        }

        return try {
            val treeDoc = DocumentFile.fromTreeUri(appContext, treeUri)
                ?: error("Could not access the selected backup folder.")
            if (!treeDoc.exists() || !treeDoc.canWrite()) {
                error("Selected backup folder is unavailable or read-only.")
            }

            val dao = SonderDatabase.getInstance(appContext).dao()
            val backupJson = BackupManager.createBackupJson(
                dao = dao,
                prefsRepository = prefsRepository,
                encrypted = settings.encrypted,
                passphrase = passphrase,
                includeApiKeys = settings.includeApiKeys
            )

            val desiredName = buildAutoBackupFileName(encrypted = settings.encrypted)
            val createdDoc = treeDoc.createFile(BACKUP_MIME_TYPE, desiredName)
                ?: error("Could not create backup file in selected folder.")

            appContext.contentResolver.openOutputStream(createdDoc.uri)?.use { out ->
                out.write(backupJson.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not open backup file for writing.")

            val actualFileName = createdDoc.name ?: desiredName
            val existingRefs = treeDoc.listFiles().mapNotNull { file ->
                val name = file.name ?: return@mapNotNull null
                AutoBackupFileRef(
                    name = name,
                    lastModifiedMillis = file.lastModified(),
                    deleteAction = { file.delete() }
                )
            }
            val toPrune = selectFilesToPrune(
                files = existingRefs,
                retentionMode = settings.retentionMode,
                retentionCount = settings.effectiveRetentionCount
            )
            var pruned = 0
            toPrune.forEach { ref ->
                if (ref.name != actualFileName && runCatching { ref.deleteAction() }.getOrDefault(false)) {
                    pruned++
                }
            }

            val modeLabel = if (settings.encrypted) "Encrypted" else "Unencrypted"
            val pruneSuffix = if (pruned > 0) " · pruned $pruned older backup(s)" else ""
            val message = "$modeLabel backup saved ($actualFileName)$pruneSuffix"
            prefsRepository.recordAutoBackupResult(System.currentTimeMillis(), true, message)
            maybePostNotification(appContext, settings, isSuccess = true, detail = message)
            AutoBackupExecutionResult.Success(
                fileName = actualFileName,
                prunedCount = pruned,
                message = message
            )
        } catch (e: Exception) {
            Log.e(TAG, "Automated backup failed", e)
            val reason = e.localizedMessage ?: "Automated backup failed."
            prefsRepository.recordAutoBackupResult(System.currentTimeMillis(), false, reason)
            maybePostNotification(appContext, settings, isSuccess = false, detail = reason)
            AutoBackupExecutionResult.Failure(reason)
        }
    }

    private fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Automated Backups",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Optional status alerts when scheduled local backups finish or need attention."
        }
        manager.createNotificationChannel(channel)
    }

    private fun maybePostNotification(
        context: Context,
        settings: AutoBackupSettings,
        isSuccess: Boolean,
        detail: String
    ) {
        if (!settings.notifyOnCompletion) return
        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!canNotify) return

        ensureNotificationChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isSuccess) "Sonder Backup Complete" else "Sonder Backup Attention Needed"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return when (AutoBackupEngine.runBackup(applicationContext, requireEnabled = true)) {
            is AutoBackupExecutionResult.Success,
            is AutoBackupExecutionResult.Skipped -> Result.success()
            is AutoBackupExecutionResult.Failure -> Result.failure()
        }
    }
}

object AutoBackupScheduler {
    private const val UNIQUE_PERIODIC_WORK = "sonder_auto_backup_periodic"

    fun syncSchedule(context: Context, settings: AutoBackupSettings) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!settings.enabled || !settings.hasFolderSelected) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
            return
        }
        val intervalDays = settings.effectiveIntervalDays.toLong().coerceAtLeast(1L)
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(intervalDays, TimeUnit.DAYS)
            .setInitialDelay(intervalDays, TimeUnit.DAYS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

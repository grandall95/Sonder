package com.example.data.export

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
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.SonderRepository
import com.example.data.backup.AutoBackupEngine
import com.example.data.backup.AutoBackupFileRef
import com.example.data.local.PreferencesRepository
import com.example.data.model.AutoBackupRetentionMode
import com.example.data.model.AutoExportSettings
import com.example.data.model.ExportContentType
import com.example.data.model.ExportDateFilter
import com.example.data.model.ExportFormat
import com.example.data.model.ExportPresetRange
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface AutoExportExecutionResult {
    data class Success(
        val contentType: ExportContentType,
        val fileName: String,
        val prunedCount: Int,
        val message: String
    ) : AutoExportExecutionResult

    data class Skipped(val reason: String) : AutoExportExecutionResult

    data class Failure(val reason: String) : AutoExportExecutionResult
}

object AutoReportExportEngine {
    private const val TAG = "AutoReportExportEngine"
    const val AUTO_EXPORT_PREFIX = "Sonder_AutoExport_"
    private const val CHANNEL_ID = "sonder_auto_exports"
    private const val JOURNAL_NOTIFICATION_ID = 9411
    private const val SCREENINGS_NOTIFICATION_ID = 9412

    private val fileStampFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss", Locale.US)

    fun prefixFor(contentType: ExportContentType): String =
        "${AUTO_EXPORT_PREFIX}${contentType.reportTypeSlug}_"

    fun buildAutoExportFileName(
        contentType: ExportContentType,
        format: ExportFormat,
        dateWindowPreset: ExportPresetRange,
        passwordProtected: Boolean,
        now: LocalDateTime = LocalDateTime.now()
    ): String {
        val windowSlug = dateWindowPreset.name.lowercase(Locale.US)
            .split('_')
            .joinToString("_") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            }
        val protectionSlug = when {
            format == ExportFormat.PDF && passwordProtected -> "Protected_"
            else -> ""
        }
        val stamp = now.format(fileStampFormatter)
        return "${prefixFor(contentType)}${windowSlug}_${protectionSlug}${stamp}.${format.extension}"
    }

    fun isAutoExportFileName(name: String?, contentType: ExportContentType): Boolean {
        if (name.isNullOrBlank()) return false
        return name.startsWith(prefixFor(contentType)) &&
            (name.endsWith(".pdf", ignoreCase = true) || name.endsWith(".md", ignoreCase = true))
    }

    /**
     * Scoped retention pruning strictly for [contentType]'s automated export files.
     * Never touches the other report type, backup archives, or unrelated files.
     */
    fun selectFilesToPrune(
        files: List<AutoBackupFileRef>,
        contentType: ExportContentType,
        retentionMode: AutoBackupRetentionMode,
        retentionCount: Int
    ): List<AutoBackupFileRef> {
        if (retentionMode == AutoBackupRetentionMode.KEEP_ALL) return emptyList()
        val keepCount = retentionCount.coerceIn(1, 100)
        val eligible = files.filter { isAutoExportFileName(it.name, contentType) }
        if (eligible.size <= keepCount) return emptyList()
        val sortedNewestFirst = eligible.sortedWith(
            compareByDescending<AutoBackupFileRef> { it.lastModifiedMillis }
                .thenByDescending { it.name }
        )
        return sortedNewestFirst.drop(keepCount)
    }

    suspend fun runExport(
        context: Context,
        contentType: ExportContentType,
        requireEnabled: Boolean
    ): AutoExportExecutionResult {
        val appContext = context.applicationContext
        val prefsRepository = PreferencesRepository(appContext)
        val prefs = prefsRepository.preferencesFlow.first()
        val settings = prefs.autoExportSettingsFor(contentType)

        if (requireEnabled && !settings.enabled) {
            return AutoExportExecutionResult.Skipped("${contentType.label} automated exports are turned off.")
        }

        if (!settings.hasFolderSelected) {
            val msg = "No destination folder selected for ${contentType.label}."
            prefsRepository.recordAutoExportResult(contentType, System.currentTimeMillis(), false, msg)
            maybePostNotification(appContext, contentType, settings, isSuccess = false, detail = msg)
            return AutoExportExecutionResult.Failure(msg)
        }

        val treeUri = runCatching { Uri.parse(settings.folderUriString) }.getOrNull()
        if (treeUri == null || !AutoBackupEngine.hasPersistedWritePermission(appContext, treeUri)) {
            val msg = "Folder write permission was lost for ${contentType.label}. Please re-select the folder."
            prefsRepository.recordAutoExportResult(contentType, System.currentTimeMillis(), false, msg)
            maybePostNotification(appContext, contentType, settings, isSuccess = false, detail = msg)
            return AutoExportExecutionResult.Failure(msg)
        }

        val protectPdf = settings.isPdfProtectionActive
        val passphrase: String? = if (protectPdf) {
            val saved = prefsRepository.getDecryptedPdfPassphrase().trim()
            if (saved.length < PdfEncryptor.MIN_PASSPHRASE_LENGTH) {
                val msg = "Password-protected automated PDFs require a saved PDF passphrase."
                prefsRepository.recordAutoExportResult(contentType, System.currentTimeMillis(), false, msg)
                maybePostNotification(appContext, contentType, settings, isSuccess = false, detail = msg)
                return AutoExportExecutionResult.Failure(msg)
            }
            saved
        } else {
            null
        }

        return try {
            val treeDoc = DocumentFile.fromTreeUri(appContext, treeUri)
                ?: error("Could not access the selected ${contentType.label} export folder.")
            if (!treeDoc.exists() || !treeDoc.canWrite()) {
                error("Selected ${contentType.label} export folder is unavailable or read-only.")
            }

            val repository = SonderRepository(appContext)
            val (_, payload) = repository.buildReportPayload(
                filter = ExportDateFilter.Preset(settings.dateWindowPreset),
                contentType = contentType,
                aiAssistantName = prefs.resolvedAiName,
                userName = prefs.resolvedUserName
            )

            val fileBytes = when (settings.format) {
                ExportFormat.PDF -> {
                    val rawPdf = ReportPdfGenerator.generatePdfBytes(payload)
                    if (protectPdf && passphrase != null) {
                        PdfEncryptor.encryptPdfBytes(appContext, rawPdf, passphrase)
                    } else {
                        rawPdf
                    }
                }
                ExportFormat.MARKDOWN -> ReportPdfGenerator.generateMarkdown(payload).toByteArray(Charsets.UTF_8)
            }

            val fileName = buildAutoExportFileName(
                contentType = contentType,
                format = settings.format,
                dateWindowPreset = settings.dateWindowPreset,
                passwordProtected = protectPdf
            )

            val created = treeDoc.createFile(settings.format.mimeType, fileName)
                ?: error("Could not create $fileName in the selected folder.")
            appContext.contentResolver.openOutputStream(created.uri)?.use { out ->
                out.write(fileBytes)
            } ?: error("Could not open output stream for $fileName.")

            val folderRefs = treeDoc.listFiles().mapNotNull { doc ->
                val name = doc.name ?: return@mapNotNull null
                AutoBackupFileRef(
                    name = name,
                    lastModifiedMillis = doc.lastModified(),
                    deleteAction = { runCatching { doc.delete() }.getOrDefault(false) }
                )
            }
            val toPrune = selectFilesToPrune(
                files = folderRefs,
                contentType = contentType,
                retentionMode = settings.retentionMode,
                retentionCount = settings.retentionCount
            )
            var prunedCount = 0
            toPrune.forEach { ref ->
                if (ref.deleteAction()) {
                    prunedCount++
                }
            }

            val pruneNote = if (prunedCount > 0) " (pruned $prunedCount older)" else ""
            val message = "Saved $fileName$pruneNote."
            prefsRepository.recordAutoExportResult(contentType, System.currentTimeMillis(), true, message)
            maybePostNotification(appContext, contentType, settings, isSuccess = true, detail = message)
            AutoExportExecutionResult.Success(
                contentType = contentType,
                fileName = fileName,
                prunedCount = prunedCount,
                message = message
            )
        } catch (e: Exception) {
            Log.e(TAG, "Automated ${contentType.label} export failed", e)
            val msg = e.localizedMessage ?: "Automated ${contentType.label} export failed."
            prefsRepository.recordAutoExportResult(contentType, System.currentTimeMillis(), false, msg)
            maybePostNotification(appContext, contentType, settings, isSuccess = false, detail = msg)
            AutoExportExecutionResult.Failure(msg)
        }
    }

    private fun maybePostNotification(
        context: Context,
        contentType: ExportContentType,
        settings: AutoExportSettings,
        isSuccess: Boolean,
        detail: String
    ) {
        if (!settings.notifyOnCompletion) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Automated Report Exports",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Optional alerts when scheduled PDF or Markdown report exports finish or fail."
        }
        manager.createNotificationChannel(channel)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (contentType == ExportContentType.JOURNAL_AND_MOODS) JOURNAL_NOTIFICATION_ID else SCREENINGS_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isSuccess) {
            "${contentType.label} Report Exported"
        } else {
            "${contentType.label} Auto-Export Needs Attention"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notifId = if (contentType == ExportContentType.JOURNAL_AND_MOODS) {
            JOURNAL_NOTIFICATION_ID
        } else {
            SCREENINGS_NOTIFICATION_ID
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }
}

class AutoReportExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val rawType = inputData.getString(KEY_CONTENT_TYPE).orEmpty()
        val contentType = ExportContentType.entries.firstOrNull { it.name == rawType }
            ?: return Result.failure()
        if (!com.example.data.assessments.Assessments.shouldScheduleAutoExport(contentType)) {
            return Result.success()
        }

        return when (AutoReportExportEngine.runExport(applicationContext, contentType, requireEnabled = true)) {
            is AutoExportExecutionResult.Success,
            is AutoExportExecutionResult.Skipped -> Result.success()
            is AutoExportExecutionResult.Failure -> Result.failure()
        }
    }

    companion object {
        const val KEY_CONTENT_TYPE = "content_type"
    }
}

object AutoReportExportScheduler {
    private const val JOURNAL_WORK_NAME = "sonder_auto_export_journal_periodic"
    private const val SCREENINGS_WORK_NAME = "sonder_auto_export_screenings_periodic"

    private fun workNameFor(contentType: ExportContentType): String = when (contentType) {
        ExportContentType.JOURNAL_AND_MOODS -> JOURNAL_WORK_NAME
        ExportContentType.SCREENINGS_ONLY -> SCREENINGS_WORK_NAME
    }

    fun syncSchedule(
        context: Context,
        contentType: ExportContentType,
        settings: AutoExportSettings
    ) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val workName = workNameFor(contentType)
        if (!com.example.data.assessments.Assessments.shouldScheduleAutoExport(contentType) ||
            !settings.enabled || !settings.hasFolderSelected
        ) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val intervalDays = settings.effectiveIntervalDays.toLong().coerceIn(1L, 365L)
        val inputData = Data.Builder()
            .putString(AutoReportExportWorker.KEY_CONTENT_TYPE, contentType.name)
            .build()

        val request = PeriodicWorkRequestBuilder<AutoReportExportWorker>(intervalDays, TimeUnit.DAYS)
            .setInputData(inputData)
            .setInitialDelay(intervalDays, TimeUnit.DAYS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            workName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun syncAll(
        context: Context,
        journalSettings: AutoExportSettings,
        screeningsSettings: AutoExportSettings
    ) {
        syncSchedule(context, ExportContentType.JOURNAL_AND_MOODS, journalSettings)
        syncSchedule(context, ExportContentType.SCREENINGS_ONLY, screeningsSettings)
    }
}

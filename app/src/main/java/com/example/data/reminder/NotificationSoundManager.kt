package com.example.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.BuiltInNotificationSound
import com.example.data.model.NotificationSoundSelection
import com.example.data.model.NotificationSoundSettings
import com.example.data.model.NotificationSoundType
import com.example.data.model.ReminderCategory
import java.io.File
import java.util.UUID

/**
 * Manages Sonder's 10 built-in calm notification sounds, user-imported custom audio files
 * (copied into app-private storage and exposed to SystemUI via FileProvider), preview playback,
 * and deterministic per-sound Android 8+ NotificationChannels.
 */
object NotificationSoundManager {
    private const val SOUNDS_DIR_NAME = "notification_sounds"
    private const val MAX_CUSTOM_SOUND_BYTES = 5L * 1024L * 1024L // 5 MB safety cap
    private const val CHANNEL_PREFIX = "sonder_rem_v3"
    private const val LEGACY_CHANNEL_PREFIX = "sonder_rem_v2_"
    private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

    private var activePlayer: MediaPlayer? = null
    private var activePreviewKey: String? = null

    fun soundsDir(context: Context): File =
        File(context.filesDir, SOUNDS_DIR_NAME).apply { mkdirs() }

    fun rawResIdFor(sound: BuiltInNotificationSound): Int = when (sound) {
        BuiltInNotificationSound.MORNING_DEW -> R.raw.notif_morning_dew
        BuiltInNotificationSound.WARM_CHIME -> R.raw.notif_warm_chime
        BuiltInNotificationSound.WOODEN_BLOCK -> R.raw.notif_wooden_block
        BuiltInNotificationSound.TIBETAN_BOWL -> R.raw.notif_tibetan_bowl
        BuiltInNotificationSound.GENTLE_BREEZE -> R.raw.notif_gentle_breeze
        BuiltInNotificationSound.PAPER_LANTERN -> R.raw.notif_paper_lantern
        BuiltInNotificationSound.QUIET_STREAM -> R.raw.notif_quiet_stream
        BuiltInNotificationSound.SUNBEAM -> R.raw.notif_sunbeam
        BuiltInNotificationSound.SOFT_PULSE -> R.raw.notif_soft_pulse
        BuiltInNotificationSound.TWILIGHT_BELL -> R.raw.notif_twilight_bell
    }

    /**
     * Resolves a [NotificationSoundSelection] into a playable URI, falling back safely to
     * the system default notification sound if a custom imported file is missing.
     */
    fun resolveSoundUri(context: Context, selection: NotificationSoundSelection): Uri {
        return when (selection.type) {
            NotificationSoundType.SYSTEM_DEFAULT ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: Uri.EMPTY
            NotificationSoundType.BUILT_IN -> {
                val sound = selection.builtInSound
                    ?: return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: Uri.EMPTY
                val resId = rawResIdFor(sound)
                Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$resId")
            }
            NotificationSoundType.CUSTOM_FILE -> {
                val file = resolveCustomFile(context, selection.customFileName)
                if (file != null && file.exists() && file.length() > 0L) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    runCatching {
                        context.grantUriPermission(
                            SYSTEM_UI_PACKAGE,
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    uri
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: Uri.EMPTY
                }
            }
        }
    }

    fun isCustomFilePresent(context: Context, fileName: String): Boolean {
        val file = resolveCustomFile(context, fileName) ?: return false
        return file.exists() && file.length() > 0L
    }

    private fun resolveCustomFile(context: Context, fileName: String): File? {
        val sanitized = fileName.trim()
        if (sanitized.isBlank() || sanitized.contains('/') || sanitized.contains('\\') || sanitized.contains("..")) {
            return null
        }
        return File(soundsDir(context), sanitized)
    }

    /**
     * Builds a stable NotificationChannel ID for the given category and resolved sound.
     * Because Android 8+ locks NotificationChannel sound at creation time, a distinct ID
     * per sound ensures changes take effect immediately without requiring the user to clear app data.
     */
    fun channelIdFor(category: ReminderCategory, selection: NotificationSoundSelection): String =
        "${CHANNEL_PREFIX}_${category.slug}_${selection.channelSlug}"

    fun ensureChannelFor(
        context: Context,
        category: ReminderCategory,
        soundSettings: NotificationSoundSettings
    ): String {
        val rawSelection = soundSettings.soundFor(category)
        val effectiveSelection = if (
            rawSelection.type == NotificationSoundType.CUSTOM_FILE &&
            !isCustomFilePresent(context, rawSelection.customFileName)
        ) {
            NotificationSoundSelection.SystemDefault
        } else {
            rawSelection
        }

        val channelId = channelIdFor(category, effectiveSelection)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channelName = when (category) {
            ReminderCategory.TEMP_CHECK -> "Temperature Check Reminders"
            ReminderCategory.EVENING -> "End-of-Day Reflection Reminders"
            ReminderCategory.SCREENING -> com.example.data.assessments.Assessments.screeningChannelName()
        }
        val channelDesc = when (category) {
            ReminderCategory.TEMP_CHECK -> "Gentle reminders for emotional temperature check-ins."
            ReminderCategory.EVENING -> "Gentle reminders for your end-of-day reflection."
            ReminderCategory.SCREENING -> com.example.data.assessments.Assessments.screeningChannelDescription()
        }

        val soundUri = resolveSoundUri(context, effectiveSelection)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            channelId,
            "$channelName (${effectiveSelection.displayLabel})",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = channelDesc
            if (soundUri != Uri.EMPTY) {
                setSound(soundUri, audioAttrs)
            }
        }
        manager.createNotificationChannel(channel)
        deleteLegacyChannels(manager)
        return channelId
    }

    /**
     * Removes superseded v2 reminder channels created for the old generated WAV chimes
     * so Android's system notification settings stay tidy after upgrading to v3 MP3 channels.
     */
    private fun deleteLegacyChannels(manager: NotificationManager) {
        runCatching {
            manager.notificationChannels
                .filter { it.id.startsWith(LEGACY_CHANNEL_PREFIX) }
                .forEach { manager.deleteNotificationChannel(it.id) }
        }
    }

    /**
     * Copies a user-selected audio document into app-private storage, returning a
     * [NotificationSoundSelection.custom] handle on success.
     */
    fun importCustomSound(context: Context, sourceUri: Uri): Result<NotificationSoundSelection> = runCatching {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, sourceUri)
            ?.substringBeforeLast('.')
            ?.trim()
            ?.take(48)
            ?.takeIf { it.isNotBlank() }
            ?: "Custom Sound"

        val mime = resolver.getType(sourceUri).orEmpty().lowercase()
        val ext = when {
            mime.contains("ogg") -> "ogg"
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("wav") -> "wav"
            mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "m4a"
            mime.contains("flac") -> "flac"
            else -> "audio"
        }

        val fileName = "user_${UUID.randomUUID().toString().replace("-", "").take(12)}.$ext"
        val destFile = File(soundsDir(context), fileName)

        resolver.openInputStream(sourceUri)?.use { input ->
            destFile.outputStream().use { output ->
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_CUSTOM_SOUND_BYTES) {
                        destFile.delete()
                        throw IllegalArgumentException("Audio file is too large (max 5 MB). Choose a short chime or clip.")
                    }
                    output.write(buf, 0, read)
                }
                if (total == 0L) {
                    destFile.delete()
                    throw IllegalArgumentException("Selected audio file appears to be empty.")
                }
            }
        } ?: throw IllegalStateException("Could not open the selected audio file.")

        // Sanity-check that Android MediaPlayer can prepare the file
        val valid = runCatching {
            val mp = MediaPlayer()
            try {
                mp.setDataSource(destFile.absolutePath)
                mp.prepare()
                true
            } finally {
                mp.release()
            }
        }.getOrDefault(false)

        if (!valid) {
            destFile.delete()
            throw IllegalArgumentException("Unsupported audio format. Try MP3, WAV, OGG, or M4A.")
        }

        NotificationSoundSelection.custom(fileName = fileName, displayName = displayName)
    }

    /**
     * Deletes any imported custom audio files in app storage that are no longer referenced.
     */
    fun pruneUnusedCustomFiles(context: Context, settings: NotificationSoundSettings) {
        val referenced = listOfNotNull(
            settings.defaultSound,
            settings.tempCheckSoundOverride,
            settings.eveningSoundOverride,
            settings.screeningSoundOverride
        ).filter { it.type == NotificationSoundType.CUSTOM_FILE }
            .map { it.customFileName }
            .toSet()

        soundsDir(context).listFiles()?.forEach { file ->
            if (file.isFile && file.name !in referenced) {
                runCatching { file.delete() }
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    fun previewSound(
        context: Context,
        selection: NotificationSoundSelection,
        previewKey: String,
        onCompleted: () -> Unit = {}
    ) {
        stopPreview()
        val uri = resolveSoundUri(context, selection)
        if (uri == Uri.EMPTY) {
            onCompleted()
            return
        }
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    stopPreview()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopPreview()
                    onCompleted()
                    true
                }
                prepare()
                start()
            }
            activePlayer = player
            activePreviewKey = previewKey
        }.onFailure {
            stopPreview()
            onCompleted()
        }
    }

    fun isPreviewing(previewKey: String): Boolean = activePreviewKey == previewKey

    fun stopPreview() {
        val player = activePlayer
        activePlayer = null
        activePreviewKey = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
    }
}

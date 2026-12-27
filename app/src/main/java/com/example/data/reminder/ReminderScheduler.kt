package com.example.data.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.model.NotificationScheduleConfig
import com.example.data.model.NotificationSoundSettings
import com.example.data.model.ReminderCategory
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.TemperatureReminderItem
import com.example.data.model.UserPreferences
import java.time.LocalDateTime
import kotlin.math.abs

object ReminderScheduler {
    const val CHANNEL_ID = "sonder_reminders"
    const val EXTRA_TYPE = "reminder_type"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_REMINDER_LABEL = "reminder_label"

    const val TYPE_TEMP_CHECK = "temp_check"
    const val TYPE_EVENING_CHECK = "evening_check"
    const val TYPE_SCREENING = "screening_assessment"
    // Legacy alias retained for backward deep-link compatibility
    const val TYPE_BIWEEKLY = "biweekly_assessment"

    private const val PREFS_ALARM_TRACKER = "sonder_alarm_tracker"
    private const val KEY_TEMP_REQ_CODES = "temp_request_codes"

    private const val REQ_LEGACY_TEMP = 4101
    private const val REQ_EVENING = 4102
    private const val REQ_SCREENING = 4103
    private const val TEMP_REQ_BASE = 4200
    private const val TEMP_REQ_SPAN = 800

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Check-In & Wellness Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle reminders for emotional temperature checks, evening reflections, and PHQ-9/GAD-7 wellness check-ins."
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Synchronizes all scheduled alarms and sound channels on this device with persisted preferences.
     * Safe to invoke on app startup, after backup restore, after device reboot, or timezone change.
     */
    fun syncAllReminders(context: Context, prefs: UserPreferences) {
        ensureNotificationChannel(context)
        ensureCategoryChannels(context, prefs.notificationSoundSettings)
        scheduleTemperatureReminders(context, prefs.tempReminders, prefs.notificationSoundSettings)
        scheduleEveningReminder(
            context = context,
            enabled = prefs.eveningReminderEnabled,
            hour = prefs.eveningReminderHour,
            minute = prefs.eveningReminderMinute,
            schedule = prefs.eveningReminderSchedule,
            soundSettings = prefs.notificationSoundSettings
        )
        scheduleScreeningReminder(context, prefs.screeningReminder, soundSettings = prefs.notificationSoundSettings)
    }

    fun ensureCategoryChannels(context: Context, soundSettings: NotificationSoundSettings) {
        ReminderCategory.entries.forEach { category ->
            NotificationSoundManager.ensureChannelFor(context, category, soundSettings)
        }
    }

    /**
     * Schedules all temperature check reminders using dynamic Play-compliant one-shot alarms
     * (`setAndAllowWhileIdle`) chained on delivery by [ReminderReceiver] so custom days,
     * per-day times, and every-N-day schedules stay exact.
     */
    fun scheduleTemperatureReminders(
        context: Context,
        reminders: List<TemperatureReminderItem>,
        soundSettings: NotificationSoundSettings = NotificationSoundSettings(),
        afterTime: LocalDateTime = LocalDateTime.now()
    ) {
        ensureNotificationChannel(context)
        NotificationSoundManager.ensureChannelFor(context, ReminderCategory.TEMP_CHECK, soundSettings)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel legacy single temp alarm from v0.0.4 so it never fires as a duplicate
        alarmManager.cancel(buildPendingIntent(context, TYPE_TEMP_CHECK, REQ_LEGACY_TEMP))

        // Cancel all previously tracked temperature reminder alarms so removed items never fire
        val tracker = context.getSharedPreferences(PREFS_ALARM_TRACKER, Context.MODE_PRIVATE)
        val previousCodes = tracker.getStringSet(KEY_TEMP_REQ_CODES, emptySet()).orEmpty()
        previousCodes.forEach { rawCode ->
            rawCode.toIntOrNull()?.let { code ->
                alarmManager.cancel(buildPendingIntent(context, TYPE_TEMP_CHECK, code))
            }
        }

        val activeCodes = mutableSetOf<String>()
        reminders.forEach { item ->
            val reqCode = requestCodeForTempReminder(item.id)
            val pendingIntent = buildPendingIntent(
                context = context,
                type = TYPE_TEMP_CHECK,
                requestCode = reqCode,
                reminderId = item.id,
                reminderLabel = item.label
            )
            if (!item.enabled) {
                alarmManager.cancel(pendingIntent)
            } else {
                val triggerMillis = item.schedule.nextOccurrenceMillis(
                    baseHour = item.hour,
                    baseMinute = item.minute,
                    now = afterTime
                )
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
                activeCodes.add(reqCode.toString())
            }
        }

        tracker.edit().putStringSet(KEY_TEMP_REQ_CODES, activeCodes).apply()
    }

    fun scheduleEveningReminder(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        schedule: NotificationScheduleConfig = NotificationScheduleConfig(),
        soundSettings: NotificationSoundSettings = NotificationSoundSettings(),
        afterTime: LocalDateTime = LocalDateTime.now()
    ) {
        ensureNotificationChannel(context)
        NotificationSoundManager.ensureChannelFor(context, ReminderCategory.EVENING, soundSettings)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, TYPE_EVENING_CHECK, REQ_EVENING)

        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerMillis = schedule.nextOccurrenceMillis(
            baseHour = hour,
            baseMinute = minute,
            now = afterTime
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            pendingIntent
        )
    }

    /**
     * Schedules the next upcoming combined PHQ-9 & GAD-7 check-in reminder using a one-shot
     * Play-compliant inexact alarm (`setAndAllowWhileIdle`), chained on delivery by [ReminderReceiver].
     */
    fun scheduleScreeningReminder(
        context: Context,
        schedule: ScreeningReminderSchedule,
        afterTime: LocalDateTime = LocalDateTime.now(),
        soundSettings: NotificationSoundSettings = NotificationSoundSettings()
    ) {
        ensureNotificationChannel(context)
        NotificationSoundManager.ensureChannelFor(context, ReminderCategory.SCREENING, soundSettings)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel both new and legacy screening pending intents first
        alarmManager.cancel(buildPendingIntent(context, TYPE_BIWEEKLY, REQ_SCREENING))
        val pendingIntent = buildPendingIntent(context, TYPE_SCREENING, REQ_SCREENING)

        if (!schedule.enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerMillis = schedule.nextOccurrenceMillis(now = afterTime)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            pendingIntent
        )
    }

    fun requestCodeForTempReminder(id: String): Int {
        val hash = abs(id.hashCode()) % TEMP_REQ_SPAN
        return TEMP_REQ_BASE + hash
    }

    private fun buildPendingIntent(
        context: Context,
        type: String,
        requestCode: Int,
        reminderId: String? = null,
        reminderLabel: String? = null
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.example.action.REMINDER_${type}_$requestCode"
            putExtra(EXTRA_TYPE, type)
            if (!reminderId.isNullOrBlank()) putExtra(EXTRA_REMINDER_ID, reminderId)
            if (!reminderLabel.isNullOrBlank()) putExtra(EXTRA_REMINDER_LABEL, reminderLabel)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

package com.example.data.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.model.ReminderCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.math.abs

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val type = intent?.getStringExtra(ReminderScheduler.EXTRA_TYPE)
            ?: ReminderScheduler.TYPE_TEMP_CHECK
        val reminderId = intent?.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID)
        val reminderLabel = intent?.getStringExtra(ReminderScheduler.EXTRA_REMINDER_LABEL).orEmpty().trim()

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (com.example.data.assessments.Assessments.shouldSkipNotification(type)) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(appContext).preferencesFlow.first()
                val category = when (type) {
                    ReminderScheduler.TYPE_EVENING_CHECK -> ReminderCategory.EVENING
                    ReminderScheduler.TYPE_SCREENING,
                    ReminderScheduler.TYPE_BIWEEKLY -> ReminderCategory.SCREENING
                    else -> ReminderCategory.TEMP_CHECK
                }

                if (canNotify) {
                    val channelId = NotificationSoundManager.ensureChannelFor(
                        context = appContext,
                        category = category,
                        soundSettings = prefs.notificationSoundSettings
                    )

                    val (title, body, notificationId) = when (type) {
                        ReminderScheduler.TYPE_EVENING_CHECK -> Triple(
                            "Evening reflection with Sonder",
                            "Take a quiet moment to check in on your day and reflect in your journal.",
                            9002
                        )
                        ReminderScheduler.TYPE_SCREENING,
                        ReminderScheduler.TYPE_BIWEEKLY -> Triple(
                            com.example.data.assessments.Assessments.screeningNotificationTitle(),
                            com.example.data.assessments.Assessments.screeningNotificationBody(),
                            9003
                        )
                        else -> {
                            val tempTitle = if (reminderLabel.isNotBlank()) {
                                reminderLabel
                            } else {
                                "Emotional temperature check"
                            }
                            val tempNotifId = if (!reminderId.isNullOrBlank()) {
                                9100 + (abs(reminderId.hashCode()) % 700)
                            } else {
                                9001
                            }
                            Triple(
                                tempTitle,
                                "Pause for 20 seconds—how are you feeling in this moment?",
                                tempNotifId
                            )
                        }
                    }

                    val launchIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(ReminderScheduler.EXTRA_TYPE, type)
                    }
                    val contentIntent = PendingIntent.getActivity(
                        appContext,
                        notificationId,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val notification = NotificationCompat.Builder(appContext, channelId)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setContentIntent(contentIntent)
                        .setAutoCancel(true)
                        .build()

                    NotificationManagerCompat.from(appContext).notify(notificationId, notification)
                }

                // Chain the next dynamic occurrence for all reminder categories
                val nextAfter = LocalDateTime.now().plusMinutes(2)
                when (type) {
                    ReminderScheduler.TYPE_TEMP_CHECK -> {
                        ReminderScheduler.scheduleTemperatureReminders(
                            context = appContext,
                            reminders = prefs.tempReminders,
                            soundSettings = prefs.notificationSoundSettings,
                            afterTime = nextAfter
                        )
                    }
                    ReminderScheduler.TYPE_EVENING_CHECK -> {
                        if (prefs.eveningReminderEnabled) {
                            ReminderScheduler.scheduleEveningReminder(
                                context = appContext,
                                enabled = true,
                                hour = prefs.eveningReminderHour,
                                minute = prefs.eveningReminderMinute,
                                schedule = prefs.eveningReminderSchedule,
                                soundSettings = prefs.notificationSoundSettings,
                                afterTime = nextAfter
                            )
                        }
                    }
                    ReminderScheduler.TYPE_SCREENING,
                    ReminderScheduler.TYPE_BIWEEKLY -> {
                        if (prefs.screeningReminder.enabled) {
                            ReminderScheduler.scheduleScreeningReminder(
                                context = appContext,
                                schedule = prefs.screeningReminder,
                                afterTime = nextAfter,
                                soundSettings = prefs.notificationSoundSettings
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

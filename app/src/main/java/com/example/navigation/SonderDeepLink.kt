package com.example.navigation

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.data.reminder.ReminderScheduler

/**
 * Universal deep-link destinations shared across Home Screen Widgets, Quick Settings Tiles,
 * launcher App Shortcuts, and notification reminders.
 *
 * Intentionally excludes flavor-scoped features so both `github` and `play` builds share
 * identical navigation surfaces.
 */
enum class SonderShortcutAction(
    val actionKey: String,
    val label: String,
    val shortLabel: String
) {
    TODAY(
        actionKey = "today",
        label = "Today",
        shortLabel = "Today"
    ),
    TEMP_CHECK(
        actionKey = "temp_check",
        label = "Temperature Check",
        shortLabel = "Temp Check"
    ),
    END_OF_DAY(
        actionKey = "end_of_day",
        label = "End-of-Day Reflection",
        shortLabel = "End of Day"
    ),
    NEW_JOURNAL(
        actionKey = "new_journal",
        label = "New Journal Entry",
        shortLabel = "Journal"
    ),
    INSIGHTS(
        actionKey = "insights",
        label = "Insights",
        shortLabel = "Insights"
    );

    companion object {
        fun fromKey(raw: String?): SonderShortcutAction? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.actionKey == raw }
        }
    }
}

object SonderDeepLink {
    const val EXTRA_SHORTCUT_ACTION = "sonder_shortcut_action"
    const val ACTION_OPEN_DESTINATION = "com.example.sonder.ACTION_OPEN_DESTINATION"

    fun buildLaunchIntent(context: Context, action: SonderShortcutAction): Intent =
        Intent(context, MainActivity::class.java).apply {
            this.action = ACTION_OPEN_DESTINATION
            putExtra(EXTRA_SHORTCUT_ACTION, action.actionKey)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    fun buildPendingIntent(
        context: Context,
        action: SonderShortcutAction,
        requestCode: Int
    ): PendingIntent {
        val intent = buildLaunchIntent(context, action)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun parseIntent(intent: Intent?): SonderShortcutAction? {
        if (intent == null) return null
        SonderShortcutAction.fromKey(intent.getStringExtra(EXTRA_SHORTCUT_ACTION))?.let {
            return it
        }
        return when (intent.getStringExtra(ReminderScheduler.EXTRA_TYPE)) {
            ReminderScheduler.TYPE_TEMP_CHECK -> SonderShortcutAction.TEMP_CHECK
            ReminderScheduler.TYPE_EVENING_CHECK -> SonderShortcutAction.END_OF_DAY
            else -> null
        }
    }

    /**
     * Checks whether an intent carries a legacy flavor-specific reminder action (for example
     * handled in `github` flavor) that does not map to a universal [SonderShortcutAction].
     */
    fun extractLegacyReminderType(intent: Intent?): String? =
        intent?.getStringExtra(ReminderScheduler.EXTRA_TYPE)?.takeIf { it.isNotBlank() }
}

package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.model.MoodSmiley
import com.example.navigation.SonderDeepLink
import com.example.navigation.SonderShortcutAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Central renderer and refresh coordinator for all five Sonder Home Screen widgets.
 */
object SonderWidgetUpdater {

    private val updaterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAllWidgetsAsync(context: Context) {
        val appContext = context.applicationContext
        updaterScope.launch {
            runCatching { refreshAllWidgets(appContext) }
        }
    }

    suspend fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val prefs = WidgetSnapshotLoader.loadPreferences(appContext)
        val systemDark = isSystemDark(appContext)

        SonderWidgetKind.entries.forEach { kind ->
            val component = componentFor(appContext, kind)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { appWidgetId ->
                val config = WidgetConfigStore.load(appContext, appWidgetId)
                val snapshot = WidgetSnapshotLoader.loadSnapshot(appContext, prefs, config)
                val style = WidgetThemeResolver.resolveStyle(
                    prefs = prefs,
                    config = config,
                    systemDark = systemDark,
                    context = appContext
                )
                val options = manager.getAppWidgetOptions(appWidgetId)
                val views = buildRemoteViews(
                    context = appContext,
                    appWidgetId = appWidgetId,
                    kind = kind,
                    config = config,
                    style = style,
                    snapshot = snapshot,
                    options = options
                )
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    suspend fun refreshWidget(
        context: Context,
        appWidgetId: Int,
        kind: SonderWidgetKind
    ) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val prefs = WidgetSnapshotLoader.loadPreferences(appContext)
        val config = WidgetConfigStore.load(appContext, appWidgetId)
        val snapshot = WidgetSnapshotLoader.loadSnapshot(appContext, prefs, config)
        val style = WidgetThemeResolver.resolveStyle(
            prefs = prefs,
            config = config,
            systemDark = isSystemDark(appContext),
            context = appContext
        )
        val options = manager.getAppWidgetOptions(appWidgetId)
        val views = buildRemoteViews(
            context = appContext,
            appWidgetId = appWidgetId,
            kind = kind,
            config = config,
            style = style,
            snapshot = snapshot,
            options = options
        )
        manager.updateAppWidget(appWidgetId, views)
    }

    fun requestPinWidget(context: Context, kind: SonderWidgetKind): Boolean {
        val manager = AppWidgetManager.getInstance(context) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false
        return runCatching {
            manager.requestPinAppWidget(componentFor(context, kind), null, null)
        }.getOrDefault(false)
    }

    fun findKindForWidgetId(context: Context, appWidgetId: Int): SonderWidgetKind {
        val manager = AppWidgetManager.getInstance(context) ?: return SonderWidgetKind.DAILY_HUB
        val className = manager.getAppWidgetInfo(appWidgetId)?.provider?.className
            ?: return SonderWidgetKind.DAILY_HUB
        return when (className) {
            DailyHubWidgetProvider::class.java.name -> SonderWidgetKind.DAILY_HUB
            QuickActionsWidgetProvider::class.java.name -> SonderWidgetKind.QUICK_ACTIONS
            MoodPulseWidgetProvider::class.java.name -> SonderWidgetKind.MOOD_PULSE
            ReflectionPromptWidgetProvider::class.java.name -> SonderWidgetKind.REFLECTION_PROMPT
            MicroActionWidgetProvider::class.java.name -> SonderWidgetKind.MICRO_ACTION
            else -> SonderWidgetKind.DAILY_HUB
        }
    }

    fun componentFor(context: Context, kind: SonderWidgetKind): ComponentName {
        val cls = when (kind) {
            SonderWidgetKind.DAILY_HUB -> DailyHubWidgetProvider::class.java
            SonderWidgetKind.QUICK_ACTIONS -> QuickActionsWidgetProvider::class.java
            SonderWidgetKind.MOOD_PULSE -> MoodPulseWidgetProvider::class.java
            SonderWidgetKind.REFLECTION_PROMPT -> ReflectionPromptWidgetProvider::class.java
            SonderWidgetKind.MICRO_ACTION -> MicroActionWidgetProvider::class.java
        }
        return ComponentName(context, cls)
    }

    @DrawableRes
    fun iconResForAction(action: SonderShortcutAction): Int = when (action) {
        SonderShortcutAction.TODAY -> R.drawable.ic_shortcut_today
        SonderShortcutAction.TEMP_CHECK -> R.drawable.ic_shortcut_temp_check
        SonderShortcutAction.END_OF_DAY -> R.drawable.ic_shortcut_eod
        SonderShortcutAction.NEW_JOURNAL -> R.drawable.ic_shortcut_journal
        SonderShortcutAction.INSIGHTS -> R.drawable.ic_shortcut_insights
    }

    private fun isSystemDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun requestCodeFor(appWidgetId: Int, slot: Int): Int =
        70000 + (appWidgetId.coerceAtLeast(0) % 2000) * 16 + (slot and 0x0F)

    private fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        kind: SonderWidgetKind,
        config: WidgetInstanceConfig,
        style: WidgetResolvedStyle,
        snapshot: WidgetSnapshot,
        options: Bundle?
    ): RemoteViews {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0

        val (defaultWDp, defaultHDp) = when (kind) {
            SonderWidgetKind.DAILY_HUB -> 300 to 132
            SonderWidgetKind.QUICK_ACTIONS -> if (minH >= 90 && minW in 1..219) 146 to 132 else 300 to 62
            SonderWidgetKind.MOOD_PULSE -> 300 to 138
            SonderWidgetKind.REFLECTION_PROMPT -> 280 to 132
            SonderWidgetKind.MICRO_ACTION -> if (minW >= 110) 146 to 62 else 68 to 68
        }
        val widthPx = (((if (minW > 0) minW else defaultWDp) * density).toInt()).coerceIn(120, 1080)
        val heightPx = (((if (minH > 0) minH else defaultHDp) * density).toInt()).coerceIn(96, 1080)

        val bgBitmap = WidgetArtworkRenderer.renderCardBackground(
            widthPx = widthPx,
            heightPx = heightPx,
            density = density,
            style = style
        )

        return when (kind) {
            SonderWidgetKind.DAILY_HUB -> buildDailyHub(context, appWidgetId, style, snapshot, bgBitmap, density)
            SonderWidgetKind.QUICK_ACTIONS -> {
                val useGrid = minH >= 90 && minW in 1..219
                buildQuickActions(context, appWidgetId, style, bgBitmap, useGrid)
            }
            SonderWidgetKind.MOOD_PULSE -> buildMoodPulse(context, appWidgetId, style, snapshot, bgBitmap, widthPx, density)
            SonderWidgetKind.REFLECTION_PROMPT -> buildReflectionPrompt(context, appWidgetId, style, snapshot, bgBitmap)
            SonderWidgetKind.MICRO_ACTION -> {
                val showLabel = minW >= 110
                buildMicroAction(context, appWidgetId, config, style, bgBitmap, showLabel)
            }
        }
    }

    private fun buildDailyHub(
        context: Context,
        appWidgetId: Int,
        style: WidgetResolvedStyle,
        snapshot: WidgetSnapshot,
        bgBitmap: android.graphics.Bitmap,
        density: Float
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_daily_hub)
        views.setImageViewBitmap(R.id.widget_bg, bgBitmap)

        val dateHeader = if (style.holidayBadgeLabel != null) {
            "${snapshot.dateLabel} · ${style.holidayBadgeLabel}"
        } else {
            snapshot.dateLabel
        }
        views.setTextViewText(R.id.hub_date_label, dateHeader)
        views.setTextColor(R.id.hub_date_label, style.primaryColor)

        views.setTextViewText(R.id.hub_greeting, snapshot.greeting)
        views.setTextColor(R.id.hub_greeting, style.onSurfaceColor)

        val statusText = when {
            snapshot.hidePersonalData -> "Privacy mode active · Tap to unlock"
            snapshot.hasEndOfDayToday -> {
                val moodLabel = snapshot.latestTodayMoodLevel?.let { MoodSmiley.fromLevel(it).label } ?: "Logged"
                "End-of-Day saved · $moodLabel · ${snapshot.todayCheckInCount} check-in${if (snapshot.todayCheckInCount == 1) "" else "s"}"
            }
            snapshot.todayCheckInCount > 0 -> {
                val moodLabel = snapshot.latestTodayMoodLevel?.let { MoodSmiley.fromLevel(it).label } ?: ""
                val tempPart = snapshot.latestTodayTemp?.let { " · $it/10" }.orEmpty()
                "${snapshot.todayCheckInCount} check-in${if (snapshot.todayCheckInCount == 1) "" else "s"} today · $moodLabel$tempPart"
            }
            else -> "No check-ins yet today · Take a moment"
        }
        views.setTextViewText(R.id.hub_status_text, statusText)
        views.setTextColor(R.id.hub_status_text, style.onSurfaceVariantColor)

        if (snapshot.hidePersonalData) {
            views.setViewVisibility(R.id.hub_mood_badge, View.GONE)
            views.setViewVisibility(R.id.hub_lock_badge, View.VISIBLE)
            views.setInt(R.id.hub_lock_badge, "setColorFilter", style.onSurfaceVariantColor)
        } else {
            views.setViewVisibility(R.id.hub_lock_badge, View.GONE)
            views.setViewVisibility(R.id.hub_mood_badge, View.VISIBLE)
            val badgeBitmap = WidgetArtworkRenderer.renderMoodBadge(
                sizePx = (34 * density).toInt().coerceIn(56, 140),
                moodLevel = snapshot.latestTodayMoodLevel,
                style = style
            )
            views.setImageViewBitmap(R.id.hub_mood_badge, badgeBitmap)
        }

        // Primary Temp Check button
        views.setInt(R.id.hub_btn_temp_bg, "setColorFilter", style.primaryColor)
        views.setInt(R.id.hub_btn_temp_icon, "setColorFilter", style.onPrimaryColor)
        views.setTextColor(R.id.hub_btn_temp_label, style.onPrimaryColor)

        // Secondary tonal buttons
        val tonalBg = WidgetArtworkRenderer.withAlpha(
            style.primaryContainerColor,
            if (style.isDark) 215 else 235
        )
        views.setInt(R.id.hub_btn_eod_bg, "setColorFilter", tonalBg)
        views.setInt(R.id.hub_btn_eod_icon, "setColorFilter", style.onPrimaryContainerColor)
        views.setTextColor(R.id.hub_btn_eod_label, style.onPrimaryContainerColor)

        views.setInt(R.id.hub_btn_journal_bg, "setColorFilter", tonalBg)
        views.setInt(R.id.hub_btn_journal_icon, "setColorFilter", style.onPrimaryContainerColor)

        views.setInt(R.id.hub_btn_insights_bg, "setColorFilter", tonalBg)
        views.setInt(R.id.hub_btn_insights_icon, "setColorFilter", style.onPrimaryContainerColor)

        // Deep-link click targets
        views.setOnClickPendingIntent(
            R.id.hub_header_row,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.TODAY, requestCodeFor(appWidgetId, 0))
        )
        views.setOnClickPendingIntent(
            R.id.hub_btn_temp,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.TEMP_CHECK, requestCodeFor(appWidgetId, 1))
        )
        views.setOnClickPendingIntent(
            R.id.hub_btn_eod,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.END_OF_DAY, requestCodeFor(appWidgetId, 2))
        )
        views.setOnClickPendingIntent(
            R.id.hub_btn_journal,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.NEW_JOURNAL, requestCodeFor(appWidgetId, 3))
        )
        views.setOnClickPendingIntent(
            R.id.hub_btn_insights,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.INSIGHTS, requestCodeFor(appWidgetId, 4))
        )
        return views
    }

    private fun buildQuickActions(
        context: Context,
        appWidgetId: Int,
        style: WidgetResolvedStyle,
        bgBitmap: android.graphics.Bitmap,
        useGrid: Boolean
    ): RemoteViews {
        val layoutId = if (useGrid) R.layout.widget_quick_actions_grid else R.layout.widget_quick_actions_row
        val views = RemoteViews(context.packageName, layoutId)
        views.setImageViewBitmap(R.id.widget_bg, bgBitmap)

        val tonalBg = WidgetArtworkRenderer.withAlpha(
            style.primaryContainerColor,
            if (style.isDark) 210 else 232
        )

        if (!useGrid) {
            views.setInt(R.id.qa_btn_today_bg, "setColorFilter", tonalBg)
            views.setInt(R.id.qa_btn_today_icon, "setColorFilter", style.onPrimaryContainerColor)
            views.setOnClickPendingIntent(
                R.id.qa_btn_today,
                SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.TODAY, requestCodeFor(appWidgetId, 0))
            )
        } else {
            views.setTextColor(R.id.qa_btn_temp_label, style.onPrimaryColor)
            views.setTextColor(R.id.qa_btn_eod_label, style.onPrimaryContainerColor)
            views.setTextColor(R.id.qa_btn_journal_label, style.onPrimaryContainerColor)
            views.setTextColor(R.id.qa_btn_insights_label, style.onPrimaryContainerColor)
        }

        views.setInt(R.id.qa_btn_temp_bg, "setColorFilter", style.primaryColor)
        views.setInt(R.id.qa_btn_temp_icon, "setColorFilter", style.onPrimaryColor)

        views.setInt(R.id.qa_btn_eod_bg, "setColorFilter", tonalBg)
        views.setInt(R.id.qa_btn_eod_icon, "setColorFilter", style.onPrimaryContainerColor)

        views.setInt(R.id.qa_btn_journal_bg, "setColorFilter", tonalBg)
        views.setInt(R.id.qa_btn_journal_icon, "setColorFilter", style.onPrimaryContainerColor)

        views.setInt(R.id.qa_btn_insights_bg, "setColorFilter", tonalBg)
        views.setInt(R.id.qa_btn_insights_icon, "setColorFilter", style.onPrimaryContainerColor)

        views.setOnClickPendingIntent(
            R.id.qa_btn_temp,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.TEMP_CHECK, requestCodeFor(appWidgetId, 1))
        )
        views.setOnClickPendingIntent(
            R.id.qa_btn_eod,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.END_OF_DAY, requestCodeFor(appWidgetId, 2))
        )
        views.setOnClickPendingIntent(
            R.id.qa_btn_journal,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.NEW_JOURNAL, requestCodeFor(appWidgetId, 3))
        )
        views.setOnClickPendingIntent(
            R.id.qa_btn_insights,
            SonderDeepLink.buildPendingIntent(context, SonderShortcutAction.INSIGHTS, requestCodeFor(appWidgetId, 4))
        )
        return views
    }

    private fun buildMoodPulse(
        context: Context,
        appWidgetId: Int,
        style: WidgetResolvedStyle,
        snapshot: WidgetSnapshot,
        bgBitmap: android.graphics.Bitmap,
        widgetWidthPx: Int,
        density: Float
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_mood_pulse)
        views.setImageViewBitmap(R.id.widget_bg, bgBitmap)

        views.setTextColor(R.id.pulse_title, style.onSurfaceColor)
        val loggedDays = snapshot.last7Days.count { it.moodLevel != null }
        val subtitle = when {
            snapshot.hidePersonalData -> "Mood details hidden while locked"
            loggedDays == 0 -> "Log a check-in to start your 7-day pulse"
            else -> "$loggedDays of 7 days logged"
        }
        views.setTextViewText(R.id.pulse_subtitle, subtitle)
        views.setTextColor(R.id.pulse_subtitle, style.onSurfaceVariantColor)

        views.setInt(R.id.pulse_btn_insights_bg, "setColorFilter", style.primaryContainerColor)
        views.setTextColor(R.id.pulse_btn_insights_label, style.onPrimaryContainerColor)

        val chartW = (widgetWidthPx - (28 * density).toInt()).coerceIn(220, 960)
        val chartH = (76 * density).toInt().coerceIn(96, 260)
        val chartBitmap = WidgetArtworkRenderer.renderMoodPulseChart(
            widthPx = chartW,
            heightPx = chartH,
            density = density,
            style = style,
            days = snapshot.last7Days,
            hidePersonalData = snapshot.hidePersonalData
        )
        views.setImageViewBitmap(R.id.pulse_chart_img, chartBitmap)

        val insightsIntent = SonderDeepLink.buildPendingIntent(
            context,
            SonderShortcutAction.INSIGHTS,
            requestCodeFor(appWidgetId, 4)
        )
        views.setOnClickPendingIntent(R.id.widget_root, insightsIntent)
        views.setOnClickPendingIntent(R.id.pulse_btn_insights, insightsIntent)
        return views
    }

    private fun buildReflectionPrompt(
        context: Context,
        appWidgetId: Int,
        style: WidgetResolvedStyle,
        snapshot: WidgetSnapshot,
        bgBitmap: android.graphics.Bitmap
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_reflection_prompt)
        views.setImageViewBitmap(R.id.widget_bg, bgBitmap)

        views.setInt(R.id.prompt_icon, "setColorFilter", style.primaryColor)
        views.setTextViewText(R.id.prompt_category, snapshot.dailyPromptCategory)
        views.setTextColor(R.id.prompt_category, style.primaryColor)

        views.setTextViewText(R.id.prompt_text, snapshot.dailyPromptText)
        views.setTextColor(R.id.prompt_text, style.onSurfaceColor)

        views.setInt(R.id.prompt_btn_write_bg, "setColorFilter", style.primaryColor)
        views.setInt(R.id.prompt_btn_write_icon, "setColorFilter", style.onPrimaryColor)
        views.setTextColor(R.id.prompt_btn_write_label, style.onPrimaryColor)

        val journalIntent = SonderDeepLink.buildPendingIntent(
            context,
            SonderShortcutAction.NEW_JOURNAL,
            requestCodeFor(appWidgetId, 3)
        )
        views.setOnClickPendingIntent(R.id.widget_root, journalIntent)
        views.setOnClickPendingIntent(R.id.prompt_btn_write, journalIntent)
        return views
    }

    private fun buildMicroAction(
        context: Context,
        appWidgetId: Int,
        config: WidgetInstanceConfig,
        style: WidgetResolvedStyle,
        bgBitmap: android.graphics.Bitmap,
        showLabel: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_micro_action)
        views.setImageViewBitmap(R.id.widget_bg, bgBitmap)

        val action = config.microAction
        views.setImageViewResource(R.id.micro_icon, iconResForAction(action))
        val iconTint = if (style.uiStyle.isGlassStyle) style.primaryColor else style.onPrimaryContainerColor
        views.setInt(R.id.micro_icon, "setColorFilter", iconTint)

        views.setTextViewText(R.id.micro_label, action.shortLabel)
        views.setTextColor(R.id.micro_label, style.onSurfaceColor)
        views.setViewVisibility(R.id.micro_label, if (showLabel) View.VISIBLE else View.GONE)

        views.setContentDescription(R.id.widget_root, action.label)
        views.setOnClickPendingIntent(
            R.id.widget_root,
            SonderDeepLink.buildPendingIntent(context, action, requestCodeFor(appWidgetId, 5))
        )
        return views
    }
}

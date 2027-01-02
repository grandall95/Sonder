package com.example.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BaseSonderWidgetProvider(
    private val kind: SonderWidgetKind
) : AppWidgetProvider() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        scope.launch {
            try {
                appWidgetIds.forEach { id ->
                    runCatching { SonderWidgetUpdater.refreshWidget(appContext, id, kind) }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        scope.launch {
            try {
                runCatching { SonderWidgetUpdater.refreshWidget(appContext, appWidgetId, kind) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetConfigStore.deleteAll(context, appWidgetIds)
    }
}

class DailyHubWidgetProvider : BaseSonderWidgetProvider(SonderWidgetKind.DAILY_HUB)

class QuickActionsWidgetProvider : BaseSonderWidgetProvider(SonderWidgetKind.QUICK_ACTIONS)

class MoodPulseWidgetProvider : BaseSonderWidgetProvider(SonderWidgetKind.MOOD_PULSE)

class ReflectionPromptWidgetProvider : BaseSonderWidgetProvider(SonderWidgetKind.REFLECTION_PROMPT)

class MicroActionWidgetProvider : BaseSonderWidgetProvider(SonderWidgetKind.MICRO_ACTION)

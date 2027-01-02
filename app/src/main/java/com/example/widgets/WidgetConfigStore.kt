package com.example.widgets

import android.content.Context
import com.example.navigation.SonderShortcutAction
import org.json.JSONObject

/**
 * Lightweight SharedPreferences persistence for per-widget appearance, opacity, privacy,
 * and micro-action configuration keyed by Android `appWidgetId`.
 */
object WidgetConfigStore {
    private const val PREFS_NAME = "sonder_widget_configs"
    private const val KEY_PREFIX = "widget_cfg_"

    fun encode(config: WidgetInstanceConfig): String {
        val safe = config.clamped()
        return JSONObject().apply {
            put("themeMode", safe.themeMode.name)
            put("uiStyle", safe.uiStyle.name)
            put("palette", safe.palette.name)
            put("holiday", safe.holiday.name)
            when (safe.amoledOverride) {
                true -> put("amoledOverride", "true")
                false -> put("amoledOverride", "false")
                null -> put("amoledOverride", "follow")
            }
            put("surfaceOpacity", safe.surfaceOpacity.toDouble())
            put("privacyMode", safe.privacyMode.name)
            put("microAction", safe.microAction.actionKey)
        }.toString()
    }

    fun decode(raw: String?): WidgetInstanceConfig {
        if (raw.isNullOrBlank()) return WidgetInstanceConfig()
        return runCatching {
            val json = JSONObject(raw)
            val amoled = when (json.optString("amoledOverride", "follow")) {
                "true" -> true
                "false" -> false
                else -> null
            }
            WidgetInstanceConfig(
                themeMode = WidgetThemeModeOverride.fromName(json.optString("themeMode")),
                uiStyle = WidgetUiStyleOverride.fromName(json.optString("uiStyle")),
                palette = WidgetPaletteOverride.fromName(json.optString("palette")),
                holiday = WidgetHolidayOverride.fromName(json.optString("holiday")),
                amoledOverride = amoled,
                surfaceOpacity = json.optDouble(
                    "surfaceOpacity",
                    WidgetInstanceConfig.DEFAULT_SURFACE_OPACITY.toDouble()
                ).toFloat(),
                privacyMode = WidgetPrivacyMode.fromName(json.optString("privacyMode")),
                microAction = SonderShortcutAction.fromKey(json.optString("microAction"))
                    ?: SonderShortcutAction.TEMP_CHECK
            ).clamped()
        }.getOrDefault(WidgetInstanceConfig())
    }

    fun save(context: Context, appWidgetId: Int, config: WidgetInstanceConfig) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFIX + appWidgetId, encode(config))
            .apply()
    }

    fun load(context: Context, appWidgetId: Int): WidgetInstanceConfig {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PREFIX + appWidgetId, null)
        return decode(raw)
    }

    fun delete(context: Context, appWidgetId: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PREFIX + appWidgetId)
            .apply()
    }

    fun deleteAll(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
        appWidgetIds.forEach { id -> editor.remove(KEY_PREFIX + id) }
        editor.apply()
    }
}

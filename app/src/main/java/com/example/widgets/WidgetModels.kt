package com.example.widgets

import androidx.annotation.ColorInt
import com.example.data.model.AppUiStyle
import com.example.data.model.HolidayThemeId
import com.example.navigation.SonderShortcutAction

enum class SonderWidgetKind(
    val id: String,
    val displayName: String,
    val defaultSizeLabel: String,
    val description: String
) {
    DAILY_HUB(
        id = "daily_hub",
        displayName = "Daily Check-In Hub",
        defaultSizeLabel = "4×2",
        description = "Today's mood summary, check-in count, and quick buttons for check-ins, journal, and insights."
    ),
    QUICK_ACTIONS(
        id = "quick_actions",
        displayName = "Quick Actions Strip",
        defaultSizeLabel = "4×1 / 2×2",
        description = "Adaptive pill shortcuts for Today, Temperature Check, End-of-Day, Journal, and Insights."
    ),
    MOOD_PULSE(
        id = "mood_pulse",
        displayName = "Weekly Mood Pulse",
        defaultSizeLabel = "4×2",
        description = "7-day mood dots and trend sparkline with one-tap access to Insights."
    ),
    REFLECTION_PROMPT(
        id = "reflection_prompt",
        displayName = "Today's Reflection Prompt",
        defaultSizeLabel = "4×2 / 3×2",
        description = "A calm daily prompt matched to your mood (or date-based when privacy-hidden) to launch journaling."
    ),
    MICRO_ACTION(
        id = "micro_action",
        displayName = "Single-Action Micro Tile",
        defaultSizeLabel = "1×1 / 2×1",
        description = "Compact dedicated launcher for whichever action you pick in widget settings."
    );

    companion object {
        fun fromId(raw: String?): SonderWidgetKind =
            entries.firstOrNull { it.id == raw } ?: DAILY_HUB
    }
}

enum class WidgetThemeModeOverride(val label: String) {
    FOLLOW_APP("Follow App"),
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): WidgetThemeModeOverride =
            entries.firstOrNull { it.name == raw } ?: FOLLOW_APP
    }
}

enum class WidgetUiStyleOverride(val label: String) {
    FOLLOW_APP("Follow App"),
    MATERIAL_3("Material 3"),
    ONE_UI("OneUI"),
    FROSTED_GLASS("Frosted Glass"),
    LIQUID_GLASS("Liquid Glass");

    companion object {
        fun fromName(raw: String?): WidgetUiStyleOverride =
            entries.firstOrNull { it.name == raw } ?: FOLLOW_APP
    }
}

enum class WidgetPaletteOverride(val label: String) {
    FOLLOW_APP("Follow App"),
    DYNAMIC_WALLPAPER("Wallpaper Dynamic"),
    SAGE_CALM("Sage Calm"),
    WARM_TERRACOTTA("Warm Terracotta"),
    OCEAN_SLATE("Ocean Slate"),
    LAVENDER_DUSK("Lavender Dusk"),
    AMBER_SAND("Amber Sand");

    companion object {
        fun fromName(raw: String?): WidgetPaletteOverride =
            entries.firstOrNull { it.name == raw } ?: FOLLOW_APP
    }
}

enum class WidgetHolidayOverride(val label: String, val holidayId: HolidayThemeId?) {
    FOLLOW_APP("Follow App", null),
    OFF("Off", null),
    NEW_YEARS("New Year's", HolidayThemeId.NEW_YEARS),
    VALENTINES("Valentine's Day", HolidayThemeId.VALENTINES),
    ST_PATRICKS("St. Patrick's Day", HolidayThemeId.ST_PATRICKS),
    EASTER("Easter", HolidayThemeId.EASTER),
    FOURTH_OF_JULY("4th of July", HolidayThemeId.FOURTH_OF_JULY),
    HALLOWEEN("Halloween", HolidayThemeId.HALLOWEEN),
    THANKSGIVING("Thanksgiving", HolidayThemeId.THANKSGIVING),
    CHRISTMAS("Christmas", HolidayThemeId.CHRISTMAS);

    companion object {
        fun fromName(raw: String?): WidgetHolidayOverride =
            entries.firstOrNull { it.name == raw } ?: FOLLOW_APP
    }
}

enum class WidgetPrivacyMode(val label: String, val subtitle: String) {
    FOLLOW_APP_LOCK(
        "Follow App Lock",
        "Hide mood details automatically when App Lock is enabled"
    ),
    ALWAYS_HIDE(
        "Always Hide Details",
        "Keep this widget privacy-safe with no mood levels or counts"
    ),
    ALWAYS_SHOW(
        "Always Show Details",
        "Display today's mood and 7-day trend even if App Lock is on"
    );

    companion object {
        fun fromName(raw: String?): WidgetPrivacyMode =
            entries.firstOrNull { it.name == raw } ?: FOLLOW_APP_LOCK
    }
}

data class WidgetInstanceConfig(
    val themeMode: WidgetThemeModeOverride = WidgetThemeModeOverride.FOLLOW_APP,
    val uiStyle: WidgetUiStyleOverride = WidgetUiStyleOverride.FOLLOW_APP,
    val palette: WidgetPaletteOverride = WidgetPaletteOverride.FOLLOW_APP,
    val holiday: WidgetHolidayOverride = WidgetHolidayOverride.FOLLOW_APP,
    val amoledOverride: Boolean? = null,
    val surfaceOpacity: Float = DEFAULT_SURFACE_OPACITY,
    val privacyMode: WidgetPrivacyMode = WidgetPrivacyMode.FOLLOW_APP_LOCK,
    val microAction: SonderShortcutAction = SonderShortcutAction.TEMP_CHECK
) {
    fun clamped(): WidgetInstanceConfig = copy(
        surfaceOpacity = surfaceOpacity.coerceIn(MIN_SURFACE_OPACITY, MAX_SURFACE_OPACITY)
    )

    companion object {
        const val MIN_SURFACE_OPACITY = 0.25f
        const val MAX_SURFACE_OPACITY = 1.0f
        const val DEFAULT_SURFACE_OPACITY = 0.90f
    }
}

data class WidgetResolvedStyle(
    val uiStyle: AppUiStyle,
    val isDark: Boolean,
    val trueBlack: Boolean,
    val surfaceOpacity: Float,
    val cornerRadiusDp: Float,
    @ColorInt val backgroundColor: Int,
    @ColorInt val surfaceColor: Int,
    @ColorInt val surfaceVariantColor: Int,
    @ColorInt val primaryColor: Int,
    @ColorInt val onPrimaryColor: Int,
    @ColorInt val primaryContainerColor: Int,
    @ColorInt val onPrimaryContainerColor: Int,
    @ColorInt val secondaryColor: Int,
    @ColorInt val tertiaryColor: Int,
    @ColorInt val onSurfaceColor: Int,
    @ColorInt val onSurfaceVariantColor: Int,
    @ColorInt val outlineVariantColor: Int,
    val holidayBadgeLabel: String? = null
)

data class DayMoodPoint(
    val dateKey: String,
    val dayLetter: String,
    val moodLevel: Int?,
    val checkInCount: Int
)

data class WidgetSnapshot(
    val todayKey: String,
    val dateLabel: String,
    val greeting: String,
    val userName: String,
    val todayCheckInCount: Int,
    val latestTodayMoodLevel: Int?,
    val latestTodayTemp: Int?,
    val hasEndOfDayToday: Boolean,
    val journalCountToday: Int,
    val last7Days: List<DayMoodPoint>,
    val dailyPromptText: String,
    val dailyPromptCategory: String,
    val activeHoliday: HolidayThemeId?,
    val hidePersonalData: Boolean
)

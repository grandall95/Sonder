package com.example.widgets

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUiStyle
import com.example.data.model.ColorPaletteTheme
import com.example.data.model.HolidayThemeId
import com.example.data.model.UserPreferences
import com.example.ui.theme.HolidayThemeResolver
import com.example.ui.theme.colorSchemeFor
import com.example.ui.theme.colorSchemeForHoliday
import com.example.ui.theme.oneUiCardContainerColor
import com.example.ui.theme.toTrueBlackAmoled
import java.time.LocalDate

/**
 * Pure, unit-testable resolver that combines app-wide [UserPreferences] with optional per-widget
 * overrides to produce concrete colors, corner radius, UI style, and privacy decisions.
 */
object WidgetThemeResolver {

    fun shouldHidePersonalData(
        prefs: UserPreferences,
        config: WidgetInstanceConfig
    ): Boolean = when (config.privacyMode) {
        WidgetPrivacyMode.FOLLOW_APP_LOCK -> prefs.isAppLockEnabled
        WidgetPrivacyMode.ALWAYS_HIDE -> true
        WidgetPrivacyMode.ALWAYS_SHOW -> false
    }

    fun resolveEffectiveUiStyle(
        prefs: UserPreferences,
        config: WidgetInstanceConfig,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): AppUiStyle = when (config.uiStyle) {
        WidgetUiStyleOverride.FOLLOW_APP -> prefs.uiStyle.resolveSupported(sdkInt)
        WidgetUiStyleOverride.MATERIAL_3 -> AppUiStyle.MATERIAL_3
        WidgetUiStyleOverride.ONE_UI -> AppUiStyle.ONE_UI
        // Static bitmap glass artwork renders cleanly on every supported API (26+).
        WidgetUiStyleOverride.FROSTED_GLASS -> AppUiStyle.FROSTED_GLASS
        WidgetUiStyleOverride.LIQUID_GLASS -> AppUiStyle.LIQUID_GLASS
    }

    fun resolveIsDark(
        prefs: UserPreferences,
        config: WidgetInstanceConfig,
        systemDark: Boolean
    ): Boolean = when (config.themeMode) {
        WidgetThemeModeOverride.FOLLOW_APP -> when (prefs.themeMode) {
            AppThemeMode.SYSTEM -> systemDark
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
        WidgetThemeModeOverride.SYSTEM -> systemDark
        WidgetThemeModeOverride.LIGHT -> false
        WidgetThemeModeOverride.DARK -> true
    }

    fun resolveHoliday(
        prefs: UserPreferences,
        config: WidgetInstanceConfig,
        today: LocalDate = LocalDate.now()
    ): HolidayThemeId? = when (config.holiday) {
        WidgetHolidayOverride.FOLLOW_APP -> HolidayThemeResolver.resolveEffectiveHoliday(
            autoEnabled = prefs.holidayThemesAutoEnabled,
            override = prefs.holidayThemeOverride,
            today = today
        )
        WidgetHolidayOverride.OFF -> null
        else -> config.holiday.holidayId
    }

    fun resolvePalette(
        prefs: UserPreferences,
        config: WidgetInstanceConfig
    ): ColorPaletteTheme = when (config.palette) {
        WidgetPaletteOverride.FOLLOW_APP -> prefs.colorPalette
        WidgetPaletteOverride.DYNAMIC_WALLPAPER -> ColorPaletteTheme.DYNAMIC_WALLPAPER
        WidgetPaletteOverride.SAGE_CALM -> ColorPaletteTheme.SAGE_CALM
        WidgetPaletteOverride.WARM_TERRACOTTA -> ColorPaletteTheme.WARM_TERRACOTTA
        WidgetPaletteOverride.OCEAN_SLATE -> ColorPaletteTheme.OCEAN_SLATE
        WidgetPaletteOverride.LAVENDER_DUSK -> ColorPaletteTheme.LAVENDER_DUSK
        WidgetPaletteOverride.AMBER_SAND -> ColorPaletteTheme.AMBER_SAND
    }

    fun resolveStyle(
        prefs: UserPreferences,
        config: WidgetInstanceConfig,
        systemDark: Boolean,
        context: Context? = null,
        sdkInt: Int = Build.VERSION.SDK_INT,
        today: LocalDate = LocalDate.now()
    ): WidgetResolvedStyle {
        val safeConfig = config.clamped()
        val isDark = resolveIsDark(prefs, safeConfig, systemDark)
        val trueBlack = isDark && (safeConfig.amoledOverride ?: prefs.amoledTrueBlackEnabled)
        val uiStyle = resolveEffectiveUiStyle(prefs, safeConfig, sdkInt)
        val holiday = resolveHoliday(prefs, safeConfig, today)
        val palette = resolvePalette(prefs, safeConfig)

        val baseScheme = when {
            holiday != null -> colorSchemeForHoliday(holiday, isDark)
            palette == ColorPaletteTheme.DYNAMIC_WALLPAPER &&
                sdkInt >= Build.VERSION_CODES.S &&
                context != null -> {
                runCatching {
                    if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                }.getOrElse { colorSchemeFor(palette, isDark) }
            }
            else -> colorSchemeFor(palette, isDark)
        }

        val finalScheme = if (trueBlack) baseScheme.toTrueBlackAmoled() else baseScheme

        val surfaceColor = when (uiStyle) {
            AppUiStyle.ONE_UI -> oneUiCardContainerColor(
                scheme = finalScheme,
                isDark = isDark,
                trueBlack = trueBlack,
                accented = false
            )
            AppUiStyle.MATERIAL_3 -> if (isDark) finalScheme.surfaceContainerLow else finalScheme.surfaceContainerLowest
            AppUiStyle.FROSTED_GLASS -> if (isDark) finalScheme.surfaceContainerHigh else finalScheme.surfaceContainerLowest
            AppUiStyle.LIQUID_GLASS -> if (isDark) finalScheme.surfaceContainer else finalScheme.surfaceContainerLowest
        }

        val cornerRadiusDp = when (uiStyle) {
            AppUiStyle.MATERIAL_3 -> 22f
            AppUiStyle.ONE_UI -> 28f
            AppUiStyle.FROSTED_GLASS -> 24f
            AppUiStyle.LIQUID_GLASS -> 28f
        }

        val effectiveOpacity = when (uiStyle) {
            // OneUI stays fully opaque tonal surface unless user explicitly overrides via slider below 1f
            AppUiStyle.ONE_UI -> if (safeConfig.surfaceOpacity == WidgetInstanceConfig.DEFAULT_SURFACE_OPACITY) 1.0f else safeConfig.surfaceOpacity
            AppUiStyle.MATERIAL_3 -> if (safeConfig.surfaceOpacity == WidgetInstanceConfig.DEFAULT_SURFACE_OPACITY) 0.96f else safeConfig.surfaceOpacity
            AppUiStyle.FROSTED_GLASS -> if (safeConfig.surfaceOpacity == WidgetInstanceConfig.DEFAULT_SURFACE_OPACITY) 0.80f else safeConfig.surfaceOpacity
            AppUiStyle.LIQUID_GLASS -> if (safeConfig.surfaceOpacity == WidgetInstanceConfig.DEFAULT_SURFACE_OPACITY) 0.68f else safeConfig.surfaceOpacity
        }.coerceIn(WidgetInstanceConfig.MIN_SURFACE_OPACITY, WidgetInstanceConfig.MAX_SURFACE_OPACITY)

        return WidgetResolvedStyle(
            uiStyle = uiStyle,
            isDark = isDark,
            trueBlack = trueBlack,
            surfaceOpacity = effectiveOpacity,
            cornerRadiusDp = cornerRadiusDp,
            backgroundColor = finalScheme.background.toArgb(),
            surfaceColor = surfaceColor.toArgb(),
            surfaceVariantColor = finalScheme.surfaceContainerHigh.toArgb(),
            primaryColor = finalScheme.primary.toArgb(),
            onPrimaryColor = finalScheme.onPrimary.toArgb(),
            primaryContainerColor = finalScheme.primaryContainer.toArgb(),
            onPrimaryContainerColor = finalScheme.onPrimaryContainer.toArgb(),
            secondaryColor = finalScheme.secondary.toArgb(),
            tertiaryColor = finalScheme.tertiary.toArgb(),
            onSurfaceColor = finalScheme.onSurface.toArgb(),
            onSurfaceVariantColor = finalScheme.onSurfaceVariant.toArgb(),
            outlineVariantColor = finalScheme.outlineVariant.toArgb(),
            holidayBadgeLabel = holiday?.shortGreeting
        )
    }
}

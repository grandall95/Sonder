package com.example.ui.theme

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUiStyle
import com.example.data.model.ColorPaletteTheme
import com.example.data.model.GlassStyleConfig
import com.example.data.model.HolidayThemeId
import com.example.data.security.findActivity
import java.time.LocalDate

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsTrueBlackAmoled = staticCompositionLocalOf { false }
val LocalActiveHolidayTheme = staticCompositionLocalOf<HolidayThemeId?> { null }

val SonderShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SonderTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    palette: ColorPaletteTheme = ColorPaletteTheme.SAGE_CALM,
    uiStyle: AppUiStyle = AppUiStyle.MATERIAL_3,
    glassStyleConfig: GlassStyleConfig = GlassStyleConfig(),
    holidayThemesAutoEnabled: Boolean = true,
    holidayThemeOverride: HolidayThemeId? = null,
    amoledTrueBlackEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val powerSave = rememberIsPowerSaveMode()
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity() as? ComponentActivity ?: return@SideEffect
            val barStyle = if (useDark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            }
            activity.enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                activity.window.isNavigationBarContrastEnforced = false
                activity.window.isStatusBarContrastEnforced = false
            }
        }
    }

    val effectiveHoliday = remember(holidayThemesAutoEnabled, holidayThemeOverride) {
        HolidayThemeResolver.resolveEffectiveHoliday(
            autoEnabled = holidayThemesAutoEnabled,
            override = holidayThemeOverride,
            today = LocalDate.now()
        )
    }

    val baseScheme = when {
        effectiveHoliday != null -> colorSchemeForHoliday(effectiveHoliday, useDark)
        palette == ColorPaletteTheme.DYNAMIC_WALLPAPER &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> colorSchemeFor(palette, useDark)
    }

    val effectiveUiStyle = remember(uiStyle) { uiStyle.resolveSupported(Build.VERSION.SDK_INT) }
    val useTrueBlack = useDark && amoledTrueBlackEnabled
    val finalScheme = if (useTrueBlack) baseScheme.toTrueBlackAmoled() else baseScheme
    val metrics = remember(effectiveUiStyle) { metricsForUiStyle(effectiveUiStyle) }
    val shapes = remember(effectiveUiStyle) { shapesForUiStyle(effectiveUiStyle) }
    val safeGlassConfig = remember(glassStyleConfig) { glassStyleConfig.clamped() }

    CompositionLocalProvider(
        LocalIsDarkTheme provides useDark,
        LocalIsTrueBlackAmoled provides useTrueBlack,
        LocalActiveHolidayTheme provides effectiveHoliday,
        LocalAppUiStyle provides effectiveUiStyle,
        LocalGlassStyleConfig provides safeGlassConfig,
        LocalUiStyleMetrics provides metrics,
        LocalIsPowerSaveMode provides powerSave
    ) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = Typography,
            shapes = shapes
        ) {
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides finalScheme.onBackground,
                content = content
            )
        }
    }
}

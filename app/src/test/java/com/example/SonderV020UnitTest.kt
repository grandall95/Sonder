package com.example

import android.content.Intent
import com.example.data.model.AppLockMethod
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUiStyle
import com.example.data.model.ColorPaletteTheme
import com.example.data.model.HolidayThemeId
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.UserPreferences
import com.example.data.reminder.ReminderScheduler
import com.example.navigation.SonderDeepLink
import com.example.navigation.SonderShortcutAction
import com.example.widgets.WidgetConfigStore
import com.example.widgets.WidgetHolidayOverride
import com.example.widgets.WidgetInstanceConfig
import com.example.widgets.WidgetPaletteOverride
import com.example.widgets.WidgetPrivacyMode
import com.example.widgets.WidgetThemeModeOverride
import com.example.widgets.WidgetThemeResolver
import com.example.widgets.WidgetUiStyleOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SonderV020UnitTest {

    @Test
    fun releaseNotesV020AreFirstAndPlayNotesWithinLimit() {
        val latest = ReleaseNotesRegistry.allVersions.first()
        assertEquals("0.2.0", latest.versionName)
        assertEquals(22, latest.versionCode)
        assertTrue(latest.summary.isNotBlank())
        assertTrue(latest.sections.size >= 2)
        val playNotes = ReleaseNotesRegistry.GOOGLE_PLAY_V020_BETA_NOTES
        assertTrue(playNotes.contains("0.2.0"))
        assertTrue(playNotes.contains("22"))
        assertTrue(
            "Google Play v0.2.0 notes must be <= 500 chars, was ${playNotes.length}",
            playNotes.length <= 500
        )
    }

    @Test
    fun deepLinkParsesAllShortcutActionsAndLegacyReminders() {
        SonderShortcutAction.entries.forEach { action ->
            val intent = Intent(SonderDeepLink.ACTION_OPEN_DESTINATION).apply {
                putExtra(SonderDeepLink.EXTRA_SHORTCUT_ACTION, action.actionKey)
            }
            assertEquals(action, SonderDeepLink.parseIntent(intent))
        }

        val tempReminder = Intent().apply {
            putExtra(ReminderScheduler.EXTRA_TYPE, ReminderScheduler.TYPE_TEMP_CHECK)
        }
        assertEquals(SonderShortcutAction.TEMP_CHECK, SonderDeepLink.parseIntent(tempReminder))

        val eveningReminder = Intent().apply {
            putExtra(ReminderScheduler.EXTRA_TYPE, ReminderScheduler.TYPE_EVENING_CHECK)
        }
        assertEquals(SonderShortcutAction.END_OF_DAY, SonderDeepLink.parseIntent(eveningReminder))

        val emptyIntent = Intent()
        assertNull(SonderDeepLink.parseIntent(emptyIntent))
    }

    @Test
    fun widgetConfigStoreRoundTripsAllFields() {
        val original = WidgetInstanceConfig(
            themeMode = WidgetThemeModeOverride.DARK,
            uiStyle = WidgetUiStyleOverride.LIQUID_GLASS,
            palette = WidgetPaletteOverride.OCEAN_SLATE,
            holiday = WidgetHolidayOverride.CHRISTMAS,
            amoledOverride = true,
            surfaceOpacity = 0.62f,
            privacyMode = WidgetPrivacyMode.ALWAYS_HIDE,
            microAction = SonderShortcutAction.NEW_JOURNAL
        )
        val encoded = WidgetConfigStore.encode(original)
        val decoded = WidgetConfigStore.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun widgetConfigStoreClampsOpacityAndHandlesBlank() {
        assertEquals(WidgetInstanceConfig(), WidgetConfigStore.decode(null))
        assertEquals(WidgetInstanceConfig(), WidgetConfigStore.decode(""))
        val clamped = WidgetInstanceConfig(surfaceOpacity = 0.05f).clamped()
        assertEquals(WidgetInstanceConfig.MIN_SURFACE_OPACITY, clamped.surfaceOpacity, 0.0001f)
        val clampedHigh = WidgetInstanceConfig(surfaceOpacity = 2.0f).clamped()
        assertEquals(WidgetInstanceConfig.MAX_SURFACE_OPACITY, clampedHigh.surfaceOpacity, 0.0001f)
    }

    @Test
    fun widgetPrivacyHonorsAppLockAndOverrides() {
        val unlockedPrefs = UserPreferences(appLockMethod = AppLockMethod.NONE)
        val lockedPrefs = UserPreferences(appLockMethod = AppLockMethod.APP_PIN)

        val follow = WidgetInstanceConfig(privacyMode = WidgetPrivacyMode.FOLLOW_APP_LOCK)
        assertFalse(WidgetThemeResolver.shouldHidePersonalData(unlockedPrefs, follow))
        assertTrue(WidgetThemeResolver.shouldHidePersonalData(lockedPrefs, follow))

        val alwaysHide = WidgetInstanceConfig(privacyMode = WidgetPrivacyMode.ALWAYS_HIDE)
        assertTrue(WidgetThemeResolver.shouldHidePersonalData(unlockedPrefs, alwaysHide))
        assertTrue(WidgetThemeResolver.shouldHidePersonalData(lockedPrefs, alwaysHide))

        val alwaysShow = WidgetInstanceConfig(privacyMode = WidgetPrivacyMode.ALWAYS_SHOW)
        assertFalse(WidgetThemeResolver.shouldHidePersonalData(unlockedPrefs, alwaysShow))
        assertFalse(WidgetThemeResolver.shouldHidePersonalData(lockedPrefs, alwaysShow))
    }

    @Test
    fun widgetThemeResolverFollowsAppAndOverridesProperly() {
        val prefs = UserPreferences(
            themeMode = AppThemeMode.DARK,
            colorPalette = ColorPaletteTheme.WARM_TERRACOTTA,
            uiStyle = AppUiStyle.ONE_UI,
            amoledTrueBlackEnabled = true,
            holidayThemesAutoEnabled = false
        )
        val nonHolidayDate = LocalDate.of(2027, 6, 10)

        val followed = WidgetThemeResolver.resolveStyle(
            prefs = prefs,
            config = WidgetInstanceConfig(),
            systemDark = false,
            today = nonHolidayDate
        )
        assertTrue(followed.isDark)
        assertTrue(followed.trueBlack)
        assertEquals(AppUiStyle.ONE_UI, followed.uiStyle)
        assertEquals(null, followed.holidayBadgeLabel)

        val overridden = WidgetThemeResolver.resolveStyle(
            prefs = prefs,
            config = WidgetInstanceConfig(
                themeMode = WidgetThemeModeOverride.LIGHT,
                uiStyle = WidgetUiStyleOverride.LIQUID_GLASS,
                palette = WidgetPaletteOverride.LAVENDER_DUSK,
                holiday = WidgetHolidayOverride.VALENTINES,
                amoledOverride = false,
                surfaceOpacity = 0.55f
            ),
            systemDark = true,
            today = nonHolidayDate
        )
        assertFalse(overridden.isDark)
        assertFalse(overridden.trueBlack)
        assertEquals(AppUiStyle.LIQUID_GLASS, overridden.uiStyle)
        assertEquals(HolidayThemeId.VALENTINES.shortGreeting, overridden.holidayBadgeLabel)
        assertEquals(0.55f, overridden.surfaceOpacity, 0.0001f)
    }

    @Test
    fun widgetUiStyleAllowsStaticGlassArtworkOnOlderApisWhenExplicitlyOverridden() {
        val prefs = UserPreferences(uiStyle = AppUiStyle.MATERIAL_3)
        val resolved = WidgetThemeResolver.resolveEffectiveUiStyle(
            prefs = prefs,
            config = WidgetInstanceConfig(uiStyle = WidgetUiStyleOverride.FROSTED_GLASS),
            sdkInt = 28
        )
        assertEquals(AppUiStyle.FROSTED_GLASS, resolved)
    }
}

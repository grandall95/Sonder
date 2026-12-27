package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.HolidayThemeId
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

/**
 * Resolves the active seasonal Holiday Theme from the calendar date, including dynamic
 * movable holidays (Easter via Meeus/Jones/Butcher algorithm, US Thanksgiving as the
 * 4th Thursday of November).
 */
object HolidayThemeResolver {

    fun activeHoliday(date: LocalDate = LocalDate.now()): HolidayThemeId? {
        val year = date.year

        // 1. New Year's (Dec 30 – Jan 3)
        if ((date.month == Month.DECEMBER && date.dayOfMonth >= 30) ||
            (date.month == Month.JANUARY && date.dayOfMonth <= 3)
        ) {
            return HolidayThemeId.NEW_YEARS
        }

        // 2. Valentine's Day (Feb 7 – Feb 15)
        if (date.month == Month.FEBRUARY && date.dayOfMonth in 7..15) {
            return HolidayThemeId.VALENTINES
        }

        // 3. St. Patrick's Day (Mar 12 – Mar 18)
        if (date.month == Month.MARCH && date.dayOfMonth in 12..18) {
            return HolidayThemeId.ST_PATRICKS
        }

        // 4. Easter (Palm Sunday -7d through Easter Monday +1d)
        val easter = computeEasterSunday(year)
        if (!date.isBefore(easter.minusDays(7)) && !date.isAfter(easter.plusDays(1))) {
            return HolidayThemeId.EASTER
        }

        // 5. 4th of July (Jun 29 – Jul 5)
        if ((date.month == Month.JUNE && date.dayOfMonth >= 29) ||
            (date.month == Month.JULY && date.dayOfMonth <= 5)
        ) {
            return HolidayThemeId.FOURTH_OF_JULY
        }

        // 6. Halloween (Oct 20 – Nov 1)
        if ((date.month == Month.OCTOBER && date.dayOfMonth >= 20) ||
            (date.month == Month.NOVEMBER && date.dayOfMonth == 1)
        ) {
            return HolidayThemeId.HALLOWEEN
        }

        // 7. Thanksgiving (4th Thursday of November: -7d through +1d)
        val thanksgiving = computeUsThanksgiving(year)
        if (!date.isBefore(thanksgiving.minusDays(7)) && !date.isAfter(thanksgiving.plusDays(1))) {
            return HolidayThemeId.THANKSGIVING
        }

        // 8. Christmas (Dec 1 – Dec 26)
        if (date.month == Month.DECEMBER && date.dayOfMonth in 1..26) {
            return HolidayThemeId.CHRISTMAS
        }

        return null
    }

    /**
     * Resolves the effective holiday theme honoring user override and auto-apply toggle.
     */
    fun resolveEffectiveHoliday(
        autoEnabled: Boolean,
        override: HolidayThemeId?,
        today: LocalDate = LocalDate.now()
    ): HolidayThemeId? = override ?: if (autoEnabled) activeHoliday(today) else null

    /**
     * Meeus/Jones/Butcher Gregorian Easter Sunday algorithm.
     */
    fun computeEasterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /**
     * Computes US Thanksgiving Day (4th Thursday of November).
     */
    fun computeUsThanksgiving(year: Int): LocalDate {
        val firstOfNov = LocalDate.of(year, Month.NOVEMBER, 1)
        return firstOfNov.with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY))
    }
}

// 1. New Year's — Midnight Indigo & Champagne Gold
private val NewYearsLight = lightColorScheme(
    primary = Color(0xFF394A78),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDAE2F7),
    onPrimaryContainer = Color(0xFF101C3B),
    secondary = Color(0xFF8E7232),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E8C3),
    onSecondaryContainer = Color(0xFF2D2106),
    tertiary = Color(0xFF5A6582),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE1E6F3),
    onTertiaryContainer = Color(0xFF182034),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF1B1E28),
    surface = Color(0xFFF6F7FB),
    onSurface = Color(0xFF1B1E28),
    surfaceVariant = Color(0xFFE6E9F2),
    onSurfaceVariant = Color(0xFF4D5366),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF1F8),
    surfaceContainer = Color(0xFFE8EBF3),
    surfaceContainerHigh = Color(0xFFE0E4EE),
    outline = Color(0xFF7B8196),
    outlineVariant = Color(0xFFCFD4E2)
)

private val NewYearsDark = darkColorScheme(
    primary = Color(0xFFB3C5F4),
    onPrimary = Color(0xFF182850),
    primaryContainer = Color(0xFF2B3A63),
    onPrimaryContainer = Color(0xFFDAE2F7),
    secondary = Color(0xFFE4C883),
    onSecondary = Color(0xFF3E2E08),
    secondaryContainer = Color(0xFF5A4517),
    onSecondaryContainer = Color(0xFFF6E8C3),
    tertiary = Color(0xFFC3CBE2),
    onTertiary = Color(0xFF242D44),
    tertiaryContainer = Color(0xFF3A445E),
    onTertiaryContainer = Color(0xFFE1E6F3),
    background = Color(0xFF10131C),
    onBackground = Color(0xFFE7E9F2),
    surface = Color(0xFF10131C),
    onSurface = Color(0xFFE7E9F2),
    surfaceVariant = Color(0xFF1E2230),
    onSurfaceVariant = Color(0xFFB3B9CC),
    surfaceContainerLowest = Color(0xFF0C0E15),
    surfaceContainerLow = Color(0xFF161A25),
    surfaceContainer = Color(0xFF1C212E),
    surfaceContainerHigh = Color(0xFF252B3B),
    outline = Color(0xFF7A8094),
    outlineVariant = Color(0xFF31374A)
)

// 2. Valentine's Day — Soft Rose & Blush
private val ValentinesLight = lightColorScheme(
    primary = Color(0xFFA64A67),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFCDDE6),
    onPrimaryContainer = Color(0xFF3B101F),
    secondary = Color(0xFF8C5C58),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7E0DD),
    onSecondaryContainer = Color(0xFF341A18),
    tertiary = Color(0xFF6B5A78),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECE0F5),
    onTertiaryContainer = Color(0xFF241630),
    background = Color(0xFFFCF6F8),
    onBackground = Color(0xFF261C20),
    surface = Color(0xFFFCF6F8),
    onSurface = Color(0xFF261C20),
    surfaceVariant = Color(0xFFF3E7EB),
    onSurfaceVariant = Color(0xFF614E55),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8EFF2),
    surfaceContainer = Color(0xFFF2E7EB),
    surfaceContainerHigh = Color(0xFFEBDFE4),
    outline = Color(0xFF947D85),
    outlineVariant = Color(0xFFE0D0D6)
)

private val ValentinesDark = darkColorScheme(
    primary = Color(0xFFF4B1C4),
    onPrimary = Color(0xFF4F1729),
    primaryContainer = Color(0xFF702D43),
    onPrimaryContainer = Color(0xFFFCDDE6),
    secondary = Color(0xFFE4B9B4),
    onSecondary = Color(0xFF42211E),
    secondaryContainer = Color(0xFF5D3632),
    onSecondaryContainer = Color(0xFFF7E0DD),
    tertiary = Color(0xFFCBBAD9),
    onTertiary = Color(0xFF31223E),
    tertiaryContainer = Color(0xFF483855),
    onTertiaryContainer = Color(0xFFECE0F5),
    background = Color(0xFF191215),
    onBackground = Color(0xFFF2E8EB),
    surface = Color(0xFF191215),
    onSurface = Color(0xFFF2E8EB),
    surfaceVariant = Color(0xFF2B2024),
    onSurfaceVariant = Color(0xFFC8B5BC),
    surfaceContainerLowest = Color(0xFF130D10),
    surfaceContainerLow = Color(0xFF20171B),
    surfaceContainer = Color(0xFF271D21),
    surfaceContainerHigh = Color(0xFF32262B),
    outline = Color(0xFF917A82),
    outlineVariant = Color(0xFF45333A)
)

// 3. St. Patrick's Day — Clover Emerald & Warm Gold
private val StPatricksLight = lightColorScheme(
    primary = Color(0xFF2D6E4E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFEAD9),
    onPrimaryContainer = Color(0xFF0A2B1B),
    secondary = Color(0xFF8A6F28),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5E7BF),
    onSecondaryContainer = Color(0xFF2C2004),
    tertiary = Color(0xFF3C6A64),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2EBE6),
    onTertiaryContainer = Color(0xFF0D2824),
    background = Color(0xFFF4F8F5),
    onBackground = Color(0xFF1A231E),
    surface = Color(0xFFF4F8F5),
    onSurface = Color(0xFF1A231E),
    surfaceVariant = Color(0xFFE4EDE7),
    onSurfaceVariant = Color(0xFF4B5950),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF3EF),
    surfaceContainer = Color(0xFFE6EEE9),
    surfaceContainerHigh = Color(0xFFDEE7E1),
    outline = Color(0xFF7B8B80),
    outlineVariant = Color(0xFFCCDBD1)
)

private val StPatricksDark = darkColorScheme(
    primary = Color(0xFF93D6B2),
    onPrimary = Color(0xFF0C3823),
    primaryContainer = Color(0xFF1E5138),
    onPrimaryContainer = Color(0xFFCFEAD9),
    secondary = Color(0xFFE2C779),
    onSecondary = Color(0xFF3A2B04),
    secondaryContainer = Color(0xFF554213),
    onSecondaryContainer = Color(0xFFF5E7BF),
    tertiary = Color(0xFF9AD0C8),
    onTertiary = Color(0xFF113530),
    tertiaryContainer = Color(0xFF264D48),
    onTertiaryContainer = Color(0xFFD2EBE6),
    background = Color(0xFF0F1712),
    onBackground = Color(0xFFE4EDE7),
    surface = Color(0xFF0F1712),
    onSurface = Color(0xFFE4EDE7),
    surfaceVariant = Color(0xFF1E2922),
    onSurfaceVariant = Color(0xFFAEBFB4),
    surfaceContainerLowest = Color(0xFF0B110D),
    surfaceContainerLow = Color(0xFF151E18),
    surfaceContainer = Color(0xFF1B261F),
    surfaceContainerHigh = Color(0xFF233028),
    outline = Color(0xFF77887D),
    outlineVariant = Color(0xFF2F3E34)
)

// 4. Easter — Pastel Lilac & Spring Meadow
private val EasterLight = lightColorScheme(
    primary = Color(0xFF7B6399),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEFE4FA),
    onPrimaryContainer = Color(0xFF27173D),
    secondary = Color(0xFF4F7A63),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9EFE3),
    onSecondaryContainer = Color(0xFF102A1C),
    tertiary = Color(0xFF9C7245),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFAE8D2),
    onTertiaryContainer = Color(0xFF33200B),
    background = Color(0xFFFAF8FC),
    onBackground = Color(0xFF211E26),
    surface = Color(0xFFFAF8FC),
    onSurface = Color(0xFF211E26),
    surfaceVariant = Color(0xFFEEEAF4),
    onSurfaceVariant = Color(0xFF565060),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F1F8),
    surfaceContainer = Color(0xFFEEE9F3),
    surfaceContainerHigh = Color(0xFFE6E0EE),
    outline = Color(0xFF857D91),
    outlineVariant = Color(0xFFD8D0E2)
)

private val EasterDark = darkColorScheme(
    primary = Color(0xFFD7C2F0),
    onPrimary = Color(0xFF382452),
    primaryContainer = Color(0xFF513C6B),
    onPrimaryContainer = Color(0xFFEFE4FA),
    secondary = Color(0xFFA7D4BC),
    onSecondary = Color(0xFF133624),
    secondaryContainer = Color(0xFF2C4E3C),
    onSecondaryContainer = Color(0xFFD9EFE3),
    tertiary = Color(0xFFEBC89E),
    onTertiary = Color(0xFF41280D),
    tertiaryContainer = Color(0xFF5E3F1E),
    onTertiaryContainer = Color(0xFFFAE8D2),
    background = Color(0xFF151319),
    onBackground = Color(0xFFEDE9F2),
    surface = Color(0xFF151319),
    onSurface = Color(0xFFEDE9F2),
    surfaceVariant = Color(0xFF25212C),
    onSurfaceVariant = Color(0xFFC1B9CC),
    surfaceContainerLowest = Color(0xFF100E14),
    surfaceContainerLow = Color(0xFF1C1922),
    surfaceContainer = Color(0xFF231F2A),
    surfaceContainerHigh = Color(0xFF2D2835),
    outline = Color(0xFF847B92),
    outlineVariant = Color(0xFF3A3346)
)

// 5. 4th of July — Heritage Navy & Muted Crimson
private val FourthOfJulyLight = lightColorScheme(
    primary = Color(0xFF2A4B7C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5E3F9),
    onPrimaryContainer = Color(0xFF0A1D3D),
    secondary = Color(0xFFA23E48),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFADBE0),
    onSecondaryContainer = Color(0xFF3C0C12),
    tertiary = Color(0xFF586578),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDEE4EE),
    onTertiaryContainer = Color(0xFF172130),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF1A1F26),
    surface = Color(0xFFF6F7FA),
    onSurface = Color(0xFF1A1F26),
    surfaceVariant = Color(0xFFE6EAF0),
    onSurfaceVariant = Color(0xFF4B5361),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF2F7),
    surfaceContainer = Color(0xFFE8ECF2),
    surfaceContainerHigh = Color(0xFFE0E5EE),
    outline = Color(0xFF7B8391),
    outlineVariant = Color(0xFFCED5E0)
)

private val FourthOfJulyDark = darkColorScheme(
    primary = Color(0xFFA8C6F2),
    onPrimary = Color(0xFF102A52),
    primaryContainer = Color(0xFF223D67),
    onPrimaryContainer = Color(0xFFD5E3F9),
    secondary = Color(0xFFF2A9B1),
    onSecondary = Color(0xFF4F131A),
    secondaryContainer = Color(0xFF702830),
    onSecondaryContainer = Color(0xFFFADBE0),
    tertiary = Color(0xFFBFCADB),
    onTertiary = Color(0xFF222D3D),
    tertiaryContainer = Color(0xFF384456),
    onTertiaryContainer = Color(0xFFDEE4EE),
    background = Color(0xFF101319),
    onBackground = Color(0xFFE6E9F0),
    surface = Color(0xFF101319),
    onSurface = Color(0xFFE6E9F0),
    surfaceVariant = Color(0xFF1E232E),
    onSurfaceVariant = Color(0xFFB2BAC8),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF161A22),
    surfaceContainer = Color(0xFF1C212B),
    surfaceContainerHigh = Color(0xFF252B38),
    outline = Color(0xFF788090),
    outlineVariant = Color(0xFF313847)
)

// 6. Halloween — Pumpkin Amber & Twilight Plum
private val HalloweenLight = lightColorScheme(
    primary = Color(0xFFB85B25),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFCDFD0),
    onPrimaryContainer = Color(0xFF3B1502),
    secondary = Color(0xFF6A4E7A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEE0F7),
    onSecondaryContainer = Color(0xFF241130),
    tertiary = Color(0xFF5D6B4F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDEE8D3),
    onTertiaryContainer = Color(0xFF192410),
    background = Color(0xFFFAF6F2),
    onBackground = Color(0xFF241D18),
    surface = Color(0xFFFAF6F2),
    onSurface = Color(0xFF241D18),
    surfaceVariant = Color(0xFFF0E7DF),
    onSurfaceVariant = Color(0xFF5E5147),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5EEE7),
    surfaceContainer = Color(0xFFEEE5DC),
    surfaceContainerHigh = Color(0xFFE6DCD2),
    outline = Color(0xFF8F7E70),
    outlineVariant = Color(0xFFDFD2C6)
)

private val HalloweenDark = darkColorScheme(
    primary = Color(0xFFF5B289),
    onPrimary = Color(0xFF522004),
    primaryContainer = Color(0xFF783510),
    onPrimaryContainer = Color(0xFFFCDFD0),
    secondary = Color(0xFFD2B7E3),
    onSecondary = Color(0xFF341E42),
    secondaryContainer = Color(0xFF4C335C),
    onSecondaryContainer = Color(0xFFEEE0F7),
    tertiary = Color(0xFFB8C9A6),
    onTertiary = Color(0xFF233017),
    tertiaryContainer = Color(0xFF3A482C),
    onTertiaryContainer = Color(0xFFDEE8D3),
    background = Color(0xFF141114),
    onBackground = Color(0xFFF0E9E4),
    surface = Color(0xFF141114),
    onSurface = Color(0xFFF0E9E4),
    surfaceVariant = Color(0xFF262024),
    onSurfaceVariant = Color(0xFFC4B6AE),
    surfaceContainerLowest = Color(0xFF0F0C0F),
    surfaceContainerLow = Color(0xFF1B161A),
    surfaceContainer = Color(0xFF221C20),
    surfaceContainerHigh = Color(0xFF2C252A),
    outline = Color(0xFF8A7A72),
    outlineVariant = Color(0xFF3F353A)
)

// 7. Thanksgiving — Harvest Copper & Maple
private val ThanksgivingLight = lightColorScheme(
    primary = Color(0xFFA35732),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF8DFD0),
    onPrimaryContainer = Color(0xFF391605),
    secondary = Color(0xFF826D31),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2E6BF),
    onSecondaryContainer = Color(0xFF292004),
    tertiary = Color(0xFF5D6B53),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDDE8D4),
    onTertiaryContainer = Color(0xFF182411),
    background = Color(0xFFFAF6F0),
    onBackground = Color(0xFF241E18),
    surface = Color(0xFFFAF6F0),
    onSurface = Color(0xFF241E18),
    surfaceVariant = Color(0xFFF0E7DC),
    onSurfaceVariant = Color(0xFF5D5245),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5EEE5),
    surfaceContainer = Color(0xFFEEE5DA),
    surfaceContainerHigh = Color(0xFFE7DCD0),
    outline = Color(0xFF8D7F6F),
    outlineVariant = Color(0xFFDDD1C2)
)

private val ThanksgivingDark = darkColorScheme(
    primary = Color(0xFFEBB496),
    onPrimary = Color(0xFF4A1F0A),
    primaryContainer = Color(0xFF6B351B),
    onPrimaryContainer = Color(0xFFF8DFD0),
    secondary = Color(0xFFDCC480),
    onSecondary = Color(0xFF362A07),
    secondaryContainer = Color(0xFF504014),
    onSecondaryContainer = Color(0xFFF2E6BF),
    tertiary = Color(0xFFB7C9AA),
    onTertiary = Color(0xFF223018),
    tertiaryContainer = Color(0xFF39472F),
    onTertiaryContainer = Color(0xFFDDE8D4),
    background = Color(0xFF17130F),
    onBackground = Color(0xFFF0E8DF),
    surface = Color(0xFF17130F),
    onSurface = Color(0xFFF0E8DF),
    surfaceVariant = Color(0xFF29221C),
    onSurfaceVariant = Color(0xFFC4B6A8),
    surfaceContainerLowest = Color(0xFF120E0B),
    surfaceContainerLow = Color(0xFF1E1914),
    surfaceContainer = Color(0xFF251F19),
    surfaceContainerHigh = Color(0xFF302821),
    outline = Color(0xFF8A7B6D),
    outlineVariant = Color(0xFF40362C)
)

// 8. Christmas — Evergreen Pine & Cranberry Gold
private val ChristmasLight = lightColorScheme(
    primary = Color(0xFF265C43),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE7D9),
    onPrimaryContainer = Color(0xFF072517),
    secondary = Color(0xFF993D41),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF8DADC),
    onSecondaryContainer = Color(0xFF3B0C0E),
    tertiary = Color(0xFF8F7230),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6E8C2),
    onTertiaryContainer = Color(0xFF2C2005),
    background = Color(0xFFF6F7F4),
    onBackground = Color(0xFF1B211E),
    surface = Color(0xFFF6F7F4),
    onSurface = Color(0xFF1B211E),
    surfaceVariant = Color(0xFFE6ECE7),
    onSurfaceVariant = Color(0xFF4D5750),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF2EE),
    surfaceContainer = Color(0xFFE8EDE8),
    surfaceContainerHigh = Color(0xFFE0E6E0),
    outline = Color(0xFF7D8980),
    outlineVariant = Color(0xFFCFD8D0)
)

private val ChristmasDark = darkColorScheme(
    primary = Color(0xFF94CFB1),
    onPrimary = Color(0xFF0B3220),
    primaryContainer = Color(0xFF1B4732),
    onPrimaryContainer = Color(0xFFCDE7D9),
    secondary = Color(0xFFF0A7AA),
    onSecondary = Color(0xFF4E1215),
    secondaryContainer = Color(0xFF6D262A),
    onSecondaryContainer = Color(0xFFF8DADC),
    tertiary = Color(0xFFE2C882),
    onTertiary = Color(0xFF3C2C07),
    tertiaryContainer = Color(0xFF564215),
    onTertiaryContainer = Color(0xFFF6E8C2),
    background = Color(0xFF0F1512),
    onBackground = Color(0xFFE5ECE7),
    surface = Color(0xFF0F1512),
    onSurface = Color(0xFFE5ECE7),
    surfaceVariant = Color(0xFF1E2622),
    onSurfaceVariant = Color(0xFFB0BCB4),
    surfaceContainerLowest = Color(0xFF0B100D),
    surfaceContainerLow = Color(0xFF151C18),
    surfaceContainer = Color(0xFF1B231F),
    surfaceContainerHigh = Color(0xFF232E28),
    outline = Color(0xFF78857C),
    outlineVariant = Color(0xFF2F3B34)
)

fun colorSchemeForHoliday(holiday: HolidayThemeId, darkTheme: Boolean): ColorScheme =
    when (holiday) {
        HolidayThemeId.NEW_YEARS -> if (darkTheme) NewYearsDark else NewYearsLight
        HolidayThemeId.VALENTINES -> if (darkTheme) ValentinesDark else ValentinesLight
        HolidayThemeId.ST_PATRICKS -> if (darkTheme) StPatricksDark else StPatricksLight
        HolidayThemeId.EASTER -> if (darkTheme) EasterDark else EasterLight
        HolidayThemeId.FOURTH_OF_JULY -> if (darkTheme) FourthOfJulyDark else FourthOfJulyLight
        HolidayThemeId.HALLOWEEN -> if (darkTheme) HalloweenDark else HalloweenLight
        HolidayThemeId.THANKSGIVING -> if (darkTheme) ThanksgivingDark else ThanksgivingLight
        HolidayThemeId.CHRISTMAS -> if (darkTheme) ChristmasDark else ChristmasLight
    }

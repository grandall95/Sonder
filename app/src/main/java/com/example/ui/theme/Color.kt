package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.ColorPaletteTheme

// 1. Sage Calm (Default) — Botanical Sage & Warm Alabaster
private val SageLight = lightColorScheme(
    primary = Color(0xFF436450),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4E8DA),
    onPrimaryContainer = Color(0xFF102A1C),
    secondary = Color(0xFF9C664C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6DFD2),
    onSecondaryContainer = Color(0xFF3B1D10),
    tertiary = Color(0xFF536B78),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD7E6EE),
    onTertiaryContainer = Color(0xFF122630),
    background = Color(0xFFF7F5F0),
    onBackground = Color(0xFF1E221F),
    surface = Color(0xFFF7F5F0),
    onSurface = Color(0xFF1E221F),
    surfaceVariant = Color(0xFFEBE7DE),
    onSurfaceVariant = Color(0xFF515650),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2EFE8),
    surfaceContainer = Color(0xFFECE8DF),
    surfaceContainerHigh = Color(0xFFE5E1D7),
    outline = Color(0xFF81877F),
    outlineVariant = Color(0xFFD5D0C5)
)

private val SageDark = darkColorScheme(
    primary = Color(0xFFA7CCB3),
    onPrimary = Color(0xFF153624),
    primaryContainer = Color(0xFF2C4C39),
    onPrimaryContainer = Color(0xFFD4E8DA),
    secondary = Color(0xFFE5B49A),
    onSecondary = Color(0xFF472312),
    secondaryContainer = Color(0xFF633925),
    onSecondaryContainer = Color(0xFFF6DFD2),
    tertiary = Color(0xFFAECBD9),
    onTertiary = Color(0xFF1A333F),
    tertiaryContainer = Color(0xFF324B58),
    onTertiaryContainer = Color(0xFFD7E6EE),
    background = Color(0xFF121614),
    onBackground = Color(0xFFEAECE8),
    surface = Color(0xFF121614),
    onSurface = Color(0xFFEAECE8),
    surfaceVariant = Color(0xFF222824),
    onSurfaceVariant = Color(0xFFB5BDB6),
    surfaceContainerLowest = Color(0xFF0E110F),
    surfaceContainerLow = Color(0xFF181D1A),
    surfaceContainer = Color(0xFF1E2420),
    surfaceContainerHigh = Color(0xFF272E29),
    outline = Color(0xFF7D857E),
    outlineVariant = Color(0xFF343C36)
)

// 2. Warm Terracotta — Earthy Clay & Sunlit Ochre
private val TerracottaLight = lightColorScheme(
    primary = Color(0xFFA25541),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9DDD5),
    onPrimaryContainer = Color(0xFF3D140A),
    secondary = Color(0xFF8B6E3A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5E6C8),
    onSecondaryContainer = Color(0xFF312207),
    tertiary = Color(0xFF566B5E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD8E8DD),
    onTertiaryContainer = Color(0xFF14271D),
    background = Color(0xFFFAF6F1),
    onBackground = Color(0xFF241E1B),
    surface = Color(0xFFFAF6F1),
    onSurface = Color(0xFF241E1B),
    surfaceVariant = Color(0xFFF0E7DD),
    onSurfaceVariant = Color(0xFF5E514A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5EEE6),
    surfaceContainer = Color(0xFFEFE6DC),
    surfaceContainerHigh = Color(0xFFE8DDD1),
    outline = Color(0xFF8F7E74),
    outlineVariant = Color(0xFFDFD2C6)
)

private val TerracottaDark = darkColorScheme(
    primary = Color(0xFFF1B3A1),
    onPrimary = Color(0xFF4F1D10),
    primaryContainer = Color(0xFF723424),
    onPrimaryContainer = Color(0xFFF9DDD5),
    secondary = Color(0xFFE1C48D),
    onSecondary = Color(0xFF3D2C0A),
    secondaryContainer = Color(0xFF5A441D),
    onSecondaryContainer = Color(0xFFF5E6C8),
    tertiary = Color(0xFFB1CBB9),
    onTertiary = Color(0xFF1E3427),
    tertiaryContainer = Color(0xFF344C3D),
    onTertiaryContainer = Color(0xFFD8E8DD),
    background = Color(0xFF171311),
    onBackground = Color(0xFFF1E9E4),
    surface = Color(0xFF171311),
    onSurface = Color(0xFFF1E9E4),
    surfaceVariant = Color(0xFF2A231F),
    onSurfaceVariant = Color(0xFFC5B7AE),
    surfaceContainerLowest = Color(0xFF120E0D),
    surfaceContainerLow = Color(0xFF1E1916),
    surfaceContainer = Color(0xFF251F1C),
    surfaceContainerHigh = Color(0xFF302925),
    outline = Color(0xFF8D7E76),
    outlineVariant = Color(0xFF423731)
)

// 3. Ocean Slate — Coastal Teal & Quiet Mist
private val OceanLight = lightColorScheme(
    primary = Color(0xFF346270),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0E7EE),
    onPrimaryContainer = Color(0xFF0A2832),
    secondary = Color(0xFF5A736A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9EAE3),
    onSecondaryContainer = Color(0xFF162B24),
    tertiary = Color(0xFF766482),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECE0F4),
    onTertiaryContainer = Color(0xFF281B33),
    background = Color(0xFFF4F7F8),
    onBackground = Color(0xFF1A2225),
    surface = Color(0xFFF4F7F8),
    onSurface = Color(0xFF1A2225),
    surfaceVariant = Color(0xFFE4ECEF),
    onSurfaceVariant = Color(0xFF4B585D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF2F4),
    surfaceContainer = Color(0xFFE7EEF1),
    surfaceContainerHigh = Color(0xFFDFE8EB),
    outline = Color(0xFF7B8A90),
    outlineVariant = Color(0xFFCCD7DC)
)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF9ACBDD),
    onPrimary = Color(0xFF0D3340),
    primaryContainer = Color(0xFF1F4B59),
    onPrimaryContainer = Color(0xFFD0E7EE),
    secondary = Color(0xFFAECBC0),
    onSecondary = Color(0xFF1B352C),
    secondaryContainer = Color(0xFF344E45),
    onSecondaryContainer = Color(0xFFD9EAE3),
    tertiary = Color(0xFFCBB9D8),
    onTertiary = Color(0xFF33243E),
    tertiaryContainer = Color(0xFF4B3B57),
    onTertiaryContainer = Color(0xFFECE0F4),
    background = Color(0xFF101518),
    onBackground = Color(0xFFE5ECEE),
    surface = Color(0xFF101518),
    onSurface = Color(0xFFE5ECEE),
    surfaceVariant = Color(0xFF1F272B),
    onSurfaceVariant = Color(0xFFB0BEC3),
    surfaceContainerLowest = Color(0xFF0C1013),
    surfaceContainerLow = Color(0xFF161C20),
    surfaceContainer = Color(0xFF1C2428),
    surfaceContainerHigh = Color(0xFF242E33),
    outline = Color(0xFF78868C),
    outlineVariant = Color(0xFF313C42)
)

// 4. Lavender Dusk — Dusty Lavender & Rose Ash
private val LavenderLight = lightColorScheme(
    primary = Color(0xFF665682),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8DFF6),
    onPrimaryContainer = Color(0xFF231639),
    secondary = Color(0xFF92606B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6DCE1),
    onSecondaryContainer = Color(0xFF38161E),
    tertiary = Color(0xFF567067),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD8EBE4),
    onTertiaryContainer = Color(0xFF122922),
    background = Color(0xFFF8F6FA),
    onBackground = Color(0xFF201D26),
    surface = Color(0xFFF8F6FA),
    onSurface = Color(0xFF201D26),
    surfaceVariant = Color(0xFFECE7F1),
    onSurfaceVariant = Color(0xFF554F5E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3EFF7),
    surfaceContainer = Color(0xFFEDE8F2),
    surfaceContainerHigh = Color(0xFFE6E0EC),
    outline = Color(0xFF847C90),
    outlineVariant = Color(0xFFD6CFE0)
)

private val LavenderDark = darkColorScheme(
    primary = Color(0xFFCBBCEE),
    onPrimary = Color(0xFF32234C),
    primaryContainer = Color(0xFF4B3C66),
    onPrimaryContainer = Color(0xFFE8DFF6),
    secondary = Color(0xFFE4B4BE),
    onSecondary = Color(0xFF461F28),
    secondaryContainer = Color(0xFF643843),
    onSecondaryContainer = Color(0xFFF6DCE1),
    tertiary = Color(0xFFADCCC1),
    onTertiary = Color(0xFF18342B),
    tertiaryContainer = Color(0xFF314D44),
    onTertiaryContainer = Color(0xFFD8EBE4),
    background = Color(0xFF151219),
    onBackground = Color(0xFFECE8F1),
    surface = Color(0xFF151219),
    onSurface = Color(0xFFECE8F1),
    surfaceVariant = Color(0xFF25202C),
    onSurfaceVariant = Color(0xFFBEB7C9),
    surfaceContainerLowest = Color(0xFF100E14),
    surfaceContainerLow = Color(0xFF1C1822),
    surfaceContainer = Color(0xFF221D29),
    surfaceContainerHigh = Color(0xFF2C2634),
    outline = Color(0xFF857D91),
    outlineVariant = Color(0xFF3A3445)
)

// 5. Amber Sand — Golden Linen & Olive Moss
private val AmberLight = lightColorScheme(
    primary = Color(0xFF8C692B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF6E4C0),
    onPrimaryContainer = Color(0xFF2E1E04),
    secondary = Color(0xFF5F6E4A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0EAD0),
    onSecondaryContainer = Color(0xFF1B260E),
    tertiary = Color(0xFF8A5D4B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF4DFD6),
    onTertiaryContainer = Color(0xFF33180E),
    background = Color(0xFFFAF7F0),
    onBackground = Color(0xFF221F19),
    surface = Color(0xFFFAF7F0),
    onSurface = Color(0xFF221F19),
    surfaceVariant = Color(0xFFEEE8DA),
    onSurfaceVariant = Color(0xFF595344),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4EFE4),
    surfaceContainer = Color(0xFFEEE8DB),
    surfaceContainerHigh = Color(0xFFE6DFD0),
    outline = Color(0xFF8B826E),
    outlineVariant = Color(0xFFDBD3C1)
)

private val AmberDark = darkColorScheme(
    primary = Color(0xFFE5C484),
    onPrimary = Color(0xFF402B05),
    primaryContainer = Color(0xFF614515),
    onPrimaryContainer = Color(0xFFF6E4C0),
    secondary = Color(0xFFB9CBA0),
    onSecondary = Color(0xFF253216),
    secondaryContainer = Color(0xFF3E4D2B),
    onSecondaryContainer = Color(0xFFE0EAD0),
    tertiary = Color(0xFFE0B3A1),
    onTertiary = Color(0xFF422115),
    tertiaryContainer = Color(0xFF5E3A2B),
    onTertiaryContainer = Color(0xFFF4DFD6),
    background = Color(0xFF161410),
    onBackground = Color(0xFFEEEAE0),
    surface = Color(0xFF161410),
    onSurface = Color(0xFFEEEAE0),
    surfaceVariant = Color(0xFF27231C),
    onSurfaceVariant = Color(0xFFC2BAAC),
    surfaceContainerLowest = Color(0xFF110F0C),
    surfaceContainerLow = Color(0xFF1D1A15),
    surfaceContainer = Color(0xFF232019),
    surfaceContainerHigh = Color(0xFF2E2A21),
    outline = Color(0xFF898170),
    outlineVariant = Color(0xFF3E382C)
)

fun colorSchemeFor(palette: ColorPaletteTheme, darkTheme: Boolean): ColorScheme =
    when (palette) {
        ColorPaletteTheme.DYNAMIC_WALLPAPER,
        ColorPaletteTheme.SAGE_CALM -> if (darkTheme) SageDark else SageLight
        ColorPaletteTheme.WARM_TERRACOTTA -> if (darkTheme) TerracottaDark else TerracottaLight
        ColorPaletteTheme.OCEAN_SLATE -> if (darkTheme) OceanDark else OceanLight
        ColorPaletteTheme.LAVENDER_DUSK -> if (darkTheme) LavenderDark else LavenderLight
        ColorPaletteTheme.AMBER_SAND -> if (darkTheme) AmberDark else AmberLight
    }

// Semantic mood colors tuned for calm readability in both light and dark modes
fun moodColorForLevel(level: Int, darkTheme: Boolean): Color = when (level) {
    1 -> if (darkTheme) Color(0xFFD99595) else Color(0xFFB85C5C)
    2 -> if (darkTheme) Color(0xFFE0AE8B) else Color(0xFFC27B4C)
    3 -> if (darkTheme) Color(0xFF9EB5BD) else Color(0xFF5E7E8A)
    4 -> if (darkTheme) Color(0xFF9AC5A8) else Color(0xFF4B8460)
    else -> if (darkTheme) Color(0xFFE6CA83) else Color(0xFFB48C2E)
}

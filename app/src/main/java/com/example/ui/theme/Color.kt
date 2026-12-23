package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class AppThemeId(
    val key: String,
    val labelId: String,
    val labelEn: String,
    val previewPrimary: Color,
    val previewAccent: Color,
    val previewSurface: Color,
    val isDark: Boolean
) {
    EXECUTIVE_NAVY(
        key = "navy",
        labelId = "Executive Navy",
        labelEn = "Executive Navy",
        previewPrimary = Color(0xFF123055),
        previewAccent = Color(0xFFC6923A),
        previewSurface = Color(0xFFF6F8FB),
        isDark = false
    ),
    MIDNIGHT_OBSIDIAN(
        key = "obsidian",
        labelId = "Midnight Obsidian",
        labelEn = "Midnight Obsidian",
        previewPrimary = Color(0xFF6FA8FF),
        previewAccent = Color(0xFF38D39F),
        previewSurface = Color(0xFF0D1117),
        isDark = true
    ),
    EMERALD_ATELIER(
        key = "emerald",
        labelId = "Emerald Atelier",
        labelEn = "Emerald Atelier",
        previewPrimary = Color(0xFF0F5C4D),
        previewAccent = Color(0xFFD48A45),
        previewSurface = Color(0xFFF4F8F6),
        isDark = false
    ),
    WARM_GRAPHITE(
        key = "graphite",
        labelId = "Warm Graphite",
        labelEn = "Warm Graphite",
        previewPrimary = Color(0xFF2D2A26),
        previewAccent = Color(0xFFB86B43),
        previewSurface = Color(0xFFF7F4EF),
        isDark = false
    );

    companion object {
        fun fromKey(key: String): AppThemeId =
            entries.firstOrNull { it.key == key } ?: EXECUTIVE_NAVY
    }
}

val ExecutiveNavyScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF123055),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E4F3),
    onPrimaryContainer = Color(0xFF0A1E36),
    secondary = Color(0xFFC6923A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF8EBD2),
    onSecondaryContainer = Color(0xFF3E2905),
    tertiary = Color(0xFF2E6A7C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2ECF3),
    onTertiaryContainer = Color(0xFF0A2E38),
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEBF0F6),
    onSurfaceVariant = Color(0xFF4B5B70),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFDFE7F0),
    outline = Color(0xFFC4CFDD),
    outlineVariant = Color(0xFFDDE4EE),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val MidnightObsidianScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF6FA8FF),
    onPrimary = Color(0xFF072347),
    primaryContainer = Color(0xFF1A3A63),
    onPrimaryContainer = Color(0xFFD7E6FF),
    secondary = Color(0xFF38D39F),
    onSecondary = Color(0xFF032D1F),
    secondaryContainer = Color(0xFF0F4A37),
    onSecondaryContainer = Color(0xFFB5F7DC),
    tertiary = Color(0xFFE2B362),
    onTertiary = Color(0xFF3B2703),
    tertiaryContainer = Color(0xFF563D12),
    onTertiaryContainer = Color(0xFFFCE4B8),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6EDF5),
    surface = Color(0xFF151B24),
    onSurface = Color(0xFFE6EDF5),
    surfaceVariant = Color(0xFF1E2633),
    onSurfaceVariant = Color(0xFF9FB0C7),
    surfaceContainerLowest = Color(0xFF0A0E13),
    surfaceContainerLow = Color(0xFF121820),
    surfaceContainer = Color(0xFF18202B),
    surfaceContainerHigh = Color(0xFF202A38),
    surfaceContainerHighest = Color(0xFF293547),
    outline = Color(0xFF3B4A5F),
    outlineVariant = Color(0xFF253142),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val EmeraldAtelierScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0F5C4D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1EAE3),
    onPrimaryContainer = Color(0xFF052B23),
    secondary = Color(0xFFD48A45),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFCE8D5),
    onSecondaryContainer = Color(0xFF442505),
    tertiary = Color(0xFF2F5E72),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2EAF3),
    onTertiaryContainer = Color(0xFF082B3A),
    background = Color(0xFFF4F8F6),
    onBackground = Color(0xFF13201C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF13201C),
    surfaceVariant = Color(0xFFE6F0EC),
    onSurfaceVariant = Color(0xFF435A53),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7FAF8),
    surfaceContainer = Color(0xFFEEF5F2),
    surfaceContainerHigh = Color(0xFFE4EEEA),
    surfaceContainerHighest = Color(0xFFD9E6E1),
    outline = Color(0xFFBDD0C9),
    outlineVariant = Color(0xFFD8E5DF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val WarmGraphiteScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2D2A26),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7E1D8),
    onPrimaryContainer = Color(0xFF1A1714),
    secondary = Color(0xFFB86B43),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E2D7),
    onSecondaryContainer = Color(0xFF3E1C0B),
    tertiary = Color(0xFF5D6E5E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDFE8DF),
    onTertiaryContainer = Color(0xFF1B271C),
    background = Color(0xFFF7F4EF),
    onBackground = Color(0xFF1F1C18),
    surface = Color(0xFFFFFDFA),
    onSurface = Color(0xFF1F1C18),
    surfaceVariant = Color(0xFFEDE8DF),
    onSurfaceVariant = Color(0xFF5C544B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF8F4),
    surfaceContainer = Color(0xFFF2EEE7),
    surfaceContainerHigh = Color(0xFFEAE4DB),
    surfaceContainerHighest = Color(0xFFE1DAD0),
    outline = Color(0xFFCEC5B8),
    outlineVariant = Color(0xFFE4DDD2),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

fun AppThemeId.toColorScheme(): ColorScheme = when (this) {
    AppThemeId.EXECUTIVE_NAVY -> ExecutiveNavyScheme
    AppThemeId.MIDNIGHT_OBSIDIAN -> MidnightObsidianScheme
    AppThemeId.EMERALD_ATELIER -> EmeraldAtelierScheme
    AppThemeId.WARM_GRAPHITE -> WarmGraphiteScheme
}

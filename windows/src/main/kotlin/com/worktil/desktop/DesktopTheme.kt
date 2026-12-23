package com.worktil.desktop

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class DesktopThemeId(
    val label: String,
    val previewPrimary: Color,
    val previewAccent: Color,
    val isDark: Boolean
) {
    NAVY("Executive Navy", Color(0xFF123055), Color(0xFFC6923A), false),
    OBSIDIAN("Midnight Obsidian", Color(0xFF6FA8FF), Color(0xFF38D39F), true),
    EMERALD("Emerald Atelier", Color(0xFF0F5C4D), Color(0xFFD48A45), false),
    GRAPHITE("Warm Graphite", Color(0xFF2D2A26), Color(0xFFB86B43), false)
}

enum class DesktopLang(val code: String) { ID("ID"), EN("EN") }

private val NavyScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF123055),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E4F3),
    onPrimaryContainer = Color(0xFF0A1E36),
    secondary = Color(0xFFC6923A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF8EBD2),
    onSecondaryContainer = Color(0xFF3E2905),
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEBF0F6),
    onSurfaceVariant = Color(0xFF4B5B70),
    outlineVariant = Color(0xFFDDE4EE)
)

private val ObsidianScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF6FA8FF),
    onPrimary = Color(0xFF072347),
    primaryContainer = Color(0xFF1A3A63),
    onPrimaryContainer = Color(0xFFD7E6FF),
    secondary = Color(0xFF38D39F),
    onSecondary = Color(0xFF032D1F),
    secondaryContainer = Color(0xFF0F4A37),
    onSecondaryContainer = Color(0xFFB5F7DC),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6EDF5),
    surface = Color(0xFF151B24),
    onSurface = Color(0xFFE6EDF5),
    surfaceVariant = Color(0xFF1E2633),
    onSurfaceVariant = Color(0xFF9FB0C7),
    outlineVariant = Color(0xFF253142)
)

private val EmeraldScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0F5C4D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1EAE3),
    onPrimaryContainer = Color(0xFF052B23),
    secondary = Color(0xFFD48A45),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE8D5),
    onSecondaryContainer = Color(0xFF442505),
    background = Color(0xFFF4F8F6),
    onBackground = Color(0xFF13201C),
    surface = Color.White,
    onSurface = Color(0xFF13201C),
    surfaceVariant = Color(0xFFE6F0EC),
    onSurfaceVariant = Color(0xFF435A53),
    outlineVariant = Color(0xFFD8E5DF)
)

private val GraphiteScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2D2A26),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E1D8),
    onPrimaryContainer = Color(0xFF1A1714),
    secondary = Color(0xFFB86B43),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E2D7),
    onSecondaryContainer = Color(0xFF3E1C0B),
    background = Color(0xFFF7F4EF),
    onBackground = Color(0xFF1F1C18),
    surface = Color(0xFFFFFDFA),
    onSurface = Color(0xFF1F1C18),
    surfaceVariant = Color(0xFFEDE8DF),
    onSurfaceVariant = Color(0xFF5C544B),
    outlineVariant = Color(0xFFE4DDD2)
)

@Composable
fun WorkTilDesktopTheme(themeId: DesktopThemeId, content: @Composable () -> Unit) {
    val scheme = when (themeId) {
        DesktopThemeId.NAVY -> NavyScheme
        DesktopThemeId.OBSIDIAN -> ObsidianScheme
        DesktopThemeId.EMERALD -> EmeraldScheme
        DesktopThemeId.GRAPHITE -> GraphiteScheme
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

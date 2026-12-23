package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val WorkTilShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WorkTilTheme(
    themeId: AppThemeId = AppThemeId.EXECUTIVE_NAVY,
    content: @Composable () -> Unit
) {
    val colorScheme = themeId.toColorScheme()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !themeId.isDark
                    isAppearanceLightNavigationBars = !themeId.isDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = WorkTilTypography,
        shapes = WorkTilShapes,
        content = content
    )
}

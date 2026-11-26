package com.kindlevibe.reader.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = InkBlue,
    onPrimary = CreamWhite,
    primaryContainer = Color(0xFFE1E8F5),
    onPrimaryContainer = InkBlueDark,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6ECD7),
    onSecondaryContainer = Color(0xFF473108),
    background = SurfaceLight,
    onBackground = TextPrimary,
    surface = CardLight,
    onSurface = TextPrimary,
    surfaceVariant = SoftGray,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFFCFC7B8),
    outlineVariant = HairlineLight
)

private val DarkColorScheme = darkColorScheme(
    primary = GoldLight,
    onPrimary = InkBlueDark,
    primaryContainer = Color(0xFF1F2D42),
    onPrimaryContainer = TextOnDark,
    secondary = GoldAccent,
    onSecondary = InkBlueDark,
    secondaryContainer = Color(0xFF2B2212),
    onSecondaryContainer = GoldLight,
    background = SurfaceDark,
    onBackground = TextOnDark,
    surface = CardDark,
    onSurface = TextOnDark,
    surfaceVariant = Color(0xFF202A36),
    onSurfaceVariant = TextMuted,
    outline = Color(0xFF394759),
    outlineVariant = HairlineDark
)

@Composable
fun KindleVibeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

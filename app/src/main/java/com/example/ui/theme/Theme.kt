package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

private fun buildDarkColorScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = PureWhite,
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = PureWhite,
    secondary = PlatinumText,
    onSecondary = ObsidianBlack,
    secondaryContainer = CardElevatedDark,
    onSecondaryContainer = PlatinumText,
    tertiary = CyanPulse,
    background = ObsidianBlack,
    onBackground = PlatinumText,
    surface = VoidSurface,
    onSurface = PlatinumText,
    surfaceVariant = CardDark,
    onSurfaceVariant = SilverMuted,
    surfaceContainerLow = CardDark,
    surfaceContainer = CardElevatedDark,
    surfaceContainerHigh = Color(0xFF232329),
    outline = DimOutline,
    outlineVariant = CardDividerDark,
    error = CrimsonEnd,
    onError = PureWhite
)

private fun buildLightColorScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = PureWhite,
    primaryContainer = accent.copy(alpha = 0.14f),
    onPrimaryContainer = InkBlack,
    secondary = InkBlack,
    onSecondary = PureWhite,
    secondaryContainer = CardElevatedLight,
    onSecondaryContainer = InkBlack,
    tertiary = CyanPulse,
    background = AlabasterBg,
    onBackground = InkBlack,
    surface = AlabasterBg,
    onSurface = InkBlack,
    surfaceVariant = CardLight,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = CardLight,
    surfaceContainer = CardElevatedLight,
    surfaceContainerHigh = Color(0xFFE4E4EC),
    outline = Color(0xFFD0D0DA),
    outlineVariant = CardDividerLight,
    error = CrimsonEnd,
    onError = PureWhite
)

@Composable
fun DynamicMotionTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: Color = ElectricIndigo,
    monochromeUi: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK, ThemeMode.CUSTOM -> true
        ThemeMode.LIGHT -> false
    }
    val resolvedAccent = if (monochromeUi) {
        if (useDark) PureWhite else InkBlack
    } else {
        accentColor
    }

    val colorScheme = if (useDark) {
        buildDarkColorScheme(resolvedAccent)
    } else {
        buildLightColorScheme(resolvedAccent)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DynamicTypography,
        content = content
    )
}

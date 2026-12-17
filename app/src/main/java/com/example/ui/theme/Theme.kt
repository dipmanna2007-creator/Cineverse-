package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CineVerseColorScheme = darkColorScheme(
    primary = CineRed,
    onPrimary = CineWhite,
    primaryContainer = CineRedDark,
    onPrimaryContainer = CineWhite,
    secondary = CineSurfaceElevated,
    onSecondary = CineWhite,
    secondaryContainer = CineSurfaceVariant,
    onSecondaryContainer = CineWhite,
    tertiary = CineGold,
    onTertiary = CineBackground,
    background = CineBackground,
    onBackground = CineWhite,
    surface = CineSurface,
    onSurface = CineWhite,
    surfaceVariant = CineSurfaceVariant,
    onSurfaceVariant = CineTextSecondary,
    outline = CineBorder,
    outlineVariant = CineSurfaceVariant,
    error = CineRed,
    onError = CineWhite,
)

@Composable
fun CineVerseTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CineVerseColorScheme,
        typography = CineTypography,
        content = content,
    )
}

package com.ibrohimapk3.roomplanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ArchSurface,
    onPrimary = ArchTextPrimary,
    primaryContainer = Color(0xFF2E3440),
    onPrimaryContainer = ArchSurface,
    secondary = ArchAccent,
    onSecondary = ArchTextPrimary,
    secondaryContainer = Color(0xFF2B2E33),
    onSecondaryContainer = Color(0xFFE5E7EB),
    tertiary = ArchSelection,
    background = Color(0xFF18191B),
    onBackground = ArchBackground,
    surface = Color(0xFF202225),
    onSurface = ArchBackground,
    surfaceVariant = Color(0xFF2A2D31),
    onSurfaceVariant = Color(0xFF9EA3AA),
    surfaceContainerLowest = Color(0xFF18191B),
    surfaceContainerLow = Color(0xFF202225),
    surfaceContainer = Color(0xFF25282C),
    surfaceContainerHigh = Color(0xFF2D3035),
    outline = Color(0xFF40444B),
    outlineVariant = Color(0xFF32353B),
    error = Color(0xFFEF5350),
    errorContainer = Color(0xFF4A1D1D),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
    primary = ArchTextPrimary,
    onPrimary = ArchSurface,
    primaryContainer = ArchSelectionTint,
    onPrimaryContainer = ArchTextPrimary,
    secondary = ArchTextSecondary,
    onSecondary = ArchSurface,
    secondaryContainer = ArchSurfaceSubtle,
    onSecondaryContainer = ArchTextPrimary,
    tertiary = ArchAccent,
    onTertiary = ArchSurface,
    background = ArchBackground,
    onBackground = ArchTextPrimary,
    surface = ArchSurface,
    onSurface = ArchTextPrimary,
    surfaceVariant = ArchSurfaceSubtle,
    onSurfaceVariant = ArchTextSecondary,
    surfaceContainerLowest = ArchSurface,
    surfaceContainerLow = ArchBackground,
    surfaceContainer = ArchSurfaceSubtle,
    surfaceContainerHigh = Color(0xFFE6E8EB),
    outline = ArchTextSecondary,
    outlineVariant = ArchDivider,
    error = ArchError,
    errorContainer = ArchErrorContainer,
    onErrorContainer = ArchError
)

@Composable
fun RoomPlannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

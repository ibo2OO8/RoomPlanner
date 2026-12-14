package com.ibrohimapk3.roomplanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ArchWorkspace,
    onPrimary = ArchPrimary,
    primaryContainer = Color(0xFF33363A),
    onPrimaryContainer = ArchWorkspace,
    secondary = ArchAccent,
    onSecondary = ArchPrimary,
    secondaryContainer = Color(0xFF2D3136),
    onSecondaryContainer = Color(0xFFE5E7EB),
    tertiary = ArchSelection,
    background = Color(0xFF181A1C),
    onBackground = Color(0xFFF5F6F7),
    surface = Color(0xFF202225),
    onSurface = Color(0xFFF5F6F7),
    surfaceVariant = Color(0xFF2A2D31),
    onSurfaceVariant = Color(0xFF9EA3AA),
    surfaceContainerLowest = Color(0xFF181A1C),
    surfaceContainerLow = Color(0xFF202225),
    surfaceContainer = Color(0xFF25282C),
    surfaceContainerHigh = Color(0xFF2D3035),
    outline = Color(0xFF3E4248),
    outlineVariant = Color(0xFF303338),
    error = Color(0xFFEF5350)
)

private val LightColorScheme = lightColorScheme(
    primary = ArchPrimary,
    onPrimary = ArchWorkspace,
    primaryContainer = ArchSelectionTint,
    onPrimaryContainer = ArchPrimary,
    secondary = ArchSecondary,
    onSecondary = ArchWorkspace,
    secondaryContainer = ArchSurfaceSubtle,
    onSecondaryContainer = ArchPrimary,
    tertiary = ArchAccent,
    onTertiary = ArchWorkspace,
    background = ArchBackground,
    onBackground = ArchPrimary,
    surface = ArchWorkspace,
    onSurface = ArchPrimary,
    surfaceVariant = ArchSurfaceSubtle,
    onSurfaceVariant = ArchSecondary,
    surfaceContainerLowest = ArchWorkspace,
    surfaceContainerLow = ArchBackground,
    surfaceContainer = ArchSurfaceSubtle,
    surfaceContainerHigh = Color(0xFFE5E7EA),
    outline = ArchSecondary,
    outlineVariant = ArchBorder,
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

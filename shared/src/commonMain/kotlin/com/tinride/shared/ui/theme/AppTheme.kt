package com.tinride.shared.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Light only: the spec defines no dark palette yet (Profile has a dark-mode switch, still to be designed)
val lightColorTheme = lightColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    primaryContainer = WarningBadgeFill,
    onPrimaryContainer = WarningBadgeText,
    secondary = Ink,
    onSecondary = Yellow,
    tertiary = BrownAccent,
    background = White,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = CardFill,
    onSurfaceVariant = Muted,
    surfaceContainer = CardFill,
    surfaceContainerHigh = CardFill,
    surfaceContainerHighest = DisabledFill,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
    onError = White,
    errorContainer = DangerBadgeFill,
    onErrorContainer = DangerBadgeText,
)

/** The theme for the phone apps (composeApp) and the desktop admin app (adminDesktop). */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorTheme,
        typography = typography,
        content = content,
    )
}

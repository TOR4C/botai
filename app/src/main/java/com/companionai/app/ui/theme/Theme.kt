package com.companionai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StudioColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = StudioObsidian,
    secondary = AccentAmber,
    onSecondary = StudioObsidian,
    error = AccentCrimson,
    onError = InkPrimary,
    background = StudioObsidian,
    onBackground = InkPrimary,
    surface = StudioSurface,
    onSurface = InkPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    outline = StudioBorder
)

@Composable
fun CompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = StudioTypography,
        content = content
    )
}

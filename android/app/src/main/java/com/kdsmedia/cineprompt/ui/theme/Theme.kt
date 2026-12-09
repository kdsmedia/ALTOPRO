package com.kdsmedia.cineprompt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CinePromptColors = darkColorScheme(
    primary = Amber500,
    onPrimary = Zinc950,
    primaryContainer = Amber500,
    onPrimaryContainer = Zinc950,
    secondary = Sky400,
    onSecondary = Zinc950,
    tertiary = Emerald400,
    onTertiary = Zinc950,
    background = Zinc950,
    onBackground = Zinc100,
    surface = Zinc900,
    onSurface = Zinc100,
    surfaceVariant = Zinc800,
    onSurfaceVariant = Zinc400,
    outline = Zinc700,
    outlineVariant = Zinc800,
    error = Rose500,
    onError = Zinc950
)

@Composable
fun CinePromptTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // The studio identity is dark-only; the parameter is kept for future light theme support.
    MaterialTheme(
        colorScheme = CinePromptColors,
        typography = CinePromptTypography,
        content = content
    )
}

package com.antoniovass.loopi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LoopiColors = darkColorScheme(
    primary = Mint,
    onPrimary = Ink,
    secondary = Violet,
    onSecondary = TextPrimary,
    background = Ink,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    outline = Outline,
    error = Coral,
)

/** Dark-only theme. */
@Composable
fun LoopiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LoopiColors,
        typography = Typography,
        content = content,
    )
}

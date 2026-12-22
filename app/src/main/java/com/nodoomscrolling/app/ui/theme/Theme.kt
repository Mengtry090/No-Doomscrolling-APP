package com.nodoomscrolling.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object FocusColors {
    val Background = Color(0xFF0B0F14)
    val Surface = Color(0xFF131A22)
    val SurfaceElevated = Color(0xFF1B2430)
    val Outline = Color(0xFF283444)

    val TextPrimary = Color(0xFFE8EEF5)
    val TextSecondary = Color(0xFF96A5B8)

    val FocusedAccent = Color(0xFF5CE1C6)
    val GraceAmber = Color(0xFFF6B756)
    val PausedCoral = Color(0xFFF27979)
    val OnAccentDark = Color(0xFF071A16)
}

private val CalmDarkColorScheme = darkColorScheme(
    primary = FocusColors.FocusedAccent,
    onPrimary = FocusColors.OnAccentDark,
    primaryContainer = Color(0xFF143832),
    onPrimaryContainer = FocusColors.FocusedAccent,
    secondary = FocusColors.GraceAmber,
    onSecondary = Color(0xFF231704),
    secondaryContainer = Color(0xFF3B2B11),
    onSecondaryContainer = FocusColors.GraceAmber,
    error = FocusColors.PausedCoral,
    onError = Color(0xFF2B0B0B),
    errorContainer = Color(0xFF3D1A1A),
    onErrorContainer = FocusColors.PausedCoral,
    background = FocusColors.Background,
    onBackground = FocusColors.TextPrimary,
    surface = FocusColors.Surface,
    onSurface = FocusColors.TextPrimary,
    surfaceVariant = FocusColors.SurfaceElevated,
    onSurfaceVariant = FocusColors.TextSecondary,
    outline = FocusColors.Outline,
)

@Composable
fun NoDoomscrollingTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CalmDarkColorScheme,
        content = content,
    )
}

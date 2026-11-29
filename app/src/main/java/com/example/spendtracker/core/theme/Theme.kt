package com.example.spendtracker.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LedgerLightColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = InkWhite,
    primaryContainer = InkPaperLight,
    onPrimaryContainer = InkBlack,
    secondary = InkDarkGray,
    onSecondary = InkWhite,
    background = InkWhite,
    onBackground = InkBlack,
    surface = InkWhite,
    onSurface = InkBlack,
    surfaceVariant = InkPaperLight,
    onSurfaceVariant = InkDarkGray,
    outline = InkDarkGray,
    outlineVariant = InkBorder
)

private val LedgerDarkColorScheme = darkColorScheme(
    primary = InkWhite,
    onPrimary = InkBlack,
    primaryContainer = InkDarkSurface,
    onPrimaryContainer = InkWhite,
    secondary = InkLightGray,
    onSecondary = InkBlack,
    background = InkDarkBackground,
    onBackground = InkDarkTextPrimary,
    surface = InkDarkBackground,
    onSurface = InkDarkTextPrimary,
    surfaceVariant = InkDarkSurface,
    onSurfaceVariant = InkDarkTextSecondary,
    outline = InkDarkTextPrimary,
    outlineVariant = InkDarkBorder
)

@Composable
fun LedgerInkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LedgerDarkColorScheme else LedgerLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LedgerTypography,
        content = content
    )
}

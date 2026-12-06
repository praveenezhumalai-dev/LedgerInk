package com.example.spendtracker.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LedgerLightColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = InkWhite,
    primaryContainer = InkPaperSecondary,
    onPrimaryContainer = InkCharcoal,
    secondary = InkCharcoal,
    onSecondary = InkWhite,
    secondaryContainer = InkPaperSecondary,
    onSecondaryContainer = InkCharcoal,
    background = InkPaperLight,
    onBackground = InkCharcoal,
    surface = InkWhite,
    onSurface = InkCharcoal,
    surfaceVariant = InkPaperSecondary,
    onSurfaceVariant = InkDarkGray,
    surfaceTint = InkWhite,
    surfaceDim = InkPaperSecondary,
    surfaceBright = InkWhite,
    surfaceContainerLowest = InkWhite,
    surfaceContainerLow = InkPaperSecondary,
    surfaceContainer = InkWhite,
    surfaceContainerHigh = InkPaperSecondary,
    surfaceContainerHighest = InkPaperSecondary,
    outline = InkDarkGray,
    outlineVariant = InkBorder,
    error = InkError,
    onError = InkWhite,
    errorContainer = InkErrorContainer,
    onErrorContainer = InkOnErrorContainer
)

private val LedgerDarkColorScheme = darkColorScheme(
    primary = InkDarkPrimary,
    onPrimary = InkDarkBackground,
    primaryContainer = InkDarkSurface,
    onPrimaryContainer = InkDarkTextPrimary,
    secondary = InkLightGray,
    onSecondary = InkBlack,
    secondaryContainer = InkDarkSurface,
    onSecondaryContainer = InkDarkTextPrimary,
    background = InkDarkBackground,
    onBackground = InkDarkTextPrimary,
    surface = InkDarkSurface,
    onSurface = InkDarkTextPrimary,
    surfaceVariant = InkDarkSurface,
    onSurfaceVariant = InkDarkTextSecondary,
    surfaceTint = InkDarkSurface,
    surfaceDim = InkDarkBackground,
    surfaceBright = InkDarkSurfaceRaised,
    surfaceContainerLowest = InkDarkBackground,
    surfaceContainerLow = InkDarkSurface,
    surfaceContainer = InkDarkSurface,
    surfaceContainerHigh = InkDarkSurfaceRaised,
    surfaceContainerHighest = InkDarkSurfaceRaised,
    outline = InkDarkTextSecondary,
    outlineVariant = InkDarkBorder,
    error = InkDarkError,
    onError = InkDarkBackground,
    errorContainer = InkDarkErrorContainer,
    onErrorContainer = InkDarkError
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

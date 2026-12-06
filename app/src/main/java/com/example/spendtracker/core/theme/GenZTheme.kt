package com.example.spendtracker.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.R
import com.example.spendtracker.domain.model.GenZFontChoice
import com.example.spendtracker.domain.model.GenZTextScale

val LocalIsGenZTheme = staticCompositionLocalOf { false }
val LocalLedgerMonoFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

// Register each bundled face once so requested weights are not aliased to the same outline.
private val SpaceGrotesk = FontFamily(
    Font(R.font.genz_space_grotesk, FontWeight.Normal)
)

private val InstrumentSans = FontFamily(
    Font(R.font.genz_instrument_sans, FontWeight.Normal)
)

private val Manrope = FontFamily(
    Font(R.font.genz_manrope, FontWeight.Normal)
)

private val DmSans = FontFamily(
    Font(R.font.genz_dm_sans, FontWeight.Normal)
)

private val PlusJakartaSans = FontFamily(
    Font(R.font.genz_plus_jakarta_sans, FontWeight.Normal)
)

private val SpaceMono = FontFamily(
    Font(R.font.genz_space_mono_regular, FontWeight.Normal),
    Font(R.font.genz_space_mono_bold, FontWeight.Bold)
)

private val GenZLightColorScheme = lightColorScheme(
    primary = Color(0xFF9E2228),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD7),
    onPrimaryContainer = Color(0xFF68000E),
    secondary = Color(0xFF43474F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFE2EC),
    onSecondaryContainer = Color(0xFF181C22),
    tertiary = Color(0xFF2B3139),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDEE2ED),
    onTertiaryContainer = Color(0xFF171C24),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF4F5F7),
    onBackground = Color(0xFF14161B),
    surface = Color(0xFFF4F5F7),
    onSurface = Color(0xFF14161B),
    surfaceVariant = Color(0xFFDCDEE4),
    onSurfaceVariant = Color(0xFF43474F),
    surfaceTint = Color(0xFFF4F5F7),
    surfaceDim = Color(0xFFD7D9DE),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECEDF0),
    surfaceContainer = Color(0xFFE4E6EB),
    surfaceContainerHigh = Color(0xFFDCDEE4),
    surfaceContainerHighest = Color(0xFFD4D7DF),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFB8BCC4),
    inverseSurface = Color(0xFF191C20),
    inverseOnSurface = Color(0xFFE2E2E8),
    inversePrimary = Color(0xFFFFB3AF)
)

private val GenZDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB3AF),
    onPrimary = Color(0xFF68000E),
    primaryContainer = Color(0xFF9E2228),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFC3C6D0),
    onSecondary = Color(0xFF2C3138),
    secondaryContainer = Color(0xFF43474F),
    onSecondaryContainer = Color(0xFFE2E2E8),
    tertiary = Color(0xFFD4D7DF),
    onTertiary = Color(0xFF14161B),
    tertiaryContainer = Color(0xFF37393E),
    onTertiaryContainer = Color(0xFFE2E2E8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E8),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E8),
    surfaceVariant = Color(0xFF282A2F),
    onSurfaceVariant = Color(0xFFA8ABB4),
    surfaceTint = Color(0xFF111318),
    surfaceDim = Color(0xFF111318),
    surfaceBright = Color(0xFF37393E),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFF3D4047),
    inverseSurface = Color(0xFFE2E2E8),
    inverseOnSurface = Color(0xFF191C20),
    inversePrimary = Color(0xFF9E2228)
)

private fun genZTypography(fontChoice: GenZFontChoice, boldText: Boolean): Typography {
    val displayFont = when (fontChoice) {
        GenZFontChoice.BRAND_PAIRING,
        GenZFontChoice.SPACE_GROTESK -> SpaceGrotesk
        GenZFontChoice.INSTRUMENT_SANS -> InstrumentSans
        GenZFontChoice.MANROPE -> Manrope
        GenZFontChoice.DM_SANS -> DmSans
        GenZFontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSans
        GenZFontChoice.SYSTEM_SANS -> FontFamily.SansSerif
        GenZFontChoice.SERIF -> FontFamily.Serif
    }
    val textFont = when (fontChoice) {
        GenZFontChoice.BRAND_PAIRING,
        GenZFontChoice.INSTRUMENT_SANS -> InstrumentSans
        GenZFontChoice.SPACE_GROTESK -> SpaceGrotesk
        GenZFontChoice.MANROPE -> Manrope
        GenZFontChoice.DM_SANS -> DmSans
        GenZFontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSans
        GenZFontChoice.SYSTEM_SANS -> FontFamily.SansSerif
        GenZFontChoice.SERIF -> FontFamily.Serif
    }
    val titleWeight = if (boldText) FontWeight.Bold else FontWeight.SemiBold
    val bodyWeight = if (boldText) FontWeight.SemiBold else FontWeight.Medium
    val labelWeight = if (boldText) FontWeight.Bold else FontWeight.SemiBold

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            letterSpacing = (-0.6).sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.4).sp
        ),
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.3).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.3).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.1).sp
        ),
        titleLarge = TextStyle(
            fontFamily = textFont,
            fontWeight = titleWeight,
            fontSize = 16.sp,
            lineHeight = 22.sp
        ),
        titleMedium = TextStyle(
            fontFamily = textFont,
            fontWeight = titleWeight,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        titleSmall = TextStyle(
            fontFamily = textFont,
            fontWeight = titleWeight,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = textFont,
            fontWeight = bodyWeight,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = textFont,
            fontWeight = bodyWeight,
            fontSize = 13.sp,
            lineHeight = 19.sp
        ),
        bodySmall = TextStyle(
            fontFamily = textFont,
            fontWeight = bodyWeight,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.1.sp
        ),
        labelLarge = TextStyle(
            fontFamily = textFont,
            fontWeight = labelWeight,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.2.sp
        ),
        labelMedium = TextStyle(
            fontFamily = textFont,
            fontWeight = labelWeight,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.3.sp
        ),
        labelSmall = TextStyle(
            fontFamily = textFont,
            fontWeight = labelWeight,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.3.sp
        )
    )
}

private val GenZShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GenZTheme(
    darkTheme: Boolean,
    fontChoice: GenZFontChoice = GenZFontChoice.BRAND_PAIRING,
    textScale: GenZTextScale = GenZTextScale.STANDARD,
    boldText: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, textScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * textScale.percent / 100f
        )
    }
    val typography = remember(fontChoice, boldText) { genZTypography(fontChoice, boldText) }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalIsGenZTheme provides true,
        LocalLedgerMonoFontFamily provides SpaceMono
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) GenZDarkColorScheme else GenZLightColorScheme,
            typography = typography,
            shapes = GenZShapes,
            content = content
        )
    }
}

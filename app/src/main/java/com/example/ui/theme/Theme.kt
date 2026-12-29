package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ButcherCrimson,
    onPrimary = Color.White,
    primaryContainer = ButcherCrimsonContainer,
    onPrimaryContainer = OnButcherCrimsonContainer,
    secondary = SmokedGold,
    onSecondary = Color.White,
    secondaryContainer = SmokedGoldContainer,
    onSecondaryContainer = OnSmokedGoldContainer,
    tertiary = HerbGreen,
    onTertiary = Color.White,
    tertiaryContainer = HerbGreenContainer,
    onTertiaryContainer = OnHerbGreenContainer,
    background = ParchmentBg,
    onBackground = EspressoInk,
    surface = IvorySurface,
    onSurface = EspressoInk,
    surfaceVariant = IvorySurfaceLow,
    onSurfaceVariant = EspressoMuted,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = IvorySurfaceLow,
    surfaceContainer = IvorySurfaceLow,
    surfaceContainerHigh = IvorySurfaceHigh,
    surfaceContainerHighest = IvorySurfaceHigh,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = CoralRust,
    onError = Color.White,
    errorContainer = CoralRustContainer,
    onErrorContainer = OnButcherCrimsonContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkCrimsonPrimary,
    onPrimary = Color(0xFF3E0407),
    primaryContainer = DarkCrimsonContainer,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = SmokedGoldLight,
    onSecondary = Color(0xFF3B2400),
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = Color(0xFFFFDEA8),
    tertiary = DarkHerbGreen,
    onTertiary = Color(0xFF00381F),
    tertiaryContainer = DarkHerbContainer,
    onTertiaryContainer = Color(0xFFB3F2CE),
    background = DarkEspressoBg,
    onBackground = DarkParchmentInk,
    surface = DarkEspressoSurface,
    onSurface = DarkParchmentInk,
    surfaceVariant = DarkEspressoSurfaceLow,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = DarkEspressoBg,
    surfaceContainerLow = DarkEspressoSurface,
    surfaceContainer = DarkEspressoSurfaceLow,
    surfaceContainerHigh = DarkEspressoSurfaceHigh,
    surfaceContainerHighest = DarkEspressoSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF392E2A),
    error = Color(0xFFFF897D),
    onError = Color(0xFF4A0C06),
    errorContainer = DarkRustContainer,
    onErrorContainer = Color(0xFFFFDAD6),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun AbuGhalyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // Enforce RTL layout direction for Arabic UI across all device locales
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

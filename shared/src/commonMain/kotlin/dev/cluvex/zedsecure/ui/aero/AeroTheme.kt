package dev.cluvex.zedsecure.ui.aero

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Light lavender and purple color scheme used for the whole app while the
 * Aero design is selected. Aero stays light even when the system uses dark
 * mode, so every screen matches the Aero home screen.
 */
fun aeroColorScheme(): ColorScheme = lightColorScheme(
    primary = Color(0xFF6A4BFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE7FF),
    onPrimaryContainer = Color(0xFF2B1B7A),
    inversePrimary = Color(0xFFC7BAFF),
    secondary = Color(0xFF0EA5E9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F6FE),
    onSecondaryContainer = Color(0xFF0B3A52),
    tertiary = Color(0xFF16A34A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF0F3D22),
    background = Color(0xFFF6F3FF),
    onBackground = Color(0xFF1E1A2E),
    surface = Color.White,
    onSurface = Color(0xFF1E1A2E),
    surfaceVariant = Color(0xFFF1ECFF),
    onSurfaceVariant = Color(0xFF8B85A3),
    surfaceTint = Color(0xFF6A4BFF),
    inverseSurface = Color(0xFF1E1A2E),
    inverseOnSurface = Color(0xFFF8F6FF),
    error = Color(0xFFE5484D),
    onError = Color.White,
    errorContainer = Color(0xFFFDE4E5),
    onErrorContainer = Color(0xFF7A1216),
    outline = Color(0xFFD9D1F5),
    outlineVariant = Color(0xFFE9E3FA),
    scrim = Color(0xFF1E1A2E),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFEFEAFF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF8FF),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF1ECFF),
)

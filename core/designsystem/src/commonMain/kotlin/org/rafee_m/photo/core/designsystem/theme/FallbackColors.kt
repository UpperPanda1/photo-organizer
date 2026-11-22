package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Fixed palette used when wallpaper-based colour is unavailable (Android 8-11) or switched off.
// Generated from the seed colour #386A20 (green). To re-skin the app, generate a new set with the
// Material Theme Builder and replace the values below; role names must stay the same.

internal val FallbackLightColors = lightColorScheme(
    primary = Color(0xFF386A20),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB8F397),
    onPrimaryContainer = Color(0xFF042100),
    inversePrimary = Color(0xFF9DD67D),
    secondary = Color(0xFF55624C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E7CB),
    onSecondaryContainer = Color(0xFF131F0D),
    tertiary = Color(0xFF386666),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBBEBEB),
    onTertiaryContainer = Color(0xFF002020),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDFDF5),
    onBackground = Color(0xFF1A1C18),
    surface = Color(0xFFFDFDF5),
    onSurface = Color(0xFF1A1C18),
    surfaceVariant = Color(0xFFE0E4D6),
    onSurfaceVariant = Color(0xFF44483E),
    inverseSurface = Color(0xFF2F312C),
    inverseOnSurface = Color(0xFFF1F1EA),
    outline = Color(0xFF74796D),
    outlineVariant = Color(0xFFC4C8BA),
    // Dim and bright follow this palette's own neutral tones (87 and 98; dark: 6 and 24), added after the rest.
    surfaceDim = Color(0xFFDCDCD5),
    surfaceBright = Color(0xFFFDFDF5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7EF),
    surfaceContainer = Color(0xFFF1F1EA),
    surfaceContainerHigh = Color(0xFFEBEBE4),
    surfaceContainerHighest = Color(0xFFE6E6DE),
)

internal val FallbackDarkColors = darkColorScheme(
    primary = Color(0xFF9DD67D),
    onPrimary = Color(0xFF0B3900),
    primaryContainer = Color(0xFF205107),
    onPrimaryContainer = Color(0xFFB8F397),
    inversePrimary = Color(0xFF386A20),
    secondary = Color(0xFFBDCBB0),
    onSecondary = Color(0xFF283420),
    secondaryContainer = Color(0xFF3E4A35),
    onSecondaryContainer = Color(0xFFD9E7CB),
    tertiary = Color(0xFFA0CFCF),
    onTertiary = Color(0xFF003737),
    tertiaryContainer = Color(0xFF1E4E4E),
    onTertiaryContainer = Color(0xFFBBEBEB),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF12140F),
    onBackground = Color(0xFFE3E3DC),
    surface = Color(0xFF12140F),
    onSurface = Color(0xFFE3E3DC),
    surfaceVariant = Color(0xFF44483E),
    onSurfaceVariant = Color(0xFFC4C8BA),
    inverseSurface = Color(0xFFE3E3DC),
    inverseOnSurface = Color(0xFF2F312C),
    outline = Color(0xFF8E9288),
    outlineVariant = Color(0xFF44483E),
    surfaceDim = Color(0xFF12140F),
    surfaceBright = Color(0xFF383A35),
    surfaceContainerLowest = Color(0xFF0D0F0A),
    surfaceContainerLow = Color(0xFF1A1C18),
    surfaceContainer = Color(0xFF1E201C),
    surfaceContainerHigh = Color(0xFF292B26),
    surfaceContainerHighest = Color(0xFF333631),
)

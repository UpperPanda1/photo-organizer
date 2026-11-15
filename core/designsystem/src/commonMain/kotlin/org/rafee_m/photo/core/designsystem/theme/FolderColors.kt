package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Background and text colour of one folder tile. */
data class FolderColors(val container: Color, val content: Color)

// Eight clearly different hues. They are pulled towards the current theme (and wallpaper) colours below,
// so the tray looks part of the palette rather than a rainbow on top of it.
private val Hues = listOf(
    Color(0xFF4285F4), // blue
    Color(0xFFE8710A), // orange
    Color(0xFF12B5CB), // teal
    Color(0xFFD01884), // magenta
    Color(0xFF1E8E3E), // green
    Color(0xFF9334E6), // purple
    Color(0xFFF9AB00), // amber
    Color(0xFFD93025), // red
)
private const val HARMONIZE = 0.15f
private const val LIGHT_CONTAINER_TINT = 0.25f
private const val DARK_CONTAINER_TINT = 0.35f
private const val CONTENT_TINT = 0.55f
private const val DARK_CONTENT_TINT = 0.27f
private const val LIGHT_THRESHOLD = 0.5f

/** Colours for the folder with palette index [index] (any non-negative number; the palette repeats). */
@Composable
@ReadOnlyComposable
fun folderColors(index: Int): FolderColors {
    val scheme = MaterialTheme.colorScheme
    val hue = lerp(Hues[index.mod(Hues.size)], scheme.primary, HARMONIZE)
    val light = scheme.surface.luminance() > LIGHT_THRESHOLD
    val container = lerp(scheme.surfaceContainerHigh, hue, if (light) LIGHT_CONTAINER_TINT else DARK_CONTAINER_TINT)
    val content = lerp(scheme.onSurface, hue, if (light) CONTENT_TINT else DARK_CONTENT_TINT)
    return FolderColors(container, content)
}

/** The strong version of a folder's colour, for small marks such as a dot. */
@Composable
@ReadOnlyComposable
fun folderAccent(index: Int): Color = lerp(Hues[index.mod(Hues.size)], MaterialTheme.colorScheme.primary, HARMONIZE)

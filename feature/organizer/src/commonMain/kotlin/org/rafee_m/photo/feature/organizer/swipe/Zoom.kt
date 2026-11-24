package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.util.lerp

/** The most the full-screen viewer zooms in (the photo is decoded at twice the screen, see `FullScreenViewer`). */
internal const val MAX_ZOOM = 5f

/** Where a double tap zooms in to. */
internal const val DOUBLE_TAP_ZOOM = 2.5f

/** Below this a double tap counts as "at fit" and zooms in. */
private const val FIT_TOLERANCE = 1.05f

/**
 * How the full-screen photo is zoomed: [scale] (1 = fitted to the screen) about the screen's centre, then moved by
 * [offset] (pixels, from the centre). Pure: the gestures compute the next value, the graphics layer draws it.
 */
internal data class Zoom(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    /**
     * After a pinch by [factor] about [centroid] (from the centre) and a move by [pan]: the image point under the
     * fingers stays under them, the scale stays between 1 and [MAX_ZOOM], and the image never leaves an edge of
     * [screen] uncovered where it is larger than the screen ([fitted] is its size at scale 1).
     */
    fun transformed(centroid: Offset, pan: Offset, factor: Float, screen: Size, fitted: Size): Zoom {
        val next = (scale * factor).coerceIn(1f, MAX_ZOOM)
        val applied = next / scale
        return Zoom(next, centroid - (centroid - offset) * applied + pan).clamped(screen, fitted)
    }

    /** A double tap at [point] (from the centre): zooms in on it from fit, otherwise back to fit. */
    fun doubleTapped(point: Offset, screen: Size, fitted: Size): Zoom = if (scale < FIT_TOLERANCE) {
        transformed(point, Offset.Zero, DOUBLE_TAP_ZOOM / scale, screen, fitted)
    } else {
        Zoom()
    }

    private fun clamped(screen: Size, fitted: Size): Zoom {
        val spareX = ((fitted.width * scale - screen.width) / 2).coerceAtLeast(0f)
        val spareY = ((fitted.height * scale - screen.height) / 2).coerceAtLeast(0f)
        // + 0f turns -0.0 (what coerceIn(-0f, 0f) gives below the range) into 0.0, so equal zooms compare equal.
        return copy(offset = Offset(offset.x.coerceIn(-spareX, spareX) + 0f, offset.y.coerceIn(-spareY, spareY) + 0f))
    }
}

/** The zoom [fraction] of the way from [start] to [stop] (for the double-tap animation). */
internal fun lerp(start: Zoom, stop: Zoom, fraction: Float) = Zoom(
    scale = lerp(start.scale, stop.scale, fraction),
    offset = androidx.compose.ui.geometry.lerp(start.offset, stop.offset, fraction),
)

/** The size of an image of [intrinsic] size fitted inside [screen] (ContentScale.Fit); [screen] when unknown. */
internal fun fittedSize(intrinsic: Size, screen: Size): Size {
    if (intrinsic == Size.Unspecified || intrinsic.width <= 0f || intrinsic.height <= 0f) return screen
    val factor = minOf(screen.width / intrinsic.width, screen.height / intrinsic.height)
    return Size(intrinsic.width * factor, intrinsic.height * factor)
}

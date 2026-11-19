package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.ui.geometry.Offset

/**
 * Whether a dragged card is being carried to the folder tray, and so shown as a small preview beside the finger.
 * True once the card is dragged [threshold] of its height towards the tray, once the finger leaves the card area
 * on the tray's side, or while the finger is over the tray ([overTray]). [dragY] is the card's vertical drag
 * (negative = up); [fingerY], [cardTop] and [cardBottom] are in the same (root) coordinates. Dragging away from
 * the tray never carries.
 */
@Suppress("LongParameterList")
fun isCarried(
    dragY: Float,
    fingerY: Float,
    cardTop: Float,
    cardBottom: Float,
    threshold: Float,
    trayAtBottom: Boolean,
    overTray: Boolean,
): Boolean {
    val towardTray = if (trayAtBottom) dragY else -dragY
    val pastCard = if (trayAtBottom) fingerY > cardBottom else fingerY < cardTop
    return overTray || pastCard || towardTray >= threshold * (cardBottom - cardTop)
}

/**
 * Top-left corner of a carried preview of [width] x [height], placed beside the [finger] on the side away from the
 * tray so the folder under the finger stays visible: with the tray on top, the preview's top-right corner is one
 * [gap] left of and below the finger; with the tray at the bottom, its bottom-right corner is one [gap] left of
 * and above it. Kept within [minX]..[maxX] horizontally; it stays clear of the finger vertically either way.
 */
@Suppress("LongParameterList")
fun carriedTopLeft(
    finger: Offset,
    width: Float,
    height: Float,
    gap: Float,
    trayAtBottom: Boolean,
    minX: Float,
    maxX: Float,
): Offset {
    val x = (finger.x - gap - width).coerceIn(minX, (maxX - width).coerceAtLeast(minX))
    val y = if (trayAtBottom) finger.y - gap - height else finger.y + gap
    return Offset(x, y)
}

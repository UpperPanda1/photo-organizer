package org.rafee_m.photo.feature.organizer.swipe

import kotlin.math.abs

/**
 * The length a swipe up or down is measured against: the card's [height], or its [width] with [sameDistanceUpDown]
 * (then every direction counts at the same finger distance).
 */
fun upDownSpan(width: Float, height: Float, sameDistanceUpDown: Boolean): Float =
    if (sameDistanceUpDown) width else height

/** What a finished drag of the top card means. */
enum class SwipeOutcome { KEEP, DELETE, SKIP, UNDO, NONE }

/**
 * Decides what a drag that ended at ([dx], [dy]) with velocity ([vx], [vy]) means, for a card of [width] x
 * [height]. The larger of the two movements picks the axis; along it, passing [threshold] (a fraction of the card)
 * or flicking faster than [flingVelocity] in the same direction counts. Right = keep, left = delete (reversed
 * with [swapDirections]); up = skip, down = undo. All values in pixels (per second).
 */
@Suppress("LongParameterList")
fun swipeOutcome(
    dx: Float,
    dy: Float,
    vx: Float,
    vy: Float,
    width: Float,
    height: Float,
    threshold: Float,
    flingVelocity: Float,
    swapDirections: Boolean = false,
): SwipeOutcome {
    val horizontal = abs(dx) >= abs(dy)
    val distance = if (horizontal) dx else dy
    val speed = if (horizontal) vx else vy
    val limit = (if (horizontal) width else height) * threshold
    val passed = abs(distance) > limit || (abs(speed) > flingVelocity && speed * distance > 0)
    return when {
        !passed || distance == 0f -> SwipeOutcome.NONE
        horizontal -> if ((distance > 0) != swapDirections) SwipeOutcome.KEEP else SwipeOutcome.DELETE
        distance < 0 -> SwipeOutcome.SKIP
        else -> SwipeOutcome.UNDO
    }
}

package org.rafee_m.photo.feature.organizer.swipe

import kotlin.test.Test
import kotlin.test.assertEquals

class SwipeOutcomeTest {
    private fun outcome(dx: Float, dy: Float, vx: Float = 0f, vy: Float = 0f, swap: Boolean = false) =
        swipeOutcome(dx, dy, vx, vy, width = 1000f, height = 2000f, threshold = 0.3f, flingVelocity = 1500f, swap)

    @Test
    fun longDragsPickTheirDirection() {
        assertEquals(SwipeOutcome.KEEP, outcome(dx = 301f, dy = 50f))
        assertEquals(SwipeOutcome.DELETE, outcome(dx = -301f, dy = -50f))
        assertEquals(SwipeOutcome.SKIP, outcome(dx = 10f, dy = -601f))
        assertEquals(SwipeOutcome.UNDO, outcome(dx = -10f, dy = 601f))
    }

    @Test
    fun shortSlowDragsSnapBack() {
        assertEquals(SwipeOutcome.NONE, outcome(dx = 299f, dy = 0f))
        assertEquals(SwipeOutcome.NONE, outcome(dx = 0f, dy = -599f), "vertical threshold uses the height")
        assertEquals(SwipeOutcome.NONE, outcome(dx = 0f, dy = 0f, vx = 5000f))
    }

    @Test
    fun quickFlicksCountOnlyInTheDirectionMoved() {
        assertEquals(SwipeOutcome.KEEP, outcome(dx = 40f, dy = 0f, vx = 1600f))
        assertEquals(SwipeOutcome.NONE, outcome(dx = 40f, dy = 0f, vx = -1600f), "flicked back: no swipe")
        assertEquals(SwipeOutcome.SKIP, outcome(dx = 0f, dy = -40f, vy = -1600f))
    }

    @Test
    fun swappedDirectionsExchangeKeepAndDeleteOnly() {
        assertEquals(SwipeOutcome.DELETE, outcome(dx = 400f, dy = 0f, swap = true))
        assertEquals(SwipeOutcome.KEEP, outcome(dx = -400f, dy = 0f, swap = true))
        assertEquals(SwipeOutcome.SKIP, outcome(dx = 0f, dy = -700f, swap = true))
    }
}

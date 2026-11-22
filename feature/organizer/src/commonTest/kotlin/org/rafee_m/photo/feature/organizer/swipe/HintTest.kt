package org.rafee_m.photo.feature.organizer.swipe

import org.rafee_m.photo.core.session.Decision
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** How strongly each drag hint shows, including the resting hint of a reopened (already decided) photo. */
class HintTest {
    // A 1000 × 2000 card; hints reach full strength at a third of the card (HINT_GAIN 3).
    private fun alpha(direction: HintDirection?, dx: Float = 0f, dy: Float = 0f, resting: Float = 0f) =
        hintAlpha(direction, dx = dx, dy = dy, width = 1000f, height = 2000f, resting = resting)

    @Test
    fun anUndecidedPhotoShowsOnlyTheHintOfTheWayItIsDragged() {
        assertEquals(0f, alpha(HintDirection.RIGHT))
        assertEquals(0.3f, alpha(HintDirection.RIGHT, dx = 100f), 0.001f)
        assertEquals(0f, alpha(HintDirection.LEFT, dx = 100f))
        assertEquals(1f, alpha(HintDirection.RIGHT, dx = 600f))
        assertEquals(0.3f, alpha(HintDirection.UP, dy = -200f), 0.001f)
        assertEquals(0f, alpha(HintDirection.RIGHT, dx = 100f, dy = -200f), "the larger movement wins")
    }

    @Test
    fun theRestingHintOfAReopenedPhotoContinuesWhenDraggedItsWay() {
        assertEquals(RESTING_HINT, alpha(HintDirection.RIGHT, resting = RESTING_HINT), "shown at rest")
        assertEquals(RESTING_HINT, alpha(HintDirection.RIGHT, dx = 50f, resting = RESTING_HINT), "never dips")
        assertEquals(0.6f, alpha(HintDirection.RIGHT, dx = 200f, resting = RESTING_HINT), 0.001f)
        assertEquals(1f, alpha(HintDirection.RIGHT, dx = 600f, resting = RESTING_HINT))
    }

    @Test
    fun theRestingHintFadesAsAnotherHintAppears() {
        assertEquals(RESTING_HINT * 0.4f, alpha(HintDirection.RIGHT, dx = -200f, resting = RESTING_HINT), 0.001f)
        assertEquals(0f, alpha(HintDirection.RIGHT, dx = -400f, resting = RESTING_HINT))
        assertEquals(RESTING_HINT * 0.4f, alpha(HintDirection.RIGHT, dy = 400f, resting = RESTING_HINT), 0.001f)
        // A hint with no direction of its own (a pending move) only fades.
        assertEquals(RESTING_HINT, alpha(null, resting = RESTING_HINT))
        assertEquals(RESTING_HINT * 0.4f, alpha(null, dx = 200f, resting = RESTING_HINT), 0.001f)
    }

    @Test
    fun theRestingHintIsTheOneOfThePhotosDecision() {
        assertEquals(HintDirection.RIGHT, restingHint(Decision.KEEP, swapDirections = false))
        assertEquals(HintDirection.LEFT, restingHint(Decision.DELETE, swapDirections = false))
        assertEquals(HintDirection.LEFT, restingHint(Decision.KEEP, swapDirections = true))
        assertEquals(HintDirection.RIGHT, restingHint(Decision.DELETE, swapDirections = true))
        assertNull(restingHint(Decision.MOVE, swapDirections = false))
        assertNull(restingHint(Decision.UNDECIDED, swapDirections = false))
    }
}

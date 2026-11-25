package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

/** The full-screen viewer's zoom: about the fingers, never past the image's edges. Offsets are from the centre. */
class ZoomTest {
    // A 1000 × 2000 screen showing a landscape photo fitted to 1000 × 500.
    private val screen = Size(1000f, 2000f)
    private val photo = Size(1000f, 500f)

    private fun assertNear(expected: Offset, actual: Offset) {
        assertEquals(expected.x, actual.x, 0.01f, "x")
        assertEquals(expected.y, actual.y, 0.01f, "y")
    }

    @Test
    fun thePointUnderTheFingersStaysUnderThemWhileZooming() {
        val focus = Offset(300f, 0f) // from the centre
        val zoomed = Zoom().transformed(focus, pan = Offset.Zero, factor = 2f, screen, photo)
        assertEquals(2f, zoomed.scale)
        // The image point under the focus, (focus - offset) / scale, is the same before (focus) and after.
        assertNear(focus, (focus - zoomed.offset) / zoomed.scale)
    }

    @Test
    fun panStopsAtTheImagesEdges() {
        val zoomed = Zoom(scale = 2f).transformed(Offset.Zero, pan = Offset(5000f, 5000f), factor = 1f, screen, photo)
        // 2000 × 1000 shown on 1000 × 2000: 500 px to spare sideways, none up and down (the photo is shorter).
        assertNear(Offset(500f, 0f), zoomed.offset)
    }

    @Test
    fun zoomStaysBetweenFitAndTheMaximum() {
        assertEquals(1f, Zoom().transformed(Offset.Zero, Offset.Zero, factor = 0.2f, screen, photo).scale)
        assertEquals(MAX_ZOOM, Zoom(scale = 4f).transformed(Offset.Zero, Offset.Zero, factor = 3f, screen, photo).scale)
    }

    @Test
    fun atFitTheImageIsCentredAndCannotBeMoved() {
        val moved = Zoom().transformed(Offset.Zero, pan = Offset(200f, -300f), factor = 1f, screen, photo)
        assertEquals(Zoom(), moved)
    }

    @Test
    fun doubleTapZoomsInOnTheTappedPointAndBackOut() {
        val zoomedIn = Zoom().doubleTapped(Offset(400f, 0f), screen, photo)
        assertEquals(DOUBLE_TAP_ZOOM, zoomedIn.scale)
        // The tapped point would move to -600 sideways; the edge allows at most 750 (2500 - 1000) / 2.
        assertNear(Offset(-600f, 0f), zoomedIn.offset)
        assertEquals(Zoom(), zoomedIn.doubleTapped(Offset(400f, 0f), screen, photo))
    }

    @Test
    fun aStepBetweenTwoZoomsBlendsScaleAndOffset() {
        val halfway = lerp(Zoom(), Zoom(scale = 3f, offset = Offset(100f, 0f)), 0.5f)
        assertEquals(Zoom(scale = 2f, offset = Offset(50f, 0f)), halfway)
    }
}

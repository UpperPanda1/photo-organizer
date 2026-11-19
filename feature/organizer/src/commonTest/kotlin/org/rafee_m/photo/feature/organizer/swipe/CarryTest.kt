package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** When a dragged card turns into the small carried preview, and where that preview sits. */
class CarryTest {
    // A card from y = 300 to y = 1300 (height 1000), carry line at 45 %.
    private fun carried(dragY: Float, fingerY: Float = 800f, trayAtBottom: Boolean = false, overTray: Boolean = false) =
        isCarried(
            dragY = dragY,
            fingerY = fingerY,
            cardTop = 300f,
            cardBottom = 1300f,
            threshold = 0.45f,
            trayAtBottom = trayAtBottom,
            overTray = overTray,
        )

    @Test
    fun draggedUpToTheCarryLineWithTheTrayOnTop() {
        assertFalse(carried(dragY = -449f))
        assertTrue(carried(dragY = -450f))
    }

    @Test
    fun draggedDownToTheCarryLineWithTheTrayAtTheBottom() {
        assertFalse(carried(dragY = 449f, trayAtBottom = true))
        assertTrue(carried(dragY = 450f, trayAtBottom = true))
    }

    @Test
    fun onlyTheDirectionOfTheTrayCounts() {
        assertFalse(carried(dragY = 900f))
        assertFalse(carried(dragY = -900f, trayAtBottom = true))
    }

    @Test
    fun aFingerPastTheCardOnTheTraysSideCarriesEvenAfterAShortDrag() {
        assertTrue(carried(dragY = -100f, fingerY = 299f))
        assertFalse(carried(dragY = -100f, fingerY = 300f))
        assertTrue(carried(dragY = 100f, fingerY = 1301f, trayAtBottom = true))
        // Past the other edge: no.
        assertFalse(carried(dragY = 100f, fingerY = 1301f))
        assertFalse(carried(dragY = -100f, fingerY = 299f, trayAtBottom = true))
    }

    @Test
    fun overTheTrayAlwaysCarries() {
        assertTrue(carried(dragY = 0f, overTray = true))
        assertTrue(carried(dragY = 0f, overTray = true, trayAtBottom = true))
    }

    private fun topLeft(finger: Offset, trayAtBottom: Boolean, minX: Float = 0f) = carriedTopLeft(
        finger = finger,
        width = 100f,
        height = 150f,
        gap = 20f,
        trayAtBottom = trayAtBottom,
        minX = minX,
        maxX = 1000f,
    )

    @Test
    fun withTheTrayOnTopThePreviewHangsBelowLeftOfTheFinger() {
        // Top-right corner one gap left of and one gap below the finger.
        assertEquals(Offset(380f - 100f, 520f), topLeft(Offset(400f, 500f), trayAtBottom = false))
    }

    @Test
    fun withTheTrayAtTheBottomThePreviewSitsAboveLeftOfTheFinger() {
        // Bottom-right corner one gap left of and one gap above the finger.
        assertEquals(Offset(280f, 480f - 150f), topLeft(Offset(400f, 500f), trayAtBottom = true))
    }

    @Test
    fun nearTheLeftEdgeThePreviewStaysOnScreenAndStillClearOfTheFinger() {
        val finger = Offset(50f, 500f)
        val top = topLeft(finger, trayAtBottom = false, minX = 10f)
        assertEquals(Offset(10f, 520f), top)
        assertTrue(top.y > finger.y) // below the finger: the tile under it stays visible
        val bottom = topLeft(finger, trayAtBottom = true, minX = 10f)
        assertTrue(bottom.y + 150f < finger.y) // above it
    }
}

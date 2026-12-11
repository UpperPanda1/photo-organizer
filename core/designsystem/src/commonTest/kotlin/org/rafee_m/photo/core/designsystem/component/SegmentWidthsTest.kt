package org.rafee_m.photo.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Widths are in dp; each list holds the labels' own widths, without padding or the check mark. */
class SegmentWidthsTest {
    private fun assertClose(expected: List<Float>, actual: List<Float>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 0.01f, "expected $expected but was $actual") }
    }

    @Test
    fun labelsThatFitAnEqualShareWithFullPaddingGetEqualWidths() {
        assertClose(listOf(100f, 100f, 100f), segmentWidths(listOf(10f, 50f, 20f), available = 300f))
    }

    @Test
    fun aLongLabelTakesRoomFromShortOnesKeepingFullPaddingWhenThereIsRoom() {
        // 60 + 50 is more than a third of 300; every label with full padding still fits the row.
        assertClose(listOf(126.67f, 86.67f, 86.67f), segmentWidths(listOf(60f, 20f, 20f), available = 300f))
    }

    @Test
    fun spaceFreedDateAndSetSizeAllFitWithTheCheckMarkOnA360DpPhone() {
        // "Space freed", "Date", "Set size" in a 295 dp row: too wide with full padding, fine with less.
        val labels = listOf(73f, 33f, 55f)
        val widths = segmentWidths(labels, available = 295f)
        assertEquals(295f, widths.sum(), 0.01f)
        assertTrue(widths[1] < 295f / 3, "Date gives way: $widths")
        labels.zip(widths).forEach { (label, width) ->
            assertTrue(segmentLabelRoom(width, selected = true) >= label, "$label fits ticked in $width: $widths")
        }
    }

    @Test
    fun withTooLittleRoomEachGetsItsShareOfWhatThereIs() {
        // Needs with little padding: 150, 50, 70 (270) for 150.
        assertClose(listOf(83.33f, 27.78f, 38.89f), segmentWidths(listOf(120f, 20f, 40f), available = 150f))
    }

    @Test
    fun noRoomAtAllIsShared() {
        assertClose(listOf(0f, 0f), segmentWidths(listOf(10f, 20f), available = 0f))
    }

    @Test
    fun anUnselectedLabelHasTheCheckMarksRoomToo() {
        // The button centres an unselected label over the check mark's empty room.
        assertEquals(96f, segmentLabelRoom(100f, selected = false), 0.01f)
        assertEquals(70f, segmentLabelRoom(100f, selected = true), 0.01f)
    }
}

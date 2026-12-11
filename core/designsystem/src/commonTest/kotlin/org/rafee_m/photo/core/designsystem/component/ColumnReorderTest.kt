package org.rafee_m.photo.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColumnReorderTest {
    private val keys = listOf("A", "B", "C")

    /** Rows 100 px high with 10 px gaps: A at 0, B at 110, C at 220. */
    private fun placed() = ColumnReorder<String>().apply {
        keys.forEachIndexed { i, key -> placed(key, i * 110f, 100) }
    }

    @Test
    fun aRowTakesItsNeighboursPlaceOnlyPastTheNeighboursMiddle() {
        val reorder = placed()
        reorder.start("A", keys)
        reorder.drag(105f)
        assertEquals(keys, reorder.shown(keys))
        reorder.drag(10f)
        assertEquals(listOf("B", "A", "C"), reorder.shown(keys))
        assertEquals(5f, reorder.offset, "drawn from its new slot")
        reorder.drag(110f)
        assertEquals(listOf("B", "C", "A"), reorder.shown(keys))
        assertEquals(listOf("B", "C", "A"), reorder.end(keys))
    }

    @Test
    fun draggingUpAndBackReportsNothing() {
        val reorder = placed()
        reorder.start("C", keys)
        reorder.drag(-120f)
        assertEquals(listOf("A", "C", "B"), reorder.shown(keys))
        reorder.drag(125f)
        assertEquals(keys, reorder.shown(keys))
        assertNull(reorder.end(keys))
    }

    @Test
    fun theNewOrderStaysShownUntilTheDataShowsIt() {
        val reorder = placed()
        reorder.start("A", keys)
        reorder.drag(120f)
        reorder.end(keys)
        reorder.settle(keys) // the saved order has not arrived yet
        assertEquals(listOf("B", "A", "C"), reorder.shown(keys))
        reorder.settle(listOf("B", "A", "C"))
        // Later changes from elsewhere show as they come.
        assertEquals(listOf("C", "A", "B"), reorder.shown(listOf("C", "A", "B")))
    }

    @Test
    fun aDragPastTheEndsChangesNothing() {
        val reorder = placed()
        reorder.start("A", keys)
        reorder.drag(-300f)
        assertEquals(keys, reorder.shown(keys))
        assertNull(reorder.end(keys))
    }
}

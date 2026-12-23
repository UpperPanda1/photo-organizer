package org.rafee_m.photo.core.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SortOrderTest {
    private fun item(id: Long, name: String, size: Long, taken: Long, modified: Long) =
        SessionItem(id, "/p/$name", name, size, taken, modified, MediaType.PHOTO)

    private val items = listOf(
        item(1, "b.jpg", size = 30, taken = 200, modified = 5),
        item(2, "A.jpg", size = 10, taken = 100, modified = 9),
        item(3, "c.jpg", size = 10, taken = 300, modified = 1),
    )

    private fun ids(field: SortField, ascending: Boolean) =
        items.sortedFor(SortOrder(field, ascending), seed = 0).map { it.id }

    @Test
    fun sortsByEachFieldInBothDirections() {
        assertEquals(listOf(2L, 1L, 3L), ids(SortField.NAME, true)) // case-insensitive
        assertEquals(listOf(3L, 1L, 2L), ids(SortField.NAME, false))
        assertEquals(listOf(2L, 1L, 3L), ids(SortField.DATE_TAKEN, true))
        assertEquals(listOf(3L, 1L, 2L), ids(SortField.DATE_TAKEN, false))
        assertEquals(listOf(3L, 1L, 2L), ids(SortField.DATE_MODIFIED, true))
        assertEquals(listOf(1L, 2L, 3L), ids(SortField.SIZE, false)) // tie 2,3 broken by id
        assertEquals(listOf(2L, 3L, 1L), ids(SortField.SIZE, true))
    }

    @Test
    fun randomOrderIsRepeatablePerSeedAndIndependentOfInputOrder() {
        val many = (1L..50).map { item(it, "$it", it, it, it) }
        val order = SortOrder(SortField.RANDOM)
        assertEquals(many.sortedFor(order, 42), many.reversed().sortedFor(order, 42))
        assertNotEquals(many.sortedFor(order, 42), many.sortedFor(order, 43))
        assertNotEquals(many, many.sortedFor(order, 42))
    }

    /** A new session is shuffled before the store gives its items ids; Restart shuffles the stored items again. */
    @Test
    fun aRandomOrderIsTheSameBeforeAndAfterTheItemsGetTheirIds() {
        val order = SortOrder(SortField.RANDOM)
        val started = (1L..50).map { item(0, "$it.jpg", it, it, it) }.sortedFor(order, 42)
        val stored = started.mapIndexed { place, item -> item.copy(id = place + 1L) }

        assertEquals(stored.map { it.path }, stored.sortedFor(order, 42).map { it.path })
    }
}

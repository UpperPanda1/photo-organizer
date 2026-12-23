package org.rafee_m.photo.core.batch

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NaturalOrderTest {
    @Test
    fun numbersCountAsNumbers() {
        val ordered = listOf(
            "a", "a 2", "a 10", "IMG_1.jpg", "IMG_2.jpg", "img_10.jpg", "IMG_0011.jpg",
            "IMG_99999999999999999999998", "IMG_99999999999999999999999", "x1y2", "x1y10",
        )
        repeat(20) { assertEquals(ordered, ordered.shuffled(Random(it)).sortedWith(NaturalOrder)) }
    }

    /** Equal by value, but the order must not depend on how the files were listed. */
    @Test
    fun namesThatDifferInZerosOrCaseHaveAFixedOrder() {
        val some = listOf("a1", "A1", "a01", "a001", "A01")
        val ordered = some.sortedWith(NaturalOrder)
        repeat(20) { assertEquals(ordered, some.shuffled(Random(it)).sortedWith(NaturalOrder)) }
    }

    /** Sorting needs a consistent comparison: checked on every triple of names made of a few telling characters. */
    @Test
    fun theComparisonIsConsistent() {
        val signs = listOf("", "a", "B", "0", "1", "10", "_", ".")
        val some = signs.flatMap { a -> signs.map { b -> a + b } }.distinct()
        val after = some.associateWith { a -> some.filter { NaturalOrder.compare(a, it) < 0 }.toSet() }
        for (a in some) {
            for (b in some) {
                val inOrder = b in after.getValue(a)
                val reversed = a in after.getValue(b)
                assertEquals(a != b, inOrder != reversed, "$a, $b")
                if (inOrder) assertTrue(after.getValue(a).containsAll(after.getValue(b)), "after $b but not after $a")
            }
        }
    }
}

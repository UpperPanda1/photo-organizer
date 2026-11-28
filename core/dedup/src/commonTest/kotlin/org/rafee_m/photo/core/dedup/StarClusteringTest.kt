package org.rafee_m.photo.core.dedup

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StarClusteringTest {
    private fun pairs(vararg edges: Pair<Int, Int>) = PairList().apply { edges.forEach { (a, b) -> add(a, b, 1) } }

    private fun List<IntArray>.lists() = map { it.toList() }

    @Test
    fun theBestPointIsTheCentreAndTakesItsNeighbours() {
        val sets = StarClustering.clusters(intArrayOf(2, 0, 1, 3), pairs(0 to 1, 1 to 2, 2 to 3))

        // 2 (best) takes 1 and 3; 0 is left alone (its only match, 1, is taken).
        assertEquals(listOf(listOf(2, 1, 3)), sets.lists())
    }

    @Test
    fun aChainDoesNotBecomeOneSet() {
        val sets = StarClustering.clusters(intArrayOf(0, 1, 2, 3), pairs(0 to 1, 1 to 2, 2 to 3))

        assertEquals(listOf(listOf(0, 1), listOf(2, 3)), sets.lists())
    }

    @Test
    fun theResultDependsOnTheRankNotOnThePairOrder() {
        val random = Random(1)
        val edges = (0 until 60).map { random.nextInt(30) to random.nextInt(30) }.filter { it.first != it.second }
        val rank = (0 until 30).shuffled(random).toIntArray()
        val forward = StarClustering.clusters(rank, pairs(*edges.toTypedArray())).lists()
        val backward = StarClustering.clusters(rank, pairs(*edges.reversed().toTypedArray())).lists()

        assertEquals(forward, backward)
    }

    @Test
    fun everyPointIsInAtMostOneSetAndPairedWithItsCentre() {
        val random = Random(9)
        val list = PairList()
        repeat(200) {
            val a = random.nextInt(80)
            val b = random.nextInt(80)
            if (a != b) list.add(a, b, 1)
        }
        val edges = (0 until list.size).map { setOf(list.first(it), list.second(it)) }.toSet()

        val sets = StarClustering.clusters((0 until 80).toList().toIntArray(), list)

        val all = sets.flatMap { it.toList() }
        assertEquals(all.size, all.toSet().size, "a point in two sets")
        sets.forEach { set -> set.drop(1).forEach { assertTrue(setOf(set[0], it) in edges) } }
    }

    @Test
    fun rejectedPairsAndPointsOutsideTheRankAreIgnored() {
        val list = pairs(0 to 1, 0 to 2)
        val sets = StarClustering.clusters(intArrayOf(0, 1), list) { it != 0 }

        assertEquals(emptyList(), sets.lists())
    }
}

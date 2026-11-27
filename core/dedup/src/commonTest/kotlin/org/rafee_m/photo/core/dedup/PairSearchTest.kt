package org.rafee_m.photo.core.dedup

import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class PairSearchTest {
    private fun PairList.toSet() = (0 until size).map { Triple(first(it), second(it), distance(it)) }.toSet()

    /** The oracle: a plain double loop. */
    private fun naive(hashes: LongArray, radius: Int, eligible: (Int) -> Boolean, variants: (Int) -> LongArray?) =
        buildSet {
            for (i in hashes.indices) for (j in i + 1 until hashes.size) {
                if (!eligible(i) || !eligible(j)) continue
                val all = listOf(hashes[i]) + (variants(i)?.toList() ?: emptyList())
                val d = all.minOf { (it xor hashes[j]).countOneBits() }
                if (d <= radius) add(Triple(i, j, d))
            }
        }

    /** [n] hashes: random ones plus copies a few bits away (as a library with duplicates). */
    private fun clustered(n: Int, random: Random): LongArray {
        val hashes = LongArray(n)
        for (i in 0 until n) {
            hashes[i] = if (i > 0 && random.nextInt(4) == 0) {
                var h = hashes[random.nextInt(i)]
                repeat(random.nextInt(1, 7)) { h = h xor (1L shl random.nextInt(63)) }
                h
            } else {
                random.nextLong() ushr 1
            }
        }
        return hashes
    }

    @Test
    fun findsExactlyThePairsADoubleLoopFinds() = runTest {
        val random = Random(42)
        repeat(5) { round ->
            val hashes = clustered(400, random)
            val skip = setOf(3, 17, 250)
            val eligible = { i: Int -> i !in skip }
            val turned = { i: Int -> if (i % 7 == round) longArrayOf(hashes[(i + 1) % hashes.size]) else null }

            val found = PairSearch.within(hashes, radius = 12, eligible = eligible, variants = turned)

            assertEquals(naive(hashes, 12, eligible, turned), found.toSet())
        }
    }

    @Test
    fun aMirroredCopyMatchesThroughItsVariant() = runTest {
        val photo = 0x5555_5555_5555L
        val mirror = 0x2AAA_AAAA_AAAAL
        val found = PairSearch.within(
            longArrayOf(photo, mirror),
            radius = 4,
            variants = { if (it == 0) longArrayOf(mirror) else null },
        )

        assertEquals(setOf(Triple(0, 1, 0)), found.toSet())
    }

    @Test
    fun workersSplitTheWorkWithoutLosingOrRepeatingPairs() = runTest {
        val hashes = clustered(300, Random(7))
        val one = PairSearch.within(hashes, radius = 10, workers = 1).toSet()
        val four = PairSearch.within(hashes, radius = 10, workers = 4)

        assertEquals(one, four.toSet())
        assertEquals(one.size, four.size)
    }
}

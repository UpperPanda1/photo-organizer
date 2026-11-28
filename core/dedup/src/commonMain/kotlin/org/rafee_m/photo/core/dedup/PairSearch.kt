package org.rafee_m.photo.core.dedup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Pairs of point indices (a < b) with their distance, stored flat: three ints per pair, no object per pair. */
class PairList {
    private var data = IntArray(INITIAL * FIELDS)

    var size: Int = 0
        private set

    fun add(a: Int, b: Int, distance: Int) {
        if ((size + 1) * FIELDS > data.size) data = data.copyOf(data.size * 2)
        val at = size * FIELDS
        data[at] = minOf(a, b)
        data[at + 1] = maxOf(a, b)
        data[at + 2] = distance
        size++
    }

    fun first(i: Int): Int = data[i * FIELDS]

    fun second(i: Int): Int = data[i * FIELDS + 1]

    fun distance(i: Int): Int = data[i * FIELDS + 2]

    fun addAll(other: PairList) {
        for (i in 0 until other.size) add(other.first(i), other.second(i), other.distance(i))
    }

    private companion object {
        const val FIELDS = 3
        const val INITIAL = 64
    }
}

/**
 * Every pair of hashes within a radius, found once by comparing all pairs: at the radii offered an index saves
 * nothing (plan §4.3: 14.5 % of pairs at radius 16 with probes costing as much), and a 64-bit XOR plus bit count is
 * a few nanoseconds. Rows are shared out among [DedupParameters.WORKERS] workers on the CPU dispatcher; cancelling
 * stops between rows.
 */
object PairSearch {
    /**
     * @param hashes one hash per point; a point that must not be matched (blank, unreadable) is left out by [eligible].
     * @param variants per point, its mirrored and turned hashes (or null): the distance is the smallest over them.
     */
    suspend fun within(
        hashes: LongArray,
        radius: Int,
        eligible: (Int) -> Boolean = { true },
        variants: (Int) -> LongArray? = { null },
        workers: Int = DedupParameters.WORKERS,
    ): PairList = withContext(Dispatchers.Default) {
        val search = Rows(hashes, radius, eligible, variants)
        val lists = coroutineScope {
            (0 until workers).map { worker ->
                async {
                    val found = PairList()
                    // Interleaved rows balance the triangle: row i has n - i - 1 comparisons.
                    for (i in worker until hashes.size step workers) {
                        ensureActive()
                        search.row(i, found)
                    }
                    found
                }
            }.awaitAll()
        }
        PairList().also { all -> lists.forEach(all::addAll) }
    }

    private class Rows(
        val hashes: LongArray,
        val radius: Int,
        val eligible: (Int) -> Boolean,
        val variants: (Int) -> LongArray?,
    ) {
        /** Every match of point [i] with a later point, into [out]. */
        fun row(i: Int, out: PairList) {
            if (!eligible(i)) return
            val h = hashes[i]
            val turned = variants(i)
            for (j in i + 1 until hashes.size) {
                var d = (h xor hashes[j]).countOneBits()
                if (turned != null) for (t in turned) d = minOf(d, (t xor hashes[j]).countOneBits())
                if (d <= radius && eligible(j)) out.add(i, j, d)
            }
        }
    }
}

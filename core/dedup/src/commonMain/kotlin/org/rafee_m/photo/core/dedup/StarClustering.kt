package org.rafee_m.photo.core.dedup

/**
 * Sets from pairs, best first: the best point still free becomes a centre and takes every free point paired with
 * it; repeat. Unlike connected components it never chains (A~B, B~C, A≁C stay apart unless B is the centre), and
 * unlike the reference apps' greedy loops it does not depend on file order: every member is compared on screen
 * with the photo it matched.
 */
object StarClustering {
    /**
     * @param rank point indices, best first (every point that may take part, once).
     * @param pairs which points match; [accept] filters them (level, gates, dismissed pairs).
     * @return sets of two or more points, centre first, the others in [rank] order.
     */
    fun clusters(rank: IntArray, pairs: PairList, accept: (index: Int) -> Boolean = { true }): List<IntArray> {
        val pointCount = (rank.maxOrNull() ?: -1) + 1
        val neighbours = adjacency(pointCount, pairs, accept)
        val position = IntArray(pointCount) { Int.MAX_VALUE }
        rank.forEachIndexed { at, point -> position[point] = at }
        val taken = BooleanArray(pointCount)
        val sets = mutableListOf<IntArray>()
        // `taken` changes as sets form, so it is checked at each step, not filtered once before the loop.
        for (centre in rank) {
            val members = if (taken[centre]) {
                emptyList()
            } else {
                // distinct: a pair can be listed twice (similar and edited-copy pairs combined).
                neighbours[centre].distinct()
                    .filter { !taken[it] && position[it] != Int.MAX_VALUE }
                    .sortedBy { position[it] }
            }
            if (members.isNotEmpty()) {
                taken[centre] = true
                members.forEach { taken[it] = true }
                sets += (listOf(centre) + members).toIntArray()
            }
        }
        return sets
    }

    private fun adjacency(pointCount: Int, pairs: PairList, accept: (Int) -> Boolean): Array<MutableList<Int>> {
        val neighbours = Array(pointCount) { mutableListOf<Int>() }
        for (i in 0 until pairs.size) {
            val a = pairs.first(i)
            val b = pairs.second(i)
            if (a >= pointCount || b >= pointCount || !accept(i)) continue
            neighbours[a] += b
            neighbours[b] += a
        }
        return neighbours
    }
}

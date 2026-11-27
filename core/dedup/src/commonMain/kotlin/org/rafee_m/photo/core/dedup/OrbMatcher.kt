package org.rafee_m.photo.core.dedup

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Whether two photos show the same scene: their keypoints are matched (nearest descriptor, clearly better than the
 * second nearest), then RANSAC finds the one affine change (a step aside, a small turn or zoom) the most matches
 * agree on. Unrelated photos share a few look-alike corners by chance, but those never agree on one change.
 */
object OrbMatcher {
    private const val RATIO = 0.8
    private const val MAX_DISTANCE = 64
    private const val ITERATIONS = 200
    private const val TOLERANCE_PX = 6.0
    private const val MIN_SCALE = 0.5
    private const val MAX_SCALE = 2.0
    private const val EPSILON = 1e-6
    private const val SAMPLE = 3

    /** How many matched keypoints agree on one geometric change (0 when either photo has too few). */
    fun inliers(a: OrbFeatures, b: OrbFeatures): Int {
        val matches = if (a.count < SAMPLE || b.count < SAMPLE) emptyList() else matches(a, b)
        return if (matches.size < SAMPLE) matches.size else consensus(a, b, matches)
    }

    /** The most matches one plausible affine change explains, over [ITERATIONS] random three-match samples. */
    private fun consensus(a: OrbFeatures, b: OrbFeatures, matches: List<Pair<Int, Int>>): Int {
        val random = Random(matches.size)
        var best = 0
        repeat(ITERATIONS) {
            val picked = IntArray(SAMPLE) { -1 }
            for (k in 0 until SAMPLE) {
                var m: Int
                do m = random.nextInt(matches.size) while (m in picked)
                picked[k] = m
            }
            val model = affine(a, b, matches, picked)
            if (model != null) best = maxOf(best, model.count(a, b, matches))
        }
        return best
    }

    /** For each keypoint of [a] its match in [b] (a index, b index), at most one per keypoint of [b]. */
    private fun matches(a: OrbFeatures, b: OrbFeatures): List<Pair<Int, Int>> {
        val bestFor = HashMap<Int, Pair<Int, Int>>() // b index → (a index, distance)
        for (i in 0 until a.count) {
            var best = Int.MAX_VALUE
            var second = Int.MAX_VALUE
            var bestJ = -1
            for (j in 0 until b.count) {
                val d = Orb.distance(a, i, b, j)
                if (d < best) {
                    second = best
                    best = d
                    bestJ = j
                } else if (d < second) {
                    second = d
                }
            }
            val distinct = second == Int.MAX_VALUE || best < RATIO * second
            if (bestJ >= 0 && best <= MAX_DISTANCE && distinct) {
                val previous = bestFor[bestJ]
                if (previous == null || best < previous.second) bestFor[bestJ] = i to best
            }
        }
        return bestFor.map { (j, match) -> match.first to j }.sortedBy { it.first }
    }

    /** x' = p·x + q·y + r, y' = s·x + t·y + u from three matches; null when degenerate or implausible. */
    private fun affine(a: OrbFeatures, b: OrbFeatures, matches: List<Pair<Int, Int>>, picked: IntArray): Affine? {
        val (i1, j1) = matches[picked[0]]
        val (i2, j2) = matches[picked[1]]
        val (i3, j3) = matches[picked[2]]
        val x1 = a.xs[i1].toDouble()
        val y1 = a.ys[i1].toDouble()
        val x2 = a.xs[i2].toDouble()
        val y2 = a.ys[i2].toDouble()
        val x3 = a.xs[i3].toDouble()
        val y3 = a.ys[i3].toDouble()
        val det = x1 * (y2 - y3) - x2 * (y1 - y3) + x3 * (y1 - y2)
        if (abs(det) < EPSILON) return null
        fun solve(u1: Double, u2: Double, u3: Double) = doubleArrayOf(
            (u1 * (y2 - y3) - u2 * (y1 - y3) + u3 * (y1 - y2)) / det,
            (x1 * (u2 - u3) - x2 * (u1 - u3) + x3 * (u1 - u2)) / det,
            (x1 * (y2 * u3 - y3 * u2) - x2 * (y1 * u3 - y3 * u1) + x3 * (y1 * u2 - y2 * u1)) / det,
        )
        val first = solve(b.xs[j1].toDouble(), b.xs[j2].toDouble(), b.xs[j3].toDouble())
        val second = solve(b.ys[j1].toDouble(), b.ys[j2].toDouble(), b.ys[j3].toDouble())
        val model = Affine(first[0], first[1], first[2], second[0], second[1], second[2])
        return model.takeIf { it.plausible() }
    }

    private class Affine(val p: Double, val q: Double, val r: Double, val s: Double, val t: Double, val u: Double) {
        /** A camera step: no mirror, scale within reason. */
        fun plausible(): Boolean {
            val area = p * t - q * s
            return area > 0 && sqrt(area) in MIN_SCALE..MAX_SCALE
        }

        fun count(a: OrbFeatures, b: OrbFeatures, matches: List<Pair<Int, Int>>): Int = matches.count { (i, j) ->
            val dx = p * a.xs[i] + q * a.ys[i] + r - b.xs[j]
            val dy = s * a.xs[i] + t * a.ys[i] + u - b.ys[j]
            dx * dx + dy * dy <= TOLERANCE_PX * TOLERANCE_PX
        }
    }
}

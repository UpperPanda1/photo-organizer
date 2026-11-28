package org.rafee_m.photo.core.dedup

import kotlin.math.abs

/** The user's choices that shape the sets; changing any of them regroups without reading a file. */
data class GroupingOptions(
    val level: SimilarityLevel = SimilarityLevel.CLOSE,
    val similar: Boolean = true,
    val edited: Boolean = true,
    val scene: Boolean = true,
    val screenshots: ScreenshotRule = ScreenshotRule.STRICT,
    val keeper: KeeperPolicy = KeeperPolicy(),
    val dismissed: Set<DismissedPair> = emptySet(),
    /** Files deleted since the analysis: left out before sets are formed, so they shape no set. */
    val excluded: Set<String> = emptySet(),
)

/**
 * Two photos the user said are not duplicates, by size and hash (both survive a move or rename), in a fixed order.
 */
data class DismissedPair private constructor(val aSize: Long, val aHash: Long, val bSize: Long, val bHash: Long) {
    companion object {
        fun of(sizeA: Long, hashA: Long, sizeB: Long, hashB: Long): DismissedPair =
            if (sizeA < sizeB || (sizeA == sizeB && hashA <= hashB)) {
                DismissedPair(sizeA, hashA, sizeB, hashB)
            } else {
                DismissedPair(sizeB, hashB, sizeA, hashA)
            }
    }
}

enum class SetKind { EXACT, SIMILAR, SCENE }

/** KEEPER: the proposed keeper; COPY: byte-identical to it; OTHER: a different picture (or a copy of one). */
enum class MemberRole { KEEPER, COPY, OTHER }

/**
 * One file of a set. [distance] is its hash distance to the keeper (null for exact sets); [editedCopy] when it was
 * found by its capture time; [sameAs] the path of the member it is byte-identical to, when that is not the keeper.
 */
class SetMember(
    val file: MediaFile,
    val role: MemberRole,
    val distance: Int?,
    val sharpness: Double?,
    val editedCopy: Boolean = false,
    val sameAs: String? = null,
)

/** A set of duplicates, keeper first. [hashes] by path, for "not duplicates". */
class DuplicateSet(val kind: SetKind, val members: List<SetMember>, val hashes: Map<String, Long> = emptyMap()) {
    val keeper: SetMember get() = members.first()

    /** Stable while the keeper stays: identifies the set across regroupings. */
    val key: String get() = keeper.file.path
}

/** Turns an analysis into sets for the user's choices. Pure and fast: no file is read. */
object Grouping {
    fun group(analysis: DedupAnalysis, options: GroupingOptions): List<DuplicateSet> {
        val context = Context(analysis, options)
        val inSet = BooleanArray(analysis.units.size)
        val similarPairs = PairList()
        val editedKeys = HashSet<Long>()
        if (options.similar) {
            analysis.similar.forEach { u, v, d -> if (context.similarAccepted(u, v, d)) similarPairs.add(u, v, d) }
        }
        if (options.edited) {
            analysis.edited.forEach { u, v, d ->
                if (context.usable(u, v)) {
                    similarPairs.add(u, v, d)
                    editedKeys += DedupEngine.key(u, v)
                }
            }
        }
        val similar = context.sets(SetKind.SIMILAR, similarPairs, inSet, editedKeys)
        val scenePairs = PairList()
        if (options.scene) analysis.scene.forEach { u, v, d -> if (context.usable(u, v)) scenePairs.add(u, v, d) }
        val scene = context.sets(SetKind.SCENE, scenePairs, inSet, emptySet())
        val exact = analysis.units.indices
            .filter { !inSet[it] && context.size(it) > 1 }
            .map { context.exactSet(it) }
        return exact + similar + scene
    }

    private inline fun PairList.forEach(action: (Int, Int, Int) -> Unit) {
        for (i in 0 until size) action(first(i), second(i), distance(i))
    }

    private class Context(val analysis: DedupAnalysis, val options: GroupingOptions) {
        private val comparator = KeeperRules.comparator(options.keeper)

        /** Each unit's files still there, best first (the first is the unit's representative). */
        private val members: List<List<Candidate>> = analysis.units.indices.map { unit ->
            val sharpness = analysis.fingerprints[unit]?.sharpness
            analysis.unitFiles(unit).filterNot { it.path in options.excluded }
                .map { Candidate(it, sharpness) }.sortedWith(comparator)
        }

        /** Units with a file still there, best first, by their representatives. */
        private val rank: IntArray = analysis.units.indices
            .filter { members[it].isNotEmpty() }
            .sortedWith { a, b -> comparator.compare(members[a][0], members[b][0]) }
            .toIntArray()

        fun size(unit: Int): Int = members[unit].size

        /** Both units still have a file, and the user did not say they are not duplicates. */
        fun usable(u: Int, v: Int): Boolean = size(u) > 0 && size(v) > 0 && !dismissed(u, v)

        private fun dismissed(u: Int, v: Int): Boolean {
            val a = analysis.fingerprints[u]
            val b = analysis.fingerprints[v]
            return options.dismissed.isNotEmpty() && a != null && b != null &&
                DismissedPair.of(members[u][0].file.sizeBytes, a.hash, members[v][0].file.sizeBytes, b.hash) in
                options.dismissed
        }

        fun similarAccepted(u: Int, v: Int, d: Int): Boolean {
            if (!usable(u, v)) return false
            val a = members[u][0].file
            val b = members[v][0].file
            val screenshot = a.isScreenshot || b.isScreenshot
            val radius = when {
                !screenshot || options.screenshots == ScreenshotRule.NORMAL -> options.level.radius
                options.screenshots == ScreenshotRule.STRICT ->
                    minOf(options.level.radius, DedupParameters.SCREENSHOT_STRICT_RADIUS)
                else -> -1
            }
            return d <= radius && sameShape(u, v)
        }

        /** Width-to-height ratios within the tolerance (either way round when turned copies are searched). */
        private fun sameShape(u: Int, v: Int): Boolean {
            val a = ratio(u)
            val b = ratio(v)
            fun close(x: Double, y: Double) = abs(x / y - 1) <= DedupParameters.ASPECT_TOLERANCE
            return a == null || b == null || close(a, b) || (analysis.rotations && close(a, 1 / b))
        }

        /**
         * The shape as shown: from the decode (EXIF turn applied) when there is one — MediaStore's width and height
         * can be the stored, unturned ones — else from the listing.
         */
        private fun ratio(unit: Int): Double? {
            val file = members[unit][0].file
            val print = analysis.fingerprints[unit]
            val decoded = print != null && print.width > 0 && print.height > 0
            val (w, h) = if (decoded) print!!.width to print.height else file.width to file.height
            return if (w > 0 && h > 0) w.toDouble() / h else null
        }

        fun sets(kind: SetKind, pairs: PairList, inSet: BooleanArray, edited: Set<Long>): List<DuplicateSet> {
            val distances = HashMap<Long, Int>()
            pairs.forEach { u, v, d ->
                val key = DedupEngine.key(u, v)
                distances[key] = minOf(distances[key] ?: d, d)
            }
            val free = rank.filter { !inSet[it] }.toIntArray()
            return StarClustering.clusters(free, pairs).map { cluster ->
                cluster.forEach { inSet[it] = true }
                val centre = cluster[0]
                val list = mutableListOf<SetMember>()
                cluster.forEach { unit ->
                    val pairKey = DedupEngine.key(centre, unit)
                    val distance = if (unit == centre) 0 else distances[pairKey]
                    list += unitMembers(unit, isCentre = unit == centre, distance, editedCopy = pairKey in edited)
                }
                DuplicateSet(kind, list, hashes(cluster))
            }
        }

        fun exactSet(unit: Int) =
            DuplicateSet(SetKind.EXACT, unitMembers(unit, isCentre = true, distance = null, editedCopy = false))

        private fun unitMembers(unit: Int, isCentre: Boolean, distance: Int?, editedCopy: Boolean): List<SetMember> {
            val files = members[unit]
            val representative = files[0].file.path
            return files.mapIndexed { i, candidate ->
                val role = when {
                    isCentre && i == 0 -> MemberRole.KEEPER
                    isCentre -> MemberRole.COPY
                    else -> MemberRole.OTHER
                }
                val sameAs = if (!isCentre && i > 0) representative else null
                SetMember(candidate.file, role, distance, candidate.sharpness, editedCopy && !isCentre, sameAs)
            }
        }

        private fun hashes(cluster: IntArray): Map<String, Long> = buildMap {
            for (unit in cluster) {
                val print = analysis.fingerprints[unit] ?: continue
                members[unit].forEach { put(it.file.path, print.hash) }
            }
        }
    }
}

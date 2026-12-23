package org.rafee_m.photo.core.dedup

/** Reads what the search needs from files. Implementations cache every result (`project.md` §5.6 rule 3). */
interface DedupReader : DigestSource {
    /** The photo's fingerprint (with orientation variants when asked); null when it cannot be decoded. */
    suspend fun fingerprint(file: MediaFile, withVariants: Boolean): Fingerprint?

    /** The photo's ORB keypoints at [DedupParameters.DECODE_SIDE]; null when it cannot be decoded. */
    suspend fun features(file: MediaFile): OrbFeatures?

    /**
     * A stored ORB verdict for the pair: agreeing keypoints, or [DedupParameters.VERDICT_UNJUDGED]; null when none or
     * either file changed.
     */
    suspend fun verdict(a: MediaFile, b: MediaFile): Int?

    suspend fun saveVerdict(a: MediaFile, b: MediaFile, inliers: Int)
}

/** Which kinds the scan looks for (Settings → What to find); exact copies are always found. */
data class AnalysisOptions(
    val similar: Boolean = true,
    val edited: Boolean = true,
    val scene: Boolean = true,
    val rotations: Boolean = false,
    val sceneSpanMillis: Long = DEFAULT_SCENE_SPAN_MILLIS,
) {
    val needsFingerprints: Boolean get() = similar || edited || scene

    companion object {
        const val DEFAULT_SCENE_SPAN_MILLIS = 60_000L
    }
}

/** The scan's steps, in order, for its progress display. */
enum class ScanPhase { SAMPLES, CONTENTS, FINGERPRINTS, COMPARING, SAME_SCENE }

fun interface AnalysisProgress {
    fun report(phase: ScanPhase, done: Int, total: Int)
}

/**
 * Everything a scan found that does not depend on the "How alike" level or the keeper rules: computed once (all
 * reads, decodes and comparisons), then grouped again in milliseconds whenever the user changes a choice.
 *
 * @property files the listed files, in listing order; a width and height the listing did not know are the decode's.
 * @property units the files grouped into units: each byte-identical group is one unit, every other file its own.
 * @property fingerprints per unit; null for videos and photos that could not be decoded.
 * @property pairs the unit pairs found, by kind.
 */
class DedupAnalysis(
    val files: List<MediaFile>,
    val units: List<IntArray>,
    val fingerprints: List<Fingerprint?>,
    val pairs: FoundPairs,
    val rotations: Boolean,
    val unreadable: List<MediaFile>,
) {
    val similar: PairList get() = pairs.similar
    val edited: PairList get() = pairs.edited
    val scene: PairList get() = pairs.scene

    fun unitFiles(unit: Int): List<MediaFile> = units[unit].map { files[it] }
}

/**
 * @property similar unit pairs within [SimilarityLevel.MAX_RADIUS] (no gates applied yet).
 * @property edited unit pairs taken at the same moment and confirmed (distance or ORB): edited copies.
 * @property scene unit pairs of one folder and time span, confirmed: the same scene.
 */
class FoundPairs(
    val similar: PairList = PairList(),
    val edited: PairList = PairList(),
    val scene: PairList = PairList(),
)

/** Runs a whole scan's analysis over [DedupReader]; pure apart from the reader. */
object DedupEngine {
    private const val FEATURE_CACHE = 32

    suspend fun analyze(
        files: List<MediaFile>,
        reader: DedupReader,
        options: AnalysisOptions = AnalysisOptions(),
        progress: AnalysisProgress = AnalysisProgress { _, _, _ -> },
    ): DedupAnalysis {
        val exact = ExactStages.find(files, reader) { stage, done, total ->
            val phase = if (stage == ExactStages.Stage.SAMPLE) ScanPhase.SAMPLES else ScanPhase.CONTENTS
            progress.report(phase, done, total)
        }
        val units = units(files, exact)
        val unitFiles = units.map { unit -> unit.map { files[it] } }
        val fingerprints = if (options.needsFingerprints) {
            fingerprints(unitFiles, reader, options.rotations, progress)
        } else {
            List(units.size) { null }
        }
        val unreadable = unitFiles.indices
            .filter { options.needsFingerprints && fingerprints[it] == null && !unitFiles[it].first().isVideo }
            .flatMap { unitFiles[it] }
        val usable = { unit: Int -> fingerprints[unit]?.isBlank == false }
        progress.report(ScanPhase.COMPARING, 0, 1)
        val similar = if (options.similar) {
            PairSearch.within(
                hashes = LongArray(units.size) { fingerprints[it]?.hash ?: 0L },
                radius = SimilarityLevel.MAX_RADIUS,
                eligible = usable,
                variants = { if (options.rotations) fingerprints[it]?.variants else null },
            )
        } else {
            PairList()
        }
        progress.report(ScanPhase.COMPARING, 1, 1)
        val checker = PairChecker(unitFiles, fingerprints, reader, options.rotations)
        val edited = if (options.edited) checker.edited(editedCandidates(unitFiles, usable)) else PairList()
        val scene = if (options.scene) {
            checker.scene(sceneCandidates(unitFiles, usable, options.sceneSpanMillis), progress)
        } else {
            PairList()
        }
        val pairs = FoundPairs(similar, edited, scene)
        val shown = withFullSizes(files, units, fingerprints)
        return DedupAnalysis(shown, units, fingerprints, pairs, options.rotations, unreadable)
    }

    /** One unit per exact group, then one per remaining file, in listing order. */
    private fun units(files: List<MediaFile>, exact: List<List<MediaFile>>): List<IntArray> {
        val index = files.withIndex().associate { (i, file) -> file.path to i }
        val grouped = HashSet<Int>()
        val units = exact.map { group ->
            group.map { index.getValue(it.path) }.toIntArray().also { grouped += it.toList() }
        }
        return units + files.indices.filter { it !in grouped }.map { intArrayOf(it) }
    }

    private suspend fun fingerprints(
        unitFiles: List<List<MediaFile>>,
        reader: DedupReader,
        rotations: Boolean,
        progress: AnalysisProgress,
    ): List<Fingerprint?> {
        val photos = unitFiles.indices.filter { !unitFiles[it].first().isVideo }
        val done = Counter()
        progress.report(ScanPhase.FINGERPRINTS, 0, photos.size)
        // Copies are byte-identical: one decode per unit is enough.
        val computed = photos.mapBounded(
            DedupParameters.WORKERS,
            onDone = { progress.report(ScanPhase.FINGERPRINTS, done.next(), photos.size) },
        ) { unit -> reader.fingerprint(unitFiles[unit].first(), rotations) }
        val byUnit = arrayOfNulls<Fingerprint>(unitFiles.size)
        photos.forEachIndexed { i, unit -> byUnit[unit] = computed[i] }
        return byUnit.toList()
    }

    /**
     * Units taken at the same moment (equal real date taken). Within one folder only when the time has milliseconds:
     * whole-second times are shared by a burst's shots, which "Same scene" handles.
     */
    private fun editedCandidates(unitFiles: List<List<MediaFile>>, usable: (Int) -> Boolean): Set<Long> {
        val byTime = HashMap<Long, MutableList<Pair<Int, MediaFile>>>()
        for (unit in unitFiles.indices.filter(usable)) {
            unitFiles[unit].forEach { f -> f.dateTaken?.let { byTime.getOrPut(it) { mutableListOf() } += unit to f } }
        }
        val pairs = HashSet<Long>()
        for ((time, taken) in byTime) {
            if (taken.size > DedupParameters.EDITED_MAX_PER_MOMENT) continue
            val wholeSecond = time % MILLIS_PER_SECOND == 0L
            forEachPair(taken) { (u, a), (v, b) ->
                if (u != v && (a.folder != b.folder || !wholeSecond)) pairs += key(u, v)
            }
        }
        return pairs
    }

    private inline fun <T> forEachPair(items: List<T>, action: (T, T) -> Unit) {
        for (i in items.indices) for (j in i + 1 until items.size) action(items[i], items[j])
    }

    /**
     * Units of one folder taken within [span] of each other, each with at most [DedupParameters.SCENE_NEIGHBOURS]
     * later ones: pair → the smallest time between them, in time order per folder (the order they are judged in).
     */
    private fun sceneCandidates(
        unitFiles: List<List<MediaFile>>,
        usable: (Int) -> Boolean,
        span: Long,
    ): Map<Long, Long> {
        val byFolder = LinkedHashMap<String, MutableList<Pair<Int, MediaFile>>>()
        for (unit in unitFiles.indices.filter(usable)) {
            // Screenshots taken in a row are different screens of one app: never "the same scene".
            val shots = unitFiles[unit].filter { it.dateTaken != null && !it.isScreenshot }
            shots.forEach { byFolder.getOrPut(it.folder) { mutableListOf() } += unit to it }
        }
        val gaps = LinkedHashMap<Long, Long>()
        for (shots in byFolder.values) neighboursInTime(shots.sortedBy { it.second.dateTaken }, span, gaps)
        return gaps
    }

    /** Adds each shot's later neighbours within [span] (time-sorted [shots]) to [gaps]. */
    private fun neighboursInTime(shots: List<Pair<Int, MediaFile>>, span: Long, gaps: MutableMap<Long, Long>) {
        for (i in shots.indices) {
            val last = minOf(shots.lastIndex, i + DedupParameters.SCENE_NEIGHBOURS)
            for (j in i + 1..last) {
                val gap = shots[j].second.dateTaken!! - shots[i].second.dateTaken!!
                val (u, v) = shots[i].first to shots[j].first
                if (gap <= span && u != v) gaps[key(u, v)] = minOf(gaps[key(u, v)] ?: Long.MAX_VALUE, gap)
            }
        }
    }

    internal fun key(u: Int, v: Int): Long = (minOf(u, v).toLong() shl Int.SIZE_BITS) or maxOf(u, v).toLong()

    internal fun first(key: Long): Int = (key ushr Int.SIZE_BITS).toInt()

    internal fun second(key: Long): Int = key.toInt()

    private const val MILLIS_PER_SECOND = 1_000L

    /** Confirms candidate pairs by distance, then (only where needed) by ORB; keypoints kept for recent photos. */
    private class PairChecker(
        val unitFiles: List<List<MediaFile>>,
        val fingerprints: List<Fingerprint?>,
        val reader: DedupReader,
        val rotations: Boolean,
    ) {
        private val features = LinkedHashMap<Int, OrbFeatures?>()

        fun distance(u: Int, v: Int): Int {
            val a = fingerprints[u]!!
            val b = fingerprints[v]!!.hash
            var d = PerceptualHash.distance(a.hash, b)
            if (rotations) a.variants?.forEach { d = minOf(d, PerceptualHash.distance(it, b)) }
            return d
        }

        suspend fun edited(candidates: Set<Long>): PairList {
            val out = PairList()
            for (pair in candidates.sorted()) {
                val (u, v) = first(pair) to second(pair)
                val d = distance(u, v)
                val confirmed = d <= DedupParameters.EDITED_RADIUS || verdict(u, v) >= DedupParameters.ORB_MIN_INLIERS
                if (confirmed) out.add(u, v, d)
            }
            return out
        }

        suspend fun scene(candidates: Map<Long, Long>, progress: AnalysisProgress): PairList {
            val out = PairList()
            // In time order, as found: the keypoints of the few photos around each one stay in [features], so each
            // photo is decoded once. Sorted by unit (listing order) a folder listed out of time order was decoded
            // about five times per photo.
            val ordered = candidates.keys.toList()
            progress.report(ScanPhase.SAME_SCENE, 0, ordered.size)
            ordered.forEachIndexed { done, pair ->
                val (u, v) = first(pair) to second(pair)
                val d = distance(u, v)
                val confirmed = d <= DedupParameters.SCENE_HASH_RADIUS || sameScene(u, v, d, candidates.getValue(pair))
                if (confirmed) out.add(u, v, d)
                progress.report(ScanPhase.SAME_SCENE, done + 1, ordered.size)
            }
            return out
        }

        /** ORB decides; only where it cannot judge (too little texture) a burst close in time and hash counts. */
        private suspend fun sameScene(u: Int, v: Int, d: Int, gap: Long): Boolean {
            val inliers = verdict(u, v)
            val burst = gap <= DedupParameters.BURST_GAP_MILLIS && d <= DedupParameters.BURST_RADIUS
            return inliers >= DedupParameters.ORB_MIN_INLIERS || (inliers == DedupParameters.VERDICT_UNJUDGED && burst)
        }

        /** ORB's verdict (agreeing keypoints, or unjudged), stored so a later scan never computes it again. */
        private suspend fun verdict(u: Int, v: Int): Int {
            val a = unitFiles[u].first()
            val b = unitFiles[v].first()
            return reader.verdict(a, b) ?: run {
                val fa = featuresOf(u)
                val fb = featuresOf(v)
                // No keypoints read (the decode failed, perhaps only this time): no match now, nothing remembered.
                if (fa == null || fb == null) return 0
                val found = if (fa.tooFew || fb.tooFew) {
                    DedupParameters.VERDICT_UNJUDGED
                } else {
                    OrbMatcher.inliers(fa, fb)
                }
                reader.saveVerdict(a, b, found)
                found
            }
        }

        private suspend fun featuresOf(unit: Int): OrbFeatures? {
            if (features.containsKey(unit)) return features.remove(unit).also { features[unit] = it }
            val read = reader.features(unitFiles[unit].first())
            features[unit] = read
            if (features.size > FEATURE_CACHE) features.remove(features.keys.first())
            return read
        }
    }
}

/**
 * [files] with the size the decode read from each file's header where the listing knew none (files found only in
 * hidden folders have no index entry): "More pixels" and the sizes shown then judge them by their real size, not
 * by 0. A unit's files are byte-identical, so its one fingerprint holds for all of them; where nothing was decoded (a
 * video, only exact copies searched) the size listed for one of them does.
 */
private fun withFullSizes(
    files: List<MediaFile>,
    units: List<IntArray>,
    prints: List<Fingerprint?>,
): List<MediaFile> {
    val out = files.toMutableList()
    units.forEachIndexed { unit, members ->
        val decoded = prints[unit]?.takeIf { it.fullWidth > 0 && it.fullHeight > 0 }
            ?.let { it.fullWidth to it.fullHeight }
        val listed = members.firstOrNull { files[it].pixels > 0 }?.let { files[it].width to files[it].height }
        val (width, height) = decoded ?: listed ?: return@forEachIndexed
        for (i in members) {
            val file = files[i]
            if (file.width <= 0 || file.height <= 0) {
                out[i] = file.copy(width = width, height = height)
            }
        }
    }
    return out
}

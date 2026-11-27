package org.rafee_m.photo.core.dedup

/** Reads digests of a file's content; null when it cannot be read. Implementations cache what they read. */
interface DigestSource {
    /** A digest of the first and last [DedupParameters.SAMPLE_BYTES] (the whole file when it is shorter). */
    suspend fun sample(file: MediaFile): String?

    /** A digest of the whole file. */
    suspend fun full(file: MediaFile): String?
}

/**
 * Finds byte-identical files in three stages, each run only on the files still tied after the one before:
 * 1. equal size (no file opened), 2. equal sample of both ends, 3. equal digest of the whole content.
 * A file of at most twice the sample is covered by its sample entirely, so stage 3 skips it.
 */
object ExactStages {
    /** Progress of the stage running: [done] of [total] files read. */
    fun interface Progress {
        fun report(stage: Stage, done: Int, total: Int)
    }

    enum class Stage { SAMPLE, FULL }

    /** Groups of two or more identical files (each in [files]' order); unreadable files are left out. */
    suspend fun find(
        files: List<MediaFile>,
        source: DigestSource,
        workers: Int = DedupParameters.WORKERS,
        progress: Progress = Progress { _, _, _ -> },
    ): List<List<MediaFile>> {
        val tied = files.filter { it.sizeBytes > 0 }.groupBy { it.sizeBytes }.values.filter { it.size > 1 }.flatten()
        val sampled = digests(tied, workers, Stage.SAMPLE, progress) { source.sample(it) }
        val bySample = tiedGroups(tied, sampled) { it.sizeBytes }
        val (covered, toRead) = bySample.partition { it.first().sizeBytes <= 2L * DedupParameters.SAMPLE_BYTES }
        val needFull = toRead.flatten()
        val full = digests(needFull, workers, Stage.FULL, progress) { source.full(it) }
        val byFull = tiedGroups(needFull, full) { it.sizeBytes }
        return covered + byFull
    }

    private suspend fun digests(
        files: List<MediaFile>,
        workers: Int,
        stage: Stage,
        progress: Progress,
        read: suspend (MediaFile) -> String?,
    ): List<String?> {
        if (files.isEmpty()) return emptyList()
        val done = Counter()
        progress.report(stage, 0, files.size)
        return files.mapBounded(workers, onDone = { progress.report(stage, done.next(), files.size) }) { read(it) }
    }

    /** Files grouped by size and digest, keeping groups of two or more readable files, in [files]' order. */
    private fun tiedGroups(
        files: List<MediaFile>,
        digests: List<String?>,
        size: (MediaFile) -> Long,
    ): List<List<MediaFile>> {
        val groups = LinkedHashMap<Pair<Long, String>, MutableList<MediaFile>>()
        files.forEachIndexed { index, file ->
            val digest = digests[index] ?: return@forEachIndexed
            groups.getOrPut(size(file) to digest) { mutableListOf() } += file
        }
        return groups.values.filter { it.size > 1 }
    }
}

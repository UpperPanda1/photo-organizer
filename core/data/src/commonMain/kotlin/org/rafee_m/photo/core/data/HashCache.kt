package org.rafee_m.photo.core.data

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import kotlinx.coroutines.flow.Flow
import org.rafee_m.photo.core.dedup.MediaFile

/**
 * Everything the deduplicator has read from files, kept so a scan reads only new and changed files
 * (`project.md` §5.6 rule 3): digests, fingerprints, ORB verdicts.
 */
class HashCache internal constructor(private val db: PhotoDatabase) {
    private val dao = db.dedupDao()

    /** How many files have saved results (Settings → Saved scan data). */
    val count: Flow<Int> = dao.observeHashCount()

    /** Forgets every saved result; the next scan reads everything again. */
    suspend fun clear() = write {
        dao.clearHashes()
        dao.clearVerdicts()
    }

    internal suspend fun rows(paths: List<String>): Map<String, FileHashEntity> =
        paths.chunked(MAX_PATHS).flatMap { dao.hashes(it) }.associateBy { it.path }

    /** Saves fingerprint rows and ORB verdicts in one transaction. */
    internal suspend fun put(rows: List<FileHashEntity>, verdicts: List<PairVerdictEntity> = emptyList()) {
        if (rows.isEmpty() && verdicts.isEmpty()) return
        write {
            rows.chunked(MAX_PATHS).forEach { dao.putHashes(it) }
            verdicts.chunked(MAX_PATHS).forEach { dao.putVerdicts(it) }
        }
    }

    /**
     * The saved verdicts between any two of [files], read together: one query per pair took over 90 % of a scan that
     * had nothing to read (`docs/performance.md` §1.5).
     */
    internal suspend fun verdicts(files: List<MediaFile>): SavedVerdicts {
        val saved = SavedVerdicts(files)
        files.map { it.path }.chunked(MAX_PATHS).forEach { dao.verdictsFrom(it).forEach(saved::add) }
        return saved
    }

    /** Files under [sources] (folders and files) with saved results that [listed] does not have. */
    internal suspend fun unlisted(sources: List<String>, listed: Set<String>): List<String> =
        sources.flatMap { source ->
            dao.hashedPathsLike(escapeLike(source.trimEnd('/')) + "/%") + dao.hashedPathsLike(escapeLike(source))
        }.filter { it !in listed }.distinct()

    /** Forgets the saved results and verdicts of [paths]. */
    internal suspend fun remove(paths: List<String>) {
        if (paths.isNotEmpty()) {
            write {
                paths.chunked(MAX_PATHS).forEach {
                    dao.deleteHashes(it)
                    dao.deleteVerdicts(it)
                }
            }
        }
    }

    private suspend fun <T> write(block: suspend () -> T): T =
        db.useWriterConnection { connection -> connection.immediateTransaction { block() } }

    private companion object {
        const val MAX_PATHS = 400
    }
}

/**
 * ORB verdicts of one scan's [files], by pair. Kept by position, not by path: a camera folder can have a verdict for
 * each photo and its eight neighbours, and paths are long. Not thread-safe.
 */
internal class SavedVerdicts(private val files: List<MediaFile>) {
    private val positions = HashMap<String, Int>().apply { files.forEachIndexed { i, file -> put(file.path, i) } }
    private val inliers = HashMap<Long, Int>()

    operator fun get(a: MediaFile, b: MediaFile): Int? = key(a.path, b.path)?.let(inliers::get)

    operator fun set(a: MediaFile, b: MediaFile, value: Int) {
        key(a.path, b.path)?.let { inliers[it] = value }
    }

    /** Takes a stored row when both its files are listed and unchanged since. */
    fun add(row: PairVerdictEntity) {
        val key = key(row.pathA, row.pathB) ?: return
        val a = files[positions.getValue(row.pathA)]
        val b = files[positions.getValue(row.pathB)]
        val valid = row.sizeA == a.sizeBytes && row.modifiedA == a.modifiedMillis &&
            row.sizeB == b.sizeBytes && row.modifiedB == b.modifiedMillis
        if (valid) inliers[key] = row.inliers
    }

    /** Both positions in one number, the smaller first; null when a path is not listed. */
    private fun key(a: String, b: String): Long? {
        val i = positions[a]
        val j = positions[b]
        return if (i == null || j == null) null else (minOf(i, j).toLong() shl Int.SIZE_BITS) or maxOf(i, j).toLong()
    }
}

/** A verdict row for the pair, in the stored order (the smaller path first). */
internal fun verdictRow(a: MediaFile, b: MediaFile, inliers: Int): PairVerdictEntity {
    val (first, second) = if (a.path <= b.path) a to b else b to a
    return PairVerdictEntity(
        first.path,
        second.path,
        first.sizeBytes,
        first.modifiedMillis,
        second.sizeBytes,
        second.modifiedMillis,
        inliers,
    )
}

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

    /** A file the app moved keeps its results under the new path. */
    suspend fun moved(from: String, to: String) = dao.moveHash(from, to)

    internal suspend fun rows(paths: List<String>): Map<String, FileHashEntity> =
        paths.chunked(MAX_PATHS).flatMap { dao.hashes(it) }.associateBy { it.path }

    internal suspend fun put(rows: List<FileHashEntity>) {
        if (rows.isNotEmpty()) write { rows.chunked(MAX_PATHS).forEach { dao.putHashes(it) } }
    }

    internal suspend fun verdict(a: MediaFile, b: MediaFile): Int? {
        val (first, second) = ordered(a, b)
        val row = dao.verdict(first.path, second.path) ?: return null
        val valid = row.sizeA == first.sizeBytes && row.modifiedA == first.modifiedMillis &&
            row.sizeB == second.sizeBytes && row.modifiedB == second.modifiedMillis
        return row.inliers.takeIf { valid }
    }

    internal suspend fun putVerdict(a: MediaFile, b: MediaFile, inliers: Int) {
        val (first, second) = ordered(a, b)
        dao.putVerdicts(
            listOf(
                PairVerdictEntity(
                    first.path,
                    second.path,
                    first.sizeBytes,
                    first.modifiedMillis,
                    second.sizeBytes,
                    second.modifiedMillis,
                    inliers,
                ),
            ),
        )
    }

    /** Forgets files under [sources] (folders and files) that a finished scan no longer listed. */
    internal suspend fun prune(sources: List<String>, listed: Set<String>) {
        val gone = sources.flatMap { source ->
            dao.hashedPathsLike(escapeLike(source.trimEnd('/')) + "/%") + dao.hashedPathsLike(escapeLike(source))
        }.filter { it !in listed }.distinct()
        if (gone.isNotEmpty()) {
            write {
                gone.chunked(MAX_PATHS).forEach {
                    dao.deleteHashes(it)
                    dao.deleteVerdicts(it)
                }
            }
        }
    }

    private fun ordered(a: MediaFile, b: MediaFile) = if (a.path <= b.path) a to b else b to a

    private suspend fun <T> write(block: suspend () -> T): T =
        db.useWriterConnection { connection -> connection.immediateTransaction { block() } }

    private companion object {
        const val MAX_PATHS = 400
    }
}

package org.rafee_m.photo.core.data

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.dedup.DismissedPair
import org.rafee_m.photo.core.session.MediaType

/** A deduplicator session as the list shows it. [scannedAt] is null until a scan has finished. */
data class DedupSessionInfo(
    val id: Long,
    val name: String,
    val sources: List<String>,
    val mediaTypes: Set<MediaType>,
    val createdAt: Long,
    val updatedAt: Long,
    val scannedAt: Long?,
    val setCount: Int,
    val freeableBytes: Long,
)

/**
 * The deduplicator's sessions, the user's keep/delete choices per session, and the pairs dismissed as "not
 * duplicates" (shared by every session). Writes are single transactions.
 */
@Suppress("TooManyFunctions") // one function per stored thing the screens read or change
class DedupStore internal constructor(private val db: PhotoDatabase, private val now: () -> Long) {
    private val dao = db.dedupDao()

    /** All sessions, most recently used first. */
    val sessions: Flow<List<DedupSessionInfo>> = dao.observeSessions().map { rows -> rows.map { it.toInfo() } }

    suspend fun create(name: String, sources: List<String>, mediaTypes: Set<MediaType>): Long {
        val time = now()
        return dao.insertSession(
            DedupSessionEntity(
                name = name,
                sources = sources.joinToString(SOURCE_SEPARATOR),
                mediaTypes = mediaTypes.fold(0) { bits, type -> bits or (1 shl type.ordinal) },
                createdAt = time,
                updatedAt = time,
                scannedAt = null,
                setCount = 0,
                freeableBytes = 0,
            ),
        )
    }

    suspend fun session(id: Long): DedupSessionInfo? = dao.session(id)?.toInfo()

    suspend fun rename(id: Long, name: String) = dao.rename(id, name, now())

    /** Removes the session and its choices. Files are not touched. */
    suspend fun delete(id: Long) = dao.deleteSession(id)

    /** The last scan's summary for the list. */
    suspend fun saveSummary(id: Long, setCount: Int, freeableBytes: Long) =
        dao.saveSummary(id, setCount, freeableBytes, now())

    /** The user's choices in session [id]: path → keep. */
    suspend fun marks(id: Long): Map<String, Boolean> = dao.marks(id).associate { it.path to it.keep }

    /** Sets (true = keep, false = delete) or clears (null) the choices for these paths, in one write. */
    suspend fun setMarks(id: Long, changes: Map<String, Boolean?>) = write {
        val (cleared, set) = changes.entries.partition { it.value == null }
        cleared.map { it.key }.chunked(MAX_PATHS).forEach { dao.deleteMarks(id, it) }
        dao.putMarks(set.map { DedupMarkEntity(id, it.key, it.value!!) })
    }

    suspend fun dismissed(): Set<DismissedPair> =
        dao.notDuplicates().mapTo(HashSet()) { DismissedPair.of(it.aSize, it.aHash, it.bSize, it.bHash) }

    suspend fun dismiss(pairs: Collection<DismissedPair>) =
        dao.putNotDuplicates(pairs.map { NotDuplicateEntity(it.aSize, it.aHash, it.bSize, it.bHash) })

    /**
     * Forgets files deleted by the deduplicator: their choices in every session, their cache rows and verdicts.
     */
    suspend fun forget(paths: Collection<String>) = write {
        paths.chunked(MAX_PATHS).forEach { chunk ->
            dao.deleteMarksEverywhere(chunk)
            dao.deleteHashes(chunk)
            dao.deleteVerdicts(chunk)
        }
    }

    private suspend fun <T> write(block: suspend () -> T): T =
        db.useWriterConnection { connection -> connection.immediateTransaction { block() } }

    private fun DedupSessionEntity.toInfo() = DedupSessionInfo(
        id = id,
        name = name,
        sources = if (sources.isEmpty()) emptyList() else sources.split(SOURCE_SEPARATOR),
        mediaTypes = MediaType.entries.filterTo(mutableSetOf()) { mediaTypes and (1 shl it.ordinal) != 0 },
        createdAt = createdAt,
        updatedAt = updatedAt,
        scannedAt = scannedAt,
        setCount = setCount,
        freeableBytes = freeableBytes,
    )

    private companion object {
        const val MAX_PATHS = 400
    }
}

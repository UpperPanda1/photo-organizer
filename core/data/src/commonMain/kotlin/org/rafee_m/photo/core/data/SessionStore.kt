package org.rafee_m.photo.core.data

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionChanges
import org.rafee_m.photo.core.session.SessionInfo
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.SortOrder

/** A saved session with its items in session order, ready to hand to a `SessionEngine`. */
class StoredSession(val info: SessionInfo, val items: List<SessionItem>)

/**
 * Saves and loads swipe sessions. Every function that writes runs as one transaction, so a session is never
 * left half-written. Writing is the caller's choice: collect changes in a `SessionEngine` and pass them to
 * [save] in batches. The undo log is not stored.
 */
class SessionStore internal constructor(
    private val db: PhotoDatabase,
    private val now: () -> Long,
) : SessionRepository {
    private val dao = db.sessionDao()

    /** All sessions, most recently used first, with their item counts. */
    val sessions: Flow<List<SessionInfo>> = dao.observeSessions().map { rows -> rows.map { it.toInfo() } }

    /** Creates a session holding [items] in the given order and returns its id. Item ids are assigned here. */
    suspend fun create(setup: SessionSetup, items: List<SessionItem>): Long = inTransaction {
        val time = now()
        val id = dao.insertSession(
            SessionEntity(
                name = setup.name,
                sources = setup.sources.joinToString(SOURCE_SEPARATOR),
                mediaTypes = setup.mediaTypes.fold(0) { bits, type -> bits or (1 shl type.ordinal) },
                sortField = setup.sort.field,
                ascending = setup.sort.ascending,
                seed = setup.seed,
                cursor = 0,
                createdAt = time,
                updatedAt = time,
            ),
        )
        dao.insertItems(items.mapIndexed { position, item -> item.toEntity(id, position) })
        id
    }

    override suspend fun load(id: Long): StoredSession? {
        val session = dao.session(id) ?: return null
        val items = dao.items(id).map { it.toItem() }
        val info = session.toInfo(total = items.size, undecided = items.count { it.decision == Decision.UNDECIDED })
        return StoredSession(info, items)
    }

    /** Writes what changed since the last save (see `SessionEngine.drainChanges`). */
    override suspend fun save(sessionId: Long, changes: SessionChanges) = inTransaction {
        if (changes.items.isNotEmpty()) {
            dao.updateDecisions(changes.items.map { ItemDecisionRow(it.id, it.decision, it.targetFolderId) })
        }
        changes.order?.let { order -> dao.updatePositions(order.mapIndexed { i, id -> ItemPositionRow(id, i) }) }
        dao.updateCursor(sessionId, changes.cursor, now())
    }

    /** Stores a new sort choice. Save the re-ordered items through [save] as well. */
    override suspend fun updateSort(sessionId: Long, sort: SortOrder, seed: Long) =
        dao.updateSort(sessionId, sort.field, sort.ascending, seed, now())

    suspend fun rename(sessionId: Long, name: String) = dao.rename(sessionId, name, now())

    /** Forgets items whose decision has been applied (they no longer exist where the session knew them). */
    suspend fun removeItems(ids: Collection<Long>) = inTransaction {
        // Bounded number of SQL arguments per statement.
        ids.chunked(MAX_IDS_PER_STATEMENT).forEach { dao.deleteItems(it) }
    }

    /** Removes the session and its items. Files on disk are not touched. */
    suspend fun delete(sessionId: Long) = dao.delete(sessionId)

    private suspend fun <T> inTransaction(block: suspend () -> T): T =
        db.useWriterConnection { connection -> connection.immediateTransaction { block() } }
}

private const val MAX_IDS_PER_STATEMENT = 500

private fun SessionItem.toEntity(sessionId: Long, position: Int) = ItemEntity(
    sessionId = sessionId,
    position = position,
    path = path,
    name = name,
    sizeBytes = sizeBytes,
    dateTaken = dateTaken,
    dateModified = dateModified,
    type = type,
    decision = decision,
    targetFolderId = targetFolderId,
)

private fun ItemEntity.toItem() =
    SessionItem(id, path, name, sizeBytes, dateTaken, dateModified, type, decision, targetFolderId)

private fun decodeSetup(name: String, sources: String, mediaTypes: Int, sort: SortOrder, seed: Long) = SessionSetup(
    name = name,
    sources = if (sources.isEmpty()) emptyList() else sources.split(SOURCE_SEPARATOR),
    mediaTypes = MediaType.entries.filterTo(mutableSetOf()) { mediaTypes and (1 shl it.ordinal) != 0 },
    sort = sort,
    seed = seed,
)

private fun SessionEntity.toInfo(total: Int, undecided: Int) = SessionInfo(
    id = id,
    setup = decodeSetup(name, sources, mediaTypes, SortOrder(sortField, ascending), seed),
    cursor = cursor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    total = total,
    undecided = undecided,
)

private fun SessionWithCounts.toInfo() = SessionInfo(
    id = id,
    setup = decodeSetup(name, sources, mediaTypes, SortOrder(sortField, ascending), seed),
    cursor = cursor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    total = total,
    undecided = undecided,
)

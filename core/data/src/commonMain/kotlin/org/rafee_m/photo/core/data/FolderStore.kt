package org.rafee_m.photo.core.data

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.session.TargetFolder

/**
 * Target folders. [folders] is the library of every folder ever used (name, colour); each session has its own ordered
 * row of them for its tray ([sessionFolders]); universal folders ([universalFolders]) are copied into new sessions.
 * Renaming and colours come with the settings screen.
 */
class FolderStore internal constructor(private val db: PhotoDatabase) {
    private val dao = db.folderDao()

    /** Every folder known, in the order added. */
    val folders: Flow<List<TargetFolder>> = dao.observe().map { rows -> rows.map { it.toFolder() } }

    /** The folders of session [sessionId]'s tray, in its order. */
    fun sessionFolders(sessionId: Long): Flow<List<TargetFolder>> =
        dao.observeSession(sessionId).map { rows -> rows.map { it.toFolder() } }

    /** Adds [path] to the library and returns it; returns the existing folder if it is already there. */
    suspend fun add(path: String): TargetFolder = write { addRow(path) }.toFolder()

    /** Adds [path] (to the library if new) at the end of session [sessionId]'s tray, unless it is already there. */
    suspend fun addToSession(sessionId: Long, path: String): TargetFolder = write {
        val row = addRow(path)
        dao.insertSessionFolders(listOf(SessionFolderEntity(sessionId, row.id, dao.nextSessionPosition(sessionId))))
        row
    }.toFolder()

    /**
     * Takes [folderId] out of session [sessionId]'s tray; other sessions and the library keep it. Pending moves into
     * it must be cleared in the session first (`SessionEngine.undecideMovesTo`).
     */
    suspend fun removeFromSession(sessionId: Long, folderId: Long) = write {
        dao.removeFromSession(sessionId, folderId)
    }

    /** Replaces session [sessionId]'s tray with [folderIds], in that order. */
    suspend fun setSessionFolders(sessionId: Long, folderIds: List<Long>) = write {
        dao.clearSession(sessionId)
        dao.insertSessionFolders(folderIds.mapIndexed { i, id -> SessionFolderEntity(sessionId, id, i) })
    }

    /** The universal folders in their order, then every change (Settings → Universal folders). */
    val universal: Flow<List<TargetFolder>> = dao.observeUniversal().map { rows -> rows.map { it.toFolder() } }

    /** The universal folders, in their order: copied into every new session unless the user leaves them out. */
    suspend fun universalFolders(): List<TargetFolder> = dao.universal().map { it.toFolder() }

    /**
     * Changes the universal folders' order (ids) with [transform], reading and writing in one transaction, so two
     * quick changes can never both start from the same old order and lose one.
     */
    suspend fun updateUniversal(transform: (List<Long>) -> List<Long>) = write {
        val ids = dao.universal().map { it.id }
        val changed = transform(ids)
        if (changed != ids) {
            dao.clearUniversal()
            changed.forEachIndexed { i, id -> dao.setUniversal(id, i) }
        }
    }

    /**
     * Makes exactly [paths] universal, in that order, adding new ones to the library: one transaction, so nobody
     * watching [universal] sees a half-written state (the folder step's Save).
     */
    suspend fun setUniversalPaths(paths: List<String>) = write {
        val ids = paths.map { addRow(it).id }
        dao.clearUniversal()
        ids.distinct().forEachIndexed { i, id -> dao.setUniversal(id, i) }
    }

    private suspend fun addRow(path: String): FolderEntity {
        val clean = path.trimEnd('/')
        return dao.byPath(clean) ?: run {
            val count = dao.count()
            val row = FolderEntity(
                path = clean,
                name = clean.substringAfterLast('/'),
                colorIndex = count,
                position = count,
            )
            row.copy(id = dao.insert(row))
        }
    }

    private suspend fun <T> write(block: suspend () -> T): T =
        db.useWriterConnection { connection -> connection.immediateTransaction { block() } }
}

private fun FolderEntity.toFolder() = TargetFolder(id, path, name, colorIndex, universal = universalPosition != null)

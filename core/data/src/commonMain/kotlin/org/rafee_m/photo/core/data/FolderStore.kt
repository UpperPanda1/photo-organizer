package org.rafee_m.photo.core.data

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.rafee_m.photo.core.session.TargetFolder

/**
 * The target folders shown in the swipe screen's tray, in the order they were added. Removing and renaming come
 * with the settings screen (a removed folder must first be cleared from pending moves).
 */
class FolderStore internal constructor(private val db: PhotoDatabase) {
    private val dao = db.folderDao()

    val folders: Flow<List<TargetFolder>> = dao.observe().map { rows -> rows.map { it.toFolder() } }

    /** Adds [path] at the end of the tray and returns it; returns the existing folder if it is already there. */
    suspend fun add(path: String): TargetFolder {
        val clean = path.trimEnd('/')
        return db.useWriterConnection { connection ->
            connection.immediateTransaction {
                dao.byPath(clean) ?: run {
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
        }.toFolder()
    }
}

private fun FolderEntity.toFolder() = TargetFolder(id, path, name, colorIndex)

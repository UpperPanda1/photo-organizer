package org.rafee_m.photo.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Looks on shared storage with plain file access. Without access to it ([hasAccess]) it finds no problem at all:
 * Android 8–10 then hides every folder, and calling them all missing would be wrong.
 */
class AndroidFolderCheck(private val hasAccess: () -> Boolean) : FolderCheck {
    override suspend fun problems(paths: List<String>): Map<String, FolderProblem> = withContext(Dispatchers.IO) {
        if (!hasAccess()) return@withContext emptyMap()
        buildMap {
            for (path in paths) {
                val folder = File(path)
                if (folder.isDirectory) continue
                put(path, if (storageGone(folder)) FolderProblem.NO_STORAGE else FolderProblem.NOT_FOUND)
            }
        }
    }
}

package org.rafee_m.photo

import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FileOperations
import org.rafee_m.photo.core.data.FileResult

/** Deletes from [files] (moves are not used by Find Duplicates); paths in [refused] fail as the system would. */
internal class FakeFileOperations(private val files: FakeDedupFiles) : FileOperations {
    val refused = HashSet<String>()
    val deleted = mutableListOf<String>()
    val announced = mutableListOf<String>()

    override suspend fun delete(path: String): FileResult {
        if (path in refused) return FileResult.Failed(FailureReason.NOT_ALLOWED)
        deleted += path
        files.deleted += path
        return FileResult.Done()
    }

    override suspend fun move(path: String, targetFolder: String): FileResult = error("not used")

    override fun announce(paths: Collection<String>) {
        announced += paths
    }
}

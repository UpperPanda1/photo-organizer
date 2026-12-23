package org.rafee_m.photo

import kotlinx.coroutines.CompletableDeferred
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FileOperations
import org.rafee_m.photo.core.data.FileResult

/** Deletes from [files] (moves are not used by Find Duplicates); paths in [refused] fail as the system would. */
internal class FakeFileOperations(private val files: FakeDedupFiles) : FileOperations {
    val refused = HashSet<String>()
    val deleted = mutableListOf<String>()
    val announced = mutableListOf<String>()

    /** When set, a delete waits for it before it happens (to act while one is in progress). */
    @Volatile var gate: CompletableDeferred<Unit>? = null

    @Volatile var started = 0

    override suspend fun isChanged(path: String, sizeBytes: Long, modifiedMillis: Long) = error("not used")

    override suspend fun delete(path: String): FileResult {
        started++
        gate?.await()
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

package org.rafee_m.photo.core.dedup

/** A file's size and date changed as read just before deleting; null when it no longer exists. */
data class FileState(val sizeBytes: Long, val modifiedMillis: Long)

enum class DeleteCheck {
    OK,

    /** Already gone: nothing to do. */
    GONE,

    /** Changed since the scan: its set may no longer be true. */
    CHANGED,

    /** No kept member of its set is still there unchanged (and a different file): deleting would lose the picture. */
    NO_KEEPER,
}

/**
 * The last check before a permanent delete (results can be hours old). Dates compare to the second: MediaStore
 * stores seconds, the file system milliseconds.
 */
object ApplyCheck {
    private const val MILLIS_PER_SECOND = 1_000L

    fun check(
        victim: MediaFile,
        now: FileState?,
        kept: List<Pair<MediaFile, FileState?>>,
        sameFile: (String, String) -> Boolean,
    ): DeleteCheck = when {
        now == null -> DeleteCheck.GONE
        !unchanged(victim, now) -> DeleteCheck.CHANGED
        kept.none { (file, state) -> unchanged(file, state) && !sameFile(victim.path, file.path) } ->
            DeleteCheck.NO_KEEPER
        else -> DeleteCheck.OK
    }

    private fun unchanged(file: MediaFile, state: FileState?): Boolean = state != null &&
        state.sizeBytes == file.sizeBytes &&
        state.modifiedMillis / MILLIS_PER_SECOND == file.modifiedMillis / MILLIS_PER_SECOND
}

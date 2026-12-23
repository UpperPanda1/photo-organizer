package org.rafee_m.photo.core.dedup

/** A file's size and date changed as read just before deleting; null when it no longer exists. */
data class FileState(val sizeBytes: Long, val modifiedMillis: Long) {
    /**
     * Whether this is still the file listed with this size and date. Dates compare to the second: MediaStore stores
     * seconds, the file system milliseconds.
     */
    fun matches(listedBytes: Long, listedModifiedMillis: Long): Boolean =
        sizeBytes == listedBytes && modifiedMillis / MILLIS_PER_SECOND == listedModifiedMillis / MILLIS_PER_SECOND

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}

enum class DeleteCheck {
    OK,

    /** Already gone: nothing to do. */
    GONE,

    /** Changed since the scan: its set may no longer be true. */
    CHANGED,

    /** No kept member of its set is still there unchanged (and a different file): deleting would lose the picture. */
    NO_KEEPER,
}

/** The last check before a permanent delete (results can be hours old). */
object ApplyCheck {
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

    private fun unchanged(file: MediaFile, state: FileState?): Boolean =
        state != null && state.matches(file.sizeBytes, file.modifiedMillis)
}

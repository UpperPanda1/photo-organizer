package org.rafee_m.photo.core.data

/** Outcome of one file operation. */
sealed interface FileResult {
    /** Done (or found already done). [newPath] is where a moved file now is. */
    data class Done(val newPath: String? = null) : FileResult

    data class Failed(val reason: FailureReason) : FileResult
}

/** Why an operation failed, for the user. */
enum class FailureReason {
    /** The file is no longer there and was not found at the destination either. */
    MISSING,

    /** The system refused (no access, read-only storage, file in use). */
    NOT_ALLOWED,

    /** The copy did not match the original; the original was kept. */
    COPY_MISMATCH,

    /** The target folder could not be created. */
    NO_TARGET_FOLDER,

    /** The target folder's storage has less space left than the file needs; the original was kept. */
    NO_SPACE,

    /** The file's storage is not connected (an SD card taken out): the file may still exist there. */
    NO_STORAGE,

    /** The file at this path is not the one the user decided on: changed, or replaced by another one, since. */
    CHANGED,

    /** The target folder was removed from the app. */
    UNKNOWN_FOLDER,
}

/**
 * Deletes and moves files. Every operation is safe to repeat: an interrupted apply can simply run again.
 * Nothing here asks for confirmation; callers only pass decisions the user confirmed, and check first that the path
 * still holds the file the user saw ([isChanged]; Find Duplicates: `ApplyCheck`).
 */
interface FileOperations {
    /**
     * Whether something else than the file listed with [sizeBytes] and [modifiedMillis] is at [path] now: the file was
     * edited, or another one took its name. False when nothing is there: [delete] and [move] tell a file already
     * dealt with from one whose storage is gone.
     */
    suspend fun isChanged(path: String, sizeBytes: Long, modifiedMillis: Long): Boolean

    /** Deletes permanently. A file that is already gone counts as done, unless its whole storage is gone. */
    suspend fun delete(path: String): FileResult

    /**
     * Moves [path] into [targetFolder] (created if needed). Same volume: rename. Otherwise copy, verify size and
     * SHA-256, then delete the original. A different file with the same name in the target is kept and this one
     * becomes "name (1).ext"; an identical file already there means the move is done and only the original is
     * removed.
     */
    suspend fun move(path: String, targetFolder: String): FileResult

    /**
     * These paths changed (gone, new, or another photo now): the app forgets the pictures it remembers and gallery
     * apps are told.
     */
    fun announce(paths: Collection<String>)
}

/** "a.jpg" → "a (1).jpg", "a" → "a (1)", "archive.tar.gz" → "archive.tar (1).gz". */
fun numberedName(name: String, number: Int): String {
    val dot = name.lastIndexOf('.')
    return if (dot <= 0) "$name ($number)" else "${name.substring(0, dot)} ($number)${name.substring(dot)}"
}

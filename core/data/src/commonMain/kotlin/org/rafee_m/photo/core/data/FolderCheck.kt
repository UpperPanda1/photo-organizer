package org.rafee_m.photo.core.data

/** Why a folder the user saved cannot be searched now. */
enum class FolderProblem {
    /** Moved, renamed or deleted since. */
    NOT_FOUND,

    /** The SD card or drive it is on is not there: the folder may well be, once that is back. */
    NO_STORAGE,
}

/** Looks whether saved folders are still there. */
fun interface FolderCheck {
    /** Those of [paths] that cannot be searched now, and why. Safe to call from the main thread. */
    suspend fun problems(paths: List<String>): Map<String, FolderProblem>
}

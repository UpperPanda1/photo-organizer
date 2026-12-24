package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.dedup.FileState

/** What carrying out a batch rename needs from the phone's storage. Every function blocks. */
interface RenameFiles {
    /** Size and date changed of the file at [path]; null when there is none. */
    fun state(path: String): FileState?

    /** Whether anything, a folder too, has this name. */
    fun isTaken(path: String): Boolean

    /** False when the storage [path] is on is not there (a card taken out): its files are not deleted. */
    fun isConnected(path: String): Boolean

    /**
     * Gives the file another name in its folder; false when the system refuses. The caller makes sure that [to] is
     * free: the system would replace a file there without a word.
     */
    fun rename(from: String, to: String): Boolean

    /** Tells gallery apps that these paths changed (gone or new). */
    fun announce(paths: Collection<String>)
}

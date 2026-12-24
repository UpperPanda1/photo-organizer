package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup

/** A top-level storage location the picker starts from (internal storage, an SD card). */
data class StorageRoot(val path: String, val label: String, val removable: Boolean)

/** One row in the folder picker: a folder, or a photo/video file. */
data class FolderEntry(
    val path: String,
    val name: String,
    /** Null for a folder. */
    val type: MediaType?,
    val sizeBytes: Long = 0,
    /** When the folder or file was last changed, in milliseconds; 0 when unknown. */
    val modifiedMillis: Long = 0,
) {
    val isFolder: Boolean get() = type == null
}

/** Read-only access to the photos and videos on the device. Needs storage access to return anything. */
interface MediaLibrary {
    fun roots(): List<StorageRoot>

    /** Sub-folders and photo/video files directly in [folder]: folders first, then by name. Hidden ones left out. */
    suspend fun list(folder: String): List<FolderEntry>

    /**
     * The photos/videos in [SessionSetup.sources] (folders include their sub-folders) of the chosen media types,
     * each once, in the setup's sort order. Item ids are 0; the store assigns them. Can take a while with thousands of
     * photos the system knows no date for: they are opened. Cancelling stops it.
     */
    suspend fun scan(setup: SessionSetup): List<SessionItem>
}

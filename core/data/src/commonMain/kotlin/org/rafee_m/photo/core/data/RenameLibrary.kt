package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.session.MediaType

/** Finds the photos to rename and what their new names can be made of (a `RenameBatch`'s input). Writes nothing. */
interface RenameLibrary {
    /**
     * The photos and videos in [sources] (folders with their sub-folders, and single files) as the system's index
     * knows them; none is opened. Folders hidden from galleries are left out, as in Swipe & Organize: they belong to
     * other apps, which look for their files by name.
     */
    suspend fun photos(sources: List<String>, mediaTypes: Set<MediaType>): List<RenameFile>

    /** Every name in the folders of [files], hidden ones too: folder to names. */
    suspend fun namesAround(files: List<RenameFile>): Map<String, List<String>> =
        namesIn(files.mapTo(LinkedHashSet()) { it.folder })

    /** The same for any [folders]; one that does not exist has no names. */
    suspend fun namesIn(folders: Set<String>): Map<String, List<String>>

    /**
     * [files], in the same order, with the camera's clock and name read from each, and the date taken where the index
     * has none. Opens every file: pass only those that need it (`RenameRule.needsCameraData`).
     */
    suspend fun withCameraData(files: List<RenameFile>): List<RenameFile>

    /**
     * [files] as they are on the storage now, which the index can be behind of: without those that are gone, and with
     * the size and date of those that were edited (whose camera data has to be read again). Asks for each file.
     */
    suspend fun asStored(files: List<RenameFile>): List<RenameFile>

    /** What the phone's clock showed at [millis]. */
    fun phoneTime(millis: Long): PhotoTime
}

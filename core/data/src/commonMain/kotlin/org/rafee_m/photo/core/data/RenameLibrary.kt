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
    suspend fun namesAround(files: List<RenameFile>): Map<String, List<String>>

    /**
     * [files], in the same order, with the camera's clock and name read from each, and the date taken where the index
     * has none. Opens every file: pass only those that need it (`RenameRule.needsCameraData`).
     */
    suspend fun withCameraData(files: List<RenameFile>): List<RenameFile>

    /** What the phone's clock showed at [millis]. */
    fun phoneTime(millis: Long): PhotoTime
}

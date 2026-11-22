package org.rafee_m.photo.feature.organizer.settings

/** Identifiers tests use to find the controls of Settings → Universal folders. */
object UniversalFoldersTestTags {
    fun add(folderId: Long) = "universal_add_$folderId"

    fun remove(folderId: Long) = "universal_remove_$folderId"

    fun moveUp(folderId: Long) = "universal_up_$folderId"

    fun moveDown(folderId: Long) = "universal_down_$folderId"
}

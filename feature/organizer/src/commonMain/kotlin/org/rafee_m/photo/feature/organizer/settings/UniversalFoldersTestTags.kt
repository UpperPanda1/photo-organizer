package org.rafee_m.photo.feature.organizer.settings

/** Identifiers tests use to find the controls of Settings → Universal folders. */
object UniversalFoldersTestTags {
    const val ADD = "universal_add"

    fun remove(folderId: Long) = "universal_remove_$folderId"

    fun handle(folderId: Long) = "universal_handle_$folderId"
}

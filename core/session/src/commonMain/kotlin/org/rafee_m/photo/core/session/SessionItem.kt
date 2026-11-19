package org.rafee_m.photo.core.session

/** What the user chose for an item. Nothing happens on disk until the review screen applies it. */
enum class Decision { UNDECIDED, KEEP, DELETE, MOVE }

enum class MediaType { PHOTO, VIDEO }

/**
 * One photo or video in a session, with the choice made for it.
 * [targetFolderId] is set exactly when [decision] is [Decision.MOVE].
 */
data class SessionItem(
    val id: Long,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val dateTaken: Long,
    val dateModified: Long,
    val type: MediaType,
    val decision: Decision = Decision.UNDECIDED,
    val targetFolderId: Long? = null,
)

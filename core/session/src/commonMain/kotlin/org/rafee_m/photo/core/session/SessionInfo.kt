package org.rafee_m.photo.core.session

/** What the user chose when starting a session. */
data class SessionSetup(
    val name: String,
    /** Folders and/or single files the session was built from, as absolute paths. */
    val sources: List<String>,
    val mediaTypes: Set<MediaType> = MediaType.entries.toSet(),
    val sort: SortOrder = SortOrder(),
    /** Fixes the order of [SortField.RANDOM]; chosen once when the session is created. */
    val seed: Long = 0,
)

/** A saved session as shown in the session list. */
data class SessionInfo(
    val id: Long,
    val setup: SessionSetup,
    val cursor: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val total: Int,
    val undecided: Int,
)

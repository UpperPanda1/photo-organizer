package org.rafee_m.photo.core.session

/**
 * A folder photos can be moved into. Each session has its own row of them; the folder itself (name, colour) is shared.
 * It need not exist yet; it is created when a move into it is applied. [colorIndex] picks the tile colour from the
 * theme's folder palette. [universal] folders are offered to every new session (all of them when it starts with
 * "Skip").
 */
data class TargetFolder(
    val id: Long,
    val path: String,
    val name: String,
    val colorIndex: Int,
    val universal: Boolean = false,
)

/** Where a new session's tray gets the universal folders: before or after the folders chosen for it. */
enum class UniversalPlacement { START, END }

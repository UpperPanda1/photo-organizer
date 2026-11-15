package org.rafee_m.photo.core.session

/**
 * A folder photos can be moved into. Shared by all sessions. The folder need not exist yet; it is created when a
 * move into it is applied. [colorIndex] picks the tile colour from the theme's folder palette.
 */
data class TargetFolder(val id: Long, val path: String, val name: String, val colorIndex: Int)

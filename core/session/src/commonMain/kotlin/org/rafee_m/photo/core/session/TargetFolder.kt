package org.rafee_m.photo.core.session

/**
 * A folder photos can be moved into. Each session has its own row of them; the folder itself (name, colour) is shared.
 * It need not exist yet; it is created when a move into it is applied. [colorIndex] picks the tile colour from the
 * theme's folder palette. [universal] folders are copied into every new session unless the user leaves them out.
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

/**
 * The folder ids a new session's tray starts with: [chosen] plus [universal] (in their own order) at [placement].
 * A folder in both appears once, where the universal ones go. Pass no universal folders to leave them out.
 */
fun sessionFolderIds(chosen: List<Long>, universal: List<Long>, placement: UniversalPlacement): List<Long> {
    val own = chosen.filter { it !in universal }
    return when (placement) {
        UniversalPlacement.START -> universal + own
        UniversalPlacement.END -> own + universal
    }.distinct()
}

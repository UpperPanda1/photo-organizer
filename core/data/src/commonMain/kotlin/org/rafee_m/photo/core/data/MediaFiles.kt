package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.session.MediaType

private val PhotoExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "avif", "dng")
private val VideoExtensions = setOf("mp4", "m4v", "mkv", "webm", "3gp", "mov", "avi")

/** Photo or video by file extension (case-insensitive); null for anything else. */
fun mediaTypeOf(fileName: String): MediaType? {
    val extension = fileName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
    return when (extension) {
        in PhotoExtensions -> MediaType.PHOTO
        in VideoExtensions -> MediaType.VIDEO
        else -> null
    }
}

/** Folders first, then case-insensitive by name. */
internal val FolderEntryOrder: Comparator<FolderEntry> =
    compareBy<FolderEntry> { !it.isFolder }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

/** A MediaStore `WHERE` clause and its arguments. */
internal data class Selection(val clause: String, val args: List<String>)

private const val PATH_COLUMN = "_data"

/**
 * Selects rows under any of [folders] (recursively) or equal to any of [files]. `%`, `_` and `\` in paths are
 * escaped so they match literally.
 */
internal fun pathSelection(folders: List<String>, files: List<String>): Selection {
    val parts = folders.map { "$PATH_COLUMN LIKE ? ESCAPE '\\'" } + files.map { "$PATH_COLUMN = ?" }
    val args = folders.map { escapeLike(it.trimEnd('/')) + "/%" } + files
    return Selection(parts.joinToString(" OR ", prefix = "(", postfix = ")"), args)
}

internal fun escapeLike(value: String): String = buildString {
    value.forEach { char ->
        if (char == '%' || char == '_' || char == '\\') append('\\')
        append(char)
    }
}

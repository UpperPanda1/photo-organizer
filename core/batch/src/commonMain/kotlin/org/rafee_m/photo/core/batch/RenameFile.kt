package org.rafee_m.photo.core.batch

/** A time as a clock showed it: no time zone. */
data class PhotoTime(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val second: Int,
    val millis: Int = 0,
)

/**
 * A photo or video to rename. [takenMillis] is null when the file has no date taken. [takenTime] is that date as the
 * camera's clock showed it (EXIF), so a photo from a journey keeps its local time; null: the phone's zone is used.
 */
data class RenameFile(
    val path: String,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val takenMillis: Long? = null,
    val takenTime: PhotoTime? = null,
    val width: Int? = null,
    val height: Int? = null,
    val camera: String? = null,
) {
    val folder: String get() = path.substringBeforeLast('/', "")
    val name: String get() = path.substringAfterLast('/')

    /** The folder as the user knows it; null directly on the storage, whose own name ("0") says nothing. */
    val folderName: String? get() = folder.takeUnless(StorageRoot::matches)?.substringAfterLast('/')
}

/** Where Android mounts the internal storage and each card: "0" and "1A2B-3C4D" are no folder names of the user's. */
private val StorageRoot = Regex("""/storage/(emulated/\d+|[^/]+)""")

internal enum class FileKind { STILL, RAW, VIDEO }

/** Raw formats the app does not list: such a file is not on any screen, so it follows its JPEG (see [PhotoGroups]). */
private val UnlistedRawExtensions = setOf("cr2", "cr3", "nef", "arw", "orf", "rw2", "raf", "pef", "srw")
private val VideoExtensions = setOf("mp4", "m4v", "mkv", "webm", "3gp", "mov", "avi")
private val StillExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "avif")
private const val DNG = "dng"

/** Files that belong to a photo by its base name: edits (XMP, iPhone's AAE), camera previews (THM), raw files. */
private val FollowerExtensions = UnlistedRawExtensions + setOf("xmp", "aae", "thm")

internal fun kindOf(extension: String): FileKind = when (extension.lowercase()) {
    DNG, in UnlistedRawExtensions -> FileKind.RAW
    in VideoExtensions -> FileKind.VIDEO
    else -> FileKind.STILL
}

/** Whether the app lists files with this [extension] as photos or videos. */
internal fun isListed(extension: String): Boolean =
    extension.lowercase().let { it == DNG || it in StillExtensions || it in VideoExtensions }

internal fun followsBaseName(extension: String): Boolean = extension.lowercase() in FollowerExtensions

/** "IMG_1.jpg" → "IMG_1"; a name without a dot, or with only a leading one, is all stem. */
internal fun stemOf(name: String): String = name.lastIndexOf('.').let { if (it <= 0) name else name.substring(0, it) }

/** "IMG_1.jpg" → "jpg", empty when there is none. */
internal fun extensionOf(name: String): String = endingOf(name).removePrefix(".")

/** "IMG_1.jpg" → ".jpg", empty when there is none. */
internal fun endingOf(name: String): String = name.substring(stemOf(name).length)

/**
 * Two names with the same key are one file to shared storage. It ignores letter case; on phones that came with Android
 * 11 or later also how a letter is written: "ß" is "ss", an "é" may be one character or two, and invisible characters
 * do not count (Linux' full case folding of normalized text). Letter by letter, so the key of a whole name is the keys
 * of its parts.
 */
fun nameKey(name: String): String =
    if (name.all { it < FIRST_BEYOND_ASCII }) name.lowercase() else foldedKey(name)

private fun foldedKey(name: String): String = buildString {
    for (char in decomposed(name).lowercase()) {
        when {
            char < FIRST_BEYOND_ASCII -> append(char)
            char == FINAL_SIGMA -> append(SIGMA)
            char.isIgnorable() -> Unit
            else -> char.uppercase().let { if (it.length > 1) append(it.lowercase()) else append(char) }
        }
    }
}

/** Takes accents off their letters into characters of their own (Unicode's form D). */
internal expect fun decomposed(text: String): String

/** Soft hyphen, joiners, direction marks and variation selectors, such as the one that colours an emoji. */
private fun Char.isIgnorable() =
    this == '\u00AD' || this == '\u034F' || this in '\u200B'..'\u200F' || this in '\u202A'..'\u202E' ||
        this in '\u2060'..'\u206F' || this in '\uFE00'..'\uFE0F' || this == '\uFEFF'

private const val FIRST_BEYOND_ASCII = '\u0080'
private const val SIGMA = 'σ'
private const val FINAL_SIGMA = 'ς'

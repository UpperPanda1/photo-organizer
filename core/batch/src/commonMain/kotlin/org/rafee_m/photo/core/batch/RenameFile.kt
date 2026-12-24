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
}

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

/** Shared storage ignores letter case: two names with the same key are one file. */
internal fun nameKey(name: String): String = name.lowercase()

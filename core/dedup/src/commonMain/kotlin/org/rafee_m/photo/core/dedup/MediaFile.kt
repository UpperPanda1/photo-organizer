package org.rafee_m.photo.core.dedup

/**
 * One photo or video as the listing found it (no file is opened to learn any of this). [width] and [height] are
 * what the listing reports (used for the pixel count, which turning does not change; the shape comes from the
 * decode); 0 when unknown. [dateTaken] is the camera's capture time in milliseconds,
 * null when the file has none (messenger copies, downloads, screenshots): never a substitute such as the date
 * changed, which copies made together share.
 */
data class MediaFile(
    val path: String,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val dateTaken: Long?,
    val width: Int,
    val height: Int,
    /** Degrees the stored picture is turned when shown (0, 90, 180, 270). */
    val orientation: Int = 0,
    val isVideo: Boolean = false,
    /** MediaStore's change counter (Android 11+); null when unknown. */
    val generation: Long? = null,
) {
    val folder: String get() = path.substringBeforeLast('/', "")
    val name: String get() = path.substringAfterLast('/')
    val pixels: Long get() = width.toLong() * height

    /** Screens of one app share their layout, so they are compared more strictly (or not at all). */
    val isScreenshot: Boolean
        get() = "/screenshots/" in path.lowercase() || name.lowercase().startsWith("screenshot")

    /** Where a camera app saves its photos (`DCIM/Camera`, `DCIM/100ANDRO`, ...). */
    val inCameraFolder: Boolean get() = "/dcim/" in path.lowercase()
}

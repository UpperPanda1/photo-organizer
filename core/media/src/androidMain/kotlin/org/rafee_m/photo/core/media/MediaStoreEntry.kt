package org.rafee_m.photo.core.media

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore

/**
 * A file's MediaStore entry: its `content://` address in the image or video collection, its type, (read on Android 8–9
 * only, where stored thumbnails need it) a photo's orientation in degrees, and the size MediaStore has noted (null:
 * none).
 */
data class MediaStoreEntry(
    val uri: Uri,
    val mimeType: String?,
    val isVideo: Boolean = false,
    val orientationDegrees: Int = 0,
    val sizeBytes: Long? = null,
)

/**
 * MediaStore's entry for the photo or video at [path] (one indexed lookup by path), or null when MediaStore does not
 * know it or it is neither. Android 10+ names the file's volume; before that every entry is in "external". Blocking:
 * call it off the main thread; [signal] cancels it.
 */
fun mediaStoreEntry(
    resolver: ContentResolver,
    path: String,
    signal: CancellationSignal? = null,
): MediaStoreEntry? {
    val withVolume = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val projection = listOfNotNull(
        MediaStore.MediaColumns._ID,
        MediaStore.Files.FileColumns.MEDIA_TYPE,
        MediaStore.MediaColumns.MIME_TYPE,
        if (withVolume) MediaStore.MediaColumns.VOLUME_NAME else ORIENTATION,
        MediaStore.MediaColumns.SIZE,
    ).toTypedArray()
    val files = MediaStore.Files.getContentUri(EXTERNAL)

    @Suppress("DEPRECATION") // DATA is the documented way to match a file path with all-files access.
    val selection = "${MediaStore.MediaColumns.DATA} = ?"
    return resolver.query(files, projection, selection, arrayOf(path), null, signal)?.use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        val id = cursor.getLong(0)
        val volume = if (withVolume) cursor.getString(VOLUME_COLUMN) ?: EXTERNAL else EXTERNAL
        val isVideo = when (cursor.getInt(1)) {
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> false
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> true
            else -> return@use null
        }
        val collection = if (isVideo) {
            MediaStore.Video.Media.getContentUri(volume)
        } else {
            MediaStore.Images.Media.getContentUri(volume)
        }
        val orientation = if (withVolume) 0 else cursor.getInt(ORIENTATION_COLUMN)
        val size = if (cursor.isNull(SIZE_COLUMN)) null else cursor.getLong(SIZE_COLUMN)
        MediaStoreEntry(ContentUris.withAppendedId(collection, id), cursor.getString(2), isVideo, orientation, size)
    }
}

/** The external volume's name (`MediaStore.VOLUME_EXTERNAL`, a constant only from Android 10). */
private const val EXTERNAL = "external"
private const val VOLUME_COLUMN = 3
private const val ORIENTATION_COLUMN = 3
private const val SIZE_COLUMN = 4

/** A photo's orientation in degrees (`MediaStore.Images.ImageColumns.ORIENTATION`; in the files table on 8–9). */
private const val ORIENTATION = "orientation"

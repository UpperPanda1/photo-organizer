package org.rafee_m.photo.feature.organizer

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore

/** A file's MediaStore entry: its `content://` address in the image or video collection, and its type. */
internal data class MediaStoreEntry(val uri: Uri, val mimeType: String?)

/**
 * MediaStore's entry for the photo or video at [path] (one indexed lookup by path), or null when MediaStore does not
 * know it or it is neither. Android 10+ names the file's volume; before that every entry is in "external". Blocking:
 * call it off the main thread; [signal] cancels it.
 */
internal fun mediaStoreEntry(
    resolver: ContentResolver,
    path: String,
    signal: CancellationSignal? = null,
): MediaStoreEntry? {
    val withVolume = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val projection = listOfNotNull(
        MediaStore.MediaColumns._ID,
        MediaStore.Files.FileColumns.MEDIA_TYPE,
        MediaStore.MediaColumns.MIME_TYPE,
        if (withVolume) MediaStore.MediaColumns.VOLUME_NAME else null,
    ).toTypedArray()
    val files = MediaStore.Files.getContentUri(EXTERNAL)

    @Suppress("DEPRECATION") // DATA is the documented way to match a file path with all-files access.
    val selection = "${MediaStore.MediaColumns.DATA} = ?"
    return resolver.query(files, projection, selection, arrayOf(path), null, signal)?.use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        val id = cursor.getLong(0)
        val volume = if (withVolume) cursor.getString(VOLUME_COLUMN) ?: EXTERNAL else EXTERNAL
        val collection = when (cursor.getInt(1)) {
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> MediaStore.Images.Media.getContentUri(volume)
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> MediaStore.Video.Media.getContentUri(volume)
            else -> return@use null
        }
        MediaStoreEntry(ContentUris.withAppendedId(collection, id), cursor.getString(2))
    }
}

/** The external volume's name (`MediaStore.VOLUME_EXTERNAL`, a constant only from Android 10). */
private const val EXTERNAL = "external"
private const val VOLUME_COLUMN = 3

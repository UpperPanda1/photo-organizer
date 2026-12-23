package org.rafee_m.photo.core.data

import android.content.ContentResolver
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.session.MediaType
import java.io.File
import java.nio.file.Files

/**
 * The deduplicator's listing: MediaStore rows under the picked sources (no file opened; with size as stored,
 * orientation, the real capture time and, on Android 11+, the change counter), plus files in folders galleries skip
 * (`.nomedia`, such as WhatsApp's `Sent`), found by walking the picked folders.
 */
internal class DedupListing(private val resolver: ContentResolver) {
    fun list(scope: DedupScope): List<MediaFile> {
        val indexed = LinkedHashMap<String, MediaFile>()
        val (folders, files) = scope.sources.partition { File(it).isDirectory }
        val types = scope.mediaTypes.map { it.mediaStoreType() }
        (folders.map { it to true } + files.map { it to false }).chunked(MAX_PATHS_PER_QUERY).forEach { chunk ->
            val (folderChunk, fileChunk) = chunk.partition { it.second }
            val paths = pathSelection(folderChunk.map { it.first }, fileChunk.map { it.first })
            val clause = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (${types.joinToString()}) AND ${paths.clause}"
            resolver.query(filesUri(), projection(), clause, paths.args.toTypedArray(), null)?.use { cursor ->
                cursor.forEachFile { indexed.putIfAbsent(it.path, it) }
            }
        }
        if (scope.includeHidden) {
            folders.forEach { folder ->
                hiddenMedia(File(folder), scope.mediaTypes) { indexed.putIfAbsent(it.path, it) }
            }
            files.map(::File).filter { it.path !in indexed && it.isFile && it.isUnderNoMedia() }.forEach { file ->
                val type = mediaTypeOf(file.name)?.takeIf { it in scope.mediaTypes } ?: return@forEach
                indexed[file.path] = file.toMediaFile(type)
            }
        }
        return indexed.values.toList()
    }

    /** Files in folders with a `.nomedia` (in them or above), under [root]; dot-folders are caches and skipped. */
    private fun hiddenMedia(root: File, types: Set<MediaType>, add: (MediaFile) -> Unit) {
        fun walk(folder: File, hidden: Boolean) {
            val children = folder.listFiles() ?: return
            val here = hidden || children.any { it.name == NO_MEDIA }
            for (child in children.filterNot { it.name.startsWith(".") }) {
                if (child.isDirectory) {
                    // A linked folder is not followed: a link to a folder above would never end the walk.
                    if (!child.isAppPrivate() && !Files.isSymbolicLink(child.toPath())) walk(child, here)
                } else if (here) {
                    mediaTypeOf(child.name)?.takeIf { it in types }?.let { add(child.toMediaFile(it)) }
                }
            }
        }
        walk(root, hidden = root.isUnderNoMedia())
    }

    /** A folder above this file or folder has a `.nomedia` (what was picked can be deep inside a hidden folder). */
    private fun File.isUnderNoMedia(): Boolean =
        generateSequence(parentFile) { it.parentFile }.any { File(it, NO_MEDIA).exists() }

    private fun File.isAppPrivate(): Boolean =
        absolutePath.endsWith("/Android/data") || absolutePath.endsWith("/Android/obb")

    private fun File.toMediaFile(type: MediaType) = MediaFile(
        path = absolutePath,
        sizeBytes = length(),
        modifiedMillis = lastModified(),
        dateTaken = null, // no index entry: the capture time is unknown (most such files are messenger copies)
        width = 0,
        height = 0,
        isVideo = type == MediaType.VIDEO,
    )

    private fun filesUri() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Files.getContentUri("external")
    }

    private fun projection(): Array<String> = buildList {
        add(MediaStore.Files.FileColumns.DATA)
        add(MediaStore.Files.FileColumns.SIZE)
        add(MediaStore.Files.FileColumns.DATE_MODIFIED)
        add(COLUMN_DATE_TAKEN)
        add(MediaStore.Files.FileColumns.WIDTH)
        add(MediaStore.Files.FileColumns.HEIGHT)
        add(COLUMN_ORIENTATION)
        add(MediaStore.Files.FileColumns.MEDIA_TYPE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) add(COLUMN_GENERATION)
    }.toTypedArray()

    private fun Cursor.forEachFile(action: (MediaFile) -> Unit) {
        val columns = Columns(this)
        while (moveToNext()) {
            val path = getString(columns.path) ?: continue
            action(
                MediaFile(
                    path = path,
                    sizeBytes = getLong(columns.size),
                    modifiedMillis = getLong(columns.modified) * MILLIS_PER_SECOND,
                    // The real capture time only: a missing one stays missing (never the date changed).
                    dateTaken = getLong(columns.taken).takeIf { it > 0 },
                    width = getInt(columns.width),
                    height = getInt(columns.height),
                    orientation = columns.orientation.takeIf { it >= 0 }?.let(::getInt) ?: 0,
                    isVideo = getInt(columns.type) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO,
                    generation = columns.generation.takeIf { it >= 0 && !isNull(it) }?.let(::getLong),
                ),
            )
        }
    }

    /** Column positions; the optional ones are -1 where this Android version has none. */
    private class Columns(cursor: Cursor) {
        val path = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
        val size = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
        val modified = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
        val taken = cursor.getColumnIndexOrThrow(COLUMN_DATE_TAKEN)
        val width = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.WIDTH)
        val height = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.HEIGHT)
        val orientation = cursor.getColumnIndex(COLUMN_ORIENTATION)
        val type = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
        val generation = cursor.getColumnIndex(COLUMN_GENERATION)
    }

    private fun MediaType.mediaStoreType() = when (this) {
        MediaType.PHOTO -> MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
        MediaType.VIDEO -> MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
    }

    private companion object {
        const val MAX_PATHS_PER_QUERY = 400
        const val MILLIS_PER_SECOND = 1000L
        const val COLUMN_DATE_TAKEN = "datetaken" // MediaStore.MediaColumns.DATE_TAKEN, readable on all versions
        const val COLUMN_ORIENTATION = "orientation"
        const val COLUMN_GENERATION = "generation_modified"
        const val NO_MEDIA = ".nomedia"
    }
}

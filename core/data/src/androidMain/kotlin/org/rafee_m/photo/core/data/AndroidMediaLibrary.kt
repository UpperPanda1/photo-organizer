package org.rafee_m.photo.core.data

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.sortedFor
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes

/**
 * Lists folders through the file system (cheap: one directory at a time) and builds sessions from the
 * MediaStore index. Only photos the index has no date taken for are opened, to read it from their EXIF.
 */
class AndroidMediaLibrary(context: Context) : MediaLibrary {
    private val app = context.applicationContext
    private val resolver: ContentResolver = app.contentResolver

    override fun roots(): List<StorageRoot> {
        val primary = Environment.getExternalStorageDirectory()
        val roots = mutableListOf(StorageRoot(primary.absolutePath, label = "", removable = false))
        val storage = app.getSystemService(StorageManager::class.java)
        if (storage != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            storage.storageVolumes.filter { it.isRemovable }.forEach { volume ->
                val dir = volume.directory ?: return@forEach
                roots += StorageRoot(dir.absolutePath, volume.getDescription(app), removable = true)
            }
        } else {
            // Before Android 11: derive card roots from the app's own folder on each volume.
            app.getExternalFilesDirs(null).drop(1).filterNotNull().forEach { appDir ->
                val root = appDir.absolutePath.substringBefore("/Android/")
                roots += StorageRoot(root, File(root).name, removable = true)
            }
        }
        return roots
    }

    override suspend fun list(folder: String): List<FolderEntry> = withContext(Dispatchers.IO) {
        val children = File(folder).listFiles() ?: return@withContext emptyList()
        children.asSequence()
            .filter { !it.name.startsWith(".") }
            .mapNotNull(::entryOf)
            .sortedWith(FolderEntryOrder)
            .toList()
    }

    /**
     * A folder, or a photo/video file; null for anything else, or an entry gone or unreadable since it was listed.
     * One `stat` gives the type, size and date together (`File.isDirectory`, `length` and `lastModified` are one each).
     */
    private fun entryOf(file: File): FolderEntry? {
        val attributes = try {
            Files.readAttributes(file.toPath(), BasicFileAttributes::class.java)
        } catch (_: IOException) {
            return null
        }
        val modified = attributes.lastModifiedTime().toMillis()
        return when {
            attributes.isDirectory -> FolderEntry(file.absolutePath, file.name, type = null, modifiedMillis = modified)
            else -> mediaTypeOf(file.name)?.let { type ->
                FolderEntry(file.absolutePath, file.name, type, attributes.size(), modified)
            }
        }
    }

    override suspend fun scan(setup: SessionSetup): List<SessionItem> = withContext(Dispatchers.IO) {
        val (folders, files) = setup.sources.partition { File(it).isDirectory }
        val types = setup.mediaTypes.map { it.mediaStoreType() }
        val byPath = LinkedHashMap<String, IndexedItem>()
        // Bounded number of SQL arguments per query (SQLite allows 999).
        (folders.map { it to true } + files.map { it to false }).chunked(MAX_PATHS_PER_QUERY).forEach { chunk ->
            val (folderChunk, fileChunk) = chunk.partition { it.second }
            val paths = pathSelection(folderChunk.map { it.first }, fileChunk.map { it.first })
            val clause = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (${types.joinToString()}) AND ${paths.clause}"
            resolver.query(filesUri(), Projection, clause, paths.args.toTypedArray(), null)?.use { cursor ->
                cursor.forEachItem { found -> byPath.putIfAbsent(found.item.path, found) }
            }
        }
        byPath.values.toList().withDatesFromPhotos().sortedFor(setup.sort, setup.seed)
    }

    /**
     * The index has no date taken for a photo that names no time zone and whose file is more than a day younger, such
     * as any copied from a camera. Most photos without one have none (messengers remove it), but only the photo tells.
     */
    private suspend fun List<IndexedItem>.withDatesFromPhotos(): List<SessionItem> {
        val undated = filter { !it.dated && it.item.type == MediaType.PHOTO }.map { it.item.path }
        val dates = undated.zip(undated.mapReadingFiles { exifOf(it)?.clock()?.inPhoneZone() }).toMap()
        return map { (item, _) -> dates[item.path]?.let { item.copy(dateTaken = it) } ?: item }
    }

    private fun filesUri() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Files.getContentUri("external")
    }

    /** [dated]: the index has the date taken; else [item] has the date changed in its place. */
    private data class IndexedItem(val item: SessionItem, val dated: Boolean)

    private companion object {
        const val MAX_PATHS_PER_QUERY = 400
        const val VIDEO = MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
        const val MILLIS_PER_SECOND = 1000L
        const val COLUMN_DATE_TAKEN = "datetaken" // MediaStore.MediaColumns.DATE_TAKEN, readable on all versions
        val Projection = arrayOf(
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            COLUMN_DATE_TAKEN,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
        )

        fun MediaType.mediaStoreType() = when (this) {
            MediaType.PHOTO -> MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
            MediaType.VIDEO -> MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
        }

        /** Maps rows to items; rows without a path are skipped. Dates are milliseconds. */
        fun Cursor.forEachItem(action: (IndexedItem) -> Unit) {
            val path = getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
            val name = getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val size = getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val modified = getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
            val taken = getColumnIndexOrThrow(COLUMN_DATE_TAKEN)
            val type = getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
            while (moveToNext()) {
                val filePath = getString(path) ?: continue
                val modifiedMillis = getLong(modified) * MILLIS_PER_SECOND
                val takenMillis = getLong(taken).takeIf { it > 0 }
                val item = SessionItem(
                    id = 0,
                    path = filePath,
                    name = getString(name) ?: File(filePath).name,
                    sizeBytes = getLong(size),
                    dateTaken = takenMillis ?: modifiedMillis,
                    dateModified = modifiedMillis,
                    type = if (getInt(type) == VIDEO) MediaType.VIDEO else MediaType.PHOTO,
                )
                action(IndexedItem(item, dated = takenMillis != null))
            }
        }
    }
}

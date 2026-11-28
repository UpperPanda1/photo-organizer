package org.rafee_m.photo.core.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.dedup.FileState
import org.rafee_m.photo.core.dedup.MediaFile
import java.io.File
import java.io.IOException
import java.nio.file.Files

/**
 * The deduplicator's file access on Android, all off the main thread: [DedupListing], [FileDigests],
 * [GreyDecoder]. Nothing is written.
 */
class AndroidDedupFiles(context: Context) : DedupFiles {
    private val listing = DedupListing(context.applicationContext.contentResolver)

    override suspend fun list(scope: DedupScope): List<MediaFile> = withContext(Dispatchers.IO) { listing.list(scope) }

    override suspend fun sampleDigest(path: String): String? = withContext(Dispatchers.IO) { FileDigests.sample(path) }

    override suspend fun fullDigest(path: String): String? = withContext(Dispatchers.IO) { FileDigests.full(path) }

    override suspend fun decodeGrey(path: String): Decoded = withContext(Dispatchers.IO) { GreyDecoder.decode(path) }

    override suspend fun missing(paths: List<String>): List<String> =
        if (paths.isEmpty()) emptyList() else withContext(Dispatchers.IO) { paths.filterNot { File(it).exists() } }

    override fun state(path: String): FileState? {
        val file = File(path)
        return if (file.isFile) FileState(file.length(), file.lastModified()) else null
    }

    override fun sameFile(a: String, b: String): Boolean = try {
        Files.isSameFile(File(a).toPath(), File(b).toPath())
    } catch (_: IOException) {
        false
    }
}

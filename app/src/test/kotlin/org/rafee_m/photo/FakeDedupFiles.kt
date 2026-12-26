package org.rafee_m.photo

import kotlinx.coroutines.CompletableDeferred
import org.rafee_m.photo.core.data.Decoded
import org.rafee_m.photo.core.data.DedupFiles
import org.rafee_m.photo.core.data.DedupScope
import org.rafee_m.photo.core.dedup.FileState
import org.rafee_m.photo.core.dedup.GreyImage
import org.rafee_m.photo.core.dedup.MediaFile
import java.util.Random

/**
 * A file system for the deduplicator's screens: listed files, their bytes (as strings, for digests) and pictures,
 * every read counted. [gate], when set, holds each decode until completed (to watch a scan in progress).
 */
internal class FakeDedupFiles : DedupFiles {
    val files = mutableListOf<MediaFile>()
    private val contents = HashMap<String, String>()
    private val pictures = HashMap<String, GreyImage>()
    private val fullSizes = HashMap<String, Pair<Int, Int>>()
    val deleted = HashSet<String>()

    /** Files still there that the listing leaves out (a filter, or storage not ready). */
    val notListed = HashSet<String>()

    @Volatile var listings = 0

    @Volatile var decodes = 0

    /**
     * The threads decodes ran on. The fake returns at once, so the CPU work after a decode (fingerprint, keypoints)
     * runs there too.
     */
    val decodeThreads: MutableSet<Thread> = java.util.Collections.synchronizedSet(HashSet())

    @Volatile var failListing = false

    @Volatile var gate: CompletableDeferred<Unit>? = null

    /** Holds the listing: the only way to hold a scan that has every result saved and decodes nothing. */
    @Volatile var listingGate: CompletableDeferred<Unit>? = null

    /**
     * [listed]: the width and height the listing reports (0 to 0 for a file found only in a hidden folder);
     * [fullSize]: what the decode reads from the file's header (unknown when null).
     */
    @Suppress("LongParameterList") // a file's listed facts and what its decode reads
    fun photo(
        path: String,
        picture: GreyImage,
        content: String = "bytes:$path",
        taken: Long? = null,
        listed: Pair<Int, Int> = picture.width * 8 to picture.height * 8,
        fullSize: Pair<Int, Int>? = null,
    ): MediaFile {
        val file = MediaFile(path, content.length.toLong(), MODIFIED, taken, listed.first, listed.second)
        files += file
        fullSize?.let { fullSizes[path] = it }
        contents[path] = content
        pictures[path] = picture
        return file
    }

    /** The file at [path] is saved again by another app: new size and date. */
    fun change(path: String) {
        val index = files.indexOfFirst { it.path == path }
        files[index] = files[index].copy(sizeBytes = files[index].sizeBytes + 1, modifiedMillis = MODIFIED + 60_000)
    }

    override suspend fun list(scope: DedupScope): List<MediaFile> {
        listings++
        check(!failListing) { "storage refused" }
        listingGate?.await()
        return files.filter { it.path !in deleted && it.path !in notListed }
    }

    override suspend fun sampleDigest(path: String) = contents[path]?.let { "s:${it.hashCode()}:${it.length}" }

    override suspend fun fullDigest(path: String) = contents[path]

    override suspend fun decodeGrey(path: String): Decoded {
        decodes++
        decodeThreads += Thread.currentThread()
        gate?.await()
        val (fullWidth, fullHeight) = fullSizes[path] ?: (0 to 0)
        return pictures[path]?.let { Decoded.Image(it, fullWidth, fullHeight) } ?: Decoded.Unreadable
    }

    override fun state(path: String): FileState? =
        files.firstOrNull { it.path == path && it.path !in deleted }?.let { FileState(it.sizeBytes, it.modifiedMillis) }

    override suspend fun missing(paths: List<String>) = paths.filter { state(it) == null }

    override fun sameFile(a: String, b: String) = a == b

    companion object {
        const val MODIFIED = 1_700_000_000_000L

        /** A textured picture (shapes on a lit background) from [seed]. */
        fun picture(seed: Int, width: Int = 512, height: Int = 384): GreyImage {
            val random = Random(seed.toLong())
            val gx = random.nextFloat() * 160 - 80
            val gy = random.nextFloat() * 160 - 80
            val base = 80 + random.nextFloat() * 80
            val values = FloatArray(width * height) { i -> base + gx * (i % width) / width + gy * (i / width) / height }
            repeat(40) {
                val cx = random.nextInt(width)
                val cy = random.nextInt(height)
                val r = 10 + random.nextInt(width / 6)
                val tone = random.nextInt(256).toFloat()
                for (y in maxOf(0, cy - r) until minOf(height, cy + r)) {
                    for (x in maxOf(0, cx - r) until minOf(width, cx + r)) values[y * width + x] = tone
                }
            }
            return GreyImage(width, height, ByteArray(values.size) { values[it].toInt().coerceIn(0, 255).toByte() })
        }

        /** The same picture shrunk, as a messenger would send it. */
        fun shrunk(picture: GreyImage, width: Int): GreyImage {
            val height = picture.height * width / picture.width
            val values = picture.resampled(width, height)
            return GreyImage(width, height, ByteArray(values.size) { values[it].toInt().coerceIn(0, 255).toByte() })
        }
    }
}

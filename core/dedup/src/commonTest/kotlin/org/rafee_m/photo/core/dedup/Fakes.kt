package org.rafee_m.photo.core.dedup

/** A photo of [size] bytes at [path]; dates and pixels only where a test needs them. */
internal fun file(
    path: String,
    size: Long = 1_000_000,
    dateTaken: Long? = null,
    width: Int = 4000,
    height: Int = 3000,
    modified: Long = 1_700_000_000_000,
) = MediaFile(path, size, modified, dateTaken, width, height)

/**
 * Digests from [contents] (a file's whole content as a string; missing = unreadable), counting what is read the way
 * a real reader would: a sample reads both ends (the whole file when shorter), a full digest the whole file.
 */
internal class FakeDigests(private val contents: Map<String, String>) : DigestSource {
    var bytesRead = 0L
        private set
    val sampled = mutableListOf<String>()
    val fullyRead = mutableListOf<String>()

    override suspend fun sample(file: MediaFile): String? {
        val content = contents[file.path] ?: return null
        sampled += file.path
        val ends = DedupParameters.SAMPLE_BYTES
        bytesRead += minOf(file.sizeBytes, 2L * ends)
        return if (content.length <= 2 * ends) content else content.take(ends) + content.takeLast(ends)
    }

    override suspend fun full(file: MediaFile): String? {
        val content = contents[file.path] ?: return null
        fullyRead += file.path
        bytesRead += file.sizeBytes
        return content
    }
}

/** A file whose [content] is its whole content (its size is the content's length). */
internal fun contentFile(path: String, content: String) = file(path, size = content.length.toLong())

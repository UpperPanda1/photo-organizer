package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.dedup.FileState
import org.rafee_m.photo.core.dedup.GreyImage
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.session.MediaType

/**
 * What one deduplicator scan covers: picked folders and files ([sources]), which media, whether folders hidden from
 * galleries (`.nomedia`, such as WhatsApp's `Sent`) are included, and the smallest file size checked.
 */
data class DedupScope(
    val sources: List<String>,
    val mediaTypes: Set<MediaType>,
    val includeHidden: Boolean = true,
    val minSizeBytes: Long = 0,
)

/** A photo decoded for the deduplicator, or why it was not. */
sealed interface Decoded {
    /** [fullWidth] × [fullHeight]: the file's size as its header gives it, as shown (0 when unknown). */
    class Image(val grey: GreyImage, val fullWidth: Int = 0, val fullHeight: Int = 0) : Decoded

    /** No picture this decoder can read (malformed, unsupported): remembered until the file changes. */
    data object Unreadable : Decoded

    /** Failed this time only (out of memory, a read error): not remembered, tried again by the next scan. */
    data object Failed : Decoded
}

/** The file access the deduplicator needs, per platform. Every function is safe to call from several threads. */
interface DedupFiles {
    /** Photos and videos in [scope]: the system's index, plus (when asked) files in hidden folders under it. */
    suspend fun list(scope: DedupScope): List<MediaFile>

    /** A digest of the file's first and last 16 KiB (the whole file when shorter); null when unreadable. */
    suspend fun sampleDigest(path: String): String?

    /** A digest of the whole file; null when unreadable. */
    suspend fun fullDigest(path: String): String?

    /**
     * The photo as shown (EXIF turn applied) in grey, decoded with a power-of-two sample to a long side of at least
     * `DedupParameters.DECODE_SIDE`, or why it could not be.
     */
    suspend fun decodeGrey(path: String): Decoded

    /** Size and date changed now; null when the file is gone. */
    fun state(path: String): FileState?

    /** Which of [paths] no longer exist. */
    suspend fun missing(paths: List<String>): List<String>

    /** Whether two paths name the same file (another spelling, a link). */
    fun sameFile(a: String, b: String): Boolean
}

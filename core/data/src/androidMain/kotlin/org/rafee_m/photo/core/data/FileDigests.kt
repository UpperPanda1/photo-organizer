package org.rafee_m.photo.core.data

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.rafee_m.photo.core.dedup.DedupParameters
import java.io.FileInputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest

/** SHA-256 digests of files: of both ends (the deduplicator's sample) or of the whole content. Blocking reads. */
internal object FileDigests {
    private const val SHA_256 = "SHA-256"
    private const val BUFFER_BYTES = 64 * 1024

    /** The first and last [DedupParameters.SAMPLE_BYTES] (all of a file at most twice that); null if unreadable. */
    fun sample(path: String): String? = try {
        RandomAccessFile(path, "r").use { file ->
            val digest = MessageDigest.getInstance(SHA_256)
            val length = file.length()
            val ends = DedupParameters.SAMPLE_BYTES.toLong()
            if (length <= 2 * ends) {
                digest.update(file.readAt(0, length.toInt()))
            } else {
                digest.update(file.readAt(0, ends.toInt()))
                digest.update(file.readAt(length - ends, ends.toInt()))
            }
            digest.hex()
        }
    } catch (_: IOException) {
        null
    }

    /** The whole content, read in 64 KiB blocks; stops between blocks when the caller is cancelled. */
    suspend fun full(path: String): String? = try {
        FileInputStream(path).use { input ->
            val digest = MessageDigest.getInstance(SHA_256)
            val buffer = ByteArray(BUFFER_BYTES)
            var read = input.read(buffer)
            while (read >= 0) {
                currentCoroutineContext().ensureActive() // a 2 GB video stops when the scan is cancelled
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
            digest.hex()
        }
    } catch (_: IOException) {
        null
    }

    private fun RandomAccessFile.readAt(offset: Long, length: Int): ByteArray {
        seek(offset)
        return ByteArray(length).also { readFully(it) }
    }

    private fun MessageDigest.hex(): String = digest().joinToString("") { "%02x".format(it) }
}

package org.rafee_m.photo.core.data

import org.rafee_m.photo.core.batch.metadata.PhotoBytes
import java.io.Closeable
import java.io.EOFException
import java.io.File
import java.io.RandomAccessFile

/** A photo on the storage. Small reads close to each other, as a photo's head needs them, cost one read of a block. */
internal class PhotoFile(file: File) : PhotoBytes, Closeable {
    private val source = RandomAccessFile(file, "r")
    override val size: Long = source.length()
    private var block = ByteArray(0)
    private var blockAt = 0L

    override fun read(at: Long, count: Int): ByteArray {
        if (at + count > size) throw EOFException()
        if (count >= BLOCK) return ByteArray(count).also { fill(at, it) }
        if (at < blockAt || at + count > blockAt + block.size) {
            block = ByteArray(minOf(BLOCK.toLong(), size - at).toInt())
            blockAt = at
            fill(at, block)
        }
        val from = (at - blockAt).toInt()
        return block.copyOfRange(from, from + count)
    }

    private fun fill(at: Long, into: ByteArray) {
        source.seek(at)
        source.readFully(into)
    }

    override fun close() = source.close()

    private companion object {
        const val BLOCK = 16 * 1024
    }
}

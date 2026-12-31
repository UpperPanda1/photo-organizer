@file:Suppress("TooManyFunctions") // Reading and writing numbers and text in bytes, one line each.

package org.rafee_m.photo.core.batch.metadata

/** A photo's file, read piece by piece: a photo can be far larger than what should be in memory at once. */
interface PhotoBytes {
    val size: Long

    /** Exactly the [count] bytes from [at] on; the caller stays within [size]. Throws when they cannot be read. */
    fun read(at: Long, count: Int): ByteArray
}

/** The file is not built as its type says, so nothing in it is changed. */
internal class DamagedPhoto : Exception()

internal fun damaged(): Nothing = throw DamagedPhoto()

/** [count] bytes from [at] on, or the file is damaged: a length in it points past its end. */
internal fun PhotoBytes.need(at: Long, count: Int): ByteArray =
    if (count >= 0 && at >= 0 && at + count <= size) read(at, count) else damaged()

/** Up to [count] bytes from [at] on: fewer at the end of the file. */
internal fun PhotoBytes.upTo(at: Long, count: Int): ByteArray =
    if (at >= size) ByteArray(0) else read(at, minOf(count.toLong(), size - at).toInt())

/** Whether [text] (ASCII) is at [at]. */
internal fun ByteArray.hasText(at: Int, text: String): Boolean =
    at >= 0 && at + text.length <= size && text.indices.all { this[at + it] == text[it].code.toByte() }

internal fun ByteArray.startsWith(text: String): Boolean = hasText(0, text)

internal fun ByteArray.isBlank(from: Int = 0, to: Int = size): Boolean = (from until to).all { this[it] == ZERO }

/** One character per byte, so that positions in the text are positions in the bytes. */
internal fun ByteArray.asLatin(from: Int = 0, to: Int = size): String =
    CharArray(to - from) { this[from + it].toUByte().toInt().toChar() }.concatToString()

internal fun String.latinBytes(): ByteArray = ByteArray(length) { this[it].code.toByte() }

internal fun ByteArray.u8(at: Int): Int = if (at in indices) this[at].toUByte().toInt() else damaged()

/** Numbers of two and four bytes, the highest byte first unless [little]. */
internal fun ByteArray.u16(at: Int, little: Boolean = false): Int =
    if (little) u8(at) or (u8(at + 1) shl BYTE) else (u8(at) shl BYTE) or u8(at + 1)

internal fun ByteArray.u32(at: Int, little: Boolean = false): Long {
    val first = u16(at, little).toLong()
    val second = u16(at + 2, little).toLong()
    return if (little) first or (second shl TWO_BYTES) else (first shl TWO_BYTES) or second
}

internal fun ByteArray.put16(at: Int, value: Int, little: Boolean = false) {
    this[at + if (little) 0 else 1] = value.toByte()
    this[at + if (little) 1 else 0] = (value shr BYTE).toByte()
}

internal fun ByteArray.put32(at: Int, value: Long, little: Boolean = false) {
    put16(at + if (little) 0 else 2, (value and LOW_HALF).toInt(), little)
    put16(at + if (little) 2 else 0, (value shr TWO_BYTES and LOW_HALF).toInt(), little)
}

private const val ZERO: Byte = 0
private const val BYTE = 8
private const val TWO_BYTES = 16
private const val LOW_HALF = 0xFFFFL

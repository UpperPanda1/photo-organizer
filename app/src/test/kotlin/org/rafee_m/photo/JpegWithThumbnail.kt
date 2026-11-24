package org.rafee_m.photo

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG_ORIENTATION = 0x0112
private const val TAG_COMPRESSION = 0x0103
private const val TAG_THUMBNAIL_OFFSET = 0x0201
private const val TAG_THUMBNAIL_LENGTH = 0x0202
private const val TYPE_SHORT = 3
private const val TYPE_LONG = 4
private const val COMPRESSION_JPEG = 6
private const val TIFF_HEADER_BYTES = 8
private const val ENTRY_BYTES = 12

/**
 * A JPEG file ([photo] without its start marker) with an EXIF block holding [thumbnail] (JPEG bytes) and [orientation]
 * (EXIF value, 1 = upright), as cameras write them. Android's `ExifInterface` can read such a thumbnail but not write
 * one, so tests build it byte by byte: TIFF header, IFD0 (orientation), IFD1 (where the thumbnail is), the thumbnail.
 */
internal fun jpegWithThumbnail(photo: ByteArray, thumbnail: ByteArray, orientation: Int = 1): ByteArray {
    val ifd0Bytes = 2 + ENTRY_BYTES + 4
    val ifd1Bytes = 2 + 3 * ENTRY_BYTES + 4
    val thumbnailOffset = TIFF_HEADER_BYTES + ifd0Bytes + ifd1Bytes
    val tiff = ByteBuffer.allocate(thumbnailOffset + thumbnail.size).order(ByteOrder.LITTLE_ENDIAN).apply {
        put('I'.code.toByte()).put('I'.code.toByte()).putShort(42).putInt(TIFF_HEADER_BYTES)
        putShort(1)
        entry(TAG_ORIENTATION, TYPE_SHORT, orientation)
        putInt(TIFF_HEADER_BYTES + ifd0Bytes) // IFD1 follows
        putShort(3)
        entry(TAG_COMPRESSION, TYPE_SHORT, COMPRESSION_JPEG)
        entry(TAG_THUMBNAIL_OFFSET, TYPE_LONG, thumbnailOffset)
        entry(TAG_THUMBNAIL_LENGTH, TYPE_LONG, thumbnail.size)
        putInt(0)
        put(thumbnail)
    }.array()
    val exif = "Exif\u0000\u0000".toByteArray(Charsets.US_ASCII) + tiff
    val length = exif.size + 2
    require(length <= 0xFFFF) { "thumbnail too large for one EXIF segment" }
    return ByteArrayOutputStream().apply {
        write(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE1.toByte()))
        write(length shr 8)
        write(length and 0xFF)
        write(exif)
        write(photo, 2, photo.size - 2) // the photo after its own start marker
    }.toByteArray()
}

/** One IFD entry with a single value; a short value is padded to four bytes. */
private fun ByteBuffer.entry(tag: Int, type: Int, value: Int) {
    putShort(tag.toShort()).putShort(type.toShort()).putInt(1)
    if (type == TYPE_SHORT) putShort(value.toShort()).putShort(0) else putInt(value)
}

@file:Suppress("MagicNumber") // The numbers are the layout of a WebP file.

package org.rafee_m.photo.core.batch.metadata

/** A chunk of a WebP file with its head; [to] includes the byte that makes its size even. */
private class WebpChunk(val type: String, val from: Long, val to: Long, val contentSize: Long)

/** A WebP file is a row of chunks behind a head that holds the whole size and which chunks to expect. */
internal object WebpFormat : PhotoFormat {
    private const val HEAD = 12
    private const val CHUNK_HEAD = 8
    private const val FEATURES = "VP8X"
    private const val EXIF = "EXIF"
    private const val XMP = "XMP "
    private const val HAS_EXIF = 0x08
    private const val HAS_XMP = 0x04
    private const val EXIF_PREFIX = "Exif\u0000\u0000"
    private const val MAX_METADATA = 32L * 1024 * 1024
    private val OfPicture = setOf("VP8 ", "VP8L", "ALPH", "ANIM", "ANMF", "ICCP")

    override fun matches(head: ByteArray): Boolean = head.startsWith("RIFF") && head.hasText(8, "WEBP")

    override fun clean(photo: PhotoBytes, choice: CleanChoice): CleanResult.Cleaned {
        val end = minOf(photo.size, 8 + photo.need(0, HEAD).u32(4, little = true))
        val chunks = read(photo, end)
        val finder = Finder()
        chunks.forEach { find(photo, it, finder) }
        if (photo.blankUntil(end, photo.size) < photo.size) finder.unreadable()
        val found = finder.result()
        val picture = chunks.filter { it.type in OfPicture }.map { Span(it.from, it.to) }
        if (!found.has(choice)) return CleanResult.Cleaned(found, emptyList(), picture)
        val left = chunks.filter { it.type == EXIF || it.type == XMP }
            .associateWith { without(photo, it, choice.kinds) }.filterValues { it != null }
        val body = Pieces()
        var size = 4L
        for (chunk in chunks) {
            val content = left[chunk]
            when {
                chunk.type in OfPicture -> body.copy(chunk.from, chunk.to)
                chunk.type == FEATURES -> body.bytes(features(photo, chunk, left.keys.map { it.type }))
                content != null -> body.bytes(chunkOf(chunk.type, content))
                else -> continue
            }
            size += if (content != null) CHUNK_HEAD + content.size + content.size % 2L else chunk.to - chunk.from
        }
        val pieces = Pieces()
        pieces.bytes("RIFF".latinBytes() + ByteArray(4).apply { put32(0, size, little = true) } + "WEBP".latinBytes())
        pieces.addAll(body.result())
        return CleanResult.Cleaned(found, pieces.result(), picture)
    }

    private fun read(photo: PhotoBytes, end: Long): List<WebpChunk> = buildList {
        var at = HEAD.toLong()
        while (at < end) {
            val head = photo.need(at, CHUNK_HEAD)
            val size = head.u32(4, little = true)
            // Some programs leave out the last filling byte.
            val to = minOf(at + CHUNK_HEAD + size + size % 2, end)
            if (at + CHUNK_HEAD + size > end) damaged()
            add(WebpChunk(head.asLatin(0, 4), at, to, size))
            at = to
        }
        if (none { it.type in OfPicture }) damaged()
    }

    private fun contentOf(photo: PhotoBytes, chunk: WebpChunk): ByteArray? =
        if (chunk.contentSize > MAX_METADATA) null else photo.need(chunk.from + CHUNK_HEAD, chunk.contentSize.toInt())

    private fun find(photo: PhotoBytes, chunk: WebpChunk, finder: Finder) {
        when (chunk.type) {
            FEATURES, in OfPicture -> Unit
            EXIF -> exifIn(contentOf(photo, chunk))?.second?.find(finder) ?: finder.unreadable()
            XMP -> contentOf(photo, chunk)?.let(XmpPacket::of)?.find(finder) ?: finder.unreadable()
            else -> finder.unreadable()
        }
    }

    private fun without(photo: PhotoBytes, chunk: WebpChunk, kinds: Set<MetadataKind>): ByteArray? {
        val content = contentOf(photo, chunk)
        val isEverything = kinds.size == MetadataKind.entries.size
        val exif = if (chunk.type == EXIF) exifIn(content) else null
        return when {
            exif != null -> {
                val (prefix, block) = exif
                val left =
                    if (isEverything) {
                        ExifBlock.onlyNeeded(block.orientation, block.isAdobeRgb)
                    } else {
                        block.without(kinds)
                    }
                left?.let { prefix.latinBytes() + it }
            }
            chunk.type == XMP && !isEverything ->
                content?.let(XmpPacket::of)?.without(kinds, KeptParts(video = false, hdr = false))
            else -> null
        }
    }

    /** The EXIF block, and what some programs put before it as in a JPEG. */
    private fun exifIn(content: ByteArray?): Pair<String, ExifBlock>? {
        val prefix = if (content?.startsWith(EXIF_PREFIX) == true) EXIF_PREFIX else ""
        return content?.let { ExifBlock.of(it.copyOfRange(prefix.length, it.size)) }?.let { prefix to it }
    }

    private fun features(photo: PhotoBytes, chunk: WebpChunk, left: List<String>): ByteArray {
        val bytes = photo.need(chunk.from, (chunk.to - chunk.from).toInt())
        if (bytes.size <= CHUNK_HEAD) damaged()
        var flags = bytes.u8(CHUNK_HEAD) and (HAS_EXIF or HAS_XMP).inv()
        if (EXIF in left) flags = flags or HAS_EXIF
        if (XMP in left) flags = flags or HAS_XMP
        bytes[CHUNK_HEAD] = flags.toByte()
        return bytes
    }

    private fun chunkOf(type: String, content: ByteArray): ByteArray {
        val chunk = ByteArray(CHUNK_HEAD + content.size + content.size % 2)
        type.latinBytes().copyInto(chunk)
        chunk.put32(4, content.size.toLong(), little = true)
        content.copyInto(chunk, CHUNK_HEAD)
        return chunk
    }
}

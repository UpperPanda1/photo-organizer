@file:Suppress("MagicNumber") // The numbers are the layout of PNG chunks.

package org.rafee_m.photo.core.batch.metadata

/** A chunk of a PNG file, its size, type and checksum included. */
private class Chunk(val type: String, val from: Long, val to: Long) {
    val contentSize: Long get() = to - from - CHUNK_FRAME
}

private const val CHUNK_FRAME = 12

/** A PNG is a row of chunks that never point to each other: what goes is cut out. */
@Suppress("TooManyFunctions") // Small steps through one format.
internal object PngFormat : PhotoFormat {
    private const val SIGNATURE = "\u0089PNG\r\n\u001A\n"
    private const val EXIF = "eXIf"
    private const val TIME = "tIME"
    private const val PLAIN_TEXT = "tEXt"
    private const val TEXT = "iTXt"
    private const val XMP = "XML:com.adobe.xmp"

    /** An XMP packet, and longer text no person wrote, is read; whatever is larger is no such thing. */
    private const val MAX_TEXT = 32L * 1024 * 1024

    /** Colours, transparency, background, resolution, animation. */
    private val OfPicture = setOf(
        "tRNS", "cHRM", "gAMA", "iCCP", "sBIT", "sRGB", "cICP", "mDCV", "mDCv", "cLLI", "cLLi", "bKGD", "hIST", "pHYs",
        "sPLT", "sTER", "acTL", "fcTL", "fdAT",
    )
    private val DateWords = Regex("time|date", RegexOption.IGNORE_CASE)
    private val PlaceWords = Regex("gps|location|latitude|longitude", RegexOption.IGNORE_CASE)
    private val PersonWords = setOf("author", "copyright", "title", "description", "comment", "disclaimer", "warning")

    override fun matches(head: ByteArray): Boolean = head.startsWith(SIGNATURE)

    override fun clean(photo: PhotoBytes, choice: CleanChoice): CleanResult.Cleaned {
        val chunks = read(photo)
        val end = chunks.last().to
        val finder = Finder()
        val picture = chunks.filter { isPicture(it.type) }
        chunks.filterNot { isPicture(it.type) }.forEach { find(photo, it, finder) }
        // After its end mark the file is over.
        if (photo.blankUntil(end, photo.size) < photo.size) finder.unreadable()
        val found = finder.result()
        val spans = picture.map { Span(it.from, it.to) }
        if (!found.has(choice)) return CleanResult.Cleaned(found, emptyList(), spans)
        val pieces = Pieces()
        pieces.copy(0, SIGNATURE.length.toLong())
        for (chunk in chunks) {
            if (isPicture(chunk.type)) {
                pieces.copy(chunk.from, chunk.to)
            } else {
                without(photo, chunk, choice.kinds)?.let { pieces.bytes(chunkOf(chunk.type, it)) }
            }
        }
        return CleanResult.Cleaned(found, pieces.result(), spans)
    }

    /** A capital first letter means that nothing can be shown without the chunk. */
    private fun isPicture(type: String) = type.first() in 'A'..'Z' || type in OfPicture

    private fun read(photo: PhotoBytes): List<Chunk> = buildList {
        var at = SIGNATURE.length.toLong()
        do {
            val head = photo.need(at, 8)
            val type = head.asLatin(4, 8)
            val to = at + CHUNK_FRAME + head.u32(0)
            if (to > photo.size || !type.all { it in 'a'..'z' || it in 'A'..'Z' }) damaged()
            add(Chunk(type, at, to))
            at = to
        } while (type != "IEND")
    }

    private fun contentOf(photo: PhotoBytes, chunk: Chunk): ByteArray? =
        if (chunk.contentSize > MAX_TEXT) null else photo.need(chunk.from + 8, chunk.contentSize.toInt())

    private fun find(photo: PhotoBytes, chunk: Chunk, finder: Finder) {
        val content = contentOf(photo, chunk) ?: return finder.unreadable()
        when (chunk.type) {
            EXIF -> ExifBlock.of(content)?.find(finder) ?: finder.unreadable()
            TIME -> finder.add(MetadataKind.DATE)
            PLAIN_TEXT, TEXT -> {
                val packet = packetIn(content)
                if (packet != null) packet.find(finder) else finder.add(kindOf(content))
            }
            else -> finder.unreadable()
        }
    }

    /** What is left of a chunk, null when nothing. */
    private fun without(photo: PhotoBytes, chunk: Chunk, kinds: Set<MetadataKind>): ByteArray? {
        val content = contentOf(photo, chunk) ?: return null
        val isEverything = kinds.size == MetadataKind.entries.size
        return when (chunk.type) {
            EXIF -> ExifBlock.of(content)?.let {
                if (isEverything) ExifBlock.onlyNeeded(it.orientation, it.isAdobeRgb) else it.without(kinds)
            }
            TIME -> content.takeIf { MetadataKind.DATE !in kinds }
            PLAIN_TEXT, TEXT -> {
                val packet = packetIn(content)
                if (packet != null) {
                    packet.without(kinds, NoParts)?.takeIf { !isEverything }?.let { content.copyOf(XMP_HEAD) + it }
                } else {
                    content.takeIf { kindOf(content).let { it !in kinds && isReadable(content) } }
                }
            }
            else -> null
        }
    }

    private val NoParts = KeptParts(video = false, hdr = false)

    /** The keyword, a zero, "not compressed", and no language or translated keyword. */
    private const val XMP_HEAD = XMP.length + 5

    private fun packetIn(content: ByteArray): XmpPacket? =
        if (content.hasText(0, XMP + "\u0000\u0000\u0000\u0000\u0000")) {
            XmpPacket.of(content.copyOfRange(XMP_HEAD, content.size))
        } else {
            null
        }

    /** Not compressed, no whole block in letters ("Raw profile type exif", as ImageMagick writes), and no XMP. */
    private fun isReadable(content: ByteArray): Boolean {
        val keyword = keywordOf(content)
        return !keyword.startsWith("Raw profile", ignoreCase = true) &&
            keyword != XMP &&
            "<x:xmpmeta" !in content.asLatin()
    }

    private fun keywordOf(content: ByteArray): String =
        content.asLatin(0, content.indexOf(0).let { if (it < 0) minOf(content.size, 79) else it })

    private fun kindOf(content: ByteArray): MetadataKind {
        val keyword = keywordOf(content)
        return when {
            !isReadable(content) -> MetadataKind.OTHER
            PlaceWords.containsMatchIn(keyword) -> MetadataKind.LOCATION
            DateWords.containsMatchIn(keyword) -> MetadataKind.DATE
            keyword.lowercase() in PersonWords -> MetadataKind.PEOPLE
            else -> MetadataKind.OTHER
        }
    }

    private fun chunkOf(type: String, content: ByteArray): ByteArray {
        val chunk = ByteArray(content.size + CHUNK_FRAME)
        chunk.put32(0, content.size.toLong())
        type.latinBytes().copyInto(chunk, 4)
        content.copyInto(chunk, 8)
        chunk.put32(chunk.size - 4, checksum(chunk, 4, chunk.size - 4))
        return chunk
    }

    private val ChecksumTable = LongArray(256) { index ->
        (0 until 8).fold(index.toLong()) { c, _ -> if (c and 1 == 1L) 0xEDB88320L xor (c shr 1) else c shr 1 }
    }

    /** CRC-32, as every chunk ends with. */
    internal fun checksum(bytes: ByteArray, from: Int, to: Int): Long {
        var c = 0xFFFFFFFFL
        for (i in from until to) c = ChecksumTable[((c xor bytes[i].toLong()) and 0xFF).toInt()] xor (c shr 8)
        return c xor 0xFFFFFFFFL
    }
}

@file:Suppress("MagicNumber") // The numbers are the layouts of the file formats.

package org.rafee_m.photo.core.batch.metadata

/**
 * The tags of a JPEG. Only its head is read: what comes from the compressed picture on is copied as it is. A longer
 * head moves everything behind it. Only the [list of pictures][PictureList] has to be told: hidden videos and the
 * trailers of phones are found from the end of the file.
 */
internal class TaggedJpeg(private val photo: PhotoBytes) : TaggedPhoto {
    private val segments = JpegImage.read(photo, 0, photo.size, headOnly = true).segments
    private val xmpSegment = segments.onlyOne { it.kind == SegmentKind.XMP }
    private val iptcSegment = segments.onlyOne { it.kind == SegmentKind.IPTC }

    override val xmp: XmpPacket? = xmpSegment?.let { JpegImage.packetOf(it) ?: damaged() }
    override val iptc: IptcSegment? = iptcSegment?.let { IptcSegment.of(it.content) ?: damaged() }

    override val untouched: List<Span> =
        segments.filterNot { it === xmpSegment || it === iptcSegment || it.kind == SegmentKind.IMAGE_LIST }
            .map { Span(it.from, it.to) } + Span(segments.last().to, photo.size)

    /** A first XMP segment comes behind the EXIF block, which has to be the first. */
    private val placeForXmp: Segment =
        segments.findLast { it.kind == SegmentKind.EXIF } ?: segments.findLast { it.kind == SegmentKind.JFIF }
            ?: segments.first()

    override fun with(xmp: ByteArray?, iptc: ByteArray?): List<Piece> {
        val content = xmp?.let { JpegImage.XMP.latinBytes() + it }
        val changed = mapOf(xmpSegment to content, iptcSegment to iptc)
        val added = if (xmpSegment == null && content != null) bytesOf(0xFF, 0xE1) + sized(content) else ByteArray(0)
        val growth = segments.map { segment ->
            (changed[segment]?.let { it.size - segment.content.size } ?: 0) +
                if (segment === placeForXmp) added.size else 0
        }
        if (growth.sum() != 0 && hasTrailerThatCountsFromTheStart()) damaged()
        val pieces = Pieces()
        segments.forEachIndexed { i, segment ->
            val new = if (segment.kind == SegmentKind.IMAGE_LIST) {
                PictureList.moved(segment.content, all = growth.sum(), behind = growth.drop(i + 1).sum())
            } else {
                changed[segment]
            }
            if (new == null) pieces.copy(segment.from, segment.to) else pieces.replace(segment, new)
            if (segment === placeForXmp) pieces.bytes(added)
        }
        pieces.copy(segments.last().to, photo.size)
        return pieces.result()
    }

    private fun Pieces.replace(segment: Segment, content: ByteArray) {
        val at = segment.to - segment.content.size - 2
        copy(segment.from, at)
        replace(at, sized(segment.content), sized(content))
    }

    private fun sized(content: ByteArray): ByteArray {
        if (content.size > MOST) throw NoRoom()
        return ByteArray(2).apply { put16(0, content.size + 2) } + content
    }

    /** AFCP, in which old press programs keep captions behind a picture. */
    private fun hasTrailerThatCountsFromTheStart(): Boolean =
        photo.upTo(maxOf(0, photo.size - AFCP_END), AFCP_END).let { it.hasText(0, "AXS!") || it.hasText(0, "AXS*") }

    private fun bytesOf(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private companion object {
        const val MOST = 0xFFFF - 2
        const val AFCP_END = 12
    }
}

/** Null when there is none. Two blocks of a kind are not guessed at: programs read one of them, not all the same. */
private fun <T> List<T>.onlyOne(isOne: (T) -> Boolean): T? =
    filter(isOne).let { if (it.size > 1) damaged() else it.firstOrNull() }

/**
 * The list of pictures in a JPEG with more than one (MPF; an HDR map is one): size and place of each. The places count
 * from the list's own head, so they stay right when the list moves together with what is behind the first picture.
 */
internal object PictureList {
    private const val HEAD = 4
    private const val ENTRIES = 0xB002
    private const val ENTRY = 16
    private const val FIELD = 12

    /**
     * The list for a file whose first picture, which holds the list, became [all] bytes longer, [behind] of them
     * behind the list.
     */
    @Suppress("ReturnCount") // Nothing to change, or nothing that could be changed.
    fun moved(list: ByteArray, all: Int, behind: Int): ByteArray {
        if (all == 0 && behind == 0) return list
        val little = list.hasText(HEAD, "II*\u0000")
        if (!little && !list.hasText(HEAD, "MM\u0000*")) damaged()
        val table = placeIn(list, HEAD + 4, little)
        val field = (0 until list.u16(table, little)).map { table + 2 + it * FIELD }
            .find { list.u16(it, little) == ENTRIES } ?: return list
        val from = placeIn(list, field + 8, little)
        val count = list.u32(field + 4, little) / ENTRY
        if (from + count * ENTRY > list.size) damaged()
        val out = list.copyOf()
        for (i in 0 until count.toInt()) {
            val size = from + i * ENTRY + 4
            // The first picture has a size and no place: it is where the file begins.
            val (at, more) = if (i == 0) size to all else size + 4 to behind
            val before = list.u32(at, little)
            if (before == 0L) continue
            if (before + more !in 1..UInt.MAX_VALUE.toLong()) damaged()
            out.put32(at, before + more, little)
        }
        return out
    }

    private fun placeIn(list: ByteArray, at: Int, little: Boolean): Int =
        (HEAD + list.u32(at, little)).let { if (it < list.size) it.toInt() else damaged() }
}

internal class TaggedPng(private val photo: PhotoBytes) : TaggedPhoto {
    private val chunks = PngFormat.read(photo)
    private val header = chunks.find { it.type == "IHDR" } ?: damaged()
    private val xmpChunk = chunks.onlyOne {
        it.type == PngFormat.TEXT && photo.upTo(it.from + CHUNK_HEAD, KEYWORD.length).hasText(0, KEYWORD)
    }

    // Compressed, or with a language: allowed, but no program writes it so.
    override val xmp: XmpPacket? =
        xmpChunk?.let { chunk -> PngFormat.contentOf(photo, chunk)?.let(PngFormat::packetIn) ?: damaged() }

    override val untouched: List<Span> =
        chunks.filterNot { it === xmpChunk }.map { Span(it.from, it.to) } + Span(chunks.last().to, photo.size)

    override fun with(xmp: ByteArray?, iptc: ByteArray?): List<Piece> {
        if (xmp == null) return emptyList()
        val head = KEYWORD.latinBytes().copyOf(PngFormat.XMP_HEAD)
        val new = PngFormat.chunkOf(PngFormat.TEXT, head + xmp)
        val pieces = Pieces()
        pieces.copy(0, PngFormat.SIGNATURE.length.toLong())
        for (chunk in chunks) {
            if (chunk === xmpChunk) {
                pieces.replace(chunk.from, photo.need(chunk.from, (chunk.to - chunk.from).toInt()), new)
            } else {
                pieces.copy(chunk.from, chunk.to)
            }
            // Behind the picture's size, which has to come first.
            if (xmpChunk == null && chunk === header) pieces.bytes(new)
        }
        pieces.copy(chunks.last().to, photo.size)
        return pieces.result()
    }

    private companion object {
        const val CHUNK_HEAD = 8L
        const val KEYWORD = PngFormat.XMP + "\u0000"
    }
}

/** A WebP file with XMP begins with a chunk that says so; a plain one gets it. */
internal class TaggedWebp(private val photo: PhotoBytes) : TaggedPhoto {
    private val end = minOf(photo.size, 8 + photo.need(0, WebpFormat.HEAD).u32(4, little = true))
    private val chunks = WebpFormat.read(photo, end)
    private val features = chunks.find { it.type == WebpFormat.FEATURES }
    private val xmpChunk = chunks.onlyOne { it.type == WebpFormat.XMP }

    override val xmp: XmpPacket? =
        xmpChunk?.let { chunk -> WebpFormat.contentOf(photo, chunk)?.let(XmpPacket::of) ?: damaged() }

    override val untouched: List<Span> =
        chunks.filterNot { it === features || it === xmpChunk }
            .map { Span(it.from, it.from + WebpFormat.CHUNK_HEAD + it.contentSize) } + Span(end, photo.size)

    override fun with(xmp: ByteArray?, iptc: ByteArray?): List<Piece> {
        if (xmp == null) return emptyList()
        val new = WebpFormat.chunkOf(WebpFormat.XMP, xmp)
        val first = if (features == null) WebpFormat.chunkOf(WebpFormat.FEATURES, newFeatures()) else ByteArray(0)
        // The byte that makes a size even, which some programs leave out of the last chunk.
        val filling = ByteArray(chunks.last().let { (it.to - it.from) % 2 }.toInt())
        val last = if (xmpChunk == null) filling + new else ByteArray(0)
        val size = end - 8 + first.size + last.size + if (xmpChunk == null) 0 else new.size - bytesOf(xmpChunk).size
        if (size > UInt.MAX_VALUE.toLong()) throw NoRoom()

        val pieces = Pieces()
        pieces.copy(0, 4)
        pieces.bytes(ByteArray(4).apply { put32(0, size, little = true) })
        pieces.copy(8, WebpFormat.HEAD.toLong())
        pieces.bytes(first)
        for (chunk in chunks) {
            when {
                chunk === features -> pieces.replace(chunk.from, bytesOf(chunk), withXmpNoted(chunk))
                chunk === xmpChunk -> pieces.replace(chunk.from, bytesOf(chunk), new)
                else -> pieces.copy(chunk.from, chunk.to)
            }
        }
        pieces.bytes(last)
        pieces.copy(end, photo.size)
        return pieces.result()
    }

    private fun bytesOf(chunk: WebpChunk) = photo.need(chunk.from, (chunk.to - chunk.from).toInt())

    private fun withXmpNoted(features: WebpChunk): ByteArray = bytesOf(features).apply {
        if (size <= WebpFormat.CHUNK_HEAD) damaged()
        this[WebpFormat.CHUNK_HEAD] = (u8(WebpFormat.CHUNK_HEAD) or WebpFormat.HAS_XMP).toByte()
    }

    /** The size and transparency of a plain picture, read from its first bytes. */
    private fun newFeatures(): ByteArray {
        val picture = chunks.first()
        val head = photo.need(picture.from + WebpFormat.CHUNK_HEAD, 10)
        val content = ByteArray(10)
        content[0] = WebpFormat.HAS_XMP.toByte()
        when {
            picture.type == "VP8 " && head.u8(3) == 0x9D && head.u16(4) == 0x012A -> {
                content.put24(4, (head.u16(6, little = true) and 0x3FFF) - 1)
                content.put24(7, (head.u16(8, little = true) and 0x3FFF) - 1)
            }
            picture.type == "VP8L" && head.u8(0) == 0x2F -> {
                val bits = head.u32(1, little = true).toInt()
                content.put24(4, bits and 0x3FFF)
                content.put24(7, bits shr 14 and 0x3FFF)
                if (bits shr 28 and 1 == 1) content[0] = (WebpFormat.HAS_XMP or HAS_ALPHA).toByte()
            }
            else -> damaged()
        }
        return content
    }

    private fun ByteArray.put24(at: Int, value: Int) {
        if (value < 0) damaged()
        put16(at, value and 0xFFFF, little = true)
        this[at + 2] = (value shr 16).toByte()
    }

    private companion object {
        const val HAS_ALPHA = 0x10
    }
}

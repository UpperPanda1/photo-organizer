@file:Suppress("MagicNumber") // The numbers are the markers of the JPEG format.

package org.rafee_m.photo.core.batch.metadata

/** How a photo is cleaned: what goes, what stays behind the picture, and whether every byte must keep its place. */
internal class CleanPlan(val kinds: Set<MetadataKind>, val parts: KeptParts, val inPlace: Boolean) {
    /** Nothing has to be left but what shows the picture right. */
    val isEverything: Boolean get() = kinds.size == MetadataKind.entries.size
}

private enum class SegmentKind { PICTURE, JFIF, EXIF, XMP, IPTC, COMMENT, IMAGE_LIST, HDR, UNREADABLE }

/** [content]: what is behind the marker and the size, only kept for metadata. */
private class Segment(val kind: SegmentKind, val from: Long, val to: Long, val content: ByteArray = ByteArray(0))

/** One JPEG picture in a file, from its first marker to [end]. */
internal class JpegImage private constructor(private val segments: List<Segment>, val end: Long) {
    private val xmp: XmpPacket? = segments.find { it.kind == SegmentKind.XMP }?.let(::packetOf)

    val tellsOfHdr: Boolean get() = segments.any { it.kind == SegmentKind.HDR } || xmp?.tellsOfHdr == true
    val hiddenVideoSize: Long get() = xmp?.hiddenVideoSize ?: 0

    val picture: List<Span> get() = segments.filter { it.kind == SegmentKind.PICTURE }.map { Span(it.from, it.to) }

    fun find(finder: Finder) = segments.filterNot { it.content.isBlank() }.forEach { find(it, finder) }

    private fun find(segment: Segment, finder: Finder) = when (segment.kind) {
        SegmentKind.PICTURE, SegmentKind.IMAGE_LIST, SegmentKind.HDR -> Unit
        SegmentKind.JFIF -> if (segment.content.isBlank(JFIF_THUMBNAIL)) Unit else finder.add(MetadataKind.OTHER)
        SegmentKind.EXIF -> exifOf(segment)?.find(finder) ?: finder.unreadable()
        SegmentKind.XMP -> packetOf(segment)?.find(finder) ?: finder.unreadable()
        SegmentKind.IPTC -> IptcSegment.of(segment.content)?.find(finder) ?: finder.unreadable()
        SegmentKind.COMMENT -> finder.add(MetadataKind.PEOPLE)
        SegmentKind.UNREADABLE -> finder.unreadable()
    }

    fun write(plan: CleanPlan, pieces: Pieces) {
        for (segment in segments) {
            val stays = when (segment.kind) {
                SegmentKind.PICTURE -> true
                SegmentKind.IMAGE_LIST -> plan.inPlace
                SegmentKind.HDR -> plan.parts.hdr
                else -> false
            }
            if (stays) pieces.copy(segment.from, segment.to) else write(segment, without(segment, plan), plan, pieces)
        }
    }

    /** What is left of the metadata in [segment], null when nothing. */
    private fun without(segment: Segment, plan: CleanPlan): ByteArray? {
        val content = segment.content
        val cutsAll = plan.isEverything && !plan.inPlace
        return when (segment.kind) {
            SegmentKind.JFIF -> withoutThumbnail(content, plan)
            SegmentKind.EXIF -> exifOf(segment)?.let { exif ->
                if (cutsAll) ExifBlock.onlyNeeded(exif.orientation, exif.isAdobeRgb) else exif.without(plan.kinds)
            }?.let { content.copyOf(EXIF_HEAD) + it }
            SegmentKind.XMP -> if (cutsAll) {
                null
            } else {
                packetOf(segment)?.without(plan.kinds, plan.parts)?.let { XMP.latinBytes() + it }
            }
            SegmentKind.IPTC -> IptcSegment.of(content)?.without(plan.kinds)
            SegmentKind.COMMENT -> content.takeIf { MetadataKind.PEOPLE !in plan.kinds }
            else -> null
        }
    }

    private fun withoutThumbnail(jfif: ByteArray, plan: CleanPlan): ByteArray = when {
        jfif.size <= JFIF_THUMBNAIL || MetadataKind.OTHER !in plan.kinds -> jfif
        plan.inPlace || jfif.size <= JFIF_SIZE -> jfif.copyOf().apply { fill(0, JFIF_THUMBNAIL, size) }
        else -> jfif.copyOf(JFIF_THUMBNAIL).copyOf(JFIF_SIZE)
    }

    private fun write(segment: Segment, content: ByteArray?, plan: CleanPlan, pieces: Pieces) {
        val size = if (plan.inPlace) segment.content.size else content?.size ?: return
        pieces.copy(segment.to - segment.content.size - SEGMENT_HEAD, segment.to - segment.content.size - 2)
        pieces.bytes(ByteArray(2).apply { put16(0, size + 2) })
        content?.let(pieces::bytes)
        pieces.zeros((size - (content?.size ?: 0)).toLong())
    }

    companion object {
        private const val SEGMENT_HEAD = 4
        private const val EXIF = "Exif\u0000"
        private const val EXIF_HEAD = 6
        private const val XMP = "http://ns.adobe.com/xap/1.0/\u0000"
        private const val JFIF_THUMBNAIL = 12
        private const val JFIF_SIZE = 14
        private const val SCAN = 0xDA
        private const val END = 0xD9
        private const val PART = 64 * 1024

        private fun exifOf(segment: Segment): ExifBlock? =
            if (segment.content.size > EXIF_HEAD) {
                ExifBlock.of(segment.content.copyOfRange(EXIF_HEAD, segment.content.size))
            } else {
                null
            }

        private fun packetOf(segment: Segment): XmpPacket? =
            XmpPacket.of(segment.content.copyOfRange(XMP.length, segment.content.size))

        fun isAt(photo: PhotoBytes, at: Long): Boolean {
            val head = photo.upTo(at, 3)
            return head.size == 3 && head.u16(0) == 0xFFD8 && head.u8(2) == 0xFF
        }

        /**
         * Reads the picture that begins at [from]. A file cut off in the middle of the picture is one up to [limit]:
         * it still shows its upper part. With [headOnly] everything from the compressed picture on is left out.
         */
        @Suppress("ReturnCount", "CyclomaticComplexMethod") // Every way a picture can end, in the order they come.
        fun read(photo: PhotoBytes, from: Long, limit: Long, headOnly: Boolean = false): JpegImage {
            if (!isAt(photo, from)) damaged()
            val segments = mutableListOf(Segment(SegmentKind.PICTURE, from, from + 2))
            var at = from + 2
            var hasPicture = false
            while (true) {
                val marker = if (at + 2 <= limit) photo.need(at, 2) else null
                val isWhole = marker != null && marker.u8(0) == 0xFF
                if (!isWhole) return if (hasPicture) JpegImage(segments, minOf(at, limit)) else damaged()
                val code = marker.u8(1)
                val isAlone = code == 0x01 || code in 0xD0..0xD7
                val end = if (code == 0xFF) at + 1 else if (isAlone || code == END) at + 2 else endOf(photo, at)
                when {
                    code == SCAN && headOnly -> return JpegImage(segments, end)
                    end > limit -> if (hasPicture) return cutOff(segments, at, limit) else damaged()
                    code == SCAN -> {
                        hasPicture = true
                        val next = nextMarker(photo, end, limit) ?: return cutOff(segments, at, limit)
                        segments += Segment(SegmentKind.PICTURE, at, next)
                        at = next
                        continue
                    }
                    else -> segments += segment(photo, code, at, end)
                }
                at = end
                if (code == END) return JpegImage(segments, end)
            }
        }

        private fun cutOff(segments: MutableList<Segment>, at: Long, limit: Long): JpegImage {
            segments += Segment(SegmentKind.PICTURE, at, limit)
            return JpegImage(segments, limit)
        }

        private fun endOf(photo: PhotoBytes, at: Long): Long {
            val size = photo.need(at + 2, 2).u16(0)
            return if (size < 2) damaged() else at + 2 + size
        }

        private fun segment(photo: PhotoBytes, code: Int, from: Long, to: Long): Segment {
            val isMetadata = code in 0xE0..0xEF || code == 0xFE
            if (!isMetadata) return Segment(SegmentKind.PICTURE, from, to)
            val content = photo.need(from + SEGMENT_HEAD, (to - from).toInt() - SEGMENT_HEAD)
            val kind = kindOf(code, content)
            return if (kind == SegmentKind.PICTURE) Segment(kind, from, to) else Segment(kind, from, to, content)
        }

        @Suppress("CyclomaticComplexMethod") // A table: marker and first letters to what it is.
        private fun kindOf(code: Int, content: ByteArray): SegmentKind = when {
            code == 0xFE -> SegmentKind.COMMENT
            code == 0xE0 && content.startsWith("JFIF\u0000") -> SegmentKind.JFIF
            code == 0xE1 && content.startsWith(EXIF) -> SegmentKind.EXIF
            code == 0xE1 && content.startsWith(XMP) -> SegmentKind.XMP
            code == 0xE2 && content.startsWith("ICC_PROFILE\u0000") -> SegmentKind.PICTURE
            code == 0xE2 && content.startsWith("MPF\u0000") -> SegmentKind.IMAGE_LIST
            code == 0xE2 && content.startsWith("urn:iso:std:iso:ts:21496") -> SegmentKind.HDR
            code == 0xED && IptcSegment.isOne(content) -> SegmentKind.IPTC
            // How the colours are stored: without it they come out wrong.
            code == 0xEE && content.startsWith("Adobe") -> SegmentKind.PICTURE
            else -> SegmentKind.UNREADABLE
        }

        /** FF 00 is a byte of the picture; D0 to D7 are marks inside it. */
        private fun isMarker(code: Int) = code != 0 && code != 0xFF && code !in 0xD0..0xD7

        /** The first marker after the compressed picture at [from], null when the file ends before one. */
        private fun nextMarker(photo: PhotoBytes, from: Long, limit: Long): Long? {
            var at = from
            var afterFF = false
            while (at < limit) {
                val part = photo.read(at, minOf(PART.toLong(), limit - at).toInt())
                for (i in part.indices) {
                    val byte = part[i].toInt() and 0xFF
                    if (afterFF && isMarker(byte)) return at + i - 1
                    afterFF = byte == 0xFF
                }
                at += part.size
            }
            return null
        }
    }
}

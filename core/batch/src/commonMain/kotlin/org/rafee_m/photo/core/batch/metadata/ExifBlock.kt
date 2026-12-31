@file:Suppress("MagicNumber") // The numbers are the layout of a TIFF block.

package org.rafee_m.photo.core.batch.metadata

/**
 * An EXIF block: a TIFF header and tables of values that point to each other by their place in the block.
 *
 * [without] writes a block of the same size from zeros, with only the values that stay, each at its old place. So
 * nothing left between the values survives, and the block fits where the old one was.
 */
@Suppress("TooManyFunctions") // Small steps through one format.
internal class ExifBlock private constructor(private val bytes: ByteArray, private val little: Boolean) {
    private val first: Int = bytes.u32(4, little).toPlace()

    /** 1 to 8, null when the block does not say or cannot be read. */
    val orientation: Int?
        get() = entries(first)?.find { it.tag == ExifTag.ORIENTATION && it.size <= INLINE }
            ?.let { bytes.u16(it.valueAt, little) }?.takeIf { it in 1..8 }

    val isTurned: Boolean get() = orientation.let { it != null && it != 1 }

    /** The colours are Adobe RGB. Cameras say so here and nowhere else: they add no colour profile. */
    val isAdobeRgb: Boolean
        get() {
            val exif = table(first, ExifTag.EXIF_IFD)
            val space = exif?.find { it.tag == ExifTag.COLOR_SPACE }?.let { bytes.u16(it.valueAt, little) }
            val index = table(exif, ExifTag.INTEROP_IFD)?.find { it.tag == ExifTag.INTEROP_INDEX }
            return space == 2 || (space == 0xFFFF && index != null && bytes.hasText(index.valueAt, "R03"))
        }

    fun find(finder: Finder) {
        val main = entries(first) ?: return finder.unreadable()
        find(main, ::exifRule, finder)
        val exif = find(main, ExifTag.EXIF_IFD, ::exifRule, finder)
        find(main, ExifTag.GPS_IFD, ::gpsRule, finder)
        find(exif, ExifTag.INTEROP_IFD, ::interopRule, finder)
        entries(nextOf(first))?.let {
            finder.add(MetadataKind.OTHER)
            find(it, ::exifRule, finder)
        }
    }

    private fun find(from: List<Entry>?, pointer: Int, rule: (Int) -> Rule, finder: Finder): List<Entry>? {
        val isThere = from?.any { it.tag == pointer } == true
        val table = table(from, pointer)
        if (table != null) find(table, rule, finder) else if (isThere) finder.unreadable()
        return table
    }

    private fun find(table: List<Entry>, rule: (Int) -> Rule, finder: Finder) =
        table.filter { it.tag !in Pointers && !isEmptyText(it) }.forEach { finder.add(rule(it.tag)) }

    /** Many phones write a comment or a description of spaces. */
    private fun isEmptyText(entry: Entry): Boolean {
        val skip = if (entry.tag == ExifTag.USER_COMMENT) minOf(8, entry.size) else 0
        val isText = entry.type == TEXT || entry.tag == ExifTag.USER_COMMENT
        return isText && (entry.valueAt + skip until entry.valueAt + entry.size).all { bytes[it] in Blank }
    }

    /** Null when nothing is left worth a block, or its tables lie over each other. */
    fun without(kinds: Set<MetadataKind>): ByteArray? {
        val areas = Areas().also { measure(first, Table.MAIN, kinds, it) }
        val out = ByteArray(bytes.size)
        bytes.copyInto(out, 0, 0, HEADER)
        return out.takeIf { !areas.tablesOverlap && copyTable(first, Table.MAIN, kinds, out, areas) }
    }

    /** Where the tables lie, and the values that go: a value that stays must have nothing of either in it. */
    private class Areas {
        val tables = mutableListOf<IntRange>()
        val going = mutableListOf<IntRange>()
        val tablesOverlap: Boolean
            get() = tables.sortedBy { it.first }.zipWithNext().any { (one, next) -> next.first <= one.last }

        fun touch(from: Int, size: Int) = (tables + going).any { from <= it.last && from + size > it.first }
    }

    private fun measure(at: Int, kind: Table, kinds: Set<MetadataKind>, areas: Areas) {
        val table = entries(at) ?: return
        areas.tables += at until at + 2 + bytes.u16(at, little) * ENTRY + INLINE
        for (entry in table) {
            val part = kind.parts[entry.tag]
            val stays = part == null && entry.tag !in Pointers && kind.rule(entry.tag).stays(kinds)
            if (part != null) measure(target(entry), part, kinds, areas)
            if (!stays && entry.size > INLINE) areas.going += entry.valueAt until entry.valueAt + entry.size
        }
        if (kind == Table.MAIN) measure(nextOf(at), Table.PREVIEW, kinds, areas)
    }

    /** Copies what stays of the table at [at]; false when that is nothing. */
    @Suppress("ReturnCount") // One way out for each way a damaged file shows.
    private fun copyTable(at: Int, kind: Table, kinds: Set<MetadataKind>, out: ByteArray, areas: Areas): Boolean {
        val table = entries(at) ?: return false
        val staying = table.filter { entry ->
            val part = kind.parts[entry.tag]
            when {
                part != null -> copyPart(target(entry), part, kinds, out, areas)
                entry.tag in Pointers -> false
                entry.size > INLINE && areas.touch(entry.valueAt, entry.size) -> false
                else -> kind.rule(entry.tag).stays(kinds)
            }
        }
        if (staying.isEmpty()) return false
        out.put16(at, staying.size, little)
        staying.forEachIndexed { i, entry ->
            bytes.copyInto(out, at + 2 + i * ENTRY, entry.at, entry.at + ENTRY)
            if (entry.size > INLINE) bytes.copyInto(out, entry.valueAt, entry.valueAt, entry.valueAt + entry.size)
        }
        val next = nextOf(at)
        if (kind == Table.MAIN && MetadataKind.OTHER !in kinds && copyPreview(next, kinds, out, areas)) {
            out.put32(at + 2 + staying.size * ENTRY, next.toLong(), little)
        }
        return true
    }

    private fun copyPart(at: Int, part: Table, kinds: Set<MetadataKind>, out: ByteArray, areas: Areas): Boolean =
        !(part == Table.GPS && MetadataKind.LOCATION in kinds) && copyTable(at, part, kinds, out, areas)

    /** The small preview: a JPEG of its own. One that has metadata itself does not stay. */
    @Suppress("ReturnCount") // One way out for each way a damaged file shows.
    private fun copyPreview(at: Int, kinds: Set<MetadataKind>, out: ByteArray, areas: Areas): Boolean {
        val table = entries(at) ?: return false
        val from = table.find { it.tag == ExifTag.THUMBNAIL_AT }?.let { bytes.u32(it.valueAt, little).toPlace() } ?: 0
        val size = table.find { it.tag == ExifTag.THUMBNAIL_SIZE }?.let { bytes.u32(it.valueAt, little).toPlace() } ?: 0
        if (from <= 0 || size <= 0 || from.toLong() + size > bytes.size) return false
        val text = bytes.asLatin(from, from + size)
        if ("Exif\u0000" in text || "http://ns." in text || areas.touch(from, size)) return false
        val copied = copyTable(at, Table.PREVIEW, kinds, out, areas)
        if (copied) bytes.copyInto(out, from, from, from + size)
        return copied
    }

    /** The tables of a block, and which of their values point to another one. */
    private enum class Table(val rule: (Int) -> Rule, val parts: Map<Int, Table> = emptyMap()) {
        GPS(::gpsRule),
        INTEROP(::interopRule),
        PREVIEW(::exifRule),
        EXIF(::exifRule, mapOf(ExifTag.INTEROP_IFD to INTEROP)),
        MAIN(::exifRule, mapOf(ExifTag.EXIF_IFD to EXIF, ExifTag.GPS_IFD to GPS)),
    }

    private class Entry(val tag: Int, val type: Int, val at: Int, val valueAt: Int, val size: Int)

    /** Null when there is no table at [at]. Values that point out of the block are left out. */
    @Suppress("ReturnCount") // One way out for each way a damaged file shows.
    private fun entries(at: Int): List<Entry>? {
        if (at < HEADER || at + 2 > bytes.size) return null
        val count = bytes.u16(at, little)
        if (count == 0 || at + 2 + count * ENTRY > bytes.size) return null
        return (0 until count).mapNotNull { entry(at + 2 + it * ENTRY) }
    }

    @Suppress("ReturnCount") // One way out for each way a damaged file shows.
    private fun entry(at: Int): Entry? {
        val type = bytes.u16(at + 2, little)
        val size = bytes.u32(at + 4, little) * (TypeSizes.getOrNull(type) ?: if (type == UTF8) 1 else return null)
        val valueAt = if (size <= INLINE) at.toLong() + 8 else bytes.u32(at + 8, little)
        if (valueAt + size > bytes.size) return null
        return Entry(bytes.u16(at, little), type, at, valueAt.toInt(), size.toInt())
    }

    /** Where the table after the one at [at] is, 0: there is none. */
    private fun nextOf(at: Int): Int {
        val place = at + 2 + bytes.u16(at, little) * ENTRY
        return if (place + 4 <= bytes.size) bytes.u32(place, little).toPlace() else 0
    }

    private fun table(at: Int, pointer: Int): List<Entry>? = table(entries(at), pointer)

    private fun table(from: List<Entry>?, pointer: Int): List<Entry>? =
        from?.find { it.tag == pointer }?.let { entries(target(it)) }

    private fun target(pointer: Entry): Int = bytes.u32(pointer.valueAt, little).toPlace()

    private fun Long.toPlace(): Int = if (this in 0..bytes.size) toInt() else 0

    companion object {
        private const val HEADER = 8
        private const val ENTRY = 12
        private const val INLINE = 4
        private const val TEXT = 2
        private const val UTF8 = 129
        private val TypeSizes = listOf(null, 1, 1, 2, 4, 8, 1, 1, 2, 4, 8, 4, 8, 4)
        private val Blank = setOf<Byte>(0, ' '.code.toByte())
        private val Pointers = setOf(ExifTag.EXIF_IFD, ExifTag.GPS_IFD, ExifTag.INTEROP_IFD)

        /** Null when [bytes] do not start as a TIFF block does. */
        fun of(bytes: ByteArray): ExifBlock? = when {
            bytes.size < HEADER -> null
            bytes.hasText(0, "II*\u0000") -> ExifBlock(bytes, little = true)
            bytes.hasText(0, "MM\u0000*") -> ExifBlock(bytes, little = false)
            else -> null
        }

        /** A block that says only how to turn the picture and that its colours are Adobe RGB; null: nothing to say. */
        fun onlyNeeded(orientation: Int?, adobeRgb: Boolean): ByteArray? {
            val turned = orientation != null && orientation != 1
            if (!turned && !adobeRgb) return null
            val main = buildList {
                if (turned) add(short(ExifTag.ORIENTATION, orientation))
                // Each table: a count, its entries, and four bytes that say no other follows.
                if (adobeRgb) add(long(ExifTag.EXIF_IFD, HEADER + 6 + (size + 1) * ENTRY))
            }
            val exifAt = HEADER + 6 + main.size * ENTRY
            val exif = listOf(
                short(ExifTag.COLOR_SPACE, 0xFFFF),
                long(ExifTag.INTEROP_IFD, exifAt + 6 + 2 * ENTRY),
            )
            val interop = listOf(
                text(ExifTag.INTEROP_INDEX, TEXT, "R03\u0000"),
                text(ExifTag.INTEROP_VERSION, 7, "0100"),
            )
            val tables = if (adobeRgb) listOf(main, exif, interop) else listOf(main)
            return tables.fold("MM\u0000*\u0000\u0000\u0000\u0008".latinBytes()) { block, table ->
                block + bytesOf(table)
            }
        }

        private fun bytesOf(table: List<ByteArray>): ByteArray =
            table.fold(ByteArray(2).apply { put16(0, table.size) }) { all, entry -> all + entry } + ByteArray(4)

        private fun short(tag: Int, value: Int) = entryOf(tag, 3, 1).apply { put16(8, value) }

        private fun long(tag: Int, value: Int) = entryOf(tag, 4, 1).apply { put32(8, value.toLong()) }

        private fun text(tag: Int, type: Int, value: String) =
            entryOf(tag, type, value.length).apply { value.latinBytes().copyInto(this, 8) }

        private fun entryOf(tag: Int, type: Int, count: Int) = ByteArray(ENTRY).apply {
            put16(0, tag)
            put16(2, type)
            put32(4, count.toLong())
        }
    }
}

/** Whether a value under this rule stays when [kinds] go, in a photo that is being cleaned. */
internal fun Rule.stays(kinds: Set<MetadataKind>, video: Boolean = false, hdr: Boolean = false): Boolean = when (this) {
    Rule.Keep -> true
    is Rule.Goes -> with !in kinds
    Rule.Minor -> MetadataKind.OTHER !in kinds
    Rule.Unreadable -> false
    Rule.HiddenVideo -> video
    Rule.HdrMap -> hdr
    Rule.Container -> video || hdr
}

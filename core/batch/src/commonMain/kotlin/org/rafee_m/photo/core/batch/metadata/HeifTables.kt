@file:Suppress("MagicNumber") // The numbers are the layout of HEIF's tables.

package org.rafee_m.photo.core.batch.metadata

/** An item of a HEIC or AVIF file: a picture, a tile of one, or metadata. [entry]: its place in the table of items. */
internal class HeifItem(
    val id: Long,
    val type: String,
    val contentType: String,
    val isCompressed: Boolean,
    val entry: IntRange,
) {
    val isExif: Boolean
        get() = type == "Exif"

    val isXmp: Boolean
        get() = type == MIME && contentType == "application/rdf+xml" && !isCompressed

    /** Not a picture: text, a link, or a file of another kind. */
    val isMetadata: Boolean get() = isExif || type == MIME || type == "uri "

    companion object {
        const val MIME = "mime"
    }
}

/** Where an item's bytes are; [inTable]: in the tables themselves (their box `idat`), else in the file. */
internal class HeifPlace(val inTable: Boolean, val elsewhere: Boolean, val parts: List<Span>, val entry: IntRange)

/**
 * The box `meta` of a HEIC or AVIF file, with its head: which items there are, where their bytes are, and how they
 * belong together. All positions are in [bytes].
 */
internal class HeifTables(val bytes: ByteArray) {
    private val source = ArrayBytes(bytes)
    private val top = source.boxAt(0, source.size) ?: damaged()

    /** Behind the version and flags every box of this kind begins with. */
    private val boxes = source.boxes(top.contentFrom + 4, top.to).also { boxes ->
        val tables = boxes.filter { it.type in Rewritten }.map { it.type }
        if (boxes.lastOrNull()?.to != top.to || tables.toSet().size != tables.size) damaged()
    }
    private val itemTable = box("iinf") ?: damaged()
    private val placeTable = box("iloc") ?: damaged()
    private val links = box("iref")

    /** Where the bytes of items kept in the tables lie. */
    val inline: Span? = box("idat")?.let { Span(it.contentFrom, it.to) }

    val items: List<HeifItem> = readItems()
    val places: Map<Long, HeifPlace> = readPlaces()

    /** The picture to show; without one the file is no photo. */
    val mainItem: Long = box("pitm")?.let { it.contentFrom.toInt() }
        ?.let { if (bytes.u8(it) == 0) bytes.u16(it + 4).toLong() else bytes.u32(it + 4) } ?: damaged()

    /** The boxes that describe the pictures. */
    val properties: List<Box> =
        box("iprp")
            ?.let { iprp ->
                source
                    .boxes(iprp.contentFrom, iprp.to)
                    .filter { it.type == "ipco" }
                    .flatMap { source.boxes(it.contentFrom, it.to) }
            }
            .orEmpty()

    private fun box(type: String): Box? = boxes.find { it.type == type }

    private fun readItems(): List<HeifItem> {
        val at = itemTable.contentFrom.toInt()
        val from = at + if (bytes.u8(at) == 0) 6 else 8
        return source.boxes(from.toLong(), itemTable.to).filter { it.type == "infe" }.map(::readItem)
    }

    private fun readItem(box: Box): HeifItem {
        val at = box.contentFrom.toInt()
        val version = bytes.u8(at)
        // Versions 0 and 1 have no type; no phone writes them.
        if (version !in 2..3) damaged()
        val id = if (version == 2) bytes.u16(at + 4).toLong() else bytes.u32(at + 4)
        val typeAt = at + if (version == 2) 8 else 10
        if (typeAt + 4 > box.to) damaged()
        val texts = bytes.asLatin(typeAt + 4, box.to.toInt()).split('\u0000')
        val type = bytes.asLatin(typeAt, typeAt + 4)
        return HeifItem(
            id = id,
            type = type,
            contentType = if (type == HeifItem.MIME) texts.getOrElse(1) { "" } else "",
            isCompressed = type == HeifItem.MIME && texts.getOrElse(2) { "" }.isNotEmpty(),
            entry = box.from.toInt() until box.to.toInt(),
        )
    }

    @Suppress("CyclomaticComplexMethod") // Versions of one table that differ in the width of each number.
    private fun readPlaces(): Map<Long, HeifPlace> {
        val start = placeTable.contentFrom.toInt()
        val version = bytes.u8(start)
        val sizes = bytes.u16(start + 4)
        val offsetSize = sizes shr 12
        val lengthSize = sizes shr 8 and 0xF
        val baseSize = sizes shr 4 and 0xF
        val indexSize = if (version == 0) 0 else sizes and 0xF
        if (version > 2 || listOf(offsetSize, lengthSize, baseSize, indexSize).any { it !in setOf(0, 4, 8) }) damaged()
        var at = start + 6
        fun number(size: Int): Long {
            val value = when (size) {
                0 -> 0L
                2 -> bytes.u16(at).toLong()
                4 -> bytes.u32(at)
                else -> (bytes.u32(at) shl 32) or bytes.u32(at + 4)
            }
            at += size
            if (at > placeTable.to || value < 0) damaged()
            return value
        }
        val count = number(if (version < 2) 2 else 4)
        val places = HashMap<Long, HeifPlace>()
        repeat(count.toInt()) {
            val from = at
            val id = number(if (version < 2) 2 else 4)
            val method = if (version == 0) 0 else number(2).toInt() and 0xF
            val reference = number(2)
            val base = number(baseSize)
            val parts =
                List(number(2).toInt()) {
                    number(indexSize)
                    val offset = base + number(offsetSize)
                    val length = number(lengthSize)
                    if (offset < 0 || offset + length < offset) damaged()
                    Span(offset, offset + length)
                }
            places[id] =
                HeifPlace(inTable = method == 1, elsewhere = method > 1 || reference != 0L, parts, from until at)
        }
        return places
    }

    /**
     * The same box without the items [gone]: taken out of the three tables, each made up to its old size with an empty
     * box right behind it. So nothing else moves, neither in this box nor in the file.
     */
    fun without(gone: Set<Long>): ByteArray {
        val out = bytes.copyOf()
        if (gone.isEmpty()) return out
        val stays = items.filter { it.id !in gone }
        val at = itemTable.contentFrom.toInt()
        val countSize = if (bytes.u8(at) == 0) 2 else 4
        val list = bytes.copyOfRange(at, at + 4) + numberOf(stays.size.toLong(), countSize) +
            joined(stays.map { bytes.copyOfRange(it.entry.first, it.entry.last + 1) })
        replace(out, itemTable, list)

        val start = placeTable.contentFrom.toInt()
        val left = places.filterKeys { it !in gone }.values.sortedBy { it.entry.first }
        replace(
            out,
            placeTable,
            bytes.copyOfRange(start, start + 6) + numberOf(left.size.toLong(), if (bytes.u8(start) < 2) 2 else 4) +
                joined(left.map { bytes.copyOfRange(it.entry.first, it.entry.last + 1) }),
        )
        if (links != null) replace(out, links, linksWithout(links, gone))
        return out
    }

    /** Each link: from one item to several. */
    private fun linksWithout(table: Box, gone: Set<Long>): ByteArray {
        val at = table.contentFrom.toInt()
        val idSize = if (bytes.u8(at) == 0) 2 else 4
        fun id(place: Int): Long = if (idSize == 2) bytes.u16(place).toLong() else bytes.u32(place)
        val links =
            source.boxes(table.contentFrom + 4, table.to).mapNotNull { link ->
                val from = link.contentFrom.toInt()
                val count = bytes.u16(from + idSize)
                if (from + idSize + 2 + count * idSize > link.to) damaged()
                val targets = List(count) { id(from + idSize + 2 + it * idSize) }.filter { it !in gone }
                if (id(from) in gone || targets.isEmpty()) return@mapNotNull null
                boxOf(
                    link.type,
                    numberOf(id(from), idSize) +
                        numberOf(targets.size.toLong(), 2) +
                        joined(targets.map { numberOf(it, idSize) }),
                )
            }
        return bytes.copyOfRange(at, at + 4) + joined(links)
    }

    private fun replace(out: ByteArray, old: Box, content: ByteArray) {
        val box = boxOf(old.type, content)
        val left = (old.to - old.from).toInt() - box.size
        // An empty box needs 8 bytes; every entry taken out leaves more. Less means that something else is odd here.
        if (left != 0 && left < BOX_HEAD) damaged()
        val end = old.from.toInt() + box.size
        box.copyInto(out, old.from.toInt())
        out.fill(0, end, old.to.toInt())
        if (left > 0) freeBoxHead(left.toLong()).copyInto(out, end)
    }

    private fun boxOf(type: String, content: ByteArray): ByteArray =
        ByteArray(4).apply { put32(0, content.size + 8L) } + type.latinBytes() + content

    private fun numberOf(value: Long, size: Int): ByteArray =
        ByteArray(size).apply { if (size == 2) put16(0, value.toInt()) else put32(0, value) }

    private fun joined(parts: List<ByteArray>): ByteArray {
        val all = ByteArray(parts.sumOf { it.size })
        parts.fold(0) { at, part ->
            part.copyInto(all, at)
            at + part.size
        }
        return all
    }

    private companion object {
        val Rewritten = setOf("iinf", "iloc", "iref")
    }
}

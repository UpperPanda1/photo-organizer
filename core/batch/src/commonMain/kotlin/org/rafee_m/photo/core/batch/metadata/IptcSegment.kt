@file:Suppress("MagicNumber") // The numbers are those of the IPTC and Photoshop formats.

package org.rafee_m.photo.core.batch.metadata

import org.rafee_m.photo.core.batch.metadata.MetadataKind.DATE
import org.rafee_m.photo.core.batch.metadata.MetadataKind.LOCATION
import org.rafee_m.photo.core.batch.metadata.MetadataKind.OTHER
import org.rafee_m.photo.core.batch.metadata.MetadataKind.PEOPLE

internal const val PHOTOSHOP = "Photoshop 3.0\u0000"
private const val RESOURCE = "8BIM"
private const val IPTC = 0x0404
private const val MARK = 0x1C

/** One block of Photoshop's: its number, where it begins, and where its content is. */
internal class Resource(val id: Int, val start: Int, val from: Int, val to: Int)

/** One IPTC value with its head. */
internal class IptcValue(val record: Int, val number: Int, val from: Int, val to: Int)

/**
 * Photoshop's segment of a JPEG, which holds IPTC captions and tags, and Photoshop's own notes (print settings, a
 * preview, a digest of the IPTC part), which are for no other program.
 */
internal class IptcSegment private constructor(val bytes: ByteArray, val resources: List<Resource>) {
    val iptc = resources.filter { it.id == IPTC }

    fun find(finder: Finder) {
        if (resources.any { it.id != IPTC && !bytes.isBlank(it.from, it.to) }) finder.add(OTHER)
        for (resource in iptc) {
            val values = values(resource)
            if (values == null) finder.unreadable()
            values?.forEach { finder.add(iptcRule(it.record, it.number)) }
        }
    }

    /** The segment with the IPTC values that stay, and zeros behind them up to its old size; null when none does. */
    fun without(kinds: Set<MetadataKind>): ByteArray? {
        val staying = iptc.flatMap { resource ->
            values(resource).orEmpty().filter { iptcRule(it.record, it.number).stays(kinds) }
        }
        if (staying.none { iptcRule(it.record, it.number) != Rule.Keep }) return null
        val content = staying.fold(ByteArray(0)) { all, value -> all + bytes.copyOfRange(value.from, value.to) }
        val head = ByteArray(RESOURCE.length + 8)
        RESOURCE.latinBytes().copyInto(head)
        head.put16(4, IPTC)
        // The zeros count as part of the block: programs know them there, but not between two blocks.
        head.put32(8, (bytes.size - PHOTOSHOP.length - head.size).toLong())
        return (PHOTOSHOP.latinBytes() + head + content).copyOf(bytes.size)
    }

    /** Null when the block is not a row of whole values. */
    @Suppress("ReturnCount") // One way out for each way a damaged file shows.
    fun values(resource: Resource): List<IptcValue>? {
        val values = mutableListOf<IptcValue>()
        var at = resource.from
        while (at < resource.to && bytes.u8(at) == MARK) {
            if (at + 5 > resource.to) return null
            val size = bytes.u16(at + 3)
            val end = at + 5 + size
            // The top bit says that the size itself is longer: for values over 32 KB, which no text needs.
            if (size >= 0x8000 || end > resource.to) return null
            values += IptcValue(bytes.u8(at + 1), bytes.u8(at + 2), at, end)
            at = end
        }
        return values.takeIf { bytes.isBlank(at, resource.to) }
    }

    companion object {
        fun isOne(payload: ByteArray): Boolean = payload.startsWith(PHOTOSHOP)

        /** Null when [payload] is not a row of whole blocks. */
        @Suppress("ReturnCount") // One way out for each way a damaged file shows.
        fun of(payload: ByteArray): IptcSegment? {
            val resources = mutableListOf<Resource>()
            var at = PHOTOSHOP.length
            while (payload.hasText(at, RESOURCE) && at + 7 < payload.size) {
                // A name, its length first, together an even number of bytes; then the size of the content.
                val name = payload.u8(at + 6) + 1
                val sizeAt = at + 6 + name + name % 2
                if (sizeAt + 4 > payload.size) return null
                val from = sizeAt + 4
                val to = from + payload.u32(sizeAt)
                if (to > payload.size) return null
                resources += Resource(payload.u16(at + 4), at, from, to.toInt())
                at = (to + (to - from) % 2).toInt()
            }
            return if (at >= payload.size || payload.isBlank(at)) IptcSegment(payload, resources) else null
        }
    }
}

private val Places = setOf(26, 27, 90, 92, 95, 100, 101)
private val Dates = setOf(30, 35, 37, 38, 47, 55, 60, 62, 63)
private val Programs =
    setOf(3, 4, 7, 8, 10, 12, 22, 42, 45, 50, 65, 70, 75, 130, 131, 135, 150, 151, 152, 153, 154, 200, 201, 202)

private fun iptcRule(record: Int, number: Int): Rule = when (record) {
    1 -> when (number) {
        // The version, and how the text is written (its letters).
        0, 90 -> Rule.Keep
        70, 80 -> Rule.Goes(DATE)
        else -> Rule.Goes(OTHER)
    }
    2 -> when (number) {
        0 -> Rule.Keep
        in Dates -> Rule.Goes(DATE)
        in Places -> Rule.Goes(LOCATION)
        in Programs -> Rule.Goes(OTHER)
        else -> Rule.Goes(PEOPLE)
    }
    else -> Rule.Goes(OTHER)
}

@file:Suppress("MagicNumber") // The numbers are those of the IPTC and Photoshop formats.

package org.rafee_m.photo.core.batch.metadata

private const val APPLICATION = 2
private const val KEYWORD = 25
private const val LETTERS = 90
private const val UTF_8 = "\u001B%G"

/** The version, and pictures: bytes that are no text. */
private val NoText = setOf(0, 125, 200, 201, 202)

/** The keywords in the IPTC values of a JPEG: for older programs, and only where a photo has such values already. */
internal class IptcTags(private val segment: IptcSegment) {
    private val blocks: List<List<IptcValue>> = segment.iptc.map { segment.values(it) ?: damaged() }
    private val all = blocks.flatten()
    private val declared = all.find { it.record == 1 && it.number == LETTERS }?.let(::contentOf)

    /** Said so, or not said and every text reads as such, as many programs leave it. Else one byte is one letter. */
    private val isUtf8: Boolean =
        declared?.startsWith(UTF_8)
            ?: all.filter { it.record == APPLICATION && it.number !in NoText }.all { contentOf(it).isUtf8() }

    val tags: List<String> = all.filter { it.isKeyword }.map(::textOf).filter { it.isNotEmpty() }

    private val IptcValue.isKeyword get() = record == APPLICATION && number == KEYWORD

    private fun contentOf(value: IptcValue) = segment.bytes.copyOfRange(value.from + HEAD, value.to)

    private fun textOf(value: IptcValue): String =
        contentOf(value).let { if (isUtf8 || it.isUtf8()) it.decodeToString() else OldLetters.read(it) }
            .trim(' ', '\u0000')

    /** The segment with the keywords [change] leaves; null when it has no values, or these already. */
    fun with(change: TagChange): ByteArray? {
        // What cannot be written in the letters of this block is left to XMP, where programs look first.
        val wanted = change.all.map(::cut).filter { isUtf8 || OldLetters.write(it) != null }
        val keys = wanted.mapTo(HashSet()) { it.tagKey() } - change.added.map { cut(it).tagKey() }.toSet()
        val staying = tags.mapTo(HashSet()) { it.tagKey() }.apply { retainAll(keys) }
        val added = wanted.filter { it.tagKey() !in staying }.distinctBy { it.tagKey() }
        if (all.isEmpty() || added.isEmpty() && tags.all { it.tagKey() in staying }) return null
        // The first block with values takes what is new.
        val home = blocks.indexOfFirst { it.isNotEmpty() }
        val contents = blocks.mapIndexed { i, values -> contentOf(values, keys, if (i == home) added else emptyList()) }
        return PHOTOSHOP.latinBytes() + segment.resources.fold(ByteArray(0)) { out, resource ->
            val i = segment.iptc.indexOf(resource)
            out + when {
                i >= 0 -> blockOf(resource, contents[i])
                resource.id == DIGEST -> ByteArray(0)
                else -> segment.bytes.copyOfRange(resource.start, endOf(resource))
            }
        }
    }

    private fun contentOf(values: List<IptcValue>, keys: Set<String>, added: List<String>): ByteArray {
        val staying = values.filterNot { it.isKeyword && textOf(it).tagKey() !in keys }
        fun List<IptcValue>.join() =
            fold(ByteArray(0)) { out, value -> out + segment.bytes.copyOfRange(value.from, value.to) }
        // In the order of their numbers, as all programs write them.
        val (envelope, rest) = staying.partition { it.record < APPLICATION }
        val (first, after) = rest.partition { it.record == APPLICATION && it.number <= KEYWORD }
        val isNewToUtf8 = isUtf8 && declared == null && added.any { tag -> tag.any { it.code > 0x7F } }
        val letters = if (isNewToUtf8) valueOf(1, LETTERS, UTF_8.latinBytes()) else ByteArray(0)
        val new = added.fold(ByteArray(0)) { out, tag ->
            val bytes = if (isUtf8) tag.encodeToByteArray() else checkNotNull(OldLetters.write(tag))
            out + valueOf(APPLICATION, KEYWORD, bytes)
        }
        return envelope.join() + letters + first.join() + new + after.join()
    }

    private fun valueOf(record: Int, number: Int, content: ByteArray): ByteArray {
        val head = byteArrayOf(0x1C, record.toByte(), number.toByte(), 0, 0)
        head.put16(3, content.size)
        return head + content
    }

    private fun endOf(resource: Resource) = minOf(resource.to + (resource.to - resource.from) % 2, segment.bytes.size)

    private fun blockOf(resource: Resource, content: ByteArray): ByteArray {
        val head = segment.bytes.copyOfRange(resource.start, resource.from)
        head.put32(head.size - 4, content.size.toLong())
        return head + content + ByteArray(content.size % 2)
    }

    companion object {
        private const val HEAD = 5
        private const val MOST_BYTES = 64

        /**
         * A checksum of the IPTC values. Programs that find a wrong one take IPTC for newer than XMP; without one they
         * read XMP, which holds the same tags whole.
         */
        private const val DIGEST = 0x0425

        /** The part of [tag] that fits into an IPTC keyword, never ending within a letter. */
        fun cut(tag: String): String {
            val bytes = tag.encodeToByteArray()
            if (bytes.size <= MOST_BYTES) return tag
            val end = (MOST_BYTES downTo 0).first { bytes[it].toInt() and 0xC0 != 0x80 }
            return bytes.decodeToString(0, end).trim()
        }

        private fun ByteArray.isUtf8(): Boolean = try {
            decodeToString(throwOnInvalidSequence = true)
            true
        } catch (_: CharacterCodingException) {
            false
        }
    }
}

/** One byte per letter as Windows had it (code page 1252), which is what is meant when nothing else is said. */
private object OldLetters {
    private const val FIRST = 0x80

    /** From 0x80 to 0x9F, where Latin-1 has control characters; those stand for bytes without a letter. */
    private const val OF_WINDOWS =
        "\u20AC\u0081\u201A\u0192\u201E\u2026\u2020\u2021\u02C6\u2030\u0160\u2039\u0152\u008D\u017D\u008F" +
            "\u0090\u2018\u2019\u201C\u201D\u2022\u2013\u2014\u02DC\u2122\u0161\u203A\u0153\u009D\u017E\u0178"

    fun read(bytes: ByteArray): String =
        bytes.asLatin().map { OF_WINDOWS.getOrNull(it.code - FIRST) ?: it }.joinToString("")

    /** Null when [text] has a letter that cannot be written so. */
    fun write(text: String): ByteArray? {
        val codes = text.map { letter -> OF_WINDOWS.indexOf(letter).let { if (it < 0) letter.code else FIRST + it } }
        return if (codes.all { it <= 0xFF }) ByteArray(codes.size) { codes[it].toByte() } else null
    }
}

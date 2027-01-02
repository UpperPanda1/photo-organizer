package org.rafee_m.photo.core.batch.metadata

/** What must stay readable of an XMP packet because the parts behind the picture stay. */
internal data class KeptParts(val video: Boolean, val hdr: Boolean)

/** The text from [start] until [end] goes, and [text] comes there, in the letters of the packet. */
internal class TextChange(val start: Int, val end: Int, val text: String = "")

/** How the letters of a packet are stored. Nearly always [BYTES]: UTF-8, whose tags are plain ASCII. */
private enum class Letters { BYTES, UTF_16, UTF_16_LITTLE }

/**
 * An XMP packet (XML) as text of one character per byte (or two, see [Letters]). Values are taken out by their place in
 * the text, so the rest stays exactly as written, and spaces make up for them: the packet keeps its size.
 */
@Suppress("TooManyFunctions") // What is in the packet, and the few ways to read and change its text.
internal class XmpPacket private constructor(
    private val text: String,
    private val root: XmlElement,
    private val letters: Letters,
) {
    /** Every property: an attribute or an element directly in a description. */
    val properties: List<Property> =
        root.descriptions().flatMap { description ->
            description.attributes
                .filterNot { it.isPartOfRdf(description) }
                .map {
                    Property(it.start, it.end, description.namespaceOf(it.name), it.name.localPart(), null, it.value)
                } +
                description.children.map {
                    Property(
                        it.start,
                        it.end,
                        it.namespaceOf(it.name),
                        it.name.localPart(),
                        it,
                        text.substring(it.start, it.end),
                    )
                }
        }

    /** The parts listed are a hidden video, by the numbers that say where it is: its size, 0 when none is told. */
    val hiddenVideoSize: Long
        get() {
            val old = properties.find { it.name == "MicroVideoOffset" }?.number()
            val listed = containerItems().find { it.has(VIDEO_PART) }?.let { ItemLength.find(it.source()) }
            return old ?: listed?.groupValues?.get(1)?.toLongOrNull() ?: 0
        }

    /** The picture has an HDR map behind it, or this packet is that of the map. */
    val tellsOfHdr: Boolean
        get() = properties.any { xmpRule(it.namespace, it.name) == Rule.HdrMap } ||
            containerItems().any { it.has(HDR_PART) }

    fun find(finder: Finder) {
        for (property in properties) {
            // One without a value tells nothing; one that cannot be read may.
            val rule = xmpRule(property.namespace, property.name)
            if (property.isFilled || rule == Rule.Unreadable) finder.add(rule)
            property.element?.all()?.forEach { inner ->
                inner.namesInside().mapNotNull(::ruleInside).forEach(finder::add)
            }
        }
    }

    /** As the packet was, with spaces for what goes. Null when nothing is left in it. */
    fun without(kinds: Set<MetadataKind>, parts: KeptParts): ByteArray? {
        val (staying, going) =
            properties.partition { xmpRule(it.namespace, it.name).stays(kinds, parts.video, parts.hdr) }
        if (staying.isEmpty()) return null
        val gone = going.mapTo(mutableListOf()) { it.start to it.end }
        for (property in staying) {
            property.element?.all()?.forEach { gone += it.goingInside(kinds) }
        }
        containerItems().filter { !parts.video && it.has(VIDEO_PART) || !parts.hdr && it.has(HDR_PART) }
            .forEach { gone += it.start to it.end }
        gone += comments(text)
        if (MetadataKind.OTHER in kinds) {
            root
                .all()
                .flatMap { it.attributes }
                .filter { it.name.localPart() == "xmptk" }
                .forEach { gone += it.start to it.end }
        }
        return changed(gone.map { (start, end) -> TextChange(start, end) })
    }

    /** The first description, and through its parent the place for one more. */
    val description: XmlElement get() = root.descriptions().first()

    fun source(start: Int, end: Int): String = text.substring(start, end)

    /** What an element or attribute says: the letters and entities of [source] resolved. */
    fun read(source: String): String {
        val letters = if (letters == Letters.BYTES) source.latinBytes().decodeToString() else source
        return Written.replace(letters) { found ->
            val (literal, number, name) = found.destructured
            when {
                number.isNotEmpty() -> letterOf(number) ?: found.value
                name.isNotEmpty() -> Entities[name] ?: found.value
                else -> literal
            }
        }
    }

    /** [value] as it is written between two tags of this packet. */
    fun write(value: String): String {
        val escaped = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        return if (letters == Letters.BYTES) escaped.encodeToByteArray().asLatin() else escaped
    }

    private fun XmlElement.goingInside(kinds: Set<MetadataKind>): List<Pair<Int, Int>> =
        attributes.filter { ruleInside(it.name) in kinds }.map { it.start to it.end } +
            children.filter { ruleInside(it.name) in kinds }.map { it.start to it.end }

    private fun XmlElement.namesInside() = attributes.map { it.name } + children.map { it.name }

    /** Values in a structure, such as the steps of an editing history: known by their names only. */
    private fun ruleInside(name: String): MetadataKind? =
        if (name.startsWith("xmlns")) null else kindByName(name.localPart())

    /**
     * The packet with [changes] made. It keeps its size where it can: spaces make up for what goes, and what comes
     * takes the place of the spaces most packets end with. Only without enough of them it grows.
     */
    fun changed(changes: List<TextChange>): ByteArray {
        val out = StringBuilder(text.length)
        var at = 0
        for (change in changes.sortedBy { it.start }) {
            if (change.start > at) out.append(text, at, change.start)
            out.append(change.text)
            at = maxOf(at, change.end)
        }
        out.append(text, at, text.length)
        // Behind the last tag spaces mean nothing to XML; the packet's own end mark has to stay the last.
        val end = out.lastIndexOf("<?xpacket").takeIf { it > 0 } ?: out.length
        // Zeros behind a text end it for some programs.
        val tail = (end downTo 1).first { it == 1 || out[it - 1] != '\u0000' }
        val missing = text.length - out.length
        if (missing >= 0) {
            out.insert(tail, " ".repeat(missing))
        } else {
            val spaces = (tail - 1 downTo 0).takeWhile { out[it].isWhitespace() }.size
            out.deleteRange(tail - minOf(spaces, -missing), tail)
        }
        return bytesOf(out.toString(), letters)
    }

    /** The list of parts behind the picture (Google's "Container"): one element each. */
    private fun containerItems(): List<XmlElement> =
        properties.filter { xmpRule(it.namespace, it.name) == Rule.Container }
            .flatMap { it.element?.all().orEmpty() }.filter { it.name.localPart() == "li" }

    private fun XmlElement.source() = text.substring(start, end)

    private fun XmlElement.has(part: Regex) = part.containsMatchIn(source())

    class Property(
        val start: Int,
        val end: Int,
        val namespace: String,
        val name: String,
        val element: XmlElement?,
        val value: String,
    ) {
        private val inner get() = value.replace(Tag, "")
        val isFilled: Boolean get() = inner.isNotBlank() || element?.all()?.any { it.attributes.any(::isValue) } == true

        /** Not only how a list or a language is written. */
        private fun isValue(attribute: XmlAttribute) =
            attribute.name == "rdf:resource" || !(attribute.name.startsWith("rdf:") || attribute.name.startsWith("xml"))

        fun number(): Long? = inner.trim().toLongOrNull()
    }

    companion object {
        private val VIDEO_PART = Regex("""Semantic\s*(=\s*["']|>\s*)MotionPhoto\b""")
        private val HDR_PART = Regex("""Semantic\s*(=\s*["']|>\s*)GainMap\b""")
        private val ItemLength = Regex("""Length\s*(?:=\s*["']|>\s*)(\d{1,12})""")
        private val Tag = Regex("<[^>]*>")
        private val Comment = Regex("<!--[\\s\\S]*?-->")

        /** A comment, text given literally, or a letter given by number or name. */
        private val Written =
            Regex("""<!--[\s\S]*?-->|<!\[CDATA\[([\s\S]*?)]]>|&(?:#(\d{1,7}|x[0-9a-fA-F]{1,6})|(\w{1,8}));""")
        private val Entities = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'")

        private fun letterOf(number: String): String? {
            val code = if (number.startsWith("x")) number.drop(1).toInt(HEX) else number.toInt()
            return when (code) {
                in 1 until FIRST_SURROGATE, in AFTER_SURROGATES..LAST_SHORT -> code.toChar().toString()
                in LAST_SHORT + 1..LAST_LETTER -> charArrayOf(
                    (FIRST_SURROGATE + (code - LAST_SHORT - 1 shr HALF_BITS)).toChar(),
                    (FIRST_LOW_SURROGATE + (code - LAST_SHORT - 1 and HALF_MASK)).toChar(),
                ).concatToString()
                else -> null
            }
        }

        private const val HEX = 16
        private const val FIRST_SURROGATE = 0xD800
        private const val FIRST_LOW_SURROGATE = 0xDC00
        private const val AFTER_SURROGATES = 0xE000
        private const val LAST_SHORT = 0xFFFF
        private const val LAST_LETTER = 0x10FFFF
        private const val HALF_BITS = 10
        private const val HALF_MASK = 0x3FF

        /** Null when [bytes] cannot be read as XMP. */
        fun of(bytes: ByteArray): XmpPacket? {
            val letters = lettersOf(bytes)
            val text = textOf(bytes, letters)
            val root = if ('\u0000' in text.trimEnd('\u0000')) null else XmlReader(text).read()
            return root?.takeIf { it.descriptions().isNotEmpty() }?.let { XmpPacket(text, it, letters) }
        }

        /** By the first `<`: every packet starts with one, or with a mark before it. */
        private fun lettersOf(bytes: ByteArray): Letters = when {
            bytes.size % 2 != 0 || bytes.size < 2 -> Letters.BYTES
            bytes.hasText(0, "\u0000<") || bytes.hasText(0, "\u00FE\u00FF") -> Letters.UTF_16
            bytes.hasText(0, "<\u0000") || bytes.hasText(0, "\u00FF\u00FE") -> Letters.UTF_16_LITTLE
            else -> Letters.BYTES
        }

        private fun textOf(bytes: ByteArray, letters: Letters): String =
            if (letters == Letters.BYTES) {
                bytes.asLatin()
            } else {
                CharArray(bytes.size / 2) { bytes.u16(it * 2, letters == Letters.UTF_16_LITTLE).toChar() }
                    .concatToString()
            }

        private fun bytesOf(text: String, letters: Letters): ByteArray =
            if (letters == Letters.BYTES) {
                text.latinBytes()
            } else {
                ByteArray(text.length * 2).apply {
                    text.forEachIndexed { i, char -> put16(i * 2, char.code, letters == Letters.UTF_16_LITTLE) }
                }
            }

        private fun comments(text: String): List<Pair<Int, Int>> =
            Comment.findAll(text).map { it.range.first to it.range.last + 1 }.toList()
    }
}

/** `rdf:Description` directly in `rdf:RDF`: descriptions further in are values of a property. */
private fun XmlElement.descriptions(): List<XmlElement> =
    all().filter { it.name.localPart() == "RDF" }.flatMap { it.children }
        .filter { it.name.localPart() == "Description" }.toList()

private fun XmlAttribute.isPartOfRdf(on: XmlElement): Boolean =
    name.startsWith("xmlns") || name.startsWith("xml:") || on.namespaceOf(name) == RDF

internal const val RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#"

internal fun String.localPart(): String = substringAfter(':')

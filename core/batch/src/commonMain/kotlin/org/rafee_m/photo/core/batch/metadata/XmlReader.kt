package org.rafee_m.photo.core.batch.metadata

/** [start]: with the space before it, so that taking it out leaves no gap. */
internal class XmlAttribute(val name: String, val value: String, val start: Int, val end: Int)

/** An element and its place in the text, from `<` to the end of its closing tag. */
internal class XmlElement(
    val name: String,
    val attributes: List<XmlAttribute>,
    val start: Int,
    /** What is inside begins here. */
    val inside: Int,
    val parent: XmlElement?,
) {
    var end = 0

    /** Where its closing tag begins; null when it is written as one tag (`<a/>`), which has no inside. */
    var closing: Int? = null
    val children = mutableListOf<XmlElement>()

    /** This element and everything in it. */
    fun all(): Sequence<XmlElement> = sequence {
        val open = ArrayDeque(listOf(this@XmlElement))
        while (open.isNotEmpty()) {
            val next = open.removeLast()
            yield(next)
            open.addAll(next.children)
        }
    }

    /** The namespace the prefix of [name] stands for here, empty when none is told. */
    fun namespaceOf(name: String): String {
        val declaration = if (':' in name) "xmlns:" + name.substringBefore(':') else "xmlns"
        return generateSequence(this) { it.parent }
            .firstNotNullOfOrNull { element -> element.attributes.find { it.name == declaration }?.value }.orEmpty()
    }
}

/**
 * Reads the structure of a small XML text, no more than XMP needs: elements and attributes with their places. No
 * entities are resolved and nothing outside the text is ever looked up.
 */
internal class XmlReader(private val text: String) {
    private var at = 0
    private var root: XmlElement? = null
    private var open: XmlElement? = null

    /** The outermost element, null when the text is not well formed. */
    fun read(): XmlElement? {
        while (true) {
            at = text.indexOf('<', at)
            if (at < 0) break
            val isRead = when {
                text.startsWith("<?", at) -> skipPast("?>")
                text.startsWith("<!--", at) -> skipPast("-->")
                text.startsWith("<![CDATA[", at) -> skipPast("]]>")
                // A document type can define what other text means.
                text.startsWith("<!", at) -> false
                text.startsWith("</", at) -> close()
                else -> open()
            }
            if (!isRead) return null
        }
        return root?.takeIf { open == null }
    }

    private fun skipPast(end: String): Boolean {
        at = text.indexOf(end, at)
        if (at >= 0) at += end.length
        return at >= 0
    }

    private fun close(): Boolean {
        val end = text.indexOf('>', at)
        val element = open
        if (end < 0 || element == null || text.substring(at + 2, end).trim() != element.name) return false
        element.closing = at
        at = end + 1
        element.end = at
        open = element.parent
        return true
    }

    private fun open(): Boolean {
        val start = at++
        val name = name()
        val attributes = mutableListOf<XmlAttribute>()
        while (true) {
            val before = at
            skipSpaces()
            val isEmpty = text.startsWith("/>", at)
            if (isEmpty || text.startsWith(">", at)) {
                at += if (isEmpty) 2 else 1
                return name.isNotEmpty() && add(XmlElement(name, attributes, start, at, open), isEmpty)
            }
            attributes += attribute(before) ?: return false
        }
    }

    private fun add(element: XmlElement, isEmpty: Boolean): Boolean {
        val parent = open
        element.end = at
        if (parent == null) {
            if (root != null) return false
            root = element
        } else {
            parent.children += element
        }
        if (!isEmpty) open = element
        return true
    }

    private fun attribute(start: Int): XmlAttribute? {
        val name = name()
        skipSpaces()
        val hasValue = name.isNotEmpty() && text.startsWith("=", at)
        at++
        skipSpaces()
        val quote = text.getOrNull(at)
        val end = if (hasValue && (quote == '"' || quote == '\'')) text.indexOf(quote, at + 1) else -1
        if (end < 0) return null
        val value = text.substring(at + 1, end)
        at = end + 1
        return XmlAttribute(name, value, start, at)
    }

    private fun name(): String {
        val start = at
        while (at < text.length && !text[at].isWhitespace() && text[at] !in "=/><\"'") at++
        return text.substring(start, at)
    }

    private fun skipSpaces() {
        while (at < text.length && text[at].isWhitespace()) at++
    }
}

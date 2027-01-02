package org.rafee_m.photo.core.batch.metadata

/**
 * The lists programs keep tags in besides `dc:subject`. They hold each tag with all it lies under ("Places/Paris"),
 * and digiKam, for one, reads only the first list it finds.
 */
private enum class PathList(val namespace: String, val property: String, val separator: Char) {
    DIGIKAM("http://www.digikam.org/ns/1.0", "TagsList", '/'),
    LIGHTROOM("http://ns.adobe.com/lightroom/1.0", "hierarchicalSubject", '|'),
    WINDOWS("http://ns.microsoft.com/photo/1.0", "LastKeywordXMP", '/'),
    WINDOWS_IPTC("http://ns.microsoft.com/photo/1.0", "LastKeywordIPTC", '/'),
}

/** The tags in an XMP packet. Changes only the entries that come and go: the rest stays exactly as written. */
internal class XmpTags(private val packet: XmpPacket) {
    private val subjects =
        packet.properties.filter { it.namespace == DUBLIN_CORE && it.name == SUBJECT }.map(::list)

    val tags: List<String> = subjects.flatMap { it.tags }.distinctBy { it.tagKey() }

    fun with(change: TagChange): ByteArray {
        val changes = mutableListOf<TextChange>()
        // One list is the home of all tags; whatever else holds some is merged into it.
        val home = subjects.firstOrNull { it.canGrow }.takeIf { change.all.isNotEmpty() }
        (subjects - setOfNotNull(home)).mapTo(changes) { TextChange(it.property.start, it.property.end) }
        if (home != null) {
            val staying = home.tags.mapTo(HashSet()) { it.tagKey() } - change.removedKeys
            changes += home.changed(change.all.filter { it.tagKey() !in staying }) { it.tagKey() in change.removedKeys }
        } else if (change.all.isNotEmpty()) {
            changes += newList(change.all)
        }
        PathList.entries.forEach { changes += pathsIn(it, change) }
        return packet.changed(changes)
    }

    private fun pathsIn(where: PathList, change: TagChange): List<TextChange> =
        packet.properties.filter { it.namespace.trimEnd('/') == where.namespace && it.name == where.property }
            .mapNotNull { property -> listIn(property)?.let { WrittenList(property, it) } }
            .flatMap { list ->
                fun namesOf(path: String) = setOf(path.tagKey(), path.substringAfterLast(where.separator).tagKey())
                val there = list.tags.flatMapTo(HashSet(), ::namesOf)
                val added = change.added.filter { it.tagKey() !in there || it.tagKey() in change.removedKeys }
                list.changed(added) { path -> namesOf(path).any { it in change.removedKeys } }
            }

    private fun list(property: XmpPacket.Property): WrittenList {
        val container = listIn(property)
        // Something else than text or a list of it: no program is known to write that.
        if (container == null && property.element?.children?.isNotEmpty() == true) damaged()
        return WrittenList(property, container)
    }

    private fun listIn(property: XmpPacket.Property): XmlElement? =
        property.element?.children?.firstOrNull { it.name.localPart() in Containers }

    /** A property and its [container], null when it is written as one plain text. */
    private inner class WrittenList(val property: XmpPacket.Property, private val container: XmlElement?) {
        private val entries: List<Pair<XmlElement, String>> =
            container?.children.orEmpty().filter { it.name.localPart() == ENTRY }
                .mapNotNull { entry -> textOf(entry)?.let { entry to it } }

        val tags: List<String> =
            if (container != null) entries.map { it.second } else listOfNotNull(textOf(property))

        val canGrow: Boolean get() = container?.closing != null

        fun changed(added: List<String>, isGoing: (String) -> Boolean): List<TextChange> {
            val closing = container?.closing
            val gone = entries.filter { isGoing(it.second) }.map { (entry, _) -> TextChange(entry.start, entry.end) }
            if (closing == null || added.isEmpty()) return gone
            // The prefix this list itself has for RDF.
            val tag = container.name.substringBeforeLast(container.name.localPart()) + ENTRY
            return gone + TextChange(closing, closing, entriesOf(added, tag))
        }
    }

    private fun entriesOf(tags: List<String>, tag: String) =
        tags.joinToString("") { "<$tag>${packet.write(it)}</$tag>" }

    /** A list in a description of its own, which says with its own names what each prefix means. */
    private fun newList(tags: List<String>): TextChange {
        val first = packet.description
        val end = first.parent?.closing ?: damaged()
        // All descriptions of a packet have to be about the same thing, mostly written as "".
        val about = first.attributes.find { it.name.localPart() == "about" }?.value.orEmpty().replace("\"", "&quot;")
        return TextChange(
            end,
            end,
            """<rdf:Description xmlns:rdf="$RDF" xmlns:dc="$DUBLIN_CORE" rdf:about="$about">""" +
                "<dc:$SUBJECT><rdf:Bag>${entriesOf(tags, "rdf:$ENTRY")}</rdf:Bag></dc:$SUBJECT></rdf:Description>",
        )
    }

    private fun textOf(property: XmpPacket.Property): String? =
        if (property.element != null) textOf(property.element) else packet.read(property.value).given()

    /** Null for an entry without text, and for one that is a structure. */
    private fun textOf(element: XmlElement): String? {
        val inner = element.children.find { it.name.localPart() == "value" } ?: element
        val closing = inner.closing
        return if (closing == null || inner.children.isNotEmpty()) {
            null
        } else {
            packet.read(packet.source(inner.inside, closing)).given()
        }
    }

    private fun String?.given() = this?.trim()?.ifEmpty { null }

    companion object {
        private const val DUBLIN_CORE = "http://purl.org/dc/elements/1.1/"
        private const val SUBJECT = "subject"
        private const val ENTRY = "li"
        private val Containers = setOf("Bag", "Seq", "Alt")

        /** For a photo without one; the marks around it are what programs search a file for. */
        fun emptyPacket(): XmpPacket = checkNotNull(
            XmpPacket.of(
                (
                    "<?xpacket begin=\"\uFEFF\" id=\"W5M0MpCehiHzreSzNTczkc9d\"?>" +
                        "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\">" +
                        "<rdf:RDF xmlns:rdf=\"$RDF\"><rdf:Description rdf:about=\"\" xmlns:dc=\"$DUBLIN_CORE\">" +
                        "<dc:$SUBJECT><rdf:Bag></rdf:Bag></dc:$SUBJECT></rdf:Description></rdf:RDF></x:xmpmeta>" +
                        "<?xpacket end=\"w\"?>"
                    ).encodeToByteArray(),
            ),
        )
    }
}

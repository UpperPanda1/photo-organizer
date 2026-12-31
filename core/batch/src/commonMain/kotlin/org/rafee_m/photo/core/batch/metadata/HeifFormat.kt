@file:Suppress("MagicNumber") // The numbers are the layout of HEIF boxes and items.

package org.rafee_m.photo.core.batch.metadata

/**
 * HEIC and AVIF files. A table says at which byte of the file each picture lies, so nothing may move: metadata is
 * overwritten where it is and taken out of the table. Rotation and colour profile are properties of the pictures, not
 * metadata; an HDR map is a picture.
 */
internal object HeifFormat : PhotoFormat {
    private val Brands =
        setOf("heic", "heix", "heim", "heis", "hevc", "hevx", "mif1", "msf1", "avif", "avis", "mif2", "miaf")
    private const val META = "meta"
    private const val VIDEO = "mpvd"
    private const val SAMSUNG = "sefd"
    private const val MAX_METADATA = 32L * 1024 * 1024

    /** What a file needs to be shown; free space is looked at, as something can be left in it. */
    private val Needed = setOf("ftyp", "styp", "mdat")
    private val Free = setOf(FREE_BOX, "skip")
    private val Described = mapOf(
        "udes" to MetadataKind.PEOPLE,
        "altt" to MetadataKind.PEOPLE,
        "crtt" to MetadataKind.DATE,
        "mdft" to MetadataKind.DATE,
    )

    override fun matches(head: ByteArray): Boolean {
        val end = if (head.hasText(4, "ftyp")) minOf(head.u32(0), head.size.toLong()).toInt() else 0
        // The first brand, or one the file says it fits as well.
        return (8..end - 4 step 4).any { it != 12 && head.asLatin(it, it + 4) in Brands }
    }

    override fun clean(photo: PhotoBytes, choice: CleanChoice): CleanResult.Cleaned = HeifFile(photo).clean(choice)

    /** What is to be written at a place of the file instead of what is there. */
    private class Change(val at: Long, val bytes: ByteArray)

    @Suppress("TooManyFunctions") // Small steps through one format.
    private class HeifFile(private val photo: PhotoBytes) {
        private val boxes = photo.boxes(0, photo.size)
        private val boxesEnd = boxes.lastOrNull()?.to ?: damaged()
        private val meta = boxes.singleOrNull { it.type == META } ?: damaged()
        private val tables = HeifTables(photo.readBox(meta))
        private val metadata = tables.items.filter { it.isMetadata }
        private val finder = Finder()

        init {
            if (tables.items.any { it.id == tables.mainItem && it.isMetadata }) damaged()
            if (tables.items.distinctBy { it.id }.size != tables.items.size) damaged()
        }

        fun clean(choice: CleanChoice): CleanResult.Cleaned {
            metadata.forEach(::find)
            tables.properties.forEach { property ->
                val blank = tables.bytes.isBlank(property.contentFrom.toInt(), property.to.toInt())
                if (!blank) Described[property.type]?.let(finder::add)
            }
            boxes.forEach(::find)
            if (photo.blankUntil(boxesEnd, photo.size) < photo.size) finder.unreadable()
            val found = finder.result()
            val picture = pictureSpans()
            if (!found.has(choice)) return CleanResult.Cleaned(found, emptyList(), picture)
            if (overlaps(picture)) damaged()
            return CleanResult.Cleaned(found, write(choice), picture)
        }

        private fun find(item: HeifItem) {
            val content = contentOf(item)
            when {
                content == null -> finder.unreadable()
                item.isExif -> exifIn(content)?.second?.find(finder) ?: finder.unreadable()
                item.isXmp -> XmpPacket.of(content)?.find(finder) ?: finder.unreadable()
                else -> finder.unreadable()
            }
        }

        private fun find(box: Box) {
            when (box.type) {
                in Needed, META -> Unit
                HiddenVideo.MOVIE -> HiddenVideo.findInMovie(photo.readBox(box), finder)
                VIDEO -> HiddenVideo(photo, box.contentFrom, box.to).let {
                    finder.hiddenVideo = true
                    it.find(finder)
                }
                SAMSUNG -> SamsungTrailer.endingAt(photo, box.contentFrom, box.to)?.find(finder) ?: finder.unreadable()
                else -> if (box.type !in Free || !photo.isBlank(box)) finder.unreadable()
            }
        }

        /**
         * Where the bytes of [item] are in the file; null: not in it, or nowhere. They lie in a box for data and in no
         * other: a place that points into a table is damaged.
         */
        @Suppress("ReturnCount") // One way out for each way a damaged file shows.
        private fun placesOf(item: HeifItem): List<Span>? {
            val place = tables.places[item.id] ?: return null
            val inline = tables.inline?.let { Span(meta.from + it.from, meta.from + it.to) }
            val offset = if (place.inTable) inline?.from ?: return null else 0
            val homes = if (place.inTable) listOfNotNull(inline) else data
            val spans = place.parts.map { Span(it.from + offset, it.to + offset) }
            return spans.takeIf {
                !place.elsewhere &&
                    it.all { span ->
                        span.length > 0 && homes.any { home -> span.from >= home.from && span.to <= home.to }
                    }
            }
        }

        private val data = boxes.filter { it.type == "mdat" }.map { Span(it.contentFrom, it.to) }

        @Suppress("ReturnCount") // One way out for each way a damaged file shows.
        private fun contentOf(item: HeifItem): ByteArray? {
            val places = placesOf(item) ?: return null
            if (places.sumOf { it.length } > MAX_METADATA) return null
            return places.fold(ByteArray(0)) { all, span -> all + photo.need(span.from, span.length.toInt()) }
        }

        /** The compressed pictures, as they lie in the file. */
        private fun pictureSpans(): List<Span> =
            // An item made of others (a grid's layout, say) can have no bytes; one with bytes in a wrong place is
            // damaged.
            tables.items
                .filterNot { it.isMetadata || tables.places[it.id] == null }
                .flatMap {
                    if (tables.places.getValue(it.id).parts.isEmpty()) emptyList() else placesOf(it) ?: damaged()
                }
                .distinct()
                .sortedBy { it.from }

        /** Metadata must lie apart from all else: overwriting it would damage a picture, or be done twice. */
        private fun overlaps(picture: List<Span>): Boolean {
            val all = picture.map { it to true } + metadata.flatMap { placesOf(it).orEmpty() }.map { it to false }
            var end = 0L
            var metadataEnd = 0L
            for ((span, isPicture) in all.sortedBy { it.first.from }) {
                if (span.from < (if (isPicture) metadataEnd else end)) return true
                end = maxOf(end, span.to)
                if (!isPicture) metadataEnd = span.to
            }
            return false
        }

        private fun write(choice: CleanChoice): List<Piece> {
            val kinds = choice.kinds
            val staying = boxes.filter { stays(it, choice) }
            val video = staying.any { it.type == VIDEO || it.type == SAMSUNG }
            val gone = mutableSetOf<Long>()
            val changes = mutableListOf<Change>()
            for (item in metadata) {
                val left = without(item, choice, KeptParts(video, hdr = true))
                val places = placesOf(item)
                // Without a known place the item cannot be overwritten: the file would keep it unseen.
                if (left == null) gone += item.id
                changes += changed(places ?: damaged(), left)
            }
            val table = tables.without(gone)
            tables.properties.filter { Described[it.type] in kinds }
                .forEach { table.fill(0, it.contentFrom.toInt(), it.to.toInt()) }
            val (inTable, inFile) = changes.partition { it.at >= meta.from && it.at < meta.to }
            inTable.forEach { it.bytes.copyInto(table, (it.at - meta.from).toInt()) }

            val pieces = Pieces()
            for (box in boxes.takeWhile { it.from <= staying.last().from }) {
                when {
                    box == meta -> pieces.bytes(table)
                    box !in staying -> pieces.free(box)
                    else -> write(box, kinds, inFile, pieces)
                }
            }
            return pieces.result()
        }

        private fun stays(box: Box, choice: CleanChoice): Boolean = when (box.type) {
            in Needed, META, HiddenVideo.MOVIE -> true
            VIDEO -> !choice.hiddenVideo
            SAMSUNG ->
                !choice.hiddenVideo &&
                    SamsungTrailer.endingAt(photo, box.contentFrom, box.to)?.tellsOfVideo == true
            else -> false
        }

        private fun write(box: Box, kinds: Set<MetadataKind>, changes: List<Change>, pieces: Pieces) = when (box.type) {
            HiddenVideo.MOVIE -> pieces.bytes(HiddenVideo.cleanMovie(photo.readBox(box), kinds))
            VIDEO -> HiddenVideo(photo, box.contentFrom, box.to).let { video ->
                pieces.copy(box.from, box.contentFrom)
                video.write(kinds, pieces)
                pieces.zeros(box.to - (video.end ?: box.contentFrom))
            }
            SAMSUNG -> SamsungTrailer.endingAt(photo, box.contentFrom, box.to)?.let { trailer ->
                pieces.copy(box.from, box.contentFrom)
                pieces.zeros(trailer.from - box.contentFrom)
                trailer.write(kinds, pieces)
            } ?: Unit
            else -> {
                var at = box.from
                for (change in changes.filter { it.at >= box.from && it.at < box.to }.sortedBy { it.at }) {
                    if (change.at < at) damaged()
                    pieces.copy(at, change.at)
                    pieces.bytes(change.bytes)
                    at = change.at + change.bytes.size
                }
                if (at > box.to) damaged()
                pieces.copy(at, box.to)
            }
        }

        /** What is left of an item, with its old size; null: nothing. */
        private fun without(item: HeifItem, choice: CleanChoice, parts: KeptParts): ByteArray? {
            val content = contentOf(item) ?: return null
            return when {
                // The picture's own properties turn it; but some programs look here, so a turn that is noted stays.
                item.isExif ->
                    exifIn(content)
                        ?.takeUnless { choice.isAllKinds && !it.second.isTurned }
                        ?.let { (head, exif) -> exif.without(choice.kinds)?.let { content.copyOf(head) + it } }
                item.isXmp -> XmpPacket.of(content)?.without(choice.kinds, parts)
                else -> null
            }
        }

        private val CleanChoice.isAllKinds get() = kinds.size == MetadataKind.entries.size

        /** The first four bytes of the item say how far behind them the block begins. */
        @Suppress("ReturnCount") // One way out for each way a damaged file shows.
        private fun exifIn(content: ByteArray): Pair<Int, ExifBlock>? {
            if (content.size < 4) return null
            val from = content.u32(0) + 4
            if (from >= content.size) return null
            return ExifBlock.of(content.copyOfRange(from.toInt(), content.size))?.let { from.toInt() to it }
        }

        /** [left], or zeros, spread over the places the item has. */
        private fun changed(places: List<Span>, left: ByteArray?): List<Change> {
            var at = 0
            return places.map { place ->
                val size = place.length.toInt()
                Change(place.from, left?.copyOfRange(at, at + size) ?: ByteArray(size)).also { at += size }
            }
        }
    }
}

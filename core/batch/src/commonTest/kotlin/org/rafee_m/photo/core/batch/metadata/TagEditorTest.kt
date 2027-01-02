package org.rafee_m.photo.core.batch.metadata

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private fun tagsOf(photo: ByteArray): List<String> = TagEditor.look(ArrayBytes(photo)).let {
    assertEquals(null, it.problem)
    it.tags
}

private fun TagResult.Edited.untouchedIn(photo: ByteArray): ByteArray =
    untouched.map { photo.copyOfRange(it.from.toInt(), it.to.toInt()) }.join()

/** What must hold for every photo: the file has the tags said, all else is the same, and the way back is exact. */
private fun checked(photo: ByteArray, result: TagResult.Edited, name: String = ""): ByteArray {
    if (!result.changes) return photo
    val out = result.pieces.of(photo)
    val again = assertIs<TagResult.Edited>(TagEditor.edit(ArrayBytes(out), TagEdit()), name)
    assertEquals(result.tags, again.tags, name)
    assertFalse(again.changes)
    assertContentEquals(result.untouchedIn(photo), again.untouchedIn(out), "$name: what is no tag")
    val back = result.pieces.undoing(ArrayBytes(photo))
    assertContentEquals(photo, back.of(out), "$name: undone")
    return out
}

private fun tagged(photo: ByteArray, vararg add: String, remove: Set<String> = emptySet()): ByteArray =
    checked(photo, assertIs<TagResult.Edited>(TagEditor.edit(ArrayBytes(photo), TagEdit(add.toList(), remove))))

private fun without(photo: ByteArray, vararg remove: String) = tagged(photo, remove = remove.toSet())

private fun refusal(photo: ByteArray, vararg add: String): NotTaggable =
    assertIs<TagResult.Refused>(TagEditor.edit(ArrayBytes(photo), TagEdit(add.toList()))).reason

private fun list(property: String, vararg tags: String, container: String = "Bag") =
    "<$property><rdf:$container>${tags.joinToString("") { "<rdf:li>$it</rdf:li>" }}</rdf:$container></$property>"

private const val OTHER_LISTS =
    """xmlns:digiKam="http://www.digikam.org/ns/1.0/" xmlns:lr="http://ns.adobe.com/lightroom/1.0/" """ +
        """xmlns:MicrosoftPhoto="http://ns.microsoft.com/photo/1.0""""

/** A list of pictures (MPF) as cameras write it: the first picture's size, then size and place of each other. */
private fun pictureList(little: Boolean, first: Int, others: List<Pair<Int, Int>>): ByteArray {
    fun n32(value: Int) = be32(value.toLong(), little)
    fun n16(value: Int) = ByteArray(2).apply { put16(0, value, little) }
    val entries = (listOf(first to 0) + others).map { (size, at) -> n32(0x30000) + n32(size) + n32(at) + n32(0) }.join()
    val table = n16(2) +
        n16(0xB001) + n16(4) + n32(1) + n32(others.size + 1) +
        n16(0xB002) + n16(7) + n32(entries.size) + n32(8 + 2 + 2 * 12 + 4) +
        n32(0)
    val order = if (little) "II*\u0000" else "MM\u0000*"
    return segment(0xE2, "MPF\u0000$order".ascii() + n32(8) + table + entries)
}

/** Every picture the list names, found as programs do. */
private fun listedPictures(photo: ByteArray): List<ByteArray> {
    val head = photo.asLatin().indexOf("MPF\u0000") + 4
    val little = photo.hasText(head, "II")
    val entries = head + 8 + 2 + 2 * 12 + 4
    return (0 until photo.u32(head + 8 + 2 + 8, little).toInt()).map { i ->
        val size = photo.u32(entries + i * 16 + 4, little).toInt()
        val place = photo.u32(entries + i * 16 + 8, little).toInt()
        val from = if (place == 0) 0 else head + place
        photo.copyOfRange(from, from + size)
    }
}

@Suppress("LargeClass") // One test for each way programs keep tags.
class TagEditorTest {
    private val creator = list("dc:creator", PERSON, container = "Seq")
    private val padded = xmpSegment(xmp("""xmp:CreateDate="$DAY"""", creator, padding = 2000))

    @Test
    fun aPhotoWithoutXmpGetsSomeBehindItsExifBlock() {
        val photo = jpeg(Jfif, exifSegment(), ColorProfile, tail = NOTE.ascii())
        val out = tagged(photo, "Beach", "Mum")
        assertEquals(listOf("Beach", "Mum"), tagsOf(out))
        val head = Jfif + exifSegment()
        assertContentEquals(photo.copyOf(2 + head.size), out.copyOf(2 + head.size))
        assertTrue(out.hasText(2 + head.size + 4, "http://ns.adobe.com/xap/1.0/"))
        assertEquals(listOf("Beach"), tagsOf(tagged(jpeg(), "Beach")))
        assertEquals(listOf("Beach"), tagsOf(tagged(jpeg(Jfif), "Beach")))
    }

    /** Most packets end with room for changes: with it nothing in the file moves. */
    @Test
    fun theSpacesOfAPacketAreUsedFirst() {
        val photo = jpeg(exifSegment(), padded)
        val out = tagged(photo, "Beach")
        assertEquals(photo.size, out.size)
        assertThere(out, """xmp:CreateDate="$DAY"""", creator, PROGRAM)
        val tight = jpeg(xmpSegment(xmp()))
        assertTrue(tagged(tight, "Beach").size > tight.size)
    }

    @Test
    fun tagsComeAndGoAndTheOthersStayAsWritten() {
        val odd = """<dc:subject>
            <rdf:Bag><rdf:li xml:lang="x-default">Family</rdf:li>
            <rdf:li>Beach</rdf:li></rdf:Bag></dc:subject>"""
        val photo = jpeg(xmpSegment(xmp(elements = odd, padding = 100)))
        assertEquals(listOf("Family", "Beach"), tagsOf(photo))
        val out = tagged(photo, "Mum", remove = setOf("BEACH"))
        assertEquals(listOf("Family", "Mum"), tagsOf(out))
        assertThere(out, """<rdf:li xml:lang="x-default">Family</rdf:li>""")
        assertGone(out, "Beach")
        assertGone(without(out, "family", "mum"), "dc:subject")
    }

    @Test
    fun aPhotoThatHasTheTagsAlreadyIsNotChanged() {
        val photo = tagged(jpeg(), "Beach")
        val edits = listOf(TagEdit(listOf("beach")), TagEdit(remove = setOf("Mum")), TagEdit(listOf(" , ")), TagEdit())
        for (edit in edits) {
            val result = assertIs<TagResult.Edited>(TagEditor.edit(ArrayBytes(photo), edit))
            assertFalse(result.changes, "$edit")
            assertEquals(listOf("Beach"), result.tags)
        }
    }

    @Test
    fun aTagRemovedAndAddedInOneEditGetsTheNewSpelling() {
        val lists = list("dc:subject", "beach") + list("digiKam:TagsList", "beach", container = "Seq")
        val iptc = segment(0xED, photoshop(0x0404 to iptcValue(2, 25, "beach")))
        val photo = jpeg(xmpSegment(xmp(OTHER_LISTS, lists)), iptc)
        val out = tagged(photo, "Beach", remove = setOf("beach"))
        assertEquals(listOf("Beach"), tagsOf(out))
        assertGone(out, "beach")
    }

    /** An HDR map is found by the list of pictures, a motion photo's video from the end of the file. */
    @Test
    fun anHdrMapAndAVideoAreStillFoundInALongerFile() {
        val map = jpeg(xmpSegment(xmp("""hdrgm:Version="1.0"""")), seed = 7)
        val container =
            """<Container:Directory><rdf:Seq><rdf:li><Container:Item Item:Semantic="MotionPhoto" """ +
                """Item:Length="${video().size}"/></rdf:li></rdf:Seq></Container:Directory>"""
        val packet = xmpSegment(xmp("""hdrgm:Version="1.0" GCamera:MotionPhoto="1"""", container))
        for (little in listOf(false, true)) {
            for (isListFirst in listOf(false, true)) {
                fun photo(first: Int, place: Int): ByteArray {
                    val pictures = pictureList(little, first, listOf(map.size to place))
                    val head = if (isListFirst) listOf(pictures, packet) else listOf(packet, pictures)
                    return jpeg(exifSegment(), *head.toTypedArray(), ColorProfile, tail = map + video())
                }
                val first = photo(0, 0).size - map.size - video().size
                val photo = photo(first, first - photo(0, 0).asLatin().indexOf("MPF\u0000") - 4)
                assertContentEquals(map, listedPictures(photo)[1])

                val out = tagged(photo, "Beach", "a much longer tag ".repeat(20))

                assertTrue(out.size > photo.size)
                val (shown, second) = listedPictures(out)
                assertContentEquals(out.copyOf(out.size - map.size - video().size), shown)
                assertContentEquals(map, second)
                assertTrue(lookAt(out).hiddenVideo)
                assertThere(out, "MotionPhoto")
            }
        }
    }

    /** AFCP, an old way to put captions behind a picture, counts from the beginning of the file. */
    @Test
    fun aTrailerThatWouldNotBeFoundAnyMoreMeansNoLongerHead() {
        val trailer = "AXS!".ascii() + ByteArray(8) + "data".ascii() + "AXS!".ascii() + ByteArray(8)
        assertEquals(NotTaggable.DAMAGED, refusal(jpeg(exifSegment(), tail = trailer), "Beach"))
        assertEquals(listOf("Beach"), tagsOf(tagged(jpeg(padded, tail = trailer), "Beach")))
    }

    /** Programs read one of them, and not all the same one. */
    @Test
    fun aPhotoWithTwoBlocksOfAKindIsLeftAlone() {
        val one = xmp(elements = list("dc:subject", "Mum"))
        val two = xmp(elements = list("dc:subject", "Dad"))
        val iptc = segment(0xED, photoshop(0x0404 to iptcValue(2, 25, "Mum")))
        fun text(packet: ByteArray) = chunk("iTXt", "XML:com.adobe.xmp\u0000\u0000\u0000\u0000\u0000".ascii() + packet)
        val photos = listOf(
            jpeg(xmpSegment(one), xmpSegment(two)),
            jpeg(iptc, iptc),
            png(text(one), text(two)),
            webp(webpChunk("VP8 ", scan(8, 300)), webpChunk("XMP ", one), webpChunk("XMP ", two)),
        )
        photos.forEach { assertEquals(NotTaggable.DAMAGED, refusal(it, "Beach")) }
    }

    @Test
    fun aListOfPicturesThatIsNotUnderstoodIsNotGuessedAt() {
        val photo = jpeg(segment(0xE2, "MPF\u0000".ascii() + ByteArray(40) { 9 }), tail = jpeg(seed = 2))
        assertEquals(NotTaggable.DAMAGED, refusal(photo, "Beach"))
    }

    @Test
    fun samsungsTrailerIsStillFound() {
        val photo = jpeg(exifSegment(), tail = samsungTrailer(Triple(0x0A30, "MotionPhoto_Data", video())))
        assertTrue(lookAt(tagged(photo, "Beach")).hiddenVideo)
    }

    /** digiKam reads only the first list it finds: a tag that is in one of them only would seem lost there. */
    @Test
    fun theListsOfOtherProgramsFollow() {
        val lists = list("dc:subject", "Places", "Paris", "Mum") +
            list("digiKam:TagsList", "Places", "Places/Paris", "Mum", container = "Seq") +
            list("lr:hierarchicalSubject", "Places|Paris", "Mum") +
            list("MicrosoftPhoto:LastKeywordXMP", "Places/Paris", "Mum")
        val out = tagged(jpeg(xmpSegment(xmp(OTHER_LISTS, lists))), "Beach", remove = setOf("paris"))
        assertEquals(listOf("Places", "Mum", "Beach"), tagsOf(out))
        assertThere(
            out,
            list("digiKam:TagsList", "Places", "Mum", "Beach", container = "Seq"),
            list("lr:hierarchicalSubject", "Mum", "Beach"),
            list("MicrosoftPhoto:LastKeywordXMP", "Mum", "Beach"),
        )
        assertGone(tagged(jpeg(), "Beach"), "digiKam", "hierarchicalSubject", "LastKeyword")
    }

    private fun withIptc(vararg values: ByteArray, xmp: ByteArray? = null) = jpeg(
        *listOfNotNull(xmp?.let(::xmpSegment)).toTypedArray(),
        segment(
            0xED,
            photoshop(
                0x0425 to ByteArray(16) { 7 },
                0x03ED to "resolution".ascii(),
                0x0404 to values.toList().join(),
            ),
        ),
    )

    private fun iptcIn(photo: ByteArray): List<Triple<Int, Int, String>> {
        val at = photo.asLatin().indexOf("Photoshop 3.0\u0000")
        val segment = checkNotNull(IptcSegment.of(photo.copyOfRange(at, at - 2 + photo.u16(at - 2))))
        return segment.iptc.flatMap { checkNotNull(segment.values(it)) }
            .map { Triple(it.record, it.number, segment.bytes.copyOfRange(it.from + 5, it.to).decodeToString()) }
    }

    @Test
    fun iptcFollowsWhereAPhotoHasIt() {
        val photo = withIptc(
            iptcValue(2, 5, "title"),
            iptcValue(2, 25, "Family"),
            iptcValue(2, 25, "Beach"),
            iptcValue(2, 80, PERSON),
            xmp = xmp(elements = list("dc:subject", "Mum")),
        )
        assertEquals(listOf("Mum", "Family", "Beach"), tagsOf(photo))
        val out = tagged(photo, "Kåre", remove = setOf("Beach"))
        assertEquals(listOf("Mum", "Family", "Kåre"), tagsOf(out))
        assertEquals(
            listOf(
                Triple(1, 90, "\u001B%G"),
                Triple(2, 5, "title"),
                Triple(2, 25, "Family"),
                Triple(2, 25, "Mum"),
                Triple(2, 25, "Kåre"),
                Triple(2, 80, PERSON),
            ),
            iptcIn(out),
        )
        assertThere(out, "resolution")
        // The checksum would say that IPTC is newer than XMP.
        assertGone(out, "8BIM\u0004\u0025")
        assertGone(tagged(jpeg(segment(0xED, photoshop(0x03ED to ByteArray(4)))), "Beach"), "\u001C\u0002\u0019")
    }

    @Test
    fun theLastTagOfAPhotoWithIptcOnlyLeavesNoXmpBehind() {
        val out = without(withIptc(iptcValue(2, 25, "Beach"), iptcValue(2, 80, PERSON)), "Beach")
        assertEquals(emptyList(), tagsOf(out))
        assertGone(out, "xmpmeta", "Beach")
        assertThere(out, PERSON)
    }

    /** IPTC has 64 bytes for a keyword: its half of a long tag is no second tag. */
    @Test
    fun aLongTagIsOneTagInBothPlaces() {
        val long = "å".repeat(40)
        val out = tagged(withIptc(iptcValue(2, 80, PERSON)), long)
        assertEquals(listOf(long), tagsOf(out))
        assertEquals(listOf("å".repeat(32)), iptcIn(out).filter { it.second == 25 }.map { it.third })
        assertEquals(emptyList(), tagsOf(without(out, long)))
        assertGone(without(out, long), "å".encodeToByteArray().asLatin())
    }

    /** Old programs write one byte per letter and do not say so: what they wrote stays readable for them. */
    @Test
    fun oldLettersInIptcAreKept() {
        val photo = withIptc(iptcValue(2, 25, "K\u00E5re"))
        assertEquals(listOf("Kåre"), tagsOf(photo))
        val out = tagged(photo, "Jörg", "Мама")
        assertEquals(listOf("Kåre", "Jörg", "Мама"), tagsOf(out))
        assertThere(out, iptcValue(2, 25, "K\u00E5re").asLatin(), iptcValue(2, 25, "J\u00F6rg").asLatin())
    }

    /** The keywords alone do not tell how a block is written: saying UTF-8 would garble a caption in old letters. */
    @Test
    fun aCaptionInOldLettersIsNotCalledUtf8() {
        val caption = iptcValue(2, 120, "Caf\u00E9")
        val binary = iptcValue(2, 0, "\u0000\u00FF")
        val out = tagged(withIptc(binary, iptcValue(2, 25, "a"), caption), "Zürich")
        assertEquals(listOf("a", "Zürich"), tagsOf(out))
        assertThere(out, caption.asLatin(), iptcValue(2, 25, "Z\u00FCrich").asLatin())
        assertGone(out, "\u001B%G")
        // Bytes that are no text say nothing.
        assertThere(tagged(withIptc(binary, iptcValue(2, 25, "a")), "Zürich"), "\u001B%G")
    }

    /** Windows' letters: 0x92 is an apostrophe, not the control character that it is in Latin-1. */
    @Test
    fun windowsOwnLettersInIptcAreRead() {
        val photo = withIptc(iptcValue(2, 25, "Bob\u0092s"))
        assertEquals(listOf("Bob’s"), tagsOf(photo))
        val out = tagged(photo, "5 €")
        assertEquals(listOf("Bob’s", "5 €"), tagsOf(out))
        assertThere(out, iptcValue(2, 25, "Bob\u0092s").asLatin(), iptcValue(2, 25, "5 \u0080").asLatin())
        assertEquals(listOf("5 €"), tagsOf(without(out, "Bob’s")))
    }

    @Test
    fun anyLetterIsWrittenAndRead() {
        val tags = listOf("Tom & \"Jerry\" <3", "Größe", "海", "👩‍👧 Mum's", "a]]>b")
        val out = tagged(jpeg(), *tags.toTypedArray())
        assertEquals(tags, tagsOf(out))
        assertThere(out, "Tom &amp; \"Jerry\" &lt;3", "海".encodeToByteArray().asLatin())
        val given = list("dc:subject", "&#233;t&#xE9;", "<![CDATA[R&B]]>", "a<!-- no -->b", "&#x1F600;", "&unknown;")
        assertEquals(listOf("été", "R&B", "ab", "😀", "&unknown;"), tagsOf(jpeg(xmpSegment(xmp(elements = given)))))
    }

    @Test
    fun aPacketWithTwoBytesPerLetterStaysOne() {
        for (little in listOf(false, true)) {
            val text = xmp(elements = list("dc:subject", "Mum"), padding = 50).decodeToString()
            val packet = ByteArray(text.length * 2)
            text.forEachIndexed { i, letter -> packet.put16(i * 2, letter.code, little) }
            val photo = jpeg(xmpSegment(packet))
            assertEquals(listOf("Mum"), tagsOf(photo))
            assertEquals(listOf("Mum", "海"), tagsOf(tagged(photo, "海")))
        }
    }

    /** Forms the format allows, or that programs write all the same. */
    @Test
    fun tagsWrittenInOtherFormsAreMergedIntoOneList() {
        val forms = mapOf(
            xmp("""dc:subject="R&amp;B"""") to listOf("R&B"),
            xmp(elements = "<dc:subject>Mum</dc:subject>") to listOf("Mum"),
            xmp(elements = "<dc:subject/>") to emptyList(),
            xmp(elements = "<dc:subject><rdf:Bag/></dc:subject>") to emptyList(),
            xmp(elements = list("dc:subject", "Mum", container = "Seq")) to listOf("Mum"),
            xmp(elements = list("dc:subject", "Mum", "mum") + list("dc:subject", "Dad")) to listOf("Mum", "Dad"),
            xmp(
                elements = """<dc:subject><rdf:Bag><rdf:li rdf:parseType="Resource"><rdf:value>Mum</rdf:value>""" +
                    """</rdf:li></rdf:Bag></dc:subject>""",
            ) to listOf("Mum"),
        )
        for ((packet, tags) in forms) {
            val photo = jpeg(xmpSegment(packet))
            assertEquals(tags, tagsOf(photo))
            assertEquals(tags + "Beach", tagsOf(tagged(photo, "Beach")))
            if (tags.isNotEmpty()) assertEquals(tags.drop(1), tagsOf(without(photo, tags[0])))
        }
    }

    /** Some writers end the text with a zero and leave out the packet's end mark. */
    @Test
    fun zerosBehindAPacketStayBehindIt() {
        val packet = xmp(elements = list("dc:subject", "Mum", "Dad")).asLatin().substringBefore("<?xpacket end")
        val photo = jpeg(xmpSegment((packet + "  \u0000\u0000").ascii()))
        assertEquals(listOf("Dad"), tagsOf(without(photo, "Mum")))
        assertEquals(listOf("Mum", "Dad", "Beach"), tagsOf(tagged(photo, "Beach")))
        assertGone(cleaned(photo, CleanChoice(setOf(MetadataKind.PEOPLE), hiddenVideo = false)), "Mum", "Dad")
    }

    @Test
    fun aPacketWithItsOwnNamesForTheStandardOnes() {
        val packet = """<r:RDF xmlns:r="http://www.w3.org/1999/02/22-rdf-syntax-ns#"><r:Description """ +
            """r:about='uuid:"1"' xmlns:s="http://purl.org/dc/elements/1.1/" xmlns:dc="urn:other">""" +
            "<dc:subject>$NOTE</dc:subject>"
        val end = "</r:Description></r:RDF>"
        val none = jpeg(xmpSegment((packet + end).ascii()))
        val out = tagged(none, "Beach")
        assertEquals(listOf("Beach"), tagsOf(out))
        assertThere(out, """rdf:about="uuid:&quot;1&quot;"""", NOTE)
        val own = "<s:subject><r:Bag><r:li>Mum</r:li></r:Bag></s:subject>"
        val grown = tagged(jpeg(xmpSegment((packet + own + end).ascii())), "Beach")
        assertThere(grown, "<r:li>Mum</r:li><r:li>Beach</r:li>")
    }

    @Test
    fun aFullPhotoIsLeftAlone() {
        val room = 0xFFFF - 2 - "http://ns.adobe.com/xap/1.0/\u0000".length
        val packet = xmp("""xmp:Label="${"x".repeat(room - xmp("""xmp:Label=""""").size)}"""")
        assertEquals(NotTaggable.NO_ROOM, refusal(jpeg(xmpSegment(packet)), "Beach"))
        assertEquals(NotTaggable.NO_ROOM, refusal(jpeg(), "x".repeat(70_000)))
    }

    @Test
    fun aPngGetsAndChangesItsTags() {
        val first = tagged(png(chunk("eXIf", ExifBuilder().build()), tail = NOTE.ascii()), "Beach")
        assertEquals(listOf("Beach"), tagsOf(first))
        assertTrue(first.hasText(PngStart.size + 4, "iTXtXML:com.adobe.xmp"))
        val second = tagged(fullPng(), "Mum")
        assertEquals(listOf("Mum"), tagsOf(second))
        assertThere(second, PLACE, DAY, "Author")
        assertEquals(emptyList(), tagsOf(without(second, "Mum")))
        // Apple's own kind begins with another chunk, which has to stay the first.
        val start = PngStart.copyOf(8) + chunk("CgBI", ByteArray(4)) + PngStart.drop(8)
        val apple = start + PngPicture + chunk("IEND", ByteArray(0))
        assertEquals(listOf("Beach"), tagsOf(tagged(apple, "Beach")))
        assertTrue(tagged(apple, "Beach").hasText(8 + 16 + 25 + 4, "iTXt"))
    }

    @Test
    fun aPngWhoseXmpIsPackedIsLeftAlone() {
        val packed = chunk("iTXt", "XML:com.adobe.xmp\u0000\u0001\u0000\u0000\u0000x".ascii())
        assertEquals(NotTaggable.DAMAGED, refusal(png(packed), "Beach"))
    }

    @Test
    fun aWebpGetsAndChangesItsTags() {
        val out = tagged(fullWebp(), "Mum")
        assertEquals(listOf("Mum"), tagsOf(out))
        assertEquals(out.size - 8L, out.u32(4, little = true))
        assertThere(out, PLACE, NOTE)
        val noXmp = webp(webpChunk("VP8X", bytes(0x10, 0, 0, 0, 9, 0, 0, 9, 0, 0)), webpChunk("VP8 ", scan(8, 301)))
        // Some programs leave out the last byte, which makes the size even.
        for (photo in listOf(noXmp, noXmp.copyOf(noXmp.size - 1).apply { put32(4, size - 8L, little = true) })) {
            val first = tagged(photo, "Beach")
            assertEquals(listOf("Beach"), tagsOf(first))
            assertEquals(0x14, first.u8(20))
            assertEquals(first.size - 8L, first.u32(4, little = true))
        }
    }

    /** A plain WebP has no place to say that it holds XMP: it gets the longer head, with its size in it. */
    @Test
    fun aPlainWebpGetsTheHeadThatSaysWhatItHolds() {
        val lossy = webpChunk("VP8 ", bytes(0x10, 0, 0, 0x9D, 0x01, 0x2A, 0x80, 0x42, 0xE0, 0x01) + scan(1, 31))
        assertEquals("VP8X", tagged(webp(lossy), "Beach").asLatin(12, 16))
        assertContentEquals(bytes(4, 0, 0, 0, 0x7F, 2, 0, 0xDF, 1, 0), tagged(webp(lossy), "Beach").copyOfRange(20, 30))
        val bits = (640 - 1) or (480 - 1 shl 14) or (1 shl 28)
        val lossless = webpChunk("VP8L", bytes(0x2F) + be32(bits.toLong(), little = true) + scan(2, 30))
        val out = tagged(webp(lossless), "Beach")
        assertContentEquals(bytes(0x14, 0, 0, 0, 0x7F, 2, 0, 0xDF, 1, 0), out.copyOfRange(20, 30))
        assertEquals(listOf("Beach"), tagsOf(out))
        assertEquals(NotTaggable.DAMAGED, refusal(webp(webpChunk("VP8 ", ByteArray(20))), "Beach"))
    }

    @Test
    fun whatCannotHoldTagsIsRefused() {
        for (file in listOf(fullHeic(), video(), "GIF89a.......".ascii(), ByteArray(0))) {
            assertEquals(NotTaggable.NOT_SUPPORTED, refusal(file, "Beach"))
            assertEquals(NotTaggable.NOT_SUPPORTED, TagEditor.look(ArrayBytes(file)).problem)
        }
        val broken = xmpSegment("<x:xmpmeta><rdf:RDF>".ascii())
        assertEquals(NotTaggable.DAMAGED, refusal(jpeg(broken), "Beach"))
        assertEquals(NotTaggable.DAMAGED, TagEditor.look(ArrayBytes(jpeg(broken))).problem)
        assertEquals(NotTaggable.DAMAGED, refusal(jpeg(exifSegment()).copyOf(300), "Beach"))
    }

    /** A cleaned photo can be tagged, and "People, captions and tags" takes the tags out again. */
    @Test
    fun cleaningTakesTagsOut() {
        val out = tagged(cleaned(fullWebp(), Everything), PERSON)
        assertEquals(setOf(MetadataKind.PEOPLE), lookAt(out).kinds)
        for (photo in listOf(out, tagged(jpeg(exifSegment(), padded), PERSON), tagged(png(), PERSON))) {
            assertGone(cleaned(photo, CleanChoice(setOf(MetadataKind.PEOPLE), hiddenVideo = false)), PERSON)
        }
    }

    @Test
    fun whatAUserTypes() {
        assertEquals(listOf("Trip", "New York", "Mum"), tagsIn(" Trip,New \t York ;;\nMum, trip"))
        assertEquals(listOf("a b"), tagsIn("a\u0000\uFFFEb"))
        assertEquals(listOf("\uFFFD"), tagsIn("\uD83D").map { if (it == "?") "\uFFFD" else it })
        assertEquals(emptyList(), tagsIn(" , \n"))
    }

    /** What a screen shows of an edit before it is made. */
    @Test
    fun whatAnEditMeansForOnePhoto() {
        val edit = TagEdit(listOf("Trip, beach", "trip"), setOf("MUM", "Dad"))
        val change = checkNotNull(edit.changeOf(listOf("Mum", "Beach", "Family")))
        assertEquals(listOf("Trip"), change.added)
        assertEquals(listOf("Mum"), change.removed)
        assertEquals(listOf("Beach", "Family", "Trip"), change.all)
        assertEquals(null, edit.changeOf(listOf("Trip", "Beach")))
    }

    /** Many edits after another, compared with a plain list. */
    @Test
    fun manyEditsGiveTheSameAsAList() {
        val random = Random(20270102)
        val words = listOf("Mum", "Dad", "Places", "Paris", "A&B", "海", "Größe", "x".repeat(90), "Beach")
        val lists = list("dc:subject", "Mum", "Paris") +
            list("digiKam:TagsList", "Mum", "Places/Paris", container = "Seq")
        val starts = listOf(
            jpeg(exifSegment(), ColorProfile),
            jpeg(xmpSegment(xmp(OTHER_LISTS, lists, 300)), segment(0xED, photoshop(0x0404 to iptcValue(2, 25, "Dad")))),
            fullPng(),
            fullWebp(),
        )
        repeat(EDIT_RUNS) { run ->
            var photo = starts[run % starts.size]
            var model = tagsOf(photo)
            repeat(EDITS) {
                val add = words.filter { random.nextInt(4) == 0 }
                val remove = words.filter { random.nextInt(4) == 0 }.toSet()
                photo = tagged(photo, *add.toTypedArray(), remove = remove)
                val staying = model.filter { it !in remove }
                model = staying + add.filter { it !in staying }
                // A tag removed and added again in one edit stays where it was.
                assertEquals(model.toSet(), tagsOf(photo).toSet(), "run $run")
                model = tagsOf(photo)
            }
        }
    }

    /** Files damaged at random: always an answer, never a crash; where a tag is written, all that must hold does. */
    @Test
    fun randomDamageNeverCrashesNorHarmsAPhoto() {
        val pictures = pictureList(true, 5000, listOf(400 to 3000))
        val samples = listOf(
            jpeg(
                Jfif,
                exifSegment(),
                xmpSegment(xmp(OTHER_LISTS, list("dc:subject", "Mum", "Dad"), 40)),
                pictures,
                segment(0xED, photoshop(0x0404 to iptcValue(2, 25, "Mum") + iptcValue(2, 80, PERSON))),
                tail = video(),
            ),
            jpeg(pictures, tail = jpeg(seed = 2)),
            fullPng(),
            fullWebp(),
            webp(webpChunk("VP8L", bytes(0x2F, 1, 2, 3, 4) + scan(2, 30))),
        )
        val random = Random(20270102)
        var written = 0
        repeat(DAMAGED_FILES) {
            val photo = samples[it % samples.size].copyOf()
            repeat(random.nextInt(1, 6)) { photo[random.nextInt(photo.size)] = random.nextInt(256).toByte() }
            val file = if (random.nextInt(4) == 0) photo.copyOf(random.nextInt(photo.size)) else photo
            TagEditor.look(ArrayBytes(file))
            val edit = TagEdit(if (random.nextInt(4) == 0) emptyList() else listOf("Beach"), setOf("mum"))
            val result = TagEditor.edit(ArrayBytes(file), edit)
            if (result is TagResult.Edited && result.changes) {
                checked(file, result, "file $it")
                written++
            }
        }
        assertTrue(written > DAMAGED_FILES / 4, "$written written")
    }

    private companion object {
        const val DAMAGED_FILES = 20_000
        const val EDIT_RUNS = 200
        const val EDITS = 8
    }
}

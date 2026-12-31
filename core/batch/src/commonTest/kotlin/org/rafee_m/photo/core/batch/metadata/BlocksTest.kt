package org.rafee_m.photo.core.batch.metadata

import org.rafee_m.photo.core.batch.metadata.MetadataKind.DATE
import org.rafee_m.photo.core.batch.metadata.MetadataKind.LOCATION
import org.rafee_m.photo.core.batch.metadata.MetadataKind.OTHER
import org.rafee_m.photo.core.batch.metadata.MetadataKind.PEOPLE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The blocks inside photos: EXIF, XMP and IPTC. */
class BlocksTest {
    private val none = KeptParts(video = false, hdr = false)

    private fun kindsOf(packet: ByteArray) =
        Finder().also { checkNotNull(XmpPacket.of(packet)).find(it) }.result().kinds

    @Test
    fun anExifBlockKeepsItsSizeAndItsPlacesInBothByteOrders() {
        for (little in listOf(false, true)) {
            val block = ExifBuilder(little).build()
            val out = assertNotNull(assertNotNull(ExifBlock.of(block)).without(setOf(LOCATION)))
            assertEquals(block.size, out.size)
            assertEquals(block.asLatin().indexOf(PERSON), out.asLatin().indexOf(PERSON))
            assertEquals(6, assertNotNull(ExifBlock.of(out)).orientation)
            assertThere(out, "thumb")
            assertGone(out, PLACE, NOTE)
        }
    }

    /** Bytes no value points to can hold what an earlier program "removed". */
    @Test
    fun whatLiesBetweenTheValuesDoesNotSurvive() {
        val block = ExifBuilder().build() + "left behind".ascii()
        assertGone(assertNotNull(assertNotNull(ExifBlock.of(block)).without(setOf(LOCATION))), "left behind")
    }

    @Test
    fun tablesThatPointToThemselvesEnd() {
        val block = ExifBuilder().build()
        for (at in 0 until block.size - 4 step 2) {
            val loop = block.copyOf().apply { put32(at, 8) }
            ExifBlock.of(loop)?.apply {
                find(Finder())
                without(setOf(DATE))
                isAdobeRgb
            }
        }
    }

    @Test
    fun spacesAreNoComment() {
        val blank = ExifBuilder().apply {
            main = listOf(text(0x010E, "        "))
            exif = listOf(raw(ExifTag.USER_COMMENT, "ASCII\u0000\u0000\u0000      ".ascii()))
        }
        val finder = Finder().also { assertNotNull(ExifBlock.of(blank.build())).find(it) }
        assertFalse(PEOPLE in finder.result().kinds)
    }

    @Test
    fun anXmpPacketKeepsItsSizeAndItsEnd() {
        val packet = fullXmp()
        assertEquals(MetadataKind.entries.toSet(), kindsOf(packet))
        val out = assertNotNull(assertNotNull(XmpPacket.of(packet)).without(setOf(LOCATION), none))
        assertEquals(packet.size, out.size)
        assertTrue(out.asLatin().endsWith("""<?xpacket end="w"?>"""))
        assertGone(out, PLACE)
        assertThere(out, PERSON, DAY, PROGRAM)
        assertEquals(MetadataKind.entries.toSet() - LOCATION, kindsOf(out))
    }

    /** Rare, but ExifTool's own sample is one: its city was not found, and stayed. */
    @Test
    fun aPacketInTwoBytesPerLetterIsReadToo() {
        for (little in listOf(false, true)) {
            val text = fullXmp().asLatin()
            val packet =
                ByteArray(text.length * 2).apply { text.forEachIndexed { i, c -> put16(i * 2, c.code, little) } }
            assertEquals(MetadataKind.entries.toSet(), kindsOf(packet))
            val out = assertNotNull(assertNotNull(XmpPacket.of(packet)).without(setOf(LOCATION), none))
            assertEquals(packet.size, out.size)
            val left = ByteArray(text.length) { out.u16(it * 2, little).toByte() }
            assertGone(left, PLACE)
            assertThere(left, PERSON, DAY)
        }
    }

    /** The steps of an editing history have dates of their own, inside a property that stays. */
    @Test
    fun datesInsideAHistoryGoWithTheDates() {
        val out = assertNotNull(assertNotNull(XmpPacket.of(fullXmp())).without(setOf(DATE), none))
        assertGone(out, DAY)
        assertThere(out, "stEvt:action")
    }

    @Test
    fun placesAreKnownByNameWhoeverWroteThem() {
        val packet =
            xmp(
                """xmlns:d="http://www.dji.com/drone-dji/1.0/" d:GpsLatitude="59.91" d:AbsoluteAltitude="40""""
            )
        assertEquals(setOf(LOCATION), kindsOf(packet))
        assertEquals(setOf(OTHER), kindsOf(xmp("""xmlns:my="http://example.org/" my:Mood="fine"""")))
        assertEquals(
            emptySet(),
            kindsOf(xmp(elements = "<dc:title><rdf:Alt><rdf:li xml:lang=\"x-default\"/></rdf:Alt></dc:title>")),
        )
    }

    @Test
    fun textThatIsNoXmpIsNotRead() {
        for (
        text in
        listOf("", "<a>", "<a></b>", "<a b></a>", "<a/><b/>", "<!DOCTYPE x><a/>", "<a/>", "\u0000<\u0000a")
        ) {
            assertNull(XmpPacket.of(text.ascii()), text)
        }
    }

    @Test
    fun iptcValuesGoOneByOneAndPhotoshopsNotesWithThem() {
        val segment = fullIptc()
        val iptc = assertNotNull(IptcSegment.of(segment))
        assertEquals(setOf(LOCATION, DATE, PEOPLE, OTHER), Finder().also(iptc::find).result().kinds)
        val out = assertNotNull(iptc.without(setOf(LOCATION)))
        assertEquals(segment.size, out.size)
        assertGone(out, PLACE, "digest")
        assertThere(out, PERSON, "20250220", "\u001B%G")
        assertEquals(setOf(DATE, PEOPLE), Finder().also { assertNotNull(IptcSegment.of(out)).find(it) }.result().kinds)
        assertNull(iptc.without(setOf(LOCATION, DATE, PEOPLE)))
        assertNull(IptcSegment.of(segment.copyOf(segment.size - 8)))
    }
}

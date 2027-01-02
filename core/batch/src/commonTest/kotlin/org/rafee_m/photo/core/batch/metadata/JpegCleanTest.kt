package org.rafee_m.photo.core.batch.metadata

import org.rafee_m.photo.core.batch.metadata.MetadataKind.CAMERA
import org.rafee_m.photo.core.batch.metadata.MetadataKind.DATE
import org.rafee_m.photo.core.batch.metadata.MetadataKind.LOCATION
import org.rafee_m.photo.core.batch.metadata.MetadataKind.OTHER
import org.rafee_m.photo.core.batch.metadata.MetadataKind.PEOPLE
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JpegCleanTest {
    private val full = jpeg(
        Jfif, exifSegment(), xmpSegment(), segment(0xE1, "http://ns.adobe.com/xmp/extension/\u0000$PLACE".ascii()),
        ColorProfile, segment(0xEB, "JP\u0000\u0001 c2pa $PERSON".ascii()), segment(0xED, fullIptc()), AdobeColors,
        segment(0xFE, PERSON.ascii()), segment(0xE5, NOTE.ascii()),
    )

    private fun exifOf(photo: ByteArray): ExifBlock? =
        photo.asLatin().indexOf("Exif\u0000\u0000").let {
            if (it < 0) null else ExifBlock.of(photo.copyOfRange(it + 6, photo.size))
        }

    @Test
    fun everythingGoesButRotationAndColours() {
        assertEquals(MetadataKind.entries.toSet(), lookAt(full).kinds)
        val out = cleaned(full, Everything)
        assertGone(out, *AllSecrets, "Photoshop", "xmpmeta", "c2pa")
        assertContentEquals(
            jpeg(Jfif, exifSegment(checkNotNull(ExifBlock.onlyNeeded(6, false))), ColorProfile, AdobeColors),
            out,
        )
        assertEquals(6, exifOf(out)?.orientation)
    }

    /** Windows' list of tags: with the "/" at the end of its namespace, and as ExifTool writes it, without. */
    @Test
    fun tagsInWindowsListArePeoplesWords() {
        for (end in listOf("/", "")) {
            val list = """<M:LastKeywordXMP xmlns:M="http://ns.microsoft.com/photo/1.0$end"><rdf:Bag>""" +
                """<rdf:li>$PERSON</rdf:li></rdf:Bag></M:LastKeywordXMP>"""
            val photo = jpeg(xmpSegment(xmp(elements = list)))
            assertEquals(setOf(PEOPLE), lookAt(photo).kinds - OTHER)
            assertGone(cleaned(photo, CleanChoice(setOf(PEOPLE), hiddenVideo = false)), PERSON)
        }
    }

    @Test
    fun aPhotoThatIsNotTurnedNeedsNoExifAtAll() {
        val upright = ExifBuilder().apply { main = listOf(short(ExifTag.ORIENTATION, 1), text(0x010F, CAMERA_MODEL)) }
        assertContentEquals(jpeg(), cleaned(jpeg(exifSegment(upright.build())), Everything))
    }

    /** Cameras set to Adobe RGB add no colour profile: without the note the colours look dull. */
    @Test
    fun adobeRgbStaysKnown() {
        val exif = ExifBuilder(little = true).apply {
            exif = listOf(short(ExifTag.COLOR_SPACE, 0xFFFF))
            interop = listOf(text(0x0001, "R03"))
        }
        val out = cleaned(jpeg(exifSegment(exif.build())), Everything)
        assertEquals(true, exifOf(out)?.isAdobeRgb)
        assertEquals(6, exifOf(out)?.orientation)
        assertEquals(false, exifOf(cleaned(full, Everything))?.isAdobeRgb)
    }

    @Test
    fun locationOnlyLeavesTheRestWhereItWas() {
        val out = cleaned(full, LocationOnly)
        assertGone(out, PLACE, NOTE, "c2pa")
        assertThere(out, DAY, CAMERA_MODEL, PERSON, PROGRAM, "thumb")
        assertFalse(LOCATION in lookAt(out).kinds)
        assertEquals(setOf(DATE, CAMERA, PEOPLE, OTHER), lookAt(out).kinds)
        assertEquals(6, exifOf(out)?.orientation)
    }

    @Test
    fun eachKindGoesAlone() {
        val secrets = mapOf(LOCATION to PLACE, DATE to DAY, CAMERA to CAMERA_MODEL, PEOPLE to PERSON, OTHER to PROGRAM)
        for ((kind, secret) in secrets) {
            val out = cleaned(full, CleanChoice(setOf(kind), hiddenVideo = false))
            assertGone(out, secret)
            assertThere(out, *(secrets.values - secret).toTypedArray())
            assertEquals(MetadataKind.entries.toSet() - kind, lookAt(out).kinds, "without $kind")
        }
    }

    @Test
    fun aPhotoWithoutAPlaceIsNotTouchedByLocationOnly() {
        val exif = ExifBuilder().apply { gps = emptyList() }.build()
        val photo = jpeg(exifSegment(exif))
        val result = MetadataCleaner.clean(ArrayBytes(photo), LocationOnly) as CleanResult.Cleaned
        assertFalse(result.changes)
        // Some phones write only the version of the block, and the time, when they have no position.
        val version = ExifBuilder().apply { gps = listOf(raw(0, bytes(2, 3, 0, 0)), text(0x1D, "2025:02:20")) }.build()
        assertFalse(LOCATION in lookAt(jpeg(exifSegment(version))).kinds)
    }

    @Test
    fun metadataBetweenTheScansOfAProgressivePhotoGoesToo() {
        val photo = jpeg(exifSegment(), between = segment(0xFE, PERSON.ascii()))
        val out = cleaned(photo, Everything)
        assertGone(out, *AllSecrets)
        assertThere(out, pictureOf(1, between = ByteArray(0)).asLatin())
    }

    private val hdrMapXmp = xmpSegment(xmp("""hdrgm:Version="1.0" hdrgm:GainMapMax="2.5""""))

    private fun hdrPhoto(video: ByteArray? = null): Pair<ByteArray, ByteArray> {
        val map = jpeg(exifSegment(), hdrMapXmp, seed = 7)
        val videoItem =
            if (video == null) {
                ""
            } else {
                """<rdf:li><Container:Item Item:Semantic="MotionPhoto" Item:Length="${video.size}"/></rdf:li>"""
            }
        val list =
            xmp(
                """hdrgm:Version="1.0" xmp:CreatorTool="$PROGRAM" exif:GPSLatitude="$PLACE" """ +
                    if (video == null) "" else """GCamera:MotionPhoto="1"""",
                """<Container:Directory><rdf:Seq><rdf:li><Container:Item Item:Semantic="Primary"/></rdf:li>""" +
                    """<rdf:li><Container:Item Item:Semantic="GainMap" Item:Length="${map.size}"/></rdf:li>""" +
                    """$videoItem</rdf:Seq></Container:Directory>""",
            )
        val images = segment(0xE2, "MPF\u0000".ascii() + ByteArray(40) { 9 })
        return jpeg(exifSegment(), xmpSegment(list), images, tail = map + (video ?: ByteArray(0))) to map
    }

    /** Programs find the map by its place in the file, so it must not move. */
    @Test
    fun anHdrMapStaysInItsPlaceAndIsCleanedToo() {
        val (photo, map) = hdrPhoto()
        for (choice in listOf(LocationOnly, Everything)) {
            val out = cleaned(photo, choice)
            assertEquals(photo.size, out.size)
            val at = photo.size - map.size
            assertContentEquals(
                photo.copyOfRange(at, at + 4),
                out.copyOfRange(at, at + 4),
                "the map begins where it did",
            )
            assertGone(out, PLACE, NOTE)
            assertThere(out, "MPF", "GainMapMax", "\"GainMap\"")
        }
        assertGone(cleaned(photo, Everything), *AllSecrets)
    }

    @Test
    fun theHiddenVideoGoesAndTheHdrMapStays() {
        val (photo, map) = hdrPhoto(video())
        assertTrue(lookAt(photo).hiddenVideo)
        val out = cleaned(photo, Everything)
        assertGone(out, *AllSecrets, "pictures of the video", "MotionPhoto")
        assertEquals(photo.size - video().size, out.size)
        assertThere(out, "\"GainMap\"", map.takeLast(200).toByteArray().asLatin())
        assertFalse(lookAt(out).hiddenVideo)
    }

    @Test
    fun aHiddenVideoThatStaysLosesItsPlace() {
        val old = xmp("""GCamera:MicroVideo="1" GCamera:MicroVideoOffset="${video().size}" exif:GPSLatitude="$PLACE"""")
        val photo = jpeg(xmpSegment(old), tail = video())
        assertTrue(lookAt(photo).hiddenVideo)
        val out = cleaned(photo, LocationOnly)
        assertEquals(photo.size, out.size)
        assertGone(out, PLACE, NOTE, CAMERA_MODEL)
        assertThere(out, "pictures of the video", "MicroVideoOffset")
        assertTrue(lookAt(out).hiddenVideo)
        assertFalse(be32(3_800_000_000).asLatin() in cleaned(photo, CleanChoice(setOf(DATE, LOCATION), false)))
        assertFalse(lookAt(jpeg(xmpSegment(old))).hiddenVideo, "a program cut the video off and left the note")
    }

    @Test
    fun samsungsTrailerKeepsTheVideoOnly() {
        val trailer = samsungTrailer(
            Triple(0x0A01, "Image_UTC_Data", "1740060903000".ascii()),
            Triple(0x0AA1, "MCC_Data", "242".ascii()),
            Triple(0x0A30, "MotionPhoto_Data", video()),
        )
        val photo = jpeg(exifSegment(), tail = trailer)
        assertTrue(lookAt(photo).hiddenVideo)

        val out = cleaned(photo, LocationOnly)
        assertEquals(photo.size, out.size)
        assertGone(out, PLACE, "1740060903000", "Data242")
        assertThere(out, "pictures of the video", "SEFT")
        assertTrue(lookAt(out).hiddenVideo)

        val without = cleaned(photo, Everything)
        assertGone(without, *AllSecrets, "SEFT", "video")
        assertContentEquals(jpeg(exifSegment(checkNotNull(ExifBlock.onlyNeeded(6, false)))), without)
    }

    @Test
    fun whatIsUnknownBehindThePictureGoes() {
        val preview = jpeg(exifSegment(), seed = 5)
        val photo = jpeg(exifSegment(), tail = preview + ByteArray(10) + NOTE.ascii())
        assertGone(cleaned(photo, Everything), *AllSecrets)
        assertEquals(cleaned(jpeg(exifSegment()), Everything).size, cleaned(photo, Everything).size)
        val out = cleaned(photo, LocationOnly)
        assertGone(out, PLACE, NOTE)
        assertThere(out, scan(5).asLatin())
    }

    @Test
    fun anExifBlockThatCannotBeReadGoesWhole() {
        val photo = jpeg(exifSegment("XX nonsense $PLACE".ascii()), segment(0xFE, PERSON.ascii()))
        assertGone(cleaned(photo, CleanChoice(setOf(PEOPLE), false)), PLACE, PERSON)
    }

    @Test
    fun aPhotoCutOffInItsPictureIsCleanedAndOneWithoutPictureIsNot() {
        val whole = jpeg(exifSegment())
        val cut = whole.copyOf(whole.size - 100)
        assertGone(cleaned(cut, Everything), *AllSecrets)
        val head = whole.copyOf(300)
        assertEquals(CleanResult.Refused(NotCleanable.DAMAGED), MetadataCleaner.clean(ArrayBytes(head), Everything))
        assertEquals(NotCleanable.DAMAGED, MetadataCleaner.look(ArrayBytes(head)).problem)
    }

    @Test
    fun otherFilesAreNotSupported() {
        for (file in listOf("GIF89a........".ascii(), video(), "text".ascii(), ByteArray(0), "II*\u0000 raw".ascii())) {
            assertEquals(
                CleanResult.Refused(NotCleanable.NOT_SUPPORTED),
                MetadataCleaner.clean(ArrayBytes(file), Everything),
            )
        }
    }

    @Test
    fun aPreviewInTheOldHeadGoesWithOtherData() {
        val head = segment(0xE0, "JFIF\u0000".ascii() + bytes(1, 2, 0, 0, 1, 0, 1, 2, 1) + bytes(1, 2, 3, 4, 5, 6))
        assertEquals(setOf(OTHER), lookAt(jpeg(head)).kinds)
        assertContentEquals(jpeg(Jfif), cleaned(jpeg(head), Everything))
        assertNull(exifOf(cleaned(jpeg(head), Everything)))
    }
}

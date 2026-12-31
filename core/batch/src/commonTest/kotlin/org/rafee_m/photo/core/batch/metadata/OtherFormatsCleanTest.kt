package org.rafee_m.photo.core.batch.metadata

import org.rafee_m.photo.core.batch.metadata.MetadataKind.DATE
import org.rafee_m.photo.core.batch.metadata.MetadataKind.LOCATION
import org.rafee_m.photo.core.batch.metadata.MetadataKind.PEOPLE
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal fun chunk(type: String, content: ByteArray): ByteArray {
    val body = type.ascii() + content
    return be32(content.size.toLong()) + body + be32(PngFormat.checksum(body, 0, body.size))
}

internal val PngStart = "\u0089PNG\r\n\u001A\n".ascii() + chunk("IHDR", ByteArray(13) { 1 })
internal val PngPicture = chunk("IDAT", scan(3)) + chunk("IDAT", scan(4))

internal fun png(vararg head: ByteArray, tail: ByteArray = ByteArray(0)): ByteArray =
    PngStart + head.toList().join() + PngPicture + chunk("IEND", ByteArray(0)) + tail

internal fun fullPng() =
    png(
        chunk("iCCP", "p3\u0000\u0000profile".ascii()),
        chunk("eXIf", ExifBuilder().build()),
        chunk("iTXt", "XML:com.adobe.xmp\u0000\u0000\u0000\u0000\u0000".ascii() + fullXmp()),
        chunk("tEXt", "Author\u0000$PERSON".ascii()),
        chunk("tEXt", "Creation Time\u0000$DAY".ascii()),
        chunk("tEXt", "parameters\u0000$PROGRAM".ascii()),
        chunk("zTXt", "Comment\u0000\u0000x$NOTE".ascii()),
        chunk("tEXt", "Raw profile type exif\u0000$NOTE".ascii()),
        chunk("tIME", ByteArray(7) { 5 }),
        chunk("caBX", NOTE.ascii()),
        tail = NOTE.ascii(),
    )

internal fun webpChunk(type: String, content: ByteArray) =
    type.ascii() + be32(content.size.toLong(), little = true) + content + ByteArray(content.size % 2)

internal fun webp(vararg chunks: ByteArray): ByteArray = chunks.toList().join().let {
    "RIFF".ascii() + be32(it.size + 4L, little = true) + "WEBP".ascii() + it
}

internal fun fullWebp(prefix: String = "") = webp(
    webpChunk("VP8X", bytes(0x20 or 0x08 or 0x04, 0, 0, 0, 9, 0, 0, 9, 0, 0)),
    webpChunk("ICCP", "profile".ascii()),
    webpChunk("VP8 ", scan(8, 301)),
    webpChunk("EXIF", prefix.ascii() + ExifBuilder(little = true).build()),
    webpChunk("XMP ", fullXmp()),
    webpChunk("C2PA", NOTE.ascii()),
)

/** An item: its type, how it is described, its bytes, whether these lie in the tables, and which item it is about. */
internal class Item(
    val type: String,
    val content: ByteArray,
    val mime: String = "",
    val inTable: Boolean = false,
    val about: Int = 0,
)

/**
 * A HEIC file: the first of [items] is the picture. [version] of the table of places; [behind] comes after the
 * pictures.
 */
internal fun heic(
    items: List<Item>,
    version: Int = 1,
    behind: ByteArray = ByteArray(0),
    properties: ByteArray = ByteArray(0),
): ByteArray {
    val start = box("ftyp", "heic".ascii() + be32(0) + "mif1heic".ascii())
    val inline = items.filter { it.inTable }.map { it.content }.join()
    fun id(value: Int) = if (version == 2) be32(value.toLong()) else be16(value)
    val infos = items.mapIndexed { i, item ->
        val mime = if (item.type == "mime") item.mime.ascii() + bytes(0) else ByteArray(0)
        box(
            "infe",
            bytes(if (version == 2) 3 else 2, 0, 0, 0) + id(i + 1) + be16(0) + item.type.ascii() + bytes(0) + mime,
        )
    }
    val links = items.mapIndexedNotNull { i, item ->
        if (item.about == 0) null else box("cdsc", id(i + 1) + be16(1) + id(item.about))
    }
    fun meta(dataAt: Int): ByteArray {
        var inFile = dataAt
        var inTable = 0
        val places = items.mapIndexed { i, item ->
            val at = if (item.inTable) inTable else inFile
            if (item.inTable) inTable += item.content.size else inFile += item.content.size
            // Two extents for a longer item, as writers may do.
            val half = item.content.size / 2
            id(i + 1) +
                (if (version == 0) ByteArray(0) else be16(if (item.inTable) 1 else 0)) +
                be16(0) +
                be16(2) +
                be32(at.toLong()) +
                be32(half.toLong()) +
                be32(at + half.toLong()) +
                be32(item.content.size - half.toLong())
        }
        return box(
            "meta",
            be32(0),
            box("hdlr", ByteArray(8) + "pict".ascii() + ByteArray(13)),
            box("pitm", if (version == 2) bytes(1, 0, 0, 0) + be32(1) else be32(0) + be16(1)),
            box(
                "iinf",
                if (version == 2) bytes(1, 0, 0, 0) + be32(items.size.toLong()) else be32(0) + be16(items.size),
                infos.join(),
            ),
            box("iref", bytes(if (version == 2) 1 else 0, 0, 0, 0), links.join()),
            box("iprp", box("ipco", box("irot", bytes(1)), box("colr", "nclx".ascii()), properties)),
            box("iloc", bytes(version, 0, 0, 0, 0x44, 0), id(items.size), places.join()),
            box("idat", inline),
        )
    }
    val dataAt = start.size + meta(0).size + 8
    return start + meta(dataAt) + box("mdat", items.filterNot { it.inTable }.map { it.content }.join()) + behind
}

internal fun exifItem(turn: Int = 1) = ExifBuilder().run {
    main = main.map { if (it.tag == ExifTag.ORIENTATION) short(ExifTag.ORIENTATION, turn) else it }
    Item("Exif", be32(6) + "Exif\u0000\u0000".ascii() + build(), about = 1)
}

internal fun xmpItem(xmp: ByteArray = fullXmp(), inTable: Boolean = false) =
    Item("mime", xmp, "application/rdf+xml", inTable, about = 1)

internal val HeicPicture = Item("hvc1", scan(11))

internal fun fullHeic(version: Int = 1, behind: ByteArray = ByteArray(0), turn: Int = 1) =
    heic(
        listOf(
            HeicPicture,
            exifItem(turn),
            Item("hvc1", scan(12)),
            xmpItem(inTable = version > 0),
            Item("uri ", NOTE.ascii(), about = 1),
        ),
        version,
        box("uuid", "0123456789abcdef$NOTE".ascii()) + behind,
        box("udes", be32(0) + PERSON.ascii()),
    )

class OtherFormatsCleanTest {
    @Test
    fun everythingGoesFromAPngButColoursAndRotation() {
        assertEquals(MetadataKind.entries.toSet(), lookAt(fullPng()).kinds)
        val out = cleaned(fullPng(), Everything)
        assertContentEquals(
            png(
                chunk("iCCP", "p3\u0000\u0000profile".ascii()),
                chunk("eXIf", checkNotNull(ExifBlock.onlyNeeded(6, false))),
            ),
            out,
        )
    }

    @Test
    fun aPngKeepsWhatIsNotChosen() {
        val out = cleaned(fullPng(), LocationOnly)
        assertGone(out, PLACE, NOTE)
        assertThere(out, DAY, CAMERA_MODEL, PERSON, PROGRAM, "Author")
        val undated = cleaned(fullPng(), CleanChoice(setOf(DATE), false))
        assertGone(undated, DAY, "tIME")
        assertThere(undated, PLACE, PERSON)
    }

    @Test
    fun aDamagedPngIsRefused() {
        val cut = fullPng().let { it.copyOf(it.size - 40) }
        assertEquals(CleanResult.Refused(NotCleanable.DAMAGED), MetadataCleaner.clean(ArrayBytes(cut), Everything))
    }

    @Test
    fun everythingGoesFromAWebp() {
        for (prefix in listOf("", "Exif\u0000\u0000")) {
            assertEquals(MetadataKind.entries.toSet(), lookAt(fullWebp(prefix)).kinds)
            assertContentEquals(
                webp(
                    webpChunk("VP8X", bytes(0x20 or 0x08, 0, 0, 0, 9, 0, 0, 9, 0, 0)),
                    webpChunk("ICCP", "profile".ascii()),
                    webpChunk("VP8 ", scan(8, 301)),
                    webpChunk("EXIF", prefix.ascii() + checkNotNull(ExifBlock.onlyNeeded(6, false))),
                ),
                cleaned(fullWebp(prefix), Everything),
            )
        }
        val out = cleaned(fullWebp(), LocationOnly)
        assertGone(out, PLACE, NOTE)
        assertThere(out, DAY, PERSON, "XMP ")
    }

    @Test
    fun everythingGoesFromAHeicAndNothingMoves() {
        for (version in 0..2) {
            val photo = fullHeic(version)
            assertEquals(MetadataKind.entries.toSet(), lookAt(photo).kinds, "version $version")
            val out = cleaned(photo, Everything)
            assertGone(out, *AllSecrets, "Exif", "rdf")
            // The box behind the pictures is cut off; everything before it is where it was.
            assertEquals(photo.size - box("uuid", "0123456789abcdef$NOTE".ascii()).size, out.size)
            assertThere(out, "irot", "colr")
            for (seed in 11..12) assertEquals(
                photo.asLatin().indexOf(scan(seed).asLatin()),
                out.asLatin().indexOf(scan(seed).asLatin()),
            )
            val tables =
                HeifTables(
                    ArrayBytes(out).let { file -> file.readBox(file.boxes(0, file.size).first { it.type == "meta" }) }
                )
            assertEquals(listOf(1L, 3L), tables.items.map { it.id })
            assertEquals(setOf(1L, 3L), tables.places.keys)
        }
    }

    /** The picture's own properties turn it, but some programs look into the EXIF block all the same. */
    @Test
    fun aHeicKeepsTheTurnThatItsExifBlockNotes() {
        val out = cleaned(fullHeic(turn = 6), Everything)
        assertGone(out, *AllSecrets)
        val at = out.asLatin().lastIndexOf("Exif\u0000\u0000")
        assertEquals(6, ExifBlock.of(out.copyOfRange(at + 6, out.size))?.orientation)
    }

    @Test
    fun aHeicKeepsWhatIsNotChosen() {
        val out = cleaned(fullHeic(), LocationOnly)
        assertGone(out, PLACE, NOTE)
        assertThere(out, DAY, CAMERA_MODEL, PERSON, "Exif")
        assertFalse(LOCATION in lookAt(out).kinds)
        assertTrue(PEOPLE in lookAt(out).kinds)
    }

    @Test
    fun aHeicsHiddenVideo() {
        val behind =
            box("mpvd", video()) +
                box(
                    "sefd",
                    samsungTrailer(
                        Triple(0x0AA1, "MCC_Data", "242".ascii()),
                        Triple(0x0A30, "MotionPhoto_Data", "mpv2".ascii() + ByteArray(8)),
                    ),
                )
        val photo = fullHeic(behind = behind)
        assertTrue(lookAt(photo).hiddenVideo)
        val kept = cleaned(photo, LocationOnly)
        assertEquals(photo.size, kept.size)
        assertGone(kept, PLACE, NOTE, "Data242")
        assertThere(kept, "pictures of the video", "SEFT", "mpv2")
        assertGone(cleaned(photo, Everything), *AllSecrets, "mpvd", "sefd", "SEFT")
    }

    /** Metadata that claims to lie in the picture: overwriting it would destroy the picture. */
    @Test
    fun aHeicWhoseMetadataLiesInItsPictureIsRefused() {
        val photo = fullHeic(version = 0)
        val meta = ArrayBytes(photo).let { file -> file.boxes(0, file.size).first { it.type == "meta" } }
        val tables = HeifTables(photo.copyOfRange(meta.from.toInt(), meta.to.toInt()))
        val exifPlace = meta.from.toInt() + tables.places.getValue(2).entry.first + 6
        photo.put32(exifPlace, photo.u32(exifPlace) - 50)
        assertEquals(CleanResult.Refused(NotCleanable.DAMAGED), MetadataCleaner.clean(ArrayBytes(photo), Everything))
    }

    /**
     * Files damaged at random: always an answer, never a crash, and where a photo is cleaned at all the picture is the
     * same and nothing of what was to go can be found any more.
     */
    @Test
    fun randomDamageNeverCrashesNorGivesAHalfCleanedPhoto() {
        val trailer =
            samsungTrailer(Triple(0x0AA1, "MCC_Data", "242".ascii()), Triple(0x0A30, "MotionPhoto_Data", video()))
        val samples =
            listOf(
                jpeg(
                    Jfif,
                    exifSegment(),
                    xmpSegment(),
                    segment(0xED, fullIptc()),
                    tail = jpeg(exifSegment(), seed = 2) + trailer,
                ),
                jpeg(
                    exifSegment(ExifBuilder(little = true).build()),
                    between = segment(0xFE, PERSON.ascii()),
                    tail = video(),
                ),
                fullPng(),
                fullWebp(),
                fullHeic(0),
                fullHeic(1, box("mpvd", video())),
                fullHeic(2),
            )
        val random = Random(20261231)
        var clean = 0
        repeat(DAMAGED_FILES) {
            val photo = samples[it % samples.size].copyOf()
            repeat(random.nextInt(1, 6)) { photo[random.nextInt(photo.size)] = random.nextInt(256).toByte() }
            val file = if (random.nextInt(4) == 0) photo.copyOf(random.nextInt(photo.size)) else photo
            val choice = CleanChoice(MetadataKind.entries.filter { random.nextBoolean() }.toSet(), random.nextBoolean())
            MetadataCleaner.look(ArrayBytes(file))
            when (val result = MetadataCleaner.clean(ArrayBytes(file), choice)) {
                is CleanResult.Refused -> Unit
                is CleanResult.Cleaned -> {
                    val out = result.apply(file)
                    val again =
                        assertIs<CleanResult.Cleaned>(MetadataCleaner.clean(ArrayBytes(out), choice), "file $it")
                    assertFalse(again.found.has(choice), "file $it, $choice: ${again.found}")
                    assertContentEquals(result.pictureIn(file), again.pictureIn(out), "file $it")
                    clean++
                }
            }
        }
        assertTrue(clean > DAMAGED_FILES / 4, "$clean cleaned")
    }

    private companion object {
        const val DAMAGED_FILES = 20_000
    }
}

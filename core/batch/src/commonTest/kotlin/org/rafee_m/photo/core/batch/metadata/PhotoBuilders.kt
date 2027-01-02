package org.rafee_m.photo.core.batch.metadata

import kotlin.random.Random
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

// Photos put together byte by byte, with a word per secret, so a test can look for it in the cleaned file.

internal const val PLACE = "SECRETPLACE"
internal const val DAY = "2025:02:20 14:15:03"
internal const val CAMERA_MODEL = "SECRETCAMERA"
internal const val PERSON = "SECRETPERSON"
internal const val PROGRAM = "SECRETPROGRAM"
internal const val NOTE = "SECRETNOTE"
internal val LocationOnly = CleanChoice.LocationOnly
internal val Everything = CleanChoice.Everything

internal fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

internal fun String.ascii() = latinBytes()

internal fun be16(value: Int) = ByteArray(2).apply { put16(0, value) }

internal fun be32(value: Long, little: Boolean = false) = ByteArray(4).apply { put32(0, value, little) }

internal operator fun ByteArray.contains(text: String): Boolean = text in asLatin()

internal fun List<ByteArray>.join(): ByteArray = fold(ByteArray(0)) { all, part -> all + part }

/** One EXIF value; [bytes] as they are stored. */
internal class ExifValue(val tag: Int, val type: Int, val count: Int, val bytes: ByteArray)

internal fun text(tag: Int, value: String) = ExifValue(tag, 2, value.length + 1, "$value\u0000".ascii())

internal fun raw(tag: Int, value: ByteArray) = ExifValue(tag, 7, value.size, value)

/** An EXIF block with the tables cameras write. [orientation] null: not in it. */
internal class ExifBuilder(private val little: Boolean = false) {
    var main = listOf(
        text(0x010E, PERSON),
        text(0x010F, CAMERA_MODEL),
        short(ExifTag.ORIENTATION, 6),
        text(0x0131, PROGRAM),
        text(0x0132, DAY),
    )
    var exif = listOf(
        text(0x9003, DAY),
        raw(0x927C, NOTE.ascii()),
        short(ExifTag.COLOR_SPACE, 1),
        text(0xA431, CAMERA_MODEL),
    )
    var gps = listOf(text(0x0001, "N"), raw(0x0002, "$PLACE-latitude-24b".ascii()), text(0x001D, "2025:02:20"))
    var interop = listOf(text(0x0001, "R98"))
    var thumbnail: ByteArray? = bytes(0xFF, 0xD8, 0xFF, 0xD9) + "thumb".ascii()

    fun short(tag: Int, value: Int) = ExifValue(tag, 3, 1, ByteArray(2).apply { put16(0, value, little) })

    private fun long(tag: Int, value: Int) = ExifValue(tag, 4, 1, be32(value.toLong(), little))

    fun build(): ByteArray {
        val order = if (little) "II*\u0000" else "MM\u0000*"
        var out = order.ascii() + be32(8, little)

        // Tables from the innermost on would need no second pass; sizes are known, so places can be worked out ahead.
        fun size(table: List<ExifValue>) =
            6 + table.size * 12 + table.sumOf { if (it.bytes.size > 4) even(it.bytes.size) else 0 }
        val hasGps = gps.isNotEmpty()
        val mainPointers = 1 + if (hasGps) 1 else 0
        val exifAt = 8 + size(main) + mainPointers * 12
        val interopAt = exifAt + size(exif) + 12
        val gpsAt = interopAt + size(interop)
        val previewAt = gpsAt + if (hasGps) size(gps) else 0
        val preview = thumbnail
        val pointers =
            listOf(long(ExifTag.EXIF_IFD, exifAt)) + if (hasGps) listOf(long(ExifTag.GPS_IFD, gpsAt)) else emptyList()
        out += table(main + pointers, 8, if (preview != null) previewAt else 0)
        out += table(exif + long(ExifTag.INTEROP_IFD, interopAt), exifAt, 0)
        out += table(interop, interopAt, 0)
        if (hasGps) out += table(gps, gpsAt, 0)
        if (preview != null) {
            val at = previewAt + 6 + 3 * 12
            val entries =
                listOf(short(0x0103, 6), long(ExifTag.THUMBNAIL_AT, at), long(ExifTag.THUMBNAIL_SIZE, preview.size))
            out += table(entries, previewAt, 0) + preview
        }
        return out
    }

    private fun even(size: Int) = size + size % 2

    private fun table(values: List<ExifValue>, at: Int, next: Int): ByteArray {
        var dataAt = at + 6 + values.size * 12
        var head = ByteArray(2).apply { put16(0, values.size, little) }
        var data = ByteArray(0)
        for (value in values) {
            val entry = ByteArray(12)
            entry.put16(0, value.tag, little)
            entry.put16(2, value.type, little)
            entry.put32(4, value.count.toLong(), little)
            if (value.bytes.size > 4) {
                entry.put32(8, dataAt.toLong(), little)
                data += value.bytes.copyOf(even(value.bytes.size))
                dataAt += even(value.bytes.size)
            } else {
                value.bytes.copyInto(entry, 8)
            }
            head += entry
        }
        return head + be32(next.toLong(), little) + data
    }
}

private const val NAMESPACES =
    """xmlns:exif="http://ns.adobe.com/exif/1.0/" xmlns:tiff="http://ns.adobe.com/tiff/1.0/" """ +
        """xmlns:xmp="http://ns.adobe.com/xap/1.0/" xmlns:dc="http://purl.org/dc/elements/1.1/" """ +
        """xmlns:photoshop="http://ns.adobe.com/photoshop/1.0/" """ +
        """xmlns:hdrgm="http://ns.adobe.com/hdr-gain-map/1.0/" """ +
        """xmlns:GCamera="http://ns.google.com/photos/1.0/camera/" """ +
        """xmlns:Container="http://ns.google.com/photos/1.0/container/" """ +
        """xmlns:Item="http://ns.google.com/photos/1.0/container/item/" """ +
        """xmlns:Iptc4xmpExt="http://iptc.org/std/Iptc4xmpExt/2008-02-29/" """ +
        """xmlns:xmpMM="http://ns.adobe.com/xap/1.0/mm/" """ +
        """xmlns:stEvt="http://ns.adobe.com/xap/1.0/sType/ResourceEvent#""""

internal fun xmp(attributes: String = "", elements: String = "", padding: Int = 0): ByteArray =
    (
        """<?xpacket begin="" id="W5M0MpCehiHzreSzNTczkc9d"?>""" +
            """<x:xmpmeta xmlns:x="adobe:ns:meta/" x:xmptk="$PROGRAM core">""" +
            """<rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"><rdf:Description rdf:about="" """ +
            """$NAMESPACES $attributes>$elements</rdf:Description></rdf:RDF></x:xmpmeta>""" +
            " ".repeat(padding) +
            """<?xpacket end="w"?>"""
        )
        .ascii()

/** Every kind, as attributes and as elements. */
internal fun fullXmp() =
    xmp(
        attributes =
        """exif:GPSLatitude="$PLACE,1N" tiff:Model="$CAMERA_MODEL" """ +
            """xmp:CreateDate="$DAY" xmp:CreatorTool="$PROGRAM"""",
        elements =
        """<photoshop:City>$PLACE</photoshop:City>""" +
            """<Iptc4xmpExt:LocationCreated><rdf:Bag><rdf:li Iptc4xmpExt:City="$PLACE"/></rdf:Bag>""" +
            """</Iptc4xmpExt:LocationCreated>""" +
            """<dc:creator><rdf:Seq><rdf:li>$PERSON</rdf:li></rdf:Seq></dc:creator>""" +
            """<xmpMM:History><rdf:Seq><rdf:li stEvt:action="$PROGRAM" stEvt:when="$DAY"/></rdf:Seq>""" +
            """</xmpMM:History>""",
    )

internal fun iptcValue(record: Int, number: Int, value: String) =
    bytes(0x1C, record, number) + be16(value.length) + value.ascii()

internal fun photoshop(vararg blocks: Pair<Int, ByteArray>): ByteArray = "Photoshop 3.0\u0000".ascii() +
    blocks.map { (id, content) ->
        "8BIM".ascii() + be16(id) + be16(0) + be32(content.size.toLong()) + content + ByteArray(content.size % 2)
    }.join()

internal fun fullIptc() =
    photoshop(
        0x0404 to
            iptcValue(1, 90, "\u001B%G") +
            iptcValue(2, 90, PLACE) +
            iptcValue(2, 80, PERSON) +
            iptcValue(2, 55, "20250220"),
        0x0425 to "digest$PROGRAM".ascii(),
    )

internal fun segment(marker: Int, content: ByteArray) = bytes(0xFF, marker) + be16(content.size + 2) + content

internal fun exifSegment(exif: ByteArray = ExifBuilder().build()) = segment(0xE1, "Exif\u0000\u0000".ascii() + exif)

internal fun xmpSegment(xmp: ByteArray = fullXmp()) = segment(0xE1, "http://ns.adobe.com/xap/1.0/\u0000".ascii() + xmp)

internal val Jfif = segment(0xE0, "JFIF\u0000".ascii() + bytes(1, 2, 0, 0, 1, 0, 1, 0, 0))
internal val ColorProfile = segment(0xE2, "ICC_PROFILE\u0000".ascii() + bytes(1, 1) + "display p3".ascii())
internal val AdobeColors = segment(0xEE, "Adobe".ascii() + bytes(0, 100, 0, 0, 0, 0, 1))

/** Compressed bytes as a picture has them: FF followed by 0, and marks between blocks. */
internal fun scan(seed: Int, size: Int = 300): ByteArray {
    val random = Random(seed)
    return List(size) { i ->
        if (i % 50 == 49) {
            bytes(0xFF, 0xD0 + i / 50 % 8)
        } else {
            random.nextInt(256).let { if (it == 255) bytes(255, 0) else bytes(it) }
        }
    }
        .join()
}

/** A JPEG with [head] before its picture and [between] before the second scan of a progressive one. */
internal fun jpeg(
    vararg head: ByteArray,
    seed: Int = 1,
    between: ByteArray? = null,
    tail: ByteArray = ByteArray(0),
): ByteArray = bytes(0xFF, 0xD8) + head.toList().join() + pictureOf(seed, between) + bytes(0xFF, 0xD9) + tail

internal fun pictureOf(seed: Int, between: ByteArray? = null): ByteArray {
    val start =
        segment(0xDB, ByteArray(65) { it.toByte() }) +
            segment(if (between == null) 0xC0 else 0xC2, ByteArray(15)) +
            segment(0xC4, ByteArray(20)) +
            segment(0xDA, ByteArray(10)) +
            scan(seed)
    return if (between == null) {
        start
    } else {
        start + between + segment(0xC4, ByteArray(18)) + segment(0xDA, ByteArray(8)) + scan(seed + 1)
    }
}

internal fun box(type: String, vararg content: ByteArray): ByteArray =
    content.toList().join().let { be32(it.size + 8L) + type.ascii() + it }

/** A video with a place, a device and times. */
internal fun video(name: String = "pictures of the video"): ByteArray {
    val times = be32(0) + be32(3_800_000_000) + be32(3_800_000_001) + ByteArray(20)
    val track =
        box(
            "trak",
            box("tkhd", times),
            box("mdia", box("mdhd", times), box("hdlr", ByteArray(12))),
            box("udta", NOTE.ascii()),
        )
    return box("ftyp", "isom0000".ascii()) +
        box(
            "moov",
            box("mvhd", times),
            track,
            box("udta", box("\u00A9xyz", PLACE.ascii())),
            box("meta", CAMERA_MODEL.ascii()),
        ) +
        box("mdat", name.ascii())
}

/** Samsung's trailer: blocks of a type, a name and content, then the directory that counts back to each. */
internal fun samsungTrailer(vararg blocks: Triple<Int, String, ByteArray>): ByteArray {
    val data = blocks.map { (type, name, content) ->
        bytes(0, 0, type and 0xFF, type shr 8) + be32(name.length.toLong(), true) + name.ascii() + content
    }
    var back = data.sumOf { it.size }
    val entries = blocks.mapIndexed { i, (type, _, _) ->
        val entry =
            bytes(0, 0, type and 0xFF, type shr 8) + be32(back.toLong(), true) + be32(data[i].size.toLong(), true)
        back -= data[i].size
        entry
    }
    val directory = "SEFH".ascii() + be32(101, true) + be32(blocks.size.toLong(), true) + entries.join()
    return data.join() + directory + be32(directory.size.toLong(), true) + "SEFT".ascii()
}

/** The cleaned file, put together as the storage would. */
internal fun CleanResult.Cleaned.apply(to: ByteArray): ByteArray = if (changes) pieces.of(to) else to

/** The file these pieces of [photo] make. */
internal fun List<Piece>.of(photo: ByteArray): ByteArray =
    map {
        when (it) {
            is Piece.Bytes -> it.bytes
            is Piece.Copy -> photo.copyOfRange(it.span.from.toInt(), it.span.to.toInt())
            is Piece.Zeros -> ByteArray(it.count.toInt())
        }
    }.join()

internal fun CleanResult.Cleaned.pictureIn(photo: ByteArray): ByteArray =
    picture.map { photo.copyOfRange(it.from.toInt(), it.to.toInt()) }.join()

/** Cleans [photo], and checks what must hold for every photo: a second clean finds nothing, the picture is the same. */
internal fun cleaned(photo: ByteArray, choice: CleanChoice): ByteArray {
    val result = assertIs<CleanResult.Cleaned>(MetadataCleaner.clean(ArrayBytes(photo), choice))
    val out = result.apply(photo)
    val again = assertIs<CleanResult.Cleaned>(MetadataCleaner.clean(ArrayBytes(out), choice))
    assertFalse(again.found.has(choice), "left after cleaning: ${again.found}")
    assertFalse(again.changes)
    assertContentEquals(result.pictureIn(photo), again.pictureIn(out), "the picture")
    assertTrue(again.picture.isNotEmpty())
    return out
}

internal fun lookAt(photo: ByteArray): Findings = MetadataCleaner.look(ArrayBytes(photo)).found

internal fun assertGone(photo: ByteArray, vararg secrets: String) =
    secrets.forEach { assertFalse(it in photo, "$it is still in the file") }

internal fun assertThere(photo: ByteArray, vararg texts: String) =
    texts.forEach { assertTrue(it in photo, "$it is not in the file any more") }

internal val AllSecrets = arrayOf(PLACE, DAY, CAMERA_MODEL, PERSON, PROGRAM, NOTE)

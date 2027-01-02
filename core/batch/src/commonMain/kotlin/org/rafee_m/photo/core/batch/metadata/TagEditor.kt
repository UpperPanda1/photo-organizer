package org.rafee_m.photo.core.batch.metadata

/** A photo opened to read and change its tags. */
internal interface TaggedPhoto {
    val xmp: XmpPacket?
    val iptc: IptcSegment? get() = null

    /** See [TagResult.Edited.untouched]. */
    val untouched: List<Span>

    /** The photo with another [xmp] and another [iptc]; what is null stays as it is. */
    fun with(xmp: ByteArray?, iptc: ByteArray?): List<Piece>
}

internal class NoRoom : Exception()

/**
 * Reads and changes the tags (keywords) in JPEG, PNG and WebP files, as `dc:subject` in XMP, which is where other
 * programs look. Every other place that already holds them follows, or a program that looks there first would not see
 * the change: IPTC, and the lists of digiKam, Lightroom and Windows. Everything else in the photo stays as it was, and
 * the picture is neither read nor moved apart. Pure: reads [PhotoBytes], and says how to write the new file.
 */
object TagEditor {
    fun look(photo: PhotoBytes): TagLook = try {
        TagLook(tagsOf(open(photo) ?: return TagLook(emptyList(), NotTaggable.NOT_SUPPORTED)))
    } catch (_: DamagedPhoto) {
        TagLook(emptyList(), NotTaggable.DAMAGED)
    }

    /** How to make [photo] with its tags changed by [edit]. */
    @Suppress("ReturnCount") // One way out for each reason to leave the photo alone.
    fun edit(photo: PhotoBytes, edit: TagEdit): TagResult = try {
        val opened = open(photo) ?: return TagResult.Refused(NotTaggable.NOT_SUPPORTED)
        val now = tagsOf(opened)
        val change = changeOf(now, edit) ?: return TagResult.Edited(now, emptyList(), opened.untouched)
        // No packet only to hold no tags.
        val packet = opened.xmp ?: if (change.all.isEmpty()) null else XmpTags.emptyPacket()
        val xmp = packet?.let { XmpTags(it).with(change) }
        val iptc = opened.iptc?.let { IptcTags(it).with(change) }
        TagResult.Edited(change.all, opened.with(xmp, iptc), opened.untouched)
    } catch (_: DamagedPhoto) {
        TagResult.Refused(NotTaggable.DAMAGED)
    } catch (_: NoRoom) {
        TagResult.Refused(NotTaggable.NO_ROOM)
    }

    private fun open(photo: PhotoBytes): TaggedPhoto? {
        val head = photo.upTo(0, SIGNATURE)
        return when {
            JpegFormat.matches(head) -> TaggedJpeg(photo)
            PngFormat.matches(head) -> TaggedPng(photo)
            WebpFormat.matches(head) -> TaggedWebp(photo)
            else -> null
        }
    }

    /** From both places: a program that knows only one of them may have written last. */
    private fun tagsOf(photo: TaggedPhoto): List<String> {
        val inXmp = photo.xmp?.let { XmpTags(it).tags }.orEmpty()
        // IPTC cuts a long tag off: that is no other tag.
        val known = inXmp.flatMapTo(HashSet()) { listOf(it.tagKey(), IptcTags.cut(it).tagKey()) }
        return inXmp + photo.iptc?.let { IptcTags(it).tags }.orEmpty().filter { known.add(it.tagKey()) }
    }

    private const val SIGNATURE = 64
}

/**
 * How to make the photo again from the file these pieces of it made: what they left out of [photo] is held in the
 * result, a few hundred bytes for a change of tags. Only for pieces that copy in the photo's own order.
 */
fun List<Piece>.undoing(photo: PhotoBytes): List<Piece> {
    val back = Pieces()
    var inPhoto = 0L
    var inNew = 0L
    for (piece in this) {
        when (piece) {
            is Piece.Bytes -> inNew += piece.bytes.size
            is Piece.Zeros -> inNew += piece.count
            is Piece.Copy -> {
                back.bytes(photo.read(inPhoto, (piece.span.from - inPhoto).toInt()))
                back.copy(inNew, inNew + piece.span.length)
                inPhoto = piece.span.to
                inNew += piece.span.length
            }
        }
    }
    back.bytes(photo.read(inPhoto, (photo.size - inPhoto).toInt()))
    return back.result()
}

@file:Suppress("MagicNumber") // The numbers are the layout of MP4 boxes.

package org.rafee_m.photo.core.batch.metadata

/** A box of an MP4 or HEIC file: a size, a [type] of four letters, content. */
internal class Box(val type: String, val from: Long, val contentFrom: Long, val to: Long)

/** The box at [at], null when there is none that ends by [limit]. */
@Suppress("ReturnCount") // One way out for each way a damaged file shows.
internal fun PhotoBytes.boxAt(at: Long, limit: Long): Box? {
    if (at + BOX_HEAD > limit) return null
    val head = upTo(at, LONG_BOX_HEAD)
    val short = head.u32(0)
    val type = head.asLatin(4, BOX_HEAD)
    val isLong = short == 1L
    val size =
        when {
            short == 0L -> limit - at
            !isLong -> short
            head.size < LONG_BOX_HEAD -> return null
            else -> (head.u32(BOX_HEAD) shl 32) or head.u32(12)
        }
    val headSize = if (isLong) LONG_BOX_HEAD else BOX_HEAD
    val isOne = size in headSize..limit - at && type.all { it.code in 0x20..0xFF }
    return if (isOne) Box(type, at, at + headSize, at + size) else null
}

/** The boxes from [from] on, up to [limit] or the first thing that is none. */
internal fun PhotoBytes.boxes(from: Long, limit: Long): List<Box> = buildList {
    var next = boxAt(from, limit)
    while (next != null) {
        add(next)
        next = boxAt(next.to, limit)
    }
}

/** [box] with its head. Only for boxes that hold tables: one too large for that is no such box. */
internal fun PhotoBytes.readBox(box: Box): ByteArray =
    if (box.to - box.from > MAX_TABLES) damaged() else need(box.from, (box.to - box.from).toInt())

internal fun PhotoBytes.isBlank(box: Box): Boolean = isBlank(box.contentFrom, box.to)

/** Reads until the first byte that is not zero. */
internal fun PhotoBytes.isBlank(from: Long, to: Long): Boolean = blankUntil(from, to) == to

/** The place of the first byte that is not zero, [to] when all are. */
internal fun PhotoBytes.blankUntil(from: Long, to: Long): Long {
    var at = from
    while (at < to) {
        val part = need(at, minOf(PART.toLong(), to - at).toInt())
        val other = part.indexOfFirst { it != 0.toByte() }
        if (other >= 0) return at + other
        at += part.size
    }
    return to
}

private const val PART = 16 * 1024
private const val MAX_TABLES = 32L * 1024 * 1024
internal const val BOX_HEAD = 8
private const val LONG_BOX_HEAD = 16
internal const val FREE_BOX = "free"

/** A box of [size] bytes in all that says nothing. */
internal fun freeBoxHead(size: Long): ByteArray =
    ByteArray(if (size > UInt.MAX_VALUE.toLong()) LONG_BOX_HEAD else BOX_HEAD).apply {
        if (this.size == BOX_HEAD) {
            put32(0, size)
        } else {
            put32(0, 1)
            put32(BOX_HEAD, size shr 32)
            put32(12, size and UInt.MAX_VALUE.toLong())
        }
        FREE_BOX.latinBytes().copyInto(this, 4)
    }

/** Puts an empty box of the same size where [box] was. */
internal fun Pieces.free(box: Box) {
    val head = freeBoxHead(box.to - box.from)
    bytes(head)
    zeros(box.to - box.from - head.size)
}

/**
 * The video of a motion photo (MP4) that stays in its photo: what it says about itself is overwritten, the video and
 * every position in it stay as they are. The boxes for that (`udta`, `meta`) hold place, device and maker's notes in a
 * dozen ways, and playing needs none of them.
 */
internal class HiddenVideo(private val photo: PhotoBytes, from: Long, limit: Long) {
    private val boxes = photo.boxes(from, limit).takeIf { it.firstOrNull()?.type == "ftyp" }.orEmpty()

    /** Null when there is no video at the place asked for. */
    val end: Long? = boxes.lastOrNull()?.to

    fun find(finder: Finder) {
        if (boxes.any { it.type in Notes && !photo.isBlank(it) }) finder.unreadable()
        boxes.filter { it.type == MOVIE }.forEach { findInMovie(photo.readBox(it), finder) }
    }

    fun write(kinds: Set<MetadataKind>, pieces: Pieces) = boxes.forEach { box ->
        when (box.type) {
            in Notes -> pieces.free(box)
            MOVIE -> pieces.bytes(cleanMovie(photo.readBox(box), kinds))
            else -> pieces.copy(box.from, box.to)
        }
    }

    companion object {
        const val MOVIE = "moov"
        private const val TRACK = "trak"
        private const val MEDIA = "mdia"
        private val Notes = setOf("udta", "meta", "uuid")
        private val Dated = setOf("mvhd", "tkhd", "mdhd")

        /** The box `moov`, read into [bytes], with the same size. */
        fun cleanMovie(bytes: ByteArray, kinds: Set<MetadataKind>): ByteArray {
            val out = bytes.copyOf()
            for (box in notesIn(bytes)) {
                freeBoxHead(box.to - box.from).copyInto(out, box.from.toInt())
                out.fill(0, box.from.toInt() + BOX_HEAD, box.to.toInt())
            }
            if (MetadataKind.DATE in kinds) timesIn(bytes).forEach { out.fill(0, it.first, it.last + 1) }
            return out
        }

        fun findInMovie(bytes: ByteArray, finder: Finder) {
            if (notesIn(bytes).isNotEmpty()) finder.unreadable()
            if (timesIn(bytes).any { !bytes.isBlank(it.first, it.last + 1) }) finder.add(MetadataKind.DATE)
        }

        private fun notesIn(movie: ByteArray): List<Box> = tables(movie).filter { it.type in Notes }

        /** Where each head keeps the times it was made and changed. */
        private fun timesIn(movie: ByteArray): List<IntRange> =
            tables(movie)
                .filter { it.type in Dated }
                .mapNotNull { box ->
                    val from = box.contentFrom.toInt()
                    val size = if (from < box.to && movie.u8(from) == 1) 16 else 8
                    (from + 4 until from + 4 + size).takeIf { it.last < box.to }
                }

        /** The boxes of a movie, of its tracks and of their media. */
        private fun tables(movie: ByteArray): List<Box> {
            val bytes = ArrayBytes(movie)
            val top = bytes.boxAt(0, bytes.size) ?: return emptyList()
            fun inside(box: Box) = bytes.boxes(box.contentFrom, box.to)
            val inMovie = inside(top)
            val inTracks = inMovie.filter { it.type == TRACK }.flatMap(::inside)
            return inMovie + inTracks + inTracks.filter { it.type == MEDIA }.flatMap(::inside)
        }
    }
}

/** Bytes already in memory. */
internal class ArrayBytes(private val bytes: ByteArray) : PhotoBytes {
    override val size: Long
        get() = bytes.size.toLong()

    override fun read(at: Long, count: Int): ByteArray = bytes.copyOfRange(at.toInt(), at.toInt() + count)
}

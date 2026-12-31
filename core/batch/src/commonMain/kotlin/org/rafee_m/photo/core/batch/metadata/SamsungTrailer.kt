@file:Suppress("MagicNumber") // The numbers are the layout of Samsung's trailer.

package org.rafee_m.photo.core.batch.metadata

/** One block of the trailer: [from] its head, [contentFrom] what comes after its name. */
private class SamsungBlock(val type: Int, val from: Long, val contentFrom: Long, val to: Long)

/**
 * What Samsung phones write behind the picture: blocks for a motion photo's video, the time, the country's phone
 * code, depth maps, sounds and more, then a directory that counts back from itself to each block. Only the video is
 * for others to play; all other blocks are overwritten in place, so the directory stays right.
 */
internal class SamsungTrailer private constructor(
    private val photo: PhotoBytes,
    val from: Long,
    private val directory: Long,
    private val to: Long,
    private val blocks: List<SamsungBlock>,
) {
    /** It has the video, or says where in the file that is. */
    val tellsOfVideo: Boolean = blocks.any { it.type == VIDEO }

    val hasVideo: Boolean get() = blocks.any { it.type == VIDEO && videoIn(it)?.end != null }

    private fun videoIn(block: SamsungBlock): HiddenVideo? =
        if (block.type == VIDEO) HiddenVideo(photo, block.contentFrom, block.to) else null

    fun find(finder: Finder) = blocks.forEach { block ->
        when {
            block.type in OfVideo -> videoIn(block)?.find(finder)
            !photo.isBlank(block.contentFrom, block.to) -> finder.unreadable()
        }
    }

    /** With the video, and everything else blank. */
    fun write(kinds: Set<MetadataKind>, pieces: Pieces) {
        var at = from
        for (block in blocks) {
            pieces.zeros(block.from - at)
            pieces.copy(block.from, block.contentFrom)
            val video = videoIn(block)
            val end = video?.end
            when {
                end != null -> {
                    video.write(kinds, pieces)
                    pieces.zeros(block.to - end)
                }
                block.type in OfVideo && block.to - block.contentFrom <= SHORT ->
                    pieces.copy(block.contentFrom, block.to)
                else -> pieces.zeros(block.to - block.contentFrom)
            }
            at = block.to
        }
        pieces.zeros(directory - at)
        pieces.copy(directory, to)
    }

    companion object {
        private const val VIDEO = 0x0A30

        /** The video, the version of the format, whether it plays by itself. */
        private val OfVideo = setOf(VIDEO, 0x0A31, 0x0A33)
        private const val SHORT = 16
        private const val HEAD = 12
        private const val ENTRY = 12
        private const val MAX_DIRECTORY = 0x10000

        /** The trailer that ends at [to] and begins at [start] or later; null when there is none. */
        @Suppress("ReturnCount") // One way out for each way a damaged file shows.
        fun endingAt(photo: PhotoBytes, start: Long, to: Long): SamsungTrailer? {
            if (to - start < HEAD + BOX_HEAD) return null
            val mark = photo.need(to - BOX_HEAD, BOX_HEAD)
            val size = mark.u32(0, little = true)
            val directory = to - BOX_HEAD - size
            if (!mark.hasText(4, "SEFT") || size !in HEAD..MAX_DIRECTORY || directory < start) return null
            val table = photo.need(directory, size.toInt())
            val count = table.u32(8, little = true)
            if (!table.startsWith("SEFH") || HEAD + count * ENTRY > size) return null
            val blocks = (0 until count.toInt()).map { i ->
                val entry = HEAD + i * ENTRY
                val from = directory - table.u32(entry + 4, little = true)
                val to = from + table.u32(entry + 8, little = true)
                if (from < start || to > directory || to - from < BOX_HEAD) return null
                val contentFrom = from + BOX_HEAD + photo.need(from, BOX_HEAD).u32(4, little = true)
                if (contentFrom > to) return null
                SamsungBlock(table.u16(entry + 2, little = true), from, contentFrom, to)
            }.sortedBy { it.from }
            val apart = blocks.zipWithNext().all { (one, next) -> one.to <= next.from }
            return if (apart) {
                SamsungTrailer(photo, blocks.firstOrNull()?.from ?: directory, directory, to, blocks)
            } else {
                null
            }
        }
    }
}

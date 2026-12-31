@file:Suppress("MagicNumber") // The numbers are the first bytes of a JPEG file.

package org.rafee_m.photo.core.batch.metadata

/** Something behind the picture of a JPEG file. */
private sealed interface TailPart {
    /** An HDR map ([isHdrMap]), or a larger preview. */
    class Picture(val image: JpegImage, val isHdrMap: Boolean) : TailPart

    class Video(val video: HiddenVideo) : TailPart

    class Samsung(val trailer: SamsungTrailer) : TailPart

    data object Zeros : TailPart

    data object Unknown : TailPart
}

private class Placed(val part: TailPart, val from: Long, val to: Long)

internal object JpegFormat : PhotoFormat {
    override fun matches(head: ByteArray): Boolean = head.size > 2 && head.u16(0) == 0xFFD8 && head.u8(2) == 0xFF

    /** Without reading the compressed picture: what is behind it is known by what the head and the end tell. */
    override fun look(photo: PhotoBytes): CleanResult.Cleaned {
        val finder = Finder()
        val image = JpegImage.read(photo, 0, photo.size, headOnly = true)
        image.find(finder)
        val samsung = SamsungTrailer.endingAt(photo, image.end, photo.size)
        samsung?.find(finder)
        finder.hiddenVideo = samsung?.hasVideo == true || videoAt(photo, image) != null
        return CleanResult.Cleaned(finder.result(), emptyList(), emptyList())
    }

    override fun clean(photo: PhotoBytes, choice: CleanChoice): CleanResult.Cleaned {
        val image = JpegImage.read(photo, 0, photo.size)
        val tail = tailOf(photo, image)
        val finder = Finder()
        image.find(finder)
        tail.forEach { find(it.part, finder) }
        val found = finder.result()
        val staying = tail.filter { stays(it.part, choice) }
        val pictures = staying.map { it.part }.filterIsInstance<TailPart.Picture>()
        val picture = image.picture + pictures.flatMap { it.image.picture }
        if (!found.has(choice)) return CleanResult.Cleaned(found, emptyList(), picture)

        val pieces = Pieces()
        val parts = KeptParts(
            video = staying.any { it.part is TailPart.Video || it.part is TailPart.Samsung },
            hdr = pictures.any { it.isHdrMap },
        )
        image.write(CleanPlan(choice.kinds, parts, inPlace = staying.isNotEmpty()), pieces)
        // Up to the last part that stays; what comes after it is cut off.
        for (placed in tail.takeWhile { it.from <= (staying.lastOrNull()?.from ?: -1) }) {
            if (placed in staying) write(placed, choice.kinds, pieces) else pieces.zeros(placed.to - placed.from)
        }
        return CleanResult.Cleaned(found, pieces.result(), picture)
    }

    private fun find(part: TailPart, finder: Finder) = when (part) {
        is TailPart.Picture -> {
            part.image.find(finder)
            if (!part.isHdrMap) finder.add(MetadataKind.OTHER)
            Unit
        }
        is TailPart.Video -> {
            finder.hiddenVideo = true
            part.video.find(finder)
        }
        is TailPart.Samsung -> {
            if (part.trailer.hasVideo) finder.hiddenVideo = true
            part.trailer.find(finder)
        }
        TailPart.Zeros -> Unit
        TailPart.Unknown -> finder.unreadable()
    }

    private fun stays(part: TailPart, choice: CleanChoice): Boolean = when (part) {
        is TailPart.Picture -> part.isHdrMap || MetadataKind.OTHER !in choice.kinds
        is TailPart.Video -> !choice.hiddenVideo
        is TailPart.Samsung -> !choice.hiddenVideo && part.trailer.tellsOfVideo
        TailPart.Zeros, TailPart.Unknown -> false
    }

    private fun write(placed: Placed, kinds: Set<MetadataKind>, pieces: Pieces) = when (val part = placed.part) {
        is TailPart.Picture ->
            part.image.write(CleanPlan(kinds, KeptParts(video = false, hdr = part.isHdrMap), inPlace = true), pieces)
        is TailPart.Video -> part.video.write(kinds, pieces)
        is TailPart.Samsung -> part.trailer.write(kinds, pieces)
        TailPart.Zeros, TailPart.Unknown -> Unit
    }

    /** Where the head says a video is, if there is one: programs that cut it off often leave the note. */
    private fun videoAt(photo: PhotoBytes, image: JpegImage): Long? =
        (photo.size - image.hiddenVideoSize).takeIf {
            it in 1 until photo.size && photo.boxAt(it, photo.size)?.type == "ftyp"
        }

    private fun tailOf(photo: PhotoBytes, image: JpegImage): List<Placed> {
        val samsung = SamsungTrailer.endingAt(photo, image.end, photo.size)
        val starts = listOfNotNull(samsung?.from, videoAt(photo, image), photo.size)
        val tail = mutableListOf<Placed>()
        var at = image.end
        while (at < photo.size) {
            val limit = starts.filter { it > at }.min()
            val placed = if (at == samsung?.from) {
                Placed(TailPart.Samsung(samsung), at, photo.size)
            } else {
                partAt(photo, at, limit, image.tellsOfHdr)
            }
            tail += placed
            at = placed.to
        }
        return tail
    }

    private fun partAt(photo: PhotoBytes, at: Long, limit: Long, hdr: Boolean): Placed {
        val zerosEnd = photo.blankUntil(at, limit)
        val picture = if (JpegImage.isAt(photo, at)) pictureAt(photo, at, limit) else null
        val video = HiddenVideo(photo, at, limit)
        return when {
            zerosEnd > at && video.end == null -> Placed(TailPart.Zeros, at, zerosEnd)
            picture != null -> Placed(TailPart.Picture(picture, hdr || picture.tellsOfHdr), at, picture.end)
            else -> video.end?.let { Placed(TailPart.Video(video), at, it) } ?: Placed(TailPart.Unknown, at, limit)
        }
    }

    private fun pictureAt(photo: PhotoBytes, at: Long, limit: Long): JpegImage? = try {
        JpegImage.read(photo, at, limit)
    } catch (_: DamagedPhoto) {
        null
    }
}

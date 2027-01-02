package org.rafee_m.photo.core.batch.metadata

/** What a photo can tell besides its picture, in the user's terms. */
enum class MetadataKind {
    /** Where it was taken: position, and the names of places. */
    LOCATION,

    /** When it was taken and changed. */
    DATE,

    /** Camera or phone, lens, serial numbers, exposure. */
    CAMERA,

    /** Author, copyright, captions, comments, tags, ratings and faces. */
    PEOPLE,

    /** Editing history, small previews, what apps note for themselves, and whatever is not known to this app. */
    OTHER,
}

/** What the user wants gone. */
data class CleanChoice(val kinds: Set<MetadataKind>, val hiddenVideo: Boolean) {
    val isEverything: Boolean get() = hiddenVideo && kinds.size == MetadataKind.entries.size

    companion object {
        val Everything = CleanChoice(MetadataKind.entries.toSet(), hiddenVideo = true)
        val LocationOnly = CleanChoice(setOf(MetadataKind.LOCATION), hiddenVideo = false)
    }
}

/** What a photo holds. [hiddenVideo]: the few seconds a motion photo keeps behind the picture. */
data class Findings(val kinds: Set<MetadataKind> = emptySet(), val hiddenVideo: Boolean = false) {
    fun has(choice: CleanChoice): Boolean = (hiddenVideo && choice.hiddenVideo) || kinds.any { it in choice.kinds }
}

/** Why a photo is left as it is. */
enum class NotCleanable {
    /** A video, raw file, GIF or anything else whose metadata this app does not remove. */
    NOT_SUPPORTED,

    /** Damaged, or built in a way this app does not know. */
    DAMAGED,
}

/** The bytes from [from] until [to] of a file. */
data class Span(val from: Long, val to: Long) {
    val length: Long get() = to - from
}

/** The cleaned file is its pieces, one after the other. */
sealed interface Piece {
    /** As in the original. */
    data class Copy(val span: Span) : Piece

    class Bytes(val bytes: ByteArray) : Piece

    data class Zeros(val count: Long) : Piece
}

sealed interface CleanResult {
    /**
     * [found] in the original; [pieces] make the cleaned file, or are empty when nothing [found] was to go.
     * [picture]: the compressed picture in the original. The same clean applied to the cleaned file must find nothing
     * to do, and the same bytes in its own [picture].
     */
    class Cleaned(val found: Findings, val pieces: List<Piece>, val picture: List<Span>) : CleanResult {
        val changes: Boolean get() = pieces.isNotEmpty()
    }

    data class Refused(val reason: NotCleanable) : CleanResult
}

/** The result of a look at one photo; [problem] set: it cannot be cleaned. */
data class Look(val found: Findings, val problem: NotCleanable? = null)

/**
 * Removes metadata from JPEG, PNG, WebP, HEIC and AVIF files. The picture itself is never decoded. Pure: reads
 * [PhotoBytes], and says how to write the cleaned file.
 *
 * What stays in a file keeps its place and the rest around it is overwritten, wherever a position elsewhere in the
 * file could point behind it (HDR map, hidden video, Samsung's trailer, every HEIC); else it is cut out. Parts that
 * cannot be read (maker notes, content credentials, unknown blocks) go whenever the photo is cleaned at all: they may
 * repeat what is to go.
 */
object MetadataCleaner {
    /** What [photo] holds, read from its head and tail only. */
    fun look(photo: PhotoBytes): Look = when (val result = guarded(photo) { it.look(photo) }) {
        is CleanResult.Cleaned -> Look(result.found)
        is CleanResult.Refused -> Look(Findings(), result.reason)
    }

    /** How to make [photo] without what is [chosen][choice]. Reads a JPEG whole. */
    fun clean(photo: PhotoBytes, choice: CleanChoice): CleanResult = guarded(photo) { it.clean(photo, choice) }

    private fun guarded(photo: PhotoBytes, work: (PhotoFormat) -> CleanResult.Cleaned): CleanResult {
        val format = formatOf(photo) ?: return CleanResult.Refused(NotCleanable.NOT_SUPPORTED)
        return try {
            work(format)
        } catch (_: DamagedPhoto) {
            CleanResult.Refused(NotCleanable.DAMAGED)
        }
    }

    /** By its first bytes, as a name can be wrong. */
    private fun formatOf(photo: PhotoBytes): PhotoFormat? {
        val head = photo.upTo(0, SIGNATURE)
        return listOf(JpegFormat, PngFormat, WebpFormat, HeifFormat).find { it.matches(head) }
    }

    private const val SIGNATURE = 64
}

/** One file type. Its functions throw [DamagedPhoto]. */
internal interface PhotoFormat {
    fun matches(head: ByteArray): Boolean

    fun look(photo: PhotoBytes): CleanResult.Cleaned = clean(photo, CleanChoice(emptySet(), hiddenVideo = false))

    fun clean(photo: PhotoBytes, choice: CleanChoice): CleanResult.Cleaned
}

/** Collects what a photo holds while it is read. */
internal class Finder {
    private val kinds = mutableSetOf<MetadataKind>()
    var hiddenVideo = false

    fun add(kind: MetadataKind) {
        kinds += kind
    }

    fun add(rule: Rule) = when (rule) {
        is Rule.Goes -> add(rule.with)
        Rule.Unreadable -> unreadable()
        else -> Unit
    }

    /** A part that cannot be read. */
    fun unreadable() = add(MetadataKind.OTHER)

    fun result() = Findings(kinds.toSet(), hiddenVideo)
}

/** Builds the cleaned file; neighbouring copies become one. */
internal class Pieces {
    private val list = mutableListOf<Piece>()

    fun copy(from: Long, to: Long) {
        val last = list.lastOrNull()
        when {
            from >= to -> Unit
            last is Piece.Copy && last.span.to == from -> list[list.lastIndex] = Piece.Copy(Span(last.span.from, to))
            else -> list += Piece.Copy(Span(from, to))
        }
    }

    fun bytes(bytes: ByteArray) {
        if (bytes.isNotEmpty()) list += Piece.Bytes(bytes)
    }

    /** [new] in place of [old], which lies at [at]. What both begin and end with is copied, so little is held. */
    fun replace(at: Long, old: ByteArray, new: ByteArray) {
        val most = minOf(old.size, new.size)
        val head = (0 until most).firstOrNull { old[it] != new[it] } ?: most
        val rest = most - head
        val tail = (1..rest).firstOrNull { old[old.size - it] != new[new.size - it] }?.minus(1) ?: rest
        copy(at, at + head)
        bytes(new.copyOfRange(head, new.size - tail))
        copy(at + old.size - tail, at + old.size)
    }

    fun zeros(count: Long) {
        if (count > 0) list += Piece.Zeros(count)
    }

    fun addAll(pieces: List<Piece>) = pieces.forEach {
        if (it is Piece.Copy) copy(it.span.from, it.span.to) else list += it
    }

    fun result(): List<Piece> = list
}

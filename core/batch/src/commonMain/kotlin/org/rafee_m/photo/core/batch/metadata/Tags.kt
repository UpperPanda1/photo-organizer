package org.rafee_m.photo.core.batch.metadata

/** What to do with the tags of a photo. [remove] goes first, so a tag in both gets the spelling of [add]. */
data class TagEdit(val add: List<String> = emptyList(), val remove: Set<String> = emptySet()) {
    // Worked out once, as one edit is asked about thousands of photos.
    private val wanted by lazy { add.flatMap(::tagsIn).distinctBy { it.tagKey() } }
    private val unwanted by lazy { remove.mapTo(HashSet()) { it.tagKey() } }

    /** What this means for a photo that has the tags [now]; null when nothing. */
    fun changeOf(now: List<String>): TagChange? {
        val (going, staying) = now.partition { it.tagKey() in unwanted }
        val known = staying.mapTo(HashSet()) { it.tagKey() }
        val added = wanted.filter { it.tagKey() !in known }
        return if (added == going) null else TagChange(staying + added, added, going)
    }
}

/** Why the tags of a photo cannot be read or changed. */
enum class NotTaggable {
    /** A video, raw file, GIF, HEIC or anything else this app writes no tags into. */
    NOT_SUPPORTED,

    /** Damaged, or built in a way this app does not know. */
    DAMAGED,

    /** A JPEG has 64 KB for all its XMP, and this one's is full. */
    NO_ROOM,
}

/** The tags a photo has; [problem] set: they cannot be read or changed. */
data class TagLook(val tags: List<String>, val problem: NotTaggable? = null)

sealed interface TagResult {
    /**
     * The photo with [tags] is made of [pieces]; these are empty when it has them already. [untouched]: everything in
     * the original that says nothing of tags, the picture above all. In the new file the same parts hold the same.
     */
    class Edited(val tags: List<String>, val pieces: List<Piece>, val untouched: List<Span>) : TagResult {
        val changes: Boolean get() = pieces.isNotEmpty()
    }

    data class Refused(val reason: NotTaggable) : TagResult
}

/** The tags in what a user typed: a comma, a semicolon or a new line ends one. Never what XML cannot hold. */
fun tagsIn(typed: String): List<String> =
    // Half a letter (one surrogate alone) becomes a letter that says so.
    typed.encodeToByteArray().decodeToString().split(',', ';', '\n')
        .map { tag -> tag.map { if (it.isISOControl() || it in NoLetters) ' ' else it }.joinToString("") }
        .map { it.trim().replace(Spaces, " ") }
        .filter { it.isNotEmpty() }
        .distinctBy { it.tagKey() }

/** Two tags with the same key are one: programs do not tell "Beach" from "beach". */
fun String.tagKey(): String = trim().lowercase()

private val Spaces = Regex("\\s+")
private const val NoLetters = "\uFFFE\uFFFF"

/** What an edit does to one photo: [all] the tags it will have, those [added], and those [removed] as they were. */
class TagChange(val all: List<String>, val added: List<String>, val removed: List<String>) {
    internal val removedKeys: Set<String> = removed.mapTo(HashSet()) { it.tagKey() }
}

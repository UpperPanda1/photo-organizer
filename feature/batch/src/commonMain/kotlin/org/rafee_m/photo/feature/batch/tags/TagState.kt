package org.rafee_m.photo.feature.batch.tags

import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.TagChange
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.batch.metadata.tagKey
import org.rafee_m.photo.core.batch.metadata.tagsIn

/** How many tags used before are offered at once. */
private const val MAX_SUGGESTIONS = 12

data class TagState(
    /** Null until the last choices were read. */
    val form: TagForm? = null,
    val picked: PickedPhotos = PickedPhotos(),
) {
    val isLoading: Boolean get() = form == null || picked.photos == null

    /** What the main button does. */
    val edit: TagEdit by lazy { form?.edit(::spelled) ?: TagEdit() }

    /** What [edit] does to a photo with these tags. */
    private val changes: Map<List<String>, TagChange?> by lazy { picked.lists.associateWith { edit.changeOf(it) } }

    /** The chosen photos whose tags will change. */
    val affected: List<RenameFile> by lazy { picked.chosen.filter { changes[picked.tagsOf(it)] != null } }

    /**
     * Every tag: those only typed first, then those on the photos, the most used first. A tap changes what becomes of
     * a tag and never its place, and neither does leaving a photo out.
     */
    val chips: List<TagChip> by lazy {
        val add = edit.add.mapTo(HashSet()) { it.tagKey() }
        val remove = edit.remove.mapTo(HashSet()) { it.tagKey() }
        val typed = form?.add.orEmpty().filter { it.tagKey() !in picked.spellings }
        val onPhotos = picked.spellings.filterKeys { it in picked.counts || it in add }
        typed.map { TagChip(it, photos = 0, TagMark.ADDED) } + onPhotos.map { (key, label) ->
            val photos = picked.counts[key] ?: 0
            val mark = when {
                key in remove -> TagMark.REMOVED
                photos == picked.chosen.size -> TagMark.ON_ALL
                key in add -> TagMark.ADDED
                else -> TagMark.ON_SOME
            }
            TagChip(label, photos, mark)
        }
    }

    val hasChoice: Boolean get() = edit.add.isNotEmpty() || edit.remove.isNotEmpty()

    val canStart: Boolean get() = picked.isLooked && affected.isNotEmpty()

    /** Null for a photo that stays as it is. */
    fun changeOf(photo: RenameFile): TagChange? = picked.looks[photo.path]?.let { changes[it.tags] }

    /** [tag] as the photos spell it, if one has it. */
    fun spelled(tag: String): String = picked.spellings[tag.tagKey()] ?: tag

    /** Of the tags used [before], those not shown yet; while one is being typed, those with the same letters. */
    fun suggestions(before: List<String>): List<String> {
        val shown = chips.mapTo(HashSet()) { it.label.tagKey() }
        val typed = tagsIn(form?.typed.orEmpty()).lastOrNull()?.tagKey().orEmpty()
        return before.filter { it.tagKey() !in shown && typed in it.tagKey() }.take(MAX_SUGGESTIONS)
    }
}

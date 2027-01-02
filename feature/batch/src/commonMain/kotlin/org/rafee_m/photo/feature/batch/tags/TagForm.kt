package org.rafee_m.photo.feature.batch.tags

import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.batch.metadata.tagKey
import org.rafee_m.photo.core.batch.metadata.tagsIn

/** What becomes of a tag. */
enum class TagMark {
    /** All chosen photos have it, and keep it. */
    ON_ALL,

    /** Some have it, and stay the only ones. */
    ON_SOME,

    /** Every photo gets it. */
    ADDED,

    /** No photo keeps it. */
    REMOVED,
}

/** A tag as the screen shows it. [photos]: how many of the chosen photos have it now. */
data class TagChip(val label: String, val photos: Int, val mark: TagMark) {
    /** What a tap makes of it, null: no longer shown, as it was only typed. The last step leads back to the first. */
    val next: TagMark?
        get() = when (mark) {
            TagMark.ON_SOME -> TagMark.ADDED
            TagMark.ADDED -> if (photos > 0) TagMark.REMOVED else null
            TagMark.ON_ALL -> TagMark.REMOVED
            TagMark.REMOVED -> TagMark.ON_SOME
        }
}

/** Every choice on the screen. Which tags come and go is asked anew each time: no batch gets the last one's. */
data class TagForm(
    /** Tags every photo is to have, as spelled. */
    val add: List<String> = emptyList(),
    /** Tags no photo is to keep. */
    val remove: List<String> = emptyList(),
    /**
     * What stands in the field and was not added yet. It counts like the others, or it would be lost without a word
     * when the main button is tapped.
     */
    val typed: String = "",
    val keepDate: Boolean = true,
) {
    /** All of it as one edit, with the tags still typed as [spelled] by the photos. */
    fun edit(spelled: (String) -> String): TagEdit {
        val all = add + tagsIn(typed).map(spelled)
        return TagEdit(all, remove.without(all).toSet())
    }

    /** Adds [tags], whatever was to become of them before. */
    fun adding(tags: List<String>) = copy(add = (add + tags).distinctBy { it.tagKey() }, remove = remove.without(tags))

    /** Whether what stands in the field is, or has in it, the tag of [chip]. */
    fun isTyped(chip: TagChip): Boolean = tagsIn(typed).any { it.tagKey() == chip.label.tagKey() }

    /** What is typed stays so, unless it is this very tag: then the tap is what counts, and the field is empty. */
    fun tapped(chip: TagChip): TagForm {
        if (isTyped(chip)) return adding(tagsIn(typed)).copy(typed = "").tapped(chip)
        val tag = listOf(chip.label)
        return when (chip.next) {
            TagMark.ADDED -> adding(tag)
            TagMark.REMOVED -> copy(add = add.without(tag), remove = remove.without(tag) + tag)
            else -> copy(add = add.without(tag), remove = remove.without(tag))
        }
    }

    private fun List<String>.without(tags: List<String>): List<String> {
        val keys = tags.mapTo(HashSet()) { it.tagKey() }
        return filter { it.tagKey() !in keys }
    }
}

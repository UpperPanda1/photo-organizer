package org.rafee_m.photo.feature.batch.tags

import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.TagLook
import org.rafee_m.photo.core.batch.metadata.tagKey

/**
 * The photos picked and the tags on them. Apart from the user's choices, as counting thousands of photos again with
 * each letter typed would be felt.
 */
data class PickedPhotos(
    /** Null until the selection was listed. */
    val photos: List<RenameFile>? = null,
    /** The tags of each photo, by path; fewer than [photos] while they are looked into. */
    val looks: Map<String, TagLook> = emptyMap(),
    val leftOut: Set<String> = emptySet(),
) {
    /** Every photo was looked into. */
    val isLooked: Boolean get() = photos != null && looks.size >= photos.size

    val folders: Int by lazy { photos.orEmpty().mapTo(HashSet()) { it.folder }.size }

    private val taggable: List<RenameFile> by lazy {
        photos.orEmpty().filter { it.path in looks && looks.getValue(it.path).problem == null }
    }

    /** Photos that can hold tags and are not left out. */
    val chosen: List<RenameFile> by lazy { taggable.filter { it.path !in leftOut } }

    /** Files that are left alone, whatever is chosen. */
    val notTaggable: Int by lazy { looks.values.count { it.problem != null } }

    /** Every list of tags that a chosen photo has: thousands of photos share a few. */
    val lists: Set<List<String>> by lazy { chosen.mapTo(HashSet()) { tagsOf(it) } }

    /** How many of the chosen photos have each tag, by its key. */
    val counts: Map<String, Int> by lazy {
        chosen.flatMap { photo -> tagsOf(photo).map { it.tagKey() } }.groupingBy { it }.eachCount()
    }

    /**
     * Each tag on any of the photos as most of them spell it, by its key; the most used first. With the photos left
     * out, or leaving one out would move the tags.
     */
    val spellings: Map<String, String> by lazy {
        val byKey = taggable.flatMap(::tagsOf).groupingBy { it }.eachCount().entries.groupBy { it.key.tagKey() }
        byKey.entries.sortedWith(compareBy({ (_, same) -> -same.sumOf { it.value } }, { it.key }))
            .associate { (key, same) -> key to same.sortedBy { it.key }.maxBy { it.value }.key }
    }

    fun tagsOf(photo: RenameFile): List<String> = looks.getValue(photo.path).tags
}

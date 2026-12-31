package org.rafee_m.photo.feature.batch.rename

import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.RenameItem

/** The new names for [form] and the [version]-th list of files without [leftOut], in the order that numbers them. */
data class Preview(
    val form: RenameForm,
    val version: Int,
    val items: List<RenameItem>,
    val renamed: Int,
    val leftOut: Set<String> = emptySet(),
) {
    /** The one to show what a choice does: the first that is not left out. */
    val first: RenameItem? = items.firstOrNull { !it.leftOut } ?: items.firstOrNull()

    /** Files with something the user should know before renaming. */
    val noted: List<RenameItem> = items.filter { it.notes.isNotEmpty() }
}

/** How many of the photos that have to be opened were read. */
data class Reading(val done: Int, val total: Int)

data class RenameState(
    /** Null until the last rename's choices were read. */
    val form: RenameForm? = null,
    /** Counts the lists of files read; 0: none yet. */
    val version: Int = 0,
    val files: Int = 0,
    val folders: Int = 0,
    /** The latest preview; an older one than [form] while the next is worked out, or the pattern is not valid. */
    val preview: Preview? = null,
    val reading: Reading? = null,
    /** The files were read again as some had changed: the user should look at the preview once more. */
    val filesChanged: Boolean = false,
    /** Paths of the files the user left out, each with what belongs to it. */
    val leftOut: Set<String> = emptySet(),
) {
    /** Files that are not left out. */
    val chosen: Int get() = files - leftOut.size

    val isLoading: Boolean get() = form == null || version == 0

    /** What is wrong with the pattern, null when nothing. */
    val problem: PatternResult.Invalid? =
        form?.let { NamePattern.parse(it.pattern) as? PatternResult.Invalid }

    /** The preview shows what a rename would do now. */
    val isUpToDate: Boolean
        get() = problem == null && preview != null && preview.form == form && preview.version == version &&
            preview.leftOut == leftOut

    val canRename: Boolean get() = isUpToDate && (preview?.renamed ?: 0) > 0
}

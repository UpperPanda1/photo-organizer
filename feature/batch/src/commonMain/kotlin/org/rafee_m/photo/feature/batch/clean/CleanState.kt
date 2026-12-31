package org.rafee_m.photo.feature.batch.clean

import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.RenameItem
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.feature.batch.rename.Preview
import org.rafee_m.photo.feature.batch.rename.Reading
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.RenameState

/** Everything the names of the copies depend on. */
data class NamesFor(
    val version: Int,
    val leftOut: Set<String>,
    val place: CopyPlace,
    val folder: String,
    val names: RenameForm,
)

/** The names worked out for [made]. */
data class CopyPlan(val made: NamesFor, val items: List<RenameItem>) {
    /** Path of the original to the name of its copy. */
    val names: Map<String, String> = items.associate { it.file.path to it.newName }

    /** Copies whose name still tells a date. */
    val dated: Int = names.values.count(::showsDate)
}

data class CleanState(
    /** Null until the last choices were read. */
    val form: CleanForm? = null,
    /** How copies are named under "New names". */
    val nameForm: RenameForm = FirstCopyNames,
    /** Null until the selection was listed. */
    val photos: List<RenameFile>? = null,
    /** Counts the lists read. */
    val version: Int = 0,
    /** What each photo holds, by path; fewer than [photos] while they are looked into. */
    val looks: Map<String, Look> = emptyMap(),
    val leftOut: Set<String> = emptySet(),
    val plan: CopyPlan? = null,
    /** Photos being opened for their dates, which some names need. */
    val reading: Reading? = null,
) {
    val isLoading: Boolean get() = form == null || photos == null

    /** Every photo was looked into. */
    val isLooked: Boolean get() = photos != null && looks.size >= photos.size

    val folders: Int by lazy { photos.orEmpty().mapTo(HashSet()) { it.folder }.size }

    /** Photos that can be cleaned and are not left out. */
    val chosen: List<RenameFile> by lazy {
        photos.orEmpty().filter { looks[it.path]?.problem == null && it.path in looks && it.path !in leftOut }
    }

    /** Those of [chosen] that hold something that is to go. */
    val affected: List<RenameFile> by lazy {
        val choice = form?.choice
        if (choice == null) emptyList() else chosen.filter { looks.getValue(it.path).found.has(choice) }
    }

    /** Files that are left alone, whatever is chosen. */
    val notCleanable: Int by lazy { looks.values.count { it.problem != null } }

    val counts: Map<MetadataKind, Int> by lazy {
        MetadataKind.entries.associateWith { kind -> chosen.count { kind in looks.getValue(it.path).found.kinds } }
    }
    val hiddenVideos: Int by lazy { chosen.count { looks.getValue(it.path).found.hiddenVideo } }

    /** Originals to be replaced whose names tell the date that is removed from them. */
    val datedOriginals: Int by lazy { affected.count { showsDate(it.name) } }

    val namesProblem: PatternResult.Invalid? =
        if (form?.names == CopyNames.NEW) NamePattern.parse(nameForm.pattern) as? PatternResult.Invalid else null

    /** What the copies have to be named for now; null: no copies, or not everything is known yet. */
    val namesFor: NamesFor?
        get() = form?.takeIf { it.saveAs == SaveAs.COPIES && isLooked && namesProblem == null }
            ?.let { NamesFor(version, leftOut, it.place, it.folder, it.namesBy(nameForm)) }

    /** The names shown are those the copies would get now. */
    val isPlanned: Boolean get() = plan != null && plan.made == namesFor

    /** How many files the button makes. Copies: all, also of photos that hold nothing, so the set is complete. */
    val count: Int
        get() = when (form?.saveAs) {
            SaveAs.COPIES -> if (form.choice.kinds.isEmpty() && !form.choice.hiddenVideo) 0 else chosen.size
            SaveAs.REPLACE -> affected.size
            null -> 0
        }

    val canStart: Boolean get() = isLooked && count > 0 && (form?.saveAs == SaveAs.REPLACE || isPlanned)

    /** What the page for the copies' names shows: the rename tool's form and preview. */
    internal fun forNamesPage(): RenameState = RenameState(
        form = nameForm,
        version = version,
        files = chosen.size,
        folders = folders,
        preview = plan?.let { plan -> Preview(plan.made.names, plan.made.version, plan.items, plan.items.size) },
        reading = reading,
    )
}

/** A year from 1970 on, month and day, together or with one sign between: as cameras, phones and chats name files. */
private val DateInName = Regex("""(?<!\d)(19[7-9]\d|20\d\d)([-_. ]?)(0[1-9]|1[0-2])\2(0[1-9]|[12]\d|3[01])(?!\d{3})""")

internal fun showsDate(name: String): Boolean = DateInName.containsMatchIn(name)

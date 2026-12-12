package org.rafee_m.photo.feature.organizer.picker

import org.rafee_m.photo.core.session.UniversalPlacement

/** A folder offered in the folder step, by path; [picked] orders the selected folders "in the order picked". */
data class StepFolder(val path: String, val ticked: Boolean = false, val picked: Int = 0) {
    val name: String get() = path.substringAfterLast('/')
}

/** How the selected folders are ordered. [MANUAL]: dragged into an order of the user's own. */
enum class FolderSort { PICKED, NAME_ASC, NAME_DESC, MANUAL }

/**
 * The folder step: the universal folders (as stored in Settings, changed here only on Save) and the folders picked for
 * this session. Each folder is in one list only. Pure rules; the view model stores and starts.
 */
@Suppress("TooManyFunctions") // One function per user action on the folder step.
data class FolderStepState(
    /** The universal folders as shown, with any unsaved changes. */
    val universal: List<StepFolder> = emptyList(),
    /** Folders picked for this session. */
    val selected: List<StepFolder> = emptyList(),
    val sort: FolderSort = FolderSort.PICKED,
    /** The universal folders as stored, to tell whether there is anything to save. */
    val storedUniversal: List<String> = emptyList(),
    private val nextPick: Int = 0,
) {
    /** The universal list differs from the stored one: Save is offered. */
    val universalChanged: Boolean get() = universal.map { it.path } != storedUniversal

    /** Nothing ticked: starting is "Skip", a session without folders (any can be added while swiping). */
    val nothingTicked: Boolean get() = universal.none { it.ticked } && selected.none { it.ticked }

    private fun has(path: String) = universal.any { it.path == path } || selected.any { it.path == path }

    /** The stored universal folders changed: shown at once unless the user has unsaved changes (ticks are kept). */
    fun withStoredUniversal(paths: List<String>): FolderStepState {
        if (universalChanged) return copy(storedUniversal = paths)
        val ticked = universal.filter { it.ticked }.map { it.path }.toSet()
        val shown = paths.filter { path -> selected.none { it.path == path } }
        return copy(universal = shown.map { StepFolder(it, ticked = it in ticked) }, storedUniversal = paths)
    }

    /** Folders from the picker join the selected ones, ticked; one already offered (in either list) is ticked. */
    fun add(paths: List<String>): FolderStepState {
        val offered = paths.filter { has(it) }.toSet()
        var state = copy(
            universal = universal.map { if (it.path in offered) it.copy(ticked = true) else it },
            selected = selected.map { if (it.path in offered) it.copy(ticked = true) else it },
        )
        paths.distinct().filterNot { it in offered }.forEach { path ->
            val folder = StepFolder(path, ticked = true, picked = state.nextPick)
            state = state.copy(selected = state.placed(folder, manualAtTop = false), nextPick = state.nextPick + 1)
        }
        return state
    }

    fun toggle(path: String) = copy(
        universal = universal.map { if (it.path == path) it.copy(ticked = !it.ticked) else it },
        selected = selected.map { if (it.path == path) it.copy(ticked = !it.ticked) else it },
    )

    /** Ticks ([ticked]) or unticks every folder of one list: the universal ones, or the selected ones. */
    fun tickAll(universal: Boolean, ticked: Boolean): FolderStepState = if (universal) {
        copy(universal = this.universal.map { it.copy(ticked = ticked) })
    } else {
        copy(selected = selected.map { it.copy(ticked = ticked) })
    }

    /** The list has folders and every one is ticked: its bar offers "Unselect all". */
    fun allTicked(universal: Boolean): Boolean = (if (universal) this.universal else selected).let { list ->
        list.isNotEmpty() && list.all { it.ticked }
    }

    /** Takes [path] off the screen (a universal one stops being universal when saved). */
    fun remove(path: String) = copy(
        universal = universal.filterNot { it.path == path },
        selected = selected.filterNot { it.path == path },
    )

    /** A selected folder becomes universal, at the end (saved with Save). */
    fun star(path: String): FolderStepState {
        val folder = selected.firstOrNull { it.path == path } ?: return this
        return copy(selected = selected - folder, universal = universal + folder)
    }

    /** A universal folder stops being one and joins the selected folders in their order (at the top if dragged). */
    fun unstar(path: String): FolderStepState {
        val folder = universal.firstOrNull { it.path == path } ?: return this
        val moved = folder.copy(picked = nextPick)
        return copy(
            universal = universal - folder,
            selected = placed(moved, manualAtTop = true),
            nextPick = nextPick + 1,
        )
    }

    /** The universal folders in the order [paths] (a drag). */
    fun reorderUniversal(paths: List<String>) = copy(universal = arranged(universal, paths))

    /** The selected folders in the order [paths] (a drag): the order becomes the user's own. */
    fun reorderSelected(paths: List<String>): FolderStepState {
        val order = arranged(selected, paths)
        return if (order == selected) this else copy(selected = order, sort = FolderSort.MANUAL)
    }

    fun sort(by: FolderSort) = copy(sort = by, selected = sorted(selected, by))

    /** The universal list as shown is now stored. */
    fun saved() = copy(storedUniversal = universal.map { it.path })

    /** The new session's folders: exactly the ticked ones, universal ones at [placement] (nothing ticked: none). */
    fun sessionPaths(placement: UniversalPlacement): List<String> {
        val universalPaths = universal.filter { it.ticked }.map { it.path }
        val own = selected.filter { it.ticked }.map { it.path }
        return when (placement) {
            UniversalPlacement.START -> universalPaths + own
            UniversalPlacement.END -> own + universalPaths
        }
    }

    private fun placed(folder: StepFolder, manualAtTop: Boolean): List<StepFolder> = when (sort) {
        FolderSort.MANUAL -> if (manualAtTop) listOf(folder) + selected else selected + folder
        else -> sorted(selected + folder, sort)
    }

    private companion object {
        fun sorted(folders: List<StepFolder>, by: FolderSort): List<StepFolder> = when (by) {
            FolderSort.PICKED -> folders.sortedBy { it.picked }
            FolderSort.NAME_ASC -> folders.sortedWith(byName)
            FolderSort.NAME_DESC -> folders.sortedWith(byName.reversed())
            FolderSort.MANUAL -> folders
        }

        val byName: Comparator<StepFolder> = compareBy<StepFolder>({ it.name.lowercase() }, { it.path })

        /** [folders] in the order of [paths]; any not named keep their place after them. */
        fun arranged(folders: List<StepFolder>, paths: List<String>): List<StepFolder> {
            val byPath = folders.associateBy { it.path }
            return paths.mapNotNull { byPath[it] } + folders.filter { it.path !in paths }
        }
    }
}

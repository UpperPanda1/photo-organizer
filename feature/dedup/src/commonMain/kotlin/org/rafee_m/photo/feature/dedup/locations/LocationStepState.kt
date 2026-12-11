package org.rafee_m.photo.feature.dedup.locations

/** A predefined search location offered in a new scan. */
data class StepLocation(val path: String, val ticked: Boolean = false) {
    val name: String get() = path.substringAfterLast('/')
}

/** What the step's button does: check what was picked only (Skip), check with ticked locations, or nothing yet. */
enum class StartButton { SKIP, FIND, NOTHING }

/**
 * The new scan's step: the predefined search locations as stored in Settings (unticked at first), with the user's
 * unsaved changes (folders added or removed here); [stored] tells whether there is anything to Save. Ticks are this
 * scan's choice, never saved. Pure rules; the view model stores and starts.
 */
data class LocationStepState(
    val locations: List<StepLocation> = emptyList(),
    val stored: List<String> = emptyList(),
    /** The stored list has arrived (until then nothing is shown, not an empty list). */
    val read: Boolean = false,
) {
    /** The list differs from the stored one: Save is offered. */
    val changed: Boolean get() = locations.map { it.path } != stored

    /** There are locations and every one is ticked: the bar offers "Unselect all". */
    val allTicked: Boolean get() = locations.isNotEmpty() && locations.all { it.ticked }

    /** The stored list changed: shown at once unless the user has unsaved changes (ticks are kept). */
    fun withStored(paths: List<String>): LocationStepState {
        if (read && changed) return copy(stored = paths)
        val ticked = locations.filter { it.ticked }.map { it.path }.toSet()
        return LocationStepState(paths.map { StepLocation(it, ticked = it in ticked) }, stored = paths, read = true)
    }

    /** Folders from the picker join at the end, ticked; one already offered is ticked. */
    fun add(paths: List<String>): LocationStepState {
        val offered = locations.map { it.path }.toSet()
        val ticked = locations.map { if (it.path in paths) it.copy(ticked = true) else it }
        return copy(locations = ticked + paths.distinct().filterNot { it in offered }.map { StepLocation(it, true) })
    }

    fun toggle(path: String) =
        copy(locations = locations.map { if (it.path == path) it.copy(ticked = !it.ticked) else it })

    /** Takes [path] off the list (stored with Save). */
    fun remove(path: String) = copy(locations = locations.filterNot { it.path == path })

    fun tickAll(ticked: Boolean) = copy(locations = locations.map { it.copy(ticked = ticked) })

    /** The list as shown is now stored. */
    fun saved() = copy(stored = locations.map { it.path })

    /** What the scan checks: [picked], then the ticked locations, each once. */
    fun sources(picked: List<String>): List<String> =
        (picked + locations.filter { it.ticked }.map { it.path }).distinct()

    fun startButton(picked: List<String>): StartButton = when {
        locations.any { it.ticked } -> StartButton.FIND
        picked.isNotEmpty() -> StartButton.SKIP
        else -> StartButton.NOTHING
    }
}

/** A scan's name: its first folder (or file), and how many more it checks. */
fun scanName(sources: List<String>): String {
    val first = sources.first().substringAfterLast('/')
    return if (sources.size == 1) first else "$first +${sources.size - 1}"
}

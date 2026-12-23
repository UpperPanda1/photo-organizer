package org.rafee_m.photo.core.batch

/** Rename the file at [from] to [to]: nothing is at [to] when the steps before it are done. */
data class RenameStep(val from: String, val to: String)

/**
 * Orders the renames of [plan] so that every target is free when its turn comes. As all targets differ, each rename
 * waits for at most one other: chains run from their free end, and a circle (two photos swapping names) is opened by
 * moving one photo to a [temporary] name first. So does a change of letter case, where old and new name are one file.
 *
 * Temporary names are visible and keep the type: Android would drop a hidden or typeless file from its media index.
 */
internal fun renameSteps(
    plan: RenamePlan,
    temporary: (number: Int, extension: String) -> String,
): List<RenameStep> {
    val moves = plan.items.filter { it.changes }.flatMap { item ->
        val folder = item.file.folder
        (listOf(item.file.name to item.newName) + item.followers).filter { (old, new) -> old != new }
            .map { (old, new) -> RenameStep("$folder/$old", "$folder/$new") }
    }
    val bySource = HashMap<String, Int>(moves.size * 2)
    moves.forEachIndexed { index, move -> bySource[nameKey(move.from)] = index }
    val steps = ArrayList<RenameStep>(moves.size)
    val seen = BooleanArray(moves.size)
    var parked = 0
    for (first in moves.indices) {
        val waiting = ArrayList<Int>()
        var current: Int? = first
        while (current != null && !seen[current]) {
            seen[current] = true
            waiting += current
            current = bySource[nameKey(moves[current].to)]
        }
        // Back at one of this chain: a circle, opened there. (Seen in an earlier chain: that name is free by now.)
        val opened = current?.takeIf { it in waiting }
        var parkedAt = ""
        if (opened != null) {
            val from = moves[opened].from
            val folder = from.substringBeforeLast('/')
            val name = from.substringAfterLast('/')
            parkedAt = "$folder/" + temporary(++parked, name.substring(stemOf(name).length))
            steps += RenameStep(from, parkedAt)
        }
        for (index in waiting.asReversed()) {
            steps += if (index == opened) RenameStep(parkedAt, moves[index].to) else moves[index]
        }
    }
    return steps
}

package org.rafee_m.photo.core.batch

/**
 * How to give the files of a batch their first names back. [left]: files that cannot have theirs, from the name they
 * have now to the one they had first.
 */
data class WayBack(val steps: List<RenameStep>, val left: List<RenameStep>)

/**
 * Plans the way back after the steps [done], the first ones of a batch or all of them, those of an earlier way back
 * included. It is worked out anew rather than run backwards, since files may have been deleted, edited or added in
 * the meantime: running a swap backwards without one of its photos would leave the other at its temporary name.
 *
 * [canMove]: the file at this path is still the one that was renamed. One that was edited or replaced since keeps its
 * name, and so does a file whose first name is taken ([isTaken]) by one that stays. Only a file at a temporary name
 * always moves, to its first name with a number if need be. [tag]: as in [RenameBatch.steps].
 */
fun wayBack(
    done: List<RenameStep>,
    tag: String,
    canMove: (path: String) -> Boolean,
    isTaken: (path: String) -> Boolean,
): WayBack {
    fun isTemporary(path: String) = path.substringAfterLast('/').startsWith(temporaryStart(tag))
    val moves = whereFilesAre(done).filter { it.from != it.to }.map { RenameStep(from = it.to, to = it.from) }
    val going = LinkedHashMap<String, RenameStep>()
    val left = ArrayList<RenameStep>()
    for (move in moves) {
        when {
            canMove(move.from) || (isTemporary(move.from) && isTaken(move.from)) -> going[nameKey(move.from)] = move
            isTaken(move.from) -> left += move
            // Nothing there: deleted since.
        }
    }
    // A file that stays keeps the name that another one, waiting for it, wanted back; and so on along the chain.
    val byTarget = going.values.associateBy { nameKey(it.to) }
    val blocked = ArrayDeque(going.values.filter { nameKey(it.to) !in going && isTaken(it.to) })
    while (blocked.isNotEmpty()) {
        val move = blocked.removeFirst()
        going -= nameKey(move.from)
        left += move
        if (!isTemporary(move.from)) byTarget[nameKey(move.from)]?.let(blocked::addLast)
    }
    val targets = going.values.mapTo(HashSet()) { nameKey(it.to) }
    fun isFree(path: String) = !isTaken(path) && nameKey(path) !in targets
    for (move in left.filter { isTemporary(it.from) }) {
        val numbered = generateSequence(2) { it + 1 }.map { withNumber(move.to, it) }.first(::isFree)
        going[nameKey(move.from)] = move.copy(to = numbered)
        targets += nameKey(numbered)
    }
    val steps = inSafeOrder(going.values.toList()) { folder, number, extension ->
        temporaryName(tag, number, extension) { !isFree("$folder/$it") }
    }
    return WayBack(steps, left)
}

/** Each file the steps [done] touched, from its first path to where it is now (the same after a complete undo). */
fun whereFilesAre(done: List<RenameStep>): List<RenameStep> {
    val files = LinkedHashMap<String, RenameStep>()
    for (step in done) {
        val first = files.remove(nameKey(step.from))?.from ?: step.from
        files[nameKey(step.to)] = RenameStep(first, step.to)
    }
    return files.values.toList()
}

/**
 * How many of [steps] were carried out when the app was cut off, knowing that the first [saved] were: read from the
 * storage. [isAt]: the file that the step with this number renames is at this path.
 *
 * A step counts only when its file is found further on, so files on a card taken out are not taken for renamed. A
 * change of letter case looks the same before and after. It counts when a later step was carried out, else it is done
 * once more, which harms nothing. Two photos of one size and second that traded names are not told apart from two that
 * did not yet: they would trade again.
 */
fun stepsDone(steps: List<RenameStep>, saved: Int, isAt: (path: String, step: Int) -> Boolean): Int {
    val byStart = HashMap<String, Int>()
    for (index in saved until steps.size) byStart[nameKey(steps[index].from)] = index
    var done = saved
    var at = saved
    while (at < steps.size) {
        val step = steps[at]
        val further = byStart[nameKey(step.to)]?.takeIf { it > at }?.let { steps[it].to }
        // A new name is free until its step's turn, so a file there is enough, also when others look just like it.
        val moved = isAt(step.to, at)
        val here = !moved && isAt(step.from, at)
        when {
            moved || (!here && further != null && isAt(further, at)) -> done = ++at
            // By way of a temporary name and back, one right after the other.
            here && further != null && nameKey(further) == nameKey(step.from) -> at += 2
            else -> break
        }
    }
    return done
}

private fun withNumber(path: String, number: Int): String {
    val ending = endingOf(path.substringAfterLast('/'))
    return path.removeSuffix(ending) + SameNameStyle.UNDERSCORE.before + number + ending
}

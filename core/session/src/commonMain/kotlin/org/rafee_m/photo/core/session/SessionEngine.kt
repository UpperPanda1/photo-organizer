package org.rafee_m.photo.core.session

/** What must be written to storage since the last [SessionEngine.drainChanges]. */
data class SessionChanges(
    /** Items whose decision changed, in their latest state. */
    val items: List<SessionItem>,
    /** Every item id in its new position, or null when the order did not change. */
    val order: List<Long>?,
    val cursor: Int,
)

/**
 * The rules of one swipe session, held in memory: which item is current, what was decided, and undo.
 *
 * Costs: decide, skip, undo and the counters are O(1) apart from finding the next undecided item, which is
 * one step on a forward pass and at most one walk over the list per pass afterwards.
 * Not thread-safe: use from one thread (the UI thread).
 *
 * @param cursor index of the current item as last saved; corrected if it no longer points at an undecided item.
 * @param undoLimit how many actions can be undone; older ones are forgotten. The undo log is never saved.
 * @param order the session's order (see [resort]): where an item that becomes undecided again belongs.
 */
@Suppress("TooManyFunctions") // One function per user action plus saving; splitting would scatter one state.
class SessionEngine(
    items: List<SessionItem>,
    cursor: Int = 0,
    private val undoLimit: Int = DEFAULT_UNDO_LIMIT,
    private var order: SortOrder = SortOrder(),
) {
    private val items = items.toMutableList()
    private val undoLog = ArrayDeque<UndoEntry>()
    private val changed = LinkedHashMap<Long, SessionItem>()
    private var orderChanged = false
    private var savedCursor: Int

    /**
     * Index of the current item, or [size] when no undecided item is left. Normally an undecided item; a decided one
     * while it is reopened from the preview strip ([isRevisiting]).
     */
    var cursor: Int = 0
        private set

    /**
     * While a decided item is reopened: the id of the item to go back to afterwards, or null for "the first
     * undecided item" (the session was finished when it was reopened).
     */
    private var returnTo: Long? = null

    /** Item count and total size per decision, kept up to date on every change. */
    val totals = SessionTotals()

    val size: Int get() = items.size
    val current: SessionItem? get() = items.getOrNull(cursor)
    val isFinished: Boolean get() = cursor >= items.size
    val canUndo: Boolean get() = undoLog.isNotEmpty()

    /** True while the current item is a decided one reopened from the preview strip (see [jumpTo]). */
    val isRevisiting: Boolean get() = current.let { it != null && !it.isUndecided() }

    init {
        items.forEach { totals.add(it, +1) }
        val start = cursor.coerceIn(0, items.size)
        this.cursor = if (items.getOrNull(start).isUndecided()) start else nextUndecided(after = start - 1)
        savedCursor = cursor
    }

    fun itemAt(index: Int): SessionItem = items[index]

    /**
     * Up to [limit] undecided items that will be shown after the current one, in that order (wrapping round
     * to earlier skips like [decide] and [skip] do). Used to preload the next cards.
     */
    fun upcoming(limit: Int): List<SessionItem> {
        val result = ArrayList<SessionItem>(limit)
        // While an item is reopened, the next card is the one to return to.
        val from = if (isRevisiting) {
            resumeIndex().also { if (it < items.size && limit > 0) result += items[it] }
        } else {
            cursor
        }
        if (from >= items.size) return result
        for (step in 1 until items.size) {
            if (result.size == limit) break
            val item = items[(from + step).mod(items.size)]
            if (item.isUndecided()) result += item
        }
        return result
    }

    /**
     * Records [decision] for the current item and moves on: to the next undecided item, or, for a reopened item, back
     * to where the user was. Returns false when there is no current item.
     */
    fun decide(decision: Decision, targetFolderId: Long? = null): Boolean {
        require(decision != Decision.UNDECIDED) { "Use skip() to leave an item undecided" }
        require((decision == Decision.MOVE) == (targetFolderId != null)) { "A folder is needed exactly for MOVE" }
        val item = current ?: return false
        val reopened = !item.isUndecided()
        remember(item)
        replace(cursor, item.copy(decision = decision, targetFolderId = targetFolderId))
        cursor = if (reopened) resumeIndex() else nextUndecided(after = cursor)
        returnTo = null
        return true
    }

    /**
     * Leaves the current item undecided and moves to the next undecided one (wrapping round to earlier skips).
     * A reopened item is made undecided again, moves to its place in the order, and the deck goes back to where the
     * user was.
     */
    fun skip(): Boolean {
        val item = current
        return when {
            item == null -> false
            !item.isUndecided() -> {
                remember(item)
                replace(cursor, item.copy(decision = Decision.UNDECIDED, targetFolderId = null))
                placeInOrder(cursor)
                cursor = resumeIndex()
                returnTo = null
                true
            }
            else -> {
                val next = nextUndecided(after = cursor)
                val moves = next != cursor
                if (moves) {
                    remember(item)
                    cursor = next
                }
                moves
            }
        }
    }

    /**
     * Makes the item at [index] the current one (preview strip). An undecided item simply becomes current. A decided
     * one is reopened: it can be decided again ([decide], or [skip] to make it undecided), and then the deck goes
     * back to the item that was current before (kept when another decided item is reopened in between). Not an
     * undoable action.
     */
    fun jumpTo(index: Int): Boolean {
        val target = items.getOrNull(index)
        if (target == null || index == cursor) return false
        returnTo = when {
            target.isUndecided() -> null
            isRevisiting -> returnTo
            else -> current?.id
        }
        cursor = index
        return true
    }

    /** Reverts the latest decide or skip and returns to that item (reopened again if it was reopened then). */
    fun undo(): Boolean {
        val entry = undoLog.removeLastOrNull() ?: return false
        // Making a reopened item undecided can have moved it (placeInOrder), and with it the items in between.
        val at = if (items.getOrNull(entry.index)?.id == entry.before.id) {
            entry.index
        } else {
            items.indexOfFirst { it.id == entry.before.id }
        }
        replace(at, entry.before)
        cursor = at
        returnTo = entry.returnTo
        return true
    }

    private fun remember(item: SessionItem) {
        undoLog.addLast(UndoEntry(cursor, item, returnTo))
        if (undoLog.size > undoLimit) undoLog.removeFirst()
    }

    /** Where the deck goes after a reopened item: the item to return to, or the first undecided one. O(items). */
    private fun resumeIndex(): Int {
        val at = returnTo?.let { id -> items.indexOfFirst { it.id == id } } ?: -1
        return if (at >= 0 && items[at].isUndecided()) at else nextUndecided(after = -1)
    }

    /** The position worth saving: while an item is reopened, the one a restart should resume at. */
    private val savePosition: Int get() = if (isRevisiting) resumeIndex() else cursor

    /**
     * Changes the decision of any item (review screen). Forgets the undo log, because its entries describe a
     * sequence of swipes that this edit is not part of. An item made undecided again moves to its place in the
     * current order (see [placeInOrder]); the current item stays current while it is undecided.
     */
    fun setDecision(index: Int, decision: Decision, targetFolderId: Long? = null) {
        require((decision == Decision.MOVE) == (targetFolderId != null)) { "A folder is needed exactly for MOVE" }
        val currentId = current?.id
        replace(index, items[index].copy(decision = decision, targetFolderId = targetFolderId))
        undoLog.clear()
        returnTo = null
        if (decision == Decision.UNDECIDED) placeInOrder(index)
        keepCurrent(currentId)
    }

    /** After a review edit: the item [currentId] stays current while undecided, else the next undecided one. */
    private fun keepCurrent(currentId: Long?) {
        val currentAt = items.indexOfFirst { it.id == currentId }
        cursor = when {
            currentAt >= 0 && items[currentAt].isUndecided() -> currentAt
            currentAt >= 0 -> nextUndecided(after = currentAt - 1)
            else -> nextUndecided(after = -1)
        }
    }

    /**
     * Changes the decision of every item in [ids] at once (review's batch selection), like [setDecision] for each of
     * them but in one pass: items made undecided again are merged into the other undecided items in the current order
     * together, O(items + k log k) for k of them, instead of one O(items) placement each (same result). With no other
     * undecided item left they are sorted in their own places, like [resort]. Forgets the undo log.
     */
    fun setDecisions(ids: Set<Long>, decision: Decision, targetFolderId: Long? = null) {
        require((decision == Decision.MOVE) == (targetFolderId != null)) { "A folder is needed exactly for MOVE" }
        val currentId = current?.id
        items.indices.forEach { i ->
            if (items[i].id in ids) replace(i, items[i].copy(decision = decision, targetFolderId = targetFolderId))
        }
        undoLog.clear()
        returnTo = null
        if (decision == Decision.UNDECIDED) placeAllInOrder(ids)
        keepCurrent(currentId)
    }

    /**
     * Makes every item set to move into [folderId] undecided again (the folder was removed from the session), each
     * in its place in the order; the current item stays current. Returns how many there were. One pass, like
     * [setDecisions]: O(items + moved log moved).
     */
    fun undecideMovesTo(folderId: Long): Int {
        val ids = items.filter { it.decision == Decision.MOVE && it.targetFolderId == folderId }
            .mapTo(HashSet()) { it.id }
        if (ids.isNotEmpty()) setDecisions(ids, Decision.UNDECIDED)
        return ids.size
    }

    /** How many items are set to move into [folderId]. O(items). */
    fun movesTo(folderId: Long): Int = items.count { it.decision == Decision.MOVE && it.targetFolderId == folderId }

    /**
     * Moves the undecided item at [index] in front of the first other undecided item that comes after it in the
     * session's [order], or behind the last one. Decided items keep their order (they shift by one place at most).
     * An item decided before a re-sort sat where the old order put it; without this it would come back out of
     * order. Undo needs none of this: [resort] clears the undo log, so an undone item was decided in the current
     * order. A random order has no place for an item, so it stays where it is. O(items).
     */
    private fun placeInOrder(index: Int) {
        if (order.field == SortField.RANDOM) return
        val item = items[index]
        val comparator = order.comparator()
        val others = items.indices.filter { it != index && items[it].isUndecided() }
        if (others.isEmpty()) return
        val before = others.firstOrNull { comparator.compare(item, items[it]) < 0 }
        items.removeAt(index)
        val target = when {
            before == null -> others.last().let { if (it > index) it else it + 1 }
            before > index -> before - 1
            else -> before
        }
        items.add(target, item)
        if (target != index) orderChanged = true
    }

    /**
     * [placeInOrder] for all the (undecided) items in [moved] at once. The other undecided items are already in the
     * current order, so the moved ones, sorted, are merged into them: each goes in front of the first other undecided
     * item that sorts after it, or behind the last one; decided items keep their order. With no other undecided item
     * the moved ones are sorted within their own places (one by one would depend on the order of the calls). Random
     * order: everything stays where it is.
     */
    private fun placeAllInOrder(moved: Set<Long>) {
        if (order.field == SortField.RANDOM) return
        val comparator = order.comparator()
        val rest = items.filter { it.id !in moved }
        val lastOther = rest.indexOfLast { it.isUndecided() }
        if (lastOther < 0) {
            sortInPlace(moved, comparator)
            return
        }
        val pending = ArrayDeque(items.filter { it.id in moved }.sortedWith(comparator))
        val placed = ArrayList<SessionItem>(items.size)
        rest.forEachIndexed { i, item ->
            while (item.isUndecided() && pending.isNotEmpty() && comparator.compare(pending.first(), item) < 0) {
                placed += pending.removeFirst()
            }
            placed += item
            if (i == lastOther) {
                placed += pending
                pending.clear()
            }
        }
        if (placed != items) {
            items.clear()
            items.addAll(placed)
            orderChanged = true
        }
    }

    /** Sorts the items in [ids] by [comparator] within the positions they hold; the others stay. */
    private fun sortInPlace(ids: Set<Long>, comparator: Comparator<SessionItem>) {
        val slots = items.indices.filter { items[it].id in ids }
        val sorted = slots.map { items[it] }.sortedWith(comparator)
        if (sorted == slots.map { items[it] }) return
        slots.forEachIndexed { i, slot -> items[slot] = sorted[i] }
        orderChanged = true
    }

    /**
     * Re-orders the undecided items only: decided items keep their positions and the undecided ones are
     * redistributed over the remaining positions in the new [order]. Forgets the undo log.
     */
    fun resort(order: SortOrder, seed: Long) {
        this.order = order
        val slots = items.indices.filter { items[it].isUndecided() }
        val sorted = slots.map { items[it] }.sortedFor(order, seed)
        slots.forEachIndexed { i, slot -> items[slot] = sorted[i] }
        orderChanged = true
        undoLog.clear()
        returnTo = null
        cursor = slots.firstOrNull() ?: items.size
    }

    /**
     * Starts the session again: every item undecided (folder choices too), all of them in [order] (with the session's
     * [seed], so a random order comes back as it started), the first one current. Forgets the undo log. O(items log
     * items).
     */
    fun restart(order: SortOrder, seed: Long) {
        items.indices.forEach { replace(it, items[it].copy(decision = Decision.UNDECIDED, targetFolderId = null)) }
        this.order = order
        val sorted = items.sortedFor(order, seed)
        items.clear()
        items.addAll(sorted)
        orderChanged = true
        undoLog.clear()
        returnTo = null
        cursor = 0
    }

    /**
     * Drops items whose decision has been applied (deleted or moved on disk). Positions after them shift, so the
     * undo log is cleared; the current item stays current if it is still there. O(items).
     */
    fun remove(ids: Set<Long>) {
        if (ids.isEmpty()) return
        val currentId = current?.id
        items.filter { it.id in ids }.forEach { totals.add(it, -1) }
        items.removeAll { it.id in ids }
        ids.forEach { changed.remove(it) }
        undoLog.clear()
        returnTo = null
        val kept = items.indexOfFirst { it.id == currentId }
        cursor = if (kept >= 0) kept else nextUndecided(after = -1)
    }

    /** Hands over everything that changed since the last call, for one batched write. */
    fun drainChanges(): SessionChanges {
        val result = SessionChanges(
            items = changed.values.toList(),
            order = if (orderChanged) items.map { it.id } else null,
            cursor = savePosition,
        )
        changed.clear()
        orderChanged = false
        savedCursor = result.cursor
        return result
    }

    /**
     * Puts changes that were handed out by [drainChanges] but could not be written back into the queue, so the
     * next save includes them. Items keep their current (possibly newer) state.
     */
    fun markUnsaved(changes: SessionChanges) {
        if (changes.items.isNotEmpty()) {
            val ids = changes.items.mapTo(HashSet()) { it.id }
            items.forEach { if (it.id in ids && it.id !in changed) changed[it.id] = it }
        }
        if (changes.order != null) orderChanged = true
        savedCursor = NOT_SAVED
    }

    /** True when [drainChanges] would return something worth writing. */
    val hasChanges: Boolean get() = changed.isNotEmpty() || orderChanged || savePosition != savedCursor

    /** First undecided index after [after], wrapping round; [size] when none is left. */
    private fun nextUndecided(after: Int): Int {
        for (step in 1..items.size) {
            val index = (after + step).mod(items.size)
            if (items[index].isUndecided()) return index
        }
        return items.size
    }

    private fun replace(index: Int, item: SessionItem) {
        val old = items[index]
        if (old == item) return
        totals.add(old, -1)
        totals.add(item, +1)
        items[index] = item
        changed[item.id] = item
    }

    /** [returnTo] as it was before the action, so undoing a re-decision reopens the item again. */
    private class UndoEntry(val index: Int, val before: SessionItem, val returnTo: Long?)

    companion object {
        const val DEFAULT_UNDO_LIMIT = 50
        private const val NOT_SAVED = -1
    }
}

/** Running totals per decision. Read-only for callers; only [SessionEngine] updates them. */
class SessionTotals internal constructor() {
    private val counts = IntArray(Decision.entries.size)
    private val bytes = LongArray(Decision.entries.size)

    fun count(decision: Decision): Int = counts[decision.ordinal]

    fun bytes(decision: Decision): Long = bytes[decision.ordinal]

    internal fun add(item: SessionItem, sign: Int) {
        counts[item.decision.ordinal] += sign
        bytes[item.decision.ordinal] += sign * item.sizeBytes
    }
}

private fun SessionItem?.isUndecided() = this?.decision == Decision.UNDECIDED

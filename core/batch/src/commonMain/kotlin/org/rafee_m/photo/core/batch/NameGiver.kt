package org.rafee_m.photo.core.batch

/** Gives each draft a stem that is free in its folder. About one look-up per photo, however many names clash. */
internal class NameGiver(private val rule: RenameRule, private val drafts: List<Draft>) {
    /** Stems given in this plan, per folder. */
    private val given = HashMap<Folder, HashSet<String>>()

    fun giveNames() {
        val moving = drafts.filterNot { it.keepsName }
        if (rule.pattern.usesNumber) number(moving) else nameOnce(moving)
    }

    /** Files that keep their name occupy it. A copy may find its old name taken where it goes. */
    private fun startAgain() {
        given.clear()
        drafts.filter { it.keepsName }.forEach { draft ->
            if (draft.group.place.isForCopies) {
                val old = stemOf(draft.group.lead.name)
                val style = rule.sameName
                val numbered = generateSequence(2) { it + 1 }.map { old + style.before + it + style.after }
                give(draft, (sequenceOf(old) + numbered).first { isFree(it, draft) })
            } else {
                taken(draft) += draft.group.currentKeys
            }
        }
    }

    private fun taken(draft: Draft) = given.getOrPut(draft.group.place) { HashSet() }

    /**
     * Free for this group: not given yet, and not the name of a file outside the batch, except of one that already
     * shares the group's name (a raw file that was not selected must not force "_2" on its JPEG). A copy shares none.
     */
    private fun isFree(stem: String, draft: Draft): Boolean {
        val key = nameKey(stem)
        val place = draft.group.place
        return key !in taken(draft) &&
            (key !in place.otherStems || (key in draft.group.currentKeys && !place.isForCopies)) &&
            (place.otherNames.isEmpty() || draft.keysWith(stem).none { it in place.otherNames })
    }

    private fun give(draft: Draft, stem: String) {
        draft.stem = stem
        taken(draft) += nameKey(stem)
    }

    /** Numbers in order, passing over those already in use. */
    private fun number(moving: List<Draft>) {
        var digits = 1
        while (true) {
            startAgain()
            val largest = numberWith(digits, moving)
            // The largest number decides the digits of all, and is known only at the end: at most a few rounds.
            if (largest.toString().length <= digits) return
            digits = largest.toString().length
        }
    }

    /** Returns the largest number given where the batch decides the digits, else 0. */
    private fun numberWith(digits: Int, moving: List<Draft>): Long {
        val next = HashMap<Any?, Int>()
        // Where the search for a free number got to, per name without its number: never searched twice.
        val searched = HashMap<Pair<Folder, String>, Int>()
        val auto = rule.pattern.parts.any { it is NamePart.Number && it.digits == NamePart.AUTO_DIGITS }
        var largest = 0L
        for (draft in moving) {
            val name = draft.newName
            val template = draft.group.place to name.template
            var place = maxOf(next[draft.restartKey] ?: 0, searched[template] ?: 0)
            var stem = name.at(place, digits, draft.room)
            while (!isFree(stem, draft)) stem = name.at(++place, digits, draft.room)
            give(draft, stem)
            next[draft.restartKey] = place + 1
            searched[template] = place + 1
            if (auto) largest = maxOf(largest, name.largestNumber(place))
            if (name.at(place, digits, Int.MAX_VALUE) != stem) draft.notes += RenameNote.SHORTENED
        }
        return largest
    }

    /** The first photo gets the name itself, the others "_2", "_3" and so on. */
    private fun nameOnce(moving: List<Draft>) {
        val wanted = HashMap<Draft, String>()
        for (draft in moving) {
            val stem = draft.newName.at(0, 0, draft.room)
            if (stem.isEmpty()) {
                draft.keepsName = true
                draft.notes += RenameNote.EMPTY_NAME
            } else {
                wanted[draft] = stem
                if (draft.newName.at(0, 0, Int.MAX_VALUE) != stem) draft.notes += RenameNote.SHORTENED
            }
        }
        startAgain()
        val open = moving.filter { it in wanted }.toMutableList()
        // Who has the name already keeps it, and then who has it with a number: renaming twice changes nothing. Every
        // name asked for is given before a number is added to any, so no "a_2" is taken from a photo that wants it.
        open.removeAll { draft -> keepIfNamed(draft, wanted.getValue(draft)) { it == null } }
        open.removeAll { draft ->
            val stem = wanted.getValue(draft)
            isFree(stem, draft).also { free -> if (free) give(draft, stem) }
        }
        open.removeAll { draft -> keepIfNamed(draft, wanted.getValue(draft)) { it != null && it >= 2 } }
        val next = HashMap<Pair<Folder, String>, Int>()
        for (draft in open) {
            val key = draft.group.place to nameKey(wanted.getValue(draft))
            var number = next[key] ?: 2
            var candidate = withNumber(draft, number)
            while (!isFree(candidate, draft)) candidate = withNumber(draft, ++number)
            give(draft, candidate)
            next[key] = number + 1
        }
    }

    /**
     * Lets a photo keep the name it has when that is [wanted] with a number added that [accepts] (null: none).
     */
    private fun keepIfNamed(draft: Draft, wanted: String, accepts: (Int?) -> Boolean): Boolean {
        val stem = draft.group.currentKeys.first()
        val style = rule.sameName
        val key = nameKey(wanted)
        val number = stem.removePrefix(key).removePrefix(style.before).removeSuffix(style.after).toIntOrNull()
        val isWanted = stem == key || (number != null && stem == "$key${style.before}$number${style.after}")
        val keeps = isWanted && accepts(number.takeIf { stem != key }) && isFree(stem, draft)
        if (keeps) give(draft, if (stem == key || number == null) wanted else withNumber(draft, number))
        return keeps
    }

    private fun withNumber(draft: Draft, number: Int): String {
        val added = "${rule.sameName.before}$number${rule.sameName.after}"
        draft.notes += RenameNote.SAME_NAME
        return draft.newName.at(0, 0, draft.room - added.length).trimEnd() + added
    }
}

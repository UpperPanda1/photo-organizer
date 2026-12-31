package org.rafee_m.photo.core.batch

import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A random rename in two folders whose names are chosen to collide, and what must hold for every one. */
class RandomCase(private val random: Random) {
    val rule = RenameRule(
        pattern = pattern(Patterns.random(random)),
        replacements = List(random.nextInt(2)) { Replacement(pick("a", "_2", "1"), pick("", "b", "2")) },
        order = RenameOrder(OrderBy.entries.random(random), random.nextBoolean(), random.nextBoolean()),
        restart = NumberRestart.entries.random(random),
        letterCase = LetterCase.entries.random(random),
        noDate = NoDate.entries.random(random),
        sameName = SameNameStyle.entries.random(random),
        lowercaseExtension = random.nextBoolean(),
    )
    val paths = List(random.nextInt(1, 14)) { "${Stems.random(random)}.${Extensions.random(random)}" }
        .distinctBy(::oneFile).map { pick(DIR, "/sd/Cats") + "/" + it }
    val others: List<String>
    val files: List<RenameFile>
    val leftOut: Set<String>

    init {
        val (chosen, left) = paths.partition { isListed(extensionOf(it)) && random.nextInt(4) > 0 }
        others = left
        files = chosen.map { path ->
            val at = if (random.nextInt(4) == 0) null else random.nextInt(4) * 40_000
            photo(path.name, at, path.folder, modified = random.nextLong(9_000))
        }
        val some = random.nextBoolean()
        leftOut = files.map { it.path }.filter { some && random.nextInt(4) == 0 }.toSet()
    }

    fun check() {
        val batch = batch(files, others)
        val plan = batch.plan(rule, leftOut)
        val steps = batch.steps(plan, "t")
        val storage = FakeStorage(paths)
        val start = storage.places()

        steps.forEach(storage::run)

        val places = expectedPlaces(plan)
        assertEquals(places, storage.places())
        plan.items.forEach(::checkName)
        plan.items.filter { it.file.path in leftOut }.forEach { assertTrue(it.leftOut && !it.changes, it.file.path) }
        checkNoNewPairs(plan)
        if (settles()) {
            val again = batch(files.map { it.copy(path = places.getValue(it.path)) }, others.map(places::getValue))
            assertEquals(0, again.plan(rule, leftOut).renamed, "renaming again")
        }
        steps.asReversed().forEach { storage.run(RenameStep(it.to, it.from)) }
        assertEquals(start, storage.places(), "after going back")
    }

    private fun expectedPlaces(plan: RenamePlan): Map<String, String> {
        val new = HashMap<String, String>()
        for (item in plan.items) {
            val folder = item.file.folder
            (item.followers + (item.file.name to item.newName)).forEach { (a, b) -> new["$folder/$a"] = "$folder/$b" }
        }
        return paths.associateWith { new[it] ?: it }
    }

    private fun checkName(item: RenameItem) {
        val name = item.newName
        assertTrue(name.encodeToByteArray().size <= 255, name)
        assertTrue(!name.startsWith('.') && name.none { it.isForbiddenInNames() }, name)
        assertTrue(extensionOf(name).equals(extensionOf(item.file.name), ignoreCase = true), name)
    }

    /** Files that end up with one name and different types had one name before. */
    private fun checkNoNewPairs(plan: RenamePlan) {
        val stems = plan.items.map { "${it.file.folder}/${it.newName}" to it.file.name } +
            others.filter { isListed(extensionOf(it)) }.map { it to it.name }
        stems.groupBy({ (path, _) -> oneFile(stemOf(path)) }, { (_, old) -> oneFile(stemOf(old)) })
            .forEach { (stem, before) -> assertEquals(1, before.toSet().size, "$stem was $before") }
    }

    /** Rules whose result does not feed on itself: without the old name, and numbers in an order that stays. */
    private fun settles() = "{name" !in rule.pattern.text &&
        (!rule.pattern.usesNumber || (rule.order.by == OrderBy.DATE && rule.order.ascending))

    private fun pick(vararg values: String) = values.random(random)

    private val String.name get() = substringAfterLast('/')
    private val String.folder get() = substringBeforeLast('/')

    private companion object {
        val Patterns = listOf(
            "{number}", "a{number:2}", "{number:1+2}", "a", "{name}", "{name:1-1}", "{name:-1}", "{date}",
            "{date}_{number}", "{folder}", "{camera}{name:2-}",
        )
        val Stems = listOf(
            "a", "A", "b", "1", "2", "3", "01", "a1", "a2", "a_2", "a (2)", "b_2", "20250220", "20250220_2", "cats",
            "Straße", "STRASSE", "strasse_2", "é", "É", "e\u0301", "ΟΔΟΣ", "οδος", "❤\uFE0F", "❤",
        )
        val Extensions = listOf("jpg", "jpg", "jpg", "JPG", "png", "dng", "mp4", "xmp", "jpg.xmp", "txt", "NEF")
    }
}

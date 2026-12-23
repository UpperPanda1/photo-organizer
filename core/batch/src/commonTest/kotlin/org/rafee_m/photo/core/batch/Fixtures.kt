package org.rafee_m.photo.core.batch

import kotlin.test.assertIs

const val DIR = "/sd/DCIM"

/** 2025-02-20 14:15:03 on the test clock, which counts from there: [at] seconds later. */
fun taken(at: Int): Long = at * 1_000L

/** A clock without time zones for the tests: day 20 plus the days in [millis], from 14:15:03. */
fun testClock(millis: Long): PhotoTime {
    val seconds = 14 * 3_600 + 15 * 60 + 3 + millis / 1_000
    val day = 20 + (seconds / 86_400).toInt()
    val rest = (seconds % 86_400).toInt()
    val time = PhotoTime(2025, 2, day, rest / 3_600, rest / 60 % 60, rest % 60, (millis % 1_000).toInt())
    // Two "months" of 28 days are enough to test the restart by month.
    return if (day <= 28) time else time.copy(month = 3, day = day - 28)
}

fun photo(name: String, at: Int? = 0, dir: String = DIR, modified: Long = 0, size: Long = 1) =
    RenameFile("$dir/$name", size, modified, takenMillis = at?.let(::taken))

fun pattern(text: String): NamePattern = assertIs<PatternResult.Valid>(NamePattern.parse(text), text).pattern

fun rule(text: String) = RenameRule(pattern(text))

/** A batch in folders that hold [others] (names in [DIR], or full paths) besides the batch's own files. */
fun batch(files: List<RenameFile>, others: List<String> = emptyList()): RenameBatch {
    val paths = files.map { it.path } + others.map { if (it.startsWith("/")) it else "$DIR/$it" }
    val folders = paths.groupBy({ it.substringBeforeLast('/') }, { it.substringAfterLast('/') })
    return RenameBatch(files, folders, ::testClock)
}

fun names(rule: RenameRule, files: List<RenameFile>, others: List<String> = emptyList()): List<String> =
    batch(files, others).plan(rule).items.map { it.newName }

/** The new name of each old name, whatever the order. */
fun renames(rule: RenameRule, files: List<RenameFile>, others: List<String> = emptyList()): Map<String, String> =
    batch(files, others).plan(rule).items.associate { it.file.name to it.newName }

/** Files as shared storage keeps them: letter case kept but ignored. Fails where a real rename would lose a file. */
class FakeStorage(paths: Collection<String>) {
    /** Path as spelled, to the file that was there at first. */
    private val files = paths.associateTo(HashMap()) { it.lowercase() to (it to it) }

    fun run(step: RenameStep) {
        val (path, content) = files.remove(step.from.lowercase()) ?: error("nothing at ${step.from}")
        check(path == step.from) { "$path is spelled ${step.from}" }
        check(step.to.lowercase() !in files) { "$step would replace a file" }
        files[step.to.lowercase()] = step.to to content
    }

    /** Where each file is now, by its first path. */
    fun places(): Map<String, String> = files.values.associate { (path, content) -> content to path }
}

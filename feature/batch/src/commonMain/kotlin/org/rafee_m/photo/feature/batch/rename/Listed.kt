package org.rafee_m.photo.feature.batch.rename

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.RenameNote
import org.rafee_m.photo.core.batch.RenameRule
import org.rafee_m.photo.core.batch.needsCameraData
import org.rafee_m.photo.core.data.RenameLibrary

/** Photos opened between two looks at whether the user changed something. */
private const val FILES_PER_READ = 64

/**
 * One list of files and what is around them. [opened]: those that were opened, with what was in them, by path; only
 * the preview's coroutine adds to it. [copyTo]: the names are for copies (see `RenameBatch.forCopies`).
 */
internal class Listed(
    val files: List<RenameFile> = emptyList(),
    private val names: Map<String, List<String>> = emptyMap(),
    private val opened: HashMap<String, RenameFile> = HashMap(),
    private val copyTo: ((folder: String) -> String)? = null,
) {
    private var made: RenameBatch? = null
    private var openedWhenMade = 0

    /** Another list, or this one read again: what was opened is kept, but for files that were edited since. */
    fun with(
        files: List<RenameFile>,
        names: Map<String, List<String>>,
        copyTo: ((folder: String) -> String)? = null,
    ): Listed {
        val before = this.files.associateByTo(HashMap()) { it.path }
        val still = files.filter { it == before[it.path] || it.path !in before }.mapTo(HashSet()) { it.path }
        return Listed(files, names, opened.filterTo(HashMap()) { (path, _) -> path in still }, copyTo)
    }

    /** Opens the photos [rule] needs to look into, unless they were before. Can be cancelled between two reads. */
    suspend fun open(library: RenameLibrary, rule: RenameRule, onReading: (Reading?) -> Unit) {
        val closed = withContext(Dispatchers.Default) {
            files.filter { it.path !in opened && rule.needsCameraData(it) }
        }
        var done = 0
        for (part in closed.chunked(FILES_PER_READ)) {
            onReading(Reading(done, closed.size))
            library.withCameraData(part).forEach { opened[it.path] = it }
            done += part.size
        }
        onReading(null)
    }

    /** The batch of these files with everything known by now; kept until more files were opened. */
    fun batch(phoneTime: (Long) -> PhotoTime): RenameBatch {
        val current = made?.takeIf { openedWhenMade == opened.size }
        if (current != null) return current
        val known = files.map { opened[it.path] ?: it }
        val batch = if (copyTo == null) {
            RenameBatch(known, names, phoneTime)
        } else {
            RenameBatch.forCopies(known, names, phoneTime, copyTo)
        }
        made = batch
        openedWhenMade = opened.size
        return batch
    }
}

/** What [pattern] alone would make of [file]; null when it is not valid or leaves nothing. */
internal fun sampleName(pattern: String, file: RenameFile, phoneTime: (Long) -> PhotoTime): String? {
    val parsed = NamePattern.parse(pattern) as? PatternResult.Valid ?: return null
    val item = RenameBatch(listOf(file), emptyMap(), phoneTime).plan(RenameRule(parsed.pattern)).items.single()
    return item.newName.substringBeforeLast('.').takeIf { RenameNote.EMPTY_NAME !in item.notes }
}

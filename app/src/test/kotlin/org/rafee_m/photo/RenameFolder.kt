package org.rafee_m.photo

import kotlinx.coroutines.runBlocking
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.RenameRule
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.RenameFiles
import org.rafee_m.photo.core.data.RenameJournal
import org.rafee_m.photo.core.data.testRenameFiles
import org.rafee_m.photo.core.dedup.FileState
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** A real folder of small files whose content says which one it is, and batches made from it. */
internal class RenameFolder(val dir: File) {
    fun add(name: String, content: String = "photo first called $name", modified: Long = MODIFIED): File =
        File(dir, name).apply {
            writeText(content)
            check(setLastModified(modified))
        }

    fun path(name: String): String = File(dir, name).path

    /** Name to content. */
    fun contents(): Map<String, String> = dir.listFiles()!!.filter { it.isFile }.associate { it.name to it.readText() }

    /** The photos called [names], taken a second apart in this order, with everything in the folder around them. */
    fun batch(vararg names: String) = RenameBatch(
        files = names.mapIndexed { i, name ->
            val file = File(dir, name)
            // MediaStore knows the date to the second only.
            RenameFile(file.path, file.length(), file.lastModified() / 1_000 * 1_000, takenMillis = i * 1_000L)
        },
        namesInFolders = mapOf(dir.path to dir.list()!!.toList()),
        localTime = { PhotoTime(2025, 2, 20, 14, 15, (it / 1_000).toInt()) },
    )

    companion object {
        const val MODIFIED = 1_700_000_000_789L

        fun rule(pattern: String) = RenameRule((NamePattern.parse(pattern) as PatternResult.Valid).pattern)
    }
}

/**
 * Starts [batch] in an app that is killed before the first rename: the batch is written down, and its thread never
 * comes back. Returns the renamer of the app's next start.
 */
internal fun killedBeforeTheFirstRename(
    journal: RenameJournal,
    files: WatchedRenameFiles,
    batch: RenameBatch,
    rule: RenameRule,
): BatchRenamer {
    val reached = CountDownLatch(1)
    files.beforeRename = {
        reached.countDown()
        CountDownLatch(1).await()
    }
    thread(isDaemon = true) { runBlocking { BatchRenamer(journal, files).start(batch, batch.plan(rule)) } }
    check(reached.await(10, TimeUnit.SECONDS))
    files.beforeRename = {}
    return BatchRenamer(journal, files)
}

/** The real storage, except that it can refuse a rename, lose its card, or be watched. */
internal class WatchedRenameFiles(private val real: RenameFiles = testRenameFiles()) : RenameFiles by real {
    /** How many renames still work; the next ones are refused. */
    var allowed = Int.MAX_VALUE
    var connected = true
    var beforeRename: () -> Unit = {}
    var beforeLook: () -> Unit = {}
    val announced = mutableListOf<String>()

    override fun rename(from: String, to: String): Boolean {
        beforeRename()
        return allowed-- > 0 && real.rename(from, to)
    }

    override fun state(path: String): FileState? {
        beforeLook()
        return if (connected) real.state(path) else null
    }

    override fun isConnected(path: String) = connected

    override fun announce(paths: Collection<String>) {
        announced += paths
    }
}

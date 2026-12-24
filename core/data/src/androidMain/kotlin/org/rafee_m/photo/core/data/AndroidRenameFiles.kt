package org.rafee_m.photo.core.data

import android.content.Context
import org.rafee_m.photo.core.dedup.FileState
import java.io.File

/** Renames on shared storage with plain file access (needs all-files access). No [context], in tests: no announcing. */
class AndroidRenameFiles(context: Context?) : RenameFiles {
    private val app = context?.applicationContext

    override fun state(path: String): FileState? = fileState(path)

    override fun isTaken(path: String): Boolean = File(path).exists()

    override fun isConnected(path: String): Boolean = !storageGone(File(path))

    override fun rename(from: String, to: String): Boolean = File(from).renameTo(File(to))

    override fun announce(paths: Collection<String>) = announceToGalleries(app, paths)
}

/** Null when there is no file at [path]. */
internal fun fileState(path: String): FileState? =
    File(path).let { if (it.isFile) FileState(it.length(), it.lastModified()) else null }

/** For tests: no media scanner. */
fun testRenameFiles(): RenameFiles = AndroidRenameFiles(null)

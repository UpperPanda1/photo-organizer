package org.rafee_m.photo.core.data

import android.content.Context
import android.media.MediaScannerConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.dedup.FileState
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest

/**
 * File operations on shared storage with plain file access (needs all-files access).
 * [allowRename] exists for tests, to exercise the copy-and-verify path used across volumes.
 */
class AndroidFileOperations internal constructor(
    private val context: Context?,
    private val allowRename: Boolean,
) : FileOperations {
    constructor(context: Context) : this(context.applicationContext, allowRename = true)

    override suspend fun isChanged(path: String, sizeBytes: Long, modifiedMillis: Long): Boolean =
        withContext(Dispatchers.IO) {
            val file = File(path)
            file.exists() &&
                !(file.isFile && FileState(file.length(), file.lastModified()).matches(sizeBytes, modifiedMillis))
        }

    override suspend fun delete(path: String): FileResult = withContext(Dispatchers.IO) {
        val file = File(path)
        when {
            !file.exists() ->
                if (storageGone(file)) FileResult.Failed(FailureReason.NO_STORAGE) else FileResult.Done()
            file.delete() -> FileResult.Done()
            else -> FileResult.Failed(FailureReason.NOT_ALLOWED)
        }
    }

    override suspend fun move(path: String, targetFolder: String): FileResult = withContext(Dispatchers.IO) {
        try {
            moveBlocking(File(path), File(targetFolder))
        } catch (_: IOException) {
            FileResult.Failed(FailureReason.NOT_ALLOWED)
        } catch (_: SecurityException) {
            FileResult.Failed(FailureReason.NOT_ALLOWED)
        }
    }

    private fun moveBlocking(source: File, folder: File): FileResult {
        val sameName = File(folder, source.name)
        return when {
            source.parentFile?.canonicalPath == folder.canonicalPath -> FileResult.Done(source.path)
            !source.exists() && storageGone(source) -> FileResult.Failed(FailureReason.NO_STORAGE)
            // Repeating an interrupted apply: the file may already be in place.
            !source.exists() ->
                if (sameName.exists()) FileResult.Done(sameName.path) else FileResult.Failed(FailureReason.MISSING)
            !folder.isDirectory && !folder.mkdirs() -> FileResult.Failed(FailureReason.NO_TARGET_FOLDER)
            else -> moveInto(source, folder)
        }
    }

    private fun moveInto(source: File, folder: File): FileResult {
        val target = freeNameOrDuplicate(source, folder)
        return when {
            // The file itself, under another spelling of the folder's path (shared storage ignores letter case):
            // already in place. Deleting the "original" would delete the only copy.
            target.exists() && isSameFile(source, target) -> FileResult.Done(target.path)
            // An identical copy is already there: only the original needs to go.
            target.exists() ->
                if (source.delete()) FileResult.Done(target.path) else FileResult.Failed(FailureReason.NOT_ALLOWED)
            allowRename && source.renameTo(target) -> FileResult.Done(target.path)
            else -> copyVerifyDelete(source, folder, target)
        }
    }

    /** The first free "name (n).ext" in [folder], or an existing file there with the same content as [source]. */
    private fun freeNameOrDuplicate(source: File, folder: File): File {
        var number = 0
        while (true) {
            val candidate = File(folder, if (number == 0) source.name else numberedName(source.name, number))
            if (!candidate.exists() || sameContent(source, candidate)) return candidate
            number++
        }
    }

    /** Across volumes: a checked copy (see [publishCopy]), then the original goes. */
    private fun copyVerifyDelete(source: File, folder: File, target: File): FileResult = when {
        folder.usableSpace < source.length() -> FileResult.Failed(FailureReason.NO_SPACE)
        !publishCopy(source, folder, target) -> FileResult.Failed(FailureReason.COPY_MISMATCH)
        source.delete() -> FileResult.Done(target.path)
        // The copy is complete and verified; the original could not be removed: a retry removes it.
        else -> FileResult.Failed(FailureReason.NOT_ALLOWED)
    }

    /**
     * Copies [source] under a temporary name, waits until the copy is on the storage itself (not only in memory: the
     * original is deleted next), compares size and hash, and only then gives it its name. False when they differ. A
     * copy that fails, whatever the reason, leaves nothing behind.
     */
    private fun publishCopy(source: File, folder: File, target: File): Boolean {
        val partial = File(folder, ".${target.name}.part")
        try {
            val sourceHash = source.inputStream().use { input ->
                partial.outputStream().use { output -> copyHashing(input, output).also { output.fd.sync() } }
            }
            val same = partial.length() == source.length() && hash(partial).contentEquals(sourceHash)
            return (same && partial.renameTo(target))
                .also { published -> if (published) target.setLastModified(source.lastModified()) }
        } finally {
            partial.delete() // renamed when published: then there is nothing to delete
        }
    }

    override fun announce(paths: Collection<String>) {
        if (context != null && paths.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
        }
    }

    private companion object {
        const val BUFFER = 64 * 1024
        const val VOLUMES = "/storage/"

        /** Android mounts each volume at `/storage/<name>` and takes that folder away with the volume. */
        fun storageGone(file: File): Boolean {
            val path = file.absolutePath
            if (!path.startsWith(VOLUMES)) return false
            return !File(VOLUMES, path.removePrefix(VOLUMES).substringBefore('/')).exists()
        }

        /** One file on disk (same device and inode), however each path reaches it. */
        fun isSameFile(a: File, b: File): Boolean = try {
            Files.isSameFile(a.toPath(), b.toPath())
        } catch (_: IOException) {
            false
        }

        fun sameContent(a: File, b: File): Boolean =
            a.length() == b.length() && hash(a).contentEquals(hash(b))

        fun hash(file: File): ByteArray = file.inputStream().use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
            digest.digest()
        }

        fun copyHashing(input: java.io.InputStream, output: java.io.OutputStream): ByteArray {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
                output.write(buffer, 0, read)
            }
            return digest.digest()
        }
    }
}

/** For tests: no media scanner, optionally no rename (forces copy-and-verify). */
fun testFileOperations(allowRename: Boolean): FileOperations = AndroidFileOperations(null, allowRename)

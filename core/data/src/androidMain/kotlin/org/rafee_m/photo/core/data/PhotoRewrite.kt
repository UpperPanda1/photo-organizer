package org.rafee_m.photo.core.data

import android.graphics.BitmapFactory
import android.media.ExifInterface
import org.rafee_m.photo.core.batch.metadata.Piece
import org.rafee_m.photo.core.batch.metadata.Span
import org.rafee_m.photo.core.dedup.FileState
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

private const val PART = 64 * 1024

/**
 * Makes [target] from pieces of [source]; they are one file when the original is replaced. The new file is written
 * under a temporary name, and gets its own only after it was read again and passed.
 */
internal class PhotoRewrite(private val source: File, private val target: File, private val keepDate: Boolean) {
    private val before = FileState(source.length(), source.lastModified())

    /** [isRight] reads the written file and says whether it is what was wanted. */
    fun write(photo: PhotoFile, pieces: List<Piece>, isRight: (File) -> Boolean): CleanedFile {
        // Hidden, so no gallery shows it half written; with a short name of its own, as the photo's can be too long.
        val partial = File.createTempFile(".cleaning", ".part", target.parentFile)
        try {
            FileOutputStream(partial).use { output ->
                pieces.forEach { output.write(it, photo) }
                output.fd.sync()
            }
            val failure =
                when {
                    !isRight(partial) -> CleanFailure.NOT_VERIFIED
                    // Edited while this ran.
                    fileState(source.path) != before -> CleanFailure.CHANGED
                    source != target && target.exists() -> CleanFailure.NAME_TAKEN
                    !partial.renameTo(target) -> CleanFailure.NOT_ALLOWED
                    else -> null
                }
            if (failure != null) return CleanedFile.Failed(failure)
            if (keepDate) target.setLastModified(before.modifiedMillis)
            return CleanedFile.Done(target.path, FileState(target.length(), target.lastModified()))
        } finally {
            partial.delete() // renamed when all went well: then there is nothing to delete
        }
    }

    private fun FileOutputStream.write(piece: Piece, photo: PhotoFile) =
        when (piece) {
            is Piece.Bytes -> write(piece.bytes)
            is Piece.Copy -> photo.inParts(piece.span, ::write)
            is Piece.Zeros -> {
                val zeros = ByteArray(PART)
                for (at in 0 until piece.count step PART.toLong()) {
                    write(zeros, 0, minOf(PART.toLong(), piece.count - at).toInt())
                }
            }
        }

    /** A second opinion on the file [written], from Android's own readers: the same size and rotation. */
    fun looksTheSame(written: File): Boolean =
        pixels(source) == pixels(written) && turned(exifOf(source.path)) == turned(exifOf(written.path))

    private fun pixels(file: File): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        return options.outWidth to options.outHeight
    }

    /** HEIC and AVIF are turned by the picture's own properties, which are never touched. */
    private fun turned(exif: ExifInterface?): Int {
        val isTurnedByExif = target.extension.lowercase() !in setOf("heic", "heif", "avif", "hif")
        val value = if (isTurnedByExif) exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0) else null
        return value.takeIf { it != 0 } ?: ExifInterface.ORIENTATION_NORMAL
    }
}

/** SHA-256 of [spans], one after the other. */
internal fun PhotoFile.digest(spans: List<Span> = listOf(Span(0, size))): ByteArray {
    val digest = MessageDigest.getInstance("SHA-256")
    spans.forEach { inParts(it, digest::update) }
    return digest.digest()
}

private fun PhotoFile.inParts(span: Span, use: (ByteArray) -> Unit) {
    for (at in span.from until span.to step PART.toLong()) use(read(at, minOf(PART.toLong(), span.to - at).toInt()))
}

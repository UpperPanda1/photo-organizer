package org.rafee_m.photo.core.media

import android.content.ContentResolver
import android.graphics.Bitmap
import android.os.Build
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.util.Size
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import coil3.size.pxOrElse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.File
import java.io.IOException

/** A small preview of the photo or video at [path], for thumbnail grids and strips (see [addMediaThumbnails]). */
data class MediaThumbnail(val path: String)

actual fun thumbnailModel(path: String): Any = MediaThumbnail(path)

/**
 * Lets an image loader show [MediaThumbnail]s, each with a small read where one exists, and nothing ever written by
 * the app (no disk cache; decoded thumbnails live only in the memory cache):
 * 1. the system's thumbnail: on Android 10+ from MediaStore's thumbnail cache (also for videos and HEIC photos), on
 *    Android 8–9 the thumbnail MediaStore has stored, if any ([storedThumbnail]);
 * 2. else the thumbnail inside the file's EXIF block, when it is large enough ([embeddedThumbnail]);
 * 3. else the file itself, decoded at the requested size, as full images are.
 * Steps 1–2 run at most [MAX_PARALLEL_THUMBNAILS] at a time (step 3 is limited by the loader's decoders) and stop as
 * soon as the thumbnail is no longer wanted.
 */
fun ComponentRegistry.Builder.addMediaThumbnails(): ComponentRegistry.Builder = this
    .add(ThumbnailKeyer, MediaThumbnail::class)
    .add(MediaThumbnailFetcher.Factory, MediaThumbnail::class)

/** Memory-cache key; kept apart from the full image of the same file. */
private object ThumbnailKeyer : Keyer<MediaThumbnail> {
    override fun key(data: MediaThumbnail, options: Options) = "thumbnail:${data.path}"
}

private class MediaThumbnailFetcher(private val data: MediaThumbnail, private val options: Options) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val size = Size(
            options.size.width.pxOrElse { DEFAULT_SIZE_PX },
            options.size.height.pxOrElse { DEFAULT_SIZE_PX },
        )
        // Waiting here costs nothing: a request cancelled while waiting never starts.
        val quick = ThumbnailPermits.withPermit {
            orNull { systemThumbnail(size) } ?: run {
                currentCoroutineContext().ensureActive() // no longer wanted: no second source
                orNull { embeddedThumbnail(data.path, size, options.scale) }
            }
        }
        quick?.let { return ImageFetchResult(it.asImage(), isSampled = true, DataSource.DISK) }
        val extension = data.path.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return SourceFetchResult(
            source = ImageSource(data.path.toPath(), FileSystem.SYSTEM),
            // Videos need it to reach the video-frame decoder; photos are recognised from their content anyway.
            mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension),
            dataSource = DataSource.DISK,
        )
    }

    /**
     * The system's thumbnail, or null when MediaStore does not know the file or has none (Android 10+: cannot make
     * one). Also null when the file is not of the size MediaStore has noted: until it has looked again, its entry (and
     * thumbnail) can be of another photo that had this path before a rename or a move. Size alone: dates on a card can
     * all shift with the time zone. A thumbnail no longer wanted (scrolled away) stops being looked up and made.
     */
    private suspend fun systemThumbnail(size: Size): Bitmap? = withCancellationSignal { signal ->
        val resolver = options.context.contentResolver
        val entry = mediaStoreEntry(resolver, data.path, signal)
        val current = entry != null && (entry.sizeBytes == null || entry.sizeBytes == File(data.path).length())
        if (!current) return@withCancellationSignal null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cachedThumbnail(resolver, entry, size, signal)
        } else {
            storedThumbnail(resolver, entry, size, signal)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun cachedThumbnail(
        resolver: ContentResolver,
        entry: MediaStoreEntry,
        size: Size,
        signal: CancellationSignal,
    ): Bitmap? = try {
        resolver.loadThumbnail(entry.uri, size, signal)
    } catch (_: IOException) {
        null
    }

    object Factory : Fetcher.Factory<MediaThumbnail> {
        override fun create(data: MediaThumbnail, options: Options, imageLoader: ImageLoader): Fetcher =
            MediaThumbnailFetcher(data, options)
    }

    private companion object {
        const val DEFAULT_SIZE_PX = 512
    }
}

/**
 * [block]'s result, or null when it fails with a runtime exception (MediaStore refusing access, malformed data): the
 * next source is tried instead of failing the thumbnail. Cancellation still propagates.
 */
private inline fun <T> orNull(block: () -> T?): T? = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: RuntimeException) {
    null
}

/**
 * At most this many thumbnails are looked up and made at once (`project.md` §5.6 rule 4). Coil's own limit covers
 * only its decoders; a fetcher that returns a finished bitmap bypasses it, and Coil's IO threads allow 64.
 */
private const val MAX_PARALLEL_THUMBNAILS = 4
private val ThumbnailPermits = Semaphore(MAX_PARALLEL_THUMBNAILS)

/**
 * Runs the blocking [block] with a [CancellationSignal] that is cancelled as soon as the calling coroutine is
 * cancelled. A blocked coroutine cannot complete, so a completion handler would fire only after the work was done;
 * a child coroutine is cancelled at once and cancels the signal from another thread.
 */
private suspend fun <T> withCancellationSignal(block: (CancellationSignal) -> T): T = coroutineScope {
    val signal = CancellationSignal()
    val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            signal.cancel()
        }
    }
    try {
        block(signal)
    } catch (_: OperationCanceledException) {
        throw CancellationException("thumbnail no longer wanted")
    } finally {
        watcher.cancel()
    }
}

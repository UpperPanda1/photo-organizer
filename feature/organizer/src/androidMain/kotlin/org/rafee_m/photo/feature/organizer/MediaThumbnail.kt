package org.rafee_m.photo.feature.organizer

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
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.IOException

/** A small preview of the photo or video at [path], for thumbnail grids and strips (see [addMediaThumbnails]). */
data class MediaThumbnail(val path: String)

internal actual fun thumbnailModel(path: String): Any = MediaThumbnail(path)

/**
 * Lets an image loader show [MediaThumbnail]s. On Android 10+ a thumbnail comes from the system's thumbnail cache
 * (MediaStore keeps one per indexed photo and video, which gallery apps fill anyway): a small read instead of
 * decoding the whole file, also for videos and HEIC photos. Files MediaStore does not know, and Android 8–9,
 * fall back to decoding the file itself at the requested size, as full images do.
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Waiting here costs nothing: a request cancelled while waiting never starts.
            val bitmap = SystemThumbnailPermits.withPermit { systemThumbnail() }
            bitmap?.let { return ImageFetchResult(it.asImage(), isSampled = true, DataSource.DISK) }
        }
        val extension = data.path.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return SourceFetchResult(
            source = ImageSource(data.path.toPath(), FileSystem.SYSTEM),
            // Videos need it to reach the video-frame decoder; photos are recognised from their content anyway.
            mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension),
            dataSource = DataSource.DISK,
        )
    }

    /**
     * The system's thumbnail, or null when MediaStore does not know the file or cannot make one. A thumbnail no
     * longer wanted (scrolled away) stops being looked up and made.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun systemThumbnail(): Bitmap? = withCancellationSignal { signal ->
        val resolver = options.context.contentResolver
        val uri = mediaStoreEntry(resolver, data.path, signal)?.uri ?: return@withCancellationSignal null
        val size = Size(
            options.size.width.pxOrElse { DEFAULT_SIZE_PX },
            options.size.height.pxOrElse { DEFAULT_SIZE_PX },
        )
        try {
            resolver.loadThumbnail(uri, size, signal)
        } catch (_: IOException) {
            null
        }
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
 * At most this many system thumbnails are made at once (`project.md` §5.6 rule 4). Coil's own limit covers only
 * its decoders; a fetcher that returns a finished bitmap bypasses it, and Coil's IO threads allow 64.
 */
private const val MAX_PARALLEL_THUMBNAILS = 4
private val SystemThumbnailPermits = Semaphore(MAX_PARALLEL_THUMBNAILS)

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

package org.rafee_m.photo.feature.organizer

import android.content.ContentResolver
import android.content.ContentUris
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore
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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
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
            systemThumbnail()?.let { return ImageFetchResult(it.asImage(), isSampled = true, DataSource.DISK) }
        }
        val extension = data.path.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return SourceFetchResult(
            source = ImageSource(data.path.toPath(), FileSystem.SYSTEM),
            // Videos need it to reach the video-frame decoder; photos are recognised from their content anyway.
            mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension),
            dataSource = DataSource.DISK,
        )
    }

    /** The system's thumbnail, or null when MediaStore does not know the file or cannot make one. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun systemThumbnail(): Bitmap? {
        val resolver = options.context.contentResolver
        val uri = contentUri(resolver, data.path) ?: return null
        val size = Size(
            options.size.width.pxOrElse { DEFAULT_SIZE_PX },
            options.size.height.pxOrElse { DEFAULT_SIZE_PX },
        )
        // A thumbnail scrolled away before it arrives stops being made.
        val signal = CancellationSignal()
        val cancel = currentCoroutineContext().job.invokeOnCompletion { signal.cancel() }
        return try {
            resolver.loadThumbnail(uri, size, signal)
        } catch (_: IOException) {
            null
        } finally {
            cancel.dispose()
        }
    }

    object Factory : Fetcher.Factory<MediaThumbnail> {
        override fun create(data: MediaThumbnail, options: Options, imageLoader: ImageLoader): Fetcher =
            MediaThumbnailFetcher(data, options)
    }

    private companion object {
        const val DEFAULT_SIZE_PX = 512

        /** MediaStore's entry for [path]: one indexed lookup by path. */
        @RequiresApi(Build.VERSION_CODES.Q)
        fun contentUri(resolver: ContentResolver, path: String): Uri? {
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.Files.FileColumns.MEDIA_TYPE,
                MediaStore.MediaColumns.VOLUME_NAME,
            )
            val files = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)

            @Suppress("DEPRECATION") // DATA is the documented way to match a file path with all-files access.
            val selection = "${MediaStore.MediaColumns.DATA} = ?"
            return resolver.query(files, projection, selection, arrayOf(path), null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val id = cursor.getLong(0)
                val volume = cursor.getString(2) ?: MediaStore.VOLUME_EXTERNAL
                val collection = when (cursor.getInt(1)) {
                    MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> MediaStore.Images.Media.getContentUri(volume)
                    MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> MediaStore.Video.Media.getContentUri(volume)
                    else -> return@use null
                }
                ContentUris.withAppendedId(collection, id)
            }
        }
    }
}

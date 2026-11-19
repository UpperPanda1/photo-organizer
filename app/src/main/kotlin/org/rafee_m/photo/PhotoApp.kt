package org.rafee_m.photo

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.video.VideoFrameDecoder
import kotlinx.coroutines.MainScope
import org.rafee_m.photo.core.data.AndroidFileOperations
import org.rafee_m.photo.core.data.AndroidMediaLibrary
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.feature.organizer.OrganizerDependencies
import org.rafee_m.photo.feature.organizer.addMediaThumbnails

/**
 * Holds the objects that must exist once per process. Everything is created on first use, so starting the app
 * does not open the database.
 */
class PhotoApp : Application(), SingletonImageLoader.Factory {
    /** Lives as long as the process; saves started here finish even after their screen is gone. */
    private val appScope = MainScope()

    private val organizerLazy = lazy {
        val stores = openStores(this)
        OrganizerDependencies(
            store = stores.sessions,
            folders = stores.folders,
            library = AndroidMediaLibrary(this),
            liveSessions = LiveSessions(stores.sessions, appScope),
            files = AndroidFileOperations(this),
        )
    }
    val organizer: OrganizerDependencies by organizerLazy

    /** Whether [organizer] has been created yet (tests check that start-up does not create it). */
    internal val organizerCreated: Boolean get() = organizerLazy.isInitialized()

    /**
     * The one image loader. Photos are local, so there is no disk cache (it would only duplicate files and write
     * to storage); decoded images are kept in a memory cache of at most [IMAGE_MEMORY_SHARE] of the app's memory.
     * Videos show their first frame. Thumbnails (review grid, preview strip) come from the system's thumbnail
     * cache where it has them.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, IMAGE_MEMORY_SHARE).build() }
        .diskCache(null)
        .components {
            add(VideoFrameDecoder.Factory())
            addMediaThumbnails()
        }
        .build()

    /** Saves open sessions now (the app is going to the background). Does nothing if none was ever opened. */
    fun saveOpenSessions() {
        if (organizerLazy.isInitialized()) organizer.liveSessions.flushAll()
    }

    private companion object {
        const val IMAGE_MEMORY_SHARE = 0.2
    }
}

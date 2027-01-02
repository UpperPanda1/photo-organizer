package org.rafee_m.photo

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.video.VideoFrameDecoder
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import okio.Path.Companion.toOkioPath
import org.rafee_m.photo.core.data.AndroidDedupFiles
import org.rafee_m.photo.core.data.AndroidFileOperations
import org.rafee_m.photo.core.data.AndroidFolderCheck
import org.rafee_m.photo.core.data.AndroidMediaLibrary
import org.rafee_m.photo.core.data.AndroidMetadataFiles
import org.rafee_m.photo.core.data.AndroidRenameFiles
import org.rafee_m.photo.core.data.AndroidRenameLibrary
import org.rafee_m.photo.core.data.BatchCleaner
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.BatchTagger
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.FolderCheck
import org.rafee_m.photo.core.data.HashCache
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.SETTINGS_FILE_NAME
import org.rafee_m.photo.core.data.openSettingsDataStore
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.media.addMediaThumbnails
import org.rafee_m.photo.feature.batch.BatchDependencies
import org.rafee_m.photo.feature.batch.CleanDependencies
import org.rafee_m.photo.feature.batch.TagDependencies
import org.rafee_m.photo.feature.batch.clean.CleanSettingsStore
import org.rafee_m.photo.feature.batch.rename.RenameSettingsStore
import org.rafee_m.photo.feature.batch.tags.TagSettingsStore
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupDependencies
import org.rafee_m.photo.feature.dedup.DedupSettingsStore
import org.rafee_m.photo.feature.organizer.OrganizerDependencies
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.SwiperSettingsStore
import org.rafee_m.photo.feature.settings.AppSettings
import org.rafee_m.photo.feature.settings.AppSettingsStore

/**
 * Holds the objects that must exist once per process. Everything is created on first use, so starting the app
 * does not open the database.
 */
class PhotoApp : Application(), SingletonImageLoader.Factory {
    /** Lives as long as the process; saves started here finish even after their screen is gone. */
    private val appScope = MainScope()

    /** The one database, shared by every tool; opened on first use. */
    private val stores by lazy { openStores(this) }

    private val organizerLazy = lazy {
        OrganizerDependencies(
            store = stores.sessions,
            folders = stores.folders,
            library = AndroidMediaLibrary(this),
            liveSessions = LiveSessions(stores.sessions, appScope),
            files = AndroidFileOperations(this, ::forgetPictures),
        )
    }
    val organizer: OrganizerDependencies by organizerLazy

    /** The one settings file; every settings store shares it (DataStore allows one open instance per file). */
    private val settingsFile by lazy { openSettingsDataStore(filesDir.resolve(SETTINGS_FILE_NAME).toOkioPath()) }

    /** App-wide settings (theme). Opening it reads a small file off the main thread; it never opens the database. */
    val appSettings: AppSettingsStore by lazy { AppSettingsStore(settingsFile) }

    /**
     * The latest app settings, null until the file has been read once. Kept for the whole process, so an activity
     * created again (rotation, return from the background) has them at once and draws its first frame without waiting.
     */
    val appSettingsState: StateFlow<AppSettings?> by lazy {
        // The light/dark choice also goes to the system (Android 12+), once per change, for the splash screen.
        appSettings.settings.map { it.themeMode }.distinctUntilChanged()
            .onEach { shareNightModeWithSystem(it) }
            .launchIn(appScope)
        appSettings.settings.stateIn(appScope, SharingStarted.Eagerly, null)
    }

    /** The installed version's name (Settings → About). */
    val versionName: String by lazy {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") // the only form before Android 13
            packageManager.getPackageInfo(packageName, 0)
        }
        info.versionName.orEmpty()
    }

    /** The swipe screen's and new sessions' options (Settings → Swipe & Organize), in the same file. */
    val swiperSettings: SwiperSettingsStore by lazy { SwiperSettingsStore(settingsFile) }

    /** The latest swiper options, null until read once; read from the first time the organizer is opened. */
    val swiperConfigState: StateFlow<SwiperConfig?> by lazy {
        swiperSettings.config.stateIn(appScope, SharingStarted.Eagerly, null)
    }

    /** Find Duplicates' options (Settings → Find Duplicates), in the same file. */
    val dedupSettings: DedupSettingsStore by lazy { DedupSettingsStore(settingsFile) }

    /** The latest Find Duplicates options, null until read once. */
    val dedupConfigState: StateFlow<DedupConfig?> by lazy {
        dedupSettings.config.stateIn(appScope, SharingStarted.Eagerly, null)
    }

    /** Whether saved folders are still there. */
    val folderCheck: FolderCheck = AndroidFolderCheck { hasStorageAccess(this) }

    /** Saved scan results (opens the database). */
    val hashes: HashCache get() = stores.hashes

    /** Find Duplicates' objects; created when the tool is first opened (opens the database). */
    val dedup: DedupDependencies by lazy {
        val files = AndroidDedupFiles(this)
        DedupDependencies(
            store = stores.dedup,
            scanner = DedupScanner(files, stores.hashes),
            files = files,
            fileOperations = AndroidFileOperations(this, ::forgetPictures),
        )
    }

    /** The batch tools' objects; created when they are first opened (opens the database). */
    val batch: BatchDependencies by lazy {
        val metadata = AndroidMetadataFiles(this, ::forgetPictures)
        val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        BatchDependencies(
            library = AndroidRenameLibrary(this),
            renamer = BatchRenamer(stores.renames, AndroidRenameFiles(this, ::forgetPictures)),
            settings = RenameSettingsStore(settingsFile),
            losesFavourites = Build.VERSION.SDK_INT == Build.VERSION_CODES.R,
            clean = CleanDependencies(
                files = metadata,
                cleaner = BatchCleaner(metadata, stores.renames),
                settings = CleanSettingsStore(settingsFile, pictures.resolve(CLEANED_FOLDER).path),
            ),
            tags = TagDependencies(
                files = metadata,
                tagger = BatchTagger(metadata, stores.renames),
                settings = TagSettingsStore(settingsFile),
            ),
        )
    }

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

    /**
     * Forgets every remembered picture. They are remembered by path, and after a rename or a move a path can have
     * another photo: showing the old picture there would have the user delete the wrong one. All of them, because it
     * is rare and reading them again is cheap; asking each file for its date instead would cost the main thread.
     */
    private fun forgetPictures() {
        SingletonImageLoader.get(this).memoryCache?.clear()
    }

    /** Saves open sessions now (the app is going to the background). Does nothing if none was ever opened. */
    fun saveOpenSessions() {
        if (organizerLazy.isInitialized()) organizer.liveSessions.flushAll()
    }

    private companion object {
        const val IMAGE_MEMORY_SHARE = 0.2

        /** Where cleaned copies go at first, in Pictures. */
        const val CLEANED_FOLDER = "Cleaned"
    }
}

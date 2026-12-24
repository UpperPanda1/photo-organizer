package org.rafee_m.photo

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.data.AndroidRenameLibrary
import org.rafee_m.photo.core.data.BatchRenamer
import org.rafee_m.photo.core.data.RenameLibrary
import org.rafee_m.photo.core.data.SETTINGS_FILE_NAME
import org.rafee_m.photo.core.data.openSettingsDataStore
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.BatchDependencies
import org.rafee_m.photo.feature.batch.rename.RenameSettingsStore
import java.io.File
import java.nio.file.Files

/** The batch tools on real files in [folder], a database in memory and a settings file; only the index is made up. */
internal class BatchFixture {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    val folder = RenameFolder(Files.createTempDirectory("DCIM").toFile())
    val files = WatchedRenameFiles()
    val library = IndexedLibrary(AndroidRenameLibrary(context))

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val settingsFile = File(Files.createTempDirectory("settings").toFile(), SETTINGS_FILE_NAME)
    val settings = RenameSettingsStore(openSettingsDataStore(settingsFile.toOkioPath(), scope))
    val renamer = BatchRenamer(openStores(context, inMemory = true).renames, files)
    val deps = BatchDependencies(library, renamer, settings, losesFavourites = false)

    /** Photos called [names], taken a day and a second apart in this order. */
    fun photos(vararg names: String) {
        library.index = names.mapIndexed { i, name ->
            val file = folder.add(name)
            RenameFile(file.path, file.length(), file.lastModified(), takenMillis = i * DAY_AND_A_SECOND)
        }
    }

    fun names(): Set<String> = folder.contents().keys

    fun close() = runBlocking { scope.coroutineContext.job.cancelAndJoin() }

    private companion object {
        const val DAY_AND_A_SECOND = (24 * 60 * 60 + 1) * 1_000L
    }
}

/** [index] instead of MediaStore, and a look at which photos are opened; the rest is the [real] library. */
internal class IndexedLibrary(private val real: RenameLibrary) : RenameLibrary by real {
    var index: List<RenameFile> = emptyList()
    val opened = mutableListOf<String>()

    /** Held back while not complete. */
    var mayOpen = CompletableDeferred(Unit)

    override suspend fun photos(sources: List<String>, mediaTypes: Set<MediaType>) = index

    override suspend fun withCameraData(files: List<RenameFile>): List<RenameFile> {
        mayOpen.await()
        opened += files.map { it.name }
        // Taken abroad: the camera's clock shows another hour than the phone's.
        return files.map { it.copy(takenTime = it.takenMillis?.let(::phoneTime)?.copy(hour = 9)) }
    }

    /** From 20 February 2025, 14:15:03 on, whatever the machine's time zone. */
    override fun phoneTime(millis: Long): PhotoTime {
        val seconds = (millis / 1_000).toInt()
        return PhotoTime(2025, 2, 20 + seconds / 86_400 % 8, 14, 15, 3 + seconds % 50)
    }
}

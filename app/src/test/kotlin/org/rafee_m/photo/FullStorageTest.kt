package org.rafee_m.photo

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.data.Stores
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.data.testFileOperations
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupSettingsStore
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsViewModel
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsViewModel
import org.rafee_m.photo.feature.organizer.SwiperSettingsStore
import org.rafee_m.photo.feature.organizer.picker.NewSessionViewModel
import org.rafee_m.photo.feature.organizer.picker.PickerFailure
import org.rafee_m.photo.feature.organizer.picker.PickerStep
import org.rafee_m.photo.feature.organizer.review.ApplyState
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewViewModel
import org.rafee_m.photo.feature.organizer.sessions.SessionsViewModel
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersViewModel
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeViewModel
import org.rafee_m.photo.feature.settings.AppSettingsStore

/**
 * People clear out photos because the phone is full, and then the app cannot write its own records. That must never end
 * it: not while a setting is changed, a session is made or renamed, and least of all in the middle of Apply.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class FullStorageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var stores: Stores
    private val uncaught = mutableListOf<Throwable>()
    private val usualHandler = Thread.getDefaultUncaughtExceptionHandler()

    private class Library(var failing: Boolean = false) : MediaLibrary {
        override fun roots() = listOf(StorageRoot("/sd", "", removable = false))
        override suspend fun list(folder: String) = emptyList<FolderEntry>()
        override suspend fun scan(setup: SessionSetup): List<SessionItem> =
            if (failing) throw SecurityException("no access") else listOf(photo(1), photo(2))
    }

    /** Every write fails, as on a phone without a free byte. */
    private object FullDataStore : DataStore<Preferences> {
        override val data = flowOf(emptyPreferences())

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            throw IOException("no space left on device")
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        stores = openStores(context)
        synchronized(uncaught) { uncaught.clear() }
        Thread.setDefaultUncaughtExceptionHandler { _, error -> synchronized(uncaught) { uncaught += error } }
    }

    @After
    fun tearDown() {
        Thread.setDefaultUncaughtExceptionHandler(usualHandler)
        Dispatchers.resetMain()
    }

    /** Whether the database takes no more writes; reading still works. */
    private suspend fun setFull(full: Boolean) {
        stores.folders.universalFolders() // opened, so that its tables exist
        SQLiteDatabase.openDatabase(context.getDatabasePath("photo.db").path, null, SQLiteDatabase.OPEN_READWRITE).use {
            for (table in Tables) for (write in listOf("INSERT", "UPDATE", "DELETE")) {
                val name = "full_${table}_$write"
                it.execSQL(
                    if (full) {
                        "CREATE TRIGGER $name BEFORE $write ON $table BEGIN SELECT RAISE(ABORT, 'disk full'); END"
                    } else {
                        "DROP TRIGGER $name"
                    },
                )
            }
        }
    }

    private suspend fun session(vararg decisions: Decision, folder: Long? = null) = stores.sessions.create(
        SessionSetup("s", listOf("/sd")),
        decisions.mapIndexed { i, decision ->
            photo(i + 1).copy(decision = decision, targetFolderId = folder.takeIf { decision == Decision.MOVE })
        },
    )

    /** Lets writes on the database's own threads end, then says whether one of them would have ended the app. */
    private suspend fun assertNothingEndedTheApp() {
        delay(SETTLE_MILLIS)
        assertEquals(emptyList<Throwable>(), synchronized(uncaught) { uncaught.toList() })
    }

    @Test
    fun aSettingThatCannotBeStoredIsLeftAsItWas() = runBlocking {
        AppSettingsStore(FullDataStore).update { it.copy(pureBlack = true) }
        SwiperSettingsStore(FullDataStore).run {
            update { it.copy(haptics = false) }
            reset()
        }
        DedupSettingsStore(FullDataStore).run {
            update { it.copy(findScene = false) }
            reset()
            updateSearchLocations { listOf("/sd/a") }
            assertEquals(DedupConfig(), config.first())
        }
    }

    @Test
    fun aSelectionThatCannotBeReadSaysSo() = runBlocking {
        val library = Library(failing = true)
        val picker = NewSessionViewModel(library, stores.sessions, stores.folders, UniversalPlacement.END)
        picker.toggle(FolderEntry("/sd/a", "a", type = null))

        picker.next()

        withTimeout(TIMEOUT) { picker.state.first { !it.creating } }
        assertEquals(PickerFailure.NOT_READ, picker.state.value.failure)
        assertEquals(PickerStep.SOURCES, picker.state.value.step)

        library.failing = false
        picker.next()
        assertEquals(null, picker.state.value.failure)
        assertEquals(PickerStep.FOLDERS, picker.state.value.step)
        assertNothingEndedTheApp()
    }

    @Test
    fun aSessionThatCannotBeSavedSaysSoAndCanBeTriedAgain() = runBlocking {
        val picker = NewSessionViewModel(Library(), stores.sessions, stores.folders, UniversalPlacement.END)
        picker.toggle(FolderEntry("/sd/a", "a", type = null))
        picker.next()
        val created = CompletableDeferred<Long>()
        setFull(true)

        picker.start { created.complete(it) }

        withTimeout(TIMEOUT) { picker.state.first { it.failure == PickerFailure.NOT_SAVED } }
        assertFalse(picker.state.value.creating)
        assertFalse(created.isCompleted)
        assertNothingEndedTheApp()

        setFull(false)
        picker.start { created.complete(it) }
        val id = withTimeout(TIMEOUT) { created.await() }
        assertEquals(2, stores.sessions.load(id)!!.items.size)
        assertEquals(null, picker.state.value.failure)
    }

    /** The photos are dealt with either way; what could not be written down is still in the session, to apply again. */
    @Test
    fun applyGoesOnAndSaysThatItsRecordsAreBehind() = runBlocking {
        val files = testFileOperations(allowRename = true)
        val id = session(Decision.DELETE, Decision.KEEP, Decision.DELETE)
        val sessions = LiveSessions(stores.sessions, MainScope())
        val review = ReviewViewModel(sessions, stores.folders, stores.sessions, files, id)
        withTimeout(TIMEOUT) { review.state.first { it is ReviewScreenState.Ready } }
        setFull(true)

        review.startApply()

        val result = withTimeout(TIMEOUT) { review.apply.first { it is ApplyState.Finished } } as ApplyState.Finished
        assertTrue(result.notSaved)
        assertEquals(2, result.applied)
        assertNothingEndedTheApp()

        setFull(false)
        review.dismissApplyResult()
        review.startApply()
        withTimeout(TIMEOUT) { review.apply.first { it == ApplyState.Finished(2, emptyList(), stopped = false) } }
        assertEquals(listOf("2.jpg"), stores.sessions.load(id)!!.items.map { it.name })
    }

    @Test
    fun changesToSessionsAndFoldersThatCannotBeWrittenDoNoHarm() = runBlocking {
        val cats = stores.folders.add("/sd/Cats").id
        val id = session(Decision.UNDECIDED, Decision.MOVE, folder = cats)
        stores.folders.setSessionFolders(id, listOf(cats))
        val scan = stores.dedup.create("d", listOf("/sd"), setOf(MediaType.PHOTO))
        val swipe = SwipeViewModel(LiveSessions(stores.sessions, MainScope()), stores.folders, Library(), id)
        withTimeout(TIMEOUT) { swipe.state.first { it is SwipeScreenState.Ready } }
        setFull(true)

        SessionsViewModel(stores.sessions).run {
            rename(id, "new")
            delete(id)
        }
        DedupSessionsViewModel(stores.dedup).run {
            rename(scan, "new")
            delete(scan)
        }
        swipe.addFolders(listOf("/sd/Dogs"))
        swipe.reorderFolders(emptyList())
        swipe.removeFolder(cats)
        UniversalFoldersViewModel(stores.folders, Library()).add(listOf("/sd/Dogs"))
        NewSessionViewModel(Library(), stores.sessions, stores.folders, UniversalPlacement.END).run {
            addFolders(listOf("/sd/Dogs"))
            starFolder("/sd/Dogs")
            saveUniversal()
        }
        DedupSettingsViewModel(DedupSettingsStore(FullDataStore), stores.hashes, null).clearSaved()

        assertNothingEndedTheApp()
        assertEquals("s", stores.sessions.load(id)!!.info.setup.name)
        assertEquals("d", stores.dedup.session(scan)!!.name)
    }

    private companion object {
        const val TIMEOUT = 5_000L
        const val SETTLE_MILLIS = 300L
        val Tables = listOf("session", "item", "folder", "session_folder", "dedup_session", "file_hash")

        fun photo(n: Int) = SessionItem(0, "/sd/$n.jpg", "$n.jpg", 10, 0, 0, MediaType.PHOTO)
    }
}

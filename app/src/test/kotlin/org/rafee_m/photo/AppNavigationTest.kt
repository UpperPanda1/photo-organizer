package org.rafee_m.photo

import android.Manifest
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsTestTags
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsTestTags
import org.rafee_m.photo.feature.home.HomeTestTags
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.TrayStyle
import org.rafee_m.photo.feature.organizer.settings.SwiperSettingsTestTags
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersTestTags
import org.rafee_m.photo.feature.settings.SettingsTestTags
import org.rafee_m.photo.feature.settings.ThemeMode
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** Drives the real [MainActivity], so theme, navigation and manifest are exercised together. */
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val storage = TemporaryFolder()

    private fun pressSystemBack() {
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(text).assertIsDisplayed()
    }

    /**
     * [block]'s result, run on the main thread as the app does, with that thread's queue kept running until it is done.
     * `runBlocking` here blocked the very thread a settings write can be waiting for: the test hung for good now and
     * then (`CHANGES.md` 2026-12-23).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> onMain(block: suspend CoroutineScope.() -> T): T {
        val result = CoroutineScope(Dispatchers.Main.immediate).async(block = block)
        val end = System.nanoTime() + DATABASE_TIMEOUT_MILLIS * 1_000_000
        while (!result.isCompleted) {
            check(System.nanoTime() < end) { "no answer from the store or the settings" }
            ShadowLooper.idleMainLooper()
            Thread.sleep(1)
        }
        return result.getCompleted()
    }

    private fun assertOnHome() {
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).assertIsDisplayed()
    }

    /** On the settings screen (wherever it is scrolled to: it keeps its position when returned to). */
    private fun assertOnSettings() {
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasTestTag(SettingsTestTags.SWIPER_SETTINGS)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun startsOnHome() {
        assertOnHome()
    }

    @Test
    fun startingTheAppDoesNotCreateTheOrganizersObjects() {
        assertOnHome()
        // Database, media library and sessions are built when the organizer is first opened, not at start-up.
        assertFalse((composeRule.activity.application as PhotoApp).organizerCreated)
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        composeRule.waitForIdle()
        assertTrue((composeRule.activity.application as PhotoApp).organizerCreated)
    }

    @Test
    fun eachEntryPointOpensItsOwnScreen() {
        composeRule.onNodeWithTag(HomeTestTags.DEDUPLICATOR_CARD).performClick()
        waitForText("No scans yet") // Find Duplicates' session list, empty
        pressSystemBack()
        assertOnHome()
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        assertOnSettings()
        pressSystemBack()
        assertOnHome()
    }

    @Test
    fun findDuplicatesNewScanOpensThePickerForCheckingAndBackReturnsToTheList() {
        composeRule.onNodeWithTag(HomeTestTags.DEDUPLICATOR_CARD).performClick()
        waitForText("No scans yet")
        composeRule.onNodeWithTag(DedupTestTags.NEW_SCAN).performClick()

        waitForText("Choose what to check")
        pressSystemBack()

        waitForText("No scans yet")
    }

    /** Home, the tools' list, the picker, the new names, and out again: the whole way on a real file. */
    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun aFolderIsRenamedFromTheHomeScreen() {
        val app = composeRule.activity.application as PhotoApp
        shadowOf(app).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        @Suppress("DEPRECATION")
        val folder = RenameFolder(Environment.getExternalStorageDirectory().resolve("Pets").apply { mkdirs() })
        val photo = folder.add("IMG_1.jpg")
        Robolectric.setupContentProvider(AndroidMediaLibraryTest.FakeMediaProvider::class.java, MediaStore.AUTHORITY)
        AndroidMediaLibraryTest.FakeMediaProvider.instance = AndroidMediaLibraryTest.FakeMediaProvider(
            listOf(arrayOf(photo.path, photo.length(), photo.lastModified() / 1_000, 0L, 0, 0, null, 1)),
        )
        composeRule.onNodeWithTag(HomeTestTags.BATCH_CARD).performScrollTo().performClick()
        waitForTag(BatchTestTags.RENAME_TOOL)
        composeRule.onNodeWithTag(BatchTestTags.RENAME_TOOL).performClick()
        waitForText("Choose what to rename")
        composeRule.onNodeWithText("Internal storage").performClick()
        waitForText("Pets")
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_CHECKBOX, useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).performClick()
        waitForTag(BatchTestTags.PATTERN)
        composeRule.onNodeWithTag(BatchTestTags.PATTERN).performTextReplacement("Cat {number}")
        fun waitForPreview() = composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodes(hasText("IMG_1.jpg → Cat 1.jpg")).fetchSemanticsNodes().isNotEmpty()
        }
        waitForPreview()

        // Another look at the picker takes away neither what is ticked nor what was typed.
        pressSystemBack()
        waitForTag(OrganizerTestTags.NEXT_BUTTON)
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).performClick()
        waitForPreview()

        composeRule.onNodeWithTag(BatchTestTags.RENAME).performClick()

        waitForTag(BatchTestTags.RUN_CLOSE)
        assertEquals(setOf("Cat 1.jpg"), folder.contents().keys)
        composeRule.onNodeWithTag(BatchTestTags.RUN_CLOSE).performClick()
        waitForTag(BatchTestTags.LAST_UNDO) // the list again: picker and form are gone
        pressSystemBack()
        assertOnHome()
    }

    /**
     * A new scan: the picker's Next (nothing ticked) opens the predefined search locations; back returns to the
     * picker; a ticked location alone is checked; the results replace picker and step on the stack.
     */
    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun aNewScanCanCheckOnlyAPredefinedLocationTickedInTheStepAfterThePicker() {
        val app = composeRule.activity.application as PhotoApp
        // Storage access the Android 10 way: Robolectric cannot answer Android 11's "all files access" check
        // (`Environment.isExternalStorageManager` throws there). The navigation is the same on every version.
        shadowOf(app).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        val cats = storage.newFolder("Cats").path
        val gone = storage.root.resolve("Trips").path
        onMain { app.dedupSettings.updateSearchLocations { listOf(cats, gone) } }
        composeRule.onNodeWithTag(HomeTestTags.DEDUPLICATOR_CARD).performClick()
        waitForText("No scans yet")
        composeRule.onNodeWithTag(DedupTestTags.NEW_SCAN).performClick()
        waitForText("Choose what to check")

        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).performClick()
        waitForTag(SearchLocationsTestTags.row(cats))
        composeRule.onNodeWithTag(SearchLocationsTestTags.START).assertIsNotEnabled() // nothing to check yet
        waitForMarks(1) // the other one; looked up on the real storage
        pressSystemBack()
        waitForText("Choose what to check")
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).performClick()
        waitForTag(SearchLocationsTestTags.row(cats))

        // Renamed in another app meanwhile, and back again: the step looks each time it is shown.
        val elsewhere = storage.root.resolve("Cats 2025")
        leaveTheAppAndComeBack { assertTrue(File(cats).renameTo(elsewhere)) }
        waitForMarks(2)
        leaveTheAppAndComeBack { assertTrue(elsewhere.renameTo(File(cats))) }
        waitForMarks(1)
        composeRule.onNodeWithTag(SearchLocationsTestTags.row(cats)).performClick()
        composeRule.onNodeWithTag(SearchLocationsTestTags.START).assertTextEquals("Find duplicates").performClick()

        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            onMain { app.dedup.store.sessions.first() }.map { it.name to it.sources } ==
                listOf("Cats" to listOf(cats))
        }
        waitForTag(DedupTestTags.RESCAN) // the session's results
        pressSystemBack()
        waitForTag(DedupTestTags.NEW_SCAN) // the session list: picker and step are gone
        composeRule.onNodeWithTag(SearchLocationsTestTags.START).assertDoesNotExist()
    }

    /** On a full phone, which is when people look for duplicates: the step stays, says so and can be tried again. */
    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun aScanThatCannotBeSavedSaysSoAndCanBeTriedAgain() {
        val app = composeRule.activity.application as PhotoApp
        shadowOf(app).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        val cats = storage.newFolder("Cats").path
        onMain { app.dedupSettings.updateSearchLocations { listOf(cats) } }
        composeRule.onNodeWithTag(HomeTestTags.DEDUPLICATOR_CARD).performClick()
        waitForText("No scans yet") // the database is open: its tables exist
        composeRule.onNodeWithTag(DedupTestTags.NEW_SCAN).performClick()
        waitForText("Choose what to check")
        composeRule.onNodeWithTag(OrganizerTestTags.NEXT_BUTTON).performClick()
        waitForTag(SearchLocationsTestTags.row(cats))
        composeRule.onNodeWithTag(SearchLocationsTestTags.row(cats)).performClick()

        onDatabase("CREATE TRIGGER full BEFORE INSERT ON dedup_session BEGIN SELECT RAISE(ABORT, 'disk full'); END")
        composeRule.onNodeWithTag(SearchLocationsTestTags.START).performClick()
        waitForText("The scan could not be saved. The phone’s storage may be full: free some space and try again.")

        onDatabase("DROP TRIGGER full")
        composeRule.onNodeWithTag(SearchLocationsTestTags.START).assertIsEnabled().performClick()
        waitForTag(DedupTestTags.RESCAN) // the session's results
        assertEquals(1, onMain { app.dedup.store.sessions.first() }.size)
    }

    private fun onDatabase(statement: String) {
        val path = composeRule.activity.getDatabasePath("photo.db").path
        SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READWRITE).use { it.execSQL(statement) }
    }

    @Test
    fun findDuplicatesSettingsOpenFromSettingsAndAChangeIsStored() {
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        assertOnSettings()
        composeRule.onNodeWithTag(SettingsTestTags.DEDUP_SETTINGS).performScrollTo().performClick()
        waitForTag(DedupSettingsTestTags.HIDDEN)

        composeRule.onNodeWithTag(DedupSettingsTestTags.ROTATIONS).performScrollTo().performClick()

        val app = composeRule.activity.application as PhotoApp
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper() // the app's settings flow is collected on the main thread
            app.dedupConfigState.value?.rotations == true
        }
        pressSystemBack()
        assertOnSettings()
    }

    @Test
    fun aPredefinedSearchLocationRemovedInSettingsIsStoredAndAddOpensTheFolderPicker() {
        val app = composeRule.activity.application as PhotoApp
        onMain { app.dedupSettings.updateSearchLocations { listOf("/sd/Cats", "/sd/Dogs") } }
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        assertOnSettings()
        composeRule.onNodeWithTag(SettingsTestTags.DEDUP_SETTINGS).performScrollTo().performClick()
        waitForTag(DedupSettingsTestTags.SEARCH_LOCATIONS)
        composeRule.onNodeWithTag(DedupSettingsTestTags.SEARCH_LOCATIONS).performClick()
        waitForTag(SearchLocationsTestTags.remove("/sd/Cats"))

        composeRule.onNodeWithTag(SearchLocationsTestTags.remove("/sd/Cats")).performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper() // the write starts from the main thread's queue
            onMain { app.dedupSettings.searchLocations.first() } == listOf("/sd/Dogs")
        }

        // The organizer's folder picker, handed over by the app; back at its storage roots closes it.
        composeRule.onNodeWithTag(SearchLocationsTestTags.ADD).performClick()
        waitForText("Choose folders")
        pressSystemBack()
        composeRule.onNodeWithTag(SearchLocationsTestTags.ADD).assertIsDisplayed()
        pressSystemBack()
        waitForText("Dogs") // the link on the Find Duplicates page names it
    }

    @Test
    fun organizerOpensItsSessionListAndANewSessionAsksForStorageAccess() {
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("No sessions yet") // the list comes from the database, on its own thread

        composeRule.onNodeWithTag(OrganizerTestTags.NEW_SESSION_BUTTON).performClick()
        composeRule.onNodeWithText("Allow access to your photos").assertIsDisplayed()

        pressSystemBack()
        waitForText("No sessions yet")
        pressSystemBack()
        assertOnHome()
    }

    @Test
    fun swipingInASessionIsSavedAndShowsInTheSessionList() {
        val store = (composeRule.activity.application as PhotoApp).organizer.store
        onMain {
            store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")

        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasTestTag(OrganizerTestTags.SWIPE_CARD)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 left").assertIsDisplayed()

        pressSystemBack() // leaving the screen saves the session
        waitForText("2 left of 3")
    }

    @Test
    fun storedSwiperOptionsReachTheSwipeScreen() {
        val app = composeRule.activity.application as PhotoApp
        onMain {
            app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
            app.swiperSettings.update { it.copy(stripVisible = false, trayVisible = false) }
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasTestTag(OrganizerTestTags.SWIPE_CARD)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(OrganizerTestTags.STRIP_HANDLE).assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.TRAY_HANDLE).assertDoesNotExist()
    }

    private fun leaveTheAppAndComeBack(meanwhile: () -> Unit) {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        meanwhile()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    /** Waits until so many of the predefined search locations are marked as not found. */
    private fun waitForMarks(count: Int) = composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
        composeRule.onAllNodes(hasText("Folder not found")).fetchSemanticsNodes().size == count
    }

    private fun waitForTag(tag: String) = composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
        composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    /**
     * Swipe & Organize opens from the session list and from an open session; the session follows every change on
     * return, including the options it used to read only when it opened (the tray's starting layout).
     */
    @Test
    fun swiperSettingsOpenFromTheSessionListAndAnOpenSessionFollowsThem() {
        val app = composeRule.activity.application as PhotoApp
        onMain {
            app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSIONS_SETTINGS).performClick()
        waitForTag(SwiperSettingsTestTags.HAPTICS)
        pressSystemBack()
        waitForText("3 left of 3")

        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithContentDescription("Show as grid").assertExists() // the tray starts as a row
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_SETTINGS).performClick()
        waitForTag(SwiperSettingsTestTags.HAPTICS)
        composeRule.onNodeWithTag(SwiperSettingsTestTags.trayStyle(TrayStyle.GRID)).performScrollTo().performClick()
        composeRule.onNodeWithTag(SwiperSettingsTestTags.STRIP).performScrollTo().performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            app.swiperConfigState.value.let { it?.trayStyle == TrayStyle.GRID && !it.stripVisible }
        }
        pressSystemBack()

        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithContentDescription("Show as one row").assertExists()
        composeRule.onNodeWithTag(OrganizerTestTags.STRIP_HANDLE).assertDoesNotExist()
        composeRule.onNodeWithText("3 left").assertIsDisplayed() // the same session, nothing decided
    }

    @Test
    fun theFullScreenViewerOpensFromTheCardAndBackReturnsToTheSameCard() {
        val app = composeRule.activity.application as PhotoApp
        onMain {
            app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        waitForText("2 left")

        composeRule.onNodeWithTag(OrganizerTestTags.CARD_FULL_SCREEN).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).assertExists()
        pressSystemBack()

        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).assertDoesNotExist()
        composeRule.onNodeWithText("2 left").assertIsDisplayed() // still in the session, on the same photo
        composeRule.onNodeWithContentDescription("2.jpg").assertExists()
    }

    /**
     * A gesture option changed in Settings while a session is open applies to that session on return: with "Same
     * distance up and down" on, a slow drag down by 35 % of the card's width undoes; before, it sprang back.
     */
    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun aChangedSwipeDistanceOptionAppliesToTheOpenSession() {
        val app = composeRule.activity.application as PhotoApp
        onMain {
            app.swiperSettings.update { it.copy(stripVisible = false, trayVisible = false) }
            app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithTag(OrganizerTestTags.KEEP_BUTTON).performClick()
        waitForText("2 left")
        val card = composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).fetchSemanticsNode().size
        assertTrue("30 % of the height is more than 35 % of the width", card.height * 0.3f > card.width * 0.35f + 12)
        fun slowDragDown() {
            val distance = card.width * 0.35f + 12 // plus the touch slop the card trails by
            composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput {
                down(center)
                repeat(40) { moveBy(Offset(0f, distance / 40), delayMillis = 50) }
                up()
            }
            composeRule.waitForIdle()
        }
        slowDragDown()
        composeRule.onNodeWithText("2 left").assertIsDisplayed() // sprang back

        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_SETTINGS).performClick()
        waitForTag(SwiperSettingsTestTags.SAME_DISTANCE_UP_DOWN)
        composeRule.onNodeWithTag(SwiperSettingsTestTags.SAME_DISTANCE_UP_DOWN).performScrollTo().performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            app.swiperConfigState.value?.sameDistanceUpDown == true
        }
        pressSystemBack()
        waitForTag(OrganizerTestTags.SWIPE_CARD)

        slowDragDown()
        waitForText("3 left") // the keep was undone
    }

    /** On a video, the card's full-screen button opens the video player's full screen, not the photo viewer. */
    @Test
    fun theCardsFullScreenButtonOpensAVideoInThePlayer() {
        val app = composeRule.activity.application as PhotoApp
        onMain {
            app.organizer.store.create(
                SessionSetup("Clips", listOf("/sd/Clips")),
                listOf(SessionItem(0, "/sd/Clips/1.mp4", "1.mp4", 1, 1, 1, MediaType.VIDEO)),
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("1 left of 1")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.SWIPE_CARD)

        composeRule.onNodeWithTag(OrganizerTestTags.CARD_FULL_SCREEN).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_FULL_SCREEN).assertExists()
        composeRule.onNodeWithTag(OrganizerTestTags.FULL_SCREEN_VIEWER).assertDoesNotExist()
        pressSystemBack()

        composeRule.onNodeWithTag(OrganizerTestTags.VIDEO_FULL_SCREEN).assertDoesNotExist()
        composeRule.onNodeWithText("1 left").assertIsDisplayed() // back on the card, still undecided
    }

    /**
     * The swipe route connects the card's long-press folder list to the session: choosing a folder records a move
     * into it, also with the tray hidden in the settings.
     */
    @Test
    fun aFolderChosenFromTheCardsLongPressListIsAMoveInTheSession() {
        val app = composeRule.activity.application as PhotoApp
        val id = onMain {
            app.swiperSettings.update { it.copy(trayVisible = false) }
            val id = app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
            app.organizer.folders.setSessionFolders(id, listOf(app.organizer.folders.add("/sd/Cats").id))
            id
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithTag(OrganizerTestTags.TRAY_HANDLE).assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput { longClick() }
        waitForText("Cats")
        composeRule.onNodeWithText("Cats").performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            onMain { app.organizer.liveSessions.acquire(id) }!!.let { live ->
                (live.engine.totals.count(Decision.MOVE) == 1).also { app.organizer.liveSessions.release(live) }
            }
        }
        waitForText("2 left")
    }

    /** The review route connects sorting a group and a batch decision to the session (not just the screen). */
    @Test
    fun reviewSortsAGroupAndAppliesABatchDecisionToTheSession() {
        val app = composeRule.activity.application as PhotoApp
        val id = onMain {
            app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map {
                    val size = it * 1_000_000L
                    SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", size, 1, 1, MediaType.PHOTO, Decision.DELETE)
                },
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("All sorted · 3 items")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.REVIEW_BUTTON)
        composeRule.onNodeWithTag(OrganizerTestTags.REVIEW_BUTTON).performClick()
        waitForTag(OrganizerTestTags.reviewSort("delete"))

        composeRule.onNodeWithTag(OrganizerTestTags.reviewSort("delete")).performClick()
        composeRule.onNodeWithText("Largest first").performClick()
        waitForText("3 · 6.0 MB · Largest first")

        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(OrganizerTestTags.BATCH_KEEP).performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            onMain { app.organizer.liveSessions.acquire(id) }!!.let { live ->
                (live.engine.totals.count(Decision.KEEP) == 1).also { app.organizer.liveSessions.release(live) }
            }
        }
    }

    @Test
    fun theTrayLayoutChosenWithItsHandleSurvivesASettingsVisitThatLeftTheLayoutAlone() {
        val app = composeRule.activity.application as PhotoApp
        onMain {
            app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithTag(OrganizerTestTags.TRAY_STYLE).performClick() // row → grid for this screen

        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_SETTINGS).performClick()
        waitForTag(SwiperSettingsTestTags.HAPTICS)
        composeRule.onNodeWithTag(SwiperSettingsTestTags.HAPTICS).performScrollTo().performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            app.swiperConfigState.value?.haptics == false
        }
        pressSystemBack()

        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithContentDescription("Show as one row").assertExists()
    }

    /** A handle choice replaced by a new setting stays forgotten when the setting goes back to the old value. */
    @Test
    fun aReplacedHandleChoiceDoesNotComeBackWithTheOldSetting() {
        val app = composeRule.activity.application as PhotoApp
        onMain {
            app.organizer.store.create(
                SessionSetup("Holiday", listOf("/sd/Holiday")),
                (1..3).map { SessionItem(0, "/sd/Holiday/$it.jpg", "$it.jpg", 1, it.toLong(), 1, MediaType.PHOTO) },
            )
        }
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        waitForText("3 left of 3")
        composeRule.onNodeWithTag(OrganizerTestTags.SESSION_CARD).performClick()
        waitForTag(OrganizerTestTags.SWIPE_CARD)
        composeRule.onNodeWithTag(OrganizerTestTags.TRAY_STYLE).performClick() // row → grid, chosen under "row"

        fun chooseInSettings(style: TrayStyle) {
            composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_SETTINGS).performClick()
            waitForTag(SwiperSettingsTestTags.HAPTICS)
            composeRule.onNodeWithTag(SwiperSettingsTestTags.trayStyle(style)).performScrollTo().performClick()
            composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
                ShadowLooper.idleMainLooper()
                app.swiperConfigState.value?.trayStyle == style
            }
            pressSystemBack()
            waitForTag(OrganizerTestTags.SWIPE_CARD)
        }
        chooseInSettings(TrayStyle.GRID)
        chooseInSettings(TrayStyle.CHIPS)

        composeRule.onNodeWithContentDescription("Show as grid").assertExists() // the setting's row, not the old grid
    }

    @Test
    fun settingsChosenOnBothSettingsPagesAreStored() {
        val app = composeRule.activity.application as PhotoApp
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        assertOnSettings()
        composeRule.onNodeWithTag(SettingsTestTags.themeMode(ThemeMode.DARK)).performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper() // the stored value arrives through the main thread's queue
            app.appSettingsState.value?.themeMode == ThemeMode.DARK
        }

        composeRule.onNodeWithTag(SettingsTestTags.SWIPER_SETTINGS).performScrollTo().performClick()
        waitForText("Swipe & Organize")
        composeRule.onNodeWithTag(SwiperSettingsTestTags.HAPTICS).performScrollTo().performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            app.swiperConfigState.value?.haptics == false
        }
        pressSystemBack()
        assertOnSettings()
    }

    @Test
    fun aUniversalFolderRemovedInSettingsIsStored() {
        val app = composeRule.activity.application as PhotoApp
        val (cats, dogs) = onMain {
            val folders = app.organizer.folders
            listOf(folders.add("/sd/Cats"), folders.add("/sd/Dogs")).also { list ->
                folders.setUniversalPaths(list.map { it.path })
            }
        }
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        assertOnSettings()
        composeRule.onNodeWithTag(SettingsTestTags.SWIPER_SETTINGS).performScrollTo().performClick()
        waitForText("Swipe & Organize")
        composeRule.onNodeWithTag(SwiperSettingsTestTags.UNIVERSAL_FOLDERS).performScrollTo().performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasTestTag(UniversalFoldersTestTags.remove(cats.id))).fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag(UniversalFoldersTestTags.remove(cats.id)).performClick()
        composeRule.waitUntil(DATABASE_TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper() // the write starts from the main thread's queue
            onMain { app.organizer.folders.universalFolders() }.map { it.id } == listOf(dogs.id)
        }
        pressSystemBack()
        waitForText("Dogs") // the link on the Swipe & Organize page names it
    }

    @Test
    fun toolbarBackArrowReturnsHome() {
        composeRule.onNodeWithTag(HomeTestTags.DEDUPLICATOR_CARD).performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertOnHome()
    }

    @Test
    fun currentScreenSurvivesActivityRecreation() {
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        composeRule.activityRule.scenario.recreate()
        assertOnSettings()
        pressSystemBack()
        assertOnHome()
    }

    /**
     * Forward, back-arrow and system-back share one short transition; the library defaults (700 ms fades and a
     * shrink on system back) made leaving a screen look slow and inconsistent.
     */
    @Test
    fun leavingAScreenFinishesWithinTheSharedTransitionTime() {
        composeRule.onNodeWithTag(HomeTestTags.SETTINGS_BUTTON).performClick()
        assertOnSettings()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithContentDescription("Back").performClick()
        // With the clock paused, each frame needs an explicit idle so the transition's coroutines run.
        repeat(TRANSITION_BUDGET_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }

        assertOnHome()
    }

    /**
     * On the home screen the app must not intercept Back, so the system handles it and leaves the app.
     * (Asserted through the dispatcher because what "leaving" does to the activity differs per Android version.)
     */
    @Test
    fun appInterceptsBackOnlyAwayFromHome() {
        assertEquals(false, appInterceptsBack())
        composeRule.onNodeWithTag(HomeTestTags.ORGANIZER_CARD).performClick()
        composeRule.waitForIdle()
        assertEquals(true, appInterceptsBack())
    }

    private companion object {
        /** 25 frames = 400 ms: above the shared transition's duration, well below the library default of 700 ms. */
        const val TRANSITION_BUDGET_FRAMES = 25
        const val DATABASE_TIMEOUT_MILLIS = 5_000L
    }

    private fun appInterceptsBack(): Boolean {
        var intercepts = false
        composeRule.activityRule.scenario.onActivity {
            intercepts = it.onBackPressedDispatcher.hasEnabledCallbacks()
        }
        return intercepts
    }
}

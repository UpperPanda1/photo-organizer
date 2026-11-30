package org.rafee_m.photo

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupDependencies
import org.rafee_m.photo.feature.dedup.DedupResultsRoute
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper
import java.time.Duration

/** The results route with its real state holder: opening a set, choosing in it, comparing, dismissing. */
@RunWith(AndroidJUnit4::class)
class DedupResultsRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val stores = openStores(context, inMemory = true)
    private val files = FakeDedupFiles()
    private val operations = FakeFileOperations(files)
    private val deps = DedupDependencies(stores.dedup, DedupScanner(files, stores.hashes), files, operations)
    private val original = "/sd/DCIM/Camera/b.jpg"
    private val copy = "/sd/WhatsApp/b.jpg"

    @Before
    fun open() {
        val picture = FakeDedupFiles.picture(seed = 2)
        files.photo(original, picture)
        files.photo(copy, FakeDedupFiles.shrunk(picture, 200))
        files.photo("/sd/DCIM/Camera/c.jpg", FakeDedupFiles.picture(seed = 3))
        val id = runBlocking { stores.dedup.create("Camera", listOf("/sd"), setOf(MediaType.PHOTO)) }
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                DedupResultsRoute(deps, id, MutableStateFlow(DedupConfig()), onBack = {}, onOpenSettings = {})
            }
        }
        waitForTag(DedupTestTags.setCard(original))
    }

    private fun waitForTag(tag: String) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun openTheSet() {
        composeRule.onNodeWithTag(
            DedupTestTags.RESULTS_LIST
        ).performScrollToNode(hasTestTag(DedupTestTags.setCard(original)))
        composeRule.onNodeWithTag(DedupTestTags.setCard(original)).performClick()
        waitForTag(DedupTestTags.DETAIL)
    }

    private fun showRow(path: String) =
        composeRule.onNodeWithTag(DedupTestTags.DETAIL_LIST).performScrollToNode(hasTestTag(DedupTestTags.row(path)))

    @Test
    fun aSuggestionAcceptedInTheSetShowsMarkedInTheResults() {
        openTheSet()
        showRow(copy)
        composeRule.onNodeWithTag(
            DedupTestTags.delete(copy)
        ).assertTextEquals("Delete?").assertIsNotSelected().performClick()
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).assertTextEquals("Delete").assertIsSelected()
        showRow(original)
        composeRule.onNodeWithTag(DedupTestTags.delete(original)).assertIsNotEnabled() // the last kept one

        composeRule.onNodeWithTag(DedupTestTags.DONE_NEXT).performClick() // the only set: Done closes

        composeRule.onNodeWithTag(
            DedupTestTags.BAR_SUMMARY
        ).assertTextEquals("Marked 1 · frees 24 B · 0 suggestions open")
    }

    @Test
    fun markAllTurnsIntoUnmarkAllWhichPutsTheSuggestionsBack() {
        composeRule.onNodeWithTag(DedupTestTags.MARK_ALL).assertTextEquals("Mark all suggestions").performClick()
        composeRule.onNodeWithTag(
            DedupTestTags.BAR_SUMMARY
        ).assertTextEquals("Marked 1 · frees 24 B · 0 suggestions open")

        composeRule.onNodeWithTag(DedupTestTags.MARK_ALL).assertTextEquals("Unmark all suggestions").performClick()

        composeRule.onNodeWithTag(
            DedupTestTags.BAR_SUMMARY
        ).assertTextEquals("Marked 0 · frees 0 B · 1 suggestion open")
        composeRule.onNodeWithTag(DedupTestTags.MARK_ALL).assertTextEquals("Mark all suggestions")
    }

    @Test
    fun keepBothInCompareKeepsBoth() {
        openTheSet()
        showRow(copy)
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).performClick()
        composeRule.onNodeWithTag(DedupTestTags.DETAIL_LIST).performScrollToNode(hasTestTag(DedupTestTags.COMPARE))
        composeRule.onNodeWithTag(DedupTestTags.COMPARE).performClick()
        waitForTag(DedupTestTags.COMPARE_SCREEN)

        composeRule.onNodeWithTag(DedupTestTags.KEEP_BOTH).performClick()

        composeRule.onNodeWithTag(DedupTestTags.COMPARE_SCREEN).assertDoesNotExist()
        showRow(copy)
        composeRule.onNodeWithTag(DedupTestTags.keep(copy)).assertIsSelected()
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).assertIsNotSelected()
    }

    @Test
    fun notDuplicatesClosesTheSetAndItLeavesTheResults() {
        openTheSet()

        composeRule.onNodeWithTag(DedupTestTags.NOT_DUPLICATES).performClick()

        composeRule.waitUntil(TIMEOUT) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodes(hasTestTag(DedupTestTags.DETAIL)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag(DedupTestTags.setCard(original)).assertDoesNotExist()
    }

    @Test
    fun aMarkedPhotoIsDeletedFiveSecondsAfterTheConfirmation() {
        openTheSet()
        showRow(copy)
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).performClick()
        composeRule.onNodeWithTag(DedupTestTags.DONE_NEXT).performClick()

        composeRule.onNodeWithTag(DedupTestTags.DELETE_MARKED).performClick()
        composeRule.onNodeWithTag(DedupTestTags.CONFIRM_DELETE).performClick()
        composeRule.onNodeWithTag(DedupTestTags.WAITING).assertTextEquals("Deleting 1 photo in 5 s")
        assertEquals(emptyList<String>(), operations.deleted)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        waitForTag(DedupTestTags.DELETE_CLOSE)

        composeRule.onNodeWithText("1 photo deleted · 24 B freed.").assertExists()
        assertEquals(listOf(copy), operations.deleted)
        composeRule.onNodeWithTag(DedupTestTags.DELETE_CLOSE).performClick()
        composeRule.onNodeWithText("No duplicates found").assertExists()
    }

    @Test
    fun openingASetDuringTheWaitCancelsIt() {
        openTheSet()
        showRow(copy)
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).performClick()
        composeRule.onNodeWithTag(DedupTestTags.DONE_NEXT).performClick()
        composeRule.onNodeWithTag(DedupTestTags.DELETE_MARKED).performClick()
        composeRule.onNodeWithTag(DedupTestTags.CONFIRM_DELETE).performClick()

        openTheSet()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        composeRule.waitForIdle()

        assertEquals(emptyList<String>(), operations.deleted)
    }

    @Test
    fun aDeleteWaitingWhenTheAppGoesToTheBackgroundIsCancelled() {
        openTheSet()
        showRow(copy)
        composeRule.onNodeWithTag(DedupTestTags.delete(copy)).performClick()
        composeRule.onNodeWithTag(DedupTestTags.DONE_NEXT).performClick()
        composeRule.onNodeWithTag(DedupTestTags.DELETE_MARKED).performClick()
        composeRule.onNodeWithTag(DedupTestTags.CONFIRM_DELETE).performClick()
        composeRule.onNodeWithTag(DedupTestTags.WAITING).assertExists()

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED) // Home
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()

        assertEquals(emptyList<String>(), operations.deleted)
        composeRule.onNodeWithTag(DedupTestTags.WAITING).assertDoesNotExist()
        composeRule.onNodeWithTag(DedupTestTags.DELETE_MARKED).assertExists()
    }

    private companion object {
        const val TIMEOUT = 20_000L
    }
}

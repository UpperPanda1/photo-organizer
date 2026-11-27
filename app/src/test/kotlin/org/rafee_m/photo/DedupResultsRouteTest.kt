package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.AndroidFileOperations
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.DedupDependencies
import org.rafee_m.photo.feature.dedup.DedupResultsRoute
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.robolectric.shadows.ShadowLooper

/** The results route with its real state holder: opening a set, choosing in it, comparing, dismissing. */
@RunWith(AndroidJUnit4::class)
class DedupResultsRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val stores = openStores(context, inMemory = true)
    private val files = FakeDedupFiles()
    private val deps =
        DedupDependencies(stores.dedup, DedupScanner(files, stores.hashes), files, AndroidFileOperations(context))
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

    private companion object {
        const val TIMEOUT = 20_000L
    }
}

package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.DedupSessionInfo
import org.rafee_m.photo.core.data.ScanProgress
import org.rafee_m.photo.core.data.ScanStep
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.results.ResultsActions
import org.rafee_m.photo.feature.dedup.results.ResultsScreen
import org.rafee_m.photo.feature.dedup.results.ResultsState
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsScreen
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Find Duplicates session list and results screen: what they show and what they report. */
@RunWith(AndroidJUnit4::class)
class DedupScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reported = mutableListOf<String>()
    private var state by mutableStateOf<ResultsState>(ResultsState.Loading)

    private val actions = ResultsActions(
        onBack = { reported += "back" },
        onOpenSettings = { reported += "settings" },
        onRescan = { reported += "rescan" },
        onStop = { reported += "stop" },
        onFilter = { reported += "filter:$it" },
        onLevel = { reported += "level:$it" },
        onMarkAllSuggestions = { reported += "markAll" },
        onUnmarkAllSuggestions = { reported += "unmarkAll" },
        onOpenSet = { reported += "open:$it" },
    )

    private fun showResults(initial: ResultsState) {
        state = initial
        composeRule.setContent { PhotoTheme(dynamicColor = false) { ResultsScreen("Camera +1", state, actions) } }
    }

    @Test
    fun aScanShowsItsStepProgressAndReusedResultsAndStops() {
        showResults(ResultsState.Scanning(ScanProgress(ScanStep.FINGERPRINTS, 1204, 4812, 3600)))

        composeRule.onNodeWithText("Looking at photos").assertExists()
        composeRule.onNodeWithText("1204 of 4812").assertExists()
        composeRule.onNodeWithText("Using 3600 saved results").assertExists()
        composeRule.onNodeWithText("Progress is saved").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.STOP).performClick()

        assertEquals(listOf("stop"), reported)
    }

    @Test
    fun aStoppedScanOffersToContinue() {
        showResults(ResultsState.Stopped)
        composeRule.onNodeWithTag(DedupTestTags.CONTINUE).performClick()
        assertEquals(listOf("rescan"), reported)
    }

    @Test
    fun resultsShowEachKindWithItsSetsAndReportChoices() {
        showResults(ResultsState.Ready(DedupSamples.results()))

        composeRule.onNodeWithText("All 3").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.section(SetKind.EXACT)).assertExists()
        composeRule.onNodeWithTag(DedupTestTags.setCard(DedupSamples.exact.key)).assertExists()
        composeRule.onNodeWithText("3 identical files · Camera, Media, Download").assertExists()
        composeRule.onNodeWithText("Marked 2 · frees 6.0 MB · 7 suggestions open").assertExists()

        composeRule.onNodeWithTag(DedupTestTags.filter(SetKind.SIMILAR)).performClick()
        scrollTo(DedupTestTags.level(SimilarityLevel.LOOSE)).performClick()
        scrollTo(DedupTestTags.setCard(DedupSamples.similar.key)).performClick()
        composeRule.onNodeWithTag(DedupTestTags.MARK_ALL).performClick()

        assertEquals(
            listOf("filter:SIMILAR", "level:LOOSE", "open:${DedupSamples.similar.key}", "markAll"),
            reported,
        )
    }

    @Test
    fun aClosedSectionHidesItsSets() {
        showResults(ResultsState.Ready(DedupSamples.results()))

        composeRule.onNodeWithTag(DedupTestTags.section(SetKind.EXACT)).performClick()

        composeRule.onNodeWithTag(DedupTestTags.setCard(DedupSamples.exact.key)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measuring
    fun theBarsLabelsShowWholeOnA360DpPhone() {
        showResults(ResultsState.Ready(DedupSamples.results()))
        composeRule.onTextIn(DedupTestTags.MARK_ALL, "Mark all suggestions").assertTextFits()
    }

    @Test
    fun withEverySuggestionShownMarkedTheButtonUnmarksThem() {
        showResults(ResultsState.Ready(DedupSamples.results().copy(openSuggestions = 0, markedSuggestions = 2)))
        composeRule.onNodeWithTag(DedupTestTags.MARK_ALL)
            .assertTextEquals("Unmark all suggestions")
            .assertIsEnabled()
            .performClick()
        assertEquals(listOf("unmarkAll"), reported)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measuring
    fun unmarkAllShowsWholeOnA360DpPhone() {
        showResults(ResultsState.Ready(DedupSamples.results().copy(openSuggestions = 0, markedSuggestions = 2)))
        composeRule.onTextIn(DedupTestTags.MARK_ALL, "Unmark all suggestions").assertTextFits()
    }

    @Test
    fun withNothingToAcceptMarkAllIsOff() {
        showResults(ResultsState.Ready(DedupSamples.results().copy(openSuggestions = 0)))
        composeRule.onNodeWithTag(DedupTestTags.MARK_ALL).assertIsNotEnabled()
    }

    @Test
    fun noDuplicatesSaysWhatWasCheckedAndKeepsTheLevelControlToLoosenIt() {
        showResults(ResultsState.Ready(DedupSamples.results(sets = emptyList())))

        composeRule.onNodeWithText("No duplicates found").assertExists()
        composeRule.onNodeWithText("4812 photos and videos were checked.").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.level(SimilarityLevel.LOOSE)).performClick()
        assertEquals(listOf("level:LOOSE"), reported)
    }

    @Test
    fun withSimilarPhotosOffNothingFoundIsAFullMessage() {
        showResults(ResultsState.Ready(DedupSamples.results(sets = emptyList()).copy(similarOn = false)))

        composeRule.onNodeWithText("No duplicates found").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.level(SimilarityLevel.LOOSE)).assertDoesNotExist()
    }

    @Test
    fun theSessionListShowsEachSessionsStateAndAsksBeforeDeleting() {
        val sessions = listOf(
            DedupSamples.session(1, "Camera +1", scanned = true, sets = 46, bytes = 182_000_000),
            DedupSamples.session(2, "Download", scanned = true),
            DedupSamples.session(3, "Pictures", scanned = false),
        )
        val deleted = mutableListOf<Long>()
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                DedupSessionsScreen(sessions, {}, { reported += "new" }, { reported += "open:$it" }, {}, { _, _ -> }, {
                    deleted += it
                })
            }
        }

        composeRule.onNodeWithText("46 sets · up to 182.0 MB").assertExists()
        composeRule.onNodeWithText("No duplicates found").assertExists()
        composeRule.onNodeWithText("Not scanned yet").assertExists()
        composeRule.onAllNodes(hasText("DCIM/Camera +1 more")).assertCountEquals(sessions.size)
        composeRule.onNodeWithTag(DedupTestTags.NEW_SCAN).performClick()
        composeRule.onNodeWithText("Pictures").performClick()

        composeRule.onAllNodesWithTagFirst(DedupTestTags.SESSION_MENU).performClick()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.onNodeWithText("Delete this session?").assertExists()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(listOf("new", "open:3"), reported)
        assertEquals(listOf(1L), deleted)
    }

    @Test
    fun anEmptySessionListExplainsTheTool() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                DedupSessionsScreen(emptyList<DedupSessionInfo>(), {}, {}, {}, {}, { _, _ -> }, {})
            }
        }
        composeRule.onNodeWithText("No scans yet").assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun aSetsFourThumbnailsFitItsCardOnANarrowPhone() {
        showResults(ResultsState.Ready(DedupSamples.results(filter = SetKind.SCENE)))
        val card = scrollTo(DedupTestTags.setCard(DedupSamples.scene.key)).fetchSemanticsNode().boundsInRoot
        val thumbnails = (0 until 4).map { i ->
            // Unmerged: the card is clickable and merges its children into one node.
            composeRule.onNodeWithContentDescription("IMG_3_$i.jpg", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
        }

        thumbnails.forEach { assertTrue("$it inside $card", it.right <= card.right && it.left >= card.left) }
        assertTrue("equal sizes", thumbnails.map { it.width }.distinct().size == 1)
    }

    /** A lazy list composes only what is on screen: scroll the list itself to the node. */
    private fun scrollTo(tag: String) = composeRule.onNodeWithTag(DedupTestTags.RESULTS_LIST)
        .performScrollToNode(hasTestTag(tag))
        .let { composeRule.onNodeWithTag(tag) }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagFirst(tag: String) =
        onAllNodes(hasTestTag(tag))[0]
}

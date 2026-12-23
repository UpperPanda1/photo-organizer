package org.rafee_m.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupTestTags
import org.rafee_m.photo.feature.dedup.results.DeleteActions
import org.rafee_m.photo.feature.dedup.results.DeletePlan
import org.rafee_m.photo.feature.dedup.results.DeleteState
import org.rafee_m.photo.feature.dedup.results.NotDeleted
import org.rafee_m.photo.feature.dedup.results.NotDeletedReason
import org.rafee_m.photo.feature.dedup.results.Results
import org.rafee_m.photo.feature.dedup.results.ResultsActions
import org.rafee_m.photo.feature.dedup.results.ResultsScreen
import org.rafee_m.photo.feature.dedup.results.ResultsState

/** What each step of deleting shows on the results screen, and what it reports. */
@RunWith(AndroidJUnit4::class)
class DedupDeleteScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reported = mutableListOf<String>()
    private var delete by mutableStateOf<DeleteState>(DeleteState.Idle)

    private val deleteActions = DeleteActions(
        onDelete = { reported += "delete" },
        onConfirm = { reported += "confirm" },
        onCancel = { reported += "cancel" },
        onUndo = { reported += "undo" },
        onStop = { reported += "stop" },
        onRetry = { reported += "retry" },
        onClose = { reported += "close" },
    )

    private fun show(results: Results = DedupSamples.results()) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            ResultsScreen(
                "Camera +1",
                ResultsState.Ready(results),
                ResultsActions({}, {}, {}, {}, {}, {}, {}, {}, {}),
                delete = delete,
                deleteActions = deleteActions,
            )
        }
    }

    @Test
    fun deleteCountsTheMarkedPhotosAndIsOffWithNone() {
        show(DedupSamples.results().copy(markedCount = 0, markedBytes = 0))
        composeRule.onNodeWithTag(DedupTestTags.DELETE_MARKED).assertTextEquals("Delete 0").assertIsNotEnabled()
    }

    @Test
    fun theQuestionNamesEachKindTheSpaceAndThatItIsPermanent() {
        show()
        composeRule.onNodeWithTag(DedupTestTags.DELETE_MARKED).assertTextEquals("Delete 2").assertIsEnabled()
            .performClick()
        val kinds = mapOf(SetKind.EXACT to 2, SetKind.SIMILAR to 1)
        delete = DeleteState.Confirm(DeletePlan(setOf("a", "b", "c"), kinds, 6_400_000))

        composeRule.onNodeWithText("Delete 3 photos?").assertExists()
        composeRule.onNodeWithText("Exact copies: 2").assertExists()
        composeRule.onNodeWithText("Similar photos: 1").assertExists()
        composeRule.onNodeWithText("Frees 6.4 MB.").assertExists()
        composeRule.onNodeWithText(
            "Similar and same-scene photos are not identical copies",
            substring = true
        ).assertExists()
        composeRule.onNodeWithText("Deleted photos cannot be recovered. You have 5 seconds to undo.").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.CONFIRM_DELETE).performClick()

        assertEquals(listOf("delete", "confirm"), reported)
    }

    @Test
    fun exactCopiesAloneNeedNoWarningAboutSimilarPhotos() {
        delete = DeleteState.Confirm(DeletePlan(setOf("a"), mapOf(SetKind.EXACT to 1), 3_000_000))
        show()
        composeRule.onNodeWithText("Delete 1 photo?").assertExists()
        composeRule.onNodeWithText("not identical copies", substring = true).assertDoesNotExist()
    }

    @Test
    fun theWaitCountsDownInTheBarWithUndo() {
        delete = DeleteState.Waiting(count = 3, secondsLeft = 4)
        show()

        composeRule.onNodeWithTag(DedupTestTags.WAITING).assertTextEquals("Deleting 3 photos in 4 s")
        composeRule.onNodeWithTag(DedupTestTags.DELETE_MARKED).assertDoesNotExist()
        composeRule.onNodeWithTag(DedupTestTags.UNDO).performClick()

        assertEquals(listOf("undo"), reported)
    }

    @Test
    fun theOutcomeListsWhatStayedAndOffersRetryOnlyForRefusals() {
        delete = DeleteState.Finished(
            deleted = 2,
            freedBytes = 3_400_000,
            notDeleted = listOf(
                NotDeleted("/sd/Download/a.jpg", NotDeletedReason.CHANGED),
                NotDeleted("/sd/WhatsApp/b.jpg", NotDeletedReason.REFUSED),
            ),
            stopped = false,
        )
        show()

        composeRule.onNodeWithText("2 photos deleted · 3.4 MB freed.").assertExists()
        composeRule.onNodeWithText("2 photos were not deleted:").assertExists()
        composeRule.onNodeWithText("a.jpg: changed since the scan; scan again").assertExists()
        composeRule.onNodeWithText("b.jpg: not allowed by the system").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.DELETE_RETRY).performClick()

        delete = DeleteState.Finished(1, 0, listOf(NotDeleted("/sd/a.jpg", NotDeletedReason.KEEPER_CHANGED)), false)
        composeRule.onNodeWithTag(DedupTestTags.DELETE_RETRY).assertDoesNotExist()
        composeRule.onNodeWithTag(DedupTestTags.DELETE_CLOSE).performClick()

        assertEquals(listOf("retry", "close"), reported)
    }

    /** An ejected card refuses every photo on it: only the lines on screen may be built, or the outcome freezes. */
    @Test
    fun anOutcomeWithThousandsOfRefusalsBuildsOnlyTheLinesOnScreen() {
        val refused = (1..3_000).map { NotDeleted("/sd/$it.jpg", NotDeletedReason.REFUSED) }
        delete = DeleteState.Finished(deleted = 0, freedBytes = 0, notDeleted = refused, stopped = false)
        show()

        val lines = composeRule.onAllNodesWithText("not allowed by the system", substring = true)
            .fetchSemanticsNodes().size
        assertTrue("$lines lines built", lines in 1..100)
    }

    @Test
    fun progressCanOnlyBeStopped() {
        delete = DeleteState.Running(done = 3, total = 8)
        show()
        composeRule.onNodeWithText("Deleting… 3 of 8").assertExists()
        composeRule.onNodeWithTag(DedupTestTags.DELETE_STOP).performClick()
        assertEquals(listOf("stop"), reported)
    }
}

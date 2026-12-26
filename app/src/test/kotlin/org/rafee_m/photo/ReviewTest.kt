package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FileOperations
import org.rafee_m.photo.core.data.LiveSessions
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.review.ApplyFailure
import org.rafee_m.photo.feature.organizer.review.ApplyState
import org.rafee_m.photo.feature.organizer.review.ReviewItem
import org.rafee_m.photo.feature.organizer.review.ReviewScreen
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewSection
import org.rafee_m.photo.feature.organizer.review.ReviewSelection
import org.rafee_m.photo.feature.organizer.review.ReviewState
import org.rafee_m.photo.feature.organizer.review.ReviewViewModel
import org.robolectric.annotation.Config

/** The review screen: grouping on the real store (shared with swiping) and the screen's behaviour. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi") // a phone-sized screen, like the screenshot tests
class ReviewTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun item(n: Int, decision: Decision = Decision.UNDECIDED, folder: Long? = null) =
        SessionItem(n.toLong(), "/sd/$n.jpg", "$n.jpg", n * 1_000_000L, 0, 0, MediaType.PHOTO, decision, folder)

    @Test
    fun groupsBySectionAndSharesChangesWithTheSwipeScreen() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
            val sessions = LiveSessions(stores.sessions, MainScope())
            val (id, cats, trips) = runBlocking {
                val cats = stores.folders.add("/sd/Cats")
                val trips = stores.folders.add("/sd/Trips")
                val decided = listOf(
                    item(1, Decision.KEEP),
                    item(2, Decision.MOVE, trips.id),
                    item(3, Decision.DELETE),
                    item(4, Decision.MOVE, cats.id),
                    item(5),
                )
                Triple(stores.sessions.create(SessionSetup("s", listOf("/sd")), decided), cats, trips)
            }
            val swipe = runBlocking { sessions.acquire(id)!! }
            val review = ReviewViewModel(sessions, stores.folders, stores.sessions, NoFiles, id)

            val state = awaitReady(review) { it.sections.size == 5 }
            assertEquals(
                listOf(Decision.DELETE, Decision.MOVE, Decision.MOVE, Decision.KEEP, Decision.UNDECIDED),
                state.sections.map { it.decision },
            )
            assertEquals(listOf(cats, trips), state.sections.filter { it.decision == Decision.MOVE }.map { it.folder })
            assertEquals(Triple(1, 2, 3_000_000L), Triple(state.deleteCount, state.moveCount, state.freedBytes))

            review.change(index = 4, decision = Decision.DELETE)

            val after = awaitReady(review) { it.deleteCount == 2 }
            assertEquals(4, after.sections.size)
            assertEquals(Decision.DELETE, swipe.engine.itemAt(4).decision) // same live session as swiping
            assertEquals(true, swipe.engine.isFinished)
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** Folders belong to a session (owner, 2026-11-21): the ones used by other sessions are not offered here. */
    @Test
    fun onlyTheSessionsFoldersAreOfferedInItsOrderAndAMoveElsewhereKeepsItsName() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
            val sessions = LiveSessions(stores.sessions, MainScope())
            val id = runBlocking {
                val old = stores.folders.add("/sd/Other session")
                val cats = stores.folders.add("/sd/Cats")
                val trips = stores.folders.add("/sd/Trips")
                val moves = listOf(old, cats, trips).mapIndexed { i, f -> item(i + 1, Decision.MOVE, f.id) }
                stores.sessions.create(SessionSetup("s", listOf("/sd")), moves)
                    .also { stores.folders.setSessionFolders(it, listOf(trips.id, cats.id)) }
            }
            val review = ReviewViewModel(sessions, stores.folders, stores.sessions, NoFiles, id)

            val state = awaitReady(review) { it.folders.isNotEmpty() && it.sections.all { s -> s.folder != null } }

            assertEquals(listOf("Trips", "Cats"), state.folders.map { it.name })
            assertEquals(listOf("Trips", "Cats", "Other session"), state.sections.map { it.folder?.name })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun restartClearsEveryDecisionAndSwipingStartsAgainFromTheFirst() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
            val sessions = LiveSessions(stores.sessions, MainScope(), saveDelayMillis = 0)
            val id = runBlocking {
                val cats = stores.folders.add("/sd/Cats")
                val decided = listOf(item(1, Decision.KEEP), item(2, Decision.MOVE, cats.id), item(3), item(4))
                stores.sessions.create(SessionSetup("s", listOf("/sd")), decided)
            }
            val swipe = runBlocking { sessions.acquire(id)!! }
            swipe.edit { decide(Decision.DELETE) } // 3
            val review = ReviewViewModel(sessions, stores.folders, stores.sessions, NoFiles, id)
            val before = awaitReady(review) { it.deleteCount == 1 }
            review.toggleSelected(before.sections.first().items.first().item.id)

            assertEquals(true, review.restart())
            assertEquals(emptySet<Long>(), review.selection.value) // nothing stays selected

            val after = awaitReady(review) { it.sections.map { s -> s.decision } == listOf(Decision.UNDECIDED) }
            assertEquals(4, after.sections.single().items.size)
            assertEquals(0 to 0, after.deleteCount to after.moveCount)
            assertEquals("1.jpg", swipe.engine.current?.name) // the swipe screen starts again at the first photo
            assertEquals(false, swipe.engine.canUndo)
            runBlocking { swipe.flush() }
            val stored = runBlocking { stores.sessions.load(id)!! }
            assertEquals(List(4) { Decision.UNDECIDED }, stored.items.map { it.decision }) // and it was saved
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun eachSectionSortsOnItsOwnAndKeepsItsOrderThroughChanges() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
            val sessions = LiveSessions(stores.sessions, MainScope())
            // Sizes 1..6 MB; deletes 1, 3, 5 and keeps 2, 4, 6, all in session order.
            val items = (1..6).map { item(it, if (it % 2 == 1) Decision.DELETE else Decision.KEEP) }
            val id = runBlocking { stores.sessions.create(SessionSetup("s", listOf("/sd")), items) }
            val review = ReviewViewModel(sessions, stores.folders, stores.sessions, NoFiles, id)
            awaitReady(review) { it.sections.size == 2 }

            review.sortSection("delete", SortChoice.LARGEST)

            val sorted = awaitReady(review) { it.sections.first().sort == SortChoice.LARGEST }
            assertEquals(listOf("5.jpg", "3.jpg", "1.jpg"), sorted.sections[0].items.map { it.item.name })
            assertEquals(listOf("2.jpg", "4.jpg", "6.jpg"), sorted.sections[1].items.map { it.item.name }) // alone
            assertEquals(null, sorted.sections[1].sort)

            review.change(index = 1, decision = Decision.DELETE) // 2.jpg joins the sorted section in its place
            val joined = awaitReady(review) { it.deleteCount == 4 }
            assertEquals(listOf("5.jpg", "3.jpg", "2.jpg", "1.jpg"), joined.sections[0].items.map { it.item.name })

            review.sortSection("delete", null) // back to the session's order
            val back = awaitReady(review) { it.sections.first().sort == null }
            assertEquals(listOf("1.jpg", "2.jpg", "3.jpg", "5.jpg"), back.sections[0].items.map { it.item.name })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun aBatchDecisionReachesTheSelectedPhotosOfEveryGroupAndEndsTheSelection() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val stores = openStores(ApplicationProvider.getApplicationContext(), inMemory = true)
            val sessions = LiveSessions(stores.sessions, MainScope())
            val items = listOf(item(1, Decision.DELETE), item(2, Decision.KEEP), item(3), item(4, Decision.KEEP))
            val id = runBlocking { stores.sessions.create(SessionSetup("s", listOf("/sd")), items) }
            val review = ReviewViewModel(sessions, stores.folders, stores.sessions, NoFiles, id)
            val ready = awaitReady(review) { it.sections.size == 3 }
            val ids = ready.sections.flatMap { s -> s.items.map { it.item.id } }.toSet()

            review.toggleSelected(ids.first { it != ids.last() }) // one from "delete"
            review.setSelected(ready.sections.last().items.map { it.item.id }, selected = true) // all "undecided"
            review.setSelected(ready.sections[1].items.map { it.item.id }.take(1), selected = true) // one "keep"
            assertEquals(3, review.selection.value.size)
            review.changeSelected(Decision.DELETE)

            val after = awaitReady(review) { it.deleteCount == 3 }
            assertEquals(listOf(Decision.DELETE, Decision.KEEP), after.sections.map { it.decision })
            assertEquals(emptySet<Long>(), review.selection.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private object NoFiles : FileOperations {
        override suspend fun isChanged(path: String, sizeBytes: Long, modifiedMillis: Long) = false

        override suspend fun delete(path: String) = error("not used")
        override suspend fun move(path: String, targetFolder: String) = error("not used")
        override fun announce(paths: Collection<String>) = Unit
    }

    private fun awaitReady(viewModel: ReviewViewModel, condition: (ReviewState) -> Boolean): ReviewState = runBlocking {
        withTimeout(5_000) {
            viewModel.state.first { it is ReviewScreenState.Ready && condition(it.state) } as ReviewScreenState.Ready
        }.state
    }

    private val changes = mutableListOf<Triple<Int, Decision, Long?>>()
    private var applied = 0
    private var restarted = 0
    private val sorts = mutableListOf<Pair<String, SortChoice?>>()

    private fun show(state: ReviewState, apply: ApplyState = ApplyState.Idle) = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            ReviewScreen(
                screen = ReviewScreenState.Ready(state),
                onBack = {},
                onChange = { index, decision, folder -> changes += Triple(index, decision, folder) },
                apply = apply,
                onConfirmApply = { applied++ },
                onRestart = { restarted++ },
                onSortSection = { key, choice -> sorts += key to choice },
            )
        }
    }

    private val cats = TargetFolder(7, "/sd/Cats", "Cats", 0)

    private fun sampleState(withWork: Boolean = true): ReviewState {
        val delete = ReviewSection(Decision.DELETE, listOf(ReviewItem(0, item(1, Decision.DELETE))), 1_000_000)
        val keep = ReviewSection(Decision.KEEP, listOf(ReviewItem(1, item(2, Decision.KEEP))), 2_000_000)
        return ReviewState(
            name = "Camera",
            sections = if (withWork) listOf(delete, keep) else listOf(keep),
            folders = listOf(cats),
            deleteCount = if (withWork) 1 else 0,
            moveCount = 0,
            freedBytes = if (withWork) 1_000_000 else 0,
        )
    }

    @Test
    fun showsSectionsWithTotalsAndKeepsLargeSectionsClosed() {
        show(sampleState())
        composeRule.onNodeWithText("To delete").assertIsDisplayed()
        composeRule.onNodeWithText("1 · 1.0 MB").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(1)).assertDoesNotExist()

        composeRule.onNodeWithTag(OrganizerTestTags.reviewSection("keep")).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(1)).assertExists()
    }

    private fun askToApply(deletes: Int, moves: Int) {
        show(sampleState().copy(deleteCount = deletes, moveCount = moves))
        composeRule.onNodeWithTag(OrganizerTestTags.APPLY_BUTTON).performClick()
    }

    @Test
    fun applyingOnlyMovesDoesNotWarnAboutDeleting() {
        askToApply(deletes = 0, moves = 5)
        composeRule.onNodeWithText("5 will be moved to the chosen folders. Nothing is deleted.").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.CONFIRM_APPLY).assertTextEquals("Move").performClick()
        assertEquals(1, applied)
    }

    @Test
    fun applyingOnlyDeletesDoesNotSpeakOfMoving() {
        askToApply(deletes = 3, moves = 0)
        composeRule.onNodeWithText("3 will be deleted permanently. Deleted photos and videos cannot be recovered.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.CONFIRM_APPLY).assertTextEquals("Delete")
    }

    @Test
    fun applyingBothNamesBoth() {
        askToApply(deletes = 3, moves = 5)
        composeRule.onNodeWithText("3 will be deleted permanently and 5 moved", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.CONFIRM_APPLY).assertTextEquals("Delete and move")
    }

    /** An ejected card fails every photo on it: only the lines on screen may be built, or the result freezes. */
    @Test
    fun aResultWithThousandsOfFailuresBuildsOnlyTheLinesOnScreen() {
        val failures = (1..3_000).map { ApplyFailure(item(it, Decision.DELETE), FailureReason.NO_STORAGE) }
        show(sampleState(), ApplyState.Finished(applied = 0, failures = failures, stopped = false))

        val lines = composeRule.onAllNodesWithText("its storage is not connected", substring = true)
            .fetchSemanticsNodes().size
        assertTrue("$lines lines built", lines in 1..100)
    }

    @Test
    fun aPhotoChangedSinceIsListedWithTheReason() {
        val failure = ApplyFailure(item(1, Decision.DELETE), FailureReason.CHANGED)
        show(sampleState(), ApplyState.Finished(applied = 0, failures = listOf(failure), stopped = false))
        composeRule.onNodeWithText("${failure.item.name}: changed since this session began, left as it is")
            .assertIsDisplayed()
    }

    @Test
    fun eachSectionHasItsOwnSortMenu() {
        show(sampleState().let { it.copy(sections = it.sections.map { s -> s.copy(sort = SortChoice.LARGEST) }) })
        composeRule.onNodeWithText("1 · 1.0 MB · Largest first").assertIsDisplayed() // says its order
        composeRule.onNodeWithTag(OrganizerTestTags.reviewSort("delete")).performClick()
        composeRule.onNodeWithText("Random").assertDoesNotExist() // means nothing in a review
        composeRule.onNodeWithText("Oldest first").performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.reviewSort("keep")).performClick()
        composeRule.onNodeWithText("Session order").performClick()
        assertEquals(listOf("delete" to SortChoice.OLDEST, "keep" to null), sorts)
    }

    private val batch = mutableListOf<Pair<Decision, Long?>>()

    /** The screen with selection kept the way the view model keeps it, so it reacts to every tap. */
    private fun showSelectable(state: ReviewState) = composeRule.setContent {
        var selected by remember { mutableStateOf(emptySet<Long>()) }
        PhotoTheme(dynamicColor = false) {
            ReviewScreen(
                screen = ReviewScreenState.Ready(state),
                onBack = {},
                onChange = { index, decision, folder -> changes += Triple(index, decision, folder) },
                selection = ReviewSelection(
                    ids = selected,
                    onToggle = { id -> selected = if (id in selected) selected - id else selected + id },
                    onSetAll = { ids, on -> selected = if (on) selected + ids else selected - ids.toSet() },
                    onClear = { selected = emptySet() },
                    onDecide = { decision, folder ->
                        batch += decision to folder
                        selected = emptySet()
                    },
                ),
            )
        }
    }

    @Test
    fun aLongPressStartsSelectingAndTapsThenAddOrRemove() {
        showSelectable(sampleState())
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performTouchInput { longClick() }
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()

        composeRule.onNodeWithTag(OrganizerTestTags.reviewSelectAll("keep")).performClick() // a closed group, too
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performClick() // a tap now unselects
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        assertEquals(emptyList<Triple<Int, Decision, Long?>>(), changes) // no single-photo dialog while selecting

        composeRule.onNodeWithTag(OrganizerTestTags.BATCH_KEEP).performClick()
        assertEquals(listOf(Decision.KEEP to null), batch)
        composeRule.onNodeWithText("1 selected").assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.REVIEW_RESTART).assertIsDisplayed() // the normal bar is back
    }

    @Test
    fun selectedPhotosCanBeMovedToAFolderOrLeftUndecided() {
        showSelectable(sampleState())
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(OrganizerTestTags.BATCH_MOVE).performClick()
        composeRule.onNodeWithText("Cats").performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(OrganizerTestTags.BATCH_UNDECIDED).performClick()
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(OrganizerTestTags.BATCH_DELETE).performClick()
        assertEquals(listOf(Decision.MOVE to 7L, Decision.UNDECIDED to null, Decision.DELETE to null), batch)
    }

    @Test
    fun theGroupBoxSelectsAndUnselectsTheWholeGroupAndBackEndsSelecting() {
        showSelectable(sampleState())
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(OrganizerTestTags.reviewSelectAll("delete")).performClick() // all were selected
        composeRule.onNodeWithText("1 selected").assertDoesNotExist()
        composeRule.onNodeWithTag(OrganizerTestTags.REVIEW_RESTART).assertIsDisplayed()

        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performTouchInput { longClick() }
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 selected").assertDoesNotExist()
    }

    @Test
    fun restartAsksFirstAndCancelChangesNothing() {
        show(sampleState())
        composeRule.onNodeWithTag(OrganizerTestTags.REVIEW_RESTART).performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(0, restarted)

        composeRule.onNodeWithTag(OrganizerTestTags.REVIEW_RESTART).performClick()
        composeRule.onNodeWithText("Every photo becomes undecided", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.CONFIRM_RESTART).performClick()
        assertEquals(1, restarted)
        composeRule.onNodeWithTag(OrganizerTestTags.CONFIRM_RESTART).assertDoesNotExist()
    }

    @Test
    fun tappingAThumbnailChangesItsDecision() {
        show(sampleState())
        composeRule.onNodeWithTag(OrganizerTestTags.reviewItem(0)).performClick()
        composeRule.onNodeWithText("Move to Cats").performScrollTo().performClick()
        assertEquals(listOf(Triple(0, Decision.MOVE, 7L)), changes)
    }

    @Test
    fun applyShowsItsEffectAndIsOffWithNothingToDo() {
        show(sampleState())
        composeRule.onNodeWithText("Delete 1 · Move 0 · frees 1.0 MB").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.APPLY_BUTTON).assertIsEnabled().performClick()
        assertEquals("nothing happens before confirming", 0, applied)
        composeRule.onNodeWithText(
            "1 will be deleted permanently. Deleted photos and videos cannot be recovered.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.CONFIRM_APPLY).performClick()
        assertEquals(1, applied)
    }

    @Test
    fun progressAndResultWithFailuresAreShown() {
        show(sampleState(), ApplyState.Running(done = 1, total = 3))
        composeRule.onNodeWithText("Applying… 1 of 3").assertIsDisplayed()
        composeRule.onNodeWithText("Stop").assertIsDisplayed()
    }

    @Test
    fun resultListsFailuresWithTheirReason() {
        val failure = ApplyFailure(item(9, Decision.DELETE), FailureReason.NOT_ALLOWED)
        show(sampleState(), ApplyState.Finished(applied = 2, failures = listOf(failure), stopped = false))
        composeRule.onNodeWithText("2 applied.").assertIsDisplayed()
        composeRule.onNodeWithText("9.jpg: not allowed by the system").assertIsDisplayed()
    }

    @Test
    fun applyIsOffWhenNothingIsToBeDeletedOrMoved() {
        show(sampleState(withWork = false))
        composeRule.onNodeWithText("Nothing to delete or move.").assertIsDisplayed()
        composeRule.onNodeWithTag(OrganizerTestTags.APPLY_BUTTON).assertIsNotEnabled()
    }
}

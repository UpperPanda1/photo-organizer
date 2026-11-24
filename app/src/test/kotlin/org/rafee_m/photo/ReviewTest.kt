package org.rafee_m.photo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import org.rafee_m.photo.feature.organizer.review.ReviewState
import org.rafee_m.photo.feature.organizer.review.ReviewViewModel
import org.robolectric.annotation.Config

/** The review screen: grouping on the real store (shared with swiping) and the screen's behaviour. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi") // a phone-sized screen, like the screenshot tests
class ReviewTest {
    @get:Rule
    val composeRule = createComposeRule()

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
            awaitReady(review) { it.deleteCount == 1 }

            review.restart()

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

    private object NoFiles : FileOperations {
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
            "1 will be deleted permanently and 0 moved into their folders. " +
                "Deleted photos and videos cannot be recovered.",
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

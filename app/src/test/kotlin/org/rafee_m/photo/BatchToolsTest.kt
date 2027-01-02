package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.RenameOutcome
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.batch.BatchToolsRoute
import org.robolectric.shadows.ShadowLooper
import org.rafee_m.photo.feature.batch.BatchTestTags as Tags

/** The tools' list with the last rename: undone days later, or finished first when it was cut off. */
@RunWith(AndroidJUnit4::class)
class BatchToolsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val batch = BatchFixture()
    private var renames = 0
    private var cleans = 0
    private var tags = 0

    @After
    fun tearDown() = batch.close()

    /** Renames a.jpg and b.jpg; only the first when [cutOff]. */
    private fun renameBefore(cutOff: Boolean): RenameOutcome {
        batch.photos("a.jpg", "b.jpg")
        if (cutOff) batch.files.allowed = 1
        val made = batch.folder.batch("a.jpg", "b.jpg")
        return runBlocking { batch.renamer.start(made, made.plan(RenameFolder.rule("Trip {number}"))) }
            .also { batch.files.allowed = Int.MAX_VALUE }
    }

    private fun show() = composeRule.setContent {
        PhotoTheme(dynamicColor = false) {
            BatchToolsRoute(
                batch.deps,
                onBack = {},
                onRename = { renames++ },
                onClean = { cleans++ },
                onTags = { tags++ },
            )
        }
    }

    private fun waitFor(tag: String) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitUntilGone(tag: String) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isEmpty()
    }

    @Test
    fun withoutARenameThereIsNothingToUndo() {
        show()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(Tags.LAST_UNDO).assertDoesNotExist()
        composeRule.onNodeWithTag(Tags.RENAME_TOOL).assertIsEnabled().performClick()
        assertEquals(1, renames)
        composeRule.onNodeWithTag(Tags.CLEAN_TOOL).assertIsEnabled().performClick()
        assertEquals(1, cleans)
        composeRule.onNodeWithTag(Tags.TAGS_TOOL).assertIsEnabled().performClick()
        assertEquals(1, tags)
    }

    @Test
    fun theLastRenameIsUndoneAfterAQuestion() {
        renameBefore(cutOff = false)
        show()
        waitFor(Tags.LAST_UNDO)
        composeRule.onNodeWithTag(Tags.LAST_UNDO).performClick()
        composeRule.onNodeWithText("2 files get their first names back.").assertExists()
        assertEquals(setOf("Trip 1.jpg", "Trip 2.jpg"), batch.names())

        composeRule.onNodeWithTag(Tags.CONFIRM_UNDO).performClick()

        waitFor(Tags.RUN_CLOSE)
        assertEquals(setOf("a.jpg", "b.jpg"), batch.names())
        composeRule.onNodeWithTag(Tags.RUN_CLOSE).performClick()
        waitUntilGone(Tags.LAST_UNDO)
    }

    @Test
    fun aHalfDoneRenameIsFinishedBeforeAnother() {
        renameBefore(cutOff = true)
        assertEquals(setOf("Trip 1.jpg", "b.jpg"), batch.names())
        show()
        waitFor(Tags.LAST_CONTINUE)
        composeRule.onNodeWithText("The last rename is half done").assertExists()
        composeRule.onNodeWithTag(Tags.RENAME_TOOL).assertIsNotEnabled()
        composeRule.onNodeWithTag(Tags.TAGS_TOOL).assertIsNotEnabled()

        composeRule.onNodeWithTag(Tags.LAST_CONTINUE).performClick()

        waitFor(Tags.RUN_CLOSE)
        assertEquals(setOf("Trip 1.jpg", "Trip 2.jpg"), batch.names())
        composeRule.onNodeWithTag(Tags.RUN_CLOSE).performClick()
        waitUntilGone(Tags.LAST_CONTINUE)
        composeRule.onNodeWithTag(Tags.RENAME_TOOL).assertIsEnabled()
    }

    /** Half of the files have their first names still: the question spoke of all of them. */
    @Test
    fun undoingAHalfDoneRenameDoesNotPromiseTooMany() {
        renameBefore(cutOff = true)
        show()
        waitFor(Tags.LAST_UNDO)
        composeRule.onNodeWithTag(Tags.LAST_UNDO).performClick()
        composeRule.onNodeWithText("The files renamed so far get their first names back.").assertExists()
        composeRule.onNodeWithTag(Tags.CONFIRM_UNDO).performClick()
        waitFor(Tags.RUN_CLOSE)
        assertEquals(setOf("a.jpg", "b.jpg"), batch.names())
    }

    /** The dialog spoke of a half-done rename, and offered to "continue" one that was complete. */
    @Test
    fun anUndoThatCouldNotStartSaysThatNothingWasUndone() {
        renameBefore(cutOff = false)
        show()
        waitFor(Tags.LAST_UNDO)
        batch.files.connected = false
        composeRule.onNodeWithTag(Tags.LAST_UNDO).performClick()
        composeRule.onNodeWithTag(Tags.CONFIRM_UNDO).performClick()

        waitFor(Tags.RUN_CLOSE)
        composeRule.onNodeWithText("Nothing was undone").assertExists()
        composeRule.onNodeWithText("its storage is not connected", substring = true).assertExists()
        composeRule.onNodeWithTag(Tags.RUN_CONTINUE).assertDoesNotExist()

        composeRule.onNodeWithTag(Tags.RUN_CLOSE).performClick()
        batch.files.connected = true
        composeRule.onNodeWithTag(Tags.LAST_UNDO).performClick()
        composeRule.onNodeWithTag(Tags.CONFIRM_UNDO).performClick()
        waitFor(Tags.RUN_CLOSE)
        assertEquals(setOf("a.jpg", "b.jpg"), batch.names())
    }

    /** A card that is lost or broken comes back never, and Rename was out of reach for good. */
    @Test
    fun aHalfDoneRenameCanBeLeftAsItIs() {
        renameBefore(cutOff = true)
        batch.files.connected = false
        show()
        waitFor(Tags.LAST_LEAVE)
        composeRule.onNodeWithTag(Tags.LAST_LEAVE).performClick()
        composeRule.onNodeWithTag(Tags.RENAME_TOOL).assertIsNotEnabled()

        composeRule.onNodeWithTag(Tags.CONFIRM_LEAVE).performClick()

        waitUntilGone(Tags.LAST_LEAVE)
        composeRule.onNodeWithTag(Tags.RENAME_TOOL).assertIsEnabled()
        composeRule.onNodeWithTag(Tags.LAST_UNDO).assertDoesNotExist()
        assertEquals(setOf("Trip 1.jpg", "b.jpg"), batch.names())
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}

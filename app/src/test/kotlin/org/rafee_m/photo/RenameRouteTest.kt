package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.RenameRoute
import org.rafee_m.photo.feature.batch.rename.RenameActions
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.RenameScreen
import org.rafee_m.photo.feature.batch.rename.RenameState
import org.rafee_m.photo.feature.batch.rename.StartPoint
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.rafee_m.photo.feature.batch.BatchTestTags as Tags

/** The rename screen with its real state holder on real files: what the user taps and types, and what comes of it. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class RenameRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val batch = BatchFixture()
    private var done = 0
    private val seenWhileRunning = CountDownLatch(1)

    @After
    fun tearDown() = batch.close()

    private fun show(vararg names: String) {
        batch.photos(*names)
        open()
    }

    private fun open() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                RenameRoute(batch.deps, listOf("/any"), MediaType.entries.toSet(), onBack = {}, onDone = { done++ })
            }
        }
        waitFor(Tags.PATTERN)
    }

    private fun waitUntil(condition: () -> Boolean) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        condition()
    }

    private fun waitFor(tag: String) =
        waitUntil { composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    /** Waits until the button is on for [files]. */
    private fun waitForButton(text: String) = waitUntil {
        // Both at once: while the preview is worked out, the button has its old text and is off.
        composeRule.onAllNodes(hasTestTag(Tags.RENAME) and hasText(text) and isEnabled()).fetchSemanticsNodes().any()
    }

    private fun tap(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitForIdle()
    }

    private fun tapInList(tag: String) {
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(tag))
        tap(tag)
    }

    private fun assertPattern(pattern: String) {
        composeRule.onNodeWithTag(Tags.PATTERN).assertTextContains(pattern)
    }

    /** Waits for the name in the preview: the result, not only what the field says. */
    private fun waitForName(name: String) {
        waitUntil {
            composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.OPTIONS))
            runCatching { composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasText(name)) }.isSuccess
        }
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.PATTERN))
    }

    @Test
    fun textAndNumberSelectsTheTextToTypeOver() {
        show("IMG_1.jpg", "IMG_2.jpg")
        tap(Tags.start(StartPoint.TEXT_AND_NUMBER.name))
        assertPattern("Trip_{number}")

        composeRule.onNodeWithTag(Tags.PATTERN).performTextInput("Oslo")

        assertPattern("Oslo_{number}")
        waitForName("Oslo_1.jpg")
    }

    @Test
    fun tappedWordsGoWhereTheCursorIsAndBackspaceTakesAWholeWord() {
        show("IMG_1.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("Trip ")
        tap(Tags.insert("date"))
        tap(Tags.insert("time"))
        assertPattern("Trip {date}_{time}")

        composeRule.onNodeWithTag(Tags.PATTERN).performClick().performKeyInput {
            pressKey(Key.MoveEnd)
            pressKey(Key.Backspace)
        }

        assertPattern("Trip {date}_")
        waitForName("Trip 20250220_.jpg")
    }

    @Test
    fun aMistakeIsExplainedAndTheButtonIsOff() {
        show("IMG_1.jpg")
        waitForButton("Rename 1 file")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("a/b")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(Tags.PATTERN).assertTextContains("A file name can’t contain /", substring = true)
        composeRule.onNodeWithTag(Tags.RENAME).assertIsNotEnabled()
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("{datum}")
        composeRule.onNodeWithTag(Tags.PATTERN).assertTextContains("There is no word {datum}", substring = true)
    }

    /** Turning the phone, or coming back after the app was ended, kept every other dialog's choice but not this one. */
    @Test
    fun aHalfChosenPartOfTheOldNameSurvivesTurningThePhone() {
        batch.photos("IMG_1.jpg")
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            RenameRoute(batch.deps, listOf("/any"), MediaType.entries.toSet(), onBack = {}, onDone = {})
        }
        waitFor(Tags.PATTERN)
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("{name}")
        tapInList(Tags.word(0))
        tap(Tags.choice("RANGE"))
        composeRule.onNodeWithTag(Tags.SLICE_FROM).performTextReplacement("5")

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithTag(Tags.SLICE_FROM).assertTextContains("5")
    }

    @Test
    fun theFirstNumberIsTypedAsItShouldLook() {
        show("a.jpg", "b.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("{number}")
        tapInList(Tags.word(0))
        tap(Tags.NUMBER_AUTO)
        composeRule.onNodeWithTag(Tags.NUMBER_FIRST).performTextReplacement("010")
        composeRule.onNodeWithTag(Tags.NUMBER_STEP).performTextReplacement("0")
        composeRule.onNodeWithTag(Tags.WORD_OK).assertIsNotEnabled()
        composeRule.onNodeWithTag(Tags.NUMBER_STEP).performTextReplacement("5")
        composeRule.onNodeWithText("010, 015, 020 …").assertExists()
        tap(Tags.WORD_OK)

        waitForName("015.jpg")
        assertPattern("{number:010+5}")
        tapInList(Tags.word(0))
        tap(Tags.NUMBER_AUTO)
        tap(Tags.WORD_OK)
        assertPattern("{number}")
    }

    @Test
    fun aDateIsChosenByHowItLooksOrTyped() {
        show("a.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("{date}")
        tapInList(Tags.word(0))
        composeRule.onNodeWithTag(Tags.choice("YYYY-MM-DD")).assertTextEquals("2025-02-20").performClick()
        tap(Tags.WORD_OK)
        assertPattern("{date:YYYY-MM-DD}")

        tapInList(Tags.word(0))
        composeRule.onNodeWithTag(Tags.WORD_FORMAT).performTextReplacement("DD/MM")
        composeRule.onNodeWithTag(Tags.WORD_OK).assertIsNotEnabled()
        composeRule.onNodeWithTag(Tags.WORD_FORMAT).performTextReplacement("MMM YY")
        tap(Tags.WORD_OK)
        waitForName("Feb 25.jpg")

        tapInList(Tags.word(0))
        composeRule.onNodeWithTag(Tags.choice("YYYYMMDD")).performScrollTo().performClick()
        tap(Tags.WORD_OK)
        assertPattern("{date}")
    }

    /** Signs the resource file has to escape come out as they should be read. */
    @Test
    fun percentAndForbiddenSignsAreShownAsSuch() {
        show("a.jpg")
        tapInList(Tags.word(0))
        composeRule.onNodeWithTag(Tags.WORD_FORMAT).performTextReplacement("DD/MM")
        composeRule.onNodeWithTag(Tags.WORD_FORMAT)
            .assertTextContains("""but none of / \ : * ? " < > |""", substring = true)
        composeRule.onNodeWithText("Cancel").performClick()
        batch.files.beforeRename = {
            // On the thread that renames: the picture on the screen is the one while it runs.
            seenWhileRunning.await(TIMEOUT, TimeUnit.MILLISECONDS)
        }
        waitForButton("Rename 1 file")
        composeRule.onNodeWithTag(Tags.RENAME).performClick()
        waitFor(Tags.RUN_STOP)
        composeRule.onNodeWithText("Renaming… 0 %").assertExists()
        seenWhileRunning.countDown()
        waitFor(Tags.RUN_CLOSE)
    }

    @Test
    fun partOfTheOldNameCanBeKept() {
        show("IMG_0041.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("Trip {name}")
        tapInList(Tags.word(0))
        tap(Tags.choice("LAST"))
        composeRule.onNodeWithText("IMG_0041 → 0041").assertExists()
        tap(Tags.WORD_OK)
        waitForName("Trip 0041.jpg")

        tapInList(Tags.word(0))
        tap(Tags.choice("RANGE"))
        composeRule.onNodeWithTag(Tags.SLICE_TO).performTextReplacement("3")
        tap(Tags.WORD_OK)
        assertPattern("Trip {name:1-3}")
        waitForName("Trip IMG.jpg")
    }

    @Test
    fun findAndReplaceWorksOnTheOldName() {
        show("IMG_1.jpg", "img_2.jpg")
        tap(Tags.start(StartPoint.FIND_AND_REPLACE.name))
        waitUntil {
            composeRule.onAllNodes(hasText("With these choices every file keeps its name.")).fetchSemanticsNodes().any()
        }
        composeRule.onNodeWithTag(Tags.find(0)).performTextInput("IMG_")
        composeRule.onNodeWithTag(Tags.replaceWith(0)).performTextInput("Cat ")
        waitForButton("Rename 1 file")
        composeRule.onNodeWithText("Ignore letter case").performClick()
        waitForButton("Rename 2 files")
        waitForName("Cat 2.jpg")

        tapInList(Tags.ADD_REPLACEMENT)
        composeRule.onNodeWithTag(Tags.find(1)).performTextInput("2")
        waitForName("Cat.jpg")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.removeReplacement(0)))
        tap(Tags.removeReplacement(0))
        composeRule.onNodeWithTag(Tags.find(0)).assertTextContains("2")
        composeRule.onNodeWithTag(Tags.find(1)).assertDoesNotExist()
    }

    @Test
    fun orderAndOptionsChangeThePreview() {
        show("a.JPG", "b.JPG")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("trip {number}")
        waitForName("trip 1.JPG")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.ORDER))
        tap(Tags.ORDER)
        composeRule.onNodeWithText("Newest first").performClick()
        composeRule.onNodeWithTag(Tags.ORDER).assertTextEquals("Order: Newest first")

        tapInList(Tags.OPTIONS)
        composeRule.onNodeWithTag(Tags.BY_FOLDER).assertDoesNotExist() // one folder only
        tap(Tags.EXTENSION)
        tap(Tags.choice("WORDS"))
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        waitForName("Trip 1.jpg")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasText("Trip 1.jpg") and hasText("b.JPG"))
    }

    /** a.jpg gets the name itself; the two others get a number, which is worth a look. */
    @Test
    fun filesToCheckCanBeShownAlone() {
        show("a.jpg", "b.jpg", "c.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("Trip")
        waitForName("Trip_3.jpg")
        fun row(file: String) = hasTestTag(Tags.PREVIEW_ROW) and hasText(file)

        tapInList(Tags.TO_CHECK)
        composeRule.onNodeWithTag(Tags.TO_CHECK).assertTextEquals("To check: 2")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(row("c.jpg"))
        composeRule.onNode(row("a.jpg")).assertDoesNotExist()

        tapInList(Tags.TO_CHECK)
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(row("a.jpg"))
    }

    @Test
    fun aTapLeavesAPhotoOutAndAnotherTakesItInAgain() {
        show("a.jpg", "b.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("Trip {number}")
        waitForButton("Rename 2 files")
        fun row(file: String) = hasTestTag(Tags.PREVIEW_ROW) and hasText(file)
        fun tapRow(file: String) {
            composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(row(file))
            composeRule.onNode(row(file)).performScrollTo().performClick()
        }
        tapRow("a.jpg")
        waitForButton("Rename 1 file")
        composeRule.onNode(row("a.jpg")).assertIsOff().assertTextContains("Left out")
        composeRule.onNode(row("b.jpg")).assertIsOn().assertTextContains("Trip 1.jpg")
        composeRule.onNodeWithTag(Tags.SUMMARY).assertTextEquals("1 of 1 get a new name. You can undo it. Left out: 1.")

        tapRow("b.jpg")
        waitUntil { composeRule.onAllNodes(hasText("Every file is left out.")).fetchSemanticsNodes().any() }
        composeRule.onNodeWithTag(Tags.RENAME).assertIsNotEnabled()

        tapRow("b.jpg")
        waitForButton("Rename 1 file")
        tap(Tags.RENAME)
        waitFor(Tags.RUN_CLOSE)
        assertEquals(setOf("a.jpg", "Trip 1.jpg"), batch.names())
    }

    @Test
    fun renamedUndoneAndRenamedAgain() {
        show("a.jpg", "b.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("Trip {number}")
        waitForName("Trip 1.jpg")
        waitForButton("Rename 2 files")
        tap(Tags.RENAME)
        waitFor(Tags.RUN_UNDO)
        composeRule.onNodeWithText("2 files have their new names.").assertExists()
        assertEquals(setOf("Trip 1.jpg", "Trip 2.jpg"), batch.names())

        tap(Tags.RUN_UNDO)
        waitUntil { composeRule.onAllNodes(hasText("Undone")).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(setOf("a.jpg", "b.jpg"), batch.names())
        tap(Tags.RUN_CLOSE)
        assertEquals("still here, for another try", 0, done)

        waitForButton("Rename 2 files")
        tap(Tags.RENAME)
        waitFor(Tags.RUN_UNDO)
        tap(Tags.RUN_CLOSE)
        assertEquals(1, done)
        assertEquals(setOf("Trip 1.jpg", "Trip 2.jpg"), batch.names())
    }

    /** Said beside the button: the list can be scrolled to anywhere when it is tapped. */
    @Test
    fun filesThatChangedAreSaidWhereTheButtonIs() {
        show("a.jpg", "b.jpg")
        waitForButton("Rename 2 files")
        File(batch.folder.path("a.jpg")).delete()
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasText("b.jpg"))

        tap(Tags.RENAME)

        waitForButton("Rename 1 file")
        composeRule.onNodeWithText("Some files changed", substring = true).assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        assertEquals(setOf("b.jpg"), batch.names())
    }

    @Test
    fun aRefusedRenameNamesTheFileAndCanBeContinued() {
        show("a.jpg", "b.jpg")
        batch.files.allowed = 1
        waitForButton("Rename 2 files")
        tap(Tags.RENAME)
        waitFor(Tags.RUN_CONTINUE)
        composeRule.onNodeWithText("b.jpg: not allowed by the system.").assertExists()
        batch.files.allowed = Int.MAX_VALUE
        tap(Tags.RUN_CONTINUE)
        waitUntil { composeRule.onAllNodes(hasText("2 files have their new names.")).fetchSemanticsNodes().any() }
    }

    /** "Continue" could only stop at the same file again, however often it was tapped. */
    @Test
    fun aRenameThatCannotGoOnOffersTheWayBackOnly() {
        show("a.jpg", "b.jpg", "c.jpg")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("Trip {number}")
        var renames = 0
        batch.files.beforeRename = { if (++renames == 1) File(batch.folder.path("b.jpg")).delete() }
        waitForButton("Rename 3 files")
        tap(Tags.RENAME)
        waitFor(Tags.RUN_UNDO)
        composeRule.onNodeWithText("b.jpg: file not found.").assertExists()
        composeRule.onNodeWithText("can’t go on without this file", substring = true).assertExists()
        composeRule.onNodeWithTag(Tags.RUN_CONTINUE).assertDoesNotExist()

        tap(Tags.RUN_UNDO)
        waitUntil { composeRule.onAllNodes(hasText("Undone")).fetchSemanticsNodes().isNotEmpty() }
        tap(Tags.RUN_CLOSE)
        waitForButton("Rename 2 files")
        tap(Tags.RENAME)
        waitUntil { composeRule.onAllNodes(hasText("2 files have their new names.")).fetchSemanticsNodes().any() }
        assertEquals(setOf("Trip 1.jpg", "Trip 2.jpg"), batch.names())
    }

    /** They are remembered from the last rename, and changed names with nothing on this screen to say why. */
    @Test
    fun choicesFromMoreOptionsAreNamedOnTheScreenItself() {
        show("a.JPG")
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("trip {number}")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.OPTIONS))
        composeRule.onNodeWithText("Numbering, letter case, equal names, missing dates").assertExists()
        tap(Tags.OPTIONS)
        tap(Tags.EXTENSION)
        tap(Tags.choice("WORDS"))
        tap(Tags.RESTART)
        tap(Tags.choice("MONTH"))
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitForName("Trip 1.jpg")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.OPTIONS))
        composeRule.onNodeWithText(
            "Numbers start again for each month · Letter case: Abc · File type in small letters",
        ).assertExists()

        // Without a number in the name, where the numbers start again changes nothing.
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.PATTERN))
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("trip")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.OPTIONS))
        composeRule.onNodeWithText("Letter case: Abc · File type in small letters").assertExists()
    }

    /** Until the first preview was there, the bar said that no name would change. */
    @Test
    fun beforeTheFirstPreviewTheBarSaysThatItIsWorkedOut() {
        val state = RenameState(form = RenameForm(), version = 1, files = 5_000)
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                RenameScreen(state, emptyList(), RenameActions({}, {}, {}, { null }))
            }
        }
        composeRule.onNodeWithTag(Tags.SUMMARY).assertTextEquals("Working out the new names…")
        composeRule.onNodeWithTag(Tags.RENAME).assertIsNotEnabled()
    }

    /** Two photos called IMG_1.jpg in two folders looked the same in the preview. */
    @Test
    fun withSeveralFoldersThePreviewNamesThem() {
        batch.library.index = listOf("/sd/Camera", "/sd/Trip", "/storage/emulated/0")
            .map { RenameFile("$it/IMG_1.jpg", 1, 0, takenMillis = 0) }
        open()
        listOf("IMG_1.jpg · Camera", "IMG_1.jpg · Trip", "IMG_1.jpg").forEach {
            composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.PREVIEW_ROW) and hasText(it))
        }
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}

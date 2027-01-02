package org.rafee_m.photo

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.TagsRoute
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import org.rafee_m.photo.feature.batch.BatchTestTags as Tags

/** The Tags screen with its real state holder on real files. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class TagsRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val batch = BatchFixture()
    private var done = 0

    @After
    fun tearDown() = batch.close()

    /** Photos with their tags, and the screen that shows them. */
    private fun show(vararg photos: Pair<String, List<String>>): List<File> {
        val files = batch.metadataPhotos(*photos.map { it.first }.toTypedArray())
        files.zip(photos).forEach { (file, photo) ->
            if (photo.second.isNotEmpty()) batch.metadata.tag(batch.listed(file), TagEdit(photo.second), true)
        }
        batch.library.index = files.map(batch::listed)
        open()
        return files
    }

    private fun open() {
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                TagsRoute(batch.deps, listOf("/any"), MediaType.entries.toSet(), onBack = {}, onDone = { done++ })
            }
        }
        waitUntil { exists(hasTestTag(Tags.TAGS_SUMMARY)) && !exists(hasText("Looking into", substring = true)) }
    }

    private fun exists(what: SemanticsMatcher) =
        composeRule.onAllNodes(what).fetchSemanticsNodes().isNotEmpty()

    private fun waitUntil(condition: () -> Boolean) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        condition()
    }

    private fun waitFor(tag: String) = waitUntil { exists(hasTestTag(tag)) }

    private fun waitForButton(text: String) =
        waitUntil { exists(hasTestTag(Tags.TAGS_BUTTON) and hasText(text) and isEnabled()) }

    private fun tap(tag: String) {
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun tapButton(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitForIdle()
    }

    private fun type(text: String) {
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(hasTestTag(Tags.TAGS_FIELD))
        composeRule.onNodeWithTag(Tags.TAGS_FIELD).performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun photoRow(name: String) = hasTestTag(Tags.TAGS_PHOTO) and hasText(name, substring = true)

    private fun assertRow(name: String, text: String) {
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(photoRow(name))
        composeRule.onNode(photoRow(name)).assertTextContains(text)
    }

    private fun stateOf(tag: String) =
        composeRule.onNodeWithTag(Tags.tag(tag)).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.StateDescription)

    private fun tagsOf(vararg files: File) =
        runBlocking { batch.metadata.tags(files.map(batch::listed)) }.map { it.tags }

    @Test
    fun aTypedTagGoesIntoEveryPhoto() {
        val (a, b) = show("a.jpg" to emptyList(), "b.jpg" to listOf("Family"))
        composeRule.onNodeWithTag(Tags.TAGS_BUTTON).assertIsNotEnabled()
        type("Trip, Mum")
        // The first is a tag by now, the second is still being typed: both count, as the rows say.
        composeRule.onNodeWithTag(Tags.tag("Trip")).assertExists()
        assertRow("a.jpg", "Adds: Trip, Mum")
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(hasTestTag(Tags.TAGS_FIELD))
        composeRule.onNodeWithTag(Tags.TAGS_FIELD).performImeAction()
        composeRule.onNodeWithTag(Tags.tag("Mum")).assertExists()
        waitForButton("Change tags in 2 photos")

        tapButton(Tags.TAGS_BUTTON)

        waitFor(Tags.TAGS_CLOSE)
        composeRule.onNodeWithText("2 photos have their new tags.").assertExists()
        assertEquals(listOf(listOf("Trip", "Mum"), listOf("Family", "Trip", "Mum")), tagsOf(a, b))
        assertEquals(RenameFolder.MODIFIED, a.lastModified())
        tapButton(Tags.TAGS_CLOSE)
        waitUntil { done == 1 }
        assertEquals(listOf("Trip", "Mum"), runBlocking { batch.tagSettings.recent.first() })
    }

    /** A tap on the main button with the tag still in the field: it must not be lost without a word. */
    @Test
    fun aTagStillInTheFieldCounts() {
        val (a) = show("a.jpg" to emptyList())
        type("Trip")
        waitForButton("Change tags in 1 photo")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_CLOSE)
        assertEquals(listOf(listOf("Trip")), tagsOf(a))
    }

    /** On some photos: added to all, removed, as it was. The tags stay where they are meanwhile. */
    @Test
    fun aTapSaysWhatBecomesOfATag() {
        val family = listOf("Family")
        val (a, b, c) = show("a.jpg" to family + "Beach", "b.jpg" to family, "c.jpg" to family)
        assertEquals("On all photos", stateOf("Family"))
        assertEquals("On 1 of 3 photos", stateOf("Beach"))
        composeRule.onNodeWithTag(Tags.tag("Beach")).assertTextContains("Beach").assertTextContains(" · 1")
        fun isInOrder() = listOf("Family", "Beach")
            .map { composeRule.onNodeWithTag(Tags.tag(it)).fetchSemanticsNode().positionInRoot.x }
            .let { (family, beach) -> family < beach }
        assertTrue(isInOrder())

        tap(Tags.tag("Beach"))
        assertEquals("Will be added to all photos", stateOf("Beach"))
        waitForButton("Change tags in 2 photos")
        assertTrue(isInOrder())
        tap(Tags.tag("Beach"))
        assertEquals("Will be removed", stateOf("Beach"))
        waitForButton("Change tags in 1 photo")
        tap(Tags.tag("Beach"))
        assertEquals("On 1 of 3 photos", stateOf("Beach"))
        composeRule.onNodeWithTag(Tags.TAGS_BUTTON).assertIsNotEnabled()

        tap(Tags.tag("Family"))
        assertEquals("Will be removed", stateOf("Family"))
        assertRow("a.jpg", "Removes: Family")
        waitForButton("Change tags in 3 photos")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_CLOSE)
        assertEquals(listOf(listOf("Beach"), emptyList(), emptyList()), tagsOf(a, b, c))
        // Nothing was added, so nothing is offered next time.
        assertEquals(emptyList<String>(), runBlocking { batch.tagSettings.recent.first() })
    }

    /** TalkBack: "double tap to add it to all photos", where "checked" would say nothing. */
    @Test
    fun aTagSaysWhatATapDoes() {
        show("a.jpg" to listOf("Beach"), "b.jpg" to emptyList())
        fun next() = composeRule.onNodeWithTag(Tags.tag("Beach")).fetchSemanticsNode().config
            .getOrNull(SemanticsActions.OnClick)?.label
        assertEquals("add it to all photos", next())
        tap(Tags.tag("Beach"))
        assertEquals("remove it from the photos", next())
        tap(Tags.tag("Beach"))
        assertEquals("leave it as it was", next())
    }

    @Test
    fun undoMakesThePhotosWhatTheyWereAndStaysForAnotherTry() {
        val (a, b) = show("a.jpg" to emptyList(), "b.jpg" to listOf("Trip"))
        val before = a.readBytes()
        type("trip")
        waitForButton("Change tags in 1 photo")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_UNDO)
        // As the other photo spells it, and that one is not touched.
        assertEquals(listOf(listOf("Trip"), listOf("Trip")), tagsOf(a, b))

        tapButton(Tags.TAGS_UNDO)

        waitUntil { exists(hasText("1 photo is exactly as it was.")) }
        assertArrayEquals(before, a.readBytes())
        tapButton(Tags.TAGS_CLOSE)
        waitForButton("Change tags in 1 photo")
        assertRow("a.jpg", "Adds: Trip")
        assertEquals(0, done)
    }

    /** What failed is gone on with alone, and the undo afterwards is for the whole, not only for the rest. */
    @Test
    fun goingOnWithTheRestKeepsTheWayBackForAll() {
        val files = show("a.jpg" to emptyList(), "b.jpg" to emptyList())
        val (a, b) = files
        type("Trip,")
        batch.metadata.beforeTag = { if (it.name == "b.jpg") b.setLastModified(1_000_000_000_000) }
        waitForButton("Change tags in 2 photos")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_REST)
        composeRule.onNodeWithText("b.jpg: changed since it was looked into").assertExists()
        batch.metadata.beforeTag = {}

        tapButton(Tags.TAGS_REST)
        waitForButton("Change tags in 1 photo")
        tapButton(Tags.TAGS_BUTTON)
        waitUntil { exists(hasText("2 photos have their new tags.")) }
        assertEquals(List(2) { listOf("Trip") }, tagsOf(a, b))

        tapButton(Tags.TAGS_UNDO)
        waitUntil { exists(hasText("2 photos are exactly as they were.")) }
        assertEquals(List(2) { emptyList<String>() }, tagsOf(a, b))
        // Another try is for both again.
        tapButton(Tags.TAGS_CLOSE)
        waitForButton("Change tags in 2 photos")
    }

    /** The rest may be impossible: what was done must be undone without another result to do it from. */
    @Test
    fun whatIsDoneCanBeUndoneWhileTheRestIsGoneOnWith() {
        val (a, b) = show("a.jpg" to emptyList(), "b.jpg" to emptyList())
        type("Trip,")
        batch.metadata.beforeTag = { if (it.name == "b.jpg") b.delete() }
        waitForButton("Change tags in 2 photos")
        composeRule.onNodeWithTag(Tags.TAGS_OPEN_UNDO).assertDoesNotExist()
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_REST)
        tapButton(Tags.TAGS_REST)
        waitUntil { !exists(photoRow("b.jpg")) }
        composeRule.onNodeWithTag(Tags.TAGS_BUTTON).assertIsNotEnabled()

        tap(Tags.TAGS_OPEN_UNDO)

        waitUntil { exists(hasText("1 photo is exactly as it was.")) }
        assertEquals(listOf(emptyList<String>()), tagsOf(a))
        tapButton(Tags.TAGS_CLOSE)
        composeRule.onNodeWithTag(Tags.TAGS_OPEN_UNDO).assertDoesNotExist()
        waitForButton("Change tags in 1 photo")
    }

    /** The chip, the rows and the button say the same while a tag that is on the photos stands in the field. */
    @Test
    fun aTagTypedThatIsOnThePhotos() {
        show("a.jpg" to listOf("Mum"), "b.jpg" to emptyList())
        type("mum")
        assertEquals("Will be added to all photos", stateOf("Mum"))
        assertRow("b.jpg", "Adds: Mum")
        tap(Tags.tag("Mum"))
        assertEquals("Will be removed", stateOf("Mum"))
        assertRow("a.jpg", "Removes: Mum")
        // Whatever else is typed stays in the field.
        type("Tr")
        tap(Tags.tag("Mum"))
        assertRow("b.jpg", "Adds: Tr")
    }

    /** A photo another program changed since keeps what it has, and says so. */
    @Test
    fun aPhotoThatCannotBeTakenBackIsNamed() {
        val (a, b) = show("a.jpg" to emptyList(), "b.jpg" to emptyList())
        type("Trip")
        waitForButton("Change tags in 2 photos")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_UNDO)
        b.appendText("edited")
        tapButton(Tags.TAGS_UNDO)
        waitUntil { exists(hasText("1 photo keeps its new tags:")) }
        composeRule.onNodeWithText("1 photo is exactly as it was.").assertExists()
        composeRule.onNodeWithText("Undo the other 1").assertExists()
        assertEquals(listOf(emptyList(), listOf("Trip")), tagsOf(a, b))
    }

    /** A tag that goes leaves a photo its size and date: the photo is read again all the same. */
    @Test
    fun tagsAreReadAgainAfterARun() {
        val (a, b) = show("a.jpg" to listOf("Beach"), "b.jpg" to listOf("Beach"))
        val listed = batch.listed(a)
        tap(Tags.tag("Beach"))
        batch.metadata.beforeTag = { if (it.name == "b.jpg") b.setLastModified(1_000_000_000_000) }
        waitForButton("Change tags in 2 photos")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_REST)
        assertEquals(listed, batch.listed(a))
        tapButton(Tags.TAGS_REST)
        waitForButton("Change tags in 1 photo")

        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(photoRow("a.jpg"))
        composeRule.onNode(photoRow("a.jpg")).assertIsOff().performClick()

        assertRow("a.jpg", "No tags")
        waitForButton("Change tags in 1 photo")
    }

    @Test
    fun aPhotoLeftOutDoesNotCount() {
        val (a, b) = show("a.jpg" to listOf("Beach"), "b.jpg" to emptyList())
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(photoRow("a.jpg"))
        composeRule.onNode(photoRow("a.jpg")).performClick()
        composeRule.onNode(photoRow("a.jpg")).assertIsOff().assertTextContains("Left out")
        composeRule.onNodeWithTag(Tags.tag("Beach")).assertDoesNotExist()
        type("Trip")
        waitForButton("Change tags in 1 photo")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_CLOSE)
        assertEquals(listOf(listOf("Beach"), listOf("Trip")), tagsOf(a, b))
    }

    @Test
    fun filesThatCannotBeTaggedAreSaidBeforehand() {
        val photo = batch.metadataPhotos("a.jpg").single()
        val video = File(batch.folder.dir, "b.mp4").apply { writeText("video") }
        batch.library.index = listOf(photo, video).map(batch::listed)
        open()
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(photoRow("b.mp4"))
        composeRule.onNode(photoRow("b.mp4")).assertIsNotEnabled()
        composeRule.onNodeWithText("1 file can’t be tagged and is left alone.").assertExists()
        composeRule.onNode(photoRow("a.jpg")).assertIsEnabled()
    }

    /** Tags used before are offered, those with the letters typed; one on the photos already is shown there. */
    @Test
    fun tagsUsedBeforeAreOffered() {
        runBlocking { batch.tagSettings.used(listOf("Oslo", "Garden", "beach"), keepDate = false) }
        val (a) = show("a.jpg" to listOf("Beach"))
        waitFor(Tags.recentTag("Garden"))
        composeRule.onNodeWithTag(Tags.recentTag("beach")).assertDoesNotExist()
        type("sl")
        composeRule.onNodeWithTag(Tags.recentTag("Garden")).assertDoesNotExist()
        tap(Tags.recentTag("Oslo"))
        composeRule.onNodeWithTag(Tags.tag("Oslo")).assertExists()
        assertRow("a.jpg", "Adds: Oslo")
        waitForButton("Change tags in 1 photo")
        tapButton(Tags.TAGS_BUTTON)
        waitFor(Tags.TAGS_CLOSE)
        assertEquals(listOf(listOf("Beach", "Oslo")), tagsOf(a))
        // The date was not kept the last time either.
        assertTrue(a.lastModified() > RenameFolder.MODIFIED)
        assertEquals(listOf("Oslo", "Garden", "beach"), runBlocking { batch.tagSettings.recent.first() })
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}

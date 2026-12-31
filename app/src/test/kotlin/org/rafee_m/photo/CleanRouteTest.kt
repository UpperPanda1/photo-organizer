package org.rafee_m.photo

import android.media.ExifInterface
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.CleanRoute
import org.rafee_m.photo.feature.batch.FolderPickerSlot
import org.rafee_m.photo.feature.batch.clean.CopyNames
import org.rafee_m.photo.feature.batch.clean.CopyPlace
import org.rafee_m.photo.feature.batch.clean.SaveAs
import org.rafee_m.photo.feature.batch.clean.WhatGoes
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import org.rafee_m.photo.feature.batch.BatchTestTags as Tags

/** The Remove metadata screen with its real state holder on real files. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class CleanRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val batch = BatchFixture()
    private var done = 0
    private var picking by mutableStateOf(false)

    @After
    fun tearDown() = batch.close()

    private fun show(vararg names: String): List<File> = batch.metadataPhotos(*names).also { open() }

    private fun open() {
        val picker = File(batch.folder.dir, "Elsewhere").path
        composeRule.setContent {
            PhotoTheme(dynamicColor = false) {
                CleanRoute(
                    batch.deps,
                    listOf("/any"),
                    MediaType.entries.toSet(),
                    FolderPickerSlot(picking, { picking = true }) { onPicked ->
                        val pick = {
                            picking = false
                            onPicked(picker)
                        }
                        Text("pick", Modifier.clickable(onClick = pick))
                    },
                    onBack = {},
                    onDone = { done++ },
                )
            }
        }
        waitFor(Tags.CLEAN_BUTTON)
    }

    private fun waitUntil(condition: () -> Boolean) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        condition()
    }

    private fun waitFor(tag: String) = waitUntil { composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().any() }

    private fun waitForButton(text: String) = waitUntil {
        composeRule
            .onAllNodes(hasTestTag(Tags.CLEAN_BUTTON) and hasText(text) and isEnabled())
            .fetchSemanticsNodes()
            .any()
    }

    /** To its part of the page, which can be higher than the screen, and then to the thing itself. */
    private fun scrollTo(tag: String) {
        composeRule.onNodeWithTag(Tags.CLEAN_LIST).performScrollToNode(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).performScrollTo()
    }

    private fun tap(tag: String) {
        scrollTo(tag)
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitForIdle()
    }

    private fun choose(choice: Enum<*>) = tap(Tags.choice(choice.name))

    private fun start() = composeRule.onNodeWithTag(Tags.CLEAN_BUTTON).performClick()

    private fun hasPlace(file: File) = ExifInterface(file.path).getLatLong(FloatArray(2))

    private fun photoRow(name: String) = hasTestTag(Tags.CLEAN_PHOTO) and hasText(name, substring = true)

    @Test
    fun nothingStartsBeforeTheUserSaidHowToSave() {
        show("a.jpg")
        waitUntil { composeRule.onAllNodes(hasText("Choose copies or originals first.")).fetchSemanticsNodes().any() }
        composeRule.onNodeWithTag(Tags.CLEAN_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun copiesGoToTheirFolderUnderTheirOldNames() {
        val (a, b) = show("a.jpg", "b.jpg")
        choose(SaveAs.COPIES)
        waitForButton("Make 2 clean copies")
        start()
        waitFor(Tags.CLEAN_CLOSE)
        composeRule.onNodeWithText("2 clean copies were made and checked.").assertExists()
        assertEquals(setOf("a.jpg", "b.jpg"), batch.copies.list()!!.toSet())
        assertTrue(batch.copies.listFiles()!!.none(::hasPlace))
        assertTrue(hasPlace(a) && hasPlace(b))
        composeRule.onNodeWithTag(Tags.CLEAN_CLOSE).performClick()
        waitUntil { done == 1 }
    }

    @Test
    fun originalsAreReplacedOnlyAfterAQuestion() {
        val (photo) = show("a.jpg")
        choose(WhatGoes.LOCATION)
        choose(SaveAs.REPLACE)
        waitForButton("Replace 1 original")
        start()
        composeRule.onNodeWithText("Replace 1 original?").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()
        assertTrue(hasPlace(photo))

        start()
        composeRule.onNodeWithTag(Tags.CLEAN_CONFIRM).performClick()

        waitFor(Tags.CLEAN_CLOSE)
        assertFalse(hasPlace(photo))
        assertEquals("Test Camera", ExifInterface(photo.path).getAttribute(ExifInterface.TAG_MODEL))
    }

    @Test
    fun aTapLeavesAPhotoOutAndAnotherTakesItBack() {
        show("a.jpg", "b.jpg")
        choose(SaveAs.COPIES)
        waitForButton("Make 2 clean copies")
        composeRule.onNodeWithTag(Tags.CLEAN_LIST).performScrollToNode(photoRow("b.jpg"))
        composeRule.onNode(photoRow("b.jpg")).assertIsOn().performClick()
        waitForButton("Make 1 clean copy")
        composeRule.onNode(photoRow("b.jpg")).assertIsOff().assertTextContains("Left out")
        composeRule.onNode(photoRow("b.jpg")).performClick()
        waitForButton("Make 2 clean copies")
        composeRule.onNode(photoRow("a.jpg")).performClick()
        waitForButton("Make 1 clean copy")
        start()
        waitFor(Tags.CLEAN_CLOSE)
        assertEquals(listOf("b.jpg"), batch.copies.list()!!.toList())
    }

    /** The whole rename tool names the copies: words, order and numbers; numbers there already are passed over. */
    @Test
    fun copiesGetNewNamesInAnOrder() {
        show("IMG_20250220_1.jpg", "IMG_20250220_2.jpg")
        batch.copies.mkdirs()
        File(batch.copies, "Cat 1.jpg").writeText("from the last time")
        choose(SaveAs.COPIES)
        scrollTo(Tags.CLEAN_KEEP_DATE)
        waitUntil { composeRule.onAllNodes(hasText("Names still tell the date")).fetchSemanticsNodes().any() }
        choose(CopyNames.NEW)
        tap(Tags.CLEAN_NAMES)
        composeRule.onNodeWithTag(Tags.PATTERN).performTextReplacement("Cat {number}")
        waitUntil {
            composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.OPTIONS))
            runCatching { composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasText("Cat 3.jpg")) }.isSuccess
        }
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        waitForButton("Make 2 clean copies")
        scrollTo(Tags.CLEAN_KEEP_DATE)
        composeRule.onNodeWithText("Names still tell the date").assertDoesNotExist()
        start()
        waitFor(Tags.CLEAN_CLOSE)
        assertEquals(setOf("Cat 1.jpg", "Cat 2.jpg", "Cat 3.jpg"), batch.copies.list()!!.toSet())
    }

    @Test
    fun copiesBesideTheirOriginalsAndInAnotherFolder() {
        show("a.jpg")
        choose(SaveAs.COPIES)
        choose(CopyPlace.BESIDE)
        waitForButton("Make 1 clean copy")
        composeRule.onNodeWithText("Each copy goes beside its original.").assertExists()
        start()
        waitFor(Tags.CLEAN_CLOSE)
        assertEquals(setOf("a.jpg", "a_clean.jpg"), batch.folder.dir.list()!!.toSet())
    }

    @Test
    fun aPickedFolderIsUsedAndRemembered() {
        show("a.jpg")
        choose(SaveAs.COPIES)
        tap(Tags.CLEAN_FOLDER)
        composeRule.onNodeWithText("pick").performClick()
        waitForButton("Make 1 clean copy")
        start()
        waitFor(Tags.CLEAN_CLOSE)
        val folder = File(batch.folder.dir, "Elsewhere")
        assertEquals(listOf("a.jpg"), folder.list()!!.toList())
        waitUntil { runBlocking { batch.cleanSettings.last() }.first.folder == folder.path }
        // How to save is asked anew each time.
        assertNull(runBlocking { batch.cleanSettings.last() }.first.saveAs)
    }

    @Test
    fun eachKindCanBeChosen() {
        val (photo) = show("a.jpg")
        choose(WhatGoes.CHOOSE)
        tap(Tags.kind(MetadataKind.LOCATION.name))
        tap(Tags.kind(MetadataKind.PEOPLE.name))
        scrollTo(Tags.kind(MetadataKind.CAMERA.name))
        composeRule.onNodeWithTag(Tags.kind(MetadataKind.CAMERA.name)).assertIsOn()
        composeRule.onNodeWithText("Phone or camera, serial numbers, exposure · in 1 photo").assertExists()
        choose(SaveAs.REPLACE)
        waitForButton("Replace 1 original")
        start()
        composeRule.onNodeWithTag(Tags.CLEAN_CONFIRM).performClick()
        waitFor(Tags.CLEAN_CLOSE)
        assertTrue(hasPlace(photo))
        assertNull(ExifInterface(photo.path).getAttribute(ExifInterface.TAG_MODEL))
        assertEquals("Somebody", ExifInterface(photo.path).getAttribute(ExifInterface.TAG_ARTIST))
    }

    /** A photo that failed is named with its reason, and going on takes only what is left. */
    @Test
    fun aFailedPhotoCanBeTriedAgainAlone() {
        val (a, b) = show("a.jpg", "b.jpg")
        choose(SaveAs.REPLACE)
        waitForButton("Replace 2 originals")
        batch.metadata.beforeClean = { if (it.file.name == "b.jpg") b.setLastModified(1_000_000_000_000) }
        start()
        composeRule.onNodeWithTag(Tags.CLEAN_CONFIRM).performClick()
        waitFor(Tags.CLEAN_CLOSE)
        composeRule.onNodeWithText("b.jpg: changed since it was looked into").assertExists()
        assertFalse(hasPlace(a))
        assertTrue(hasPlace(b))

        batch.metadata.beforeClean = {}
        composeRule.onNodeWithTag(Tags.CLEAN_REST).performClick()
        waitForButton("Replace 1 original")
        start()
        composeRule.onNodeWithTag(Tags.CLEAN_CONFIRM).performClick()

        waitFor(Tags.CLEAN_CLOSE)
        assertFalse(hasPlace(b))
        assertEquals(0, done)
    }

    @Test
    fun filesThatCannotBeCleanedAreSaidBeforehand() {
        val photo = batch.metadataPhotos("a.jpg").single()
        val video = File(batch.folder.dir, "b.mp4").apply { writeText("video") }
        batch.library.index += batch.listed(video)
        open()
        choose(SaveAs.COPIES)
        waitForButton("Make 1 clean copy")
        composeRule.onNodeWithTag(Tags.CLEAN_LIST).performScrollToNode(photoRow("b.mp4"))
        composeRule.onNode(photoRow("b.mp4")).assertIsNotEnabled()
        composeRule.onNodeWithText("1 file can’t be cleaned and is left alone.").assertExists()
        composeRule.onNode(photoRow("a.jpg")).assertIsEnabled()
        assertTrue(photo.exists())
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}

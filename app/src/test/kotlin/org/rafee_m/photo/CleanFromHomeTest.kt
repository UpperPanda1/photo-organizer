package org.rafee_m.photo

import android.Manifest
import android.media.ExifInterface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.home.HomeTestTags
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Remove metadata through the real app: home, the tools' list, both pickers, the screen, and out again. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CleanFromHomeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitFor(what: SemanticsMatcher) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        composeRule.onAllNodes(what).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tapText(text: String) {
        waitFor(hasText(text))
        composeRule.onNodeWithText(text).performClick()
    }

    private fun tap(tag: String) {
        waitFor(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).performClick()
    }

    /** On the screen's list, which is longer than the phone. */
    private fun tapInList(tag: String) {
        waitFor(hasTestTag(BatchTestTags.CLEAN_LIST))
        composeRule.onNodeWithTag(BatchTestTags.CLEAN_LIST).performScrollToNode(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun aCleanCopyGoesToAFolderNamedInThePicker() {
        shadowOf(composeRule.activity.application).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        @Suppress("DEPRECATION")
        val root = Environment.getExternalStorageDirectory()
        val pets = root.resolve("Pets").apply { mkdirs() }
        val photo = pets.resolve("IMG_1.jpg").writeJpegWithExif(*PlaceDateAndCamera)
        Robolectric.setupContentProvider(AndroidMediaLibraryTest.FakeMediaProvider::class.java, MediaStore.AUTHORITY)
        AndroidMediaLibraryTest.FakeMediaProvider.instance = AndroidMediaLibraryTest.FakeMediaProvider(
            listOf(arrayOf(photo.path, photo.length(), photo.lastModified() / 1_000, 0L, 0, 0, null, 1)),
        )
        composeRule.onNodeWithTag(HomeTestTags.BATCH_CARD).performScrollTo().performClick()
        tap(BatchTestTags.CLEAN_TOOL)
        waitFor(hasText("Choose photos to clean"))
        tapText("Internal storage")
        waitFor(hasText("Pets"))
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_CHECKBOX, useUnmergedTree = true).performClick()
        tap(OrganizerTestTags.NEXT_BUTTON)

        tapInList(BatchTestTags.choice("COPIES"))
        tapInList(BatchTestTags.CLEAN_FOLDER)
        waitFor(hasText("Choose folders"))
        tapText("Internal storage")
        tap(OrganizerTestTags.FOLDER_PICKER_NEW)
        composeRule.onNodeWithTag(OrganizerTestTags.FOLDER_PICKER_NEW_NAME).performTextInput("To share")
        tap(OrganizerTestTags.FOLDER_PICKER_CREATE)
        tapText("Use this folder")
        waitFor(hasText("Make 1 clean copy") and isEnabled())
        tap(BatchTestTags.CLEAN_BUTTON)

        waitFor(hasTestTag(BatchTestTags.CLEAN_CLOSE))
        assertFalse(ExifInterface(root.resolve("To share/IMG_1.jpg").path).getLatLong(FloatArray(2)))
        assertTrue(ExifInterface(photo.path).getLatLong(FloatArray(2)))
        tap(BatchTestTags.CLEAN_CLOSE)
        waitFor(hasTestTag(BatchTestTags.CLEAN_TOOL)) // the list again: picker and screen are gone
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitFor(hasTestTag(HomeTestTags.BATCH_CARD))
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}

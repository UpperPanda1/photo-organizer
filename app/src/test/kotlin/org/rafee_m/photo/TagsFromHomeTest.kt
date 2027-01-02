package org.rafee_m.photo

import android.Manifest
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
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.data.testMetadataFiles
import org.rafee_m.photo.feature.batch.BatchTestTags
import org.rafee_m.photo.feature.home.HomeTestTags
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Tags through the real app: home, the tools' list, the picker, the screen, and out again. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TagsFromHomeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitFor(what: SemanticsMatcher) = composeRule.waitUntil(TIMEOUT) {
        ShadowLooper.idleMainLooper()
        composeRule.onAllNodes(what).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tap(tag: String) {
        waitFor(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).performClick()
    }

    @Test
    fun aTagIsWrittenIntoAPhotoFromThePicker() {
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
        tap(BatchTestTags.TAGS_TOOL)
        waitFor(hasText("Choose photos to tag"))
        waitFor(hasText("Internal storage"))
        composeRule.onNodeWithText("Internal storage").performClick()
        waitFor(hasText("Pets"))
        composeRule.onNodeWithTag(OrganizerTestTags.PICKER_CHECKBOX, useUnmergedTree = true).performClick()
        tap(OrganizerTestTags.NEXT_BUTTON)

        waitFor(hasTestTag(BatchTestTags.TAGS_FIELD))
        composeRule.onNodeWithTag(BatchTestTags.TAGS_FIELD).performTextInput("Rex")
        waitFor(hasText("Change tags in 1 photo") and isEnabled())
        tap(BatchTestTags.TAGS_BUTTON)

        waitFor(hasTestTag(BatchTestTags.TAGS_CLOSE))
        val listed = RenameFile(photo.path, photo.length(), photo.lastModified())
        assertEquals(listOf("Rex"), runBlocking { testMetadataFiles().tags(listOf(listed)) }.single().tags)
        tap(BatchTestTags.TAGS_CLOSE)
        waitFor(hasTestTag(BatchTestTags.TAGS_TOOL)) // the list again: picker and screen are gone
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitFor(hasTestTag(HomeTestTags.BATCH_CARD))
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}

package org.rafee_m.photo

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.rememberOpenElsewhere
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowToast

/** "Open in another app": the file's MediaStore entry, handed to the app the user picks with a read grant. */
@RunWith(AndroidJUnit4::class)
class OpenElsewhereTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val photo = SessionItem(1, "/sd/DCIM/a.heic", "a.heic", 1, 0, 0, MediaType.PHOTO)
    private val video = SessionItem(2, "/sd/DCIM/b.mp4", "b.mp4", 1, 0, 0, MediaType.VIDEO)

    private fun open(item: SessionItem) {
        lateinit var openElsewhere: (SessionItem) -> Unit
        composeRule.setContent { openElsewhere = rememberOpenElsewhere() }
        composeRule.runOnIdle { openElsewhere(item) }
    }

    private fun awaitStarted(): Intent {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            shadowOf(app).peekNextStartedActivity() != null
        }
        return shadowOf(app).nextStartedActivity
    }

    @Test
    fun aPhotoOpensInTheChosenAppThroughItsMediaStoreEntry() {
        val provider = Robolectric.setupContentProvider(MediaRows::class.java, MediaStore.AUTHORITY)
        provider.rows = mapOf(photo.path to Row(7, MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE, "image/heic"))

        open(photo)

        val chooser = awaitStarted()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val view = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_VIEW, view.action)
        assertEquals("content://media/external_primary/images/media/7", view.data.toString())
        assertEquals("image/heic", view.type)
        assertTrue(view.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        // Started from the activity: the chooser and the app picked stay in the app's task (no extra Recents entry).
        assertEquals(0, chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun aMediaStoreThatRefusesTheLookupSaysSoInsteadOfCrashing() {
        val provider = Robolectric.setupContentProvider(MediaRows::class.java, MediaStore.AUTHORITY)
        provider.refuse = true

        open(photo)

        composeRule.waitUntil(TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            ShadowToast.getTextOfLatestToast() != null
        }
        assertEquals("This file can’t be opened in another app", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun aVideoOpensThroughTheVideoCollection() {
        val provider = Robolectric.setupContentProvider(MediaRows::class.java, MediaStore.AUTHORITY)
        provider.rows = mapOf(video.path to Row(9, MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO, "video/mp4"))

        open(video)

        @Suppress("DEPRECATION")
        val view = awaitStarted().getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals("content://media/external_primary/video/media/9", view.data.toString())
        assertEquals("video/mp4", view.type)
    }

    /** Android 8–9: MediaStore has no volume column; the entry is in the external collection. */
    @Test
    @Config(sdk = [28])
    fun onAndroid9TheEntryIsInTheExternalCollection() {
        val provider = Robolectric.setupContentProvider(MediaRows::class.java, MediaStore.AUTHORITY)
        provider.rows = mapOf(photo.path to Row(7, MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE, "image/heic"))

        open(photo)

        @Suppress("DEPRECATION")
        val view = awaitStarted().getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals("content://media/external/images/media/7", view.data.toString())
    }

    @Test
    fun aFileMediaStoreDoesNotKnowSaysSoInsteadOfOpeningNothing() {
        Robolectric.setupContentProvider(MediaRows::class.java, MediaStore.AUTHORITY)

        open(photo)

        composeRule.waitUntil(TIMEOUT_MILLIS) {
            ShadowLooper.idleMainLooper()
            ShadowToast.getTextOfLatestToast() != null
        }
        assertEquals("This file can’t be opened in another app", ShadowToast.getTextOfLatestToast())
        assertEquals(null, shadowOf(app).nextStartedActivity)
    }

    data class Row(val id: Long, val mediaType: Int, val mime: String)

    /** MediaStore's files table, answering a lookup by path. */
    class MediaRows : ContentProvider() {
        var rows: Map<String, Row> = emptyMap()
        var refuse = false

        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor {
            if (refuse) throw SecurityException("no access to this volume")
            val cursor = MatrixCursor(projection)
            rows[selectionArgs?.firstOrNull()]?.let { row ->
                cursor.addRow(
                    projection.orEmpty().map { column ->
                        when (column) {
                            MediaStore.MediaColumns._ID -> row.id
                            MediaStore.Files.FileColumns.MEDIA_TYPE -> row.mediaType
                            MediaStore.MediaColumns.MIME_TYPE -> row.mime
                            MediaStore.MediaColumns.VOLUME_NAME -> "external_primary"
                            else -> null
                        }
                    },
                )
            }
            return cursor
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}

package org.rafee_m.photo

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FileResult
import org.rafee_m.photo.core.data.RenameOutcome
import org.rafee_m.photo.core.media.imageModel
import org.rafee_m.photo.core.media.thumbnailModel
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The image loader remembers pictures by path. When another photo gets a path, the app must show that photo, not the
 * remembered one: a user who sees the wrong picture deletes the wrong photo. With the app's own objects and loader.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PictureAfterRenameTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<PhotoApp>()
    private lateinit var folder: RenameFolder

    @Before
    fun setUp() {
        folder = RenameFolder(temp.newFolder("DCIM"))
    }

    private fun photo(file: File, color: Int) = file.apply {
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    }

    /** The colour of the full picture and of the thumbnail the app shows for [path]. */
    private fun shown(path: String): Pair<String, String> = colour(imageModel(path)) to colour(thumbnailModel(path))

    private fun colour(model: Any): String = runBlocking {
        val request = ImageRequest.Builder(app).data(model).size(SIDE, SIDE).allowHardware(false).build()
        val result = SingletonImageLoader.get(app).execute(request)
        assertTrue("loading failed: $result", result is SuccessResult)
        val pixel = ((result as SuccessResult).image as BitmapImage).bitmap.getPixel(SIDE / 2, SIDE / 2)
        if (Color.red(pixel) > Color.blue(pixel)) "red" else "blue"
    }

    @Test
    fun photosThatSwapNamesAreShownAsThemselvesAlsoAfterAnUndo() = runBlocking {
        val first = photo(File(folder.dir, "1.jpg"), Color.RED).path
        val second = photo(File(folder.dir, "2.jpg"), Color.BLUE).path
        assertEquals("red" to "red", shown(first))
        assertEquals("blue" to "blue", shown(second))

        val batch = folder.batch("2.jpg", "1.jpg") // the blue photo was taken first: it becomes 1.jpg
        val plan = batch.plan(RenameFolder.rule("{number}"))
        assertEquals(RenameOutcome.Finished(emptyList()), app.batch.renamer.start(batch, plan))

        assertEquals("blue" to "blue", shown(first))
        assertEquals("red" to "red", shown(second))

        assertEquals(RenameOutcome.Finished(emptyList()), app.batch.renamer.undo())

        assertEquals("red" to "red", shown(first))
        assertEquals("blue" to "blue", shown(second))
    }

    @Test
    fun aPhotoMovedOntoTheNameOfADeletedOneIsShownAsItself() = runBlocking {
        val deleted = photo(File(folder.dir, "a.jpg"), Color.RED).path
        val moved = photo(File(temp.newFolder("Download"), "a.jpg"), Color.BLUE).path
        assertEquals("red" to "red", shown(deleted))

        app.organizer.files.delete(deleted)
        assertEquals(FileResult.Done(deleted), app.organizer.files.move(moved, folder.dir.path))
        app.organizer.files.announce(listOf(deleted, moved))

        assertEquals("blue" to "blue", shown(deleted))
    }

    private companion object {
        const val SIDE = 32
    }
}

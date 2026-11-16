package org.rafee_m.photo

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.BitmapImage
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.feature.organizer.MediaThumbnail
import org.rafee_m.photo.feature.organizer.addMediaThumbnails
import org.robolectric.Robolectric
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileNotFoundException

/** Thumbnails come from the system's thumbnail cache when MediaStore knows the file, else from the file itself. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaThumbnailsTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val loader = ImageLoader.Builder(context)
        .coroutineContext(Dispatchers.Unconfined)
        .allowHardware(false)
        .memoryCache(null)
        .components { addMediaThumbnails() }
        .build()

    private fun jpeg(name: String, width: Int, height: Int, color: Int): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        return temp.newFile(name).apply { outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) } }
    }

    private fun load(path: String): Bitmap = runBlocking {
        val request = ImageRequest.Builder(context).data(MediaThumbnail(path)).size(THUMB, THUMB).build()
        val result = loader.execute(request)
        assertTrue("loading failed: $result", result is SuccessResult)
        ((result as SuccessResult).image as BitmapImage).bitmap
    }

    @Test
    fun aFileMediaStoreDoesNotKnowIsDecodedAtTheRequestedSize() {
        val photo = jpeg("big.jpg", 1200, 800, Color.BLUE)

        val bitmap = load(photo.path)

        assertTrue("decoded at ${bitmap.width} px, not near $THUMB", bitmap.width in THUMB..THUMB * 2)
        assertEquals("blue", bitmap.centreColour())
    }

    @Test
    fun aPhotoMediaStoreKnowsComesFromTheSystemThumbnail() {
        val photo = jpeg("big.jpg", 1200, 800, Color.BLUE)
        // The system's cached thumbnail looks different from the photo, so the test can tell which one was used.
        val systemThumbnail = jpeg("thumb.jpg", THUMB, THUMB, Color.RED)
        val provider = Robolectric.setupContentProvider(ThumbnailProvider::class.java, MediaStore.AUTHORITY)
        provider.known = photo.path to systemThumbnail

        val bitmap = load(photo.path)

        assertEquals("red", bitmap.centreColour())
        assertEquals(listOf(photo.path), provider.queriedPaths)
        assertEquals("content://media/external_primary/images/media/$MEDIA_ID", provider.openedUri)
    }

    @Test
    fun aPhotoTheSystemCannotMakeAThumbnailForIsDecodedFromTheFile() {
        val photo = jpeg("big.jpg", 1200, 800, Color.BLUE)
        val provider = Robolectric.setupContentProvider(ThumbnailProvider::class.java, MediaStore.AUTHORITY)
        provider.known = photo.path to File(temp.root, "missing-thumb.jpg") // MediaStore knows it, no thumbnail

        val bitmap = load(photo.path)

        assertEquals("blue", bitmap.centreColour())
        assertEquals("content://media/external_primary/images/media/$MEDIA_ID", provider.openedUri)
    }

    /** Media rows by path and the thumbnails behind them, as MediaStore answers them. */
    class ThumbnailProvider : ContentProvider() {
        var known: Pair<String, File>? = null
        val queriedPaths = mutableListOf<String>()
        var openedUri: String? = null

        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor {
            queriedPaths += selectionArgs.orEmpty()
            val cursor = MatrixCursor(projection)
            if (known?.first == selectionArgs?.firstOrNull()) {
                val row = projection.orEmpty().map { column ->
                    when (column) {
                        MediaStore.MediaColumns._ID -> MEDIA_ID
                        MediaStore.Files.FileColumns.MEDIA_TYPE -> MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
                        MediaStore.MediaColumns.VOLUME_NAME -> "external_primary"
                        else -> null
                    }
                }
                cursor.addRow(row)
            }
            return cursor
        }

        override fun openTypedAssetFile(
            uri: Uri,
            mimeTypeFilter: String,
            opts: Bundle?,
            signal: CancellationSignal?,
        ): AssetFileDescriptor {
            openedUri = uri.toString()
            val file = known!!.second
            if (!file.exists()) throw FileNotFoundException(file.path) // what MediaStore does without a thumbnail
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            return AssetFileDescriptor(descriptor, 0, file.length())
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }

    /** "red" or "blue": JPEG does not keep exact colours, so compare which channel dominates. */
    private fun Bitmap.centreColour(): String {
        val pixel = getPixel(width / 2, height / 2)
        return if (Color.red(pixel) > Color.blue(pixel)) "red" else "blue"
    }

    private companion object {
        const val THUMB = 120
        const val MEDIA_ID = 7L
    }
}

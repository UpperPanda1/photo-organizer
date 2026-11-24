package org.rafee_m.photo

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface.ORIENTATION_ROTATE_90
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.OperationCanceledException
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.feature.organizer.MediaThumbnail
import org.rafee_m.photo.feature.organizer.addMediaThumbnails
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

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

    private fun jpeg(name: String, width: Int, height: Int, color: Int): File =
        temp.newFile(name).apply { writeBytes(jpegBytes(width, height, color)) }

    private fun jpegBytes(width: Int, height: Int, color: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
    }

    /** A blue 1200 × 800 photo whose EXIF holds a red thumbnail of [width] × [height]. */
    private fun photoWithThumbnail(width: Int, height: Int, orientation: Int = 1): File =
        temp.newFile("camera.jpg").apply {
            val photo = jpegBytes(1200, 800, Color.BLUE)
            writeBytes(jpegWithThumbnail(photo, jpegBytes(width, height, Color.RED), orientation))
        }

    /** Where Android 8–9's own thumbnail code (`MiniThumbFile`) would create files: nothing may appear there. */
    private val systemThumbnailFolder get() = File(Environment.getExternalStorageDirectory(), "DCIM/.thumbnails")

    @Test
    fun aPhotoMediaStoreDoesNotKnowShowsTheThumbnailInsideTheFile() {
        val bitmap = load(photoWithThumbnail(320, 240).path)

        assertEquals("red", bitmap.centreColour())
        assertEquals(320, bitmap.width)
    }

    @Test
    fun theThumbnailInsideTheFileIsTurnedAsThePhotoIs() {
        val bitmap = load(photoWithThumbnail(320, 240, orientation = ORIENTATION_ROTATE_90).path)

        assertEquals("red", bitmap.centreColour())
        assertEquals(240 to 320, bitmap.width to bitmap.height)
    }

    @Test
    fun aThumbnailInsideTheFileSmallerThanWantedIsNotUsed() {
        val bitmap = load(photoWithThumbnail(80, 60).path) // 60 px high for a 120 px thumbnail: would look blurred

        assertEquals("blue", bitmap.centreColour())
    }

    @Test
    @Config(sdk = [28])
    fun onAndroid9TheSystemsStoredThumbnailIsReadAndNothingIsWritten() {
        val photo = jpeg("big.jpg", 1200, 800, Color.BLUE)
        val provider = Robolectric.setupContentProvider(ThumbnailProvider::class.java, MediaStore.AUTHORITY)
        provider.known = photo.path to File(temp.root, "unused")
        provider.storedThumbnail = jpeg("stored.jpg", 512, 384, Color.RED)

        val bitmap = load(photo.path)

        assertEquals("red", bitmap.centreColour())
        assertTrue("decoded at ${bitmap.width} px, not near $THUMB", bitmap.width in THUMB..THUMB * 2 + 16)
        assertEquals("content://media/external/images/thumbnails", provider.thumbnailQueries.single())
        assertFalse("nothing created under DCIM/.thumbnails", systemThumbnailFolder.exists())
    }

    /** Android 8–9 store thumbnails as the camera wrote the pixels; MediaStore's orientation column turns them. */
    @Test
    @Config(sdk = [28])
    fun onAndroid9TheStoredThumbnailIsTurnedAsThePhotoIs() {
        val photo = jpeg("big.jpg", 1200, 800, Color.BLUE)
        val provider = Robolectric.setupContentProvider(ThumbnailProvider::class.java, MediaStore.AUTHORITY)
        provider.known = photo.path to File(temp.root, "unused")
        provider.storedThumbnail = jpeg("stored.jpg", 512, 384, Color.RED)
        provider.orientation = 90

        val bitmap = load(photo.path)

        assertEquals("red", bitmap.centreColour())
        assertTrue("${bitmap.width} × ${bitmap.height} is not upright", bitmap.height > bitmap.width)
    }

    @Test
    @Config(sdk = [28])
    fun onAndroid9WithoutAStoredThumbnailNoneIsMadeAndTheFileIsDecoded() {
        val photo = jpeg("big.jpg", 1200, 800, Color.BLUE)
        val provider = Robolectric.setupContentProvider(ThumbnailProvider::class.java, MediaStore.AUTHORITY)
        provider.known = photo.path to File(temp.root, "unused")

        val bitmap = load(photo.path)

        assertEquals("blue", bitmap.centreColour())
        assertTrue("no request to make one", provider.thumbnailQueries.none { "blocking" in it })
        assertFalse("nothing created under DCIM/.thumbnails", systemThumbnailFolder.exists())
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

    /** Real dispatchers, as in the app: requests run on Coil's own threads and can be cancelled midway. */
    private val threadedLoader = ImageLoader.Builder(context)
        .allowHardware(false)
        .memoryCache(null)
        .components { addMediaThumbnails() }
        .build()

    private fun request(path: String) =
        ImageRequest.Builder(context).data(MediaThumbnail(path)).size(THUMB, THUMB).build()

    @Test
    fun aThumbnailNoLongerWantedStopsTheSystemsWork() = runBlocking {
        val provider = Robolectric.setupContentProvider(ThumbnailProvider::class.java, MediaStore.AUTHORITY)
        provider.knowsEveryPath = jpeg("thumb.jpg", THUMB, THUMB, Color.RED)
        provider.holdMillis = 3_000
        val photo = jpeg("a.jpg", 400, 300, Color.BLUE)
        val job = launch(Dispatchers.IO) { threadedLoader.execute(request(photo.path)) }
        assertTrue("never asked for the thumbnail", provider.entered.await(5, TimeUnit.SECONDS))

        job.cancel() // e.g. scrolled away

        assertTrue("the system kept making it", provider.cancelled.await(1, TimeUnit.SECONDS))
    }

    @Test
    fun atMostFourThumbnailsAreMadeAtOnce() = runBlocking {
        val provider = Robolectric.setupContentProvider(ThumbnailProvider::class.java, MediaStore.AUTHORITY)
        provider.knowsEveryPath = jpeg("thumb.jpg", THUMB, THUMB, Color.RED)
        provider.holdMillis = 200
        val photos = (1..12).map { jpeg("p$it.jpg", 64, 64, Color.BLUE).path }

        val results = photos.map { async(Dispatchers.IO) { threadedLoader.execute(request(it)) } }.awaitAll()

        assertTrue(results.all { it is SuccessResult })
        assertEquals("project.md §5.6 rule 4", 4, provider.maxAtOnce.get())
    }

    /** Media rows by path and the thumbnails behind them, as MediaStore answers them. */
    class ThumbnailProvider : ContentProvider() {
        var known: Pair<String, File>? = null

        /** When set, every path is a known photo with this thumbnail. */
        var knowsEveryPath: File? = null

        /** Each thumbnail takes this long, unless cancelled first. */
        var holdMillis = 0L
        val entered = CountDownLatch(1)
        val cancelled = CountDownLatch(1)
        private val atOnce = AtomicInteger()
        val maxAtOnce = AtomicInteger()
        val queriedPaths: MutableList<String> = Collections.synchronizedList(mutableListOf())
        var openedUri: String? = null

        /** Android 8–9: the thumbnail MediaStore has stored for [known], if any. */
        var storedThumbnail: File? = null

        /** Android 8–9: the photo's orientation in degrees, as MediaStore reports it. */
        var orientation = 0
        val thumbnailQueries: MutableList<String> = Collections.synchronizedList(mutableListOf())

        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor {
            if ("thumbnails" in uri.toString()) return storedThumbnails(uri, projection)
            queriedPaths += selectionArgs.orEmpty()
            val cursor = MatrixCursor(projection)
            if (knowsEveryPath != null || known?.first == selectionArgs?.firstOrNull()) {
                val row = projection.orEmpty().map { column ->
                    when (column) {
                        MediaStore.MediaColumns._ID -> MEDIA_ID
                        MediaStore.Files.FileColumns.MEDIA_TYPE -> MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
                        MediaStore.MediaColumns.VOLUME_NAME -> "external_primary"
                        "orientation" -> orientation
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
            hold(signal)
            val file = knowsEveryPath ?: known!!.second
            if (!file.exists()) throw FileNotFoundException(file.path) // what MediaStore does without a thumbnail
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            return AssetFileDescriptor(descriptor, 0, file.length())
        }

        private fun storedThumbnails(uri: Uri, projection: Array<out String>?): Cursor {
            thumbnailQueries += uri.toString()
            val cursor = MatrixCursor(projection)
            val stored = storedThumbnail ?: return cursor
            cursor.addRow(projection.orEmpty().map { if (it == MediaStore.MediaColumns.DATA) stored.path else null })
            return cursor
        }

        private fun hold(signal: CancellationSignal?) {
            maxAtOnce.accumulateAndGet(atOnce.incrementAndGet(), ::maxOf)
            entered.countDown()
            try {
                val until = System.currentTimeMillis() + holdMillis
                while (System.currentTimeMillis() < until) {
                    if (signal?.isCanceled == true) {
                        cancelled.countDown()
                        throw OperationCanceledException()
                    }
                    Thread.sleep(POLL_MILLIS)
                }
            } finally {
                atOnce.decrementAndGet()
            }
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
        const val POLL_MILLIS = 5L
    }
}

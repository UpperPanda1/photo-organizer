package org.rafee_m.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface.ORIENTATION_ROTATE_90
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.AndroidDedupFiles
import org.rafee_m.photo.core.data.Decoded
import org.rafee_m.photo.core.data.DedupFiles
import org.rafee_m.photo.core.data.DedupScanner
import org.rafee_m.photo.core.data.DedupScope
import org.rafee_m.photo.core.data.ScanStep
import org.rafee_m.photo.core.data.openStores
import org.rafee_m.photo.core.dedup.AnalysisOptions
import org.rafee_m.photo.core.dedup.FileState
import org.rafee_m.photo.core.dedup.GreyImage
import org.rafee_m.photo.core.dedup.Grouping
import org.rafee_m.photo.core.dedup.GroupingOptions
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.session.MediaType
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * The scanner on real files and the real database (in memory): digests and decoding through [AndroidDedupFiles]
 * (only the listing is replaced, as Robolectric has no MediaStore), counting every read.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DedupScannerTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val stores = openStores(context, inMemory = true)
    private val files = CountingFiles(AndroidDedupFiles(context))
    private val scanner = DedupScanner(files, stores.hashes)

    /** A JPEG of shapes from [seed], [width] × [height]; [orientation] written to its EXIF. */
    private fun jpeg(name: String, seed: Int, width: Int = 640, height: Int = 480, orientation: Int = 1): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val random = java.util.Random(seed.toLong())
        bitmap.eraseColor(Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256)))
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint()
        repeat(30) {
            paint.color = Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256))
            val x = random.nextInt(width).toFloat()
            val y = random.nextInt(height).toFloat()
            canvas.drawRect(x, y, x + 20 + random.nextInt(width / 3), y + 20 + random.nextInt(height / 3), paint)
        }
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        val data = if (orientation == 1) bytes else jpegWithThumbnail(bytes, bytes.copyOf(0), orientation)
        return temp.newFolder().resolve(name).apply { writeBytes(data) }
    }

    private fun File.media() = MediaFile(path, length(), lastModified(), null, 0, 0)

    private suspend fun scanOf(found: List<File>) = run {
        files.listing = found.map { it.media() }
        scanner.scan(DedupScope(listOf(temp.root.path), setOf(MediaType.PHOTO)), AnalysisOptions(scene = false))
    }

    @Test
    fun copiesAreFoundOnRealFilesAndASecondScanReadsNothing() = runBlocking {
        val original = jpeg("a.jpg", seed = 1)
        val copy = temp.newFolder().resolve("a.jpg").apply { writeBytes(original.readBytes()) }
        val other = jpeg("b.jpg", seed = 2)

        val first = scanOf(listOf(original, copy, other))
        val sets = Grouping.group(first.analysis, GroupingOptions())
        assertEquals(listOf(SetKind.EXACT), sets.map { it.kind })
        assertTrue(files.reads > 0)

        files.reads = 0
        val second = scanOf(listOf(original, copy, other))

        assertEquals(0, files.reads)
        assertEquals(3, second.reused)
        assertEquals(listOf(SetKind.EXACT), Grouping.group(second.analysis, GroupingOptions()).map { it.kind })
    }

    @Test
    fun aChangedFileIsReadAgain() = runBlocking {
        val photo = jpeg("a.jpg", seed = 3)
        scanOf(listOf(photo))
        files.decodes = 0

        photo.writeBytes(jpeg("c.jpg", seed = 4).readBytes())
        photo.setLastModified(photo.lastModified() + 5_000)
        scanOf(listOf(photo))

        assertEquals(1, files.decodes)
    }

    @Test
    fun aCancelledScanKeepsWhatItReadForTheNextOne() = runBlocking {
        val photos = (1..8).map { jpeg("p$it.jpg", seed = 10 + it) }
        files.listing = photos.map { it.media() }
        val threeRecorded = CompletableDeferred<Int>()
        val scope = DedupScope(listOf(temp.root.path), setOf(MediaType.PHOTO))
        val running = async {
            // Progress counts a photo only after its fingerprint is recorded for saving.
            scanner.scan(scope, AnalysisOptions(scene = false)) { progress ->
                if (progress.step == ScanStep.FINGERPRINTS && progress.done >= 3) threeRecorded.complete(progress.done)
            }
        }
        val recorded = threeRecorded.await()
        running.cancelAndJoin()
        files.decodes = 0

        scanOf(photos)

        assertTrue("re-decoded ${files.decodes}", files.decodes <= photos.size - recorded)
    }

    @Test
    fun filesNoLongerThereAreForgottenAfterAScan() = runBlocking {
        val keep = jpeg("keep.jpg", seed = 5)
        val gone = jpeg("gone.jpg", seed = 6)
        scanOf(listOf(keep, gone))
        assertEquals(2, stores.hashes.count.first())

        gone.delete()
        scanOf(listOf(keep))

        assertEquals(1, stores.hashes.count.first())
    }

    @Test
    fun aFileThatIsNoPictureIsNotDecodedAgainUntilItChanges() = runBlocking {
        val broken = temp.newFolder().resolve("broken.jpg").apply { writeBytes(ByteArray(4_000) { it.toByte() }) }
        val photo = jpeg("a.jpg", seed = 12)
        scanOf(listOf(broken, photo))
        assertEquals(2, files.decodes)
        files.decodes = 0

        val second = scanOf(listOf(broken, photo))

        assertEquals(0, files.decodes)
        assertEquals(listOf(broken.path), second.analysis.unreadable.map { it.path })
    }

    @Test
    fun aDecodeThatFailedForNowIsTriedAgainByTheNextScan() = runBlocking {
        val photo = jpeg("a.jpg", seed = 13)
        files.failingOnce += photo.path // out of memory, or a read error
        assertEquals(1, scanOf(listOf(photo)).analysis.unreadable.size)
        files.decodes = 0

        val second = scanOf(listOf(photo))

        assertEquals(1, files.decodes)
        assertEquals(0, second.analysis.unreadable.size)
    }

    @Test
    fun progressStartsWithTheListingAndReportsReusedResults() = runBlocking {
        val photo = jpeg("a.jpg", seed = 7)
        scanOf(listOf(photo))
        val steps = mutableListOf<Pair<ScanStep, Int>>()
        files.listing = listOf(photo.media())

        scanner.scan(DedupScope(listOf(temp.root.path), setOf(MediaType.PHOTO)), AnalysisOptions(scene = false)) {
            steps += it.step to it.reused
        }

        assertEquals(ScanStep.LISTING, steps.first().first)
        assertEquals(1, steps.last().second)
    }

    @Test
    fun aPhotoTurnedByExifDecodesAsShownAtTheDecodeSide() = runBlocking {
        val portrait = jpeg("turned.jpg", seed = 8, width = 2048, height = 1536, orientation = ORIENTATION_ROTATE_90)

        val decoded = AndroidDedupFiles(context).decodeGrey(portrait.path) as Decoded.Image
        val image: GreyImage = decoded.grey

        // 2048 / 4 = 512 keeps the long side at the decode side; the EXIF turn makes it portrait.
        assertEquals(384 to 512, image.width to image.height)
        // The full size from the header, turned the same way (it stands in for an unknown listing size).
        assertEquals(1536 to 2048, decoded.fullWidth to decoded.fullHeight)
    }

    /** Android 8 reads the size from the bounds, before the EXIF turn: it is turned to match the picture. */
    @Test
    @Config(sdk = [26])
    fun onAndroid8TheFullSizeIsTurnedAsThePictureIs() = runBlocking {
        val portrait = jpeg("turned.jpg", seed = 8, width = 2048, height = 1536, orientation = ORIENTATION_ROTATE_90)

        val decoded = AndroidDedupFiles(context).decodeGrey(portrait.path) as Decoded.Image

        assertEquals(384 to 512, decoded.grey.width to decoded.grey.height)
        assertEquals(1536 to 2048, decoded.fullWidth to decoded.fullHeight)
    }

    @Test
    fun digestsTellEqualFilesApartFromDifferentOnes() = runBlocking {
        val real = AndroidDedupFiles(context)
        val a = jpeg("a.jpg", seed = 9)
        val b = temp.newFolder().resolve("b.jpg").apply { writeBytes(a.readBytes()) }
        val c = jpeg("c.jpg", seed = 99)

        assertEquals(real.fullDigest(a.path), real.fullDigest(b.path))
        assertEquals(real.sampleDigest(a.path), real.sampleDigest(b.path))
        assertTrue(real.fullDigest(a.path) != real.fullDigest(c.path))
        assertNull(real.fullDigest(temp.root.resolve("missing.jpg").path))
        assertNull(real.state(temp.root.resolve("missing.jpg").path))
    }

    /** Lists [listing] (no MediaStore under Robolectric); everything else real, counted. */
    private class CountingFiles(private val real: DedupFiles) : DedupFiles {
        @Volatile var listing: List<MediaFile> = emptyList()

        @Volatile var reads = 0

        @Volatile var decodes = 0

        override suspend fun list(scope: DedupScope) = listing

        override suspend fun sampleDigest(path: String) = real.sampleDigest(path).also { reads++ }

        override suspend fun fullDigest(path: String) = real.fullDigest(path).also { reads++ }

        /** Paths whose next decode fails as memory or a read error would. */
        val failingOnce: MutableSet<String> = java.util.Collections.synchronizedSet(HashSet())

        override suspend fun decodeGrey(path: String): Decoded {
            reads++
            decodes++
            return if (failingOnce.remove(path)) Decoded.Failed else real.decodeGrey(path)
        }

        override fun state(path: String): FileState? = real.state(path)

        override suspend fun missing(paths: List<String>) = real.missing(paths)

        override fun sameFile(a: String, b: String) = real.sameFile(a, b)
    }
}

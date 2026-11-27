package org.rafee_m.photo.core.dedup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PerceptualHashTest {
    private val photo = TestImages.scene(seed = 7)

    private fun hash(image: GreyImage) = PerceptualHash.fingerprint(image, withVariants = false).hash

    private fun distance(a: GreyImage, b: GreyImage) = PerceptualHash.distance(hash(a), hash(b))

    @Test
    fun theSamePictureHashesIdentically() {
        assertEquals(0, distance(photo, TestImages.scene(seed = 7)))
    }

    @Test
    fun aHashHasAboutHalfItsBitsSet() {
        // Median threshold: 31 of the 63 frequencies lie above their median.
        assertEquals(31, hash(photo).countOneBits())
    }

    @Test
    fun copiesOfOnePictureStayWithinTheCloseLevel() {
        val radius = SimilarityLevel.CLOSE.radius
        assertTrue(distance(photo, TestImages.shrunk(photo, 160)) <= radius, "messenger-size copy")
        assertTrue(distance(photo, TestImages.recompressed(photo, 0.5f)) <= radius, "lossy re-save")
        assertTrue(distance(photo, TestImages.adjusted(photo, 1.1f, 10f)) <= radius, "brighter")
    }

    @Test
    fun unrelatedPicturesAreFarApart() {
        val others = (100 until 130).map { TestImages.scene(seed = it) }
        val nearest = others.minOf { distance(photo, it) }
        assertTrue(nearest > SimilarityLevel.LOOSE.radius, "nearest unrelated was $nearest bits")
    }

    @Test
    fun theSevenVariantsAreTheHashesOfThePictureMirroredAndTurned() {
        // A square picture of a size that shrinks by a whole factor, so resampling commutes with the symmetries.
        val square = TestImages.scene(seed = 3, width = 128, height = 128)
        val fingerprint = PerceptualHash.fingerprint(square, withVariants = true)
        val variants = assertNotNull(fingerprint.variants)
        val turned = listOf(
            TestImages.mirrored(square),
            TestImages.flipped(square),
            TestImages.flipped(TestImages.mirrored(square)),
            TestImages.transposed(square),
            TestImages.mirrored(TestImages.transposed(square)),
            TestImages.flipped(TestImages.transposed(square)),
            TestImages.flipped(TestImages.mirrored(TestImages.transposed(square))),
        ).map { hash(it) }

        assertEquals(turned.toSet(), variants.toSet())
        assertFalse(fingerprint.hash in variants.toSet(), "a scene is not symmetric")
    }

    @Test
    fun aMirroredCopyIsFarByItsHashButAtZeroThroughAVariant() {
        val square = TestImages.scene(seed = 5, width = 128, height = 128)
        val mirror = hash(TestImages.mirrored(square))
        val variants = assertNotNull(PerceptualHash.fingerprint(square, withVariants = true).variants)

        assertTrue(PerceptualHash.distance(hash(square), mirror) > SimilarityLevel.LOOSE.radius)
        assertEquals(0, variants.minOf { PerceptualHash.distance(it, mirror) })
    }

    @Test
    fun aBlankPictureIsMarkedBlankAndAPhotoIsNot() {
        assertTrue(PerceptualHash.fingerprint(TestImages.blank(), withVariants = false).isBlank)
        assertFalse(PerceptualHash.fingerprint(photo, withVariants = false).isBlank)
    }

    @Test
    fun aBlurredPictureIsLessSharp() {
        val blurred = TestImages.blurred(photo, radius = 3)
        val sharp = PerceptualHash.fingerprint(photo, withVariants = false).sharpness
        val soft = PerceptualHash.fingerprint(blurred, withVariants = false).sharpness

        assertTrue(sharp > 2 * soft, "sharp $sharp, blurred $soft")
    }

    @Test
    fun theFingerprintKeepsThePictureSize() {
        val fingerprint = PerceptualHash.fingerprint(photo, withVariants = false)
        assertEquals(512 to 384, fingerprint.width to fingerprint.height)
    }

    @Test
    fun scalingToFitKeepsTheShapeAndLimitsTheLongSide() {
        val small = TestImages.scene(seed = 1, width = 1000, height = 500).scaledToFit(256)
        assertEquals(256 to 128, small.width to small.height)
        assertEquals(photo, photo.scaledToFit(1024), "already small enough")
    }
}

package org.rafee_m.photo.core.dedup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OrbTest {
    private fun inliers(a: GreyImage, b: GreyImage) = OrbMatcher.inliers(Orb.features(a), Orb.features(b))

    private val scene = TestImages.scene(seed = 11)
    private val minimum = DedupParameters.ORB_MIN_INLIERS

    @Test
    fun aTexturedPhotoHasEnoughKeypointsAndABlankOneDoesNot() {
        val photo = Orb.features(scene)
        assertTrue(photo.count >= DedupParameters.ORB_MIN_KEYPOINTS, "only ${photo.count}")
        assertTrue(photo.count <= Orb.MAX_KEYPOINTS)
        assertTrue(Orb.features(TestImages.blank()).tooFew)
    }

    @Test
    fun theSamePictureMatchesAllItsKeypoints() {
        val features = Orb.features(scene)
        assertEquals(features.count, OrbMatcher.inliers(features, features))
    }

    @Test
    fun aStepAsideASmallTurnAndZoomStillMatch() {
        val moved = TestImages.moved(scene, degrees = 5.0, scale = 1.06, dx = 18.0, dy = -9.0)
        val found = inliers(scene, moved)
        assertTrue(found >= 2 * minimum, "only $found inliers")
    }

    @Test
    fun aCropShownAtTheSameSizeStillMatches() {
        // As in the scan: both decoded to fit 512 px, so the crop appears enlarged by 1 / 0.85.
        val large = TestImages.scene(seed = 12, width = 1024, height = 768)
        val crop = TestImages.cropped(large, 0.85f).scaledToFit(512)
        val found = inliers(large.scaledToFit(512), crop)
        assertTrue(found >= minimum, "only $found inliers")
    }

    @Test
    fun unrelatedPhotosDoNotMatch() {
        val others = (200 until 212).map { TestImages.scene(seed = it) }
        val worst = others.maxOf { inliers(scene, it) }
        assertTrue(worst < minimum, "an unrelated photo had $worst inliers")
    }

    @Test
    fun aMirroredPhotoIsNotConfirmedByOrb() {
        // Mirrors are the orientation option's job (hash variants); ORB's model allows no mirror.
        assertTrue(inliers(scene, TestImages.mirrored(scene)) < minimum)
    }

    @Test
    fun keypointsAreTheSameOnEveryRun() {
        val a = Orb.features(scene)
        val b = Orb.features(TestImages.scene(seed = 11))
        assertEquals(a.descriptors.toList(), b.descriptors.toList())
    }
}

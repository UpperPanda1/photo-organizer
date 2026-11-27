package org.rafee_m.photo.core.dedup

import kotlin.test.Test
import kotlin.test.assertEquals

class KeeperRulesTest {
    private fun best(policy: KeeperPolicy, vararg candidates: Candidate) =
        candidates.sortedWith(KeeperRules.comparator(policy)).first().file.path

    private val original = Candidate(file("/DCIM/Camera/a.jpg", size = 3_000_000, dateTaken = 1_000), 50.0)
    private val whatsApp = Candidate(file("/WhatsApp/Sent/a.jpg", size = 300_000, width = 1600, height = 1200), 49.0)

    @Test
    fun theCameraFolderComesFirstWhenPreferred() {
        val bigDownload = Candidate(file("/Download/a.jpg", size = 9_000_000, width = 8000, height = 6000), 50.0)

        assertEquals("/DCIM/Camera/a.jpg", best(KeeperPolicy(), original, bigDownload))
        assertEquals("/Download/a.jpg", best(KeeperPolicy(preferCameraFolder = false), original, bigDownload))
    }

    @Test
    fun morepixelsBeatAMessengerCopyByDefault() {
        assertEquals("/DCIM/Camera/a.jpg", best(KeeperPolicy(preferCameraFolder = false), whatsApp, original))
    }

    @Test
    fun theUsersFirstRuleDecides() {
        val blurredBig = Candidate(file("/b/1.jpg", width = 4000, height = 3000), 10.0)
        val sharpSmall = Candidate(file("/b/2.jpg", width = 3000, height = 2000), 90.0)

        assertEquals("/b/1.jpg", best(KeeperPolicy(first = KeeperRule.MORE_PIXELS), blurredBig, sharpSmall))
        assertEquals("/b/2.jpg", best(KeeperPolicy(first = KeeperRule.SHARPER), blurredBig, sharpSmall))
    }

    @Test
    fun inABurstOfEqualPhotosTheSharperWins() {
        val shaky = Candidate(file("/DCIM/Camera/1.jpg"), 40.0)
        val sharp = Candidate(file("/DCIM/Camera/2.jpg"), 80.0)

        assertEquals("/DCIM/Camera/2.jpg", best(KeeperPolicy(), shaky, sharp))
    }

    @Test
    fun nearlyEqualSharpnessIsATieAndTheNextRuleDecides() {
        val a = Candidate(file("/x/a.jpg", size = 1_000, dateTaken = 5), 100.0)
        val b = Candidate(file("/x/b.jpg", size = 2_000, dateTaken = 5), 101.0)

        assertEquals("/x/b.jpg", best(KeeperPolicy(first = KeeperRule.SHARPER), a, b), "larger file decides")
    }

    @Test
    fun identicalCopiesAreOrderedByPathWhenEverythingElseIsEqual() {
        val a = Candidate(file("/z/copy.jpg"), null)
        val b = Candidate(file("/a/copy.jpg"), null)

        assertEquals("/a/copy.jpg", best(KeeperPolicy(), a, b))
    }

    @Test
    fun qualityNeverPrefersALargerReSavedCopyOfFewerPixels() {
        val resavedLarge = Candidate(file("/a.jpg", size = 8_000_000, width = 1600, height = 1200), 50.0)
        val original12mp = Candidate(file("/b.jpg", size = 3_000_000, width = 4000, height = 3000), 50.0)

        assertEquals(original12mp, listOf(resavedLarge, original12mp).sortedWith(KeeperRules.quality).first())
    }

    @Test
    fun ofEqualPixelsTheLessCompressedFileIsBetterQuality() {
        val heavy = Candidate(file("/a.jpg", size = 500_000), 50.0)
        val light = Candidate(file("/b.jpg", size = 3_000_000), 50.0)

        assertEquals(light, listOf(heavy, light).sortedWith(KeeperRules.quality).first())
    }
}

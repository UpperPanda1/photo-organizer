package org.rafee_m.photo.core.dedup

/**
 * Every threshold of the search in one place. Provisional until tested on the owner's photos
 * (`docs/plans/2026-11-26-deduplicator-plan.md` §13.2): change them here only with a measurement.
 */
object DedupParameters {
    /** Bytes hashed at each end of a file before its whole content is (exact stage 2). */
    const val SAMPLE_BYTES = 16 * 1024

    /** Photos are decoded with a power-of-two sample to a long side of at least this (JPEG: 1/8 scale natively). */
    const val DECODE_SIDE = 512

    /** Sharpness is measured at this long side, so photos of any size compare. */
    const val SHARPNESS_SIDE = 256

    /** Below this variance of the hash's frequencies a photo is near-blank: its hash is noise, never matched. */
    const val MIN_QUALITY = 20.0

    /** Two photos whose width-to-height ratios differ by more than this are not similar by hash alone. */
    const val ASPECT_TOLERANCE = 0.08

    /** Screenshots in Strict mode match only this close. */
    const val SCREENSHOT_STRICT_RADIUS = 4

    /** Two photos taken at the same moment (edited copies) match this far apart, or when ORB confirms. */
    const val EDITED_RADIUS = 24

    /**
     * More files than this sharing one capture time are no edit history (an import that stamped one time on a
     * batch): they are not compared as edited copies, which would be all against all. Their exact and similar copies
     * are still found.
     */
    const val EDITED_MAX_PER_MOMENT = 8

    /**
     * Photos of one folder taken within the time span are the same scene this close, without ORB. Kept tight: pages
     * of a document photographed in a row share their layout and hash close; ORB tells them apart (a step aside
     * moves the hash 22–34 bits on generated scenes, so ORB decides those anyway).
     */
    const val SCENE_HASH_RADIUS = 12

    /** A burst: photos this close in time ... */
    const val BURST_GAP_MILLIS = 3_000L

    /** ... are the same scene this close when ORB cannot judge them (too little texture). */
    const val BURST_RADIUS = 20

    /** An ORB verdict meaning "could not judge": a photo had too few keypoints. */
    const val VERDICT_UNJUDGED = -1

    /** Each photo is compared with at most this many photos taken after it within the span (bounded work). */
    const val SCENE_NEIGHBOURS = 8

    /** ORB confirms a pair with at least this many keypoints agreeing on one geometric change. */
    const val ORB_MIN_INLIERS = 20

    /** A photo with fewer keypoints than this has too little texture for ORB to judge. */
    const val ORB_MIN_KEYPOINTS = 50

    /** Raise when the fingerprint changes: every cached fingerprint is computed again (digests stay). */
    const val FINGERPRINT_VERSION = 1

    /** Files read or decoded at once (`project.md` §5.6 rule 4). */
    const val WORKERS = 4

    /** Radii of the four similarity levels, bits of 64 (copies measured at ≤ 6, unrelated photos from 16). */
    const val IDENTICAL_RADIUS = 4
    const val CLOSE_RADIUS = 8
    const val SIMILAR_RADIUS = 12
    const val LOOSE_RADIUS = 16
}

/** How close two photos' hashes must be (bits of 64) to count as similar; the user picks the level. */
enum class SimilarityLevel(val radius: Int) {
    IDENTICAL(DedupParameters.IDENTICAL_RADIUS),
    CLOSE(DedupParameters.CLOSE_RADIUS),
    SIMILAR(DedupParameters.SIMILAR_RADIUS),
    LOOSE(DedupParameters.LOOSE_RADIUS),
    ;

    companion object {
        /** The pair list is computed once at this radius; every level filters it. */
        val MAX_RADIUS: Int = entries.maxOf { it.radius }
    }
}

/** How screenshots take part in "Similar photos". */
enum class ScreenshotRule { STRICT, NORMAL, SKIP }

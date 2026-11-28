package org.rafee_m.photo.core.dedup

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Keypoints of one photo: positions and 256-bit descriptors ([descriptors] holds 4 Longs per keypoint).
 * About 20 KB for 500 keypoints; kept only while the photos around it in time are compared.
 */
class OrbFeatures(val count: Int, val xs: FloatArray, val ys: FloatArray, val descriptors: LongArray) {
    /** Too little texture for matching details to mean anything. */
    val tooFew: Boolean get() = count < DedupParameters.ORB_MIN_KEYPOINTS
}

/**
 * ORB keypoints (Rublee et al. 2011): FAST-9 corners, kept by score after non-maximum suppression, each turned to
 * its patch's intensity centroid and described by 256 brightness comparisons of 5 × 5 box sums (steered BRIEF).
 * Free of patents, binary (compared like the hashes), single scale: the photos compared are decoded to the same
 * size, so the same scene shot a step aside differs by little scale.
 */
object Orb {
    const val FAST_THRESHOLD = 20
    const val MAX_KEYPOINTS = 500
    private const val PATCH_RADIUS = 15
    private const val PATTERN_RADIUS = 13
    private const val BOX_HALF = 2
    private const val BORDER = PATCH_RADIUS + 1
    private const val BITS = 256
    private const val WORDS = BITS / Long.SIZE_BITS
    private const val ANGLE_BINS = 30
    private const val ARC = 9
    private const val CIRCLE_POINTS = 16
    private const val PATTERN_SIGMA = 31.0 / 5
    private const val PATTERN_SEED = 0x0B5E55
    private const val MIN_COMPASS = 2
    private const val NEIGHBOURHOOD = 1
    private const val COMPASS_STEP = 4

    /** Box–Muller: sqrt(-2 ln u) · cos(2π v) is standard normal. */
    private const val BOX_MULLER = -2.0

    /** Values per pattern bit: x1, y1, x2, y2. */
    private const val PAIR = 4
    private const val X2 = 2
    private const val Y2 = 3

    /** The 16-pixel Bresenham circle of radius 3, clockwise from the top. */
    private val circleX = intArrayOf(0, 1, 2, 3, 3, 3, 2, 1, 0, -1, -2, -3, -3, -3, -2, -1)
    private val circleY = intArrayOf(-3, -3, -2, -1, 0, 1, 2, 3, 3, 3, 2, 1, 0, -1, -2, -3)

    /** Whether a 16-bit circle mask holds 9 contiguous set bits (wrapping round). */
    private val arcOfNine = BooleanArray(1 shl CIRCLE_POINTS) { mask ->
        val doubled = mask or (mask shl CIRCLE_POINTS)
        val arc = (1 shl ARC) - 1
        (0 until CIRCLE_POINTS).any { start -> (doubled ushr start) and arc == arc }
    }

    /** Half-width of the circular patch on each row, for the orientation moments. */
    private val patchHalfWidth = IntArray(2 * PATCH_RADIUS + 1) { i ->
        val dy = i - PATCH_RADIUS
        sqrt((PATCH_RADIUS * PATCH_RADIUS - dy * dy).toDouble()).toInt()
    }

    /** The comparison pattern turned to each of [ANGLE_BINS] angles: x1, y1, x2, y2 per bit. */
    private val patterns: Array<IntArray> = run {
        val base = basePattern()
        Array(ANGLE_BINS) { bin ->
            val angle = 2 * PI * bin / ANGLE_BINS
            val c = cos(angle)
            val s = sin(angle)
            IntArray(base.size) { i ->
                val x = base[i - i % 2]
                val y = base[i - i % 2 + 1]
                (if (i % 2 == 0) c * x - s * y else s * x + c * y).roundToInt()
            }
        }
    }

    fun features(image: GreyImage, maxKeypoints: Int = MAX_KEYPOINTS): OrbFeatures {
        val corners = corners(image).sortedByDescending { it.second }.take(maxKeypoints)
        val integral = integral(image)
        val xs = FloatArray(corners.size)
        val ys = FloatArray(corners.size)
        val descriptors = LongArray(corners.size * WORDS)
        corners.forEachIndexed { k, (index, _) ->
            val x = index % image.width
            val y = index / image.width
            xs[k] = x.toFloat()
            ys[k] = y.toFloat()
            describe(image, integral, x, y).copyInto(descriptors, k * WORDS)
        }
        return OrbFeatures(corners.size, xs, ys, descriptors)
    }

    /** Hamming distance between descriptor [i] of [a] and [j] of [b]. */
    fun distance(a: OrbFeatures, i: Int, b: OrbFeatures, j: Int): Int {
        var d = 0
        for (w in 0 until WORDS) d += (a.descriptors[i * WORDS + w] xor b.descriptors[j * WORDS + w]).countOneBits()
        return d
    }

    /** FAST-9 corners after 3 × 3 non-maximum suppression: (pixel index, score). */
    private fun corners(image: GreyImage): List<Pair<Int, Int>> {
        val w = image.width
        val h = image.height
        if (w <= 2 * BORDER || h <= 2 * BORDER) return emptyList()
        val scores = IntArray(w * h)
        for (y in BORDER until h - BORDER) for (x in BORDER until w - BORDER) scores[y * w + x] = score(image, x, y)
        val kept = mutableListOf<Pair<Int, Int>>()
        for (y in BORDER until h - BORDER) for (x in BORDER until w - BORDER) {
            val s = scores[y * w + x]
            if (s > 0 && isLocalMaximum(scores, w, x, y, s)) kept += (y * w + x) to s
        }
        return kept
    }

    /** Ties go to the earlier pixel, so exactly one of two equal neighbours survives. */
    private fun isLocalMaximum(scores: IntArray, w: Int, x: Int, y: Int, s: Int): Boolean {
        for (dy in -NEIGHBOURHOOD..NEIGHBOURHOOD) for (dx in -NEIGHBOURHOOD..NEIGHBOURHOOD) {
            if (dx == 0 && dy == 0) continue
            val other = scores[(y + dy) * w + x + dx]
            val beatenByEarlierTie = other == s && (dy < 0 || (dy == 0 && dx < 0))
            if (other > s || beatenByEarlierTie) return false
        }
        return true
    }

    /** 0 when not a corner; otherwise how much the arc exceeds the threshold (summed). */
    private fun score(image: GreyImage, x: Int, y: Int): Int {
        val c = image[x, y]
        val high = c + FAST_THRESHOLD
        val low = c - FAST_THRESHOLD
        // 9 contiguous points always include 2 of the 4 compass points: most pixels stop here.
        var bright = 0
        var dark = 0
        for (k in 0 until CIRCLE_POINTS step COMPASS_STEP) {
            val v = image[x + circleX[k], y + circleY[k]]
            if (v > high) bright++ else if (v < low) dark++
        }
        if (bright < MIN_COMPASS && dark < MIN_COMPASS) return 0
        var brightMask = 0
        var darkMask = 0
        var brightSum = 0
        var darkSum = 0
        for (k in 0 until CIRCLE_POINTS) {
            val v = image[x + circleX[k], y + circleY[k]]
            if (v > high) {
                brightMask = brightMask or (1 shl k)
                brightSum += v - high
            } else if (v < low) {
                darkMask = darkMask or (1 shl k)
                darkSum += low - v
            }
        }
        return when {
            arcOfNine[brightMask] -> brightSum
            arcOfNine[darkMask] -> darkSum
            else -> 0
        }
    }

    private fun describe(image: GreyImage, integral: IntArray, x: Int, y: Int): LongArray {
        val pattern = patterns[angleBin(image, x, y)]
        val words = LongArray(WORDS)
        for (bit in 0 until BITS) {
            val p = bit * PAIR
            val first = box(integral, image.width, x + pattern[p], y + pattern[p + 1])
            val second = box(integral, image.width, x + pattern[p + X2], y + pattern[p + Y2])
            if (first < second) {
                val word = bit / Long.SIZE_BITS
                words[word] = words[word] or (1L shl bit % Long.SIZE_BITS)
            }
        }
        return words
    }

    /** The patch's direction (towards its intensity centroid), as one of [ANGLE_BINS] bins. */
    private fun angleBin(image: GreyImage, x: Int, y: Int): Int {
        var m10 = 0L
        var m01 = 0L
        for (dy in -PATCH_RADIUS..PATCH_RADIUS) {
            val half = patchHalfWidth[dy + PATCH_RADIUS]
            for (dx in -half..half) {
                val v = image[x + dx, y + dy]
                m10 += dx * v
                m01 += dy * v
            }
        }
        val angle = atan2(m01.toDouble(), m10.toDouble())
        val bin = (angle / (2 * PI) * ANGLE_BINS).roundToInt()
        return ((bin % ANGLE_BINS) + ANGLE_BINS) % ANGLE_BINS
    }

    /** Sum of the 5 × 5 box centred on (x, y) from the integral image. */
    private fun box(integral: IntArray, width: Int, x: Int, y: Int): Int {
        val stride = width + 1
        val left = x - BOX_HALF
        val top = y - BOX_HALF
        val right = x + BOX_HALF + 1
        val bottom = y + BOX_HALF + 1
        return integral[bottom * stride + right] - integral[top * stride + right] -
            integral[bottom * stride + left] + integral[top * stride + left]
    }

    /** Integral image, one row and column larger: entry (x, y) = sum of all pixels above and left of it. */
    private fun integral(image: GreyImage): IntArray {
        val stride = image.width + 1
        val sums = IntArray(stride * (image.height + 1))
        for (y in 0 until image.height) {
            var row = 0
            for (x in 0 until image.width) {
                row += image[x, y]
                sums[(y + 1) * stride + x + 1] = sums[y * stride + x + 1] + row
            }
        }
        return sums
    }

    /** 256 point pairs from a Gaussian around the keypoint, inside the pattern radius; fixed, so runs agree. */
    private fun basePattern(): IntArray {
        val random = Random(PATTERN_SEED)
        fun gaussian(): Int {
            while (true) {
                val u = 1.0 - random.nextDouble()
                val v = random.nextDouble()
                val value = (sqrt(BOX_MULLER * ln(u)) * cos(2 * PI * v) * PATTERN_SIGMA).roundToInt()
                if (value in -PATTERN_RADIUS..PATTERN_RADIUS) return value
            }
        }
        val pattern = IntArray(BITS * PAIR)
        var bit = 0
        while (bit < BITS) {
            val point = IntArray(PAIR) { gaussian() }
            val inside = (0 until PAIR step 2).all { k ->
                point[k] * point[k] + point[k + 1] * point[k + 1] <= PATTERN_RADIUS * PATTERN_RADIUS
            }
            if (inside && (point[0] != point[X2] || point[1] != point[Y2])) {
                point.copyInto(pattern, bit * PAIR)
                bit++
            }
        }
        return pattern
    }
}

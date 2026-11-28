package org.rafee_m.photo.core.dedup

/**
 * An 8-bit grey picture, row by row: the value at (x, y) is `pixels[y * width + x]` read as unsigned (0..255).
 * Platforms decode files into this; everything else in the module works on it.
 */
class GreyImage(val width: Int, val height: Int, val pixels: ByteArray) {
    init {
        require(width > 0 && height > 0) { "empty image" }
        require(pixels.size == width * height) { "pixel count ${pixels.size} != $width × $height" }
    }

    operator fun get(x: Int, y: Int): Int = pixels[y * width + x].toInt() and BYTE_MASK

    /** This picture shrunk (area average) so its long side is at most [maxSide]; itself when already that small. */
    fun scaledToFit(maxSide: Int): GreyImage {
        val longSide = maxOf(width, height)
        if (longSide <= maxSide) return this
        val w = maxOf(1, (width.toLong() * maxSide / longSide).toInt())
        val h = maxOf(1, (height.toLong() * maxSide / longSide).toInt())
        val values = resampled(w, h)
        return GreyImage(w, h, ByteArray(values.size) { values[it].roundToByte() })
    }

    /**
     * This picture resampled to exactly [w] × [h] by area averaging (each target pixel the mean of the source area
     * it covers, partial pixels weighted). Shrinking by a whole factor averages whole blocks, so it commutes with
     * mirroring and turning the picture.
     */
    fun resampled(w: Int, h: Int): FloatArray {
        val source = FloatArray(width * height) { (pixels[it].toInt() and BYTE_MASK).toFloat() }
        val rows = FloatArray(height * w)
        for (y in 0 until height) resample(source, y * width, 1, width, rows, y * w, 1, w)
        val out = FloatArray(h * w)
        for (x in 0 until w) resample(rows, x, w, height, out, x, w, h)
        return out
    }

    private companion object {
        const val BYTE_MASK = 0xFF
        const val MAX_BYTE = 255f
        const val HALF = 0.5f

        fun Float.roundToByte(): Byte = (this + HALF).toInt().coerceIn(0, MAX_BYTE.toInt()).toByte()

        /** Area-averages [count] values of [src] (from [srcStart], every [srcStep]) into [dstCount] values of [dst]. */
        @Suppress("LongParameterList") // one strided line in, one out
        fun resample(
            src: FloatArray,
            srcStart: Int,
            srcStep: Int,
            count: Int,
            dst: FloatArray,
            dstStart: Int,
            dstStep: Int,
            dstCount: Int,
        ) {
            val scale = count.toDouble() / dstCount
            for (i in 0 until dstCount) {
                val start = i * scale
                val end = (i + 1) * scale
                var sum = 0.0
                var j = start.toInt()
                while (j < end && j < count) {
                    val overlap = minOf(end, j + 1.0) - maxOf(start, j.toDouble())
                    if (overlap > 0) sum += src[srcStart + j * srcStep] * overlap
                    j++
                }
                dst[dstStart + i * dstStep] = (sum / (end - start)).toFloat()
            }
        }
    }
}

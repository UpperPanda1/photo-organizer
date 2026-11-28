package org.rafee_m.photo.core.dedup

/**
 * A reader over generated pictures: [images] by path (photos), [contents] by path (what digests read). Counts
 * every decode, so tests can prove what is not read again.
 */
internal class FakeReader(
    private val images: Map<String, GreyImage>,
    contents: Map<String, String>,
    /** Each photo's full size as its header gives it (width to height); absent: unknown. */
    private val fullSizes: Map<String, Pair<Int, Int>> = emptyMap(),
) : DedupReader {
    private val digests = FakeDigests(contents)
    val verdicts = HashMap<Pair<String, String>, Int>()
    var fingerprintsMade = 0
        private set
    var featuresMade = 0
        private set

    /** Paths whose keypoints cannot be read (their decode fails, perhaps only this time). */
    val noFeatures = HashSet<String>()

    override suspend fun sample(file: MediaFile) = digests.sample(file)

    override suspend fun full(file: MediaFile) = digests.full(file)

    override suspend fun fingerprint(file: MediaFile, withVariants: Boolean): Fingerprint? {
        val image = images[file.path] ?: return null
        fingerprintsMade++
        val (fullWidth, fullHeight) = fullSizes[file.path] ?: (0 to 0)
        return PerceptualHash.fingerprint(image, withVariants, fullWidth, fullHeight)
    }

    override suspend fun features(file: MediaFile): OrbFeatures? {
        val image = images[file.path]?.takeIf { file.path !in noFeatures } ?: return null
        featuresMade++
        return Orb.features(image.scaledToFit(DedupParameters.DECODE_SIDE))
    }

    override suspend fun verdict(a: MediaFile, b: MediaFile): Int? = verdicts[ordered(a, b)]

    override suspend fun saveVerdict(a: MediaFile, b: MediaFile, inliers: Int) {
        verdicts[ordered(a, b)] = inliers
    }

    private fun ordered(a: MediaFile, b: MediaFile) = if (a.path < b.path) a.path to b.path else b.path to a.path
}

/** Builds a library: each photo has a picture and a content string (its bytes, for the exact stages). */
internal class Library {
    val files = mutableListOf<MediaFile>()
    val images = HashMap<String, GreyImage>()
    val contents = HashMap<String, String>()
    val fullSizes = HashMap<String, Pair<Int, Int>>()

    /** [fullSize]: the size the decode reads from the file's header (width to height), when the test needs one. */
    fun photo(
        path: String,
        image: GreyImage,
        content: String = "bytes of $path",
        dateTaken: Long? = null,
        width: Int = image.width * 8,
        height: Int = image.height * 8,
        fullSize: Pair<Int, Int>? = null,
    ): MediaFile {
        val file = MediaFile(path, content.length.toLong(), MODIFIED, dateTaken, width, height)
        files += file
        fullSize?.let { fullSizes[path] = it }
        images[path] = image
        contents[path] = content
        return file
    }

    fun video(path: String, content: String): MediaFile {
        val file = MediaFile(path, content.length.toLong(), MODIFIED, null, 1920, 1080, isVideo = true)
        files += file
        contents[path] = content
        return file
    }

    fun reader() = FakeReader(images, contents, fullSizes)

    private companion object {
        const val MODIFIED = 1_700_000_000_000L
    }
}

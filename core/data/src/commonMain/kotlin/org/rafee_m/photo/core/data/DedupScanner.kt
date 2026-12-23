package org.rafee_m.photo.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.rafee_m.photo.core.dedup.AnalysisOptions
import org.rafee_m.photo.core.dedup.DedupAnalysis
import org.rafee_m.photo.core.dedup.DedupEngine
import org.rafee_m.photo.core.dedup.ScanPhase

/** Where a scan is: [step] with [done] of [total], and how many files' saved results were reused so far. */
data class ScanProgress(val step: ScanStep, val done: Int = 0, val total: Int = 0, val reused: Int = 0)

/** The scan's steps as the screen names them. */
enum class ScanStep { LISTING, SAMPLES, CONTENTS, FINGERPRINTS, COMPARING, SAME_SCENE }

/** A finished scan: the analysis (grouped as the user chooses) and how much came from saved results. */
class ScanResult(val analysis: DedupAnalysis, val listed: Int, val reused: Int)

/**
 * Lists a scope, runs the search with the saved results, saves what was new, and forgets saved results of files the
 * scope no longer has. Runs only while the caller's coroutine runs: cancelling stops it between files, and what
 * was read so far stays saved, so the next scan continues from there. The analysis runs on the CPU dispatcher,
 * whatever thread calls it; [scan]'s `progress` is called from there (a `StateFlow` takes it from any thread).
 */
class DedupScanner(private val files: DedupFiles, private val cache: HashCache) {
    suspend fun scan(
        scope: DedupScope,
        options: AnalysisOptions,
        progress: (ScanProgress) -> Unit = {},
    ): ScanResult {
        progress(ScanProgress(ScanStep.LISTING))
        val listed = files.list(scope).filter { it.sizeBytes >= scope.minSizeBytes }
        val reader = CachedReader(files, cache, listed, cache.rows(listed.map { it.path }))
        val analysis = try {
            // Fingerprints, keypoints and comparisons are CPU work: never on the caller's (the screen's main) thread.
            // File reads switch to the IO threads inside the reader. [progress] is called from these threads.
            withContext(Dispatchers.Default) {
                DedupEngine.analyze(listed, reader, options) { phase, done, total ->
                    progress(ScanProgress(phase.toStep(), done, total, reader.reused))
                }
            }
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) { reader.flush() }
            throw cancelled
        }
        reader.flush()
        // Results of files that are gone are forgotten. A file the scan did not list but that is still there keeps
        // its results: left out by a filter (hidden folders off, one media type, a smallest size), by an
        // overlapping session, or by a listing that came back empty (storage not ready).
        val unlisted = cache.unlisted(scope.sources, listed.mapTo(HashSet()) { it.path })
        cache.remove(files.missing(unlisted))
        return ScanResult(analysis, listed.size, reader.reused)
    }

    private fun ScanPhase.toStep() = when (this) {
        ScanPhase.SAMPLES -> ScanStep.SAMPLES
        ScanPhase.CONTENTS -> ScanStep.CONTENTS
        ScanPhase.FINGERPRINTS -> ScanStep.FINGERPRINTS
        ScanPhase.COMPARING -> ScanStep.COMPARING
        ScanPhase.SAME_SCENE -> ScanStep.SAME_SCENE
    }
}

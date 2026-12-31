package org.rafee_m.photo.feature.batch.clean

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.rafee_m.photo.core.batch.metadata.CleanChoice
import org.rafee_m.photo.core.data.BatchCleaner
import org.rafee_m.photo.core.data.CleanFailure
import org.rafee_m.photo.core.data.CleanJob
import kotlin.concurrent.Volatile

/** A clean as the screen shows it. */
sealed interface CleanRun {
    data object Idle : CleanRun

    data class Running(val done: Int, val total: Int) : CleanRun

    /** [failed]: name and reason. [rest]: paths of the originals not done, failed or not reached. */
    data class Finished(
        val done: Int,
        val asCopies: Boolean,
        val failed: List<Pair<String, CleanFailure>>,
        val rest: Set<String>,
    ) : CleanRun {
        val wasStopped: Boolean get() = rest.size > failed.size
    }
}

/** Runs one clean at a time in [scope] and says how it goes. Use from the main thread. */
class CleanRunner(private val cleaner: BatchCleaner, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow<CleanRun>(CleanRun.Idle)
    val state: StateFlow<CleanRun> = mutableState.asStateFlow()

    @Volatile
    private var stopped = false

    fun start(jobs: List<CleanJob>, choice: CleanChoice, keepDate: Boolean) {
        if (state.value is CleanRun.Running || jobs.isEmpty()) return
        stopped = false
        mutableState.value = CleanRun.Running(0, jobs.size)
        scope.launch {
            val outcome = cleaner.clean(
                jobs,
                choice,
                keepDate,
                onProgress = { mutableState.value = CleanRun.Running(it, jobs.size) },
                goOn = { !stopped },
            )
            val done = outcome.done.mapTo(HashSet()) { it.file.path }
            mutableState.value = CleanRun.Finished(
                done = done.size,
                asCopies = jobs.first().copy != null,
                failed = outcome.failed.map { (job, reason) -> job.file.name to reason },
                rest = jobs.map { it.file.path }.filterTo(LinkedHashSet()) { it !in done },
            )
        }
    }

    /** Stops after the photo being cleaned. */
    fun stop() {
        stopped = true
    }

    /** The result was read. */
    fun close() {
        if (state.value !is CleanRun.Running) mutableState.value = CleanRun.Idle
    }
}

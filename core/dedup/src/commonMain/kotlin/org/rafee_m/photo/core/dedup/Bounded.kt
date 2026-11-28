package org.rafee_m.photo.core.dedup

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * [transform] applied to every item, at most [workers] at a time, results in the items' order. Cancelling the caller
 * stops the items not started yet; [onDone] runs after each item (from any thread: keep it atomic).
 */
internal suspend fun <T, R> List<T>.mapBounded(
    workers: Int,
    onDone: () -> Unit = {},
    transform: suspend (T) -> R,
): List<R> = coroutineScope {
    val permits = Semaphore(workers)
    map { item -> async { permits.withPermit { transform(item).also { onDone() } } } }.awaitAll()
}

package org.rafee_m.photo.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.rafee_m.photo.core.session.SessionChanges
import org.rafee_m.photo.core.session.SessionEngine
import org.rafee_m.photo.core.session.SessionInfo
import org.rafee_m.photo.core.session.SortOrder

/** Where a [LiveSession] writes to. [SessionStore] is the real one; tests use a fake. */
interface SessionWriter {
    suspend fun save(sessionId: Long, changes: SessionChanges)

    suspend fun updateSort(sessionId: Long, sort: SortOrder, seed: Long)
}

/** What [LiveSessions] needs from storage. */
interface SessionRepository : SessionWriter {
    suspend fun load(id: Long): StoredSession?
}

/**
 * An open session shared by every screen showing it (swipe, review), so they always agree.
 *
 * Changes go through [edit], which runs them on the in-memory engine, bumps [revision] for the UI, and
 * schedules one save [saveDelayMillis] later; further changes in that window join the same save. Call [flush]
 * to save at once (leaving the screen, app going to the background). A failed save keeps its changes queued.
 *
 * Use from the main thread only, like [SessionEngine]; [scope] must run on it.
 */
class LiveSession internal constructor(
    initial: StoredSession,
    private val writer: SessionWriter,
    private val scope: CoroutineScope,
    private val saveDelayMillis: Long,
) {
    val id: Long = initial.info.id
    val engine = SessionEngine(initial.items, initial.info.cursor, order = initial.info.setup.sort)

    var info: SessionInfo = initial.info
        private set

    private val revisionFlow = MutableStateFlow(0L)

    /** Increases after every change; collect it to redraw. */
    val revision: StateFlow<Long> = revisionFlow.asStateFlow()

    private val saveLock = Mutex()
    private var pendingSave: Job? = null

    /** Applies [change] to the engine, then publishes it and schedules a save. */
    fun <T> edit(change: SessionEngine.() -> T): T {
        val result = engine.change()
        revisionFlow.value++
        if (engine.hasChanges && pendingSave?.isActive != true) {
            pendingSave = scope.launch {
                delay(saveDelayMillis)
                flush()
            }
        }
        return result
    }

    /** Every decision cleared, all items in the session's order and seed, from the first (`SessionEngine.restart`). */
    fun restart() {
        edit { restart(info.setup.sort, info.setup.seed) }
    }

    /** Re-orders the undecided items and stores the new choice. */
    fun changeSort(sort: SortOrder, seed: Long) {
        // Store the choice first: edit() tells screens to redraw, and they read it from info.
        info = info.copy(setup = info.setup.copy(sort = sort, seed = seed))
        edit { resort(sort, seed) }
        scope.launch {
            try {
                saveLock.withLock { writer.updateSort(id, sort, seed) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (@Suppress("TooGenericExceptionCaught") failure: Exception) {
                // The order holds while the session is open; the next opening has the one before.
                onSaveFailed(failure)
            }
        }
    }

    /** Writes everything not yet saved. Safe to call often: does nothing when there is nothing new. */
    suspend fun flush() = saveLock.withLock {
        if (!engine.hasChanges) return@withLock
        val changes = engine.drainChanges()
        try {
            writer.save(id, changes)
        } catch (cancelled: CancellationException) {
            engine.markUnsaved(changes)
            throw cancelled
        } catch (@Suppress("TooGenericExceptionCaught") failure: Exception) {
            // Keep the decisions; the next change or flush tries again.
            engine.markUnsaved(changes)
            onSaveFailed(failure)
        }
    }

    /** Hook for logging; the app has no logger yet. */
    internal var onSaveFailed: (Exception) -> Unit = {}
}

/**
 * Keeps at most one [LiveSession] per session id while any screen uses it, and saves it when the last one
 * lets go. Create one per process; [scope] must run on the main thread and outlive the screens.
 */
class LiveSessions(
    private val store: SessionRepository,
    private val scope: CoroutineScope,
    private val saveDelayMillis: Long = DEFAULT_SAVE_DELAY_MILLIS,
) {
    private val open = HashMap<Long, Pair<LiveSession, Int>>()

    /** Final saves of sessions no screen uses any more; reopening waits for them so it never reads stale data. */
    private val closing = HashMap<Long, Job>()
    private val openLock = Mutex()

    /** The open session [id], loading it if needed; null if it does not exist. Pair with [release]. */
    suspend fun acquire(id: Long): LiveSession? = openLock.withLock {
        open[id]?.let { (session, users) ->
            open[id] = session to users + 1
            return@withLock session
        }
        closing[id]?.join()
        val stored = store.load(id) ?: return@withLock null
        LiveSession(stored, store, scope, saveDelayMillis).also { open[id] = it to 1 }
    }

    fun release(session: LiveSession) {
        val (current, users) = open[session.id] ?: return
        when {
            current !== session -> Unit
            users > 1 -> open[session.id] = session to users - 1
            else -> {
                open.remove(session.id)
                val save = scope.launch { session.flush() }
                closing[session.id] = save
                save.invokeOnCompletion { if (closing[session.id] === save) closing.remove(session.id) }
            }
        }
    }

    /** Saves every open session now, e.g. when the app goes to the background. */
    fun flushAll() {
        open.values.forEach { (session, _) -> scope.launch { session.flush() } }
    }

    companion object {
        /** A pause in swiping this long triggers a save; quick runs of swipes are written together. */
        const val DEFAULT_SAVE_DELAY_MILLIS = 1500L
    }
}

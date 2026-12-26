package org.rafee_m.photo.core.data

import kotlinx.coroutines.CancellationException

/**
 * Runs [write], a change of the app's own records, and says whether it went through. On a full phone, where people
 * clear out photos, the database refuses it, and nobody catching that would end the app. The records are then as
 * before, which is what the screens go on showing.
 */
suspend fun written(write: suspend () -> Unit): Boolean = try {
    write()
    true
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
    false
}

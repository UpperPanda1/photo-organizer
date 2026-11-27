package org.rafee_m.photo.core.dedup

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** A counter safe to step from several threads at once (an atomic compare-and-set underneath). */
internal class Counter {
    private val value = MutableStateFlow(0)

    fun next(): Int = value.updateAndGet { it + 1 }
}

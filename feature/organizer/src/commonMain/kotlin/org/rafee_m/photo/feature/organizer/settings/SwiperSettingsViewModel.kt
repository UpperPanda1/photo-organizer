package org.rafee_m.photo.feature.organizer.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.SwiperSettingsStore

/**
 * Holds Settings → Swipe & Organize: the stored options (starting from [initial], the app's loaded copy, so the first
 * frame is complete), one write per change, and the reset. Writes are not cancelled by leaving the screen.
 */
class SwiperSettingsViewModel(private val store: SwiperSettingsStore, initial: SwiperConfig?) : ViewModel() {
    val config: StateFlow<SwiperConfig?> =
        store.config.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

    fun change(transform: (SwiperConfig) -> SwiperConfig) = write { store.update(transform) }

    fun reset() = write { store.reset() }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { withContext(NonCancellable) { block() } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

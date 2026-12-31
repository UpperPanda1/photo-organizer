package org.rafee_m.photo.feature.organizer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import org.rafee_m.photo.core.data.MediaLibrary
import org.rafee_m.photo.feature.organizer.folders.FolderBrowser
import org.rafee_m.photo.feature.organizer.folders.FolderPickerMode

/**
 * The organizer's folder picker for another tool's screen: Find Duplicates' search locations, or where cleaned copies
 * go ([mode]). The screen shows [Picker] over itself while [open]; [start] opens it at the storage roots.
 * Its state lives in a view model of the screen's back-stack entry, so it survives rotation.
 */
@Stable
class FolderPicking internal constructor(private val browser: FolderBrowser, private val mode: FolderPickerMode) {
    /** The picker is shown. */
    val open: Boolean
        @Composable get() {
            val state by browser.state.collectAsStateWithLifecycle()
            return state.open
        }

    /** Opens the picker at the storage roots, nothing ticked. */
    fun start() = browser.start()

    /** The picker, full screen: back goes up a folder (closes at the roots); [onPicked] gets the ticked folders. */
    @Composable
    fun Picker(onPicked: (List<String>) -> Unit) {
        FolderPickerRoute(browser, onPicked, mode)
    }
}

/** Holds the browser of a [FolderPicking] for its screen. */
internal class FolderPickingViewModel(library: MediaLibrary) : ViewModel() {
    val browser = FolderBrowser(library, viewModelScope)
}

/** The folder picker for the current screen (see [FolderPicking]). */
@Composable
fun rememberFolderPicking(
    deps: OrganizerDependencies,
    mode: FolderPickerMode = FolderPickerMode.LOCATIONS,
): FolderPicking {
    val holder = viewModel(key = "folder_picking") { FolderPickingViewModel(deps.library) }
    return remember(holder, mode) { FolderPicking(holder.browser, mode) }
}

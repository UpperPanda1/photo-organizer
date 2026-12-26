package org.rafee_m.photo.feature.batch.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.rafee_m.photo.core.data.RenameRecord
import org.rafee_m.photo.feature.batch.BatchDependencies
import org.rafee_m.photo.feature.batch.RenameRun
import org.rafee_m.photo.feature.batch.RenameRunner

/** The last rename (null: none to undo, or not read yet), and undoing or finishing it. */
class BatchToolsViewModel(deps: BatchDependencies) : ViewModel() {
    val last: StateFlow<RenameRecord?> =
        deps.renamer.last.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val runner = RenameRunner(deps.renamer, viewModelScope)
    val run: StateFlow<RenameRun> = runner.state

    fun stop() = runner.stop()

    fun resume() = runner.resume()

    fun undo() = runner.undo()

    fun leaveAsItIs() = runner.forget()

    fun closeResult() = runner.close()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

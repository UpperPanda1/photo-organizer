package org.rafee_m.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.LetterCase
import org.rafee_m.photo.core.batch.NamePattern
import org.rafee_m.photo.core.batch.NumberRestart
import org.rafee_m.photo.core.batch.PatternResult
import org.rafee_m.photo.core.batch.PhotoTime
import org.rafee_m.photo.core.batch.RenameBatch
import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.RenameRule
import org.rafee_m.photo.core.batch.Replacement
import org.rafee_m.photo.core.data.RenameFailure
import org.rafee_m.photo.core.data.RenameRecord
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.batch.RenameRun
import org.rafee_m.photo.feature.batch.RenameRunDialog
import org.rafee_m.photo.feature.batch.RunActions
import org.rafee_m.photo.feature.batch.StopCause
import org.rafee_m.photo.feature.batch.rename.Preview
import org.rafee_m.photo.feature.batch.rename.RenameActions
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.RenameScreen
import org.rafee_m.photo.feature.batch.rename.RenameState
import org.rafee_m.photo.feature.batch.tools.BatchToolsActions
import org.rafee_m.photo.feature.batch.tools.BatchToolsScreen
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rafee_m.photo.feature.batch.BatchTestTags as Tags

/** Golden images of the batch tools. The names in the previews are worked out by the real rules. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class BatchScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) =
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                PhotoTheme(darkTheme = dark, dynamicColor = false, content = content)
            }
        }

    private fun capture(name: String) = composeRule.onRoot().captureRoboImage(path(name))

    /** With the dialog, which is a window of its own. */
    private fun captureScreen(name: String) = captureScreenRoboImage(path(name))

    private fun path(name: String) = "src/test/screenshots/$name.png"

    private fun time(millis: Long) = (millis / 1_000).toInt().let { PhotoTime(2025, 2, 20 + it / 100, 14, 15, it % 60) }

    private val files = listOf(
        RenameFile("/sd/DCIM/Camera/IMG_0041.jpg", 1, 0, takenMillis = 3_000),
        RenameFile("/sd/DCIM/Camera/IMG_0042.jpg", 1, 0, takenMillis = 3_500),
        RenameFile("/sd/DCIM/Camera/IMG_0042.dng", 1, 0, takenMillis = 3_500),
        RenameFile("/sd/DCIM/Camera/signal-2025-02-21.jpg", 1, 109_000),
        RenameFile("/sd/DCIM/Camera/PXL_20250223_141507.mp4", 1, 0, takenMillis = 317_000),
    )

    private fun sample(pattern: String): String? = (NamePattern.parse(pattern) as? PatternResult.Valid)?.let {
        RenameBatch(files.take(1), emptyMap(), ::time).plan(RenameRule(it.pattern)).items.single().newName
            .removeSuffix(".jpg")
    }

    private fun state(form: RenameForm, files: List<RenameFile> = this.files): RenameState {
        val names = mapOf("/sd/DCIM/Camera" to files.map { it.name } + "IMG_0041.xmp")
        val preview = (NamePattern.parse(form.pattern) as? PatternResult.Valid)?.let { valid ->
            val plan = RenameBatch(files, names, ::time).plan(form.toRule(valid.pattern))
            Preview(form, 1, plan.items, plan.renamed)
        }
        val folders = files.distinctBy { it.folder }.size
        return RenameState(form = form, version = 1, files = files.size, folders = folders, preview = preview)
    }

    @Composable
    private fun Rename(state: RenameState, recent: List<String> = listOf("{name}")) =
        RenameScreen(state, recent, RenameActions({}, {}, {}, ::sample))

    @Test
    fun toolsLight() {
        show { BatchToolsScreen(record(done = 214), false, BatchToolsActions({}, {}, {}, {}, {})) }
        capture("batch_tools_light")
    }

    @Test
    fun toolsHalfDoneDark() {
        show(dark = true) { BatchToolsScreen(record(done = 90), true, BatchToolsActions({}, {}, {}, {}, {})) }
        capture("batch_tools_half_done_dark")
    }

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun toolsHalfDoneSmallLargeFont() {
        show(fontScale = LARGE_FONT) {
            BatchToolsScreen(record(done = 90), false, BatchToolsActions({}, {}, {}, {}, {}))
        }
        capture("batch_tools_half_done_small_large_font")
    }

    @Test
    fun leaveAsItIsDark() {
        show(dark = true) { BatchToolsScreen(record(done = 90), false, BatchToolsActions({}, {}, {}, {}, {})) }
        composeRule.onNodeWithTag(Tags.LAST_LEAVE).performClick()
        composeRule.waitForIdle()
        captureScreen("batch_tools_leave_dark")
    }

    private fun record(done: Int) =
        RenameRecord(1, "t", startedAt = 1_740_000_000_000, photos = 214, done = done, total = 214, undoing = false)

    @Test
    fun renameLight() {
        show { Rename(state(RenameForm())) }
        capture("rename_light")
    }

    /** The preview, with a photo and its raw file, a file that follows, equal names and a missing date. */
    @Test
    fun renamePreviewDark() {
        show(dark = true) { Rename(state(RenameForm())) }
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.TO_CHECK))
        val last = hasText("PXL_20250223_141507.mp4")
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(last)
        capture("rename_preview_dark")
    }

    @Test
    fun renameReplaceLight() {
        val form = RenameForm("Trip {name:-4} {number:001}", listOf(Replacement("IMG_", "")))
        show { Rename(state(form)) }
        capture("rename_replace_light")
    }

    /** Several folders, named in the preview, and choices from More options that say what they do. */
    @Test
    fun renameSeveralFoldersLight() {
        val form = RenameForm("trip {number}", restart = NumberRestart.FOLDER, letterCase = LetterCase.WORDS)
        val files = listOf("Camera", "Oslo").map { RenameFile("/sd/DCIM/$it/IMG_0041.jpg", 1, 0, takenMillis = 3_000) }
        show { Rename(state(form, files)) }
        capture("rename_several_folders_light")
    }

    @Test
    fun renameProblemLight() {
        show { Rename(state(RenameForm()).copy(form = RenameForm("Trip {datum}_{number}"))) }
        capture("rename_problem_light")
    }

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun renameSmallLargeFont() {
        show(fontScale = LARGE_FONT) { Rename(state(RenameForm("Trip {number}"))) }
        capture("rename_small_large_font")
    }

    @Test
    fun optionsLight() {
        val form = RenameForm("{date} {number}", letterCase = LetterCase.WORDS)
        show { Rename(state(form).copy(folders = 3)) }
        composeRule.onNodeWithTag(Tags.OPTIONS).performClick()
        capture("rename_options_light")
    }

    @Test
    fun dateDialogLight() {
        show { Rename(state(RenameForm())) }
        composeRule.onNodeWithTag(Tags.word(0)).performClick()
        composeRule.waitForIdle()
        captureScreen("rename_date_dialog_light")
    }

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun numberDialogSmallLargeFont() {
        show(fontScale = LARGE_FONT) { Rename(state(RenameForm("{number:010+10}"))) }
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasTestTag(Tags.word(0)))
        composeRule.onNodeWithTag(Tags.word(0)).performClick()
        composeRule.waitForIdle()
        captureScreen("rename_number_dialog_small_large_font")
    }

    @Test
    fun filesChangedLight() {
        show { Rename(state(RenameForm("{folder}_{number}")).copy(filesChanged = true)) }
        capture("rename_files_changed_light")
    }

    @Test
    fun stoppedDialogDark() {
        val cause = StopCause.AtFile("/sd/DCIM/Camera/IMG_0042.jpg", RenameFailure.NO_STORAGE)
        show(dark = true) { RenameRunDialog(RenameRun.Stopped(false, cause), RunActions({}, {}, {}, {})) }
        captureScreen("rename_stopped_dark")
    }

    /** Its file is gone, so there is nothing to continue. */
    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun stoppedForGoodSmallLargeFont() {
        val cause = StopCause.AtFile("/sd/DCIM/Camera/IMG_0042.jpg", RenameFailure.MISSING)
        show(fontScale = LARGE_FONT) { RenameRunDialog(RenameRun.Stopped(false, cause), RunActions({}, {}, {}, {})) }
        captureScreen("rename_stopped_for_good_small_large_font")
    }

    @Test
    fun notUndoneLight() {
        val cause = StopCause.AtFile("/sd/DCIM/Camera/Trip 1.jpg", RenameFailure.NO_STORAGE)
        show { RenameRunDialog(RenameRun.NotUndone(cause), RunActions({}, {}, {}, {})) }
        captureScreen("rename_not_undone_light")
    }

    private companion object {
        const val LARGE_FONT = 1.5f
    }
}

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
import org.rafee_m.photo.core.batch.metadata.Findings
import org.rafee_m.photo.core.batch.metadata.Look
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.batch.metadata.NotCleanable
import org.rafee_m.photo.core.batch.metadata.NotTaggable
import org.rafee_m.photo.core.batch.metadata.TagLook
import org.rafee_m.photo.core.data.CleanFailure
import org.rafee_m.photo.core.data.RenameFailure
import org.rafee_m.photo.core.data.RenameRecord
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.batch.RenameRun
import org.rafee_m.photo.feature.batch.RenameRunDialog
import org.rafee_m.photo.feature.batch.RunActions
import org.rafee_m.photo.feature.batch.StopCause
import org.rafee_m.photo.feature.batch.clean.CleanActions
import org.rafee_m.photo.feature.batch.clean.CleanForm
import org.rafee_m.photo.feature.batch.clean.CleanRun
import org.rafee_m.photo.feature.batch.clean.CleanRunActions
import org.rafee_m.photo.feature.batch.clean.CleanRunDialog
import org.rafee_m.photo.feature.batch.clean.CleanScreen
import org.rafee_m.photo.feature.batch.clean.CleanState
import org.rafee_m.photo.feature.batch.clean.CopyNames
import org.rafee_m.photo.feature.batch.clean.CopyPlan
import org.rafee_m.photo.feature.batch.clean.SaveAs
import org.rafee_m.photo.feature.batch.clean.WhatGoes
import org.rafee_m.photo.feature.batch.rename.Preview
import org.rafee_m.photo.feature.batch.rename.RenameActions
import org.rafee_m.photo.feature.batch.rename.RenameForm
import org.rafee_m.photo.feature.batch.rename.RenameScreen
import org.rafee_m.photo.feature.batch.rename.RenameState
import org.rafee_m.photo.feature.batch.tags.PickedPhotos
import org.rafee_m.photo.feature.batch.tags.TagForm
import org.rafee_m.photo.feature.batch.tags.TagRun
import org.rafee_m.photo.feature.batch.tags.TagRunActions
import org.rafee_m.photo.feature.batch.tags.TagRunDialog
import org.rafee_m.photo.feature.batch.tags.TagState
import org.rafee_m.photo.feature.batch.tags.TagsActions
import org.rafee_m.photo.feature.batch.tags.TagsScreen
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

    private fun state(
        form: RenameForm,
        files: List<RenameFile> = this.files,
        leftOut: Set<String> = emptySet(),
    ): RenameState {
        val names = mapOf("/sd/DCIM/Camera" to files.map { it.name } + "IMG_0041.xmp")
        val preview = (NamePattern.parse(form.pattern) as? PatternResult.Valid)?.let { valid ->
            val plan = RenameBatch(files, names, ::time).plan(form.toRule(valid.pattern), leftOut)
            Preview(form, 1, plan.items, plan.renamed, leftOut)
        }
        val folders = files.distinctBy { it.folder }.size
        return RenameState(form, version = 1, files.size, folders, preview, leftOut = leftOut)
    }

    @Composable
    private fun Rename(state: RenameState, recent: List<String> = listOf("{name}")) =
        RenameScreen(state, recent, RenameActions({}, {}, {}, ::sample, onToggle = {}))

    @Test
    fun toolsLight() {
        show { BatchToolsScreen(record(done = 214), false, BatchToolsActions({}, {}, {}, {}, {}, {}, {})) }
        capture("batch_tools_light")
    }

    @Test
    fun toolsHalfDoneDark() {
        show(dark = true) { BatchToolsScreen(record(done = 90), true, BatchToolsActions({}, {}, {}, {}, {}, {}, {})) }
        capture("batch_tools_half_done_dark")
    }

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun toolsHalfDoneSmallLargeFont() {
        show(fontScale = LARGE_FONT) {
            BatchToolsScreen(record(done = 90), false, BatchToolsActions({}, {}, {}, {}, {}, {}, {}))
        }
        capture("batch_tools_half_done_small_large_font")
    }

    @Test
    fun leaveAsItIsDark() {
        show(dark = true) { BatchToolsScreen(record(done = 90), false, BatchToolsActions({}, {}, {}, {}, {}, {}, {})) }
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

    /** A photo and its raw file, left out with one tap. */
    @Test
    fun renameLeftOutLight() {
        val leftOut = files.filter { "IMG_0042" in it.name }.map { it.path }.toSet()
        show { Rename(state(RenameForm("Trip {number}"), leftOut = leftOut)) }
        composeRule.onNodeWithTag(Tags.LIST).performScrollToNode(hasText("PXL_20250223_141507.mp4"))
        capture("rename_left_out_light")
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

    private val photos = listOf(
        RenameFile("/storage/emulated/0/DCIM/Camera/PXL_20250220_141503.jpg", 1, 0),
        RenameFile("/storage/emulated/0/DCIM/Camera/PXL_20250221_091233.jpg", 1, 0),
        RenameFile("/storage/emulated/0/DCIM/Camera/Scan.png", 1, 0),
        RenameFile("/storage/emulated/0/DCIM/Camera/VID_0007.mp4", 1, 0),
    )

    private fun cleanState(form: CleanForm.() -> CleanForm = { this }): CleanState {
        val all = Look(Findings(MetadataKind.entries.toSet() - MetadataKind.PEOPLE, hiddenVideo = true))
        val some = Look(Findings(setOf(MetadataKind.DATE, MetadataKind.CAMERA)))
        val looks = listOf(all, some, Look(Findings()), Look(Findings(), NotCleanable.NOT_SUPPORTED))
        val state = CleanState(
            form = CleanForm(folder = "/storage/emulated/0/Pictures/Cleaned").form(),
            nameForm = RenameForm("Photo_{number}"),
            photos = photos,
            version = 1,
            looks = photos.map { it.path }.zip(looks).toMap(),
        )
        val wanted = state.namesFor ?: return state
        val rule = wanted.names.toRule((NamePattern.parse(wanted.names.pattern) as PatternResult.Valid).pattern)
        val batch = RenameBatch.forCopies(state.chosen, emptyMap(), ::time) { wanted.folder }
        return state.copy(plan = CopyPlan(wanted, batch.plan(rule).items))
    }

    @Composable
    private fun Clean(state: CleanState) =
        CleanScreen(state, emptyList(), CleanActions({}, {}, {}, {}, {}, {}, ::sample))

    @Test
    fun cleanFirstLight() {
        show { Clean(cleanState()) }
        capture("clean_first_light")
    }

    @Test
    fun cleanCopiesDark() {
        show(dark = true) { Clean(cleanState({ copy(saveAs = SaveAs.COPIES) })) }
        composeRule.onNodeWithTag(Tags.CLEAN_LIST).performScrollToNode(hasText("VID_0007.mp4"))
        capture("clean_copies_dark")
    }

    @Test
    fun cleanCopiesNamesLight() {
        show { Clean(cleanState({ copy(saveAs = SaveAs.COPIES, names = CopyNames.NEW) })) }
        composeRule.onNodeWithTag(Tags.CLEAN_LIST).performScrollToNode(hasTestTag(Tags.CLEAN_KEEP_DATE))
        capture("clean_copies_names_light")
        composeRule.onNodeWithTag(Tags.CLEAN_NAMES).performClick()
        capture("clean_names_page_light")
    }

    @Test
    fun cleanChooseLight() {
        show { Clean(cleanState({ copy(what = WhatGoes.CHOOSE, saveAs = SaveAs.REPLACE) })) }
        capture("clean_choose_light")
    }

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun cleanSmallLargeFont() {
        show(fontScale = LARGE_FONT) { Clean(cleanState({ copy(saveAs = SaveAs.COPIES) })) }
        capture("clean_small_large_font")
        composeRule.onNodeWithTag(Tags.CLEAN_LIST).performScrollToNode(hasTestTag(Tags.CLEAN_KEEP_DATE))
        capture("clean_save_small_large_font")
    }

    @Test
    fun cleanAskDark() {
        show(dark = true) { Clean(cleanState({ copy(saveAs = SaveAs.REPLACE) })) }
        composeRule.onNodeWithTag(Tags.CLEAN_BUTTON).performClick()
        composeRule.waitForIdle()
        captureScreen("clean_ask_dark")
    }

    @Test
    fun cleanResultLight() {
        val failed = listOf("IMG_0041.jpg" to CleanFailure.CHANGED, "IMG_0077.heic" to CleanFailure.DAMAGED)
        val run = CleanRun.Finished(done = 36, asCopies = true, failed = failed, rest = failed.map { it.first }.toSet())
        show { CleanRunDialog(run, CleanRunActions({}, {}, {})) }
        captureScreen("clean_result_light")
    }

    /** Tags in each of their four states, photos that gain, lose and stay, and a video. */
    private fun tagState(
        form: TagForm = TagForm(add = listOf("Trip", "Beach"), remove = listOf("Mum")),
        vararg tags: List<String> = arrayOf(
            listOf("Family", "Mum", "Beach"),
            listOf("Family", "Garden"),
            listOf("Family"),
        ),
    ): TagState {
        val looks = tags.map { TagLook(it) } + TagLook(emptyList(), NotTaggable.NOT_SUPPORTED)
        return TagState(form, PickedPhotos(photos, photos.map { it.path }.zip(looks).toMap()))
    }

    @Composable
    private fun TagsPage(
        state: TagState,
        recent: List<String> = listOf("Oslo", "Work", "Birthday", "Recipes"),
        open: Int = 0,
    ) = TagsScreen(state, recent, TagsActions({}, {}, {}, {}, {}, {}, {}, {}), open = open)

    /** The rest is gone on with: what was done before can be undone from here. */
    @Test
    fun tagsGoingOnDark() {
        show(dark = true) { TagsPage(tagState(), open = 36) }
        capture("tags_going_on_dark")
    }

    @Test
    fun tagsLight() {
        show { TagsPage(tagState()) }
        capture("tags_light")
    }

    @Test
    fun tagsPhotosDark() {
        show(dark = true) { TagsPage(tagState()) }
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(hasText("VID_0007.mp4"))
        capture("tags_photos_dark")
    }

    /** The first look: nothing chosen, no tags anywhere, none used before. */
    @Test
    fun tagsFirstLight() {
        val none = tagState(TagForm(), emptyList(), emptyList(), emptyList())
        show { TagsPage(none, recent = emptyList()) }
        capture("tags_first_light")
    }

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun tagsSmallLargeFont() {
        val birthday = listOf("Grandmother’s eightieth birthday in Trondheim")
        val long = tagState(TagForm(add = listOf("Trip")), birthday, emptyList(), listOf("Family"))
        show(fontScale = LARGE_FONT) { TagsPage(long) }
        capture("tags_small_large_font")
        composeRule.onNodeWithTag(Tags.TAGS_LIST).performScrollToNode(hasText("VID_0007.mp4"))
        capture("tags_photos_small_large_font")
    }

    @Test
    @Config(qualifiers = "w320dp-h533dp-xhdpi")
    fun tagsResultSmallLargeFont() {
        val failed = listOf("IMG_0041.jpg" to CleanFailure.CHANGED, "IMG_0077.jpg" to CleanFailure.NO_ROOM)
        val run = TagRun.Finished(36, failed, failed.map { it.first }.toSet(), canUndo = true, emptySet())
        show(fontScale = LARGE_FONT) { TagRunDialog(run, TagRunActions({}, {}, {}, {})) }
        captureScreen("tags_result_small_large_font")
    }

    @Test
    fun tagsUndoneLight() {
        val run = TagRun.Undone(35, listOf("IMG_0041.jpg" to CleanFailure.CHANGED), rest = 1, emptySet())
        show { TagRunDialog(run, TagRunActions({}, {}, {}, {})) }
        captureScreen("tags_undone_light")
    }

    private companion object {
        const val LARGE_FONT = 1.5f
    }
}

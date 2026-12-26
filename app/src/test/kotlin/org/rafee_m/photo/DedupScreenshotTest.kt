package org.rafee_m.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FolderProblem
import org.rafee_m.photo.core.data.ScanProgress
import org.rafee_m.photo.core.data.ScanStep
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.feature.dedup.DedupConfig
import org.rafee_m.photo.feature.dedup.locations.LocationStep
import org.rafee_m.photo.feature.dedup.locations.LocationStepActions
import org.rafee_m.photo.feature.dedup.locations.LocationStepState
import org.rafee_m.photo.feature.dedup.locations.SearchLocationsScreen
import org.rafee_m.photo.feature.dedup.results.Compare
import org.rafee_m.photo.feature.dedup.results.DeletePlan
import org.rafee_m.photo.feature.dedup.results.DeleteState
import org.rafee_m.photo.feature.dedup.results.MarkState
import org.rafee_m.photo.feature.dedup.results.NotDeleted
import org.rafee_m.photo.feature.dedup.results.NotDeletedReason
import org.rafee_m.photo.feature.dedup.results.ResultsActions
import org.rafee_m.photo.feature.dedup.results.ResultsScreen
import org.rafee_m.photo.feature.dedup.results.ResultsState
import org.rafee_m.photo.feature.dedup.results.SetDetail
import org.rafee_m.photo.feature.dedup.results.SetDetailActions
import org.rafee_m.photo.feature.dedup.sessions.DedupSessionsScreen
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsScreen
import org.rafee_m.photo.feature.dedup.settings.DedupSettingsTestTags
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Golden images of the Find Duplicates screens. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class DedupScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsLight() {
        composeRule.setContent {
            PhotoTheme(darkTheme = false, dynamicColor = false) {
                DedupSettingsScreen(
                    config = DedupConfig(),
                    savedCount = 18_300,
                    searchLocations = emptyList(),
                    onOpenSearchLocations = {},
                    onBack = {},
                    onChange = {},
                    onClearSaved = {},
                    onReset = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/dedup_settings_light.png")
    }

    /** A 360 dp phone, at the Results group: each sort choice's label fits beside the selected mark. */
    @Test
    @Config(qualifiers = "w360dp-h740dp-xxhdpi")
    fun settingsResultsSmall() {
        composeRule.setContent {
            PhotoTheme(darkTheme = false, dynamicColor = false) {
                DedupSettingsScreen(
                    config = DedupConfig(),
                    savedCount = 18_300,
                    searchLocations = emptyList(),
                    onOpenSearchLocations = {},
                    onBack = {},
                    onChange = {},
                    onClearSaved = {},
                    onReset = {},
                )
            }
        }
        composeRule.onNodeWithTag(DedupSettingsTestTags.MARK_SUGGESTIONS).performScrollTo()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/dedup_settings_results_small.png")
    }

    @Test
    fun searchLocationsLight() = capture("dedup_search_locations_light") {
        SearchLocationsScreen(
            locations = listOf("/storage/emulated/0/DCIM/Camera", "/storage/emulated/0/Pictures/Screenshots"),
            problems = emptyMap(),
            onBack = {},
            onAdd = {},
            onRemove = {},
            onReorder = {},
        )
    }

    private val missing = mapOf(
        "/storage/emulated/0/WhatsApp/Media/WhatsApp Images" to FolderProblem.NOT_FOUND,
        "/storage/1A2B-3C4D/DCIM" to FolderProblem.NO_STORAGE,
    )

    /** Folders that cannot be searched now say so, and stay until the user removes them. */
    @Test
    fun searchLocationsMissingDark() = capture("dedup_search_locations_missing_dark", dark = true) {
        SearchLocationsScreen(
            locations = listOf("/storage/emulated/0/DCIM/Camera") + missing.keys,
            problems = missing,
            onBack = {},
            onAdd = {},
            onRemove = {},
            onReorder = {},
        )
    }

    private val stepActions = LocationStepActions({}, {}, {}, {}, {}, {}, {})

    /** Two stored locations, one ticked, a folder added here (not saved yet: Save shows). */
    private val step = LocationStepState()
        .withStored(listOf("/storage/emulated/0/DCIM/Camera", "/storage/emulated/0/WhatsApp/Media/WhatsApp Images"))
        .toggle("/storage/emulated/0/DCIM/Camera")
        .add(listOf("/storage/emulated/0/Download"))

    @Test
    fun locationStepLight() = capture("dedup_location_step_light") {
        LocationStep(step, picked = listOf("/storage/emulated/0/Pictures"), starting = false, actions = stepActions)
    }

    /** 320 dp wide with 1.5× text: the list's bar puts Select all under its title. */
    @Test
    @Config(qualifiers = "w320dp-h700dp-xhdpi")
    fun locationStepSmallLargeFont() = capture("dedup_location_step_small_large_font") {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, LARGE_FONT)) {
            LocationStep(step, picked = emptyList(), starting = false, actions = stepActions)
        }
    }

    /** Folders that cannot be searched now: they say why and cannot be ticked. */
    @Test
    fun locationStepMissingLight() = capture("dedup_location_step_missing_light") { MissingStep() }

    @Test
    @Config(qualifiers = "w320dp-h700dp-xhdpi")
    fun locationStepNotSavedSmall() = capture("dedup_location_step_not_saved_small") {
        LocationStep(step, picked = emptyList(), starting = false, actions = stepActions, notSaved = true)
    }

    @Test
    @Config(qualifiers = "w320dp-h700dp-xhdpi")
    fun locationStepMissingSmallLargeFont() = capture("dedup_location_step_missing_small_large_font") {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, LARGE_FONT)) {
            MissingStep()
        }
    }

    @Composable
    private fun MissingStep() {
        val state = LocationStepState().withStored(listOf("/storage/emulated/0/DCIM/Camera") + missing.keys)
            .tickAll(ticked = true)
            .withProblems(missing)
        LocationStep(state, picked = emptyList(), starting = false, actions = stepActions)
    }

    private val noActions = ResultsActions({}, {}, {}, {}, {}, {}, {}, {}, {})

    private fun capture(name: String, dark: Boolean = false, content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent { PhotoTheme(darkTheme = dark, dynamicColor = false) { content() } }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun resultsLight() = capture("dedup_results_light") {
        ResultsScreen("Camera +1", ResultsState.Ready(DedupSamples.results()), noActions)
    }

    @Test
    fun resultsDark() = capture("dedup_results_dark", dark = true) {
        ResultsScreen("Camera +1", ResultsState.Ready(DedupSamples.results()), noActions)
    }

    @Test
    fun scanningLight() = capture("dedup_scanning_light") {
        ResultsScreen(
            "Camera +1",
            ResultsState.Scanning(ScanProgress(ScanStep.FINGERPRINTS, 1204, 4812, 3600)),
            noActions
        )
    }

    @Test
    fun sessionsLight() = capture("dedup_sessions_light") {
        DedupSessionsScreen(
            sessions = listOf(
                DedupSamples.session(1, "Camera +1", scanned = true, sets = 46, bytes = 182_000_000),
                DedupSamples.session(2, "Pictures", scanned = false),
            ),
            onBack = {},
            onNewScan = {},
            onOpenSession = {},
            onOpenSettings = {},
            onRename = { _, _ -> },
            onDelete = {},
        )
    }

    /** A similar set with each state (kept, suggested "Delete?", marked), at paths as on a phone. */
    private val mixed = DedupSamples.similar.copy(
        members = listOf(
            DedupSamples.member("/storage/emulated/0/DCIM/Camera/IMG_2.jpg", MarkState.KEEP, keeper = true),
            DedupSamples.member(
                "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent/IMG-2.jpg",
                MarkState.SUGGESTED,
                size = 400_000,
                taken = null,
            ),
            DedupSamples.member(
                "/storage/emulated/0/Download/IMG-2.jpg",
                MarkState.DELETE,
                size = 200_000,
                taken = null
            ),
        ),
    )

    private val noDetailActions = SetDetailActions({}, {}, {}, { _, _ -> }, {}, {}, { _, _ -> })

    @Test
    fun detailLight() = capture("dedup_detail_light") { SetDetail(mixed, 0, 9, noDetailActions) }

    @Test
    fun detailDark() = capture("dedup_detail_dark", dark = true) { SetDetail(mixed, 0, 9, noDetailActions) }

    @Test
    fun compareLight() = capture("dedup_compare_light") {
        Compare(mixed.members[0], mixed.members[1], {}, {}, {}, {})
    }

    private fun resultsWith(delete: DeleteState) = @androidx.compose.runtime.Composable {
        ResultsScreen("Camera +1", ResultsState.Ready(DedupSamples.results()), noActions, delete = delete)
    }

    @Test
    fun deleteConfirmLight() = capture(
        "dedup_delete_confirm_light",
        content = resultsWith(
            DeleteState.Confirm(
                DeletePlan(setOf("a", "b", "c"), mapOf(SetKind.EXACT to 2, SetKind.SIMILAR to 1), 6_400_000),
            ),
        ),
    )

    @Test
    fun deleteWaitingLight() = capture("dedup_delete_waiting_light", content = resultsWith(DeleteState.Waiting(3, 4)))

    @Test
    fun deleteResultDark() = capture(
        "dedup_delete_result_dark",
        dark = true,
        content = resultsWith(
            DeleteState.Finished(
                deleted = 2,
                freedBytes = 3_400_000,
                notDeleted = listOf(
                    NotDeleted("/sd/Download/IMG_1.jpg", NotDeletedReason.CHANGED),
                    NotDeleted("/sd/WhatsApp/IMG-2.jpg", NotDeletedReason.REFUSED),
                ),
                stopped = false,
            ),
        ),
    )
}

private const val LARGE_FONT = 1.5f

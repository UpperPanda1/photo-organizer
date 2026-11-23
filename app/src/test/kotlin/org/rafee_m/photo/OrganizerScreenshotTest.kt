package org.rafee_m.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionInfo
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.folders.FolderBrowserState
import org.rafee_m.photo.feature.organizer.folders.FolderPicker
import org.rafee_m.photo.feature.organizer.folders.FolderPickerActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionState
import org.rafee_m.photo.feature.organizer.picker.PickerStep
import org.rafee_m.photo.feature.organizer.review.ApplyFailure
import org.rafee_m.photo.feature.organizer.review.ApplyState
import org.rafee_m.photo.feature.organizer.review.ReviewScreen
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewSection
import org.rafee_m.photo.feature.organizer.review.ReviewState
import org.rafee_m.photo.feature.organizer.sessions.SessionsScreen
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Golden images of the organizer screens. Re-record with `./gradlew :app:recordRoborazziDebug`. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class OrganizerScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(name: String, darkTheme: Boolean, content: @Composable () -> Unit) {
        composeRule.setContent { PhotoTheme(darkTheme = darkTheme, dynamicColor = false, content = content) }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun sessions(list: List<SessionInfo>) = @Composable {
        SessionsScreen(list, onBack = {}, onNewSession = {}, onOpenSession = {}, onRename = { _, _ -> }, onDelete = {})
    }

    private fun picker(state: NewSessionState, hasAccess: Boolean = true) = @Composable {
        NewSessionScreen(state, hasAccess, NoActions)
    }

    @Test
    fun sessionsLight() = capture("organizer_sessions_light", darkTheme = false, sessions(SampleSessions))

    @Test
    fun sessionsEmptyDark() = capture("organizer_sessions_empty_dark", darkTheme = true, sessions(emptyList()))

    @Test
    fun pickerLight() = capture("organizer_picker_light", darkTheme = false, picker(SamplePicker))

    /** The second step: folders to sort into, two ticked, universal ones starred; Start / Start w/o universal. */
    @Test
    fun pickerFoldersLight() = capture("organizer_picker_folders_light", darkTheme = false, picker(SampleFolderStep))

    /** The folder picker: two folders ticked in different places, one of them a new folder. */
    @Test
    fun folderPickerLight() = capture("organizer_folder_picker_light", darkTheme = false) {
        FolderPicker(
            state = FolderBrowserState(
                roots = listOf(StorageRoot("/sd", "", removable = false)),
                folder = "/sd/Pictures",
                subfolders = listOf("/sd/Pictures/Cats", "/sd/Pictures/Family", "/sd/Pictures/Trips 2025"),
                selected = listOf("/sd/Pictures/Cats", "/sd/Pictures/Trips 2025", "/sd/DCIM/Sorted"),
            ),
            actions = FolderPickerActions({}, {}, {}, {}, {}, {}, {}),
        )
    }

    @Test
    fun pickerAccessDark() = capture("organizer_picker_access_dark", darkTheme = true, picker(NewSessionState(), false))

    @Test
    fun applyResultLight() = capture("organizer_apply_result_light", darkTheme = false) {
        val failed = SessionItem(9, "/sd/DCIM/IMG_0009.jpg", "IMG_0009.jpg", 1, 0, 0, MediaType.PHOTO, Decision.DELETE)
        val keep = ReviewSection(Decision.KEEP, emptyList(), 0)
        ReviewScreen(
            screen = ReviewScreenState.Ready(ReviewState("Camera", listOf(keep), emptyList(), 1, 0, 1)),
            onBack = {},
            onChange = { _, _, _ -> },
            apply = ApplyState.Finished(
                applied = 27,
                failures = listOf(ApplyFailure(failed, FailureReason.NOT_ALLOWED)),
                stopped = false,
            ),
        )
    }

    private companion object {
        val NoActions = NewSessionActions({}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {})

        val SampleFolderStep = NewSessionState(
            step = PickerStep.FOLDERS,
            knownFolders = listOf(
                TargetFolder(1, "/sd/Pictures/Cats", "Cats", 0),
                TargetFolder(2, "/sd/Pictures/Family", "Family", 1, universal = true),
                TargetFolder(3, "/sd/Pictures/Trips 2025", "Trips 2025", 2),
                TargetFolder(4, "/sd/Documents", "Documents", 3, universal = true),
            ),
            chosenFolders = listOf(1, 3),
        )

        fun session(id: Long, name: String, sources: List<String>, total: Int, undecided: Int) =
            SessionInfo(id, SessionSetup(name, sources), 0, 0, 0, total, undecided)

        val SampleSessions = listOf(
            session(1, "Camera", listOf("/sd/DCIM/Camera"), total = 1596, undecided = 1568),
            session(
                2,
                "Screenshots +1",
                listOf("/sd/Pictures/Screenshots", "/sd/Download"),
                total = 240,
                undecided = 12,
            ),
            session(3, "Trip 2025", listOf("/sd/Pictures/Trip 2025"), total = 85, undecided = 0),
        )

        private fun entry(name: String, type: MediaType? = null, size: Long = 0) =
            FolderEntry("/sd/DCIM/$name", name, type, size)

        val SamplePicker = NewSessionState(
            roots = listOf(StorageRoot("/sd", "", removable = false)),
            root = StorageRoot("/sd", "", removable = false),
            folder = "/sd/DCIM",
            entries = listOf(
                entry("Camera"),
                entry("Screenshots"),
                entry("WhatsApp"),
                entry("IMG_0041.jpg", MediaType.PHOTO, 2_030_000),
                entry("VID_0007.mp4", MediaType.VIDEO, 48_200_000),
            ),
            selected = listOf(entry("Camera"), entry("IMG_0041.jpg", MediaType.PHOTO, 2_030_000)),
        )
    }
}

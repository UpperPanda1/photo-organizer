package org.rafee_m.photo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.allowHardware
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.data.FailureReason
import org.rafee_m.photo.core.data.FolderEntry
import org.rafee_m.photo.core.data.StorageRoot
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.media.addMediaThumbnails
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionInfo
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.SessionSetup
import org.rafee_m.photo.feature.organizer.folders.FolderBrowserState
import org.rafee_m.photo.feature.organizer.folders.FolderPicker
import org.rafee_m.photo.feature.organizer.folders.FolderPickerActions
import org.rafee_m.photo.feature.organizer.picker.FolderSort
import org.rafee_m.photo.feature.organizer.picker.FolderStepActions
import org.rafee_m.photo.feature.organizer.picker.FolderStepState
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionState
import org.rafee_m.photo.feature.organizer.picker.PickerFailure
import org.rafee_m.photo.feature.organizer.picker.PickerStep
import org.rafee_m.photo.feature.organizer.picker.StepFolder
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

    @get:Rule
    val temp = TemporaryFolder()

    private fun capture(name: String, darkTheme: Boolean, content: @Composable () -> Unit) {
        composeRule.setContent { PhotoTheme(darkTheme = darkTheme, dynamicColor = false, content = content) }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun sessions(list: List<SessionInfo>) = @Composable {
        SessionsScreen(
            list,
            onBack = {},
            onNewSession = {},
            onOpenSession = {},
            onOpenSettings = {},
            onRename = { _, _ -> },
            onDelete = {},
        )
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

    /** The second step: universal and selected folders, some ticked, an unsaved universal change (Save); Start. */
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

    /** 320 dp wide with 1.5× text: each row's controls move under its name; the sort shortens its label. */
    /**
     * Thumbnails on: two real photos show their preview; a file that cannot be decoded keeps its icon; folders keep
     * theirs. Decoded on the calling thread so the images are complete before the capture.
     */
    @OptIn(DelicateCoilApi::class)
    @Test
    fun pickerThumbnailsLight() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(context)
                .coroutineContext(Dispatchers.Unconfined)
                .allowHardware(false)
                .memoryCache(null)
                .components { addMediaThumbnails() }
                .build(),
        )
        try {
            fun photo(name: String, from: Int, to: Int) = temp.newFile(name).apply {
                val bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
                val paint = Paint().apply {
                    shader = LinearGradient(0f, 0f, 400f, 300f, from, to, Shader.TileMode.CLAMP)
                }
                Canvas(bitmap).drawRect(0f, 0f, 400f, 300f, paint)
                outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            }
            val beach = photo("IMG_0041.jpg", 0xFF2E7D6B.toInt(), 0xFFF2C14E.toInt())
            val dusk = photo("IMG_0042.jpg", 0xFF3949AB.toInt(), 0xFFE57373.toInt())
            val broken = temp.newFile("VID_0007.mp4").apply { writeText("not a video") }
            val state = SamplePicker.copy(
                entries = SamplePicker.entries.filter { it.isFolder } + listOf(
                    FolderEntry(beach.path, beach.name, MediaType.PHOTO, 2_030_000),
                    FolderEntry(dusk.path, dusk.name, MediaType.PHOTO, 1_870_000),
                    FolderEntry(broken.path, broken.name, MediaType.VIDEO, 48_200_000),
                ),
                selected = emptyList(),
            )
            capture("organizer_picker_thumbnails_light", darkTheme = false) {
                NewSessionScreen(state, hasAccess = true, NoActions, showThumbnails = true)
            }
        } finally {
            SingletonImageLoader.reset()
        }
    }

    /** 320 dp wide with 1.5× text, a long folder name, the folder ticked: the name keeps room in the top bar. */
    @Test
    @Config(qualifiers = "w320dp-h700dp-xhdpi")
    fun pickerSmallLargeFont() = capture("organizer_picker_small_large_font", darkTheme = false) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, LARGE_FONT)) {
            val folder = "/sd/DCIM/Holiday in the mountains"
            picker(
                SamplePicker.copy(
                    folder = folder,
                    selected = listOf(FolderEntry(folder, "Holiday in the mountains", type = null)),
                ),
            )()
        }
    }

    /** 320 dp at normal text size: the Selected bar shows its sort menu and Select all. */
    @Test
    @Config(qualifiers = "w320dp-h700dp-xhdpi")
    fun pickerFoldersSmall() = capture("organizer_picker_folders_small", darkTheme = false, picker(SampleFolderStep))

    @Test
    @Config(qualifiers = "w320dp-h700dp-xhdpi")
    fun pickerFoldersSmallLargeFont() = capture("organizer_picker_folders_small_large_font", darkTheme = false) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, LARGE_FONT)) {
            picker(SampleFolderStep)()
        }
    }

    /** A full phone: said above the button that can be tapped again. */
    @Test
    @Config(qualifiers = "w320dp-h700dp-xhdpi")
    fun pickerNotSavedSmall() = capture(
        "organizer_picker_not_saved_small",
        darkTheme = false,
        picker(SampleFolderStep.copy(failure = PickerFailure.NOT_SAVED)),
    )

    @Test
    fun pickerAccessDark() = capture("organizer_picker_access_dark", darkTheme = true, picker(NewSessionState(), false))

    @Test
    fun applyResultLight() = capture("organizer_apply_result_light", darkTheme = false) { ApplyResult() }

    /** A full phone: some of what was done could not be written down. */
    @Test
    fun applyNotSavedDark() = capture("organizer_apply_not_saved_dark", darkTheme = true) { ApplyResult(true) }

    @Composable
    private fun ApplyResult(notSaved: Boolean = false) {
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
                notSaved = notSaved,
            ),
        )
    }

    private companion object {
        const val LARGE_FONT = 1.5f

        val NoActions = NewSessionActions(
            {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {},
            FolderStepActions({}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }),
            {},
        )

        val SampleFolderStep = NewSessionState(
            step = PickerStep.FOLDERS,
            folderStep = FolderStepState(
                universal = listOf(
                    StepFolder("/storage/emulated/0/Pictures/Family", ticked = true),
                    StepFolder("/storage/emulated/0/Documents"),
                ),
                selected = listOf(
                    StepFolder("/storage/emulated/0/Pictures/Cats", ticked = true),
                    StepFolder("/storage/emulated/0/Pictures/Trips 2025", ticked = true),
                    StepFolder("/storage/emulated/0/DCIM/Sorted"),
                ),
                sort = FolderSort.NAME_ASC,
                storedUniversal = listOf("/storage/emulated/0/Documents"),
            ),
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

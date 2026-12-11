package org.rafee_m.photo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.allowHardware
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.Dispatchers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.media.addMediaThumbnails
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.TrayStyle
import org.rafee_m.photo.feature.organizer.folders.DropTargets
import org.rafee_m.photo.feature.organizer.review.ReviewItem
import org.rafee_m.photo.feature.organizer.review.ReviewScreen
import org.rafee_m.photo.feature.organizer.review.ReviewScreenState
import org.rafee_m.photo.feature.organizer.review.ReviewSection
import org.rafee_m.photo.feature.organizer.review.ReviewSelection
import org.rafee_m.photo.feature.organizer.review.ReviewState
import org.rafee_m.photo.feature.organizer.swipe.CardActions
import org.rafee_m.photo.feature.organizer.swipe.FolderMenuUi
import org.rafee_m.photo.feature.organizer.swipe.FullScreenViewer
import org.rafee_m.photo.feature.organizer.swipe.StripItem
import org.rafee_m.photo.feature.organizer.swipe.StripUi
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.TrayUi
import org.rafee_m.photo.feature.organizer.swipe.VideoEngine
import org.rafee_m.photo.feature.organizer.swipe.VideoState
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Golden images of the swipe screen, with a real image file decoded by the app's image loader. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SwipeScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val temp = TemporaryFolder()

    /**
     * A deterministic image loader for golden images. The app's loader decodes on a background thread, which the
     * test does not wait for: an image could be captured not loaded yet, half-decoded at another size, or stretched
     * from an earlier frame. Here everything runs on the calling thread (`Dispatchers.Unconfined`), so the image
     * is complete before the capture. No memory cache and no hardware bitmaps keep each test independent.
     */
    @OptIn(DelicateCoilApi::class) // replacing the process-wide loader is exactly what a test needs here
    @Before
    fun freshImageLoader() {
        SingletonImageLoader.reset()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(context)
                .coroutineContext(Dispatchers.Unconfined)
                .allowHardware(false)
                .memoryCache(null)
                .components { addMediaThumbnails() }
                .build(),
        )
    }

    /** A landscape test picture: a diagonal two-colour gradient. */
    private fun picture(): File {
        val bitmap = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 1200f, 800f, 0xFF2E7D6B.toInt(), 0xFFF2C14E.toInt(), Shader.TileMode.CLAMP)
        }
        Canvas(bitmap).drawRect(0f, 0f, 1200f, 800f, paint)
        return temp.newFile("IMG_20250220_101500.jpg").apply {
            outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        }
    }

    private fun capture(
        name: String,
        darkTheme: Boolean,
        screen: SwipeScreenState,
        trayStyle: TrayStyle? = null,
        config: SwiperConfig = SwiperConfig(),
        holdOnFolder: Long? = null,
        holdDragged: Offset? = null,
        longPressFolder: Long? = null,
        reorderToward: Pair<Long, Long>? = null,
        video: VideoState? = null,
        menuFolders: List<TargetFolder>? = null,
        longPressCardAt: Offset? = null,
    ) {
        val withChrome = trayStyle != null
        composeRule.setContent {
            PhotoTheme(darkTheme = darkTheme, dynamicColor = false) {
                SwipeScreen(
                    screen = screen,
                    config = config,
                    deck = rememberDeckState(),
                    onOutcome = {},
                    onClose = {},
                    onOpenReview = {},
                    tray = trayStyle?.let {
                        TrayUi(SampleFolders, it, expanded = true, DropTargets(), {}, {}, {}, {})
                    },
                    strip = if (withChrome) StripUi(expanded = true, onToggleExpanded = {}, onJump = {}) else null,
                    onSort = if (withChrome) ({}) else null,
                    onOpenSettings = if (withChrome) ({}) else null,
                    card = if (withChrome) CardActions(onOpenElsewhere = {}, onFullScreen = {}) else null,
                    video = video,
                    folderMenu = menuFolders?.let { FolderMenuUi(it, onFolder = {}, onAdd = {}) },
                )
            }
        }
        composeRule.waitForIdle()
        if (holdOnFolder != null) carryTo(holdOnFolder)
        if (holdDragged != null) holdDragged(holdDragged)
        if (reorderToward != null) holdReordering(reorderToward.first, reorderToward.second)
        if (longPressFolder != null) {
            composeRule.onNodeWithTag(OrganizerTestTags.folderTile(longPressFolder)).performTouchInput { longClick() }
            composeRule.waitForIdle()
        }
        if (longPressCardAt != null) {
            composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput {
                longClick(Offset(width * longPressCardAt.x, height * longPressCardAt.y))
            }
            composeRule.waitForIdle()
            // The folder list is a menu, in a window of its own: the whole screen, not only the root, is captured.
            captureScreenRoboImage("src/test/screenshots/$name.png")
        } else {
            composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
        }
    }

    /** Drags the photo onto the folder tile [id] and keeps holding it: the carried preview over the tray. */
    private fun carryTo(id: Long) {
        val card = composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD)
        val target = composeRule.onNodeWithTag(OrganizerTestTags.folderTile(id)).fetchSemanticsNode().boundsInRoot
            .center - card.fetchSemanticsNode().boundsInRoot.topLeft
        card.performTouchInput {
            val start = Offset(width * 0.6f, height * 0.5f)
            down(start)
            for (step in 1..DRAG_STEPS) moveTo(start + (target - start) * (step / DRAG_STEPS.toFloat()))
        }
        composeRule.waitForIdle()
    }

    /** Drags the photo by [fraction] of the card's size and keeps holding it: the drag hint is showing. */
    private fun holdDragged(fraction: Offset) {
        composeRule.onNodeWithTag(OrganizerTestTags.SWIPE_CARD).performTouchInput {
            val start = center
            val end = start + Offset(width * fraction.x, height * fraction.y)
            down(start)
            for (step in 1..DRAG_STEPS) moveTo(start + (end - start) * (step / DRAG_STEPS.toFloat()))
        }
        composeRule.waitForIdle()
    }

    /** Long-presses folder [from] and drags it most of the way to folder [to], still held: a reorder in progress. */
    private fun holdReordering(from: Long, to: Long) {
        val target = composeRule.onNodeWithTag(OrganizerTestTags.folderTile(to))
            .fetchSemanticsNode().boundsInRoot.center
        val tile = composeRule.onNodeWithTag(OrganizerTestTags.folderTile(from))
        val topLeft = tile.fetchSemanticsNode().boundsInRoot.topLeft
        tile.performTouchInput {
            down(center)
            moveBy(Offset.Zero, delayMillis = viewConfiguration.longPressTimeoutMillis + LONG_PRESS_MARGIN_MILLIS)
            val end = (target - topLeft) * REORDER_SHARE + center * (1 - REORDER_SHARE)
            for (step in 1..DRAG_STEPS) moveTo(center + (end - center) * (step / DRAG_STEPS.toFloat()))
        }
        composeRule.waitForIdle()
    }

    private fun state(current: SessionItem?, undecided: Int = 1568) = SwipeScreenState.Ready(
        SwipeState(
            name = "Camera",
            current = current,
            upcoming = emptyList(),
            total = 1596,
            undecided = undecided,
            kept = 25,
            deleted = 3,
            moved = 0,
            canUndo = true,
        ),
    )

    /** A video paused at 0:12 of 1:30 (no real decoder in tests): play button, seek bar, time, mute, full screen. */
    private fun pausedVideo(id: Long, path: String) = VideoState { PausedEngine() }.apply { play(id, path) }

    private class PausedEngine : VideoEngine {
        override fun load(path: String, startMs: Long, listener: VideoEngine.Listener) = listener.onReady(90_000)

        override fun play() = Unit

        override fun pause() = Unit

        override fun seekTo(ms: Long, exact: Boolean) = Unit

        override fun setMuted(muted: Boolean) = Unit

        override fun setScrubbing(on: Boolean) = Unit

        override fun positionMs() = 12_000L

        override fun stop() = Unit

        override fun release() = Unit

        @Composable
        override fun Output(modifier: Modifier, keepScreenOn: Boolean) = Unit
    }

    @Test
    fun videoControlsDark() {
        val file = picture()
        val item = SessionItem(1, file.path, file.name, 2_030_000, 1_740_046_500_000, 0, MediaType.VIDEO)
        capture("organizer_video_controls_dark", darkTheme = true, state(item), video = pausedVideo(1, file.path))
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun videoControlsSmallScreen() {
        val file = picture()
        val item = SessionItem(1, file.path, file.name, 2_030_000, 1_740_046_500_000, 0, MediaType.VIDEO)
        capture(
            "organizer_video_controls_small",
            darkTheme = false,
            state(item),
            trayStyle = TrayStyle.CHIPS,
            video = pausedVideo(1, file.path),
        )
    }

    @Test
    fun swipeLight() {
        val file = picture()
        val item = SessionItem(1, file.path, file.name, 2_030_000, 1_740_046_500_000, 0, MediaType.PHOTO)
        capture("organizer_swipe_light", darkTheme = false, state(item))
    }

    /** Dragged right: the heart fades in at the card's left edge, the side the drag uncovers. */
    /** A file the phone cannot show (missing here): the card says so; it can still be decided. */
    @Test
    fun noPreviewLight() = capture(
        "organizer_no_preview_light",
        darkTheme = false,
        state(SessionItem(1, "/sd/missing.heic", "IMG_0001.heic", 3_100_000, 1_740_046_500_000, 0, MediaType.PHOTO)),
    )

    @Test
    fun keepHintLight() =
        capture("organizer_hint_keep_light", darkTheme = false, state(sampleItem()), holdDragged = Offset(0.25f, 0f))

    /** Dragged up: the skip icon at the bottom, above the name and size. */
    @Test
    fun skipHintLight() =
        capture("organizer_hint_skip_light", darkTheme = false, state(sampleItem()), holdDragged = Offset(0f, -0.2f))

    /** A kept photo reopened from the strip, at rest: its heart shows faded where a right drag would grow it. */
    @Test
    fun reopenedKeptLight() = capture(
        "organizer_reopened_keep_light",
        darkTheme = false,
        state(sampleItem().copy(decision = Decision.KEEP)),
    )

    @Test
    fun trayChipsLight() =
        capture("organizer_tray_chips_light", darkTheme = false, stateWithStrip(), TrayStyle.CHIPS)

    /**
     * The card long-pressed near its top left: the folder list beside the finger, six rows and the rest scrolling;
     * the two "Screenshots" folders show their parent folders.
     */
    @Test
    fun cardFolderMenuLight() = capture(
        "organizer_card_folder_menu_light",
        darkTheme = false,
        stateWithStrip(),
        TrayStyle.CHIPS,
        menuFolders = SampleFolders + listOf(
            TargetFolder(20, "/sd/DCIM/Screenshots", "Screenshots", 2),
            TargetFolder(21, "/sd/Pictures/Wallpapers", "Wallpapers", 3),
        ),
        longPressCardAt = Offset(0.3f, 0.2f),
    )

    /** A reopened photo set to move into "Trips 2025": its row has a check. Pressed low: the list opens upwards. */
    @Test
    fun cardFolderMenuReopenedDark() = capture(
        "organizer_card_folder_menu_reopened_dark",
        darkTheme = true,
        state(sampleItem().copy(decision = Decision.MOVE, targetFolderId = 2)),
        menuFolders = SampleFolders.take(4),
        longPressCardAt = Offset(0.6f, 0.85f),
    )

    /** "Family" long-pressed: highlighted, with its close button. */
    @Test
    fun trayFolderLongPressedLight() = capture(
        "organizer_tray_remove_light",
        darkTheme = false,
        stateWithStrip(),
        TrayStyle.CHIPS,
        longPressFolder = 1,
    )

    /** "Cats" long-pressed and dragged towards "Trips 2025", still held: it follows the finger, the others close up. */
    @Test
    fun trayReorderLight() = capture(
        "organizer_tray_reorder_light",
        darkTheme = false,
        stateWithStrip(),
        TrayStyle.CHIPS,
        reorderToward = 0L to 2L,
    )

    @Test
    fun trayChipsBottomLight() = capture(
        "organizer_tray_chips_bottom_light",
        darkTheme = false,
        stateWithStrip(),
        TrayStyle.CHIPS,
        SwiperConfig(trayPosition = TrayPosition.BOTTOM),
    )

    @Test
    fun carriedToTheTrayLight() = capture(
        "organizer_carry_top_light",
        darkTheme = false,
        stateWithStrip(),
        TrayStyle.CHIPS,
        holdOnFolder = 1,
    )

    @Test
    fun carriedToTheTrayBelowLight() = capture(
        "organizer_carry_bottom_light",
        darkTheme = false,
        stateWithStrip(),
        TrayStyle.CHIPS,
        SwiperConfig(trayPosition = TrayPosition.BOTTOM),
        holdOnFolder = 1,
    )

    @Test
    fun trayGridDark() = capture("organizer_tray_grid_dark", darkTheme = true, state(sampleItem()), TrayStyle.GRID)

    private fun sampleItem(): SessionItem {
        val file = picture()
        return SessionItem(1, file.path, file.name, 2_030_000, 1_740_046_500_000, 0, MediaType.PHOTO)
    }

    /** The tray screenshots also show the preview strip: two decided items, the current one, three to come. */
    private fun stateWithStrip(): SwipeScreenState {
        val current = sampleItem()
        val decisions = listOf(Decision.KEEP, Decision.DELETE, Decision.UNDECIDED, Decision.UNDECIDED, Decision.MOVE)
        val strip = decisions.mapIndexed { i, decision ->
            val folder = if (decision == Decision.MOVE) 1L else null
            val item = current.copy(id = i + 10L, decision = decision, targetFolderId = folder)
            StripItem(i, item, isCurrent = false)
        }.toMutableList().apply { add(2, StripItem(99, current, isCurrent = true)) }
        val ready = state(current)
        return SwipeScreenState.Ready(ready.state.copy(strip = strip))
    }

    private companion object {
        const val LONG_PRESS_MARGIN_MILLIS = 100L
        const val REORDER_SHARE = 0.8f
        const val DRAG_STEPS = 20
        val SampleFolders = listOf("Cats", "Family", "Trips 2025", "Documents", "Screenshots", "Recipes", "Work")
            // "Family" is universal: a star instead of the colour dot.
            .mapIndexed { i, name ->
                TargetFolder(i.toLong(), "/sd/Pictures/$name", name, i, universal = name == "Family")
            }
    }

    @Test
    fun reviewLight() = review("organizer_review_light")

    /** Selecting: two of the deletes and one move selected, the contextual bar, a box per group. */
    @Test
    fun reviewSelectingLight() = review("organizer_review_selecting_light", selected = setOf(0L, 1L, 3L))

    private fun review(name: String, selected: Set<Long> = emptySet()) {
        val file = picture()
        fun entry(i: Int, decision: Decision, folder: Long? = null) = ReviewItem(
            i,
            SessionItem(i.toLong(), file.path, "IMG_$i.jpg", 2_000_000, 0, 0, MediaType.PHOTO, decision, folder),
        )
        val cats = SampleFolders[0]
        val sections = listOf(
            ReviewSection(Decision.DELETE, (0..2).map { entry(it, Decision.DELETE) }, 6_000_000),
            ReviewSection(Decision.MOVE, (3..7).map { entry(it, Decision.MOVE, cats.id) }, 10_000_000, cats),
            ReviewSection(Decision.KEEP, (8..30).map { entry(it, Decision.KEEP) }, 46_000_000),
        )
        val state = ReviewState(
            name = "Camera",
            sections = sections,
            folders = SampleFolders,
            deleteCount = 3,
            moveCount = 5,
            freedBytes = 6_000_000,
        )
        composeRule.setContent {
            PhotoTheme(darkTheme = false, dynamicColor = false) {
                ReviewScreen(
                    ReviewScreenState.Ready(state),
                    onBack = {},
                    onChange = { _, _, _ -> },
                    selection = ReviewSelection(selected, {}, { _, _ -> }, {}, { _, _ -> }),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun fullScreenViewerDark() {
        val item = sampleItem()
        composeRule.setContent {
            PhotoTheme(darkTheme = true, dynamicColor = false) { FullScreenViewer(item, onClose = {}) }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/organizer_full_screen_dark.png")
    }

    @Test
    fun finishedDark() {
        // Every photo decided: the strip stays (to reopen any of them) and undo stays on; the tray is not shown.
        val decisions = listOf(Decision.KEEP, Decision.DELETE, Decision.KEEP, Decision.MOVE, Decision.KEEP)
        val sample = sampleItem()
        val strip = decisions.mapIndexed { i, decision ->
            val item = sample.copy(id = i + 10L, decision = decision, targetFolderId = if (i == 3) 1L else null)
            StripItem(i, item, isCurrent = false)
        }
        val finished = state(current = null, undecided = 0).state.copy(strip = strip, canSkip = false)
        capture("organizer_swipe_finished_dark", darkTheme = true, SwipeScreenState.Ready(finished), TrayStyle.CHIPS)
    }
}

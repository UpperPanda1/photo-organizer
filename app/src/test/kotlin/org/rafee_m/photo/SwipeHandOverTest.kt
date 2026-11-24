package org.rafee_m.photo

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.swipe.SwipeOutcome
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeState
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/**
 * The hand-over between two cards, with the main thread run the way a phone runs it.
 *
 * The Compose test rule cannot show this: it runs effects (`LaunchedEffect`) before the next layout, so a frame
 * drawn between "the next card became the top card" and "the deck was reset for it" never exists there. On a
 * phone that frame does exist: recomposition, layout and drawing happen in one Choreographer frame message, and
 * effects started by that recomposition run in a later message. Here the real activity runs on Robolectric's
 * paused main looper, which is stepped one message at a time, and the screen is checked after every message.
 */
@RunWith(AndroidJUnit4::class)
class SwipeHandOverTest {
    private fun item(id: Long) = SessionItem(id, "/sd/$id.jpg", "$id.jpg", 1_000, 0, 0, MediaType.PHOTO)

    private fun state(current: Long) = SwipeState(
        name = "Camera",
        current = item(current),
        upcoming = listOf(item(current + 1)),
        total = 10,
        undecided = 10 - current.toInt(),
        kept = 0,
        deleted = 0,
        moved = 0,
        canUndo = false,
    )

    @Test
    fun theNextPhotoIsOnScreenAfterEveryMessageOfTheHandOver() {
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            lateinit var root: View
            scenario.onActivity { activity ->
                activity.setContent {
                    // Stands in for the view model: a decision makes the card underneath the current one.
                    var current by remember { mutableLongStateOf(1L) }
                    PhotoTheme(dynamicColor = false) {
                        SwipeScreen(
                            screen = SwipeScreenState.Ready(state(current)),
                            config = SwiperConfig(),
                            deck = rememberDeckState(),
                            onOutcome = { if (it == SwipeOutcome.KEEP) current++ },
                            onClose = {},
                            onOpenReview = {},
                        )
                    }
                }
                root = activity.window.decorView
            }
            val looper = shadowOf(Looper.getMainLooper())
            looper.idleFor(SETTLE)
            val compose = root.composeRoot()
            val cardWidth = compose.photo("1.jpg").boundsInRoot.width
            assertTrue("card not laid out", cardWidth > 0f)

            compose.click(OrganizerTestTags.KEEP_BUTTON)
            var handedOver = false
            repeat(MAX_MESSAGES) { message ->
                looper.runOneTask() // the next message, whatever it is: a frame, an effect, a posted callback
                val next = compose.photo("2.jpg")
                val width = next.boundsInRoot.width
                // Underneath it is drawn at 94 %; clearly less means part of it is off screen.
                assertTrue(
                    "after message $message: next photo only $width of $cardWidth px on screen",
                    width >= cardWidth * MIN_VISIBLE,
                )
                if (compose.photoOrNull("3.jpg") != null) handedOver = true
            }
            assertTrue("the hand-over never happened", handedOver)
        }
    }

    /**
     * The last photo flies off (its offset stays at the fly-off position, the deck is not shown while finished);
     * undo brings the same photo back. It must be drawn at rest from its first frame, not at the old fly-off offset
     * until the deck's reset effect runs.
     */
    @Test
    fun undoAfterTheLastPhotoShowsItAtRestFromItsFirstFrame() {
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            lateinit var root: View
            scenario.onActivity { activity ->
                activity.setContent {
                    var finished by remember { mutableStateOf(false) }
                    val last = state(9).copy(upcoming = emptyList(), canUndo = true)
                    PhotoTheme(dynamicColor = false) {
                        SwipeScreen(
                            screen = SwipeScreenState.Ready(if (finished) last.copy(current = null) else last),
                            config = SwiperConfig(),
                            deck = rememberDeckState(),
                            onOutcome = {
                                when (it) {
                                    SwipeOutcome.KEEP -> finished = true
                                    SwipeOutcome.UNDO -> finished = false
                                    else -> Unit
                                }
                            },
                            onClose = {},
                            onOpenReview = {},
                        )
                    }
                }
                root = activity.window.decorView
            }
            val looper = shadowOf(Looper.getMainLooper())
            looper.idleFor(SETTLE)
            val compose = root.composeRoot()
            val atRest = compose.photo("9.jpg").boundsInRoot
            compose.click(OrganizerTestTags.KEEP_BUTTON)
            looper.idleFor(SETTLE)
            assertTrue("the session did not finish", compose.photoOrNull("9.jpg") == null)

            compose.click(OrganizerTestTags.UNDO_BUTTON)
            var shown = false
            repeat(MAX_MESSAGES) { message ->
                looper.runOneTask()
                val photo = compose.photoOrNull("9.jpg") ?: return@repeat
                shown = true
                assertEquals("after message $message: photo not at rest", atRest.left, photo.boundsInRoot.left, 1f)
            }
            assertTrue("undo never brought the photo back", shown)
        }
    }

    private fun View.composeRoot(): ViewRootForTest = findComposeRoot() ?: error("no Compose view")

    private fun View.findComposeRoot(): ViewRootForTest? = when (this) {
        is ViewRootForTest -> this
        is ViewGroup -> (0 until childCount).firstNotNullOfOrNull { getChildAt(it).findComposeRoot() }
        else -> null
    }

    private fun ViewRootForTest.photoOrNull(name: String): SemanticsNode? =
        semanticsOwner.unmergedRootSemanticsNode.all().firstOrNull {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(name) == true
        }

    private fun ViewRootForTest.click(tag: String) {
        val node = semanticsOwner.unmergedRootSemanticsNode.all()
            .single { it.config.getOrNull(SemanticsProperties.TestTag) == tag }
        node.config[SemanticsActions.OnClick].action?.invoke()
    }

    private fun SemanticsNode.all(): Sequence<SemanticsNode> =
        sequenceOf(this) + children.asSequence().flatMap { it.all() }

    private fun ViewRootForTest.photo(name: String) = photoOrNull(name) ?: error("$name not shown")

    private companion object {
        val SETTLE: Duration = Duration.ofSeconds(1)
        const val MAX_MESSAGES = 200
        const val MIN_VISIBLE = 0.9f
    }
}

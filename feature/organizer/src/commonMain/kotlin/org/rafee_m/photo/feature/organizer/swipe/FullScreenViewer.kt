package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Precision
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.imageModel
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.viewer_close

/**
 * The photo is decoded at this multiple of the screen: sharp up to this zoom (beyond it, up to [MAX_ZOOM], it is
 * enlarged), and far smaller than the full photo. 3× would cost about 56 MB for a portrait photo on a phone.
 */
private const val DECODE_FACTOR = 2
private const val DOUBLE_TAP_MILLIS = 250

/**
 * One photo (or a video's frame) on black, fitted to the screen: pinch or double tap to zoom (up to [MAX_ZOOM]),
 * drag to move a zoomed photo; Back or the close button leaves. The zoom lives on the graphics layer only (no
 * recomposition while fingers move, nothing running while idle, `project.md` §5.6 rule 7). The photo is decoded once
 * at [DECODE_FACTOR] times the screen and kept out of the memory cache, so it never pushes out the deck's preloaded
 * cards and is freed when the viewer closes.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FullScreenViewer(item: SessionItem, onClose: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onClose)
    var zoom by remember(item.id) { mutableStateOf(Zoom()) }
    var intrinsic by remember(item.id) { mutableStateOf(Size.Unspecified) }
    val scope = rememberCoroutineScope()
    val animation = remember { Animatable(0f) }
    var animating by remember { mutableStateOf<Job?>(null) }
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black).testTag(OrganizerTestTags.FULL_SCREEN_VIEWER)) {
        val screen = with(LocalDensity.current) { Size(maxWidth.toPx(), maxHeight.toPx()) }
        val centre = Offset(screen.width / 2, screen.height / 2)
        val context = LocalPlatformContext.current
        val request = remember(item.path, screen) {
            ImageRequest.Builder(context)
                .data(imageModel(item.path))
                .size((screen.width * DECODE_FACTOR).toInt(), (screen.height * DECODE_FACTOR).toInt())
                .precision(Precision.INEXACT)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = item.name,
            contentScale = ContentScale.Fit,
            onSuccess = { intrinsic = it.painter.intrinsicSize },
            // Gestures before the layer: positions in the screen's untransformed space, as Zoom expects.
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(item.id, screen) {
                    detectTapGestures(
                        onDoubleTap = { point ->
                            val from = zoom
                            val to = from.doubleTapped(point - centre, screen, fittedSize(intrinsic, screen))
                            animating?.cancel()
                            animating = scope.launch {
                                animation.snapTo(0f)
                                animation.animateTo(1f, tween(DOUBLE_TAP_MILLIS)) { zoom = lerp(from, to, value) }
                            }
                        },
                    )
                }
                .pointerInput(item.id, screen) {
                    detectTransformGestures { centroid, pan, factor, _ ->
                        animating?.cancel()
                        zoom = zoom.transformed(centroid - centre, pan, factor, screen, fittedSize(intrinsic, screen))
                    }
                }
                .graphicsLayer {
                    scaleX = zoom.scale
                    scaleY = zoom.scale
                    translationX = zoom.offset.x
                    translationY = zoom.offset.y
                },
        )
        if (item.type == MediaType.VIDEO) {
            // Playback is not built: the frame and the video badge, as on the card.
            Icon(
                Icons.Rounded.PlayCircle,
                contentDescription = null,
                tint = OnPhoto,
                modifier = Modifier.align(Alignment.Center).size(72.dp),
            )
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp)
                .testTag(OrganizerTestTags.FULL_SCREEN_CLOSE),
        ) {
            Icon(Icons.Rounded.Close, stringResource(Res.string.viewer_close), tint = OnPhoto)
        }
    }
}

/** Which photo the swipe screen shows full screen ([item], null: none), and opening and closing it. */
internal class FullScreen(val item: SessionItem?, val open: (SessionItem) -> Unit, val close: () -> Unit)

/**
 * The swipe screen's full-screen photo, kept by id across rotation; only ever the photo on top of the deck. Restored
 * with another photo on top (or none), it is forgotten rather than opened later.
 */
@Composable
internal fun rememberFullScreen(screen: SwipeScreenState): FullScreen {
    var id by rememberSaveable { mutableStateOf<Long?>(null) }
    val ready = (screen as? SwipeScreenState.Ready)?.state
    val item = ready?.current?.takeIf { it.id == id }
    if (id != null && ready != null && item == null) SideEffect { id = null }
    return FullScreen(item, open = { id = it.id }, close = { id = null })
}

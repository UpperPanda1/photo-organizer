package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.Decision
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.folders.DropTargets
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.card_move_to_folder
import kotlin.math.abs

private const val MAX_ROTATION_DEGREES = 12f
private const val UNDER_CARD_SCALE = 0.94f
private const val FLY_OFF_FACTOR = 1.5f
private const val FLY_OFF_MILLIS = 180
private const val HINT_MIN_SCALE = 0.6f

/** Distance of the drag hints from the card's edges. */
private val HintInset = 24.dp

/** Height of the name and size lines at the bottom of the card (see [Details]). */
private val DetailsTextHeight = 56.dp

/** The carried preview: its size (fraction of the card), opacity, and gap to the finger on each axis. */
private const val CARRIED_SCALE = 0.3f
private const val CARRIED_ALPHA = 0.75f
private val CarryGap = 24.dp

/** Time to blend between the full card and the carried preview. */
private const val CARRY_MILLIS = 150

/** How much smaller a preview dropped onto a folder gets while it fades out. */
private const val DROP_SHRINK = 0.5f

/**
 * Text and icons drawn over the photo itself, on a dark scrim. Deliberately not a theme role: it must stay light
 * in both light and dark theme (`inverseOnSurface` turns dark in dark theme and disappears).
 */
internal val OnPhoto = Color.White

/**
 * Position of the top card. Lives outside composition: a drag only changes the graphics layer (no
 * recomposition per frame), and the buttons can play the same fly-off as a swipe.
 *
 * The offset belongs to one card ([owner]); every other card draws at rest. When a card has flown off, the card
 * underneath becomes the top card in a frame of its own, and the reset for it (an effect) runs only after that
 * frame is drawn: without the owner it would be drawn once at the old card's fly-off position, uncovering the photo
 * after it (a one-frame flash after every swipe, see `SwipeHandOverTest`).
 */
@Stable
@Suppress("TooManyFunctions") // One read per value the top card owns, plus each motion.
class DeckState internal constructor(private val scope: CoroutineScope) {
    private val offset = Animatable(Offset.Zero, Offset.VectorConverter)

    /** The card [offset] belongs to; [NO_CARD] until the first card is up. */
    private var owner by mutableLongStateOf(NO_CARD)

    /** 0 = full card, 1 = small preview carried beside the finger (blends between the two). */
    private val carry = Animatable(0f)
    private var carrying = false

    /** 0..1 while a carried preview fades into the folder it was dropped on. */
    private val dropping = Animatable(0f)

    /** Where the finger holds the card, in the card's layout coordinates at rest (finger = grab + offset). */
    internal var grab = Offset.Zero

    /** Card size in pixels, set by the deck's layout. */
    internal var width = 1f
    internal var height = 1f

    /** Top-left of the card area in root coordinates, to place the finger relative to the folder tiles. */
    internal var origin = Offset.Zero

    /** Which way a card flies when it goes into a folder: towards the tray (-1 = up, +1 = down). */
    internal var towardTray = -1f

    /** The swipe distance (`SwiperConfig.swipeThreshold`), where the drag hints reach full strength. */
    internal var swipeThreshold = SwiperConfig().swipeThreshold

    /** `SwiperConfig.sameDistanceUpDown`: up and down measured against the card's width. */
    internal var sameDistanceUpDown = SwiperConfig().sameDistanceUpDown

    /** The length up and down that [swipeThreshold] is a share of (see [upDownSpan]). */
    internal val upDownSpan: Float get() = upDownSpan(width, height, sameDistanceUpDown)

    /** Called when the top card starts to move (drag, fly-off): a playing video pauses and shows its still frame. */
    internal var onMotion: () -> Unit = {}

    /** Called when a long press opens the folder list: one haptic tick, if vibration is on. */
    internal var onMenuOpened: () -> Unit = {}

    /** Where a long press opened the folder list on the [owner] card (card coordinates); null while it is closed. */
    private var menuAt by mutableStateOf<Offset?>(null)

    /** True while a card is flying off; input is ignored until the next card is up. */
    internal var busy = false
        private set

    /**
     * Runs [action] unless a card is flying off: its decision is made when it is gone, so anything that changes the
     * top card before that (undo, a jump from the strip) would act on the wrong photo and lose the decision.
     */
    internal fun whenSettled(action: () -> Unit) {
        if (!busy) action()
    }

    /** The offset of card [id]: the dragged or flying offset for its owner, at rest for any other card. */
    internal fun offsetOf(id: Long): Offset = if (id == owner) offset.value else Offset.Zero

    /** How far card [id] has turned into the carried preview (0 for any card but the owner). */
    internal fun carryOf(id: Long): Float = if (id == owner) carry.value else 0f

    /** How far card [id] has faded into a folder (0 for any card but the owner). */
    internal fun droppingOf(id: Long): Float = if (id == owner) dropping.value else 0f

    /** Where card [id]'s folder list is open (null: closed, and always for any card but the owner). */
    internal fun menuOf(id: Long): Offset? = if (id == owner) menuAt else null

    /** Opens the owner card's folder list at [at] (not while a card flies off), or closes it (null). */
    internal fun showMenu(at: Offset?) {
        if (at != null && busy) return
        menuAt = at
        if (at != null) onMenuOpened()
    }

    /** Turns the card into the carried preview, or back; animates only when the state changes. */
    internal fun carry(on: Boolean) {
        if (on == carrying) return
        carrying = on
        scope.launch { carry.animateTo(if (on) 1f else 0f, tween(CARRY_MILLIS)) }
    }

    /** The owner's current offset, where a drag continues from. */
    internal val current: Offset get() = offset.value

    /** Moves the card to [position] at once; called for every drag event. */
    internal fun moveTo(position: Offset) {
        scope.launch { offset.snapTo(position) }
    }

    /** Plays the motion for [outcome] (fly off, or settle back for undo/none), then reports it. */
    fun play(outcome: SwipeOutcome, onDone: (SwipeOutcome) -> Unit) {
        if (busy) return
        val target = when (outcome) {
            SwipeOutcome.KEEP -> Offset(width * FLY_OFF_FACTOR, offset.value.y)
            SwipeOutcome.DELETE -> Offset(-width * FLY_OFF_FACTOR, offset.value.y)
            SwipeOutcome.SKIP -> Offset(offset.value.x, -height * FLY_OFF_FACTOR)
            SwipeOutcome.UNDO, SwipeOutcome.NONE -> null
        }
        if (target != null) {
            busy = true
            onMotion()
        }
        showMenu(null)
        // A decision or a snap back shows the whole card again.
        carry(false)
        scope.launch {
            if (target == null) {
                offset.animateTo(Offset.Zero, spring())
            } else {
                offset.animateTo(target, tween(FLY_OFF_MILLIS))
            }
            if (outcome != SwipeOutcome.NONE) onDone(outcome)
        }
    }

    /** A carried preview fades into its folder; a whole card (tapped folder) flies towards the tray. Then reports. */
    fun playMove(onDone: () -> Unit) {
        if (busy) return
        busy = true
        onMotion()
        showMenu(null)
        scope.launch {
            if (carrying) {
                dropping.animateTo(1f, tween(FLY_OFF_MILLIS))
            } else {
                offset.animateTo(Offset(offset.value.x, towardTray * height * FLY_OFF_FACTOR), tween(FLY_OFF_MILLIS))
            }
            onDone()
        }
    }

    /** Gives the offset to the new top card [id], in the middle, and accepts input again. */
    internal suspend fun reset(id: Long) {
        offset.snapTo(Offset.Zero)
        carry.snapTo(0f)
        dropping.snapTo(0f)
        carrying = false
        menuAt = null
        owner = id
        busy = false
    }

    /**
     * No card is up (the session is finished). The last card's fly-off offset must not stay with it: undo brings that
     * same card back, and it would be drawn at the old offset until [reset] runs after its first frame.
     */
    internal suspend fun clear() = reset(NO_CARD)

    private companion object {
        const val NO_CARD = Long.MIN_VALUE
    }
}

@Composable
fun rememberDeckState(): DeckState {
    val scope = rememberCoroutineScope()
    return remember { DeckState(scope) }
}

/**
 * The card stack: the top card follows the finger; the next one waits underneath, already loaded. Both sit under
 * their item's key, so when the top card leaves, the card underneath keeps its loaded image as it moves up.
 */
@Composable
fun SwipeDeck(
    current: SessionItem,
    next: SessionItem?,
    deck: DeckState,
    config: SwiperConfig,
    onOutcome: (SwipeOutcome) -> Unit,
    modifier: Modifier = Modifier,
    canSkip: Boolean = true,
    targets: DropTargets? = null,
    onMove: (Long) -> Unit = {},
    card: CardActions? = null,
    video: VideoState? = null,
    folderMenu: FolderMenuUi? = null,
) {
    val haptics = LocalHapticFeedback.current
    val flingVelocityPx = with(LocalDensity.current) { config.flingVelocityDp.dp.toPx() }
    // Keyed on the whole item: skipping a reopened photo can leave the same photo on top, now undecided.
    LaunchedEffect(current) { deck.reset(current.id) }
    SideEffect {
        deck.towardTray = if (config.trayPosition == TrayPosition.BOTTOM) 1f else -1f
        deck.swipeThreshold = config.swipeThreshold
        deck.sameDistanceUpDown = config.sameDistanceUpDown
        deck.onMotion = { video?.hide() }
        deck.onMenuOpened = { if (config.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
    // A video plays only on its own card: a new top card (decision, undo, strip) stops it.
    if (video != null) LaunchedEffect(video, current.id) { video.keepOnly(current.id) }
    Box(
        modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp).onGloballyPositioned {
            deck.width = it.size.width.toFloat().coerceAtLeast(1f)
            deck.height = it.size.height.toFloat().coerceAtLeast(1f)
            deck.origin = it.positionInRoot()
        },
    ) {
        // Bottom to top, so the current card is drawn last (on top).
        listOfNotNull(next, current).forEach { item ->
            key(item.id) {
                val isTop = item.id == current.id
                val cardVideo = if (isTop) video else null
                MediaCard(
                    item = item,
                    details = if (isTop) config else null,
                    buttons = if (isTop) card else null,
                    video = cardVideo,
                    modifier = if (isTop) {
                        Modifier.testTag(OrganizerTestTags.SWIPE_CARD)
                            .topCard(
                                item.id,
                                deck,
                                config,
                                canSkip,
                                flingVelocityPx,
                                onOutcome,
                                targets,
                                onMove,
                                menuLabel = folderMenu?.let { stringResource(Res.string.card_move_to_folder) },
                            )
                    } else {
                        Modifier.graphicsLayer {
                            // Grows to full size as the top card is dragged away.
                            val progress = (abs(deck.offsetOf(current.id).x) / deck.width).coerceAtMost(1f)
                            val scale = UNDER_CARD_SCALE + (1 - UNDER_CARD_SCALE) * progress
                            scaleX = scale
                            scaleY = scale
                        }
                    },
                ) {
                    if (isTop) {
                        // The bottom hint also stays clear of a video's controls.
                        val aboveDetails = config.showsDetails || cardVideo != null && item.type == MediaType.VIDEO
                        DragHints(deck, item, config.swapDirections, aboveDetails)
                    }
                }
            }
        }
        CardFolderMenu(deck.menuOf(current.id), folderMenu, current, onClose = { deck.showMenu(null) })
    }
}

/**
 * The top card's gesture and motion. The gesture is read before the graphics layer, in the card's untransformed
 * layout space: reading it inside the moving, scaled layer would shrink and distort every drag distance.
 */
@Suppress("LongParameterList")
private fun Modifier.topCard(
    id: Long,
    deck: DeckState,
    config: SwiperConfig,
    canSkip: Boolean,
    flingVelocityPx: Float,
    onOutcome: (SwipeOutcome) -> Unit,
    targets: DropTargets?,
    onMove: (Long) -> Unit,
    /** With a label, a long press opens the folder list (and TalkBack offers it as an action); null: no list. */
    menuLabel: String?,
): Modifier = pointerInput(config, targets, canSkip) {
    val tracker = VelocityTracker()
    // The gesture keeps its own running position: reading the animated value back could lag behind the finger.
    // The card trails the finger by the touch slop; the finger itself is read from the pointer (exact, also for
    // which folder is under it).
    var position = Offset.Zero
    detectDragGestures(
        onDragStart = {
            // A drag after a long press carries on as a swipe (or a carry to the tray): the list gives way.
            deck.showMenu(null)
            deck.onMotion()
            tracker.resetTracking()
            position = deck.current
        },
        onDrag = { change, amount ->
            if (!deck.busy) {
                change.consume()
                tracker.addPointerInputChange(change)
                position += amount
                deck.grab = change.position - position
                deck.moveTo(position)
                if (targets != null) deck.follow(targets, deck.origin + change.position, position.y, config)
            }
        },
        onDragEnd = {
            val folder = targets?.hovered
            val overTray = targets?.overTray == true
            targets?.finger = null
            when {
                deck.busy -> Unit
                folder != null -> deck.playMove { onMove(folder) }
                // Released over the tray but not on a folder: never counts as keep or delete.
                overTray -> deck.play(SwipeOutcome.NONE) {}
                else -> {
                    val outcome = deck.outcomeOf(position, tracker.calculateVelocity(), config, flingVelocityPx)
                    // A skip that would change nothing would fly the card off with nothing to replace it.
                    deck.play(if (outcome == SwipeOutcome.SKIP && !canSkip) SwipeOutcome.NONE else outcome, onOutcome)
                }
            }
        },
        onDragCancel = {
            targets?.finger = null
            deck.play(SwipeOutcome.NONE) {}
        },
    )
}.then(if (menuLabel != null) Modifier.opensFolderMenu(deck, menuLabel) else Modifier).graphicsLayer {
    val offset = deck.offsetOf(id)
    val carried = deck.carryOf(id)
    // Carried: a small preview beside the finger, on the side away from the tray (see carriedTopLeft).
    val moved = if (carried == 0f) offset else lerp(offset, deck.carriedTranslation(offset, CarryGap.toPx()), carried)
    translationX = moved.x
    translationY = moved.y
    rotationZ = offset.x / deck.width * MAX_ROTATION_DEGREES * (1 - carried)
    val dropped = deck.droppingOf(id)
    val scale = lerp(1f, CARRIED_SCALE, carried) * (1 - DROP_SHRINK * dropped)
    scaleX = scale
    scaleY = scale
    alpha = lerp(1f, CARRIED_ALPHA, carried) * (1 - dropped)
}

/**
 * The translation that puts the card, scaled to [CARRIED_SCALE] around its centre, at [carriedTopLeft] for the
 * finger at [offset] (the finger moves with the drag), kept within the card area horizontally.
 */
private fun DeckState.carriedTranslation(offset: Offset, gap: Float): Offset {
    val small = Offset(width * CARRIED_SCALE, height * CARRIED_SCALE)
    val topLeft = carriedTopLeft(
        finger = origin + grab + offset,
        width = small.x,
        height = small.y,
        gap = gap,
        trayAtBottom = towardTray > 0,
        minX = origin.x,
        maxX = origin.x + width,
    )
    // Layer translation moves the layout centre; the scaled card stays centred on it.
    return topLeft + small / 2f - (origin + Offset(width, height) / 2f)
}

/**
 * Reports the [finger] to the folder tiles and turns the card into the carried preview, or back ([isCarried]);
 * only with a folder on screen to carry it to (none while the tray is collapsed).
 */
private fun DeckState.follow(targets: DropTargets, finger: Offset, dragY: Float, config: SwiperConfig) {
    targets.finger = finger
    carry(
        targets.hasTiles && isCarried(
            dragY = dragY,
            fingerY = finger.y,
            cardTop = origin.y,
            cardBottom = origin.y + height,
            threshold = config.carryThreshold,
            trayAtBottom = towardTray > 0,
            overTray = targets.overTray,
        ),
    )
}

/** What releasing the card at [position] with [velocity] means (see [swipeOutcome]). */
private fun DeckState.outcomeOf(
    position: Offset,
    velocity: Velocity,
    config: SwiperConfig,
    flingVelocityPx: Float,
) = swipeOutcome(
    dx = position.x,
    dy = position.y,
    vx = velocity.x,
    vy = velocity.y,
    width = width,
    height = upDownSpan(width, height, config.sameDistanceUpDown),
    threshold = config.swipeThreshold,
    flingVelocity = flingVelocityPx,
    swapDirections = config.swapDirections,
)

/**
 * Icons that fade in as the card is dragged, showing what letting go will do. Each sits on the side of the card the
 * drag uncovers (opposite to the motion): dragged right, the card's left side stays on screen, so the right-swipe
 * icon is at the left edge. A reopened (already decided) photo shows its decision's icon faded at rest, and a drag
 * that way continues from there ([hintAlpha]); a pending move has no swipe direction, so its icon sits in the middle
 * and only fades. Graphics-layer only.
 */
@Composable
private fun DragHints(deck: DeckState, item: SessionItem, swapDirections: Boolean, aboveDetails: Boolean) {
    val id = item.id
    val resting = restingHint(item.decision, swapDirections)
    fun restingFor(direction: HintDirection) = if (direction == resting) RESTING_HINT else 0f
    // Each icon keeps its own inset from the edges, so the side hints' height is a fraction of the card's own.
    Box(Modifier.fillMaxSize()) {
        val keepSide = if (swapDirections) HintDirection.LEFT else HintDirection.RIGHT
        val deleteSide = if (swapDirections) HintDirection.RIGHT else HintDirection.LEFT
        HintIcon(deck, id, keepSide, restingFor(keepSide), Icons.Rounded.Favorite, MaterialTheme.colorScheme.primary)
        HintIcon(deck, id, deleteSide, restingFor(deleteSide), Icons.Rounded.Delete, MaterialTheme.colorScheme.error)
        // The bottom hint stays clear of the name and size text when it is shown.
        HintIcon(
            deck,
            id,
            HintDirection.UP,
            0f,
            Icons.Rounded.SkipNext,
            MaterialTheme.colorScheme.secondary,
            Modifier.padding(bottom = if (aboveDetails) DetailsTextHeight else 0.dp),
        )
        HintIcon(deck, id, HintDirection.DOWN, 0f, Icons.AutoMirrored.Rounded.Undo, MaterialTheme.colorScheme.secondary)
        if (item.decision == Decision.MOVE) {
            HintIcon(
                deck,
                id,
                null,
                RESTING_HINT,
                Icons.AutoMirrored.Rounded.DriveFileMove,
                MaterialTheme.colorScheme.tertiary,
                Modifier.testTag(OrganizerTestTags.HINT_MOVED),
            )
        }
    }
}

/** One hint icon for [direction] (null: a pending move, in the middle), starting at [resting] strength. */
@Suppress("LongParameterList")
@Composable
private fun BoxScope.HintIcon(
    deck: DeckState,
    id: Long,
    direction: HintDirection?,
    resting: Float,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = color,
        modifier = modifier
            .align(direction?.alignment ?: Alignment.Center)
            .padding(HintInset)
            .size(88.dp)
            .then(if (direction != null) Modifier.testTag(direction.testTag) else Modifier)
            .graphicsLayer {
                val (x, y) = deck.offsetOf(id)
                val strength = hintAlpha(direction, x, y, deck.width, deck.upDownSpan, deck.swipeThreshold, resting)
                // Hidden while carried: the drop target, not a swipe, is what letting go means then.
                alpha = strength * (1 - deck.carryOf(id))
                scaleX = HINT_MIN_SCALE + (1 - HINT_MIN_SCALE) * strength
                scaleY = scaleX
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(44.dp),
            )
        }
    }
}

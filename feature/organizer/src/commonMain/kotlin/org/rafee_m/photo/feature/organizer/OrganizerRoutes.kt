package org.rafee_m.photo.feature.organizer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionViewModel
import org.rafee_m.photo.feature.organizer.sessions.SessionsScreen
import org.rafee_m.photo.feature.organizer.sessions.SessionsViewModel
import org.rafee_m.photo.feature.organizer.swipe.DeckState
import org.rafee_m.photo.feature.organizer.swipe.SwipeOutcome
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeViewModel
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState

// Entry points for :app's navigation: each creates its screen's state holder and connects it to the
// stateless screen. A state holder lives as long as its screen is on the back stack.

@Composable
fun SessionsRoute(
    deps: OrganizerDependencies,
    onBack: () -> Unit,
    onNewSession: () -> Unit,
    onOpenSession: (Long) -> Unit,
) {
    val viewModel = viewModel { SessionsViewModel(deps.store) }
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    SessionsScreen(
        sessions = sessions,
        onBack = onBack,
        onNewSession = onNewSession,
        onOpenSession = onOpenSession,
        onRename = viewModel::rename,
        onDelete = viewModel::delete,
    )
}

/** [hasAccess] and [onRequestAccess] come from the platform (all-files access on Android). */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewSessionRoute(
    deps: OrganizerDependencies,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    onClose: () -> Unit,
    onCreated: (Long) -> Unit,
) {
    val viewModel = viewModel { NewSessionViewModel(deps.library, deps.store) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(hasAccess) { if (hasAccess) viewModel.refresh() }
    // Back goes up one folder while browsing; at the top it leaves the screen as usual.
    BackHandler(enabled = state.folder != null) { viewModel.up() }
    NewSessionScreen(
        state = state,
        hasAccess = hasAccess,
        actions = NewSessionActions(
            onClose = onClose,
            onUp = { viewModel.up() },
            onRequestAccess = onRequestAccess,
            onOpenRoot = viewModel::openRoot,
            onOpen = viewModel::open,
            onOpenTrail = viewModel::openTrail,
            onToggle = viewModel::toggle,
            onToggleCurrentFolder = viewModel::toggleCurrentFolder,
            onMediaType = viewModel::setMediaType,
            onSort = viewModel::setSort,
            onStart = { viewModel.start(onCreated) },
        ),
    )
}

@Composable
fun SwipeRoute(
    deps: OrganizerDependencies,
    sessionId: Long,
    onClose: () -> Unit,
    onOpenReview: () -> Unit,
    config: SwiperConfig = SwiperConfig(),
) {
    val viewModel = viewModel { SwipeViewModel(deps.liveSessions, sessionId, config.preloadCount) }
    val screen by viewModel.state.collectAsStateWithLifecycle()
    val deck = rememberDeckState()
    val haptics = LocalHapticFeedback.current
    PreloadUpcoming(screen, deck)
    SwipeScreen(
        screen = screen,
        config = config,
        deck = deck,
        onOutcome = { outcome ->
            if (config.haptics && outcome != SwipeOutcome.NONE) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            when (outcome) {
                SwipeOutcome.KEEP -> viewModel.keep()
                SwipeOutcome.DELETE -> viewModel.delete()
                SwipeOutcome.SKIP -> viewModel.skip()
                SwipeOutcome.UNDO -> viewModel.undo()
                SwipeOutcome.NONE -> Unit
            }
        },
        onClose = onClose,
        onOpenReview = onOpenReview,
    )
}

/**
 * Decodes the cards after the one under the top card into the memory cache, at card size, so they appear at once.
 * The card directly under the top one loads itself (it is already on screen).
 */
@Composable
private fun PreloadUpcoming(screen: SwipeScreenState, deck: DeckState) {
    val context = LocalPlatformContext.current
    val ahead = (screen as? SwipeScreenState.Ready)?.state?.upcoming?.drop(1).orEmpty()
    LaunchedEffect(ahead.map { it.id }) {
        if (deck.width < 2f) return@LaunchedEffect // not measured yet; the next card change preloads
        val loader = SingletonImageLoader.get(context)
        ahead.forEach { item ->
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(imageModel(item.path))
                    .size(deck.width.toInt(), deck.height.toInt())
                    .build(),
            )
        }
    }
}

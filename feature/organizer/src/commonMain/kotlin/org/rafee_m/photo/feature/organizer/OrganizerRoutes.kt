package org.rafee_m.photo.feature.organizer

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.coroutines.flow.drop
import org.rafee_m.photo.core.media.imageModel
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.folders.DropTargets
import org.rafee_m.photo.feature.organizer.folders.FolderBrowser
import org.rafee_m.photo.feature.organizer.folders.FolderPicker
import org.rafee_m.photo.feature.organizer.folders.FolderPickerActions
import org.rafee_m.photo.feature.organizer.folders.FolderPickerMode
import org.rafee_m.photo.feature.organizer.folders.RemoveFolderDialog
import org.rafee_m.photo.feature.organizer.picker.FolderStepActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionActions
import org.rafee_m.photo.feature.organizer.picker.NewSessionScreen
import org.rafee_m.photo.feature.organizer.picker.NewSessionViewModel
import org.rafee_m.photo.feature.organizer.picker.PickerStep
import org.rafee_m.photo.feature.organizer.review.ReviewScreen
import org.rafee_m.photo.feature.organizer.review.ReviewSelection
import org.rafee_m.photo.feature.organizer.review.ReviewViewModel
import org.rafee_m.photo.feature.organizer.sessions.SessionsScreen
import org.rafee_m.photo.feature.organizer.sessions.SessionsViewModel
import org.rafee_m.photo.feature.organizer.settings.SwiperSettingsScreen
import org.rafee_m.photo.feature.organizer.settings.SwiperSettingsViewModel
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersScreen
import org.rafee_m.photo.feature.organizer.settings.UniversalFoldersViewModel
import org.rafee_m.photo.feature.organizer.swipe.CardActions
import org.rafee_m.photo.feature.organizer.swipe.DeckState
import org.rafee_m.photo.feature.organizer.swipe.FolderMenuUi
import org.rafee_m.photo.feature.organizer.swipe.FullScreenViewer
import org.rafee_m.photo.feature.organizer.swipe.StripUi
import org.rafee_m.photo.feature.organizer.swipe.SwipeOutcome
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreen
import org.rafee_m.photo.feature.organizer.swipe.SwipeScreenState
import org.rafee_m.photo.feature.organizer.swipe.SwipeViewModel
import org.rafee_m.photo.feature.organizer.swipe.TrayUi
import org.rafee_m.photo.feature.organizer.swipe.rememberDeckState
import org.rafee_m.photo.feature.organizer.swipe.rememberFullScreen
import org.rafee_m.photo.feature.organizer.swipe.rememberTrayStyle
import org.rafee_m.photo.feature.organizer.swipe.rememberVideoState

// Entry points for :app's navigation: each creates its screen's state holder and connects it to the
// stateless screen. A state holder lives as long as its screen is on the back stack.

@Composable
fun SessionsRoute(
    deps: OrganizerDependencies,
    onBack: () -> Unit,
    onNewSession: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel = viewModel { SessionsViewModel(deps.store) }
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    SessionsScreen(
        sessions = sessions,
        onBack = onBack,
        onNewSession = onNewSession,
        onOpenSession = onOpenSession,
        onOpenSettings = onOpenSettings,
        onRename = viewModel::rename,
        onDelete = viewModel::delete,
    )
}

/**
 * [hasAccess] and [onRequestAccess] come from the platform (all-files access on Android). [config] is read when the
 * screen opens (universal folders' place, the starting order, thumbnails in the list).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewSessionRoute(
    deps: OrganizerDependencies,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    onClose: () -> Unit,
    onCreated: (Long) -> Unit,
    config: SwiperConfig = SwiperConfig(),
) {
    val viewModel = viewModel {
        NewSessionViewModel(deps.library, deps.store, deps.folders, config.universalPlacement, config.defaultSort)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val adding = viewModel.folderBrowser.state.collectAsStateWithLifecycle().value.open
    LaunchedEffect(hasAccess) { if (hasAccess) viewModel.refresh() }
    // Back leaves the folder step, or goes up one folder while browsing; at the top it leaves the screen as usual.
    BackHandler(enabled = state.folder != null || state.step == PickerStep.FOLDERS) { viewModel.up() }
    Box {
        NewSessionScreen(
            modifier = Modifier.hiddenWhile(adding),
            state = state,
            hasAccess = hasAccess,
            showThumbnails = config.pickerThumbnails,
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
                onNext = viewModel::next,
                folders = FolderStepActions(
                    onToggle = viewModel::toggleFolder,
                    onRemove = viewModel::removeFolder,
                    onStar = viewModel::starFolder,
                    onUnstar = viewModel::unstarFolder,
                    onReorderUniversal = viewModel::reorderUniversal,
                    onReorderSelected = viewModel::reorderSelected,
                    onSort = viewModel::sortFolders,
                    onSaveUniversal = viewModel::saveUniversal,
                    onAdd = {
                        viewModel.folderBrowser.start()
                    },
                    onTickAll = viewModel::tickAllFolders,
                ),
                onStart = { viewModel.start(onCreated) },
            ),
        )
        if (adding) {
            FolderPickerRoute(
                browser = viewModel.folderBrowser,
                onAdd = viewModel::addFolders,
            )
        }
    }
}

/**
 * [config] is the stored swiper options; every change applies at once, also when [onOpenSettings] changed it while
 * the session stayed open (a new starting tray layout replaces the one chosen with the tray's handle).
 */
@Composable
fun SwipeRoute(
    deps: OrganizerDependencies,
    sessionId: Long,
    onClose: () -> Unit,
    onOpenReview: () -> Unit,
    config: SwiperConfig = SwiperConfig(),
    onOpenSettings: (() -> Unit)? = null,
) {
    val viewModel = viewModel { SwipeViewModel(deps.liveSessions, deps.folders, deps.library, sessionId) }
    val screen by viewModel.state.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val deck = rememberDeckState()
    val haptics = LocalHapticFeedback.current
    val tick = { if (config.haptics) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }
    val targets = remember { DropTargets() }
    val (trayStyle, toggleTrayStyle) = rememberTrayStyle(config.trayStyle)
    var trayExpanded by rememberSaveable { mutableStateOf(true) }
    val adding = viewModel.folderBrowser.state.collectAsStateWithLifecycle().value.open
    var removing by remember { mutableStateOf<Pair<TargetFolder, Int>?>(null) }
    var stripExpanded by rememberSaveable { mutableStateOf(true) }
    // The folder picker covers the screen: a playing video pauses.
    val video = rememberVideoState(covered = adding)
    val fullScreen = rememberFullScreen(screen)
    // One short tick when a carried photo enters a folder tile; nothing while it stays there. The effect runs once,
    // so it reads the haptics option through rememberUpdatedState to follow a change.
    val hapticsOn by rememberUpdatedState(config.haptics)
    LaunchedEffect(targets) {
        snapshotFlow { targets.hovered }.drop(1).collect { hovered ->
            if (hovered != null && hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
    PreloadUpcoming(screen, deck, config.preloadCount)
    // A folder tile tapped or a folder chosen from the card's long-press list: the card flies towards the tray.
    val moveTo: (TargetFolder) -> Unit = { folder ->
        deck.playMove {
            tick()
            viewModel.move(folder.id)
        }
    }
    Box {
        SwipeScreen(
            modifier = Modifier.hiddenWhile(adding || fullScreen.item != null),
            screen = screen,
            config = config,
            deck = deck,
            onOutcome = { outcome ->
                if (outcome != SwipeOutcome.NONE) tick()
                viewModel.decide(outcome)
            },
            onClose = onClose,
            onOpenReview = onOpenReview,
            tray = if (!config.trayVisible) {
                null
            } else {
                TrayUi(
                    folders = folders,
                    style = trayStyle,
                    expanded = trayExpanded,
                    targets = targets,
                    onFolder = moveTo,
                    onAdd = {
                        viewModel.folderBrowser.start()
                    },
                    onToggleExpanded = { trayExpanded = !trayExpanded },
                    onToggleStyle = toggleTrayStyle,
                    onRemove = { folder ->
                        // Ask only when photos would lose their move.
                        val pending = viewModel.pendingMovesTo(folder.id)
                        if (pending == 0) viewModel.removeFolder(folder.id) else removing = folder to pending
                    },
                    onReorder = viewModel::reorderFolders,
                )
            },
            onMove = { folderId ->
                tick()
                viewModel.move(folderId)
            },
            strip = if (config.stripVisible) {
                StripUi(
                    stripExpanded,
                    onToggleExpanded = { stripExpanded = !stripExpanded },
                    onJump = viewModel::jumpTo,
                )
            } else {
                null
            },
            onSort = viewModel::changeSort,
            onOpenSettings = onOpenSettings,
            card = CardActions(
                onOpenElsewhere = rememberOpenElsewhere(),
                // A video opens in the video player's full screen (and starts); a photo in the zoomable viewer.
                onFullScreen = { item ->
                    if (item.type == MediaType.VIDEO) video.playFullScreen(item) else fullScreen.open(item)
                },
            ),
            video = video,
            folderMenu = FolderMenuUi(folders, onFolder = moveTo, onAdd = viewModel.folderBrowser::start),
        )
        fullScreen.item?.let { FullScreenViewer(it, onClose = fullScreen.close) }
        FolderDialogs(
            viewModel,
            adding,
            removing,
            onRemovingDone = { removing = null },
        )
    }
}

/**
 * The swipe screen's folder dialogs: adding a folder ([adding]), and confirming the removal of [removing] (a folder
 * and how many photos are set to move into it).
 */
@Composable
private fun FolderDialogs(
    viewModel: SwipeViewModel,
    adding: Boolean,
    removing: Pair<TargetFolder, Int>?,
    onRemovingDone: () -> Unit,
) {
    if (adding) {
        FolderPickerRoute(
            browser = viewModel.folderBrowser,
            onAdd = viewModel::addFolders,
        )
    }
    removing?.let { (folder, pending) ->
        RemoveFolderDialog(
            folder = folder,
            pendingMoves = pending,
            onConfirm = {
                viewModel.removeFolder(folder.id)
                onRemovingDone()
            },
            onDismiss = onRemovingDone,
        )
    }
}

/**
 * The full-screen folder picker, shown over the calling screen and driven by [browser]: back goes up one folder
 * and, at the storage roots, closes it; [onAdd] gets the ticked folders. Shown while the browser is open.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FolderPickerRoute(
    browser: FolderBrowser,
    onAdd: (List<String>) -> Unit,
    mode: FolderPickerMode = FolderPickerMode.TARGETS,
) {
    val state by browser.state.collectAsStateWithLifecycle()
    BackHandler { if (!browser.up()) browser.close() }
    FolderPicker(
        state = state,
        actions = FolderPickerActions(
            onClose = browser::close,
            onUp = { browser.up() },
            onOpen = browser::open,
            onOpenTrail = browser::openTrail,
            onToggle = { browser.toggle(it, mode.isSingle) },
            onCreate = { browser.create(it, mode.isSingle) },
            onDone = {
                onAdd(state.selected)
                browser.close()
            },
        ),
        mode = mode,
    )
}

/** The screen under the folder picker: kept (with its state) but out of reach of TalkBack while covered. */
private fun Modifier.hiddenWhile(covered: Boolean): Modifier = if (covered) clearAndSetSemantics {} else this

/**
 * Decodes [count] cards after the one under the top card into the memory cache, at card size, so they appear at once.
 * The card directly under the top one loads itself (it is already on screen).
 */
@Composable
private fun PreloadUpcoming(screen: SwipeScreenState, deck: DeckState, count: Int) {
    val context = LocalPlatformContext.current
    val ahead = (screen as? SwipeScreenState.Ready)?.state?.upcoming?.drop(1)?.take(count).orEmpty()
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

@Composable
fun ReviewRoute(deps: OrganizerDependencies, sessionId: Long, onBack: () -> Unit) {
    val viewModel = viewModel {
        ReviewViewModel(deps.liveSessions, deps.folders, deps.store, deps.files, sessionId)
    }
    val screen by viewModel.state.collectAsStateWithLifecycle()
    val apply by viewModel.apply.collectAsStateWithLifecycle()
    val selected by viewModel.selection.collectAsStateWithLifecycle()
    ReviewScreen(
        screen = screen,
        onBack = onBack,
        onChange = viewModel::change,
        apply = apply,
        onConfirmApply = viewModel::startApply,
        onStopApply = viewModel::cancelApply,
        onCloseResult = viewModel::dismissApplyResult,
        onRestart = {
            // Swiping starts again, from the first photo; nothing to go back to if it did not restart.
            if (viewModel.restart()) onBack()
        },
        onSortSection = viewModel::sortSection,
        selection = ReviewSelection(
            ids = selected,
            onToggle = viewModel::toggleSelected,
            onSetAll = viewModel::setSelected,
            onClear = viewModel::clearSelection,
            onDecide = viewModel::changeSelected,
        ),
    )
}

/**
 * Settings → Swipe & Organize. [loaded] is the app's current copy of the options (null if not read yet). Opens the
 * folder store (for the universal folders' names), so it reads [deps] only here.
 */
@Composable
fun SwiperSettingsRoute(
    store: SwiperSettingsStore,
    deps: OrganizerDependencies,
    loaded: SwiperConfig?,
    onBack: () -> Unit,
    onOpenUniversalFolders: () -> Unit,
) {
    val viewModel = viewModel { SwiperSettingsViewModel(store, deps.folders, loaded) }
    val config by viewModel.config.collectAsStateWithLifecycle()
    val universal by viewModel.universalNames.collectAsStateWithLifecycle()
    config?.let {
        SwiperSettingsScreen(
            config = it,
            universalFolders = universal,
            onBack = onBack,
            onChange = viewModel::change,
            onReset = viewModel::reset,
            onOpenUniversalFolders = onOpenUniversalFolders,
        )
    }
}

/** Settings → Universal folders. Shows nothing for the moment before the folders are read. */
@Composable
fun UniversalFoldersRoute(deps: OrganizerDependencies, onBack: () -> Unit) {
    val viewModel = viewModel { UniversalFoldersViewModel(deps.folders, deps.library) }
    val folders by viewModel.state.collectAsStateWithLifecycle()
    val adding = viewModel.folderBrowser.state.collectAsStateWithLifecycle().value.open
    Box {
        folders?.let {
            UniversalFoldersScreen(
                modifier = Modifier.hiddenWhile(adding),
                folders = it,
                onBack = onBack,
                onAdd = {
                    viewModel.folderBrowser.start()
                },
                onRemove = viewModel::remove,
                onReorder = viewModel::reorder,
            )
        }
        if (adding) {
            FolderPickerRoute(
                browser = viewModel.folderBrowser,
                onAdd = viewModel::add,
            )
        }
    }
}

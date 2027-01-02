package org.rafee_m.photo.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import org.rafee_m.photo.PhotoApp
import org.rafee_m.photo.core.data.written
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.batch.BatchToolsRoute
import org.rafee_m.photo.feature.batch.CleanRoute
import org.rafee_m.photo.feature.batch.RenameRoute
import org.rafee_m.photo.feature.batch.TagsRoute
import org.rafee_m.photo.feature.dedup.DedupLocationStepRoute
import org.rafee_m.photo.feature.dedup.DedupResultsRoute
import org.rafee_m.photo.feature.dedup.DedupSearchLocationsRoute
import org.rafee_m.photo.feature.dedup.DedupSessionsRoute
import org.rafee_m.photo.feature.dedup.DedupSettingsRoute
import org.rafee_m.photo.feature.dedup.FolderPickerSlot
import org.rafee_m.photo.feature.home.HomeScreen
import org.rafee_m.photo.feature.organizer.FolderPicking
import org.rafee_m.photo.feature.organizer.NewSessionRoute
import org.rafee_m.photo.feature.organizer.PickSourcesRoute
import org.rafee_m.photo.feature.organizer.ReviewRoute
import org.rafee_m.photo.feature.organizer.SessionsRoute
import org.rafee_m.photo.feature.organizer.SwipeRoute
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.SwiperSettingsRoute
import org.rafee_m.photo.feature.organizer.UniversalFoldersRoute
import org.rafee_m.photo.feature.organizer.folders.FolderPickerMode
import org.rafee_m.photo.feature.organizer.picker.PickerPurpose
import org.rafee_m.photo.feature.organizer.rememberFolderPicking
import org.rafee_m.photo.feature.settings.SettingsRoute
import org.rafee_m.photo.rememberStorageAccess
import org.rafee_m.photo.feature.batch.FolderPickerSlot as CopyFolderSlot

/** Maps each [Destination] to its screen and owns the back stack. */
@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Destination.Home)
    val goBack: () -> Unit = { backStack.pop() }
    // Read `app.organizer` only inside the organizer's screens: it opens the database on first use, and the
    // home screen must not pay for that at start-up.
    val app = LocalContext.current.applicationContext as PhotoApp

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = goBack,
        // Saved UI state and a ViewModel store per screen; both are cleared when the screen leaves the stack.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        // One transition for every way of changing screen. The library defaults differ per path
        // (700 ms fades, and a shrink-to-70 % on system back), which looked slow and inconsistent.
        transitionSpec = { ScreenTransition },
        popTransitionSpec = { ScreenTransition },
        predictivePopTransitionSpec = { ScreenTransition },
        entryProvider = entryProvider {
            entry<Destination.Home> {
                HomeScreen(
                    onOpenOrganizer = { backStack.open(Destination.Organizer) },
                    onOpenDeduplicator = { backStack.open(Destination.Deduplicator) },
                    onOpenBatchTools = { backStack.open(Destination.BatchTools) },
                    onOpenSettings = { backStack.open(Destination.Settings) },
                )
            }
            entry<Destination.Organizer> {
                // Start reading the swiper options now (the state collects from first use), so the picker and the
                // swipe screen have them when opened.
                LaunchedEffect(Unit) { app.swiperConfigState }
                SessionsRoute(
                    deps = app.organizer,
                    onBack = goBack,
                    onNewSession = { backStack.open(Destination.NewSession) },
                    onOpenSession = { id -> backStack.open(Destination.Swipe(id)) },
                    onOpenSettings = { backStack.open(Destination.SwiperSettings) },
                )
            }
            entry<Destination.NewSession> {
                val access = rememberStorageAccess()
                WithSwiperConfig(app) { config ->
                    NewSessionRoute(
                        deps = app.organizer,
                        hasAccess = access.granted,
                        onRequestAccess = access.request,
                        onClose = goBack,
                        // The picker is done once the session exists: swiping replaces it on the stack.
                        onCreated = { id -> backStack.replaceTop(Destination.Swipe(id)) },
                        config = config,
                    )
                }
            }
            entry<Destination.Swipe> { swipe ->
                WithSwiperConfig(app) { config ->
                    SwipeRoute(
                        deps = app.organizer,
                        sessionId = swipe.sessionId,
                        onClose = goBack,
                        onOpenReview = { backStack.open(Destination.Review(swipe.sessionId)) },
                        config = config,
                        // Opened over the session: it stays open and follows every change on return.
                        onOpenSettings = { backStack.open(Destination.SwiperSettings) },
                    )
                }
            }
            entry<Destination.Review> { review ->
                ReviewRoute(deps = app.organizer, sessionId = review.sessionId, onBack = goBack)
            }
            entry<Destination.Deduplicator> {
                DedupSessionsRoute(
                    deps = app.dedup,
                    onBack = goBack,
                    onNewScan = { backStack.open(Destination.DedupPick) },
                    onOpenSession = { id -> backStack.open(Destination.DedupResults(id)) },
                    onOpenSettings = { backStack.open(Destination.DedupSettings) },
                )
            }
            entry<Destination.DedupPick> {
                val access = rememberStorageAccess()
                PickSourcesRoute(
                    deps = app.organizer,
                    purpose = PickerPurpose.FIND_DUPLICATES,
                    hasAccess = access.granted,
                    onRequestAccess = access.request,
                    onClose = goBack,
                    // The picker stays below the step: back returns to it with its choices.
                    onPicked = { picked ->
                        backStack.open(
                            Destination.DedupLocationStep(picked.sources, picked.mediaTypes.map { it.name }),
                        )
                    },
                )
            }
            entry<Destination.DedupLocationStep> { step ->
                DedupLocationStepRoute(
                    store = app.dedupSettings,
                    folders = app.folderCheck,
                    picked = step.sources,
                    onBack = goBack,
                    folderPicker = folderPickerSlot(rememberFolderPicking(app.organizer)),
                    onStart = { name, sources ->
                        val types = step.mediaTypes.map(MediaType::valueOf).toSet()
                        written {
                            val id = app.dedup.store.create(name, sources, types)
                            // Picker and step are done once the session exists: its results replace both.
                            backStack.replaceTop(Destination.DedupResults(id), screens = 2)
                        }
                    },
                )
            }
            entry<Destination.DedupResults> { results ->
                DedupResultsRoute(
                    deps = app.dedup,
                    sessionId = results.sessionId,
                    config = app.dedupSettings.config,
                    onBack = goBack,
                    onOpenSettings = { backStack.open(Destination.DedupSettings) },
                )
            }
            entry<Destination.BatchTools> {
                BatchToolsRoute(
                    deps = app.batch,
                    onBack = goBack,
                    onRename = { backStack.open(Destination.RenamePick) },
                    onClean = { backStack.open(Destination.CleanPick) },
                    onTags = { backStack.open(Destination.TagPick) },
                )
            }
            entry<Destination.RenamePick> {
                val access = rememberStorageAccess()
                PickSourcesRoute(
                    deps = app.organizer,
                    purpose = PickerPurpose.RENAME,
                    hasAccess = access.granted,
                    onRequestAccess = access.request,
                    onClose = goBack,
                    // The picker stays below: back returns to it with its choices.
                    onPicked = { picked ->
                        backStack.open(Destination.Rename(picked.sources, picked.mediaTypes.map { it.name }))
                    },
                )
            }
            entry<Destination.Rename> { rename ->
                RenameRoute(
                    deps = app.batch,
                    sources = rename.sources,
                    mediaTypes = rename.mediaTypes.map(MediaType::valueOf).toSet(),
                    onBack = goBack,
                    // What was picked has other names now: back to the tools' list, which offers Undo.
                    onDone = { backStack.popTo(Destination.BatchTools) },
                )
            }
            entry<Destination.CleanPick> {
                val access = rememberStorageAccess()
                PickSourcesRoute(
                    deps = app.organizer,
                    purpose = PickerPurpose.CLEAN,
                    hasAccess = access.granted,
                    onRequestAccess = access.request,
                    onClose = goBack,
                    // The picker stays below: back returns to it with its choices.
                    onPicked = { picked ->
                        backStack.open(Destination.Clean(picked.sources, picked.mediaTypes.map { it.name }))
                    },
                )
            }
            entry<Destination.Clean> { clean ->
                val picking = rememberFolderPicking(app.organizer, FolderPickerMode.COPIES)
                CleanRoute(
                    deps = app.batch,
                    sources = clean.sources,
                    mediaTypes = clean.mediaTypes.map(MediaType::valueOf).toSet(),
                    folderPicker = CopyFolderSlot(open = picking.open, start = picking::start) { onPicked ->
                        picking.Picker { folders -> folders.firstOrNull()?.let(onPicked) }
                    },
                    onBack = goBack,
                    onDone = { backStack.popTo(Destination.BatchTools) },
                )
            }
            entry<Destination.TagPick> {
                val access = rememberStorageAccess()
                PickSourcesRoute(
                    deps = app.organizer,
                    purpose = PickerPurpose.TAG,
                    hasAccess = access.granted,
                    onRequestAccess = access.request,
                    onClose = goBack,
                    // The picker stays below: back returns to it with its choices.
                    onPicked = { picked ->
                        backStack.open(Destination.Tags(picked.sources, picked.mediaTypes.map { it.name }))
                    },
                )
            }
            entry<Destination.Tags> { tags ->
                TagsRoute(
                    deps = app.batch,
                    sources = tags.sources,
                    mediaTypes = tags.mediaTypes.map(MediaType::valueOf).toSet(),
                    onBack = goBack,
                    onDone = { backStack.popTo(Destination.BatchTools) },
                )
            }
            entry<Destination.Settings> {
                val loaded by app.appSettingsState.collectAsStateWithLifecycle()
                SettingsRoute(
                    store = app.appSettings,
                    loaded = loaded,
                    versionName = app.versionName,
                    onBack = goBack,
                    onOpenSwiperSettings = { backStack.open(Destination.SwiperSettings) },
                    onOpenDedupSettings = { backStack.open(Destination.DedupSettings) },
                )
            }
            entry<Destination.SwiperSettings> {
                val loaded by app.swiperConfigState.collectAsStateWithLifecycle()
                SwiperSettingsRoute(
                    store = app.swiperSettings,
                    deps = app.organizer,
                    loaded = loaded,
                    onBack = goBack,
                    onOpenUniversalFolders = { backStack.open(Destination.UniversalFolders) },
                )
            }
            entry<Destination.UniversalFolders> {
                UniversalFoldersRoute(deps = app.organizer, onBack = goBack)
            }
            entry<Destination.DedupSettings> {
                val loaded by app.dedupConfigState.collectAsStateWithLifecycle()
                DedupSettingsRoute(
                    store = app.dedupSettings,
                    hashes = app.hashes,
                    loaded = loaded,
                    onBack = goBack,
                    onOpenSearchLocations = { backStack.open(Destination.DedupSearchLocations) },
                )
            }
            entry<Destination.DedupSearchLocations> {
                DedupSearchLocationsRoute(
                    store = app.dedupSettings,
                    folders = app.folderCheck,
                    onBack = goBack,
                    folderPicker = folderPickerSlot(rememberFolderPicking(app.organizer)),
                )
            }
        },
    )
}

/** The organizer's folder picker, handed to a Find Duplicates screen (features never depend on each other). */
@Composable
private fun folderPickerSlot(picking: FolderPicking) =
    FolderPickerSlot(open = picking.open, start = picking::start) { onPicked -> picking.Picker(onPicked) }

/**
 * Shows [content] with the stored swiper options once they have been read (normally already, see the organizer
 * entry). Screens that read an option once when they open must not start with the defaults.
 */
@Composable
private fun WithSwiperConfig(app: PhotoApp, content: @Composable (SwiperConfig) -> Unit) {
    val config by app.swiperConfigState.collectAsStateWithLifecycle()
    config?.let { content(it) }
}

private const val SCREEN_TRANSITION_MILLIS = 220

/** Short cross-fade between screens. Fades run on the graphics layer, so they cost no recomposition. */
private val ScreenTransition = ContentTransform(
    targetContentEnter = fadeIn(tween(SCREEN_TRANSITION_MILLIS)),
    initialContentExit = fadeOut(tween(SCREEN_TRANSITION_MILLIS)),
)

/** Opens [destination] unless it is already on top (guards against double taps). */
private fun NavBackStack<NavKey>.open(destination: Destination) {
    if (lastOrNull() != destination) add(destination)
}

/** Replaces the top [screens] screens with [destination] (never the root screen). */
private fun NavBackStack<NavKey>.replaceTop(destination: Destination, screens: Int = 1) {
    repeat(screens) { if (size > 1) removeAt(lastIndex) }
    add(destination)
}

/** Closes every screen above [destination]; does nothing when it is not on the stack. */
private fun NavBackStack<NavKey>.popTo(destination: Destination) {
    if (destination in this) while (last() != destination) removeAt(lastIndex)
}

/** Leaves the current screen but never removes the root screen. */
private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}

package org.rafee_m.photo.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import org.rafee_m.photo.R
import org.rafee_m.photo.feature.home.HomeScreen

/** Maps each [Destination] to its screen and owns the back stack. */
@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Destination.Home)
    val goBack: () -> Unit = { backStack.pop() }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = goBack,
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
                    onOpenSettings = { backStack.open(Destination.Settings) },
                )
            }
            // Placeholders: replace each with the real screen as its milestone lands.
            entry<Destination.Organizer> {
                PlaceholderScreen(stringResource(R.string.placeholder_organizer_title), onBack = goBack)
            }
            entry<Destination.Deduplicator> {
                PlaceholderScreen(stringResource(R.string.placeholder_deduplicator_title), onBack = goBack)
            }
            entry<Destination.Settings> {
                PlaceholderScreen(stringResource(R.string.placeholder_settings_title), onBack = goBack)
            }
        },
    )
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

/** Leaves the current screen but never removes the root screen. */
private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}

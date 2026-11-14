package org.rafee_m.photo.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Every screen the app can show. Serializable so the back stack survives rotation and process death.
 * To add a screen: add an entry here, then register its content in [AppNavigation].
 */
@Serializable
sealed interface Destination : NavKey {
    @Serializable
    data object Home : Destination

    @Serializable
    data object Organizer : Destination

    @Serializable
    data object Deduplicator : Destination

    @Serializable
    data object Settings : Destination
}

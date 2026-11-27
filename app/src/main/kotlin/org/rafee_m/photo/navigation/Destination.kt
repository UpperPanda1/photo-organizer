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

    /** The organizer's session list. */
    @Serializable
    data object Organizer : Destination

    /** Folder picker and options for a new organizer session. */
    @Serializable
    data object NewSession : Destination

    /** Swiping through one session. */
    @Serializable
    data class Swipe(val sessionId: Long) : Destination

    /** Every decision of one session, and applying them. */
    @Serializable
    data class Review(val sessionId: Long) : Destination

    @Serializable
    data object Deduplicator : Destination

    /** The app's settings. */
    @Serializable
    data object Settings : Destination

    /** Settings → Swipe & Organize. */
    @Serializable
    data object SwiperSettings : Destination

    /** Settings → Swipe & Organize → Universal folders. */
    @Serializable
    data object UniversalFolders : Destination

    /** Settings → Find Duplicates. */
    @Serializable
    data object DedupSettings : Destination
}

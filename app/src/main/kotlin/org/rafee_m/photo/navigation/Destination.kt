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

    /** Find Duplicates' session list. */
    @Serializable
    data object Deduplicator : Destination

    /** The picker choosing what a new Find Duplicates session checks. */
    @Serializable
    data object DedupPick : Destination

    /**
     * A new Find Duplicates scan's step after the picker: the predefined search locations. [sources] and [mediaTypes]
     * (`MediaType` names) are what the picker handed over; the sources may be none.
     */
    @Serializable
    data class DedupLocationStep(val sources: List<String>, val mediaTypes: List<String>) : Destination

    /** One Find Duplicates session: its scan and results. */
    @Serializable
    data class DedupResults(val sessionId: Long) : Destination

    /** The batch tools' list. */
    @Serializable
    data object BatchTools : Destination

    /** The picker choosing what to rename. */
    @Serializable
    data object RenamePick : Destination

    /** Renaming what the picker handed over: [sources], and `MediaType` names. */
    @Serializable
    data class Rename(val sources: List<String>, val mediaTypes: List<String>) : Destination

    /** The picker choosing what to remove metadata from. */
    @Serializable
    data object CleanPick : Destination

    /** Removing metadata from what the picker handed over: [sources], and `MediaType` names. */
    @Serializable
    data class Clean(val sources: List<String>, val mediaTypes: List<String>) : Destination

    /** The picker choosing what to tag. */
    @Serializable
    data object TagPick : Destination

    /** Changing the tags of what the picker handed over: [sources], and `MediaType` names. */
    @Serializable
    data class Tags(val sources: List<String>, val mediaTypes: List<String>) : Destination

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

    /** Settings → Find Duplicates → Predefined search locations. */
    @Serializable
    data object DedupSearchLocations : Destination
}

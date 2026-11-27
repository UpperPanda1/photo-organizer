package org.rafee_m.photo.feature.organizer

import org.rafee_m.photo.core.session.UniversalPlacement

/** How the target-folder tray is laid out. */
enum class TrayStyle {
    /** One scrolling line of folder chips: the most room for the photo. */
    CHIPS,

    /** Pages of a 4-column grid with [SwiperConfig.gridRows] rows: more folders visible at once. */
    GRID,
}

/** Where the target-folder tray sits on the swipe screen. */
enum class TrayPosition {
    /** Above the photo, under the preview strip: photos are carried up to it. */
    TOP,

    /** Below the photo, above the buttons: photos are carried down to it. */
    BOTTOM,
}

/**
 * Every option of the swipe screen and of starting a session, as set in Settings → Swipe & Organize. Screens read it;
 * nothing else hard-codes these values. Stored by `SwiperSettingsStore` (limits in [SwiperLimits]). See SUMMARY.md
 * "Swiper settings" for where each one applies.
 */
data class SwiperConfig(
    /** Left = keep, right = delete instead of the reverse (left-handed use). */
    val swapDirections: Boolean = false,
    /** The file name at the bottom of the card. */
    val showFileName: Boolean = true,
    /** The date taken at the bottom of the card. */
    val showDate: Boolean = true,
    /** The file size at the bottom of the card. */
    val showSize: Boolean = true,
    /** A small button at the card's top left that opens the photo or video in another app. */
    val showOpenWithButton: Boolean = true,
    /** A small button at the card's top right that shows the photo full screen, to zoom in. */
    val showFullScreenButton: Boolean = true,
    /** One short vibration when a swipe or a folder drop is accepted. */
    val haptics: Boolean = true,
    /** How far (fraction of the card's width or height) a card must be dragged to count as a swipe. */
    val swipeThreshold: Float = 0.3f,
    /**
     * Up and down count at the same distance as sideways ([swipeThreshold] of the card's width) instead of a share of
     * its height, which is longer on a tall card.
     */
    val sameDistanceUpDown: Boolean = false,
    /** A quicker flick than this (dp per second) counts as a swipe even when short. */
    val flingVelocityDp: Float = 400f,
    /** Cards decoded ahead of time beyond the one under the top card. More = smoother, more memory. */
    val preloadCount: Int = 3,
    /** Show the target-folder tray at all. */
    val trayVisible: Boolean = true,
    /** Above or below the photo. Carrying a photo to a folder works towards whichever side the tray is on. */
    val trayPosition: TrayPosition = TrayPosition.TOP,
    /**
     * How far (fraction of the card's height) a card dragged towards the tray turns into the small preview carried
     * beside the finger. Leaving the card area towards the tray, or reaching the tray, does it at once.
     */
    val carryThreshold: Float = 0.45f,
    /** Tray layout when a session opens; the tray handle switches it for the current screen. */
    val trayStyle: TrayStyle = TrayStyle.CHIPS,
    /** Rows of the grid tray (1 to 3). */
    val gridRows: Int = 2,
    /** Holding a photo this long at a grid edge flips the page. */
    val pageFlipDelayMillis: Long = 600,
    /** Show the strip of small thumbnails around the current photo. */
    val stripVisible: Boolean = true,
    /** Size of each thumbnail in the strip, in dp. */
    val stripThumbnailDp: Int = 52,
    /** A small number on each strip thumbnail: its place in the session (1, 2, ...). */
    val stripNumbers: Boolean = true,
    /** Where a new session's folder row gets the universal folders: after (default) or before the chosen ones. */
    val universalPlacement: UniversalPlacement = UniversalPlacement.END,
    /** The order a new session starts with; the swipe screen can change it later (the picker only orders its list). */
    val defaultSort: SortChoice = SortChoice.NEWEST,
    /**
     * Small previews of photos and videos in the new-session picker, instead of their type icon. Off by default: they
     * cost a small read (or, for a file without a system or EXIF thumbnail, a decode) per row shown, never a write.
     */
    val pickerThumbnails: Boolean = false,
) {
    /** Any of the file details is shown at the bottom of the card. */
    val showsDetails: Boolean get() = showFileName || showDate || showSize
}

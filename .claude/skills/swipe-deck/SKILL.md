---
name: swipe-deck
description: Use before changing the swipe screen's card deck, its gestures or animations, the folder tray, carrying a photo to a folder, or any SwiperConfig option in this project.
---

# Changing the swipe deck

Code: `feature/organizer/.../swipe/` (`SwipeDeck.kt`, `FolderMenuUi.kt`, `Carry.kt`, `Hints.kt`, `SwipeOutcome.kt`, `SwipeScreen.kt`) and `folders/` (`FolderTray.kt`, `DropTargets.kt`). Options: `SwiperConfig` (`SUMMARY.md` §9.16). Spec: `project.md` §4.2–4.4. Why things are as they are: `CHANGES.md` 2026-11-16, `docs/performance.md` §1.1.

## Invariants (each one was a bug)

| Invariant | Why | Guard |
|---|---|---|
| Every visual value of the deck (offset, carry, drop fade) is read through the card that owns it: `offsetOf(id)`, `carryOf(id)`, `droppingOf(id)`. | The reset for a new top card runs in an effect, after that card's first frame is drawn on a phone. A shared value leaks the old card's fly-off into it: a one-frame flash of the photo after next. | `SwipeHandOverTest` |
| Every animation that ends in a decision must end with a different `current` item, or not fly off. | The reset is keyed on the current item (id *and* decision): a no-op decision (skip of the only photo left) leaves the deck busy forever; skipping a reopened photo that is the only undecided one brings the same id back, now undecided, which counts as a change. | `SwipeTest.skippingTheOnlyPhotoLeft…`, `SwipeTest.aReopenedPhotoSkippedBackToUndecidedComesBackOnScreen`, `SwipeState.canSkip` |
| The gesture (`pointerInput`) comes before `graphicsLayer` in the modifier chain. | Inside the moving, scaled layer every drag distance would shrink and distort. It also means `change.position` is in the card's untransformed layout: finger in root = `origin + change.position`. | `FolderTrayTest` corner tests (1.5 px) |
| The finger is the pointer's own position, never "drag start + card movement". | The card trails the finger by the touch slop (8 dp); the folder under the finger would be off by that. | same |
| Nothing requests frames while a photo is merely held. Frame loops run only while there is something to move (edge scrolling). | 60–120 frames a second for nothing, for the whole drag. | `FolderTrayTest.holdingAPhotoStillLetsTheScreenRest` |
| Drag, carry, fade: graphics layer only, no recomposition per frame. | `project.md` §5.6 rule 7. | Code review |
| A folder tile's tap and long press live in one gesture handler (`tileGestures`, `pointerInput(Unit)`) that reads its callbacks through `rememberUpdatedState`. | A long press recomposes the tray (the tile gets its close button); a handler keyed on the callbacks would restart mid-touch, and a separate `clickable` would also fire a tap on release. | `FolderTrayTest.longPressing…`, `tappingAFolderWhileOneShows…` |
| A folder reorder is applied in the drag callback, and only when the finger *enters* another tile; the chip row keeps its scroll position while the order changes (`requestScrollToItem`). | An effect can run after the finger lifts (lost swap); stale tile bounds before the next layout would swap back; a `LazyRow` anchors on the first visible item's key and runs away after a dragged first chip. | `ReorderTest`, `FolderTrayTest.longPressAndDrag…`, `…draggingTheFirstFolderSwapsInPlace…` |
| When the session finishes, the deck gives up the last card's offset (`DeckState.clear()` in `Finished`). | Undo brings back the card that just flew off, with the same id: it would be drawn at its fly-off offset until the reset effect runs. | `SwipeHandOverTest.undoAfterTheLastPhotoShowsItAtRestFromItsFirstFrame` |
| Anything outside the deck that changes the top card (undo button, strip) goes through `DeckState.whenSettled`. | The decision of a flying card is made when it is gone: a change before that acts on the wrong photo and loses the decision. | `SwipeTest.undoAndTheStripWait…` |
| Buttons on the card (`CardButtons`) only take taps; they never consume movement. | A drag that starts on a button must still move the card. | `SwipeTest.aSwipeThatStartsOnACardButtonStillSwipes` |
| Everything that depends on the tray's side reads `config.trayPosition` (deck sets `towardTray`). | Tray on top and at the bottom must mirror each other. | Tests in both positions |
| The card's long-press folder list never consumes movement, and lets go of the touch once it moves past the touch slop; it takes only the release of a finger held still. Its open state is `DeckState.menuOf(id)` (owner only) and every motion closes it. | A release consumed during a drag cancels the swipe (`detectDragGestures` treats it as a cancel); a released finger on a playing video would pause it; an open list left over a new card. | `CardFolderMenuTest.aDragAfterTheLongPress…`, `…OnAPlayingVideo…` |

## Rules of the carry gesture

- Carried (small preview) when dragged `carryThreshold` (0.45) of the card's height towards the tray, the finger past the card area on the tray's side, or over the tray; only while a folder tile is on screen. Pure function `isCarried`, unit-tested.
- Placement `carriedTopLeft`: beside the finger, on the side away from the tray, a gap from the finger, kept on screen horizontally.
- Release: on a tile = move (preview fades into it); on the tray elsewhere = nothing; anywhere else the normal swipe rule (`swipeOutcome`).

## Testing a change here

1. Pure rules (`swipeOutcome`, `isCarried`, `carriedTopLeft`, `hintAlpha`, `restingHint`): `commonTest` unit tests first.
2. Gestures: `FolderTrayTest` / `SwipeTest` with real `performTouchInput`. Measure positions on the photo node (content description), not on `SWIPE_CARD` (its tag is before the layer). Remember the touch slop: drag a little further than the line you test.
3. Anything about the first frame after a card change: `SwipeHandOverTest` (looper stepping), not the Compose test rule.
4. Both tray positions for anything tray-related.
5. Look changes: re-record `SwipeScreenshotTest` (includes carried previews held over a tile) and look at the images.
6. Run the `performance` skill's checklist, then `verify-build`.

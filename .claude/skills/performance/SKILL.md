---
name: performance
description: Use when the app is reported slow, laggy, stuttery or slow to start in this project, and before finishing any change that adds or alters a screen, a list or grid, image loading, start-up work, database or file access.
---

# Performance in this project

Requirements: `project.md` §5.6. Findings, evidence and next steps: `docs/performance.md` (read §4–§5 before starting).

## When someone reports "slow"

1. **Ask which APK.** The debug APK is far slower than release (no R8, no start-up profile, debuggable; 20 MB vs 1.75 MB on 2026-11-15). Speed is judged only on the benchmark APK: CI artifact `photo-organizer-benchmark-apk`, or `./gradlew :app:assembleBenchmark`. See `docs/ci.md`.
2. **Ask where**: which screen, which action, how many photos, Android version, first start after install or later (the start-up profile is compiled in the background after install).
3. **Look for the cause in code**, then prove it with a test that fails before the fix (below). If it cannot be proven without a device, say so in `CHANGES.md` and put it in the device checklist in `handoff.md`.

## Checklist for a change

| Check | Rule |
|---|---|
| Thumbnails (grids, strips, dialogs) | `thumbnailModel(path)`; `imageModel(path)` only for full-size views. Test image loaders need `.components { addMediaThumbnails() }`. |
| Start-up | Nothing heavy before the first frame. Read `app.organizer` (or any new lazy object) only inside its screen's navigation entry. |
| Lazy lists | Primitive `key` and a `contentType` for each item kind. |
| Fast-changing values | Drag, animation, scroll: read in `graphicsLayer {}` / `offset {}` / draw lambdas, not in composition. |
| Composition bodies | No formatter, `Path`, regex or other heavy allocation per recomposition. |
| Content that changes | Clear the old content at once; spinner only after ~150 ms (`DelayedProgress` in the picker). |
| First frame after a change | Never reset visual state in a `LaunchedEffect` for new content: on a phone it runs after that frame is drawn (one wrong frame = a "flash"). Tie the state to its item (`DeckState.owner`). |
| Frame loops | `while { withFrameNanos {} }` only while there is something to move; drive it from a `snapshotFlow` of the condition. A held finger must let the screen go idle. |
| Threads | Files, database, MediaStore: `suspend` + IO. Engine work O(1) per action. |
| Battery | No background work the user did not start; no polling; one haptic per decision. |

## Proving it here (no device, no emulator)

- **Frame by frame**: `composeRule.mainClock.autoAdvance = false`, then `advanceTimeByFrame()` and inspect bounds per frame (see `SwipeFrameTest`). Bounds are clipped to the screen: an off-screen node reads as narrower, not as "outside".
- **Frame vs. effect order (what a phone does)**: the Compose test rule (v1 and v2) runs effects before layout, so it never shows the frame drawn between a recomposition and its `LaunchedEffect`. Host the screen in a real activity and step Robolectric's paused main looper one message at a time (`shadowOf(Looper.getMainLooper()).runOneTask()`), reading semantics after each message: `SwipeHandOverTest` is the template.
- **Nothing keeps asking for frames**: hold a pointer down (`performTouchInput { down(..); moveBy(..) }` without `up()`) and call `waitForIdle()`: it returns only if no frames are requested (`FolderTrayTest.holdingAPhotoStillLetsTheScreenRest`). A frame loop shows up as a test that runs until `OutOfMemoryError`.
- **Positions of moving content**: read bounds of a node *inside* the graphics layer (e.g. the photo's content description); a test tag placed before `graphicsLayer` in the modifier chain reports the untransformed layout.
- **Work not done**: assert the expensive object or call does not happen (see `AppNavigationTest.startingTheAppDoesNotCreateTheOrganizersObjects`, `MediaThumbnailsTest`).
- **Mutation check**: break the fix on purpose, confirm the test fails, restore.
- **Size**: compare release `classes.dex`, not the APK file (AGP pads the APK):

  ```bash
  unzip -lv app/build/outputs/apk/release/*.apk | grep -E 'classes.dex|baseline.prof'
  ```

## Common mistakes

- Judging speed, or "confirming a fix", on the debug APK.
- Claiming a speed-up without a failing test, benchmark or device measurement.
- Decoding a full photo for a thumbnail (`imageModel` in a grid).
- Reading `PhotoApp.organizer` in `AppNavigation`'s body instead of inside an entry.
- "Ruling out" a frame-timing bug with the Compose test rule (it cannot see it; 2026-11-15 did exactly that).

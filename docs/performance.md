# Performance review — 2026-11-15, updated 2026-12-23

The owner found the app slow and stuttery on a phone: start-up, screen changes, the picker, swiping, buttons on the review screen. They had installed the **debug** APK from CI. This file records what was checked, what was found (with evidence), what was changed, and what is left. The rules at the end apply to all future work; the `performance` skill (`.claude/skills/performance/SKILL.md`) is the short checklist.

Sources used: Android's Compose performance guide (developer.android.com/develop/ui/compose/performance), Google's `jetpack-compose-performance` Android skill (github.com/android/skills) and its reference pages, the shared-storage guide (developer.android.com/training/data-storage/shared/media), the FUSE notes (source.android.com/docs/core/storage/fuse-passthrough), the release notes of each GitHub action, and this repository's CI logs.

## Contents

- [1. Findings](#1-findings)
  - [1.1 Swipe screen, 2026-11-16](#11-swipe-screen-2026-11-16)
- [2. Checked and found fine](#2-checked-and-found-fine)
- [3. What could not be verified here](#3-what-could-not-be-verified-here)
- [4. Next steps, in order of expected effect](#4-next-steps-in-order-of-expected-effect)
- [5. Rules for future work](#5-rules-for-future-work)

## 1. Findings

| # | Area | Finding | Evidence | Fix (step in `CHANGES.md`, 2026-11-15) |
|---|---|---|---|---|
| A | Build | The APK used to try the app was the **debug** build: 20.0 MB, 17 dex files with 64.8 MB of unshrunk code, no start-up profile, debuggable. The release build is 1.75 MB with one 2.9 MB dex file and the libraries' start-up profile. | Built both from the same commit and listed them. Google: "Never profile or benchmark debuggable builds; ART runtime verification severely degrades performance." | Step 6: `benchmark` build type (release code, debug key), uploaded by CI. **The largest single cause.** |
| B | Start-up | The database, media library and session objects were built on the main thread before the first frame, although `PhotoApp` says they are made on first use. | Test `startingTheAppDoesNotCreateTheOrganizersObjects` failed. | Step 1. |
| C | Picker | Opening a folder kept the previous folder's rows on screen until the new listing arrived (on a slow folder, a tap looked ignored, a second tap hit a stale row); the list kept its scroll position across folders. | Two tests failed before the fix. | Step 3. |
| D | Images | Review grid, change dialog and preview strip decoded the **whole photo file** per thumbnail, against `project.md` §5.6 rule 2. Expensive for HEIC and videos; work while scrolling. | Code; Android's guide documents `ContentResolver.loadThumbnail` (system-cached thumbnails). | Step 5: `MediaThumbnail` fetcher (system thumbnail on Android 10+, file otherwise). |
| E | Compose | Mixed lazy lists without `contentType`; a `DateFormat` built on every recomposition of the card details. | Google's Compose performance checklist. | Step 4. |
| F | CI | Four full builds per push (two workflows × push and pull-request events); Gradle cache never saved (only the default branch saves, all work is on `claude/**`), about 11 min per cold run; actions two to three majors old (Node.js 20 warnings). | Workflow files; run list and logs on GitHub. | Step 6. |

### 1.1 Swipe screen, 2026-11-16

The owner reported, on a device, "a split-second flash of another image" after each swipe, and asked for a better carry-to-folder gesture without battery cost. Steps in `CHANGES.md`, 2026-11-16.

| # | Area | Finding | Evidence | Fix |
|---|---|---|---|---|
| G | Swipe hand-over | **One wrong frame after every swipe.** The new top card was re-centred by `LaunchedEffect(current.id) { deck.reset() }`. On a phone, an effect started by a recomposition runs in a main-thread message **after** that frame's layout and draw. The first frame of the new top card therefore used the old card's fly-off offset (off screen) and showed the photo after it at full size. The 2026-11-15 review had "ruled this out" with the Compose test rule, which runs effects before layout, so the frame never exists in such a test. | `SwipeHandOverTest` (activity on Robolectric's paused looper, stepped message by message): after message 34 the next photo was 0 px on screen and the one after it 296 px; message 35 (the effect) restored them. | Step 1: the deck's visual state belongs to one card (`DeckState.owner`); any other card draws at rest whenever the effect runs. |
| H | Battery | **Frames requested for the whole of every drag.** The chip row's edge-scroll effect looped `withFrameMillis {}` while any photo was held, wherever the finger was: 60–120 frames a second for nothing, for as long as the user holds a photo (which the carry gesture invites). | `FolderTrayTest.holdingAPhotoStillLetsTheScreenRest`: `waitForIdle` never returned (test clock ran until `OutOfMemoryError`). | Step 4a: frames only while the finger is in an edge zone and the row can still scroll. |
| I | Accuracy | The finger position used to find the folder under it left out the touch slop (about 8 dp on a phone), so near a tile's edge the wrong folder, or none, could be hit. | The new carried-preview corner test was off by exactly the slop. | Step 4: the pointer's own position. |
| J | Robustness | Skipping the only photo left flew it off with no card to replace it; the deck stayed busy, so all input was ignored until Undo. | `SwipeTest.skippingTheOnlyPhotoLeftLeavesItOnScreenAndTheDeckUsable`. | Step 2: `canSkip`. |

### 1.2 Swipe screen UI/UX, 2026-11-21

Found while building the owner's UI changes (steps in `CHANGES.md`, 2026-11-21).

| # | Area | Finding | Evidence | Fix |
|---|---|---|---|---|
| K | Robustness | Skipping a reopened photo that is the only undecided one brings the **same** photo back on top; with the deck's reset keyed on the card id the card stayed off screen and the deck busy (finding J by a new route). | `SwipeTest.aReopenedPhotoSkippedBackToUndecidedComesBackOnScreen` | Reset keyed on the whole item. |
| L | Gesture timing | A folder reorder applied only in an effect lost the last swap when the finger lifted before the effect ran. | `FolderTrayTest.longPressAndDrag…` (events in one batch) | Applied at once in the drag callback; the effect only covers the row scrolling under a still finger. |
| M | Runaway scroll | Dragging the first visible chip: a `LazyRow` keeps the first visible item in place **by key**, so it scrolled after the dragged folder, the finger landed on other tiles, and the row ran to its end. Seen only in a recorded screenshot. | `FolderTrayTest.draggingTheFirstFolderSwapsInPlaceWithoutScrollingTheRow` | `requestScrollToItem` with the current position (read without subscribing) whenever the order changes during a drag. |

Costs added on purpose (rule 8: a whole-session pass per user action is acceptable, not per frame): a photo made undecided again is moved to its sorted place (O(items), review edit or "up" on a reopened photo); removing a folder undoes its moves (O(items × moved)); while a photo is reopened, the place to return to is looked up (O(items) per change). Nothing new runs per frame: the dragged folder follows the finger in its graphics layer only.

**Lesson for testing**: the Compose test rule (v1 and v2) runs `LaunchedEffect`s before the next layout. Anything that must be right in the *first* frame after a change (hand-overs, resets, recycled items) needs the looper-stepping technique of `SwipeHandOverTest`, or a design that does not depend on effect timing at all (preferred, see rule 11).

### 1.3 Image loading review, 2026-11-24

Owner's ask: review the preview strip's and the swipe card's image loading. Each finding was shown by a test before any fix (`CHANGES.md`, 2026-11-24 second session).

| # | Area | Finding | Evidence | Fix |
|---|---|---|---|---|
| N | Battery | A thumbnail no longer wanted (strip, review grid scrolled away) kept being made: the `CancellationSignal` was cancelled from `invokeOnCompletion`, which runs only when the job completes, and a job blocked in `loadThumbnail` completes only after it. | `MediaThumbnailsTest.aThumbnailNoLongerWantedStopsTheSystemsWork` failed | Signal cancelled by a child coroutine (`withCancellationSignal`), also for the MediaStore lookup |
| O | Rule 4 | System thumbnails were made without a limit (12 at once in the test): a fetcher returning a bitmap bypasses Coil's 4-decoder lock, and Coil's IO pool allows 64. | `…atMostFourThumbnailsAreMadeAtOnce` failed (12) | A shared `Semaphore(4)` around the system thumbnail; a request cancelled while waiting never starts |
| P | Old devices | Android 8–9 decode the whole photo or video for every thumbnail. | Temporary test: MediaStore never asked on API 28 | MediaStore's stored thumbnail read (never the platform's `getThumbnail`: it writes under `DCIM/.thumbnails` from the app's process), else the EXIF thumbnail (only when enlarged ≤ 1.25× as drawn and of the photo's shape: a camera's usual 160 × 120 one serves the 48 dp picker tile on screens up to about 3.3×, not the 84 dp review grid), else the file; the EXIF step also serves files MediaStore does not know on every version |
| Q | Full screen | Black until the 2× decode finishes, although the card's image is in memory. | Temporary test: centre pixel black | Proposed; owner to decide |

Checked and withdrawn: Coil 3.6 does not `stat` a card's file on the main thread (`addLastModifiedToFileCacheKey` is off by default; a mutation turning it on was caught). Checked and fine: card decode at card size with hardware bitmaps and Coil's 4-decoder lock; preloads hit the memory cache (exact at the deck's size vs inexact at the card's same size, 1 px tolerance; confirmed 2026-11-26 by counting decodes in a Robolectric test with native graphics: the card decoded nothing after the preload); about five card bitmaps of 3–6 MB in a 25–51 MB cache.

### 1.4 Find Duplicates, 2026-11-27

Checklist of the `performance` skill run over the deduplicator's screens and data (commits 11–15).

| # | Area | Finding | Evidence | Fix |
|---|---|---|---|---|
| R | Main thread | Every tap (Keep / Delete, Accept, filter) rebuilt every set as shown and sorted them all on the main thread: 20,000 photos in 5,000 sets took about 20 ms per tap on the build machine (a phone is several times slower). | `ResultsPresenterTest.aTapInTwentyThousandPhotosRebuildsOneSetNotAll` failed with the rebuild-all version (tap 20.1 ms, full 22.5 ms) | `SetUiCache`: a set as shown is reused while its set object, its photos' choices and the two options it depends on are unchanged; a choice forgets only its set (path index); the order of sets (which never depends on choices) is kept while the grouping and the sort are; totals summed per set without a 20,000-element list. Tap 3.1 ms vs 22.6 ms for all (fastest of 7 runs); the test first required a tap to cost under a quarter of a full build; that time limit failed at random on a busy CI runner (2026-11-28, run 46111282642, same code that had passed), so it now checks exactly that every set the tap did not touch is reused (the same object) and only the tapped one is rebuilt, and prints the times for information. A regroup builds every set off the main thread with the grouping; choices made meanwhile are forgotten from it on the main thread. Equality with a fresh build is tested after choice, option, order and regroup changes; removing the forget from the ViewModel fails 6 tests. |
| S | Main thread | The scan's CPU work (fingerprints, ORB keypoints and matching) ran on the main thread: the screen starts the scan from `viewModelScope` and `DedupScanner.scan` did not change dispatcher; only file reads went to IO (2026-11-28 review). | `DedupScanCacheTest.theScansCpuWorkRunsOffTheCallersThread` failed (decode and hash on the caller's thread) | The analysis runs in `withContext(Dispatchers.Default)` in `DedupScanner.scan`; the reader's reads still switch to IO. Not measured on a phone. |
| T | Decoding | Same-scene pairs were judged in unit (listing) order while ORB keypoints are cached for 32 photos: a folder listed out of capture order decoded each photo's keypoints about five times on the first scan. | `DedupEngineTest.eachPhotosKeypointsAreReadOnceWhateverTheListingOrder`: 298 keypoint reads for 60 photos | Pairs judged in time order per folder, as found (`LinkedHashMap`): 60 reads. The same-scene step is still one photo at a time: see §4. |

Checked and fine: thumbnails in cards and rows use `thumbnailModel` (full size only for the detail's preview and Compare); `app.dedup` is read only inside navigation entries; list keys are paths (strings); file and database work is `suspend` on IO or Room's threads (the CPU work was not: finding S); the scan stops between files when the screen's scope ends and reuses saved results (measured 237 B per photo).

### 1.5 Find Duplicates: opening a scanned session, 2026-12-23

| # | Area | Finding | Evidence | Fix |
|---|---|---|---|---|
| U | Battery, waiting | A scan runs every time a session is opened. With nothing new to read, over 90 % of it went to one database query per same-scene pair. | Temporary test, build machine, 2,000 unchanged photos 5 s apart (8 pairs each, the most the rules allow): 876–952 ms with "Same scene", 63–95 ms without, no decode | The scan's verdicts are read together (400 paths per query) when the first pair is judged: 126–208 ms. Not measured on a phone. |
| V | Main thread | The result dialogs of Apply and Delete built a line per failure at once. | `ReviewTest.aResultWithThousandsOfFailures…`, `DedupDeleteScreenTest.anOutcomeWithThousandsOfRefusals…`: 3,000 lines built | Lazy lists |

Checked and fine: comparing every pair of hashes takes 0.24–0.38 s for 50,000 photos on the build machine (four workers), so an index would add code for nothing.

### 1.6 New session: photos opened for their date, 2026-12-24

The scan opens photos the index has no date taken for (`CHANGES.md` 2026-12-24, second task): 4 at a time, headers only, and it stops when the user goes back. Temporary test, build machine, 2,000 photos of 4 MB, runs 2 and 3: all dated in the index 10 to 12 ms (none opened); undated JPEG 53 to 116 ms; undated PNG 275 to 300 ms (all its blocks are walked). A phone's storage layer is slower: to be measured (`handoff.md` §11 item 11). If a folder of many thousand messenger photos takes too long, show how far the scan is, or remember which files have no date.

## 2. Checked and found fine

- **Swipe deck**: dragging, rotation, the card underneath growing, the hint icons and the carried preview change only the graphics layer (no recomposition per frame). The next card is composed under a stable key, so its image is ready; three more are preloaded into the memory cache at card size. (The 2026-11-15 note that a hand-over blink was "ruled out" was wrong: see finding G.)
- **Per swipe**: O(1) engine update, a 17-item strip window, no database write until 1.5 s of quiet (one batched transaction), one haptic tick.
- **Navigation**: one 220 ms cross-fade for every way of changing screen (graphics layer only). Screens hold their own ViewModels, cleared when they leave the stack.
- **Data**: every DAO call is `suspend` and runs on Room's own threads; writes are batched in transactions; partial updates only; session list collected only while visible.
- **Memory and battery**: images decoded at display size, memory cache ≤ 20 % of the app's memory, hardware bitmaps, no disk cache (local files), no background work, no network.
- **R8 and profiles**: R8 full mode on release; the merged start-up profile of the libraries (Compose, etc.) is in the APK (`assets/dexopt/baseline.prof`). A change in its file size between builds was checked: the same 10,316 rules, only R8's generated names differ.
- **APK size as a metric**: AGP pads the APK file, so its size did not change across several code changes; compare `classes.dex` sizes instead (release dex 2,932,316 → 2,935,688 bytes over this session).

## 3. What could not be verified here

There is no device or emulator in the cloud container. Not measured, only reasoned from code and documentation:

- Real start-up time, frame times while swiping and scrolling, and how much each fix gains on a phone.
- System thumbnails on a device: sharpness at 84 dp, videos, SD-card files, behaviour when MediaStore has not indexed a file yet.
- Folder listing time on large folders through Android 11+'s storage layer (FUSE). The picker makes one or two `stat` calls per entry; attributes are cached by the kernel, so the second is cheap. Measure before changing it.

## 4. Next steps, in order of expected effect

1. **Install the benchmark APK from CI** (`docs/ci.md`) and repeat the owner's checks. Note what still feels slow, and where.
2. **App-specific baseline profile** (`project.md` §5.6 rule 8): a `:baselineprofile` module with the AndroidX Baseline Profile Gradle plugin and a Macrobenchmark test that starts the app, opens a session, swipes and scrolls the review grid. Needs an emulator: GitHub's Linux runners can run one (with KVM), the cloud container cannot. Keep the generated `baseline-prof.txt` in the repository (it is text, F-Droid-compatible).
3. **Startup and jank benchmarks** in the same module (`StartupTimingMetric`, `FrameTimingMetric`), run before releases.
4. **Find Duplicates on a device**: time a scan of a few thousand photos (first and second run), and a tap in a large result, on the benchmark APK. If the first scan's "Same scene" step dominates (one decode and one ORB pass per camera photo, one photo at a time), read the keypoints ahead with the scan's four workers in time order; a shorter scan is less screen-on time.
5. **Review regrouping off the main thread** if a large session (10 000+ items) shows lag when changing a decision: today it is one O(items) pass on the main thread per change.
6. **Picker listing**: if a large folder is slow on a device, read attributes once per entry (`java.nio.file.Files.readAttributes`) and measure again.
7. **Device check of the swipe screen** (`handoff.md` §11): the flash gone, the carried preview's size, gap and 45 % line comfortable with a thumb, the tray at the bottom. Then a `FrameTimingMetric` swipe benchmark (step 3) would put a number on the hand-over and on holding a photo.
8. **Drop-target positions**: tiles report their bounds with `onGloballyPositioned` (fires on every scroll frame). Google recommends `onLayoutRectChanged` or reading coordinates when the drag happens; change it if profiling shows the tray costs frames while scrolling.

## 5. Rules for future work

These add to `project.md` §5.6 (which stays the requirement).

1. **Judge speed only on a release-like build**: `./gradlew :app:assembleBenchmark`, or CI's `photo-organizer-benchmark-apk`. Never on the debug APK.
2. **Thumbnails** (any grid, list or strip of photos): use `thumbnailModel(path)`. Use `imageModel(path)` only for the full-size view (swipe card, zoom).
3. **Nothing heavy before the first frame**: `PhotoApp` creates objects on first use; screens read them inside their own navigation entry. `AppNavigationTest.startingTheAppDoesNotCreateTheOrganizersObjects` guards this.
4. **Lazy lists**: a primitive `key` and a `contentType` for every item kind; resolve `CompositionLocal`s and shared flows outside the items.
5. **Fast-changing values** (drag offsets, animations, scroll): read them in `graphicsLayer {}`, `offset {}` or draw lambdas, never in composition.
6. **No allocation in composition bodies** of formatters, paths or other heavy objects: cache them (`remember`, or a cached top-level instance).
7. **Loading states**: when the content changes (another folder, another session), clear the old content at once; show a spinner only after about 150 ms.
8. **Main thread**: file, database and MediaStore work in `suspend` functions on IO threads; the engine stays O(1) per action; a whole-session pass is acceptable per user action, not per frame.
9. **Measure what you claim**: a performance change needs either a test that fails without it, a benchmark, or a named device measurement. Otherwise say in `CHANGES.md` that it is unmeasured.
10. **Size**: record release `classes.dex` size, not only the APK file size.
11. **First frame after a change must be right without effects**: never rely on a `LaunchedEffect` to reset visual state for new content (it runs after the frame is drawn). Tie the state to the item it belongs to (as `DeckState.owner` does), or compute it from the new content directly. Check with the looper-stepping test pattern (`SwipeHandOverTest`), not the Compose test rule.
12. **No frame loops without a reason on screen**: a `while (...) { withFrameNanos {} }` (or `withFrameMillis`) must stop as soon as there is nothing to animate; drive it from a `snapshotFlow` of the condition. A held pointer must let the screen go idle (`FolderTrayTest.holdingAPhotoStillLetsTheScreenRest` is the pattern).

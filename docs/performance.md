# Performance review — 2026-11-15

The owner found the app slow and stuttery on a phone: start-up, screen changes, the picker, swiping, buttons on the review screen. They had installed the **debug** APK from CI. This file records what was checked, what was found (with evidence), what was changed, and what is left. The rules at the end apply to all future work; the `performance` skill (`.claude/skills/performance/SKILL.md`) is the short checklist.

Sources used: Android's Compose performance guide (developer.android.com/develop/ui/compose/performance), Google's `jetpack-compose-performance` Android skill (github.com/android/skills) and its reference pages, the shared-storage guide (developer.android.com/training/data-storage/shared/media), the FUSE notes (source.android.com/docs/core/storage/fuse-passthrough), the release notes of each GitHub action, and this repository's CI logs.

## Contents

- [1. Findings](#1-findings)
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

## 2. Checked and found fine

- **Swipe deck**: dragging, rotation, the card underneath growing and the hint icons change only the graphics layer (no recomposition per frame). The next card is composed under a stable key, so its image is ready; three more are preloaded into the memory cache at card size. A suspected one-frame blink at the hand-over was ruled out frame by frame (`SwipeFrameTest`, kept as a guard).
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
4. **Review regrouping off the main thread** if a large session (10 000+ items) shows lag when changing a decision: today it is one O(items) pass on the main thread per change.
5. **Picker listing**: if a large folder is slow on a device, read attributes once per entry (`java.nio.file.Files.readAttributes`) and measure again.
6. **Drop-target positions**: tiles report their bounds with `onGloballyPositioned` (fires on every scroll frame). Google recommends `onLayoutRectChanged` or reading coordinates when the drag happens; change it if profiling shows the tray costs frames while scrolling.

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

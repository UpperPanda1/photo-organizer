# CLAUDE.md

Standing instructions for every session in this repository.

## Read first

1. This file.
2. [`CHANGES.md`](CHANGES.md) — top entry: what was done last and what is next.
3. [`SUMMARY.md`](SUMMARY.md) — what each file does and where to change things.
4. The sections of [`project.md`](project.md) relevant to the task (it is the spec).
5. `handoff.md` if it exists.

## What this is

Android photo-organizing app (swipe to keep/delete/move, deduplicator). Kotlin Multiplatform with Android as the only target for now, Compose + Material 3, distributed through F-Droid. Current state: milestones 0–4 done — the organizer works end to end (sessions, picker with a folder step, swiping, folders per session, review, apply) — and milestone 5's settings (theme, palettes, pure black; every swiper option; universal folders), stored with DataStore, reachable from the session screens; full-screen zoom; video playback on the card and full screen (Media3, `swipe/VideoState.kt`); a long press on the card's photo lists the session's folders to move it into (2026-12-11); review restart, per-group sort and batch selection; **Find Duplicates** (milestones 6–7, built 2026-11-27/28: sessions, scan with saved results, exact / similar / same-scene sets, set detail, compare, delete with a 5-second Undo, settings; `:core:dedup`, `:feature:dedup`; 2026-11-30: predefined search locations, offered in a step after the picker). **Batch tools → Rename** (2026-12-24: rules in `:core:batch`; carrying out, undo and resume in `:core:data`; screens in `:feature:batch`). **Batch tools → Remove metadata** (2026-12-31: JPEG, PNG, WebP, HEIC, AVIF; clean copies or originals replaced; rules in `:core:batch` `metadata/`, writing in `:core:data`). **Batch tools → Tags** (2027-01-02: JPEG, PNG, WebP; written into the photos, exact undo; rules in `:core:batch`, writing in `:core:data`, screen in `:feature:batch` `tags/`). Next (`handoff.md` §12): the device check of the three tools (§11 items 12, 14 and 15, the owner), then tags in HEIC, step 9b of `docs/plans/2026-12-23-batch-tools-plan.md`; open as well: the device check of the other tools and the owner's photo test of the deduplicator's thresholds (`handoff.md` §11–§12).

## Commands

| Purpose | Command |
|---|---|
| **Verify everything** (run before claiming anything is done) | `scripts/verify.sh` |
| Tests only | `./gradlew :app:testDebugUnitTest` |
| One test class | `./gradlew :app:testDebugUnitTest --tests '*AppNavigationTest'` |
| Style + static analysis | `./gradlew detekt` |
| Android Lint | `./gradlew :app:lintDebug` |
| Debug APK (slow: never judge speed with it) | `./gradlew :app:assembleDebug` |
| Optimized APK to install and judge speed (release code, debug key) | `./gradlew :app:assembleBenchmark` |
| Re-record screenshots (after an intended visual change) | `./gradlew :app:recordRoborazziDebug` |
| Numbers to compare (tests, Lint per category, `classes.dex`), after `verify.sh` | `scripts/report-metrics.sh` |
| Fresh container setup | `scripts/setup-android-sdk.sh` (see skill `setup-android-sdk`) |

## Rules

- **Smallest correct change.** No unrelated edits, no speculative modules, dependencies or abstractions. Create something when its first user exists.
- **Tests first** for logic and behaviour; a bug fix starts with a failing test. Never disable or weaken a test to get green.
- **Verify, then claim.** Report real command output. Say explicitly what could not be verified (there is no device or emulator in the cloud environment).
- **Look at screenshots** you record; do not commit golden images unseen.
- **Docs travel with code**: update `SUMMARY.md` when files or responsibilities change, add to the current session's entry in `CHANGES.md`, update this file when commands or rules change (skill `update-docs`).
- **Commits**: author `Rafee-M <69535896+Rafee-M@users.noreply.github.com>`, no AI attribution or session links in messages, unsigned from cloud sessions (owner re-signs, see `docs/resign-commits.md`). Commit or push only when asked.
- **F-Droid constraints**: free-software dependencies only; no Play Services, Firebase, analytics, ads; no `INTERNET` permission; no binaries in the repo.
- **Battery and performance** rules in `project.md` §5.6 are requirements. Judge speed only on the benchmark APK, never the debug one; skill `performance`, findings in `docs/performance.md`.
- **Permissions**: declare one only together with the feature that uses it.

## Architecture in one paragraph

`:app` (plain Android module) owns the activity, navigation (Navigation 3; destinations in `navigation/Destination.kt`) and manifest. Shared code lives in Kotlin Multiplatform modules under `core/` and `feature/`, configured by convention plugins in `build-logic` (`photo.kmp.library` for non-UI, `photo.kmp.compose` for UI, `photo.room` for a module with a Room database). `:core:session` holds the organizer's rules (pure Kotlin); `:core:dedup` the deduplicator's search (pure Kotlin: hashes, pairs, sets, ORB); `:core:batch` the batch tools' rules (pure Kotlin: rename patterns, numbering, clashes, undo; `metadata/`: what a photo tells and how to take it out, or change its tags, without touching the picture); `:core:data` stores all of it with Room, reads files for the deduplicator, carries out batch renames (`BatchRenamer`; a new table with file paths must follow a rename: `FollowRenames.kt`; one with sizes, or with anything read from a file, a rewritten original: `RenameJournal.replaced`), removes metadata and writes tags (`BatchCleaner`, `BatchTagger`; every written photo is read again before it counts: `PhotoRewrite`) and owns the one settings file (DataStore, `SettingsFile.kt`); `:core:media` shows media (thumbnails, image models, formatting, zoom) for both tools; `:feature:dedup` is Find Duplicates; `:feature:batch` the batch tools (rename, remove metadata, tags; what their pages share: `BatchParts.kt`). `:feature:settings` is the main settings screen and the app-wide settings; each tool's own settings page lives in its module; shared settings rows are in `:core:designsystem` (`component/`). Screens are stateless composables that take data and callbacks; each has a ViewModel (scoped to its back-stack entry) created in a `*Route` function in its feature. No DI framework: `PhotoApp` builds the shared objects lazily. All swipe-screen options live in `SwiperConfig` (including the tray's position and when a dragged photo becomes the carried preview); skill `swipe-deck` lists the deck's invariants. `:app` depends on features; features never depend on each other.

## Conventions

- Base package `org.rafee_m.photo`; module package = base + module path (`...feature.home`).
- All versions and the app identity live in `gradle/libs.versions.toml`.
- Shared-module strings: `composeResources/values/strings.xml`; never hard-code user-visible text.
- Colours come from `MaterialTheme.colorScheme` roles, never literal colours in screens; text styles from `MaterialTheme.typography` roles (`PhotoTypography`), never a weight or size set in a screen.
- Each interactive element a test needs gets a tag in a `<Feature>TestTags` object.
- Constants for Compose values are `PascalCase` (`BigCorner`); other constants `UPPER_SNAKE`.
- English only for now.

## Pitfalls already hit

- **AGP 9 + KMP**: the Android *application* plugin cannot share a module with Kotlin Multiplatform. Shared modules use `com.android.kotlin.multiplatform.library`; its source sets are `androidMain`, `androidHostTest`, `androidDeviceTest`; tests and Android resources are opt-in.
- **Upgrading versions**: Kotlin, AGP and Gradle must be mutually compatible — check https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html before raising any of them. Compose may then require a higher `compileSdk`; the build error names it.
- **Back on the root screen**: do not assert that the activity finishes; Android 12+ moves the task to the background instead. Assert on `onBackPressedDispatcher.hasEnabledCallbacks()`.
- **Font scale in Robolectric**: device qualifiers have no font-scale field; provide a `Density` with `fontScale` via `LocalDensity`.
- **Third-party Gradle plugins** (KSP, Room) cannot be applied by id from a module: put them on `build-logic`'s classpath and apply them from a convention plugin (see `photo.room`).
- **Room 3** is `androidx.room3` (not `androidx.room`): KSP only, all DAO functions `suspend` or `Flow`. A schema change needs a version bump, a migration and the new exported schema committed.
- **Screenshots with images**: Coil decodes in the background and `waitForIdle` does not wait for it. Tests that capture images must install a loader with `coroutineContext(Dispatchers.Unconfined)` (see `SwipeScreenshotTest`), or golden images flake. Such a test loader also needs `.components { addMediaThumbnails() }`, or thumbnails (review grid, strip) fail to load.
- **Effects run after the frame on a phone, before layout in tests**: a `LaunchedEffect` that resets visual state for new content leaves one wrong frame on a device that the Compose test rule (v1 or v2) never shows. Design visual state so it is right without the effect (see `DeckState.owner`); to test frame-exact behaviour step the main looper (`SwipeHandOverTest`).
- **Test tags and moving content**: a tag placed before `graphicsLayer` in a modifier chain reports the untransformed bounds; assert positions on a node inside the layer.
- **Holding a pointer in a test**: `waitForIdle()` with a finger down never returns if something requests frames continuously (the test runs until out of memory). That is a real battery bug, not a test problem.
- **detekt** treats a file with a single top-level declaration as needing a matching file name.
- **Lazy lists anchor on the first visible item's key**: reordering items under a finger (folder drag) makes a `LazyRow` scroll after the moved item. Keep the position with `requestScrollToItem` while the order changes (see `FolderTray`).
- **`pointerInput` and recomposition**: a running handler is restarted only for new keys (or a handler of another class), never by a recomposition, and keeps the values it captured. Read callbacks and data through `rememberUpdatedState` (see `FolderTile`).
- **DataStore: one open instance per file per process.** Cancelling its scope frees the file only when the scope has finished: tests that reopen a file must `cancelAndJoin`, not `cancel` ("multiple DataStores active for the same file").
- **Robolectric `waitUntil` before an activity exists** sleeps on the main thread without running its queue, so anything posted to `Dispatchers.Main` never arrives: run `ShadowLooper.idleMainLooper()` inside the condition (see `ThemeSettingsTest`).
- **Route wiring is code too**: a ViewModel test plus a screen test can both pass while the `*Route` never connects them (2026-11-24: the review's sort menu did nothing in the app). A new screen callback gets one test through the real route (`AppNavigationTest`).
- **`rememberSaveable(key)` does not reset on restore**: a screen coming back from the back stack gets its saved value without comparing keys. To follow a setting that can change meanwhile, remember what the value was based on (see `rememberTrayStyle`).
- **Media3 classes in plain host tests**: `TrackGroup` and others call Android (`TextUtils`) and fail with "Method … not mocked" in a module's `androidHostTest`. Test them in `app/src/test` with Robolectric (`UnplayableVideoTest`; Media3 is a test dependency there).
- **MediaStore leaves out dates**: it reports no date taken for a photo without a time zone or GPS time in its EXIF whose file is more than a day younger (any photo copied from a camera). Where the date matters, read EXIF for those (`CameraData.kt`, as sessions and batch rename do).
- **Libraries add permissions**: manifest merging copies a library's `<uses-permission>` into the app (Media3: network state, wake lock). Read the merged manifest after adding a dependency; `PermissionsTest` fails on anything not allowed.
- **The image cache knows pictures by path.** Whatever gives a path to another file (rename, move onto a freed name) must announce it through `RenameFiles` / `FileOperations.announce`, which empties the cache; otherwise the app shows, and the user deletes, the wrong photo (`PictureAfterRenameTest`).
- **Android's readers throw at odd photos** (`BitmapFactory`, `ExifInterface`: runtime exceptions, not only `null`). In a loop over photos that ends the whole run and leaves its progress dialog up for good (2026-12-31): catch it per photo.
- **Nothing may move in a photo that has something behind its picture** (HDR map, hidden video, Samsung's trailer) **or is a HEIC**: positions elsewhere in the file point to it. Overwrite in place (plan §6.2). One exception, for a JPEG: its head may grow, as all that follows moves together; the list of pictures has to be told (`PictureList`, plan §6.3).
- **A list under a bottom bar**: with the bar's height as `contentPadding`, "scroll to this" (TalkBack, a keyboard, `performScrollTo`) can stop behind the bar. Pad the list itself (`CleanScreen`).
- **Decoding in Robolectric needs `@GraphicsMode(NATIVE)`**: in the default mode every image request fails, so a test about decoding or the memory cache measures nothing.
- **Robolectric's native runtime can abort the test process** (SIGABRT, `JniConstants: Class not found: java/nio/…Buffer`, on a pool thread): seen 2026-11-28 in `DedupScannerTest` with one added test that needed no decoding, intermittent, root cause not found. Keep tests that do not decode out of `@GraphicsMode(NATIVE)` classes (`DedupScanCacheTest` uses the in-memory fakes); a run that ends after a few seconds with exit 134 ran no tests, so its old results prove nothing.
- **Storage access in Robolectric**: on Android 11+ `Environment.isExternalStorageManager()` throws inside the framework (whatever app-op or uid is set), so the app sees no access. A test that needs it runs on Android 10 (`@Config(sdk = [Build.VERSION_CODES.Q])`) with `WRITE_EXTERNAL_STORAGE` granted (see `AppNavigationTest`).
- **"Does this label fit?" needs real text measuring**: in the default graphics mode Robolectric does not measure text, and `hasVisualOverflow` is true for any short label (its paragraph is laid out at the full width allowed). Use `assertTextFits` (`TextFits.kt`) under `@GraphicsMode(NATIVE)` on the test alone.
- **`runBlocking` on the main thread in a Robolectric test can hang for good**: a settings (DataStore) write can wait for the main thread it blocks. Use `onMain` (`AppNavigationTest`), which keeps the queue running. If a run hangs, take `jstack <pid>` of the `GradleWorkerMain` process before stopping it.
- **A test run whose build failed leaves the old result files**: read the Gradle output (`e:` lines), not only `build/test-results` XML, before believing a pass or a failure.
- **A second gesture beside a drag** (the card's long press, 2026-12-11): consuming the pointer's release cancels a running `detectDragGestures` (the swipe springs back), and waiting for the down in the `Initial` pass hands that same down to `awaitLongPressOrCancellation`, which cancels when a child (a video's tap area) took it. Wait in the main pass, consume nothing that moves, let go past the touch slop (`FolderMenuUi.kt`).
- **Taps outside a menu in Robolectric**: the test rule injects into the screen's window, so a `DropdownMenu` never sees an outside tap; give the touch to its `PopupLayout` window, as Android does (`CardFolderMenuTest.tapOutsideTheMenu`).
- **A text field in a dialog never comes to rest in tests** on a screen wider than 320 dp (`AppNotIdleException`): the dialog's window is measured twice, at 320 dp and at its final width, and the field answers each new width with another layout. Whether a phone does the same is not known. Give the dialog `usePlatformDefaultWidth = false` and a padding (see `OptionDialog`).
- **Compose resources are not Android's strings**: `\"` and `%%` are shown as written. Write `"` and `%` plainly; `\\` does give one backslash.
- **The application id is provisional** (`org.rafee_m.photo`). Remind the owner to finalise it before any F-Droid submission.

## Cloud container notes (not part of the repo)

- No Android SDK is preinstalled: run `scripts/setup-android-sdk.sh` once per container.
- Maven Central rate-limits the container network (random 404/429). The owner approved a **container-local** workaround; the `setup-android-sdk` skill has the exact steps. Never add the mirror to files in the repository.
- No emulator (no KVM). UI is verified with Robolectric tests and Roborazzi screenshots.

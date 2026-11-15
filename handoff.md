# Handoff

Everything a new session needs to start working. Last updated 2026-11-15, after the performance review and CI/CD rework.
This file is a map: it points to the detailed docs instead of repeating them. Keep it current when the state, the to-do list or a command changes.

## Contents

- [1. Start-of-session prompt](#1-start-of-session-prompt)
- [2. Where things stand](#2-where-things-stand)
- [3. Documents and what each is for](#3-documents-and-what-each-is-for)
- [4. Where the code is](#4-where-the-code-is)
- [5. Build, test, lint](#5-build-test-lint)
- [6. Cloud container setup](#6-cloud-container-setup)
- [7. F-Droid constraints](#7-f-droid-constraints)
- [8. Working rules (short form)](#8-working-rules-short-form)
- [9. To check on a device](#9-to-check-on-a-device)
- [10. Upcoming to-do](#10-upcoming-to-do)
- [11. Known issues and follow-ups](#11-known-issues-and-follow-ups)

## 1. Start-of-session prompt

Copy this into a new session, then replace the last line with the task.

```text
You are continuing work on the photo-organizer Android app (Kotlin Multiplatform, Compose, F-Droid).

Before doing anything:
1. Read CLAUDE.md, then handoff.md (state, to-do, known issues), then the top entry of CHANGES.md.
2. Use SUMMARY.md to find files and the "how to change" recipes; read only the project.md sections the task touches.
3. Set up the container: run scripts/setup-android-sdk.sh. If Maven Central returns 404/429, apply the
   container-local mirror from the setup-android-sdk skill (approved by me; never commit it).
4. Run scripts/verify.sh once to get a green baseline and note the release APK size.
5. Restate the task and what "done" means. Ask me only what the docs and code cannot answer.
6. Plan in short numbered steps, one step = one commit.

While working:
- Think, act, prove. Smallest correct change; tests first for logic and bug fixes; never weaken a test.
- Before each commit: scripts/verify.sh green, lint categories compared with the baseline, release APK size noted,
  recorded screenshots looked at, SUMMARY.md / CHANGES.md (and handoff.md if state or to-do changed) updated.
- Commit as Rafee-M <69535896+Rafee-M@users.noreply.github.com>, unsigned, no AI attribution; push to the session branch.
- Report what was verified, what could not be (no device in the cloud), and the next step.

Task: <describe the task here>
```

## 2. Where things stand

- **Done:** milestones 0–4 of `project.md`. The organizer works end to end: session list, custom picker, swipe screen (four gestures and buttons, undo, preview strip, re-sort), target-folder tray (chips or grid, tap or drag), review screen, apply (permanent delete, verified move, stop, retry failures).
- **Not built:** settings (placeholder screen), deduplicator (placeholder screen), recycle bin (postponed by the owner).
- **Performance review done** (2026-11-15): findings, fixes, next steps and rules in `docs/performance.md`. The biggest cause of the slowness seen on the phone was the **debug** APK; install the **benchmark** APK from CI instead (`docs/ci.md`).
- **Quality:** 124 tests, detekt and Android Lint clean, release APK 1,746,434 bytes (`classes.dex` 2,935,688 bytes; compare dex size, the APK file is padded). CI: one workflow, see `docs/ci.md`.
- **Never run on a device yet.** See [section 9](#9-to-check-on-a-device).
- **Branch:** `claude/android-photo-organizer-plan-986zd9`, open pull request `UpperPanda1/photo-organizer#1`. Cloud commits are unsigned; the owner re-signs them (`docs/resign-commits.md`).

## 3. Documents and what each is for

| File | Read it for | Update it when |
|---|---|---|
| `CLAUDE.md` | Rules, commands, conventions, pitfalls already hit | Commands, rules or pitfalls change |
| `handoff.md` (this file) | State, start prompt, to-do, things to check | State, to-do or known issues change |
| `CHANGES.md` | What each session did, why, how it was verified; newest first | Every session (append to that session's entry) |
| `SUMMARY.md` | What every file does (§2–§8); how to change things (§9); swiper settings list (§9.16); organizer "where to change what" (§9.17) | Any file is added, removed or changes role |
| `project.md` | The spec: goals, decisions (§2), feature design (§4), technical design and performance rules (§5), milestones (§9) | Scope or a design decision changes |
| `docs/plans/` | Per-milestone implementation plans | A new milestone is planned |
| `docs/resign-commits.md` | Re-signing cloud commits with the owner's GPG key | — |
| `docs/performance.md` | Performance findings with evidence, what was checked, next steps, rules for future work | After a performance change or measurement |
| `docs/ci.md` | What CI runs, which APK to install, optional shared test signing key | When the workflow changes |
| `fastlane/metadata/android/en-US/` | F-Droid listing text and changelogs | Features, permissions or `versionCode` change |
| `.claude/skills/` | Procedures: `setup-android-sdk`, `verify-build`, `add-module`, `update-docs`, `performance` | A procedure changes |

## 4. Where the code is

Full file-by-file table: `SUMMARY.md` §2–§5. In short:

| Path | Contents |
|---|---|
| `app/` | `MainActivity`, `PhotoApp` (shared objects, image loader), `StorageAccess.kt` (permission), `navigation/` (destinations, back stack, screen transition), manifest, all Robolectric and screenshot tests (`src/test`), golden images (`src/test/screenshots`) |
| `core/session/` | Pure-Kotlin rules: `SessionEngine` (decide, skip, undo, re-sort, remove), `SortOrder`, models |
| `core/data/` | Room database (`schemas/` = exported schema per version), `SessionStore`, `FolderStore`, `LiveSession(s)` (shared in-memory session, batched saving), `MediaLibrary` (MediaStore + folders), `FileOperations` (delete/move) |
| `core/designsystem/` | `PhotoTheme`, fallback palette, folder colours |
| `feature/home/` | Home screen |
| `feature/organizer/` | Organizer screens and ViewModels: `sessions/`, `picker/`, `swipe/`, `folders/`, `review/`; `SwiperConfig` (all future settings); `OrganizerRoutes.kt` (entry points used by navigation) |
| `build-logic/` | Convention plugins `photo.kmp.library`, `photo.kmp.compose`, `photo.room`, `photo.detekt` |
| `gradle/libs.versions.toml` | Every version and the app identity (application id, version code/name, SDK levels) |
| `config/` | detekt and Android Lint rules |
| `scripts/` | `verify.sh` (the gate), `setup-android-sdk.sh` |
| `.github/workflows/` | `ci.yml`: the only workflow — `verify.sh` plus the benchmark and debug APK artifacts (kept 14 days); see `docs/ci.md` |

## 5. Build, test, lint

| Purpose | Command |
|---|---|
| Everything (before any commit or claim) | `scripts/verify.sh` |
| Unit and UI tests | `./gradlew :app:testDebugUnitTest` (one class: `--tests '*ApplyTest'`) |
| Pure-logic module tests | `./gradlew :core:session:allTests :core:data:allTests :feature:organizer:allTests` |
| detekt (style, static analysis) | `./gradlew detekt` |
| Android Lint (covers all modules through `:app`) | `./gradlew :app:lintDebug` → `app/build/reports/lint-results-debug.html` |
| Debug APK | `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/` |
| Release APK (R8, unsigned) | `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/` |
| Benchmark APK (release code, debug key: install this to judge speed) | `./gradlew :app:assembleBenchmark` → `app/build/outputs/apk/benchmark/` |
| Re-record screenshots after an intended visual change | `./gradlew :app:recordRoborazziDebug`, then look at the images |

Lint treats warnings as errors. Failure diagnosis table: `.claude/skills/verify-build/SKILL.md`.

## 6. Cloud container setup

1. `scripts/setup-android-sdk.sh` (installs command-line tools, SDK platform, build-tools; writes `local.properties`).
2. Maven Central check and the container-local mirror: `.claude/skills/setup-android-sdk/SKILL.md`. The mirror must never be committed.
3. No emulator or device: UI is verified with Robolectric tests and Roborazzi screenshots only.

## 7. F-Droid constraints

- Free-software dependencies only. No Play Services, Firebase, analytics, ads, crash reporters.
- No `INTERNET` permission. Coil has no network module on purpose.
- No binaries in the repository; everything builds from source with Gradle. The bundled SQLite driver is avoided (Android's own SQLite is used).
- Dependency-info block disabled in the APK (`app/build.gradle.kts`).
- "All files access" must be justified in the listing (already in `full_description.txt`). Re-check the current F-Droid inclusion policy before submission.
- **The application id `org.rafee_m.photo` is provisional** and cannot change after the first F-Droid release. Decide it before submitting (`gradle/libs.versions.toml` → `app-applicationId`).
- Each release: raise `app-versionCode`, set `app-versionName`, add `fastlane/.../changelogs/<versionCode>.txt`.

## 8. Working rules (short form)

Full rules in `CLAUDE.md`. Summary:

- Plan first, one step per commit; full gate before each commit.
- Smallest correct change; create a module, dependency or abstraction only when its first user exists.
- Tests first; a bug fix starts with a failing test, and check the test fails without the fix.
- Look at every screenshot you record.
- Battery and performance rules (`project.md` §5.6) are requirements.
- Declare a permission only with the feature that uses it.
- Report real output; say what was not verified.

## 9. To check on a device

Use the **benchmark** APK (CI artifact `photo-organizer-benchmark-apk`, `docs/ci.md`), not the debug one, and a folder of **copies**: deletes are permanent. The first start after installing is the slowest (the start-up profile is compiled in the background afterwards).

1. **Back transition:** back gesture and back arrow both give a short cross-fade, no "zoomed out" screen.
2. **Permission:** "Allow access" opens the system all-files-access page; returning grants it (Android 8–10: normal dialog).
3. **Picker:** storage roots, folders, SD card listed; ticking folders and single photos; Start creates a session.
4. **Swiping:** right keep, left delete, up skip, down undo; buttons do the same; next card appears instantly; haptics feel right.
5. **Folders:** add a folder, tap a tile, drag a photo onto a tile, edge scrolling in the chip row, page flip in the grid.
6. **Persistence:** kill the app mid-session; reopening resumes at the same photo with decisions kept.
7. **Review and apply:** decisions grouped correctly; Apply moves and deletes the right files; gallery app shows the result; a move to an SD card works.
8. **Performance:** start-up (cold, after a day); a folder with thousands of photos: picker listing time, scan time, swipe smoothness, review-grid scrolling (thumbnails now come from the system cache), memory. Compare with the notes in `docs/performance.md` §3.

Record findings in `CHANGES.md`; turn each problem into a failing test before fixing it.

## 10. Upcoming to-do

In order (milestones from `project.md` §9):

1. **Device check** ([section 9](#9-to-check-on-a-device)) and fixes from it.
2. **Performance follow-ups** (`docs/performance.md` §4): app-specific baseline profile and startup/jank benchmarks on an emulator in CI; only then the smaller items listed there, each measured.
3. **CI/CD**: optionally add the `TEST_SIGNING_KEYSTORE` secret (`docs/ci.md`); decide the release signing key before release APKs on GitHub Releases.
4. **Milestone 5, settings:**
   - Store `SwiperConfig` (DataStore, added then) and pass it to `SwipeRoute`; every option is already listed in `SUMMARY.md` §9.16.
   - General settings: theme, dynamic colour.
   - Target folders: remove, rename, reorder, colour (removing must clear pending moves in sessions).
   - Quick-settings sheet on the swipe screen (`project.md` §4.6).
5. **Recycle bin**, if the owner wants it back (decision in `project.md` §2).
6. **Organizer polish:** full-screen zoom and video playback (`project.md` §4.3), folder drop overlay and "More…" list for many folders (§4.4), first-run gesture tutorial, excluded folders.
7. **Milestones 6–7, deduplicator:** exact duplicates with a hash cache, then similar photos and burst mode (`project.md` §3.4, §4.8).
8. **Milestone 8, release:** accessibility pass, baseline profile and benchmarks, final application id, F-Droid submission.

## 11. Known issues and follow-ups

- `BackHandler` in the picker is deprecated in favour of `NavigationEventHandler`; switch when touching the picker.
- Tests use the deprecated `createComposeRule`; migrate to the `v2` API in one sweep (its test dispatcher queues work, so some tests need explicit waits).
- Review regrouping is O(items) on the main thread per change; measure with a large session before optimising.
- A single Robolectric native-graphics abort (SIGABRT) was seen once locally; not reproduced. If CI flakes this way, re-run before investigating.
- Tray style and collapsed state are remembered only per screen until settings exist.
- System thumbnails (`MediaThumbnail`) are tested against a fake MediaStore only; check them on a device (videos, SD card, a file MediaStore has not indexed yet).
- Without the `TEST_SIGNING_KEYSTORE` secret each CI APK has a new signature: uninstall before installing a newer one (this deletes the app's sessions).
- The release APK file size barely moves with code changes (AGP pads it); record `classes.dex` size.

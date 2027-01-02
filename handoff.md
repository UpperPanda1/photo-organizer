# Handoff

Everything a new session needs to start working. Last updated 2027-01-02, after **Batch tools → Tags** was built, rules, writing and screen, with two fixes to Remove metadata (`CHANGES.md` 2027-01-02, both entries). Before that: **Batch tools → Remove metadata** built as a whole, and Rename learned to leave single photos out (`CHANGES.md` 2026-12-31, both entries); a second review of the rename tool (engine, screens, roadmap) and four fixes from it (`CHANGES.md` 2026-12-29); a review of the whole app and the mark for saved search folders that are gone (`CHANGES.md` 2026-12-26, both entries); steps 3 to 5 of the batch tools plan (the whole rename tool with its screens, 2026-12-24), and Swipe & Organize sorting photos copied from a camera by the day they were taken. Before that: an audit of the whole app and nine fixes from it (`CHANGES.md` 2026-12-23), all on branch `claude/determined-hawking-2blu8x`. Before that: the swipe card's long-press folder list (branch `claude/gallant-ride-4or2z1`, 2026-12-11) was reviewed and merged with `main`, which had the 2026-11-30 work (predefined search locations, a few Find Duplicates fixes, a clearer Skip in the organizer's folder step); both are in `CHANGES.md`. Before that: Find Duplicates was built 2026-11-26/28 (branch `claude/deduplicator-plan`: plan, build in 16 commits, an adversarial review's fixes, a UI consistency check); its design and review history are in `CHANGES.md`.
This file is a map: it points to the detailed docs instead of repeating them. Keep it current when the state, the to-do list, a command or a lesson changes.

## Contents

- [1. Start-of-session prompt](#1-start-of-session-prompt)
- [2. Why the prompt says what it says](#2-why-the-prompt-says-what-it-says)
- [3. Where things stand](#3-where-things-stand)
- [4. Documents and what each is for](#4-documents-and-what-each-is-for)
- [5. Where the code is](#5-where-the-code-is)
- [6. Build, test, lint, measure](#6-build-test-lint-measure)
- [7. Cloud container setup](#7-cloud-container-setup)
- [8. CI](#8-ci)
- [9. F-Droid constraints](#9-f-droid-constraints)
- [10. Working rules (short form)](#10-working-rules-short-form)
- [11. To check on a device](#11-to-check-on-a-device)
- [12. Upcoming to-do](#12-upcoming-to-do)
- [13. Known issues and risks](#13-known-issues-and-risks)

## 1. Start-of-session prompt

Copy this into a new session. Its task is what comes next (§12.1); for another one, replace everything from `TASK` on.

```text
You are continuing work on the photo-organizer Android app (Kotlin Multiplatform, Compose, F-Droid).
Repository: https://github.com/UpperPanda1/photo-organizer, branch claude/determined-hawking-2blu8x

BEFORE EDITING
1. Sync: git fetch origin, switch to the branch above, git merge --ff-only origin/<branch>. Confirm HEAD equals the
   remote branch before reading any file: the container may predate the last push.
2. Read CLAUDE.md, handoff.md (state, next steps, known issues) and the top entry of CHANGES.md. Find files with
   SUMMARY.md; read only the parts of project.md and of the plans that the task touches. If docs and code disagree,
   the code is the truth: say so and fix the docs.
3. Set up the container: scripts/setup-android-sdk.sh. If Maven Central returns 404/429, apply the container-local
   mirror from the setup-android-sdk skill (approved by me; never commit it).
4. Baseline: handoff.md §3 names the commit its numbers were measured on. If only .md files changed since, use those
   numbers. Otherwise run scripts/verify.sh on the clean tree first, and edit nothing while it runs.
5. Restate the task and what "done" means, and say what I missed or got wrong. Ask me only what docs and code cannot
   answer. If I report something slow, first ask which APK I installed (skill: performance).
6. Plan in short numbered steps, one step = one commit.

WHILE WORKING
- Think, act, prove. Smallest correct change. Tests first, and see each new test fail without the change; one that
  passes at once must be shown to fail on a deliberately broken version. Never weaken a test.
- Load the project skill that fits (verify-build, performance, swipe-deck, add-module, update-docs) and other
  installed skills where they help. Check official documentation online where a result depends on Android, Compose or
  a file format.
- Every commit: the tests of what it touches, detekt and :app:lintDebug green; new screenshots looked at.
- Before pushing: scripts/verify.sh green on the last code change; tests, lint per category and classes.dex compared
  with the baseline; SUMMARY.md, CHANGES.md and handoff.md (§3, §12, and the task below) up to date.
- Commit as Rafee-M <69535896+Rafee-M@users.noreply.github.com>, unsigned, no AI attribution. Push to the branch
  above; no pull request. Follow the GitHub Actions run to its end: a newer push cancels a running one.
- Report what was verified, what could not be (no phone in the cloud), and the next step.

TASK: the batch tools go on (handoff.md §12.1).
If I put findings from my phone check below, fix those first, each beginning with a failing test.

Tags in HEIC and AVIF, plan step 9b, first half (docs/plans/2026-12-23-batch-tools-plan.md §7.4): photos that have an XMP
   item already. Its new content goes where the old one was when it fits, else into a box at the end of the file, and
   only the item's place and size in the table change. Done when:
   - tags are read, added and removed in such photos, and the Tags screen does it (TagEditor, a TaggedPhoto);
   - all other bytes stay where and as they were; ExifTool reads the tags back, libheif decodes the same pixels;
   - a photo without XMP, damaged or unknown is refused with its reason; random damage never crashes it.

Not in this session: photos without XMP (the table has to grow), fix dates, the recycle bin.
Phone findings: none yet
```

## 2. Why the prompt says what it says

Each line exists because of something that happened, or is the project's working method. Change a line only with a reason of the same kind.

| Prompt line | Reason (evidence) |
|---|---|
| 1. Sync first | 2026-11-15: the container had been cloned before thirteen commits were pushed; the session read milestone-0 code and asked the owner about features that already existed. |
| 2. Code is the truth | Docs are written by hand after each step; stale docs were found twice (`project.md` §8 start prompt, a `PhotoApp` comment contradicted by navigation code). |
| 3. Setup after syncing | The old `setup-android-sdk.sh` could not accept SDK licences on current command-line tools; the first baseline failed until the synced script ran. |
| 3. Mirror | Maven Central rate-limits the container (404/429); approved by the owner, container-local only. |
| 4. Baseline only when the code moved on | The same code gives the same numbers, and the owner skipped the run for that reason on 2026-12-24 and 2026-12-29. The commit in §3 shows whether it is still the same code. |
| 4. Clean tree, nothing edited meanwhile | Editing files while the baseline compiled mixed new tests into it; it had to be stopped, the edits stashed and the baseline rerun. |
| Before pushing: `classes.dex`, not APK size | The release APK file stayed 1,746,434 bytes through several code changes while `classes.dex` grew by 3.4 KB: AGP pads the file. |
| Before pushing: lint per category | `warningsAsErrors` makes any new issue fail CI; comparing categories shows whether a step introduced one. Count with `grep -c '<issue ' app/build/reports/lint-results-debug.xml` (note the space: `<issues` is the root element). |
| 5. Ask which APK | The owner's slowness report came from the debug APK: 20 MB, 64.8 MB of unshrunk dex, no start-up profile, debuggable. Release-like build: 1.75 MB. See `docs/performance.md`. |
| 6. One step = one commit | Lets the owner review and revert single changes. |
| Tests fail first; mutation check | A frame-by-frame test passed at once and turned out to be blind (screen-clipped bounds). Breaking the code on purpose exposed it; the fixed test now catches the break. |
| Load the project skill | Skills hold procedures that `CLAUDE.md` only names (diagnosis table, performance checklist, deck invariants, module recipe, doc checklist). |
| Every commit: its tests, detekt and lint; the full gate before pushing | 2026-11-22: with everything left to the end of the session, two Android Lint errors entered two commits unseen and one commit went in with a failing test (a chained command did not stop on failure). The whole gate takes about 4 minutes after a code change, so it runs once, before the push, as the owner asked on 2026-12-29; lint and the affected tests stay with each commit. |
| Tests fail first (frame timing) | 2026-11-16: the flash after every swipe had been "ruled out" with the Compose test rule, which runs effects before layout and so cannot show the wrong frame a phone draws. The looper-stepping test (`SwipeHandOverTest`) reproduced it at once. |
| The task has "done when" lines | Decides beforehand what the tests must show, and what is not part of the session. |
| Follow the CI run | Workflow mistakes only show on GitHub, or in a review of every path a trigger can take: the first version of the new workflow left same-repository pull requests from branches other than `main` / `claude/**` without any build (fixed 2026-11-16). Each push to a branch with an open pull request used to start four builds; this was found in the run list, not locally. |
| No device in the cloud | No KVM: no emulator. UI is verified by Robolectric and Roborazzi only; anything about feel, speed or real storage must be listed as unverified. |

## 3. Where things stand

**Built:** milestones 0–4 of `project.md`. The organizer works end to end: session list, custom picker, swipe screen (four gestures and buttons, undo, preview strip, re-sort), target-folder tray (chips or grid, above or below the photo, tap or drag; a dragged photo becomes a small preview beside the finger), review screen, apply (permanent delete, verified move, stop, retry failures). 2026-11-21: drag hints on the side the drag uncovers; numbered strip that can reopen a decided photo (re-decide, or up = undecided, then back); a photo undecided again goes to its sorted place; folders belong to a session (database version 3), chosen in a second picker step with Skip / Start and "w/o universal"; universal folders (starred) are copied into new sessions; long-press a folder to remove it (its moves become undecided) or drag it to reorder. Performance review done (2026-11-15) and extended (2026-11-16, 2026-11-21): `docs/performance.md`. 2026-11-22: **settings** — main page (theme system/light/dark, wallpaper colours or five palettes, pure black for OLED; Tools; About), Swipe & Organize page (every swiper and new-session option in six groups, reset), Universal folders page; stored in one DataStore file (`core/data/.../SettingsFile.kt`); the theme applies from the first frame and, on Android 12+, also to the splash screen; the home cards' mirrored-corner shape is now on session cards and settings groups too. 2026-11-23: **folder picking** — target folders are chosen with a full-screen multi-select picker like the photo picker (folder step, swipe tray, universal settings); the folder step shows only Universal folders (unticked; Skip includes them all; changes stored with Save) and Selected (picked now: tick, star, remove, drag, sort), no longer the folders of earlier sessions; Settings → Universal folders lists only them with remove and drag handles. 2026-11-24: **⚙ on the session list and the swipe screen** opens Swipe & Organize (no separate quick-settings sheet), the open session follows every change live; keep/delete hints at 70 % height; after the last photo the strip, undo and undo swipe still work; **Image card** settings (file name, date, size, two buttons); **open in another app** (MediaStore entry, chooser) and **full screen** with pinch / double-tap zoom (2× decode, graphics layer); review **Restart**, **sort per group**, **batch selection** (Keep / Delete / Move / Decide later across groups); a card for files that cannot be shown. 2026-11-24 (second session): the picker's ⇅ (end of the breadcrumb) orders only its list (name, date changed, size), a session starts in Settings → Starting order; thumbnails everywhere come from the system (Android 8–9: stored ones, read only), else the EXIF thumbnail, else the file, at most four at once and cancelled when scrolled away, nothing written by the app; optional picker thumbnails (Settings → New sessions, off by default). 2026-11-25: **video playback** (Media3 ExoPlayer on a `SurfaceView`): a play button on the card plays in place (tap = pause, seek bar, mute, full screen on the same player); nothing loads before the tap; a drag pauses it and shows the still frame. 2026-11-26: review of it: replay after leaving the app at the end, a seek while the player was freed, and a picture the phone cannot decode (sound over a still frame) fixed; the merge with the parallel session checked (nothing lost). 2026-11-26 (quality review): the network-state and wake-lock permissions Media3 had merged in removed; a move into a folder holding the very same file (another spelling of its path) no longer deletes it; removing a folder with thousands of moves takes one pass (19.5 s → 0.06 s for 20,000).

**Also built (2026-12-11, not run on a phone):** long-press the photo on the swipe card for a list of the session's folders (6½ rows: the half row shows the rest scrolls); tapping one moves the photo, like tapping its tray tile, also with the tray hidden. `CHANGES.md` 2026-12-11.

**Also built (2026-11-27/28, not run on a phone):** Find Duplicates, milestones 6–7 — sessions, a scan that runs only while its screen is shown and keeps its results, exact / similar (incl. edited copies) / same-scene sets, "How alike" levels, set page, Compare, delete with a question and a 5-second Undo (each file checked just before), its settings page. Design: `docs/plans/2026-11-26-deduplicator-plan.md`; build order and parameters: `docs/plans/2026-11-27-deduplicator-implementation.md`.

**2026-11-30 (not run on a phone):** Find Duplicates' **predefined search locations** (Settings → Find Duplicates → Where to look: add, remove, reorder; a new scan: picker, where ticking is optional → **Next** → a step listing them unticked, Select all, remove, add, Save → Find duplicates / Skip); results bar **Mark all ↔ Unmark all suggestions**; "Exact copies" summary "Byte-identical files, always found"; settings segments sized to their labels ("Space freed" fits); the bar labels "Accept suggestions" / "Mark all suggestions" shrink to fit instead of being cut. Organizer folder step: **Skip** (nothing ticked) now starts a session without folders, no longer every universal folder; **Select all / Unselect all** on each list's bar. `ColumnReorder` and `SectionBarLayout` moved to `:core:designsystem`.

**Also built (2026-12-23/24, not run on a phone):** **Batch tools → Rename**, complete: the rules (`:core:batch`), carrying them out (`:core:data` `BatchRenamer`, `RenameLibrary`; database version 6) with undo and resume after a killed app, and the screens (`:feature:batch`): starting points, a pattern with words and their options, find and replace, order, numbering, live preview, Stop, Undo also later. Decisions, marks and scan results follow each renamed photo. Plan: `docs/plans/2026-12-23-batch-tools-plan.md`.

**Also built (2026-12-31, not run on a phone):** **Batch tools → Remove metadata**, complete for JPEG, PNG, WebP, HEIC and AVIF: location only, everything or chosen kinds and hidden videos; clean copies (one folder or beside; same names, or new ones by the whole rename form) or the originals replaced after a question; what each photo holds is shown before, a tap leaves a photo out; every written file is read again and checked. Rules: `:core:batch` `metadata/`; writing: `:core:data` `BatchCleaner`, `AndroidMetadataFiles`; screen: `:feature:batch` `clean/`. Design: the plan's §6.2.

**Also built (2027-01-02, not run on a phone):** **Batch tools → Tags**, for JPEG, PNG and WebP: every tag on the picked photos with what becomes of it, tags used before, what each photo gets and loses shown first; written into the photos as safely as Remove metadata writes; exact Undo on the result. Rules: `:core:batch` `TagEditor`; writing: `:core:data` `BatchTagger`; screen: `:feature:batch` `tags/`. Design: the plan's §6.3.

**Not built:** tags in HEIC, MPEG-TS / MPEG-PS video (`.mts`, `.mpg`: "can’t be played"; owner 2026-11-26: not for now), folder library (rename, colours), Find Duplicates' excluded folders, editable preferred-folder list, home-card summary and similar videos, recycle bin (postponed by the owner), app-specific baseline profile and benchmarks (need an emulator).

**Numbers to compare against** (2027-01-02, `claude/determined-hawking-2blu8x`, from `scripts/verify.sh` in the cloud container, **measured on commit `ce5c06a`**; still valid when `git diff --stat ce5c06a HEAD -- . ':!*.md'` prints nothing):

| Measure | Value | How to get it |
|---|---|---|
| `scripts/verify.sh` | green | — |
| Tests | 1097, 0 failing (655 in `:app`, 150 in `:core:batch`, 92 in `:core:dedup`, 40 in `:core:session`, 17 in `:feature:batch`, 31 in `:feature:dedup`, 61 in `:feature:organizer`, 21 in `:core:designsystem`, the rest in the other modules) | test-result XML count, or `scripts/report-metrics.sh` (CI prints it) |
| Android Lint | 0 issues in every category | `grep -c '<issue ' app/build/reports/lint-results-debug.xml`, or `scripts/report-metrics.sh` |
| Release `classes.dex` | 4,923,064 bytes (+83,844 with the Tags tool) | `unzip -lv app/build/outputs/apk/release/*.apk \| grep classes.dex`, or `scripts/report-metrics.sh` |
| Release APK file | 2,867,605 bytes, unsigned (padded; not a useful change metric) | `ls -l app/build/outputs/apk/release/` |
| Start-up profile in release APK | present (`assets/dexopt/baseline.prof`, libraries only) | same `unzip -lv` |
| CI | green on the branch head; about 12 min cold, about 1.5–2 min with the saved Gradle cache | Actions tab |

**Never run on a device yet.** The owner has so far tried only the debug APK. See [section 11](#11-to-check-on-a-device).

**Branch:** `claude/determined-hawking-2blu8x` (2026-12-23 to 2027-01-02, from `main` at `7ff5628`): the audit's fixes, steps 1 to 9a of the batch tools plan and the reviews of 2026-12-26 and 2026-12-29, not merged yet. Before it, `claude/fix-results-write-lock-init` (2026-12-12, from `main` at `087fd2f`): the Find Duplicates write lock declared before the screen's first work (`main`'s CI after pull request 7 failed on it); its pull request takes it into `main`. Before it, `claude/fix-flaky-results-test` (2026-12-12, from `0923503`): the write order and the results tests' waits; pull request 7 took it into `main`. Before that, `claude/gallant-ride-4or2z1` (2026-12-11/12): the card folder list in two commits on `91b2663`, then `main` merged into it on 2026-12-12 (`main` then held `claude/wizardly-davinci-gb5stc`, the 2026-11-30 work, through pull request 5); pull request 6 took it into `main`. The earlier branches: `claude/wizardly-davinci-gb5stc` (2026-11-30), `claude/deduplicator-plan` (2026-11-26 to 2026-11-28; the owner merged it as `91b2663`, "Intial deduplicator implementation") and `claude/busy-carson-mpjwll` (merged into `main`). Cloud commits are unsigned; the owner re-signs them (`docs/resign-commits.md`).

## 4. Documents and what each is for

| File | Read it for | Update it when |
|---|---|---|
| `CLAUDE.md` | Rules, commands, conventions, pitfalls already hit | Commands, rules or pitfalls change |
| `handoff.md` (this file) | Start prompt and its reasons, state, numbers to compare against, to-do, risks | State, to-do, known issues or a lesson change |
| `CHANGES.md` | What each session did, why, how it was verified; newest first | Every session (append to that session's entry) |
| `SUMMARY.md` | What every file does (§2–§8); how to change things (§9); swiper settings (§9.16); organizer "where to change what" (§9.17) | Any file is added, removed or changes role |
| `project.md` | The spec: goals, decisions (§2), feature design (§4), technical design and performance rules (§5.6, now nine), quality and CI/CD (§6), milestones (§9) | Scope or a design decision changes |
| `docs/performance.md` | Performance findings with evidence, what was ruled out, what needs a device, next steps, rules for future work | After a performance change or measurement |
| `docs/ci.md` | What CI runs and when, which APK to install, the optional shared test signing key, what CD is missing | When the workflow changes |
| `README.md` | The project's front page: pitch, badges, screenshots, features, download, building | Features, permissions, version (redraw badges: `scripts/readme-badges.py`) or screenshots change |
| `RELEASE.md` | The release to-do list, store files, signing key and secrets, publishing a version, the F-Droid recipe draft, fixes if F-Droid's build differs | A release step, the signing choice or F-Droid's rules change |
| `docs/plans/` | Per-milestone implementation plans | A new milestone is planned |
| `docs/resign-commits.md` | Re-signing cloud commits with the owner's GPG key | — |
| `fastlane/metadata/android/en-US/` | F-Droid listing text and changelogs | Features, permissions or `versionCode` change |
| `.claude/skills/` | Procedures: `setup-android-sdk`, `verify-build`, `add-module`, `update-docs`, `performance`, `swipe-deck` | A procedure changes |

## 5. Where the code is

Full file-by-file table: `SUMMARY.md` §2–§5. In short:

| Path | Contents |
|---|---|
| `app/` | `MainActivity`, `PhotoApp` (shared objects created on first use, image loader with system thumbnails), `StorageAccess.kt` (permission), `navigation/` (destinations, back stack, screen transition), manifest, all Robolectric and screenshot tests (`src/test`), golden images (`src/test/screenshots`) |
| `core/session/` | Pure-Kotlin rules: `SessionEngine` (decide, skip, undo, re-sort, remove), `SortOrder`, models |
| `core/data/` | Room database (`schemas/` = exported schema per version), `SessionStore`, `FolderStore`, `LiveSession(s)` (shared in-memory session, batched saving), `MediaLibrary` (MediaStore + folders), `FileOperations` (delete/move), `BatchRenamer` (batch rename with journal, undo, resume), `BatchCleaner` (removing metadata, each file checked), `BatchTagger` (tags, with an exact undo) |
| `core/batch/` | Pure-Kotlin rules of the batch tools. Rename: patterns, order, numbers, clashes, what belongs together, safe order of steps, the way back. `metadata/`: what a photo tells, the same photo without it, and with other tags |
| `feature/batch/` | Batch tools: `tools/` (their list, the last rename), `rename/` (form, preview, dialogs, view model), `RenameRunner` (progress and result), `clean/` (Remove metadata), `tags/` (Tags) |
| `core/dedup/` | Pure-Kotlin deduplicator search: exact stages, pHash and quality, pair search, sets, keeper rules, ORB, `DedupEngine` (all reading, once) and `Grouping` (per choice), marks, the last check before deleting |
| `core/media/` | Showing media for both tools: thumbnails (system thumbnails, EXIF fallback), image models, size/date formatting, zoom math |
| `core/designsystem/` | `PhotoTheme`, fallback palette, folder colours |
| `feature/home/` | Home screen |
| `feature/settings/` | Settings screen and the app-wide settings (theme, palettes); links to each tool's settings page |
| `feature/dedup/` | Find Duplicates: sessions, results (scan, sets, set page, Compare, delete), its settings page, `DedupConfig`; `DedupRoutes.kt` (entry points used by navigation) |
| `feature/organizer/` | Organizer screens and ViewModels: `sessions/`, `picker/`, `swipe/`, `folders/`, `review/`; `SwiperConfig` (all future settings); `OrganizerRoutes.kt` (entry points used by navigation); `MediaThumbnail.kt` (androidMain: previews from the system's thumbnail cache) |
| `build-logic/` | Convention plugins `photo.kmp.library`, `photo.kmp.compose`, `photo.room`, `photo.detekt` |
| `gradle/libs.versions.toml` | Every version and the app identity (application id, version code/name, SDK levels) |
| `config/` | detekt and Android Lint rules |
| `scripts/` | `verify.sh` (the gate; extra Gradle tasks can be appended), `setup-android-sdk.sh` |
| `.github/workflows/` | `ci.yml` on every push (`docs/ci.md`); `release.yml` for version tags and dry runs (`RELEASE.md` §4) |

## 6. Build, test, lint, measure

| Purpose | Command |
|---|---|
| Everything (before any commit or claim) | `scripts/verify.sh` |
| What CI runs | `scripts/verify.sh :app:assembleBenchmark :app:assembleDebug` |
| Unit and UI tests | `./gradlew :app:testDebugUnitTest` (one class: `--tests '*ApplyTest'`) |
| Pure-logic module tests | `./gradlew :core:session:allTests :core:data:allTests :feature:organizer:allTests` |
| detekt (style, static analysis) | `./gradlew detekt` |
| Android Lint (covers all modules through `:app`) | `./gradlew :app:lintDebug` → `app/build/reports/lint-results-debug.html` |
| Benchmark APK (release code, debug key: **install this to judge speed**) | `./gradlew :app:assembleBenchmark` → `app/build/outputs/apk/benchmark/` |
| Debug APK (slow; for debugging only) | `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/` |
| Release APK (R8, unsigned) | `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/` |
| Release code size | `unzip -lv app/build/outputs/apk/release/*.apk \| grep -E 'classes.dex\|baseline.prof'` |
| Re-record screenshots after an intended visual change | `./gradlew :app:recordRoborazziDebug`, then look at the images |

Lint treats warnings as errors. Failure diagnosis table: `.claude/skills/verify-build/SKILL.md`. With a warm local cache `scripts/verify.sh` takes 1–2 min; after code changes, a few minutes.

## 7. Cloud container setup

In this order:

1. **Sync** the branch with the remote (prompt step 1).
2. `scripts/setup-android-sdk.sh` (installs command-line tools, SDK platform, build-tools; writes `local.properties`).
3. Maven Central check and the container-local mirror: `.claude/skills/setup-android-sdk/SKILL.md`. The mirror must never be committed.
4. Never run two Gradle builds of this project at once (they contend for the same outputs). For a second build, such as comparing with an older commit, use a `git worktree` in the scratchpad.
5. No emulator or device: UI is verified with Robolectric tests and Roborazzi screenshots only.

## 8. CI

Details: `docs/ci.md`. In short:

- One workflow (`ci.yml`), one Gradle run per push: the full gate plus the benchmark and debug APKs as artifacts (kept 14 days). Pull requests are built only from forks, since same-repository pull requests already have the push build's checks.
- The Gradle cache is saved after pushes to any branch (MIT `basic` provider), so a run with unchanged build files takes about 1.5–2 min instead of about 12.
- A newer push cancels the running build of the same branch.
- Optional secret `TEST_SIGNING_KEYSTORE`: one signature for all test APKs, so updates install over each other and keep the app's data. Not set yet.
- `release.yml` (2026-12-12, `RELEASE.md` §4): on a tag `v<versionName>` it builds the unsigned release APK twice (must match), signs it with apksigner 34, runs F-Droid's `apksigcopier compare` and publishes it; dry runs from the Actions tab or a pull request into `main` that changes a build file. Needs the four `RELEASE_*` secrets for a real release.
- Not set up: device tests and benchmarks on an emulator.

## 9. F-Droid constraints

- Free-software dependencies only. No Play Services, Firebase, analytics, ads, crash reporters.
- No `INTERNET` permission. Coil has no network module on purpose.
- No binaries in the repository; everything builds from source with Gradle. The bundled SQLite driver is avoided (Android's own SQLite is used). Keystores stay out of the repository (`.gitignore`).
- Dependency-info block disabled in the APK (`app/build.gradle.kts`).
- "All files access" must be justified in the listing (already in `full_description.txt`). Inclusion policy re-read 2026-12-12 (`CHANGES.md`).
- **The application id `org.rafee_m.photo` is provisional** and cannot change after the first F-Droid release. Decide it before submitting (`gradle/libs.versions.toml` → `app-applicationId`).
- Each release: raise `app-versionCode`, set `app-versionName`, add `fastlane/.../changelogs/<versionCode>.txt`, redraw the README's badges (`python3 scripts/readme-badges.py`).

## 10. Working rules (short form)

Full rules in `CLAUDE.md`. Summary:

- Plan first, one step per commit. Each commit: its tests, detekt and lint; the full gate before pushing.
- Smallest correct change; create a module, dependency or abstraction only when its first user exists.
- Tests first: a bug fix starts with a failing test, and every new test is seen to fail without its change (mutation check when it passes at once).
- Look at every screenshot you record.
- Battery and performance rules (`project.md` §5.6) are requirements. Judge speed only on the benchmark APK. Previews use `thumbnailModel`; full-size views use `imageModel`.
- Declare a permission only with the feature that uses it.
- Report real output; say what was not verified. A performance claim needs a failing test, a benchmark or a named device measurement.

## 11. To check on a device

Use the **benchmark** APK (CI artifact `photo-organizer-benchmark-apk`, `docs/ci.md`), not the debug one, and a folder of **copies**: deletes are permanent. The first start after installing is the slowest (the start-up profile is compiled in the background afterwards).

1. **Back transition:** back gesture and back arrow both give a short cross-fade, no "zoomed out" screen.
2. **Permission:** "Allow access" opens the system all-files-access page; returning grants it (Android 8–10: normal dialog).
3. **Picker:** storage roots, folders, SD card listed; opening a folder clears the old list at once and starts at the top; ticking folders and single photos; Start creates a session.
4. **Swiping:** right keep, left delete, up skip, down undo; buttons do the same; next card appears instantly with **no flash of another photo** (fixed 2026-11-16; watch closely, also after Skip and after a folder drop); haptics feel right; with one photo left, Skip is greyed out and a swipe up springs back.
5. **Folders:** add a folder, tap a tile, drag a photo onto a tile, edge scrolling in the chip row, page flip in the grid.
   - **(2026-11-30) Folder step**: with nothing ticked the button says Skip and the session starts with no folders (the tray offers Add); Select all on Universal folders then Start gives every universal folder; Select all ↔ Unselect all per list; on a small phone with large text the bar's buttons sit under its title, nothing cut.
   - **Per session** (2026-11-21, folder step rebuilt 2026-11-23): a new session asks for its folders after "Next"; the folder picker ticks several folders at once and "New folder here" works; the folder step shows only universal (unticked) and newly picked folders, Skip gives no folder (since 2026-11-30; before, every universal folder), Start exactly the ticked ones, Select all / Unselect all per list (2026-11-30; on a 320 dp phone with large text the buttons go under the title); Save appears after a universal change and stores it, leaving without Save does not; a folder added in one session is not offered in the next; an older session still shows all its folders after the update (database upgrade 2 → 3).
   - **Drag handles** (2026-11-23): in the folder step and Settings → Universal folders, dragging the two-bar handle moves the row past the next row's middle; the list does not scroll instead; does it feel right with a thumb? Rows on a small phone with large text put their buttons under the name.
   - **Long press**: highlight and close button; the next tap only hides it; removing a folder with pending moves asks first and returns them to the deck. **Drag after the long press**: the folder follows the thumb and the others make room; the order is kept after reopening the session; dragging to the row's edge scrolls it. Does the long-press time feel right?
5b. **Card folder list** (2026-12-11): hold a finger still on the photo: a light tick and the list opens beside the finger (near the bottom it opens upwards); is the long-press time right? Tap a folder: the photo flies off and counts as moved (top-bar move count; review shows it in that folder). A tap anywhere else, or Back, only closes it (no keep, no skip, a playing video keeps playing). Hold, then drag without lifting: the list closes and the swipe or carry works as before. More than 6 folders: the seventh shows cut in half; does the list scroll smoothly, and does the half row make it clear? Two folders with the same name show their parent folder. With the tray hidden in Settings it still works; a session without folders offers "Add folders". TalkBack: "Move to folder" in the card's actions.
6a. **Strip and hints** (2026-11-21): hint icons appear on the side the drag uncovers; strip thumbnails are larger and numbered; on the last photo the strip scrolls back; tapping a decided thumbnail shows that photo with its faded heart/trash, a swipe changes it and the deck returns to where you were; up makes it undecided again.
   - **Carrying** (2026-11-16): drag a photo up slowly; at about 45 % it becomes a small, see-through preview below-left of the thumb. Is the folder under the thumb always visible? Is the gap big enough for a thumb, and the 45 % line comfortable? Releasing in the photo area after that skips, on the tray off a folder does nothing, on a folder moves (the preview fades out).
   - **Tray at the bottom**: set `trayPosition = TrayPosition.BOTTOM` in `SwipeRoute`'s default config for a test build (no settings screen yet) and repeat downwards.
6c. **2026-11-24, second session:**
   - Picker ⇅ (end of the breadcrumb): each order lists as expected on a large folder; any lag choosing an order in a folder of thousands?
   - Settings → New sessions → Thumbnails when choosing photos: fling a folder of thousands of photos (Android 10+, and an Android 8–9 phone if available); previews appear quickly, scrolling stays smooth, nothing new appears in the phone's storage (the app writes nothing; on Android 10+ the system may cache thumbnails it did not have, as for a gallery app).
   - Strip and review grid flinging: thumbnails scrolled away stop being made (battery; only measurable with a profiler).
6b. **2026-11-24 session:**
   - ⚙ from the session list and from a session; change "Photos loaded ahead", tray layout, strip, card details there and come back: the session shows them at once, same photo, undo still there.
   - Keep/delete hint at 70 % height: comfortable with a thumb?
   - **Quality review (2026-11-26)**: a video plays as before without the network-state and wake-lock permissions (the app's info page lists storage only); set a folder whose name differs only in letter case from where a photo already is (e.g. `dcim` vs `DCIM`, if the phone has such paths) and Apply: the photo stays; remove a folder with hundreds of pending moves from the tray: no pause.
   - **Type (2026-11-26)**: screen titles and home card titles semibold on Android 12+ (variable Roboto) and on 8–11 (fixed weights: shows as Medium or Bold, which one?); a phone with its own system font (Samsung, Pixel's Google Sans) still looks balanced; counters ("1568 left", ♥, video time) do not shift sideways as digits change.
   - **Swipe feel (2026-11-26)**: a short, easy flick sideways and up counts at the new 400 dp/s flick speed (SD Maid-like); a slow drag let go early still springs back; no accidental decisions while just looking (is 400 too easy? the slider goes to 200 and 1600); the hint is full exactly when letting go decides, at 15 % and at 50 % swipe distance; "Same distance up and down" makes skip and undo as short as sideways.
   - Decide the last photo: strip, undo button and a swipe down on "All sorted" bring it back; no flash of the card.
   - Open in another app: the chooser lists viewers/editors, the picked app opens the photo (HEIC, a video, a file on the SD card); Back returns to the session. No extra Recents entry.
   - Full screen: pinch, double tap, drag at the edges; a large HEIC opens quickly (decode time not measured); zoom past 2× looks acceptably sharp?
   - A HEIC photo on Android 8 (no platform decoder) shows "Can't show this file"; HEVC videos show their first frame.
   - **Video playback (2026-11-25)**: tap play on an MP4, an HEVC MOV from an iPhone (also HDR) and an MKV: starts within about half a second without a black flash; tap pauses; seek bar scrubs smoothly both ways and lands on the exact frame; mute; full screen and back keep the position; dragging the card pauses and shows the still frame; a call or unplugging headphones pauses it; the screen stays on only while playing; leaving the app stops it. Check the SurfaceView's square corners on a video that fills the card. Watch battery over a few minutes of playback. (2026-11-26) Leave the app at a video's end, come back, "Play again" starts from the beginning; leave it mid-video, drag the seek bar, play starts there; a video the phone cannot decode (an AV1 file on an older phone, 10-bit HEVC) says "This video can’t be played on this phone." instead of playing sound over the still frame; a camcorder `.mts` says the same (no TS support, by choice); a small drag that springs back leaves the video paused.
   - Review: Restart (asks, then swiping from the first photo), a group's sort menu, long-press selection across groups, the group box on a closed group with hundreds of photos (speed), Keep / Delete / Move / Decide later on the selection, Back ends selecting.
6. **Persistence:** kill the app mid-session; reopening resumes at the same photo with decisions kept.
7. **Review and apply:** decisions grouped correctly; thumbnails sharp enough at grid size (including videos and SD-card files); Apply moves and deletes the right files; gallery app shows the result; a move to an SD card works.
8. **Performance:** cold start (right after install and again a day later); a folder with thousands of photos: picker listing time, scan time, swipe smoothness, review-grid scrolling, memory. Compare with `docs/performance.md` §3.

9. **Find Duplicates (built 2026-11-27/28), on a folder of copies:**
   - Settings → Tools → Find Duplicates, and the home card: session list, New scan → picker ("Choose what to check") → results scan with progress; Stop, leave and come back (continues from saved results); Home during a scan stops it (battery).
   - A second scan of the same folders is fast ("Using N saved results"); a WhatsApp `Sent` copy (hidden folder) is found; a burst in the camera folder is one "Same scene" set; a resized messenger copy is "Similar".
   - Set detail: rows readable at a long folder path (it keeps the end), Keep / Delete / "Delete?", the last kept photo cannot be deleted, Compare zooms both photos together, Not duplicates.
   - Delete: question with counts, 5 seconds with Undo in the bar (Home or opening a set cancels it), progress, outcome; the gallery app no longer shows the deleted files; a photo changed meanwhile is skipped.
   - (2026-11-28, second task) A full-size photo in a `.nomedia` folder (e.g. a backup) and a smaller copy elsewhere: the hidden one is proposed as the keeper and its row shows its real size; after updating from a build before database version 5, only such hidden files are decoded once more.
   - Large library (thousands of photos): scan time first and second run, tapping Keep in a big result stays smooth; memory. (2026-11-28) The progress screen stays smooth during the scan (the hashing left the main thread); note how long the first run's "Same scene" step takes on a camera folder.
   - (2026-11-30) **Predefined search locations**: Settings → Find Duplicates → Predefined search locations: add folders with the picker (no "New folder here"), remove, drag; the row on the settings page names them. New scan: the picker's Next works with nothing ticked; the step lists the saved folders unticked; Select all ↔ Unselect all; Skip (nothing ticked) checks only what was picked; Find duplicates with a ticked folder only; add a folder there, Save, and Settings shows it; leave without Save and it is not kept; Back from the step returns to the picker with its ticks; Back from the results returns to the session list. A saved folder that was since deleted: still listed, the scan finds nothing there (see §13).
   - (2026-12-26) Rename a saved search folder in a file manager and come back: "Folder not found", in the step and in Settings, and it cannot be ticked; named back, it is as before. The same with a folder on an SD card taken out: "Storage not connected".
   - (2026-11-30) Results: Mark all suggestions, then the same button reads **Unmark all suggestions** and puts them back to dashed (exact copies stay marked). Set page on a phone narrower than 411 dp: "Accept suggestions" and "Not duplicates" whole (smaller text if needed). Settings → Find Duplicates → Sort sets by: "✓ Space freed" whole, also with large text.
   - The owner's photo test: are the "How alike" levels, same-scene span and burst rules right on real photos (`docs/plans/2026-11-26-deduplicator-plan.md` §13.2)?

10. **Audit fixes (2026-12-23):**
    - **SD card** (copies only): decide deletes on a card, take the card out, Apply: each photo must fail with "its storage is not connected" and keep its decision; put it back, Apply again: done. The same in Find Duplicates ("not allowed by the system", Try again).
    - Move photos to a card and pull it out right after "Done": they are readable on a computer. Move something larger than the card's free space: "not enough space", nothing hidden left in the folder.
    - Review → Move lists only this session's folders; applying only moves asks "Move", without the red warning.
    - Find Duplicates: a small copy in `DCIM` and the full-size photo elsewhere: the full-size one is "Suggested keep"; two equal copies: the one in `DCIM`.
    - Keep, then Undo as fast as you can: does the ignored tap (180 ms) feel wrong?
    - **Apply checks each file** (copies only): decide deletes and moves on the phone and on an SD card, Apply: nothing is refused that was not touched. Then mark a photo, edit it in another app, Apply: "changed since this session began, left as it is".

11. **Date order (2026-12-24):**
    - Copy a photo from a camera (or one of last year that has no location) to the phone, so that its file is dated today. New session, newest first: it comes at the day it was taken, and the card shows that day.
    - New session on a folder with thousands of messenger photos: how long does "Scanning" show? Back during it stops it at once and stays in the folder.

12. **Batch rename (2026-12-24)**, on copies first:
    - Rename about 20 photos by date and time, then by text and number; look at them in the gallery (order, dates, favourites on Android 12+). Undo from the result, and again a day later from Batch tools.
    - The field with your own keyboard: words inserted between text, backspace after a word (it goes whole), a selection replaced, "Text and number" with "Trip" selected to type over. Swipe typing and suggestions especially: keyboards differ, and no test here has one.
    - The bar with the button disappears while the keyboard is open and returns after it closes, also on Android 8–10.
    - A few thousand photos: how long until the preview shows, and per 1,000 renames; Stop in the middle, Continue. Kill the app in the middle: Batch tools offers Continue and Undo.
    - The same on an SD card; take it out while renaming: "its storage is not connected", then Continue with the card back.
    - (2026-12-29) Type a pattern, go back to the picker, untick something, Next: the pattern is still there. Two folders with the same file names: the preview says which is which. "More options" names what is set there.
    - (2026-12-29) Delete a photo of the batch in a file manager while it runs (a few thousand photos): it stops there, offers Undo and no Continue, and after the undo the rename goes through without it.
    - (2026-12-29) **An SD card on an Android 8 to 10 phone**, if one is at hand: "Nothing was renamed", "not allowed by the system"? Then the same for Apply (§13).
    - (2026-12-31) Tap a row: the photo is left out (its raw file with it), the numbers close up, the bar says how many; tap again. Is it easy to do by accident while scrolling?
    - The dialogs for date, number and old name: does the phone get warm, or a frame counter run, while one is just open (§13)?

13. **Review fixes (2026-12-26)**, on copies:
    - **Names that change places**: rename a folder of photos called 1, 2, 3 … by text and number in the opposite order. Every picture in the app must be the right one straight after, also after a restart and after Undo; then in the gallery. Android 8 to 10 above all: there the system keeps previews by an index that it renews later.
    - Kill the app in the middle of a rename, then Batch tools → **Leave as is**: it asks first, then the card goes and the photos keep the names they have.
    - Names that differ only in ß/ss or in capitals ("Straße 1.jpg", "STRASSE 1.jpg"): the preview gives them different names, and the rename goes through.
    - **A full phone**: fill the storage, then apply deletes, start a session and change a setting. The app stays open; Apply frees space and says if something was not recorded.
    - A small phone with folders in the session: all counts (kept, deleted, moved) can be seen in the swipe screen's bar.

14. **Remove metadata (2026-12-31), on copies first:**
    - Photos from your own phone: a motion photo, one with HDR, a portrait, a screenshot (PNG), a HEIC if the phone makes them; also one from an iPhone and a Samsung if at hand. Everything → clean copies: they look the same (rotation, colours, HDR glow on an HDR screen), and an EXIF viewer shows nothing but rotation.
    - Location only: the map in the gallery is gone, date and camera are still there, a motion photo still moves, HDR still glows.
    - "Can't be cleaned: damaged, or a kind of file this app doesn't know" on a photo that opens fine: please keep that photo, it is a kind of file to learn.
    - Copies in `Pictures/Cleaned` show in the gallery, with **Keep the file's date** at the day of the photo, without it as new. New names by text and number: numbers follow the order shown; a second run goes on counting.
    - Replace originals: asked first; the gallery shows the same photos in the same order; does a **favourite** keep its star? Then Apply in an open session with a decision about a replaced photo: not refused.
    - A few hundred photos: how long until "Removes: …" is on every row, how long per 100 photos, does the phone get warm? Stop in the middle: the finished ones are whole, "Go on with the other …" does the rest.
    - Copies onto an SD card; take it out while running: the rest is listed with "its storage is not connected". Kill the app in the middle: no photo is damaged; is a hidden `.cleaning….part` file left (§13)?
    - TalkBack: a photo's row says its name, what is removed, and whether it is in.

15. **Tags (2027-01-02), on copies first:**
    - Photos from your own phone, a motion photo and one with HDR among them: add two tags. They look the same, the motion photo still moves, HDR still glows; digiKam, Lightroom or Windows' file properties on a computer show the tags. Does the phone's own gallery find them?
    - Undo on the result: the tags are gone again. "You can undo it until you close this" is the only chance (or the row on the page, while the rest is gone on with): is that clear enough?
    - The field with your own keyboard: a comma ends a tag; Done adds it and the keyboard stays for the next; swipe typing and suggestions; "+" at the field's end; the bar with the button comes back when the keyboard closes.
    - Type a tag and tap the main button without "+": it is written too, and every row says so beforehand.
    - Tap a tag that is on some of the photos: added to all, removed, as it was. Is that understood without reading the hint?
    - A folder of thousands: how long until all tags show, does typing stay smooth, how long per 100 photos?
    - A session in Swipe & Organize with decisions about tagged photos: Apply does not refuse them.
    - TalkBack: a tag says on how many photos it is and what a double tap does; a photo's row says what it gets and loses.

Record findings in `CHANGES.md` with the device, Android version and APK; turn each problem into a failing test before fixing it.

## 12. Upcoming to-do

**Next, in this order** (2027-01-02):

| # | Step | Who | Why there |
|---|---|---|---|
| 1 | Phone check on copies, with the benchmark APK: Remove metadata (§11 item 14), Tags (item 15) and renaming (item 12), then Apply and Find Duplicates' delete (items 7, 9, 10) | Owner | Nothing has run on a phone, and three tools write into photos. Photos from real phones are what the cleaner has seen least of |
| 2 | Tags in HEIC and AVIF where a photo has XMP already, then where it has none (plan step 9b) | Next session (§1) | The owner asked for HEIC from the start, and the Tags tool leaves those photos alone. The first half moves nothing in the file (plan §7.4). Samples from phones, without private content, would help |
| 3 | Fix dates (plan step 10; the owner confirmed it on 2026-12-29) | Later | The same code again, so last |
| 4 | Review of all batch tools, figures, docs (plan step 11) | Later | |

**Waiting for the owner's decision:**
- **Recycle bin:** postponed so far. Remove metadata can replace originals since 2026-12-31 (it asks first, and copies are the other choice): now two tools change photos for good, so the bin is worth more than before.
- **Remove metadata, ideas not built:** a Share button on the result (clean copies are often made to be sent), "use another tool on these photos" (plan §5.1), videos as files of their own (the box reader is there; they are large).
- **SD cards on Android 8 to 10** (§13): say it plainly, or build writing through Android's folder access.
- **Application id**, before the first release.

**The rest of the app (audit, 2026-12-23; owner to confirm).** The plan below is sound in content, but it would tag 1.0.0 with nothing ever run on a phone, for an app whose main action deletes photos for good.

| # | Step | Why there |
|---|---|---|
| 1 | Device check, data first: Apply (delete, move, SD card), Find Duplicates' delete, then feel and speed (§11) | The only untested part is the one that can lose photos |
| 2 | Owner's photo test of the deduplicator's levels | All thresholds are provisional |
| 3 | Recycle bin, at least "deleted photos stay N days" (whether the system trash of Android 11+ works without asking each time is still open, `project.md` §5.5) | The one missing safety net. The 5-second Undo exists in Find Duplicates only; Apply has none |
| 4 | RAW + JPEG and motion-photo pairs as one item | Changes what a session item is: cheaper before users have sessions |
| 5 | Application id, signing, screenshots, accessibility pass, then 1.0.0 | Cannot be undone after the first release; 0.x tags for testers until then |
| 6 | Baseline profile and benchmarks on an emulator in CI | Needs CI work, no user is blocked by it; before large UI changes |
| 7 | Tutorial, excluded folders, home cards with state, folder library | Useful, no risk in waiting |
| — | **Batch tools**: the table above; design and the owner's answers in [`docs/plans/2026-12-23-batch-tools-plan.md`](docs/plans/2026-12-23-batch-tools-plan.md) §9 | Owner's request |

In order. The reason for each position is in brackets.

1. **Device check** ([section 11](#11-to-check-on-a-device)) with the benchmark APK, and fixes from it. [Nothing has run on a phone; every later step builds on unmeasured behaviour.]
2. **Performance follow-ups** (`docs/performance.md` §4): app-specific baseline profile and startup/jank benchmarks on an emulator in CI first; the smaller items there only when a measurement points at them. [Gives the numbers that every other performance change must be judged by.]
3. **Release 1.0.0 and F-Droid** (`RELEASE.md` §1): owner decides the application id and how releases are signed, makes the repository public, adds screenshots and the signing secrets, tags `v1.0.0`, then opens the fdroiddata merge request; `TEST_SIGNING_KEYSTORE` for test APKs if wanted (`docs/ci.md`). [Owner decisions and accounts; the repository side is ready.]
4. **Milestone 5, the rest** (settings built 2026-11-22): [Owner decisions first.]
   - Device check of the settings: theme at a cold start (no flash; splash follows the phone's mode, known issue below), palettes and pure black on a real OLED screen, slider feel, universal folders reaching a new session.
   - ~~Quick-settings sheet~~: replaced 2026-11-24 by ⚙ buttons on the session list and swipe screen opening Swipe & Organize; the open session follows changes live.
   - **Then the deduplicator** (milestones 6–7, item 7 below).
   - Identity: proposal 2 (signature shape) done 2026-11-22, proposal 4 (type hierarchy) done 2026-11-26; proposals 1 (home cards show state), 3 (large collapsing top bars), 5 (card-to-screen motion) open, see `CHANGES.md` 2026-11-22.
   - Later (owner, 2026-11-22): settings "keep the screen on while swiping" and "confirm before Apply".
   - Folder library: rename and recolour (the session's tray already removes and reorders).
5. **(was 4) Earlier notes on milestone 5**, kept for reference:
   - Store `SwiperConfig` (DataStore, added then) and pass it to `SwipeRoute`; every option is already listed in `SUMMARY.md` §9.16, including `trayPosition` (folders above/below the photo) and `carryThreshold`. Both are read on every composition, so a change applies at once; `trayStyle` is copied into screen state once (`rememberSaveable`) and needs keying on the config if it should follow a live change.
   - General settings: theme, dynamic colour.
   - Target folders: rename and colour in the library (removing from a session and reordering are built on the swipe screen, 2026-11-21).
   - **Universal folders** (2026-11-21, data built): choose them and their order (`FolderStore.setUniversal`), and whether they go at the start or end of a new session's row (`SwiperConfig.universalPlacement`). Until then no folder is universal and the "w/o universal" buttons change nothing.
   - New strip options: `stripThumbnailDp`, `stripNumbers`.
   - (Quick-settings sheet: replaced by the ⚙ buttons, 2026-11-24.)
5. **Recycle bin**, if the owner wants it back (decision in `project.md` §2).
6. **Organizer polish:** (video playback built 2026-11-25, full-screen zoom 2026-11-24); MPEG-TS / MPEG-PS video if wanted (owner 2026-11-26: not for now; `TsExtractor` / `PsExtractor` in `ExoVideoEngine.mediaSources`, measure `classes.dex`); suggestions from 2026-11-24 not built: tap the photo for full screen, keep the screen on while swiping, a video's length on the card, folder drop overlay and "More…" list for many folders (§4.4), first-run gesture tutorial, excluded folders. Found missing in the 2026-11-26 review (spec §4.3–4.4, §4.10): tap the photo for full screen, the folder overflow (C drop overlay, D "More…" list), RAW+JPEG and motion-photo pairs as one item (deleting a JPEG leaves its `.dng`).
7. **Milestones 6–7, deduplicator: built 2026-11-27/28; predefined search locations 2026-11-30** on branch `claude/deduplicator-plan` (design [`docs/plans/2026-11-26-deduplicator-plan.md`](docs/plans/2026-11-26-deduplicator-plan.md), build order [`docs/plans/2026-11-27-deduplicator-implementation.md`](docs/plans/2026-11-27-deduplicator-implementation.md), adversarial review fixed in commits 17–19). Open: device check (§11 item 9), the owner's photo test of the thresholds, then what the plan's §8 left out (excluded folders, an editable preferred-folder list, home-card summary, recycle bin).
8. **Milestone 8, release:** accessibility pass, final application id, F-Droid submission.

### 12.1 Batch tools: what is next

The order is the table at the top of §12, the next step as a task is in §1. What they need to know:

1. **Leaving photos out** of a rename is built (2026-12-31): `RenameBatch.plan(rule, leftOut)`; a photo counts with its raw file, video and edits.
2. **Tags** are built for JPEG, PNG and WebP, screen and all. For HEIC: `HeifTables.kt` reads the tables; a `TaggedPhoto` (`TaggedFormats.kt`) is what `TagEditor` needs; the plan's §7.4 has the safe way for photos with XMP. The words on the screen that name the formats: `tags_not_supported`.
3. **"Use another tool on these photos"** (plan §5.1): possible now that there are two tools; both take sources and media types (`Destination.Rename`, `Destination.Clean`).
4. **Ideas not built, for the owner to decide:** named templates (now: the last six patterns), a manual order by dragging, renaming the photos of a swipe session.

## 13. Known issues and risks

| Item | Risk | What to do |
|---|---|---|
| Apply refuses a file changed since the session began (2026-12-23), and the session never learns its new size or date | A photo edited meanwhile, also from the card's "Open with", cannot be deleted or moved in that session: only a new session can. An SD card whose times shift (FAT cards, after a time-zone change) could refuse every photo on it | By design the safe side. If it bothers on a phone: let the review show the changed photo and take a new decision |
| A marked photo that another app **renamed** is "gone" at its path, so Apply counts it as deleted although it still exists under its new name (as before) | The count overstates; no photo is lost | Our own batch rename carries the paths along (2026-12-24); for other apps nothing is planned |
| Sessions made before 2026-12-24 keep the date changed for photos copied from a camera (new ones read the date from the photo) | Such a session sorts them by the day they were copied | A new session on the same folder. Correcting old ones would mean opening their photos once: only if it bothers |
| Find Duplicates' "Same scene" leaves out photos the index has no date taken for, also those with a date inside (MediaProvider source, `parseOptionalDateTaken`; not seen on a phone); they are also labelled as having no camera date | Series copied from a camera are not found as one scene | Read EXIF for them in the scan (`CameraData.kt`) and keep it with the saved results; owner to decide |
| Remove metadata: a place that a camera writes only into its maker notes, or that sits in an unknown block behind the picture, is not seen by "Location only" when nothing else in the photo has one (seen with ExifTool on a Pentax and a Casio sample: the home town set in the camera) | The photo counts as "Nothing to remove" and keeps it | By choice (plan §6.2, Limits): else every camera photo would be rewritten. "Everything" takes it |
| Removing metadata in place, and a tag that fits into a photo's spare room, change neither size nor date while "Keep the file's date" is on | A backup or sync program that goes by size and date does not notice: its copy keeps what was removed | The switch turned off. The Tags screen says so; Remove metadata does not yet (the words are for the owner to decide) |
| An original rewritten with the same size and date, and the app killed in the moment before this is recorded (or the phone full) | Find Duplicates keeps that one photo's old scan result and may call it identical to a copy made before | Settings → Find Duplicates → saved scan data, clear. Forgetting it before each photo would cost a database write per photo; not worth it so far |
| Remove metadata: an app killed while a photo is written leaves a hidden `.cleaning….part` file in the target folder; the original is whole | Stray hidden file | The same as for moves (last rows of this table): remove leftovers on the next run; owner to decide |
| Remove metadata: a replaced original may lose its favourite star and get a new entry in the gallery's index (read in MediaProvider's source, not seen) | Favourites | Device check (section 11, item 14); if so, say it in the question before replacing |
| Remove metadata runs only while the app lives, as Apply does | A long run ends with the app; finished photos stay finished | Measure on a device first |
| Batch rename, app killed within the last 200 renames, two photos of exactly equal size and second that just traded names: continuing trades them again | Two look-alike files (an uncompressed burst) have each other's name; nothing is lost | Accepted; a write per rename would avoid it and cost as much as the renames |
| **SD cards on Android 8 to 10**: the storage permission gives write access to the internal storage only, by Android's rules for devices (`CHANGES.md` 2026-12-29 §6); not seen on a phone | Rename, delete and move on a card are refused there ("not allowed by the system"), in the whole app. Nothing is lost | Owner to decide after a look on such a phone: say it plainly before the user starts (small), or ask for the card through Android's folder access and write through it (large: another way to write files, for old phones only) |
| A rename runs only while the app lives, as Apply does (last row of this table) | Leaving the app during thousands of renames can end it; Batch tools then offers Continue and Undo | Measure on a device how long 1,000 renames take first |
| Choices on the rename screen not used yet are lost when Android ends the app in the background (kept otherwise, 2026-12-29) | A long pattern has to be typed again | Store them when the screen stops, if it bothers |
| Renaming a favourite on Android 11 loses the star (the index is bypassed there; kept on 12+ by MediaProvider's source) | Favourites in the gallery app | Said in the tool on Android 11 (2026-12-24). Setting the star again through MediaStore is possible if wanted |
| System thumbnails (`MediaThumbnail`) tested only against a fake MediaStore | Blurry or missing previews on some devices, videos or SD cards | Check on a device (section 11, item 7); the file-decode fallback stays in place |
| CI APKs signed with a new key each run (no `TEST_SIGNING_KEYSTORE` yet) | Updating needs an uninstall, which deletes the app's sessions | Add the secret (`docs/ci.md`) |
| Review regrouping is O(items) on the main thread per change | Lag on very large sessions | Measure with 10 000+ items before optimising |
| Folder tiles report bounds with `onGloballyPositioned` | Work on every scroll frame of the tray | Change only if profiling shows dropped frames (`docs/performance.md` §4) |
| `BackHandler` in the picker is deprecated (`NavigationEventHandler`) | Compiler warning; future removal | Switch when touching the picker |
| Splash screen follows the app's theme only on Android 12+ (`SystemNightMode.kt`); on 8–11 it follows the phone | One light splash before a dark app on an Android 8–11 phone in light mode (or the reverse) | No platform setting exists there; accepted. On 12+ a theme change in Settings restarts the screen once (back stack kept): check on a device |
| `classes.dex` +131 KB from DataStore (with okio and its protobuf reader) | Larger download; no measured runtime cost | Chosen over `SharedPreferences` (main-thread first read, Android-only): `CHANGES.md` 2026-11-22 step 2 |
| Tests use the deprecated `createComposeRule` | Compiler warnings; future removal | Migrate to the `v2` API in one sweep (its dispatcher queues work, so some tests need explicit waits) |
| `OpenElsewhereTest` failed once in a full run (2026-12-31) with `UncaughtExceptionsBeforeTest`, "no such table: folder": Room was still attaching to the in-memory database of an earlier test (`NewSessionRouteTest` or `NewSessionViewModelTest`), which was gone already. Not seen again in another full run and four repeats | Rare CI flake; the app is not concerned | Re-run first. If it recurs, have `NewSessionRouteTest` wait for its view model to end, as `NewSessionViewModelTest` does |
| One Robolectric native-graphics abort (SIGABRT) seen once | Rare CI flake | Re-run before investigating |
| Review selection copies the selected-id set per tap and each group header counts its selected photos per change | Possible lag selecting in a session of tens of thousands | Measure first (device); then per-thumbnail derived state |
| Find Duplicates: a photo already gone when Delete reaches it (removed by another app since the scan) is counted as deleted and its size as freed (deleting a file that is not there is "done", unless its storage is not connected, since 2026-12-23; `ResultsViewModel.deleteNow` counts it) | The outcome overstates "N deleted · X freed" in that rare case; nothing is harmed | Owner, 2026-11-28: noted, maybe later. Count it apart ("1 was already gone") without its size; test in `ResultsDeleteTest` |
| Find Duplicates: the set page shows width × height from MediaStore, which on some Android versions may be the stored, unturned size (portrait shown "4032 × 3024"); hidden-folder files now show the decoded, turned size, so one set can mix both | Cosmetic only: the pixel count and the keeper are unaffected | Owner, 2026-11-28: noted, maybe later. Check a portrait camera photo on a phone first; if it reads wide, swap for `orientation` 90/270 when showing it |
| Robolectric's native runtime aborted the test process (SIGABRT, `JniConstants: Class not found: java/nio/…Buffer`) in `DedupScannerTest` with one added test, 2026-11-28 | Tests silently not run (exit 134 after a few seconds; old results left in place) | Root cause not found (production change ruled out by bisection); the test moved to `DedupScanCacheTest` without native graphics. If it recurs in another class, bisect the same way: one test at a time, 4 runs each |
| Picker top bar on 320 dp with 1.5× text: "✓ Select this folder" leaves the folder's name only "…" (screenshot `organizer_picker_small_large_font.png`; the breadcrumb below still shows it) | Hard to see which folder is open on small phones with large text | Owner to decide: a shorter label ("Select") or an icon there |
| `AppNavigationTest` hung for good twice (2026-11-30, 2026-12-23): `runBlocking` on the main thread around a settings write that was waiting for that thread (thread dump, `CHANGES.md` 2026-12-23 §1). It now uses `onMain`, with a 5 s limit | Should be gone; which step in DataStore needs the main thread was not found, and the hang was rare, so green runs prove little | If another class hangs, take `jstack` of the `GradleWorkerMain` process and use the same helper |
| `ApplyTest.aFailedItemKeepsItsDecisionAndIsRetriedByApplyingAgain` timed out once (5 s wait for Room's thread) during a full `scripts/verify.sh`, 2026-11-24, passed 3 of 3 alone; again in CI of `18258c7` on 2026-12-12 (no app code changed; `ApplyTest.kt:110`, the wait for the apply to finish) | Rare flake under CPU load | Re-run first; if it recurs, make the wait event-driven (a gate in a fake store) rather than raising the timeout |
| Carry gesture tuned without a device (45 % line, 24 dp gap, 0.3 size, 150 ms blend) | Feels off with a real thumb | Section 11, item 5; each is one constant in `SwipeDeck.kt` or a `SwiperConfig` value |
| With the tray at the bottom, a carried photo released in the photo area past the threshold counts as **undo** (down = undo) | Surprise for users of the bottom tray | Ask the owner after a device try; the rule is in `SwipeDeck.kt` `onDragEnd` |
| Collapsed tray and strip remembered only per screen (the starting tray style is a setting now) | Minor annoyance | A remembered state if the owner wants it |
| Release APK file size is padded | Size changes go unnoticed | Track `classes.dex` (section 6) |
| Grid tray: a folder can be reordered only within the page shown | Moving a folder to another page needs a remove and re-add | Ask the owner after a device try; flipping the page mid-drag ends the touch (the dragged tile leaves the screen) |
| Long-press tile gesture (`tileGestures`) replaces `clickable` on folder tiles | No ripple on a tap; tuned without a device | Device check (section 11, item 5) |
| A cross-volume move whose **process is killed** mid-copy leaves a hidden `.<name>.part` file in the target folder (`AndroidFileOperations.publishCopy`; the original is untouched). A copy that fails otherwise cleans up (2026-12-23) | Stray hidden file on the user's storage | Remove leftovers at the next Apply into that folder, or on start; owner to decide |
| Rotating the phone stops a playing video (the player belongs to the screen, not kept across a configuration change) | Minor annoyance | Keep the player in a retained holder if the owner wants it; device check first |
| The video's surface (a `SurfaceView`) has square corners inside the card's rounded ones | Visible only when a video fills the card's corner | Device check (section 11, video item) |
| Libraries can add permissions through manifest merging (Media3 did, 2026-11-25) | Unneeded permissions on the F-Droid page | `PermissionsTest` fails on any; remove with `tools:node="remove"` when unused |
| Card folder list: Robolectric cannot deliver a touch outside a menu the way a phone does; the test gives it to the menu's window directly (`CardFolderMenuTest.tapOutsideTheMenu`, same code path as `PopupLayout.onTouchEvent`) | The real outside tap, and a menu window appearing under a finger that is still down, are unverified | Device check (section 11, item 5b) |
| Unmark all suggestions only acts on suggestions (members proposed as "Delete?"); with Settings → Results → "Mark similar suggestions too" on there are none, so neither Mark all nor Unmark all is offered (as before) | A user with that option on cannot unmark all at once | Owner to decide whether Unmark should also undo the default marks of similar photos |
| The set page's "Accept suggestions" does not turn into "Unaccept" (only the results bar's button does, as asked 2026-11-30) | Minor inconsistency | Ask the owner after a device try |
| A text field in a dialog of the platform's width never comes to rest in tests on screens wider than 320 dp (2026-12-24). The rename dialogs avoid it; "Rename session" (both tools) and "New folder" do not | If a phone does the same: work on every frame while such a dialog is open. It may be the test environment only (its windows ignore the size asked for) | Look on a phone (section 11, item 12). If so, do as `OptionDialog` in `WordOptions.kt` |
| On a full phone a setting, a rename of a session, a folder change or a mark that cannot be stored springs back without a word (2026-12-26; it ended the app before) | The user may wonder why a switch does not stay | One message for all of them (a snackbar needs a host per screen); owner to decide |
| Application id provisional | Cannot change after the first F-Droid release | Decide before submission |
| Swipe & Organize cannot sort a folder hidden by `.nomedia`: the picker shows its photos, the session finds none ("No photos or videos found in your selection.") | Confusing: the photos were just on screen | Walk hidden folders as Find Duplicates does (`DedupListing.hiddenMedia`), or say why; owner to decide |
| RAW + JPEG pairs and motion photos are separate items (spec §4.10): deleting one half leaves the other | Orphaned `.dng` files, space not freed | Decide before 1.0; needs a design (one card, one decision) |
| Apply runs only while the app lives: no foreground service, and gallery apps are told at the end | Leaving the app during a long move to a card can pause or end it (nothing is lost: apply again continues); on Android 8–10 a gallery can show deleted photos until a rescan if the app was killed | Measure on a device; a foreground service only if long moves are common |

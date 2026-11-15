# Changes

A report per working session, newest first. Each entry says what changed, why, how it was verified, and what is still open.

## Contents

- [2026-11-14 — Organizer: sessions, swiping, folders, review](#2026-11-14--organizer-sessions-swiping-folders-review)
- [2026-11-14 — Milestone 0: app shell](#2026-11-14--milestone-0-app-shell)
- [2026-11-14 — Planning](#2026-11-14--planning)

---

## 2026-11-14 — Organizer: sessions, swiping, folders, review

Work in progress; one commit per step. This entry grows with each step.

### Decisions recorded (owner's answers)

| Question | Answer |
|---|---|
| Storage access | "All files access" (`MANAGE_EXTERNAL_STORAGE`), legacy storage permission on Android 8–10 |
| Deletes at Apply | Permanent for now; recycle bin postponed ("might consider later") |
| Database | Room (see step 3 for the compatibility findings) |
| Build mirror | Container-local Maven Central mirror approved again for this session |

### Step 1 — Screen transition

- **Finding** (read from the navigation3-ui 1.2.1 source): `NavDisplay` was used with its defaults, which differ per path — forward and toolbar-arrow back are 700 ms cross-fades, while the system back gesture shrinks the leaving screen to 70 %. That shrink is the "zoomed out" screen seen on a device.
- **Change**: one 220 ms cross-fade (`ScreenTransition` in `AppNavigation.kt`) for forward, back and the back gesture.
- **Test**: `leavingAScreenFinishesWithinTheSharedTransitionTime` — fails with the library defaults, passes with the change.
- **Also fixed**: `scripts/setup-android-sdk.sh` no longer worked on a fresh machine — current Android command-line tools ignore `sdkmanager --licenses`, so Gradle could not download the SDK. The script now installs the platform and build-tools itself.
- **Not verified**: the back *gesture* animation cannot be driven in JVM tests; needs a look on a device.

### Step 2 — Session rules (`:core:session`)

- **Added** a pure-Kotlin module with the swipe-session rules: items and decisions, five sort fields (ascending/descending, seeded random), and `SessionEngine` (decide, skip, undo, review edits, re-sort, preload list, running totals, change hand-over for batched saving). See `SUMMARY.md` §4.4.
- **Efficiency**: counters and sizes are kept incrementally (O(1) per action); finding the next undecided item is one step on a forward pass; re-sorting touches only undecided items. Undo is capped at 50 and never saved.
- **Disk writes**: the engine never writes; it collects the latest state of changed items so a later step can save them in one batch.
- **Review of my own first version** found and fixed one bug before commit: the preload list stopped at the end of the list, so the first skipped photo shown after wrap-round would not have been preloaded (test `upcomingWrapsRoundToSkippedItemsInTheOrderTheyWillBeShown`).
- **Tests**: 15 new, in `core/session/src/commonTest`; first use of module-level host tests, confirmed to run under `scripts/verify.sh`.

---

## 2026-11-14 — Milestone 0: app shell

Plan: [`docs/plans/2026-11-14-milestone-0-scaffold.md`](docs/plans/2026-11-14-milestone-0-scaffold.md)

### Decisions recorded (owner's answers)

| Question | Answer |
|---|---|
| App id | Undecided; `org.rafee_m.photo` for now. Must be final before F-Droid submission. |
| Minimum Android | 8 (API 26) |
| Recycle bin | Keep, with a setting to disable it |
| Folder tray default | Single chip row; multi-row grid as an option |
| Folder drops count as "kept" | Yes |
| Languages | English only |

### Added

- **Build system**: Gradle 9.7.0 wrapper, version catalog, `build-logic` convention plugins (`photo.kmp.library`, `photo.kmp.compose`, `photo.detekt`).
- **`:core:designsystem`**: `PhotoTheme` with wallpaper-based colour on Android 12+ and a fixed green fallback palette.
- **`:feature:home`**: home screen with two tool cards and a settings button.
- **`:app`**: `MainActivity`, Navigation 3 back stack with four destinations, placeholder screen, adaptive + themed launcher icon, manifest without permissions.
- **Tests** (12): home screen behaviour, navigation through the real activity, three screenshot comparisons.
- **Quality**: detekt with formatting, Android Lint with warnings as errors, `scripts/verify.sh`, GitHub Actions workflow.
- **F-Droid**: fastlane metadata skeleton; dependency-info block disabled.
- **Docs**: `SUMMARY.md`, `CHANGES.md`, `CLAUDE.md`; `project.md` updated with the answers.
- **Skills**: `setup-android-sdk`, `verify-build`, `add-module`, `update-docs`.

### Technical choices made during the work

| Choice | Reason |
|---|---|
| Kotlin 2.4.21 + AGP 9.3.3 + Gradle 9.7.0 (not the newest AGP 9.5 / Gradle 9.9) | Highest combination Kotlin 2.4.21 officially supports per the Kotlin compatibility table. |
| `:app` is a plain Android module; shared code in KMP library modules | AGP 9 no longer allows the Android *application* plugin and Kotlin Multiplatform in one module. |
| `compileSdk` 37 | Compose 1.12 requires it. |
| Navigation lives in `:app` | Uses the stable Android Navigation 3 artifact; avoids depending on its multiplatform variant before it is needed. |
| No DI framework, database or settings store yet | Nothing uses them yet; they arrive with the first feature that does. |
| "Newer version available" lint checks disabled | Versions are pinned for compatibility; a new upstream release must not break CI. |
| Lint for library modules runs through `:app` | The KMP Android library plugin has no lint task of its own. |

### Verified

| Check | Result |
|---|---|
| `scripts/verify.sh` (detekt, lint, tests, screenshots, release build) | Passes locally, including a run with caches disabled |
| 12 tests | Pass |
| Tests detect real defects | Confirmed: wiring a card to the wrong screen and changing a corner radius each produced failures |
| Screenshots (light, dark, small screen + 1.5× font) | Inspected by eye |
| Release APK (R8-minified, unsigned) | Builds, ~1.1 MB |
| GitHub Actions run (clean machine, Maven Central, no mirror) | Passed — run 43585835508, about 8 minutes |

### Not verified

- **Nothing has run on a real device or emulator** — this environment has neither. Robolectric tests cover behaviour on the JVM only.
- The **release** build was built but not launched; R8 behaviour at runtime (e.g. restoring the saved back stack) is untested.
- Wallpaper-based colour on a real Android 12+ device, and the launcher icon's appearance.
- That Android Lint really analyses the library modules through `:app` (configured as documented, not proven with a planted issue).

### Environment notes

- Maven Central rate-limits this cloud container's network. With the owner's approval, a **container-local** Gradle init script redirects Maven Central to Google's mirror. Nothing in the repository refers to the mirror; see `CLAUDE.md`.

### Next

Milestone 1 (storage permission flow, media listing, thumbnails), preceded by the three spikes in `project.md` §9.

## 2026-11-14 — Planning

- Analysed SD Maid SE's swiper and deduplicator from source.
- Wrote `project.md` (scope, decisions, feature and technical design, milestones, open questions).
- Added `docs/resign-commits.md`.

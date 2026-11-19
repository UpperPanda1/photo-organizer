# Milestone 0 — Scaffold Implementation Plan

**Goal:** A buildable, tested, linted Android app showing the Material You home screen, with CI, docs and reusable skills, so every later milestone starts from a green baseline.

**Architecture:** Plain Android application module (`:app`) hosting navigation, plus Kotlin Multiplatform library modules (Android target only for now) holding shared UI. Build settings shared through convention plugins in `build-logic`.

**Tech stack (verified against Maven/Gradle metadata on 2026-11-14):** Kotlin 2.4.21 · AGP 9.3.3 · Gradle 9.7.0 (highest pair Kotlin 2.4.21 officially supports) · Compose Multiplatform 1.12.2 · Material 3 1.9.0 · Navigation 3 1.2.1 · Robolectric 4.18 · Roborazzi 1.79.0 · detekt 1.23.8.

**Spec:** [`project.md`](../../project.md) (milestone 0 in §9; answers to §10 recorded in §2).

## Global constraints
- `applicationId` = `org.rafee_m.photo` (provisional; defined in exactly one place: `gradle/libs.versions.toml`).
- minSdk 26, English only, no `INTERNET` permission, no proprietary dependencies.
- Only declare permissions a shipped feature uses (storage permissions arrive in milestone 1).
- No module, dependency or abstraction without a current user of it.

## Out of scope (later milestones)
Storage access, sessions, swiping, target folders, review, settings content, deduplicator, DI framework, database.

## File map
| Path | Responsibility |
|---|---|
| `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` | Project wiring, all versions in one catalog |
| `build-logic/` | Convention plugins: `photo.kmp.library`, `photo.kmp.compose`, `photo.detekt` |
| `config/detekt/detekt.yml`, `.editorconfig` | Lint and formatting rules |
| `core/designsystem/` | `PhotoTheme` (dynamic colour on Android 12+, fallback palette) |
| `feature/home/` | `HomeScreen` with the two tool cards, its strings |
| `app/` | `MainActivity`, `AppNavigation`, destinations, placeholder screen, manifest, icon, tests |
| `.github/workflows/ci.yml` | Lint + tests + screenshots + debug build |
| `scripts/setup-android-sdk.sh` | Installs the Android SDK in a fresh container |
| `.claude/skills/` | Reusable procedures |
| `fastlane/metadata/android/en-US/` | F-Droid listing text |
| `SUMMARY.md`, `CHANGES.md`, `CLAUDE.md`, `project.md` | Documentation |

## Tasks
- [x] **1. Toolchain.** SDK install script; Gradle wrapper 9.7.0; version catalog; `build-logic`; empty `:app` builds. *Proof:* `./gradlew :app:assembleDebug` succeeds.
- [x] **2. Design system.** `PhotoTheme(darkTheme, dynamicColor, content)`; Android actual uses dynamic colour on API 31+, static scheme otherwise. *Proof:* compiles; exercised by task 3–4 tests.
- [x] **3. Home screen.** `HomeScreen(onOpenOrganizer, onOpenDeduplicator, onOpenSettings)`. *Tests first:* both cards and settings button are shown; each click fires exactly its callback.
- [x] **4. Navigation.** Destinations `Home`, `Organizer`, `Deduplicator`, `Settings`; non-home ones show a placeholder with a back arrow. *Tests first:* tapping a card opens its placeholder; back returns home; back stack survives recreation.
- [x] **5. Screenshots.** Light and dark home screenshots recorded and inspected by eye; verified in CI.
- [x] **6. Static analysis.** detekt + formatting + Android Lint with warnings as errors, all clean.
- [x] **7. CI + F-Droid metadata.** Workflow runs the same command as local verification. *Proof:* run is green on GitHub after push.
- [x] **8. Docs + skills.** `SUMMARY.md`, `CHANGES.md`, `CLAUDE.md`, `project.md` answers; skills for SDK setup, verification, adding a module, updating docs.
- [x] **9. Final verification.** Clean full run of the verification command; release build with R8 succeeds.

## Review focus (things no test above forces, checked explicitly)
1. Android 8–11 device: no dynamic colour → fallback palette must be applied, not a crash.
2. Large font scale / small screen: home cards must scroll, not clip.
3. Rotation or process death on a placeholder screen: must return to the same screen.
4. Back from home: must leave the app, not show an empty screen.
5. Release build: R8 must not strip navigation keys (serialised).

## Outcome
All tasks done; see `CHANGES.md` (2026-11-14 — Milestone 0) for what was verified and what was not.
Deviations from this plan: `compileSdk`/`targetSdk` are 37 (Compose 1.12 requires 37); the "back from home leaves the app" check asserts that the app does not intercept Back rather than that the activity finishes (Android 12+ backgrounds the task instead).

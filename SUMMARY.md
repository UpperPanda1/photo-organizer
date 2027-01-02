# Code Summary

What every file is for, and how to change the things you are most likely to change.
Keep this file current: any change that adds, removes or re-purposes a file updates it (see the `update-docs` skill).

## Contents

- [1. What exists today](#1-what-exists-today)
- [2. Project map](#2-project-map)
- [3. Build system](#3-build-system)
  - [3.1 Root files](#31-root-files)
  - [3.2 Version catalog](#32-version-catalog)
  - [3.3 Convention plugins (`build-logic`)](#33-convention-plugins-build-logic)
- [4. Modules](#4-modules)
  - [4.1 `:app` — the Android application](#41-app--the-android-application)
  - [4.2 `:core:designsystem` — theme](#42-coredesignsystem--theme)
  - [4.3 `:feature:home` — home screen](#43-featurehome--home-screen)
  - [4.4 `:core:session` — swipe-session rules](#44-coresession--swipe-session-rules)
  - [4.5 `:core:data` — saved sessions (Room)](#45-coredata--saved-sessions-room)
  - [4.6 `:feature:organizer` — organizer screens](#46-featureorganizer--organizer-screens)
  - [4.7 `:feature:settings` — settings](#47-featuresettings--settings)
  - [4.8 `:core:media` — showing photos and videos](#48-coremedia--showing-photos-and-videos)
  - [4.9 `:core:dedup` — finding duplicates](#49-corededup--finding-duplicates)
  - [4.10 `:feature:dedup` — Find Duplicates](#410-featurededup--find-duplicates)
  - [4.11 `:core:batch` — rules of the batch tools](#411-corebatch--rules-of-the-batch-tools)
  - [4.12 `:feature:batch` — Batch tools](#412-featurebatch--batch-tools)
- [5. Tests](#5-tests)
- [6. Quality tooling and CI](#6-quality-tooling-and-ci)
- [7. Scripts](#7-scripts)
- [8. Documentation and skills](#8-documentation-and-skills)
- [9. How to change things](#9-how-to-change-things)
  - [9.1 App id, version, app name](#91-app-id-version-app-name)
  - [9.2 Android versions supported](#92-android-versions-supported)
  - [9.3 Colours and theme](#93-colours-and-theme)
  - [9.4 Home screen cards](#94-home-screen-cards)
  - [9.5 Text and translations](#95-text-and-translations)
  - [9.6 Add a screen](#96-add-a-screen)
  - [9.7 Add a feature screen to the app](#97-add-a-feature-screen-to-the-app)
  - [9.8 Add a module](#98-add-a-module)
  - [9.9 Add or upgrade a dependency](#99-add-or-upgrade-a-dependency)
  - [9.10 Update screenshots](#910-update-screenshots)
  - [9.11 Lint and style rules](#911-lint-and-style-rules)
  - [9.12 App icon](#912-app-icon)
  - [9.13 Permissions](#913-permissions)
  - [9.14 Screen transition](#914-screen-transition)
  - [9.15 Database schema](#915-database-schema)
  - [9.16 Swiper settings](#916-swiper-settings)
  - [9.17 Organizer: where to change what](#917-organizer-where-to-change-what)
  - [9.18 Rename tool: where to change what](#918-rename-tool-where-to-change-what)
  - [9.19 Remove metadata: where to change what](#919-remove-metadata-where-to-change-what)
  - [9.20 Tags: where to change what](#920-tags-where-to-change-what)

---

## 1. What exists today

Milestones 0–4 of [`project.md`](project.md) (the app shell and the complete organizer), milestone 5's settings, and **Find Duplicates** (milestones 6–7, built 2026-11-27/28, not yet run on a phone).

| Works | Not built yet |
|---|---|
| Home screen with three tool cards and a settings button; Material You colours (fixed green palette on 8–11) | Home card summary for Find Duplicates ("42 duplicates · 310 MB") |
| Settings → Swipe & Organize: every swipe-screen and new-session option, grouped, with reset; universal folders chosen and ordered on their own page | |
| Settings: theme (system/light/dark), wallpaper colours or one of five palettes, pure black (OLED); stored, applied from the first frame | |
| Organizer session list: several sessions, progress, rename, delete | Folder library: rename and recolour folders |
| Custom picker: storage roots, folders (list order: name, date changed or size), tick folders or single photos; photos/videos filter | |
| All-files-access request (storage permission on Android 8–10) | Recycle bin (postponed by the owner) |
| Swipe screen: card deck, four gestures + icon buttons, undo, preview strip, order change mid-session; ⚙ opens the settings; full-screen zoom; video playback on the card and full screen; long-press the photo for a list of folders to move it into | |
| Target folders: chip row or paged grid, tap or drag a photo onto a folder, add folders; remove (long press) and reorder (drag) in the session | Renaming / recolouring folders (folder library) |
| Review: sections per decision and per folder, change any decision | Folder drop overlay and searchable "More…" list for many folders |
| Apply: permanent delete, verified move, progress, stop, failures and retry | |
| Decisions saved in batches; sessions survive app kill and reboot (undo log is not kept) | |
| One short cross-fade for every screen change; back navigation; state survives rotation | |
| Find Duplicates: several sessions; picker for what to check (ticking optional), then the predefined search locations (Settings page; tick, Select all, add, remove, Save in the step); scan with progress, Stop and saved results (continues where it left off); exact copies, similar photos (incl. edited copies) and same-scene sets; "How alike" levels; set page with Keep / Delete, Compare with shared zoom, Not duplicates; Delete with a question and a 5-second Undo, each file checked just before; its own settings page | Excluded folders, an editable preferred-folder list, similar videos |
| Batch tools → Remove metadata: location only, everything or chosen kinds, hidden videos; what each photo holds, shown before; clean copies (one folder or beside; same or new names by the rename rules) or the originals replaced after a question; every file checked after writing; failures listed, the rest can be gone on with | Videos and raw files, sharing from the result |
| Batch tools → Tags: every tag on the picked photos with what becomes of it (added to all, removed, as it is), tags typed or used before, what each photo gets and loses shown before; written into the photos (JPEG, PNG, WebP), exact Undo on the result | Tags in HEIC and AVIF |
| Batch tools → Rename: picker, starting points, a pattern with words (date, time, number, old name, folder, camera, size, type) and their options, find and replace, order, numbering, live preview with files to check, single photos left out with a tap, progress with Stop, result with Undo; the last rename undone or finished later; last choices and patterns remembered; decisions, marks and scan results follow each file | Tags, fix dates |
| Lint, detekt, 1097 tests, screenshot tests, release build, CI | |

## 2. Project map

```
photo-organizer/
├── app/                      Android application: activity, navigation, manifest, icon, all tests
├── core/
│   ├── batch/                Rules of the batch tools: new names, order of renaming, removing metadata, tags (pure Kotlin)
│   ├── data/                 Saved sessions: Room database (schemas/ = exported schema per version)
│   ├── designsystem/         Theme (colours) shared by every screen
│   ├── dedup/                Finding duplicates: exact stages, hashes, pairs, sets, ORB (pure Kotlin)
│   ├── media/                Showing media: thumbnails, image models, size/date formatting, zoom math
│   └── session/              Swipe-session rules: decisions, undo, sorting (no UI, no Android)
├── feature/
│   ├── batch/                Batch tools: their list, the rename, remove-metadata and tags screens, progress and results
│   ├── dedup/                Find Duplicates: sessions, scan, results, sets, delete, its settings page
│   ├── home/                 Home screen
│   ├── organizer/            Organizer screens: sessions, picker, swipe, review (and its own settings page)
│   └── settings/             App-wide settings (theme) and the main settings screen
├── build-logic/              Shared Gradle configuration ("convention plugins")
├── config/                   detekt and Android Lint rules
├── gradle/                   Version catalog + Gradle wrapper
├── scripts/                  verify.sh, report-metrics.sh, setup-android-sdk.sh, store-icon.py, readme-badges.py
├── fastlane/                 F-Droid store listing: texts, changelogs, store icon
├── artwork/readme/           The README's badges (light and dark SVG)
├── docs/                     Plans and how-to guides
├── .github/workflows/        CI
├── .claude/skills/           Reusable procedures for Claude sessions
└── *.md                      README.md, project.md, SUMMARY.md, CHANGES.md, CLAUDE.md, RELEASE.md
```

Dependency direction: `:app` → `:feature:*` and `:core:*`; `:core:data` → `:core:session`; `:feature:settings` → `:core:designsystem`; `:feature:organizer` → `:core:media`; `:feature:dedup` → `:core:data`, `:core:media`, `:core:designsystem`; `:feature:batch` → `:core:data`, `:core:media`, `:core:designsystem`; `:core:data` → `:core:dedup`, `:core:batch`. Feature modules never depend on each other or on `:app`.

`core/` and `feature/` modules are **Kotlin Multiplatform** modules with Android as their only target for now. Their code lives in `src/commonMain` (platform-neutral) and `src/androidMain` (Android-only). `:app` is a plain Android module.

## 3. Build system

### 3.1 Root files

| File | Role |
|---|---|
| `settings.gradle.kts` | Lists the modules (`include(...)`) and the repositories libraries are downloaded from. A new module must be added here. |
| `build.gradle.kts` | Declares plugin versions once for all modules. Nothing else. |
| `gradle.properties` | Gradle performance switches (parallel, caching, configuration cache) and AndroidX flags. |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/` | Gradle wrapper — pins the Gradle version (9.7.0) so everyone builds with the same one. |
| `.gitignore` | Build outputs, IDE files, `local.properties`, keystores. |
| `.editorconfig` | Formatting rules (4 spaces, 120 columns, trailing commas) read by the IDE and by detekt's formatter. |
| `local.properties` | **Not committed.** Path to the Android SDK on this machine. |

### 3.2 Version catalog

`gradle/libs.versions.toml` is the **single place** for every version number and for the app's identity.

| Section | Contains |
|---|---|
| `[versions]` top block | `app-applicationId`, `app-versionCode`, `app-versionName`, `android-compileSdk`, `android-targetSdk`, `android-minSdk`, `jvmTarget` |
| `[versions]` build tools | Android Gradle Plugin, Kotlin, Compose Multiplatform, detekt, Roborazzi |
| `[versions]` libraries | One line per library version |
| `[libraries]` | Library coordinates, referenced in build files as `libs.some.name` |
| `[plugins]` | Gradle plugins applied directly by `:app` |

The `gradle-*` entries under `[libraries]` exist only so `build-logic` can put Gradle plugins on its classpath.

### 3.3 Convention plugins (`build-logic`)

Shared build configuration, so a module's own `build.gradle.kts` stays a few lines long.

| File | Plugin id | What applying it gives a module |
|---|---|---|
| `build-logic/src/main/kotlin/photo.kmp.library.gradle.kts` | `photo.kmp.library` | Kotlin Multiplatform with the Android target, compile/min SDK and JVM target from the catalog, detekt. Use for modules **without** UI. |
| `build-logic/src/main/kotlin/photo.kmp.compose.gradle.kts` | `photo.kmp.compose` | Everything above **plus** Compose, Material 3, icons and Compose resources (strings/images). Use for modules **with** UI. |
| `build-logic/src/main/kotlin/photo.room.gradle.kts` | `photo.room` | Everything `photo.kmp.library` gives **plus** KSP, the Room compiler (Android target), the Room runtime and the schema export folder `schemas/`. Use for a module that holds a Room database. |
| `build-logic/src/main/kotlin/photo.detekt.gradle.kts` | `photo.detekt` | detekt + formatting rules, wired into `check`. |
| `build-logic/src/main/kotlin/Catalog.kt` | — | Helpers that let the plugins above read `libs.versions.toml`. |
| `build-logic/build.gradle.kts`, `build-logic/settings.gradle.kts` | — | Build of the plugins themselves; also puts the Android, Kotlin, Compose, detekt, KSP and Room Gradle plugins on the classpath. |

To add another platform later (desktop, iOS), add its target in `photo.kmp.library.gradle.kts`; every shared module picks it up.

## 4. Modules

### 4.1 `:app` — the Android application

Package `org.rafee_m.photo`. Owns everything Android-specific and wires the features together.

| File | Role |
|---|---|
| `app/build.gradle.kts` | App id, version, SDK levels (all read from the catalog), release shrinking (R8), the `benchmark` build type (release code signed with the debug key, id suffix `.benchmark`: the APK to judge speed with), lint settings, dependencies. |
| `app/proguard-rules.pro` | Extra R8 keep rules. Empty: libraries supply their own. |
| `app/src/main/AndroidManifest.xml` | Declares `PhotoApp`, the activity, app name, icon, theme, and the storage permissions (all-files access on 11+, read/write storage up to Android 10, legacy storage on 10), and removes the network-state and wake-lock permissions Media3's manifests would merge in (unused: local files, `WAKE_MODE_NONE`). Backup disabled. Predictive back enabled. |
| `app/src/main/kotlin/.../PhotoApp.kt` | The `Application`: creates the organizer's store, media library and `LiveSessions` on first use (not at start-up; only the organizer's screens read `organizer`, and `organizerCreated` lets tests check it); `saveOpenSessions()`; the one settings file (`openSettingsDataStore`, shared by every settings store), `appSettings` and `appSettingsState` (latest app settings for the whole process, so a re-created activity has them at once); `swiperSettings` and `swiperConfigState` (read from the first opening of the organizer); the one Coil image loader (memory cache ≤ 20 % of app memory, **no disk cache**, video first frames, system thumbnails for previews), and `forgetPictures()`, which empties that cache when files change names. |
| `app/src/main/kotlin/.../StorageAccess.kt` | `hasStorageAccess` and `rememberStorageAccess()`: opens the system "All files access" page (11+) or asks for the storage permission (8–10); re-checks on resume. |
| `app/src/main/kotlin/.../MainActivity.kt` | The only activity. Draws edge-to-edge, applies `PhotoTheme` from the stored app settings (`PhotoApp.appSettingsState`; follows a change at once) and sets the status/navigation bar icons to match the app's theme (not the system's), holds the first frame until they are read (`FirstFrame.kt`), shows `AppNavigation`; saves open sessions in `onStop`. |
| `app/src/main/kotlin/.../SystemNightMode.kt` | `shareNightModeWithSystem`: gives the app's light/dark choice to Android 12+ (`UiModeManager.setApplicationNightMode`), so the splash screen and the window before the first frame match it; nothing on Android 8–11. Called by `PhotoApp` once per change. |
| `app/src/main/kotlin/.../FirstFrame.kt` | `View.holdDrawingUntil(ready)`: skips drawing until the settings are read (a few ms, in parallel with the first composition), so the first frame is never in the wrong theme; at most `FIRST_FRAME_TIMEOUT_MILLIS` (500 ms), then draws with the defaults; removes itself. |
| `app/src/main/kotlin/.../navigation/Destination.kt` | The list of screens (`Home`, `Organizer` = session list, `NewSession`, `Swipe(sessionId)`, `Review(sessionId)`, `Deduplicator`, `Settings`, `SwiperSettings`, `UniversalFolders`, `DedupSettings`, `DedupSearchLocations`). `DedupLocationStep(sources, mediaTypes)` = a new scan's step after the picker. |
| `app/src/main/kotlin/.../navigation/AppNavigation.kt` | Maps each destination to its screen; owns the back stack; `open` ignores double taps, `pop` never removes the root. Defines `ScreenTransition`, the one animation used for forward, back and the back gesture. Gives each screen its own saved state and ViewModel store (cleared when the screen leaves the stack). `replaceTop` swaps the picker for the new session. `WithSwiperConfig` shows the picker and the swipe screen with the stored swiper options once they are read (the organizer entry starts reading them). |
| `app/src/main/res/values/strings.xml` | App name (every other string lives in its module's `composeResources`). |
| `app/src/main/res/values/themes.xml`, `values-night/themes.xml` | Window theme shown for the instant before Compose draws (light / dark). |
| `app/src/main/res/values/colors.xml` | The two launcher-icon colours. |
| `app/src/main/res/mipmap-anydpi/ic_launcher.xml` | Adaptive launcher icon (background + foreground + themed/monochrome layer). |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | The icon drawing: two overlapping photo cards. |
| `app/src/main/res/xml/data_extraction_rules.xml` | Excludes all app data from cloud backup and device transfer. |

### 4.2 `:core:designsystem` — theme

Package `org.rafee_m.photo.core.designsystem`.

| File | Role |
|---|---|
| `core/designsystem/build.gradle.kts` | Applies `photo.kmp.compose`, sets the namespace, enables host tests (`commonTest`). |
| `src/commonMain/.../theme/PhotoTheme.kt` | `PhotoTheme(darkTheme, dynamicColor, palette, pureBlack) { ... }` — wrap any UI in this. Picks wallpaper colours when available and switched on, otherwise the chosen palette; pure black for OLED in the dark theme; the app's type (`PhotoTypography`). |
| `src/commonMain/.../theme/PhotoTypography.kt` | `PhotoTypography`: the system font at Material 3's sizes in three voices: headings (`titleLarge`, `headlineSmall`: semibold, tracked in), names (`titleMedium`: semibold), numbers in small labels (`label*`, `bodySmall`: tabular figures). Everything else Material's default. |
| `src/commonMain/.../theme/ThemePalette.kt` | `ThemePalette` (green, blue, purple, rose, amber; stored by name) and `colorScheme(dark)`; `photoColorScheme` (the pure rule: wallpaper or palette, then pure black: black background and surface, raised surfaces darkened by half so cards still stand out, accents unchanged). Unit-tested in `commonTest/.../PhotoColorSchemeTest.kt`. |
| `src/commonMain/.../theme/SignatureShape.kt` | `mirroredShape(large, small)`: the app's signature shape (large corners top-start and bottom-end). Home cards (40/12, the deduplicator card turned round), session cards (28/8), settings groups (24/8). |
| `src/commonMain/.../theme/PresetColors.kt` | **Generated** light and dark schemes of the blue, purple, rose and amber palettes (`scripts/generate-palettes.mjs`). Never edit by hand. |
| `src/commonMain/.../theme/FolderColors.kt` | `folderColors(index)` / `folderAccent(index)`: eight distinct hues pulled 15 % towards the current primary colour (so they follow the wallpaper), as tile background + text for light and dark. Change the hues or blend amounts here. |
| `src/commonMain/.../theme/FallbackColors.kt` | The fixed light and dark green palettes (seed `#386A20`): the app's own palette (`ThemePalette.GREEN`) and the default. |
| `src/androidMain/.../theme/DynamicColor.android.kt` | Android implementation of wallpaper colours (Android 12+, otherwise "none") and `wallpaperColorsAvailable`. |
| `src/commonMain/.../component/SettingsList.kt`, `SettingsControls.kt` | **Shared settings rows** (used by every settings page). List: `SettingsHeading` (primary colour, title style, a heading for TalkBack), `SettingsGroup` (rows on a raised surface, 24 dp outer and 4 dp inner corners, 2 dp apart), `SettingsRowSurface`, the internal row layout. Controls: `SettingsSwitch` (whole row toggles), `SettingsLink`, `SettingsInfo`, `SettingsCustom` (own control under the title), `SettingsSegmented` (2–4 choices; equal widths while every label fits an equal share, otherwise each segment gets the width its label needs and the rest is shared (`SegmentWidths.kt`); labels shrink to fit only beyond that, never grow; Material measures a label without the check mark's room, so the text gets its width explicitly), `SettingsSlider` (value follows the finger locally until the stored one arrives; one write when it lifts; TalkBack reads title and value), `SettingsChoice` (longer list in a dialog). Controls under a title use the row's full width. |
| `src/commonMain/.../component/BarTitle.kt` | `BarTitle(text)`: a screen's name in its top bar; two lines at most, shrunk until they fit the bar. Use it for every plain `TopAppBar` title. |
| `src/commonMain/.../component/DelayedProgress.kt` | A spinner that shows only after 150 ms (pickers, rename screen). |
| `src/commonMain/.../component/ColumnReorder.kt` | Drag-to-reorder for a short column of rows (folder step and Universal folders page; Find Duplicates' search locations): `ColumnReorder` (pure rules, unit-tested in `ColumnReorderTest`: a row takes a neighbour's place past its middle; the order is reported once on lift and shown until the data matches), `Modifier.reorderable` (measures the row, draws it on top following the finger), `DragHandle` (two-bar handle, a 48 dp drag target that is not a button; TalkBack reads "Drag to reorder …" with move up/down actions), `SettleReorder`. Moved from `:feature:organizer` 2026-11-30 for its second user; labels come from the caller. |
| `src/commonMain/.../component/SectionBarLayout.kt` | A list's bar: title, actions and an optional trailing icon on one line when they fit, otherwise the actions on a line under the title (neither is cut on a small phone with large text). Used by the folder step's section headers and Find Duplicates' location step. |

Shared UI components used by more than one feature go in this module (`component/`).

### 4.3 `:feature:home` — home screen

Package `org.rafee_m.photo.feature.home`.

| File | Role |
|---|---|
| `feature/home/build.gradle.kts` | Applies `photo.kmp.compose`, sets namespace and the package of generated string accessors; uses `:core:designsystem` (the signature shape). |
| `src/commonMain/.../HomeScreen.kt` | The screen: top bar (title + settings button) and three tool cards. Stateless; reports taps through four callbacks. Also defines the card shapes. |
| `src/commonMain/.../ToolCard.kt` | The card component: icon badge, arrow, title, description. |
| `src/commonMain/.../HomeTestTags.kt` | Identifiers tests use to find the cards and the settings button. |
| `src/commonMain/composeResources/values/strings.xml` | All home-screen text. |

### 4.4 `:core:session` — swipe-session rules

Package `org.rafee_m.photo.core.session`. Pure Kotlin (`photo.kmp.library`): no UI, no Android, no storage. Used by `:core:data`; the organizer screens arrive in later steps.

| File | Role |
|---|---|
| `core/session/build.gradle.kts` | Applies `photo.kmp.library`, sets the namespace, enables host tests (`commonTest`). |
| `src/commonMain/.../SessionItem.kt` | `SessionItem` (one photo/video and its choice), `Decision` (`UNDECIDED`, `KEEP`, `DELETE`, `MOVE`), `MediaType`. |
| `src/commonMain/.../TargetFolder.kt` | `TargetFolder` (id, path, name, colour index, `universal`); created on disk only when a move into it is applied. `UniversalPlacement` (start/end: where a new session's tray gets its universal folders; the rule is `FolderStepState.sessionPaths` in `:feature:organizer`). |
| `src/commonMain/.../SessionInfo.kt` | `SessionSetup` (name, sources, media types, sort, random seed — what is chosen when starting) and `SessionInfo` (a saved session as listed: setup, cursor, timestamps, total and undecided counts). |
| `src/commonMain/.../SortOrder.kt` | `SortField` (name, date taken, date modified, size, random) + `SortOrder` (field, direction); `sortedFor(order, seed)` — stable, ties broken by id, random repeatable per seed (shuffled from the order of the paths, so it is the same before and after the store numbers the items). |
| `src/commonMain/.../SessionEngine.kt` | `SessionEngine`: current item (`cursor`), `decide`, `skip`, `undo`, `setDecision` (review edits; an item made undecided again moves to its place in the session's order, except in random order), `setDecisions` (the review's batch: one pass, the items made undecided merged into the other undecided items together, O(items + k log k), same result as one by one; with no other undecided item left, sorted within their own places like `resort`), `remove` (applied items leave the session), `resort` (re-orders undecided items only), `restart` (every item undecided, all in the session's order and seed, from the first; review's Restart), `undecideMovesTo` / `movesTo` (a folder removed from the session), `jumpTo` (strip tap; not undoable; a decided item is reopened: `isRevisiting`, re-decided by `decide` or made undecided by `skip`, then the deck returns to the item that was current), `upcoming` (cards to preload), `totals` (count and bytes per decision), `drainChanges` (what to write since last save). `SessionTotals`, `SessionChanges`. |

Behaviour worth knowing before changing it:

- **Skip** leaves an item undecided; after the last item the deck wraps round to the skipped ones. `upcoming` follows the same wrap order.
- **Reopening a decided item** (`jumpTo`): `upcoming` and the saved cursor point at the item to return to; re-deciding or skipping it is undoable, and undo reopens it again.
- **Becoming undecided again** (`setDecision`): the item moves in front of the first undecided item that sorts after it (`SortOrder.comparator()`), decided items keep their order; random order leaves it in place. The engine gets the session's order from `LiveSession` and `resort`. Undo needs no move (a re-sort clears the undo log).
- **Undo** covers decide and skip, up to `DEFAULT_UNDO_LIMIT` (50) actions, in memory only — never saved. `setDecision` and `resort` clear it.
- **Saving**: the engine never writes. It records which items changed (latest state only, so decide→undo→decide writes once), whether the order changed, and the cursor; the caller saves `drainChanges()` in one batch.
- Single-threaded: call it from the UI thread.

### 4.5 `:core:data` — saved sessions (Room)

Package `org.rafee_m.photo.core.data`. Applies `photo.room`. Exposes `:core:session`, `:core:dedup` and `:core:batch` to its users (`api`).

| File | Role |
|---|---|
| `core/data/build.gradle.kts` | Applies `photo.room`, sets the namespace, depends on `:core:session`; DataStore for the settings file. |
| `src/commonMain/.../SessionStore.kt` | **The public API.** `sessions` (Flow of all sessions with counts, latest used first), `create`, `load` (→ `StoredSession`: info + items in order), `save` (writes a `SessionChanges` batch), `updateSort`, `rename`, `removeItems` (applied items, ≤ 500 ids per statement), `delete`. Every write is one transaction. |
| `src/androidMain/.../Stores.android.kt` | `openStores(context, inMemory = false)` → `Stores(sessions, folders, dedup, hashes, renames)` sharing one `photo.db` on Android's built-in SQLite (`AndroidSQLiteDriver`); one per process. |
| `src/commonMain/.../FolderStore.kt` | Target folders: `folders` (the library of every folder used, order added), `sessionFolders(id)` (one session's tray, its order), `add(path)` (library; returns the existing folder for a known path), `addToSession` (at the end), `removeFromSession`, `setSessionFolders`, `universal` (live, in order) / `universalFolders` / `setUniversalPaths` (by path, adding new folders, one transaction: the folder step's Save) / `updateUniversal` (read, change and write the order in one transaction; Settings → Universal folders). |
| `src/commonMain/.../FolderDao.kt` | Folder SQL. Internal. |
| `src/commonMain/.../SettingsFile.kt` | The app's one settings file (DataStore Preferences): `SETTINGS_FILE_NAME`, `openSettingsDataStore` (once per process; a damaged file is replaced by an empty one) and `recoverReadErrors` (a file that cannot be read gives the defaults at once and is retried after 1, 2, 4 … s, at most a minute apart; unit-tested in `SettingsFileTest`). `editIfPossible` (a change in one write; on a full phone the settings stay as they are). `putOrRemove` (stores a value only when it differs from its default, so a default changed later still applies). Every settings store reads and writes through it. |
| `src/commonMain/.../Written.kt` | `written { }`: runs a write of the app's own records and says whether it went through, so that a full phone does not end the app. Wrap every database write a screen starts. |
| `src/commonMain/.../PhotoDatabase.kt` | Room `@Database` (version 6; 1→2 adds the `folder` table, 2→3 adds `session_folder` and `folder.universalPosition`, 3→4 the deduplicator's tables, 4→5 `file_hash.fullWidth`/`fullHeight`, 5→6 the journal of batch renames, all automatic; `FoldersPerSession` gives every existing session all folders it showed before) and its generated constructor. |
| `src/commonMain/.../SessionDao.kt` | The SQL. Internal. |
| `src/commonMain/.../FolderCheck.kt`, `src/androidMain/.../AndroidFolderCheck.kt` | `FolderCheck.problems(paths)`: which saved folders cannot be searched now, `FolderProblem.NOT_FOUND` or `NO_STORAGE` (card taken out); nothing without storage access. |
| `src/commonMain/.../FileOperations.kt` | `FileOperations` (`isChanged`: another file than the one listed is at the path now; delete, move, announce to gallery apps), `FileResult`, `FailureReason`, `numberedName` ("a (1).jpg"). Every operation is safe to repeat. |
| `src/androidMain/.../AndroidFileOperations.kt` | Plain file access (`announce` also empties the app's picture cache): delete; move = rename on the same volume, otherwise (only when it fits the space left) copy to `.name.part` → flush to the storage → compare size + SHA-256 → publish → delete original, a failed copy removed; a file whose whole volume is gone (card taken out) is never "done"; name clash = keep both (`name (1).jpg`), identical file already there = only remove the original; already-moved source = done. Media scanner told about every changed path. `testFileOperations(allowRename)` for tests. |
| `src/commonMain/.../LiveSession.kt` | `LiveSession`: one open session shared by every screen showing it — `edit { }` changes the engine, bumps `revision`, `restart()` (engine restart with the session's order and seed), schedules one save after `DEFAULT_SAVE_DELAY_MILLIS` (1.5 s) of quiet; `flush()` saves now; a failed save keeps its changes queued. `LiveSessions`: one per process, hands out and reference-counts them, saves on last release, and makes a reopen wait for that save. `SessionWriter` / `SessionRepository`: the storage it needs (implemented by `SessionStore`). |
| `src/commonMain/.../MediaLibrary.kt` | `MediaLibrary` interface: `roots()` (internal storage, SD cards), `list(folder)` (one directory for the picker, folders first then by name), `scan(setup)` (all photos/videos of a session, sorted). `StorageRoot`, `FolderEntry` (path, name, type, size, date changed). |
| `src/commonMain/.../MediaFiles.kt` | Which extensions count as photo/video (`mediaTypeOf`), picker row order, the MediaStore path filter (`pathSelection`, LIKE-escaping). |
| `src/androidMain/.../AndroidMediaLibrary.kt` | Android implementation: folders via the file system, one directory at a time, one `stat` per entry (`Files.readAttributes`: type, size and date together; entries gone or unreadable since listing are left out); sessions via one MediaStore query per 400 sources (sizes and dates come from the index). Only photos without a "date taken" there are opened, to read it from EXIF (`CameraData.kt`); without one, date modified counts. |
| `src/commonMain/.../Entities.kt` | Tables `session`, `item` (deleting a session deletes its items), `folder` (unique path; `universalPosition`) and `session_folder` (a session's tray: folder and position; deleted with the session), plus partial rows for cheap updates. Internal. |
| `src/commonMain/.../BatchRenamer.kt` | Carries out a batch rename (plan from `:core:batch`): `start`, `resume`, `undo`, `forget` (leave a half-done one as it is), `last` (what can be undone or finished). Checks the whole plan against the storage first (`Outdated`: nothing renamed), then each file and its new name right before its rename; stops at the first one that fails (`Stopped`). A new batch that renames nothing leaves no record, and the one before stays the last. Saves every 200 renames. |
| `src/commonMain/.../RenameJournal.kt`, `RenameEntities.kt`, `RenameDao.kt` | Version 6 tables `rename_batch` (the last batch: how many steps done, whether going back; the one before it goes with the first `advance`) and `rename_step` (from, to, size and date of the file). Written before the first rename; progress and `followRenames` share one transaction. |
| `src/commonMain/.../FollowRenames.kt` | What moves to a renamed file's new path: session items, single files among the sources of both tools' sessions, Find Duplicates' marks, fingerprints and verdicts. **A new table with file paths must be added here.** |
| `src/commonMain/.../RenameFiles.kt`, `src/androidMain/.../AndroidRenameFiles.kt` | The storage as a batch rename needs it, and on Android; `announce` also empties the app's picture cache. `testRenameFiles()` for tests. |
| `src/commonMain/.../BatchCleaner.kt`, `BatchTagger.kt`, `PhotoRun.kt` | Many photos, one after the other (`PhotoRun`: Stop, each fails alone with a `CleanFailure`, tells `ReplacedFiles` (the `RenameJournal`) of each replaced original, so decisions and the last rename still know it and a saved scan result is forgotten). `BatchCleaner` removes metadata (`CleanJob`: a copy, or the photo itself); `BatchTagger` changes tags in the photos themselves and gives the exact way back (`TagUndo`). |
| `src/androidMain/.../AndroidMetadataFiles.kt`, `PhotoRewrite.kt`, `PhotoFile.kt` | One photo, safely. `PhotoRewrite`: temporary file → flushed → read again and checked → given its name; for cleaning, tagging and undoing tags alike. `Cleaning` and `Tagging` say what the check demands (nothing left, or the tags there; the rest the same by SHA-256; same size and rotation by Android's readers). `testMetadataFiles()` for tests, also with a faulty cleaner or tagger. |
| `src/commonMain/.../RenameLibrary.kt`, `src/androidMain/.../AndroidRenameLibrary.kt` | A batch rename's input: photos from the index (`DedupListing`, hidden folders left out), every name in their folders, and EXIF (camera's clock, model, the date taken where the index has none), 4 files at a time. |
| `src/androidMain/.../CameraData.kt` | EXIF for sessions and batch rename: `exifOf`, the camera's clock (`clock`, strict, with hundredths), `inPhoneZone`; `mapReadingFiles` opens many files, 4 at a time, and stops between two when cancelled. |
| `src/androidMain/.../SharedStorage.kt` | `storageGone` (a card taken out), `announceToGalleries` (media index); shared by the file operations of all tools. |
| `core/data/schemas/.../1.json` … `6.json` | Exported schema per version, generated by the build. Commit them; never edit by hand. The migration test builds a version-1 database from `1.json`. |

Media behaviour: a folder source includes its sub-folders; overlapping sources yield each file once; files MediaStore does not index (e.g. under a `.nomedia` folder) are not part of a session — the same set a gallery app shows. Hidden files and folders (name starts with `.`) are not listed in the picker. To support another file type, add its extension in `MediaFiles.kt`.

Storage behaviour: decisions are written as partial updates (id + decision + folder), positions only when the user re-sorts, and the cursor with every save. Nothing is written per swipe unless the caller chooses to; the undo log is never stored. Enums are stored by name, so reordering an enum is safe; renaming a value needs a migration.
| `DedupEntities.kt`, `DedupDao.kt` | Version 4 tables: `file_hash` (saved digests and fingerprint per path, valid while size, date, orientation and generation match; `fingerprintVersion`; `decodeFailed`; version 5: `fullWidth`/`fullHeight`, the file's size from its header, null in older rows), `dedup_session`, `dedup_mark` (keep/delete per session and path, cascades), `not_duplicate` (size + hash pairs), `pair_verdict` (ORB per pair, valid while both unchanged). |
| `DedupStore.kt` | `DedupSessionInfo`; sessions (create, list, rename, delete, last scan's summary), the user's marks per session (set, clear), dismissed pairs (shared), `forget(paths)` after deleting (marks everywhere, cache rows, verdicts). |
| `HashCache.kt` | Saved results: count (Settings), clear, rows by path (500 per query), fingerprint rows and ORB verdicts written in one transaction, `SavedVerdicts` (a scan's verdicts read together, by position in the listing; only those whose two files are unchanged), `unlisted` (rows under the sources a scan did not list) and `remove`. |
| `CachedReader.kt` | `DedupReader` over `DedupFiles` + `HashCache`: an unchanged file's saved digest or fingerprint is returned without touching it (counted as reused); a file that is no picture (`Decoded.Unreadable`) is not decoded again until it changes, a failure of this time only (`Decoded.Failed`: memory, a read error) is not saved and is tried again next scan; turning rotations on recomputes only where variants are missing; a row saved before full sizes (version 4) is decoded again only for a file the listing gives no size (0 × 0), and "no size in the header" is saved as 0 so it is not asked again; new results and ORB verdicts written 200 at a time; saved verdicts read once, when the first pair is judged. |
| `DedupFiles.kt`, `DedupScanner.kt` | `DedupScope` (sources, media types, hidden folders, smallest size), `Decoded` (image / unreadable / failed this time) and the platform interface (`missing`: which paths are gone); `DedupScanner.scan`: list → saved rows → `DedupEngine.analyze` on `Dispatchers.Default` (never the caller's main thread) with progress (`ScanStep`, reused count) → save → forget the results of files that are gone (a file left out by a filter, an overlapping session or an empty listing keeps them); cancelling saves what was read. |
| `src/androidMain/.../AndroidDedupFiles.kt` | The Android `DedupFiles`, off the main thread: `DedupListing` (MediaStore with size, orientation, the **real** date taken, generation on 11+; plus a walk of the picked folders for files under a `.nomedia`, skipping dot-folders, `Android/data|obb` and linked folders), `FileDigests` (SHA-256 of both 16 KiB ends / of all, 64 KiB blocks, cancellable), `GreyDecoder` (`ImageDecoder` on 9+ applies the EXIF turn; `BitmapFactory` + `ExifInterface` on 8; power-of-two sample keeping the long side ≥ 512; luma; the file's full size from the header (`Decoded.Image.fullWidth`/`fullHeight`), turned to match the decoded picture, since Android 8's bounds are before the EXIF turn; a malformed file is unreadable, memory and read errors fail this time only), `state`, `missing`, `sameFile`. |

### 4.6 `:feature:organizer` — organizer screens

Package `org.rafee_m.photo.feature.organizer`. Applies `photo.kmp.compose`; depends on `:core:data` (and through it `:core:session`), `:core:designsystem` and `:core:media`.

| File | Role |
|---|---|
| `OrganizerDependencies.kt` | The store, media library and `LiveSessions` the screens need; created once by `PhotoApp`. |
| `OrganizerRoutes.kt` | Entry points used by `:app`'s navigation: create the screen's ViewModel, collect its state, connect the stateless screen. `NewSessionRoute` also makes Back go up a folder. `ReviewRoute` connects the review screen and applying. `SwipeRoute` adds haptics, preloads the next `preloadCount` cards into the memory cache at card size, and opens the settings (⚙) over the session; `rememberTrayStyle` (tray layout: setting vs handle). `SessionsRoute` opens the settings from the session list. |
| `SwiperConfig.kt` | **Every swipe-screen and new-session option** (Settings → Swipe & Organize), with defaults (see [9.16](#916-swiper-settings)). |
| `SwiperSettings.kt` | `SwiperLimits` (each adjustable option's range; `preloadCount` at most 3, `project.md` §5.6 rule 5), `SwiperSettingsStore` (`config` flow, `update`, `reset`) in the shared settings file (keys `swiper_*`); reading clamps to the limits and falls back to the default for anything missing or unknown (all defaults for a value of the wrong type); only values that differ from their default are written. Unit-tested in `commonTest/.../SwiperSettingsTest.kt`. |
| `swipe/SwipeOutcome.kt` | `swipeOutcome(...)`: the pure rule turning a finished drag (distance, speed, card size) into keep / delete / skip / undo / nothing: the larger movement picks the axis; it counts past `swipeThreshold` of the card's width (sideways) or of `upDownSpan` (up/down: the height, or the width with `sameDistanceUpDown`), or as a flick faster than `flingVelocityDp` in the direction moved. Change gesture feel here or via `SwiperConfig`. |
| `swipe/SwipeDeck.kt` | The card stack (gesture read before the graphics layer, in untransformed coordinates; drop onto a folder tile = move, the preview fading into it; release over the tray elsewhere = nothing; carried towards the tray, the card becomes a small 75 % opaque preview beside the finger, see `Carry.kt`): top card follows the finger (graphics layer only, no recomposition per frame), next card waits underneath under a stable key so its image is already loaded; fly-off animation; drag hint icons, each on the side of the card its drag uncovers (right-swipe icon at the left edge, left at the right, down at the top, up at the bottom above the name and size); (The card itself is in `swipe/MediaCard.kt`.) `DeckState` lets buttons play the same motion; its offset belongs to one card (the one being dragged or flying), so the next card never inherits the old card's fly-off position for a frame; `whenSettled` keeps undo and strip jumps out until a flying card has made its decision. |
| `swipe/MediaCard.kt` | `MediaCard`: one photo or video fitted at card size, video play button (with `VideoState`: the video surface under the still frame, which turns transparent at the first video frame), the chosen details (name, then size · date), the card buttons; a file that cannot be shown (missing, damaged, a format the phone cannot decode) shows "Can’t show this file" instead of an empty card. |
| `swipe/Hints.kt` | Pure rules for the drag hints: `HintDirection` (test tag, placement on the side the drag uncovers; keep and delete centred at `SIDE_HINT_HEIGHT`, 70 % of the card's height from its bottom), `restingHint` (which hint a reopened photo shows at rest for its decision) and `hintAlpha` (strength from the drag, full exactly at the swipe distance, so a full hint means letting go decides; a resting hint never dips while dragged its way and fades as another grows). Unit-tested in `commonTest/.../HintTest.kt`. |
| `swipe/Carry.kt` | Pure rules for carrying a photo to a folder: `isCarried` (45 % towards the tray, finger past the card on the tray's side, or over the tray) and `carriedTopLeft` (preview beside the finger on the side away from the tray, kept on screen). Unit-tested in `commonTest/.../CarryTest.kt`. |
| `swipe/SwipeScreen.kt` | Top bar (close, name, "N left", kept/delete/move counts, order menu, settings ⚙ when `onOpenSettings` is given, review), preview strip, folder tray above or below the deck (`trayPosition`), one-line progress, deck (drawn over its neighbours), icon-only action row (delete, undo, skip, keep; 56 dp), finished / loading / missing states. Finished (every photo decided): Review and apply, the strip (last items, none current: any can be reopened), undo button and a swipe down (`undoSwipe`, the deck's `swipeOutcome` rule) still work; delete / skip / keep are greyed; the tray is not shown; `DeckState.clear` drops the last card's fly-off offset so an undo shows it at rest from its first frame (`SwipeHandOverTest`). |
| `folders/FolderTray.kt` | The tray: handle (collapse; switch chips ↔ grid), chip row (`LazyRow`) or grid (4 columns × `gridRows`, pages with dots, fixed height), "Add" tile; which tile is long-pressed (its close button shows; the next tap on any tile only hides it); a reorder in progress (`ReorderState`, the tile under the finger from `DropTargets.reorderOver`; the chip row keeps its scroll position while the order changes and edge-scrolls under a dragged folder too). Carrying a photo near an edge scrolls the chips / flips the grid page; these loops run only while a card is carried. |
| `folders/FolderTile.kt` | One folder tile (chip or grid cell): registers its bounds for drops, hover highlight, `tileGestures` (tap, long press and long-press-then-drag in one handler, before the graphics layer, never restarted by a recomposition), the close button of a long-pressed tile, the dragged tile following the finger (graphics layer only). `TileActions`, `MutablePoint`. |
| `folders/FolderDragHandle.kt` | `FolderDragHandle`: the shared `DragHandle` (`:core:designsystem` `ColumnReorder.kt`) with the organizer's words for TalkBack ("Drag to reorder …", "Move … up / down"); folder step and Universal folders page. |
| `folders/Reorder.kt` | `reordered` (pure: the dragged folder takes the place of the one under the finger; unit-tested in `ReorderTest`) and `ReorderState` (the order shown during and just after a drag; only *entering* another tile moves it; kept until the saved order catches up). |
| `folders/RemoveFolderDialog.kt` | Confirms removing a folder from the session when photos are set to move into it ("Photos set to move into it: N. They will be undecided again."). |
| `folders/FolderMark.kt` | `FolderMark`: a folder's colour dot, or a star in its colour for a universal folder (tray chips and grid corner, picker folder step). |
| `folders/DropTargets.kt` | Where tiles are on screen, where the carrying finger is, `hovered` tile and `overTray` (derived; change only on enter/leave); the finger of a folder being reordered (`reordering`, `reorderOver`). |
| `folders/FolderBrowser.kt`, `folders/FolderPicker.kt` | Choose target folders, like the photo picker: full screen, storage roots → sub-folders with breadcrumb, tick several folders in any folders ("Select this folder" ticks the open one; a folder and one inside it are separate targets), "New folder here" (named in a dialog, created at apply time), chips of the ticked folders, "Add folders". `FolderPickerRoute` (`OrganizerRoutes.kt`) connects it to a `FolderBrowser` over the calling screen while `FolderBrowserState.open` (kept in the view model: survives rotation, closed after process death) (back = up one folder, at the roots closes; the covered screen is hidden from TalkBack). Used by the folder step and the swipe screen's tray. `FolderPickerMode`: `TARGETS` (folders to move into; "New folder here") or `LOCATIONS` (places to look in, for another tool: no "New folder", its own hint). |
| `swipe/PreviewStrip.kt` | Collapsible strip of thumbnails (52 dp, 10 dp apart, each with its 1-based place in the session in a small corner pill; size and numbers set in `SwiperConfig`) around the current item (a window of 25: up to 12 before; near either end of the session it shifts inwards instead of shrinking, so it can always be scrolled): decided ones dimmed with a keep/delete/move badge, current one outlined; tapping any other one shows it on the card (a decided one is reopened to change its decision, see `SessionEngine.jumpTo`). `StripUi` (in `SwipeScreen.kt`) passes its state and callbacks. |
| `review/ReviewViewModel.kt` | Opens the same `LiveSession` as the swipe screen; regroups in one pass (O(items)) on every change into sections: delete, move per folder (the session's, in tray order; then any other), keep, undecided; `folders` = the session's own, the ones a photo can be moved into here; totals for the Apply bar. `change(index, decision, folderId)`, `restart()` (not while applying), `sortSection(key, choice)` (each section's own order while the screen is open; `group` sorts it, O(n log n) per sorted section; null = session order); batch selection (`selection` by id, kept here rather than in saved state; applied photos leave it; `toggleSelected`, `setSelected`, `clearSelection`, `changeSelected` = `setDecisions` then clear). **Apply** (`startApply`, `cancelApply`, `dismissApplyResult`, `ApplyState`): one file at a time; applied items removed from store and session every 50 and at the end (also when stopped); failures keep their decision; touched paths announced once. |
| `review/ReviewScreen.kt` | Top bar or the selection bar; Back ends selecting first. Top bar (title, session name, **Restart** with a confirmation: then back to swiping, from the first photo), change-decision dialog (scrolls), Apply bar with the effect ("Delete 3 · Move 25 · frees 14 MB"); Apply opens the dialogs below. |
| `review/ReviewSelection.kt` | `ReviewSelection` (selected ids and their callbacks; `active` while any is selected) and `SelectionBar`: the top bar while selecting (✕, "N selected", Keep, Delete, Move with a folder menu, Decide later). |
| `review/ReviewGrid.kt` | The lazy grid: section headers (icon in the decision's or folder's colour, count · size and the group's order when it has its own, a sort menu per group: Session order or any choice but random, collapse; keep and undecided start closed) and thumbnails (≥ 84 dp, decoded at thumbnail size). Selecting: long press starts it, taps then add or remove (no single-photo dialog), a selected thumbnail is outlined with a check, each header gets a tri-state box for the whole group (also while closed); TalkBack: "selected" state and a "Select" long-press action. |
| `review/ApplyDialogs.kt` | Confirmation (names only what will happen: delete, move or both; red and "cannot be recovered" only with deletes), progress that can only be stopped, result with failures and reasons (a lazy list); `ConfirmRestartDialog`. |
| `swipe/VideoState.kt` | `VideoEngine` (the platform player: load, play, pause, seek, mute, scrubbing, stop, release, `Output` surface) and `VideoState` (pure rules: nothing before the first play; one engine reused per video; a new top card stops it; card motion pauses and hides the surface; scrubbing; full screen on the same player; release on `ON_STOP`/leaving, reopening where it was, from the start if it had ended; a seek while released is where it reopens); `formatVideoTime`. |
| `swipe/VideoControls.kt` | `rememberVideoState` (frees the player on `ON_STOP` and when the screen leaves; pauses while covered), `VideoLayer` (play button, then tap to pause, replay, error text, bottom bar), `FullScreenVideo` (black, same bar, Back returns), the bar (play/pause, seek bar + time polled 4×/s only while playing, mute, full screen). |
| `androidMain/.../swipe/ExoVideoEngine.kt` | Media3 ExoPlayer with only MediaCodec video/audio renderers, a file data source and the MP4/MOV/3GP, fragmented MP4, MKV/WebM, AVI extractors; buffers for local files; audio focus, pause on unplug, no wake lock; drawn on a `SurfaceView` sized from `VideoSize`, screen kept on only while playing; `hasUnplayableVideo` (a picture with no decoder on this phone is reported as an error instead of playing only the sound). No MPEG-TS / MPEG-PS extractor (owner, 2026-11-26): `.mts`/`.mpg` files say they can’t be played. `VideoEngine.android.kt`: the factory. |
| `swipe/FolderMenuUi.kt` | The card's long-press folder list (2026-12-11): `FolderMenuUi` (the session's folders, choose = move, add when it has none; passed to `SwipeScreen` apart from the tray, so it also works with the tray hidden), `CardFolderMenu` (a Material `DropdownMenu` opened beside the finger: names only, rows of 48 dp, six and half of a seventh shown so a longer list shows it scrolls, the parent folder under two folders of the same name, a check on a reopened photo's folder, "Add folders" for a session without folders; a tap outside or Back only closes it) and `opensFolderMenu` (a long press on the card, separate from the drag and never consuming movement; a release after holding still is taken so it is not also a tap; TalkBack action "Move to folder"). Open/closed is `DeckState.menuOf(id)`: owned by the top card like its offset, closed by a drag, a fly-off or a new card. |
| `swipe/CardActions.kt` | `CardActions` (what the card's buttons do) and `CardButtons`: small icons with no fill at the top card's corners over a faint top shade (open in another app at the top left, full screen at the top right); taps only, a drag starting on one still moves the card. Each shows only with its action and its `SwiperConfig` switch. |
| `PickSourcesRoute.kt`, `picker/PickerPurpose.kt`, `PickFoldersRoute.kt` | The picker for another tool (Find Duplicates): same browsing and media choice, title "Choose what to check", button "Next" that works with nothing ticked and its own hint then (`PickerPurpose`: `nothingSelected`, `needsSelection`; `NewSessionState.canContinue(purpose)`), hands `PickedSources` (no name and no paths when nothing was ticked) (name, paths, media types; `NewSessionViewModel.pickedSources`) to the caller, never the folder step. `:app` passes them to the deduplicator, so features stay independent. `PickFoldersRoute.kt`: `rememberFolderPicking` / `FolderPicking` — the folder picker (in `LOCATIONS` mode) for another tool's screen, its state in a view model of that screen's entry; `:app` hands it to Find Duplicates as a `FolderPickerSlot`. |
| `Platform.kt` | `rememberOpenElsewhere()` (expect; actual in `OpenElsewhere.android.kt`). Images, thumbnails and formatting come from `:core:media`. |
| `src/androidMain/.../OpenElsewhere.android.kt` | `rememberOpenElsewhere()` (expect in `Platform.kt`): looks the file up off the main thread, then an "Open with" chooser for `ACTION_VIEW` on its MediaStore entry with a read grant (no own `FileProvider`, no permission), in the app's task when started from an activity; a file MediaStore does not know (or a refused lookup): a short message; no app for the type: the system chooser says so. |
| `swipe/FullScreenViewer.kt` | `FullScreenViewer`: the top photo on black (a video opens in `FullScreenVideo` instead), pinch / double tap to zoom (≤ `MAX_ZOOM` 5×), drag when zoomed, Back or ✕ closes; zoom on the graphics layer only; decoded once at 2× the screen (fit, inexact; sharp to 2×, enlarged beyond) and kept out of the memory cache (never evicts the deck's preloaded cards; freed on close). `rememberFullScreen` (which photo, by id, kept on rotation; shown over the swipe route like the folder picker). |
| `swipe/Finished.kt` | The finished panel (every photo decided): Review and apply, the undo swipe (`undoSwipe`), `DeckState.clear` on entry. |
| `swipe/TrayUi.kt` | The tray's content and callbacks as passed to `SwipeScreen` (null = no tray); `rememberTrayStyle` (the tray layout: the setting, or the handle's choice while that setting is unchanged; a setting change ends the choice for good). |
| `swipe/SwipeViewModel.kt` | Opens the session through `LiveSessions`, turns each change into a `SwipeState`, releases it (→ save) when the screen goes. This session's folders (`FolderStore.sessionFolders`), `move(folderId)`, `addFolder(path)` (to this session only), `pendingMovesTo` / `removeFolder` (photos set to move into it become undecided), `reorderFolders`, `jumpTo(index)` (also reopens a decided photo; `canSkip` stays true while one is reopened), `changeSort(choice)` (new random seed for a random order). |
| `settings/SwiperSettingsScreen.kt` | Settings → Swipe & Organize (stateless; each control passes one `SwiperConfig` transform): **Gestures** (left-handed, swipe distance, same distance up and down, flick speed, vibration), **Image card** (file name, date, size, open-in-another-app and full-screen buttons), **Folder tray** (show, position, starting layout, grid rows, page-turn delay, carry distance; disabled while the tray is hidden), **Preview strip** (show, thumbnail size, numbers; disabled while hidden), **New sessions** (starting order, a link to the universal folders naming them, their place first/last, thumbnails when choosing photos), **Performance** (photos loaded ahead), Reset to defaults (asks first). |
| `settings/UniversalFoldersScreen.kt`, `UniversalFoldersViewModel.kt`, `UniversalFoldersTestTags.kt` | Settings → Swipe & Organize → Universal folders: only the universal folders, in their order, each with a cross (remove) and a drag handle (`ColumnReorder`; TalkBack move actions); "Add folders" opens the folder picker (`FolderPickerRoute`, added at the end); empty state. Changes are stored at once: each in one transaction (`FolderStore.updateUniversal`), one after another in the order made (a fair lock); a reorder made on a list that changed meanwhile is ignored; rows are keyed by folder; `UniversalFoldersRoute` is in `OrganizerRoutes.kt`. |
| `settings/SwiperSettingsValues.kt` | Slider steps (5 %, 300 dp/s, 100 ms, 4 dp; every default sits on a step) and value labels. |
| `settings/SwiperSettingsViewModel.kt`, `settings/SwiperSettingsTestTags.kt` | The page's state holder (starts from the app's loaded options; writes not cancelled by leaving) and test tags. `SwiperSettingsRoute` is in `OrganizerRoutes.kt`. |
| `SortChoice.kt` | The nine sort options shown to the user (label + `SortOrder`). To add or reorder options, edit this enum and `strings.xml`. |
| `OrganizerTestTags.kt` | Test tags. |
| `sessions/SessionsScreen.kt` | Session list: settings ⚙ in the top bar (Swipe & Organize), cards with name, source path, "N left of M" + progress bar, menu (rename, delete with confirmation), "New session" button, empty state. |
| `sessions/SessionsViewModel.kt` | Session list from the store (listens only while the screen is visible), rename, delete. |
| `picker/BrowseParts.kt` | Pieces both storage browsers share: `StorageRootList`, `Breadcrumb` (takes a modifier: the picker puts its ⇅ after it), `DelayedProgress` (spinner after 150 ms), `SelectedChips` ("N selected" + removable chips). |
| `picker/NewSessionScreen.kt` | Custom picker, step 1: storage roots → folders with breadcrumb (each folder opens at its top; spinner only after 150 ms); tick folders or single files; with `showThumbnails` (setting `pickerThumbnails`) photos and videos show a 48 dp preview (`thumbnailModel`, decoded at that size, memory cache only; the type icon until it arrives or if there is none), folders their icon; "Select this folder"; a ⇅ menu at the end of the breadcrumb (above the list, inside a folder) orders the list (`PickerSort`); bottom panel with the selection, Photos/Videos filter, Next. Shows the access request first when needed; shows `FolderStep` in step 2. |
| `picker/FolderStep.kt`, `picker/SectionHeader.kt` | Step 2, two collapsible sections in settings-style groups: **Universal folders** (tick, unstar, remove, drag; a **Save** button in the top bar while they differ from the stored ones) and **Selected** (the folders picked now: tick, star, remove, drag, sort menu Order picked / Name A–Z / Z–A, "Your order" once dragged; "Add folders" opens the folder picker). Rows put their controls under the name when the name would be narrower than 168 dp × font scale. Each section's bar (`SectionHeader`, on `SectionBarLayout`) has **Select all** / **Unselect all** for its own list; title, buttons and chevron share one line when they fit, otherwise the buttons go on a line under the title; beside the sort menu, the menu's label gives way. One bottom button: Skip with nothing ticked (a session without folders), else Start. |
| `picker/PickerSort.kt` | The six orders of the picker's list (name A–Z / Z–A, date changed newest / oldest, size largest / smallest; folders first, ties by name; folders by name in the size orders); `DEFAULT` = name A–Z, each time the picker opens. Unit-tested in `commonTest/.../PickerSortTest.kt`. |
| `picker/FolderStepState.kt` | The folder step's rules (pure, unit-tested in `FolderStepStateTest`): each folder in one list; picked folders ticked, never twice; sort; a drag makes the order manual; unstar → Selected in its sorted place (top when manual, end when by pick); star → end of Universal; `universalChanged` against the stored list; a stored change replaces the list only with nothing pending; `tickAll` / `allTicked` per list (Select all); `sessionPaths` (exactly the ticked folders, universal ones at their place; nothing ticked = none). |
| `picker/NewSessionViewModel.kt` | Browsing (cancels a slow folder when another is opened; the previous folder's rows are dropped at once), selection (ticking a folder absorbs items ticked inside it; things inside a ticked folder show as included), options, `next` (scan; says so if nothing was found, else the folder step), folder step actions on `FolderStepState` (the stored universal folders flow in; folders of earlier sessions are not offered), `saveUniversal` (stores the universal list as shown; not cancelled by leaving), `start` (create the session with `sessionPaths` at `SwiperConfig.universalPlacement`; picked folders reach the folder library only now), `up` (folder step → sources). `setSort` orders the open folder's list (main thread, once per change) and every folder opened after; the default order needs no sorting (the library lists in it). The session starts in `SwiperConfig.defaultSort`, whatever the list order. |
| `src/commonMain/composeResources/values/strings.xml` | All organizer text. |

### 4.7 `:feature:settings` — settings

Package `org.rafee_m.photo.feature.settings`. Applies `photo.kmp.compose`; exposes `:core:designsystem` and `:core:data` (the settings file) (`api`). The main settings screen; each tool's own settings page lives in that tool's module (features never depend on each other) and is opened through navigation.

| File | Role |
|---|---|
| `feature/settings/build.gradle.kts` | Applies `photo.kmp.compose`, namespace, host tests. |
| `src/commonMain/.../AppSettings.kt` | `AppSettings` (theme mode, wallpaper colours, palette, pure black) and `ThemeMode` (`isDark(systemDark)`); reading and writing them as preferences (keys `theme_*`; a missing or unknown value is the default, so a removed palette never breaks reading). |
| `src/commonMain/.../SettingsScreen.kt` | The main settings screen (stateless; `SettingsActions`): **Appearance** (theme System/Light/Dark, colours, pure black: disabled with the light theme), **Tools** (one entry per tool's settings page; now Swipe & Organize), **About** (version, licence, privacy). |
| `src/commonMain/.../ColorSwatches.kt` | The colour choice: a Wallpaper swatch first (Android 12+), then each palette in its own colours, shaped like the home cards (mirrored large and small corners); 52 dp each, the row scrolls sideways on narrow screens. Choosing a palette turns wallpaper colours off. |
| `src/commonMain/.../SettingsRoute.kt`, `SettingsViewModel.kt`, `SettingsActions.kt` | `SettingsRoute` (entry point for navigation), `SettingsViewModel` (starts from the app's loaded settings, so the first frame is complete; one write per change, not cancelled by leaving), `SettingsActions` (the screen's callbacks). |
| `src/commonMain/.../SettingsTestTags.kt` | Test tags. |
| `src/commonMain/composeResources/values/strings.xml` | All settings text. |
| `src/commonMain/.../AppSettingsStore.kt` | `AppSettingsStore` (`settings` flow, defaults while the file cannot be read; `update { }` in one write, leaving other stores' keys alone). |

### 4.8 `:core:media` — showing photos and videos

Package `org.rafee_m.photo.core.media`. Applies `photo.kmp.compose`; exposes Coil (`api`). Moved out of `:feature:organizer` on 2026-11-27 so the deduplicator can show the same thumbnails (features never depend on each other). No strings.

| File | Purpose |
|---|---|
| `MediaModels.kt` (+ `src/androidMain/.../MediaModels.android.kt`) | `imageModel(path)` for full images (a `File` on Android, so paths are never URI-parsed), `thumbnailModel(path)` for previews and `formatDate` (one formatter kept per locale, main thread only). |
| `src/androidMain/.../MediaThumbnail.kt` | `MediaThumbnail` (image model for previews) and `addMediaThumbnails()` (registers its keyer and fetcher in an image loader). Each thumbnail, nothing ever written by the app: (1) the system's (only while the file has the size MediaStore noted: after a rename its entry can be another photo's) — Android 10+ `loadThumbnail` from MediaStore's cache, Android 8–9 the thumbnail MediaStore has stored (`storedThumbnail`); (2) else the one inside the file's EXIF (`embeddedThumbnail`); (3) else the file decoded at the requested size by the loader. (1)–(2) at most 4 at once (`project.md` §5.6 rule 4) and cancelled at once when no longer wanted (`withCancellationSignal`: a child coroutine cancels the `CancellationSignal`); a source failing with a runtime exception (MediaStore refusing access, malformed data) passes to the next. Used by the review grid, change dialog and preview strip. |
| `src/androidMain/.../QuickThumbnails.kt` | The read-only thumbnail sources: `storedThumbnail` (Android 8–9: MediaStore's thumbnail table, the stored file decoded near the size and turned by the photo's orientation; never the platform's `getThumbnail`, which writes under `DCIM/.thumbnails` from the app's process and decodes whole photos), `embeddedThumbnail` (JPEG/DNG, HEIC from Android 9: EXIF read from a stream — the path constructor asks MediaStore about transcoding on Android 12+ — thumbnail bytes read at the range EXIF names; used only when enlarged at most 1.25× as drawn (fill: the larger factor, fit: the smaller) and of the photo's shape within 5 % (not stale after a crop, not padded), turned by the EXIF orientation; malformed EXIF falls through). |
| `src/androidMain/.../MediaStoreEntry.kt` | `mediaStoreEntry(resolver, path, signal)`: a file's MediaStore `content://` entry (image or video collection; Android 10+ by volume, 8–9 in "external"), MIME type, whether it is a video and (8–9 only) a photo's orientation, and the size MediaStore noted; blocking, cancellable. Used by thumbnails and "open in another app". |
| `Zoom.kt` | Pure zoom rules (`Zoom`: scale and offset from the centre; pinch about the centroid, clamped to the image's edges, double-tap target; `lerp`, `fittedSize`). Unit-tested in `commonTest/.../ZoomTest.kt`. |
| `Formatting.kt` | `formatSize` ("2.0 MB", decimal units). |
| `src/androidHostTest/.../FormatDateTest.kt` | The reused date formatter follows a change of locale. |

### 4.9 `:core:dedup` — finding duplicates

Package `org.rafee_m.photo.core.dedup`. Applies `photo.kmp.library` (pure Kotlin, no Android, no I/O: files are read through interfaces `:core:data` implements). Exposes coroutines. Built from 2026-11-27 (`docs/plans/2026-11-27-deduplicator-implementation.md`).

| File | Purpose |
|---|---|
| `MediaFile.kt` | One listed photo or video: path, size, date changed, the **real** date taken (null when missing, never substituted), size as shown, orientation, video flag, MediaStore generation; folder, screenshot and camera-folder tests. |
| `DedupParameters.kt` | Every threshold in one place (sample size, decode side, quality gate, aspect tolerance, screenshot, edited-copy, same-scene and burst radii, ORB limits, 4 workers, the four level radii); `SimilarityLevel`, `ScreenshotRule`. Provisional until the owner's photo test. |
| `ExactStages.kt` | Byte-identical groups: equal size (no I/O) → digest of both 16 KiB ends → full digest, each stage only on files still tied; files ≤ 32 KiB are covered by their sample; `DigestSource` interface; progress per stage. |
| `GreyImage.kt` | 8-bit grey picture; area-average resampling (`resampled`, `scaledToFit`) that commutes with mirroring and turning when shrinking by whole factors. |
| `PerceptualHash.kt` | `Fingerprint` (hash, 7 orientation variants or null, quality, sharpness, decoded size = shape, the file's full size from its header or 0) and `PerceptualHash`: 32 × 32 → DCT → 8 × 8 without DC → median bits; the 8 orientations as sign flips and a transpose of the same block; quality = variance of the 63 frequencies (blank below `MIN_QUALITY`); sharpness = variance of the Laplacian at 256 px. |
| `PairSearch.kt` | `PairList` (pairs as flat ints) and `PairSearch.within`: every pair within a radius by comparing all pairs once (an index gains nothing at these radii), the distance being the smallest over a point's orientation variants; rows interleaved over 4 workers on the CPU dispatcher, cancellable per row. |
| `StarClustering.kt` | Best-first star sets: the best free point takes every free point paired with it; no chaining, independent of file order, each point in at most one set (duplicate pairs tolerated). |
| `KeeperRules.kt` | `KeeperRule`, `KeeperPolicy` (the user's first rule, then the default order; the camera-folder preference only between equal pixel counts, right after pixels), `Candidate`; `comparator(policy)` (ties by path) and `quality` ("best quality first": pixels, sharpness in 2 % steps, camera original, size — never size alone); every order is consistent (tested on all triples), so a sort cannot throw. |
| `Orb.kt` | `OrbFeatures` (positions + 4 Longs per keypoint; `tooFew` below 50) and `Orb.features`: FAST-9 (4-point pre-test, 64 K arc table), 3 × 3 non-maximum suppression, best 500, intensity-centroid angle in 30 bins, steered BRIEF-256 on 5 × 5 box sums from an integral image, fixed-seed pattern; `distance` (Hamming). |
| `OrbMatcher.kt` | `inliers(a, b)`: nearest-descriptor matches with ratio 0.8 and distance ≤ 64, one per target keypoint, then 200 rounds of 3-point affine RANSAC (6 px; no mirror, scale 0.5–2), deterministic. Measured on generated scenes: a 5° / 6 % move ≥ 24 inliers (median 46), unrelated ≤ 4; 2.5 ms per photo, < 0.1 ms per pair (desktop JVM). |
| `DedupEngine.kt` | `DedupReader` (digests, fingerprint, ORB features, stored verdicts), `AnalysisOptions`, `ScanPhase` + progress, `DedupAnalysis` (units = exact groups or single files, fingerprints per unit, `FoundPairs`: similar / edited / scene), `DedupEngine.analyze`: exact stages → one decode per unit (4 at once) → all similar pairs at the loosest radius → **edited copies** (equal real capture time; in one folder only with milliseconds) at ≤ 24 bits or ORB → **same scene** (same folder, within the span, ≤ 8 later neighbours, no screenshots) at ≤ 12 bits or ORB ≥ 20, the burst rule (≤ 3 s, ≤ 20 bits) only when ORB cannot judge; verdicts stored, keypoints kept for 32 recent photos, same-scene pairs judged in time order; a width and height the listing did not know (hidden-folder files) are filled from the fingerprint's full size, so "More pixels" and the sizes shown use them. |
| `Grouping.kt` | `GroupingOptions` (level, kinds, screenshot rule, keeper policy, dismissed pairs, files deleted since the analysis: left out before sets form), `DismissedPair` (size + hash, ordered), `SetKind`, `MemberRole`, `SetMember`, `DuplicateSet`; `Grouping.group`: similar sets (level, screenshots, aspect gate, dismissed) → same-scene sets from units not used → exact-only sets; exact copies merged into the set of their unit; each photo in at most one set; no I/O. |
| `Marks.kt` | `Proposal`, `MarkDefaults` (mark exact copies, mark suggestions), `SetMarks`: the user's choices over the proposals, "one member always stays", open suggestions, freed bytes, `canDelete`. |
| `ApplyCheck.kt` | `FileState` (`matches`: same size and date to the second, the one rule for "still the same file", also behind `FileOperations.isChanged`), `DeleteCheck`, `ApplyCheck.check`: just before a delete — gone, changed since the scan (size, date to the second), or no kept member of the set still there unchanged and a different file. |
| `Bounded.kt`, `Counter.kt` | `mapBounded` (at most N at once, in order, cancellable) and a thread-safe progress counter. |
| Tests (`commonTest`) | `DedupEngineTest` (end to end on generated photos through `FakeReader`: exact set keeps the camera copy; a hidden original listed as 0 × 0 is kept over a smaller copy by its header size; an exact copy listed without a size takes its twin's; one decode per unit; messenger copy similar; exact copies join their similar set; blanks never match; a step aside is the same scene via ORB; folder, time span and real capture time required; unrelated shots seconds apart and screenshots never a scene; low-texture burst only when ORB cannot judge and ≤ 3 s; verdicts stored; edited copy by capture time, but not whole-second shots in one folder; mirrors only with the option; videos never decoded; unreadable reported; exact-only decodes nothing; progress ends), `GroupingTest` (level, screenshots, aspect, dismissed, keeper policy, roles, one set per photo, kinds off, distances), `MarksTest`, `ApplyCheckTest`, `OrbTest` (enough keypoints on a photo, few on a blank; a picture matches itself fully; a step aside with a small turn and zoom matches; a crop shown at the same size matches; unrelated and mirrored do not; identical on every run), `PairSearchTest` (equals a double-loop oracle on clustered hashes with gaps and variants; workers neither lose nor repeat pairs), `StarClusteringTest` (centre takes neighbours, no chaining, independent of pair order, one set per point, filters), `KeeperRulesTest` (camera folder, user's first rule, sharpest of a burst, sharpness ties, path ties, quality never prefers a larger re-save), `ExactStagesTest` (bytes read per stage, small files, unreadable, empty, progress), `PerceptualHashTest` (copies ≤ Close, unrelated > Loose, the 7 variants equal the turned pictures' hashes, blank gate, sharpness, sizes); `TestImages` generates textured scenes and their variants (no binaries); `Fakes`. |

### 4.10 `:feature:dedup` — Find Duplicates

Package `org.rafee_m.photo.feature.dedup`. Applies `photo.kmp.compose`; depends on `:core:data` (and through it `:core:dedup`), `:core:designsystem`, `:core:media`. Built from 2026-11-27; screens follow the mockup agreed with the owner and the organizer's patterns (session list, review, settings rows).

| File | Purpose |
|---|---|
| `DedupConfig.kt` | `DedupConfig` (every option, the owner's defaults: hidden folders on, rotations off, suggestions only), `SetSort`, `PhotoSort`, `DedupLimits`; `analysis`, `grouping(level, dismissed)`, `markDefaults` turn it into the search's options. |
| `DedupSettingsStore.kt` | `DedupSettingsStore` over the shared settings file (`dedup_*` keys; only non-defaults stored; unknown or out-of-choice values read as the default). Also the **predefined search locations** (`searchLocations`, `updateSearchLocations`; key `dedup_search_locations`, paths joined by NUL, each once, in order): apart from `DedupConfig`, so Reset keeps them and a change never rescans. Tested in `commonTest/.../SearchLocationsSettingsTest.kt`. |
| `DedupDependencies.kt`, `DedupTestTags.kt` | What the screens need from `:app` (store, scanner, file checks, file operations); tags for tests. |
| `DedupRoutes.kt` | `*Route` entry points for `:app`: sessions, results (with the stored options as a flow), settings (with `onOpenSearchLocations`), `DedupSearchLocationsRoute` (the page, with the app's `FolderPickerSlot` over it while adding). `FolderPickerSlot.kt`: a folder picker supplied by the app. |
| `sessions/` | `DedupSessionsScreen` + `ViewModel`: the session list like the organizer's (name, sources, "46 sets · up to 182 MB" / "Not scanned yet" / "No duplicates found", rename, delete — forgets choices, never a photo), "New scan" (the organizer's picker in its Find Duplicates mode, wired in `:app`). |
| `results/ResultsViewModel.kt` | One session (`pause` / `resume` with the screen: a scan stops and continues, a waiting delete is cancelled; a new scan never shows the last results; and deleting: only photos still marked when the wait ends; a scan, leaving or opening a set during the wait cancels it; a delete under way is always recorded; Retry adds to the earlier outcome; deleted paths forgotten by the store, announced, removed from the sets, and only then the outcome shown): scans on open, on Scan again and when an option changes what is searched; any other change regroups the last scan off the main thread without reading a file; the user's marks (stored per session, one write after another in the order made, behind a fair lock set up before the screen's first work; a refused "delete the last copy" is not stored), accept suggestions (one set / every set shown), unmark every marked suggestion of the sets shown (their choices cleared, so they are open again; exact copies marked by default stay), "Not duplicates" (dismissed pairs, all sessions), the session list's summary; only the current scan may report "stopped"; a kind filter with no set left is dropped. |
| `results/ResultsPresenter.kt`, `ResultsModels.kt` | Pure: sets + choices + options → what is shown (`SetUiCache` reuses each set as shown while its set, choices and options are unchanged, and the order of sets) (`MarkState` KEEP / DELETE / SUGGESTED, `MemberUi.suggested` = proposed only as a suggestion, keeper first then the chosen order, sets of the filtered kind in the chosen order, marked totals over every set, open and marked suggestions over the sets shown). |
| `results/ResultsScreen.kt`, `ResultsMessages.kt`, `SetCard.kt`, `ResultsActions.kt` | The results: scan progress (step, bar, count, saved results reused, Stop, "Progress is saved"), stopped / failed / nothing found, kind chips, sections like the review's group headers (icons in the kinds' "on" colour roles), the "How alike" segmented control (always shown while similar photos are searched, so a strict level can be loosened), set cards (★ Keep, filled trash = marked, dashed trash = suggested; plurals), bottom bar with Mark all suggestions (it becomes **Unmark all suggestions** once no suggestion shown is open and some are marked). `FittedLabel`: a button label shrunk as far as needed to show whole (also the set page's bar). |
| `results/SetDetail.kt`, `SetDetailActions.kt` | One set's page, over the results: preview (tap a row to show it) with Compare, rows keeper first (size, format, folder from the storage root, date, badges), Keep / Delete per photo ("Delete?" while only suggested; the last kept photo's Delete disabled; `selected` semantics), ‹ › between sets, Not duplicates (not for exact copies), Accept suggestions, Done · next set. |
| `results/Compare.kt` | Two photos of a set stacked, zoom one and both follow (`core:media` zoom; double tap, animated as the full-screen viewer; panning stops at each photo's own edges), Keep A / Keep both / Keep B. |
| `results/Deleting.kt`, `DeleteDialogs.kt`, `DeleteActions.kt` | Deleting the marked photos: `DeletePlan` (paths, counts per kind, bytes), `DeleteState` (Confirm → Waiting 5 s with Undo → Running with Stop → Finished with what stayed and why, Retry for refusals), `deleteChecked` (the `ApplyCheck` of each photo against its set's kept photos just before deleting); the confirm, progress and result dialogs (the wait is in the results' bar). |
| `settings/DedupSettingsScreen.kt` (+ `ViewModel`, `TestTags`, `Labels`) | Settings → Find Duplicates: Where to look (first row: Predefined search locations, naming them, opens their page), What to find, How alike, Which copy to keep, Results, Saved scan data (count, Clear), Reset; only the shared settings rows of `:core:designsystem`. |
| `locations/SearchLocationsScreen.kt` (+ `ViewModel`, `TestTags`) | Settings → Find Duplicates → Predefined search locations, like Universal folders: the folders in their order, each with a cross (remove) and a drag handle (`ColumnReorder`; TalkBack move actions); "Add folders" (`AddFoldersRow`) opens the organizer's folder picker; empty state. Changes are stored at once, one after another in the order made; a reorder made on a list that changed meanwhile is ignored. A folder that is gone says why under its path (`LocationProblem.kt`, shared with the step), looked up again each time the screen is shown. |
| `locations/LocationStep.kt`, `LocationStepActions.kt`, `LocationStepState.kt`, `LocationStepViewModel.kt` | A new scan's step after the picker: the predefined search locations as stored (unticked), the list's bar (`SectionBarLayout`) with Select all / Unselect all, rows ticked as a whole (one checkbox for TalkBack) with × remove, "Add folders" (the app's folder picker; added ticked), **Save** in the top bar while the list differs from the stored one (ticks are never saved), one button: Find duplicates (something ticked), Skip (nothing ticked: only what was picked) or off (nothing picked or ticked). Rules pure in `LocationStepState` (`commonTest/.../LocationStepStateTest.kt`): a stored change replaces the list only with nothing pending; sources = picked then ticked, each once; `scanName` ("Camera +2"). `DedupLocationStepRoute` in `DedupRoutes.kt`; `:app` creates the session from the name and sources and replaces picker and step with its results. A folder that is gone (`StepLocation.problem`) says why, cannot be ticked, is left out by Select all and never scanned; `look()` runs after each change and each time the screen is shown, and `start` looks once more. `notSaved`: the session could not be written (a full phone), said above the button. |
| Tests (`commonTest`) | `DedupSettingsTest` (stored options: defaults, round trip, bad values), `DedupConfigTest` (each option, changed alone, reaches only its own switch of the search, grouping or marks: booleans side by side cannot be swapped unnoticed), `StorageFolderTest` (a folder shown from the storage root), `ResultsPresenterTest` (a cached result equals a fresh one; a tap in 20,000 photos rebuilds only its set: every other set is the same object as before; times printed, not asserted). |

### 4.11 `:core:batch` — rules of the batch tools

Package `org.rafee_m.photo.core.batch`. Pure Kotlin, no Android, no I/O. Used by `:core:data` (`BatchRenamer`) and `:feature:batch`. Design and reasons: `docs/plans/2026-12-23-batch-tools-plan.md` §6.1.

| File | Role |
|---|---|
| `RenameBatch.kt` | Entry point: `RenameBatch(files, namesInFolders, localTime)`, `plan(rule)` → `RenamePlan` (each photo's new name, notes, files that follow), `steps(plan, tag)` → what to rename in which order. `plan(rule, leftOut)`: photos left out keep their names, take no number and nobody gets their names; `togetherWith`: what goes out with one. `forCopies`: names for copies that go into other folders, where the originals' names count as taken. `RenameNote`: what the preview should point out. |
| `RenameRule.kt` | Every option: pattern, replacements, order, number restart, letter case, no date, style of an added number. `needsCameraData`: which photos have to be opened for it. |
| `NamePattern.kt`, `PatternParser.kt`, `TimeFormat.kt` | The pattern language (table in `NamePattern`'s comment), its parts, and what is wrong where (`PatternProblem`). |
| `PatternEditing.kt` | For a field in which a pattern is typed: `patternWords` (its words and where they are, also while the rest is wrong), `insertWord`, `withOption`, `withoutBrokenWord` (a deleted brace takes the whole word). |
| `NewName.kt` | Fills a pattern with one photo's values, the numbers left open; cuts long names. |
| `NameGiver.kt` | Free names: numbers in order, or `_2` for equal names; never one in use. |
| `PhotoGroups.kt`, `RenameFile.kt` | What belongs together (raw, video, XMP …); file kinds, stems and extensions; `nameKey`: which names are one file to shared storage (letter case, "ß" and "ss", both ways to write "é"; `androidMain/Decomposed.android.kt`). |
| `RenameStep.kt` | Safe order, both ways: chains from the free end, circles through a temporary name. |
| `WayBack.kt` | `wayBack`: the steps that give a batch its first names back, from wherever it got to; files deleted, edited or replaced since are left out, and none keeps a temporary name. `stepsDone`: how far a batch cut off by a killed app got, read from the storage. |
| **`metadata/`** | **Removing metadata** (plan §6.2). Never decodes a picture and writes nothing: it says from which pieces the cleaned file is made. |
| `metadata/MetadataCleaner.kt` | Entry point: `look(photo)` (what it holds, from head and tail), `clean(photo, choice)` → `Cleaned` (found, pieces, where the compressed picture is) or `Refused`. `MetadataKind`, `CleanChoice`, `Findings`. |
| `metadata/JpegFormat.kt`, `JpegImage.kt` | JPEG: its segments, and what lies behind the picture (HDR map, preview, video, Samsung's trailer). While any of that stays, nothing in the file moves. |
| `metadata/HeifFormat.kt`, `HeifTables.kt` | HEIC and AVIF: items and their places; metadata is overwritten and taken out of the tables, whose size is kept. |
| `metadata/PngFormat.kt`, `WebpFormat.kt` | Rows of chunks: what goes is cut out. |
| `metadata/HiddenVideo.kt`, `SamsungTrailer.kt` | A motion photo's MP4 (place, notes, times) and Samsung's blocks, overwritten in place. |
| `metadata/ExifBlock.kt`, `ExifTags.kt` | EXIF made anew from zeros with the values that stay at their old place; the table of tags → what they are (`Rule`). |
| `metadata/XmpPacket.kt`, `XmpNames.kt`, `XmlReader.kt`, `IptcSegment.kt` | XMP values taken out and put in by their place in the text, the rest exactly as written (`changed`: the spaces of a packet first); namespaces and names → what they are; IPTC captions and tags. |
| `metadata/TagEditor.kt`, `Tags.kt` | **Tags** (plan §6.3). Entry point: `look(photo)`, `edit(photo, TagEdit)` → `Edited` (tags, pieces, what is untouched) or `Refused`; `undoing`: the exact way back. `tagsIn` (what a user typed), `tagKey` (which tags are one). |
| `metadata/XmpTags.kt`, `IptcTags.kt` | The entries of `dc:subject` and of the lists of digiKam, Lightroom and Windows; IPTC keywords with their letters and their 64 bytes. |
| `metadata/TaggedFormats.kt` | Where a JPEG, PNG and WebP hold XMP, and the file with another. `PictureList`: the list that says where an HDR map is, corrected for a longer head. |
| `metadata/PhotoBytes.kt` | Reading a file in parts; numbers and text in bytes. |
| `NaturalOrder.kt`, `NameText.kt` | `IMG_2` before `IMG_10`; Android's rules for names, letter case. |
| Tests of `metadata/` (`commonTest`) | `JpegCleanTest`, `OtherFormatsCleanTest`, `BlocksTest`, `TagEditorTest`, on photos put together byte by byte (`PhotoBuilders.kt`) with a word per secret. Each clean is repeated: it must find nothing, and the same picture. 20,000 files damaged at random. `CopyNamesTest`: names for copies, 2,000 random batches. |
| Tests (`commonTest`) | `PatternEditingTest` (20,000 random edits), `NamePatternTest`, `NaturalOrderTest`, `RenameBatchTest` (order, numbers, clashes, pairs), `RenameStepsTest`: 6,000 random batches (`RandomCase`) on a pretend storage (`Fixtures.kt`): nothing replaced or lost, undone backwards, repeated without change; and 20,000 photos in time. `WayBackTest`: undone from any point, with other apps deleting, editing and adding files in between; recovery at any point. |

### 4.12 `:feature:batch` — Batch tools

Package `org.rafee_m.photo.feature.batch`. Design: `docs/plans/2026-12-23-batch-tools-plan.md` §5, §6.1.

| File | Role |
|---|---|
| `BatchRoutes.kt` | Entry points for navigation: `BatchToolsRoute`, `RenameRoute`, `CleanRoute`, `TagsRoute`. |
| `BatchDependencies.kt`, `FolderPickerSlot.kt` | What the screens need: `RenameLibrary`, the one `BatchRenamer`, `RenameSettingsStore`, whether favourites are lost (Android 11), `CleanDependencies` and `TagDependencies`; the app's folder picker. Built by `PhotoApp.batch`. |
| `RenameRunner.kt` | Runs one rename, continuation or undo and says how it goes (`RenameRun`). After Stop or an error it asks the journal what is left, never its own memory. |
| `RenameRunDialog.kt`, `RunActions.kt` | Progress with Stop; result with Undo; stopped at a file (reason, Continue, Undo, Later; no Continue where it could only stop there again, `canContinue`); a rename or an undo that could not start. Used by the rename screen and the tools' list. |
| `BatchParts.kt`, `RunParts.kt` | What the tools' pages share: a photo that a tap leaves out (`PhotoRow`), the bar with the one button (`BottomAction`), the page without photos (`NothingFound`), `rememberIsTyping`; the progress dialog and the list of failed photos. |
| `tools/` | The tools' list with the last rename: undone after a question, or finished first when half done (all tools are off until then: cleaning and tagging change the sizes by which a rename knows its photos). |
| `clean/CleanForm.kt`, `CleanSettingsStore.kt` | Every choice of Remove metadata; `choice` (what goes), `targetOf`, `namesBy`. Stored when a clean starts, but never whether originals were replaced. |
| `clean/CleanState.kt`, `CleanViewModel.kt` | The photos, what each holds, those left out, and the copies' names, which belong to one set of choices (`isPlanned`), so the button does only what is shown. `showsDate`: a name that tells the date. |
| `clean/CleanScreen.kt`, `CleanOptions.kt`, `CleanPhotos.kt` | One page: what to remove, how to save, the photos (a tap leaves one out); the bar says what is missing. Replacing asks. |
| `clean/CopyNamesPage.kt` | New names for copies: the rename tool's form, preview and options. |
| `clean/CleanRunner.kt`, `CleanRunDialog.kt`, `CleanRunActions.kt`, `CleanActions.kt`, `CleanLabels.kt` | Running with Stop; the result with each failed photo and "Go on with the other"; callbacks; words. |
| `tags/TagForm.kt`, `TagState.kt`, `PickedPhotos.kt` | What becomes of each tag (`TagMark`; a tap goes through `TagChip.next`), and what that means for each photo. A tag still in the field counts already. `PickedPhotos`: all that does not depend on the choices, so that a letter typed counts no photo again. |
| `tags/TagViewModel.kt`, `TagRunner.kt`, `TagSettingsStore.kt` | Lists and reads the photos, again after each run whatever their size and date say; runs, goes on with the rest, undoes: the way back is for everything since the last result was closed, the newest first. Stored: tags used (60), whether the date is kept. |
| `tags/TagsScreen.kt`, `TagChips.kt`, `TagRunDialog.kt`, `TagsActions.kt` | One page: field, tags, tags used before, date, photos; the result with Undo, which only Close or Back closes. |
| `rename/Listed.kt` | One list of files with what is around them and what was read from them, for both tools; `sampleName`. |
| `rename/RenameForm.kt` | Every choice, as typed; `toRule`; `StartPoint` (Date and time, Text and number, …). |
| `rename/RenameState.kt`, `RenameViewModel.kt` | The preview belongs to one form, one list of files and those left out (`isUpToDate`), so the button does only what is shown. Plans off the main thread on each change; opens photos once, when a choice needs it, 64 between two looks at newer changes; brings the list up to the storage after "files changed" or an undo. |
| `rename/RenameScreen.kt`, `FormAndPreview.kt` | The screen: bar with the button (hidden while the keyboard is open), and one list with starting points, field, words, options and preview. `FormDraft`: what is being typed (cursor, empty replacements). |
| `rename/PatternField.kt` | The field: words in colour, the problem underlined and explained, patterns used lately. The text is shown as it is, so the cursor never has to be translated. |
| `rename/WordOptions.kt`, `NumberDialog.kt`, `SliceDialog.kt` | A row and a dialog for each word that can be written another way, with the first photo as example. |
| `rename/RenameOptions.kt` | More options: number restart, folder by folder, letter case, file type, equal names, missing dates. Only those that can matter now. `chosenOptions`: those not as usual, in words, for the row on the rename screen. |
| `rename/PreviewList.kt` | Order menu, "To check" filter, one row per file (a tap leaves it out) with its folder (when there are several), what follows it and what to know. |
| `rename/RenameSettingsStore.kt` | The last rename's choices and the last six patterns, in the shared settings file; written when a rename starts. `unused`: choices not used yet, kept while the app runs. |
| `rename/RenameLabels.kt`, `RenameActions.kt`, `HelpDialog.kt`, `BatchTestTags.kt` | Words for every choice, note and problem; the screen's callbacks; the list of words; test tags. |
| Tests | `commonTest/RenameFormTest`; in `app/src/test`: `RenameViewModelTest`, `RenameRouteTest`, `CleanRouteTest`, `CleanFromHomeTest`, `TagsRouteTest`, `TagRunnerTest`, `TagsFromHomeTest`, `BatchToolsTest`, `BatchScreenshotTest`; `commonTest/TagStateTest`. |

## 5. Tests

UI and integration tests live in `app/src/test` and run on the JVM (no device needed) using Robolectric. Pure-logic tests live in their module's `src/commonTest` (run by `check` through the module's `allTests` task).

| File | What it proves |
|---|---|
| `HomeScreenTest.kt` | The three cards and the settings button are shown and clickable; each reports exactly its own tap. |
| `AppNavigationTest.kt` | Launches the real `MainActivity`: starts on home; each entry point opens its own screen (settings: the real screen; a theme chosen there and a swiper option on its Swipe & Organize page are stored; a universal folder removed on the universal folders page is removed from the store); organizer → session list → new session asks for storage access → back; a swipe is saved when leaving and shows in the list; system back and the toolbar arrow return home; stored swiper options reach the swipe screen (no strip, no tray); leaving a screen finishes within the shared transition time; the current screen survives activity recreation; start-up does not create the organizer's objects (database, media library); the app does not intercept Back on home (so Back leaves the app); the card's full-screen button opens a photo in the zoom viewer and a video in the video player; a gesture option changed in Settings while a session is open applies to it on return (same distance up and down); a folder chosen from the card's long-press list (tray hidden) is a move in the session. Settings → Find Duplicates → Predefined search locations: a removed location is stored, Add opens the organizer's folder picker and Back closes it. A new scan (Android 10 path, as Robolectric cannot answer Android 11's all-files-access check): the picker's Next with nothing ticked opens the locations step, back returns to the picker, a ticked location alone is scanned (session "Cats" with its path), and back from the results reaches the session list. A scan that a full phone refuses says so and can be tried again. |
| `ThemeSettingsTest.kt` | The real `MainActivity` draws with the stored settings at start (dark + pure black → black background) and follows changes while running (blue light → black → green light); status-bar icons follow the app's theme, not the system's; the light/dark choice reaches the system's per-app night mode (Android 12+, for the splash); on Android 11 the app is still themed. |
| `FirstFrameTest.kt` | The first-frame hold skips frames until ready, then releases for good; a file that never arrives holds the screen for 500 ms only; nothing is held when already ready. |
| `core/data/src/commonTest/.../SettingsFileTest.kt` | A read error gives the defaults at once and later values still arrive; retries double up to a minute and never stop (virtual time). |
| `feature/settings/src/commonTest/.../AppSettingsTest.kt` | Defaults when nothing is stored, every setting round-trips, unknown stored names fall back, theme mode → dark. |
| `feature/settings/src/androidHostTest/.../AppSettingsStoreTest.kt` | On a real file: a change survives reopening; a damaged file gives the defaults and can be written again. |
| `feature/organizer/src/commonTest/.../SwiperSettingsTest.kt` | Defaults when nothing is stored; every option round-trips (with a guard that fails when a new field is not changed in the test); out-of-range and NaN values clamped or defaulted; defaults inside the limits and preloading within the performance rule; unknown names fall back; reset removes only the swiper keys. |
| `SettingsScreenTest.kt` | Main settings: distinct headings (announced as headings), theme segmented buttons, wallpaper swatch first and a palette replacing it, no wallpaper swatch on Android 8–11, pure black disabled with the light theme, swiper entry. |
| `SettingsScreenshotTest.kt` | Golden images of the main settings: light (green), dark (rose), pure black (blue), small screen with 1.5× font; the whole Swipe & Organize page (light, defaults) and with tray and strip hidden (dark, their options disabled); universal folders (light). |
| `UniversalFoldersTest.kt` | On the real store (fake media library): picked folders added at the end (one already universal stays put), reordered, removed; two quick changes both kept in the order made; a reorder made on an older list is ignored. Screen: only universal folders, remove / TalkBack move / add reported; empty state. |
| `SwiperSettingsScreenTest.kt` | Swipe & Organize page: six headed categories with every option; each switch and choice changes only its option; sliders store values on their steps; starting order from the dialog; options of a hidden tray or strip disabled; reset asks first. |
| `HomeScreenScreenshotTest.kt` | Pixel comparison of the home screen in light, dark, and small-screen + 1.5× font. |
| `app/src/test/screenshots/*.png` | The reference ("golden") images. |
| `core/designsystem/src/commonTest/.../SegmentWidthsTest.kt` | The segmented rows' widths: equal while all labels fit, a long label takes room from short ones, proportional when there is too little room. |
| `core/designsystem/src/commonTest/.../PhotoTypographyTest.kt` | The three voices (weights, letter spacing, tabular figures) and that every other role is Material's default. |
| `core/designsystem/src/commonTest/.../PhotoColorSchemeTest.kt` | Palette chosen without wallpaper colours, wallpaper wins, green = the original palette, every palette distinct with a light and a dark scheme, pure black (black background, raised surfaces still in steps and visible, accents unchanged; also on wallpaper colours; not in light). |
| `core/session/src/commonTest/.../SessionEngineTest.kt` | Decide/skip/undo, counters and sizes, undo limit, saved cursor correction, preload order incl. wrap-round, review edits, re-sorting only undecided items, removing a folder (its moves back in their places; one pass, timed on 40,000 photos), change hand-over for batched saving. |
| `core/session/src/commonTest/.../SortOrderTest.kt` | Every sort field in both directions, tie-breaking, repeatable random order, also once the items have ids. |
| `core/data/src/commonTest/.../MediaFilesTest.kt` | Extension recognition, MediaStore path filter (escaping, no match on sibling folders with the same prefix), picker order. |
| `AndroidMediaLibraryTest.kt` (in `app/src/test`) | Folder listing on a real temporary directory (types, sizes, dates changed; already in `PickerSort.DEFAULT`, which lets the picker skip sorting); session scan against a fake media provider (query arguments, row mapping, date fallback, duplicates and broken rows). |
| `SessionStoreTest.kt` (in `app/src/test`) | The real Room store on Android SQLite (in memory): setup and item order round-trip, decisions + re-sort + cursor survive a reload and resume correctly, session list counts and ordering, rename/sort, delete only removes that session, empty session. |
| `core/data/src/commonTest/.../LiveSessionTest.kt` | Saves are batched after a pause; decide→undo saves the latest state once; a failed save is retried; screens share one session and the last to leave saves it; reopening waits for the closing save; sort change stored. |
| `PermissionsTest.kt` | The installed app requests nothing but its storage permissions (and AndroidX Core's own signature permission): no permission merged in from a library. |
| `FileOperationsTest.kt` | Real files in a temporary folder: delete (and repeat), move with folder creation, name clash numbering, identical file already there, a failed copy leaves nothing behind, a file larger than the space left, a file on storage not connected, the same file reached by another path never deleted (a link stands in for shared storage's letter-case-blind paths), repeat after interruption, copy-and-verify path (no rename), move into its own folder, numbered names. |
| `ApplyChangedFileTest.kt` | Apply on real files and the real store after other apps changed them: a photo that took a marked one's path is neither deleted nor moved (also at the same size), its decision stays; unchanged and gone files are applied as before. |
| `ApplyTest.kt` | Apply on the real store with a fake file layer: deletes and moves exactly the decided items and forgets only those; a failure keeps its decision and is retried; stopping keeps finished work and leaves the rest unchanged. |
| `ReviewTest.kt` | Grouping on the real store (order of sections, per-folder moves, totals; only the session's folders offered) and that a review change shows on the swipe screen's session; screen: section totals, closed sections open on tap, change via dialog, Apply text and disabled state, the question for moves, deletes and both, thousands of failures built lazily. |
| `SwipeViewModelTest.kt` | Swipe state holder on the real store: actions/undo/counts/preload, strip window and jumping, changing the order mid-session (only undecided items move; order and a folder move are saved). |
| `NewSessionViewModelTest.kt` | Browsing and up/back, the list order (open folder and folders opened after; the session still starts in the setting's order), no rows of the previous folder while the next one loads, folder ticking rules, start with chosen options creates the session, empty result creates nothing, start disabled without selection or media type. Folder step on the real store: only universal folders offered (unticked), Skip = no folder (not even universal ones), Select all universal = every universal folder, Start = exactly the ticked ones at their place (end or start), picked folders stored only at start, universal changes stored only by Save and lost otherwise, sort and drag. |
| `NewSessionRouteTest.kt` | The picker as navigation shows it (real stores, a fake library): the thumbnails setting reaches the screen, off by default. |
| `PickSourcesRouteTest.kt` | The picker for Find Duplicates: its title, the ticked folder and media types handed back by "Find duplicates", no folder step (seen failing with the button unwired). The button reads Next; with nothing ticked it is on, says the predefined locations come next, and hands back no sources. |
| `DedupSettingsScreenTest.kt` | Settings → Find Duplicates: the Predefined search locations row (None / their names / nothing while unread; opens the page), headings, each switch, segmented and list choice changes exactly its option, Clear and Reset ask first, similar options greyed while similar photos are off. |
| `SearchLocationsTest.kt` | Predefined search locations on a real settings file: added at the end (one already there stays put, picked twice stored once), reordered, removed; two quick changes both kept in order; a reorder made on an older list is ignored. Screen: rows (name, path), remove / TalkBack move / add reported, empty state. A folder that is gone is marked, with its path. |
| `LocationStepTest.kt` | The new scan's step: on a real settings file Save stores the list as shown and never the ticks, nothing is stored without Save, start hands over name and sources once (nothing with nothing to check); screen: Skip / Find duplicates / off, Save only after a change, Select all ↔ Unselect all, row actions, empty state; the bar's title and Select all whole at 320 dp with 1.5× text. Folders that are gone: marked, looked for again, not ticked; one gone right before the start stops it once. |
| `DedupScreenshotTest.kt` | Golden images: the predefined search locations page and the new scan's step (also 320 dp with 1.5× text), settings (and its Results group on a 360 dp phone: the sort labels fit), session list, scanning, results light and dark, set detail light and dark, Compare, delete question, wait and outcome (`DedupSamples` builds the data). Both with folders that are gone. |
| `ResultsViewModelTest.kt` | Results through the real scanner over `FakeDedupFiles` and the real database: hidden folders and the smallest size scan again (smaller files left out), the order in a set follows the setting with the keeper first, exact set marked / similar suggested, a level change reads nothing, the last copy cannot be marked and the refusal is not stored, choices survive reopening, 200 quick choices on one photo are stored in the order made, mark-all and its count follow the kind filter, unmark-all puts the marked suggestions shown back (stored; exact copies stay marked), a filter whose sets are gone falls back to all kinds, Stop then Continue, only search options rescan, Not duplicates sticks, the list's summary, missing session and refused listing, a hidden original listed 0 × 0 kept over a smaller copy by its header size (also from the saved results). Store waits run the main thread and wait for a later choice to be stored; after each test the screens it opened are closed and their writes waited for. |
| `TextFits.kt` | Test helpers: `onTextIn` (a label inside a tagged button) and `assertTextFits` (shown whole: not cut, wrapped away or ended with "…", from the laid-out text). |
| `DedupSetDetailTest.kt` | Set detail and Compare: the bar's labels show whole at 360 dp, choices reported per photo, the last kept photo's Delete disabled, no Not duplicates for exact copies, Done on the last set, Compare starts from the keeper and the shown photo, Keep A / both / B. |
| `DedupResultsRouteTest.kt` | The results route with its real ViewModel over `FakeDedupFiles` and `FakeFileOperations`: a suggestion accepted in a set shows marked in the results bar, Keep both in Compare keeps both, Not duplicates closes the set and removes it, a marked photo deleted 5 s after confirming, opening a set during the wait cancels it. |
| `DedupListingTest.kt` | The hidden-folder walk on real folders: `.nomedia` folders (and below, also when the picked folder or photo is itself below one) listed only with hidden folders on, dot-folders and `Android/data` skipped, a link to a folder above does not loop, only the picked media types; `missing` names the files that are gone. |
| `ResultsDeleteTest.kt` | Deleting through the ViewModel: counts per kind, nothing deleted during the 5 s, Undo, a photo kept during the wait stays, a changed photo is skipped, a copy whose kept photo is gone is never deleted, a photo out of reach (card taken out) is not counted as deleted, Retry after a refusal; store rows forgotten; the outcome appears only once the photos have left the results. |
| `DedupDeleteScreenTest.kt` | Each delete step on the results screen: Delete N (off with none), the question (kinds, space, not-identical warning only with similar photos, permanent), the wait with Undo, progress with Stop, the outcome (reasons; Retry only for refusals; thousands of lines built lazily). |
| `FakeFileOperations.kt` | Deletes from `FakeDedupFiles`; chosen paths refused as the system would. |
| `DedupScreensTest.kt` | Session list and results screen (a set's four thumbnails fit its card at 360 dp, equal in size; the bar's labels show whole there): progress texts and Stop, Continue, chips, sections, set cards, level, mark-all (off with nothing open; Unmark all with every suggestion shown marked, whole at 360 dp), a closed section, nothing found with the level control kept, the list's states and delete confirmation. |
| `OrganizerScreensTest.kt` | Session list: empty state, card text, open, delete only after confirming, finished state. Picker: access request, open vs tick, start enabled only with a selection, another folder opens at its top, the list-order menu (only inside a folder, six list orders), thumbnails only for photos and videos and only with the setting. Folder step: no Skip hint, Skip/Start, each row's actions, Select all / Unselect all per list (both bars whole at 320 dp with 1.5× text, real text measuring), Save only with unsaved universal changes, sections collapse separately, sort menu, a handle drag reports the new order on lift (with frames between moves), TalkBack move action, each row one toggle and the handle without a tap. |
| `feature/organizer/src/commonTest/.../VideoStateTest.kt` | The video rules with a fake engine: nothing before play; one engine reused; moving the card pauses and hides; release and reopen where it was (from the start after the end; at a seek made meanwhile); a new top card stops it; replay; scrubbing; time format. |
| `CardFolderMenuTest.kt` | The card's long-press folder list with real gestures and no tray: opens anywhere on the photo in tray order; choosing = move and closes; a tap outside (given to the menu's own window, as on a phone) only closes; a tap or swipe never opens it; 9 folders show 6½ rows of 48 dp (the seventh cut in half) and scroll; a drag after the long press closes it and still swipes; holding after it requests no frames; no folders = "Add folders"; same-name folders show their parent; a reopened move's folder is selected; TalkBack action; a long press on a playing video does not pause it; no list without `FolderMenuUi`. |
| `VideoCardTest.kt` | Video cards on the swipe screen with a fake player: no play button on photos; play loads and shows the controls and full screen; a swipe pauses and decides; a card let go without a decision stays paused and play resumes without reloading. |
| `UnplayableVideoTest.kt` | `hasUnplayableVideo` on Media3 track lists (Robolectric: the track classes need Android). |
| `feature/organizer/src/commonTest/.../SwipeOutcomeTest.kt` | Swipe rule: long drags, short drags snap back, flicks only in the direction moved, swapped directions. |
| `SwipeDistanceTest.kt` | Real slow drags and a quick short flick on a phone-sized screen: sideways the swipe counts at the set share of the width; up/down at a share of the height, or of the width with `sameDistanceUpDown`; a short flick counts at 400 dp/s and not at 1600; each change applies to the open screen. |
| `SwipeTest.kt` | Real touch gestures on the card (right/left/up/down, swapped), buttons, undo disabled, skip disabled and swipe-up settling back when only one photo is left, undo and strip taps ignored while a card flies off, top-bar counts and card details, finished state. |
| `SwipeScreenshotTest.kt` | Golden images of the swipe screen with a real decoded image (light), the tray as chips on top (light), chips at the bottom (light) and grid (dark), a photo carried onto a folder with the tray on top and at the bottom (light), the card's long-press folder list (light with 9 folders and a same-name pair; dark on a reopened move, opened upwards; whole screen, `captureScreenRoboImage`, since a menu is its own window), the review screen (light), and the finished state (dark). Installs a deterministic image loader before each test: decoding on the calling thread so images are complete before capture (the app's loader decodes in the background, which tests do not wait for), no memory cache, no hardware bitmaps, the thumbnail fetcher registered (no MediaStore in tests, so files are decoded). |
| `SwipeFrameTest.kt` | Frame by frame (test clock) after a Keep: the photo underneath stays fully on screen during the fly-off and hand-over. Blind to effect timing (the test rule runs effects before layout). |
| `SwipeHandOverTest.kt` | The same check with the main thread run like a phone's: the real activity on Robolectric's paused looper, stepped one message at a time, so the frame drawn between the hand-over and the deck's reset effect is seen. Caught the one-frame flash after every swipe (2026-11-16). |
| `FullStorageTest.kt` | A phone without a free byte: settings, sessions, folders and Apply carry on, and say so where the user can do something. |
| `FolderCheckTest.kt` | `AndroidFolderCheck` on real files: there, renamed, now a file, on a card taken out, without storage access. |
| `PictureAfterRenameTest.kt` | With the app's own image loader and renamer: photos that swap names, and a photo moved onto a deleted one's name, are shown as themselves. |
| `TopBarsOnSmallPhonesTest.kt` | Titles and the swipe counts are whole on a 320 dp phone, also with large text. |
| `MediaThumbnailsTest.kt` | Previews use the system's thumbnail when a (fake) MediaStore knows the file; a thumbnail no longer wanted cancels the system's work; at most four are made at once; the EXIF thumbnail of a file MediaStore does not know (turned as the photo is; a slightly smaller one used, a far smaller one not, the short side counting for cropped tiles; not when of another shape than the photo); a MediaStore that refuses the lookup falls back to the file; Android 9: the stored thumbnail read (turned by the orientation column), nothing created under `DCIM/.thumbnails`, none asked for when there is none; the file decoded at the requested size otherwise. `JpegWithThumbnail.kt` builds JPEGs with an EXIF thumbnail byte by byte (Android cannot write one). |
| `FolderTrayTest.kt` | Real taps and drags: tap a tile = move; drag the card onto a chip or grid tile = move; release on the tray elsewhere = nothing; carried preview: size, corner beside the finger (tray on top and at the bottom), not below the carry line, not with the tray collapsed, released elsewhere = skip; holding a photo still requests no frames; holding it at the row's end scrolls to the last folder; tray on top by default or between photo and buttons (`trayPosition`), drops and release rules the same at the bottom, a tapped folder pulls the photo towards the tray; style switch and collapse. |
| `FolderPickerTest.kt`, `FolderPickerRouteTest.kt` | Folder picker: in `LOCATIONS` mode no "New folder" and its own hint; several folders ticked across folders, only folders listed, a folder and one inside it both kept, a new folder ticked by its path, starting again clears; up to the roots then "close"; rows open or tick, Add needs a choice and reports it, chips; the route adds two folders together and back goes up folder by folder, closing at the roots. |
| `DatabaseMigrationTest.kt` | Database files built from each committed `<version>.json` open with today's code: version 1 keeps its sessions, version 2 sessions keep every folder in tray order, version 3 sessions stay and the deduplicator's tables work, version 4 saved results stay and a hidden file without its full size is decoded once more (an indexed one is not), version 5 sessions stay and a batch rename is remembered; folders keep insertion order and are not duplicated. |
| `RenameViewModelTest.kt` | From picked files to new names and back on real files: the preview follows every change; photos opened once and only when needed; a change during reading; files changed meanwhile (the list is read from the storage and the next try works); Stop, a refused file, a failing write, a half-done rename from before. |
| `RenameRouteTest.kt` | The rename screen as the user meets it, real taps and typing: starting points, words, whole-word backspace, mistakes explained, each word's dialog, find and replace, options, files to check, rename, undo, rename again. |
| `MetadataFilesTest.kt` | Removing metadata on real files, read back with Android's EXIF reader: copies, replaced originals, dates, each way to fail (nothing is left behind, the others go on), a faulty cleaner whose file is thrown away, a photo edited meanwhile, Stop; decisions and the last rename follow. |
| `TagFilesTest.kt` | Tags written into real files and taken back byte for byte; each way to fail; a faulty editor whose file is thrown away; Stop; a decision follows. |
| `CleanRouteTest.kt`, `CleanFromHomeTest.kt` | The Remove metadata screen with real taps on real files; and the whole way from home with both pickers. |
| `TagsRouteTest.kt`, `TagRunnerTest.kt`, `TagsFromHomeTest.kt` | The Tags screen with real taps on real files: typing, the states of a tag and what TalkBack says of them, undo, going on with the rest, a photo changed meanwhile; runs and undos that are stopped and gone on with; and the whole way from home. |
| `BatchToolsTest.kt` | The tools' list: undo after a question, a half-done rename finished before another, or left as it is when it can be neither continued nor undone; an undo that could not start. |
| `BatchScreenshotTest.kt` | Golden images of the batch screens and their dialogs; the names in them come from the real rules. |
| `BatchFixture.kt` | Real files, database in memory, settings file; only the index is made up (`IndexedLibrary`, which also counts opened photos). |
| `BatchRenamerTest.kt` | Batch renames of real files with the real store: done and undone; cut off at every step with every number of renames the journal does not know of, then finished and undone; undo itself cut off; Stop; an outdated preview; a name taken, a file edited, gone or refused meanwhile; a card taken out; a half-done batch comes first. |
| `RenameFollowTest.kt` | Two photos trade names: the one marked for deletion is the one Apply deletes; sources, marks and scan results follow (nothing is read again) and come back with an undo; 5,000 photos journaled in time. |
| `RenameLibraryTest.kt` | Rows of a pretend index mapped (portrait turned, no date stays none); hidden names and folders in the way; the camera's clock, hundredths and model from real EXIF; a date the index leaves out; zeros, impossible dates and unreadable files change nothing; from a folder to its new names. |
| `core/data/src/androidHostTest/.../ReadingFilesTest.kt` | Opening many files: results in order, at most four at once, cancelling stops between two. |
| `JpegWithExif.kt` | `File.writeJpegWithExif`: a tiny JPEG with given EXIF tags; `PlaceDateAndCamera`. |
| `RenameFolder.kt` | A real folder of small files to rename, `WatchedRenameFiles` (the real storage that can refuse, lose its card or be watched), and `killedBeforeTheFirstRename` (an app that ends with a batch written down). |
| `DedupStoreTest.kt` | Deduplicator sessions (sources, types, summary), marks per session (set, change, clear), cascade on delete, `forget` in every session, dismissed pairs stored once. |
| `DedupScannerTest.kt` | The scanner on real JPEGs and the real database: exact copies found, a second scan reads nothing (all reused), a changed file is read again, a cancelled scan keeps what was recorded (deterministic: cancelled from the progress report), files gone are forgotten, a file that is no picture is not decoded again, a decode that failed this time is tried again, progress starts with the listing; an EXIF-turned JPEG decodes as shown at the decode side with its full size turned the same way (also on Android 8, `@Config(sdk = [26])`); digests. |
| `DedupScanCacheTest.kt` | What a scan keeps, over `FakeDedupFiles` (no native graphics): a filtered or empty listing keeps the results of files still there, a gone file's are forgotten, ORB verdicts are saved with the batches and hold only while both photos are unchanged, the CPU work never runs on the caller's thread. |
| `OrganizerScreenshotTest.kt` | Golden images: session list (light), empty list (dark), picker (light), with thumbnails (light; real decoded images, one file that cannot be decoded keeps its icon) and on 320 dp with 1.5× text (long folder name), folder step (light) and on 320 dp with 1.5× text, folder picker (light), access request (dark), apply result with a failure (light). |
| `app/src/test/resources/robolectric.properties` | Which Android version the JVM tests emulate (36). |

## 6. Quality tooling and CI

| File | Role |
|---|---|
| `config/detekt/detekt.yml` | detekt overrides: Composable naming, the `rafee_m` underscore, magic numbers in property declarations, Room DAOs exempt from the function-count rule, formatting on, 120 columns. |
| `config/lint/lint.xml` | Android Lint overrides: silences "newer version available" checks (versions are pinned deliberately). |
| `.github/workflows/ci.yml` | The gate. On pushes to any branch (and pull requests from forks): `scripts/verify.sh` plus the benchmark and debug APKs in one Gradle run; uploads both APKs, or the reports if it fails. Gradle cache (MIT `basic` provider) saved from pushes to any branch. After the gate it prints the numbers to compare against (`scripts/report-metrics.sh`), even when the gate failed. Optional secret `TEST_SIGNING_KEYSTORE`. Details: `docs/ci.md`. |
| `.github/workflows/release.yml` | Release. On a tag `v<versionName>` (or a release published on GitHub): checks tag, version and changelog length, builds the unsigned release APK, builds it again from a fresh clone and requires identical bytes, signs it with apksigner from build-tools 34, runs F-Droid's `apksigcopier compare`, publishes `PhotoOrganizer-<version>.apk` with the changelog. Dry runs (publish nothing): Run workflow (key `test` or `real`), or a pull request into `main` changing a build file. Secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. Details: `RELEASE.md`. |

Lint runs with **warnings treated as errors**. Library modules are linted through `:app` (`checkDependencies = true`).

## 7. Scripts

| File | Role |
|---|---|
| `scripts/verify.sh` | **The** verification command: detekt, lint, tests, screenshot comparison, release build. CI runs the same script. |
| `scripts/report-metrics.sh` | Prints the numbers to compare against from the last `verify.sh` outputs: tests per module (failing, skipped; for each failing test, the start of its stack, the project's own frames, the causes and the suppressed exceptions), Android Lint issues per category, release APK `classes*.dex` and start-up profile sizes. Reads files only; CI runs it after the gate, so the numbers are in every run's log. |
| `scripts/generate-palettes.mjs` | Writes the preset colour palettes (`PresetColors.kt`) from seed colours. Development tool only (Node and an npm package in a temporary folder); the build never runs it. |
| `scripts/store-icon.py` | Draws F-Droid's 512×512 store icon (`fastlane/…/images/icon.png`) from the launcher icon's shapes and colours, copied into the script (Pillow). Run it again after changing the launcher icon. |
| `scripts/readme-badges.py` | Draws the README's badges (`artwork/readme/*-light.svg`, `*-dark.svg`): "Get it on" GitHub, F-Droid and Obtainium, and the Android, release, APK and license chips. Text is Inter outlined with fontTools (`pip install fonttools`), colours are the app's fixed scheme. Run it after a version or `minSdk` change (`--apk-mb` for the APK size). |
| `scripts/setup-android-sdk.sh` | One-time setup on a machine without Android Studio: installs SDK command-line tools, the SDK platform and build-tools (accepting their licences), writes `local.properties`. |

## 8. Documentation and skills

| File | Role |
|---|---|
| `project.md` | The plan: scope, decisions, feature design, milestones. |
| `SUMMARY.md` | This file. |
| `CHANGES.md` | What changed in each working session, newest first. |
| `CLAUDE.md` | Standing instructions for Claude sessions: commands, rules, pitfalls. |
| `handoff.md` | Start here in a new session: current state, start-of-session prompt, where things are, build and F-Droid notes, device checklist, upcoming to-do. |
| `docs/plans/` | One implementation plan per milestone. `2026-12-23-batch-tools-plan.md`: batch rename, metadata removal, tags and dates: research, evaluation, UI flow, build order (proposal, not built). `2026-11-27-deduplicator-implementation.md`: the deduplicator's build order, tables, parameters and screen logic. `2026-11-26-deduplicator-plan.md`: how SD Maid SE and ImageToolbox find duplicates, comparison, methods both miss, our design, UI flow, steps for milestones 6–7, owner decisions; §12 the 2026-11-27 review (what changed and why). |
| `docs/resign-commits.md` | How to re-sign cloud-made commits with your GPG key. |
| `docs/performance.md` | Performance review: findings with evidence, what was checked and found fine, what needs a device, next steps, rules for future work. |
| `docs/ci.md` | What CI runs and when, which APK to install (benchmark, not debug), the optional shared test signing key, what is not set up yet. |
| `README.md` | The project's front page on GitHub: pitch, badges (`artwork/readme/`), screenshots (`phoneScreenshots/`, commented out until added), features, download, building, credits, license. |
| `RELEASE.md` | Releasing: to-do list before the first release, store files, signing key and secrets, publishing a version, F-Droid eligibility and recipe draft, fixes if F-Droid's build differs. |
| `fastlane/metadata/android/en-US/` | F-Droid listing: title, short description (≤ 80 characters), full description (≤ 4000, simple HTML), per-version changelog (`changelogs/<versionCode>.txt`, ≤ 500), `images/icon.png` (512×512, from `scripts/store-icon.py`); screenshots go in `images/phoneScreenshots/1.png`, `2.png`, … |
| `.claude/skills/setup-android-sdk/` | Skill: get a fresh cloud container building. |
| `.claude/skills/verify-build/` | Skill: run and interpret verification. |
| `.claude/skills/add-module/` | Skill: add a new `core` or `feature` module. |
| `.claude/skills/update-docs/` | Skill: keep `SUMMARY.md`, `CHANGES.md`, `CLAUDE.md` current. |
| `.claude/skills/performance/` | Skill: what to do when the app is reported slow, the performance checklist for any UI, list, image, start-up or storage change, and how to prove frame-exact behaviour without a device. |
| `.claude/skills/swipe-deck/` | Skill: the swipe deck's invariants (per-card visual state, finger position, no idle frame loops, both tray positions), the carry gesture's rules, and how to test a deck change. |

## 9. How to change things

After any change run `scripts/verify.sh`.

### 9.1 App id, version, app name

| Change | Where |
|---|---|
| Application id (provisional `org.rafee_m.photo`) | `gradle/libs.versions.toml` → `app-applicationId`. One line; nothing else needs to change. Decide the final value **before the first F-Droid release** — it cannot change afterwards. |
| Version | `gradle/libs.versions.toml` → `app-versionCode` (+1 every release) and `app-versionName`. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (≤ 500 characters; `release.yml` checks it). Redraw the README's badges: `python3 scripts/readme-badges.py`. Publishing: `RELEASE.md` §4. |
| Name under the launcher icon | `app/src/main/res/values/strings.xml` → `app_name`. |
| Title on the home screen | `feature/home/src/commonMain/composeResources/values/strings.xml` → `home_title`. |
| Store listing name | `fastlane/metadata/android/en-US/title.txt`. |

The Kotlin package (`org.rafee_m.photo`) and module namespaces are independent of the application id and do not need to follow it. Debug builds install as `<applicationId>.debug`.

### 9.2 Android versions supported

`gradle/libs.versions.toml`: `android-minSdk` (oldest Android that can install, now 26 = Android 8), `android-targetSdk`, `android-compileSdk`. Libraries can force a higher `compileSdk`; the build error states the required number. JVM tests emulate the version in `app/src/test/resources/robolectric.properties`.

### 9.3 Colours and theme

- **Palettes** (used on Android 8–11, or with wallpaper colours off): green is `core/designsystem/.../theme/FallbackColors.kt`; the others are generated into `PresetColors.kt` by `scripts/generate-palettes.mjs` (Google's Material colour utilities, Tonal Spot, the scheme Android builds from the wallpaper; run instructions at the top of the script). To change a palette, change its seed in the script and run it; to add one, add a seed there and an entry to `ThemePalette`. Then update screenshots ([9.10](#910-update-screenshots)).
- **Pure black (OLED)**: `ThemePalette.kt` → `withPureBlack` (which roles turn black, `PURE_BLACK_CONTAINER_DARKEN` for raised surfaces).
- **Theme settings** (light/dark/system, wallpaper colours, palette, pure black): stored in `AppSettings` (`:feature:settings`), applied in `MainActivity.kt`. Defaults: `AppSettings()`.
- **Launcher icon colours**: `app/src/main/res/values/colors.xml`.
- **Type**: `theme/PhotoTypography.kt` (three voices; screens only pick a `MaterialTheme.typography` role, never a weight or size of their own). A new emphasis goes there, sparingly: one heading per screen. Then update `PhotoTypographyTest` and the screenshots ([9.10](#910-update-screenshots)). Shapes use Material defaults plus `mirroredShape` (`SignatureShape.kt`).

### 9.4 Home screen cards

All in `feature/home/src/commonMain/kotlin/.../`:

| Change | Where |
|---|---|
| Card title / description | `composeResources/values/strings.xml` (`home_organizer_*`, `home_deduplicator_*`, `home_batch_*`) |
| Card icon | `HomeScreen.kt` → the `icon =` argument (any `Icons.Rounded.*`) |
| Card colours | `HomeScreen.kt` → `containerColor` / `contentColor` (use `MaterialTheme.colorScheme` roles so dynamic colour keeps working) |
| Corner shapes | `HomeScreen.kt` → `BigCorner`, `SmallCorner` (the shape itself: `:core:designsystem` `mirroredShape`, shared with session cards and settings groups) |
| Card height, padding, icon-badge size, text styles | `ToolCard.kt` |
| Add another card | Add strings, add a `ToolCard(...)` call and a callback parameter in `HomeScreen.kt`, add a tag in `HomeTestTags.kt`, pass the callback in `AppNavigation.kt`, add assertions in `HomeScreenTest.kt`, update screenshots |

### 9.5 Text and translations

- Shared modules: `src/commonMain/composeResources/values/strings.xml`, used as `stringResource(Res.string.name)`.
- `:app`: `app/src/main/res/values/strings.xml`, used as `stringResource(R.string.name)`.
- To add a language later: add `values-<code>/strings.xml` next to each `values/strings.xml`. The app is English-only for now.
- Tests assert on the English text; changing wording means updating the expected strings in `HomeScreenTest.kt` / `AppNavigationTest.kt`.

### 9.6 Add a screen

1. `app/.../navigation/Destination.kt`: add `@Serializable data object MyScreen : Destination` (use a `data class` if it needs arguments).
2. `app/.../navigation/AppNavigation.kt`: add `entry<Destination.MyScreen> { ... }` and call `backStack.open(Destination.MyScreen)` from wherever it is opened.
3. Add a case to `AppNavigationTest.kt`.

### 9.7 Add a feature screen to the app

1. Create the feature module ([9.8](#98-add-a-module)) with its screen composable and a `*Route` that creates its ViewModel (as `DedupRoutes.kt`).
2. Add `implementation(project(":feature:<name>"))` to `app/build.gradle.kts`.
3. Add its destination and entry ([9.6](#96-add-a-screen)); objects it needs are built lazily in `PhotoApp` and read only inside the entry.
4. Add a case through the real route to `AppNavigationTest.kt` (a screen test and a ViewModel test can both pass while the route connects nothing).

### 9.8 Add a module

See `.claude/skills/add-module/SKILL.md`. In short: create `<group>/<name>/build.gradle.kts` applying `photo.kmp.compose` (UI) or `photo.kmp.library` (no UI) with a unique `namespace`, add `include(":<group>:<name>")` to `settings.gradle.kts`, depend on it from `:app`.

### 9.9 Add or upgrade a dependency

1. Add the version and the library to `gradle/libs.versions.toml`.
2. Reference it as `libs.<name>` in the module's `build.gradle.kts` (shared modules: inside `kotlin { sourceSets { commonMain.dependencies { ... } } }`).
3. Only free-software dependencies (F-Droid): no Google Play Services, Firebase, analytics.
4. Upgrading Kotlin, the Android Gradle Plugin or Gradle: they must be compatible with each other — check the table linked in `CLAUDE.md` before changing any of the three.

### 9.10 Update screenshots

After an **intended** visual change:

```bash
./gradlew :app:recordRoborazziDebug
```

Look at the new images in `app/src/test/screenshots/` before committing them. If a screenshot test fails unexpectedly, the difference image is in `app/build/outputs/roborazzi/*_compare.png`.

### 9.11 Lint and style rules

- detekt / formatting: `config/detekt/detekt.yml`. Prefer fixing the code; add an exception only with a comment saying why.
- Android Lint: `config/lint/lint.xml`.
- One-off suppression: `@Suppress("RuleName")` on the declaration, with a reason.

### 9.12 App icon

Drawing: `app/src/main/res/drawable/ic_launcher_foreground.xml` (vector, 108×108 canvas, keep content inside the central 66×66). Colours: `values/colors.xml`. The same drawing is used for Android 13+ themed icons.

### 9.13 Permissions

Declared: all-files access and (Android ≤ 10) storage read/write, for the organizer. Requested from the new-session screen through `StorageAccess.kt`. A library can add permissions through manifest merging: check the merged manifest (`app/build/intermediates/merged_manifests/release/`) after adding one, remove what the app does not use (`tools:node="remove"`), and `PermissionsTest` fails on anything not allowed. Add a permission to `app/src/main/AndroidManifest.xml` only in the same change as the feature that uses it, and explain it in `fastlane/.../full_description.txt`.

### 9.14 Screen transition

`app/.../navigation/AppNavigation.kt` → `ScreenTransition` (a 220 ms cross-fade, `SCREEN_TRANSITION_MILLIS`). It is passed to `NavDisplay` three times: `transitionSpec` (forward), `popTransitionSpec` (toolbar arrow / back button) and `predictivePopTransitionSpec` (back gesture). Keep the three identical unless a different feel per path is wanted; leaving one out brings back the library default for that path (700 ms fade, or shrink-to-70 % for the gesture). If the duration grows past ~350 ms, raise `TRANSITION_BUDGET_FRAMES` in `AppNavigationTest.kt`.

### 9.15 Database schema

1. Change the entity in `core/data/src/commonMain/.../Entities.kt` (and the DAO / `SessionStore` mapping).
2. Raise `version` in `PhotoDatabase.kt` and add the migration: for added columns/tables usually `autoMigrations = [AutoMigration(from = N, to = N + 1)]` in `@Database`; otherwise a `Migration` object.
3. Build: Room writes `core/data/schemas/.../<N+1>.json`. Commit it next to the old ones.
4. Add a test that opens a version-N database and checks the data after migrating.

Until the first public release a version-1 schema change could also just edit version 1, but anyone with a debug build installed must then clear the app's data.

### 9.16 Swiper settings

All options live in `feature/organizer/.../SwiperConfig.kt` with their defaults and are stored by `SwiperSettingsStore` (`SwiperSettings.kt`, ranges in `SwiperLimits`); navigation passes the stored `SwiperConfig` to `NewSessionRoute` and `SwipeRoute`. The page opens from Settings, from the session list's ⚙ and from the swipe screen's ⚙ (over the open session, which stays on the back stack). Every option a swipe screen uses applies at once, also on return from the page: `preloadCount` (the view model always looks `SwipeViewModel.LOOKAHEAD` cards ahead, the route preloads as many as the setting asks) and the starting `trayStyle` (`rememberTrayStyle`: the handle's choice is kept only while the setting it was made under is unchanged). `universalPlacement` and `defaultSort` are read when the new-session picker opens. Universal-folder changes never touch an open session's tray (its own `session_folder` rows; test `SwipeViewModelTest.changingTheUniversalFoldersLeavesAnOpenSessionsTrayAlone`); a tray folder's star shows whether it is universal now. To add an option: a field with its default here, a key and read/write line in `SwiperSettings.kt` (and a limit if it is a number), the changed value in `SwiperSettingsTest.everythingChanged`, and a row below. Two values are not settings and belong to the session layer (`PhotoApp`):

| Setting | Default | Where it applies |
|---|---|---|
| `swapDirections` | off | Right = keep, left = delete; swapped for left-handed use (`swipeOutcome`, hint icons) |
| `showOpenWithButton` | on | Open-in-another-app button at the card's top left (`CardActions`) |
| `showFullScreenButton` | on | Full-screen button at the card's top right (`FullScreenViewer`; a video: the player's full screen, and the button is hidden while the video's own bar shows) |
| `showFileName`, `showDate`, `showSize` | on | Each detail at the bottom of the card (name, then size · date); none = no details strip. Before 2026-11-24 one switch `swiper_show_details`: a stored `false` is read as all three off and replaced on the next write |
| `haptics` | on | One tick per accepted swipe (later also folder drops) |
| `swipeThreshold` | 0.3 (15–50 %) | Fraction of the card's width (sideways) or height (up/down) a drag must pass; the drag hints are full exactly there |
| `sameDistanceUpDown` | off | Up and down measured against the card's width too (the same finger distance in every direction); off: the height, longer on a tall card |
| `flingVelocityDp` | 400 dp/s (200–1600) | A quicker flick in the direction moved counts even when short. 1200 (600–2400) before 2026-11-26; a stored value outside the new range reads as the nearest limit |
| `preloadCount` | 3 | Cards decoded ahead beyond the one underneath (memory vs smoothness) |
| `trayVisible` | on | Show the folder tray |
| `trayPosition` | top | Tray above the photo (under the strip) or below it (above the buttons); photos are carried and fly towards it |
| `carryThreshold` | 0.45 | Fraction of the card's height dragged towards the tray that turns the card into the small preview carried beside the finger (leaving the card area towards the tray, or reaching the tray, does it at once) |
| `trayStyle` | chips | Chip row or grid when a session opens (the handle switches it for that screen) |
| `gridRows` | 2 | Grid rows (1–3) |
| `pageFlipDelayMillis` | 600 ms | Hold at a grid edge before the page flips |
| `stripVisible` | on | Show the preview strip (its handle collapses it for the screen) |
| `stripThumbnailDp` | 52 | Size of each strip thumbnail |
| `universalPlacement` | end | Universal folders after (end) or before (start) the folders chosen for a new session (`NewSessionRoute`) |
| `stripNumbers` | on | Each strip thumbnail's place in the session (1, 2, ...) in a small corner label |
| `pickerThumbnails` | off | Thumbnails of photos and videos in the new-session picker (`NewSessionRoute` → `NewSessionScreen.showThumbnails`); read when the picker opens. Costs a small read per row shown (system or EXIF thumbnail; a decode for files with neither), never a write |
| `defaultSort` | Newest first | The order a new session starts with (`NewSessionViewModel`); the swipe screen changes it later. The picker's ⇅ orders only its list |
| Undo depth (not a setting) | 50 | `SessionEngine.DEFAULT_UNDO_LIMIT` (pass `undoLimit`); memory only, no user benefit in changing it |
| Save delay (not a setting) | 1.5 s | `LiveSessions(saveDelayMillis = …)` in `PhotoApp`; longer would risk losing decisions |

### 9.17 Organizer: where to change what

| Change | Where |
|---|---|
| What a swipe direction does, how far/fast a swipe must be | `SwiperConfig` (`swipeThreshold`, `sameDistanceUpDown`, `flingVelocityDp`, `swapDirections`); the rule itself in `swipe/SwipeOutcome.kt`; the deck passes them in `SwipeDeck.kt` (`outcomeOf`, hints through `DeckState`), the finished screen's undo swipe in `Finished.kt` |
| Card look, fly-off speed, rotation | `swipe/SwipeDeck.kt` (constants at the top) |
| Carried preview: size, opacity, gap to the finger, blend time | `swipe/SwipeDeck.kt` (`CARRIED_SCALE`, `CARRIED_ALPHA`, `CarryGap`, `CARRY_MILLIS`); when it starts: `SwiperConfig.carryThreshold` and `swipe/Carry.kt` |
| Tray above or below the photo | `SwiperConfig.trayPosition` |
| Top bar, action buttons, finished screen | `swipe/SwipeScreen.kt` |
| Video player: formats, buffers, audio focus | `androidMain/.../swipe/ExoVideoEngine.kt`; rules (when it stops, pauses, frees) `swipe/VideoState.kt`; controls `swipe/VideoControls.kt` |
| Sort options offered | `SortChoice.kt` + `strings.xml`; the sorting itself in `:core:session` `SortOrder.kt` |
| Which files count as photos/videos | `:core:data` `MediaFiles.kt` |
| Folder tray layout, edge scrolling, tile look | `folders/FolderTray.kt`; colours `:core:designsystem` `FolderColors.kt` |
| Card's long-press folder list: rows shown, row look, when it opens or closes | `swipe/FolderMenuUi.kt` (`VISIBLE_ROWS`, `RowHeight`); closing on drag / fly-off / new card in `SwipeDeck.kt` (`DeckState.showMenu(null)`); what choosing does in `OrganizerRoutes.kt` `SwipeRoute` (`moveTo`, shared with the tray's tap) |
| Review grouping and order of sections | `review/ReviewViewModel.kt` (`group`) |
| What Apply does to files (rename, copy-verify, name clashes) | `:core:data` `AndroidFileOperations.kt` |
| How new names are built, numbered and kept apart (batch rename) | `:core:batch`: a word → `PatternParser.kt` + `NewName.kt`; clashes → `NameGiver.kt`; pairs → `PhotoGroups.kt` |
| How a batch rename is carried out, resumed, undone | `:core:data` `BatchRenamer.kt`; order and way back `:core:batch` `RenameStep.kt`, `WayBack.kt`; what follows a renamed file `FollowRenames.kt` |
| When a file counts as changed since it was listed | `:core:dedup` `FileState.matches` (both tools) |
| How often decisions are saved | `LiveSessions.DEFAULT_SAVE_DELAY_MILLIS` (1.5 s) |
| Undo depth | `SessionEngine.DEFAULT_UNDO_LIMIT` (50) |
| Image memory budget | `PhotoApp.IMAGE_MEMORY_SHARE` (20 % of app memory) |
| Any text | `feature/organizer/src/commonMain/composeResources/values/strings.xml` |

### 9.18 Rename tool: where to change what

| Change | Where |
|---|---|
| Add a word such as `{lens}` | `FileField` and `valueOf` (`:core:batch`), read it in `AndroidRenameLibrary.withCameraData` when it is in the photo, then `WordLabels` and `HelpDialog` (`:feature:batch`) |
| Add a starting point | `StartPoint` (`RenameForm.kt`) and its label |
| Date and time formats offered | `DateFormats`, `TimeFormats` (`WordOptions.kt`); what can be typed: `TimeFormat` (`:core:batch`) |
| Add an option | `RenameRule` (its effect), `RenameForm`, `RenameSettingsStore` (stored), `RenameOptions` (shown, and named in `chosenOptions` when not as usual), `RenameFormTest.everything` |
| Add an order | `OrderBy`, `RenameBatch.inOrder` (`:core:batch`), `RenameOrder.label` |
| What the preview points out | `RenameNote` (`:core:batch`) and its label |
| Texts | `feature/batch/src/commonMain/composeResources/values/strings.xml` |

### 9.19 Remove metadata: where to change what

| Change | Where |
|---|---|
| What an EXIF, XMP or IPTC value counts as | `ExifTags.kt`, `XmpNames.kt`, `IptcSegment.kt` (`:core:batch`, `metadata/`): one table each. Unknown EXIF tags always go |
| Another file type | A `PhotoFormat` (`look`, `clean`), added to `MetadataCleaner.formatOf`; samples in `OtherFormatsCleanTest`, also for the random damage |
| What the check after writing demands | `Cleaning.isClean`, `looksTheSame` (`AndroidMetadataFiles.kt`) |
| Another kind of metadata to choose | `MetadataKind`, its label, explanation and icon (`CleanLabels.kt`, `CleanOptions.kt`) |
| First folder for copies, first new name, what is added beside an original | `PhotoApp.CLEANED_FOLDER`, `FirstCopyNames`, `COPY_SUFFIX` (`CleanForm.kt`) |
| Judge the cleaner by ExifTool | `CHANGES.md` 2026-12-31 §3 says how |

### 9.20 Tags: where to change what

| Change | Where |
|---|---|
| Another program's list of tags to keep in step | `PathList` (`XmpTags.kt`, `:core:batch` `metadata/`): namespace, name, what separates the steps of a path |
| Another file type | A `TaggedPhoto` (`TaggedFormats.kt`), added to `TagEditor.open`; samples in `TagEditorTest`, also for the random damage and the random edits |
| How typed text becomes tags | `tagsIn` (`Tags.kt`) |
| What the check after writing demands | `Tagging.isTagged` (`AndroidMetadataFiles.kt`) |
| Judge the editor by ExifTool | `CHANGES.md` 2027-01-02 says how |
| What a tap on a tag does, in which order | `TagChip.next`, `TagForm.tapped` (`feature/batch` `tags/TagForm.kt`); its look and words: `Chip` (`TagChips.kt`) |
| How many tags show at first, how many used before are offered and kept | `TAGS_AT_FIRST` (`TagChips.kt`), `MAX_SUGGESTIONS` (`TagState.kt`), `MAX_RECENT_TAGS` (`TagSettingsStore.kt`) |

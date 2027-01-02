# Photo Organizer — Project Plan

> Status: **approved; milestones 0–4 built (organizer usable end to end; recycle bin postponed); milestone 5 settings built (the quick-settings sheet replaced by ⚙ buttons); full-screen zoom and video playback built; performance review done (`docs/performance.md`); deduplicator built; batch rename built, reviewed twice, device check open** · Last updated 2026-12-29 · See `CHANGES.md` for progress.
>
> Legend: **[Decided]** = chosen by the project owner · **[Proposed]** = my recommendation, open to change · **[Verify]** = must be confirmed by a spike or doc check before we rely on it.

## 1. What we are building

An Android app that makes it fast to clear out and organize a photo library.

| Tool | What it does |
|---|---|
| **Photo Organizer** (swiper) | Go through photos/videos one at a time. Swipe right = keep, left = delete, up = skip, down = undo. Drag onto a **target folder** = keep and move there. Nothing changes on disk until the Review screen is confirmed. |
| **Deduplicator** | Finds exact duplicates and visually similar photos, proposes which copy to keep, and lets the user remove the rest. |
| **Settings** | One settings screen with a sub-page per tool. |

**Why:** existing tools (SD Maid SE's Swiper) only do keep/delete, spend a lot of screen on chrome, and cannot sort photos into folders while swiping.

### Goals
- One-handed, fast triage with as much screen as possible given to the photo.
- Sorting into folders during the same pass as deleting.
- Low battery use, smooth scrolling, no crashes or data loss.
- Modern Material You look. Published on F-Droid.

### Non-goals (v1)
- Cloud sync, accounts, network access of any kind.
- Photo editing, a full gallery/browser.
- iOS and desktop builds (code is structured so they can be added).
- Google Play release.

### Anti-goals (would make the app a failure even if it "works")
- A file is deleted or moved without the user having confirmed it.
- A long session's decisions are lost on app kill or reboot.
- Background work that drains battery when the user is not using the app.

## 2. Decisions so far

| Topic | Decision |
|---|---|
| Platforms | **[Decided]** Android only for now; shared code kept platform-neutral for later targets. |
| Distribution | **[Decided]** F-Droid + GitHub Releases. No Play Store. |
| Media types | **[Decided]** Photos and videos, with a filter. |
| Apply timing | **[Decided]** All deletes and moves are staged and applied at Review. |
| Language / framework | **[Decided]** Kotlin Multiplatform, Material You. |
| Typography | **[Decided 2026-11-26, built]** The phone's own font at Material 3's sizes, three voices: headings semibold and slightly tracked in (one per screen), names semibold, numbers in small labels tabular; body text Material's default. No bundled typeface (`PhotoTypography.kt`). |
| Licence | GPL-3.0 (already in the repo; same as SD Maid SE, so reading and adapting their approach is licence-compatible). |
| App id | **[Decided]** Not final. `org.rafee_m.photo` until the owner picks one — must be settled before F-Droid submission. |
| Language | **[Decided]** English only for now. |
| Storage access | **[Decided]** "All files access" (`MANAGE_EXTERNAL_STORAGE`) on Android 11+, storage permission on 8–10; possible because we are not on Play. List media via MediaStore (indexed, cheap), browse and act on files directly. |
| Min Android version | **[Decided]** minSdk 26 (Android 8); legacy storage permission on 8–10. |
| Deletes | **[Decided 2026-11-15]** Permanent for now (confirmed in a dialog that says so). Recycle bin postponed — "might consider later"; the earlier plan (30-day bin, setting to disable) stands if it returns. |
| Stats | **[Decided]** Dropping a photo on a folder counts as "kept". |

## 3. Analysis of SD Maid SE (reference implementation)

Read from a checkout of `d4rken-org/sdmaid-se` on 2026-11-14 (`app-tool-swiper`, `app-tool-deduplicator`).

### 3.1 Swiper — how it works
- **Sessions** stored in Room: a session row (source paths, current index, sort order, file-type filter, state `CREATED → READY → COMPLETED`) and one row per item with a decision (`UNDECIDED, KEEP, DELETE, DELETED, DELETE_FAILED`).
- **Scan**: walks the chosen paths, filters by extension, sorts in memory, inserts all items. Four sort options (oldest, newest, name A–Z, largest).
- **Swiping**: a hand-written Compose gesture on the top card (drag offset, velocity, threshold = fraction of card width, rotation while dragging). The next card is rendered underneath under a stable key so its image is already loaded when it becomes the top card. A separate "leaving card" overlay animates the fly-off.
- **State**: the view model keeps an in-memory overlay of pending decisions and writes them to the database through a serial queue, rolling back on failure. Undo history is capped at 50.
- **Skip** leaves the item undecided and moves on.
- **Review ("status") screen** lists items per decision; deletion runs item by item, marks each `DELETED`/`DELETE_FAILED`, and notifies the media scanner.
- Free version: 50 items per session, 2 sessions.

### 3.2 Swiper — what we keep and what we change
| Keep | Change / add |
|---|---|
| Staged decisions in a database, applied at review | New decision type **Move to folder** |
| Stable-key card deck with preloaded next card | Target-folder tray with drag-and-drop and haptics |
| Optimistic UI + serial persistence queue | Compact icon-only action row; collapsible preview strip and tray |
| Per-item failure state and retry | More sort options incl. random; global quick settings |
| | Recycle bin; no item or session limits |

### 3.3 Deduplicator — how it works
**[Updated 2026-11-26]** Full analysis of SD Maid SE and ImageToolbox, the comparison and the implementation plan: [`docs/plans/2026-11-26-deduplicator-plan.md`](docs/plans/2026-11-26-deduplicator-plan.md).
Three detectors ("sleuths"), then an "arbiter" that ranks which copy to keep.
1. **Checksum**: group files by size, then SHA-256 the **whole** of every file in a size group.
2. **Perceptual hash** (off by default): decode each image to ~256 px, fix EXIF rotation, 64×64 DCT → 121-bit hash, drop near-uniform images, then greedy grouping at ≥ 95 % similarity by comparing every remaining image against a pivot.
3. **Media** (off by default): video frame hashes + audio fingerprint.
4. **Arbiter**: ordered criteria — duplicate type, media-provider presence, location, nesting depth, modified date, size, preferred path.

### 3.4 Deduplicator — is it the most efficient? No.
It is correct and well tested, but leaves performance on the table. Observations from the code:

| SD Maid SE | Cost | Our approach |
|---|---|---|
| No stored hashes between scans (none found in the module) | Every scan re-reads everything | **Hash cache** in the database keyed by path + size + modified time; rescans only touch new/changed files |
| Full-file hash for every same-size file | Reads whole videos that differ in the first kilobytes | **Three stages**: size → hash of small samples (start, middle, end) → full hash only for files still tied |
| Decodes a ~256 px bitmap per image | Decoding dominates time and battery | **[Checked 2026-11-27]** Not from thumbnails: Android makes its thumbnails from the EXIF thumbnail when one exists (AOSP `ThumbnailUtils`), so copies of one photo would be hashed from different pictures. Our own decode at 1/8 scale (JPEG), **once per photo** thanks to the cache (plan §12 R1) |
| Pairwise greedy grouping, 121-bit hashes | Quadratic; result depends on traversal order | **64-bit hash in a `Long`**, XOR + bit count per comparison; best-first (order-independent) clustering; all pairs within the largest offered radius found **once** and kept, so a sensitivity change only filters them (2026-11-27: multi-index hashing gains 8× at radius 8 but nothing at 16; a BK-tree saves only half; plan §4.3, §12 R2) |
| Similar-image detection only finds near-identical | Misses nothing by design, but offers no "burst" grouping | Optional **burst mode**: only compare photos taken within a short time window — cheaper and matches how duplicates really arise. Also **edited copies** (same capture time, any folder) and, as an option, **rotated and mirrored** copies (plan §12 R5, R10) |

Honest caveats: SHA-256 is hardware-accelerated on modern phones, so switching hash function is unlikely to matter — storage reads are the bottleneck. We keep SHA-256 unless a benchmark says otherwise **[Verify]**. Similar-video detection is deferred (exact video duplicates are covered by stage 1).

## 4. Feature design

### 4.1 Home screen
Minimal: app title, settings icon, and two large distinct cards.
- **Photo Organizer card** — shows resumable session ("Session #1 · 1568 left") or "Start".
- **Deduplicator card** — shows last result ("42 duplicates · 310 MB") or "Scan".
- Cards differ in shape/colour role (primary vs tertiary container) and illustration so they are recognisable at a glance.

### 4.2 Swipe screen layout

```
┌──────────────────────────────────────────┐
│ ✕  Session #1     1% ·?1568 ♥25 🗑3  ⚙ ▤ │  top bar: stats inline, quick settings, review
│━━━━─────────────────────────────────────│  1-line progress
│ ▾ [■ Cats] [■ Trips] [■ Docs] [■ Family] [+]│  target-folder tray  (collapsible / can be disabled)
│ ▾ #47  #48 [#49] #50  #51  #52           │  preview strip       (collapsible)
│ ┌──────────────────────────────────────┐ │
│ │                                      │ │
│ │              PHOTO CARD              │ │  takes all remaining height
│ │                                      │ │
│ │ name.jpg · 2.03 MB · Feb 20, 2025    │ │
│ └──────────────────────────────────────┘ │
│      🗑        ↶        ⏭        ♥      │  icon-only, 48 dp touch targets, no labels
└──────────────────────────────────────────┘
```

Changes from the SD Maid screen in the screenshot: the stats pill merges into the top bar, the four large labelled buttons become one slim icon row, and both the strip and the tray collapse to a thin handle. With everything collapsed the photo gets almost the whole screen.

### 4.3 Gestures
| Gesture | Action |
|---|---|
| Swipe right / left | Keep / Delete (swappable for left-handed use) |
| Swipe up / down | Skip / Undo |
| How far / how fast **[Built; changed 2026-11-26]** | A swipe counts past the swipe distance (default 30 %, 15–50 %) of the card's width sideways and of its height up and down (or of its width too: "Same distance up and down", off by default), or as a flick faster than the flick speed (default 400 dp/s, 200–1600; owner: an easy flick like SD Maid's) in the direction moved. The drag hints are full exactly at the swipe distance. Changes apply to an open session. |
| Drag onto a folder tile | Keep + move to that folder |
| Tap a folder tile | Same, without dragging (faster one-handed) |
| Long-press the photo **[Built 2026-12-11]** | A list of the session's folders opens beside the finger (six rows and half of the seventh, which shows that the rest scrolls; names only, the parent folder under two of the same name; a check on a reopened photo's folder); tapping one = the same move as tapping its tile, without dragging; a tap elsewhere or Back only closes it; a drag after the long press closes it and swipes as usual. Works with the tray hidden. A session without folders offers "Add folders". Always on (no setting) |
| Tap photo | Full-screen, pinch to zoom; videos play **[Built 2026-11-25: play button on the card plays in place (tap = pause, seek bar, mute, full screen on the same player); a drag pauses it and shows the still frame]** |
| Card buttons **[Built 2026-11-24]** | Top left: open in another app ("Open with", the file's MediaStore entry); top right: full screen. Each can be hidden (Settings → Image card) |

**Drag-to-folder and swipe-up share a direction.** **[Built 2026-11-16]** Once the card is dragged 45 % of its height towards the tray (setting `carryThreshold`), the finger leaves the card area on the tray's side, or the finger is over the tray, the card becomes a small preview (0.3 of the card, 75 % opaque) beside the finger on the side away from the tray, with a gap, so the folder under the finger stays visible. Releasing **over a tile** assigns the folder (the preview fades into it); over the tray elsewhere does nothing; **anywhere else** the normal swipe rule applies (past the threshold upward = skip). A tile under the finger scales up, takes its accent colour, and gives one short haptic tick on entry (and a confirm tick on drop). No continuous vibration — it costs battery and feels noisy.

**Drag hints [Built 2026-11-21]**: each hint icon sits on the side of the card its drag uncovers (right swipe: left edge; left: right edge; down: top; up: bottom, above the details) and fades in and grows with the drag. Keep and delete sit at 70 % of the card's height from its bottom (owner, 2026-11-24).

**Preview strip [Built 2026-11-21]**: thumbnails (52 dp, setting `stripThumbnailDp`) numbered with their place in the session (setting `stripNumbers`); a window of 25 around the current photo that keeps its size at the session's ends. Tapping any thumbnail but the current one shows it on the card. A decided one is *reopened*: its heart or trash shows faded at rest on its side (a pending move: the move icon in the middle) and a drag that way continues that hint's animation; right/left/folder change its decision, up makes it undecided again, down is still undo; afterwards the deck returns to the photo the user was on. A photo made undecided again goes to its place in the current order (random order: stays where it is).

**After the last photo [Built 2026-11-24]**: the finished screen (Review and apply) keeps the preview strip (reopen any photo), the undo button and the undo swipe (down); the other actions are greyed.

**Tray position [Built 2026-11-16]**: above the photo (default) or below it, above the buttons (setting `trayPosition`). Every carry rule mirrors: with the tray at the bottom the photo is carried down and its preview sits above-left of the finger.

### 4.4 Target folders — display options
| Option | Looks like | Good for | Limit |
|---|---|---|---|
| **A. Chip row** | one scrolling line of coloured chips | ≤ 6 folders, max photo space | scrolling while dragging is awkward |
| **B. Grid tray** | 1–3 rows × 4–5 tiles, pages sideways | 6–15 folders | takes height |
| **C. Drop overlay** | tray stays one line; on drag start a full grid of all folders fades in over the top half | many folders (30+) | folders hidden until you drag |
| **D. "More…" sheet** | last tile opens a searchable list | unlimited | two taps |

**[Decided]** Default = **A (chip row)**; **B (grid)** is a setting; C + D are always available as the overflow path. No hard cap on folder count; a user-set number are *pinned* in the tray, the rest reachable by overlay/search. Ordering: the order folders were added (built); most-recently-used as a later setting (it moves tiles under the finger mid-swipe).

**Folders per session [Decided 2026-11-21; folder step changed 2026-11-23 and 2026-11-30]**: each session has its own folder row; a folder (name, colour) is shared, so it can be reused. Target folders are chosen with a full-screen picker like the photo picker (several at once, in any folders; "New folder here"). **The folder step** offers only two collapsible lists, never the folders of earlier sessions: **Universal folders** (set in Settings → Universal folders: which, their order; unticked at first; unstar / remove / reorder here are stored only with the Save button in the top bar) and **Selected** (folders picked for this session: tick, remove, star to make universal, drag, sort by order picked or name; an unstarred folder joins in its sorted place, at the top once the list was reordered by hand). Each list's bar has **Select all**, which reads **Unselect all** once every folder of that list is ticked (owner, 2026-11-30). One button: Skip (nothing ticked: a session without folders — since 2026-11-30 it no longer includes the universal folders, which the owner found misleading) or Start (exactly the ticked folders; universal ones at the start or end per `universalPlacement`). Folders picked here reach the folder library only when the session starts. Later changes in Settings affect new sessions only. In the session universal folders behave like any folder but show a star instead of the colour dot. Sessions from before 2026-11-21 keep every folder they had.

**Scrolling the chip row.**
- Not carrying a photo: swipe the row sideways with a finger, as usual.
- Carrying a photo: holding it near the row's left or right edge scrolls the row in that direction (faster the closer to the edge); moving back to the middle stops it. Faded edges show there is more.
- While the finger is inside the tray band, sideways movement never counts as keep/delete — only the card area does. This keeps "scroll to find the folder" and "swipe to decide" from being confused.

**Grid design (option B).**
- 4 columns; 1, 2 or 3 rows (setting). Tiles at least 72 dp wide × 56 dp high so they are easy drop targets; colour block + folder name (one line, ellipsis) + small count.
- More folders than fit → horizontal **pages** with page dots; carrying a photo to the left/right edge flips the page after a short hold (same rule as the chip row).
- The tray's height is fixed per row count, so the photo card never jumps when the page changes.
- The grid collapses to the same thin handle as the chip row; the last tile is always `+` / "More…".

Other folder behaviour:
- **Auto colour**: each folder gets a hue from a fixed set, harmonised with the Material You palette; user can override.
- **Create folder** inline from the `+` tile; pick an existing one with the system folder picker.
- Folder list is global (shared by all sessions); a session can hide the tray.
- Name clash on move: keep both, rename as `name (1).jpg`; identical content is skipped.

### 4.5 Ordering and filtering
- Sort by **name, date taken, date modified, size** — each ascending or descending — plus **random** (seed stored in the session so order survives a restart).
- **[Built 2026-12-24]** Date taken: from Android's index; where it has none, from the photo itself (EXIF); else the date changed.
- Filter: photos / videos / both; by source folder.
- **[Decided 2026-11-24, built]** Picker thumbnails (Settings → Swipe & Organize → New sessions, off by default): photos and videos show a small preview, read from the system's thumbnails or the EXIF thumbnail (decoded from the file only when neither exists), kept in the memory cache only; the app writes no thumbnail to disk (owner's choice of option C over a disk cache, which would duplicate the system's cache and keep previews of deleted photos).
- **[Decided 2026-11-24]** A new session starts in the order set in Settings (Starting order) and is re-sorted on the swipe screen. The picker's ⇅ menu orders only its own list (name, date changed, size; folders first), reset to name A–Z each time it opens: one order control per screen, each for what that screen shows.
- Changing the sort mid-session re-orders only the undecided items.

### 4.6 Quick settings (global)
**[Decided 2026-11-24, built]** No separate sheet: a ⚙ in the session list's top bar and in the swipe screen's top bar opens Settings → Swipe & Organize (one page to maintain). Opened from a session, the session stays open underneath and follows every change on return (including photos loaded ahead and the tray's starting layout). Values are stored once and apply to every session. Universal-folder changes affect new sessions only. (Was: a bottom sheet with a subset of the options.)

### 4.7 Review screen
- Sections: **Delete**, **Move** (grouped per target folder), **Keep**, **Undecided**, each with count and total size.
- Thumbnail grid; tap an item to change its decision.
- One primary **Apply** button showing the effect ("Delete 3 · Move 25 · frees 14 MB"); secondary actions in an overflow menu instead of a row of large buttons.
- Apply runs as one batch with progress; failures stay listed with a retry.
- **Batch selection [Built 2026-11-24]**: long-press a photo to start selecting, tap to add or remove, a box per group selects all of it (also closed); photos from several groups at once get Keep, Delete, Move (folder menu) or Decide later from the top bar; Back ends selecting.
- **Sorting per group [Built 2026-11-24]**: each group's header has its own order (session order, date taken, name, size, date changed; not random), kept while the review is open.
- **Restart [Built 2026-11-24]** (top bar, asks first): every decision cleared, all photos in the session's order (a random order as it started), swiping again from the first photo; nothing on the device changes.

### 4.8 Deduplicator
- Choose scope → scan with progress, cancellable and resumable.
- Results as groups; the suggested keeper is marked. Keeper rules, in user-orderable priority: highest resolution, largest file, oldest, preferred folder.
- Never selects every copy in a group for deletion.
- Deletes go through the same apply pipeline as the swiper (recycle bin postponed: owner decision needed, plan §9).
- **[Planned 2026-11-26, reviewed 2026-11-27]** Design, UI flow and steps: [`docs/plans/2026-11-26-deduplicator-plan.md`](docs/plans/2026-11-26-deduplicator-plan.md) §6–§8, review §12. Exact copies start marked for deletion; similar and burst photos only suggested; every file re-checked just before it is deleted.
- Detection levels: **Exact** (default) → **Similar photos** (opt-in) → **Burst mode** (opt-in).
- **[Built 2026-11-27/28]** As [`docs/plans/2026-11-27-deduplicator-implementation.md`](docs/plans/2026-11-27-deduplicator-implementation.md), which follows the owner's decisions of 2026-11-27 where they differ from the lines above: kinds Exact copies · Similar photos (incl. edited copies) · **Same scene** (bursts and retakes, one kind), similar and same scene on by default and only suggested; keeper by a first rule the user picks (default: most pixels), then a fixed order, a copy in the camera folder winning only at equal pixels (option; owner, 2026-12-23: before, the folder came first) (no full reorder, no preferred-folder list yet); deleting has its own flow (permanent, 5-second Undo, every file checked just before) rather than the swiper's apply; scans only while the screen is open; several sessions. Thresholds provisional until the owner's photo test.

- **[Decided 2026-11-30, owner]** **Predefined search locations**: a list of folders kept in Settings → Find Duplicates → Where to look (add with the folder picker, remove, reorder), offered in every new scan. A new scan is: picker ("Choose what to check"; ticking is optional) → **Next** → the step *Predefined search locations* (the stored folders, unticked; Select all / Unselect all; remove or add folders and **Save** to keep the change for every scan, like the organizer's universal folders, without stars or reordering) → **Find duplicates** checks what was picked plus the ticked folders, or **Skip** (nothing ticked) only what was picked. The step shows even with nothing saved, so folders can be added there. **[Decided 2026-12-26, owner]** A folder that is gone says so in the step and in Settings (not found, or its storage not connected), cannot be ticked, and stays until the user removes it. Results: **Mark all suggestions** turns into **Unmark all suggestions** once every suggestion shown is marked.

### 4.9 Settings
**[Built 2026-11-22]** Main settings: Appearance (theme system/light/dark; colours = wallpaper (Android 12+) or one of five palettes, pre-generated with Google's Material colour utilities; pure black for OLED), Tools (one entry per tool's page), About. Swipe & Organize page: every swipe-screen and new-session option in six headed groups, reset; Universal folders page (only the universal folders: remove, drag to reorder, add with the folder picker). Stored in one DataStore file; only values that differ from their default are kept. Not built from the tree below: language (English only), target-folder management beyond universal folders (rename, colours, pinned count), deduplicator and storage options (features not built), the quick-settings sheet (§4.6, replaced by the ⚙ buttons 2026-11-24).

```
Settings
├─ General         theme (system/light/dark), dynamic colour, language
├─ Photo Organizer gestures, tray, strip, sort default, haptics
├─ Target folders  manage, colours, pinned count, order
├─ Deduplicator    detection level, similarity threshold, keeper rules, min size
├─ Storage         recycle-bin retention, excluded folders, permissions
└─ About           version, licences, source, privacy
```

### 4.10 Things not in the brief that I recommend
| Suggestion | Why |
|---|---|
| Recycle bin with retention | The only safety net once Apply is pressed |
| Session presets: by folder, **by month**, "largest first" | A 1,596-photo pile is easier in monthly chunks |
| Excluded folders | Never offer WhatsApp stickers, screenshots, etc. |
| Treat RAW+JPEG and motion-photo pairs as one item | Otherwise half a pair gets orphaned |
| Button and TalkBack equivalents for every gesture | Accessibility; also needed for UI tests |
| First-run gesture tutorial | Four directions plus drag is a lot to discover |
| No `INTERNET` permission | Verifiable privacy; F-Droid users value it |
| Predictive back, edge-to-edge, foldable/tablet layout | Expected of a modern app |
| Settings and folder-list export/import | Survives reinstall |
| Local crash log the user can share manually | Stability feedback without telemetry |
| SD-card handling | Moves across volumes need copy-verify-delete, not rename |

## 5. Technical design

### 5.1 Approaches considered
| Approach | Trade-off | Verdict |
|---|---|---|
| **A. KMP with shared logic *and* shared Compose UI; Android-specific parts behind small interfaces** | One codebase; a few Android-only pieces (storage, haptics, dynamic colour) need platform implementations | **Chosen** |
| B. KMP for logic only, native Jetpack Compose UI in the Android app | Slightly simpler today; UI must be rewritten for any future platform | Rejected — throws away the main KMP benefit |
| C. Plain Android app, no KMP | Simplest tooling | Rejected — owner chose KMP |

### 5.2 Stack **[Proposed — exact versions pinned at scaffold time from official release notes]**
| Concern | Choice | Note |
|---|---|---|
| UI | Compose Multiplatform + Material 3 | Material 3 *Expressive* components are still experimental in Compose Multiplatform per the 1.10 notes; use only where stable |
| Dynamic colour | Android `dynamicColorScheme` (12+), generated scheme elsewhere | platform-specific |
| Navigation | Navigation 3 | In use (Android artifact 1.2.1, hosted in `:app`). Multiplatform variant only needed if another platform is added. |
| State | `ViewModel` + `StateFlow`, one immutable UI-state per screen, events as functions | |
| Database | **[Decided]** Room 3 (`androidx.room3`, KMP) with Android's built-in SQLite | sessions and decisions now; folders, hash cache later. In `:core:data`. Compatibility checked 2026-11-15, see `CHANGES.md` |
| Preferences | DataStore | global settings — not added yet; arrives with the settings screen (all options already in `SwiperConfig`) |
| DI | **[Built]** none: `PhotoApp` creates the few shared objects lazily and passes them in (`OrganizerDependencies`) | revisit if wiring grows |
| Images | **[Built]** Coil 3.6: decode at display size, memory cache ≤ 20 %, no disk cache; previews from the system's thumbnails (`MediaThumbnail`: Android 10+ cache, 8–9 stored ones read only), else the EXIF thumbnail inside the file, else the file at preview size; at most 4 at once, cancelled when no longer wanted; nothing written by the app | thumbnails, video first frames |
| Video | **[Built]** Media3 ExoPlayer 1.11.1 on a `SurfaceView`, only MediaCodec renderers, file source and our containers' extractors; created on the first play tap, freed on `ON_STOP`; a picture with no decoder on the phone says it can’t be played. **[Decided 2026-11-26]** No MPEG-TS / MPEG-PS extractors for now (`.mts`/`.m2ts` camcorder files, `.mpg`/`.vob`: "can’t be played"); add `TsExtractor` / `PsExtractor` if wanted | Android side only; brings Guava (trimmed by R8) |
| Async | Coroutines + Flow | bounded parallelism |
| Logging | Kermit | not added yet (nothing logs) |

### 5.3 Module layout
Modules are created when their first real content exists. Built so far: `:app`, `:core:designsystem`, `:core:session`, `:core:data`, `:feature:home`. `:core:session` holds the organizer's model and rules (the session part of `:core:model` + `:core:domain` below). Target layout:
```
:app                 Android entry point, manifest, permissions
:core:model          plain data types
:core:domain         rules: session, sorting, undo, dedup grouping, keeper choice (pure Kotlin, most tests live here)
:core:data           repositories, Room, DataStore
:core:platform       interfaces + Android implementations: media listing, file move/delete, haptics, thumbnails
:core:designsystem   theme, shared components
:feature:home  :feature:swiper  :feature:dedup  :feature:settings
build-logic          shared Gradle conventions
```
Dependencies point inward only: feature → domain → model; data and platform implement domain interfaces.

### 5.4 Data model (sketch)
- `Session(id, sources, filter, sort, randomSeed, cursor, state, createdAt)`
- `Item(id, sessionId, uri/path, size, dateTaken, decision, targetFolderId?, applyState)`
  — decision: `UNDECIDED | KEEP | DELETE | MOVE`; applyState: `PENDING | DONE | FAILED`
- `TargetFolder(id, path, name, colour, pinned, order, lastUsed)`
- `HashCache(path, size, modified, sampleHash?, fullHash?, perceptualHash?)`
- `TrashEntry(id, originalPath, trashedAt)`

### 5.5 Storage and file operations
- Listing through MediaStore queries; no directory walking in the normal path.
- Move on the same volume = rename (instant); across volumes = copy, flush, verify size/hash, then delete source. A photo on storage that is not connected keeps its decision.
- Recycle bin: system media trash vs an app-managed folder — **[Verify]** which works silently with all-files access.
- After every change, tell the media scanner so gallery apps stay correct.
- **[Built 2026-12-23]** A decision is about the photo the user saw: just before a delete or move, the file must still have the size and modified time (to the second) it was listed with; otherwise it is left as it is, reported, and keeps its decision.
- Every apply step is recorded before and after, so an interrupted batch resumes safely.

### 5.5.1 File formats [Checked 2026-11-24, from the code; not on a device]
- Listed (`MediaFiles.kt`): jpg, jpeg, png, webp, heic, heif, gif, bmp, avif, dng; mp4, m4v, mkv, webm, 3gp, mov, avi. Sessions come from MediaStore, so the set a gallery app shows.
- Full photos are decoded by Android's own decoders: HEIC/HEIF from Android 9, AVIF from Android 12; Android 8 has no HEIF decoder (the card says "Can't show this file", the photo can still be decided or opened elsewhere). DNG decoding is device-dependent (unverified).
- Previews on Android 10+ are the system's cached thumbnails (also HEIC and videos); before that the file is decoded.
- Videos (H.264, HEVC, …) show their first frame (Coil's video-frame decoder, the phone's codecs, at card size, off the main thread). Playing them: see the Video row in §5.2 (built 2026-11-25, `CHANGES.md`).

### 5.6 Performance and battery rules
1. No background work unless the user starts it; long scans run as a visible, cancellable task.
2. Read from the system's index and thumbnails before touching files.
3. Cache every expensive result (hashes) and invalidate by size + modified time.
4. Bounded parallelism (≤ 4 workers) for decoding and hashing.
5. Decode images at display size; preload only the next 2–3 cards.
6. Database writes batched and off the main thread; UI updates optimistic.
7. Animations on the graphics layer only (no recomposition per frame); single-shot haptics.
8. Baseline profile and R8 for release; startup and scroll benchmarks tracked.
9. Speed is judged only on a release-like build (the `benchmark` build type / CI artifact), never on the debug APK.

Status (2026-11-15, details in `docs/performance.md`): rules 1–7 met by the code as reviewed; rule 2 now also for previews (system thumbnails). Rule 8: R8 and the libraries' start-up profile are in place; the app's own baseline profile and the benchmarks need an emulator and are not built yet.

## 6. Quality

| Layer | Tooling | Runs |
|---|---|---|
| Style / static analysis | ktlint, detekt, Android Lint (warnings as errors) | every push |
| Unit tests | kotlin.test, Turbine, coroutine test; fake file system for move/delete logic | every push |
| Database | Room migration tests | every push |
| UI | Compose UI tests for gestures; screenshot tests (Roborazzi) light + dark | every push |
| Device tests | instrumented tests on emulator API 26 / 30 / latest | PR + nightly |
| Coverage | Kover, threshold on `:core:domain` | every push |
| Performance | Macrobenchmark (startup, swipe jank) | before release |

**CI/CD (GitHub Actions):** built — one workflow on every push (`scripts/verify.sh`: detekt, lint, tests, screenshots, release build) that also uploads an installable optimized APK (`benchmark`) and the debug APK (`docs/ci.md`). Built 2026-12-12 — on a version tag, a release APK signed with apksigner 34 attached to a GitHub Release (`release.yml`, `RELEASE.md`; needs the release signing key as secrets). Planned — nightly device tests and benchmarks on an emulator.

**Working rules:** test first for domain logic; a bug fix starts with a failing test; no merge with red CI; never disable a test to get green.

## 7. F-Droid readiness
- Only free-software dependencies; no Google Play Services, Firebase, analytics or ads.
- Build fully from source with Gradle; no bundled binaries in the repo.
- `fastlane/metadata/android/` for description, screenshots, changelogs.
- Tagged releases with monotonically increasing `versionCode`.
- Aim for reproducible builds (optional per F-Droid's FAQ, but recommended).
- "All files access" must be justified in the description. **[Verify]** against the current inclusion policy before submission.
- Kotlin/Native (iOS) targets stay disabled so F-Droid's Linux builders are unaffected.

## 8. Documentation plan
| File | Purpose | Updated |
|---|---|---|
| `project.md` | This plan: scope, decisions, design | when scope or design changes |
| `CLAUDE.md` | Standing instructions for every session: commands, structure, conventions, pitfalls | whenever those change |
| `handoff.md` | What was just done, current state, next tasks, known issues | when the owner asks |
| `docs/decisions/NNN-title.md` | One short record per significant technical decision | as decisions are made |

**Start-of-session prompt**: kept in one place, `handoff.md` §1.

### Skills and plugins visible in this session
- **Useful and enabled:** `superpowers` (brainstorming, planning, test-driven development, debugging, verification), `feature-dev`, `engineering` (architecture, testing strategy, code review), `design` (critique, accessibility review, design system, UX copy), `code-review`, `security-review`.
- **Enabled but needs sign-in:** `context7` (up-to-date library documentation — the most valuable one for this project) and `figma`. Authorise them in claude.ai connector settings.
- **Not relevant:** bio-research, data, research-superpowers, writing studio.
- **Android-specific:** Google publishes official Android skills (github.com/android/skills, e.g. `jetpack-compose-performance`); its checklist was used for the 2026-11-15 review. Project skills in `.claude/skills/`: `setup-android-sdk`, `verify-build`, `add-module`, `update-docs`, `performance`.

### Reference material
- Material 3 guidelines — https://m3.material.io
- Material Theme Builder — https://material-foundation.github.io/material-theme-builder/
- Compose Material 3 — https://developer.android.com/develop/ui/compose/designsystems/material3
- Compose Multiplatform docs — https://kotlinlang.org/docs/multiplatform/compose-multiplatform.html
- Navigation 3 in Compose Multiplatform — https://kotlinlang.org/docs/multiplatform/compose-navigation-3.html
- Now in Android (architecture and modularisation reference) — https://github.com/android/nowinandroid
- Android storage: manage all files — https://developer.android.com/training/data-storage/manage-all-files
- Shared media and thumbnails (`loadThumbnail`, file-path performance) — https://developer.android.com/training/data-storage/shared/media
- Compose performance (release builds, baseline profiles, best practices) — https://developer.android.com/develop/ui/compose/performance
- Baseline profiles — https://developer.android.com/topic/performance/baselineprofiles/overview
- Google's Android skills (Compose performance checklist) — https://github.com/android/skills
- F-Droid developer FAQ and inclusion policy — https://f-droid.org/docs/
- SD Maid SE source — https://github.com/d4rken-org/sdmaid-se

## 9. Milestones
| # | Deliverable | Proves |
|---|---|---|
| 0 ✅ | Project scaffold, theme, empty home screen, CI green | toolchain and F-Droid-compatible build |
| 1 ✅ | Permission flow, media listing, thumbnails | storage approach and performance |
| 2 ✅ | Swiper: sessions, card deck, four gestures, undo, persistence | core interaction |
| 3 ✅ | Target folders: tray, drag-and-drop, haptics, colours | the differentiator |
| 4 ✅ | Review + apply (delete, move; recycle bin postponed) | data safety |
| 5 (settings ✅, quick settings next) | Settings and quick settings | configurability |
| 6 (built 2026-11-27, device check open) | Deduplicator: exact | hash cache and staging pipeline |
| 7 (built 2026-11-27, device check and photo test open) | Deduplicator: similar + burst | perceptual hashing |
| Batch tools (rename built 2026-12-24, remove metadata 2026-12-31, device check of both open; tags 2027-01-02, device check of all three open; then tags in HEIC, fix dates) | Added by the owner 2026-12-23; design and steps in `docs/plans/2026-12-23-batch-tools-plan.md` | changing many files safely, with undo |
| 8 | Polish, accessibility, benchmarks, F-Droid submission | release |

Spikes before milestone 1: (a) recycle-bin mechanism with all-files access, (b) thumbnail-based perceptual hash quality (answered 2026-11-27 from AOSP source: thumbnails are not a fixed source, so not used; plan §12 R1), (c) Navigation 3 and Room in a KMP Android build.

## 10. Open questions for the owner
1. **Final app name and package id** — provisional `org.rafee_m.photo`. Changing it is a one-line edit (`gradle/libs.versions.toml`) until the first F-Droid release; impossible afterwards.

Resolved on 2026-11-14 (recorded in §2 and §4.4): minimum Android version, recycle bin, tray default and grid option, drag/skip behaviour, stats counting, launch language.

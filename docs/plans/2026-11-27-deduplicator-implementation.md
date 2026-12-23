# Deduplicator — implementation plan

**Status:** built 2026-11-27/28 on branch `claude/deduplicator-plan` (commits 1–16 as below; an adversarial review's fixes in 17–19, `CHANGES.md`). Not run on a device yet. Design and research: [`2026-11-26-deduplicator-plan.md`](2026-11-26-deduplicator-plan.md) (§12 review, §13 method and test). This file is the build order: what each commit contains, the exact parameters, and each screen's logic.

## 1. Owner decisions this plan follows (2026-11-27)

| Topic | Decision |
|---|---|
| Deleting | Permanent (recycle bin later). After the confirmation, a **5-second countdown with Undo** before anything is deleted. |
| Long scans | Only while the screen is open; no notification, no background work. Progress is kept in the cache. |
| Scope | Picked each time with the organizer's picker (folders and files, photos and/or videos). |
| Similar videos | Left out. Exact video copies are found. |
| Kinds | Exact copies · Similar photos (incl. edited copies) · **Same scene** (bursts and retakes, one kind). |
| Detail check | ORB keypoint matching on candidate pairs only, in Kotlin, efficient. |
| Hidden folders | Included (WhatsApp `Sent` and other `.nomedia` folders), on by default. |
| Similar / same-scene sets | Only suggested; the user chooses. Photos in a set sorted best quality first. |
| Rotated and mirrored copies | An option, off by default. |
| Sessions | Several deduplicator sessions, like Swipe & Organize: a list, each resumable. |
| Settings | A full settings page; every option works. |
| Screens | As the mockup: results with kind chips and sections, set detail, compare two, settings. |

## 2. Architecture

| Module | New / changed | Contents |
|---|---|---|
| `:core:media` | **new** (`photo.kmp.compose`) | Moved from `:feature:organizer`: the thumbnail pipeline (`MediaThumbnail`, `MediaStoreEntry`, `QuickThumbnails`), `imageModel` / `thumbnailModel`, `formatSize` / `formatDate`, zoom math. Both tools show media; features may not depend on each other. |
| `:core:dedup` | **new** (`photo.kmp.library`, pure Kotlin) | Models, exact stages, pHash, quality, sharpness, pair search, clustering, keeper rules, ORB, same-scene candidates, `DedupEngine` (whole pipeline over reader/decoder interfaces), apply check. All logic, all host tests. |
| `:core:data` | changed | Room v4 tables and DAOs, `DedupStore`, `HashCache`; Android: dedup listing, file digests, grey decoder, `DedupScanner` wiring engine + cache + readers. |
| `:feature:organizer` | changed | Picker gains a sources-only mode (`PickSourcesRoute`): ends at the sources step and hands back sources + media types. |
| `:feature:dedup` | **new** (`photo.kmp.compose`) | Sessions list, results (scan progress inside), set detail, compare, apply flow, settings page, `DedupConfig` + store, ViewModels, `*Route`s, strings, test tags. |
| `:app` | changed | Destinations, navigation (picker → new dedup session → results), `PhotoApp` builds `DedupDependencies`; Settings → Tools gains "Find Duplicates". |

## 3. Data (Room version 4, migration 3 → 4)

| Table | Key | Columns | Notes |
|---|---|---|---|
| `file_hash` | `path` | `size`, `modified`, `orientation`, `generation`?, `sampleSha256`?, `fullSha256`?, `phash`?, `variants`? (blob, 7 Longs), `quality`?, `sharpness`?, `width`, `height`, `failed`, `algorithm` | Valid while size, modified, orientation and generation (when both known) match. `algorithm` bump invalidates fingerprints only. A file that failed to read keeps `failed = 1` until it changes (no retry storm). |
| `dedup_session` | `id` | `name`, `sources`, `mediaTypes`, `createdAt`, `updatedAt`, `scannedAt`?, `setCount`, `freeableBytes` | Summary of the last scan for the list. |
| `dedup_mark` | (`sessionId`, `path`) | `keep` (bool) | Only the user's explicit choices; defaults are computed. Cascade on session delete. |
| `not_duplicate` | (`aSize`, `aHash`, `bSize`, `bHash`) | — | "Not duplicates", global, survives moves (size + pHash). |
| `pair_verdict` | (`pathA`, `pathB`) | `sizeA`, `modifiedA`, `sizeB`, `modifiedB`, `matches` | ORB result per pair; invalid when either file changed. |

Rows of `file_hash` and `pair_verdict` for paths not listed by a finished scan of the same scope are deleted at its end; Apply deletes the rows of deleted files at once.

## 4. Pipeline and parameters

All parameters are provisional until the owner's photo test (plan §13.2 limits) and live as named constants in `:core:dedup` (`DedupParameters`).

1. **Listing** (no file opened): MediaStore rows with path, size, date changed (ms), raw date taken (null when missing), width, height, orientation, MIME type, generation (Android 11+). Hidden folders on: the picked folders are also walked with the file system (`.nomedia` folders only), width/height then come from the decode. Minimum size filter.
2. **Exact** (photos and videos): group by size → SHA-256 of first + last 16 KiB → full SHA-256 (64 KiB buffer). Cached.
3. **Fingerprint** (photos; skipped when Similar and Same scene are both off): decode with a power-of-two sample to a long side ≥ 512 px (JPEG decodes at 1/8 natively), EXIF rotation applied, to 8-bit grey; from it pHash-64 (32×32 area-average → DCT-II → 8×8 without DC → median), quality = variance of those 63 coefficients, sharpness = variance of the Laplacian at ≤ 256 px, the 7 orientation variants when the option is on. Cached. At most 4 decodes at once.
4. **Quality gate**: quality < `MIN_QUALITY` (near-blank) → no similar / scene matching.
5. **Similar pairs** (all pairs within the loosest radius, found once, chunked on ≤ 4 workers): levels Identical 4 · Close 8 (default) · Similar 12 · Loose 16 bits of 64; aspect gate 8 % (orientation-independent when rotations are on); screenshots (path contains `/Screenshots/`, or name starts with "Screenshot"): Strict = radius 4, Normal = level, Skip = excluded. **Edited copies**: equal real date taken, any folder, distance ≤ 24, aspect gate off.
6. **Same-scene pairs** (photos not in a similar set): same folder, real date taken within the span (default 60 s); distance ≤ 12 → accepted (built: kept tight, since document pages shot in a row hash close); otherwise ORB: 512 px grey, FAST-9 threshold 20, best 500 corners, intensity-centroid orientation, steered BRIEF-256 (fixed-seed pattern), Hamming ratio test 0.8, RANSAC affine (3-point, 200 rounds, 6 px) → accepted at ≥ 20 inliers; fewer than 50 corners in either photo → ORB cannot judge, and only then the burst rule (within 3 s and distance ≤ 20); screenshots never form a scene. Features computed once per photo per scan, verdicts cached in `pair_verdict`.
7. **Sets**: exact groups become units (one representative = best copy); similar pairs between units → best-first star clustering → similar sets (exact copies merged in); then same-scene clustering over units not in a similar set. **Every photo in at most one set.** "Not duplicates" pairs removed before clustering.
8. **Keeper** (best first; changed 2026-12-23: the camera folder decides only at equal pixels, right after them): preferred in the camera folder (on/off), then the user's first rule, then the rest of: more pixels → sharper → camera original (has date taken) → larger file → older.
9. **Marks**: exact copies of the keeper marked (setting, on), everything else in similar and same-scene sets only suggested (setting "mark suggestions too", off). Explicit marks stored per session.

Battery: nothing runs unless a results screen is open and scanning; leaving cancels between files; every expensive result cached; ≤ 4 workers; one decode per photo ever; ORB only on candidates; pair list makes a sensitivity change cost no comparisons.

## 5. Screens and their logic

1. **Sessions list** (`Find Duplicates`): like the organizer's; cards with name, "46 sets · frees 182 MB" or "Not scanned yet", date; rename / delete in a menu; "New scan" button; ⚙ → settings. Empty state explains what the tool does.
2. **New scan**: the organizer's picker, sources step only, its main button "Find duplicates" → a session is created → results open and scan.
3. **Results** (one screen with three states):
   - *Scanning*: phase name, determinate bar, "1,204 of 4,812", "Using 3,600 saved results", Cancel ("Progress is saved").
   - *Ready*: kind chips (All · Exact · Similar · Same scene, with counts); a section per kind (round icon, count and size, collapse); "How alike" four-step control in the Similar section (regroups instantly from the pair list); a card per set (name from keeper's date and folder or file name, thumbnails with ★ Keep / filled trash / dashed trash, a reason line, freed size); bottom bar "Marked N · frees X · M suggestions open", **Mark all suggestions**, **Delete N**; Rescan in the top bar menu.
   - *Empty*: "No duplicates found" with what was checked; files that could not be read in a sheet.
4. **Set detail**: big preview (tap a row to show it; swipe through the set), Compare; rows best quality first (menu: Largest, Newest, Oldest): resolution, size, format, folder, date, badges, Keep / Delete; the last Keep cannot be turned off; ‹ › between sets; bottom: Not duplicates (similar / scene), Accept suggestions, Done · next set.
5. **Compare**: two photos stacked, zoom one → both follow, details and differences, Keep A / Keep both / Keep B.
6. **Delete flow**: dialog with counts per kind and "permanent" → 5-second countdown banner with Undo → progress with Stop → result (deleted, skipped because changed, failed with Retry). Each file re-checked just before deleting (size and date unchanged, a kept photo of its set still exists unchanged and is not the same file).
7. **Settings**: Where to look (hidden folders, smallest file), What to find (similar, edited copies, same scene, rotated and mirrored, screenshots), How alike (default level, same-scene span), Which copy to keep (prefer camera folder, first rule), Results (sort sets, sort in a set, mark exact copies, mark suggestions too), Saved scan data (size, Clear), Reset.

## 6. Commits

| # | Commit | Proof |
|---|---|---|
| 1 | This plan + owner decisions in the design plan | docs |
| 2 | `:core:media` extracted | full suite green, screenshots unchanged |
| 3 | `:core:dedup`: models, exact stages | bytes-read tests |
| 4 | pHash, quality, sharpness, orientations | vectors, variants, identities |
| 5 | Pair search, clustering, keeper rules | brute-force oracle, determinism, one set per photo |
| 6 | ORB | synthetic textured images: shifted / rotated / scaled match, unrelated do not |
| 7 | Same-scene candidates + `DedupEngine` | end-to-end on fakes: each kind, gates, edited copies, no I/O on regroup |
| 8 | Room v4 + `DedupStore` + `HashCache` | migration test, cache validity |
| 9 | Android listing, digests, decoder, `DedupScanner` | Robolectric: real files, cache reuse, cancel |
| 10 | Picker sources-only mode | route test |
| 11 | `:feature:dedup` config + sessions list + navigation | screen + navigation tests, screenshots |
| 12 | Results screen + ViewModel | scan states, chips, levels, counts; screenshots |
| 13 | Set detail + compare | toggles, guard, pager; screenshots |
| 14 | Delete flow | countdown/undo, apply check, results updated |
| 15 | Settings page + Settings → Tools | round trip, each option reaches the scan |
| 16 | Docs, performance pass, review fixes | `docs/performance.md`, adversarial review |

## 7. Built differently from this plan (2026-11-27/28)

Found while building, testing or reviewing; each is in `CHANGES.md` with its test.

- **Same scene** as step 6 now says: hash ≤ 12 or ORB; the burst rule only when ORB cannot judge.
- **Edited copies**: a capture time shared by more than 8 files is no edit history (`EDITED_MAX_PER_MOMENT`).
- **Keeper and quality order**: sharpness compares in 2 % steps; "less compressed" dropped (at equal pixels it is "larger file"). Both keep every order consistent, so a sort cannot throw.
- **Scan and delete with the screen**: leaving the results (another app, a screen over them) stops a scan, which continues on return; it cancels a delete still waiting for Undo, as does opening a set or a new scan. Files deleted meanwhile leave the grouping before sets are formed.
- **Saved results**: only a file that is no picture is remembered as unreadable (not a failure of memory or reading); a scan forgets only the results of files that are gone; ORB verdicts are written with the other batches.
- **Screens**: set page preview by tapping a row (no swiping through the set); the order in a set comes from Settings → Results (no menu on the page); Rescan is an icon in the top bar; Compare has double-tap zoom; the results' top bar names the screen, with the session and "N files checked" below (as the mockup).

## 8. Not in this build

Excluded folders and an editable preferred-folder list (need the folder picker inside the dedup module), similar videos, recycle bin, home-card summary, a foreground service.

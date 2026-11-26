# Deduplicator — analysis of two reference apps and implementation plan

**Status:** plan only, nothing built (2026-11-26, branch `claude/deduplicator-plan`). Milestones 6 (exact) and 7 (similar + burst) of [`project.md`](../../project.md) §9; spec §3.3–3.4, §4.8, performance rules §5.6.

**Read this first if you are a new session:** §1 is the answer in one page; §2–§3 explain how the two reference apps work (read only if you change an algorithm); §6 is the design we build; §8 is the step list, one step per commit; §9 lists what the owner must decide before step 1.

## Contents

- [1. Summary](#1-summary)
- [2. ImageToolbox — Duplicate Finder](#2-imagetoolbox--duplicate-finder)
- [3. SD Maid SE — Deduplicator](#3-sd-maid-se--deduplicator)
- [4. Head to head](#4-head-to-head)
- [5. Methods both apps miss](#5-methods-both-apps-miss)
- [6. Our design](#6-our-design)
- [7. UI and UX](#7-ui-and-ux)
- [8. Implementation steps](#8-implementation-steps)
- [9. Decisions for the owner](#9-decisions-for-the-owner)
- [10. Risks, what is not verified, spikes](#10-risks-what-is-not-verified-spikes)
- [11. Sources](#11-sources)

---

## 1. Summary

| Question | Answer |
|---|---|
| Better **exact** detection | **SD Maid**: groups by size first and hashes only files whose size repeats. ImageToolbox hashes the whole of every picked file. Both give the same (correct) result; SD Maid reads far less. |
| Better **similar-photo** results | **SD Maid** on accuracy (pHash from a DCT, EXIF rotation applied, near-blank images skipped, strict 6-of-121-bit threshold: few false matches, misses edited copies). **ImageToolbox** is more lenient and adjustable (dHash, 6-of-64-bit default, a 0–16 slider, live regrouping, an aspect-ratio gate). Literature: pHash is the more robust hash on real photos, dHash the cheaper one with few false positives. |
| Faster | **ImageToolbox per image** (128 px decode, 9×8 hash) but it hashes every file fully and works on one file at a time; **SD Maid on a library** (size buckets, 4 decoders in parallel). Neither caches anything between scans, so every scan costs the full price again. |
| Battery | Neither is good on a repeat scan (no cache). SD Maid's similar-video detection (audio decode + frame extraction) is the most expensive feature of either app. |
| Best scenario | ImageToolbox: "are these 30 photos I picked duplicates?" — small, user-picked sets, quick tuning with the slider. SD Maid: "clean my whole storage" — large trees, any file type, keeper rules, folder view. |
| What we take | SD Maid: size → hash staging, keep-one protection, ordered keeper rules, near-blank filter, EXIF rotation, cluster view. ImageToolbox: one-number sensitivity with **live regrouping without rescanning**, keep strategies including **best quality (pixels)**, aspect-ratio gate, per-file error list. |
| What both miss | A **hash cache** (rescans touch only new files), a **partial-content hash** stage before full hashing, an **index** for similar search (34× fewer comparisons than their pairwise loops at 20,000 photos, simulated), **burst grouping** by time, a **sharpness** score for choosing the keeper, consistent **hash sources**, mirrored copies. |
| Our plan | A pure-Kotlin `:core:dedup` module (hashes, index, clustering, keeper rules) and a `:feature:dedup` screen; scan from MediaStore like the organizer; exact = size → 2 × 16 KiB sample hash → full SHA-256; similar = 64-bit pHash from one fixed image source, quality gate, multi-index search, best-first clustering; burst = time window + looser threshold + sharpness keeper; results reviewed and applied through the existing `FileOperations`, never all copies. 16 steps, §8. |

---

## 2. ImageToolbox — Duplicate Finder

Read from `T8RIN/ImageToolbox` at `ec43447` (2026-11-25), module `feature/duplicate-finder` (2,770 lines, Apache-2.0).

### 2.1 Structure

| Layer | Files | Role |
|---|---|---|
| Domain | `DuplicateFinder` (interface), `model/` (`DuplicateItem`, `DuplicateGroup`, `DuplicateType` Exact/Similar, `DuplicateScanMode` ExactOnly/ExactAndSimilar, `DuplicateKeepStrategy`, progress, result), `helper/DHash.kt`, `helper/DuplicateGrouping.kt` | Pure Kotlin: hash, grouping, keeper choice, selection helpers |
| Data | `AndroidDuplicateFinder.kt` | Reads each image: SHA-256 of the file, size, dimensions, a 128 px decode for the hash |
| Presentation | `DuplicateFinderComponent` (Decompose component = view model), `DuplicateFinderContent`, `components/` (controls, group rows, selection actions, summary, error sheet) | State, user actions, screen |
| Tests | `DuplicateFinderDomainTest` (337 lines, JVM), `DuplicateFinderComponentTest` (device) | Grouping and screen logic |

### 2.2 Flow (UI/UX)

1. Pick images with the system photo picker (multi-select; more can be added later). No folder scan: the tool sees only what was picked.
2. Analysis starts at once ("auto analyze", on by default, remembered) or with a Start button. Progress per file in three phases: reading, grouping exact, grouping similar. Cancel at any time.
3. Controls above the result: scan mode (exact only / exact and similar), **keep strategy** (best quality, smallest file, newest, oldest, first selected), **sensitivity slider 0–16** (Hamming distance; default 6).
4. Result: summary card (exact copies count, similar groups count), then one card per group: "Exact copies" or "Similar images", each item with name, size, resolution, format, distance; the recommended item has a **Keep** badge and is listed first.
5. Selection: tap items, a group's checkbox (all but the recommended), "select all duplicates" (exact groups), "select all except best", clear.
6. Delete selected: confirmation dialog, then the system deletes them (per file, through the app's shared deletion helper). Deleted items leave the result, groups are recomputed, failed ones stay selected.
7. Files that could not be read are listed in an error sheet.

Notable UX points: changing the sensitivity or the keep strategy **regroups at once from the stored hashes** (no rescan); changing the scan mode rescans.

### 2.3 Algorithm

Per image (`readImage`, one image at a time, IO dispatcher):

1. **SHA-256 of the whole file** (always, also when only similar detection is wanted).
2. Dimensions from the file header.
3. If similar detection is on: decode at **128 px** (Coil, with subsampling), draw into a **9×8** bitmap with bilinear filtering, grayscale `(299 R + 587 G + 114 B) / 1000`, then **dHash**: 64 bits, one per horizontal neighbour pair, bit = left > right. Stored in a `Long`; distance = `bitCount(a xor b)`.

Grouping (`DuplicateGrouping.regroup`, pure, cancellable):

1. **Exact**: group by SHA-256; groups of 2+.
2. **Similar** (only among items not in an exact group): items sorted by pick order; each item joins the **first cluster in which every member** is within the sensitivity and has an aspect ratio within **8 %**; else starts a new cluster (greedy complete-linkage). Clusters of 2+.
3. **Keeper** per group by the keep strategy; "best quality" = most pixels, then larger file, then newer, then pick order. Each item gets its distance to the keeper.

### 2.4 Costs and limits

- Reads every byte of every file (SHA-256 for all), even when no two files share a size.
- One file at a time (no parallelism); no cache: re-adding the same photos re-reads all of them.
- Grouping is O(n × size of clusters checked): about all pairs when few duplicates exist (simulated in §4.3).
- Rotated copies match only if the decoder applies EXIF rotation: Coil does by default, but ImageToolbox's own loader settings were not checked (**unverified**).
- 64-bit dHash, default 6 bits: lenient; with the slider at 12–16 unrelated photos with similar layout match (a user tuning tool, not a safe default).
- No minimum size, no near-blank filter (two plain dark photos match).

---

## 3. SD Maid SE — Deduplicator

Read from `d4rken-org/sdmaid-se` at `fa8356b` (2026-11-24), module `app-tool-deduplicator` (8,723 lines of main code, GPL-3.0). Our 2026-11-14 notes (`project.md` §3.3–3.4) agree with this reading; this section adds detail.

### 3.1 Structure

| Part | Files | Role |
|---|---|---|
| Tool | `Deduplicator.kt` | One tool in SD Maid's tool framework: scan, delete, exclude tasks under a lock; keeps the last result in memory |
| Scanner | `DuplicatesScanner.kt` | Walks the file system, filters, runs the detectors ("sleuths"), merges their groups into clusters, asks the arbiter for keepers |
| Detectors | `checksum/ChecksumSleuth`, `phash/PHashSleuth` + `phash/PHashAlgorithm`, `media/MediaSleuth` + `MediaComparator` + `audiohash/*` | Exact, similar images, similar audio/video |
| Arbiter | `arbiter/DuplicatesArbiter`, `ArbiterCriterium`, `checks/*` | Which copy to keep: an ordered list of criteria |
| Deleter | `deleter/DuplicatesDeleter` | Deletes per cluster, group, file or folder; never the keeper unless asked |
| UI | `ui/list` (grid or rows of sets), `ui/details` (pager per cluster, groups or folder view), `ui/dialogs` (preview before deleting), `ui/settings` (+ arbiter page with drag to reorder) | Screens |

### 3.2 Flow (UI/UX)

1. Settings first (or defaults): search locations (default all of shared storage and SD card, skipping `Android/data|media|obb`), detection methods (**checksum on, pHash off, media off**), minimum size (**512 KB**), skip uncommon types (on), deletion strategy (arbiter order), "allow deleting all copies" (off).
2. Scan from the dashboard; progress per phase with the current file; cancel.
3. List: one tile per **cluster** ("set") with a preview and "X freeable"; grid or rows.
4. Details: a pager of clusters; each shows its groups (exact group plus overlapping similar groups) with match type and similarity, the keeper, and files **marked for deletion**; a **directory view** lists the same set by folder ("keep the copy in DCIM, delete the one in WhatsApp").
5. Delete a file, a group, a cluster, a folder's copies, or everything: confirmations say "Delete all but one copy…"; "no file is left over" variants only when allowed. Files can also be excluded from future scans (with undo).
6. Deletion is permanent (no trash); the media index is told afterwards.

### 3.3 Algorithms

**Search set:** file-system walk (all files, not MediaStore), size ≥ minimum, MIME type "common" (images, video, audio, documents, archives, APKs).

**Checksum** (exact): group by size; for every group of 2+, **SHA-256 of the whole file**, up to 16 groups at once; groups of equal hashes.

**pHash** (similar images):
1. Only images (no SVG). Decode with `BitmapFactory`: bounds pass, then `inSampleSize` to about **256 px**, then EXIF orientation read and applied (the file is opened three times). At most **4 at once**.
2. Hash: scale to **64×64**, desaturate, separable **DCT** (O(n³)), take the 11×11 low-frequency block **without its first row and column** (121 coefficients), bit = coefficient > **mean** → **121-bit** hash. Also returns the AC variance.
3. **Near-blank filter**: AC variance < 100 → not compared (noise-dominated hash).
4. Grouping: paths sorted; take the first remaining image as pivot, add every remaining image with similarity **> 0.95** (at most 6 of 121 bits differ), remove them, repeat (greedy star clustering, about all pairs).

**Media** (similar audio/video, off by default):
1. Audio fingerprint: decode with `MediaCodec`, resample to 8 kHz, FFT frames of 512 (hop 256), 8 bands → **256-bit** fingerprint; files ≥ 6 s: three 2 s segments at 10/50/90 %, shorter: first 5 s; near-constant fingerprints rejected.
2. Video without audio: pHash of frames at **10/30/50/70/90 %** (`MediaMetadataRetriever`, one extractor at a time).
3. Bucket by duration (**5 s buckets**), compare within a bucket: audio similarity; 0.85–0.95 → tiebreaker 70 % audio + 30 % frames; accept > 0.95 (video-only > 0.92). 30 s timeout per file, 4 decoders.

**Merging:** a similar group that shares a file with an exact group joins that exact group's cluster (its files already covered are removed); otherwise it forms its own cluster.

**Arbiter** (keeper): criteria applied as stable sorts from the bottom of the list up, so the top one has the final say. Default order: duplicate type (exact over similar), preferred paths, indexed by MediaStore, primary storage over SD card, shallower folder, **older** modification date, **larger** file. Each criterion has two modes; the list can be reordered.

### 3.4 Costs and limits

- Whole-file SHA-256 for every size tie: two different 2 GB videos of equal size are read completely.
- Nothing stored between scans (results only in memory).
- pHash: three file opens per image and a full `BitmapFactory` decode at ≥ 256 px; `BitmapFactory` reads HEIC only on Android 9+.
- Grouping order-dependent (pivot = first path); about all pairs.
- The arbiter has **no resolution or quality criterion**: for a similar group (a 12 MP original and its 1600 px WhatsApp copy) it keeps the larger file by default, which is usually right, but not always (a heavily recompressed large file).
- Duration buckets have hard edges: copies of 4.99 s and 5.01 s land in different buckets and are never compared.
- Minimum size 512 KB by default: small photos (WhatsApp copies of 100–400 KB, the most common duplicates on a phone) are not scanned unless the user lowers it.

---

## 4. Head to head

### 4.1 Features

| Feature | ImageToolbox | SD Maid SE |
|---|---|---|
| What is scanned | Picked images | Whole storage or chosen folders, any common file type |
| Exact duplicates | SHA-256 of every file | Size groups → SHA-256 |
| Similar photos | dHash 64-bit, adjustable 0–16 | pHash 121-bit, fixed 95 % (opt-in) |
| Similar video/audio | — | Audio fingerprint + frame pHash (opt-in) |
| Rotated copies | Probably (Coil's default applies EXIF; not checked) | Yes (EXIF applied in code) |
| Mirrored copies | No | No |
| Near-blank filter | No | Yes |
| Aspect-ratio gate | Yes (8 %) | No |
| Keeper choice | 5 strategies, one at a time | 7 criteria, ordered by the user |
| Keeper by resolution | Yes ("best quality") | No |
| Change threshold without rescanning | Yes | No |
| Folder view of a set | No | Yes |
| Protection against deleting every copy | Implicit (recommended item not auto-selected) | Explicit setting, off by default |
| Exclusions | — | Paths, with undo |
| Cache between scans | No | No |
| Deletion | System delete per file | Permanent delete, media index told |

### 4.2 Speed, battery, results

| | ImageToolbox | SD Maid SE |
|---|---|---|
| Bytes read (exact) | Every byte of every picked file | Every byte of files whose size repeats; nothing for unique sizes |
| Decode per image (similar) | 128 px subsampled (Coil) | ~256 px subsampled, 3 file opens |
| Parallelism | 1 file at a time | 4 decoders; 16 hash groups |
| Hash compare | 1 `Long` XOR + bit count | 2 `Long`s XOR + bit count |
| Grouping | ~all pairs (complete-linkage greedy) | ~all pairs (star greedy) |
| Repeat scan | Full cost | Full cost |
| False matches | More (64 bits, 6 by default; higher on the slider) | Few (6 of 121, mean threshold, near-blank filter) |
| Missed matches | Fewer at default | More (crops, filters, heavy recompression rarely within 6/121) |
| Optimal for | Small picked sets, interactive tuning | Whole-storage clean-up, mixed file types |

### 4.3 Grouping cost, simulated (2026-11-26)

Comparison counts are a property of each algorithm, so they can be measured without a device. 20,000 random 64-bit hashes, 10 % of them planted copies 1–4 bits away, threshold 6 (`scratchpad` script, not in the repository; Python, counts only):

| Method | Hamming comparisons | Share of all pairs |
|---|---|---|
| All pairs | 199,990,000 | 100 % |
| SD Maid star greedy | 174,612,062 | 87 % |
| ImageToolbox complete-linkage greedy | 174,677,919 | 87 % |
| BK-tree, one radius-6 query per hash | 103,628,910 | 52 % |
| **Multi-index hashing**, 7 blocks (pigeonhole: two hashes within 6 bits share at least one of 7 blocks exactly) | **5,075,818** | **2.5 %** |

A comparison is a few nanoseconds, so 1.7 × 10⁸ is well under a second on a phone at 20,000 photos; at 100,000 it is 25× more (quadratic). Random hashes are the friendliest case for the multi-index table (real photo hashes cluster, so blocks collide more): **measure on real hashes before relying on the 34×** (step 10).

---

## 5. Methods both apps miss

| Method | What it gives | Evidence | Use here |
|---|---|---|---|
| **Hash cache** keyed by path + size + date changed (+ algorithm version) | A rescan reads only new or changed files | Czkawka keeps one cache per hash type; our own `project.md` §3.4 | **Yes, step 4.** The biggest battery saving available. |
| **Sample hash stage**: hash a small block at the start and end before the full hash | Files of equal size that differ are told apart after 32 KiB instead of their whole length | fclones (size → prefix → suffix → full), yadf | **Yes, steps 2–3.** Photos of equal size almost always differ in their first block (EXIF, quantisation tables). |
| **Multi-index hashing** (Norouzi et al.) | Exact radius search in Hamming space without all pairs | MIH paper: often > 100× faster than a linear scan on 64-bit codes; mih-rs: 19–94× | **Yes, step 10**, with the brute force kept as the test oracle. |
| **BK-tree** | Radius search, any metric | Good only for small radii; slower than linear at radius 32 (Go benchmark) | No: the simulation shows little gain at 64 bits. |
| **PDQ** (Meta) | 256-bit DCT hash from 64×64 with a **median** threshold and a **quality score** (0–100); recommended match ≤ 31 bits, discard quality ≤ 49; BSD licence | ThreatExchange README; arXiv 1912.07745 | **Evaluate in the spike** (step 1). 4 `Long`s per hash, more robust than 64-bit pHash; its quality score is a principled near-blank filter. Our first choice stays 64-bit pHash (fits a `Long`, simple index) unless the spike shows PDQ clearly better on real photos. |
| **pHash with median threshold** (classic pHash) | Bits balanced 50/50, more stable distances than SD Maid's mean threshold | Literature on pHash; PDQ uses median for this reason | **Yes** (step 9). |
| **Mirror check from the same DCT** | Mirrored copies (selfies, flipped edits) found for free: a horizontal mirror flips the sign of odd-column DCT coefficients | DCT symmetry; Czkawka added flip/rotation matching | **Yes, optional** (step 9): store one extra `Long`. |
| **Burst grouping by time** | Bursts and near-identical shots taken seconds apart, compared with a looser threshold only among themselves (cheap, few false matches) | siegu (time window + pHash); digiKam (time + name); EXIF sub-seconds and maker-note sequence numbers are unreliable across cameras | **Yes, milestone 7** (step 12), using MediaStore's `datetaken` (milliseconds) plus same folder. |
| **Sharpness score** (variance of the Laplacian) for the keeper | Picks the sharpest frame of a burst | Standard focus measure; reliable *within* a group of the same scene, not as an absolute threshold | **Yes** for burst and similar groups (step 12). |
| **Aspect-ratio gate** (from ImageToolbox) | Avoids matching a crop to its original by accident | ImageToolbox | **Yes**, in similar mode. |
| **One hash source per scan** | Two copies hash alike regardless of which has an EXIF thumbnail | Our own thumbnail pipeline (`MediaThumbnail.kt`) mixes three sources; EXIF thumbnails can be letter-boxed | **Yes** (step 9): never hash EXIF thumbnails; record the source in the cache. |
| **Learned embeddings** (CLIP/MobileNet-type) | Finds "same scene, different shot" better than any hash | Benchmark study arXiv 2206.00282: SimCLR features and dHash both strong | **No** for now: needs a model file in the repository (our no-binaries rule) or a download (no `INTERNET`); F-Droid's policy does not address model files. Revisit only if the owner wants it. |
| **Video: vPDQ / frame hashes** | Similar videos | ThreatExchange vPDQ; SD Maid's media sleuth | **Later**: exact video duplicates are covered by the checksum; similar video is the most battery-hungry feature. |

---

## 6. Our design

### 6.1 Scope

- **Input:** like a session: folders and files picked with the existing picker (`NewSessionScreen` sources step), or "all photos and videos". Items come from **MediaStore** (`AndroidMediaLibrary.scan`, already returns path, size, dates, type), so no file is opened to list them; the same `.nomedia` rule as the organizer.
- **Exact** (milestone 6): photos and videos, any size.
- **Similar** and **burst** (milestone 7): photos only.
- **Output:** groups with a proposed keeper; the user reviews and applies; deletes go through `FileOperations.delete` and `announce`, exactly like the organizer's Apply (`project.md` §4.8).

### 6.2 Pipeline

```
MediaStore listing (scope)
  └─ exact
       1. group by size                         (no I/O)
       2. sample hash: SHA-256 of first 16 KiB + last 16 KiB (+ size)   ← only size ties
       3. full SHA-256                          ← only sample-hash ties
       → exact groups
  └─ similar (photos, not already in an exact group as a non-keeper)
       4. hash source: one fixed source per scan (system thumbnail at 256 px on Android 10+, else the file
          decoded at ≥ 256 px with EXIF rotation; never the EXIF thumbnail)
       5. pHash-64: 32×32 grey → DCT → 8×8 low frequencies without DC → median threshold → Long
          (+ mirrored Long, + quality = AC variance)
       6. quality gate: near-blank images skipped
       7. multi-index search, radius = sensitivity (default from the spike, about 8 of 64), aspect gate 8 %
       8. best-first clustering (below)
  └─ burst (photos)
       9. sort by date taken; windows of photos ≤ N s apart in the same folder (default 3 s)
      10. inside a window only: pHash distance ≤ looser radius (about 16); sharpness score for the keeper
  └─ cache: every hash written to the cache table; the next scan reuses rows whose path, size and date
     changed are unchanged
```

All I/O on `Dispatchers.IO`, at most **4** files at once (rule 4), cancellable between files, progress per phase. Nothing runs unless the user starts it (rule 1).

### 6.3 Clustering

Pairs within the radius define a graph. Plain connected components chain (A~B, B~C, A≁C); both reference apps avoid that greedily but in an arbitrary order. Ours: **best-first star clustering**: take the best remaining photo (by the keeper rules), make it the keeper, add every remaining photo within the radius of it (one index query), repeat. Deterministic, order-independent of file paths, and every member is within the radius of the photo it is compared against on screen.

### 6.4 Keeper rules

An ordered list like SD Maid's, with ImageToolbox's quality criterion added and our defaults:

1. Exact over similar (cluster level).
2. Preferred folders (user list, e.g. `DCIM/Camera`).
3. **More pixels** (similar/burst groups).
4. **Sharper** (burst groups).
5. Larger file.
6. Shallower folder; primary storage over SD card.
7. Older date (the original usually came first).

Never more than every copy but one is proposed for deletion; deleting a whole group needs an explicit action and its own confirmation.

### 6.5 Data

| Table (Room, database version 4) | Columns | Notes |
|---|---|---|
| `file_hash` | `path` (key), `size`, `modified`, `sampleSha256`, `fullSha256`, `phash`, `phashMirror`, `quality`, `width`, `height`, `sharpness`, `source`, `algorithmVersion` | A row is valid while size and date changed match; `algorithmVersion` invalidates all similar hashes when the algorithm changes. Migration 3 → 4 with its exported schema (CLAUDE.md pitfall). Cleaned of paths that no longer exist at the end of a scan. |

Results of the last scan are kept in memory and recomputed from the cache in a second (no table for them in v1): reopening the tool after the process died re-runs the scan, which reads nothing new.

### 6.6 Modules

| Module | Contents | Why |
|---|---|---|
| `:core:dedup` (new, `photo.kmp.library`, pure Kotlin) | `PHash64`, `QualityGate`, `MultiIndex`, `Clustering`, `KeeperRules`, `ExactStages` (logic with a fake reader), models | Most of the logic and most tests, like `:core:session` |
| `:core:data` | `file_hash` table and DAO, `HashCache`, Android readers (sample/full hash, image source) | Owns the database and file access already |
| `:feature:dedup` (new, `photo.kmp.compose`) | Scope and options, scan progress, results, group detail, its settings page, ViewModels, `*Route`s | One feature module per tool; features never depend on each other |

Created with the `add-module` skill, each only when its first user exists (step 2 / step 6).

### 6.7 Performance and battery budget

| Rule (`project.md` §5.6) | How |
|---|---|
| 1 No background work | Scan only while the user waits on the screen; cancel on leaving (owner decision §9 for a foreground service) |
| 2 System index first | MediaStore listing; system thumbnails as the hash source |
| 3 Cache | `file_hash` table |
| 4 ≤ 4 workers | One semaphore for all hashing and decoding |
| 5 Decode at display size | Hash source 256 px; result thumbnails via `thumbnailModel` |
| 6 Batched writes | Cache rows written in transactions of a few hundred |
| 7 Graphics layer | Result screens are lists of thumbnails, no per-frame state |

---

## 7. UI and UX

Same visual language as the organizer (home card shape, top bars, Material 3 roles, stateless screens with `*TestTags`).

1. **Home card** "Deduplicator": "Scan" first; after a scan "42 sets · 310 MB" (spec §4.1).
2. **Start screen:** scope (the picker's folder step reused: folders and files, or "All photos and videos"), detection (Exact · Similar · Burst, chips; exact always on), "Videos too" (exact only), Start.
3. **Scanning:** phase ("Comparing sizes", "Checking 1,204 files", "Finding similar photos"), a determinate bar per phase, files done / total, Cancel. A rescan says "Using 18,300 saved results" so the user sees why it is fast.
4. **Results:** a summary ("Exact 31 sets · Similar 9 · Bursts 6 · frees 310 MB"); a list of sets, each a row of thumbnails with the keeper first (star badge) and the others marked with a trash badge; a sensitivity slider for similar sets that **regroups at once** from the cache (ImageToolbox's best idea); a group toggle by folder (SD Maid's directory view).
5. **Set detail:** large previews side by side or in a pager with pinch zoom (reuse `FullScreenViewer`), per photo: resolution, size, date, folder, sharpness for bursts; tap a photo to keep it instead, long-press to keep both.
6. **Apply:** one button "Delete 120 · frees 310 MB", confirmation that names the counts, progress, failures listed with retry (the organizer's `ApplyState` pattern). No recycle bin exists (owner, `project.md` §2): the confirmation says deletion is permanent.
7. Empty states: "No duplicates found" with what was scanned; errors (unreadable files) in a sheet like ImageToolbox's.

Each screen is designed with the `ui-consistency` skills (finding-patterns → planning → implementing → verifying) and Roborazzi screenshots, as the organizer's were.

---

## 8. Implementation steps

One step = one commit, each through `scripts/verify.sh`. Tests first for every piece of logic; each new test seen failing (or a mutation check).

**Milestone 6 — exact duplicates**

| # | Step | Tests / proof |
|---|---|---|
| 1 | **Spike** (no app code): a JVM harness in the scratchpad compares pHash-64 (median), SD Maid's pHash-121, dHash-64 and PDQ-256 on the owner's sample photos and generated variants (resize to 1600 px, JPEG 70, WhatsApp-like copy, crop 5 %, mirror, brightness ±10 %) and unrelated photos: distance distributions, false matches at each radius, time per image. Result and the chosen hash and radius recorded in `docs/performance.md` and here. | Numbers, not code |
| 2 | `:core:dedup` module (`add-module`); `ExactStages`: size groups → sample hash → full hash over a `ContentReader` interface | Fake reader counts bytes read: unique sizes read 0 bytes; equal-size files differing at the start read 32 KiB each; identical files read fully once |
| 3 | Android reader in `:core:data` (sample: first + last 16 KiB; full SHA-256 streaming 64 KiB buffers), errors per file | Real temp files: equal-size different files, identical files, a file shorter than 32 KiB, unreadable file |
| 4 | `HashCache`: `file_hash` table, DAO, migration 3 → 4, exported schema | `DatabaseMigrationTest` 3 → 4; cache hit / invalidation on size or date change / version change |
| 5 | `DedupScanner` (exact): MediaStore scope → stages with the cache, ≤ 4 at once, cancel, progress phases | Second scan of an unchanged set reads 0 bytes; cancel stops between files; progress reaches the end |
| 6 | `:feature:dedup` module; start screen and scanning screen, `DedupRoute`, navigation from the home card (replaces the placeholder) | Screen tests + `AppNavigationTest` through the real route; screenshots looked at |
| 7 | Results list + set detail (exact sets), keeper rules (exact subset), keep-another, never-all guard | `KeeperRules` unit tests; screen tests; guard test (a set can never have every copy marked) |
| 8 | Apply: delete through `FileOperations`, progress, failures, retry, media index, results updated | Like `ApplyTest`: deleted files gone, keeper kept, failure kept and retried |
| — | Docs, `handoff.md` device checklist for exact mode; benchmark APK size and `classes.dex` | — |

**Milestone 7 — similar photos and bursts**

| # | Step | Tests / proof |
|---|---|---|
| 9 | `PHash64` (+ mirror, quality) in `:core:dedup`; image source in `:core:data` (system thumbnail 256 px / decoded file with EXIF rotation; source recorded) | Known vectors: identical → 0; resized and recompressed variants (generated in the test) ≤ radius; unrelated > radius; mirror detected; near-blank rejected; EXIF thumbnail never used (fake MediaStore, as `MediaThumbnailsTest`) |
| 10 | `MultiIndex` radius search | Property test: same pairs as brute force on random and clustered hashes; timing on 20,000 real-like hashes recorded |
| 11 | Best-first clustering, aspect gate, merge with exact groups | Deterministic for any input order; every member within radius of its keeper; exact copies not repeated in similar sets |
| 12 | Burst mode: time windows, looser radius, sharpness (Laplacian variance on the hash source) | Window edges; sharpest chosen; a burst never merged with a photo minutes later |
| 13 | Similar and burst in the UI: chips, sensitivity slider regrouping without rescanning, folder view, metadata in the detail | Screen tests; regrouping does not touch the reader (fake counts 0) |
| 14 | Deduplicator settings page in its module (defaults, keeper order with drag, preferred folders, minimum size, burst window) | Settings round-trip like `SwiperSettingsTest` |
| 15 | Home card summary of the last scan | Screen test, screenshot |
| 16 | Performance pass (`performance` skill), docs, device checklist | `docs/performance.md` |

Rough size: milestone 6 is comparable to the organizer's review + apply; milestone 7 to the swipe screen's tray work.

---

## 9. Decisions for the owner

Before step 1:

1. **Sample photos for the spike**: 50–200 photos with real duplicates (WhatsApp copies, edits, bursts, screenshots), or permission to generate variants of a few free test images only. Real photos give the trustworthy threshold.
2. **Deleting without a recycle bin**: the deduplicator deletes many files at once. Options: (a) permanent delete with a clear confirmation (as the organizer); (b) build the recycle bin first (spec §4.10 calls it "the only safety net"); (c) "move to a folder" instead of delete for this tool.
3. **Long scans**: (a) only while the screen is open (no new permission; resumable through the cache); (b) a foreground service with a notification (needs `FOREGROUND_SERVICE` permissions and a listing change).
4. **Scope default**: all photos and videos, or a picked selection first.
5. **Similar videos**: leave out (recommended; exact video duplicates are found), or plan it later.

Defaults proposed if no answer: 1 → generated variants plus any photos the owner adds later; 2 → (a); 3 → (a); 4 → picked selection with an "All photos" shortcut; 5 → leave out.

---

## 10. Risks, what is not verified, spikes

| Item | Status | What to do |
|---|---|---|
| Thumbnail-based hash quality (system thumbnails may be cropped or scaled differently per device) | **Not verified** (`project.md` spike b) | Step 1 off device; on a device in the step 16 check |
| Thresholds (radius 8 of 64, burst 16, window 3 s) | Proposed from the literature and the reference apps | Step 1 decides |
| Multi-index gain on real hashes | Simulated on random hashes only (34×) | Step 10 measures |
| SHA-256 speed on a phone | Hardware-accelerated on ARMv8; storage reads dominate (`project.md` §3.4) | Measure in step 16 |
| Reading MediaStore `datetaken` for bursts (milliseconds; some apps write seconds only) | Not verified | Step 12 falls back to whole seconds |
| HEIC decoding before Android 9 | Platform limit | System thumbnail path on 10+; on 8–9 such photos are exact-only (stated in the UI) |
| Licences | SD Maid GPL-3.0, ImageToolbox Apache-2.0, both compatible with our GPL-3.0 | We write our own code; if code is ever copied, keep its copyright header and note it |

---

## 11. Sources

Code (read 2026-11-26): `d4rken-org/sdmaid-se` `fa8356b`, `app-tool-deduplicator`; `T8RIN/ImageToolbox` `ec43447`, `feature/duplicate-finder` (both shallow clones; nothing built or run).

- PDQ: [ThreatExchange PDQ README](https://github.com/facebook/ThreatExchange/tree/main/pdq) (match ≤ 31, quality ≤ 49 discarded, BSD); [PDQ & TMK + PDQF, a test drive (arXiv 1912.07745)](https://arxiv.org/pdf/1912.07745); [vPDQ](https://github.com/facebook/ThreatExchange/tree/main/vpdq).
- Hash comparisons: [Needle in a haystack, fast: benchmarking image perceptual similarity at scale (arXiv 2206.00282)](https://arxiv.org/pdf/2206.00282); [Robustness of practical perceptual hashing algorithms (arXiv 2406.00918)](https://arxiv.org/html/2406.00918v2); [JImageHash: hashing algorithms](https://github.com/KilianB/JImageHash/wiki/Hashing-Algorithms).
- Duplicate finders: [fclones (stages: size, prefix, suffix, full)](https://github.com/pkolaczk/fclones); [yadf](https://docs.rs/crate/yadf/0.12.3/source/README.md); [Czkawka instructions (hash types, cache per hash, sizes)](https://qarmin.github.io/czkawka/instructions/Instruction.html); [Czkawka releases (flip/rotation matching)](https://github.com/qarmin/czkawka/releases).
- Hamming search: [Fast exact search in Hamming space with multi-index hashing (Norouzi, Punjani, Fleet)](https://www.cs.toronto.edu/~fleet/research/Papers/MIH-pami2014.pdf); [mih-rs](https://lib.rs/crates/mih-rs); [BK-tree on 64-bit integers (Go)](https://beta.pkg.go.dev/github.com/agatan/bktree).
- Bursts: [digiKam burst grouping review](https://phabricator.kde.org/D16723); [ExifTool forum on sub-second times](https://exiftool.org/forum/index.php?msg=73331); [Panasonic burst sequence numbers](https://www.uniquephoto.com/community/qa/can-exif-identify-which-panasonic-burst-or-bracket-sequence-a-photo-belongs-to).
- Sharpness: [Blur detection with the variance of the Laplacian](https://pyimagesearch.com/2015/09/07/blur-detection-with-opencv/).
- F-Droid: [Inclusion Policy](https://f-droid.org/en/docs/Inclusion_Policy/) (binaries from source; no downloads of executable files without consent; model files not addressed).

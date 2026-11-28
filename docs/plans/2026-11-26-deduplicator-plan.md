# Deduplicator — analysis of two reference apps and implementation plan

**Status:** plan only, nothing built (2026-11-26, branch `claude/deduplicator-plan`); **reviewed 2026-11-27** (§12; owner's answers and the similar-photo method with its test in §9 and §13; §12: the hash source, the index, burst dates, edited copies, rotations, safety at Apply and the UI flow changed; §5–§10 updated to match). Milestones 6 (exact) and 7 (similar + burst) of [`project.md`](../../project.md) §9; spec §3.3–3.4, §4.8, performance rules §5.6.

**Read this first if you are a new session:** §1 is the answer in one page; §2–§3 explain how the two reference apps work (read only if you change an algorithm); §6 is the design we build; §7 the screens; §8 is the step list, one step per commit; §9 lists what the owner must decide before step 1; §12 says what the 2026-11-27 review changed and why.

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
- [12. Review 2026-11-27](#12-review-2026-11-27)
- [13. Similar photos: method, test, screens, settings](#13-similar-photos-method-test-screens-settings)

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
| What both miss | A **hash cache** (rescans touch only new files), a **partial-content hash** stage before full hashing, a **pair list** computed once so the sensitivity can change instantly at any setting, **burst grouping** by time, **edited copies** found by their identical capture time (dupeGuru's EXIF-timestamp idea), **rotated and mirrored** copies from the same DCT (all 8 orientations, no extra decode), a **sharpness** score for choosing the keeper, a consistent **hash source**, free metadata from MediaStore (size in pixels, rotation, duration, change counter), "**not duplicates**" remembered between scans, a re-check of every file just before deleting. |
| Our plan | A pure-Kotlin `:core:dedup` module (hashes, pair search, clustering, keeper rules) and a `:feature:dedup` screen; scan from MediaStore like the organizer; exact = size → 2 × 16 KiB sample hash → full SHA-256; similar = 64-bit pHash from **our own decode of the file** (never a system or EXIF thumbnail, §12 R1), quality gate, all pairs within the largest offered radius found once, best-first clustering per chosen radius, plus same-capture-time candidates; burst = time window on the **real** date taken + looser threshold + sharpness keeper; exact sets pre-marked, similar and burst sets only suggested; every file re-checked at Apply; applied through the existing `FileOperations`, never all copies. 17 steps, §8. |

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

**2026-11-27 re-run (§12 R2):** the 7-block table above is the simple pigeonhole form (r + 1 blocks), which must be rebuilt for every radius and degrades as the radius grows. Same 20,000 hashes, other seed, "share of all pairs" compared:

| Radius | Pigeonhole, r + 1 blocks | 4 blocks of 16 bits, each probed within ⌊r/4⌋ bits (Norouzi's form) | Pairs found |
|---|---|---|---|
| 6 | 1.36 % | 0.10 % (68 probes per query) | 2,091 |
| 8 (the planned default) | 6.82 % | 0.83 % (548 probes) | 2,103 |
| 12 | — | 4.19 % (2,788 probes) | 2,151 |
| 16 (the slider's end) | — (17 blocks of 3–4 bits: useless) | 14.5 % (10,068 probes: as costly as all pairs) | 9,886 |

A "clustered" set (hashes drawn around 400 look-alike centres) gave the same shares at radius 6. Conclusion: an index pays off only at small radii; at the largest radius the plain all-pairs loop is as cheap and far simpler. §6.3 now finds all pairs once at the largest radius and lets the slider filter them.

---

## 5. Methods both apps miss

| Method | What it gives | Evidence | Use here |
|---|---|---|---|
| **Hash cache** keyed by path + size + date changed (+ algorithm version) | A rescan reads only new or changed files | Czkawka keeps one cache per hash type; our own `project.md` §3.4 | **Yes, step 4.** The biggest battery saving available. |
| **Sample hash stage**: hash a small block at the start and end before the full hash | Files of equal size that differ are told apart after 32 KiB instead of their whole length | fclones (size → prefix → suffix → full), yadf | **Yes, steps 2–3.** Photos of equal size almost always differ in their first block (EXIF, quantisation tables). |
| **Multi-index hashing** (Norouzi et al.) | Exact radius search in Hamming space without all pairs | MIH paper: often > 100× faster than a linear scan on 64-bit codes; mih-rs: 19–94× | **Only if measured necessary** (2026-11-27, §4.3 re-run): the gain vanishes at radius 16. v1 finds all pairs once with a chunked all-pairs loop (≤ 4 workers); the 4 × 16-bit form is step 10's fallback for libraries where that loop takes over a second. |
| **BK-tree** | Radius search, any metric | Good only for small radii; slower than linear at radius 32 (Go benchmark) | No: the simulation shows little gain at 64 bits. |
| **PDQ** (Meta) | 256-bit DCT hash from 64×64 with a **median** threshold and a **quality score** (0–100); recommended match ≤ 31 bits, discard quality ≤ 49; BSD licence | ThreatExchange README; arXiv 1912.07745 | **Evaluate in the spike** (step 1). 4 `Long`s per hash, more robust than 64-bit pHash; its quality score is a principled near-blank filter. Our first choice stays 64-bit pHash (fits a `Long`, simple index) unless the spike shows PDQ clearly better on real photos. |
| **pHash with median threshold** (classic pHash) | Bits balanced 50/50, more stable distances than SD Maid's mean threshold | Literature on pHash; PDQ uses median for this reason | **Yes** (step 9). |
| **Rotations and mirrors from the same DCT** | Mirrored copies (selfies, flipped edits) and copies an editor rotated in its pixels: a left-right mirror multiplies column k of the DCT by (−1)ᵏ, an up-down flip row k, 180° both, 90° is the transpose of the mirrored block, so all 8 orientations come from one decode | DCT symmetry, checked numerically 2026-11-27 (32 × 32, all four identities exact); Czkawka added flip/rotation matching | **Yes, an option, off by default** (step 9): 8 queries per photo raise false matches. With the median threshold the variants are computed at hash time from the coefficients (store 8 `Long`s); with a sign threshold they would be bit permutations of one `Long`: the spike compares the two. |
| **Same capture time** (dupeGuru's "EXIF timestamp" scan) | Edited copies (crop, filter, re-export) keep the original's `DateTimeOriginal` while their pixels move too far for a hash radius | dupeGuru Picture mode offers Contents and EXIF Timestamp scans | **Yes** (step 11): photos with a *real* date taken equal to the millisecond (to the second when the milliseconds are 0) become candidates in any folder, accepted at the burst radius with the aspect gate relaxed (crops). Sorting by date: no I/O. |
| **MediaStore's own columns** | Width, height, orientation (Android 10+), duration, MIME type and, on Android 11+, `GENERATION_MODIFIED` (a counter that rises on every change, more reliable than the date) come with the listing | Android `MediaStore.MediaColumns` reference | **Yes** (steps 4, 5, 11): aspect gate and "more pixels" without opening a file; the generation number in the cache key. |
| **"Not duplicates" remembered** | A false match dismissed once never returns on a rescan | SD Maid's exclusions (paths); ours per pair | **Yes** (step 14). |
| **Burst grouping by time** | Bursts and near-identical shots taken seconds apart, compared with a looser threshold only among themselves (cheap, few false matches) | siegu (time window + pHash); digiKam (time + name); EXIF sub-seconds and maker-note sequence numbers are unreliable across cameras | **Yes, milestone 7** (step 12), using MediaStore's `datetaken` (milliseconds) plus same folder — the **raw** column only: `AndroidMediaLibrary.scan` replaces a missing date taken with the date changed (seconds), and files copied or restored together share that second (§12 R4). |
| **Sharpness score** (variance of the Laplacian) for the keeper | Picks the sharpest frame of a burst | Standard focus measure; reliable *within* a group of the same scene, not as an absolute threshold | **Yes** for burst and similar groups (step 12). |
| **Aspect-ratio gate** (from ImageToolbox) | Avoids matching a crop to its original by accident | ImageToolbox | **Yes**, in similar mode. |
| **One hash source per scan** | Two copies hash alike regardless of which has an EXIF thumbnail | Our own thumbnail pipeline (`MediaThumbnail.kt`) mixes three sources; EXIF thumbnails can be letter-boxed. **2026-11-27:** Android's own thumbnails are no fixed source either: `ThumbnailUtils.createImageThumbnail` (AOSP, Android 10 and 14) decodes the EXIF thumbnail whenever the file has one, at any size, and MediaProvider asks for half the screen's short edge (differs per phone) | **Yes** (step 9): hash **our own decode of the file** (`ImageDecoder` on Android 9+, which applies EXIF rotation itself; `BitmapFactory` + `ExifInterface` on 8), never an EXIF or system thumbnail; record the source in the cache. |
| **Learned embeddings** (CLIP/MobileNet-type) | Finds "same scene, different shot" better than any hash | Benchmark study arXiv 2206.00282: SimCLR features and dHash both strong | **No** for now: needs a model file in the repository (our no-binaries rule) or a download (no `INTERNET`); F-Droid's policy does not address model files. Revisit only if the owner wants it. |
| **Video: vPDQ / frame hashes** | Similar videos | ThreatExchange vPDQ; SD Maid's media sleuth | **Later**: exact video duplicates are covered by the checksum; similar video is the most battery-hungry feature. If wanted, a cheap first form: equal duration (MediaStore, ±0.5 s with overlapping buckets, not SD Maid's hard 5 s edges) + aspect gate + pHash of one frame at 50 % — no audio decode. |

---

## 6. Our design

### 6.1 Scope

- **Input:** like a session: folders and files picked with the existing picker (`NewSessionScreen` sources step), or "all photos and videos". Items come from **MediaStore** (`AndroidMediaLibrary.scan`, already returns path, size, dates, type; the dedup listing adds width, height, orientation, duration, MIME type, the raw date taken and, on Android 11+, the generation number), so no file is opened to list them; the same `.nomedia` rule as the organizer by default. **Hidden folders** (owner decision §9.6): WhatsApp keeps the copies a user *sent* in a `Sent` folder hidden from galleries, so MediaStore never lists them, yet they are among the most common duplicates; an option "Include hidden folders" would walk only the picked folders with the file system (the picker's `list` already does, one `stat` per file) and read width and height from the decode.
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
       4. hash source: the file itself, decoded by us at ≥ 256 px on its short side (power-of-two sample,
          so a JPEG is decoded at 1/8 scale by the codec) with EXIF rotation applied; never an EXIF or a
          system thumbnail (both vary between copies of one photo, §12 R1)
       5. pHash-64: 32×32 grey → DCT → 8×8 low frequencies without DC → median threshold → Long
          (+ the 7 other orientations if that option is on, + quality = AC variance, + sharpness)
       6. quality gate: near-blank images skipped
       7. pairs: all pairs within the LARGEST offered radius, found once (chunked all-pairs loop, ≤ 4 workers;
          an index only if measured necessary, step 10); aspect gate 8 % from MediaStore's width/height
          (orientation-independent when rotations are on); stricter radius for screenshots (§12 R6)
       8. extra candidates: same real capture time in any folder (edited copies), accepted at the burst radius
       9. per chosen sensitivity: keep pairs ≤ radius → best-first clustering (below); a slider move redoes
          only this step (no hash comparisons, no I/O)
  └─ burst (photos)
      10. sort by the RAW date taken (files without one take no part); windows of photos ≤ N s apart in
          the same folder (default 3 s)
      11. inside a window only: pHash distance ≤ looser radius (about 16); sharpness for the keeper
  └─ cache: every hash written to the cache table; the next scan reuses rows whose path, size, date changed,
     orientation and (Android 11+) generation number are unchanged and whose MediaStore version is the same
```

All I/O on `Dispatchers.IO`, at most **4** files at once (rule 4), cancellable between files, progress per phase. Nothing runs unless the user starts it (rule 1).

### 6.3 Clustering

Pairs within the radius define a graph. Plain connected components chain (A~B, B~C, A≁C); both reference apps avoid that greedily but in an arbitrary order. Ours: **best-first star clustering**: take the best remaining photo (by the keeper rules), make it the keeper, add every remaining photo paired with it, repeat. Deterministic, order-independent of file paths, and every member is within the radius of the photo it is compared against on screen.

The pair list (two indices and a distance per pair) is computed once per scan at the largest radius the slider offers and kept in memory: at 20,000 photos the §4.3 re-run found about 10,000 pairs at radius 16 (random hashes; real libraries have more, a few MB at most). Moving the slider filters the list and re-clusters: milliseconds, no hash compared again. Pairs the user marked "not duplicates" are removed from it before clustering.

### 6.4 Keeper rules

An ordered list like SD Maid's, with ImageToolbox's quality criterion added and our defaults:

1. Exact over similar (cluster level).
2. Preferred folders (user list, e.g. `DCIM/Camera`).
3. **More pixels** (similar/burst groups; from MediaStore, no I/O).
4. **Has a real date taken** (similar groups): the camera original keeps its EXIF, a messenger copy usually loses it.
5. **Sharper** (burst groups).
6. Larger file.
7. Shallower folder; primary storage over SD card.
8. Older date (the original usually came first).

Never more than every copy but one is proposed for deletion; deleting a whole group needs an explicit action and its own confirmation.

**Marked or only suggested** (§12 R7): an exact copy is byte for byte the keeper, so deleting it loses only a location; exact sets start with the copies **marked**. A similar or burst photo is a different picture, so those sets start **suggested** (trash outline, not counted in the Delete button) until the user accepts a set or taps "Mark all suggestions".

### 6.5 Data

| Table (Room, database version 4) | Columns | Notes |
|---|---|---|
| `file_hash` | `path` (key), `size`, `modified`, `orientation`, `generation` (null before Android 11), `mediaStoreVersion`, `sampleSha256`, `fullSha256`, `phash`, `phashVariants` (blob of 7 `Long`s, null unless the option was on), `quality`, `width`, `height`, `sharpness`, `source`, `algorithmVersion` | A row is valid while size, date changed, orientation and generation match (the generation catches an editor that restores the old date; a changed MediaStore version resets generations, so they are then ignored); `algorithmVersion` invalidates all similar hashes when the algorithm changes. Migration 3 → 4 with its exported schema (CLAUDE.md pitfall). Cleaned of paths that no longer exist at the end of a scan. A move by our own Apply renames the row's path instead of dropping it. |
| `not_duplicate` | `sizeA`, `phashA`, `sizeB`, `phashB` (ordered pair, key) | "Not duplicates" on a similar or burst set. Keyed by size + pHash (similar photos have no full SHA-256: it is computed only for size ties), so a dismissed pair stays dismissed after a move or rename. |

Results of the last scan are kept in memory and recomputed from the cache in a second (no table for them in v1): reopening the tool after the process died re-runs the scan, which reads nothing new.

### 6.6 Modules

| Module | Contents | Why |
|---|---|---|
| `:core:dedup` (new, `photo.kmp.library`, pure Kotlin) | `PHash64` (+ orientations), `QualityGate`, `PairSearch` (all pairs ≤ radius; an index behind the same interface only if step 10 needs one), `Clustering`, `KeeperRules`, `ExactStages` (logic with a fake reader), `ApplyCheck` (§12 R8), models | Most of the logic and most tests, like `:core:session` |
| `:core:data` | `file_hash` and `not_duplicate` tables and DAOs, `HashCache`, Android readers (sample/full hash, image source = our own decode), the dedup listing (extra MediaStore columns) | Owns the database and file access already. The organizer's `MediaThumbnail` (in `:feature:organizer`) is **not** reused for hashing: it is a display pipeline and a feature module (§12 R1) |
| `:feature:dedup` (new, `photo.kmp.compose`) | Scope and options, scan progress, results, group detail, its settings page, ViewModels, `*Route`s | One feature module per tool; features never depend on each other |

Created with the `add-module` skill, each only when its first user exists (step 2 / step 6).

### 6.7 Performance and battery budget

| Rule (`project.md` §5.6) | How |
|---|---|
| 1 No background work | Scan only while the user waits on the screen; cancel on leaving (owner decision §9 for a foreground service) |
| 2 System index first | MediaStore listing, including width, height, orientation, duration and generation (no file opened for them); system thumbnails only for *showing* results — not for hashing (§12 R1: they are no fixed source) |
| 3 Cache | `file_hash` table |
| 4 ≤ 4 workers | One semaphore for all hashing and decoding |
| 5 Decode at display size | Hash source ≥ 256 px with a power-of-two sample (a JPEG at 1/8 scale); decoded once per photo ever (cache); result thumbnails via `thumbnailModel` |
| 6 Batched writes | Cache rows written in transactions of a few hundred |
| 7 Graphics layer | Result screens are lists of thumbnails, no per-frame state |

---

## 7. UI and UX

Same visual language as the organizer (home card shape, top bars, Material 3 roles, stateless screens with `*TestTags`).

1. **Home card** "Deduplicator": "Scan" first; after a scan "42 sets · 310 MB" (spec §4.1).
2. **Start screen:** scope (the picker's folder step reused: folders and files, or "All photos and videos"), what to look for (Exact copies · Similar photos · Bursts, chips; exact always on), "Videos too" (exact only), "Include hidden folders" if the owner wants it (§9.6), Start. One line under the chips says what each finds ("Similar: resized, re-sent and edited copies").
3. **Scanning:** phase ("Comparing sizes", "Checking 1,204 files", "Finding similar photos"), a determinate bar per phase, files done / total, Cancel. A rescan says "Using 18,300 saved results" so the user sees why it is fast. Leaving or Cancel says "Progress is saved": the cache keeps every file finished, so the next scan continues where this one stopped.
4. **Results:** a summary ("Exact 31 sets · Similar 9 · Bursts 6 · frees 310 MB"); filter chips by kind; sort by space freed (default) or date; a list of sets, each a row of thumbnails with the keeper first (star badge) and the others with a trash badge — filled when marked, outlined when only suggested (§6.4); a "Similar" **sensitivity control with four named steps** (Nearly identical · Close · Similar · Loose; radii from the spike) instead of a raw 0–16 number, regrouping at once from the pair list (ImageToolbox's best idea, made instant at every step); a group toggle by folder (SD Maid's directory view); "Mark all suggestions" for similar and burst sets.
5. **Set detail:** large previews in a pager with pinch zoom (reuse `FullScreenViewer`), per photo: resolution, size, date, folder, "no camera data" where the date taken is missing, sharpness for bursts; each photo has a visible **Keep / Delete toggle** (no hidden gestures: long-press already means "select" in the review screen) and a menu item "Keep this one instead"; the last kept photo's toggle is disabled with the reason ("one copy always stays"); **Not duplicates** on similar and burst sets (remembered, §6.5).
6. **Apply:** one button "Delete 120 · frees 310 MB" (counts only marked photos), confirmation that names the counts per kind, progress, failures listed with retry (the organizer's `ApplyState` pattern). Every file is re-checked just before it is deleted (§12 R8); files changed since the scan are skipped and listed ("changed since the scan: scan again"). No recycle bin exists (owner, `project.md` §2): the confirmation says deletion is permanent, and for similar and burst photos it says they are not identical copies.
7. Empty states: "No duplicates found" with what was scanned; errors (unreadable files) in a sheet like ImageToolbox's; HEIC photos on Android 8 counted as "checked for exact copies only".
8. **Later, our own idea:** "Sort in the swiper" on a burst or similar set opens it as an organizer session (decide photo by photo with the gestures the app is built around). `:app` builds the session from the paths; the features stay independent.

Each screen is designed with the `ui-consistency` skills (finding-patterns → planning → implementing → verifying) and Roborazzi screenshots, as the organizer's were.

---

## 8. Implementation steps

One step = one commit, each through `scripts/verify.sh`. Tests first for every piece of logic; each new test seen failing (or a mutation check).

**Milestone 6 — exact duplicates**

| # | Step | Tests / proof |
|---|---|---|
| 1 | **Spike** (no app code): a JVM harness in the scratchpad compares pHash-64 (median and sign thresholds), SD Maid's pHash-121, dHash-64 and PDQ-256 on the owner's sample photos and generated variants (resize to 1600 px, JPEG 70, WhatsApp-like copy without EXIF, crop 5 %, mirror, rotated pixels, brightness ±10 %, a filter) and unrelated photos: distance distributions, false matches at each radius, time per image. Also: the hash of a 160 × 120 letter-boxed EXIF thumbnail against the full decode (shows R1's size), screenshots of the same app against each other (R6), same-capture-time candidates on the samples (R5). Result: the chosen hash, the four named sensitivity radii, the burst radius and the screenshot radius, recorded in `docs/performance.md` and here. | Numbers, not code |
| 2 | `:core:dedup` module (`add-module`); `ExactStages`: size groups → sample hash → full hash over a `ContentReader` interface | Fake reader counts bytes read: unique sizes read 0 bytes; equal-size files differing at the start read 32 KiB each; identical files read fully once |
| 3 | Android reader in `:core:data` (sample: first + last 16 KiB; full SHA-256 streaming 64 KiB buffers), errors per file | Real temp files: equal-size different files, identical files, a file shorter than 32 KiB, unreadable file |
| 4 | `HashCache`: `file_hash` table (with orientation, generation, MediaStore version), DAO, migration 3 → 4, exported schema; path renamed on our own moves | `DatabaseMigrationTest` 3 → 4; cache hit / invalidation on size, date, orientation or generation change / algorithm version change; generations ignored after a MediaStore version change |
| 5 | Dedup listing (MediaStore with width, height, orientation, duration, MIME type, raw date taken, generation) and `DedupScanner` (exact): scope → stages with the cache, ≤ 4 at once, cancel, progress phases | Second scan of an unchanged set reads 0 bytes; cancel stops between files and the next scan skips what was finished; progress reaches the end; a missing date taken stays missing (fake MediaStore) |
| 6 | `:feature:dedup` module; start screen and scanning screen, `DedupRoute`, navigation from the home card (replaces the placeholder) | Screen tests + `AppNavigationTest` through the real route; screenshots looked at |
| 7 | Results list + set detail (exact sets), keeper rules (exact subset), Keep / Delete toggles, "Keep this one instead", never-all guard | `KeeperRules` unit tests; screen tests; guard test (a set can never have every copy marked, whatever is tapped) |
| 8 | Apply: `ApplyCheck` (R8) then delete through `FileOperations`, progress, failures, retry, media index, results updated | Like `ApplyTest`: deleted files gone, keeper kept, failure kept and retried; a file changed after the scan is skipped and listed; a keeper that is gone or changed stops its set; two paths of one file (`isSameFile`, the 2026-11-26 case-spelling bug) never delete it |
| — | Docs, `handoff.md` device checklist for exact mode; benchmark APK size and `classes.dex` | — |

**Milestone 7 — similar photos and bursts**

| # | Step | Tests / proof |
|---|---|---|
| 9 | `PHash64` (+ 7 orientations, quality, sharpness) in `:core:dedup`; image source in `:core:data` (our own decode: `ImageDecoder` on 9+, `BitmapFactory` + `ExifInterface` on 8; ≥ 256 px, power-of-two sample; source recorded) | Known vectors: identical → 0; resized and recompressed variants (generated in the test) ≤ radius; unrelated > radius; each orientation variant equals the hash of the turned image; near-blank rejected; a file with an EXIF thumbnail of another picture hashes as its pixels (the thumbnail is never read) |
| 10 | `PairSearch`: all pairs within the largest radius, chunked over ≤ 4 workers, cancellable; time on 20,000 and 50,000 hashes recorded; a 4 × 16-bit multi-index behind the same interface **only if** that is over 1 s on the benchmark APK | Property test: the pair list equals a naive double loop on random and clustered hashes (and the index's, if built) |
| 11 | Best-first clustering per radius from the pair list, aspect gate from MediaStore sizes (orientation-independent with rotations on), screenshot radius, same-capture-time candidates, merge with exact groups | Deterministic for any input order; every member within radius of its keeper; exact copies not repeated in similar sets; an edited copy with the same date taken is found beyond the similar radius; a crop passes, a different photo of the same second in another folder at distance > burst radius does not |
| 12 | Burst mode: time windows on the raw date taken, looser radius, sharpness (Laplacian variance on the hash source) | Window edges; sharpest chosen; a burst never merged with a photo minutes later; files without a date taken (copied in the same second) never form a burst |
| 12a | (If §13.3 is approved) detail check: ORB keypoints + RANSAC in `:core:dedup`, run on candidate pairs only, verdicts cached per pair; "Same scene" replaces "Bursts" in the UI | Known pairs: crops, tilts, view changes confirmed; unrelated photos rejected; a cached verdict is not recomputed (fake counts 0); time per pair on the benchmark APK recorded |
| 13 | Similar and burst in the UI: chips, four named sensitivity steps regrouping without rescanning, marked vs suggested, "Mark all suggestions", folder view, metadata in the detail | Screen tests; a step change does not touch the reader (fake counts 0); the Delete button counts only marked photos |
| 14 | "Not duplicates": `not_duplicate` table (migration 4 → 5), button on similar and burst sets, pairs removed before clustering | Migration test; a dismissed pair is gone after a rescan and after a move |
| 15 | Deduplicator settings page in its module (defaults, keeper order with drag, preferred folders, minimum size, burst window, rotated and mirrored copies, hidden folders if §9.6) | Settings round-trip like `SwiperSettingsTest` |
| 16 | Home card summary of the last scan | Screen test, screenshot |
| 17 | Performance pass (`performance` skill), docs, device checklist (decode time per photo at 1/8 scale, a first scan of 5,000 photos, battery over it, a rescan) | `docs/performance.md` |

Rough size: milestone 6 is comparable to the organizer's review + apply; milestone 7 to the swipe screen's tray work.

---

## 9. Decisions for the owner

Before step 1:

1. **Sample photos for the spike**: 50–200 photos with real duplicates (WhatsApp copies, edits, bursts, screenshots), or permission to generate variants of a few free test images only. Real photos give the trustworthy threshold.
2. **Deleting without a recycle bin**: the deduplicator deletes many files at once. Options: (a) permanent delete with a clear confirmation (as the organizer); (b) build the recycle bin first (spec §4.10 calls it "the only safety net"); (c) "move to a folder" instead of delete for this tool; (d) **(a) for exact copies, (b) or (c) for similar and burst photos** — added 2026-11-27: deleting an exact copy loses nothing but its location (the keeper is the same bytes, re-checked at Apply), deleting a similar photo loses a different picture.
3. **Long scans**: (a) only while the screen is open (no new permission; resumable through the cache); (b) a foreground service with a notification (needs `FOREGROUND_SERVICE` permissions and a listing change).
4. **Scope default**: all photos and videos, or a picked selection first.
5. **Similar videos**: leave out (recommended; exact video duplicates are found), or plan it later (cheap form in §5).
6. **Hidden folders** (2026-11-27): include folders with `.nomedia` (WhatsApp's `Sent` copies) through an option that walks the picked folders, or keep the organizer's rule (MediaStore only).
7. **Similar sets marked or suggested** (2026-11-27): start similar and burst sets only suggested (recommended, §6.4), or marked like exact sets (ImageToolbox's "select all except best").
8. **Rotated and mirrored copies** (2026-11-27): an option, off by default (recommended), on by default, or left out.

Defaults proposed if no answer: 1 → generated variants plus any photos the owner adds later; 2 → (d) with (c) until a recycle bin exists; 3 → (a); 4 → picked selection with an "All photos" shortcut; 5 → leave out; 6 → the option, off by default; 7 → suggested; 8 → an option, off.

**Owner's answers, 2026-11-27:**
- 6 → **include hidden folders, all WhatsApp folders included**: the option exists and is **on** by default.
- 7 → **suggestions**: similar and same-scene sets start suggested; the user goes through them and chooses what to keep. Photos in a set sorted best quality first (§13.4 on why not by file size alone).
- 8 → **rotated and mirrored copies: an option, off by default**, switchable in the settings.
- New: a **comprehensive settings page** whose every option works (§13.5 lists them; step 15).
- Answered later the same day: 1 → the owner tests with their photos later; 2 → **permanent delete**, with a **5-second countdown and Undo** after the confirmation (recycle bin later); 3 → **scans only while the screen is open**, no notification; 4 → picked selection; 5 → no similar videos; §13.3 → **"Same scene"** replaces Bursts and the **ORB detail check** is built, efficiently; **several deduplicator sessions** like Swipe & Organize. Build order: [`2026-11-27-deduplicator-implementation.md`](2026-11-27-deduplicator-implementation.md).

---

## 10. Risks, what is not verified, spikes

| Item | Status | What to do |
|---|---|---|
| Thumbnail-based hash quality (`project.md` spike b) | **Answered 2026-11-27 from AOSP source**: system thumbnails come from the EXIF thumbnail when one exists and their size depends on the screen, so they are not used for hashing (§12 R1) | — |
| Cost of our own decode (whole file read and entropy-decoded even at 1/8 scale) | **Not measured**: the price of R1, paid once per photo thanks to the cache | Step 1 times it on the JVM; step 17 on a device |
| Thresholds (radius 8 of 64, burst 16, window 3 s, screenshot radius) | Proposed from the literature and the reference apps | Step 1 decides |
| Screenshots of one app matching each other (shared layout dominates the low frequencies) | Hypothesis, not measured | Step 1 measures; stricter radius or leave screenshots out of Similar |
| All-pairs time at the largest radius | 2 × 10⁸ comparisons at 20,000 photos, 1.25 × 10⁹ at 50,000 (counted, not timed) | Step 10 times it; index only if needed |
| SHA-256 speed on a phone | Hardware-accelerated on ARMv8; storage reads dominate (`project.md` §3.4) | Measure in step 17 |
| Reading MediaStore `datetaken` for bursts (milliseconds; some apps write seconds only) | Not verified | Step 12 falls back to whole seconds |
| Same-capture-time candidates (edited copies) | Idea from dupeGuru, not measured; a burst shot within one second has equal times too | Step 1 on samples; inside one folder bursts take precedence |
| WhatsApp `Sent` copies hidden by `.nomedia` | From user reports and a browser bug report, not checked on a phone | Device check before building §9.6 |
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
- Added 2026-11-27: AOSP [`ThumbnailUtils.java`](https://github.com/aosp-mirror/platform_frameworks_base/blob/android14-release/media/java/android/media/ThumbnailUtils.java) (`createImageThumbnail`: EXIF thumbnail first, no size check; Android 10 identical but for AVIF) and [`MediaProvider.java`](https://github.com/aosp-mirror/platform_packages_providers_mediaprovider/blob/android14-release/src/com/android/providers/media/MediaProvider.java) (thumbnail size = half the screen's short edge); [`MediaStore.MediaColumns`](https://developer.android.com/reference/android/provider/MediaStore.MediaColumns) (`GENERATION_MODIFIED`, `MediaStore.getVersion`); dupeGuru Picture mode (Contents = 15 × 15 block averages, EXIF Timestamp scan: [LinuxLinks](https://www.linuxlinks.com/dupeguru-find-duplicate-files/2/), [changelog](https://www.softpedia.com/progChangelog/dupeGuru-Picture-Edition-Changelog-75321.html)); WhatsApp `Sent` folder hidden from galleries ([Mozilla bug 1185907](https://bugzilla.mozilla.org/show_bug.cgi?id=1185907)).

---

## 12. Review 2026-11-27

Owner's ask: critically check the plan's UX flow, accuracy, battery use and methods, add good methods from outside both apps. Checked against our code, AOSP source, documentation and two calculations (scratchpad scripts, not in the repository). Each finding changed the sections named.

| # | Finding | Evidence | Change |
|---|---|---|---|
| R1 | **System thumbnails are no fixed hash source.** Android builds them from the file's EXIF thumbnail whenever one exists (any size, often 160 × 120 and letter-boxed), else from the pixels; their size is half the phone's short screen edge. A camera original (EXIF thumbnail) and its WhatsApp copy (EXIF stripped) would be hashed from different pictures — the most common duplicate pair. | AOSP `ThumbnailUtils.createImageThumbnail`, Android 10 and 14; `MediaProvider` `mThumbSize` | §5, §6.2 step 4, §6.6, §6.7, §8 step 9, §10: hash our own decode of the file, at 1/8 scale for JPEG; thumbnails only for display. Cost: one decode per photo, once (cache). |
| R2 | **The planned index loses its gain at the slider's radii.** The 7-block form exists for radius 6 only; at the default 8 it checks 6.8 % of pairs, at 16 nothing is gained. | §4.3 re-run | §5, §6.2 step 7, §6.3, §8 step 10: all pairs once at the largest radius, kept as a pair list; the slider filters it (instant at every setting). Index only if measured necessary. |
| R3 | **The cache key misses some changes.** `DATE_MODIFIED` is in seconds and some editors restore the old date; a rotation edit can keep the size. | `MediaStore.MediaColumns` docs (`GENERATION_MODIFIED`, Android 11+) | §6.5, §8 step 4: orientation, generation and MediaStore version in the key. |
| R4 | **Bursts would use invented dates.** `AndroidMediaLibrary.scan` puts the date changed where the date taken is missing; files copied or restored together share that second. | `AndroidMediaLibrary.kt` `forEachItem` | §5, §6.2 step 10, §8 steps 5 and 12: the raw date taken only. |
| R5 | **Edited copies are missed** by both apps and by our plan: a crop or filter moves the hash too far, but the date taken stays. | dupeGuru's EXIF Timestamp scan | §5, §6.2 step 8, §8 step 11: same-capture-time candidates. |
| R6 | **Screenshots** of one app share their layout, which dominates a DCT hash's low frequencies (hypothesis). | Reasoning; to measure | §6.2 step 7, §8 step 1, §10. |
| R7 | **Similar is not identical.** Pre-marking every non-keeper in a similar set (ImageToolbox) deletes different pictures in bulk; long-press "keep both" was hidden and clashes with the review's long-press selection. | §2.2; our review screen | §6.4, §7.4–7.6, §9.7: marked vs suggested; visible toggles. |
| R8 | **Nothing re-checked files at Apply.** Results can be hours old (recomputed from the cache); a file may have changed, the keeper may be gone; two spellings of one path (the 2026-11-26 move bug) would make a file its own "duplicate". | `AndroidFileOperations.isSameFile`; `CHANGES.md` 2026-11-26 | §6.6 `ApplyCheck`, §7.6, §8 step 8: size + date of each file and of its keeper re-read just before deleting; `isSameFile` between them; mismatches skipped and listed. |
| R9 | **Free metadata was unused**: width, height, orientation and duration come with the MediaStore listing. | `MediaStore.MediaColumns` | §6.1, §6.4, §8 step 5: aspect gate and "more pixels" with no file opened. |
| R10 | **Rotations come free, not only mirrors.** All 8 orientations are sign flips and a transpose of one DCT block. | Numerical check of the four identities on a 32 × 32 DCT | §5, §8 step 9, §9.8: one option. |
| R11 | **The most common duplicates may be invisible**: WhatsApp's `Sent` copies sit in a folder hidden from galleries, so MediaStore does not list them. | User reports; Mozilla bug 1185907 (not checked on a phone) | §6.1, §9.6: owner decision. |
| R12 | Smaller UX points: a raw 0–16 slider means nothing to users; a stopped scan seemed lost although the cache keeps it; no "not duplicates". | ImageToolbox UI; our cache design | §7: four named steps, "Progress is saved", Not duplicates (§8 step 14). |

Kept as planned after the check: the size → sample → full SHA-256 stages; 64-bit median pHash as the first choice with PDQ in the spike; best-first clustering; the quality gate; the keeper rules (one rule added); burst windows; embeddings and similar video left out; scans only while the screen is open.

---

## 13. Similar photos: method, test, screens, settings

Added 2026-11-27 after the owner asked which exact algorithm finds similar photos, whether it is the most accurate and efficient, and how it handles compressed copies and the same scene from a slightly different angle.

### 13.1 Which method finds which kind of "similar"

| Kind | Example | Method | Cost |
|---|---|---|---|
| Same picture, other file | WhatsApp copy, re-saved JPEG, resized, brightened | **pHash-64** (32 × 32 grey → DCT → 63 low frequencies → median → 64 bits) within a tight radius | One small decode per photo, once (cache); comparing = XOR + bit count |
| Edited copy | Cropped, filtered, re-exported | Same real capture time (§5) + a looser radius, or the detail check below | Sorting by date: no I/O |
| Turned or mirrored copy | Rotated in an editor, flipped selfie | The 7 other orientations of the same DCT (§5), option, off by default | CPU only |
| Same scene, another shot | A burst, a retake a little to the side | Candidates by time (same folder, within the scene span) or by a hash distance between the tight and loose radii; **confirmed by matching details** (§13.3) | Only for candidate pairs; each verdict cached |

### 13.2 Test (scratchpad, Python; not in the repository)

13 photos from scikit-image's sample set (graphics and near-blank images removed, as the quality gate would; one sample is a real stereo pair, the same motorcycle seen from two positions), each turned into 8 variants; 78 unrelated pairs. Distances in bits of 64; "detail matches" = ORB keypoints (1,000 per photo at 512 px) agreeing on one geometric transform (RANSAC homography inliers).

| Variant | pHash max (median) | dHash max (median) | Detail matches min (median) |
|---|---|---|---|
| JPEG quality 30 | 6 (0) | 2 (0) | 9 (723) |
| Resized to 25 % + JPEG 70 (messenger copy) | 2 (0) | 3 (0) | 4 (247) |
| Brightness +15 % | 4 (0) | 5 (1) | 8 (898) |
| Crop 5 % | 20 (6) | 9 (5) | 9 (529) |
| Crop 15 % | 24 (18) | 22 (16) | 0 (438) |
| Tilted 3° | 18 (14) | 20 (10) | 7 (345) |
| View change (perspective ≈ 6 %) | 18 (11) | 15 (7) | 0 (402) |
| Mirrored | 34 (32) | 42 (29) | 1 (4) |
| Real stereo pair (other angle) | 4 | 12 | 227 |
| **Unrelated photos** | **min 22** (5th percentile 26) | **min 11** (5th pct 23) | **max 7** (95th pct 7) |

Conclusions:
- Compressed, resized and brightened copies are trivially found by pHash (≤ 6 bits against ≥ 22 for unrelated photos): file size and compression do not matter to it. A tight radius around 8 is safe.
- pHash keeps twice dHash's safety margin (unrelated pairs from 22 bits against 11): pHash stays the choice. PDQ is still to compare in step 1.
- Crops, tilts and angle changes land at 11–24 bits, overlapping the unrelated photos' 22: **no hash radius finds them without false matches.** Detail matching separates them clearly (hundreds of matches against at most 7), except on low-texture photos (grass, brick: 0 matches after a strong crop) and mirrors (not mirror-invariant; the orientation option covers those).
- Mirrors need the orientation variants (32 bits apart otherwise).
- Speed on a desktop CPU: pHash 0.75 ms per photo from decoded pixels (NumPy; decoding is the real cost); one detail check 19 ms per pair (OpenCV, C++). Phone figures not measured.
- Limits: 13 photos, synthetic variants, one real angle pair. Step 1 repeats this on the owner's photos before any radius is fixed.

### 13.3 Proposals for the owner

1. **"Same scene" replaces "Bursts"**: one kind for every "different shot of the same moment" — bursts (seconds apart) and retakes (up to the scene span, default 1 min), same folder. Simpler for users than two kinds that overlap.
2. **Detail check** (ORB: FAST corners + rotated BRIEF descriptors + RANSAC homography; all three free of patents) written in Kotlin in `:core:dedup`, no library (OpenCV would bring native binaries and several MB per ABI). Runs only on candidate pairs: same-scene candidates and pairs between the tight and loose radii. Its verdict is stored per pair (`pair_verdict` table, keyed like `not_duplicate`), so a rescan never repeats it. Low-texture photos with too few points are accepted only within a burst gap (≤ 3 s) at the loose radius. New step **12a**; a quality step for the plan, not a feature the user switches ("Same scene needs: Confirmed" in the settings shows it).

Rejected again: learned embeddings (best for "same scene", but a model file in the repository or a download, against our F-Droid rules).

### 13.4 Order inside a set: quality, not file size alone

File size misleads: re-saving a compressed JPEG at quality 100 makes it larger, not better; a HEIC is about half the size of an equal JPEG; a PNG screenshot of a photo is huge. "Best quality first" ranks by: more pixels → sharper → camera original (has a date taken) → less compressed (bytes per pixel, same format only) → larger file. The sort menu also offers Largest file, Newest, Oldest.

### 13.5 Settings page (step 15), each option tested through the real route

| Group | Option | Default |
|---|---|---|
| Where to look | Start with: pick each time / all photos | Pick each time |
| | Hidden folders (WhatsApp `Sent` and other `.nomedia` folders) | **On** (owner) |
| | Videos (exact copies) | On |
| | Smallest file checked | Any size (SD Maid's 512 KB skips messenger copies) |
| | Never check (excluded folders) | None |
| What to find | Exact copies | Always |
| | Similar photos | On |
| | Edited copies (same capture time) | On |
| | Same scene | On |
| | Rotated and mirrored copies | **Off** (owner) |
| | Screenshots: strict / normal / skip | Strict |
| How alike | Similar starts at: Identical / Close / Similar / Loose | Close |
| | Same-scene time span | 1 min |
| Which copy to keep | Order of rules (drag): preferred folder, more pixels, sharper, camera original, larger file, older | as listed |
| | Preferred folders | DCIM/Camera |
| Results | Sort sets by: space freed / date / size of set | Space freed |
| | Sort photos in a set: best quality / largest / newest / oldest | Best quality |
| | Mark exact copies for deletion | On |
| | Mark similar suggestions too | **Off** (owner: suggestions) |
| Saved scan data | Size and count; Clear | — |
| — | Reset (all of the above) | — |

### 13.6 Screens (mockup shown to the owner 2026-11-27)

1. **Results**: kind chips (All · Exact · Similar · Same scene); one section per kind like the review screen's groups (round icon, count and size, sort, collapse); "How alike" four-step control in the Similar section; each set a card with its thumbnails — ★ Keep, filled trash = marked, dashed trash = suggested — and a line of why ("3 identical files · Camera (kept), WhatsApp, Download"); bottom bar "Marked 62 · frees 182 MB · 23 suggestions open", **Mark all suggestions**, **Delete 62**.
2. **Choosing in a set**: big preview (pinch, swipe through the set), Compare button; photos best quality first, each with resolution, size, format, folder, date, badges ("Most pixels", "Camera original", "Same picture, smaller", "Edited copy") and a **Keep / Delete** pair (dashed "Delete?" while only suggested); bottom: Not duplicates, Accept suggestions, Done · next set. The last Keep cannot be turned off.
3. **Compare two**: both photos one above the other, zoom one and both follow; differences in words ("A is sharper · B 1.2 s later"); Keep A / Keep both / Keep B.
4. **Settings**: §13.5, in the Swipe & Organize page's style.

### 13.7 Eleven methods compared (2026-11-27, owner asked whether others were tested)

Same 13 photos and 7 variants (mirrors left to the orientation option), 78 unrelated pairs. Each method's threshold is set just safe enough that **no unrelated pair matches**; the table gives the share of real copies still found at that threshold. "Copies" = compressed, messenger-resized, brightened; "angles" = crops, tilt, view change.

| Method | Copies | Angles and crops | Stereo pair | ms per photo (desktop) |
|---|---|---|---|---|
| **pHash-64, median (ours)** | **100 %** | **96 %** | yes | 1.4 |
| aHash-64 | 100 % | 96 % | yes | 2.0 |
| PDQ-like 256 bits (our approximation: no Jarosz filter) | 100 % | 81 % | yes | 1.4 |
| pHash-121, mean (SD Maid) | 100 % | 77 % | yes | 1.5 |
| wHash-64 (wavelet) | 100 % | 73 % | yes | 19 |
| crop-resistant hash (segments) | 77 % | 71 % | no | 258 |
| dHash-64 (ImageToolbox) | 100 % | 62 % | no | 1.1 |
| 15 × 15 block colours (dupeGuru) | 67 % | 54 % | no | 0.6 |
| colour hash | 0 % | 0 % | no | 12 |
| **ORB detail matching** | **97 %** | **94 %** | yes | 43 per photo + per pair |
| SIFT detail matching | 92 % | 92 % | yes | 83 per photo + per pair |

Reading it:
- pHash is the best fingerprint tested, as fast as the fastest. aHash ties on these 13 very different photos, but compares only brightness against the mean and is known to confuse look-alike photos (dark scenes, skies) more; not chosen.
- With only 78 unrelated pairs, the safe threshold for a fingerprint is generous. A real library holds thousands of look-alike photos (many beach shots), so the safe radius is smaller and the "angles" column falls. That is why angles need the detail check: ORB's evidence (many details agreeing on one geometric change) does not weaken with library size the way a distance threshold does.
- ORB beat SIFT here (SIFT matched two unrelated textures 17 times, so its threshold had to be higher) and is 2× faster, binary (compared like our hashes) and patent-free. AKAZE was not tested (not in OpenCV 5's main package).
- Not tested: real PDQ, learned embeddings (excluded by our F-Droid rules). Not "proven best": a small, mostly synthetic test; step 1 repeats it on the owner's photos.

### 13.8 What the saved fingerprints cost, and deleted photos

Measured: a SQLite table with the planned `file_hash` columns and 20,000 rows (realistic paths, WhatsApp's long ones included; 5 % with SHA-256s) takes **4.73 MB, 237 bytes per photo**; with the rotation option ≈ 5.9 MB. No pictures or thumbnails are stored. 20,000 photos of about 3 MB are about 60 GB, so the cache is under 0.01 % of them.

A photo deleted, moved or changed:
- **Deleted by our app**: its row goes at once (Apply).
- **Moved by our app**: the row's path is renamed, nothing recomputed.
- **Deleted or moved by another app**: no longer in MediaStore's listing, so its row is removed at the end of the next scan.
- **Edited elsewhere**: size, date, orientation or generation differ, so the row is recomputed.
- Settings → Saved scan data shows the size and has **Clear**. Uninstalling removes it with the app's database.

### 13.9 How sets are formed and named (no machine learning)

No image recognition is used: the app does not know a photo shows a beach or a receipt. The mockup's first version had such names; they were removed. A set is named from data the app has: the keeper's date taken and folder ("14 Mar 2025, 18:02 · Camera"), or its file name for exact copies.

Sets form automatically, the user never chooses which photos to compare:
1. Exact: files with the same size, then the same sample, then the same SHA-256 form a set.
2. Similar and same scene: every photo in the scope is compared with every other through the pair list (§6.3); pairs within the chosen "How alike" step, or confirmed by the detail check, connect photos.
3. Best-first clustering: the best photo still free (keeper rules) becomes a keeper and takes every photo paired with it; repeat. **Each photo is in at most one set**; an exact copy that is not a keeper is left out of similar sets (no photo appears twice).
4. Results list every set, sorted by space freed; the user opens any, and "Done · next set" walks through them. Inside a set, Compare starts with the suggested keeper against the photo tapped, and any two can be chosen.

### 13.10 Owner's question answered: "Is pHash + ORB the best possible?"

The best of the eleven tested under our rules (no model files, low battery): pHash for every photo, ORB only for likely pairs. Learned embeddings would likely find "same scene" best but are excluded; real PDQ and the owner's own photos are step 1's job before any threshold is fixed.

# Changes

A report per working session, newest first. Each entry says what changed, why, how it was verified, and what is still open.

## Contents

- [2027-01-02 (second task) — Batch tools: the Tags screen](#2027-01-02-second-task--batch-tools-the-tags-screen)
- [2027-01-02 — Tags: rules, writing and undo; the screen designed](#2027-01-02--tags-rules-writing-and-undo-the-screen-designed)
- [2026-12-31 (second task) — Rename: single photos left out](#2026-12-31-second-task--rename-single-photos-left-out)
- [2026-12-31 — Batch tools: Remove metadata](#2026-12-31--batch-tools-remove-metadata)
- [2026-12-29 — The rename tool reviewed again: engine, screens, roadmap](#2026-12-29--the-rename-tool-reviewed-again-engine-screens-roadmap)
- [2026-12-26 (second task) — Find Duplicates: saved folders that are gone say so](#2026-12-26-second-task--find-duplicates-saved-folders-that-are-gone-say-so)
- [2026-12-26 — Review of the whole app, the rename tool above all](#2026-12-26--review-of-the-whole-app-the-rename-tool-above-all)
- [2026-12-24 (third task) — Batch rename: the screens](#2026-12-24-third-task--batch-rename-the-screens)
- [2026-12-24 (second task) — Sorting: photos copied from a camera by the day they were taken](#2026-12-24-second-task--sorting-photos-copied-from-a-camera-by-the-day-they-were-taken)
- [2026-12-24 — Batch rename: carried out, with undo](#2026-12-24--batch-rename-carried-out-with-undo)
- [2026-12-23 (fifth task) — Batch rename: the rules](#2026-12-23-fifth-task--batch-rename-the-rules)
- [2026-12-23 (fourth task) — Apply: only the photo the user decided on](#2026-12-23-fourth-task--apply-only-the-photo-the-user-decided-on)
- [2026-12-23 (third task) — Batch tools: research and plan](#2026-12-23-third-task--batch-tools-research-and-plan)
- [2026-12-23 (second task) — Find Duplicates: the camera folder decides only at equal pixels](#2026-12-23-second-task--find-duplicates-the-camera-folder-decides-only-at-equal-pixels)
- [2026-12-23 — Audit: app state, sorting, deduplicator, UI/UX; fixes](#2026-12-23--audit-app-state-sorting-deduplicator-uiux-fixes)
- [2026-12-12 (third task) — Find Duplicates: the write lock set up too late](#2026-12-12-third-task--find-duplicates-the-write-lock-set-up-too-late)
- [2026-12-12 (second task) — Find Duplicates: the flaky results test](#2026-12-12-second-task--find-duplicates-the-flaky-results-test)
- [2026-12-12 — Review, merge with main, v1.0.0 and F-Droid](#2026-12-12--review-merge-with-main-v100-and-f-droid)
- [2026-12-11 — Swipe card: long-press list of folders](#2026-12-11--swipe-card-long-press-list-of-folders)
- [2026-11-30 — Find Duplicates: predefined search locations, settings fixes, mark/unmark; folder step's Skip](#2026-11-30--find-duplicates-predefined-search-locations-settings-fixes-markunmark-folder-steps-skip)
- [2026-11-28 (second task) — Find Duplicates: hidden-folder files judged by their real size](#2026-11-28-second-task--find-duplicates-hidden-folder-files-judged-by-their-real-size)
- [2026-11-28 — Find Duplicates: adversarial review (UI, engine, performance)](#2026-11-28--find-duplicates-adversarial-review-ui-engine-performance)
- [2026-11-27 (second task) — Deduplicator built](#2026-11-27-second-task--deduplicator-built)
- [2026-11-27 — Deduplicator plan reviewed: hash source, pair list, safety, UI flow](#2026-11-27--deduplicator-plan-reviewed-hash-source-pair-list-safety-ui-flow)
- [2026-11-26 (fifth task) — Deduplicator plan: two reference apps analysed](#2026-11-26-fifth-task--deduplicator-plan-two-reference-apps-analysed)
- [2026-11-26 (fourth task) — Quality review: permissions, a move that could delete, folder removal](#2026-11-26-fourth-task--quality-review-permissions-a-move-that-could-delete-folder-removal)
- [2026-11-26 (third task) — Stronger text hierarchy](#2026-11-26-third-task--stronger-text-hierarchy)
- [2026-11-26 (second task) — Swipe distance and flick speed: what they do, easier flick, up/down option](#2026-11-26-second-task--swipe-distance-and-flick-speed-what-they-do-easier-flick-updown-option)
- [2026-11-26 — Video playback review: three fixes, merge check, what the app writes](#2026-11-26--video-playback-review-three-fixes-merge-check-what-the-app-writes)
- [2026-11-25 — Video playback on the swipe card and full screen](#2026-11-25--video-playback-on-the-swipe-card-and-full-screen)
- [2026-11-24 (second session) — Picker list order, picker thumbnails, image-loading review](#2026-11-24-second-session--picker-list-order-picker-thumbnails-image-loading-review)
- [2026-11-24 — Swiper and review: settings access, finished screen, image card, review batch editing](#2026-11-24--swiper-and-review-settings-access-finished-screen-image-card-review-batch-editing)
- [2026-11-23 — Folder picking: multi-select picker, folder step rebuilt, universal folders page](#2026-11-23--folder-picking-multi-select-picker-folder-step-rebuilt-universal-folders-page)
- [2026-11-22 — Settings: appearance, swiper settings, universal folders](#2026-11-22--settings-appearance-swiper-settings-universal-folders)
- [2026-11-21 — Swipe screen UI/UX: hint positions, strip, revisiting decisions, per-session folders](#2026-11-21--swipe-screen-uiux-hint-positions-strip-revisiting-decisions-per-session-folders)
- [2026-11-16 — Swipe screen: flash after a swipe, carrying a photo to a folder, tray position](#2026-11-16--swipe-screen-flash-after-a-swipe-carrying-a-photo-to-a-folder-tray-position)
- [2026-11-15 — Performance review and CI/CD](#2026-11-15--performance-review-and-cicd)
- [2026-11-14 — Organizer: sessions, swiping, folders, review, apply](#2026-11-14--organizer-sessions-swiping-folders-review-apply)
- [2026-11-14 — Milestone 0: app shell](#2026-11-14--milestone-0-app-shell)
- [2026-11-14 — Planning](#2026-11-14--planning)

---

## 2027-01-02 (second task) — Batch tools: the Tags screen

**Asked:** build the tags screen; plan, build, verify, a second independent review, docs; commit and push.

**Baseline:** the numbers of `582b5c2` (`handoff.md` §3); only `.md` files had changed since. 1064 tests, Android Lint 0 issues, `classes.dex` 4,839,220 bytes.

### 1. What changed against the design of the same day, before building

| Design | Fault | Built |
|---|---|---|
| Tags added now stand first | The tag just tapped would jump away under the finger | A tap never changes the order, nor does leaving a photo out |
| A tag counts once it is added with "+" | One typed and not added would be lost by a tap on the main button | What stands in the field counts, and every row shows it |
| An undo for each run | "Go on with the other 2" would drop the way back of the first 36 | One way back for everything since the last result was closed, newest first |
| The result closes as the other tools' do | One tap beside it, and the undo is gone | Only Close and Back close it, and it says that the undo ends there |
| Photos are read again after a run if size or date changed | A tag can go, or fit in, without changing either: the screen would show the old tags | Every photo written to is read again |

### 2. Built

- **Batch tools → Tags → picker → one page → progress with Stop → result with Undo.** Each tag on the picked photos with what becomes of it; a tap goes on: added to all, removed, as it was. Tags used before, those with the letters typed. Below, what each photo gets and loses; a tap leaves it out. Files that cannot be tagged are counted beforehand.
- TalkBack hears each tag's state in words and what a double tap does next.
- Remembered: the last 60 tags added, and whether files keep their date. Never what was chosen.
- **Shared instead of copied:** the photo row, the bar, the empty page, the progress dialog and the list of failures now serve all three tools (`BatchParts.kt`, `RunParts.kt`). The screenshots of Rename are unchanged; in those of Remove metadata only the button's label moved by less than a pixel (it is centred now, for labels of two lines).
- `BatchTagger.undo` says which photos it reached, so an undo that was stopped can be gone on with.

### 3. How it was verified

- 33 new tests: the state alone (8, among them 2,000 random rows of taps and typing, compared photo by photo with what each tag says), the screen with real taps on real files (13), runs and undos that are stopped and gone on with (3), the way from home through the picker (1), what an edit means (1), screenshots (7: light, dark, small phone with large text, all looked at).
- **Speed:** a letter typed with 5,000 tagged photos took 2.7 ms on the build machine, as every photo was counted again; 0.4 ms since what depends only on the photos is kept apart (`PickedPhotos`).
- **Deliberate breaks:** 20; 19 were caught at once. The twentieth showed a test that could not fail (after an undo the old tags are the right ones again); it was rewritten and catches it.

**An independent review** (a second agent, reading and tracing only) found eight points, none that harms a photo; all are fixed:

| Fault | Now |
|---|---|
| A tag of the photos typed in the field: its chip said "will be removed" or "on 1", while the rows and the button added it, and a tap could not change that | The chip counts what is typed; a tap on it means the tag, and empties the field |
| After "Go on with the other", Back dropped the undo of the photos done before, and nothing said so; with the rest gone or damaged there was no way to it at all | The page offers that undo meanwhile, and says that it ends with leaving |
| Two photos of one name in two folders counted as one when an undo failed, under the title "Stopped" | Counted by where they are |
| A result that came while photos were still being read again could be missed, and the page would show old tags | Each is dealt with, one after the other |
| "These photos have no tags yet" also with every photo left out | Only when it is so |
| A tag to be added jumped to the front when the only photo that has it was left out | It stays |
| The dialog after an undo that left some did not say that Close ends it; README and store text promised the undo without its limit | Said |
| A long tag pushed out the number of its photos | The number stays |

Found while waiting for it: after "go on" and an undo of all, another try covered only the rest. It is for all photos again.

### 4. Not verified

Nothing ran on a phone (`handoff.md` §11 item 15): the keyboard above all (a comma that empties the field, swipe typing), the bar that comes back when it closes, speed, TalkBack itself.

**Numbers** (`scripts/verify.sh`, the code of `ce5c06a`, green): 1097 tests (+33), 0 failing; Android Lint 0 issues; release `classes.dex` 4,923,064 bytes (+83,844: the tag rules built before are in it now, with their screen); release APK 2,867,605 bytes.

**CI:** the run of `627f9b9` failed on one old test, `BatchRenamerTest.stoppingKeepsWhatIsDone`: it began the rename on another thread before it set the hook that stops it, so on a busy machine the rename was done first. With the hook half a second late it failed here the same way; it now begins the rename once the hook is set, and passes with the same delay. Only the test was changed; the whole gate was not run again for it.

**Next:** the phone check (`handoff.md` §11 items 12, 14 and 15), then tags in HEIC (plan step 9b).

## 2027-01-02 — Tags: rules, writing and undo; the screen designed

**Asked:** check the batch tools built so far, critically review the plan and say what comes next; prepare the backend for it, efficient and tested, and a UI/UX plan; a second reviewer; docs. Build and gate only after the implementation.

**Baseline:** not run again; the numbers of `426d1b8` (`handoff.md` §3): only `.md` files had changed since. 1021 tests, Android Lint 0 issues, `classes.dex` 4,837,000 bytes.

### 1. What the check of the tools found

| Fault | Seen by | Now |
|---|---|---|
| A photo cleaned in place can keep its size (nothing moves with an HDR map or a video) and its date ("Keep the file's date"). Find Duplicates trusts both, so it went on calling the cleaned photo byte-identical to an uncleaned copy, and could propose to keep the copy that still has the place | Reading `CachedReader` with `BatchCleaner` in mind | A rewritten original forgets what a scan read from it (`RenameJournal.replaced`) |
| "People and texts" missed the tags in Windows' own list when ExifTool had written it: without the "/" at the end of the namespace it counted as "Other data" | Comparing ExifTool's table of namespaces with ours | Both spellings are known |

Not a fault, now written down (`handoff.md` §13): for the same reason a backup program that goes by size and date does not notice such a change.

### 2. The open question of step 9, settled

The plan held that a photo with an HDR map or a hidden video cannot get a longer head, as "nothing may move", and left open what to do with it. That rule comes from HEIC. In a JPEG the HDR map is found by a list that counts from itself, and videos and phones' trailers are found from the end of the file: bytes added in the head move all of them together. Only the first picture's size in that list has to be corrected. **So no photo is refused for it** (sources and table: the plan's §6.3).

### 3. Built

- **Rules** (`:core:batch`, `TagEditor`): XMP `dc:subject` always; IPTC and the lists of digiKam, Lightroom and Windows where a photo has them, or those programs would not see the change. Entries are put in and taken out by their place in the text, all else stays as written. The spaces of a packet are used first. For JPEG only the head is read.
- **Writing** (`:core:data`, `BatchTagger`): the safe steps of Remove metadata, now shared (`PhotoRewrite`, `PhotoRun`); the written photo is read again: tags there, every other byte the same.
- **Undo** gives the same file byte for byte, its date too; it holds only what the change left out. Kept in memory, for the result dialog; not stored, on purpose (plan §6.3).
- **Screen:** designed (plan §6.3), not built. Nothing in the app uses the tags yet, so the release code does not grow by them.
- **HEIC (step 9b):** a way with less risk found for photos that have XMP already (plan §7.4).

### 4. How it was verified

- **By other programs, on 65 files** (repeated after the last fix): ExifTool's sample photos of real cameras and files made with Pillow (several pictures in one file, a motion photo, progressive, CMYK, animated PNG and WebP, plain and transparent WebP), some with tags, IPTC and other programs' lists written by ExifTool. "Strand", "Größe" and "海 & Mum" added, two tags removed: 64 tagged, one refused (AFCP, below). ExifTool 13.55 reads exactly the tags expected in all 64, in IPTC too but for "海", which an old one-byte block cannot hold; no other value changed but the places that had to; the further pictures come out byte for byte the same; the 63 files Pillow can decode have identical pixels; the undo gave all 64 back. To repeat: run `TagEditor` over a folder from a small JVM program, then `exiftool -j -a -G1:4 -struct` before and after.
- **Random:** 20,000 damaged files (always an answer; where a tag is written, all that must hold does) and 1,600 edits after one another, compared with a plain list.
- **Remove metadata, before and after this session:** 65 files with each of the 63 possible choices give the same 4,095 results, but for the photo with Windows' list written by ExifTool (§1).
- **Speed** on the build machine: finding a photo's tags reads about 200 bytes of a JPEG (0.003 ms), working out a change takes 0.05 ms. Writing costs about as much as cleaning: the photo is read three times (copy, two checksums) and the new file twice, mostly from the system's cache. Not measured on a phone.
- **A mistake of this session, found by its tests:** a tag such as "Jörg" declared a block of old one-byte letters to be UTF-8, which would have garbled the names already in it.
- **Deliberate breaks:** 20 (15 in the rules, 5 in the writing), all caught by a test.

**A second reviewer** (an independent agent, asked to break it, with its own sample files) found six faults that the above had missed; each has a test now that failed before its fix:

| Fault | Now |
|---|---|
| A caption in old one-byte letters was garbled for other programs when a tag with an umlaut was added: only the keywords had been looked at to tell how the block is written | All its texts decide |
| Windows' own letters in old keywords ("Bob’s", "5 €") came out as control characters | Read and written as Windows had them |
| An undo went through although another program had changed the tags since without changing size and date: that change was lost without a word | The tagged file's SHA-256 is compared first; such a photo is left alone |
| A packet that ends with zeros became unreadable after a removal (Remove metadata had this too; the check after writing threw the file away) | Spaces go before the zeros |
| AFCP, an old press format behind a picture, counts from the start of the file: a longer head broke it | Such a photo is left alone, unless nothing has to move |
| A photo with two XMP or two IPTC blocks: only the first was read and changed | Left alone |

A seventh is written down, not fixed (`handoff.md` §13): the app killed in the moment between a photo's replacement and its record leaves the old scan result.

### 5. Not verified

Nothing ran on a phone. That an HDR photo still glows and a motion photo still moves after tagging is concluded from ExifTool, Pillow and our own reader (plan §10).

**Numbers** (`scripts/verify.sh`, the code of `582b5c2`, green): 1064 tests (+43), 0 failing; Android Lint 0 issues; release `classes.dex` 4,839,220 bytes (+2,220); release APK 2,817,569 bytes.

**Next:** the phone check (`handoff.md` §11 items 12 and 14), then the tags screen (plan step 9a).

## 2026-12-31 (second task) — Rename: single photos left out

**Asked:** plan and build step 2 of `handoff.md` §12: leaving single photos out of a rename, rules and screen.

**Rules** (`:core:batch`): `RenameBatch.plan(rule, leftOut)`. A photo left out keeps its name, takes no number, and its name stays taken; it keeps its place in the list. It counts with all that belongs to it: with its files simply taken from the batch, the raw file of a photo left out would have been renamed alone.

**Screen:** a tap on a row leaves the photo out, another takes it in again, with a checkbox that TalkBack reads; the same as in Remove metadata. The line above the button counts the others and says how many are left out; with none left the button is off. The choice survives another pattern, order or option, turning the phone, "files changed" and an undo. The preview is for one set of photos left out, so the button never does what is not shown. The list now ends where the bar begins, as in Remove metadata.

**Verified:** 9 new tests in `:core:batch` and `:app`; the 6,000 random batches now leave photos out too (100,000 once): nothing lost or replaced, every photo left out unchanged. 7 deliberate breaks, 6 caught; the seventh was a line that did nothing, now removed. Screenshots looked at. Not verified: on a phone (`handoff.md` §11 item 12).

**CI:** the run of `c7cd030` failed without running `:app`'s tests: Maven Central refused a Robolectric file (429, too many requests).

**Numbers** (`scripts/verify.sh`, the code of `426d1b8`): 1021 tests (+9), 0 failing; Android Lint 0 issues; release `classes.dex` 4,837,000 bytes (+3,132). The run before it had one failure, in a test this task does not touch: `OpenElsewhereTest` reported an error left by the test before it (`handoff.md` §13). The three classes in question passed four times in a row alone, partly under load.

## 2026-12-31 — Batch tools: Remove metadata

**Asked:** go on with the batch tools, starting with Remove metadata: research how it should work, what was missed, the flow, what users can configure, robust names and order for the result; build it, test it, bring plan and docs up to date. Build and gate only after the implementation.

**Baseline:** not run again; the numbers of `6863739` (`handoff.md` §3): only `.md` files had changed since. 939 tests, Android Lint 0 issues, `classes.dex` 4,675,216 bytes.

### 1. What changed in the plan, and why

The plan's steps 6, 7, 7b and 8 were built as one tool; its §6.2 is the design as built. Four decisions differ from the first version:

- **"Location only" cleans motion photos and Ultra HDR photos** instead of skipping them. Both are the normal case on current Pixel and Galaxy phones: the tool would have done nothing there. It works because nothing moves: what goes is overwritten in place, so every position noted elsewhere in the file (HDR map, video, Samsung's trailer, HEIC's tables) stays right.
- **The HDR map stays**, cleaned itself: it is part of how the picture looks.
- **No new dependency.** `androidx.exifinterface` can't edit HEIC, moves positions and leaves other blocks.
- **HEIC and AVIF with the others**, as the same rule fits them.

What was missing in the plan: a file's **name** and its **date** tell when a photo was taken, too. Copies can get new names by the whole rename form (words, order, numbers that go on, letter case, equal names), the screen says when names still show a date that is removed, and keeping the file's date is a choice. Cameras set to Adobe RGB say so in EXIF only: that mark stays, or colours turn dull. What can't be read (maker notes, content credentials, Google's HDR+ note) goes from every photo that is cleaned, as it can repeat the rest.

### 2. How it works

- Rules (`:core:batch` `metadata/`, pure Kotlin): `look` reads a few hundred bytes of a JPEG (0.03 ms on the build machine), `clean` reads it whole (about 4 ms for 12 megapixels, 4.4 MB) and says from which pieces the clean file is made. The compressed picture is never decoded.
- Writing (`:core:data`): temporary file → flushed → read again: nothing left to remove, the same picture by SHA-256, the same size and rotation by Android's own readers → its name. Each photo fails alone, with its reason, and is then as it was.
- A replaced original stays known: its decision in a session (Apply would refuse a changed file) and the last rename, which can still be undone. While a rename is half done, Remove metadata is off as Rename is.
- Screen: what to remove, how to save (neither preselected), the photos with what goes from each; a tap leaves one out. Replacing asks. "Go on with the other …" takes what failed or was not reached.
- The folder picker can now choose one folder, with "New folder here" (`FolderPickerMode.COPIES`).

### 3. How it was verified

- **By others' programs, on 59 files:** ExifTool's 45 sample photos of real cameras and 14 made with Pillow and libheif (HEIC with one and two pictures, AVIF, animated PNG and WebP, progressive JPEG, an HDR motion photo, a Samsung motion photo). After "Everything" ExifTool 13.68 finds only rotation, the Adobe RGB mark and the HDR data, and still finds the HDR map at its place. The 58 that Pillow or libheif can decode have identical pixels before and after. To repeat: run `MetadataCleaner` over a folder from a small JVM program, then `exiftool -a -G1 -s -ee3 -u` on the result.
- **Damaged files:** 20,000 in the tests, 500,000 once with another seed. Always an answer, and a cleaned one is clean with the same picture.
- **Mutation checks:** 14 deliberate breaks, 13 caught; the one that survived was a line that did nothing, now removed.
- **Screenshots** looked at: light, dark, small phone with large text.

### 4. What the checks found, before anything was committed

| Found by | Fault | Now |
|---|---|---|
| Random damage | HEIC: metadata said to lie in the file's own tables, or twice at one place, would have been written over the picture or moved it | Such a file is refused |
| Random damage | EXIF: a kept value that reaches into a removed one, or into a table, brought it back | Such a value goes |
| ExifTool's samples | A city stayed: XMP written with two bytes per letter was not read | Read |
| A test photo | An exception from Android's decoder ended the run and left the progress dialog up for good | That photo fails, the others go on |
| UI test | What is scrolled to could stop behind the bottom bar (TalkBack, keyboard) | The list ends at the bar |

### 5. Not verified

Nothing ran on a phone (`handoff.md` §11 item 14): photos from real phones above all, speed, favourites of replaced originals, SD card. HEIC files came from libheif only; motion photos and Samsung's trailer were put together from descriptions.

**Numbers** (`scripts/verify.sh` on `98b57fe`, green): 1012 tests (+73), 0 failing; Android Lint 0 issues; release `classes.dex` 4,833,868 bytes (+158,652: about 4,500 lines of new code, no new library); release APK 2,817,505 bytes. After that run only two comments in build files changed; detekt and the module tests ran again.

## 2026-12-29 — The rename tool reviewed again: engine, screens, roadmap

**Asked:** judge whether the rename tool is complete, sound, fast and free of bugs, and whether its screens are easy and powerful; say what is done and what comes next; plan, fix, verify.

**Baseline:** not run again (owner); the numbers in `handoff.md` §3 of `f1c4833` were used: 928 tests, Android Lint 0 issues, `classes.dex` 4,670,584 bytes.

### 1. Verdict

- **The rules (`:core:batch`) are complete and sound.** Nothing found in them. Their random tests, run once with 150,000 rounds each instead of 6,000 (plans, undo from any point, recovery), lost or replaced nothing. 20,000 photos are planned in 0.04 to 0.08 s on the build machine, so the preview can follow each key.
- **Carrying out was sound for the files, not for what is said about them:** two stops ended in a wrong or dead state (§2, §3). No file was ever lost by them.
- **The screens** show exactly what the button does, which is their strength. Four things were hidden or lost (§4, §5). The largest gap left: a single photo cannot be left out (`handoff.md` §12.1).

### 2. A stop that "Continue" could never get past

A file deleted or edited while the rename ran stops it, and Continue stopped at the same file again, however often it was tapped. The dialog now says that the rename can't go on without this file and offers Undo and Later. After the undo the list is read again, and the rename works without that file. An undo that stops keeps its Continue: its way is worked out anew each time. The question before undoing a half-done rename spoke of all files; it speaks of those renamed so far.

### 3. Refused at the first file, and yet "half done"

- **What happened:** where not one file could be renamed (a read-only card, Stop at once), the rename was kept as half done. The dialog said that some files had their new names, Rename was off until the rename that never was had been undone, and **the rename before could no longer be undone**.
- **Now:** no record is left, the dialog says "Nothing was renamed" and why, and the rename before is dropped only when a file of the new one has its name (`BatchRenamer.runNew`, `RenameJournal.advance`). No database change.
- Only a new batch may forget itself like this. After a killed app up to 200 renames can be missing in the journal, so there the record always stays.
- **Two tests had cut a batch off before its first rename by refusing it.** They do it as a killed app would now (`killedBeforeTheFirstRename`: the thread stops for good, a new renamer goes on).

### 4. Going back to the picker lost everything typed

The way to leave a photo out is to pick again, and the form then began with the last rename's choices. Choices not used yet are kept while the app runs (`RenameSettingsStore.unused`). Not on the storage: that would be a write per character. A killed app still forgets them.

### 5. What decides a name is said where the name is

- **More options in use are named on their row** ("Numbers start again for each folder · Letter case: Abc"). They are remembered from the last rename and changed names without a visible reason.
- **With several folders the preview names each photo's folder**; two `IMG_1.jpg` looked the same.
- **"Every file has this name already"** was shown before the first preview, and for photos left out for having no date. Now "Working out the new names…" and "With these choices every file keeps its name."
- **TalkBack** reads out that files changed; a tap on Rename seemed to do nothing.

### 6. Found, not changed: SD cards on Android 8 to 10

Android's rules for devices say that the storage permission "must only grant write access to the primary external storage" (https://source.android.com/docs/core/storage/traditional). All-files access, which reaches cards, exists from Android 11 on. So on Android 8 to 10 renaming, deleting and moving on an SD card is expected to be refused in the whole app ("not allowed by the system"). Not seen on a phone. Options in `handoff.md` §13; owner to decide.

### Final state

| Measure | Before | After |
|---|---|---|
| Tests | 928, 0 failing | 939, 0 failing |
| Android Lint | 0 issues | 0 issues |
| `classes.dex` | 4,670,584 bytes | 4,675,216 bytes (+4,632) |

**Verified:** each new test failed before its fix. `scripts/verify.sh` green on the last code commit; as asked, once at the end and not before each commit (each had its own tests and detekt). Two new golden images, looked at; no other changed.

**Not verified (no phone in the cloud):** everything in `handoff.md` §11 item 12, real keyboards and an SD card above all.

**Afterwards, the notes (owner's request):** Fix dates stays in the plan (owner). `handoff.md` §12 begins with one table of next steps and who does them, in place of two orders that disagreed. The start prompt (§1) holds the next task with "done when" lines, and two rules of it now say what is done in practice: no baseline run while only docs changed since the numbers were measured, and the full gate once before pushing, with tests, detekt and lint for each commit. The metadata cleaner's rules come before the recycle bin: they write no file.

**Next:** `handoff.md` §12.

## 2026-12-26 (second task) — Find Duplicates: saved folders that are gone say so

**Asked:** the owner chose, from the open decisions of the review below, to mark predefined search locations that no longer exist, built with care and tested.

**Before:** a saved folder that was deleted, renamed or on a card taken out was offered like any other. Ticking it checked nothing, and the scan came back empty without a word.

**Now**, in the new scan's step and in Settings → Find Duplicates → Predefined search locations:
- Its row says **"Folder not found"**, or **"Storage not connected"** when the whole card or drive is away: then the folder may well be back with it, and the user should not take it off the list for that.
- In the step it cannot be ticked, Select all leaves it out, and it is never handed to a scan. A tick it had comes back with the folder.
- It stays on the list until the user removes it. Nothing is dropped by itself, also not by Save.
- The app looks again after every change of the list, each time the screen comes back to the front, and once more right before a scan starts. If a ticked folder went in that last moment, the step stays and shows it; the next tap starts with the others.
- Without storage access nothing is said: Android 8 to 10 then hides every folder, and all would be called missing.

**How:** `FolderCheck` (`:core:data`; one `File.isDirectory` per folder, off the main thread) is handed to both screens by the app. `StepLocation.problem` and the rules around it are pure, in `LocationStepState`.

**Tests:** 14 new. The rules (3), the check on real files (3), both view models and screens (5) and three golden images; ten of them were seen failing before the code was written, and the one for missing access when its line was taken out. `AppNavigationTest` renames a real folder while the app is in the background and back again: it fails when the screens do not look again. Its folder has to exist now, so it uses a real one instead of a made-up path.

**Verified:** `scripts/verify.sh` green before each of the three commits: 928 tests (912 before), 0 failing; Android Lint 0 issues; `classes.dex` 4,670,584 bytes (+7,376). The four new golden images looked at, no other changed.

**Also fixed, in a commit of its own:** starting a scan on a full phone still ended the app. The review below made the organizer's new session safe and missed this one, which `:app` creates itself (`AppNavigation`). The step now stays, says that the scan could not be saved, and the button can be tapped again. `AppNavigationTest.aScanThatCannotBeSavedSaysSoAndCanBeTriedAgain` refuses the write in the real database; it failed first with the exception that ended the app.

**A test that failed at random:** `NewSessionViewModelTest` failed in one full run with "Dispatchers.Main is used concurrently with setting it", known since 2026-11-27: the database's threads still sent work to the test's main dispatcher while it was reset. The test now waits for its screens to end first, as two other tests do.

**Not verified (no phone in the cloud):** taking a real SD card out and putting it back; see `handoff.md` §11 item 9.

## 2026-12-26 — Review of the whole app, the rename tool above all

**Asked:** review the app from top to bottom as a critical senior engineer would: code quality, bugs, whether every feature works as intended, whether the UI is sound and complete, and above all the screens and the logic of the rename tool.

**Baseline** (`d7c3d93`, clean tree): `scripts/verify.sh` green; 884 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 4,657,084 bytes.

### 1. The wrong photo was shown after a rename (serious)

- **What happened:** the image loader remembers pictures by path. When a batch gave a path to another photo (renumbering, an undo), the swipe card, the strip, the review, Find Duplicates and the previews went on showing the picture remembered for that path, for as long as the app ran. A user would have judged one photo and deleted another, for good. The same after Apply moved a photo onto the name of one deleted before.
- **Now:** both forget every remembered picture as soon as the files have their names, before any screen can read the new names (`PhotoApp.forgetPictures`, called where galleries are told), and also when the journal cannot be written on a full phone.
- **The system's thumbnail too:** on Android 8–10 MediaStore describes the old photo until its scan has been. A thumbnail is used only when the file still has the size MediaStore noted (`MediaThumbnail`).
- **Tests:** `PictureAfterRenameTest` (the app's own loader and renamer; it showed red for blue before), `MediaThumbnailsTest`, `BatchRenamerTest`; each failed first.
- `RenameViewModelTest` now waits for its view model before it gives the main dispatcher back: it failed on that once in this session.

### 2. Rename: two dead ends of a rename or undo that could not go on

- **Rename locked for good:** a rename that was half done when its card was lost or broke could be neither continued nor undone, and Rename stays off until one of the two is done. The half-done card has a third button now, **Leave as is**: after a question, the files keep the names they have and the rename is forgotten (`BatchRenamer.forget`). What the app saved about the photos already renamed goes with them.
- **An undo that could not start** (card out, full phone) said "Some files have their new names, the others their old ones" and offered Continue, although the rename was complete and nothing had been undone. It says "Nothing was undone" now, why, and that it can be undone later.
- The buttons of that card wrap to a second line on a small phone with large text (`batch_tools_half_done_small_large_font.png`).
- **Tests:** two in `BatchToolsTest`, `BatchRenamerTest`, `RenameFollowTest`; each failed first.

### 3. Rename: names that Android takes for one file

- **What happened:** on phones that came with Android 11 or later, shared storage ignores more than letter case: "Straße" and "STRASSE", or an "é" written as one character or as two, are one file. The rules compared lowercase text only. So a rename to capitals of a name with "ß", or to a name that exists in the other spelling, found "another file" in the way and answered "Some files changed" however often it was tried. Nothing was lost.
- **Now** `nameKey` compares as the storage does (full case folding of normalized text, invisible characters ignored), letter by letter, so that a name and its parts agree (the Greek final sigma did not).
- **Tests:** two in `RenameStepsTest`; the pretend storage and the thousands of random batches use such names now, which found two more wrong ways back before the fix. On a memory card (exFAT) two such names can be two files: one of them can then be left out of a rename. Accepted, as it takes both spellings in one folder of a card.
- Sources: Linux folds names by "canonical decomposition", "elimination of ignorable code points" and "full case-folding" (https://lists.openwall.net/linux-ext4/2019/04/13/16); Android uses it for shared storage on phones launched with 11 or later (https://source.android.com/docs/core/storage/sdcardfs-deprecate). Not tried on a phone.

### 4. Rename: two small ones

- **The folder's name of a photo that is in no folder** was "0" (the internal storage is `/storage/emulated/0`) or a card's id. `{folder}` counts as not known there: it is left out, and the preview marks the photo.
- **Choosing a part of the old name** started again when the phone was turned; the other dialogs kept what was typed. This one does too.
- **Tests:** `RenameBatchTest`, `RenameRouteTest` (both failed first). `RenameRouteTest.waitForButton` waits for the button's text and for it to be on in one step: under load it met the old text on a button that was still off.

### 5. A full phone no longer ends the app

People clear out photos because the phone is full, and then the app cannot write its own records either. Nobody caught that in most places (known since 2026-12-24 for the settings):
- **Apply:** the app ended in the middle, after deleting files. It goes on now, tries the write again as deletes make room, and says at the end if something could not be written down; applying again finds those files done.
- **Starting a session:** it says that the session could not be saved, and the button can be tapped again. A selection that cannot be read says so too, instead of ending the app.
- **Settings** stay as they were (`editIfPossible`, one place for all four stores). **Renaming or deleting a session, folder changes, marks and "not duplicates"** (`written`): the lists go on showing what is stored; marks hold until the screen is left. No message for these yet.
- **Tests:** `FullStorageTest` (a database that refuses every write, a settings file that cannot be written) and `LiveSessionTest`; each failed first, most with the exception that would have ended the app.

### 6. Top bars that cut off what they say

- **Swipe screen:** beside three buttons, the counts of deleted and moved photos had no room on a small phone: 0 dp wide, so not to be seen. They go on to a second line now. The bar grows only with large text.
- **Screen names** of more than one line were cut at the top and bottom with large text ("Predefined search locations" lost a line). `BarTitle`, used by every screen with a plain name, shrinks it until two lines are whole.
- **Review:** a long session name went over several lines; one line now, as everywhere else.
- **Words:** "1 could not be applied and keep their decision" and "1 will be moved into their folders" are right for one photo too now.
- **Tests:** `TopBarsOnSmallPhonesTest` (5, all red before) and the wording in `ReviewTest`. Of 71 golden images only the four expected older ones changed, and they were looked at.

### 7. The test that failed at random, and the docs

- `ResultsViewModelTest.aStoppedScanIsNotReplacedByTheLastResultsWhenAnOptionChanges` timed out once more in this session, the fourth time since 2026-12-12. The test meant to hold the second scan at its first decode, but that scan has every result saved and decodes nothing (a probe: with the gate shut it went on to its results, 0 decodes). It was never held, so a busy machine could let it finish before the test looked. `FakeDedupFiles.listingGate` holds the listing instead. The test still fails when the code it guards is taken out.
- `handoff.md` said that renaming had no screen, and the setup skill said that Gradle downloads the SDK (the script installs it): both corrected.

### Final state

| Measure | Before | After |
|---|---|---|
| Tests | 884, 0 failing | 912, 0 failing |
| Android Lint | 0 issues | 0 issues |
| `classes.dex` | 4,657,084 bytes | 4,663,208 bytes (+6,124) |

**Verified:** every new test for a bug failed before its fix; `scripts/verify.sh` green before each commit; every golden image looked at once, each changed one again.

**Not verified (no phone in the cloud):** the rename on real storage and on an SD card; that a gallery shows the right pictures after it; how real storage compares names with letters like ß; a phone that is really full; gestures and speed. `handoff.md` §11 items 12 and 13.

**Looked at and left as it is:** on an SD card two files whose names real storage takes for one are planned as one, so one of them may be left out; the preview has no way to leave out a single photo (idea, `handoff.md` §12.1).

**Next step:** the device check of `handoff.md` §11, renaming first, on copies.

---

## 2026-12-24 (third task) — Batch rename: the screens

**Asked:** analyse the state of the rename tool, plan what is missing, then build its screen: how patterns, numbering, clashes and order work for the user, intuitive and configurable; find what was missed. Steps 4 and 5 of the batch tools plan.

**Baseline:** not run again (owner); the numbers in `handoff.md` of `0a5f85b` were used: 818 tests expected, Android Lint 0 issues, `classes.dex` 4,430,120 bytes.

### 1. What was there, and four gaps

The rules, carrying out, undo and resume were complete. No screen existed. Building one showed four gaps underneath, now closed:
- **A pattern could only be judged, not edited:** nothing said where its words are. `PatternEditing.kt` finds, inserts, changes and removes them, also while the rest is half typed.
- **Several folders were always mixed in one order.** They can now be numbered one after the other.
- **An undated photo got its number from the date it was last changed without a word.** The preview says so now.
- **"Files changed" could repeat for ever:** the list was to be read again from Android's index, which can be the one that is behind. It is now read from the storage (`RenameLibrary.asStored`).

### 2. The screens (`:feature:batch`)

- **Home → Batch tools → Rename → picker → new names.** The list shows only tools that work, and the last rename: Undo after a question, or Continue / Undo first when it was cut off.
- **Starting points instead of modes:** each fills in one visible pattern. Words are inserted by chips, coloured, deleted whole by one backspace, and changed in dialogs that show the result for the first photo. A mistake is underlined and explained.
- **Configurable:** find and replace (up to five), order, number restart (folder, day, month), first number and step, letter case, file type, equal names, missing dates. The last choices and six patterns are remembered.
- **The preview follows every change** and is exactly what the button does. Photos are opened only when a choice needs it, once, and typing interrupts that.
- **Progress with Stop, result with Undo**; a refused file is named with the reason. After an undo the form is still there for another try.
- Reasons for these choices: plan §6.1, "The screen as built".

### 3. Found while building

- **A dialog that never came to rest.** Text fields in a dialog of the platform's width lay themselves out again and again in tests on any screen wider than 320 dp: the window is measured at 320 dp and at its final width in turn, and each new width asks for another layout. Avoided here; three older dialogs have the same shape (`handoff.md` §13). Not known: whether a phone does it.
- **Two texts were wrong on screen** though right in the file: `\"` and `%%` are not unescaped by Compose resources. Found by a test that reads them.
- **The note "files changed" was placed at the top of a list** that is scrolled down when the button is tapped. It is beside the button now.
- **A full phone would have ended the app** as a rename began: the write that remembers the choices failed with nobody to catch it. Found on rereading; the rename goes on now. The other settings stores have the same gap (`handoff.md` §13).
- `adjustResize` set for the activity, so the keyboard does not cover the list on Android 8–10.

### Final state

`scripts/verify.sh` green: 884 tests, 0 failing; Android Lint 0 issues in every category; release `classes.dex` 4,657,084 bytes (+226,964: the tool is now reached). Golden images: 12 new, 2 changed (home, third card), all looked at. 17 deliberate faults: 13 noticed at once, 4 showed gaps in the tests, closed since. One new test failed once in a run it had nothing to do with; it depended on the scroll position and was rewritten, then passed three times in a row.

The last full run before that failed in one test, `ResultsViewModelTest.aStoppedScanIsNotReplacedByTheLastResultsWhenAnOptionChanges`: the known random one of Find Duplicates, not touched here (`handoff.md` §13). It passed three times alone, and the full run after it was green.

**Not verified:** nothing ran on a phone. Most open: typing with real keyboards, the time for thousands of files, an SD card, a killed app (`handoff.md` §11 item 12).

**Next:** the device check of renaming, then step 6 of the plan (`handoff.md` §12.1).

## 2026-12-24 (second task) — Sorting: photos copied from a camera by the day they were taken

**Asked:** fix the date order in Swipe & Organize (found in the entry below), with a sound plan, and verify it.

**Baseline** (`0a5f85b`): `scripts/verify.sh` green, 811 tests, Android Lint 0 issues, `classes.dex` 4,430,120 bytes.

- **Before:** Android's index has no date taken for a photo that names no time zone or GPS time and whose file is more than a day younger. A session then used the date changed, so a photo of 20 February, copied on 5 March, was sorted and shown under 5 March. Reproduced first in a test.
- **Now** the scan reads the date from such a photo itself (EXIF, camera's clock in the phone's time zone), as batch rename does; both share `CameraData.kt`. A date the index has is kept; videos are not opened; a photo without any date still counts by the date changed.
- **Whatever order the session starts in:** the date is copied into the session once, and the order can be changed later. So sorting, sorting again, Restart and the date on the card are all right with this one change. No database change.
- **A scan can now take a moment, so it can be stopped.** Back during a scan was ignored; it now stops it and stays in the folder. A folder ticked or unticked, or photos/videos changed, during a scan stops it too: it went on with the old choice.
- **Cost** (temporary test, this build machine, 2,000 undated photos of 4 MB, second and third run): JPEG 0.05 to 0.12 s, PNG 0.3 s; the headers are read, not the pictures. Nothing where the index has every date. `docs/performance.md` §1.6.
- **Not changed:** sessions made before keep their dates; a new session on the same folder has the right ones. Find Duplicates' "Same scene" still leaves such photos out (`handoff.md` §13).

**Verified:** the tests of the touched classes, detekt of the touched modules, and eight deliberate faults, each noticed by a test. **The full `scripts/verify.sh` had not finished when this was committed (owner asked to commit): run it first in the next session**; the counts in `handoff.md` §3 (818 tests) are expected, not measured, and `classes.dex` there is from before.

**Not verified:** on a phone: that the index leaves the date out as its source says, and how long a scan takes with thousands of messenger photos (`handoff.md` §11 item 11).

**Next:** the batch rename's screens (`handoff.md` §12.1).

## 2026-12-24 — Batch rename: carried out, with undo

**Asked:** check the rename tool's rules against the plan and the research, find what is complete and what is not (step 3 of the batch tools plan had been cut short), plan the rest and build it.

**Baseline** (`1b0a0f5`): `scripts/verify.sh` **red**: 767 tests, 1 failing (§1); Android Lint 0 issues; `classes.dex` 4,426,204 bytes.

### 1. A test that failed at random

`AppNavigationTest.leavingAScreenFinishesWithinTheSharedTransitionTime` looked for the settings screen's back arrow without waiting for the settings file. Home is composed before the file is read (only drawing waits), so the click can come first. Shown by slowing the store down on purpose: the old test fails at the same line, the corrected one passes. The app is not affected: nothing is drawn, and nothing can be tapped, before the file is read.

### 2. The check of steps 1 and 2

- **Complete and sound:** the rules of step 2. Their random test was run with 300,000 folders instead of 6,000: nothing lost, everything where the plan said, back to the start.
- **Not started:** all of step 3; no trace of it was in the repository. Steps 4 and 5 (screens) neither.
- **Undo as planned was not enough.** "The steps run backwards" holds only while nothing else happens. If one photo of a swap is deleted or edited before Undo, running backwards leaves the other at `renaming-…-1.jpg`. The way back is now worked out from where the files are (`wayBack`).
- **Android 11 loses favourites.** The plan said the media index follows a rename from Android 11 on. MediaProvider's source says otherwise: for an app with all-files access it does so only from Android 12, and only if the app targets it (ours does); on 11 the index is bypassed.
- **Pixel's raw pairs** are named `PXL_….RAW-01.COVER.jpg` and `….RAW-02.ORIGINAL.dng`: from memory until now, now seen in a public set of photos.

### 3. The way back, and how far a batch got (`:core:batch`)

- `wayBack` plans an undo from any point. A file edited or replaced since, or whose first name is taken, keeps its name; so does one that waits for that name. Nothing is left at a temporary name.
- `stepsDone` finds out after a killed app how many steps were done, from what is on the storage. A change of letter case looks the same before and after; it is judged by the steps after it. The random test found this: the first version stopped there.
- 900,000 random interruptions passed once; 18,000 stay in the tests. The rules broken on purpose in nine ways: eight noticed, the ninth (a finished swap) got its own test.

### 4. Carrying a batch out (`:core:data`, database version 6)

- **`BatchRenamer`**: `start`, `resume`, `undo`. The batch is written to the database before the first file is touched. Every file and every new name is checked against the storage before the start (anything different: nothing is renamed) and again right before its own rename.
- **It stops at the first failure**, unlike Apply, which goes on: the plan holds only as a whole, and a card taken out would fail thousands of files one by one. What was done can be continued or undone.
- **Everything saved about a photo follows it**, in the transaction that counts the rename as done: decisions, marks, single files among a session's sources, fingerprints and verdicts. This is part 2 of the plan's §4.1. Undo brings it back.
- **More than the plan named:** Find Duplicates finds its keep/delete marks by path alone, so a mark left behind would have passed to the photo that gets the name; and an old mark waiting at the new name would have passed to the renamed photo. Fingerprints would have been worked out again, one decode per photo.
- **Only the last batch can be undone**, and a half-done batch has to be finished or undone before another starts; else files could stay at temporary names.
- **Written every 200 renames**, not after each. What the last ones did is read from the storage after a killed app.
- **Found by the tests:** photos of equal size and second (an uncompressed burst) confused the recovery. The names in use now decide where they can. One case is left: such a pair that traded names within the last 200 renames before a kill trades them again; no file is lost.
- **Found on rereading:** galleries are told of the renames at the end of a run, so those from before a kill were never told; whoever goes on now tells of them too (matters on Android 8–11, where the index does not follow by itself).
- **Speed** (this build machine): everything around the renames of 5,000 photos, with a session and marks for all of them, about 0.4 s.

### 5. Reading the photos (`RenameLibrary`)

- Photos and videos from the system's index, every name in their folders, and, only where the rule needs it, the camera's clock and model from EXIF (4 files at a time).
- **Photos with a date that Android does not report.** MediaProvider leaves the date taken empty when the photo holds no time zone or GPS time and its file is more than a day younger: any photo copied from a camera. "By date taken" would have numbered these by the day they were copied. The date is now read from the photo. **Swipe & Organize has the same gap** (it falls back to the date changed): not touched here, `handoff.md` §13.
- Dates of zeros or that do not exist (30 February) are no date. Portrait photos give width and height as shown.
- Folders hidden from galleries are left out, as in Swipe & Organize: renaming inside another app's folder would break that app.

### Final state

`scripts/verify.sh` green three times: after the first two commits together, after the third, and after the last two together: 811 tests then (767 + 44), 0 failing; Android Lint 0 issues; release `classes.dex` 4,430,120 bytes (+3,916: the journal's tables; the rest is not reached by a screen yet); no golden image changed. New tests seen failing: without the code, or with the rules broken on purpose (31 ways in all, each noticed by a test).

**Not verified:** nothing ran on a phone: the time per rename, an SD card, a real kill in the middle, that favourites stay on Android 12+.

**Next:** step 4 of the plan (home card, tool list, picker, navigation), then step 5 (rename screen), in a new session (owner). Where to start: `handoff.md` §12.1. Afterwards all docs were checked against the code: the state in `CLAUDE.md`, `project.md`, `SUMMARY.md` §1 and the handoff brought up to date.

## 2026-12-23 (fifth task) — Batch rename: the rules

**Asked:** research how renaming should work (numbering, clashes, patterns, order, what was missed), make it configurable and easy to understand, and build it accurately and efficiently. Step 2 of the batch tools plan.

**Baseline** (`07a69e4`): `scripts/verify.sh` green, 723 tests, Android Lint 0 issues, `classes.dex` 4,426,204 bytes.

- **Research and design:** plan §6.1. Read: ImageToolbox and Aves (source), PowerRename and digiKam (manuals), Android's rules for file names (MediaProvider source), user reports on Lightroom, Bridge and XnView.
- **New module `:core:batch`** (pure Kotlin): the pattern language, natural name order, numbering, clash-free names, files that belong together, and a safe order of renaming. The app does not use it yet, so nothing changes for the user and the app's size stays.
- **Not in the request, now covered:** the camera's clock instead of the phone's time zone; bursts; a second batch going on after the first; names equal but for letter case or type; swapped names; names over 255 bytes; raw, video and XMP files that must follow; renaming twice.
- **Changed from the plan:** an added number is `_2` rather than `(1)` (or ` (2)`, by choice), since the file outside the batch is the first of that name.
- **Found by the tests:** the random batches crashed on `{name:5-}` with a name shorter than five characters; fixed, with a test of its own. Breaking the rules on purpose (16 ways) showed one check that could never matter (removed) and two gaps in the tests (closed).
- **Speed** (this build machine, not a phone): 20,000 photos planned in under 0.1 s also in the worst cases (all one name, every number in use); the steps for one chain of 20,000 in 0.11 s.

**Verified:** `scripts/verify.sh` green: 767 tests (723 + 44), 0 failing; Android Lint 0 issues; `classes.dex` 4,426,204 bytes (unchanged). **Not verified:** nothing was renamed on real storage (step 3). That Pixel names raw pairs `.RAW-01.COVER.jpg` / `.RAW-02.ORIGINAL.dng` is from memory, not from a source; how Google Photos treats such a pair under a new name is unknown.

**Next:** step 3: carry a plan out on real files, with a journal, undo, and the saved sessions' paths brought along.

## 2026-12-23 (fourth task) — Apply: only the photo the user decided on

**Asked:** step 1 of the batch tools plan.

**Baseline** (`aa9333d`): `scripts/verify.sh` green, 717 tests, Android Lint 0 issues, `classes.dex` 4,425,656 bytes.

- **Reproduced first**, on real files and the real store: `IMG_1` marked for deletion, renamed by another app, `IMG_2` given its old name. Apply deleted `IMG_2` for good. A move took the wrong photo the same way.
- **Now** Apply compares size and modified time (to the second) with what the session listed, right before each delete or move. A file that differs is left as it is, keeps its decision and is listed as "changed since this session began, left as it is"; the others go on. A file already gone still counts as done, so an interrupted Apply can be repeated.
- **One rule for both tools:** `FileState.matches`, used by Find Duplicates' `ApplyCheck` (unchanged in effect) and the new `FileOperations.isChanged`.
- **Cost:** one look at the file's size and date per photo; nothing is read.
- **Limits** (`handoff.md` §13): two photos of equal size and second cannot be told apart; a photo edited since needs a new session; cards that shift their times could refuse photos.

**Verified:** `scripts/verify.sh` green: 723 tests (717 + 6), 0 failing; Android Lint 0 issues; `classes.dex` 4,426,204 bytes (+548); no golden image changed. Each of the six new tests seen failing: four against the old code, all rules again with the seconds, the date, the "gone" case or the message broken on purpose. **Not verified:** on a phone, above all that MediaStore's size and date match the file's on an SD card (`handoff.md` §11 item 10).

**Next:** step 2 of the plan (the rename rules, `:core:batch`).

## 2026-12-23 (third task) — Batch tools: research and plan

**Asked:** a new home-screen item for batch renaming, tagging and EXIF removal; research other apps (ImageToolbox in particular), judge what is useful, propose the implementation and the UI flow, look for what was missed.

**Baseline** (`3de61eb`): `scripts/verify.sh` green, 717 tests, Android Lint 0 issues, `classes.dex` 4,425,656 bytes (Maven Central answered 429, so the approved container-local mirror was used).

- **Result:** [`docs/plans/2026-12-23-batch-tools-plan.md`](docs/plans/2026-12-23-batch-tools-plan.md): one home card "Batch tools" opening a list; Rename, Remove metadata, Tags, and Fix dates (added); ten more steps after a safety fix. No app code changed.
- **Found while researching:** Apply deletes and moves by stored path without checking that the file is still the one decided on (`ReviewViewModel.applyOne`). A file renamed onto that path since, by any app, would be deleted in its place. Not fixed yet: step 1 of the plan, `handoff.md` §13.
- **Read:** ImageToolbox and Aves from source, Android's MediaProvider and `androidx.exifinterface` from source, other products from their own pages (plan §11).

**Not verified:** nothing of the plan was tried in code or on a phone (plan §10).

**Owner's answers (same day):** tags are written inside the photos; Remove metadata lets the user choose between cleaned copies and replacing the originals (none preselected); HEIC support is a must. The plan now has HEIC in the first version (§7.4, steps 7b and 9b). Removing metadata from HEIC looks moderate; adding tags or dates to it is the riskiest part and needs real sample files. Fix dates was not answered.

**Next:** step 1 of the plan (Apply checks that the file is still the same).

## 2026-12-23 (second task) — Find Duplicates: the camera folder decides only at equal pixels

**Asked:** the audit's open question, answered by the owner: look at `DCIM` only when the pixels are equal.

**Baseline** (`e144ff3`): `scripts/verify.sh` green, 714 tests, Android Lint 0, `classes.dex` 4,425,388 bytes.

- **Before:** the folder came before every rule, so a 1600 × 1200 copy in `DCIM` was proposed as the keeper over the full-size photo elsewhere, which got "Delete?".
- **Now** (`KeeperRules.comparator`): the user's first rule, then the others in their fixed order, with the folder right after the pixels are compared. With the default first rule: most pixels → `DCIM` → sharper → camera original → larger → older. "Equal" is the exact pixel count, whichever way the photo is turned.
- **A first rule the user picked still comes first.** With "Sharpest", a sharper copy elsewhere now wins over an equally large one in `DCIM`; before, the folder overrode the choice. Putting pixels before every choice was tried and dropped: it made the other first rules nearly useless (`theUsersFirstRuleDecides` failed).
- **Unknown sizes:** of byte-identical copies, one listed without a size (a video not indexed, a hidden folder when only exact copies are searched) would now lose as "0 pixels". It takes the size listed for its twin (`DedupEngine.withFullSizes`); no file is read for it.
- **Settings text:** "At equal pixels, keep the copy in DCIM"; "Then prefer" is now "Prefer first", as that is the order. One golden image re-recorded and looked at (`dedup_settings_results_small.png`).
- Saved scan results stay valid; sets are only grouped anew. Choices already made in a session stay, so a photo the user marked before is still marked, also where the proposed keeper changes: check old sessions before deleting.

**Verified:** `scripts/verify.sh` green: 717 tests, 0 failing; Android Lint 0 issues; `classes.dex` 4,425,656 bytes (+268). Every new test seen failing: against the old rule, with the folder left out, or without the shared size. The consistency test now also covers mixed sizes and folders, with the option on and off. **Not verified:** on a phone, with real photos.

**Next:** the device check (`handoff.md` §11, item 10 first).

## 2026-12-23 — Audit: app state, sorting, deduplicator, UI/UX; fixes

**Asked:** analyse the state of the app (structure, correctness, UI/UX) and whether the organizing logic, the sort options and the deduplicator are well designed, fast and easy on the battery; plan step by step, fix, verify; criticise the roadmap.

**Baseline** (clean tree, `7ff5628`, built in the cloud container, which could reach every download this time): `scripts/verify.sh` **red**: 699 tests, 1 failing (`ResultsDeleteTest.confirmShowsWhatGoesPerKind…`, §2); Android Lint 0 issues; release `classes.dex` 4,419,928 bytes. Maven Central answered 404 once, so the approved container-local mirror was used.

### 1. Two tests that stopped the gate at random

- **`AppNavigationTest` hung for good** (recorded 2026-11-30; again today, in `aPredefinedSearchLocationRemovedInSettings…`). A thread dump shows the test's main thread parked in `runBlocking { settings.update… }` with every other thread idle: what the write waits for can only be queued on the main thread it blocks. Which step inside DataStore that is was not found. The class now runs such blocks with `onMain`, which keeps the main thread's queue running and gives up after 5 s. The app never blocks its main thread this way. It hung in 1 of about 6 runs today, so later green runs are weak evidence; the dump is the reason for the fix.
- **`NewSessionViewModelTest.backWhileTheSessionIsBeingCreatedIsIgnored`** raced the database (seen again today). It now holds the main dispatcher, so the write cannot report back before the check. Seen failing with the guard in `up()` removed.

### 2. Find Duplicates: the outcome was shown before the deleted photos left the results

The baseline's failing test found a real ordering fault: "Deleted" was published while the regroup that takes the photos out was still running on another thread, so the list behind it still held them, marked. Now the regroup ends first. Test first: `theOutcomeIsShownOnlyOnceTheDeletedPhotosHaveLeftTheResults` looks at the results in the moment the outcome appears.

### 3. Files: a taken-out card, a full card, a copy not yet written

- **Deletes on an ejected SD card counted as done.** "File not there" was taken as "already deleted", so the photos left the session (or were reported as freed by Find Duplicates) although they still exist on the card. A file whose whole volume is gone (`/storage/<name>` missing) is now a failure, "its storage is not connected", and keeps its decision.
- **A failed copy left its hidden `.part` file** in the target folder: on a full card, one per photo, filling it further. It is removed whatever the reason, and a file larger than the space left is not copied at all ("not enough space").
- **The original was deleted while the copy could still be only in memory** (the check reads it back from the cache): a card pulled out just after "Done" could lose the photo. The copy is now flushed to the storage first (`fd.sync`). This part cannot be tested here.
- Tests first (a link to `/dev/full` gives a real "no space left" error); the space check seen failing with another reason returned. **Not verified on a phone:** that Android removes `/storage/<name>` on eject on every version.

### 4. Restart did not bring a random order back as it started

`project.md` §4.7 promises it. The shuffle started from the items' ids, but a new session is shuffled before the store gives it ids, and the ids then follow the shuffled order: Restart shuffled the shuffled list. It now starts from the paths. A session already in a random order keeps the order it has until it is restarted. Test first: `aRandomOrderIsTheSameBeforeAndAfterTheItemsGetTheirIds`.

### 5. Review offered the folders of every session

Folders belong to a session (owner, 2026-11-21), but the review's Move menu and the change dialog listed the whole library, in library order. They now list the session's folders in tray order, and the groups follow that order. A move already set into a folder of another session keeps its name and is still applied. Test first. `ApplyTest` waited for the library to load; it now waits for the group of the folder.

### 6. The Apply question, and long lists of failures

- Applying only moves asked "0 will be deleted permanently and 5 moved … Deleted photos and videos cannot be recovered" with a red "Delete and move". It now names only what will happen: "5 will be moved into their folders. Nothing is deleted." / **Move**; deletes alone: **Delete**; both: as before. The old test's sentence for one delete and no move changed with it.
- Both result dialogs built one text line per failure at once: 3,000 for 3,000 failures (a card taken out). They build only the lines on screen now.
- Tests first; the "both" case seen failing with its label swapped. No golden image changed.

### 7. Find Duplicates missed picks inside a hidden folder

A `.nomedia` hides everything below it, but the walk only looked for one from the picked folder down. Picking `Backup/2020` with the `.nomedia` in `Backup`, or a single photo in there, found nothing, although "Hidden folders" was on. The folders above are looked at too. Test first.

### 8. A scan with nothing new spent its time asking the database about pairs

A scan runs each time a session is opened. For "Same scene" each photo pair's saved verdict was one query. Measured with a temporary test (2,000 unchanged photos 5 s apart, 8 neighbours each: the densest case the rules allow; this build machine): about 900 ms, against 65 ms without "Same scene". The verdicts are now read together when the first pair is judged, and kept by position (two numbers), not by path: about 130 ms. The first scan's own verdicts are reused within the scan too. Details: `docs/performance.md` §1.5. A saved verdict still counts only while both photos are unchanged (`aSavedVerdictHoldsOnlyWhileBothPhotosAreUnchanged`, seen failing with the check removed).

### 9. Undo or a thumbnail tapped while a card flies off

A decision counts when its card is gone (180 ms). An Undo tapped before that undid the photo *before* it, and the decision just made was lost; a tapped thumbnail lost it too. Both now wait for the card (the tap is ignored while it flies), as every other button already did. Test first: `undoAndTheStripWaitUntilTheCardFlyingOffIsGone`.

### 10. What the audit found and left as it is

- **Structure:** sound. Features never depend on each other, rules are pure Kotlin with tests, screens are stateless, writes are batched. Largest production file 564 lines.
- **Organizing and sorting:** O(1) per swipe, batched saves, an interrupted Apply can be repeated. Ties (same second) keep the listing's order. Names sort by character ("IMG_10" before "IMG_2"): camera names are padded, so it was left.
- **Deduplicator:** well staged (size → both ends → whole file; one decode per photo, saved; pairs of hashes; ORB only where needed); every file is checked again just before it is deleted. The thresholds are untested on real photos.
- **For the owner** (`handoff.md` §13): the camera-folder rule can prefer a smaller copy; hidden folders in the organizer; RAW + JPEG pairs; Apply when leaving the app. Roadmap: `handoff.md` §12, recommended order.

### Final state

`scripts/verify.sh` green on every commit of the branch: 714 tests at the last (699 + 15 new), 0 failing; Android Lint 0 issues; release `classes.dex` 4,425,388 bytes (+5,460); no golden image changed. Each new test was seen failing without its change. **Not verified:** anything on a phone (none here): the SD-card behaviour, the flush before deleting, and every speed figure (build machine only).

**Next:** the device check (`handoff.md` §11, item 10 first).

## 2026-12-12 (third task) — Find Duplicates: the write lock set up too late

**Asked:** the same task as the second one (fix the failing test, on a new branch, with a pull request into `main`): `main`'s own CI failed after pull request 7 was merged.

**Starting point:** `main` at `087fd2f` (pull request 7 merged). Its CI (run 48976776403) failed `ReviewTest.eachSectionHasItsOwnSortMenu` with `UncaughtExceptionsBeforeTest`. The exception an earlier test left, printed by the second task's §1: a `NullPointerException` on `Mutex.lock` in `ResultsViewModel.write`, the lock (`writing`) being null, while `ResultsViewModelTest.aHiddenOriginalIsKeptOverASmallerCopyAlsoFromTheSavedResults` opened a screen. The stack ends in the screen's constructor, at the `viewModelScope.launch` of `init`.

### 1. Cause: the lock was declared after `init`

The second task added `private val writing = Mutex()` next to `write`, near the end of the class, below `init`. Kotlin runs property initialisers and `init` blocks in the order written, so while `init` runs, `writing` is still null. `init` starts the screen's work on `Dispatchers.Main.immediate` from the main thread, so the work runs inside the constructor until it has to wait; coroutines started meanwhile are queued on the same thread and run before the outer `launch` returns, still inside the constructor. A switch to another thread (the database's, the grouping's) does not wait when that thread has already finished by the time the main thread checks, which is rare but happens on a busy CI machine. When every switch on the way answers that quickly, the work gets to the summary write (`regroupNow` → `saveSummary` → `write`) before the constructor reaches `writing`, and the lock is null. The second task's CI runs and probes did not hit it; `main`'s run did. The same can happen on a phone, where it would end the app.

The other two locks in the app (`NewSessionViewModel.saving`, `LocationStepViewModel.saving`) are also declared after `init`, but their `init` only collects a stored list and never reaches a save, so they are left as they are. `ResultsViewModel.paused`, also declared after `init`, is set back to `false` by its initialiser, the value the work there gives it anyway.

### 2. Fix: the lock declared before `init`

`writing` and its comment move up, above `init`, with a line saying why it has to stay there. No other change.

**Not test-first:** a test that fails without the change would need every thread switch on the way to answer before the main thread checks. The grouping's switch to `Dispatchers.Default` and the scanner's are fixed in the code, so a test cannot make them answer at once without the screen taking its dispatchers from outside, a larger change than this fix. The evidence is `main`'s CI run 48976776403 and Kotlin's rule on the order of initialisation; the existing tests check that the screen still works.

### Final state

Green (CI of `f1e13fd`, run 48978259345): 699 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 4,419,928 bytes, the same as `main` (the lock only moved). One green run cannot show that the rare failure is gone; the order of initialisation can, as §1 says. Not verified: the app on a real device (no device or emulator in the cloud).

## 2026-12-12 (second task) — Find Duplicates: the flaky results test

**Asked:** make CI print where the failing test stalls, then find the cause and fix it on a new branch, with a pull request into `main`.

**Starting point:** `main` at `0923503` (pull request 6 merged). Its CI failed `ResultsViewModelTest.unmarkAllPutsTheMarkedSuggestionsShownBackAndKeepsExactCopiesMarked` twice (the run and its re-run): a 20 s wait timed out. Gradle's console names only `CoroutineDebugging.kt:42`, and CI's report files cannot be downloaded from this container.

### 1. CI prints where a failing test failed

`scripts/report-metrics.sh` now also prints, for each failing test, the start of its stack, every frame of the project's own code and each cause, read from the JUnit result files. Checked on a hand-made result file.

### 2. The failure caught with its line

A temporary workflow (`.github/workflows/flaky-probe.yml`, taken out again in the last commit) ran `ResultsViewModelTest` alone 12 times and the whole `:app` suite 3 times on `18258c7` (no app code changed). 2 of the 12 class runs failed `theLastKeptPhotoCannotBeMarkedAndChoicesSurviveReopening` at line 139: the store held the later choice (the barrier) and not the earlier one. Two choices made one after the other had been stored in the opposite order.

### 3. Cause: the choices raced for the database; fix: one after another

`ResultsViewModel.write` started each write in its own coroutine, and each Room call switches to Room's query threads (`Dispatchers.IO` by default), where two writes race for the one writer connection and can commit in either order. For the user: Mark then Unmark, done quickly, could be stored as Mark, and the reopened session showed the earlier choice. For the test that timed out on `main`: when Unmark all's write landed before Mark all's, the copy stayed marked in the store and the wait for it to be cleared never ended.

- **Fix:** writes take a fair lock (`Mutex`), as `SearchLocationsViewModel` already does. Each write queues for it on the main thread before its first suspension, so the queue keeps the order of the calls.
- **Test first:** `quickChoicesAreStoredInTheOrderMade`: delete then keep the same photo 100 times with no pause, then one choice on another photo (the barrier); once the barrier is stored, the last choice must be stored and the reopened screen must show it. In the probe, with `main`'s `ResultsViewModel.kt` checked out (no fix), it failed in 1 of 6 class runs, twice (20 and 100 rounds), each time with an earlier "delete" stored. It fails only sometimes without the fix because it is a race between threads; a test that always fails would need a way to steer Room's threads. With the fix it has not failed in any run since.
- **Why the 2026-12-12 test (§6 of the first task) passed without a fix:** it waited for the screen between taps, so its writes never overlapped.

### 4. The unmark-all test's own wait

With the fix, the test failed in a new way (CI of `4b89f09`, and 3 of 17 probe runs): reopened, the copy showed as marked. Its wait, "the copy is not stored", is also true before Mark all's write lands, so the reopened screen could read the store between the two writes. It now waits for a later choice (the exact copy's, which does not change the screen), as the last-kept test does, and checks every stored choice. Not failed since.

### 5. Writes still running after a test ended

CI of `dcaf76c` failed `ReviewTest.eachSectionHasItsOwnSortMenu`: `runTest` reported exceptions left by two earlier `ResultsViewModelTest` tests. Both end right after reopening a session, and the reopened screen's summary write was still running. The exceptions' messages were cut away; inferred, not seen: the write reached the database after Robolectric had closed it between tests.

- `scripts/report-metrics.sh` now also prints suppressed exceptions (how `runTest` reports them).
- `ResultsViewModelTest` closes each screen it opened after the test, as leaving the screen does (its scope is cancelled), and waits for its work to end. Writes are not cancelled by leaving, so they land first.
- Store waits run the main thread meanwhile: a write waiting for the lock continues there.

### 6. The stop test: timed out once more, not reproduced since

`aStoppedScanIsNotReplacedByTheLastResultsWhenAnOptionChanges` timed out once in the probe on `dcaf76c` (class run 7 of 15), in its wait for "Scanning" after Scan again (line 321). Reading the code, "Scanning" is set before `rescan()` returns, so the cause is not known. After step 5 the probe ran it 25 times alone and the class 10 times with notes on its states, and the suite twice: no failure. A last round ran the class 30 times and the suite 3 times: the class passed every time, and its notes showed "Scanning" set on the main thread before `rescan()` returned, as the code says. So the stop test passed 65 class runs and 5 suite runs after step 5; recorded in `handoff.md` §13 in case it comes back.

`ApplyTest.aFailedItemKeepsItsDecisionAndIsRetriedByApplyingAgain` (an older known flake in the organizer, not touched here) timed out in CI of `18258c7`, before any change here, and once more in suite run 1 of that last round (`ApplyTest.kt:110`, its 5 s wait for the apply to finish); its `handoff.md` §13 row has the dates.

### Final state (CI of `d6fea6a` and `153d78d`)

Green: 699 tests, 0 failing (434 in `:app`); Android Lint 0 issues; release `classes.dex` 4,419,928 bytes. Against `main` (698 tests, 4,419,720 bytes): one test more, and 208 bytes for the write lock. The last commit takes the probe out and changes no code or test. Not verified: the app on a real device (no device or emulator in the cloud); the write order on a phone, where it is the same code on real threads.

## 2026-12-12 — Review, merge with main, v1.0.0 and F-Droid

**Asked:** check the last two commits of `claude/gallant-ride-4or2z1` (the card's long-press folder list and its half seventh row), merge the branch with `main` (pull request 6, which GitHub reported as conflicting) keeping the newest lines, prepare release v1.0.0 for F-Droid (structure of the owner's `assist` repository as the reference, current F-Droid documentation), and write the README in the style of the owner's `llmcentral` (screenshots to be added by the owner).

**Container:** the cloud container cannot reach `dl.google.com` (the proxy refuses it), so the Android SDK cannot be installed and no Gradle build runs here. `scripts/verify.sh` runs in CI only; every number below is read from the CI log of the commit named.

### 1. CI prints the numbers to compare against

`scripts/report-metrics.sh` (new) reads the last gate's outputs: tests per module, Android Lint issues per category, release `classes.dex`; CI runs it after the gate, also when it fails. Checked locally on hand-made result files (8 tests, 1 failing, 1 skipped; 2 Lint issues in 2 categories; two dex files and a profile in a zip). It changes no app code, so its CI run is the baseline of the branch's tree.

**Baseline** (CI run of `84bf3fb`, the branch's two commits plus step 1): `scripts/verify.sh` green, 644 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 4,374,064 bytes; the same as `handoff.md` recorded on 2026-12-11.

### Review of the branch's two commits

- **`af86ab0` — long-press the photo for a list of folders.** Correct. The list is anchored where the finger went down, in the card's own coordinates (the gesture sits before `graphicsLayer`, so the tilt and offset of a drag do not move the anchor); the menu's height is `6½ × 48 dp` plus its own 8 dp padding top and bottom; it closes on a drag, a fly-off, undo, reset and a new card (`DeckState.showMenu(null)`); a chosen folder goes through the same `moveTo` as a drop on the tray (`OrganizerRoutes.kt`), so a list move and a tray move cannot drift apart. The gesture waits in the main pass and consumes nothing that moves, so a swipe still works and a video's tap area still gets its tap (the lesson is in `CLAUDE.md`). Tests: `CardFolderMenuTest` (13, real gestures) and `AppNavigationTest`'s route test. One cosmetic point, left as it is: the line under a folder's name shows its parent folder's name, which for a folder at the top of a volume is the volume's own name (for example "0" for `/storage/emulated/0/Pictures`).
- **`47e504b` — half a seventh row.** Correct: `VISIBLE_ROWS = 6.5f` gives 328 dp, the test checks that height and that row 7 is partly in view and row 8 is not, and the docs say the same. Its CI run was green.

### 2. Merge with `main`

`main` was nine commits ahead (the 2026-11-30 work, merged through pull request 5). Merged `origin/main` (`cf5fac8`) into the branch. Every code file merged on its own; only four documents conflicted, all because both sides added an entry in the same place:

- `CHANGES.md`: both entries kept, newest first (2026-12-12, 2026-12-11, 2026-11-30), in the contents list too.
- `CLAUDE.md`: both sets of pitfalls kept (main's three on storage access in Robolectric, label fitting and stale test results; the branch's two on a gesture beside a drag and outside taps in Robolectric). The state line now also names the card folder list.
- `SUMMARY.md`: `AppNavigationTest`'s row keeps main's longer text and adds the branch's route test.
- `handoff.md`: header and branch line rewritten for the merged state; both sides' known-issue rows kept; the numbers table shows both sides until the merged numbers are measured.

Checked that nothing was lost or doubled: the merged tree's difference to `main`, documents aside, is line for line the branch's own difference to its base (`git diff 91b2663 84bf3fb`; only line offsets differ). `main` touched none of the swipe files; `SwipeScreen`'s new `folderMenu` has a default, the folder picker's new `mode` has a default, and no import, string name or test name is doubled.

Verified (CI run of `c297051`): green, 698 tests, 0 failing (`main`'s 682 plus the branch's 16), Android Lint 0 issues, release `classes.dex` 4,419,720 bytes (`main`'s 4,411,072 + 8,648 for the card folder list; it added 9,160 on its own base).

### 3. Version 1.0.0 and the store listing

- `app-versionName` 1.0.0; `app-versionCode` stays 1, as nothing was released before. `changelogs/1.txt` rewritten for the first release (387 characters of F-Droid's 500).
- `short_description.txt` (76 of 80 characters) now names both tools. `full_description.txt` (about 1,400 of 4,000) was out of date: it called the app an early development version and listed Settings and duplicate finding as planned. Rewritten from what the code does (`SUMMARY.md` §1), grouped as Swipe & Organize, Find Duplicates, settings, permissions; every point was checked against the feature table, and "no internet permission" against the manifest and `PermissionsTest`.
- Store icon `images/icon.png` (512×512), drawn by the new `scripts/store-icon.py` from the launcher icon's own shapes and colours (the launcher icon is vector only, so there was no picture to use); looked at: the tilted back card, the front card with the hills and the sun, on the green background with rounded corners.

### 4. Release workflow and `RELEASE.md`

Modelled on LLM Central's release set-up (`assist`: `release.yml`, `RELEASE.md`), adapted to this project and checked against F-Droid's current pages (Inclusion Policy, Quick Start Guide, descriptions and screenshots, Reproducible Builds, Build Metadata Reference; read 2026-12-12).

- `.github/workflows/release.yml`: for a tag `v<versionName>` it checks tag, version (read from the version catalog) and changelog length, builds the unsigned release APK without Gradle's build cache, **builds it a second time from a fresh clone in another folder and requires identical bytes** (new compared with LLM Central, where this was checked by hand), signs with apksigner from build-tools 34 (F-Droid's page: 35 and later make APKs its check cannot verify), runs `apksigcopier compare` and publishes `PhotoOrganizer-<version>.apk` with the changelog, the APK's SHA-256 and the signing certificate's SHA-256 in the release notes. Dry runs from the Actions tab (test or real key) or a pull request into `main` that changes a build file. The version-check step was run locally on the real catalog: a matching tag passes, `v1.0.1` fails with the expected message, a branch passes; every step's script passes `bash -n`.
- `RELEASE.md`: the to-do list with who does what, store files, signing key and secrets, publishing, F-Droid eligibility, the fdroiddata recipe draft and the fixes to try if F-Droid's build differs. The recipe needs `UpdateCheckData` because the version is in `gradle/libs.versions.toml`, not in `app/build.gradle.kts` where F-Droid looks; its patterns were run against the catalog (they read 1 and 1.0.0) and the recipe parses as YAML.
- Not added: F-Droid's suggested R8 keep rules for `kotlinx.coroutines` and turning off the resource shrinker or the start-up profile. Nothing has shown them needed (`proguard-rules.pro` takes only what a build proves), and the profile helps start-up; `RELEASE.md` §6 lists them as the fixes for a mismatch.
- Verified (Release workflow's dry run on pull request 6, at `8341fde`, test key): version check passed; the two unsigned release APKs, built in different folders, were byte-identical; signed with APK Signature Schemes v2 and v3 by apksigner 34; `apksigcopier compare` passed; nothing published. Not verified: that F-Droid's own build server makes the same bytes (it builds on Debian with its own JDK and SDK; `RELEASE.md` §6 has the fixes to try), and a run with the real key (the owner's secrets).
- Found while reading: the repository is private, and the Inclusion Policy asks for three months of public development (with exceptions); both are in the to-do list.

### 5. README and its badges

- `README.md` (new; the repository had none), laid out like LLM Central's: icon and name, one-line pitch, "Get it on" buttons (GitHub now; F-Droid and Obtainium written but commented out until the app is listed), four chips (Android 8.0+, release, APK size, license), why the app exists, screenshots, features in three groups, download, building, credits, license. Every feature line was checked against the store description and the manifest (the only permission is file access). The screenshots section holds the finished block for `phoneScreenshots/1.png`… in a comment, with "Screenshots are on their way." shown until the owner adds the pictures.
- `scripts/readme-badges.py` (new) draws the 14 badges in `artwork/readme/` (light and dark). Same shapes, sizes and text positions as LLM Central's generator (`tools/readme-badges/generate.mjs`), rewritten in Python because it needs no npm packages: fontTools (a widely used package, not a project dependency) outlines Inter, since GitHub shows README pictures without loading fonts. Colours are this app's own fixed green scheme (`FallbackColors.kt`), so the badges match the app; version and minimum Android are read from the version catalog. Looked at: all 14 rendered to PNG on a white and on GitHub's dark background, text and logos sharp and inside their shapes.

### 6. A Find Duplicates test that failed once: looked into, not a code fault so far

CI of `455ba4a` (which changed no Kotlin) failed one test, `ResultsViewModelTest.unmarkAllPutsTheMarkedSuggestionsShownBackAndKeepsExactCopiesMarked`, with a timeout (20 s); the same code had passed in the run before, and that run's build was slow (23 minutes, cold cache). Hypothesis from the code: `ResultsViewModel.write` starts each database write in its own coroutine, so a quick Mark all then Unmark all might be stored in the wrong order (the search-locations screen queues its writes behind a fair lock for this reason).

- Tested first: `8341fde` added a test that tapped Mark all and Unmark all 20 times, then Mark all, and required the last choice to be the one stored. It **passed without any fix** (CI: 699 tests, 0 failing), and the test that had failed passed too. So the wrong-order theory is not shown, and no app code was changed.
- That test and its loop changes are taken out again (this commit), because the project's rule is that a new test must first be seen failing; the failure is recorded in `handoff.md` §13 as a rare flake, with what to try if it comes back.
- Later the same day the wrong order was shown after all, and fixed: see the second task's entry.

### Final state (CI of `99ddf4e`)

Green: 698 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 4,419,720 bytes; unsigned release APK 2,597,188 bytes. Against the baseline (644 tests, `classes.dex` 4,374,064): the difference is all `main`'s merged work; steps 3 to 6 changed no app code. Not verified anywhere: the app on a real device (no device or emulator in the cloud).

The next documents-only commit (`70a2853`) failed one other `ResultsViewModelTest` test the same way (a 20 s wait), so that class is flaky in CI; recorded in `handoff.md` §13 with the suspects. Not fixed here: each try needs a CI run, and the cause is not known yet.

## 2026-12-11 — Swipe card: long-press list of folders

**Asked:** another way to put photos into folders: long-press anywhere on the photo for a list of folders (6 at once, scrollable, no colour dot, minimal but distinguishable), a tap on a folder is a move decision, a tap elsewhere on the photo hides the list; battery, speed and correctness checked.

**Owner's decisions** (the recommendations, 2026-12-11): a drag after the long press closes the list and swipes or carries as before; a session without folders shows "Add folders" (opens the folder picker); two folders of the same name show their parent folder; always on, no setting (no recommendation was given on this question, so the smallest change was chosen; a `SwiperConfig` switch is easy to add if wanted).

**Built**
- `swipe/FolderMenuUi.kt` (new): `FolderMenuUi` (folders, choose, add; given to `SwipeScreen` apart from the tray, so it works with the tray hidden), `CardFolderMenu` (a Material `DropdownMenu` like the app's five other menus, anchored at the finger: names only, `VISIBLE_ROWS` = 6 rows of 48 dp, then it scrolls; parent folder in `bodySmall` / `onSurfaceVariant` only when names clash; the reopened photo's folder has a trailing check and is `selected` for TalkBack; "Add folders" reuses `picker_add_folder`), `opensFolderMenu` (the long press, TalkBack action "Move to folder").
- `SwipeDeck.kt`: the list's open point lives in `DeckState` and is read through its owner card (`menuOf(id)`, as `offsetOf`), so it can never show over the next card; a drag, a fly-off (buttons too), a move and a new card close it; one `LongPress` haptic when it opens (only with vibration on).
- `OrganizerRoutes.kt`: one `moveTo` for a tray tap and the list (same fly-off, tick, `viewModel.move`).
- New string `card_move_to_folder` ("Move to folder"), tags `CARD_FOLDER_MENU`, `CARD_FOLDER_ADD`, `cardFolder(id)`.

**Gesture design (why).** The long press is a second `pointerInput` beside the drag, not part of it: it never consumes movement, so every swipe and carry rule is unchanged (the drag consuming movement past the touch slop cancels the long press). Two bugs were found by the tests and fixed before commit: (1) waiting for the finger in the `Initial` pass handed the same down to `awaitLongPressOrCancellation`, which cancelled on a playing video (its tap area takes the down): it now waits in the main pass, like `tileGestures`; (2) consuming the release after the long press turned a following drag into a cancel (`detectDragGestures` treats a consumed release as one): the handler now lets go once the finger moves past the touch slop and takes only the release of a finger held still (so it is not also a tap that pauses a video or presses a card button). A tap outside the open list and Back are the menu's own: Compose's `PopupLayout.onTouchEvent` dismisses on a touch outside and keeps it, so the tap never reaches the card (read in the 1.12 class, not assumed).

**Battery / speed.** Nothing runs while the finger is held (the long press is a timeout, no frames); the list exists only while open; no work per frame was added to the deck (its layer reads are unchanged). Proven by `holdingTheFingerAfterTheListOpensLetsTheScreenRest`, which ran out of memory (`waitForIdle` never returned) when the code was changed on purpose to ask for frames while the list is open.

**Verified**
- Tests first: 11 of the 14 new tests failed before the change (behaviour, not compilation); the 3 that passed at once (a tap or swipe never opens it; a tap outside only closes it; no list without `FolderMenuUi`) each failed on a deliberately broken version, as did the drag, video and frame tests (6 mutations, each failing for its intended reason, then restored).
- `scripts/verify.sh` green: 644 tests, 0 failing (628 before: +13 `CardFolderMenuTest`, +1 `AppNavigationTest` through the real route with the tray hidden, +2 screenshots); Android Lint 0 issues; release `classes.dex` 4,374,064 bytes (+9,160).
- Screenshots looked at: `organizer_card_folder_menu_light.png` (9 folders, 6 rows shown, "Screenshots / Pictures"), `organizer_card_folder_menu_reopened_dark.png` (opened upwards near the bottom, check on the chosen folder).
- UI consistency: checklist for this one region (menus 5 of 5 use `DropdownMenu`); checked by the author, not a separate agent.

**Not verified (no device):** the feel and the long-press time; a menu window appearing under a finger that is still down; the real outside tap (Robolectric cannot route it, the test gives it to the menu's window the way Android does); smooth scrolling of a long list; TalkBack reading. Listed in `handoff.md` §11 item 5b.

**Follow-up, same day — half a seventh row** (owner's choice: menus have no scrollbar, so nothing showed that a list of more than 6 folders scrolls). `VISIBLE_ROWS` = 6.5: the list is 6½ rows of 48 dp plus its padding (328 dp instead of 304), the seventh row cut through its name. Test first: `moreThanSixFoldersShowSixAndAHalfRowsAndTheRestScrollsIntoView` failed before the change (expected 328, was 304), and now also checks that row 7 is partly in view and row 8 is not. `organizer_card_folder_menu_light.png` re-recorded and looked at ("Work" cut in half under "Recipes"); the dark image (4 folders) is unchanged.

## 2026-11-30 — Find Duplicates: predefined search locations, settings fixes, mark/unmark; folder step's Skip

Owner's task: (1) Find Duplicates settings: shorter "Exact copies" summary; the "Sort sets by" choice "Space freed" ran out of its segment when ticked — give "Date" less room. (2) Predefined search locations: a list in Settings (add, remove, reorder) offered in every new scan in a step of its own (tick, Select all, remove, add, Save; Skip ignores them); in Swipe & Organize, Skip no longer includes the universal folders, the hint saying so goes, and each list's bar gets Select all / Unselect all. (3) Results: "Mark all suggestions" becomes "Unmark all suggestions" once every suggestion shown is marked. (4) Question: what "Not duplicates" and "Accept" do on a set's page.

Owner's answers (asked at the start): the new step comes after the picker, and the picker no longer needs a pick (a scan of only predefined folders); the step shows even with no predefined locations saved.

Baseline on the clean tree (`91b2663`, the owner's merge of the deduplicator branch): `scripts/verify.sh` green, 628 tests, 0 failing, Android Lint 0 issues in every category, release `classes.dex` 4,364,904 bytes.

### Done

- **Settings segments fit their labels** (commit 1). Reproduced at 360 dp (new golden `dedup_settings_results_small.png`): "✓ Space freed" ran into the divider and was not shrunk, although its text has auto-size. Cause, read in Material 3's source (1.4.0, `SegmentedButtonContentMeasurePolicy`): the label is measured with the segment's full width and the check mark's 18 dp + 8 dp are added after, so the text never sees the overflow; the button keeps that room whether selected or not, and centres an unselected label over it. `SettingsSegmented` now measures each label and sizes the segments by `segmentWidths` (`SegmentWidths.kt`): equal while every label fits an equal share with full padding (every other row looks as before), otherwise each segment gets its label and the check mark's room — with full padding if all fit so, else with 2 dp — and the rest is shared equally, so "Date" gives way; with too little room even then, in proportion. A width never depends on the selection, so nothing moves on a tap. The text is told the room it really has (`segmentLabelRoom`), so shrinking works as the last resort. A first version that reserved the full padding for the text made the 320 dp / 1.5× Theme row worse ("Ligh", "Dar"), caught by its golden image; the final rule shows all three whole there. "Exact copies" now reads "Byte-identical files, always found". Tests first: `SegmentWidthsTest` — with equal widths put back on purpose, three of its six fail ("Date gives way: [98.3, 98.3, 98.3]").
- **Question 4, and a cut label found by it** (commit 2). On a set's page, **Not duplicates** (similar and same-scene sets only) records every pair of the set's photos as not duplicates — for good, in every session (`ResultsViewModel.dismiss`, the `not_duplicate` table) — removes the set and opens the next one; nothing is deleted or marked. **Accept suggestions** marks the set's dashed suggestions for deletion (solid), like "Mark all suggestions" for one set; it is off when none is open, and nothing is deleted until Delete in the results bar (with its question and Undo). The button showed only "Accept": its label "Accept suggestions" had one line and no ellipsis, so on a phone narrower than the 411 dp screenshots the second word wrapped away. The results bar's "Mark all suggestions" ended in "…" the same way. Both, and "Not duplicates", now shrink as far as needed to show whole (`FittedLabel`). Tests first: `theBarsLabelsShowWholeOnA360DpPhone` in `DedupSetDetailTest` and `DedupScreensTest` (with the new `assertTextFits`, from the laid-out text) failed with `"Accept suggestions" does not fit` and `"Mark all suggestions" does not fit`.
- **Mark all ↔ Unmark all suggestions** (commit 3). Once no suggestion of the sets shown is open and at least one is marked, the results bar's button reads **Unmark all suggestions** and puts those back to open (dashed): their choices are cleared, in the store too. A "suggestion" is a member proposed only as one (`Proposal.SUGGEST_DELETE`: similar photos, and exact copies when "Mark exact copies" is off), whether marked one by one or by Mark all; exact copies marked by default and photos the user chose to keep are untouched. Like Mark all it acts on the kind shown. With "Mark similar suggestions too" on, nothing is a suggestion (they are proposed for deletion), so neither appears — as before. Tests first, each seen failing with the behaviour broken on purpose (Unmark doing nothing; the button never turning): `ResultsViewModelTest.unmarkAllPutsTheMarkedSuggestionsShownBack…` (real scanner and database, reopened afterwards), `DedupResultsRouteTest.markAllTurnsIntoUnmarkAll…` (through the real route, per `CLAUDE.md`), `DedupScreensTest.withEverySuggestionShownMarked…` and `unmarkAllShowsWholeOnA360DpPhone`.
- **Folder step: Skip without universal folders, Select all per list** (commit 4). Skip (nothing ticked) now starts a session without folders; it used to include every universal folder, which the owner found misleading. The note "Universal folders are included if “Skip” is selected" is gone, and Settings → Universal folders no longer promises it ("…where you tick the ones the session gets"); `project.md` §4 updated. Each list's bar has **Select all**, reading **Unselect all** once every folder of that list is ticked (`FolderStepState.tickAll` / `allTicked`, `NewSessionViewModel.tickAllFolders`). The bars got crowded on a small phone with large text (screenshots at 320 dp: the sort menu squeezed to "≡ …"; at 1.5× "Select all" vanished from the Universal bar and was cut on the other), so a bar now keeps title, buttons and chevron on one line only when they fit and otherwise puts the buttons on a line under the title (`SectionHeader.kt`, `SectionBarLayout`), and beside the sort menu the menu's label gives way. New golden `organizer_picker_folders_small.png` (320 dp). Tests: `FolderStepStateTest` (Skip gives no folder; Select all per list), `NewSessionViewModelTest` (`skippingGivesNoFolderNotEvenTheUniversalOnes` replaces the old Skip test — the requirement changed; `selectAllUniversalStartsWithEveryUniversalFolder`), `OrganizerScreensTest` (the hint gone, each bar's button and label, `bothBarsKeepSelectAllWholeOnASmallPhoneWithLargeText`); the old Skip rule, a `tickAll` that does nothing and an `allTicked` that is never true each failed them, and forcing the bar onto one line failed the last one (`"Universal folders · 1" does not fit: it needs 199.5 px, has 106 px`). `eachSectionCollapsesOnItsOwn` now taps the Selected bar by its title: its middle holds the buttons.
- **Label-fit tests corrected.** `assertTextFits` (commit 2) first used `hasVisualOverflow` in Robolectric's default graphics mode, which does not measure real text ("Select all" came out 11 px wide); and even with real measuring, a short label reports "overflow" because its paragraph is laid out at the full width allowed. It now checks the label's natural width against the width it was given (and no hidden line), and every such test runs with `@GraphicsMode(NATIVE)` on the test alone. The step-2 tests were checked again this way: with the old one-line labels they fail with "needs 127.5 px, has 112 px" (Accept suggestions), 134.5 / 112 (Mark all), 152.5 / 112 (Unmark all).
- **Shared pieces moved** (commit 5, no behaviour change): `ColumnReorder` (drag to reorder, with TalkBack move actions; its test moved too) and the bar layout of step 4 (`SectionBarLayout`) went from `:feature:organizer` to `:core:designsystem`, because Find Duplicates' search locations need both and features never depend on each other. The handle's TalkBack words are now passed in (the design system has no string resources, as with `SettingsChoice`'s `cancelLabel`); the organizer's `FolderDragHandle` supplies its own. Golden images unchanged.
- **Predefined search locations: stored, and their Settings page** (commit 6). Settings → Find Duplicates → Where to look starts with **Predefined search locations** (naming them, or "None: each scan checks only what you pick"), which opens a page like Universal folders: the folders in their order, × to remove, a handle to drag (TalkBack: move up / down), "Add folders"; every change stored at once. Stored in the shared settings file (`dedup_search_locations`: the paths joined by NUL, the one character a path cannot hold, each once, in order), apart from `DedupConfig`: Reset keeps them (like universal folders, they have a page of their own) and changing them never rescans a session. Adding opens the organizer's folder picker, handed over by `:app` (`rememberFolderPicking` → `FolderPickerSlot`, the way `:app` already hands over the source picker), in a new `LOCATIONS` mode: no "New folder here" (an empty new folder has nothing to check) and "Tick the folders to look in…". Tests first, each seen failing with its behaviour broken on purpose: `SearchLocationsSettingsTest` (order, odd characters, once each, Reset keeps them; a comma separator without de-duplicating failed two), `SearchLocationsTest` (real settings file; a reorder on a stale list brought a removed folder back), `DedupSettingsScreenTest` (row text and link), `FolderPickerTest` (no "New folder" in `LOCATIONS` mode), `AppNavigationTest` (through the real route: with the row not wired it timed out). One more check showed the ViewModel's own duplicate filter changed nothing (the store keeps each path once), so it was removed. New golden `dedup_search_locations_light.png`; `dedup_settings_light.png` re-recorded for the new row.
- **A new scan offers the predefined search locations** (commit 7). New scan → picker → **Next** (ticking is optional now: the owner chose this, so a scan of the predefined folders alone needs no picking; with nothing ticked the picker says "Tick folders or photos to check, or go on to your predefined locations.") → the step **Predefined search locations**: the stored folders, unticked, Select all / Unselect all on the list's bar, × to remove, "Add folders" (the organizer's picker in `LOCATIONS` mode; added folders come ticked), **Save** in the top bar while the list differs from the stored one (ticks are this scan's choice, never saved) → **Find duplicates** checks what was picked and the ticked folders, each once; with nothing ticked the button says **Skip** (only what was picked); with nothing picked or ticked it is off. The step shows even with nothing saved (owner's choice). Back returns to the picker with its ticks; the results replace picker and step, so Back from them reaches the session list. The scan is named after its first folder ("Camera +2"), now from everything it checks. Tests first, each seen failing with its behaviour broken on purpose: `LocationStepStateTest` (4 rules broken, each caught by its test), `LocationStepTest` (Save writing nothing, a second tap starting twice, the button on with nothing to check), `PickSourcesRouteTest` (selection required again), `AppNavigationTest.aNewScanCanCheckOnlyAPredefinedLocationTicked…` (with only the step replaced by the results, Back no longer reached the list). That test runs on Android 10 (`@Config(sdk = Q)`, storage permission granted): Robolectric cannot answer Android 11's `Environment.isExternalStorageManager()` (it throws `ArrayIndexOutOfBoundsException` inside the framework whatever the app-op and uid set-up); the navigation is the same on every version. New goldens `dedup_location_step_light.png`, `dedup_location_step_small_large_font.png`.

### Checked against the request (nothing found missing in the code; open points for the owner)

- The Universal folders page told users Skip includes every universal folder: changed with Skip (commit 4).
- A predefined location deleted since is still offered; ticking it checks nothing there (`handoff.md` §13).
- With "Mark similar suggestions too" on, there are no suggestions to mark or unmark (as before); the set page's "Accept suggestions" does not turn into "Unaccept" (only the results bar's button was asked for). Both in `handoff.md` §13.
- Reset (Settings → Find Duplicates) keeps the predefined locations, like Swipe & Organize's Reset keeps universal folders.
- "Byte-identical" is written with a hyphen (the owner wrote "Byte identical").

### Verified

- `scripts/verify.sh` green before each of the seven commits; at the end 682 tests, 0 failing (+54), Android Lint 0 issues in every category, release `classes.dex` 4,411,072 bytes (+46,168: segment widths +4,376, label fit +192, unmark +3,820, folder step +3,520, design-system move +924, locations page +15,832, new-scan step +17,504).
- Every new test was seen failing with its behaviour broken on purpose (messages above). Two test helpers turned out blind and were fixed: `assertTextFits` (legacy graphics; `hasVisualOverflow`), and the bar test that passed with the bar forced onto one line until it also checked the title.
- Every recorded screenshot was looked at: `dedup_settings_results_small`, `dedup_settings_light`, `settings_small_large_font`, `organizer_picker_folders_light`, `…_small`, `…_small_large_font`, `universal_folders_light`, `dedup_search_locations_light`, `dedup_location_step_light`, `…_small_large_font`.
- One full gate hung for 20 minutes in `AppNavigationTest.aChangedSwipeDistanceOptionAppliesToTheOpenSession` at its first line (a settings DataStore write, before any screen; code this session did not touch); stopped, rerun green, and it passed in every other run. In `handoff.md` §13.

### Not verified

- Nothing ran on a phone: the step, the folder picker in its new mode, the bars' wrapping, and storage access on Android 11+ are verified by Robolectric tests and screenshots only. The end-to-end test of the new scan runs as Android 10, because Robolectric cannot answer Android 11's all-files-access check.

### Next

Device check (`handoff.md` §11, items 5 and 9 with the 2026-11-30 points), then the owner's photo test of the thresholds.

## 2026-11-28 (second task) — Find Duplicates: hidden-folder files judged by their real size

Owner's task: build the fix for open decision 1 of the review — files found only by the hidden-folder walk (`.nomedia` folders such as WhatsApp `Sent`, backups) were listed as 0 × 0, so "More pixels" could never prefer them: a full-size original in such a folder lost to a smaller indexed copy, which was proposed as the keeper while the original got "Delete?".

### Done

- **Engine** (commit 1): `Fingerprint` carries the file's full size as its header gives it (`fullWidth`, `fullHeight`; 0 when unknown), and `DedupEngine.analyze` fills a width and height the listing did not know from it (one fingerprint per unit of byte-identical files). The keeper rules, the "More pixels" badge and the size shown on the set page all read `MediaFile`, so they follow without other changes; a size the listing knew is never replaced. Test first: `DedupEngineTest.aHiddenOriginalWhoseSizeTheListingDidNotKnowIsKeptOverASmallerCopy` failed with `expected:</Backup/IMG_1.jpg> but was:</Pictures/IMG_1_small.jpg>` — the issue itself — and passes with the change.
- **Decoder and saved results** (commit 2): `GreyDecoder` returns the full size the header gives (`ImageDecoder`'s `info.size` on Android 9+, the bounds pass on 8), turned to match the decoded picture — Android 8's bounds are the stored, unturned size, and the picture decides whichever way a decoder reports it. Saved in `file_hash` (database version 5: `fullWidth`, `fullHeight`, nullable; automatic migration; `5.json` exported, its only change the two columns). Saved results from before have no size: such a row is decoded once more only when the listing gives no size (0 × 0), so existing saved data is fixed without recomputing every photo; a header without a size is saved as 0, so it is not asked again. No extra file read: the size comes with the decode the fingerprint needs anyway. Tests first, each seen failing for the reason it names: `DedupScannerTest.aPhotoTurnedByExif…` (full size `(0, 0)` before), the new `onAndroid8TheFullSizeIsTurnedAsThePictureIs` (`@Config(sdk = [26])`; with the turn disabled `expected (1536, 2048) but was (2048, 1536)` — the Android 9+ test alone did not catch that, as Robolectric's `ImageDecoder` already reports the turned size), `DatabaseMigrationTest.version4ResultsStayAndAHiddenFileWithoutItsFullSizeIsDecodedOnceMore` (0 decodes before; 2 instead of 1 when the "listing gives no size" condition is removed), and end to end `ResultsViewModelTest.aHiddenOriginalIsKeptOverASmallerCopyAlsoFromTheSavedResults` (real scanner and database, then a second scan from the saved results with 0 decodes: the keeper was `/sd/Pictures/IMG_1_small.jpg` before).
- Docs found stale and fixed: `SUMMARY.md` gave `PhotoDatabase` as version 3 (the code was at 4) and described only the version-1 migration test.

### Verified

- `scripts/verify.sh` green before each commit; at the end 628 tests, 0 failing (+4), Android Lint 0 issues, release `classes.dex` 4,364,904 bytes (+1,936). The exported `5.json` differs from `4.json` only by the two columns (and the identity hash).
- Every new test failed first for the reason it names; the Android 8 turn and the "listing gives no size" rule were each broken on purpose and caught.

### Not verified

- On a phone: real `ImageDecoder` / `BitmapFactory` header sizes for HEIC, PNG and WebP (only JPEG decoded here), and the database upgrade from an installed version-4 build (tested from the committed schema).

- **CI failed on a docs-only commit** (run 46111282642, `40cec34`; the same code passed on `ddfe06d`): `ResultsPresenterTest.aTapInTwentyThousandPhotosRebuildsOneSetNotAll` asserted a timing ratio (a tap under a quarter of building every set; 17.2 ms vs 2.9 ms here) that a busy, cache-cold runner did not meet. A time limit on a shared machine fails at random, so the test now checks the property itself: after the tap every untouched set is the very object shown before and only the tapped set is rebuilt (times still printed). With a cache that never reuses it fails, listing all 5,000 sets as rebuilt.

Noted, not fixed (owner: maybe later; both in `handoff.md` §13): a photo already gone when Delete reaches it is counted as deleted and freed; the set page's width × height may be the unturned size for photos listed by MediaStore.

### Next

Device check (`handoff.md` §11 item 9, now with the hidden-folder case).

## 2026-11-28 — Find Duplicates: adversarial review (UI, engine, performance)

Owner's task: a critical review of Find Duplicates — the UI and UX flow, each screen's buttons, the engine's results and methods, the settings and whether they apply, performance and battery; also what ORB is for and whether it can be left out, and whether exact mode should cover other file types (PDF, ZIP).

Baseline on the clean tree (`93eb6bb`): `scripts/verify.sh` green, 621 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 4,362,632 bytes.

### Done

- **The scan's CPU work ran on the main thread** (commit 1). `ResultsViewModel` starts the scan in `viewModelScope` (the main thread) and `DedupScanner.scan` never left it: file reads switched to the IO threads inside the reader, but every fingerprint (resampling a decode of up to 1023 px, the DCT, sharpness), every ORB keypoint set and every ORB match then ran on the main thread, one at a time — jank while scanning and four "workers" that could not use four cores. Only the pair search and the grouping had their own dispatcher. The analysis now runs on `Dispatchers.Default`. Test first: `DedupScanCacheTest.theScansCpuWorkRunsOffTheCallersThread` (the fake decode returns on the thread that then hashes) failed with "never on the caller's thread" and passes with the change. `docs/performance.md` §1.4 had listed this as checked and fine (file and database work only); corrected.
- **ORB keypoints were decoded about five times per photo** (commit 2) when a folder is listed out of capture order (MediaStore's order is not guaranteed: a restored backup, copied folders). Same-scene pairs were judged sorted by unit index, while the keypoint cache holds 32 photos; now they are judged in the order found — time order per folder — so the 9 photos around each one stay cached. Test first: `DedupEngineTest.eachPhotosKeypointsAreReadOnceWhateverTheListingOrder` (60 different scenes a second apart, scrambled listing) failed with 298 keypoint reads for 60 photos and reads 60 with the change; the sets are unchanged (star clustering does not depend on pair order; every engine test passes as before). Only the first scan gains: verdicts are saved.
- **"Mark all suggestions" could do nothing while it said otherwise** (commit 3). With a kind chosen in the chips, the bar counted the open suggestions of every set and enabled the button, but the button marks only the sets shown: under "Exact" it read "1 suggestion open" and did nothing when tapped (`markAllSuggestionsActsOnTheKindShown` even asserted that count). The count now covers the sets shown, like its button; the marked count and Delete still cover every set. And a filter whose last set went (deleted, Not duplicates) left an empty list under a chip that no longer existed, with no bar: the filter now falls back to all kinds. Tests first: the strengthened `markAllSuggestionsActsOnTheKindShown` (0 open under "Exact", nothing marked by the button) and the new `aFilterWhoseSetsAreGoneShowsEveryKindAgain` both failed before the change.

### Reviewed and judged sound (not changed)

- **Flow**: home card / Settings → session list (FAB "New scan") → picker → results (scan progress with Stop; "progress is saved") → set page (preview, rows with Keep over Delete, ‹ ›, Not duplicates, Accept, "Done · next set") → Compare (Keep A / both / B). Destructive actions sit at the bottom in the thumb zone, behind a question with counts per kind and a 5-second Undo; the set page cannot delete its last kept photo (button disabled, refusal in the ViewModel). The ‹ › and "Done · next" walk the sets shown, in the chosen order.
- **Settings**: five groups (where to look, what to find, how alike, which copy to keep, results) plus saved data and Reset; every option was traced to its use (2026-11-27 commit 15, each with a test). "Similar photos start at" sets the level only when results open; the "How alike" row on the results changes it after (by design).
- **Engine**: exact copies by size → both ends (SHA-256 of 16 KiB each) → whole file; pHash-64 (32 × 32 area average, DCT, median) with a blank gate and a shape gate; one all-pairs pass at the loosest radius, every level a filter; star sets (no chaining). Exact copies are always byte-for-byte; a stale MediaStore size cannot cause a wrong delete, because each photo is checked just before (size and date, a kept photo still there). The keeper and quality orders are consistent (tested on every triple).
- **ORB (question 4)**: it is used only to *confirm* "Same scene" pairs (one folder, within the time span, hashes more than 12 bits apart) and edited copies more than 24 bits apart. "Similar photos" never uses it. Turning off **Same scene** and **Edited copies** in Settings → What to find runs no ORB at all. Cost per photo that needs it: one more decode and one keypoint pass (2.5 ms on the build machine; a phone several times slower), < 0.1 ms per pair; verdicts are saved, so later scans pay nothing. Kept on by default: without it, either bursts would be missed or (at the hash radius alone) different pages and screens taken seconds apart would be offered for deletion.
- **Other file types in exact mode (question 5)**: not supported. The listing asks MediaStore for photos and videos only (`DedupListing`, `MEDIA_TYPE IN (image, video)`), and the hidden-folder walk keeps photo and video extensions. The exact stages themselves would work on any file. Not added: the app is a photo organizer (`project.md` §1), sets, thumbnails, Compare and the keeper rules are built around pictures, and a general file deduplicator needs its own scope rules (app folders, `Android/data`, archives). If wanted, it is a separate option: list `MEDIA_TYPE_NONE` / documents, exact stage only, a plain list instead of thumbnails.

### Verified

- `scripts/verify.sh` green before each commit; at the end 624 tests, 0 failing (+3), Android Lint 0 issues, release `classes.dex` 4,362,968 bytes (+336 over the baseline). No screen changed visually (screenshot comparison green, nothing re-recorded).
- Each new or strengthened test was seen failing without its change (messages quoted above).

### Not verified

- Nothing ran on a phone: the main-thread fix and the decode saving are shown by tests, not measured in frames or seconds.
- The first-scan "Same scene" step still judges one photo at a time (`docs/performance.md` §4 item 4).

### Next

Device check (`handoff.md` §11 item 9) on the benchmark APK; time a first scan of a camera folder and, if the "Same scene" step dominates, read keypoints ahead with the scan's workers.


## 2026-11-27 (second task) — Deduplicator built

Owner's decisions: permanent delete with a 5-second Undo after the confirmation; scans only while the screen is open; picked scope; no similar videos; one "Same scene" kind; the ORB detail check; several sessions like Swipe & Organize; a full settings page; screens as the mockup. Asked: plan every screen and the scanning logic step by step, build in organized commits, verify critically, then an adversarial review by a separate reviewer.

### Done

- Implementation plan [`docs/plans/2026-11-27-deduplicator-implementation.md`](docs/plans/2026-11-27-deduplicator-implementation.md): decisions, modules, tables, every parameter, each screen's logic, 16 commits.
- **`:core:media`** (commit 2): the thumbnail pipeline, image models, size/date formatting and zoom math moved out of `:feature:organizer` (with `git mv`, history kept), so the deduplicator shows the same thumbnails without depending on another feature. No behaviour change: 430 tests, screenshots unchanged, `classes.dex` 4,064,128 bytes (−4).
- **`:core:dedup`, exact stages** (commit 3): size → both-ends sample → full digest, each stage only on files still tied; a fake reader counts bytes read (unique sizes: 0; files differing at the start: 32 KiB each; files ≤ 32 KiB covered by their sample). Two tests passed at once and were shown failing on deliberately broken versions (size stage removed; full read forced).
- **Fingerprints** (commit 4): `GreyImage` (area resampling), pHash-64 with median, quality gate, sharpness, the 7 orientation variants from one DCT block (test: they equal the hashes of the mirrored and turned pictures). Generated test scenes (no binaries). Measured on 40 generated scenes: copies ≤ 4 bits, unrelated pairs from 16 (5th percentile 26, median 32) — so **Loose (16) can false-match rarely** and stays a user choice; blank 0.003 against photos ≥ 27,000 for the quality gate. Two failures on the way were test-image faults, fixed in the test images: an "enlarged" picture is blocky, not blurred (real box blur now); all scenes shared one lighting gradient (each has its own now).
- **Pairs, sets, keeper** (commit 5): all pairs within the loosest radius once (4 workers), best-first star sets, keeper rules and the quality order. Bugs caught by the new tests before committing: the stored distance of a turned copy was not the smallest over its variants (oracle test); a pair listed twice put a photo in a set twice (one-set-per-point test); a refactor filtered `taken` once before the loop instead of at each step (would have let a member become a centre again).
- **ORB** (commit 6): FAST-9, steered BRIEF-256, ratio-test matching and 3-point affine RANSAC in Kotlin, no library. Measured on 12 generated scenes: a step aside with a 5° turn and 6 % zoom gives ≥ 24 agreeing keypoints (median 46), an 8° / 15 % move 18, unrelated scenes ≤ 4; 2.5 ms per photo, < 0.1 ms per pair. The confirm threshold stays 20 (precision first: a false "same scene" suggests deleting a different photo).
- **Engine and grouping** (commit 7): `DedupEngine.analyze` (everything that reads, once) and `Grouping.group` (pure, per user choice), `SetMarks`, `ApplyCheck`. Changed while testing: same-scene pairs are accepted by hash only at ≤ 12 bits (was 16) and the burst rule applies only when ORB cannot judge — pages of a document or screens of one app taken seconds apart hash close, and a real step aside moves the hash 22–34 bits anyway (measured), so ORB decides those; screenshots never form a "same scene"; edited copies need another folder or a millisecond time (whole-second times are shared by a burst's shots). Each of these rules has a test that was seen failing on a deliberately broken version. 81 tests in the module.
- **Storage** (commit 8): database version 4 (five new tables, automatic migration, schema `4.json` exported), `DedupStore`, `HashCache`; migration test from version 3 (old sessions and folders kept, new tables usable at once).
- **Android readers and the scanner** (commit 9): `AndroidDedupFiles` (listing with the real date taken and hidden folders, digests, grey decode with the EXIF turn), `CachedReader`, `DedupScanner`. Found while writing it: MediaStore's width and height may be the stored (unturned) size, so the aspect gate now uses the decoded shape (a portrait original and its pixel-turned WhatsApp copy would otherwise have been kept apart; test added in `:core:dedup`). Test faults fixed on the way: a version-3 insert with too few columns; a decode counter not reset; my wrong expected size (2048 / 4 = 512 is right); a cancel test counting decodes started instead of recorded — now cancelled from the scan's progress report, and shown failing when the save-on-cancel is removed.
- **Picker for Find Duplicates** (commit 10): the organizer's picker gains a sources-only mode (`PickSourcesRoute`, `PickerPurpose`); `:app` will hand its result to the deduplicator. Route test seen failing with the button unwired. (The session's worker restarted here; the uncommitted work was intact on disk and was re-checked before committing.)
- **`:feature:dedup` settings** (commit 11): `DedupConfig`, `DedupSettingsStore`, Settings → Find Duplicates (five groups, saved data with Clear, Reset) built only from the shared settings rows, linked from Settings → Tools; `PhotoApp` now opens one `Stores` for every tool. UI patterns taken first with the ui-consistency process (checklist kept outside the repository). Store and screen tests seen failing on deliberately broken versions (an option not written; a switch wired to another option). Screenshots looked at: the new page and the main settings with its new link (`settings_*` re-recorded for it). `classes.dex` 4,119,548 bytes (+47 KB: the page and the search code it now reaches).
- **Session list, navigation and results** (commit 12): home card → session list → New scan (picker) → results; the placeholder screen and its strings removed (no user left). Found and fixed while building: a replaced scan's late cancellation could overwrite the new scan's progress with "stopped"; a strict "How alike" level could hide the only control that loosens it (the similar section now always shows while similar photos are searched); "1 sets" (plurals now); white section icons copied from the review screen were unreadable in dark (colour roles now, as CLAUDE.md requires). Test faults fixed: a lazy list only composes what is on screen (tests scroll the list); a level test read the results on screen before the new level's regroup had landed. The last-copy guard test was blind to a stored refusal; it now checks the store, and fails with the guard removed. `classes.dex` 4,300,224 bytes (+181 KB: the screens and the search engine are now reachable).
- **Set detail and Compare** (commit 13): one set over the results (preview, rows, Keep / Delete, ‹ ›, Not duplicates, Accept suggestions, Done · next set) and two photos compared with shared zoom (Keep A / both / B). Tests through the real route and ViewModel, each seen failing with its wiring removed (row choice, Keep both, Not duplicates) and with the screen broken (Not duplicates on exact copies, last kept photo deletable, Compare's order, Keep B). Found in the screenshots and fixed: "Delete?" broke onto two lines, a badge vanished on the selected row (same colour), and the folder would have read "0/Download" on a phone (now shown from the storage root, `storageFolder`, host-tested).
- **Deleting** (commit 14): Delete N in the results bar → a question with counts per kind, space freed, a warning that similar photos are not identical and that deleting is permanent → 5 seconds in the bar with Undo → progress with Stop → the outcome (deleted, skipped because the photo or its kept photo changed, refused with Try again). Only photos still marked when the wait ends are deleted; each is checked just before against its set's kept photos (`ApplyCheck`); deleted paths are forgotten by the store and announced to galleries. A scan, leaving the screen or opening a set during the wait cancels it (the banner would be hidden under the set). Each rule seen failing on a deliberately broken version (no wait, Undo not cancelling, marks read at confirm time, no check before deleting, Retry doing nothing, opening a set not cancelling, screen conditions).
- Known race seen again (not from this change): two `NewSessionViewModelTest` tests failed once in a full gate with "Dispatchers.Main is used concurrently with setting it" (Room's thread resuming onto the test's Main during `resetMain`); the class passed 5 of 5 alone and the whole gate was run again. Recorded in `handoff.md` §13 with the planned fix.
- **Every setting reaches the results** (commit 15; the page and its link in Settings → Tools came with commit 11): each option traced to where it is used, and the links no test covered got one, each seen failing when its link was broken: `DedupConfigTest` (one option at a time; the existing test changed all at once and stayed green with `findEdited` and `findScene` swapped), `DedupListingTest` (the hidden-folder walk had no test: `.nomedia` folders and below, off when the option is off, dot-folders and `Android/data` skipped, media types; four breaks each caught), and two `ResultsViewModelTest` cases (hidden folders and smallest size scan again and the size leaves smaller files out; the order in a set follows the setting).
- **CI caught a race** (run for commit 13): `ResultsViewModelTest.theLastKeptPhotoCannotBeMarked…` read the stored marks before the ViewModel's asynchronous write landed (`expected {…b.jpg=false} but was {}`, from the run's test report). Choices are written fire-and-forget on purpose (leaving cannot lose one), so the test now waits for a later write as a barrier (writes take Room's writer in call order) and then asserts the whole map; a stored refusal still fails it. `notDuplicatesRemovesTheSetForGood` had the same race (a read does not wait for a pending write) and now waits for the row.
- **Performance pass** (commit 16, `docs/performance.md` §1.4): each tap rebuilt every set on the main thread (about 20 ms for 20,000 photos on the build machine); now only the tapped set is rebuilt (3.1 ms vs 22.6 ms) and a regroup builds sets off the main thread. Test first: it failed against a cache that never reuses.
- **Adversarial review** (a separate Sonnet agent read the whole change; 11 findings, each checked against the code here before acting; fixes in commits 17–19, each test seen failing on a deliberately broken version):
  - Commit 17, safety: (1) the scan and the 5-second wait kept running with the app in the background or Settings on top, so a confirmed delete could finish unseen: leaving the screen now pauses a scan (continued on return, from the saved results) and cancels a waiting delete (`LifecycleStartEffect`; a delete already running goes on); (3) after a delete, sets were formed with the deleted photo still in the pairs, so two photos each like the deleted one but not like each other showed as one set: deleted files now leave the grouping before sets are formed (`GroupingOptions.excluded`; the ViewModel's after-the-fact `withoutRemoved` is gone); (6) a new scan no longer lets the last results replace its progress, Stopped or Failed screen; (10) a delete under way when Stop is tapped is always recorded, Retry adds to the earlier outcome, and the list of deleted paths is cleared by a fresh scan; (11) the results are hidden from TalkBack only while a set is really shown over them (not verified by a test: the state needs a process restore during a scan).
  - Commit 18, engine: (2) the keeper and quality orders were not consistent (a 2 % sharpness tolerance: a ≈ b, b ≈ c, a > c; and "less compressed" only within one format), and a sort of 32 or more items may then throw, which in a regroup would crash the app. `KeeperRulesTest.everyOrderIsConsistentSoSortingCannotFail` checks every triple of 36 photos for each order (it failed: `04.png ≤ 08.heic ≤ 13.png` but not `04 ≤ 13`). Sharpness now compares in 2 % steps; "less compressed" is removed because it only ever decided between photos of equal pixels, where it is the same as "larger file", which follows it (no ranking changes: the existing keeper tests pass unchanged). (9) Edited-copy candidates were all photos sharing a capture time, compared all against all with ORB: a time shared by more than 8 files (`EDITED_MAX_PER_MOMENT`, provisional) is now no edit history (test: 12 such photos made 12 keypoint sets, now none).
  - Commit 19, saved results: (4) a decode that failed only this time (out of memory with four decodes at once, a read error) was saved as "unreadable" until the file changed; now only a file that is no picture is remembered (`Decoded.Unreadable` vs `Decoded.Failed`), and a pair whose keypoints could not be read gets no stored verdict. (5) A scan forgot the saved results of every file under its folders that it did not list, so a scan with hidden folders off, of one media type or with a smallest size — or one whose listing came back empty — threw away the others' results; now only files that are gone lose theirs (`DedupFiles.missing`). (8) ORB verdicts were written one transaction each; they now go with the batches of other results. (7, part) The hidden-folder walk no longer follows linked folders (a link to a folder above looped). The unused `HashCache.moved` (whose query could hit a key conflict) is removed. Each new test was seen failing on a deliberately broken version.
  - Not changed, recorded in `handoff.md`: (7) files found only by the hidden-folder walk have no width and height, so "more pixels" cannot prefer them; it matters only when the full-size original sits in a `.nomedia` folder and its copy is indexed.
  - **Robolectric aborted the test process** (SIGABRT, `JniConstants: Class not found: java/nio/*Buffer`, on a pool thread) in most runs of `DedupScannerTest` once one new test was added. Bisected: the production change passes the previous test file 4 of 4; of the four new tests only the filtered-listing test triggers it (3 of 4 alone); not the thread switch, not the order of native start-up (two hypotheses tested and rejected). Root cause inside Robolectric's native runtime not found. That test needs no decoding, so it now lives in `DedupScanCacheTest` over the in-memory fakes, without native graphics: both classes 0 aborts in 5 runs each. Pitfall added to `CLAUDE.md`.
  - Judged by design: (3, part) a photo whose only similar photo the user also deletes — every member's state is shown in the set before Delete, and the "one stays" guard holds per set.
- **UI consistency check** (`ui-consistency:verifying`): a checker given only the checklist written before the screens and the pages, calibrated first on a copy with one planted difference (a type role with only its weight changed, which it found); then a new checker read all eight pages. The session list matched its reference throughout. Fixed: the results' top bar (the screen's name as title, the session and what was checked below, as the review and the approved mockup; "N files checked" so it fits), Delete N in the default colours (the mockup's green, as the review's Apply; red only on the set page's marked photos, as the mockup), a set card's shape (the family's 28/8) and its thumbnails (four equal slots, about 84 dp on a typical phone: at 360 dp the fourth was squeezed — test first; it was blind until it read the unmerged tree, then failed on the old card), the "+N" scrim and backdrop constants named for their roles, the "How alike" labels shrink like the shared segmented row's and the row is announced by its title, Compare (back arrow labelled Back, "A"/"B" from resources, the set preview's shape, panning bounded by each photo's own size, double tap as the full-screen viewer), the keeper badge icon sized, the Undo bar's text as the bar's other text, the settings questions' confirm button tagged. Kept on purpose: the bottom bar hidden when there is no set (the "No duplicates" message says what was checked), kind colours (three kinds, three colour roles; Keep is primary in the whole app), the on-roles for section icons (the reference's white is the one off the colour rule), two names for the keeper ("Keep" on cards, "Suggested keep" on the preview, as the mockup). Parked for the owner: list paddings differ between the results (16) and the set page (12); the checklist's "no segmented row in the project" line was wrong (`SettingsSegmented` exists).

### Verified

- `scripts/verify.sh` green before every commit (unit and Robolectric tests, detekt, Android Lint 0 issues, screenshots, release build); last full run 380 app tests + 87 `:core:dedup` + 14 `:feature:dedup`, none failing. Release `classes.dex` 4,064,132 bytes before the tool → 4,362,632 at the end (+298 KB: the engine, ORB, storage and five screens).
- Every rule-critical test was seen failing on a deliberately broken version (listed per commit above). Every recorded screenshot was looked at.
- GitHub Actions: passed on `572e977` (commit 18) and on `ef9e9e9` (the last code commit, covering every commit of the build: run 46096782749); runs in between were superseded by the next push.
- Docs audited 2026-11-28 (skill `update-docs`): every path in `SUMMARY.md` exists, every contents link resolves; fixed `SUMMARY.md` §1 (still said "placeholder" and 117 tests), the deleted placeholder screen's rows and recipe, the module dependency line, `CLAUDE.md`'s architecture paragraph, `handoff.md` §3 and §5 (state, numbers, branch, modules), and the implementation plan (what was built differently, §7).

### Not verified

- **Nothing has run on a phone** (no device or emulator here): scan speed, battery, gestures in Compare, the look of real photos in cards and badges, and every threshold on real photos (the owner's photo test).
- Robolectric's ImageDecoder stands in for Android's; HEIC and other formats were not decoded here.
- The results being hidden from TalkBack only while a set is shown (needs a process restore during a scan).

### Next

Device check (`handoff.md` §11 item 9), then the owner's photo test of "How alike", the same-scene span and the burst rules (plan §13.2). Owner decisions waiting: list paddings of the two dedup lists; whether hidden-folder files should get their real size for the keeper rules (`handoff.md` §13).

## 2026-11-27 — Deduplicator plan reviewed: hash source, pair list, safety, UI flow

Owner's ask: critically analyse and verify the deduplicator plan's UX and UI flow; make sure it is feature rich, accurate and battery efficient, using good methods from outside SD Maid SE and ImageToolbox too; then explain in simple terms the flow, the options and the kinds of search.

Branch `claude/deduplicator-plan` at `8235c4f` (HEAD equal to the remote). No code changed.

### Done

- Reviewed the plan against our code (`AndroidMediaLibrary`, `MediaThumbnail`, `AndroidFileOperations`), AOSP source and Android's documentation. Twelve findings, each with its evidence and the sections it changed, in the plan's new **§12**; §1, §4.3, §5–§11 updated to match. The main ones:
  - **Hash source** (R1): Android's own thumbnails are made from the file's EXIF thumbnail whenever one exists, at any size (AOSP `ThumbnailUtils.createImageThumbnail`, Android 10 and 14), and are half the screen's short edge (`MediaProvider`). A camera original and its EXIF-stripped messenger copy would be hashed from different pictures. Similar photos are now hashed from our own decode of the file (1/8 scale for JPEG, once per photo thanks to the cache). This answers `project.md` spike (b).
  - **Pair list instead of an index** (R2): re-ran the grouping simulation at the radii the plan uses. The 7-block multi-index table works for radius 6 only; at the default radius 8 it checks 6.8 % of all pairs, the 4 × 16-bit form 0.83 %, and at the slider's radius 16 the index costs as much as all pairs (14.5 %, 10,068 probes per query). All pairs within the largest radius are now found once and kept (about 10,000 pairs at 20,000 random hashes); the sensitivity control filters them, instantly at every setting. An index only if step 10 measures more than a second.
  - **Bursts on the raw date taken** (R4): the organizer's scan puts the date changed where the date taken is missing; files copied together share that second and would form false bursts.
  - **New methods**: edited copies found by an identical capture time (dupeGuru's EXIF-timestamp scan, R5); all 8 rotations and mirrors from one DCT block (checked numerically, R10); width, height, orientation, duration and `GENERATION_MODIFIED` from MediaStore at no I/O cost, the last in the cache key (R3, R9); "Not duplicates" remembered.
  - **Safety and UX**: exact copies start marked, similar and burst photos only suggested (R7); every file and its keeper re-checked just before deleting, including `isSameFile` (R8, the 2026-11-26 case-spelling bug); visible Keep / Delete toggles instead of a long-press; four named sensitivity steps instead of 0–16; "Progress is saved" on a stopped scan; WhatsApp's hidden `Sent` copies raised as an owner decision (R11).
- Steps: 16 → 17 (step 14 "Not duplicates" added). Owner decisions: 5 → 8 (hidden folders, marked vs suggested, rotations) and option (d) for deleting (permanent for exact copies, a safer path for similar ones).
- `project.md` §3.4, §4.8, §9; `handoff.md` §12 item 7 (the line saying hashing reuses `MediaThumbnail` was wrong); `SUMMARY.md` (`docs/plans/` row).

### Verified

- Baseline `scripts/verify.sh` on the clean tree: green in 9 min 33 s; 430 tests, 0 failing; Android Lint 0 issues in every category; release `classes.dex` 4,064,132 bytes (same as 2026-11-26). Maven Central returned 429 at first: the container-local mirror was used (not in the repository).
- AOSP files read: `ThumbnailUtils.java` (`android10-release`, `android14-release`), `MediaProvider.java` (`android10-release`, `android14-release`).
- DCT identities (left-right mirror, up-down flip, 180°, 90° = transpose of the mirrored block): exact on a random 32 × 32 image (NumPy).
- Simulation: Python, 20,000 64-bit hashes (90 % random or drawn around 400 centres, 10 % copies 1–4 bits away), comparison counts only, in the scratchpad.

### Not verified

- Every figure about phones: decode time per photo, battery, `datetaken` precision, the WhatsApp `Sent` folder (user reports only), screenshot false matches (a hypothesis). All are in the plan's §10 with the step that measures them.
- Simulation counts are on synthetic hashes; real photo hashes may cluster more.

### Owner's answers and the similar-photo method (same day, second request)

Owner's answers: include hidden folders, all WhatsApp folders included (on by default); similar sets only suggested, the user chooses, photos sorted by quality; rotated and mirrored copies an option, off by default; a comprehensive settings page whose options all work. Asked: which exact similar-photo method, is it the most accurate and efficient, how are compressed copies and other angles handled, and a mockup of the results screen.

- **Test** (plan §13.2): 13 sample photos (scikit-image, one real stereo pair) × 8 variants, 78 unrelated pairs. Compressed, resized and brightened copies: pHash ≤ 6 bits, unrelated photos ≥ 22. Crops, tilts and angle changes: 11–24 bits, overlapping unrelated photos, so no hash radius finds them safely; ORB detail matching separated them (hundreds of matches against at most 7), except low-texture photos and mirrors. dHash's margin was half pHash's (unrelated from 11 bits). Two artefacts found and removed while running it: `data.cat()` is the same photo as `data.chelsea()`, and `data.horse()` is a mask that loaded as near-black (quality gate rejects it).
- **Plan** §9 (answers), §13 (method per kind of similarity, the test, two proposals for the owner — "Same scene" replacing "Bursts", and an ORB detail check on candidate pairs in Kotlin, step 12a —, quality order instead of file size, the settings list with defaults, the four screens).
- **Mockup** of the results, set, compare and settings screens in the app's Material 3 look (a design canvas shared with the owner; not in the repository).

Verified: the test's numbers come from the scratchpad scripts run this session; `scripts/verify.sh` green after the doc change. Not verified: any phone timing; ORB's speed in Kotlin on a phone.

### Eleven methods, cache size, set naming (same day, third request)

Owner asked whether other methods were tested, whether saved fingerprints grow storage, what happens to deleted photos, whether "Beach" / "Receipt" meant machine learning, and how sets are chosen.

- **Eleven methods compared** (plan §13.7): aHash, dHash, pHash-64, wHash, pHash-121 (SD Maid), a PDQ-like 256-bit hash, colour hash, 15 × 15 block colours (dupeGuru), crop-resistant hash, ORB, SIFT; threshold set so no unrelated pair matches. pHash-64 found 100 % of copies and 96 % of crops/angles, the best fingerprint; ORB 97 % / 94 %, better than SIFT. Earlier only three had been tested; said so.
- **Cache size measured** (§13.8): 20,000 rows in SQLite with the planned columns = 4.73 MB (237 bytes per photo). Deleted and moved photos: how each case removes or renames its row.
- **No machine learning** (§13.9): the mockup's "Beach" and "Receipt" were invented names; replaced by date taken and folder in the mockup. How sets form, one set per photo, how the user walks through them.
- Mockup: set names and the saved-data size (2.4 → 4.3 MB) corrected.

### Next

Owner decisions still open in the plan §9 (1–5) and §13.3, then step 1 (the hash spike), after the device check of the image pipeline (`handoff.md` §12 item 1).

## 2026-11-26 (fifth task) — Deduplicator plan: two reference apps analysed

Owner's ask: is it okay to start planning the deduplicator? On a new branch from the session branch: study how ImageToolbox and SD Maid SE find duplicates (structure, UI flow, features, algorithms), compare results, speed and battery, research methods both miss, and write an in-depth plan that helps future sessions.

Answer to "okay to start": yes for planning (no device needed); building waits for the device check of the image pipeline, which the plan builds on (`handoff.md` §12).

Branch `claude/deduplicator-plan`, from `claude/busy-carson-mpjwll` at `7693745`. No code changed.

### Done

- Read `d4rken-org/sdmaid-se` `fa8356b` (`app-tool-deduplicator`, GPL-3.0) and `T8RIN/ImageToolbox` `ec43447` (`feature/duplicate-finder`, Apache-2.0): shallow clones in the scratchpad, nothing built or run. Both licences are compatible with ours (GPL-3.0); the plan writes our own code.
- Researched methods both miss (sources in the plan §11): hash cache, a sample-hash stage (fclones), PDQ (match ≤ 31, quality cut-off 49), median-threshold pHash, multi-index hashing, mirror matching, burst grouping, sharpness for the keeper; embeddings rejected for now (model binary or download, against our rules).
- **Simulated grouping cost** (comparison counts, 20,000 random 64-bit hashes, 10 % planted copies, radius 6): both apps' greedy grouping about 1.75 × 10⁸ comparisons (87 % of all pairs), a BK-tree 1.04 × 10⁸, multi-index hashing 5.1 × 10⁶ (34× fewer than the apps). Random hashes favour the index; to be measured on real hashes (plan step 10).
- Wrote [`docs/plans/2026-11-26-deduplicator-plan.md`](docs/plans/2026-11-26-deduplicator-plan.md): summary table, both apps in detail, head-to-head, missed methods, our design (pipeline, clustering, keeper rules, cache table, modules, battery budget), UI flow, 16 steps with their tests, owner decisions, risks.
- `project.md` §3.3, §3.4 (BK-tree replaced by multi-index, with the simulation), §4.8; `handoff.md` §12 item 7; `SUMMARY.md` (`docs/plans/`).

### Corrections found

- `project.md` §3.4 proposed a BK-tree index past 50,000 items; the simulation shows it saves only half the comparisons at 64 bits. Changed to multi-index hashing.
- SD Maid's defaults skip files under 512 KB (most WhatsApp copies) and its keeper rules have no resolution criterion; both noted so we do not copy them.

### Verified

`scripts/verify.sh` green on the branch (docs only). Every claim about the two apps comes from their code at the commits named; the one not checked (ImageToolbox's loader applying EXIF rotation) is marked unverified in the plan.

### Not verified

Hash quality on real photos and on system thumbnails, thresholds, the multi-index gain on real hashes, scan speed and battery on a phone: plan §10, decided by step 1 (spike) and the device check.

### Next

Owner: the five decisions in plan §9. Then step 1 (hash spike).

---

## 2026-11-26 (fourth task) — Quality review: permissions, a move that could delete, folder removal

Owner's ask: review the app critically as a developer (swiper logic and UI logic, settings really implemented, performance and battery, image loading and large folders, anything critical missing), and why network and wake-lock permissions appeared in the last session.

Baseline: the gate on `ca06d01` (clean tree): `BUILD SUCCESSFUL in 6m 4s`, 427 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 4,064,060 bytes. Container-local Maven mirror applied (a 429 seen; owner-approved, nothing in the repository).

### Why the APK asked for network state and wake lock

Nobody added them: **Media3's own manifests** declare them (`media3-common`: `ACCESS_NETWORK_STATE`; `media3-exoplayer`: `ACCESS_NETWORK_STATE`, `WAKE_LOCK`), and manifest merging copied them into the app on 2026-11-25 with video playback. Seen in the merged release manifest; the source manifest never had them, so the video review did not notice. Neither is `INTERNET` (the app still cannot go online), but both are listed on the app's F-Droid page, whose text says storage access only.

Not needed: the player is built with `setWakeMode(C.WAKE_MODE_NONE)` (Media3's `WakeLockManager` takes a lock only for another mode) and plays local files; the only network call in the shipped Media3 classes, `NetworkTypeObserver`'s `getActiveNetworkInfo()`, is inside a `catch (SecurityException)` (checked in the 1.11.1 bytecode) and then reports "unknown network", which only the bandwidth estimate for streaming reads. `AndroidX Core`'s `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` stays: a signature permission only this app can hold, no prompt.

### Changed

1. Both permissions removed with `tools:node="remove"` (`AndroidManifest.xml`). Test: `PermissionsTest` (new): the installed app requests nothing beyond its storage permissions. Failed before (`[ACCESS_NETWORK_STATE, WAKE_LOCK]`); mutation (`remove` → `merge`) fails it again.
2. **A move could delete the only copy of a photo** (found in review). When the target folder already has a file of the same name with the same content, the move only deletes the original (`AndroidFileOperations.moveInto`). If that file *is* the original under another spelling of its path, the content check compares the file with itself and the only copy is deleted. Android's shared storage ignores letter case, so MediaStore's path `…/dcim/a.jpg` (as the app that saved it wrote it) and the picked target `…/DCIM` are one folder that `canonicalPath` does not recognise (it resolves links, not case). Now a file that `Files.isSameFile` (same device and inode) reports as the original counts as already in place and nothing is deleted. Test: `FileOperationsTest.theSameFileReachedByAnotherPathIsNeverDeleted` (a link in the target folder reaches the file the same way on the test's case-sensitive disk); failed before (`FileNotFoundException`: the photo was gone). Not verified on a device: that the phone's storage reports one inode for both spellings (FUSE on Android 11+, sdcardfs before).
3. **Removing a folder from the tray froze the screen in large sessions** (found in review). `SessionEngine.undecideMovesTo` (main thread, from the tray's long-press remove) placed each photo set to move into the folder separately: one `indexOfFirst` and one `placeInOrder` of O(items) each, O(items × moves) in all, although the review's one-pass `setDecisions` (O(items + moves log moves), same result) already existed. Now it uses that. Test: `SessionEngineTest.removingAFolderWithThousandsOfMovesTakesOnePass` (40,000 photos, 20,000 moves, by date): **19.5 s before** on the build machine, **0.06 s after** (the limit is 1 s; the gap is far too wide to flake); order, counts and current photo checked too. The two existing folder-removal tests pass unchanged.

### Checked and fine (code read, and tests where named)

- **Swipe rules** (`SessionEngine`): decide, skip (wrap-round to earlier skips), undo (also of a reopened photo that moved), reopen from the strip and return, re-sort only undecided, restart, remove after apply, batched change hand-over; every action O(1) on a forward pass. The deck's invariants (`swipe-deck` skill) hold in the code: offset per card owner, input ignored during a fly-off, gesture before the graphics layer, no frames while a photo is held.
- **Saving**: one batched write at most 1.5 s after the first change of a run, on Room's thread; a failed save stays queued; leaving the screen or the app saves at once. The session list's aggregate query stops 5 s after its screen leaves (`WhileSubscribed`), so swiping does not re-run it.
- **Large folders**: a new session is built from MediaStore (no file opened; `%`, `_` and `\` in folder names escaped), sorted and inserted off the main thread in one transaction; the scanned list is kept out of UI state; items are read in order through the `(sessionId, position)` index. Files MediaStore does not index (e.g. under `.nomedia`) are not part of a session, as decided on 2026-11-14.
- **Image loading**: cards decode at card size; the strip, review grid and picker use system thumbnails (at most 4 at once, cancelled when scrolled away, nothing written); no disk cache. **Preloading works**: a temporary decode-counting test (Robolectric with native graphics, a 64 MB cache like a phone's, landscape and portrait 4000×3000 photos on a 411×891 dp screen) showed the card reusing the preloaded bitmap with no second decode. Not kept as a test: it copied the private `PreloadUpcoming` request instead of running it. (Without `@GraphicsMode(NATIVE)` every decode fails in Robolectric, so such a test silently measures nothing; the first run "found" a double decode that way.)
- **Settings**: each of the 23 `SwiperConfig` options is read by the screen it describes (none is stored but ignored); the theme options were covered by earlier sessions' tests.
- **Apply**: work snapshotted, results committed every 50 photos, cancel-safe, failures kept with their decision, media index told in `finally`; a cross-volume move is copied, hashed and compared before the original goes.

### Found, not changed (for the owner)

- **Spec items for the swiper not built** (`project.md` §4.3–4.4, §4.10): tapping the photo does not open full screen (the corner button does); the folder overflow paths (C: drop overlay, D: "More…" list) are not built, so many folders mean scrolling the chip row or paging the grid; excluded folders; RAW+JPEG and motion-photo pairs treated as one item (deleting a JPEG leaves its `.dng`); first-run gesture tutorial; recycle bin (postponed by the owner). Nothing here breaks the swiper; the recycle bin is the one safety net the spec calls important.
- **Unguarded failures in the picker**: `NewSessionViewModel.next()` (MediaStore scan) and `start()` (database write) do not catch exceptions; a failure (database full, storage access revoked meanwhile) ends the app instead of showing a message. Rare; a small change with a fake library that throws.
- **Review regrouping** O(items) on the main thread per change: already a known issue; still to measure on a device first.
- `NewSessionViewModelTest.backWhileTheSessionIsBeingCreatedIsIgnored` failed again in one full gate run (second time; passed 3 of 3 alone). Fix as planned in `handoff.md` §13 (needs the store behind an interface or a gate).

### Verified

`scripts/verify.sh` green before each commit: step 1 `BUILD SUCCESSFUL in 1m 49s` (428 tests), step 2 `in 49s` (429; the first run failed only the known `NewSessionViewModelTest` race, which passed 3 of 3 alone, then the whole gate again), step 3 `in 54s` (430 tests, 0 failing; an earlier run of it was cut off by the session's time limit while packaging, so the gate was run again). Android Lint 0 issues throughout. Release `classes.dex` 4,064,060 → 4,064,192 → 4,064,132 bytes. The release APK's permissions read with `aapt2 dump permissions`: `MANAGE_EXTERNAL_STORAGE`, `READ_`/`WRITE_EXTERNAL_STORAGE` (max SDK 29) and AndroidX Core's own signature permission only. No screen changed, so no screenshot was re-recorded.

### Not verified (no device here)

That a phone's storage reports one inode for both spellings of a folder (the guard of step 2 relies on it; on a case-sensitive disk the guard is never needed); the removal time on a phone (the test machine's 19.5 s is only a lower bound for a slower phone); video playback without the two permissions on a device (Robolectric's video tests pass; the network check's `catch` was read in the bytecode).

### Next

Device check (`handoff.md` §11), then the deduplicator. Owner to decide: a recycle bin or other safety net before Apply, tap-to-open full screen, the folder overflow (C/D) for many folders, catching picker failures.

---

## 2026-11-26 (third task) — Stronger text hierarchy

Owner's ask: plan the "stronger type hierarchy" identity proposal (2026-11-22, proposal 4) with the system font and Material 3: clean, modern, its own, not overused; show it first. Then (after seeing before/after screenshots): apply, verify, push.

Baseline: the gate on `2ec6932` (pushed, CI green): 423 tests, 0 failing, Android Lint 0, release `classes.dex` 4,063,200 bytes.

### What the app had

`PhotoTheme` passed no typography: every style was Material 3's default (10 roles in use, `bodyMedium` most). Material 3 1.4.0 has "emphasized" styles, but only inside the library (`…Emphasized$material3`, not public), so the emphasis is defined here.

### Decision (owner, after the before/after sheet)

Three voices, one place (`PhotoTypography.kt`), no screen code changed:
- **Headings** (`titleLarge`: every top bar's title, "All sorted", the access and empty-state titles; `headlineSmall`: home card titles): semibold, letter spacing −0.15 / −0.25 sp. At most one per screen.
- **Names** (`titleMedium`: session names, the swipe screen's session name): semibold.
- **Numbers** (`labelLarge`/`Medium`/`Small`, `bodySmall`): tabular figures (`tnum`), so changing counts and times never shift.
- Body text, buttons' sizes and every other role: Material's defaults. No bundled typeface (the phone's own font; a free-licensed font file would be acceptable to F-Droid but adds size and loses the system look).

### Tests

`PhotoTypographyTest` (4): the three voices and every other role equal to Material's default; did not compile before `PhotoTypography` existed. Wiring into `PhotoTheme` is guarded by the golden images (removing it restores the old images).

### Verified

`scripts/verify.sh` green: `BUILD SUCCESSFUL in 2m 15s`; 427 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 4,064,060 bytes (+860). 23 golden images re-recorded and every one looked at, old beside new: only the headings changed; no new line breaks or clipping, including the 320 dp, 1.5× text images (`home_small_large_font`, `organizer_picker_small_large_font`, `organizer_picker_folders_small_large_font`, `settings_small_large_font`); dark and pure-black fine. The swipe screen's images are unchanged: the renderer draws weight 600 like 500 (`titleMedium` names), so that part is visible only on a phone.

### Not verified (no device here)

Weight 600 on Android 8–11 (Roboto there has fixed weights: shows as Medium or Bold), on Android 12+ (variable Roboto: true semibold), and with a maker's system font. `handoff.md` §11.

### Next

Device check, then the deduplicator. Identity proposals 1, 3, 5 remain open.

---

## 2026-11-26 (second task) — Swipe distance and flick speed: what they do, easier flick, up/down option

Owner's ask: can the distance a photo must be swiped be set? (In SD Maid a small, easy swipe counts; here it feels longer.) What exactly do "Swipe distance" and "Flick speed" do, and do they apply to an open session?

Baseline: the gate on the same code at the end of the first task (`398118a`, pushed, CI green): 417 tests, 0 failing, Android Lint 0, release `classes.dex` 4,061,844 bytes.

### What the two settings do (checked in code, then tested)

- One pure rule decides every release of the card (`swipeOutcome`): the **larger movement picks the axis**; along it the swipe counts if the card moved past **Swipe distance** (`swipeThreshold`, default 30 %, 15–50 %) of the card's **width** sideways or of its **height** up and down, **or** if the finger was moving faster than **Flick speed** (`flingVelocityDp`) at release *in the direction the card moved* (a flick back towards the middle never counts). Anything else springs back. The card trails the finger by the touch slop (about 8 dp), so the finger moves that much further.
- The same rule decides the undo swipe on the "All sorted" screen.
- **Live:** the swipe route reads the stored options as a flow; the card's gesture handler is keyed on the options, the flick speed is converted to pixels per composition. A change in Settings applies to the open session as soon as it is back on screen (now tested through the real app). Observation: with Compose Multiplatform 1.12.2 the running handler also saw a changed swipe distance with the options removed from its keys (checked with a temporary print), so that key cannot be mutation-tested here; it stays, as the documented way.

### Why an easy swipe did not count (compared with checked sources)

- **Flick speed was the main reason.** Ours needed 1200 dp/s (slider 600–2400). SD Maid SE's swiper (`app-tool-swiper`, `SwiperSwipeDecision.kt`, read 2026-11-26) counts a flick above 1000 **pixels** per second (about 330–380 dp/s on a typical phone) and a drag past 40 % of the card's width; AndroidX `ItemTouchHelper` counts a flick from 120 dp/s (`item_touch_helper_swipe_escape_velocity`) and a drag past 50 %. A short, casual flick is a few hundred dp/s, so ours mostly needed the full 30 % drag.
- Up and down are measured against the card's height (about 1.6× its width on a phone), so skip and undo needed the longest drags.
- **Bug:** the drag hints reached full strength at a fixed third of the card (`HINT_GAIN = 3`) whatever the swipe distance: at 15 % the hint was still faint when letting go already decided; at 50 % it looked complete long before.

### Owner's decisions (asked this session)

- Flick speed **400 dp/s by default, slider 200–1600** in steps of 200 (was 1200, 600–2400, steps of 300). Only values that differ from the default are stored, so everyone who never moved the slider gets 400; a stored value outside the new range reads as the nearest limit (2400 → 1600).
- Up/down stay measured against the card's **height** by default; new setting **"Same distance up and down"** (`sameDistanceUpDown`, Gestures, off) measures them against the width too, so every direction counts at the same finger distance. It applies to the deck, its hints and the "All sorted" undo swipe.

### Changed

1. `hintAlpha` takes the swipe distance: a hint is full exactly where letting go decides (`DeckState.swipeThreshold`, set like `towardTray`; read in the graphics layer, no recomposition).
2. Flick speed default and range (`SwiperConfig`, `SwiperLimits`, `FLICK_STEP`).
3. `sameDistanceUpDown`: `SwiperConfig`, stored (`swiper_same_distance_up_down`), switch under Swipe distance, `upDownSpan()` used by the deck's rule, its hints and `Finished`.

### Tests

- `HintTest` +1 (full at 15 % and 50 %; did not compile before `threshold` existed).
- `SwiperSettingsTest` +1 (default 400, range 200–1600, stored 2400 reads 1600; failed before the change); round-trip includes the new option (mutation: not read back → fails).
- `SwipeDistanceTest` (new, 3, phone-sized screen, real slow drags and a quick flick): sideways at the set share of the width, also after a change on the open screen; up/down by height, then by width with the option; a 60 dp flick at about 600 dp/s counts at 400 and not at 1600. Mutations: the rule ignoring the option fails the second; the old 1200 default fails the third.
- `AppNavigationTest` +1: in the real app, the option switched on in ⚙ Settings during a session makes a slow 35 %-of-width drag down undo on return (before: springs back). Mutation: the rule ignoring the option fails it.
- `SwiperSettingsScreenTest`: the new switch listed and stored; flick slider to 1000.
- A first version of `SwipeDistanceTest` failed for a test reason: its fake screen kept the same top photo after a decision, which leaves the deck busy (the deck invariant "a fly-off ends with another top card"); the fake now advances like the real screen.

### Verified

`scripts/verify.sh` green: `BUILD SUCCESSFUL in 2m 1s`; 423 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 4,063,200 bytes (+1,356). Screenshots re-recorded and looked at: `organizer_hint_keep_light`, `organizer_hint_skip_light` (hint slightly stronger at the same drag: full at 30 % instead of 33 %), `swiper_settings_light`, `swiper_settings_dark_hidden` (new row; flick 400 dp/s). The first gate run failed detekt (import order, a long line); fixed.

### Not verified (no device here)

How 400 dp/s feels with a real thumb (too easy, accidental decisions?), and the swipe distance in dp on real screens. Added to `handoff.md` §11.

### Next

Device check, then the deduplicator.

---

## 2026-11-26 — Video playback review: three fixes, merge check, what the app writes

Owner's ask: review the 2026-11-25 video playback critically (bugs, formats, battery, UI/UX, and the merge with the parallel session done before pushing), then list what the app writes to disk and every open task or decision in the docs, and bring the docs up to date. Ask before pushing.

Baseline (commit `e5571d7`, clean tree, `scripts/verify.sh`): `BUILD SUCCESSFUL in 7m 16s`, 409 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 4,061,700 bytes. Container-local Maven mirror applied (a 429 seen; owner-approved, nothing in the repository).

### Owner's decisions (asked this session)

- **MPEG-TS / MPEG-PS (camcorder `.mts`/`.m2ts`, `.mpg`/`.vob`): not added for now.** Such files can be in a session (a folder's videos come from MediaStore, which lists them) but the player has no extractor for them: the card shows "This video can’t be played on this phone." over the still frame, and swiping works. Adding Media3's `TsExtractor` and `PsExtractor` to `mediaSources()` in `ExoVideoEngine.kt` is the change if wanted later (an estimated 60–100 KB of `classes.dex`, not measured).
- **A card let go without a decision keeps its video paused** (tap play to go on), as built. Now covered by a test.

### Fixed

1. **Replay after leaving the app at the end** (`VideoState.play`): the engine is freed on `ON_STOP` with the position saved; at the end of a video that is the end, so "Play again" reopened the file at its end and it ended at once, every time. An ended video now reopens from the start.
2. **A seek while the engine is freed** (back from the background, controls still shown, the seek bar dragged before play): the bar moved but play reopened at the old place. A seek with no open video is now where the next play opens it (`seekOrRemember`); the same applies after an error.
3. **A picture the phone cannot decode** (e.g. AV1 or 10-bit HEVC on older phones, Dolby Vision without a fallback layer): Media3 then plays only the sound and reports no error, so the card showed the still frame with the sound running and the seek bar moving. `ExoVideoEngine` now checks the tracks (`hasUnplayableVideo`, the check Media3's own demo app uses) and reports it as an error: "This video can’t be played on this phone." A picture beyond the decoder's stated limits is still tried, as Media3 does.

### Merge with the parallel session (commit `94b368d`): checked

- From the remote parent (`32609df`) to the merge, the diff is only the video work (17 files): nothing of the parallel session was lost. From the video commit (`a62a003`) to the merge, the video files are unchanged; the other differences are the parallel session's work.
- The conflicts were resolved as described in the 2026-11-25 entry (video layer moved into `MediaCard.kt`, the corner full-screen button opens a video in the player, hidden while the video's bar shows). The routing had a test through the real route only for photos: **added** `AppNavigationTest.theCardsFullScreenButtonOpensAVideoInThePlayer`.
- **Left over from the merge, removed:** `FullScreenViewer` still drew a play badge over a video's frame with the comment "Playback is not built"; videos never reach it any more.

### Battery and smoothness: reviewed, no change needed

- Nothing of Media3 is loaded before the first play tap (the factory is a remembered lambda; `ExoVideoEngine` is constructed on first play).
- A new top card stops the video (`player.stop()` frees the decoders); the player's threads stay idle until `ON_STOP` or leaving the screen, which release everything. A dragged or flying card pauses the video and removes the surface.
- Media3 1.11.1 is the latest release (release notes read 2026-11-26) and has dynamic scheduling **on by default** since 1.11.0 (the playback loop runs when the renderers need it, not on a fixed interval): nothing to add.
- The video is drawn on a `SurfaceView` (the display hardware composites it, no GPU copy per frame); the UI over it redraws only for the seek bar, four times a second while playing, nothing while paused. No wake lock; screen kept on only while playing.

### Tests

- `VideoStateTest` +2: `replayAfterTheAppWasAwayAtTheEndStartsFromTheBeginning`, `aSeekWhileTheEngineIsFreedIsWhereTheVideoReopens`; both seen to fail before the fix (reopened at 9000 and 1000 ms).
- `UnplayableVideoTest` (new, 4, in `:app` because Media3's track classes need Android: Robolectric): no decoder → unplayable even with sound; supported and over-the-limits → playable; no picture or no tracks yet → not reported. Did not compile before the function existed; mutation check (limits not allowed, the "has a video track" check dropped) fails 2 of 4.
- `AppNavigationTest` +1 (above); mutation check: routing videos to the photo viewer fails it.
- `VideoCardTest` +1: `aCardLetGoWithoutADecisionStaysPausedAndPlayResumesWithoutReloading` (the fake player now reports play/pause like the real one). Passed at once (existing behaviour); mutation check: no pause on drag start fails it (the swipe-right test did not, the fly-off pauses too).

### What the app writes to disk (checked in code)

- **App-private storage:** the Room database `photo.db` (+ `-wal`/`-shm`): sessions, items, decisions, folders; written 1.5 s after a pause in swiping, when the app goes to the background and when a session screen closes, never per swipe. The settings file `settings.preferences_pb` (DataStore), only when a setting changes. AndroidX `profileinstaller` (a library dependency) writes the start-up profile once after install or update. No disk cache (Coil's is off), no thumbnail files, no logs, nothing from the video player (it only reads the file).
- **Shared storage, only when Apply is confirmed in Review:** permanent deletes; moves (rename on the same volume; across volumes a hidden `.<name>.part` copy in the target folder, checked by size and hash, renamed, then the original deleted); a target folder is created then if it does not exist (a "new folder" picked earlier exists only in the app until then); MediaStore is told about moved and deleted files (`MediaScannerConnection.scanFile`), which updates the system's media index.
- **Written by the system, not the app:** on Android 10+ the system may create thumbnails it did not have yet when the app asks for one (as for any gallery).
- **Noticed:** if the app is killed during a cross-volume move, the hidden `.part` file stays in the target folder (the original is untouched). Added to `handoff.md` §13.

### Verified

`scripts/verify.sh` green: `BUILD SUCCESSFUL in 1m 59s`; 417 tests, 0 failing; Android Lint 0 issues in every category; release `classes.dex` 4,061,844 bytes (+144). Screenshots unchanged (`verifyRoborazziDebug` passed; nothing re-recorded). The first run after the changes failed detekt (import order, an inline comment, a long line); fixed, then green.

### Not verified (no device here)

Everything in `handoff.md` §11 video item, plus: the unplayable-picture message on a phone without the decoder (the listener wiring is checked by reading, not by a test: Robolectric does not decode video), and replay / seek after returning from the background.

### Next

Device check (`handoff.md` §11), then the deduplicator.

---

## 2026-11-25 — Video playback on the swipe card and full screen

Owner's ask: play videos in the app (including HEVC/H.265 and MOV), with no lag and as little battery as possible; nothing loads until the play button is tapped; analyse the swiper first and let the owner choose. Then (task 2, next) folder-picker sorting.

Owner's decisions (asked this session): **Media3 ExoPlayer on a SurfaceView** (over the platform `MediaPlayer`, whose formats vary by phone maker, and a `TextureView`, which costs a GPU copy per frame and washes out HDR); **inline on the card** plus a full-screen button with forward/backward scrubbing; minimal controls with a seek bar in both; sound on.

Baseline (commit `531943c`, clean tree, `scripts/verify.sh`): `BUILD SUCCESSFUL in 7m 4s`, 318 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 3,327,292 bytes. Container-local Maven mirror applied (owner-approved; nothing in the repository).

### What the swiper had (checked in code)

The card showed a video's first frame (Coil `VideoFrameDecoder`) and a decorative play icon; no player existed. The card's gesture (`detectDragGestures`, before the graphics layer) leaves taps alone, so a button inside the card does not conflict with swiping; cards sit under `key(item.id)`. A hardware video surface cannot follow the card's rotation and fading, so a moving card must show its still frame.

### Built

- **Engine** (`androidMain/.../swipe/ExoVideoEngine.kt`): Media3 1.11.1 `media3-exoplayer` only, built so R8 drops the rest: MediaCodec video and audio renderers only (decoder fallback on), file data source only, extractors for the containers `mediaTypeOf` counts as video (MP4/MOV/M4V/3GP, fragmented MP4, MKV/WebM, AVI). HEVC, AVC, VP9 and AV1 play where the phone has the decoder; Dolby Vision (iPhone HDR MOV) falls back to its HEVC layer (Media3's own rule). Buffers sized for local files (start after 0.5 s; read ahead 10–30 s in bursts, not the network default of 50 s). Audio focus (pauses for calls and other apps), pause on headphone unplug, no wake lock; the screen stays on only while a video plays (`keepScreenOn` on the SurfaceView). The video is drawn on a plain `SurfaceView` sized from `VideoSize` (as Media3's own Compose code does; rotation is already applied): `media3-ui-compose` was tried and dropped because its Compose BOM silently raised `material-ripple` 1.9.3 → 1.11.1 and the icons 1.7.6 → 1.7.8.
- **Rules** (`swipe/VideoState.kt`, shared code, pure): nothing is created before the first play; one player for the screen, reused for each video (`stop` frees the decoder, the idle threads stay); freed on `ON_STOP` and when the screen leaves (playing again reopens where it was); a new top card (decision, undo, strip jump) stops the old video; any card motion (drag start, a button's fly-off, a folder tap: one `DeckState.onMotion` hook) pauses and hides the surface; scrubbing pauses, seeks to key frames while moving (Media3 scrubbing mode) and to the exact frame on release, then plays on if it was playing; full screen moves the same player to another surface (no re-opening; a paused video re-draws its frame by seeking to where it is).
- **UI** (`swipe/VideoControls.kt`, `swipe/MediaCard.kt`): the play badge is now a button (TalkBack: "Play video"). Once played: the surface lies under the still frame, which turns transparent (graphics layer) when the first video frame is drawn, so starting never flashes black; a tap anywhere pauses/resumes (a drag still swipes); a bottom bar (play/pause, seek bar with time, mute, full screen) replaces the details; the seek bar's sideways drag never swipes the card (it consumes the movement first). Ended: a replay button. Unplayable: "This video can’t be played on this phone." over the still frame; swiping still works. Full screen: black, same bar with exit, Back returns to the card; the screen behind is hidden from TalkBack. The position is read four times a second only while playing; nothing runs while paused. The folder picker opening over the screen pauses the video.

### Merged with the parallel session (remote branch, 20 commits)

Pushed at the owner's request before the docs; the remote had the 2026-11-24 sessions (photo full-screen viewer, card buttons, settings button, `MediaCard` moved to its own file). Resolved: the video layer moved into the new `MediaCard.kt`; the card's corner full-screen button opens a **video** in the video player's full screen (and starts it) and a photo in the zoom viewer (that viewer showed only a video's frame, "playback is not built"); while a video's bar is shown the corner full-screen button is hidden (the bar has one). The merged screen has the settings button, card actions and video together.

### Tests (simple, as asked for this session)

- `VideoStateTest` (8, shared): nothing created before play; another video stops the first and reuses the engine; moving the card pauses and hides, play resumes without reloading; after release play reopens at the saved position; a new top card stops the video; ended restarts at 0; scrubbing pauses and resumes at the exact place; time format. Mutation check: `keepOnly` doing nothing fails `aNewTopCardStopsTheVideoOfAnother`.
- `VideoCardTest` (3, Robolectric, fake engine): photos have no play button and nothing loads; tapping play loads the file, shows the seek bar, and the full-screen button opens full screen; swiping a playing video pauses it and still decides.
- Screenshots: new `organizer_video_controls_dark` and `organizer_video_controls_small` (320 dp, with tray and card buttons); looked at. Existing golden images unchanged.

### Verified

`scripts/verify.sh` green on the merged code: `BUILD SUCCESSFUL in 2m 35s`; 409 tests, 0 failing; Android Lint 0 issues. Release `classes.dex` before the merge: 3,327,292 → 4,008,564 bytes (**+681,272**, +20 %: Media3's playback core, 534 classes, and the parts of Guava it uses, 98 classes; Guava comes with every Media3 player). After the merge: 4,061,700 bytes (includes the parallel session's work).

### Not verified (no device here)

Actual playback, HEVC/MOV/HDR on real decoders, start time, smoothness while scrubbing, battery draw, audio focus with a call, the SurfaceView's square corners against the card's rounded ones (only visible when a video fills the card's corner), and the hand-over between card and full screen. Rotation of the phone stops the video (the player is per screen, not kept across a configuration change). Added to `handoff.md` §11.

### Noticed, not changed

At 320 dp the swipe screen's top bar wraps the delete count onto a second line now that the settings button is there (from the 2026-11-24 session; seen in `organizer_video_controls_small`).

### Next

Task 2: sorting in the folder picker (target folders, universal folders), as efficient as the photo picker's; size sort only if Android gives folder sizes cheaply.

---

## 2026-11-24 (second session) — Picker list order, picker thumbnails, image-loading review

Owner's ask: (1) the picker's sort option should order the picker's folders and files: it set the session's order, which the swipe screen already changes, so it misled; (2) optional thumbnails in the picker, planned in depth (cache or memory, RAM sizes, disk writes) with pros and cons for the owner to choose; (2.1, 2.2) critical review of the preview strip's and the swipe card's image loading (speed, RAM or disk, best practice).

Owner's decisions (asked this session): the picker's ⇅ orders only its list, reset to name A–Z each time; thumbnails by option C (system thumbnails and the memory cache only, **no disk writes by the app**, cheap fallbacks on Android 8–9 and for files MediaStore does not know, at most 4 at once, real cancellation; off by default); review findings tested first and reported before fixing (the cancellation, 4-worker and Android 8–9 fixes are part of option C).

Baseline (commit `a0567ff`, clean tree, `scripts/verify.sh`): `BUILD SUCCESSFUL in 8m 13s`, 370 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 3,379,744 bytes. Container-local Maven mirror applied (a 429 seen; owner-approved; nothing in the repository).

### Review findings, each tested before any fix

Temporary tests (not committed while they fail) against the code at `a0567ff`:

| # | Finding | Test result | Fix |
|---|---|---|---|
| F1 | A thumbnail scrolled away keeps being made: `invokeOnCompletion` runs only when the job *completes*, which a job blocked in `loadThumbnail` cannot do, so the `CancellationSignal` was cancelled after the work was done | Confirmed: the system's request was never cancelled | Option C, step 2 |
| F2 | Thumbnails are made without a limit (the fetcher returns a bitmap, so Coil's 4-decoder lock never applies; Coil's IO pool allows 64): against `project.md` §5.6 rule 4 | Confirmed: 12 at once | Option C, step 2 |
| F3 | Suspected: Coil keys a card's `File` with a `stat` on the main thread | **Withdrawn**: `addLastModifiedToFileCacheKey` is off by default in Coil 3.6 (it was on in Coil 2); a mutation (turning it on) made the test fail, so the test could see it | none |
| F4 | Full screen is black until its 2× decode finishes, although the card's image is in the memory cache | Confirmed (centre pixel black; a positive control with the decode allowed to finish shows the photo) | Proposed: the card's image as placeholder; owner to decide |
| F5 | On Android 8–9 every thumbnail decodes the whole photo or video, though the system has a thumbnail | Confirmed: MediaStore never asked | Option C |
| F6 | The image memory cache (≤ 20 % of the app's heap limit) stays full while the app is in the background | Code fact (Coil's default does not trim) | Proposed: `trimMemoryCacheOnBackground`; owner to decide |

Checked and found fine: card decoding at card size with hardware bitmaps and Coil's 4-decoder lock; preloads hit the memory cache (preload `EXACT` at the deck's size, card `INEXACT` at the same size, 1 px tolerance in `MemoryCacheService`); about five card bitmaps of 3–6 MB against a cache of 25–51 MB (20 % of a 128–256 MB heap class); the strip's 25-item window in a `LazyRow` (about 2.5 MB of thumbnails); no disk cache.

### Step 1 — The picker's ⇅ orders its list; the session starts in the setting's order

- **Changed**: the Order chip in the picker's bottom panel is gone; a ⇅ action in the top bar (inside a folder, like the swipe screen's) orders the open folder's list and every folder opened after: Name A–Z (default, each time the picker opens) / Z–A, Recently / Least recently changed, Largest / Smallest first (`PickerSort`). Folders stay first; folders have no size, so the size orders list them by name; ties by name. Date taken and random are not offered: the file system has no date taken, and a random list helps no one. A new session now starts in Settings → Starting order (`SwiperConfig.defaultSort`), re-sortable on the swipe screen as before. Content description "Sort the list".
- **Listing**: `FolderEntry.modifiedMillis`; `AndroidMediaLibrary.list` reads each entry with one `Files.readAttributes` (type, size, date) instead of `isDirectory` + `length` (`docs/performance.md` §4 item 5); entries that vanished or cannot be read since the directory was listed are left out (before: listed as size 0).
- **Cost**: the default order is what `list` already returns from its IO thread, so opening a folder adds no sorting; another order sorts the folder's list on the main thread once per change or folder opened (O(n log n); a user action, allowed by `docs/performance.md` §1.2).
- **Tests** (written before the code; they did not compile without it, so each was then shown to catch its bug by a mutation): `PickerSortTest` (five tests, pure), `NewSessionViewModelTest.theOrderSortsTheOpenFolderAndEveryFolderOpenedAfter` (mutations: setSort not re-sorting; a newly opened folder ignoring the order — both fail it), `…theSessionStartsInTheOrderFromTheSettingsWhateverOrderTheListIsIn` (mutation: fixed order — fails), `AndroidMediaLibraryTest.listShowsFoldersThenMediaAndHidesEverythingElse` now checks dates (mutation: date 0 — fails), `OrganizerScreensTest.theListOrderIsInTheTopBarOfAnOpenFolderOnlyAndShowsTheCurrentChoice` (mutation: action at the roots too — fails). `nextScansWithTheChosenOptions…` now expects the default session order.
- **Screenshot**: `organizer_picker_light.png` re-recorded and looked at: ⇅ beside "Select this folder", the bottom panel with Photos, Videos and Next only.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m`, warm cache); 377 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,373,016 bytes (−6,728). The first full run failed once on `ApplyTest.aFailedItemKeepsItsDecisionAndIsRetriedByApplyingAgain` (its 5 s wait for Room's thread timed out while lint, R8 and all tests ran in parallel); the class passed 3 of 3 runs alone and the next full run passed. Unrelated to this change (no apply code touched); logged in `handoff.md` §13, test left as it is.

### Step 3 — Review of step 1 (Sonnet sub-agent): two risks fixed

The review found no bug (checked: `PickerSort.NAME_AZ` equals the library's `FolderEntryOrder`; no race between `setSort` and a pending load, as `load` reads the order inside the atomic update; symlinks followed like `File.isDirectory`; Android reports missing or unreadable entries as `IOException`s). Two risks, both acted on:

- **Top bar on a small phone**: at 320 dp with 1.5× text the ⇅ took the last room in the top bar and the folder's name disappeared (new screenshot `organizer_picker_small_large_font.png`, seen before the fix). The ⇅ moved to the end of the breadcrumb row, right above the list it orders (as the folder step puts its sort in the list's header); the top bar is again exactly as before this session. Still there and older than this session: "✓ Select this folder" leaves the name only "…" in that configuration; logged in `handoff.md` §13 for the owner.
- **Skipping the default sort relied on an unenforced match**: `AndroidMediaLibraryTest.listIsAlreadyInThePickersDefaultOrder` lists a real directory with mixed-case names and asserts it is already in `PickerSort.DEFAULT` (mutation: a case-sensitive library order fails it).
- Not changed: an entry gone since listing is now left out; this is noted in step 1.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 46s`); 381 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,374,096 bytes (+516); both screenshots looked at.

### Step 2 — Thumbnails: cancelled when no longer wanted, at most four at once (findings F1, F2)

- **Changed** (`MediaThumbnail.kt`): the `CancellationSignal` given to `loadThumbnail` (and now also to the MediaStore lookup, `mediaStoreEntry(…, signal)`) is cancelled by a child coroutine the moment the request is cancelled (`withCancellationSignal`); before, a completion handler cancelled it only after the blocking call had returned. A shared `Semaphore(4)` limits system thumbnails being made at once; a request cancelled while waiting never starts. Decoding files (Android 8–9, unknown files) was already limited by Coil's own lock.
- **Effect**: flinging the strip, review grid (and the coming picker thumbnails) stops the system's work for thumbnails scrolled away, and never runs more than four. Not measured on a device.
- **Tests** (both failed before the change, pass after): `MediaThumbnailsTest.aThumbnailNoLongerWantedStopsTheSystemsWork` (a fake MediaStore holds the thumbnail until its signal is cancelled; the loader runs on its real threads), `…atMostFourThumbnailsAreMadeAtOnce` (12 requests at once: before 12, now 4).
- **Verified**: `scripts/verify.sh` (all tasks with `--continue`): tests 379, 0 failing; Android Lint 0 issues; screenshots match; release built, `classes.dex` 3,373,580 bytes (+564). detekt failed on one test line over 120 characters; wrapped, `./gradlew detekt` then clean.

### Step 4 — Thumbnails without decoding whole photos on Android 8–9 and for files MediaStore does not know (finding F5)

- **Changed**: a thumbnail now tries, in order, (1) the system's — Android 10+ `loadThumbnail` as before; **Android 8–9: the thumbnail MediaStore has stored**, read from its thumbnail table and decoded near the wanted size (`storedThumbnail`); (2) **the thumbnail cameras put inside JPEG/DNG (HEIC from Android 9) files** (`embeddedThumbnail`), only when it is at least the wanted size (a 160 × 120 one is not stretched over a grid tile); (3) the file decoded at the wanted size, as before. Both new sources only read: no file is written by the app, and nothing asks the system to make a thumbnail.
- **Rejected, with evidence**: the platform's `MediaStore.Images.Thumbnails.getThumbnail` (Android 9 source: `MiniThumbFile` deletes old `.thumbdata` files, creates `DCIM/.thumbnails` and opens a data file read-write from the calling app's process; when no thumbnail is stored it decodes the whole photo in that process, `MediaStore.java` `InternalThumbnails.getThumbnail`). `ExifInterface(path)`: on Android 12+ it first asks MediaStore whether the file must be transcoded (`FileUtils.convertToModernFd`, seen in a test as an extra `openTypedAssetFile`); EXIF is read from a `FileInputStream` instead, and the thumbnail bytes at `getThumbnailRange` from the same open file (the stream mode's own `getThumbnailBytes` duplicates the descriptor, which works on devices but not in Robolectric).
- **Orientation**: Android 9's `ThumbnailUtils` stores thumbnails as the camera wrote the pixels (no orientation code at all), so the photo's MediaStore `orientation` (read with the entry on 8–9 only) turns them; EXIF thumbnails are turned by the EXIF orientation (all eight values).
- **Tests**: `MediaThumbnailsTest` — `aPhotoMediaStoreDoesNotKnowShowsTheThumbnailInsideTheFile`, `theThumbnailInsideTheFileIsTurnedAsThePhotoIs`, `onAndroid9TheSystemsStoredThumbnailIsReadAndNothingIsWritten` (failed before the change), `onAndroid9TheStoredThumbnailIsTurnedAsThePhotoIs`, and two guards that passed at once and were each shown to catch a mutation: `aThumbnailInsideTheFileSmallerThanWantedIsNotUsed` (size check removed → fails), `onAndroid9WithoutAStoredThumbnailNoneIsMadeAndTheFileIsDecoded` (platform `getThumbnail` used → fails: it asks for one to be made). Rotation removed → the Android 9 orientation test fails. JPEGs with an EXIF thumbnail are built by `JpegWithThumbnail.kt`.
- **Not verified** (no device): how many photos on a real Android 8–9 phone have a stored thumbnail; EXIF thumbnail coverage of real camera files (Android 9's own `ThumbnailUtils` tries it first too, `createThumbnailFromEXIF`); decode times.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 25s`); 387 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,376,488 bytes (+2,908).

### Step 5 — Thumbnails in the picker (setting, off by default)

- **Added**: `SwiperConfig.pickerThumbnails` (stored as `swiper_picker_thumbnails`), a switch "Thumbnails when choosing photos — Small previews instead of icons; nothing is stored" at the end of Settings → Swipe & Organize → New sessions. With it on, photo and video rows of the picker show a 48 dp rounded preview (`thumbnailModel`: steps 2 and 4's sources, decoded at 48 dp, memory cache only); the type icon shows until the preview arrives and stays when there is none; folders keep their icon. `NewSessionRoute` passes the setting (read when the picker opens).
- **Why this costs little**: rows are a `LazyColumn` (only rows on screen, plus one prefetched, ask for previews); a 48 dp preview is about 60–80 KB in the memory cache (≤ 20 % of the app's heap limit, trimmed by the system under pressure); a row scrolled away cancels its request (step 2), at most four are made at once; nothing is written to disk.
- **Tests** (written first; they did not compile without the field, so each was shown to catch a mutation): `SwiperSettingsTest.everyOptionSurvivesBeingStored` (not stored → fails), `SwiperSettingsScreenTest` (the switch listed and storing only its option; a switch that does nothing → fails), `OrganizerScreensTest.photosAndVideosShowThumbnailsOnlyWhenTheSettingIsOnAndFoldersNever` / `…withoutTheSettingRowsShowOnlyTheirIcon` (folders given previews → fails), new `NewSessionRouteTest` (the route not passing the setting → fails). The thumbnail's tag is inside the clickable row, whose semantics merge: tests read the unmerged tree.
- **Screenshots** (looked at): new `organizer_picker_thumbnails_light.png` (two real decoded photos, a file that cannot be decoded keeps its icon, folders keep theirs); `swiper_settings_light.png` and `swiper_settings_dark_hidden.png` re-recorded with the new switch at the end of New sessions.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 11s`); 392 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,379,788 bytes (+3,300; session total +44 from the 3,379,744 baseline).

### Step 6 — Review of steps 2, 4 and 5 (Sonnet sub-agent): three risks fixed

The review found no correctness bug (checked: the signal is cancelled only through the watcher, so `OperationCanceledException` cannot become a spurious empty image; the watcher and permit are always released; the two projection indexes never clash; `Video.Thumbnails.KIND`/`MINI_KIND` equal the image ones; bitmaps are recycled only when a new one was made; picker rows reset their state per path). Acted on:

- **EXIF size rule too strict** (risk): a camera's usual 160 × 120 thumbnail failed a 48 dp picker tile on a 3× screen (144 px) and fell through to a full decode, the case it is meant to avoid. Now the thumbnail may be enlarged up to 1.25× as drawn — for a cropped tile (`Scale.FILL`) the larger factor, fitted the smaller. Tests: `aThumbnailInsideTheFileSlightlySmallerThanWantedIsUsed`, `forACroppedTileTheThumbnailsShortSideCounts` (both failed before); `…FarSmallerThanWantedIsNotUsed` stays (mutation: limit 3× fails both guards).
- **Stale EXIF thumbnails** (risk): an editor that crops without rewriting the thumbnail would show the old picture. The thumbnail is now used only when its shape matches the photo's stored size (`TAG_IMAGE_WIDTH`/`LENGTH`) within 5 % (this also skips thumbnails padded with bars). Test: `aThumbnailInsideTheFileOfAnotherShapeThanThePhotoIsNotUsed` (failed before). Test thumbnails now have the photo's 3:2 shape.
- **Only `IOException` caught** (risk): a MediaStore refusing access (`SecurityException`) or malformed EXIF (a runtime exception on Android 8–9) failed the thumbnail instead of decoding the file. Each source now passes to the next on a runtime exception; cancellation still propagates. Test: `aMediaStoreThatRefusesTheLookupFallsBackToTheFile` (failed before).
- **Nit, fixed**: a request cancelled while the system source returned nothing no longer reads EXIF (`ensureActive` between the sources).
- **Not changed, noted**: Android 8–9's stored thumbnail (about 512 × 384) has no size or staleness check (fine up to the review grid's size); the thumbnail cache key is the path only (as before this session); no test parses a real HEIC through a stream on Android 9.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 29s`); 396 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,380,180 bytes (+392; session total +436 over the 3,379,744 baseline).

---

## 2026-11-24 — Swiper and review: settings access, finished screen, image card, review batch editing

Owner's ask: (1) swiper settings reachable from the session screens; (2) check the swiper settings and their grouping; (3) find missing swiper logic or UX; (4) review screen: batch selection across groups with Keep / Delete / Undecided / Move, sorting per group, a Restart button with confirmation; (5) undo and the strip still usable after every photo is decided; (6) check HEIF/HEIC and video/HEVC support and video preview; (7) open-in-another-app (top left) and full-screen (top right) buttons on the card, and an image-card settings group (buttons, file name, date, size); (8) keep and delete hints 20 % higher, at 70 % of the card's height from its bottom.

Owner's decisions (asked this session): a settings button on the session list and on the swipe screen, both opening Swipe & Organize, the open session following changes live; universal-folder changes must not change a live session; review sorting is a menu per group; Restart clears every decision (order and folders kept); full screen is a viewer with pinch and double-tap zoom, videos showing their frame.

Baseline (commit `531943c`, clean tree, `scripts/verify.sh`): `BUILD SUCCESSFUL in 7m 54s`, 318 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 3,327,292 bytes. Container-local Maven mirror applied pre-emptively (owner-approved; nothing in the repository).

### Step 1 — Keep and delete hints at 70 % of the card's height

- **Changed**: the keep and delete hint icons (also the faded resting hint of a reopened photo) are centred at 70 % of the card's height from its bottom instead of the middle (`SIDE_HINT_HEIGHT`, a small `Alignment` in `Hints.kt`); each icon now carries its own inset, so the fraction is of the card itself. Up, down and the move hint are unchanged.
- **Test**: `SwipeTest.hintIconsSitOnTheSideTheDragUncovers` now asserts both side hints' centres at 70 % from the bottom; it failed before the change (line 139).
- **Screenshots**: `organizer_hint_keep_light`, `organizer_reopened_keep_light` re-recorded; looked at (heart centre at 30 % from the card's top).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 9s`); 318 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,327,812 bytes (+520).

### Step 2 — Undo and the strip after the last photo

- **Built**: with every photo decided, the screen still shows the preview strip (the session's last 25 items, none current, scrolled to the end; tap one to reopen it), the action row with **Undo** enabled (delete, skip and keep greyed, in their usual places) and a swipe down on the finished panel undoes too (same rule and settings as on a card). The tray is hidden (nothing to move).
- **Bug found by a new test and fixed**: the last card's fly-off offset stayed with the deck while finished, so undo drew that same photo off-screen for one frame before the deck's reset ran. `DeckState.clear()` now gives up the offset when the session finishes.
- **Tests** (each failed first): `SwipeViewModelTest.aFinishedSessionKeepsItsStripAndUndo`, `SwipeTest.aFinishedSessionCanStillUndoAndReopenFromTheStrip`, `SwipeTest.aFinishedSessionWithNothingToUndoIgnoresASwipeDown`, `SwipeHandOverTest.undoAfterTheLastPhotoShowsItAtRestFromItsFirstFrame` (looper-stepped; mutation check: without `deck.clear()` it fails).
- **Screenshot**: `organizer_swipe_finished_dark` re-recorded with the strip; looked at.
- **Structure**: the finished panel and its undo swipe moved to `swipe/Finished.kt` (detekt's function limit per file).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 23s`); 322 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,330,388 bytes (+2,576).

### Step 3 — Swiper settings from the session list and from an open session

- **Analysis (task 1)**: a separate quick-settings sheet would duplicate the settings page; the tray and strip already collapse in place and the order menu is in the top bar. Owner chose a ⚙ on the session list and on the swipe screen, both opening Swipe & Organize, the open session following changes on return.
- **Built**: ⚙ in both top bars (`organizer_settings` text). Opened from a session it is pushed over it (the session's view model, undo and state stay).
- **Live changes (bugs this would have exposed, fixed)**: (1) `preloadCount` was fixed when the session opened (a view-model constructor value); the view model now always looks `LOOKAHEAD` (4) cards ahead and the route preloads as many as the current setting asks. (2) The tray's starting layout was read once; a first fix keyed `rememberSaveable` on the setting, and the new navigation test showed it does not work: a screen restored from the back stack gets its saved value back without any key comparison. `rememberTrayStyle` now remembers the setting the handle's choice was made under, and a different setting wins.
- **Universal folders (owner's check)**: an open session's tray is its own `session_folder` rows; universal changes (add, reorder, unstar, even of a folder in the tray) leave its folders and order unchanged. The tray star still shows whether a folder is universal now (a property of the folder, not of the session).
- **Settings check (task 2)**: every option is read clamped and written only when it differs from its default (`SwiperSettingsTest`, unchanged and green). Groups were sound; fixed: the Vibration summary now also names the tick when a carried photo reaches a folder (the code did that, the text did not say so). The one-row "Photo card" group grows with the image-card options in step 4.
- **Tests**: `AppNavigationTest.swiperSettingsOpenFromTheSessionListAndAnOpenSessionFollowsThem` (failed first: no ⚙; then failed on the keyed `rememberSaveable`), `AppNavigationTest.theTrayLayoutChosenWithItsHandleSurvivesASettingsVisitThatLeftTheLayoutAlone` and `SwipeViewModelTest.changingTheUniversalFoldersLeavesAnOpenSessionsTrayAlone` (both passed at once; mutation checks: ignoring the handle's choice, and copying universal folders into a session's tray, each make them fail); `SwipeViewModelTest.actionsUpdateCountsCurrentItemAndPreload` now expects four cards ahead (**changed test**: the view model no longer takes the preload setting).
- **Screenshots**: session list (⚙), swipe screens with the ⚙ (`SwipeScreenshotTest` now passes it with the tray and strip), settings page (Vibration text) re-recorded; looked at: the top bar keeps the name and counts on a phone.
- **Structure**: `rememberTrayStyle` lives in `swipe/TrayUi.kt` (detekt's function limit for `OrganizerRoutes.kt`).
- **Flaky test seen once (not from this change)**: `NewSessionViewModelTest.backWhileTheSessionIsBeingCreatedIsIgnored` failed in one gate run: it reads `creating` after `start()`, and the database thread can finish first. Passed in 3 reruns and the next gate; recorded in `handoff.md` §13.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 55s`); 325 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,332,240 bytes (+1,852).

### Step 4 — Image card settings: file name, date and size

- **Built**: the settings group "Photo card" (one switch for all details) is now **Image card** with a switch each for **File name**, **Date** and **Size** (`SwiperConfig.showFileName`, `showDate`, `showSize`); the card shows the name on its own line, then size · date or whichever of the two is on, and no scrim when none is. The two card buttons (steps 5 and 6) join this group.
- **Stored settings**: the old key `swiper_show_details` is read as the default of the three (someone who hid the details keeps them hidden) and removed on the next write.
- **Tests** (failed to compile first): `SwiperSettingsTest.theSingleDetailsSwitchOfAnEarlierVersionStillHidesEachDetail` (mutation check: without the fallback it fails), `everythingChanged` with the three fields, `SwipeTest.theCardShowsOnlyTheDetailsChosenInTheSettings`, `SwipeTest.aCardWithNoDetailsChosenHasNoDetailsLine`; `SwiperSettingsScreenTest` uses the three switches (**changed tests**: the one details switch is gone).
- **Screenshots**: `swiper_settings_light`, `swiper_settings_dark_hidden` re-recorded; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 36s`); 328 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,335,216 bytes (+2,976).

### Step 5 — Open in another app from the card

- **Built**: a small "open in another app" icon at the top card's top left (no fill; a faint shade at the card's top keeps the white icon readable on light photos). It opens an **Open with** chooser for the photo or video: `ACTION_VIEW` on the file's MediaStore `content://` entry with a read grant, so no own `FileProvider` (which would expose storage) and no new permission. A file MediaStore does not know, or no app for its type, shows a short message. Setting: Image card → Open in another app (`showOpenWithButton`, on).
- **Refactor**: the MediaStore lookup by path moved out of `MediaThumbnail` into `mediaStoreEntry` (now also for Android 8–9 and with the MIME type); thumbnails use it unchanged (`MediaThumbnailsTest` green).
- **Found while testing**: the message after the lookup could run on the lookup's thread in tests (the composition's dispatcher resumes on the caller's thread there); the chooser and message now run explicitly on the main thread.
- **Tests**: `OpenElsewhereTest` (4: photo and video entries with type and grant, Android 9's external collection with `@Config(sdk = [28])`, an unknown file; failed to compile first); `SwipeTest.theOpenInAnotherAppButtonOpensTheTopPhoto`, `…CanBeTurnedOff`, `aSwipeThatStartsOnACardButtonStillSwipes` (a first version swiped only across the 48 dp button and failed for that reason; fixed to a real distance; mutation check: a button that consumes movement makes it fail); settings tests with the new switch.
- **Screenshots**: swipe screens with the button (`SwipeScreenshotTest` passes `CardActions` with the tray and strip), settings page; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 39s`); 335 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,341,476 bytes (+6,260).

### Step 6 — Full screen with zoom from the card

- **Built**: a full-screen icon at the top card's top right opens the photo on black: pinch or double tap to zoom (double tap: 2.5× on the tapped point, again: back to fit; at most 5×), drag to move a zoomed photo (never past its edges), ✕ or Back closes and the session is exactly as it was. Videos show their frame and the video badge (playback not built). Setting: Image card → Full screen (`showFullScreenButton`, on).
- **Performance** (skill checklist): the photo is decoded once at twice the screen (fit, inexact): a 12 MP portrait photo becomes about 2160 × 2880 (≈ 25 MB) instead of 48 MB, sharp up to 2× zoom; it skips the memory cache, so it never pushes out the deck's preloaded cards and is freed on close. Zoom and pan change only the graphics layer (state read in `graphicsLayer {}` and the gesture handlers, never in composition); nothing runs while idle (`FullScreenViewerTest.holdingAFingerOnThePhotoLetsTheScreenRest`). The zoom is reset with the photo (`remember(item.id)`), not in an effect. Not measured on a device: decode time of a large HEIC at this size.
- **Rules**: pure `Zoom` (pinch about the centroid keeps the point under the fingers, clamped to the image's edges, double-tap target) with `ZoomTest` (6, written first; found a real defect: `coerceIn(-0f, 0f)` gives `-0.0`, which made equal zooms compare unequal).
- **Structure**: the viewer is shown over the swipe route like the folder picker (`rememberFullScreen`, by id, kept on rotation, forgotten if another photo is on top after a restore). The outcome-to-action mapping moved into `SwipeViewModel.decide` (detekt's complexity limit for `SwipeRoute`).
- **Tests**: `FullScreenViewerTest` (double tap in and out, pinch, close and Back, resting finger; failed to compile first; mutation check: an unscaled layer fails both zoom tests), `SwipeTest` full-screen button on and off, `AppNavigationTest.theFullScreenViewerOpensFromTheCardAndBackReturnsToTheSameCard`, settings tests with the new switch.
- **Screenshots**: new `organizer_full_screen_dark`; swipe screens with both buttons; settings page; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 13s`); 349 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,353,548 bytes (+12,072).

### Step 7 — Restart a session from the review screen

- **Built**: a Restart button in the review's top bar asks first ("Every photo becomes undecided and sorting starts again from the first photo. Nothing on your device changes."), then clears every decision (folder choices too), puts all photos in the session's current order with its stored seed (a random order comes back as it started), clears undo and returns to swiping at the first photo. Not while Apply runs.
- **Rules**: `SessionEngine.restart(order, seed)`; `LiveSession.restart()` supplies the session's order and seed; saved like any change (changed items and the new order in one batch).
- **Structure**: `ReviewScreen` was at detekt's complexity and function limits; the top bar became `ReviewTopBar` and the grid pieces moved to `review/ReviewGrid.kt` (also where the next two steps add sorting and selection).
- **Tests** (failed to compile first): `SessionEngineTest.restartMakesEveryItemUndecidedInTheSessionsOrderFromTheFirst`, `…restartingAReopenedItemForgetsWhereTheDeckWouldReturn`, `ReviewTest.restartClearsEveryDecisionAndSwipingStartsAgainFromTheFirst` (through the store: saved), `ReviewTest.restartAsksFirstAndCancelChangesNothing`.
- **Screenshots**: `organizer_review_light`, `organizer_apply_result_light` (top bar) re-recorded; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 52s`); 353 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,357,564 bytes (+4,016).

### Review 1 (independent Sonnet agent, steps 1–6) and fixes

- **Agent**: read-only review of `531943c..447b036`; no high-severity defect. Each finding checked against the code before acting.
- **Fixed** (each with a test that failed first, or a mutation check):
  1. "Open in another app" promised a message when no app can open the file, but `createChooser` always resolves (the system chooser shows its own "no apps" text): the docs now say so. A MediaStore lookup that throws (`SecurityException`, `IllegalArgumentException`) would have crashed the app inside the coroutine; it now shows the message (`OpenElsewhereTest.aMediaStoreThatRefusesTheLookupSaysSoInsteadOfCrashing`).
  2. The chooser was started with `FLAG_ACTIVITY_NEW_TASK` from an activity: an extra Recents entry and odd Back. Only a non-activity context adds it now (assertion added to `aPhotoOpensInTheChosenAppThroughItsMediaStoreEntry`, failed first).
  3. A handle choice replaced by a new tray-layout setting came back when the setting returned to its old value; a setting change now ends it for good (`AppNavigationTest.aReplacedHandleChoiceDoesNotComeBackWithTheOldSetting`, failed first).
  4. The viewer's tests never loaded an image, so the photo's own shape never reached the pan limits: `FullScreenViewerTest.aLoadedPhotosOwnShapeLimitsPanning` decodes a real landscape photo (native graphics; passes on the code; mutation check: dropping the `onSuccess` wiring fails it).
  5. The finished panel's undo swipe captured its callback without `rememberUpdatedState` (CLAUDE.md pitfall); it reads the latest one now. Harmless today (no test can see it), done to keep the rule.
- **Docs only**: zoom beyond 2× enlarges the 2×-decoded photo; deliberate (3× would cost about 56 MB), now stated.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 54s`); 356 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,357,748 bytes (+184).

### Step 8 — Sorting each review group on its own

- **Built**: each review group's header has a sort button: **Session order** or any of the session's sort choices except random (which means nothing here). The group says its order next to its count ("3 · 6.0 MB · Largest first"), so it is clear while closed. Other groups keep theirs; the order holds while decisions change (a photo moved into a sorted group lands in its sorted place) for as long as the review is open.
- **Rules**: `ReviewViewModel.sortSection(key, choice)`; `group` sorts a section only when it has its own order (O(n log n) for that section; the regroup on each change stays O(items) otherwise). `ReviewSection.key()` moved next to the model.
- **Tests** (failed to compile first): `ReviewTest.eachSectionSortsOnItsOwnAndKeepsItsOrderThroughChanges` (real store), `ReviewTest.eachSectionHasItsOwnSortMenu`.
- **Screenshots**: `organizer_review_light`, `organizer_apply_result_light` re-recorded (sort button per header); looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 59s`); 358 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,360,724 bytes (+2,976). (The libraries' start-up profile in the APK went from 8,854 to 7,156 bytes: it lists library classes R8 keeps, which shift with the code; still present.)

### Step 9 — Batch selection on the review screen

- **Built**: long-press a photo to start selecting; then taps add or remove (no single-photo dialog meanwhile); each group's header gets a box for the whole group (all / some / none; works while the group is closed, for large groups). The top bar becomes "N selected" with **Keep**, **Delete**, **Move** (a menu of the session's folders) and **Decide later**; any of them applies to every selected photo from every group and ends selecting; ✕ or Back ends it without a change. Selected thumbnails are outlined with a check; TalkBack reads "selected" and offers "Select" as the long-press action.
- **Rules**: `SessionEngine.setDecisions(ids, …)` changes them in one pass; photos made undecided again are merged into the undecided ones in the current order together (O(items + k log k) instead of O(items) each). The selection is kept by id in the view model (survives regrouping, sorting and rotation; thousands of ids would not fit in saved state); applied photos leave it.
- **Bug found and fixed (from step 8)**: the review route never passed `onSortSection` to the screen, so in the app the group sort menu did nothing; the view model and the screen were each tested, the connection was not. Fixed here, and `AppNavigationTest.reviewSortsAGroupAndAppliesABatchDecisionToTheSession` now goes through the real route (mutation check: without the line it fails).
- **Tests**: `SessionEngineTest.aBatchDecisionChangesEachChosenItemAndForgetsUndo`, `…aBatchMadeUndecidedLandsWhereOneByOneWouldPutThem` (compares with `setDecision` one by one; it caught a bug in my first merge, which dropped the photos placed after the last undecided one), `…aBatchMadeUndecidedInRandomOrderStaysInPlace`; `ReviewTest.aBatchDecisionReachesTheSelectedPhotosOfEveryGroupAndEndsTheSelection` (real store), `…aLongPressStartsSelectingAndTapsThenAddOrRemove`, `…selectedPhotosCanBeMovedToAFolderOrLeftUndecided`, `…theGroupBoxSelectsAndUnselectsTheWholeGroupAndBackEndsSelecting`; all failed to compile first. `ReviewTest` now runs in an activity (for Back).
- **Screenshot**: new `organizer_review_selecting_light`; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 3m 2s`); 367 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,377,652 bytes (+16,928).

### Step 10 — Formats, video, and a card for files that cannot be shown

- **HEIF/HEIC and video/HEVC (task 6), from the code**: every common photo and video extension is listed (`MediaFiles.kt`); sessions come from MediaStore. Full photos use Android's decoders: HEIC/HEIF from Android 9, AVIF from 12; Android 8 cannot decode HEIC at all. Previews on Android 10+ are system thumbnails (fine for HEIC and video). Videos, HEVC included, show their first frame through Coil's video-frame decoder (the phone's codecs, decoded at card size off the main thread: efficient). **Video playback does not exist**; held off as asked. Written down in `project.md` §5.5.1. Not verifiable here: real HEIC/HEVC/DNG files on a phone (no device; Robolectric has no HEIF decoder).
- **Built (task 3)**: a photo that cannot be shown (deleted outside the app, damaged, HEIC on Android 8) used to leave a blank card; it now says "Can’t show this file" with its details, and can still be decided or opened in another app. `MediaCard` moved to `swipe/MediaCard.kt` (detekt's function limit).
- **Swiper check (task 3), not built (suggestions for the owner)**: tap the photo to open full screen (`project.md` §4.3 says so; the button exists now, a tap would compete with drags); keep the screen on while swiping (already on the owner's later list); a video's length on the card (needs MediaStore's duration column in the session); the first-run gesture tutorial (§4.10). Everything else checked in steps 2–6 (finished screen, settings live, card buttons).
- **Test**: `SwipeTest.aPhotoThatCannotBeShownSaysSoAndCanStillBeDecided` (failed first: no text). **Screenshot**: new `organizer_no_preview_light`; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 51s`); 369 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,379,452 bytes (+1,800).

### Review 2 (independent Sonnet agent, steps 7–10) and fixes

- **Agent**: read-only review of `c37c986..4659ddc`; no high-severity defect; checked clean: batch bookkeeping (totals, changed items, order, current photo), restart edge cases, selection by id through sorting and applying, `ReviewItem.index` after a group sort, Back and Apply while selecting.
- **Fixed**:
  1. With no other undecided photo left (e.g. re-sorted mid-way, everything decided, then "Decide later" on all), the batch left the photos in their mixed old places, while the docs promised the one-by-one result (which there even depends on the order of the calls). They are now sorted within their own places, like a re-sort (`SessionEngineTest.aBatchMadeUndecidedWithNoOtherUndecidedLeftIsSortedInItsOwnPlaces`, failed first).
  2. Two doc comments had landed on the wrong functions (`LiveSession.changeSort`, `MediaCard`'s `Details`).
  3. `ReviewViewModel.restart()` returns whether it restarted; the route goes back to swiping only then (it could not happen today: the Apply dialog is modal). Restart also clears the selection (`ReviewTest.restartClearsEveryDecision…` now asserts both; mutation check: without clearing it fails).
- **Not changed**: selection cost for tens of thousands of photos (set copied per tap, headers count per change): logged in `handoff.md` §13, measure first. A video whose frame cannot be decoded now shows "Can't show this file" instead of the play badge: intended.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 54s`); 370 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,379,744 bytes (+292; session total +52,452 from the 3,327,292 baseline).

## 2026-11-23 — Folder picking: multi-select picker, folder step rebuilt, universal folders page

Owner's ask: (1) choose target folders with the same picker as photos, several at once; (2) the folder step must not list every folder used before: a collapsible **Universal folders** list (unticked by default; "included if Skip is selected"; unstar, remove and reorder staged until a Save button in the top bar is tapped) and a collapsible **Selected** list (folders picked now: tick, remove, star to make universal, drag, sort); the Universal folders settings page lists only universal folders, each with a remove cross and a drag handle, and adds new ones.

Owner's decisions (asked this session): bottom buttons are only Skip (nothing ticked: every universal folder) / Start (exactly the ticked folders), the "w/o universal" buttons go; an unstarred universal folder moves to Selected in the list's current sort, or to the top when the list was reordered by hand; sort options Name A–Z, Name Z–A, order picked; the swipe tray's add uses the new picker too.

Baseline (commit `6343fae`, clean tree, `scripts/verify.sh`): `BUILD SUCCESSFUL in 7m 24s`, 287 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 3,295,952 bytes. Container-local Maven mirror applied pre-emptively (owner-approved; nothing in the repository).

### Step 1 — Folder picker like the photo picker, several folders at once

- **Built**: `FolderPicker` (full screen) replaces the one-folder `AddFolderDialog`: the photo picker's top bar (folder name, back / close, "Select this folder"), breadcrumb, folder rows with checkboxes (ticked rows tinted), a bottom panel with the ticked folders as removable chips and **Add folders**. "New folder here" is kept (first row in a folder; named in a small dialog, created at apply time). Targets are independent: a folder and one inside it can both be ticked (unlike sources). Used by the folder step and the swipe screen's tray (`FolderPickerRoute` over the calling screen; back goes up a folder and closes at the roots; the covered screen is hidden from TalkBack meanwhile). The pieces both browsers share moved to `picker/BrowseParts.kt` unchanged (the photo picker's golden images are byte-identical).
- **Tests**: `FolderPickerTest` (7), `FolderPickerRouteTest` (2), both failed to compile first; `SwipeViewModelTest` now adds two folders in one go and checks their order. Mutation check: back always closing the picker fails `backGoesUpFolderByFolderAndClosesAtTheRoots`. Removed: `FolderTrayTest.addFolderDialogOffersTheShownFolder` (the dialog is gone; "Select this folder" is covered by `FolderPickerTest.rowsOpenOrTickAndAddNeedsAChoice`).
- **Screenshot**: new `organizer_folder_picker_light`, looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 14s`); 296 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,304,136 bytes (+8,184).

### Step 2 — The folder step: universal and selected folders

- **Built**: the folder step no longer lists every folder used before. **Universal folders** (collapsible; unticked; "Universal folders are included if “Skip” is selected"): tick, unstar (moves to Selected), remove, drag; any change shows **Save** in the top bar, and only Save stores it (leaving or starting without it keeps the stored list). **Selected** (collapsible): the folders picked with the folder picker, ticked; tick, star (moves to the end of Universal), remove, drag, and a sort menu (Order picked, Name A–Z, Name Z–A; "Your order" once dragged). Folders picked here reach the folder library only when the session starts. One bottom button: **Skip** (nothing ticked: every universal folder) or **Start** (exactly the ticked folders, universal ones at `universalPlacement`); the "w/o universal" buttons are gone (owner's decision).
- **Rules** are a pure state class (`FolderStepState`); drag-to-reorder is a small shared piece (`ColumnReorder`, also for the settings page next), with TalkBack move up/down actions on each handle. `sessionFolderIds` in `:core:session` and its test were removed: the rule now lives in `FolderStepState.sessionPaths` (tested there).
- **Tests**: `FolderStepStateTest` (10) and `ColumnReorderTest` (4) — written before running, so each was shown to fail on a deliberately broken version: unstar in manual order appended instead of at the top, and a stored change overwriting pending edits (2 failures); `NewSessionViewModelTest` folder tests rewritten for the new rules (8, real store; failed to compile first); `OrganizerScreensTest` folder-step tests rewritten (6: actions, Save, collapsing, sort, drag, TalkBack action). **Changed tests**: the old folder-step tests asserted the "w/o universal" buttons and the library list, the behaviour this step replaces.
- **Bugs found by the tests and fixed before commit**: (1) the drag handle compared the final order with the order *shown* (already including the drag), so a drag was never reported; the drag test now lets frames run between moves, as on a phone, and fails on the old code (mutation check). (2) The scroll area was padded inside, so "scroll into view" (also used by TalkBack) could leave a row under the bottom bar; padding is now outside the scroll area.
- **Found in the screenshots and fixed**: on 320 dp with 1.5× text the folder names shrank to "F…" and "Selected" wrapped; rows now use a compact layout and move their controls under the name when the name would be too narrow, and the sort label shortens instead of the title wrapping. A first fix halved the header's free width (chevron in the middle, "Name A…" cut on a normal phone); corrected.
- **Screenshots**: `organizer_picker_folders_light` re-recorded, new `organizer_picker_folders_small_large_font`; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 17s`); 314 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,330,368 bytes (+26,232).

### Step 3 — Settings → Universal folders: only universal folders

- **Built**: the page lists only the universal folders (no "Other folders"), each with a **cross** (remove) and a **drag handle** (the folder step's `ColumnReorder`; TalkBack gets move up/down actions); **Add folders** opens the new folder picker and adds the picked folders at the end. Changes are stored at once (the staged Save is only for the folder step, as asked). The arrows and stars are gone; the intro now explains the folder step and Skip.
- **Rules**: each change is one transaction, applied in the order made (the lock kept from 2026-11-22); a reorder made on a list that changed meanwhile (e.g. a folder removed in between) is ignored, so a removed folder never comes back.
- **Tests**: `UniversalFoldersTest` rewritten (5; failed to compile first): add at the end, reorder, remove, two quick adds, stale reorder ignored; screen actions and empty state. Mutation check: a reorder without the guard fails `aReorderOfFoldersThatChangedMeanwhileIsIgnored`. (Dropping the "already universal" filter on add changes nothing visible, because the store gives a duplicate its later position, so no test can see it; kept for clean positions.) `AppNavigationTest.aFolderStarredInSettingsBecomesUniversal` replaced by `aUniversalFolderRemovedInSettingsIsStored` (through the real pages to the store, then the link names the remaining folder); the star it used no longer exists.
- **Screenshot**: `universal_folders_light` re-recorded; looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 21s`); 313 tests, 0 failing (the rewritten universal-folders test has 5 tests instead of 6); Android Lint 0 issues; release `classes.dex` 3,328,200 bytes (−2,168).

### Review (independent agents) and fixes

- **UI consistency check** (`ui-consistency:verifying`): a separate agent checked the three pages against the checklist, after a calibration run on a temporary copy with one planted difference (a different colour role on the picker's bottom panel), which it found. The plant tested colour roles only; nothing planted tested spacing, words or semantics.
- **Adversarial bug review** (subagent, read-only): no severe bug; the drag maths checked.
- **Fixed, logic** (each with a test that failed first, or a mutation check):
  1. Picker open across process death: the open flag was saved with the screen while the view model (and the browser's roots) was not, so a restored app could show a blank picker over the sources step. The flag now lives in `FolderBrowserState.open` (the view model): kept on rotation, closed after process death. Test: `thePickerIsOpenFromStartUntilClosed` (failed to compile first).
  2. Picking a folder that is already offered did nothing; it now ticks it (`pickingAFolderThatIsAlreadyOfferedTicksIt`, failed first).
  3. Save could flash the old universal list for a frame and drop a tick: adding the new folders to the library and storing the order were separate writes. Now one transaction (`FolderStore.setUniversalPaths`, test failed to compile first), and saves run one after another. `FolderStore.setUniversal(ids)` was then used only by tests (and pushed the class over detekt's function limit): removed, tests use `setUniversalPaths`.
  4. Back while the session is being saved flashed the sources step; it is ignored now (also while scanning). `backWhileTheSessionIsBeingCreatedIsIgnored`; mutation check: without the guard it fails.
- **Verified** (logic fixes): `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 23s`); 317 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,328,312 bytes (+112).
- **Fixed, UI and TalkBack** (from the page check and the review): the drag handle was an `IconButton` with an empty tap, so TalkBack offered a button that did nothing; it is now a 48 dp drag target read as "Drag to reorder …" with move up/down actions. Each folder-step row was a clickable row plus a checkbox (two toggles for TalkBack); the row is now one checkbox toggle (the box keeps its 48 dp size: a first try without it squeezed the rows, seen in the screenshot). The section header's tap is labelled show/hide (the chevron is decoration). The count separator ("Selected · 3") is a string, not built in code. The intro text lines up with the headings (32 dp, as on the settings page). Duplicate strings merged (one "Add folders"; the drag and move strings belong to the handle, which takes the folder's name). Test: `forTalkBackEachRowIsOneToggleAndTheHandleOffersNoTap`; mutation check: a clickable handle fails it.
- **Left from the page check, with reasons**: header spacing (12/4 dp around a 48 dp chevron, about the height of `SettingsHeading`'s 28/10); no colour mark on folder-step rows (picked folders get their colour when the session starts); Start shows no spinner while saving (unchanged from before); "Back" exists twice in the strings (from earlier sessions).
- **Left, with reasons**: no auto-scroll while dragging a row (the lists are short; device check); a second drag on the settings page before the first is stored can be undone by the arriving data (needs two drags within a database write); a Skip before the stored universal folders are read gives no folders (they are read from the moment the picker opens, long before the folder step).

### Verified (end of session)

`scripts/verify.sh` green after the review fixes: `BUILD SUCCESSFUL in 2m 23s`; 318 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,327,292 bytes (+31,340 over the baseline); start-up profile present.

### Session summary

| | |
|---|---|
| Commits | folder picker; folder step rebuilt; universal folders page; spec and handoff; review fixes (logic); review fixes (UI and TalkBack) |
| Tests | 287 → 318; each new behaviour test seen failing first (failing to compile, or a mutation check) |
| Release `classes.dex` | 3,295,952 → 3,327,292 bytes |
| Screenshots | new: folder picker, folder step on a small screen with large text; re-recorded: folder step, universal folders; all looked at; three layout problems found only in them and fixed |
| Changed tests | the folder-step tests (the "w/o universal" buttons and the library list were replaced), the universal-folders tests (arrows, stars and "Other folders" removed) and their navigation test; the add-folder dialog test (dialog removed); `SessionFoldersTest` (its function moved into `FolderStepState`, tested there) |

### Not verified (no device here)

How dragging a row feels with a thumb (and that the list does not scroll instead), the picker's speed on large folders and SD cards, TalkBack on the new pages, a real process death with the picker open, and the Save button's timing on a slow phone. Device checklist: `handoff.md` §11 item 5.

### Next

1. Install the benchmark APK from this branch's CI run and try the folder step and both pickers (`handoff.md` §11).
2. Then, as planned: the quick-settings sheet on the swipe screen, then the deduplicator.

---

## 2026-11-22 — Settings: appearance, swiper settings, universal folders

Owner's ask: build the settings (milestone 5): a main settings page for the whole app with an entry to a swiper settings page that covers everything the swipe screen can configure; clear category headings; Material You themes including OLED black; an adversarial review by a subagent after each step; an analysis of whether the overall UI is modern and has its own identity.

Owner's decisions (asked this session): preset colour palettes, **pre-generated** as plain Kotlin constants (no colour library at run time); identity findings outside settings are **reported, then asked**, not changed.

Baseline (commit `93d6975`, clean tree, `scripts/verify.sh`): `BUILD SUCCESSFUL in 7m 28s`, 222 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 2,985,680 bytes. Maven Central answered one 429 out of 8; the container-local mirror was applied (nothing in the repository).

What is configurable, from the code (the plan for the pages): app theme (`PhotoTheme` parameters, hard-coded in `MainActivity`); the 16 `SwiperConfig` options; the default order of a new session (`NewSessionState.sort`); universal folders (`FolderStore.setUniversal`, built 2026-11-21 but unreachable). Not exposed, with reason: undo depth (50, memory only, no user benefit) and the save delay (1.5 s; longer risks losing decisions). Not shown: features that do not exist yet (deduplicator, recycle bin, excluded folders, languages).

### Step 1 — Preset palettes and pure black (OLED)

- **Built**: `ThemePalette` (green = the existing palette, blue, purple, rose, amber) and `PhotoTheme(palette, pureBlack)`. The four new palettes are full Material 3 light and dark schemes generated from seed colours by `scripts/generate-palettes.mjs` with Google's Material colour utilities (Apache-2.0; Tonal Spot, the scheme Android 12+ builds from the wallpaper) and committed as constants (`PresetColors.kt`), so the app carries no colour library. Pure black: background, surface and the lowest container black; the raised containers darkened by half, so cards, the tray and sheets still stand out in the same steps and keep the palette's tint; accents unchanged; only in the dark theme, also over wallpaper colours. The rule is a pure function, `photoColorScheme`.
- **Tests**: `PhotoColorSchemeTest` (7; first host tests of `:core:designsystem`), failed to compile first. Mutation check: no darkening of raised surfaces, and pure black applied to the light theme, each fail their test.
- **Adversarial review** (subagent): nothing serious. Taken: a test line over 120 columns (detekt failed the first gate run); the green palette lacked `surfaceDim` / `surfaceBright` (Compose's baseline values would have leaked in; now from green's own neutral tones); the container-step assertion allowed equal steps (now strictly rising); a dead mapping in the generator. Left: one `ColorScheme.copy` per theme recomposition with pure black (not per frame). Open until the settings screenshots: whether half-darkened raised surfaces stand out enough on black.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 33s`); 229 tests; Android Lint 0 issues; release `classes.dex` 2,990,592 bytes (+4,912: the palette constants). Re-running the generator reproduces `PresetColors.kt` byte for byte.
- **Not used by the app yet**: the settings that choose them come in the next steps.


### Step 2 — App settings are stored; the theme follows them

- **Storage**: DataStore Preferences 1.3.0 (`androidx.datastore`, Apache-2.0, multiplatform; the store `project.md` §5.3 planned, in `:core:data`: `SettingsFile.kt`). One file (`settings.preferences_pb`) per process, opened lazily in `PhotoApp` and shared by every settings store (the swiper's comes next); a damaged file is replaced by an empty one, so the app starts with the defaults instead of failing; a file that cannot be read gives the defaults at once and is retried (1, 2, 4 … s, at most a minute apart: suspended timers, no work). It needs coroutines ≥ 1.9.0 (the project has 1.10.2, nothing upgraded) and brings okio 3.17. Rejected: `SharedPreferences` (no size cost, but a synchronous file read on the main thread at first use, and Android-only).
- **New module** `:feature:settings`: `AppSettings` (theme mode, wallpaper colours, palette, pure black) and `AppSettingsStore`. Its first user is the theme; the screen comes in a later step.
- **Theme at start-up**: `MainActivity` composes at once and holds drawing until the settings are read (`FirstFrame.kt`, a pre-draw listener that removes itself), so the first frame is in the user's theme with no flash of the default one; the read (a few ms) runs in parallel with the first composition. `PhotoApp.appSettingsState` keeps the latest settings for the process, so a re-created activity (rotation) has them at once. Start-up still does not open the database (`AppNavigationTest` unchanged and passing).
- **Tests**: `AppSettingsTest` (4), `AppSettingsStoreTest` (2), `ThemeSettingsTest` (3: the real activity's background pixel and status-bar icons), `FirstFrameTest` (3), `SettingsFileTest` (2, virtual time); each failed to compile first. Mutation checks: no corruption handler fails the damaged-file test; an activity ignoring the stored palette and pure black fails both theme tests; a hold that never removes itself fails its test.
- **Flaky test found and fixed before commit**: `aChangeIsKeptAfterReopening` failed once in the gate ("multiple DataStores active for the same file"): `scope.cancel()` returns before DataStore frees the file. The test now waits for the scope to finish (`cancelAndJoin`); 6 reruns, 0 failures. The app opens the file once per process, so this affects only tests.
- **Adversarial review** (subagent), taken: (1) status and navigation bar icons followed the *system's* dark mode, so a dark app theme on a light phone had dark icons on black: they now follow the app's theme (`SystemBarStyle.auto { darkTheme }`), with a test; (2) the first-frame hold had no limit, and a non-IO read error would have crashed the app scope: the hold ends after 500 ms, and any read error gives the defaults; (3) after one read error the settings stayed at the defaults for the rest of the process: now retried; (5) `ThemeSettingsTest` did not wait for the settings to arrive from the IO thread (and, before the activity exists, Robolectric's main queue only runs when pumped): it now waits for the state while running the queue; (8) an unused test dependency removed. Mutation checks: no system-bar effect, and no timeout, each fail their test. Left: (4) the cold-start splash and window background follow the system's dark mode, not the app's (see Not verified / known issue); (6) the hold's wiring in `MainActivity` is not tested frame by frame (device check); (7, 9, 10) minor.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 23s`); 243 tests; Android Lint 0 issues; release `classes.dex` 3,121,940 bytes (**+131,348**, +4.4 %: DataStore, okio and DataStore's protobuf reader).
- **Not verified**: the absence of a theme flash on a real cold start (the hold is unit-tested, not watched on a device). **Known issue** (fixed in the follow-up below for Android 12+): with "Dark" chosen on a phone in light mode (or the reverse), Android's splash screen and the window behind the first frame used the phone's mode.


### Step 3 — Swiper options are stored and reach the screens

- **Built**: `SwiperSettingsStore` (`feature/organizer/.../SwiperSettings.kt`) keeps every `SwiperConfig` option in the shared settings file (keys `swiper_*`, next to the theme's `theme_*`); `reset` removes only the swiper keys. New option `defaultSort` (the order a new session starts with; was fixed at "newest first"). `SwiperLimits` gives each number its range, used when reading (a damaged or hand-edited value is clamped, NaN or an unknown name becomes the default) and later by the sliders; `preloadCount` is limited to 1–3, so the setting cannot break `project.md` §5.6 rule 5 ("preload only the next 2–3 cards").
- **Wiring**: `PhotoApp.swiperConfigState` (read from the first opening of the organizer); navigation shows the picker and the swipe screen with the stored options once read (`WithSwiperConfig`), so options read once when a screen opens (preloading, the tray's starting style, universal folders' place, the starting order) never start from the defaults.
- **Tests**: `SwiperSettingsTest` (6; one guard fails when a field added to `SwiperConfig` is not covered by the round-trip test), `NewSessionViewModelTest.theOrderStartsAtTheDefaultFromTheSettings`, `AppNavigationTest.storedSwiperOptionsReachTheSwipeScreen` (strip and tray off → neither shown); each failed to compile first. Mutation check: navigation passing the defaults instead of the stored options fails the navigation test.
- **Adversarial review** (subagent), taken: (2) every write stored all options, freezing today's defaults into the file, so a default changed in a later version would never reach anyone who had touched a setting: both stores now keep only values that differ from the default (`putOrRemove` in `SettingsFile.kt`; setting an option back to its default removes it); (4) a stored value of the wrong type (hand-edited file) would have thrown in the app's scope and crashed: reading gives the defaults instead (both stores); (1) the carry-hover haptic tick read `haptics` from the first composition (effect started once): now through `rememberUpdatedState`; (3) the hidden `remember { … }` that starts reading the swiper options is now an explicit effect. Tests: `…onlyOptionsThatDifferFromTheirDefaultAreStored`, `…aStoredValueOfTheWrongTypeGivesTheDefaults…` for both stores (4, failed first). Left: (5) route-level tests of the options read once at screen start (covered at view-model level).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 26s`); 255 tests; Android Lint 0 issues; release `classes.dex` 3,131,008 bytes (+9,068).


### Step 4 — The main settings screen

- **Built** (`:feature:settings`, replaces the placeholder): **Appearance** — theme as three segmented buttons (System / Light / Dark); **colours** as one row of swatches: *Wallpaper* first (Android 12+ only, as in Android's own "Wallpaper & style"), then the five palettes, each drawn in its own colours for the current light or dark theme; choosing a palette turns wallpaper colours off, so there is no greyed-out control; **pure black**, disabled with "Applies only to the dark theme" when Light is chosen. **Tools** — Swipe & Organize (opens a placeholder until the next step). **About** — version (from the package), licence, privacy ("No internet access. Your photos never leave this device.").
- **Design**: grouped rows on a raised surface (24 dp outer, 4 dp inner corners, 2 dp gaps), category headings in the primary colour and a title style (sentence case; announced as headings), an icon badge per row like the home cards' badges. The one distinctive element is the swatch: the home cards' mirrored large/small corner shape, so each colour choice looks like a small preview of the app. The rows are shared components in `:core:designsystem` (`SettingsList.kt`), since the swiper page in `:feature:organizer` uses them too and features cannot depend on each other.
- **Found in the screenshots and fixed before commit**: (1) pure black with raised surfaces darkened by half: the groups were barely visible on black (the open point from step 1's review) — now darkened by 30 %; (2) the swatches' dots used the palette's tertiary colour, so the blue swatch showed a purple dot — now its primary colour; (3) on a 320 dp screen with 1.5× text the segmented labels were cut ("Sys", "Ligh") and the swatches shrank to ~20 dp, because controls sat in the list item's text column — controls under a title now use the row's full width, labels shrink only as far as needed to fit, swatches stay 52 dp and the row scrolls sideways.
- **Tests**: `SettingsScreenTest` (6, failed to compile first), `AppNavigationTest.aThemeChosenInSettingsIsStoredAndTheSwiperSettingsOpenFromThere`. **Changed tests**: `eachEntryPointOpensItsOwnScreen` and `currentScreenSurvivesActivityRecreation` expected the Settings placeholder, the behaviour this step replaces; both now assert the real settings screen.
- **Screenshots**: new `settings_light`, `settings_dark` (rose), `settings_pure_black` (blue), `settings_small_large_font`; looked at, recorded three times while fixing the problems above.
- **Adversarial review** (subagent), taken: swatches' touch area was 42 dp (the selection ring's padding came before the click) — now the whole 52 dp; the slider's thumb jumped back for a few frames after release (the stored value arrives asynchronously) — it keeps the finger's value until then; the slider and the segmented row had no name for TalkBack — they read their title (and the slider its value); the screen's first frame was empty (its view model started from nothing) — it starts from the app's loaded settings; a selected swatch could be scrolled out of view on narrow screens — the row opens scrolled to it; a change made just before Back could be cancelled — writes are not cancellable; the choice dialog is a plain scrolling radio group; links are announced as buttons. Left: the slider row recomposes while a finger drags it (one row, only while dragging); the wallpaper preview scheme is rebuilt per recomposition of the swatch row (not per frame); labels in a segmented row shrink independently on very narrow screens.
- **Structure**: the rows are split into `SettingsList.kt` (heading, group, row) and `SettingsControls.kt` (row kinds) for detekt's function limit; `SettingsViewModel` and `SettingsActions` have their own files.
- **Checked**: settings, navigation and theme tests green; detekt clean. Per the owner's instruction (2026-11-22) the full `scripts/verify.sh` gate runs once after the last feature instead of before each commit.


### Step 5 — Settings → Swipe & Organize

- **Built** (`feature/organizer/.../settings/`, the organizer owns its options; opened from the main settings' Tools entry): every stored option, in six headed groups — **Gestures** (left-handed swiping, swipe distance, flick speed, vibration), **Photo card** (details), **Folder tray** (show, position above/below, starting layout row/grid, grid rows 1–3, page-turn delay, carry distance), **Preview strip** (show, thumbnail size, position numbers), **New sessions** (starting order, universal folders first/last), **Performance** (photos loaded ahead, 1–3) — and **Reset to defaults** (asks first; sessions and folders untouched). Options of a hidden tray or strip stay visible but disabled. Sliders move in steps (5 %, 300 dp/s, 100 ms, 4 dp) on which every default sits, show their value, and write once when the finger lifts. Uses the shared rows from step 4.
- **Tests**: `SwiperSettingsScreenTest` (6, failed to compile first); `AppNavigationTest.settingsChosenOnBothSettingsPagesAreStored` now also turns off vibration on this page and sees it stored. Mutation check: a slider that never commits its value fails the slider test.
- **Found in the screenshots and fixed**: the page is longer than the first capture (Reset was cut off; captured taller); a disabled slider's value stayed in the bright primary colour — now dimmed with its row.
- **Structure**: the page's tags are their own object (`SwiperSettingsTestTags`) and its value helpers their own file, for detekt's function limits.
- **Screenshots**: new `swiper_settings_light` (whole page), `swiper_settings_dark_hidden` (tray and strip off); looked at.
- **Checked**: organizer, settings and navigation tests green; detekt clean (full gate after the last feature, owner's instruction).


### Step 6 — Universal folders page

- **Why**: universal folders (copied into every new session) existed in the data since 2026-11-21, but nothing in the app could set them, so the picker's "w/o universal" buttons changed nothing.
- **Built**: Settings → Swipe & Organize → **Universal folders** (a link in New sessions that names them, or says "None"): the universal folders in their order with move up / down (disabled at the ends) and a filled star to remove; below, every other known folder with an outlined star to add it at the end; an explanation at the top ("Changes here do not affect sessions already started"); an empty state that says where folders come from. Paths are shortened in the middle so their end stays readable (seen in the screenshot). The placement option next to the link is renamed "Place in new sessions" so the two rows do not share a title.
- **Data**: `FolderStore.universal` (a live, ordered list; a new read query, no schema change). Each change reads the current order from the store and writes it in one step, so a quick second tap never works on a stale copy.
- **Tests**: `UniversalFoldersTest` (3: order rules on the real store, the screen's actions, empty state), `FolderStoreTest.theUniversalFoldersCanBeWatchedInTheirOrder`, `SwiperSettingsScreenTest.theUniversalFoldersAreNamedAndOpenTheirOwnPage`, `AppNavigationTest.aFolderStarredInSettingsBecomesUniversal` (through the real pages to the store, then named on the link); each failed to compile first. Mutation check: adding at the start instead of the end fails the order test.
- **Screenshots**: new `universal_folders_light`; the two Swipe & Organize goldens re-recorded with the link; looked at.
- **Checked**: affected tests green; detekt clean. **Mistake**: the step-6 commit was made by a command that ran the tests and then committed without stopping on failure, while `aFolderStarredInSettingsBecomesUniversal` failed (it waited for a write started from the main thread without running Robolectric's main queue, the pitfall in `CLAUDE.md`). Fixed in the next commit (the wait runs the queue; 3 reruns green); no app code changed.


### Final review and gate (after the last feature, as the owner asked)

- **First full gate** after step 6: tests 281, 0 failing, but **Android Lint failed** with 2 errors (`StateFlow.value` read during composition in `AppNavigation`, the loaded copies passed to the two settings view models). They entered with steps 4 and 5, whose commits were checked with targeted tests and detekt only. Fixed: the copies are collected as state.
- **Adversarial review of the last feature** (subagent), taken: (1) two quick taps could interleave — a change read the order outside the write's transaction; reading, changing and writing are now one transaction (`FolderStore.updateUniversal`). Writing the test exposed a second variant the review had not named: both changes were kept but **in the wrong order** (two writes race for the database's single writer connection, which is not first-come-first-served); the view model now applies changes one after another behind a fair lock. The test (`twoQuickChangesAreBothKept`) fails without the lock in about half the runs (a race: it is a guard, not a deterministic reproduction) and passed in every run with it. (2) The Swipe & Organize link said "None" while the folders were being read — it now shows nothing until they arrive. (3) A removed folder showed for a frame among the others with a universal star (the two lists come from two queries) — the others are never marked universal; test failed first. (4) Rows are keyed by folder, so a moved folder keeps its row and TalkBack focus. (5) Test added: a single universal folder cannot be moved. Left: the stars are buttons, not toggles, for TalkBack (their descriptions say what they do); reordering by arrows is not animated.
- **Overall review** (subagent, whole branch): no blocking bugs; every `SwiperConfig` option and every theme option is configurable (completeness table in the review). Taken: the version name uses the current package API on Android 13+; reset reuses the "a default is never stored" rule instead of a second key list that had to be kept in step; "Grid rows" says it applies when the tray shows the grid. Left, with reasons: a restored swipe or picker screen after process death can show a blank frame or two while the options are read (the screen's own loading state follows); the Swipe & Organize page opens the folder database to name the universal folders (only when that page is opened, never at start-up); the two stores repeat about fifteen lines of flow/update code (not worth a shared abstraction for two); a slider dragged back to its old step keeps the finger's value until the next change (cosmetic).
- **Not exposed, on purpose** (from the completeness review): undo depth and save delay (reasons in the session introduction), the strip's window of 25 thumbnails (memory bound, not a preference), the deck's animation constants (the system's animation scale applies). Not built, from `project.md` §4.9: language, recycle-bin retention, excluded folders, deduplicator options (the features do not exist), folder colours and pinned count (folder library). Candidates for the owner: keep the screen on while swiping; confirm before Apply.


### Is the overall UI modern and does it have its own identity? (analysis; nothing changed outside settings, owner's decision)

From the golden images of every screen and the code:

- **Modern: yes, mostly.** Material 3 throughout, wallpaper colours on Android 12+, edge-to-edge, predictive back, rounded containers, icon-only action row, colour roles only (no literal colours), dark theme on every screen, now pure black. What dates it: default `TopAppBar`s with small titles on every screen; the home screen's lower half is empty; no motion beyond one cross-fade; type is entirely the default scale.
- **Own identity: present but quiet.** The distinctive pieces are the home cards' mirrored large/small corners, folder colours pulled towards the theme, the round coloured keep/delete buttons, and (new) the swatches in the same mirrored shape. Elsewhere the corner language is uniform (the session cards use one radius), so the signature appears on one screen only.
- **Proposals** (each small, for the owner to choose; ordered by effect for effort):
  1. Home cards show state, as `project.md` §4.1 already specifies ("Camera · 1568 left" or "Start"; deduplicator: last result): fills the empty half with something useful.
  2. Carry the mirrored-corner shape to the session cards and the first and last settings group, so the signature is the app's, not the home screen's.
  3. A large, collapsing top bar on home, the session list and settings (Material 3 large top app bar): more presence for the screen titles, smaller once scrolled.
  4. A stronger type hierarchy with the system font (heavier, larger headline styles; Material 3 "emphasized" styles). A custom typeface would need a font file in the repository (a binary, against the F-Droid rule here) or downloadable fonts (need Play Services): not recommended.
  5. One motion moment: the tapped card or session expands into its screen (container transform) instead of the cross-fade. Larger change; graphics layer only, so within §5.6.


### Verified (end of session)

`scripts/verify.sh` green after the review fixes: `BUILD SUCCESSFUL in 2m 36s`; 285 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,294,108 bytes; start-up profile present.

### Session summary

| | |
|---|---|
| Commits | 6 steps (palettes and pure black; app settings stored, theme from them; swiper options stored; main settings; Swipe & Organize page; universal folders), a test fix, and the review fixes with this record, on `claude/busy-carson-mpjwll` |
| Tests | 222 → 285; each new behaviour test seen failing first (or failing to compile, then a mutation check) |
| Release `classes.dex` | 2,985,680 → 3,294,108 bytes (+308 KB: DataStore with okio and its protobuf reader about 131 KB; three settings pages, shared rows, five palettes) |
| Screenshots | 10 new goldens (main settings light, dark, pure black, small screen with large text; Swipe & Organize whole page light and with tray/strip hidden dark; universal folders), all looked at; several problems found only in them and fixed (pure-black contrast, swatch colours, cut-off labels, shrunken swatches, a cut-off page, an undimmed disabled value, unreadable paths) |
| Reviews | an adversarial subagent review after steps 1–4 and after the last feature, and one overall review; every finding either fixed (with a test where it is behaviour) or listed above with the reason it was left |
| Changed tests | the settings placeholder assertions in `AppNavigationTest` (the placeholder was replaced); no assertion dropped without a replacement |

### Not verified (whole session)

No device or emulator here. Unverified: the theme at a real cold start (the first-frame hold is unit-tested only), how the palettes and pure black look on a real (OLED) screen, slider and swatch feel, TalkBack on the new pages, the database read of the universal folders on a slow phone. The CI run of the last push is reported in the final message.

### Next

1. Install the benchmark APK from this branch's CI run; check the settings items in `handoff.md` §12 item 4 and the earlier device checklist (§11).
2. Owner decisions: identity proposals above; splash following the app's theme (`setApplicationNightMode`); keep-screen-on and confirm-before-Apply options.
3. Quick-settings sheet on the swipe screen, or the deduplicator (milestone 6).


### Follow-up (owner's decisions after the report)

Decisions: apply identity proposal 2; the splash screen follows the app's theme; "keep the screen on while swiping" and "confirm before Apply" stay on the to-do list for later; next comes the quick-settings sheet, then the deduplicator.

- **Signature shape everywhere** (proposal 2): `mirroredShape(large, small)` in `:core:designsystem` (`SignatureShape.kt`). Home cards keep exactly their 40/12 corners (golden images byte-identical), session cards 28/8 (were 28 all round), settings groups 24/8 (were 24 all round; the 4 dp inner corners are unchanged). `:feature:home` now uses `:core:designsystem`. Re-recorded and looked at: `organizer_sessions_light` and the seven settings goldens; every other golden unchanged.
- **Splash screen follows the app's theme**: `PhotoApp` gives each light/dark choice to the system (`UiModeManager.setApplicationNightMode`, Android 12+: System → follow the phone, Light → no, Dark → yes; `SystemNightMode.kt`). Android keeps it for the app, so the splash screen and the window shown before the first frame use it from the next start on. Android 8–11 (minSdk 26 = Android 8.0) have no per-app night mode: nothing is called there, the splash follows the phone as before and the app's screens follow the setting — no new behaviour and no crash path on old versions. Side effect on Android 12+: changing Light/Dark/System in Settings is a configuration change, so the screen restarts once (the back stack and scroll are kept).
- **Tests**: `ThemeSettingsTest.theThemeIsGivenToTheSystemSoTheSplashScreenMatches` (failed first), `…beforeAndroid12TheThemeStillAppliesInsideTheApp` (Android 11, guard).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 23s`); 287 tests, 0 failing; Android Lint 0 issues; release `classes.dex` 3,295,952 bytes (+1,844).
- **Not verified** (needs a device): the splash colour on a cold start; that the per-app night mode survives a restart; whether the first start after this update restarts the screen once (the stored choice is handed over then); the restart when changing the theme.

---

## 2026-11-21 — Swipe screen UI/UX: hint positions, strip, revisiting decisions, per-session folders

Owner's asks: (2) drag hint icons on the side of the card the drag uncovers; (3) tap a decided photo in the strip to change it, with its faded heart/trash continuing the hint animation; re-decided photos and sorting; strip a little larger, more spaced, small position numbers, configurable; (4) start flow: choose sources (Next), then the session's target folders (Skip / Skip w/o universal, Start / Start w/o universal); folders belong to a session, universal folders (set in settings later) are copied in at start and carry a star; (5) long-press a folder to remove it (close button) or drag it to reorder; (6) the strip could not be scrolled on the last photo.

Owner's decisions (asked this session): a revisited photo is re-decided by right/left/folder, up makes it undecided again, and the deck then returns to the photo the user was on; down stays "undo last action". A photo that becomes undecided again goes to its place in the current order. Removing a folder from a session returns its pending moves to undecided (with a confirmation). Universal folders are copied into a session when it starts, not linked; "w/o universal" adds none.

Baseline (commit `480482b`, clean tree, `scripts/verify.sh`): `BUILD SUCCESSFUL in 7m 27s`, 151 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 2,940,860 bytes. Maven Central answered 429; the container-local mirror was applied (nothing in the repository).

### Step 1 — The strip could not be scrolled on the last photo

- **Cause**: the strip showed a window of 4 items before and 12 after the current one, cut off at the session's ends. At the start that is 13 thumbnails, more than fit on screen, so the row scrolls; on the last photo it is 5, which all fit, so there is nothing to scroll ("sometimes": after the deck wrapped round to earlier skipped photos the window was full again).
- **Fix**: a window of a fixed 25 items (up to 12 before); near either end it shifts inwards instead of shrinking (`SwipeViewModel.strip`). Cost is still the window size, not the session size.
- **Test**: `SwipeViewModelTest.stripKeepsItsSizeOnTheLastPhoto` (40 photos; on the last one the window has the same size as on the first and ends at the last photo). Failed before the fix (5 vs 13 items).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 51s`); 152 tests; Android Lint 0 issues; release `classes.dex` 2,940,876 bytes (+16).

### Step 2 — Drag hints on the side the drag uncovers

- **Ask**: dragged right, the card's left side stays on screen, so the heart should appear there; likewise left → right edge, down → top, and by the same pattern up → bottom.
- **Built**: each hint is aligned by its *direction* (`Direction.hintAlignment` in `SwipeDeck.kt`), 24 dp in from the card's edge; the fade-and-grow animation is unchanged. With `swapDirections` the icons follow the direction, so the heart moves to the right edge for a left swipe. The bottom (skip) hint is lifted above the name and size text when it is shown.
- **Test**: `SwipeTest.hintIconsSitOnTheSideTheDragUncovers` (phone-sized screen; failed with the centred hints). It also caught a first version that padded the whole hint box for the details text and so pushed the side hints off-centre.
- **Screenshots** `organizer_hint_keep_light` (held 25 % to the right: heart at the left edge) and `organizer_hint_skip_light` (held 20 % up: skip icon at the bottom, above the text), looked at; all existing goldens unchanged.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 39s`); 155 tests; Android Lint 0 issues; release `classes.dex` 2,941,580 bytes (+704).

### Step 3 — Preview strip: larger, more space, numbers, settings

- **Ask** (with the answer to the re-decide question): thumbnails very slightly larger and more spaced, a small number in the top-right corner (1, 2, ...), configurable in settings.
- **Built**: thumbnails 44 → 52 dp, gap 6 → 10 dp, corners 10 → 12 dp; each shows its place in the session (index + 1) in a 9 sp pill inset 3 dp in the top-right corner (a first version flush in the corner was clipped by the rounded corner; seen in the screenshot and changed). New `SwiperConfig.stripThumbnailDp` (52) and `stripNumbers` (on).
- **Tests**: `SwipeTest.stripNumbersEachThumbnailByItsPlaceInTheSession`, `stripNumbersAndThumbnailSizeFollowTheSettings` (failed to compile first: no tag, no options).
- **Screenshots**: the five goldens with the strip re-recorded and looked at (old and new compared side by side).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 12s`); 157 tests; Android Lint 0 issues; release `classes.dex` 2,943,100 bytes (+1,520).

### Step 4 — A photo set back to undecided goes to its place in the current order

- **Problem** (owner's question 3.2): a re-sort moves only undecided photos; decided ones keep their positions. A photo decided before a re-sort and later set back to undecided (review screen, and soon the strip) came back at its old position, out of the current order.
- **Decision** (owner): move it into its sorted place. Undo is left as it is: a re-sort clears the undo log, so anything undone was decided in the current order and is already in the right place. A random order has no place for an item, so it stays put.
- **Built**: `SessionEngine` knows the session's `order` (constructor, from `LiveSession`; updated by `resort`); `setDecision(…, UNDECIDED)` calls `placeInOrder`, which moves the item in front of the first other undecided item that sorts after it (decided items keep their order, shifting by one place at most) and marks the order for saving. The current photo stays current. `SortOrder.comparator()` is now shared with `sortedFor`.
- **Tests** (`SessionEngineTest`): `anItemSetBackToUndecidedGoesToItsPlaceInTheCurrentOrder`, `…LandsBetweenUndecidedItems` (both failed before), `inARandomOrderAnItemSetBackToUndecidedStaysWhereItIs`, `undoRestoresAnItemWhereItWas` (guards of existing behaviour; the random one fails when the random exception is removed).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 10s`); 161 tests; Android Lint 0 issues; release `classes.dex` 2,943,604 bytes (+504).

### Step 5 — Reopening a decided photo (session rules)

- **Decision** (owner): a decided photo tapped in the strip is shown on the card; right/left/folder change its decision, up makes it undecided again, and afterwards the deck goes back to the photo the user was on. Down stays "undo the last action".
- **Built** in `SessionEngine` (pure Kotlin): `jumpTo` accepts decided items and remembers the item to return to (`isRevisiting` while one is shown; reopening another decided photo keeps the original place to return to; in a finished session "return" means the first undecided photo, if any). `decide` re-decides it, `skip` makes it undecided and puts it in its place in the order (step 4's rule); both are undoable, and undo reopens it again. `upcoming` starts with the photo to return to, so the card underneath is the right one. While a photo is reopened the saved cursor is the photo to return to, so a restart resumes where the user was.
- **Changed test**: `jumpingGoesOnlyToUndecidedItemsAndKeepsUndoWorking` asserted that decided items cannot be jumped to: exactly the behaviour the owner changed. That one assertion was removed (renamed `jumpingToAnUndecidedItemKeepsUndoWorking`; the rest kept) and replaced by the tests below.
- **Tests** (`SessionEngineTest`, failed to compile first): re-decide and return; skip = undecided in its place, then return; undo of a re-decision and of such a skip; reopening a second photo keeps the return place; saved cursor while reopened; reopening in a finished session.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 59s`); 168 tests; Android Lint 0 issues; release `classes.dex` 2,944,360 bytes (+756). Not reachable from the screen until step 6.

### Step 6 — Tap a decided photo in the strip; its faded hint continues

- **Built**: every strip thumbnail except the current one can be tapped (`PreviewStrip`); a decided one is reopened (step 5). On the card, the reopened photo's decision shows as its hint at rest: the heart or trash on its side (step 2), at 35 % strength (faded and smaller, the start of the normal fade-and-grow). Dragging that way continues the same animation from there; dragging another way fades it out as the other hint grows. A pending move has no swipe direction: its move icon sits in the middle and only fades. The rule is a pure function, `hintAlpha` / `restingHint` in the new `swipe/Hints.kt` (the hint directions moved there from `SwipeDeck.kt`).
- **Deck fix needed for this**: skipping a reopened photo that is the only undecided one brings the *same* photo back on top, now undecided. The deck's reset was keyed on the card id, so the card would have stayed off screen with the deck busy (the 2026-11-16 freeze, by a new route). The reset is now keyed on the whole item (`LaunchedEffect(current)`); skill `swipe-deck` updated.
- **`canSkip`** is true while a photo is reopened (making it undecided is always possible).
- **Changed test**: `SwipeTest.stripJumpsOnlyToUndecidedItems` asserted that decided thumbnails ignore taps: the behaviour the owner changed. Now `stripOpensAnyPhotoButTheCurrentOne` (taps on the decided and the undecided one count, the current one does not).
- **Tests**: `HintTest` (4, failed to compile first); `SwipeTest.aReopenedPhotoSkippedBackToUndecidedComesBackOnScreen` (fails with the reset keyed on the id), `aReopenedMovedPhotoShowsTheMoveHint`, `anUndecidedPhotoHasNoMoveHint`; `SwipeViewModelTest.aDecidedPhotoTappedInTheStripIsReopenedAndTheDeckReturnsAfterwards`, `aPhotoReopenedInAFinishedSessionCanBeMadeUndecided` (fails with the old `canSkip`).
- **Screenshot** `organizer_reopened_keep_light` (a kept photo reopened, at rest: faded heart at the left edge), looked at; other goldens unchanged.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 16s`); 178 tests; Android Lint 0 issues; release `classes.dex` 2,945,084 bytes (+724).
- **Not verified**: how the resting strength (35 %) looks on a real photo; one constant, `RESTING_HINT`.

### Step 7 — Folders belong to a session (database version 3)

- **Decision** (owner): folders depend on the session; universal folders (set in Settings later) are *copied* into a session when it starts; starting "without universal" adds none.
- **Built**: database version 3 (automatic migration 2→3 with a post-step, `FoldersPerSession`): table `session_folder` (session, folder, position; deleted with its session) and `folder.universalPosition`. The `folder` table stays the library of every folder used (name, colour). Existing sessions get every folder they showed before, in the same order, so nothing changes for them. `FolderStore`: `sessionFolders`, `addToSession`, `setSessionFolders`, `universalFolders`, `setUniversal` (its first users are the tests and the next step; the settings screen will call it). `TargetFolder.universal`; pure rule `sessionFolderIds` (universal at the start or end, no duplicates) with `UniversalPlacement` in `:core:session`. The swipe screen now shows and adds to the session's own folders.
- **Tests**: `SessionFoldersTest` (3), `FolderStoreTest` (5), `DatabaseMigrationTest.version2SessionsKeepEveryFolderTheyHadInTheTray` (a version-2 file built from the committed `2.json`; the helper now builds any version), `SwipeViewModelTest.aFolderAddedInOneSessionIsNotInAnothersTray`. These could not compile before the change, so they were checked by mutation instead: without the migration's copy step and with "Add" writing to the shared library, the migration and view-model tests fail.
- **Schema** `core/data/schemas/.../3.json` generated by the build and committed.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 50s`); 188 tests; Android Lint 0 issues; release `classes.dex` 2,951,104 bytes (+6,020, mostly generated Room code).
- **Not verified**: the upgrade of a real installed database on a phone (tested on Robolectric's SQLite from the committed schema).

### Step 8 — Starting a session: sources, then folders

- **Ask**: the picker's button says "Next"; then the user ticks the folders to sort into. With none ticked the buttons are "Skip" and "Skip w/o universal"; with one or more, "Start" and "Start w/o universal". "W/o universal" leaves the universal folders out of this session.
- **Built**: `NewSessionViewModel.next` scans (so "nothing found" still shows on the first step) and opens the folder step (`PickerStep.FOLDERS`, new `picker/FolderStep.kt`): every known folder with its colour dot, or a star and "Universal: added to every new session" for universal ones, and "Add folder" (the swipe screen's add-folder dialog). `start(includeUniversal)` creates the session and sets its folders with `sessionFolderIds` (step 7) at the new setting `SwiperConfig.universalPlacement` (end by default). Back (arrow or system) returns to the sources with the selection kept. The scanned items wait in the view model, not in the screen state (they can be thousands).
- **Changed tests**: the picker tests that pressed "Start" on the first step now press "Next" (`NEXT_BUTTON`); `startScansWithTheChosenOptionsAndSavesTheSession` became `nextScansWithTheChosenOptionsAndStartSavesTheSession` with every assertion kept; `anEmptyResultCreatesNoSessionAndSaysSo` now also checks that it stays on the first step; `canStart` is `canContinue`.
- **Tests** (failed to compile first): `NewSessionViewModelTest` (chosen folders then universal at the end; without universal; skip with and without; universal at the start; a folder added in the step is known and ticked; untick; back to the sources), `OrganizerScreensTest` (Skip / Skip w/o universal, Start / Start w/o universal, star only on universal folders, row and "Add folder" taps, back). Mutation check: ignoring "w/o universal" fails two tests.
- **Screenshots**: new `organizer_picker_folders_light`; `organizer_picker_light` re-recorded (the button now reads "Next"); both looked at.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 36s`); 198 tests; Android Lint 0 issues; release `classes.dex` 2,969,076 bytes (+17,972: a new screen and its strings).

### Step 9 — Universal folders carry a star in the tray

- **Built**: `folders/FolderMark.kt` (moved out of the folder step, now shared): a chip shows a star in the folder's colour instead of the dot; a grid tile (no dot) shows a small star in its top-right corner.
- **Tests**: `FolderTrayTest.universalFoldersShowAStarInTheChips`, `…InTheGrid` (failed before: no star). A first version looped over both styles in one test, which would call `setContent` twice; split before it could pass by accident.
- **Screenshots**: "Family" is universal in the swipe screenshots' sample folders; the five goldens with the tray re-recorded and looked at (star in the chip and in the grid tile's corner).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 49s`); 200 tests; Android Lint 0 issues; release `classes.dex` 2,968,984 bytes (−92).

### Step 10 — Long-press a folder to remove it from the session

- **Ask**: a normal long press on a folder highlights it and shows a small close button. **Decision** (owner): photos set to move into a removed folder become undecided again, with a confirmation that says how many (none: no dialog).
- **Built**: a long press outlines the tile in its colour and shows a 20 dp close button on its top-right corner; the next tap on any folder only hides it (it does not move the photo). Tap and long press share one gesture handler (`tileGestures` in the new `folders/FolderTile.kt`), so a long press is never also a tap on release and a sideways move before the long press still scrolls the row or flips the grid; both are offered as accessibility actions. Closing: `SwipeViewModel.pendingMovesTo` → `RemoveFolderDialog` when needed → `removeFolder` = `SessionEngine.undecideMovesTo` (each photo to its sorted place, step 4; the current photo stays) + `FolderStore.removeFromSession` (other sessions and the library keep the folder).
- **Bug found while writing the test** (from step 7): `addToSession` placed a folder at "number of folders", which after a removal ties with an existing position. Now `MAX(position) + 1`.
- **Tests**: `SessionEngineTest.movesIntoARemovedFolderBecomeUndecidedInTheirPlace`, `removingTheFolderOfAFinishedSessionReopensIt`; `FolderStoreTest.aFolderRemovedFromOneSessionStaysInOthersAndInTheLibrary`; `SwipeViewModelTest.removingAFolderTakesItOutOfTheTrayAndItsPhotosBackToUndecided`; `FolderTrayTest` (long press shows the button and is not a tap; a tap then only hides it; grid); `OrganizerScreensTest.removingAFolderWithPendingMovesSaysHowManyAndAsks`. Mutation checks: a long press that does nothing fails the three tray tests; the old count-based position fails the store test.
- **Screenshot** `organizer_tray_remove_light` ("Family" long-pressed), looked at; every other golden unchanged (the tile's new wrapper changes no pixel).
- **Structure**: the tile code moved out of `FolderTray.kt` (detekt's function limit) and `SwipeRoute`'s dialogs into `FolderDialogs` (complexity limit).
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 2m 11s`); 209 tests; Android Lint 0 issues; release `classes.dex` 2,979,760 bytes (+10,776).
- **Not verified**: the long-press time and the button's size under a real thumb.

### Step 11 — Long-press and drag a folder to reorder

- **Ask**: long-press a folder and drag it to change the order.
- **Built**: after the long press, moving past the touch slop starts a reorder (the close button goes): the folder follows the finger, slightly enlarged and above the others (graphics layer only), and takes the place of each tile the finger enters, the others closing up. Letting go saves the order for this session (`SwipeViewModel.reorderFolders` → `FolderStore.setSessionFolders`); it stays shown until the saved order arrives, so the old one never flashes back. In the chip row, holding a dragged folder at an edge scrolls the row (the existing edge rule). Rules in `folders/Reorder.kt` (`reordered`, `ReorderState`); gesture in `FolderTile.tileGestures`, read before the graphics layer.
- **Three bugs found and fixed before commit**, each now a test: (1) the reorder ran only in an effect, so with the finger lifted in the same batch of events the last swap was lost (on a phone: a fast flick); (2) the stale bounds of a tile that had just moved would have swapped it back, so only *entering* another tile counts (a first version of that test was blind: a mutation survived it; strengthened and re-checked); (3) **seen only in the recorded screenshot**: dragging the first chip made the `LazyRow` scroll after it (it anchors on the first visible item's key) and run to the end of the row; fixed with `requestScrollToItem` while dragging.
- **Checked, not changed**: whether a recomposition restarts the tile's gesture handler mid-touch (it would cancel the drag). Compose UI 1.12.1's bytecode shows `pointerInput` restarts only for new keys or a handler of another class; the running handler keeps its old captured values, so the callbacks read the latest ones through `rememberUpdatedState`. A suspected stale-folder bug in grid cells could not be reproduced (`FolderTrayTest.aGridCellTapGoesToTheFolderItShowsNow`, with a real touch, passes before and after); the test stays as a guard.
- **Limitation**: in the grid, a folder is reordered within the page shown (flipping the page would remove the dragged tile from the screen and end the touch).
- **Tests**: `ReorderTest` (6), `FolderTrayTest` (forward, backward, grid, while dragging: order shown at once, close button gone, nothing saved until let go, screen can rest with the finger down; the first chip swaps in place). The reorder tests failed before the change.
- **Screenshot** `organizer_tray_reorder_light` ("Cats" dragged most of the way to "Trips 2025", held), looked at; other goldens unchanged.
- **Verified**: `scripts/verify.sh` green (`BUILD SUCCESSFUL in 1m 50s`); 222 tests; Android Lint 0 issues; release `classes.dex` 2,985,680 bytes (+5,920).
- **Not verified**: how the drag feels with a thumb (long-press time, lift, edge-scroll speed while reordering).

### Session summary

| | |
|---|---|
| Commits | 11 (steps 1–11) on `claude/magical-hawking-xol300`, each through `scripts/verify.sh`, plus this wrap-up |
| Tests | 151 → 222, each new behaviour test seen failing first (or failing to compile, then checked by a mutation); detekt clean; Android Lint 0 issues at every step |
| Release `classes.dex` | 2,940,860 → 2,985,680 bytes (+44.8 KB: a new picker step, per-session folders in the database, the tile gestures) |
| Screenshots | 6 new goldens (keep and skip hints, reopened photo, picker folder step, long-pressed folder, folder mid-reorder), all looked at; the strip, chip and picker goldens re-recorded for intended changes and compared |
| Changed tests | Three tests asserted behaviour the owner changed (decided strip photos not tappable, "Start" on the first picker step); each change is named in its step, no assertion was dropped without a replacement |

### Not verified (whole session)

No device or emulator here. Everything about feel is unverified: hint positions on real photos, the strip's size and numbers, the reopened photo's faded hint (35 %), long-press time and drag feel in the tray, the picker's two-button row on small screens. The database upgrade 2 → 3 is tested from the committed schema on Robolectric's SQLite, not on an installed app. Universal folders cannot be set from the app yet (settings).

### Next

1. Install the benchmark APK from this branch's CI run and go through `handoff.md` §11 items 4, 5 and 6a.
2. Settings (milestone 5): store `SwiperConfig` (now also `stripThumbnailDp`, `stripNumbers`, `universalPlacement`) and offer universal folders (`FolderStore.setUniversal`).
3. Decide with the owner whether the grid needs reordering across pages.

---

## 2026-11-16 — Swipe screen: flash after a swipe, carrying a photo to a folder, tray position

Owner's report: performance feels good, but (1) after a swipe another image flashes for a split second; (2) dragging a photo towards the folders shrinks it only once the finger leaves the photo area. Wanted: also shrink once the card is dragged 45 % of its height towards the folders; a tray that can sit at the bottom (above the buttons), with the same rules mirrored; while carrying, the photo beside the finger (its top-right corner below-left of the finger with folders on top, above-left with folders at the bottom), with a gap, smaller and at 75 % opacity; folder position configurable for the coming settings screen; no battery cost.

Baseline (commit `34358e1`, clean tree, `scripts/verify.sh :app:assembleBenchmark :app:assembleDebug`): green in 10 min 43 s (cold container), 125 tests, 0 failing, Android Lint 0 issues, release `classes.dex` 2,935,688 bytes. Maven Central answered 429 under load; the container-local mirror was applied (owner's approval in the session prompt; nothing in the repository).

### Step 1 — The flash after every swipe

- **Cause** (proven, see test): when the top card has flown off, the card underneath becomes the top card in a recomposition, and the deck is re-centred for it by `LaunchedEffect(current.id) { deck.reset() }`. On a phone an effect runs in a main-thread message *after* the frame in which it was started is drawn. That frame drew the new top card with the old card's fly-off offset, i.e. off screen, and the card under it (the photo after next, already grown to full size) in plain view. One frame per swipe: the "flash of another image".
- **Why the earlier check missed it**: `SwipeFrameTest` (2026-11-15, step 2) uses the Compose test rule, which runs effects before the next layout (v1: unconfined; v2's `advanceTimeByFrame` also runs them first; tried both). The frame in question never exists there.
- **New test** `SwipeHandOverTest`: the real activity on Robolectric's paused main looper, stepped one message at a time, checking the photos' on-screen bounds after each message. Before the fix: after message 34 the next photo was 0 px on screen and the one after it 296 px (full card); message 35 (the effect) put them back. Fails before the fix, passes after.
- **Fix**: the deck's offset now belongs to one card (`DeckState.owner`, set by the reset). Every other card, including a card that has just become the top card, draws at rest, whenever the effect runs. The drag-hint icons and the scale of the card underneath read the same per-card offset.
- **Verified**: `scripts/verify.sh` green; 126 tests; Android Lint 0 issues; release `classes.dex` 2,936,132 bytes (+444).
- **Not verified**: on a device (no emulator here). The looper test reproduces Android's message order, not a GPU frame.

### Step 2 — Skipping the only photo left froze the deck

- **Found while tracing the hand-over** (not reported): `SessionEngine.skip()` changes nothing when no other photo is undecided. The card still flew off; with no new card, the reset effect (keyed on the current card) never ran, so the photo stayed off screen and every button and gesture was ignored (the deck stayed "busy") until Undo.
- **Fix**: `SwipeState.canSkip` (false exactly when `skip()` would change nothing: no upcoming undecided item). The skip button is disabled then, like Undo with nothing to undo, and a swipe up settles back instead of flying off.
- **Tests**: `SwipeTest.skippingTheOnlyPhotoLeftLeavesItOnScreenAndTheDeckUsable` (before the fix: the photo stuck at the top edge, 9 px visible, and Keep ignored); `SwipeViewModelTest.skipIsOfferedUntilOnlyOnePhotoIsLeft` (checked to fail with `canSkip` always true).
- **Verified**: `scripts/verify.sh` green; 128 tests; Android Lint 0 issues; release `classes.dex` 2,936,676 bytes (+544). Screenshot goldens unchanged (`canSkip` defaults to true).
- Found on the way: a card's test tag sits before its graphics layer, so its bounds do not move with the card; position checks use the photo inside the card (noted in the test).

### Step 3 — Folder tray above or below the photo (setting)

- **`SwiperConfig.trayPosition`** (`TOP` default, `BOTTOM`): with `BOTTOM` the tray sits between the photo and the buttons. Read on every composition, so a value from the coming settings screen applies at once, mid-session.
- The deck is drawn over its neighbours (`zIndex`), so a card dragged onto the tray stays on top on either side. With the tray on top this also means a card swiped down passes over the buttons instead of under them.
- Tapping a folder flies the card towards the tray (down when the tray is below); the tray's handle arrow points the way it folds.
- **Tests**: `FolderTrayTest` (tray above by default; between photo and buttons; drop onto a tile below = move, not undo; release on the tray below but not on a tile = nothing; tapped folder pulls the photo down). Mutation check: with the tray always on top and the fly direction fixed upward, the placement and direction tests fail. The two drop tests are position-agnostic by design.
- **Verified**: `scripts/verify.sh` green; 134 tests; Android Lint 0 issues; release `classes.dex` 2,939,404 bytes (+2,728). `SwipeScreen` reached detekt's complexity limit; the tray-and-deck layout moved into `TrayAndDeck`.
- **Screenshot** `organizer_tray_chips_bottom_light` added and looked at; all existing goldens re-recorded pixel-identical.

### Step 4a — Holding a photo no longer keeps the screen redrawing

- **Found while testing step 4** (a held card made `waitForIdle` run until the heap ran out): the chip row's edge-scroll effect looped `withFrameMillis {}` for as long as **any** photo was held, wherever the finger was. On a phone that asks for a new frame 60–120 times a second for the whole drag, even with the finger still in the middle of the screen: work for the CPU, GPU and display pipeline that does nothing.
- **Fix**: the edge direction is a `snapshotFlow`; frames are requested only while the finger is in an edge zone of the tray and the row can still move that way (it stops at the end of the row). The grid's page flip reuses the same edge rule (it already used no frame loop).
- **Tests**: `FolderTrayTest.holdingAPhotoStillLetsTheScreenRest` (before: `OutOfMemoryError` after 65 s of test-clock frames; after: passes) and `holdingAPhotoAtTheRowsRightEndScrollsItToTheLastFolder` (edge scrolling had no test; checked to fail with the scroll step removed).
- **Verified**: `scripts/verify.sh` green; 136 tests; Android Lint 0 issues; release `classes.dex` 2,939,320 bytes (−84).

### Step 4 — Carrying a photo to a folder

What the owner asked for, and where it is:

| Ask | Built |
|---|---|
| Small preview also once the card is dragged 45 % towards the folders, while held | `isCarried`: drag ≥ `SwiperConfig.carryThreshold` (0.45) of the card's height towards the tray, **or** finger past the card area on the tray's side, **or** finger over the tray. Measured on how far the *card* moved (it trails the finger by the touch slop). Only with a folder tile on screen (not with the tray collapsed or no folders). |
| Mirrored with the folders at the bottom | Same rules with "towards the tray" = down (`trayPosition = BOTTOM`). |
| Preview's top-right corner at the finger's bottom-left (folders on top); top-left of the finger (folders at the bottom), with a gap | `carriedTopLeft`: top-right corner one 24 dp gap left of and below the finger; with the tray at the bottom the bottom-right corner one gap left of and above it, so the preview always sits on the side away from the folders. Near the left screen edge it is kept on screen (still below/above the finger, so the folder under it stays visible). "Top left of finger (folder down mode)" was read as "the preview sits to the top-left of the finger": a preview hanging *down* from the finger would cover the folders below it. |
| Even smaller, 75 % opacity | 0.3 of the card (was 0.5), alpha 0.75, no rotation. |
| Easy to drag, folders easy to see | Preview never under the finger; hint icons hidden while carried; 150 ms blend in and out instead of a jump; a drop fades the preview into the folder instead of the old full-size card flying off. |
| Configurable for the settings screen | `trayPosition` and `carryThreshold` in `SwiperConfig` (`SUMMARY.md` §9.16); read on every composition, so a changed setting applies at once. |

- **Release rules unchanged** (`project.md` §4.3): on a tile = move; on the tray elsewhere = nothing; anywhere else the normal swipe rule, so released past the threshold it skips (tray on top) or undoes (tray at the bottom; down = undo).
- **Bug fixed on the way**: the finger position used for "which folder is under it" was the drag start plus the card's movement, which leaves out the touch slop (8 dp on a phone): near a tile's edge the wrong folder, or none, could be chosen. It is now the pointer's own position (`origin + change.position`). Found because the new corner test was off by exactly the slop (4 px in the test).
- **Battery**: graphics-layer work only, during a drag the user is doing; the preview's state is two `Animatable`s that animate only when carrying starts, stops or drops. No recomposition per frame. The 75 % alpha costs an off-screen layer only while carrying. All carry values follow the card's owner like the offset (step 1), so they cannot leak into the next card's first frame.
- **Tests**: `CarryTest` (8 pure-rule tests: line at 45 % each way, only towards the tray, finger past the card, over the tray, corner placement both ways, left-edge clamp; seen failing to compile first); `FolderTrayTest` (preview size and corner measured to 1.5 px with the tray on top and at the bottom; a shorter drag keeps the whole photo; collapsed tray = no carrying; released elsewhere = skip). Mutation checks: carrying without a tile on screen, and a carry line at 0.3, each fail their test.
- **Screenshots** `organizer_carry_top_light`, `organizer_carry_bottom_light` (held over "Family"): looked at; preview size, opacity, side and gap as intended; the chip under the finger uncovered and highlighted.
- **Verified**: `scripts/verify.sh` green; 151 tests; Android Lint 0 issues; release `classes.dex` 2,940,860 bytes (+1,540).
- **Not verified**: how it feels on a phone (thumb size, the gap, the blend time, whether 45 % is the right line). Each is one constant or setting.

### Step 5 — Findings recorded, skills, CI review

- **`docs/performance.md`** §1.1: findings G–J with evidence (one wrong frame per swipe, frames requested during every drag, finger off by the touch slop, deck frozen after skipping the last photo), a testing lesson, a correction of the 2026-11-15 "ruled out" note, and rules 11–12 (first frame right without effects; no frame loop without something to move).
- **Skill `performance`**: checklist rows for both rules; how to prove frame-vs-effect order (looper stepping), idle frames (hold a pointer and `waitForIdle`), and positions of moving content.
- **New skill `swipe-deck`**: the deck's invariants (each one a bug found this session), the carry rules, and how to test a deck change. Every symbol it names was checked to exist.
- **`CLAUDE.md`**: three pitfalls (effects after the frame on a phone, tags before `graphicsLayer`, a held pointer that never lets `waitForIdle` return). **`project.md`** §4.3: carrying and tray position marked as built, with the rules. **`handoff.md`**: state, numbers, device checklist (flash, carrying, bottom tray), settings to-do, two new risks.
- **CI review** (workflow file and the log of run 43843388208): one build per push, newer push cancels, current actions, wrapper validated by `setup-gradle`, artifacts and failure reports: sound, no workflow change. Robolectric's runtime jars do not slow the run (tests took 15 s). One finding, documented in `docs/ci.md` with the remedy for when it matters: the `basic` cache entry is keyed on the build files and never re-saved, so cache hits drift down between build-file changes (195 executed / 126 from cache, 3 min).

### Session summary

| | |
|---|---|
| Commits | 6 (steps 1, 2, 3, 4a, 4, 5) on `claude/android-photo-organizer-plan-986zd9`, each through `scripts/verify.sh` |
| Tests | 125 → 151, each new behaviour test seen failing first (or by mutation); detekt clean; Android Lint no issues at every step |
| Release `classes.dex` | 2,935,688 → 2,940,860 bytes (+5.2 KB) |
| Screenshots | 3 new goldens (bottom tray, carried preview with the tray on top and at the bottom), looked at; all 13 existing ones unchanged |
| CI | Run 43901463074 (commit `59ed37a`): success, `BUILD SUCCESSFUL in 10m 6s` (215 tasks executed, 106 from cache: `:feature:organizer` changed, so everything after it re-ran, including R8 three times); `photo-organizer-benchmark-apk` (1.58 MB) and debug APK uploaded |

### Not verified (whole session)

No device or emulator here. The flash fix is proven against Android's message order (Robolectric's real looper), not on a GPU; the carry gesture's feel (45 % line, 24 dp gap, 0.3 size, 150 ms blend) and the bottom tray are verified only by tests and screenshots. Battery effects are argued from the code (no frame loop while holding, graphics-layer only), not measured.

### Next

1. Install the benchmark APK from this branch's CI run and go through `handoff.md` §11 items 4–5 (flash, carrying, bottom tray via a test build).
2. Settings (milestone 5): store `SwiperConfig`, including `trayPosition` and `carryThreshold`.
3. Baseline profile and frame-timing benchmarks on an emulator in CI (`docs/performance.md` §4).

---

## 2026-11-15 — Performance review and CI/CD

Owner's report: the app feels slow and stuttery (start-up, navigation, the picker, swiping, buttons on the review screen); tested with the **debug APK** from CI. Task: review structure and code for what makes it slow, fix it without costing battery, make CI/CD sound, record the findings for future work. Findings with evidence are collected in `docs/performance.md` (last step).

Baseline before any change (commit `c2dea71`): `scripts/verify.sh` green, 117 tests, Android Lint no issues in any category, release APK 1,746,434 bytes (already contains the libraries' baseline profile, `assets/dexopt/baseline.prof`, 8 KB; no app-specific one).

### Step 1 — Organizer objects created on first use, not at start-up

- **Finding**: `PhotoApp` says the database, media library and sessions are "created on first use, so starting the app does not open the database", but `AppNavigation` read `app.organizer` while composing the home screen, so all of it was built on the main thread before the first frame.
- **Change**: navigation reads `app.organizer` only inside the organizer's screens.
- **Test**: `AppNavigationTest.startingTheAppDoesNotCreateTheOrganizersObjects` (failed before the change, passes after).

### Step 2 — Swipe hand-over checked frame by frame

- **Suspected and ruled out**: a one-frame blink after each swipe (the card underneath becoming the top card while the deck still holds the old card's fly-off offset). Stepping the test clock one frame at a time shows the next photo stays in place in every frame, so there is no such blink. No code change.
- **Kept as a guard**: `SwipeFrameTest`. Checked that it fails when the deck no longer re-centres the new top card.

### Step 3 — Picker: no stale rows while a folder loads

- **Finding**: opening a folder changed the breadcrumb at once but kept the previous folder's rows on screen until the new listing arrived. On a slow folder (thousands of files through Android 11+'s storage layer) a tap seemed to do nothing, and a second tap acted on a row of the folder just left. The list also kept its scroll position from one folder to the next.
- **Change**: the old rows are dropped as soon as another folder is opened; each folder gets its own list starting at the top; the spinner appears only after 150 ms, so quick folders do not flash it.
- **Tests**: `NewSessionViewModelTest.whileAFolderLoadsTheFolderLeftIsNoLongerListed`, `OrganizerScreensTest.anotherFolderOpensAtItsTopNotAtTheScrollPositionOfTheLastOne`; both failed before the change.

### Step 4 — Lazy-list content types, reused date formatter

Checked every screen against Google's Compose performance checklist (the official `jetpack-compose-performance` Android skill). Most rules were already met (state read in the graphics layer during drags, keys on every lazy list, lifecycle-aware collection, no work in composition bodies). Two gaps fixed:

- **Content types** on the lazy lists that mix item kinds: the review grid (headers, thumbnails), the folder chip row (folders, "Add"), the picker (folder rows, file rows). Items of one type can then reuse each other's composition while scrolling.
- **Date formatter**: the card details built a new `DateFormat` on every recomposition; it is now kept and rebuilt only when the locale changes. Test `FormatDateTest` (module host test), checked to fail if the locale is ignored.

### Step 5 — Thumbnails from the system's thumbnail cache

- **Finding**: the review grid (≥ 84 dp), the change dialog and the preview strip (44 dp) decoded the **whole photo file** for every thumbnail. Each JPEG is read and decoded (at a reduced size, but still from the full file through the storage layer); HEIC photos and videos are much more expensive. This was the main work behind stutter while scrolling the review grid. It also broke `project.md` §5.6 rule 2 ("read from the system's index and thumbnails before touching files").
- **Change**: a `MediaThumbnail` image model with its own Coil fetcher (`MediaThumbnail.kt`). On Android 10+ it asks MediaStore for the file (one indexed lookup by path) and loads the system's cached thumbnail at the requested size (`ContentResolver.loadThumbnail`, the documented way); a thumbnail scrolled away before it arrives is cancelled. Files MediaStore does not know, and Android 8–9, are decoded from the file as before. Cards on the swipe deck still show the full image.
- **Tests**: `MediaThumbnailsTest` (a fake MediaStore with a thumbnail that looks different from the photo: the system one is used; without a MediaStore entry the file is decoded at the requested size). Checked that the first fails when the system path is switched off. Screenshot goldens unchanged.
- **Not verified**: speed and look of system thumbnails on a device (sharpness at 84 dp, videos, SD card files).

### Step 6 — CI/CD: one build per push, a fast APK to install, current actions

**Findings** (from the workflow files and the run logs on GitHub):

| Finding | Evidence | Effect |
|---|---|---|
| The APK the owner installs is the **debug** build | `build_debug.yml` uploaded only `assembleDebug`; the release APK is unsigned, so it cannot be installed | Built locally from the same commit: debug APK 20.0 MB with **17 dex files, 64.8 MB of code** (no R8), **no start-up profile**, debuggable; release 1.75 MB, 1 dex file of 2.9 MB, with the profile. Google: "Never profile or benchmark debuggable builds; ART runtime verification severely degrades performance." This is the largest single cause of the slowness the owner saw. |
| **Four full builds per push** | Both workflows ran on `push` to `claude/**` **and** on `pull_request`; the branch has an open pull request, and the concurrency groups (keyed on `github.ref`) differ between the two events | 4× the CI minutes, and the same work twice in each workflow |
| **Gradle cache never saved** | Log: "Cache is read-only: will not save state"; "244 executed, 10 from cache". `setup-gradle` saves only on the default branch, and all work is on `claude/**` | Every run cold: about 11 min (verify) and 6 min (debug APK) |
| Actions two to three majors old | `checkout`, `setup-java`, `setup-gradle`, `upload-artifact` all `@v4`; log warns Node.js 20 is deprecated and forced to 24 | Future breakage |

**Changes:**

- `benchmark` build type in `app/build.gradle.kts`: the release build (R8, not debuggable, start-up profile), signed with the debug key, app id `org.rafee_m.photo.benchmark`. Checked with `apksigner` / `aapt2`: debug-key signature, no `debuggable` flag, `assets/dexopt/baseline.prof` present, same dex as release.
- One workflow (`ci.yml`; `build_debug.yml` removed): pushes to any branch are built, pull requests only from forks (first version built pushes only to `main` / `claude/**`, which would have left a same-repository pull request from another branch without any build; fixed in the review of step 9); `scripts/verify.sh :app:assembleBenchmark :app:assembleDebug` in **one** Gradle run; artifacts `photo-organizer-benchmark-apk` (use this one) and `photo-organizer-debug-apk`; reports on failure.
- Gradle cache saved after pushes to any branch (pull requests read only), with the MIT-licensed `basic` provider: `setup-gradle` v6's default cache provider is a proprietary component.
- Actions updated to `checkout@v7`, `setup-java@v6`, `setup-gradle@v6`, `upload-artifact@v7` (release notes checked: no breaking change that affects this workflow). `actionlint` clean.
- Optional secret `TEST_SIGNING_KEYSTORE`: one signature for all test APKs, so a new build installs over the last one and keeps the sessions. How to create it: `docs/ci.md`.

**Verified locally**: the exact CI command `scripts/verify.sh :app:assembleBenchmark :app:assembleDebug` succeeds.

**Verified on GitHub** (run 43747498794, commit `ddb5ba1`): success in 12 min 48 s (cold: no cache existed yet). The pull-request run for the same commit was skipped, so one build per push. Both artifacts uploaded (`photo-organizer-benchmark-apk` 1.6 MB, `photo-organizer-debug-apk` 19.5 MB). The Gradle cache was saved ("Entry saved"). No Node.js 20 deprecation warning. The next run (43748756908, commit `93c60e0`, docs-only change) restored that cache and finished in **1 min 23 s** (verify and both APKs: 53 s), against 11–13 min per cold run before. A change to code or build files will take longer than that, since only unchanged tasks come from the cache.

### Step 7 — Findings recorded, performance skill, docs reviewed

- **`docs/performance.md`**: every finding with its evidence, what was checked and found fine, what needs a device, next steps in order of expected effect, ten rules for future work.
- **Skill `performance`** (`.claude/skills/performance/`): what to do when the app is reported slow (first: which APK), the checklist for any UI, list, image, start-up or storage change, and how to prove a performance fix without a device. Checked that every command and symbol it names exists and works. Not pressure-tested with separate agents.
- **Docs reviewed**: `project.md` (status; §5.2 images; new §5.6 rule 9 and a status note; §6 CI/CD as built vs planned; §8 start prompt now only in `handoff.md`, Android skills, references), `handoff.md` (state, device checklist, to-do, known issues), `SUMMARY.md`, `CLAUDE.md` (benchmark command, performance rule, thumbnail test-loader pitfall).

### Step 8 — `handoff.md` and its start prompt revised (owner's request)

The prompt was checked line by line against what happened in this session. Added: sync with the remote before reading anything (the container predated thirteen pushed commits); run the SDK setup after syncing; take the baseline on a clean tree without editing during it; record `classes.dex` and lint issues per category instead of the padded APK size; ask which APK before investigating slowness; mutation-check tests that pass at once; load the matching project skill; follow the CI run after build or workflow changes. New section "Why the prompt says what it says" gives the evidence for each line; "Where things stand" now has the numbers to compare against; to-do items carry the reason for their order; known issues became a table with risk and action.

### Step 9 — Re-check after the session was interrupted (2026-11-16)

Every production change since the baseline was read again for bugs, the workflow's triggers were traced for every event, and everything was rebuilt from scratch.

- **Bug found and fixed (CI)**: the new workflow built pushes only to `main` and `claude/**` while skipping same-repository pull requests (on the assumption that a push build covers them). A pull request from any other branch here would have had **no build**. Pushes to every branch (no tags) are now built, which makes the assumption true. `actionlint` clean.
- **Test gap closed**: the thumbnail path where MediaStore knows a file but cannot make a thumbnail (an `IOException`, so the file is decoded) had no test. Added `aPhotoTheSystemCannotMakeAThumbnailForIsDecodedFromTheFile`; checked that it fails when that fallback is removed.
- **Re-read and found correct**: organizer objects created only inside organizer screens; the picker keeps rows when the same folder is refreshed and clears them for another; the thumbnail fetcher runs on Coil's background threads, cancels the system request when the image is no longer needed and falls back to the file; the date-formatter cache is used only from the main thread.
- **Verified**: fresh container setup; `scripts/verify.sh :app:assembleBenchmark :app:assembleDebug --rerun-tasks` (nothing from cache) green in 3 min 40 s: 125 tests, 0 failing; Android Lint no issues; release `classes.dex` 2,935,688 bytes (unchanged: test-only change); benchmark, debug and release APKs built.

### Session summary

| | |
|---|---|
| Commits | 7 steps plus docs-only records of the CI runs and the handoff update, on `claude/android-photo-organizer-plan-986zd9`, each through `scripts/verify.sh` |
| Tests | 117 → 125, each new one checked to fail without its fix (or, for the frame guard, with the behaviour broken on purpose); detekt clean; Android Lint no issues in any category at every step |
| Release build | APK file 1,746,434 bytes throughout (padded); `classes.dex` 2,932,316 → 2,935,688 bytes (+3.4 KB) |
| CI | 4 builds per push → 1; cache saved from branch pushes (cold ~12 min, warm docs-only run 1 min 23 s); installable optimized APK uploaded |

### Not verified (whole session)

No device or emulator here. Unmeasured: start-up time, frame times while swiping and scrolling, the gain from each fix, system thumbnails on real storage, picker listing on large folders. The largest expected gain, using the benchmark APK instead of the debug one, is a build-configuration fact (sizes, flags and profile checked in the APKs), not a measured speed-up.

### Next

1. Install `photo-organizer-benchmark-apk` from the latest CI run and repeat the checks in `handoff.md` §9; report what still feels slow.
2. Baseline profile and benchmarks on an emulator in CI (`docs/performance.md` §4).
3. Settings (milestone 5).

---

## 2026-11-14 — Organizer: sessions, swiping, folders, review, apply

Eleven steps, one commit each, every one through the full gate. Summary, open points and next steps at the end of this entry.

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

### Step 3 — Saved sessions (`:core:data`, Room)

**Room decision — what was checked (2026-11-15):**

| Question | Finding | Consequence |
|---|---|---|
| Which Room? | Room 3.0.3 (`androidx.room3`) is stable (3.0.0 on 2026-07-01, 3.0.3 on 2026-09-09); it is the KMP-first line. Room 2.8.5 also exists. | Room 3: new code, no reason to start on the older API. |
| Kotlin 2.4.21 / AGP 9.3.3 / Gradle 9.7.0 | Room 3.0.x compiler is built against Kotlin 2.3.20 and needs KSP. KSP 2.3.14 (KSP2, not tied to one Kotlin version; 2.3.10 fixed Kotlin 2.4 module names and AGP 9 built-in Kotlin). | Proven by building: code generation, compile, tests and R8 release build all pass with these versions. |
| KMP Android library plugin (`com.android.kotlin.multiplatform.library`) | Works; the KSP configuration is `kspAndroid`. KSP and Room plugins cannot be applied by id from a module because `build-logic` is an included build. | New convention plugin `photo.room` applies both; versions in the catalog. |
| SQLite driver | Room 3 requires a driver. `BundledSQLiteDriver` ships native SQLite (≈1 MB per CPU architecture). `AndroidSQLiteDriver` uses the system SQLite and is already a dependency of `room3-runtime-android`. 3.0.2 fixed a deadlock specific to this driver. | `AndroidSQLiteDriver`: no APK growth, no native binaries (F-Droid). |
| R8 | `room3-runtime-android` ships the keep rule for the generated database. | No rule in `app/proguard-rules.pro`. |
| F-Droid | Apache-2.0 AndroidX libraries from Google's Maven, no native code with this driver. | OK. |
| Threading | All DAO calls are `suspend`; Room runs them on its own dispatcher (IO by default). | Nothing blocks the UI thread. |

**Added:**
- `:core:data` with `SessionStore` (create, load, save a batch of changes, sort, rename, delete, observe the list with counts), tables `session` and `item`, exported schema v1.
- `SessionSetup` / `SessionInfo` in `:core:session`.
- `photo.room` convention plugin; KSP and Room Gradle plugins on `build-logic`'s classpath.

**Technical choices:**

| Choice | Reason |
|---|---|
| Separate `:core:data` instead of putting Room into `:core:session` (plan said two new modules; this is a third) | Keeps code generation and the Android dependency out of the rules module, whose tests run as plain JVM tests in seconds. Room's docs recommend concentrating Room in one module. |
| Partial updates (`@Update(entity = …)` with id + decision + folder) | Saving a decision writes three columns, not the whole row. |
| Positions rewritten only when the order changes | A normal save is a handful of small updates. |
| Store tests in `app/src/test` (Robolectric) | Android's SQLite driver needs an Android runtime; Robolectric is already set up there. Module-level host tests have none. |
| Target folders table not added yet | Arrives with the folder step as schema version 2, which also proves migrations work before release. |

**Tests:** 6 new (`SessionStoreTest`). Checked they catch real defects: skipping the position update and corrupting the media-type filter each made a test fail.

**Not verified:** a database on a real device or after an app upgrade (no migrations exist yet). Lint does not analyse `:core:data` until `:app` depends on it for real (it is only a test dependency now).

### Step 4 — Media listing (`MediaLibrary`)

- **Added** `MediaLibrary` (`:core:data`) with an Android implementation: storage roots, one-directory listing for the picker, and a session scan through MediaStore.
- **Efficiency**: the picker reads one directory per tap (no recursive walk); a session scan is one indexed MediaStore query per 400 sources and opens no files; results are de-duplicated by path in one pass and sorted once.
- **Choice**: sessions contain what MediaStore indexes (same as gallery apps); un-indexed files (e.g. under `.nomedia`) are not included. Recorded in `SUMMARY.md` §4.5.
- **No permission declared yet**: it arrives with the screen that requests it (next step), per `CLAUDE.md`.
- **Tests**: 6 new (4 pure, 2 Robolectric with a temporary folder and a fake media provider).
- **Not verified**: real MediaStore contents and SD-card roots on a device; the pre-Android-11 SD-card detection path.

### Step 5 — Session list, picker, storage access

- **Added** `:feature:organizer` with the session list (multiple sessions; rename, delete) and the custom picker (storage roots, folders with breadcrumb, tick folders or single photos/videos, Photos/Videos filter, nine sort orders, Start). Back goes up a folder while browsing.
- **Added** `LiveSession` / `LiveSessions` (`:core:data`): every screen of a session shares one in-memory engine; saves are batched (1.5 s after the last change, when the last screen leaves, and when the app goes to the background).
- **Added** `PhotoApp` (creates the database and library on first use only), `StorageAccess.kt`, permissions in the manifest and their explanation in the F-Droid description; ViewModels scoped per screen via `lifecycle-viewmodel-navigation3`.
- **Swipe screen** is still a placeholder (next step); a new session opens it in place of the picker.
- **Bugs found and fixed before commit**: (1) reopening a session right after leaving it could read stale data while the closing save was still running — reopening now waits (test fails without the fix); (2) a failed save would have dropped those decisions — they are now re-queued (`SessionEngine.markUnsaved`); (3) the storage check crashed when the system cannot answer (seen under Robolectric) — it now reports "no access".
- **Looked at the screenshots** and fixed: subtitle repeating the session name, sort chip squeezed to "Ne…", uncentred text on the access screen.
- **New dependencies**: `kotlinx-coroutines` 1.10.2 (Coil needs it; was 1.9.0 transitively), JetBrains lifecycle 2.11.0 (same version Compose 1.12.2 already uses), `lifecycle-viewmodel-navigation3` 2.11.0, `ui-backhandler` (Compose's own).
- **Release APK**: 1,078,018 → 1,531,237 bytes (+453 KB: Room + SQLite driver, lifecycle/ViewModel, the new screens; after R8). Lint: no issues in any category.
- **Follow-up**: `BackHandler` (picker) is deprecated in favour of `NavigationEventHandler`; it works, switch when touching the picker next.
- **Not verified**: the system "All files access" page and the Android 8–10 permission dialog on a device; picker performance on folders with thousands of entries (one directory is read per tap; no recursive walk).

### Step 6 — Swipe screen

- **Added** the swipe screen: compact top bar with counts, one-line progress, card deck filling the rest, icon-only row (delete, undo, skip, keep). Swipe right/left/up/down = keep/delete/skip/undo; buttons play the same animation. Finished state leads to review (review itself is the next steps; its destination is a placeholder).
- **Reused from SD Maid (idea, not code)**: next card rendered under a stable key so its image is loaded before it becomes the top card; a gesture-local drag position (reading the animated value back lags behind the finger).
- **Performance / memory**: drag, rotation, the card underneath growing and the hint icons all change only the graphics layer (no recomposition per frame); images are decoded at card size; 3 cards preloaded into a memory cache capped at 20 % of app memory; **no image disk cache** (local files would only be duplicated); one haptic tick per decision.
- **Swiper settings**: every option is in `SwiperConfig` with its default and listed in `SUMMARY.md` §9.16, so the settings screen only stores and passes it.
- **Tests**: 4 pure (swipe rule) + 9 UI with real touch gestures + 1 end-to-end (keep a photo, leave, the list shows the saved count) + 2 screenshots, one with a real JPEG decoded through the app's image loader.
- **Release APK**: 1,531,237 → 1,647,694 bytes (+116 KB: Coil and its video decoder, the swipe screen). Lint: no issues.
- **Not verified**: gesture feel, fly-off smoothness and haptics on a device; memory use with large photos; video first frames (the decoder is configured, no video was decoded in tests).

### Step 7 — Target folders

- **Added** the folder tray above the card: chip row (default) or grid (4 × 2, pages with dots), collapsible, style switch on its handle. Tap a folder or drag the photo onto it = keep and move there at apply time; the hovered tile grows, gets an outline and one haptic tick on entry. Releasing over the tray but not on a folder does nothing (never keep/delete); the card shrinks while over the tray so the tiles stay visible. Carrying a photo to an edge scrolls the chips or (after 600 ms) flips the grid page.
- **Added** target folders in the database: schema version 2 with a `folder` table, automatic migration 1→2 (tested on a real version-1 file), `FolderStore`; "Add" opens a folder browser (pick a folder or name a new one, created only when applied). Folder colours from an eight-hue palette pulled towards the theme's primary colour.
- **Bug found by the new drag tests and fixed**: the card's gesture was read inside its own moving, scaled graphics layer, so drag distances shrank as the card moved; it is now read in untransformed coordinates. (The swipe tests had passed only because the card lags a frame behind in tests.)
- **Looked at the screenshots** and fixed: card details invisible in dark theme (theme colour turned dark; now fixed white over the photo's scrim), grid tile names cut to "Docu…" (tiles now show two lines without the dot).
- **Flaky screenshots — real cause found in step 10** (earlier explanations were wrong): in the full suite a photo sometimes appeared stretched, cropped differently, or not at all. My first two fixes (resetting Coil's singleton in step 7, then no hardware bitmaps / no memory cache in steps 8–9) only changed the timing. The cause: Coil decodes on a background thread and the test's wait-for-idle does not wait for it, so the capture could catch an image mid-load. The test image loader now runs on the calling thread (`Dispatchers.Unconfined`), so images are complete before capture; three consecutive full-suite runs matched, and the re-recorded images were byte-identical to the committed ones. Test-only; the app loader is unchanged.
- **Choices**: tray order = order added (most-recently-used would move tiles under the finger; a later setting). Removing/renaming folders waits for the settings screen, because a removed folder must first be cleared from pending moves. Tray style and collapse are remembered for the screen only until settings exist.
- **Release APK**: 1,647,694 → 1,697,030 bytes (+49 KB). Lint: no issues.
- **Not verified**: drag-and-drop feel and haptic ticks on a device; edge auto-scroll and page flip (no automated test drives them).

### Step 8 — Preview strip and changing the order

- **Added** the preview strip above the tray: thumbnails around the current photo (decoded at 44 dp), decided ones dimmed with a badge, tap an undecided one to jump there (`SessionEngine.jumpTo`, test-first). Collapsible. Window of 17 items, so cost does not grow with the session.
- **Added** an order menu in the swipe screen's top bar: re-orders only the undecided photos (as `project.md` §4.5 asks), saves the choice; a random order gets a new seed.
- **Bug found and fixed**: changing the order redrew the screen before the new choice was stored, so the menu still ticked the old order. Caught by `SwipeViewModelTest` (fails without the fix). A pure test of the same thing could not reproduce the main-thread timing and was removed rather than kept as false coverage.
- **Flaky test found and fixed**: view-model tests read the state once while, in tests only, the database's thread was still updating it; they now wait for the expected state (6 consecutive passing runs). The app runs these updates on the main thread.
- **Release APK**: 1,697,074 bytes (+44 bytes). Lint: no issues.
- **Not verified**: strip scrolling feel on a device.

### Step 9 — Review screen

- **Added** the review screen (top-bar button on the swipe screen, or "Review and apply" when finished): sections To delete, Move to <folder> (one per folder, in its colour), Keep, Not decided, each with count and size; keep/undecided start closed. Lazy thumbnail grid; tap a photo to change its decision (keep, delete, any folder, decide later). One Apply button with its effect ("Delete 3 · Move 25 · frees 14 MB"), off when there is nothing to do; it applies in the next step.
- **Shares the swipe screen's live session**: a change here is the same in-memory change (saved in the same batches) and shows at once when going back to swiping.
- **Efficiency**: one pass over the items per change; thumbnails decoded at their size, only for visible rows.
- **Found while testing and fixed**: the change dialog did not scroll, so with several folders its lower options fell off a small screen.
- **Release APK**: 1,729,650 bytes (+33 KB). Lint: no issues.
- **Seen once**: the Robolectric test process aborted (SIGABRT, native graphics) on a single-test run; two retries passed. Not reproduced since; could show up as a rare CI flake.
- **Not verified**: grouping time on a very large session (O(items) on the main thread per change; fine for thousands, not measured for 50 000).

### Step 10 — Apply

- **Added** applying from the review screen: confirmation stating that deletions are permanent, then one file at a time with progress (can be stopped, not dismissed), then a result listing failures with their reason. Failed items keep their decision; pressing Apply again retries them.
- **Data safety**: moves on one volume are renames; across volumes the copy is written to a temporary name, compared by size and SHA-256 with the original, and only then published and the original deleted. A different file with the same name is never overwritten (`name (1).jpg`); an identical file already in the target means only the original is removed. Every operation is safe to repeat, so an interrupted apply (app killed, stopped) can simply be run again. Applied items leave the session (store and memory) every 50 and at the end, including when stopped.
- **Gallery apps** are told about every changed path once, at the end (media scanner).
- **Deletes are permanent** as decided; the recycle bin stays postponed.
- **Tests**: `SessionEngine.remove` (test-first, checked to fail when disabled), 8 on real files, 3 apply runs on the real store (success, failure + retry, stop), 2 dialog tests, 1 screenshot.
- **Release APK**: 1,746,438 bytes (+17 KB). Lint: no issues.
- **Not verified**: real moves to an SD card (the copy-and-verify path is tested by forcing it on one volume), the media scanner call, and apply speed on thousands of files; all need a device.

### Step 11 — Structure review and docs

**Structure review (owner's request: no bloat, efficient):**

| Area | Finding | Action |
|---|---|---|
| Modules | 5 modules: `:app`, `:core:session` (rules, pure Kotlin), `:core:data` (Room, media, files), `:core:designsystem`, `:feature:home`, `:feature:organizer`. The plan's `:core:model`, `:core:domain`, `:core:platform` were not created: nothing needed the split. | None |
| Dependencies | Added only what a feature used: Room 3 + KSP, Coil 3 (+ video frames), lifecycle ViewModel/navigation3, coroutines. Not added: DI framework, DataStore, logger, bundled SQLite (≈1 MB/ABI), network module. | None |
| Dead code | One unused string (`folders_moved`) and a test-only store constructor. | Removed |
| Release APK | 1,078,018 → 1,746,438 bytes over the whole round (R8-minified). | — |
| Runtime cost per swipe | O(1) engine update; no recomposition per drag frame; one batched DB write after 1.5 s of quiet; images decoded at display size, 3 preloaded, memory cache ≤ 20 %, no disk cache. | — |
| Known costs | Review regrouping is O(items) per change on the main thread; picker reads one directory per tap; apply is sequential. | Fine for thousands; measure on a device before optimising |
| Code style | Exceptions to detekt are annotated with their reason (DAOs, one-function-per-action ViewModels, callback holders). | — |

**CI check**: GitHub Actions failures on steps 7–9 were all the `trayGridDark` screenshot, i.e. the image-loading race fixed at the root in step 10. Three compiler warnings found in the CI log fixed (deprecated help icon → auto-mirrored, Coil reset opt-in, redundant cast); remaining: `BackHandler` (recorded follow-up) and the test-rule API every test uses.

**Docs**: `SUMMARY.md` §1 rewritten (what works / what does not), §9.17 "where to change what" for the organizer; `project.md` decisions (storage, permanent deletes, tray order, DI/images) and milestones 1–4 marked done; `CLAUDE.md` state, architecture and a screenshot pitfall; F-Droid description.

### Session summary

| | |
|---|---|
| Commits | 11 on `claude/android-photo-organizer-plan-986zd9` (one per step), all through `scripts/verify.sh` |
| Tests | 13 → 117; detekt clean; Android Lint: no issues in any category at every step |
| Bugs found by this round's own tests and fixed before commit | preload order at wrap-round; stale reopen of a session; dropped decisions on a failed save; drag distances distorted by the card's own transform; sort menu showing the old order; change dialog not scrolling; flaky screenshots (root cause: images still loading at capture) |

### Not verified (whole round)

Nothing has run on a device or emulator. Unverified there: the back-gesture animation, gesture and drag feel, haptics, the all-files-access page, real MediaStore contents and SD cards, moves across volumes, the media scanner, memory and speed with large libraries. Test it first on a copy of a few photos: deletes are permanent.

**Handoff**: added `handoff.md` (start-of-session prompt, document map, build/lint/F-Droid notes, device checklist, to-do).

### Next

1. On a device: create a session from a small test folder, swipe, add a folder, review, apply; check the back transition.
2. Settings (milestone 5): store a `SwiperConfig` (DataStore) and pass it to `SwipeRoute`; folder remove/rename/order.
3. Recycle bin, if wanted after trying permanent deletes.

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

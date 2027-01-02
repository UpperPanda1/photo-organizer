# Batch tools — research, evaluation and implementation plan

**Status:** steps 1 to 8 of §8 built (rename 2026-12-23/24, remove metadata 2026-12-31, branch `claude/determined-hawking-2blu8x`): both tools are complete and have not run on a phone. Tags for JPEG, PNG and WebP (steps 9 and 9a) built 2027-01-02, not run on a phone either. Next: the device check, then tags in HEIC (`handoff.md` §12). The owner answered §9 on 2026-12-23 and 2026-12-29: tags inside the photos, the user chooses between copies and originals, HEIC is required, Fix dates stays. Built step by step, on the owner's go for each.

**Asked (owner):** a new home-screen item for batch image operations: batch renaming, batch tagging, batch EXIF removal; research what other apps offer, look at ImageToolbox in particular, judge what is worth building, propose the implementation and the UI flow (several home buttons, or one with sub-options), and look for what was missed.

**Read this first if you are a new session:** §1 is the answer in one page, §4 lists the hazards the design must handle, §8 is the build order.

## Contents

- [1. Summary](#1-summary)
- [2. What other software offers](#2-what-other-software-offers)
- [3. Which tools to build](#3-which-tools-to-build)
- [4. What the request did not mention](#4-what-the-request-did-not-mention)
- [5. UI and UX](#5-ui-and-ux)
- [6. The tools in detail](#6-the-tools-in-detail)
- [7. Technical design](#7-technical-design)
- [8. Build order](#8-build-order)
- [9. Decisions for the owner](#9-decisions-for-the-owner)
- [10. Not verified](#10-not-verified)
- [11. Sources](#11-sources)

---

## 1. Summary

| Question | Answer |
|---|---|
| Home screen | **One new card, "Batch tools"**, opening a list of the tools (§5.1) |
| Build | **Rename**, **Remove metadata**, **Tags** (asked for), plus one addition: **Fix dates** |
| Order | Safety fix → Rename → Remove metadata → Tags → Fix dates. Rename first: it never touches a photo's content and can be undone |
| Later, if wanted | Resize / compress, convert (HEIC → JPEG), lossless rotate, sort into year/month folders |
| Not for this app | Watermarks, filters, PDF, AI tools, and the rest of ImageToolbox: photo editing is a non-goal (`project.md` §1) |
| Must be fixed first | A saved "delete" decision is applied **by path, unchecked**. A batch rename could make it delete a different photo (§4.1) |
| Formats | JPEG, PNG, WebP and **HEIC** (required by the owner) in the first version. RAW and video metadata are not written: those files are counted and left alone, never silently skipped. Rename works for every type |

## 2. What other software offers

Read from source code where possible (✔ = seen in code), otherwise from the product's own page.

| Software | Batch operations relevant to us |
|---|---|
| **ImageToolbox** ✔ (Android, Apache-2.0) | **Batch Rename**: a pattern with tokens (original name, prefix/suffix, date, counter with start:step:padding, width/height/ratio, parent folder, file size, random, UUID, extension) and a preview of the names; refuses duplicate, empty and over-long names; swaps names through temporary ones and rolls back on failure; tells the user it **cannot be undone** afterwards. **Delete EXIF**: presets All / Privacy / Location only / Keep date and copyright / Custom, or replace with made-up values. Also: resize, compress to a target size, convert, watermark, filters, checksums. No keyword/tag tool found in its code |
| **Aves** ✔ (Android gallery, BSD-3) | On a selection: move, copy, delete, rename (pattern: name, date, counter, metadata field, tags, width, height, hash), rotate/flip, edit date, location, title/description, rating, **tags**, remove metadata, convert. Edit date offers: set, copy from another date, **take from the file name**, **shift**. Tags go to XMP, and to IPTC when the file already has it. Metadata removal: JPEG and TIFF only |
| **EXIF Remove** (F-Droid) | Location, date, camera/author, other: each keep or remove; saved templates; cleans JPEG/PNG/WebP without re-encoding; converts HEIC/AVIF to JPEG; keeps the colour profile; removes the video of motion photos and the HDR gain map, because each can carry its own location; **a report per file and a re-check of the result** |
| **digiKam** (desktop) | Queue of steps on many files; metadata tools: labels, rating, templates (author, copyright), translate; writes tags so that other programs read them |
| **XnConvert** (desktop) | 80+ chained actions: metadata, rotate, crop, resize, colour, watermark, format conversion |
| **Bulk Rename Utility, Advanced Renamer** (desktop) | Find and replace, insert, remove characters, case, numbering, date taken from EXIF, **preview, undo** |
| **MediaDateFix** (F-Droid) | Sets a missing date taken from the file name |

**What they agree on.** Every renamer has a pattern, a counter, the date taken and a preview; the desktop ones add undo. Every metadata remover separates "location only" from "everything". The metadata tools treat *date* as something to repair as well as remove.

## 3. Which tools to build

Judged by: does it organize a photo library; does it keep the picture itself unchanged; cost; new dependency.

| Tool | Verdict | Why |
|---|---|---|
| **Rename** | Build, first | Core of organizing; all file types; content untouched; can be undone |
| **Remove metadata** | Build | Privacy fits the app (no internet permission). Picture data copied unchanged for JPEG, PNG, WebP |
| **Tags** | Build (owner: inside the photo) | Useful only if other programs can read them, so they belong in the file |
| **Fix dates** | Build (my addition) | Photos from messengers and downloads often have no date taken, so they sort wrongly everywhere, also in our own "date taken" order. Same code as the two above |
| Rotate without quality loss | Later | Only changes the orientation value: small once the writer exists |
| Sort into year/month folders | Later; my suggestion, not from the research | The move code already exists; close to the app's purpose |
| Resize / compress | Later, separate decision | Frees space, but loses quality for good; needs its own quality preview |
| Convert HEIC → JPEG | Later, separate decision | Useful for sharing; loses quality |
| Set location, rating, title | Not now | Needs a map or manual coordinates; niche |
| Replace EXIF with invented values | No | Produces false records; no organizing use |
| Watermark, crop, filters, PDF, AI, collage | No | Photo editing; ImageToolbox does it well |
| Batch move, delete | Exists | Swipe & Organize, including its batch selection in the review |

## 4. What the request did not mention

### 4.1 Renaming can make a saved decision delete the wrong photo (must be fixed first)

A swipe session stores each photo's **path**. Apply calls `files.delete(item.path)` with no check that the file there is still the same one (`ReviewViewModel.applyOne`; Find Duplicates does check). Example: a session says "delete `IMG_1.jpg`"; a batch rename turns that photo into `Trip_1.jpg` and another one into `IMG_1.jpg`; Apply then deletes the second photo for good. Any other app that renames files can already cause this today.

Fix, in two parts:
1. Apply compares size and modified time with what the session stored, as Find Duplicates does; a changed file fails with "changed since you decided" and keeps its decision.
2. Our own tools update the paths (and size and date) of stored sessions, so decisions follow the photo.

### 4.2 The other gaps

| # | Gap | Proposed handling |
|---|---|---|
| 1 | **Undo.** ImageToolbox has none after renaming | Every rename batch is written to the database before the first file is touched. "Undo" on the result screen and later from the tool; a batch cut off by a killed app can be finished or undone |
| 2 | **Metadata removal cannot be undone** | The user chooses each time between **cleaned copies** and **replacing the originals**; replacing asks first (§9 Q2) |
| 3 | **EXIF is not the only place.** Location, names and dates also sit in XMP, IPTC, comments, maker notes, the embedded thumbnail and C2PA records. The Android EXIF library replaces only EXIF and XMP and copies the rest | The tool is called "Remove metadata" and handles every block; the result is read again and checked before it counts as done |
| 4 | **Orientation and colour profile** must stay, or photos turn sideways and colours shift | Always kept, and said so on the screen |
| 5 | **Motion photos and Ultra HDR** carry a video or a brightness map behind the picture, with metadata of its own | Changed 2026-12-31 (§6.2): both are cleaned themselves; the HDR map always stays, the video goes with "Everything" or when chosen |
| 6 | **RAW + JPEG pairs** (`IMG_1.dng`, `IMG_1.jpg`) and `.xmp` sidecar files belong together by name | Files in one folder with the same base name get the same new name and one number |
| 7 | **Name clashes** with files not selected, names differing only in letter case, chains (A → B while B → C) | All found in the preview, before anything changes. Numbered `_2` (or ` (2)`), see §6.1 |
| 8 | **Names Android refuses**: `/ \ : * ? " < > \|`, over 255 bytes; a leading dot hides the photo | Shown on the field while typing; the extension cannot be changed |
| 9 | **Modified time.** Rewriting a file sets it to now, so galleries sort it to the top | Put back after writing, as our move already does |
| 10 | **Photos without a date taken** in a date-based name | The preview marks them; they use the modified date (choice: leave them out) |
| 11 | **Tagging or cleaning changes the file**, so two exact copies are no longer exact, and a cloud backup will probably upload it again | One line of text in the tool; advise finding duplicates first |
| 12 | **Free space and full cards** | Same checks as moving: enough space first, temporary file removed on failure, flushed before the original is replaced |
| 13 | **Large batches** | Progress with Stop; failures listed with Try again. Runs while the app is open, as Apply does today |
| 14 | **Folders hidden by `.nomedia`** | Same limit as Swipe & Organize today (`handoff.md` §13); to be solved for both together |

## 5. UI and UX

### 5.1 Home screen: options considered

| Option | For | Against |
|---|---|---|
| A. One home card per tool | One tap less | 5–6 cards. On a small phone with large text two cards already fill the screen (`home_small_large_font.png`); minor tools would look as important as the main two |
| **B. One card "Batch tools" → list of tools** (recommended) | Home stays three clear choices; new tools need no home change; matches Settings, which lists tools on their own page | One tap more |
| C. Pick photos first, then choose the action | Several actions on one selection | The user cannot see what the feature does until photos are picked; formats differ per tool, so what can be done is known only after the choice |

B, with one thing taken from C: the result screen offers "Use another tool on these photos", so nothing has to be picked twice.

### 5.2 Flow (the same for every tool)

```
Home ─▶ Batch tools ─▶ Picker ─▶ Options + live preview ─▶ Progress ─▶ Result
        (choose tool)  (exists)   one main button           Stop        Undo / Try again /
                                                                        another tool on these photos
```

```
┌ Batch tools ────────────────┐   ┌ Rename · 214 photos ───────────┐
│ ←  Batch tools              │   │ ←  Rename                 ⇅    │
│                             │   │ (Date & time)(Text + number)   │
│ ✎  Rename                   │   │ (Add text)(Find & replace)     │
│    Names from date, text,   │   │ ┌ Name ───────────────────┐    │
│    numbers                  │   │ │ [Date] _ [Time]         │    │
│ ⌫  Remove metadata          │   │ └─────────────────────────┘    │
│    Location, camera, dates  │   │ + Date + Number + Name + Folder│
│ #  Tags                     │   │ ── Preview ──────────────────  │
│    Keywords other apps read │   │ ▣ IMG_0041.jpg                 │
│ ◷  Fix dates                │   │   → 20250220_141503.jpg        │
│    Missing or wrong dates   │   │ ▣ signal-99.jpg   ⚠ no date    │
│                             │   │   → 20250221_090000.jpg        │
│ Last: 214 renamed   [Undo]  │   │ [      Rename 212 photos     ] │
└─────────────────────────────┘   └────────────────────────────────┘

┌ Remove metadata · 38 photos ┐   ┌ Tags · 38 photos ──────────────┐
│ (as built: §6.2)            │   │ On these photos                │
│ ○ Location only             │   │                                │
│ ● Everything                │   │ [Family 38 ✕] [Beach 12 +✕]    │
│ ○ Choose…                   │   │ Add a tag ____________         │
│ Kept: rotation, colours     │   │ Used before                    │
│ ── Save ──────────────────  │   │ [Trip] [Mum] [Garden]          │
│ ○ Cleaned copies in         │   │                                │
│   Pictures/Cleaned    ▸     │   │ 3 videos can't hold tags       │
│ ○ Replace the originals     │   │ and are left alone             │
│ 31 with location · 3 videos │   │                                │
│ left alone                  │   │                                │
│ [     Clean 35 photos     ] │   │ [     Save tags on 35     ]    │
└─────────────────────────────┘   └────────────────────────────────┘
```

### 5.3 Rules

- **The main button says exactly what happens** ("Rename 212 photos"), and is off while nothing would change.
- **A question appears only when something cannot be undone** (replacing originals). Rename has Undo instead.
- **Copies or originals is the user's choice**: neither is preselected and the main button waits for it; the choice is not remembered, so originals are never replaced by habit.
- **Files a tool cannot handle are counted before the start**, on the options screen, not only in the result.
- **Plain words**: chips such as "Date", never raw codes such as `\d{yyyy}`.
- Third home card: `secondaryContainer`, the first card's shape. Lists, rows and dialogs come from `:core:designsystem`; result and failure lists follow Apply's.
- Every tool: TalkBack labels, small phone with large text, dark theme, each with a screenshot test.
- The other options of each tool are remembered (one DataStore file, as today). No settings page until there is something to set.

## 6. The tools in detail

### 6.1 Rename

**Rules built 2026-12-23** (`:core:batch`, step 2), **the renaming itself 2026-12-24** (`:core:data`, step 3), **the screens 2026-12-24** (`:feature:batch`, steps 4 and 5).

**What the other tools taught us**

| Seen | Where | Ours |
|---|---|---|
| Codes are replaced one after the other in the whole text, so an old name that contains a code is expanded too | ImageToolbox, source | The pattern is read once into parts; a file's name is only ever inserted |
| Counter set by three separate values (start, padding, step) | PowerRename, Aves, ImageToolbox | **Type the first number as it should look**: `001`, or `010+10` |
| Counter that restarts per folder or file type | digiKam | Per folder, day or month |
| Raw and JPEG of one shot get two numbers; in another version unrelated files of one name get the same | Adobe Bridge, forum | A pair needs the same name **and** the right types and dates |
| Several photos in one second | Lightroom, XnView, forums | Order by milliseconds, then `_2`, `_3` |
| "Renaming cannot be undone" | ImageToolbox, its own text | Undo, also days later and after a killed app; worked out from where the files are then |
| Order taken from what the screen shows, a surprise for many | Bridge, forum | The order is part of the rule and the preview is in it |

**Pattern.** One text field: text as typed, and words in braces inserted by chips. One engine covers every way to rename: *Add text* is `{name}` with text around it; *Find & replace* is `{name}` with replacements.

| Word | Gives | Options |
|---|---|---|
| `{date}` `{time}` | `20250220` `141503` | `{date:YYYY-MM-DD}`: YYYY YY MMMM MMM MM DD hh mm ss fff in any order (M month, m minute) |
| `{number}` | 1, 2 … with as many digits as the batch needs | `{number:001}`, `{number:010+10}` |
| `{name}` | the old name | `{name:5-8}`, `{name:5-}`, `{name:-4}` (last four: keeps the camera's own number) |
| `{folder}` `{camera}` `{width}` `{height}` `{type}` | folder, model, pixels, IMG or VID | none |

Around it: replacements in the old name, letter case (keep, lower, UPPER, Each Word), `.JPG` → `.jpg`, what to do without a date (use the modified date, or leave the photo out), `_2` or ` (2)` for equal names. A mistake is reported with its place in the text, so the field can mark it. A missing value (no camera known) takes one separator with it: `Trip_{camera}_1` gives `Trip_1`.

**Order** (who gets number 1): date taken, name, modified, size, up or down; with several folders also one folder after the other. Names in natural order (`IMG_2` before `IMG_10`). Ties always fall back to name, then path, so the same photos always get the same numbers.

**Numbers.** Restart: never, per folder, day or month. A number in use is passed over, so a second batch goes on where the first ended. The digits follow the largest number actually given.

**Clashes.** Solved in the plan, before anything is touched:
- Compared without letter case, as Android's storage does, and **without the type**: `Trip 1.jpg` beside someone else's `Trip 1.mp4` would look like a pair to every program.
- Checked against every name in the folder. A name given up in the same batch is free again, so names can be swapped.
- Order of claims: a photo that has the name already, then the first in order; the others get a number. Renaming twice therefore changes nothing.
- Names: Android's own rule for forbidden characters, 255 **bytes**; a long name is cut in its longest text, never in its number. A leading dot is dropped (it would hide the photo).

**What belongs together** keeps one name: photo + raw (dng), photo + video, two formats of one shot (within 2 seconds), Pixel's `.RAW-01.COVER` pairs. Files no screen shows follow along: `.xmp`, `.aae`, `.thm`, raw types the app does not list, and anything named after the whole file (`IMG_1.jpg.json`). A listed half that was not selected keeps its name, with a note.

**Date.** The camera's clock (EXIF), not the phone's time zone: a photo taken at 14:15 in Tokyo says 14:15. MediaStore's date is an instant, so the EXIF time is read where the pattern has a date (`RenameLibrary.withCameraData`).

**Order by date needs the photo too** (found 2026-12-24 in MediaProvider's source, `parseOptionalDateTaken`): Android reports no date taken for a photo that has one but no time zone or GPS time, when its file is more than a day younger, such as any photo copied from a camera. Without reading it, such a photo would be numbered by the day it was copied. `RenameRule.needsCameraData` says which photos to open; the others are not touched.

**Carrying it out.** Each rename waits for at most one other, so chains run from the free end; a circle, and a change of letter case, goes through a temporary name, visible and of the same type (Android would drop a hidden one from its media index).

**Built in step 3** (`BatchRenamer`): the plan is checked against the storage, written down, then carried out; it stops at the first file that fails, and can be continued or undone. Decisions, marks and scan results follow each photo. Only the last batch can be undone. For the screen (step 5):
- `Outdated`: read the folder again and show the new preview; nothing was renamed.
- `Stopped`: name the file and the reason, offer Try again and Undo.
- `last` unfinished on opening the tool: offer Continue and Undo before anything else.
- An undo's `left`: these photos keep their new names, since they or their old names changed.
- A failing database (full storage) is thrown and must be shown.
- Worth one line of text: other apps that remember a file by its name (a messenger's chat pictures) lose it, and a cloud backup may upload it again.

**The screen as built** (step 5). Research: Finder's three modes (replace text, add text, format) with a live example; Adobe Bridge, where a user numbered 500 photos in the wrong order and had to ask how to undo it.
- **Starting points, not modes.** Date and time, Text and number, Folder and number, Add text, Find and replace each fill in the same field, which can then be changed freely.
- **The field shows the pattern as it is** (`{date}_{number}`), words in colour. Chips in place of the text were considered: Compose's way of showing other text than is typed has cursor and backspace faults, which cannot be checked here without a phone. Nobody has to type a word: they are inserted by chips, deleted whole, and changed in dialogs that show the result for the first photo.
- **Order sits above the preview** it orders; rarer choices are on a page of their own.
- **The button does what is shown**, and is off while the preview is behind.
- **The tools' list shows only tools that work**, and the last rename.
- `Outdated` reads the files from the storage, not from Android's index again: the index can be what is behind.
- **Since 2026-12-29:** what is set under More options is named on its row, the preview names the folder when there are several, choices survive another look at the picker, Continue is offered only where it can help, and a rename refused at its first file is no half-done one.

- **Since 2026-12-31:** a tap on a row leaves the photo out, with all that belongs to it (raw file, video, edits): no new name, no number, and its name stays taken.

**Left out on purpose:** regular expressions (one bad expression can hang the app; replacements and character ranges cover the common cases), random names, UUID, hash, tags in names (with the Tags tool), sorting by hand.

### 6.2 Remove metadata

**Designed 2026-12-31**, after reading ExifTool's source (what makers hide where), Android's Ultra HDR and Motion Photo formats, and MediaProvider. What changed against the first version of this plan is at the end.

**What the user decides, on one screen**

| Choice | Options | Why so |
|---|---|---|
| What to remove | **Location only** · **Everything** · **Choose**: location; date and time; camera and settings; people, captions and tags; other data (editing history, small preview, app data); hidden video | Two taps cover most cases; the five kinds are how people think about it, not how files store it |
| Save as | **Cleaned copies** · **Replace the originals** | None preselected, not remembered (§5.3): originals are never replaced by habit |
| Copies: where | One folder (at first `Pictures/Cleaned`, any other can be picked) · beside each original | Remembered |
| Copies: names | Keep the names · New names, with the whole rename tool: words, order, numbering, restart, letter case, equal names | A file's name often tells the date (`IMG_20250220_…`): cleaning the photo alone would not hide it. The screen says so when dates go and the names still show them |
| File date | Keep the original's (default) · today | Galleries sort photos without a date taken by it; it also still tells the day |
| Photos | A tap on a row leaves a photo out, another puts it back | |

**Always kept:** rotation, colour profile (and the Adobe RGB mark cameras write only in EXIF), HDR brightness map. **Counted before the start and left alone:** videos, raw, GIF, BMP.

**The rules**

1. *The compressed picture is copied byte for byte.* No re-encoding.
2. *What stays in the file keeps its place.* Part of the metadata is removed by overwriting it, the file keeps its size, so every position stored elsewhere (HDR map, hidden video, Samsung's trailer, HEIC's table) stays right. Blocks are cut out only where nothing refers to a position after them.
3. *Known things are kept, not known things removed.* The EXIF block is made anew from zeros, with the values that stay at their old place. Nothing between the values survives.
4. *What cannot be read goes with the rest.* Maker notes, content credentials (C2PA; their signature breaks with any change), Google's HDR+ note, extended XMP, Samsung's private trailer data, unknown blocks: they can hold a second copy of anything, so a photo that is cleaned at all loses them.
5. *The HDR map and a hidden video that stay are cleaned too*: the map is a JPEG with its own EXIF, the video has its own place and date.
6. *A file that is damaged or built in an unknown way is left alone*, with the reason. Never half cleaned.

**Where things are**

| Format | Read | Kept | Goes |
|---|---|---|---|
| JPEG | EXIF, XMP, IPTC, comments, APP segments, what follows the picture (MPF images, MP4, Samsung's SEF trailer) | JFIF, ICC, Adobe (colour), MPF and ISO 21496-1 with an HDR map | extended XMP, C2PA (APP11), previews, unknown segments, anything unknown after the picture |
| PNG | eXIf, XMP, text, tIME | colour, transparency, animation, resolution | unknown chunks, ImageMagick's raw profiles, compressed text, data after the end |
| WebP | EXIF, XMP | ICC, picture, animation | unknown chunks |
| HEIC, AVIF | EXIF and XMP items, video box, Samsung's box, content credentials | picture items, their properties (rotation and colour are there), HDR map | items of other kinds, unknown boxes |

**Writing** (`:core:data`): hidden temporary file in the target folder → flushed → read again: nothing of the chosen kinds found, picture bytes equal by SHA-256, and Android's own reader agrees (size in pixels, rotation, no place) → given its name, or put in the original's place in one step → file date set. A file that fails is thrown away and listed with its reason; the others go on; *Try again* does only those. An original that changed since the list was made is left alone. Sessions of Swipe & Organize learn the new size of a replaced original, or Apply would refuse it.

**Not undoable:** replacing asks first. Copies need no question.

**Changed against the first version**

| Before | Now | Reason |
|---|---|---|
| "Location only" skips motion photos and Ultra HDR | It cleans them, with rule 2 | They are the normal case on current Pixel and Galaxy phones; the tool would have done nothing there |
| "Everything" removes the HDR map | Kept, cleaned | It is part of how the picture looks, not information about it |
| `androidx.exifinterface` to edit single values | Not needed: no new dependency | It cannot edit HEIC, moves positions, and leaves other blocks |
| HEIC as a step of its own (7b) | With the others | Rule 2 is exactly what HEIC needs |
| Nothing about names and file date | Both are choices | Both tell when a photo was taken |

**Limits, by choice:** a place a camera writes only into its maker notes (some Panasonic and Nikon compacts) is not seen by "Location only" when nothing else has one; it goes as soon as the photo is cleaned for another reason. What the picture itself shows is of course not touched. Not looked into: pictures inside PDF, RAW, GIF; videos as files of their own (the box reader for hidden videos is a start for them).

### 6.3 Tags

**Built 2027-01-02** for JPEG, PNG and WebP: rules (`TagEditor`), writing (`BatchTagger`), screen (`feature/batch` `tags/`). HEIC and AVIF: step 9b.

**Where tags are written**

| Place | When | Why |
|---|---|---|
| XMP `dc:subject` | Always | The standard place; every program that knows tags reads it |
| IPTC keywords | Only where the photo has IPTC values already | The rule of the Metadata Working Group, as ExifTool follows it. At most 64 bytes each: a longer tag is whole in XMP only |
| The lists of digiKam, Lightroom and Windows (`TagsList`, `hierarchicalSubject`, `LastKeywordXMP`) | Only where the photo has them already | digiKam stops at the first list it finds: a tag missing there would seem lost. Removing "Paris" takes "Places/Paris" out too |

- The tags shown are those of XMP and IPTC together; the first change writes them all to both.
- "Beach" and "beach" are one tag. To change a spelling, remove and add in one edit.
- Typed text is split at commas, semicolons and new lines, and freed of what XML cannot hold.
- IPTC's checksum goes with a change: with a wrong one programs would take IPTC for newer than XMP, without one they read XMP.

**A photo with an HDR map or a hidden video** (the question left open on 2026-12-31): **it is tagged like any other; it need not be refused.** Rule 2 of §6.2 is right for HEIC and stricter than a JPEG needs. A new or longer XMP block lies in the head, before everything else, so all that follows moves together:

| What is found by a position | Counted from | After the head grew |
|---|---|---|
| HDR map, further pictures (MPF list) | the list itself, which is in the head too | Right, when what grew lies before the list; what grew behind it is added to each place |
| The first picture's own size, in the same list | – | Corrected |
| Motion photo (`MicroVideoOffset`, container lengths), Samsung's trailer | the end of the file | Right |
| AFCP (captions behind the picture, old press programs) | the start of the file | Wrong: such a photo is left alone, unless nothing has to move |
| A preview that only a camera's private notes point to | the EXIF block | Wrong by the growth, as after any program that writes tags. No viewer uses it |

The spaces most XMP blocks end with are used first: then the file keeps its size and nothing moves at all.

**Writing:** the same safe steps as §6.2, shared code (`PhotoRewrite`). Read again before it counts: the tags are there, and every byte that says nothing of tags is the same (SHA-256): picture, EXIF, colours, video. Only the head of a JPEG is read to work the change out.

**Undo is exact:** what a change left out of the file (a few hundred bytes) is kept with its result; putting it back gives the same file, checked against its SHA-256, with its date. A photo that another program changed since is left alone, also when its size and date are the same. It is held in memory, for the result dialog. Not kept over a restart, on purpose: a run cut off needs no repair (each photo is finished or untouched), and a wrong tag can be removed with the same tool.

**The screen as built** (sibling of Remove metadata: one page, same parts)

```
┌ ←  Tags ────────────────────────┐
│ Tags on these 38 photos         │
│ ┌─────────────────────────────┐ │
│ │ Add a tag ______________  + │ │   Done on the keyboard adds too; "Trip, Mum" gives two
│ │ [+ Trip] [✓ Family]         │ │   added: filled, plus · on all: filled, tick
│ │ [Beach · 12] [− Mum]        │ │   on some: outlined, number · going: struck through, minus
│ ├─────────────────────────────┤ │
│ │ Used before                 │ │   the last 12 not shown above, or those with the letters typed
│ │ [Garden] [Work] [Oslo]      │ │
│ ├─────────────────────────────┤ │
│ │ Keep the file's date   (on) │ │
│ └─────────────────────────────┘ │
│ Photos                          │
│ 3 files can't hold tags and are │
│ left alone                      │
│ ▣ IMG_0041.jpg              ☑  │
│   Adds: Trip                    │   what changes here, else the tags it has
│   Removes: Mum                  │
│ ▣ IMG_0042.heic                 │
│   Stays as it is: only JPEG, …  │
├─────────────────────────────────┤
│ Photos that are like this       │
│ already are not touched.        │
│ [     Change tags in 32     ]   │
└─────────────────────────────────┘
```

| Point | Decision | Why |
|---|---|---|
| What a tap on a tag does | On some photos: add to all → remove → as it was. On all: remove → as it was. Just typed: taken back | Three states, one finger, nothing hidden behind a long press; the line under each photo shows at once what it means |
| A tag still in the field | Counts like the others, and every row shows it | It would be lost without a word by a tap on the main button. A tag of the photos that stands in the field shows as "added"; a tap on it then means the tag, and empties the field |
| TalkBack | The state in words ("On 12 of 38 photos"), and what a double tap does next ("add it to all photos") | Colour and a stroke say nothing to it |
| Order of tags | Those only typed, then by number of photos, then by name; never changed by a tap or by leaving a photo out | A tag must not jump away under the finger. The first 20 (and all that change), then "Show all": a selection can have hundreds |
| Spelling | As most of the photos have it | "Beach" and "beach" are one tag |
| A question before | None: nothing is lost, the result has Undo | §5.3 |
| Result | "32 photos have their new tags", failures with reasons, **Undo**, "Go on with the other", Close | As the other two tools |
| What Undo takes back | Everything since the last result was closed, also after "Go on with the other"; the result says that it ends with Close, and a tap beside it does not close it | The first 36 photos would else lose their way back when the last 2 are tried again. Meanwhile the page itself offers the undo, as the rest may be impossible; it says that it ends with leaving |
| Remembered | Tags used, and whether the date is kept; never the tags chosen | A batch must not get the last one's tags by habit. Going back to the picker forgets them too |
| The date kept | On at first. Off for those whose backup program goes by size and date: a change that fits into the spaces alters neither | Found while building; the same holds for replacing originals in Remove metadata |
| Videos, raw, GIF, HEIC | Counted before the start, each row says so | §5.3 |

Ideas not built, for the owner: "the folder's name as a tag"; choosing only the photos without tags; renaming a tag in one step (the rules can do it).

**Limits:** a phone's gallery may not show these tags (one user reports that Samsung's search ignores them). Windows' old EXIF keywords (`XPKeywords`) are neither shown nor changed. Photoshop keeps a second checksum in its own XMP: it may read the 64-byte IPTC form of a long tag. A JPEG whose 64 KB of XMP are full is left alone, and so is a photo with two XMP or two IPTC blocks (programs do not agree on which one counts). A keyword that an IPTC block still has and XMP no longer does is shown, and goes back into XMP with the next change: telling which of the two is newer would need the block's checksum. Content credentials (C2PA) then say, rightly, that the photo was changed.

- No tag browser or search: that is a gallery (non-goal).

### 6.4 Fix dates
- **From the file name** (`IMG-20250220-WA0003`, `Screenshot_2025-02-20-14-15-03`, `PXL_…`), **shift** by days/hours/minutes (camera clock wrong), or **set** one date.
- Preview old → new. Default: only photos with no date taken. Same formats as tags.

## 7. Technical design

### 7.1 Modules

| Module | Content |
|---|---|
| `:core:batch` (new, pure Kotlin) | Name parts and patterns, rename plan (pairs, clashes, order of steps), date from file name, JPEG/PNG/WebP block reader and cleaner, XMP keyword edit. All tested without Android |
| `:core:data` | Built: runs a rename (`BatchRenamer`, `AndroidRenameFiles`), its journal and the paths that follow in Room (**database version 6**), reads the photos (`RenameLibrary`). Built 2026-12-31: the safe rewrite (`BatchCleaner`, `AndroidMetadataFiles`) |
| `:feature:batch` (new) | Tool list, options, progress, result |
| `:feature:organizer` | New `PickerPurpose` for the existing `PickSourcesRoute`, as Find Duplicates did |
| `:feature:home`, `:app` | Third card; destinations and routes |

### 7.2 Approaches considered for writing metadata

| Approach | Trade-off | Verdict |
|---|---|---|
| Decode and save the picture again | Simple, all formats; loses quality, colour depth and HDR | No |
| `androidx.exifinterface` alone (Apache-2.0) | Small and maintained; writes JPEG, PNG, WebP; cannot remove IPTC, comments, C2PA or hidden trailing data | Not enough alone |
| Own block cleaner + `androidx.exifinterface` 1.4.2 for single EXIF values | Cleaner is a few hundred lines and pure Kotlin, so well testable | Chosen first; then |
| **Own cleaner alone, overwriting in place** (§6.2) | About 2,500 lines with all four formats; no dependency; HDR maps, hidden videos and HEIC work by the same rule | **Built** (2026-12-31) |
| PixyMeta fork, as Aves uses | Handles IPTC and XMP; a fork served from JitPack, no WebP | No |
| Copy ImageToolbox's library, incl. HEIC/AVIF/TIFF | Licence fits (Apache-2.0 into GPL-3.0, with notice); about 14,000 lines to maintain | Not whole; its HEIC part is the reference for §7.4 |

### 7.3 Safety of each write
- **Rename:** plan checked → journal saved → rename (through temporary names only where names overlap) → sessions updated → system index told. No atomic step spans files and database, so the journal is what makes an interrupted batch recoverable.
- **Rewrite:** temporary file in the same folder → write, flush → re-read and check → put in place → restore the modified time. The original is replaced only by a checked file (extends `publishCopy`).
- **Media index:** on Android 12+ a rename by an app with all-files access that targets 12+ updates the existing entry, so favourites should stay (MediaProvider source, `renameForFuse`, `LocalCallingIdentity.shouldBypassDatabase`). On 8–11 the file is scanned as new; **on Android 11 a favourite is lost by renaming** (8–10 have none). Corrected 2026-12-24: this said 11+ before.
- No new permission, no new dependency.

### 7.4 HEIC (required by the owner, 2026-12-23)

A HEIC file is a set of boxes: a table lists the items (picture tiles, EXIF, XMP) and where each lies in the file. `androidx.exifinterface` reads it but cannot write it.

| Need | How | Difficulty |
|---|---|---|
| Remove metadata | Overwrite the metadata items with zeros and take them out of the table, keeping its size, so nothing in the file moves and the picture is untouched. ImageToolbox does this for HEIC and AVIF (`clearIsoBmffMetadata`, with a test) | Moderate |
| Change a value that is there (location only, a wrong date) | Edit inside the EXIF or XMP item when the new content is not longer | Moderate |
| **Add** a tag or a date where there was none | A new item: put its content at the end of the file and rebuild the table. A larger table moves the picture data, so every stored position must be corrected | **Hard: the riskiest part of the plan** |

- **A way with less risk for 9b** (found 2027-01-02, not tried): a photo that *has* an XMP item needs no larger table. The new XMP goes into a box at the end of the file, and only the item's place and size in the table are overwritten: nothing moves. Only photos without XMP need the table to grow, and there every stored position has to be corrected. Two steps, the safe one first.
- Rotation in HEIC is stored outside EXIF, and the colour profile too: both survive removal.
- Written as our own small reader and writer in `:core:batch`, with ImageToolbox as reference (notice kept for any code adapted). Every result is re-read before it counts; anything unusual in a file means it is left alone and reported.
- Removing is built (2026-12-31); adding (tags, dates) is still the hard part. Checked with files made by libheif only.
- Needs real HEIC samples from several makers (Samsung, iPhone, Pixel), without private content. None are in the repository yet; the owner can help here.

## 8. Build order

One step = one commit, each with tests first, `scripts/verify.sh` green, screenshots looked at, docs updated.

| # | Step | Proven by |
|---|---|---|
| 1 ✅ | **Apply checks the file is still the same** (§4.1 part 1). Worth having even without batch tools | Test: rename another file onto a path marked "delete"; it must survive |
| 2 ✅ | `:core:batch`: name parts, plan, clashes, pairs | Unit tests: swaps, chains, letter case, 255 bytes, pairs, same second, no date |
| 3 ✅ | Journal, running a rename, undo, resume, session paths (database 6); reading the photos (index, folder, EXIF) | Migration test; stop after each single step, then resume and undo |
| 4 ✅ | Home card, tool list, picker purpose, navigation | UI and screenshot tests, one test through the real route |
| 5 ✅ | Rename screen, progress, result | UI tests; screenshots light, dark, small with large text |
| | *Usable on its own: device check here (still open on 2026-12-29)* | |
| 6 ✅ | JPEG/PNG/WebP cleaner | Unit tests on built files: every block type, progressive JPEG, damaged files, identical picture bytes |
| 7 ✅ | Safe rewrite in place or as copies; location-only; names for copies | Tests on full storage, failed check, modified time |
| 7b ✅ | **HEIC and AVIF: read and remove** (§7.4) | Unit tests on built files; files made by libheif decode to the same pixels. Open: samples from phones |
| 8 ✅ | Remove metadata screen | As 5 |
| | *Usable on its own: device check here (open)* | |
| 9 ✅ | Tags: rules, writing, undo (§6.3) | Other content unchanged byte for byte; ExifTool reads the tags back; undo gives the same file |
| 9a ✅ | Tags: screen (§6.3) | As 5 |
| | *Usable on its own: device check here (open)* | |
| 9b | **HEIC: add tags and dates** (§7.4) | As 7b, and every item's content unchanged after the table is rebuilt |
| 10 | Fix dates: rules, then screen (two commits) | Table of real file-name patterns |
| 11 | Review of the whole, performance figures, docs | `docs/performance.md` entry |

**Place in the roadmap:** the audit of 2026-12-23 puts the first device check before new features, because nothing has run on a phone. Step 1 belongs before that check; the rest can follow it or run in parallel, but adds to what is unproven.

## 9. Decisions for the owner

Answered by the owner on 2026-12-23, Q3 on 2026-12-29.

| # | Question | Recommendation | Owner's answer |
|---|---|---|---|
| Q1 | **What are the tags for?** In the photo itself (other programs on a computer can read them; the file is rewritten), or only inside this app (instant, all formats; needs a tag browser and is lost with the app)? | In the photo | **Inside the photos** |
| Q2 | Remove metadata: cleaned copies by default, or replace the originals? | Copies by default | **The user decides**: both offered, none preselected (how the choice is shown is my reading) |
| Q3 | Add **Fix dates**? | Yes, last | **Yes, it stays** (2026-12-29) |
| Q4 | HEIC in the first version? | No | **Yes, a must** (§7.4) |

My calls, open to change: one home card; Rename first; no regular expressions; RAW + JPEG pairs renamed together; unsupported files reported before the start.

## 10. Not verified

- HEIC from phones: only files made by libheif (one of 1600 × 1200 pixels, one with two pictures) were cleaned; none from an iPhone, a Samsung or a Pixel.
- Motion photos and Samsung's trailer: put together from their published or ExifTool's description, not taken from a phone.
- Steps 9b and 10 are reading of code and documentation only. Steps 1 to 9a are built and tested, but not on a device.
- That a tagged HDR photo still glows and a tagged motion photo still moves on a phone: the map and the video were found again by ExifTool, Pillow and our own reader only.
- That favourites survive a rename on real phones with Android 12+ (read in the current MediaProvider source only; makers and older versions may differ).
- Renaming on a real phone at all: speed per file, an SD card, a killed app. Tested on a computer's disk only.
- Which phone galleries show embedded keywords. Samsung: one user's report. Google Photos: no source found.
- Speed of removing metadata: each photo is read about three times, written once and read again twice, so thousands of photos take a while. To be measured on a phone.
- Whether a replaced original keeps its favourite star: read in MediaProvider's source, the entry for its path can be made anew.
- Products other than ImageToolbox and Aves were judged from their own pages, not used.

## 11. Sources

- ImageToolbox `b0bca90` — `feature/batch-rename`, `feature/delete-exif`, `lib/exif` — https://github.com/T8RIN/ImageToolbox
- Aves `d9cf3ea` — `naming_pattern.dart`, `entry_set.dart`, `metadata_edition.dart`, `MimeTypes.kt` — https://github.com/deckerst/aves
- EXIF Remove — https://f-droid.org/en/packages/si.jakobkreft.exifremove/
- MediaDateFix — https://f-droid.org/en/packages/com.srkovnar.mediadatefix/
- digiKam batch metadata tools — https://docs.digikam.org/en/batch_queue/metadata_tools.html; metadata settings — https://docs.digikam.org/en/setup_application/metadata_settings.html
- XnConvert — https://www.xnview.com/en/xnconvert/
- Bulk Rename Utility — https://www.bulkrenameutility.co.uk/ · Advanced Renamer — https://www.advancedrenamer.com
- `androidx.exifinterface` releases — https://developer.android.com/jetpack/androidx/releases/exifinterface (source read: `saveJpegAttributes`)
- MediaProvider source, `renameForFuse`, `shouldBypassDatabase`, `parseOptionalDateTaken` (read 2026-12-24) — https://android.googlesource.com/platform/packages/providers/MediaProvider/
- ExifTool 13.68 — `Samsung.pm` (trailer), `JPEG.pm`, `MPF.pm`, `QuickTime.pm`, its sample photos — https://exiftool.org
- Motion Photo format — https://developer.android.com/media/platform/motion-photo-format · Ultra HDR — https://developer.android.com/media/platform/hdr-image-format
- MPF, places counted from the list's own head: Skia, `SkJpegMultiPicture.h` — https://skia.googlesource.com/skia/+/HEAD/src/codec/SkJpegMultiPicture.h
- digiKam reads the first list of tags it finds — https://bugs.kde.org/show_bug.cgi?id=481180
- Keywords in XMP and IPTC, which one counts: ExifTool 13.55, `MWG.pm` — https://exiftool.org/TagNames/MWG.html · Windows' places for tags — https://learn.microsoft.com/en-us/windows/win32/wic/-wic-photoprop-system-keywords
- Samsung gallery keywords, a user's report — https://r1.community.samsung.com/t5/discussion/samsung-galaxy-app-meta-data-help-please/m-p/30762088/highlight/true

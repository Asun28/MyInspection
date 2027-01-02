---
id: T2-CAP2-UI-PHOTO-TILE-RULES
title: The photos that the tile of an item shows, also for an item that uses the room photo, and when an empty tile says that a photo is required
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/CaptureReads.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CaptureReadsTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/PhotoTile.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/PhotoTileTest.kt
  - specs/tasks/T2-CAP2-UI-PHOTO-TILE-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep on 281ba58a1 (2027-01-03), android: in production code only CaptureReads.kt makes a CaptureItem, and nothing calls roomPhotoReads. Tests and CameraVerification.kt make a CaptureItem without the new value, so it has a default and they stay as they are."
requirements:
  - R1. Each CaptureItem of a draft shall tell whether its photo is the room photo, also when the room has one.
  - R2. WHEN the photos of a room are read, the tile of an item shall hold each photo of that item in the order of core. For an item that uses the room photo it shall hold each photo of the room itself.
  - R3. WHILE the item has no photo, its tile shall be required only where core reports a missing photo or a missing room photo.
  - R4. IF the photos of a room cannot be read, THEN the tile shall not call an item without a reported gap empty.
  - R5. The words of a photo shall name Room photo for a photo of the room, its source, the time that the photo tells, and Contains tenant belongings for a marked photo.
  - R6. WHILE the photos of a room are not read, or the read belongs to another room, its items shall have no tile. Two bedrooms have items with the same ids.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A rule in :app that decides from a template or a stable id whether an item uses the room photo
  - A type of Android, or a composable function, in PhotoTile.kt
non_goals:
  - "The tile on the screen, its picture, its size, the focus and MEDIA_PREVIEW: T2-CAP2-UI-PHOTO-TILE, with its emulator run. Until then nothing calls these functions"
  - "Which one of several photos a compact tile shows, the words of an optional empty tile, and where a user retakes an older photo. context/DESIGN.md does not say them, so the owner decides before the page card"
  - "The state ARCHIVED, and a photo whose file is gone. RoomPhotoReads opens no file and names no archive state"
acceptance:
  - "A1 [R1] CaptureReadsTest - the kitchen item with the rule ROOM_PANORAMA uses the room photo, and the items of the other two rules do not. After a room photo is stored, its gap is gone and it still uses the room photo (dod)."
  - "A2 [R2] PhotoTileTest - from five photos of a kitchen, the oven gets its two and the item with the room photo gets the two of the room, each in the order of the list. An item with a photo is filled also when its gap was read earlier (dod)."
  - "A3 [R3] PhotoTileTest - an item without a photo is required with a photo gap, and not with only a missing rating or note, also when the room has photos of other items. The item with the room photo is required with the room photo gap, also when another item has a photo (dod)."
  - "A4 [R4] PhotoTileTest - a refused read and a read that throws give Failed for an item without a gap, and a required empty tile for an item with one. The read asks core for the given draft and room (dod)."
  - "A5 [R5] PhotoTileTest - a camera photo of an item reads Camera and its time. A marked import of the room without a time reads Room photo, Imported and Contains tenant belongings (dod)."
  - "A6 [R6] PhotoTileTest - the photos of bedroom 1 fill the tile of its item and give no tile in bedroom 2. Before the first read there is no tile, also for an item with a photo gap (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and stubs: no item uses the room photo, each gap makes a tile required, a failed read throws or reads as empty, the mark is lost, and the room of a read is not checked. One test of CaptureReadsTest and the five of PhotoTileTest fail."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CaptureReadsTest" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CaptureReadsTest and PhotoTileTest pass - the item that uses the room photo, the photos of each tile, the required and the optional empty tile, a failed read, the other bedroom, and the words of a photo. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - the room photo looked for by the id of its item (A2); each item shows the room photos (A2); each item shows each photo of the room (A2); only the first photo (A2); another order (A2); a missing room photo is not required (A3); a missing item photo is not required (A3); each gap makes a tile required (A3); a gap hides a photo (A2); a failed read is empty (A4); a failed read hides a gap (A4); an empty list is a failed read (A3); a read that throws ends the page (A4); draft and room swapped (A4); no label Room photo (A5); each photo is a room photo (A5); the sources swapped (A5); no time (A5); no mark (A5); each photo is marked (A5); no item uses the room photo (A1); only while the room photo is missing (A1); each item with a photo rule uses it (A1); each item without the rule ADVERSE_ONLY uses it (A1); the photos of another room (A6); a read that still runs is empty (A6)
doc_sync: None after merge.
---

# T2-CAP2-UI-PHOTO-TILE-RULES

## Deliverable
The rules of the photo tile of an item card, without a screen (issue #706, screen fix 3).
New: `PhotoTile.kt` and `PhotoTileTest`. Changed: `CaptureItem` in `CaptureReads.kt` gets `usesRoomPhoto`.

## Why
The capture page shows no stored photo. `context/DESIGN.md` gives each item card a photo tile, and an item whose photo is the room photo shows that photo, labelled `Room photo`.
`RoomPhotoReads` lists the photos of a room, and a room photo names no item there. `CaptureItem` shows the item only through its gap `ROOM_PHOTO`. When the room has its photo, that gap is gone, and no read tells which card shows the photo.

## How the page uses it
- After each read of the draft, and after each change of the room, it calls `readPhotos` for the shown room. In this order a photo that core stores in between makes a filled tile, and no photo is missed.
- It shows a new draft only together with the photos that were read after it. With the older photos, an item whose photo was just stored would look optional for a moment.
- `photoTile` gives null until the photos of the shown room are read. The page then shows no state and no photo in the tile.
- `Filled` does not promise that the file of a photo opens. When `smallPhoto` gives nothing, the page shows the words of `Failed`.
- A required empty tile uses the sentence that the card has already, `missing` in `CaptureState.kt`.
- `Failed` uses `Couldn’t load this photo.`, the text of compare mode in `CompareWords.kt`.
- The words of a photo belong to its description, beside the name of the item.

## Decisions
- **Core tells the rule, and the page does not guess it.** `photo_rule` is in the room snapshot that `captureReads` loads, so there is no new query.
- **The value has a default, false.** Only tests and a debug page make a `CaptureItem` without it. A1 holds that core sets it.
- **The tile gives the whole list** and chooses no photo, because the full tiles show each one.
- **A gap of core comes before a failed read.** Core has counted no photo for that item, so the tile is empty and required.
- **A read names its room, `RoomPhotos`.** Bedroom 1 and Bedroom 2 have items with the same ids, and a `StoredPhoto` names no room. Without this check a late read shows a photo of one bedroom as evidence of the other.

## Not proven
- No device run, because no page uses this file.
- The time of an imported photo without a time zone is read in the zone of the device. That is merged behaviour of the import.

## Order
- It needs no open card. It shares no file with T2-CAP2-UI-LAST-SHOT-RULES, whose test makes a `CaptureItem` without the new value.
- T2-CAP2-SVC-ITEM-ABSENT, not registered, adds its own files.
- T2-CAP2-UI-PHOTO-TILE needs this card, and adds `PhotoTile.kt` to the Coverage of the verify-main-screen skill.

## Size estimate
The prototype changes 102 lines by `git diff --numstat` on 281ba58a1, added/deleted: `PhotoTile.kt` 34/0, `PhotoTileTest.kt` 57/0, `CaptureReads.kt` 3/3, `CaptureReadsTest.kt` 4/1. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 (UTC) on 281ba58a1.
- RED: exit 1. The five tests of PhotoTileTest and one of the two of CaptureReadsTest failed on their assertions. The other tests of the package passed.
- GREEN: exit 0 for the tests of the `dod_command` with `:app:lintDebug`.
- Mutants: each of the twenty-six of the hygiene line fails a test. The unchanged copies pass.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `CaptureReadsTest`, `a draft reads its rooms in walk order, and each item with its text, its answer and its gaps` | passes, DoD exit 0, 98 tests, 2027-01-02T14:10Z |
| A2 | `PhotoTileTest`, `an item shows its own photos and an item with the room photo shows those of the room, each in the order of core` | passes, same run |
| A3 | `PhotoTileTest`, `an empty tile is required only where core reports a missing photo` | passes, same run |
| A4 | `PhotoTileTest`, `a failed read calls no tile empty, unless core reports the photo as missing` | passes, same run |
| A5 | `PhotoTileTest`, `a photo says that it is one of the room, its source, its time and its mark` | passes, same run |
| A6 | `PhotoTileTest`, `the photos of one bedroom give no tile in the other, also while its own read still runs` | passes, same run |
| A7 | the `dod_command` on the test commit e7d023d10, 2027-01-02T14:07Z | exit 1: 98 tests, 6 failed, the five of `PhotoTileTest` and the one of `CaptureReadsTest` of A1, each on an assertion |

- Mutants: each of the twenty-six of the hygiene line fails a test of the item that it names. The controls are green.
- Guard sweep, ten more faulty copies, each fails. A3: a missing note makes a tile required, a tile without a photo is filled. A6: a failed or an empty read of another room counts. A4: a read names the draft, a read that throws is an empty room. A5: only a camera photo tells its time, only a room photo shows its mark. A2: an item with the room photo shows all photos, an item also shows the room photos.
- After the test commit, two tests got more cases and lost none. A6: a read of bedroom 1 that failed or found no photo. A5: a marked import of an item, with its time.
- Scratch tests on real SQLite, not committed, ran 1500 random sequences on three properties with two bedrooms each. They mixed item and room photos, retakes, marks, ratings with `Not applicable`, suppressed items, finished and discarded inspections, and refused and failed reads. Each tile of each draft read was compared with each photo read, also old ones and those of other rooms. No tile differed from a separate model of what was stored.
- Size by `git diff --numstat origin/master`, without the card file: 104 lines, `PhotoTile.kt` 34, `PhotoTileTest.kt` 59, `CaptureReads.kt` 6 and `CaptureReadsTest.kt` 5. Budget 120.

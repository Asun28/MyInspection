---
id: T2-CAP2-SVC-ROOM-PHOTOS
title: Core lists the stored photos of a room of a draft, each with its id, item, path, source, time and tenant-belongings mark
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RoomPhotoReads.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RoomPhotoReadsTest.kt
  - specs/tasks/T2-CAP2-SVC-ROOM-PHOTOS.md
plan_ref: plans/capture-2.md
sweep: "git grep on 0851e403a (2027-01-02) under android for photoQueries and photoId: selectByRoomInstance gives the rows of a room, and only code inside :core calls it. Two public calls give :app the id of one photo. PhotoRun gives it once, as the answer to a save. History.pane gives one photo, for compare mode. The PDF writer of the exports gets the photos of a finished inspection, never those of a draft. No call gives the source, the time or all photos of a room of a draft."
requirements:
  - R1. WHEN a page asks for a room of an active draft, core shall give each active photo of that room with its id, path, source, capture time and mark.
  - R2. Each photo shall name the stable id of its item, also when its row names only the item row. A photo of the room itself shall name no item.
  - R3. The photos shall come by creation time, then by id.
  - R4. WHEN a photo was replaced or removed, the next read shall not give it.
  - R5. IF the file of a photo is gone, THEN core shall still give the photo, because core opens no file here.
  - R6. IF the photo does not tell its capture time, THEN the time shall be null and not the creation time.
  - R7. IF the draft recheck of a room save refuses the inspection or the room, THEN core shall give null and not an empty list.
forbid:
  - A change to an existing file, to a schema or query file, or to context/DESIGN.md, or a new dependency
  - A write, or a read of a file
  - A database, driver, query, file or path type in a public member of RoomPhotoReads.kt
non_goals:
  - "The photo tile, the preview and Retake on the capture page: T2-CAP2-UI-PHOTO-TILE, not registered"
  - "The member of AppServices and the surface tests: the page card adds them with the first caller, as T2-CAP2-UI-CAPTURE-ROOMS did"
  - "The photos of a finished inspection"
  - "The archived state of a photo: no code of the app archives a photo yet"
  - "A change of the mark of a stored photo, which needs a new query"
acceptance:
  - "A1 [R1][R2][R3][R6] RoomPhotoReadsTest, on real SQLite - three photos of the kitchen come by creation time, then id, each compared in full. The order of their ids, of their capture times and of the database each differ from it. One has no capture time, one has the mark, and one is a photo of the room (dod)."
  - "A2 [R1][R2] RoomPhotoReadsTest, on real SQLite - both bedrooms have the same item. Each gives only its own photo, and a bedroom without a photo gives an empty list. A photo that names only the item row names the item (dod)."
  - "A3 [R4][R5] RoomPhotoReadsTest, on real SQLite - after a retake the same reader gives the new photo with the item and the mark of the old one, and the old one is gone. No photo of the test has a file, and the new one is recorded as archived. Both photos of the room are in the list (dod)."
  - "A4 [R7] RoomPhotoReadsTest, on real SQLite - a room of another inspection, a finished inspection with a photo and a discarded draft each give null. Before the discard the draft gives its photo (dod)."
  - "A5 The recheck and the queries run in one transaction, and the file holds no write (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a reader that gives null. The four new tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.RoomPhotoReadsTest" --tests "nz.myinspection.core.application.CommandSurfaceTest" --tests "nz.myinspection.core.application.CaptureReadsTest"
dod_exit: 0
dod_assert: RoomPhotoReadsTest passes - a room of an active draft gives its active photos in order with every field. A finished inspection, a discarded draft and a room of another inspection give null. The other named tests pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - the order of the database, of the ids, of the creation time alone or of the capture time, or newest first (A1); the item row is ignored (A2); the creation time stands in for the capture time (A1); the source is fixed (A1); the item or the path is lost (A1); no photo or each photo is marked (A1); only photos of items (A1); one photo for each item (A1); the photos of each room (A2); the first answer is kept (A3); a photo without a file is left out (A3); an archived photo is left out (A3); no recheck, or a recheck without the room (A4); a finished inspection or a discarded draft is read (A4); a refusal reads as no photo (A4)
doc_sync: None after merge.
---

# T2-CAP2-SVC-ROOM-PHOTOS

## Deliverable
The read behind the photo tile of the capture page (issue #706, screen fix 3, open item W9 of the plan).
New: `RoomPhotoReads` with `StoredPhoto`, and its test.

## Why
`context/DESIGN.md`, "Inspection item card": "Every card state shows the photo of the item". "A filled tile opens `MEDIA_PREVIEW`."
The capture page offers its photo buttons only while core reports a missing photo. After the save the buttons go, and nothing shows the photo.
`smallPhoto`, `CameraPhotos.save` with `replaces`, and `PhotoRun.replace` take the id of a stored photo. No read gives that id to a page.
The plan says so in W9: one read covers the capture page, "except the photos of an item, which the photo tile card adds".

## Rules and their sources
| Case | Rule | Source |
|---|---|---|
| Order | Creation time, then id | `ComparePanes`: a pane names the first photo in this order. So the first photo of an item here is the one that a later inspection shows |
| Replaced or removed photo | Not in the list | `context/DESIGN.md`: "the replaced photo leaves the draft in the same core operation". `selectByRoomInstance` gives active rows only |
| File is gone | In the list | `context/DESIGN.md`: a tile has the state `FAILED`. `smallPhoto` then gives nothing, and the page still has the id for a retake |
| No capture time | Null | `Photo.sq` keeps the capture time apart from the other times. The recorder stores none for an import without one |
| Finished inspection | Null | `CaptureReads.draft` gives none either, and core refuses a retake there |
| Discarded draft | Null | The same recheck |
| Room of another inspection | Null | `recheckDraft` with the room, as in a room save |

## Decisions
- **Null and an empty list differ.** An empty list says that the room has no photo. The page must not say that when core refused the read.
- **A new file and no new member of `CaptureReads`.** The draft read runs after each save, and the page needs the photos of the open room only.
- **`hasTenantBelongings`** has the name and the meaning that T2-CAP2-SVC-PANE-MARK gives the mark in `EarlierPane`.

## Not proven
- No device run, because no page calls the read. The page card runs it on the emulator.
- The filter for removed photos is in the frozen query. No mutant changes that query. The retake test fails when the old photo stays in the list, and `PhotoReplaceTest` tests the same query.

## Order
- It needs no other open card and changes no existing file, so it runs beside every other card.
- T2-CAP2-UI-PHOTO-TILE needs it. Two points are open for that card:
  - After the room photo is stored, no read tells which item uses the room photo. The page can show the photo at the top of the room. For the tile of that item, `CaptureItem` needs the photo rule.
  - `context/DESIGN.md` describes `Retake` for the last photo of the camera only. It does not say where a user retakes an older photo.

## Size estimate
The prototype adds 99 lines: `RoomPhotoReads.kt` 31, `RoomPhotoReadsTest.kt` 68, by `git diff --numstat` on 0851e403a. The budget is 120 lines, the limit of the plan, the card file not counted. So a review repair has 21 lines.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 0851e403a, in one worktree with the prototype.
- RED: exit 1. The four new tests failed on their assertions. The other named tests passed.
- GREEN: exit 0 for the named tests, for all tests of `core.application` and of the photo classes of `core.media`, for `:app:compileDebugKotlin` and for `:app:lintDebug`.
- Mutants: each of the hygiene line fails a test, 23 in all. The unchanged copy passes.

## Attempt evidence
Base 08e418c63. RED commit 56c23f3f0 (the test and a reader that gives null). Code commits e9ec23ae9 and bbf4713ce. All runs 2027-01-02.
- T1 `a room gives its photos by creation time then id, each with its item, path, source, time and mark`
- T2 `a photo of one bedroom is not in the other, and a photo that names only the row of its item has the item`
- T3 `a retake takes the place of the old photo, and a photo whose file is gone stays`
- T4 `only a room of an active draft gives photos`

| Item | Proof | Result |
|---|---|---|
| A1 | T1 | pass |
| A2 | T2 | pass |
| A3 | T3 | pass |
| A4 | T4 | pass |
| A5 | Read of the diff: one `transactionWithResult` holds `recheckDraft` and both queries. The file calls only `recheckDraft`, `selectByRoomInstance` and `selectById`, and none of them writes | for the reviewer |
| A6 | One run of the `dod_command` on 56c23f3f0, 12:05:34Z to 12:07:41Z: exit 1, 8 tests, 4 failed | T1, T2, T3 and T4 fail on their assertions, the other 4 pass |

Each of the four RED assertions expected a list and found `null`. T2 expected an empty list, the other three a list with photos.
GREEN on e9ec23ae9, 12:08:06Z to 12:08:42Z: exit 0, 8 tests, 0 failed. The timestamps in the reports of both runs are after the start of their run. bbf4713ce changes one comment.

Guard sweep on bbf4713ce, one Gradle run. The unchanged copy passes its 4 tests, and each of the 25 changed copies fails:

| Loosened form | Failing test |
|---|---|
| Order: of the database, by id alone, by creation time alone, by capture time, newest first, id descending | T1 each of the six, T3 also the first two, capture time and newest first |
| The item row is ignored | T2 |
| The item is lost | T1, T2, T3 |
| The creation time, or zero, stands in for a missing capture time | T1 |
| The source is fixed | T1, T3 |
| The path is lost | each test |
| No photo is marked | T1, T3 |
| Each photo is marked | each test |
| Only photos of items | T1, T3, T4 |
| One photo for each item | T1 |
| The photos of each room | T2 |
| The first answer is kept | T2, T3 |
| A photo without a file is left out | each test |
| An archived photo is left out | T3 |
| No recheck, or a recheck without the room | T4 |
| A finished inspection is read, or a discarded draft is read | T4 |
| A refusal reads as no photo | T4 |

Size: 100 changed lines outside this file, budget 120.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

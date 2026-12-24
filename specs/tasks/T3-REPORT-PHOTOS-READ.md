---
id: T3-REPORT-PHOTOS-READ
title: ReportPhotos reads the photos of one room as the report model, under the room and under each item
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportPhotos.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportPhotosTest.kt
  - specs/tasks/T3-REPORT-PHOTOS-READ.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. ReportPhotos shall put a photo under the item that its inspection_item_id names, and a photo without one under its room, each group in id order.
  - R2. ReportPhotos shall give each photo of a report a reference of its own in the form room.item.number, with R in place of the item for a photo of the room.
  - R3. ReportPhotos shall give each photo the content hash, source, EXIF time, privacy flag and capture time of its row.
forbid:
  - A write to the database
  - A filter by audience or privacy: ReportContentProjector owns it
  - A change to a frozen path
non_goals:
  - "The order and the names of the rooms and items (T3-REPORT-ROOMS-READ)"
  - "A photo of an item that was suppressed after the photo: the row names no rated item, and ReportContentProjector refuses the report. No product code suppresses an item yet"
  - "A photo whose item the caller does not name: it is not returned, and ReportContentProjector then refuses the report"
acceptance:
  - "A1 [R1][R2] ReportPhotosTest - two photos of a room and two of its second item, inserted in reverse id order, read b as 3.R.01, d as 3.R.02, a as 3.2.01 and c as 3.2.02; an item without a photo has an empty list (dod)."
  - "A2 [R3] ReportPhotosTest - a private item photo and an imported room photo equal the full ReportPhoto of their rows, and only the second is a room-level photo (dod)."
  - "A3 RED first - the test commit holds a stub that returns no photo. The DoD exits 1, and both tests fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportPhotosTest"
dod_exit: 0
dod_assert: ReportPhotosTest passes on real SQLite in memory. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the photos come in reverse id order (A1); an item photo also stands under the room (A1); the item number starts at 0 (A1); the privacy flag is always false (A2); the capture time is the EXIF time (A2); each photo is a room-level photo (A2)
doc_sync: None after merge.
---

# T3-REPORT-PHOTOS-READ

## Deliverable
The report model of the photos of one room: `ReportPhoto` values under the room and under each item.

## Why
No product code builds a `ReportPhoto` from the database. Only tests and a debug fixture build one by hand.

## Design notes
- `ReportPhotos` is internal, and its caller holds the transaction.
- The caller gives the number of the room and the ids of its items in print order. The references follow from both.
- The class returns private photos with their flag. The projector removes them for each audience.
- A room-level photo has neither an item id nor a stable id, as `InspectionSnapshotAssembler` has it. The projector compares both sides.

## Order
- Needs no other card and shares no file with one. T3-REPORT-ROOMS-READ needs it.

## Size estimate
A prototype changes 79 lines: `ReportPhotos.kt` 30 and `ReportPhotosTest.kt` 49. It was not compiled or run.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportPhotosTest passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportPhotosTest`: `room photos and item photos keep their own place and count, in the order of their ids` | Pass. Mutants M1 to M4, M10 and M11 fail it. |
| A2 | `ReportPhotosTest`: `a photo keeps the values of its row, and only a photo of the room itself is a room-level photo` | Pass. Mutants M5 to M9 fail it. |
| A3 | The `dod_command` on the test commit 510623e2, which holds the stub | Exit 1, 2 tests, 2 failed, each on an assertion; the messages are below. |

Messages of the RED run:
- A1: `java.lang.AssertionError: expected [[(b, 3.R.01), (d, 3.R.02)]] but found [[]]`
- A2: `java.lang.AssertionError: did not expect to find [[ReportPhoto(id=p, snapshot=PhotoSnapshot(contentHash=h-p, source=CAMERA, exifTimeMs=5, isRoomLevel=false), privacy=true, reference=1.1.01, capturedAt=7)]] but found [null]`

The `dod_command` with the implementation (4a47aeed): exit 0, 2 tests, 0 failed, 0 skipped.

Mutants M1 to M11 ran in one Gradle run beside an unchanged copy that passed:
- A1: M1 reverse id order; M2 no sort; M3 an item photo also stands under the room; M4 the item number starts at 0; M10 each item gets all photos; M11 no zero padding.
- A2: M5 the privacy flag is always false; M6 the capture time is the EXIF time; M7 each photo is a room-level photo; M8 the room-level flag ignores the stable id; M9 it ignores the item id.

In the A1 test the content hashes follow the insert order. The query reads through an index on the hash, so hashes in id order would hide a missing sort.
The A2 test also holds a photo of an item without a rating. It stands under the room and is not a room-level photo, so `ReportContentProjector` refuses a report with it, as the non-goals say.

Changed lines without the card file: 87 (`ReportPhotos.kt` 30 added, `ReportPhotosTest.kt` 57 added). The budget is 120.

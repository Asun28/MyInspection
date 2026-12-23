---
id: T2-PHOTO-EXIF-TIME-GUARD
title: The photo recorder stores an EXIF time of 0 or less as no capture time
status: todo
superseded_by: T3-IMPORT-PANORAMA-EXIF-TIME
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoAssociation.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoAssociationRecorderTest.kt
  - specs/tasks/T2-PHOTO-EXIF-TIME-GUARD.md
requirements:
  - R1. IF exifTimeMs is 0 or less, THEN PhotoAssociationRecorder.record shall store the photo with exif_time_ms NULL, for a target with a stable item id and for each other target.
  - R2. WHEN exifTimeMs is greater than 0, PhotoAssociationRecorder.record shall store it unchanged.
forbid:
  - A change to the capture time check of ReportContentProjector
non_goals:
  - "Rows that exist already: this card prevents new records only"
  - "A capture time that is positive and wrong"
acceptance:
  - "A1 [R1][R2] PhotoAssociationRecorderTest - for a room photo and for an item photo, the EXIF times -43190000, 0 and 1 are stored as NULL, NULL and 1 (dod)."
  - "A2 PhotoAssociationRecorderTest keeps every other assertion, and ReportComposerPaginationTest still rejects a snapshot with an EXIF time of 0 (dod)."
  - "A3 RED first - with the new test on the base of this card, the DoD exits 1 and reads -43190000 and 0 for both targets; Attempt evidence holds the exit code and the message."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest" --tests "nz.myinspection.core.report.ReportComposerPaginationTest"
dod_exit: 0
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail A1 - 0 is kept; 1 is dropped; the item photo insert takes the raw value; the other insert takes the raw value
doc_sync: None after merge.
---

# T2-PHOTO-EXIF-TIME-GUARD

## Deliverable
`PhotoAssociationRecorder` never stores an EXIF time that the report projection rejects (issue #759).

## Why
`ReportContentProjector` rejects a report snapshot that holds a photo with an EXIF time of 0 or less. That check is a tested contract.
The recorder stores such a value without a check, and a finalized inspection keeps it.

## Design notes
- NULL is the present value for a photo with no capture time. The projection then uses `ReportPhoto.capturedAt`.
- The limit is 0, not the year: a positive time in 1970 stays.
- `PhotoReplacer` records through the same function, and the report import writes NULL itself. Neither changes.

## Size estimate
The prototype on 043542c2 changes 26 lines by `git diff --numstat`: `PhotoAssociation.kt` 6, its test 20.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of both classes passes.

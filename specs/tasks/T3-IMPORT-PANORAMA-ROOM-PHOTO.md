---
id: T3-IMPORT-PANORAMA-ROOM-PHOTO
title: The report import stores a photo on a ROOM_PANORAMA item as the room photo of its room
status: todo
superseded_by: T3-IMPORT-PANORAMA-EXIF-TIME
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftWriter.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftHistoryTest.kt
  - plans/report-import-commit.md
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T3-IMPORT-PANORAMA-ROOM-PHOTO.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN the target of an imported photo is a ROOM_PANORAMA item of the plan's template version, ImportDraftWriter shall store the photo with no item id and no stable id.
  - R2. ImportDraftWriter shall store each other photo with the item id of its target, and each photo with its reviewed privacy flag.
  - R3. plans/report-import-commit.md and docs/DATABASE-DESIGN.md shall state that a photo on a ROOM_PANORAMA item is stored as the room photo, with no item id.
non_goals:
  - "A photo on a target with no status: the plan still refuses it"
  - "The import screens (T3-REPORT-IMPORT-UI)"
acceptance:
  - "A1 [R1][R2] ImportDraftHistoryTest - a draft with its imported photo on a ROOM_PANORAMA item finalizes when all items are rated. The photo row has no item id, no stable id and privacy flag 1 (dod)."
  - "A2 [R1] ImportDraftHistoryTest - in a later inspection, the room pane and the pane of the ROOM_PANORAMA item both read READY and name the imported photo (dod)."
  - "A3 [R2] ImportDraftWriterTest is unchanged and passes: a photo on another item names that item (dod)."
  - "A4 [R3] Both documents state the rule (reviewer-verified against the diff)."
  - "A5 RED first - with the new tests on the base of this card, the DoD exits 1. Finalize reads RejectedIncomplete and both panes read NO_PHOTO; Attempt evidence holds the exit code and both messages."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportDraftHistoryTest" --tests "nz.myinspection.core.report.importing.commit.ImportDraftWriterTest"
dod_exit: 0
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - every photo keeps its item (A1, A2); every photo loses its item (A3)
doc_sync: None after merge. This card updates both documents.
---

# T3-IMPORT-PANORAMA-ROOM-PHOTO

## Deliverable
An imported panorama counts as the photo of its room, in finalize and in compare mode (issue #757).

## Why
Finalize and compare mode accept only a photo with no item id for a `ROOM_PANORAMA` item. The import gives each photo the item id of its target.

## Design notes
- The writer reads the photo rule from the template version of the plan, inside its transaction.
- The writer still looks up the rated item first, so a photo on an unrated target still fails.
- This rule replaces R2 of T3-IMPORT-COMMIT-DRAFT-TX for `ROOM_PANORAMA` items only.

## Order
- It merges before T3-REPORT-IMPORT-UI.
- T2-NOTICE-CORRECTION-SCHEMA, T2-NOTICE-CORRECTION-CORE and T2-CAP2-DB-JOURNAL-MODE change other lines of `docs/DATABASE-DESIGN.md`. The order is free.

## Size estimate
The prototype on 043542c2 changes 36 lines by `git diff --numstat`: `ImportDraftWriter.kt` 5, its test 27, the two documents 4.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of both classes passes.

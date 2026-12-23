---
id: T3-IMPORT-PANORAMA-EXIF-TIME
title: The report import stores a photo on a ROOM_PANORAMA item as the room photo, and the photo recorder stores an EXIF time of 0 or less as no capture time
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftWriter.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftHistoryTest.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoAssociation.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoAssociationRecorderTest.kt
  - specs/tasks/T3-IMPORT-PANORAMA-EXIF-TIME.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN the target of an imported photo is a ROOM_PANORAMA item of the plan's template version, ImportDraftWriter shall store the photo with no item id and no stable id.
  - R2. ImportDraftWriter shall store each other photo with the item id of its target, and each photo with its reviewed privacy flag.
  - R3. IF exifTimeMs is 0 or less, THEN PhotoAssociationRecorder.record shall store the photo with exif_time_ms NULL, for a target with a stable item id and for each other target.
  - R4. WHEN exifTimeMs is greater than 0, PhotoAssociationRecorder.record shall store it unchanged.
forbid:
  - A change to the capture time check of ReportContentProjector
  - A schema change, a migration, a change to a stored row, or a change to docs/DATABASE-DESIGN.md
non_goals:
  - "A photo on a target with no status: the plan still refuses it"
  - "The import screens (T3-REPORT-IMPORT-UI)"
  - "Rows that exist already: this card changes new records only"
  - "A capture time that is positive and wrong"
acceptance:
  - "A1 [R1][R2] ImportDraftHistoryTest - a draft with its imported photo on a ROOM_PANORAMA item finalizes when all items are rated. The photo row has no item id, no stable id and privacy flag 1 (dod)."
  - "A2 [R1] ImportDraftHistoryTest - in a later inspection, the room pane and the pane of the ROOM_PANORAMA item both read READY and name the imported photo (dod)."
  - "A3 [R2] ImportDraftWriterTest is unchanged and passes: a photo on another item names that item (dod)."
  - "A4 [R3][R4] PhotoAssociationRecorderTest - for a room photo and for an item photo, the EXIF times -43190000, 0 and 1 are stored as NULL, NULL and 1 (dod)."
  - "A5 PhotoAssociationRecorderTest keeps every other assertion, and ReportComposerPaginationTest still rejects a snapshot with an EXIF time of 0 (dod)."
  - "A6 [R1][R3] RED first, one run - on a commit that holds only the new tests, the DoD compiles and exits 1, and the tests of A1, A2 and A4 fail on their assertions. Finalize reads RejectedIncomplete. Both panes read NO_PHOTO. The EXIF times read -43190000 and 0 for both targets. Attempt evidence holds the exit code and the three messages."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportDraftHistoryTest" --tests "nz.myinspection.core.report.importing.commit.ImportDraftWriterTest" --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest" --tests "nz.myinspection.core.report.ReportComposerPaginationTest"
dod_exit: 0
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail the test of its own part. Import - every photo keeps its item (A1, A2); every photo loses its item (A3). EXIF time, each against A4 - 0 is kept; 1 is dropped; the item photo insert takes the raw value; the other insert takes the raw value.
doc_sync: "The registration commit adds the rule to plans/report-import-commit.md. A separate documentation commit adds the sentence of section Document line to docs/DATABASE-DESIGN.md after both code cards merge. This card closes independently."
---

# T3-IMPORT-PANORAMA-EXIF-TIME

## Deliverable
Does the code of two issues about the photo rows of `:core`. Each has its own requirements, tests and mutants. #759 closes with this card, #757 after its document line.
| Issue | Result | Requirements | Acceptance |
|---|---|---|---|
| #757 | An imported panorama counts as the photo of its room, in finalize and in compare mode | R1, R2 | A1 to A3, A6 |
| #759 | `PhotoAssociationRecorder` never stores an EXIF time that the report projection rejects | R3, R4 | A4 to A6 |

This card takes the place of T3-IMPORT-PANORAMA-ROOM-PHOTO and T2-PHOTO-EXIF-TIME-GUARD, which did not start. Their tests and mutants are here unchanged. The two document lines of the first card move out of the code change; see section Document line.

## Why
- **#757:** finalize and compare mode accept only a photo with no item id for a `ROOM_PANORAMA` item. The import gives each photo the item id of its target.
- **#759:** `ReportContentProjector` rejects a report snapshot that holds a photo with an EXIF time of 0 or less. That check is a tested contract. The recorder stores such a value without a check, and a finalized inspection keeps it.

## Design notes
- The writer reads the photo rule from the template version of the plan, inside its transaction.
- The writer still looks up the rated item first, so a photo on an unrated target still fails.
- R1 replaces only the target-item association clause of R2 of T3-IMPORT-COMMIT-DRAFT-TX for `ROOM_PANORAMA` items. The source SHA-256, reviewed privacy flag and derived photo path remain unchanged.
- NULL is the present value for a photo with no capture time. The projection then uses `ReportPhoto.capturedAt`.
- The limit is 0, not the year: a positive time in 1970 stays.
- `PhotoReplacer` records through the same function, and the report import writes NULL itself. Neither changes.
- No signature changes, so the test commit needs no stub.

## Document line
Issue #757 also asks for the rule in two documents:
- `plans/report-import-commit.md`: the registration commit of this card adds it.
- `docs/DATABASE-DESIGN.md`: a separate documentation commit adds the following sentence after this card and T2-CAP2-DB-JOURNAL-MODE have merged. It goes to the end of the line that starts with "Each imported photo row stores":

> A photo on a `ROOM_PANORAMA` item is stored as a room photo: `inspection_item_id` and `item_stable_id` are NULL.

The reviewer verifies the rule in both documents against the registration and documentation diffs. Issue #757 closes only after that verification. Neither the group card nor #759 waits for the documentation commit.

## Order
- It merges before T3-REPORT-IMPORT-UI.
- It shares no file with a card that runs or is ready, so it can run beside T2-CAP2-DB-JOURNAL-MODE.

## Size estimate
The prototype on fce3f67d changes 58 lines by `git diff --numstat`: `ImportDraftWriter.kt` 5 and its test 27, `PhotoAssociation.kt` 6 and its test 20.

## Drafting evidence
- The exact `dod_command` exited 0 on fce3f67d with both prototypes, in 209 s, with 63 tests in the four classes.
- RED and the mutants ran on 043542c2 for the two earlier cards, with the same code and tests. The commits since then change none of the four Kotlin files. On the base the tests of A1, A2 and A4 compiled and failed on their assertions, with the messages of A6. The test of A4 did so in a run of its own: its first form threw in the fixture and was corrected. Each of the six mutants failed its test.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of the four classes passes.

## Attempt evidence
RED ran on commit add6bded, which holds only the new tests. GREEN and the mutants ran on commit 7362b42e. The base is 059d8eae. All runs were on Windows with the exact `dod_command`, except the mutants.

| Item | Proof | Result |
|---|---|---|
| A1 | ImportDraftHistoryTest: `an imported photo on a ROOM_PANORAMA item is the room photo that finalize requires` | RED, then passes |
| A2 | ImportDraftHistoryTest: `both compare panes of a later inspection name the imported photo of a ROOM_PANORAMA item` | RED, then passes |
| A3 | `git diff origin/master -- <ImportDraftWriterTest.kt>` is empty; its 4 tests | Passes |
| A4 | PhotoAssociationRecorderTest: `an EXIF time of 0 or less is stored as no capture time, for a room photo and for an item photo` | RED, then passes |
| A5 | The diff of PhotoAssociationRecorderTest only adds lines (23 tests); ReportComposerPaginationTest is unchanged (32 tests) | Passes |
| A6 | One run of the DoD on add6bded: it compiled, 63 tests ran, 3 failed | Exit 1 |

The three messages of the RED run:
- A1: `Expected value to be of type <...FinalizeOutcome$Finalized>, actual <class ...FinalizeOutcome$RejectedIncomplete>`.
- A2: `room pane, item pane expected [[EarlierPane(outcome=READY, photoId=photo-import-1, ...), ...]] but found [[EarlierPane(outcome=NO_PHOTO, ...), EarlierPane(outcome=NO_PHOTO, ...)]]`.
- A4: `room photo, item photo expected [[[null, null, 1], [null, null, 1]]] but found [[[-43190000, 0, 1], [-43190000, 0, 1]]]`.

The DoD on 7362b42e exited 0 with 63 tests: 4, 4, 23 and 32.

Guard sweep: each mutant ran on a copy of its file in one Gradle run, and the unchanged copies passed.

| Mutant | Failing test |
|---|---|
| Every photo keeps its item | A1 and A2 |
| Every photo loses its item | A3: `write creates a routine draft with the rated item, the imported photo row and the receipt` |
| The privacy flag is always 0 (added to the list of the card) | A1 and A3 |
| EXIF time 0 is kept | A4 |
| EXIF time 1 is dropped | A4 |
| The item photo insert takes the raw value | A4 |
| The other insert takes the raw value | A4 |

---
id: T2-CAP2-ROOM-LOOKUP
title: setItemStatus finds the existing answer with the active-row point query, so a room save reads one inspection_item row per resaved answer
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-RUN-SAVE, T2-CAP2-COMPARE-PANES, T2-CAP2-DRAFT-CLEANUP, T2-CAP2-PHOTO-REPLACE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/RoomLookupCostTest.kt
  - specs/tasks/T2-CAP2-ROOM-LOOKUP.md
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "setItemStatus lists every active inspection_item row of the inspection and searches the list in Kotlin to find one answer. A room save calls it once per answer."
  same_class: "git grep of inspectionItemQueries.selectByInspection( in android main on 4d3959a7 finds four reads. loadRoomSnapshots and CompletenessPort.kt use every row they read. ImportDraftWriter reads its item map once, which #606 leaves out. Only setItemStatus reads the list to find one row."
requirements:
  - R1. WHEN RoomSaver saves an answer whose inspection_item row exists, setItemStatus shall read only that row to find it.
  - R2. WHEN RoomSaver saves an answer that has no inspection_item row, setItemStatus shall read no inspection_item row to find it.
  - R3. setItemStatus shall write the same rows and photo links and raise the same failures as on the base of this card, for RoomSaveUseCase, ImportDraftWriter and every other caller.
forbid:
  - A change to a frozen path, including every query file under android/core/src/main/sqldelight/
  - A new dependency
  - A change to the parameters, writes or failures of InspectionRepository.setItemStatus, which RoomSaveUseCase, ImportDraftWriter and T2-CAP2-RUN-SAVE call
non_goals:
  - "Option B of issue #606: one batched read of the answers of a room per save"
  - "The check_item_def lookup of setItemStatus, which still reads every def of the template version per answer; the frozen SQL has no point query for it"
  - "The item id map that ImportDraftWriter reads after its setItemStatus calls"
  - "The override reads of a snapshot (#607), walk progress (#608, T2-CAP2-PROGRESS-PHOTOS), the missing-evidence list (#611) and the previous-inspection lookup (#617)"
  - "A claim of end-to-end save speed; that needs a full room save timed on the same device"
acceptance:
  - "A1 [R1][R2] RoomLookupCostTest - on Routine v2 with one instance per room, the first save of all 92 answers reads 0 inspection_item rows, and the resave of the 18 GENERAL answers reads 18 (dod)."
  - "A2 [R3] InspectionRepositoryTest, ItemPhotoBeforeRatingTest, RoomSaveUseCaseTest, CommandSharedTxTest and ImportDraftWriterTest pass unchanged in the same Gradle run (dod)."
  - "A3 RED first - with the new test on the base of this card, the DoD exits 1 on the RoomLookupCostTest assertion; the exit code and the assertion message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.RoomLookupCostTest" --tests "nz.myinspection.core.application.RoomSaveUseCaseTest" --tests "nz.myinspection.core.application.CommandSharedTxTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.capture.ItemPhotoBeforeRatingTest" --tests "nz.myinspection.core.report.importing.commit.ImportDraftWriterTest"
dod_exit: 0
dod_assert: RoomLookupCostTest passes on real SQLite - a first Routine v2 save reads no inspection_item row, and a GENERAL resave reads one row per answer. The five other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 87
hygiene: R4 mutants, each must fail a named test - the broad read is restored (A1); the point query swaps the room instance id and the stable id (A1, A2); the row counter of the test is blind to a one-row result (A1); the lookup ignores the room instance (A1, A2)
doc_sync: None after merge.
---

# T2-CAP2-ROOM-LOOKUP

## Deliverable
A room save reads one `inspection_item` row for each answer it resaves, and none for a first answer.
`setItemStatus` finds the existing answer with `selectActiveByRoomAndStableId(...).executeAsOneOrNull()`.
New: `RoomLookupCostTest`. This card fixes issue #606 with its option A.

## Why
Issue #606: re-saving the 18 GENERAL answers of Routine v2 reads 1,656 rows to find 18.
`setItemStatus` (`InspectionRepository.kt:266-267` on 4d3959a7) lists the whole inspection for each answer and searches in Kotlin.
The first pass over all 92 answers reads 4,186 rows.
`InspectionItem.sq` already has `selectActiveByRoomAndStableId` (lines 44-50) on the active unique index (line 20).
`setWearOrDamage` in the same file already uses that query.

## Design notes
- The lookup keys stay the inspection, the room instance and the stable id, and active rows only.
- The active unique index allows at most one row, so `executeAsOneOrNull` cannot throw for a second row.
- The update, the `wear_or_damage` reset on a status change, the insert and the pending photo link stay as they are.
- The transaction of `setItemStatus` still joins the outer transaction of a room save or an import.
- T2-CAP2-RUN-SAVE calls `setItemStatus` to rate an item. Its contract does not change, and that card needs no change.
- The test counts the rows of every query whose SQL reads `FROM inspection_item`, through a delegating `SqlDriver`.
- That count is the rows returned to Kotlin. It does not measure SQLite scan work or device time.

## Kept behaviour and its proof
Issue #606 lists the behaviour that must not change. Each item has a test in the DoD:
- Room identity: InspectionRepositoryTest `setWearOrDamage ignores baseline item insertion order` writes one stable id in two bedroom instances.
- Same row on resave: InspectionRepositoryTest `setItemStatus creates the row on first write and updates the same row on the next`.
- Note-only save keeps `wear_or_damage`: InspectionRepositoryTest `an idempotent status write with the same status preserves an existing wear_or_damage classification`.
- Status change clears `wear_or_damage`: InspectionRepositoryTest `reverting status back to the baseline value clears a previously written wear_or_damage`.
- Pending photo link: ItemPhotoBeforeRatingTest `the first rating links the pending photo to the new item row`.
- Invalid-answer rollback and one outer transaction: RoomSaveUseCaseTest and CommandSharedTxTest.
- Import: ImportDraftWriterTest.

## Sequencing
`InspectionRepository.kt` gets one hunk: the existing-answer lookup in `setItemStatus`, lines 266-267 on 4d3959a7.
T2-CAP2-PROGRESS-PHOTOS changes `walkProgress` and its KDoc, lines 448-455. The two hunks do not overlap, and either order merges.
Issues #607, #611 and #617 change the same file later. This card does not fix them.

## Size estimate
A prototype on origin/master 4d3959a7 changes 70 lines: 5 in `InspectionRepository.kt` and 65 in the new test.
The budget of 87 is 1.25 times that count, rounded down. Issue #606 allows at most 149. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the six classes passes.

## Attempt evidence
Card run of 2026-12-19 in the card worktree on origin/master 0f47ac26.
- RED, test only, commit 6e77138b: the DoD exits 1 in 60 s. 83 tests ran, and only RoomLookupCostTest failed: `expected [[0, 18]] but found [[4186, 1656]]`.
- GREEN, commit 1239a31d: the DoD exits 0 in 19 s. RoomLookupCostTest 1/1, RoomSaveUseCaseTest 6/6, CommandSharedTxTest 3/3, InspectionRepositoryTest 65/65, ItemPhotoBeforeRatingTest 4/4, ImportDraftWriterTest 4/4.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | RoomLookupCostTest in the DoD | Pass: a first save of 92 answers reads 0 rows, and the GENERAL resave reads 18 |
| A2 | InspectionRepositoryTest, ItemPhotoBeforeRatingTest, RoomSaveUseCaseTest, CommandSharedTxTest and ImportDraftWriterTest in the same DoD run, files unchanged | Pass: 82/82 |
| A3 | The DoD on commit 6e77138b, the new test on the base | Exit 1, `inspection_item rows read by the first save and the GENERAL resave expected [[0, 18]] but found [[4186, 1656]]` |

Guard sweep of the card run. Each mutant ran alone through the DoD, and its file was restored and compared by SHA-256.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | the broad read is restored | RoomLookupCostTest, `expected [[0, 18]] but found [[4186, 1656]]` (the RED run) |
| M2 | the point query swaps the room instance id and the stable id | RoomLookupCostTest and 4 tests of InspectionRepositoryTest, for example `setItemStatus creates the row on first write and updates the same row on the next`, each on the active unique index |
| M3 | the row counter of the test counts a one-row result as 0 | RoomLookupCostTest, `expected [[0, 18]] but found [[0, 0]]` |
| M4 | the lookup ignores the room instance and takes the first row of the stable id | RoomLookupCostTest, and InspectionRepositoryTest `setWearOrDamage ignores baseline item insertion order` and `restoring a suppressed item during an in-progress draft creates the missing room instance` |

## PR summary

### What
A room save reads only the `inspection_item` rows of the answers it resaves.

### Why / Intent
Issue #606: a GENERAL resave of Routine v2 read 1,656 rows to update 18 answers.

### How / Behaviour
`setItemStatus` finds the existing answer with the point query `selectActiveByRoomAndStableId` on the active unique index. Writes, links and failures do not change.

### System impact
Room save, report import and the later photo run save call `setItemStatus`. Each reads at most one row per answer. No timing on a device is claimed.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`RoomLookupCostTest` counts the rows on real SQLite. Five existing classes pass unchanged. Four mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-ROOM-LOOKUP, plan `plans/capture-2.md`, issue #606.

### Docs
None.

---
id: T2-RESTORED-ITEM-DRAFT-LOOKUP
title: Restoring a suppressed item reads only the active drafts of its own property, so other inspections add no rows to the restore
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/RestoredItemLookupCostTest.kt
  - specs/tasks/T2-RESTORED-ITEM-DRAFT-LOOKUP.md
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "ensureRoomInstancesForRestoredItem lists every active inspection of every property and filters the list in Kotlin. So its read grows with the whole inspection table, not with the drafts of one property."
  same_class: "git grep of inspectionQueries.selectActive() in android main on 5fa96c06 finds two reads. InspectionRepository.kt:426 is this card. NoticeService.kt:199 reads the whole history on purpose, because ComplianceEngine needs it (issue #618)."
requirements:
  - R1. WHEN setItemSuppression restores an item, InspectionRepository shall read only the active DRAFT inspections of that property to find the drafts that need a room.
  - R2. WHEN setItemSuppression restores an item, InspectionRepository shall add the missing planned rooms of that item to each active draft of the property, and to no other inspection, as on the base of this card.
forbid:
  - A change to a frozen path, including every query file under android/core/src/main/sqldelight/
  - A schema change, a new index, a cache or a new dependency
  - A change to the parameters, writes, transaction or failures of InspectionRepository.setItemSuppression
non_goals:
  - "The other reads of the restore: the item definitions, the room instances and the room plan of each draft. They do not grow with other inspections."
  - "The full history read of NoticeService (#618). ComplianceEngine needs every active inspection."
  - "A rule of one active draft per property in InspectionRepository. DraftDiscard.create holds that rule, and the restore keeps handling each draft."
  - "A claim of restore speed. The test counts the rows returned to Kotlin, not SQLite scan work or device time."
acceptance:
  - "A1 [R1] RestoredItemLookupCostTest - each of two rounds restores on a new property with a finalized Routine, a discarded draft and two active drafts. Another property holds a draft and 0, then 999 additional finalized Routines. Each restore makes one inspection read of two rows (dod)."
  - "A2 [R2] RestoredItemLookupCostTest, same test - each active draft gains BEDROOM. The discarded draft and the draft of the other property keep KITCHEN only (dod)."
  - "A3 [R2] InspectionRepositoryTest and SnapshotReadCostTest pass unchanged in the same Gradle run (dod)."
  - "A4 [R2] The transaction of setItemSuppression and the per-draft body of ensureRoomInstancesForRestoredItem do not change (reviewer-verified against the diff)."
  - "A5 RED first - with the new test on the base of this card, the DoD exits 1 on the assertion of RestoredItemLookupCostTest. The exit code and the assertion message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.RestoredItemLookupCostTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.capture.SnapshotReadCostTest"
dod_exit: 0
dod_assert: RestoredItemLookupCostTest passes on real SQLite. The restore makes one inspection read of two rows with 0 and 999 additional finalized rows of another property. It adds the room to each active draft and to no other inspection. The two other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 90
hygiene: R4 mutants, each must fail a named test. M1 the broad read of the base is restored (A1). M2 the read takes the drafts of every property (A1, A3). M3 the read takes every active inspection of the property (A1, A3). M4 the read keeps no draft (A2, A3). M5 the test counter matches no inspection query (A1). M6 the read keeps the first draft only (A2).
doc_sync: None after merge.
---

# T2-RESTORED-ITEM-DRAFT-LOOKUP

## Deliverable
Restoring a suppressed item reads only the active drafts of its own property.
`ensureRoomInstancesForRestoredItem` reads `selectDraftByProperty` in place of `selectActive` and the Kotlin filter.
New: `RestoredItemLookupCostTest`. This card fixes issue #634.

## Why
Issue #634: the restore path lists every active inspection, only to find the drafts of one property.
On origin/master 5fa96c06, `ensureRoomInstancesForRestoredItem` (`InspectionRepository.kt:425-428`) reads `selectActive` and filters property and status in Kotlin.
`setItemSuppression` calls it in its transaction, at line 419, when `suppressed` is false.
With 0 and 999 additional finalized rows, the base reads 4 and 1,006 inspection rows, respectively.
`Inspection.sq` already has `selectDraftByProperty` (lines 51-55). `setRepeatableRoomCount` (line 80), `DraftDiscard` and `ImportLiveCheck` use it.

## Design notes
- The query filters the property, `status = 'DRAFT'` and `deleted_at IS NULL` in SQL. The base read filtered `deleted_at` in SQL and the other two in Kotlin.
- Both queries select every column, so the row type `Inspection` and the per-draft body do not change.
- The new query orders by `scheduled_at` and `id`. The base read had no order.
- Each draft gets its rooms from its own reads, so the order does not change the rooms of any draft.
- `createInspection` does not refuse a second draft. `DraftDiscard.create` does. The test makes two drafts, so processing only the first fails A2.
- The filters are in the frozen query, so no Kotlin mutant can drop one alone. M2 and M3 bring back a broad read without one filter.
- The test counts the rows of each query whose SQL reads `FROM inspection` as a whole word, through a delegating `SqlDriver`, as `PreviousLookupCostTest` does.
- `room_instance` reads do not match. The guarded inserts run through `execute`, not `executeQuery`, so they do not count.

## Kept behaviour and its proof
- A finalized inspection gains no room: InspectionRepositoryTest `restoring an item does not create a room instance for an already-finalized inspection`.
- Another property keeps its rooms and its override: InspectionRepositoryTest `suppression and restoration are scoped to their own property, never leaking to another`, and A2.
- Two bedroom instances and a recordable item: InspectionRepositoryTest `restoring a suppressed item during an in-progress draft creates the missing room instance`.
- The clock of the new rooms: InspectionRepositoryTest `a room instance created by the restore path persists created_at and updated_at from the injected clock`.
- A discarded draft gains no room: A2.

## Sequencing
`InspectionRepository.kt` gets one hunk on 5fa96c06, at lines 426-427.
T2-CAP2-ROOM-LOOKUP (PR 630), T2-CAP2-SNAPSHOT-OVERRIDES (PR 632), T2-CAP2-EVIDENCE-TARGETS (PR 638) and T2-CAP2-PREVIOUS-LOOKUP (PR 641) are merged. Their hunks are in the base.
The only registered todo card that lists this file is T3-REPORT-IMPORT-COMMIT. T3-IMPORT-COMMIT-ANDROID-WIRING supersedes it.
No registered todo card lists the new test. `depends_on` stays empty.

## Size estimate
A prototype on origin/master 5fa96c06 changes 62 lines: 3 in `InspectionRepository.kt` and 59 in the new test.
Issue #634 states no line cap. The budget of 90 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget leaves 28 lines for run records. About 15 lines is the planning estimate.
IF the card PR exceeds 90 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.
## PR summary
### What
Restoring a suppressed item reads only the active drafts of its own property. Issue #634.
### Why / Intent
The restore read every active inspection and filtered it in Kotlin. So its read grew with the whole inspection table.
### How / Behaviour
`ensureRoomInstancesForRestoredItem` reads the existing query `selectDraftByProperty`. The per-draft body and the transaction do not change.
### System impact
Only `InspectionRepository` changes. No query, schema, index or dependency changes.
### Security
No new input, storage or permission.
### Tests and review
New `RestoredItemLookupCostTest` counts the inspection rows of the restore with 0 and 999 other rows. R3 reviews the candidate.
### Risk
Low. The new read orders drafts by date, and each draft gets its rooms from its own reads.
### Ownership
Capture repository, core module.
### Docs
Not applicable.
## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1-A3 | DoD on the GREEN candidate: 3 classes, 69 tests | exit 0, 0 failures |
| A4 | Diff of `InspectionRepository.kt`: one read hunk only | reviewer |
| A5 | DoD on RED commit 825c9694 (test only) | exit 1; A1 assertion: rows read [4] and [1006], expected [2] |
| Guards | Mutants M1-M6 of the hygiene line, M0 identity control | M0 exit 0; M1-M6 exit 1, each failing RestoredItemLookupCostTest; M2-M4 also fail InspectionRepositoryTest |

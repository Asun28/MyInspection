---
id: T2-CAP2-SNAPSHOT-OVERRIDES
title: Each room snapshot reads property_item_override once, and its item filter and room plan share that suppression set
status: todo
depends_on: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/SnapshotReadCostTest.kt
  - specs/tasks/T2-CAP2-SNAPSHOT-OVERRIDES.md
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "activeCheckItemDefs calls suppressedStableIds inside its filter, once per item definition. loadRoomSnapshots then reads the same set again for the room plan."
  same_class: "git grep of suppressedStableIds( and propertyItemOverrideQueries.selectByProperty( in android main on 4e95091c. Only activeCheckItemDefs reads inside a per-definition filter. createInspection and setItemStatus read once per call, and the restore path once per draft. CompletenessPort.kt and ImportLiveCheck.kt read once."
requirements:
  - R1. WHEN walkProgress, missingPhotos, missingNotes or photoRunItems loads room snapshots, InspectionRepository shall read property_item_override once for that call.
  - R2. loadRoomSnapshots shall read the suppression set inside its read transaction and pass that one set to the item filter and to the room plan.
  - R3. WHEN an item is suppressed or restored between two calls, the next snapshot of that property shall show the change, and a snapshot of another property shall not.
  - R4. loadRoomSnapshots shall return the same rooms, room order, items, recorded answers and photo counts as on the base of this card.
forbid:
  - A change to a frozen path, including every query file under android/core/src/main/sqldelight/
  - A schema change or a new dependency
  - A cache of the suppression set, the item definitions or the snapshots across calls
non_goals:
  - "Option B of issue #607: a room plan built from the filtered definition list, which would save the second definition read"
  - "The override reads of createInspection, setItemStatus and the restore path, which read once per call or once per draft"
  - "The item lookup of setItemStatus (#606, T2-CAP2-ROOM-LOOKUP), the photo gaps of walk progress (#608, T2-CAP2-PROGRESS-PHOTOS), the missing-evidence list (#611) and the previous-inspection lookup (#617)"
  - "A claim of snapshot or app speed; that needs full snapshot latency measured on a device"
acceptance:
  - "A1 [R1] SnapshotReadCostTest - on a Routine v2 EVERY_RATED_ITEM draft with two bedrooms, walkProgress, missingPhotos, missingNotes and photoRunItems each read property_item_override once (dod)."
  - "A2 [R3] SnapshotReadCostTest - after a suppression in property A, A reads 91 items and property B 92; after the restore, A reads 92; each call reads the overrides once (dod)."
  - "A3 [R2][R4] SnapshotReadCostTest - the A1 walkProgress lists nine rooms in template order, BEDROOM 1 before BEDROOM 2. It counts 101 items. In a legacy template whose first ATTIC item is suppressed, the undeclared rooms read BEDROOM then ATTIC, as createInspection planned them (dod)."
  - "A4 [R4] InspectionRepositoryTest, PhotoRunItemsTest, PhotoPolicyStoreTest and ItemPhotoBeforeRatingTest pass unchanged in the same Gradle run (dod)."
  - "A5 [R2] loadRoomSnapshots reads the set inside its read transaction (reviewer-verified against the diff)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1 on SnapshotReadCostTest assertions; the exit code and the assertion messages are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.SnapshotReadCostTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.capture.PhotoRunItemsTest" --tests "nz.myinspection.core.capture.PhotoPolicyStoreTest" --tests "nz.myinspection.core.capture.ItemPhotoBeforeRatingTest"
dod_exit: 0
dod_assert: SnapshotReadCostTest passes on real SQLite - each snapshot entry point reads the overrides once, sees each suppression change of its own property only, and keeps the room order. The four other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 148
hygiene: R4 mutants, each must fail a named test - the item filter reads the overrides per definition again (A1-A3); the room plan reads its own set (A1-A3); the item filter ignores the set (A2, A4); the set is cached per property across calls (A1, A2, A4); the test counter matches no override query (A1-A3); the snapshot ignores the room plan (A3, A4); the room plan gets an empty set (A3)
doc_sync: None after merge.
---

# T2-CAP2-SNAPSHOT-OVERRIDES

## Deliverable
Each room snapshot reads `property_item_override` once, down from 93 reads on Routine v2.
`loadRoomSnapshots` reads the suppression set once in its transaction and passes it to `activeCheckItemDefs` and `planRoomInstances`.
New: `SnapshotReadCostTest`. This card fixes issue #607 with its option A.

## Why
Issue #607: each of `walkProgress`, `missingPhotos` and `missingNotes` read the overrides 93 times on Routine v2.
`activeCheckItemDefs` (`InspectionRepository.kt:498-500` on 4e95091c) calls `suppressedStableIds` inside the filter, once for each of 92 definitions.
`loadRoomSnapshots` (lines 525-531) reads the set once more for the room plan.
`photoRunItems` loads the same snapshots and reads the same 93 times under `EVERY_RATED_ITEM`.

## Design notes
- `activeCheckItemDefs` takes the set as a parameter. Its only caller is `loadRoomSnapshots`.
- The set is a local value of one snapshot. No field, map or other state outlives the call.
- The template reads stay as they are: one for the item filter and one inside the room plan.
- An undeclared legacy room takes its plan position from its first active item. A plan without the suppression set can reorder two such rooms; mutant M7 shows this.
- The plan therefore gets the same set as in `createInspection`, as option A says.
- The test counts every query whose SQL reads `FROM property_item_override`, through a delegating `SqlDriver`. It does not measure time.

## Kept behaviour and its proof
Issue #607 lists the behaviour that must not change. Each item has a test in the DoD:
- Isolation between properties and changes between calls: A2.
- Repeated-room order and legacy rooms: A3.
- Missing notes: InspectionRepositoryTest `missingNotes reports an adverse item lacking a note through the repository` and `suppressing an item after it was recorded removes it from both completeness queries`.
- Both photo policies: PhotoPolicyStoreTest, all 3 tests, and PhotoRunItemsTest `an ADVERSE_ONLY inspection has no run items`.

## Sequencing
`InspectionRepository.kt` gets two hunks on 4e95091c: `activeCheckItemDefs`, lines 497-500, and the start of the `loadRoomSnapshots` transaction, lines 525-530.
T2-CAP2-ROOM-LOOKUP changes lines 266-267, and T2-CAP2-PROGRESS-PHOTOS changes lines 448-455. No hunk overlaps, so either order merges and `depends_on` stays empty.
T2-CAP2-PROGRESS-PHOTOS wraps `walkProgress` in a transaction that `loadRoomSnapshots` joins. The override read count of A1 stays 1.
Issues #611 and #617 change the same file later. This card does not fix them.

## Size estimate
A prototype on origin/master 4e95091c changes 119 lines: 12 in `InspectionRepository.kt` and 107 in the new test.
The budget of 148 is 1.25 times that count, rounded down.
Issue #607 caps all changes at 149 added plus deleted lines, including tests and accompanying files.
This card counts the fix and its test, and leaves the card file out.
That is the `budget:` definition of `specs/tasks/_TEMPLATE.md`, which T2-CAP2-ROOM-LOOKUP and T2-CAP2-PROGRESS-PHOTOS also follow.
The run meets the issue's cap under both readings, so it needs no owner ruling.
- The template's reading: code and tests count, and the card file does not. The prototype's 119 lines are within 149.
- The strict reading: the card PR, run records included, stays within 149 lines.
- So the lane keeps the code and tests near the prototype's 119 lines and its run records in this file within 30 changed lines.
- IF the card PR would exceed 149 changed lines, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the five classes passes.

## Attempt evidence
Card run of 2026-12-19 on base b28aee59:
- RED, test commit b830d010 on the base code: DoD exit 1. Only the 3 tests of SnapshotReadCostTest failed: `expected [[1, 1, 1, 1]] but found [[93, 93, 93, 93]]`, `expected [(1, 92)] but found [(93, 92)]` and `expected [(1, [KITCHEN, BEDROOM, ATTIC])] but found [(5, [KITCHEN, BEDROOM, ATTIC])]`.
- GREEN, the DoD: exit 0. SnapshotReadCostTest 3/3, InspectionRepositoryTest 65/65, PhotoRunItemsTest 5/5, PhotoPolicyStoreTest 3/3, ItemPhotoBeforeRatingTest 4/4.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | SnapshotReadCostTest `each snapshot entry point reads the overrides once and keeps the repeated room order` | pass; RED found 93 reads each |
| A2 | SnapshotReadCostTest `a suppression and a restore between calls show in the next snapshot of that property only` | pass |
| A3 | the A1 test and `undeclared legacy rooms keep the order of their first active item in one read` | pass |
| A4 | the other four classes of the DoD, 77 tests | pass, test files unchanged |
| A5 | `loadRoomSnapshots` reads `suppressed` as the first statement of `db.transaction` | reviewer item |
| A6 | the RED line above | exit 1 on assertions |

The guard sweep reran the 7 mutants below on this base, one at a time. Each failed the tests named in its row, and both files were restored by SHA-256.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | the item filter reads the overrides once per definition again | SnapshotReadCostTest, all 3 tests, for example `expected [[1, 1, 1, 1]] but found [[93, 93, 93, 93]]` |
| M2 | the room plan reads its own set | SnapshotReadCostTest, all 3 tests, for example `expected [[1, 1, 1, 1]] but found [[2, 2, 2, 2]]` |
| M3 | the item filter ignores the set | SnapshotReadCostTest `a suppression and a restore between calls show in the next snapshot of that property only`, PhotoRunItemsTest `a suppressed item is not a run item`, InspectionRepositoryTest `suppressing an item after it was recorded removes it from both completeness queries` |
| M4 | the set is cached per property across calls | SnapshotReadCostTest, the first two tests, and InspectionRepositoryTest `suppressing an item after it was recorded removes it from both completeness queries` |
| M5 | the test counter matches no override query | SnapshotReadCostTest, all 3 tests, for example `expected [(1, 92)] but found [(0, 92)]` |
| M6 | the snapshot ignores the room plan and sorts rooms by room key | SnapshotReadCostTest, the first and third tests, and InspectionRepositoryTest `walk progress rooms are ordered by template order, not database natural order` |
| M7 | the room plan gets an empty set | SnapshotReadCostTest `undeclared legacy rooms keep the order of their first active item in one read`, `expected [(1, [KITCHEN, BEDROOM, ATTIC])] but found [(1, [KITCHEN, ATTIC, BEDROOM])]` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

## PR summary

### What
A room snapshot reads the property overrides once.

### Why / Intent
Issue #607: each progress or completeness snapshot of Routine v2 read the same overrides 93 times.

### How / Behaviour
`loadRoomSnapshots` reads the suppression set once in its transaction. The item filter and the room plan both use it. Results do not change.

### System impact
`walkProgress`, `missingPhotos` and `missingNotes` each read the overrides once per call. `photoRunItems` reads them once under `EVERY_RATED_ITEM`. Under `ADVERSE_ONLY` it returns before it loads a snapshot and reads them not at all. No timing on a device is claimed.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`SnapshotReadCostTest` counts the override reads on real SQLite. Four existing classes pass unchanged. Seven mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-SNAPSHOT-OVERRIDES, plan `plans/capture-2.md`, issue #607.

### Docs
None.

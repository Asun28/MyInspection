---
id: T2-CAP2-EVIDENCE-TARGETS
title: missingEvidence lists each item that still lacks a status, photo or note once, in walk order, from one snapshot
status: todo
depends_on: [T2-CAP2-SNAPSHOT-OVERRIDES, T2-CAP2-PROGRESS-PHOTOS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/Completeness.kt
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/MissingEvidenceTest.kt
  - specs/tasks/T2-CAP2-EVIDENCE-TARGETS.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHEN missingEvidence is called, InspectionRepository shall return one EvidenceTarget for each item that has a gap, in room order and then template item order.
  - R2. An EvidenceTarget shall name the room instance id and the stable id of one item, and list its gaps in the order STATUS, PHOTO, ROOM_PHOTO, NOTE.
  - R3. computeMissingEvidence shall give STATUS to an item without a recorded status, PHOTO and ROOM_PHOTO from computeMissingPhotos under the stored policy, and NOTE from computeMissingNotes.
  - R4. IF a room instance lacks its room photo, THEN computeMissingEvidence shall give ROOM_PHOTO to each ROOM_PANORAMA item of that room instance.
  - R5. MissingEvidence.gapCounts shall give, for each gap, the number of targets that carry it.
  - R6. missingEvidence shall read the inspection, the stored policy and one room snapshot in one read transaction, and run no other query.
  - R7. The KDoc of EvidenceGap shall state (a) its order is the gap order of the missing-evidence-strip row of context/DESIGN.md; (b) the room capture control takes the ROOM_PHOTO photo.
  - R8. The KDoc of MissingEvidence shall state (a) the targets follow room order, then template item order; (b) the first gap of the first target is the next gap; (c) an empty list does not mean finalize passes.
forbid:
  - A change to a frozen path, including every query file under android/core/src/main/sqldelight/
  - A change to computeMissingPhotos, computeMissingNotes, computeRoomProgress, loadRoomSnapshots or the finalize checks of CompletenessPort.kt
  - A schema change, a new dependency, or a cache of snapshots, policies or targets across calls
non_goals:
  - "The capture screen: the missing-evidence strip, its count copy and the focus move to a control (a later UI card)"
  - "The finalize-only gaps: a missing room instance and an invalid or disallowed status. missingEvidence does not list them, and DbCompletenessChecker still refuses them"
  - "Walk progress (#608, T2-CAP2-PROGRESS-PHOTOS), the override reads of a snapshot (#607), the item lookup of setItemStatus (#606) and the previous-inspection lookup (#617)"
acceptance:
  - "A1 [R1][R2][R3] MissingEvidenceTest - on the ADVERSE_ONLY draft of issue #611, the targets are the bench with PHOTO and NOTE, then the bedroom wall with STATUS (dod)."
  - "A2 [R1][R2] MissingEvidenceTest - after the bench photo the bench carries NOTE only; after its note only the wall is left; after the wall rating no target is left (dod)."
  - "A3 [R5] MissingEvidenceTest - gapCounts of the A1 draft reads PHOTO 1, NOTE 1 and STATUS 1 (dod)."
  - "A4 [R1][R4] MissingEvidenceTest - a fresh EVERY_RATED_ITEM draft with two bedrooms lists KIT-ROOM-01 with STATUS and ROOM_PHOTO, KIT-BENCH-01, then BED-WALL-01 of bedroom 1 and of bedroom 2 (dod)."
  - "A5 [R3] MissingEvidenceTest - on the A4 draft, a GOOD wall carries PHOTO, and a NOT_APPLICABLE or suppressed wall has no target (dod)."
  - "A6 [R4] MissingEvidenceTest - on the A1 draft, a rated KIT-ROOM-01 carries ROOM_PHOTO only, until the room photo exists (dod)."
  - "A7 [R6] MissingEvidenceTest - missingEvidence runs as many queries as missingPhotos and one more than missingNotes on one draft. An unknown inspection id throws IllegalStateException (dod)."
  - "A8 [R6][R7][R8] missingEvidence reads in one transaction. The KDoc of EvidenceGap states R7 (a) and (b); that of MissingEvidence states R8 (a) to (c) (reviewer-verified against the diff)."
  - "A9 CompletenessTest, InspectionRepositoryTest and DbCompletenessCheckerTest pass unchanged in the same Gradle run (dod)."
  - "A10 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.MissingEvidenceTest" --tests "nz.myinspection.core.capture.CompletenessTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.finalize.DbCompletenessCheckerTest"
dod_exit: 0
dod_assert: MissingEvidenceTest passes on real SQLite - one target per item in walk order, gaps in STATUS, PHOTO, ROOM_PHOTO, NOTE order per room instance, NOT_APPLICABLE and suppressed items exempt, and no query beyond one snapshot. The three other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 136
hygiene: R4 mutants, each must fail a named test - targets merged by stable id only (A4); NOTE before PHOTO (A1); STATUS targets first (A1, A6); no ROOM_PHOTO (A4, A6); the stored policy ignored (A5, A7); a NOT_APPLICABLE item needs a photo (A5); the snapshot ignores suppression (A5); a second snapshot (A7); one query per target (A7); a cache across calls (A3, A5); a blind query counter (A7); gapCounts counts one gap per target (A3); ROOM_PHOTO on every item of the room (A4)
doc_sync: None after merge.
---

# T2-CAP2-EVIDENCE-TARGETS

## Deliverable
`InspectionRepository.missingEvidence` lists each item that still lacks evidence once, in walk order, from one snapshot.
New: `EvidenceGap`, `EvidenceTarget`, `MissingEvidence` and `computeMissingEvidence` in `Completeness.kt`, and `MissingEvidenceTest`.
This card fixes issue #611 in `:core`. The capture screen does not call it yet.

## Why
Issue #611: the inspector should jump from a missing count straight to the next photo, note or rating to add.
The `missing-evidence-strip` row of `context/DESIGN.md` (line 1689) fixes the order: room order, then item sort, then `STATUS, PHOTO, NOTE`.
Today a caller gets separate gap lists and must merge and sort them itself.
On the issue's draft, `DbCompletenessChecker.check` (`CompletenessPort.kt:113-228` on 3dad0b69) reports 3 gaps for 2 items.
Its status list comes first, so a caller that walks the lists in turn jumps to the bedroom before the kitchen bench.
The issue cites aae7fc46. On 3dad0b69 the sorted snapshot `loadRoomSnapshots` moved from lines 495-548 to 522-569. The other cited lines hold.

## Design notes
- `computeMissingEvidence(type, rooms, policy)` is pure. It calls `computeMissingPhotos` and `computeMissingNotes` once each and adds no gap rule of its own.
- STATUS is the finalize status rule on the same snapshot: an active item with no `inspection_item` row.
- A target is keyed by room instance id and stable id. Two bedrooms keep one target each for `BED-WALL-01`.
- The targets follow the snapshot: rooms in the order of `loadRoomSnapshots`, items in `check_item_def.sort` order (`CheckItemDef.sq:52-56`).
- `ROOM_PHOTO` takes the place of PHOTO in the DESIGN order. A ROOM_PANORAMA item has no item photo gap under either policy, so no target carries both.
- `ROOM_PHOTO` sits on each ROOM_PANORAMA item of the room, as finalize reports the room gap. Routine v2 has one such item per room.
- `ROOM_PHOTO` is a gap of its own, so the screen opens the room capture control without reading the photo rule.
- The first gap of the first target is the next gap. The item count is the list size. `gapCounts` gives the count per gap, and a gap with no target has no key.
- `missingEvidence` reads the inspection, the stored policy and the snapshot in one `transactionWithResult`. The nested transaction of `loadRoomSnapshots` joins it.
- An unknown inspection id throws `IllegalStateException`, as `missingPhotos` does.

## Sequencing
The prototype on origin/master 3dad0b69 changes two files and shares no hunk with the two cards below:
- `InspectionRepository.kt`: one insertion between `missingNotes`, which ends at line 488, and `suppressedStableIds` at line 490.
- `Completeness.kt`: one insertion at the end of the file, after line 166.
T2-CAP2-SNAPSHOT-OVERRIDES changes `InspectionRepository.kt` lines 497-500 and 525-530.
T2-CAP2-PROGRESS-PHOTOS changes `InspectionRepository.kt` lines 448-454 and `Completeness.kt` lines 53 and 88-94.
A three-way merge of this prototype with each prototype, and with both stacked, has no conflict.
On the stacked tree, the DoD and the tests of both cards pass.
Both cards are in `depends_on`:
- T2-CAP2-SNAPSHOT-OVERRIDES: `missingEvidence` reuses `loadRoomSnapshots` as that card leaves it, with one override read per snapshot. On 3dad0b69 the snapshot still reads the overrides once per item definition.
- T2-CAP2-PROGRESS-PHOTOS: after it, walk progress deducts the same item photo gaps that this list shows. The triage of the issues also orders #611 after #608.
T2-CAP2-ROOM-LOOKUP changes `InspectionRepository.kt` lines 266-267. It does not overlap and is not a dependency.
Issue #617 changes the same file later. This card does not fix it.
The lane records RED and the DoD on its own base, after both dependencies.

## Size estimate
A prototype on origin/master 3dad0b69 changes 135 lines: 39 in `Completeness.kt`, 6 in `InspectionRepository.kt` and 90 in the new test.
Issue #611 caps the fix PR at 136 added plus deleted lines across all files.
Every later card-file change counts, including run records.
IF the total exceeds 136, THEN the lane stops before ship and reports.
The lane makes room for concise run records by tightening the new tests while preserving every acceptance assertion and every required mutant kill.
The acceptance table keeps one row per acceptance item and records evidence from this run.
About 15 added lines is a planning estimate; the actual whole-PR diff determines whether the cap is met.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master 3dad0b69, without its two dependencies:
- RED, test only: exit 1 in 24 s at `:core:compileTestKotlin`, with 71 errors such as `Unresolved reference 'EvidenceGap'` and `Unresolved reference 'missingEvidence'`.
- GREEN, the DoD on the prototype: exit 0 in 18 s. MissingEvidenceTest 3/3, CompletenessTest 24/24, InspectionRepositoryTest 65/65, DbCompletenessCheckerTest 17/17.
- On 3dad0b69 the A7 draft costs 14 queries for `missingEvidence` and `missingPhotos`, and 13 for `missingNotes`.
- Stacked tree, the #607 and #608 prototypes merged with this one: the DoD classes plus SnapshotReadCostTest, WalkProgressPhotoTest, PhotoRunItemsTest, PhotoPolicyStoreTest and ItemPhotoBeforeRatingTest exit 0 in 24 s, all 128 tests passing.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | targets merged by stable id only | `two bedrooms keep their own wall target ...` |
| M2 | NOTE before PHOTO in an item | `the issue draft lists 2 items with 3 gaps ...` |
| M3 | STATUS targets first, as in the finalize status list | `the issue draft lists 2 items with 3 gaps ...` |
| M4 | no ROOM_PHOTO gap | `the issue draft ...`, `two bedrooms ...` |
| M5 | `missingEvidence` ignores the stored policy | `two bedrooms ...`, `missingEvidence runs as many queries ...` (`expected [[13, 12]] but found [[14, 13]]`) |
| M6 | a NOT_APPLICABLE item needs a photo | `two bedrooms ...` |
| M7 | the snapshot ignores suppression | `two bedrooms ...` |
| M8 | a second snapshot | `missingEvidence runs as many queries ...` (`expected [[26, 25]] but found [[14, 13]]`) |
| M9 | one query per target | `missingEvidence runs as many queries ...` (`expected [[17, 16]] but found [[14, 13]]`) |
| M10 | a cache per inspection across calls | `the issue draft ...`, `two bedrooms ...` |
| M11 | the test query counter counts nothing | `missingEvidence runs as many queries ...` (`expected [[0, -1]] but found [[0, 0]]`) |
| M12 | `gapCounts` counts the first gap of each target only | `the issue draft ...` |
| M13 | ROOM_PHOTO on every item of the room | `two bedrooms ...` |

Each mutant ran alone and compiled. Its files were restored and compared by SHA-256. A rewrite self-check kept the files byte-identical before the batch.
The batch and the stacked run used the round-1 prototype. The later revision changed only the KDoc of `gapCounts`, and the GREEN line is from that revision.

| Item | Proof in this run, on base e4984023 | Result |
| --- | --- | --- |
| A1 | `the issue draft lists 2 items with 3 gaps ...`: bench PHOTO and NOTE, then wall STATUS | pass |
| A2 | `the issue draft ...`: after the photo, the note and the rating | pass |
| A3 | `the issue draft ...`: `gapCounts` reads PHOTO 1, NOTE 1, STATUS 1 | pass |
| A4 | `two bedrooms keep their own wall target ...`: four targets in walk order | pass |
| A5 | `two bedrooms ...`: GOOD wall PHOTO; NOT_APPLICABLE and suppressed walls absent | pass |
| A6 | `the issue draft ...`: rated KIT-ROOM-01 has ROOM_PHOTO only until the room photo | pass |
| A7 | `missingEvidence runs as many queries ...`: 11, 11 and 10 queries; unknown id throws | pass |
| A8 | One `transactionWithResult` in `missingEvidence`; KDoc of `EvidenceGap` and `MissingEvidence` | reviewer |
| A9 | DoD on the candidate: MissingEvidenceTest 3/3, CompletenessTest 24/24, InspectionRepositoryTest 65/65, DbCompletenessCheckerTest 17/17 | exit 0 |
| A10 | RED on 97474c4e: exit 1 at `:core:compileTestKotlin`, `Unresolved reference 'EvidenceGap'`. With empty stubs: exit 1, 3/3 fail | exit 1 |
Guard sweep on this base: M1 to M13 of the table above, each run alone on this code, each fails a named test and is restored by SHA-256.

## PR summary

### What
`InspectionRepository.missingEvidence` lists the missing evidence of an inspection once per item, in walk order.

### Why / Intent
Issue #611: the inspector should reach the next missing photo, note or rating directly, without merging and sorting gap lists.

### How / Behaviour
`computeMissingEvidence` merges the status, photo and note gaps of one snapshot per room instance and stable id. Each target lists its gaps in the DESIGN order STATUS, PHOTO, ROOM_PHOTO, NOTE.

### System impact
New read-only API in `:core`; no caller in `:app` yet. Finalize keeps its own checks.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`MissingEvidenceTest` has 3 tests on real SQLite. Thirteen mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-EVIDENCE-TARGETS, plan `plans/capture-2.md`, issue #611.

### Docs
None.

---
id: T2-CAP2-PROGRESS-PHOTOS
title: walkProgress counts an item complete only when the stored photo policy finds no item photo gap for it
status: todo
depends_on: [T2-CAP2-POLICY-STORE, T2-CAP2-RUN-ITEMS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/Completeness.kt
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/WalkProgressPhotoTest.kt
  - specs/tasks/T2-CAP2-PROGRESS-PHOTOS.md
plan_ref: plans/capture-2.md
sweep: "git grep on aae7fc46, tests left out. computeRoomProgress( has one caller, InspectionRepository.walkProgress. walkProgress, WalkProgress and RoomProgress have no caller in :app or e2eTest. computeMissingPhotos( has two callers, missingPhotos and DbCompletenessChecker; both already pass storedPhotoPolicy."
diagnosis:
  root_cause: "computeRoomProgress reads the recorded status and the adverse note, never the item photo gaps. T2-CAP2-POLICY-STORE gave the stored policy to missingPhotos and finalize, not to walkProgress."
  same_class: "missingPhotos and DbCompletenessChecker pass the stored policy. missingNotes needs no policy. No other reader computes item completeness."
requirements:
  - R1. WHEN walkProgress computes a room, the repository shall count a recorded item complete only if computeMissingPhotos, under the stored policy, reports no item photo gap for that room instance and stable id.
  - R2. computeRoomProgress shall count an item that lacks both its adverse note and its item photo as one incomplete item.
  - R3. IF an inspection has no inspection_photo_policy row, THEN walkProgress shall apply ADVERSE_ONLY.
  - R4. walkProgress shall read the inspection, the stored policy and the room snapshots in one read transaction.
  - R5. The KDoc of RoomProgress and of computeRoomProgress shall state (a) an item with an item photo gap under the policy is not complete; (b) an item that lacks its note and its photo is one incomplete item.
forbid:
  - A change to a frozen path, to computeMissingPhotos, to computeMissingNotes, to the finalize checks of CompletenessPort.kt, to the schema or to stored records
  - A cache of progress, snapshots or policy across calls
non_goals:
  - "The ordered list of missing evidence and its first target (issue #611)"
  - "The item lookup of setItemStatus (#606), the override reads of a snapshot (#607) and the previous-inspection lookup (#617)"
  - "A screen that shows walk progress; no caller in :app reads it yet (wave 2b)"
acceptance:
  - "A1 [R1] WalkProgressPhotoTest - an EVERY_RATED_ITEM draft with three GOOD items, the kitchen room photo and the bench photo reads kitchen 2/2, bedroom 0/1 and walk not complete; after the wall photo it reads bedroom 1/1 and complete (dod)."
  - "A2 [R1][R2] WalkProgressPhotoTest - on an ADVERSE_ONLY draft, a FAIR bench with no note and no photo leaves the kitchen at 1/2; a note alone keeps 1/2; its photo makes 2/2 (dod)."
  - "A3 [R1] WalkProgressPhotoTest - of two GOOD bedroom instances of an EVERY_RATED_ITEM draft, only the one with its wall photo reads 1/1; the other reads 1/1 once its wall is NOT_APPLICABLE (dod)."
  - "A4 [R3] WalkProgressPhotoTest - an EVERY_RATED_ITEM bedroom without its wall photo reads 0/1, and 1/1 after the policy row is deleted (dod)."
  - "A5 [R4][R5] walkProgress reads the policy inside the transaction that loads the snapshots, and the KDoc states R5 (a) and (b) (reviewer-verified against the diff)."
  - "A6 CompletenessTest, InspectionRepositoryTest and PhotoPolicyStoreTest pass unchanged in the same Gradle run (dod)."
  - "A7 RED first - with the new test on the base of this card, the DoD exits 1 on a failing assertion of WalkProgressPhotoTest; the exit code and the assertion message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.WalkProgressPhotoTest" --tests "nz.myinspection.core.capture.CompletenessTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.capture.PhotoPolicyStoreTest"
dod_exit: 0
dod_assert: WalkProgressPhotoTest passes on real SQLite - walk progress deducts once an item with an item photo gap under the stored policy, per room instance, with NOT_APPLICABLE exempt and ADVERSE_ONLY for a missing row. CompletenessTest, InspectionRepositoryTest and PhotoPolicyStoreTest pass.
review_gate: codex {verdict:pass}
budget: 115
hygiene: R4 mutants, each must fail a named test - progress ignores the item photo gap (A1-A4); walkProgress passes no stored policy (A1, A3, A4); progress always applies EVERY_RATED_ITEM (A4); progress ignores ADVERSE_ONLY photo gaps (A2); an item missing its note and its photo is deducted twice (A2)
doc_sync: None after merge.
---

# T2-CAP2-PROGRESS-PHOTOS

## Deliverable
Walk progress counts an item complete only when the stored photo policy finds no item photo gap for it.
New: the `policy` argument of `computeRoomProgress`, and `WalkProgressPhotoTest`.
This card fixes issue #608.

## Why
Issue #608: a walk can read 3/3 while finalize refuses for a missing photo. The finalize refusal is correct.
`walkProgress` (`InspectionRepository.kt:449-455` on aae7fc46) passes no policy.
`computeRoomProgress` (`Completeness.kt:90-105`) reads the status, the adverse note and the room photo only.
`missingPhotos` and `DbCompletenessChecker` already apply the stored policy through `computeMissingPhotos`.
T2-CAP2-PHOTO-POLICY kept `computeRoomProgress` unchanged as a scope limit of that card, not as a rule.

## Design notes
- `computeRoomProgress(type, room, policy = ADVERSE_ONLY)` calls `computeMissingPhotos(type, listOf(room), policy)`. The gap set holds the stable ids of that one room instance.
- An item is complete when it is recorded, its adverse note rule holds and its stable id is not in the gap set. One predicate counts each item once.
- The room panorama check stays separate in `hasRoomPanorama`. A `ROOM_PANORAMA` item has no item gap under either policy.
- An unrated item is never complete, so a pending photo of an unrated item does not change progress.
- Under `ADVERSE_ONLY`, an adverse item with the photo rule `ADVERSE_ONLY`, a note and no photo now reads incomplete. Finalize already refuses it.
- The default `ADVERSE_ONLY` matches the default of `computeMissingPhotos`. `walkProgress` always passes the stored policy.
- `walkProgress` uses `db.transactionWithResult`. The nested transaction of `loadRoomSnapshots` joins it.

## Sequencing
T2-CAP2-RUN-ITEMS changes `InspectionRepository.kt` first. The prototype of this card has one hunk in that file: the `walkProgress` function and its KDoc, lines 448-455 on aae7fc46.
T2-CAP2-RUN-ITEMS changes `loadRoomSnapshots` and adds `photoRunItems`. A rebase keeps both changes.
Issues #606, #607, #611 and #617 change the same file later. This card does not fix them.
The lane records RED and the DoD on its own base, after T2-CAP2-RUN-ITEMS.

## Size estimate
A prototype on origin/master aae7fc46 changes 114 lines: 13 in `Completeness.kt`, 8 in `InspectionRepository.kt` and 93 in the new test.
The budget of 115 is the fix budget of issue #608. It counts added plus deleted lines outside the card file, as `budget:` in `specs/tasks/_TEMPLATE.md` defines it.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master aae7fc46, without T2-CAP2-RUN-ITEMS:
- RED, test only: exit 1 in 22 s. 96 tests ran and the 4 of WalkProgressPhotoTest failed, for example `expected [[(2, 2), (0, 1)]] but found [[(2, 2), (1, 1)]]`.
- GREEN, the DoD on the final prototype: exit 0 in 17 s. WalkProgressPhotoTest 4/4, CompletenessTest 24/24, InspectionRepositoryTest 65/65, PhotoPolicyStoreTest 3/3.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | progress ignores the item photo gap | WalkProgressPhotoTest, all 4 tests |
| M2 | `walkProgress` passes no stored policy | WalkProgressPhotoTest, `an EVERY_RATED_ITEM bedroom without its wall photo reads 0 of 1 and the walk completes only after the photo`, `each bedroom instance reads its own wall photo and a NOT_APPLICABLE wall needs none`, `an inspection without a policy row reads ADVERSE_ONLY progress` |
| M3 | progress always applies `EVERY_RATED_ITEM` | WalkProgressPhotoTest, `an inspection without a policy row reads ADVERSE_ONLY progress` |
| M4 | progress ignores `ADVERSE_ONLY` photo gaps | WalkProgressPhotoTest, `under ADVERSE_ONLY an item missing its note and its photo is deducted once and completes after both` |
| M5 | an item missing its note and its photo is deducted twice | WalkProgressPhotoTest, `under ADVERSE_ONLY an item missing its note and its photo is deducted once and completes after both` |

Each mutant ran alone on the round-1 prototype, and its file was restored and compared by SHA-256. The later revision changed only a KDoc and two test helper lines.

Lane run of 2026-12-19 in the card worktree on master 6b9f31b6, after T2-CAP2-RUN-ITEMS:
- RED (A7): the test commit 919ada23 on 6b9f31b6, without the fix. The DoD exits 1 in 66 s. The 4 tests of WalkProgressPhotoTest fail, for example `expected [[(2, 2), (0, 1)]] but found [[(2, 2), (1, 1)]]`. CompletenessTest 24/24, InspectionRepositoryTest 65/65 and PhotoPolicyStoreTest 3/3 pass.
- GREEN: the DoD on the candidate exits 0 in 31 s. WalkProgressPhotoTest 4/4, CompletenessTest 24/24, InspectionRepositoryTest 65/65, PhotoPolicyStoreTest 3/3.
- Guard sweep: mutants M1 to M5 above ran again, each alone on the candidate. Each made WalkProgressPhotoTest exit 1 with the same failing tests as the table above. Each file was restored and matched by SHA-256.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | WalkProgressPhotoTest, `an EVERY_RATED_ITEM bedroom without its wall photo reads 0 of 1 and the walk completes only after the photo` | pass |
| A2 | WalkProgressPhotoTest, `under ADVERSE_ONLY an item missing its note and its photo is deducted once and completes after both` | pass |
| A3 | WalkProgressPhotoTest, `each bedroom instance reads its own wall photo and a NOT_APPLICABLE wall needs none` | pass |
| A4 | WalkProgressPhotoTest, `an inspection without a policy row reads ADVERSE_ONLY progress` | pass |
| A5 | Diff: `walkProgress` is `db.transactionWithResult` and reads `storedPhotoPolicy` before `loadRoomSnapshots`; the KDoc of `RoomProgress` and `computeRoomProgress` states R5 (a) and (b) | reviewer to verify |
| A6 | DoD: CompletenessTest 24/24, InspectionRepositoryTest 65/65, PhotoPolicyStoreTest 3/3, unchanged | pass |
| A7 | RED run above: exit 1, failing assertion of WalkProgressPhotoTest | pass |

## PR summary

### What
Walk progress applies the stored photo policy of the inspection.

### Why / Intent
Issue #608: the inspector must see a missing photo before leaving the room, not at finalize.

### How / Behaviour
`computeRoomProgress` takes the policy and deducts each item that has an item photo gap of `computeMissingPhotos`. `walkProgress` reads the stored policy and the snapshots in one transaction.

### System impact
No caller in `:app` yet. Under `ADVERSE_ONLY`, an adverse item with a note and no required photo now reads incomplete, as finalize already does.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`WalkProgressPhotoTest` has 4 tests on real SQLite. Five mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-PROGRESS-PHOTOS, plan `plans/capture-2.md`, issue #608.

### Docs
None.

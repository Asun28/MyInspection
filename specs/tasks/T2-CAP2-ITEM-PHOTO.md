---
id: T2-CAP2-ITEM-PHOTO
title: The recorder saves an item photo by stable id before a rating, the first rating links it, and no reader counts it as a room photo
status: todo
depends_on: [T2-CAP2-ITEM-PHOTO-SQL, T2-CAP2-POLICY-STORE]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoAssociation.kt
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/main/kotlin/nz/myinspection/core/finalize/CompletenessPort.kt
  - android/core/src/main/kotlin/nz/myinspection/core/finalize/InspectionSnapshotAssembler.kt
  - android/core/src/main/kotlin/nz/myinspection/core/model/InspectionSnapshot.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/ItemPhotoBeforeRatingTest.kt
  - specs/tasks/T2-CAP2-ITEM-PHOTO.md
plan_ref: plans/capture-2.md
sweep: "git grep on 47731434 for inspection_item_id == null and isRoomLevel. The room-photo rule is read in InspectionRepository.kt:529, CompletenessPort.kt:182 and InspectionSnapshotAssembler.kt:55, and stated in the KDoc at InspectionSnapshot.kt:68; all four files are in allow_paths. GoldenEvidenceCoreHarness.kt:327 and :423 (e2eTest), PdfDeviceFixture.kt:110 (app debug) and ContactRetentionCanonInvarianceTest.kt:87 build photos from fixtures that never set item_stable_id, so their rule stays correct. PhotoTarget( has one caller outside tests, GoldenEvidenceCoreHarness.kt:276, and the new field has a default."
requirements:
  - R1. WHEN a PhotoTarget names an itemStableId, PhotoAssociationRecorder.record shall write the photo through insertItemPhoto, with its existing compensation on a refusal or a failure.
  - R2. IF a PhotoTarget names both an inspectionItemId and an itemStableId, THEN its constructor shall throw IllegalArgumentException.
  - R3. WHEN setItemStatus creates the item row, the repository shall link the pending photos of that room and stable id in the same transaction.
  - R4. Capture completeness, DbCompletenessChecker and InspectionSnapshotAssembler shall count a photo as a room photo only when inspection_item_id and item_stable_id are both NULL.
  - R5. The KDoc of PhotoSnapshot.isRoomLevel and the KDoc of PhotoTarget shall state the rule of R4.
forbid:
  - A change to a frozen path, to the canonical encoder or to computeMissingPhotos
non_goals:
  - "The photo run and the retake commands (T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE)"
  - "A pending photo whose item has no rating at finalize; it stays pending, with isRoomLevel false and no item row (plan, open item 6)"
acceptance:
  - "A1 [R1] ItemPhotoBeforeRatingTest - a bedroom photo of BED-WALL-01 is Recorded with item_stable_id BED-WALL-01 and no item row (dod)."
  - "A2 [R2] ItemPhotoBeforeRatingTest - a target with an item row and a stable id throws IllegalArgumentException (dod)."
  - "A3 [R3] ItemPhotoBeforeRatingTest - after the first GOOD rating of BED-WALL-01 the pending photo names the new item row (dod)."
  - "A4 [R4] ItemPhotoBeforeRatingTest - with only a pending KIT-BENCH-01 photo, missingPhotos and DbCompletenessChecker still report the kitchen panorama gap, and the snapshot marks the photo not room level (dod)."
  - "A5 [R5] The KDoc of PhotoSnapshot.isRoomLevel and the KDoc of PhotoTarget name both columns (reviewer-verified against the diff)."
  - "A6 PhotoAssociationRecorderTest, InspectionRepositoryTest, DbCompletenessCheckerTest and InspectionSnapshotAssemblerTest pass unchanged in the same Gradle run (dod)."
  - "A7 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.ItemPhotoBeforeRatingTest" --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.finalize.DbCompletenessCheckerTest" --tests "nz.myinspection.core.finalize.InspectionSnapshotAssemblerTest"
dod_exit: 0
dod_assert: ItemPhotoBeforeRatingTest passes on real SQLite - a photo of an unrated item is stored by stable id, the first rating links it, and capture, finalize and the snapshot never count it as a room photo. The four existing classes pass.
review_gate: codex {verdict:pass}
budget: 136
hygiene: R4 mutants, each must fail a named test - the recorder never uses insertItemPhoto (A1); the target accepts both ids (A2); the first rating does not link (A3); capture counts a pending photo as a room photo (A4); finalize does (A4); the snapshot does (A4)
doc_sync: None after merge.
---

# T2-CAP2-ITEM-PHOTO

## Deliverable
The recorder saves an item photo by stable id before a rating, the first rating links it, and no reader counts it as a room photo.
New: `PhotoTarget.itemStableId` and `ItemPhotoBeforeRatingTest`.

## Why
The item card and the photo run of `context/DESIGN.md` attach a photo before the item has a rating.
The page contract asks for no invented rating and no change into room evidence.
Three readers treat a photo with `inspection_item_id` NULL as a room photo: `InspectionRepository.kt:529`, `CompletenessPort.kt:182` and `InspectionSnapshotAssembler.kt:55`. The KDoc at `InspectionSnapshot.kt:68` states the same rule.

## Design notes
- `PhotoTarget(roomInstanceId, inspectionItemId, privacyFlag, itemStableId)` gains the last field with default NULL, so existing callers do not change.
- `record` chooses `insertItemPhoto` when `itemStableId` is set and `insert` otherwise. The compensation path does not change.
- `setItemStatus` calls `linkPendingItemPhotos` only after its insert wrote one row, inside its transaction.
- The snapshot of an existing finalized inspection does not change: every v6 photo has `item_stable_id` NULL.

## Size estimate
A prototype on the stack of the three earlier cards changes 109 lines: 14 in `PhotoAssociation.kt`, 7 in `InspectionRepository.kt`, 2 in `CompletenessPort.kt`, 2 in `InspectionSnapshotAssembler.kt`, 2 in `InspectionSnapshot.kt` and 82 in the new test.
The budget of 136 is 1.25 times that count, rounded down. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the five classes passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the three earlier cards applied:
- RED, test only: exit 1 in 36 s, `No parameter with name 'itemStableId' found`.
- GREEN: exit 0 in 52 s on the stack of the earlier cards.
- Control: the same DoD on the stack of all fourteen prototypes, with both KDoc lines, exit 0 in 18 s. ItemPhotoBeforeRatingTest 4/4, PhotoAssociationRecorderTest 18/18, InspectionRepositoryTest 65/65, DbCompletenessCheckerTest 17/17, InspectionSnapshotAssemblerTest 7/7. GREEN and the mutants ran before the KDoc lines of `InspectionSnapshot.kt` and `PhotoAssociation.kt` were added.

| Mutant | Change | Failing test |
| --- | --- | --- |
| I1b | the recorder never uses insertItemPhoto (`itemStableId != null && itemStableId.isEmpty()`) | ItemPhotoBeforeRatingTest, `a photo of an unrated item is recorded with its stable id and no item row` |
| I2 | the target accepts both ids | ItemPhotoBeforeRatingTest, `a target with both an item row and a stable id is refused` |
| I3 | the first rating does not link | ItemPhotoBeforeRatingTest, `the first rating links the pending photo to the new item row` |
| I4 | capture counts a pending photo as a room photo | ItemPhotoBeforeRatingTest, `a pending item photo is not a room photo for capture, finalize and the snapshot` |
| I5 | finalize counts it | the same test |
| I6 | the snapshot marks it room level | the same test, expected [false] and found [true] |

The first form of I1, `if (false)`, failed at compile, so I1b keeps the smart cast and fails a test.
Each mutant ran alone, and its file was restored and compared by SHA-256.

Run of 2026-12-15 by the orch lane (session 462b5ede, goal g-20261214235628-dd6abb), on base 55c9950b:
- Target check on 55c9950b: the room-photo rule is read at `InspectionRepository.kt:532`, `CompletenessPort.kt:183` and `InspectionSnapshotAssembler.kt:55`, and stated at `InspectionSnapshot.kt:68`. The lines 529 and 182 of the text above are from 47731434.
- `PhotoTarget(` has one caller outside tests, `GoldenEvidenceCoreHarness.kt:276`, with three positional arguments. The new last field keeps it valid.
- Every Gradle run used the DoD with `:core:test --rerun`, except RED A. Each report timestamp was checked to be from that run.

| Step | Result |
| --- | --- |
| RED A (A7), the DoD in the card worktree on base 55c9950b with only the new test | exit 1 in 39 s: `ItemPhotoBeforeRatingTest.kt:58:85 No parameter with name 'itemStableId' found` |
| Behavioural RED, a throwaway worktree at 55c9950b (`D:/k/mi-ip-red`) with the new test and a stub: the field `itemStableId` exists, and no code reads it | exit 1 in 98 s: 111 tests, 4 failed, all in ItemPhotoBeforeRatingTest, each on an assertion. Example: `did not expect to find [BED-WALL-01] but found [null]` |
| GREEN DoD on the candidate | exit 0 in 27 s: ItemPhotoBeforeRatingTest 4/4, PhotoAssociationRecorderTest 18/18, InspectionRepositoryTest 65/65, DbCompletenessCheckerTest 17/17, InspectionSnapshotAssemblerTest 7/7 |

Acceptance proof on the candidate:

| Item | Proof | Result |
| --- | --- | --- |
| A1 | ItemPhotoBeforeRatingTest `a photo of an unrated item is recorded with its stable id and no item row` | pass |
| A2 | ItemPhotoBeforeRatingTest `a target with both an item row and a stable id is refused` | pass |
| A3 | ItemPhotoBeforeRatingTest `the first rating links the pending photo to the new item row` | pass |
| A4 | ItemPhotoBeforeRatingTest `a pending item photo is not a room photo for capture, finalize and the snapshot` | pass |
| A5 | KDoc of `PhotoSnapshot` (`InspectionSnapshot.kt:68`) and of `PhotoTarget` (`PhotoAssociation.kt:11`) name both columns | reviewer |
| A6 | PhotoAssociationRecorderTest 18/18, InspectionRepositoryTest 65/65, DbCompletenessCheckerTest 17/17, InspectionSnapshotAssemblerTest 7/7 in the same DoD run, all four files unchanged | pass |
| A7 | the RED rows above | exit 1 |

Mutants and guard sweep on the candidate worktree, on the final test file. Each mutant changed one place alone and ran the DoD with `--rerun`. The file was restored and compared by SHA-256 after each.
"pending" is `a pending item photo is not a room photo for capture, finalize and the snapshot`.

| Mutant | Change | Failing test |
| --- | --- | --- |
| I1 | the recorder never uses insertItemPhoto (`itemStableId != null && itemStableId.isEmpty()`) | A1 test: `did not expect to find [BED-WALL-01] but found [null]`; the A3 test and "pending" also fail |
| I2 | the target accepts both ids (`require(true)`) | A2 test: `Expected an exception of class java.lang.IllegalArgumentException to be thrown` |
| I3 | the first rating does not link (`if (false)`) | A3 test: `did not expect to find [<item id>] but found [null]` |
| I4 | capture counts a pending photo as a room photo | "pending": `Expected value to be true.` |
| I5 | finalize counts it | "pending": `Expected value to be true.` |
| I6 | the snapshot marks it room level | "pending": `expected [[false]] but found [[true]]` |
| I3b | the link guard `if (it == 1L)` loosened to `it >= 0L` | equivalent: the item insert writes 1 row or 0 when the finalize guard refuses it. With 0 rows no item row has that id, so the `EXISTS` of `linkPendingItemPhotos` matches no photo, and `.also` keeps the insert result |

## PR summary

### What
An item photo can be saved before its rating. The first rating links it. It never counts as a room photo.

### Why / Intent
The capture page contract of wave 2a: one tap saves a photo on any item, rated or not.

### How / Behaviour
`PhotoTarget.itemStableId` routes the recorder to `insertItemPhoto`. `setItemStatus` links pending photos when it creates the row. Three readers require both ids NULL for a room photo.

### System impact
Existing callers pass no stable id and keep their behaviour. The snapshot of v6 data does not change.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`ItemPhotoBeforeRatingTest` has 4 tests on real SQLite. Six mutants each fail a named test. One loosened guard is equivalent, with the reason in Attempt evidence.

### Risk
Low to medium: the room-photo rule changes in three readers, for rows that only wave 3 writes.

### Ownership
Card T2-CAP2-ITEM-PHOTO, plan `plans/capture-2.md`.

### Docs
None.

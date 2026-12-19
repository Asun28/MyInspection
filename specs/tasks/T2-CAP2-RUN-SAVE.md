---
id: T2-CAP2-RUN-SAVE
title: PhotoRunSave attaches a photo run photo and rates an unrated item OK in the same transaction
status: todo
depends_on: [T2-CAP2-ITEM-PHOTO]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-RUN-ITEMS, T2-CAP2-PHOTO-REPLACE, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRunSave.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoRunSaveTest.kt
  - specs/tasks/T2-CAP2-RUN-SAVE.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHEN rateOk is set and the item has no rating, PhotoRunSave.save shall rate it with okStatus of the inspection type and record the photo in the same transaction.
  - R2. okStatus shall be NO_ISSUE for ANNUAL and GOOD for every other type.
  - R3. PhotoRunSave.save shall never change an existing rating, shall not rate when rateOk is off, and shall not rate an item whose allowed statuses lack the OK status.
  - R4. IF the record step returns a result other than Recorded, THEN save shall roll back the rating and return that result.
  - R5. save shall pass the record step a PhotoTarget with the room instance and the stable id, so the photo joins the item row.
forbid:
  - A change to a frozen path, to InspectionRepository.setItemStatus or to PhotoAssociationRecorder
non_goals:
  - "The camera flow that calls save, and the setting Rate OK on photo (wave 2b)"
  - "A failure before the record step: the publication lease of VerifiedAssetWorkflow already owns the staged file"
acceptance:
  - "A1 [R1][R2][R5] PhotoRunSaveTest - with rate OK an unrated ROUTINE item becomes GOOD and the photo names its item row, and an ANNUAL item becomes NO_ISSUE (dod)."
  - "A2 [R3] PhotoRunSaveTest - rate OK off leaves the item unrated, a POOR item stays POOR, and an item allowing only MONITOR and NOT_APPLICABLE stays unrated (dod)."
  - "A3 [R4] PhotoRunSaveTest - a refused photo returns RejectedByGuard and leaves the item unrated (dod)."
  - "A4 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PhotoRunSaveTest"
dod_exit: 0
dod_assert: PhotoRunSaveTest passes on real SQLite - rate OK rates only an unrated item that allows the OK status of its type, the photo joins the item row, and a refused photo rolls the rating back.
review_gate: codex {verdict:pass}
budget: 148
hygiene: R4 mutants, each must fail a named test - ANNUAL rates GOOD (A1); an existing rating is overwritten (A2); rate OK off still rates (A2); a refused photo keeps the rating (A3)
doc_sync: None after merge.
---

# T2-CAP2-RUN-SAVE

## Deliverable
`PhotoRunSave.save(inspectionId, roomInstanceId, stableId, rateOk, record)` attaches a photo run photo and rates an unrated item OK in the same transaction.
New: `okStatus(type)`, `PhotoRunSave` in `core/application/PhotoRunSave.kt`, and `PhotoRunSaveTest`.

## Why
`context/DESIGN.md` (Photo run): attach plus rate OK is one core operation. It never changes an existing rating, and core chooses the OK status.
The page contract names "one command that attaches a photo to its target and, in a photo run with `Rate OK on photo` on, rates an unrated item in the same transaction".

## Design notes
- `record` is the record step of `VerifiedAssetWorkflow.encodeStagePublishRecord`. The caller passes `{ target -> recorder.record(plan, photoId, target, ...) }`.
- The rating comes first and the record step last, inside one `transactionWithResult`. A refusal calls `rollback(result)`. An exception rolls back both.
- The allowed statuses come from the item's `check_item_def` row. `setItemStatus` would throw on a status outside them.
- The class sits in `application/`, beside `RoomSaveUseCase`, because it joins `capture/` and `media/`.

## Size estimate
A prototype on the stack of the five earlier cards changes 119 lines: 32 in the new `PhotoRunSave.kt` and 87 in the new test.
The budget of 148 is 1.25 times that count, rounded down. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PhotoRunSaveTest` passes.

## Attempt evidence
Run of 2026-12-19 in the card worktree on origin/master 7bb46986. The test is commit 74c6de51.
- RED, test only (A4): the DoD exits 1. Gradle reports `Execution failed for task ':core:compileTestKotlin'`, with `Unresolved reference 'PhotoRunSave'` and `Unresolved reference 'okStatus'`.
- Behavioural RED: a stub with the new API records only and returns GOOD for every type. The DoD exits 1, 3 tests, 1 failed: `expected [[GOOD, GOOD, GOOD, NO_ISSUE]] but found [[GOOD, GOOD, GOOD, GOOD]]`.
- GREEN: the DoD exits 0 in 29 s. PhotoRunSaveTest 3/3, 0 skipped.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | PhotoRunSaveTest, `rate OK rates an unrated item GOOD, or NO_ISSUE for ANNUAL, and links the photo` | pass |
| A2 | PhotoRunSaveTest, `rate OK off, an existing rating and an item without the OK status keep their rating` | pass |
| A3 | PhotoRunSaveTest, `a refused photo rolls the rating back` (KIT-ROOM-01 is a room panorama, so the recorder refuses an item photo) | pass |
| A4 | The two RED runs above | exit 1 |

Guard sweep of 2026-12-19. Each mutant ran alone with the DoD, exit 1 each. The file was restored and compared by SHA-256.

| Mutant | Change | Failing test |
| --- | --- | --- |
| V1 | ANNUAL rates GOOD | `rate OK rates an unrated item GOOD, or NO_ISSUE for ANNUAL, and links the photo` |
| V2 | an existing rating is overwritten | `rate OK off, an existing rating and an item without the OK status keep their rating` |
| V3 | rate OK off still rates | `rate OK off, an existing rating and an item without the OK status keep their rating` |
| V4 | a refused photo keeps the rating | `a refused photo rolls the rating back` |
| V5 | no check of the allowed statuses | `rate OK off, an existing rating and an item without the OK status keep their rating` |
| V6 | the first item definition of the template, not the one of the stable id | `rate OK off, an existing rating and an item without the OK status keep their rating` |

Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the five earlier cards applied:
- RED, test only: exit 1 in 25 s with the first form of the test and exit 1 in 39 s with the final form, each `Unresolved reference 'PhotoRunSave'`.
- GREEN: exit 0 in 27 s on the compact prototype, with every other prototype applied except T2-CAP2-DRAFT-CLEANUP.
- Control: the same DoD on the stack of all thirteen prototypes, exit 0 in 21 s. PhotoRunSaveTest 3/3.

| Mutant | Change | Failing test |
| --- | --- | --- |
| V1 | ANNUAL rates GOOD | PhotoRunSaveTest, `rate OK rates an unrated item GOOD, or NO_ISSUE for ANNUAL, and links the photo` |
| V2 | an existing rating is overwritten | PhotoRunSaveTest, `rate OK off, an existing rating and an item without the OK status keep their rating` |
| V3 | rate OK off still rates | PhotoRunSaveTest, `rate OK off, an existing rating and an item without the OK status keep their rating` |
| V4 | a refused photo keeps the rating | PhotoRunSaveTest, `a refused photo rolls the rating back` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

## PR summary

### What
One command for a photo run photo: attach, and rate an unrated item OK.

### Why / Intent
U1 and the photo run of `plans/capture-2.md`: one tap per good item.

### How / Behaviour
In one transaction: rate the item with `okStatus` when `rateOk` is set and it is unrated and allows the status, then record the photo by stable id. A refused photo rolls back the rating.

### System impact
No caller yet; wave 2b connects the camera.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`PhotoRunSaveTest` has 3 tests on real SQLite. Six mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-RUN-SAVE, plan `plans/capture-2.md`.

### Docs
None.

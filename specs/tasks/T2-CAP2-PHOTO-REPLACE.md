---
id: T2-CAP2-PHOTO-REPLACE
title: PhotoReplacer records a retake on the target of the old photo and removes the old photo in the same transaction
status: todo
depends_on: [T2-CAP2-ITEM-PHOTO, T2-PHOTO-COMPENSATION-REFERENCES]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoReplace.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoReplaceTest.kt
  - specs/tasks/T2-CAP2-PHOTO-REPLACE.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHEN the old photo is active and the plan has another content hash, PhotoReplacer.replace shall record the new photo on the room, privacy flag and item of the old photo, then soft-delete the old photo, in one transaction.
  - R2. IF the old photo is missing or already removed, THEN replace shall record nothing and return OldPhotoNotActive.
  - R3. IF the recorder refuses the new photo, THEN replace shall keep the old photo active and return Refused with the rejection.
  - R4. The new photo shall name the item by the stable id of the old photo when it has one, and by its item row otherwise.
  - R5. IF the removal of the old photo fails, THEN replace shall throw, and the transaction shall keep the old photo and record no new photo.
  - R6. IF the plan has the content hash of the active old photo, THEN replace shall not call the recorder, shall soft-delete the old photo and shall return SameContentOldRemoved.
  - R7. replace shall call no NewAssetDiscard and delete no file of its own; only the compensation of the recorder discards a new file.
  - R8. WHILE another active photo names the file of the removed old photo, OrphanedAssetCleanup shall keep that file.
forbid:
  - A change to a frozen path, to Photo.sq or to PhotoAssociationRecorder
  - A file deletion or a NewAssetDiscard call in PhotoReplacer
non_goals:
  - "The camera flow of Retake and its mapping of each result to the publication lease (wave 2b)"
  - "File deletion: OrphanedAssetCleanup, pending marker recovery and the compensation of the recorder keep their rules (section Files)"
  - "A retake with the hash of another active photo of the room. The recorder throws on idx_photo_active, as for any new photo, and the old photo stays"
acceptance:
  - "A1 [R1][R8] PhotoReplaceTest - a room photo with the privacy flag is replaced. The new photo has the same room, no item and the flag. The old photo has deleted_at. A photo of another room reuses the old file. OrphanedAssetCleanup.run keeps that file until this photo is removed too (dod)."
  - "A2 [R1][R4] PhotoReplaceTest - an item photo with privacy saved before its rating is retaken before and after the rating, and a photo of the item row is retaken. Each retake keeps the item, the stable id and the flag. The item row with its rating and note stays, and the room holds the room photo and the two last retakes (dod)."
  - "A3 [R2][R5] PhotoReplaceTest - a removed old photo returns OldPhotoNotActive and records no new row. A trigger that aborts the removal makes replace throw. After finalize, a same-content retake throws, because its soft delete changes no row. The old photo stays active with no new row (dod)."
  - "A4 [R3] PhotoReplaceTest - after finalize the result is Refused, the old photo stays active and no new row exists (dod)."
  - "A5 [R6][R7] PhotoReplaceTest - a retake with the hash of the old photo returns SameContentOldRemoved, for a reuse plan and for a new-asset plan. No new row exists, each old photo has deleted_at, and discard is never called. The room of the old room photo holds no photo. OrphanedAssetCleanup lists the old file of the item photo and not the old file another photo still names (dod)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoReplaceTest"
dod_exit: 0
dod_assert: PhotoReplaceTest passes on real SQLite - a retake takes the target of the old photo by stable id or item row and removes it in one transaction. A same-content retake records nothing, removes the old photo and deletes no file. A removed old photo records nothing, a failed removal or a refused retake keeps the old photo, and the cleanup keeps a shared old file.
review_gate: codex {verdict:pass}
budget: 199
size_exception: "The owner pre-approved card growth below 200 lines for this card (orchestrator brief, 2026-12-20). The same-content ruling and the shared-file check add about 25 test lines."
hygiene: R4 mutants, each must fail a named test - the old photo is not removed (A1, A2); the stable id is lost (A2); the privacy flag is lost (A1); a removed old photo is still replaced (A3); the target names both item routes (A2); a failed removal is ignored (A3); a soft delete that changes no row is accepted (A3); an item-row photo becomes a room photo (A2); the same-content check is removed (A5); a same-content retake keeps the old photo (A3, A5); a same-content retake discards the plan path (A5); a same-content retake returns OldPhotoNotActive (A5); the same-content check compares rel_path, not the hash (A5)
doc_sync: None after merge.
---

# T2-CAP2-PHOTO-REPLACE

## Deliverable
`PhotoReplacer.replace(oldPhotoId, plan, photoId, source, exifTimeMs, discard)` records a retake on the target of the old photo and removes the old photo in the same transaction.
New: `PhotoReplaceResult`, `PhotoReplacer` in `core/media/PhotoReplace.kt`, and `PhotoReplaceTest`.

## Why
`context/DESIGN.md` (Photo run): Retake replaces the photo on the same target and removes the replaced photo in the same operation.
Section 1 of `plans/capture-2.md`: the replace command keeps the old photo until the new one is saved.
Codex held the card on 2026-12-20 (agree-T2-CAP2-PHOTO-REPLACE-1, WAIT) for four points. The sections below answer them:
- The same-content retake: section Owner ruling.
- Issue #621 first: this card depends on T2-PHOTO-COMPENSATION-REFERENCES.
- A shared old file: A1 and R8.
- The budget: section Size estimate.

## Owner ruling
A byte-identical retake has the content hash of the old photo. `idx_photo_active` (`Photo.sq:39`) allows one active row per room and hash, so the recorder would throw.
On 2026-12-20 (about 03:05Z) the owner ruled: "Fail, remove old too: replace reports failure and the old photo is soft-deleted anyway, so that room or item ends with no photo until the user takes another one."

## Design notes
- The target comes from the old row: room instance, privacy flag, and the stable id when set, else the item row. The caller cannot move a retake to another target.
- `PhotoTarget` takes one item route: an item row or a stable id. A photo saved by stable id holds both after the first rating, so its retake passes the stable id, and `insertItemPhoto` finds the item row again.
- The old row is read inside the transaction. The same-content check runs next, then the recorder. The soft delete runs only after `Recorded` or on the same content.
- The same-content check compares the content hash of the plan with the hash of the old row. `SameContentOldRemoved` is its distinct failure result.
- In a finalized inspection the soft delete changes no row. A same-content retake there throws (R5); a retake with another hash returns `Refused` first (R3).
- The camera ingest runs its record step inside the `PhotoAssetLock` hold of `VerifiedAssetWorkflow` (issue #620). Wave 2b calls `replace` in that step.

## Files
`replace` deletes no file (R7). The existing rules decide each file:
- A reuse plan wrote no bytes. After the soft delete, `OrphanedAssetCleanup` removes the old file only once no active row names it (`orphanedAssets`, `Photo.sq:154`).
- A new-asset plan with the old hash appears when the old file is gone from disk (`PhotoIngest.verifyReuseExists`). No row names its bytes.
- On `OldPhotoNotActive` and `SameContentOldRemoved` the recorder did not run. The publication lease of `VerifiedAssetWorkflow` owns a new file, and wave 2b keeps its pending marker.
- `PendingPhotoAssetCleanup` then removes that file, because no row of the new photo id names it.
- On `Refused` or a recorder throw, the compensation of the recorder decides a new file. After T2-PHOTO-COMPENSATION-REFERENCES it keeps a path any active row names (`hasActiveReferenceToRelPath`) and discards it otherwise.
- On a failed removal (R5) no compensation runs: the recorder returned `Recorded`, or it did not run for the same content. The rollback leaves a new file to the publication lease, as above.

## Size estimate
A prototype on origin/master 8a8958f5, with the prototypes of T2-PHOTO-COMPENSATION-REFERENCES-SQL and T2-PHOTO-COMPENSATION-REFERENCES applied, changes 156 lines.
It has 45 lines in the new `PhotoReplace.kt` and 111 in the new test.
The budget counts the added and deleted lines of every file in the card PR, run records included. Its cap is 199.
The owner pre-approved growth below 200 lines. Section PR summary is written at registration, so the lane adds no PR summary.
The card files of T2-PENDING-SHARED-FILE and T2-PHOTO-REUSE-CLEANUP-LOCK grew 15 and 26 lines in their PRs. The planning estimate is 182 lines.
IF the card PR exceeds 199 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PhotoReplaceTest` passes.

## Prototype evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master 8a8958f5. The prototypes of both #621 cards (`_local/orch-2026-12-19/issue-621/proto-A.diff` and `proto-B.diff`) were applied first.
- RED, test only: exit 1 in 19 s with `PhotoReplace.kt` set aside, `Unresolved reference 'PhotoReplacer'`.
- GREEN: exit 0 in 22 s. PhotoReplaceTest 4/4.
- X8 restores the order of the registered card: record first, then remove. The same-content test then fails with `UNIQUE constraint failed: photo.room_instance_id, photo.content_hash`.
- Control M0 rewrote the unchanged bytes and passed. Each mutant ran alone, and `PhotoReplace.kt` was restored and compared by SHA-256.

| Mutant | Change | Failing test |
| --- | --- | --- |
| X1 | the old photo is not removed | A1, A2, A3 |
| X2 | the new photo loses the stable id | A2 |
| X3 | the new photo loses the privacy flag | A1, A2 |
| X4 | a removed old photo is still replaced | A3 |
| X5 | the target names both the item row and the stable id | A2 |
| X6 | a failed removal is ignored (`runCatching`) | A3 |
| X7 | a photo of an item row is retaken as a room photo | A2 |
| X8 | the same-content check is removed, so the recorder runs | A3, A5 |
| X9 | a same-content retake keeps the old photo | A3, A5 |
| X10 | a same-content retake discards the plan path | A5 |
| X11 | a same-content retake returns OldPhotoNotActive | A5 |
| X12 | the same-content check compares rel_path, not the hash | A5 |
| X13 | a soft delete that changes no row is accepted | A3 |

The tests: A1 `a room photo is replaced on the same room, and the cleanup keeps the old file while another photo names it`. A2 `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay`. A3 and A4 `a removed old photo, a failed removal and a refused new photo record nothing and keep the old photo`. A5 `a retake with the hash of the old photo records nothing, removes the old photo and deletes no file`.

## Attempt evidence
Run of 2026-12-20 by the orch lane (goal g-20261220100450-2835ed) on base 6b21a806. Full logs are in the lane folder.

| Item | Proof | Result |
| --- | --- | --- |
| A6 | DoD on RED commit f02d34d4, test only: exit 1, `Unresolved reference 'PhotoReplacer'` | RED |
| A6 | DoD with a stub `replace` that returns OldPhotoNotActive: exit 1, 4 tests completed, 4 failed on assertions | RED |
| A1 | `a room photo is replaced on the same room, and the cleanup keeps the old file while another photo names it` | pass |
| A2 | `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay` | pass |
| A3, A4 | `a removed old photo, a failed removal and a refused new photo record nothing and keep the old photo` | pass |
| A5 | `a retake with the hash of the old photo records nothing, removes the old photo and deletes no file` | pass |
| DoD | GREEN: exit 0 in 36 s, PhotoReplaceTest 4/4 | pass |

Guard sweep, on PhotoReplace.kt SHA-256 6d20d7f2: M0 control passes. X1 to X13 of the table above each exit 1, and the named tests fail.

## PR summary

### What
One command for a retake: the new photo takes the old target, and the old photo is removed.

### Why / Intent
The Retake rule of the photo run page contract, and the owner ruling of 2026-12-20 on a same-content retake.

### How / Behaviour
In one transaction: read the active old photo, record the new one on its target, then soft-delete the old one.
A retake with the hash of the old photo records nothing, soft-deletes the old photo and returns `SameContentOldRemoved`.

### System impact
No caller yet; wave 2b connects Retake. No file is deleted by `replace`.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`PhotoReplaceTest` has 4 tests on real SQLite. Thirteen mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-PHOTO-REPLACE, plan `plans/capture-2.md`.

### Docs
None.

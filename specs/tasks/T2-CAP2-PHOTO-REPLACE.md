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
  - R1. WHEN the old photo is active, PhotoReplacer.replace shall record the new photo on the room, privacy flag and item of the old photo, then soft-delete the old photo, in one transaction.
  - R2. IF the old photo is missing or already removed, THEN replace shall record nothing and return OldPhotoNotActive.
  - R3. IF the recorder refuses the new photo, THEN replace shall keep the old photo active and return Refused with the rejection.
  - R4. The new photo shall name the item by the stable id of the old photo when it has one, and by its item row otherwise.
  - R5. IF the removal of the old photo fails, THEN replace shall throw, and the transaction shall keep the old photo and record no new photo.
forbid:
  - A change to a frozen path or to PhotoAssociationRecorder
non_goals:
  - "The camera flow of Retake (wave 2b)"
  - "File deletion: the existing `OrphanedAssetCleanup` removes the file of the soft-deleted photo when no active photo names it"
acceptance:
  - "A1 [R1] PhotoReplaceTest - a room photo with the privacy flag is replaced: the new photo has the same room, no item, the flag, and the old photo has deleted_at (dod)."
  - "A2 [R1][R4] PhotoReplaceTest - an item photo with privacy saved before its rating is retaken before and after the rating, and a photo of the item row is retaken. Each retake keeps the item, the stable id and the flag. The item row with its rating and note stays, and the room holds the room photo and the two last retakes (dod)."
  - "A3 [R2][R5] PhotoReplaceTest - a removed old photo returns OldPhotoNotActive and records no new row. A trigger that aborts the removal makes replace throw, and the old photo stays active with no new row (dod)."
  - "A4 [R3] PhotoReplaceTest - after finalize the result is Refused, the old photo stays active and no new row exists (dod)."
  - "A5 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoReplaceTest"
dod_exit: 0
dod_assert: PhotoReplaceTest passes on real SQLite - a retake takes the target of the old photo by stable id or item row and removes it in one transaction, a removed old photo records nothing, and a failed removal or a refused retake keeps the old photo.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - the old photo is not removed (A1); the stable id is lost (A2); the privacy flag is lost (A1); a removed old photo is still replaced (A3); the target names both item routes (A2); a failed removal is ignored (A3); an item-row photo becomes a room photo (A2)
doc_sync: None after merge.
---

# T2-CAP2-PHOTO-REPLACE

## Deliverable
`PhotoReplacer.replace(oldPhotoId, plan, photoId, source, exifTimeMs, discard)` records a retake on the target of the old photo and removes the old photo in the same transaction.
New: `PhotoReplaceResult`, `PhotoReplacer` in `core/media/PhotoReplace.kt`, and `PhotoReplaceTest`.

## Why
`context/DESIGN.md` (Photo run): Retake replaces the photo on the same target and removes the replaced photo in the same operation.
Section 1 of `plans/capture-2.md`: the replace command keeps the old photo until the new one is saved.

## Design notes
- The target comes from the old row: room instance, privacy flag, and the stable id when set, else the item row. The caller cannot move a retake to another target.
- `PhotoTarget` takes one item route: an item row or a stable id. A photo saved by stable id holds both after the first rating, so its retake passes the stable id, and `insertItemPhoto` finds the item row again.
- The old row is read inside the transaction. The recorder runs next, and the soft delete runs only after `Recorded`.
- The recorder compensates its own refusal and failure. On `OldPhotoNotActive` the recorder did not run; the publication lease of `VerifiedAssetWorkflow` owns the staged file.

## Size estimate
A prototype on the stack of the six earlier cards changes 126 lines: 39 in the new `PhotoReplace.kt` and 87 in the new test.
The budget of 150 is the cap; 1.25 times the count is 157. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PhotoReplaceTest` passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied:
- RED, test only: exit 1 in 23 s on the stack of all fourteen prototypes with `PhotoReplace.kt` set aside, on the test before its retake of an item-row photo, `Unresolved reference 'PhotoReplacer'`.
- GREEN and control on the final test: exit 0 in 37 s on the stack of all fourteen prototypes. PhotoReplaceTest 3/3.
- Control of the first mutant batch: the same DoD on the stack of all fourteen prototypes with the test before its retake of an item-row photo, exit 0 in 22 s. PhotoReplaceTest 3/3.

| Mutant | Change | Failing test |
| --- | --- | --- |
| X1 | the old photo is not removed | PhotoReplaceTest, `a removed old photo, a failed removal and a refused new photo record nothing and keep the old photo`; PhotoReplaceTest, `a room photo is replaced on the same room and the old photo is removed`; PhotoReplaceTest, `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay` |
| X2 | the new photo loses the stable id | PhotoReplaceTest, `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay` |
| X3 | the new photo loses the privacy flag | PhotoReplaceTest, `a room photo is replaced on the same room and the old photo is removed`; PhotoReplaceTest, `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay` |
| X4 | a removed old photo is still replaced | PhotoReplaceTest, `a removed old photo, a failed removal and a refused new photo record nothing and keep the old photo` |
| X5 | the target names both the item row and the stable id | PhotoReplaceTest, `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay` |
| X6 | a failed removal is ignored and the new photo stays | PhotoReplaceTest, `a removed old photo, a failed removal and a refused new photo record nothing and keep the old photo` |
| X7 | a photo of an item row is retaken as a room photo | PhotoReplaceTest, `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay` |

The first revision passed both item ids to `PhotoTarget`, so a retake after the rating threw. X5 restores that fault. X7 needs the retake of a photo of the item row, which the final test adds. X5 and X7 ran on the final test; X1 to X4 and X6 ran on the test before it.
Each mutant ran alone on the stack of all fourteen prototypes, and its file was restored and compared by SHA-256.

## PR summary

### What
One command for a retake: the new photo takes the old target, and the old photo is removed.

### Why / Intent
The Retake rule of the photo run page contract.

### How / Behaviour
In one transaction: read the active old photo, record the new one on its target, then soft-delete the old one.

### System impact
No caller yet; wave 2b connects Retake.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`PhotoReplaceTest` has 3 tests on real SQLite. Seven mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-PHOTO-REPLACE, plan `plans/capture-2.md`.

### Docs
None.

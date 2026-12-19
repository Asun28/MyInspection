---
id: T2-PENDING-SHARED-FILE
title: Pending photo recovery keeps a JPEG that another active photo names, and deletes it only when no active photo names it
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-COMPARE-PANES, T2-CAP2-PHOTO-REPLACE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupRunner.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/PendingPhotoAssetCleanup.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupRunnerTest.kt
  - specs/tasks/T2-PENDING-SHARED-FILE.md
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "Pending recovery took the deleted_at of the marker's own photo row as the liveness of the file. Reuse lets an active row of another photo name the same rel_path, so recovery deleted a file that orphanedAssets keeps."
  same_class: "OrphanedAssetCleanup rechecks orphanedAssets before each delete. ImportCommitRecovery.discard deletes only photos of an import without a receipt, which no row names. PhotoAssociationRecorder.compensate keeps an own-row check for a retried photo id; it is a non-goal."
requirements:
  - R1. WHEN the row of a pending marker's photo id is soft-deleted and names the marker's JPEG path, and another active photo row names that path, the runner shall keep the JPEG and clear the marker as readopted.
  - R2. IF a marker is well formed, its lease is acquired, its JPEG is a safe leaf and no active photo row names the path, THEN the runner shall delete the JPEG before it clears the marker, as before.
  - R3. The runner shall judge a photo row active by its own deleted_at alone, as orphanedAssets does, so a photo of a discarded draft keeps the file in the Undo window.
  - R4. WHEN the marker of R1 is malformed, the runner shall readopt the JPEG and remove the marker, where the base rejected the marker and kept it.
  - R5. The KDoc of PendingPhotoReference and of PendingPhotoAssetCleanup shall each state (a) that the row of the marker's photo id must name the marker's exact path, and (b) that any active row, a reusing row included, may name it.
forbid:
  - A change to a frozen path, a new query or dependency, or a content hash as proof that a path is referenced
non_goals:
  - "Option A of issue 605, an exact-path live-reference query in the frozen Photo.sq. It would also cover a marker whose own photo row is missing or names another path. No writer creates such a row (Design notes); the owner decides on that version review."
  - "An ingest that reads a reuse path, pauses, and records its row after the check. OrphanedAssetCleanup has the same window; it is a separate follow-up."
  - "Locked, unsafe-leaf and no-follow handling, which this card does not change; the existing tests of A5 hold them."
  - "The own-row check of PhotoAssociationRecorder.compensate for a retried photo id."
  - "Historical cross-id aliases, a non-goal of T2-PHOTO-ORPHAN-CLEANUP-SCHEDULER."
acceptance:
  - "A1 [R1] PhotoOrphanCleanupRunnerTest - photo-a, soft-deleted with its marker, and photo-b of another room name one JPEG. Two passes read SUCCESS, call no deleter, keep the bytes and clear the marker (dod)."
  - "A2 [R3] PhotoOrphanCleanupRunnerTest - with the draft of photo-b discarded, a pass readopts the JPEG and keeps its bytes (dod)."
  - "A3 [R2] PhotoOrphanCleanupRunnerTest - after photo-b is removed too, the pending pass deletes the JPEG and its marker and reads SUCCESS (dod)."
  - "A4 [R4] PhotoOrphanCleanupRunnerTest - with a truncated marker in the case of A1, two passes read SUCCESS, call no deleter, keep the bytes and remove the marker (dod)."
  - "A5 PendingPhotoAssetCleanupTest and OrphanedAssetCleanupTest, with their malformed-marker, locked-marker and no-follow cases, pass unchanged in the same Gradle run (dod)."
  - "A6 [R5] The two KDoc comments state (a) and (b) of R5 (reviewer-verified against the diff)."
  - "A7 RED first - with the new tests on the base of this card, the DoD exits 1; the exit code and the failing tests are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupRunnerTest" --tests "nz.myinspection.core.media.PendingPhotoAssetCleanupTest" --tests "nz.myinspection.core.media.OrphanedAssetCleanupTest"
dod_exit: 0
dod_assert: PhotoOrphanCleanupRunnerTest passes on real SQLite - a pending JPEG that another active photo names keeps its bytes on two passes, behind a malformed marker and through a draft discard, and a JPEG that no active photo names is still deleted. PendingPhotoAssetCleanupTest and OrphanedAssetCleanupTest pass.
review_gate: codex {verdict:pass}
budget: 123
hygiene: R4 mutants, each must fail a named test - the runner reads only the own row's deleted_at (A1, A2, A4); a soft-deleted row always counts as active (A3); liveness skips a photo of a discarded draft (A2)
doc_sync: None after merge.
---

# T2-PENDING-SHARED-FILE

## Deliverable
Pending photo recovery keeps a JPEG that another active photo names, and deletes it only when no active photo names it (issue #605).
Changed: the `findPhoto` reference of `PhotoOrphanCleanupRunner`, two KDoc comments in `PendingPhotoAssetCleanup.kt`, and four tests in `PhotoOrphanCleanupRunnerTest`.

## Why
Issue #605 is a release blocker for persisted photo capture.
Photo A keeps its pending marker after its commit. Photo B in another room reuses A's file through `PhotoIngest.plan`. Then A is soft-deleted.
`PendingPhotoAssetCleanup.recover` (`PendingPhotoAssetCleanup.kt:121`) reads only A's row, deletes the file and clears the marker.
The worker reports SUCCESS, and B has lost its bytes.
`orphanedAssets` (`Photo.sq:154`) already keeps that path, because B is active. Only the pending path ignores B.
T2-CAP2-DRAFT-CLEANUP and T2-CAP2-PHOTO-REPLACE add more soft deletes, and each can reach this path.

## Design notes
- In `findPhoto`, the runner reads `orphanedAssets()` only when the marker's photo row is soft-deleted.
- `findPhoto` runs under the marker lease, or under the lock of a malformed marker.
- That row names its `rel_path`. So the path is in `orphanedAssets()` exactly when no active row names it.
- The pending path and `OrphanedAssetCleanup` then share one liveness rule: a row with `deleted_at` NULL.
- `orphanedAssets` does not read the room or the inspection. A photo of a discarded draft stays active through the Undo window, so its file stays.
- `selectActiveAssetIdentitiesByPath` skips such a photo, so the card does not use it.
- A readopted marker is cleared with `RECORDED`. `OrphanedAssetCleanup` then owns the file. It deletes the file after the last row that names it is soft-deleted.
- A malformed marker reads the same reference. R4 is an exception to the issue's request to keep malformed-marker behaviour.
- Under R4 the JPEG stays, as for an exact active row, and the marker goes. The base rejected the marker, so the worker failed on every pass.
- The own row is enough for every path that a writer creates today:
  - A new path embeds the id of its own row (`MediaPaths.photoRelPath`). Camera and import create a marker only for such a path.
  - Reuse copies only a path that an active row names. `ImportDraftWriter` derives each path from its own photo id.
  - `rel_path` is written only at insert. No query hard-deletes a photo row or clears its `deleted_at`.
  - So a row names a marker's path only if the marker's own photo row names it.
  - This is a caller invariant: `PhotoAssociationRecorder` does not check that a plan path names its photo id. Option A would not depend on it.
- Ordered case only. Once no active row names a path, a new row can name it only through a reuse plan read before that.
- That window also exists for `OrphanedAssetCleanup`. It is a non-goal and a separate follow-up.

## Size estimate
A prototype on aae7fc46 changes 99 lines: 5 in `PhotoOrphanCleanupRunner.kt`, 11 in `PendingPhotoAssetCleanup.kt` and 83 in `PhotoOrphanCleanupRunnerTest.kt`.
The budget of 123 is 1.25 times that count, rounded down.
The card file does not count, as the template states for every card.
The card is registered in its own commit before the run. The card PR then carries only the run records that the loop writes into this file.
Those run records were 20 lines in PR 593 and 61 lines in PR 592.

The issue caps the whole change at 149 added plus deleted lines, "including tests and any accompanying files".
The run meets that cap under both readings, so it needs no owner ruling.
- The template's reading: code, tests and other files count, and this card file does not. The prototype's 99 lines are within 149.
- The strict reading: the card PR, run records included, stays within 149 lines.
- So the lane keeps the run records it writes into this file within 50 changed lines.
- IF the card PR would exceed 149 changed lines, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master aae7fc46:
- RED, tests only: the DoD exits 1 in 26 s, PhotoOrphanCleanupRunnerTest 12/15. A1 fails with readopted `[]` and the JPEG deleted. A2 fails because the deleter ran. A4 fails with readopted `[]`, as the base rejects the marker. A3 passes on the base, as R2 keeps that behaviour.
- GREEN: the DoD below is the green run.
- DoD: exit 0 in 43 s. PhotoOrphanCleanupRunnerTest 15/15, PendingPhotoAssetCleanupTest 26/28 with 2 skipped, OrphanedAssetCleanupTest 10/11 with 1 skipped. The skips are the existing symbolic-link cases, which this Windows host cannot create.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | `active` reads only the own row's `deleted_at` | PhotoOrphanCleanupRunnerTest, `runner keeps a pending JPEG that an active photo of another room names, on two passes`; PhotoOrphanCleanupRunnerTest, `runner keeps a shared pending JPEG while the draft of its active photo is discarded`; PhotoOrphanCleanupRunnerTest, `runner readopts a shared JPEG behind a malformed marker, on two passes` |
| M2 | a soft-deleted row always counts as active | PhotoOrphanCleanupRunnerTest, `runner still deletes a shared pending JPEG once no active photo names it` |
| M3 | liveness from `selectActiveAssetIdentitiesByPath`, which skips a photo of a discarded draft | PhotoOrphanCleanupRunnerTest, `runner keeps a shared pending JPEG while the draft of its active photo is discarded` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

Lane run of 2026-12-19 on origin/master 4d3959a7:
- RED at d0d2e45a, tests only: the DoD exits 1. PhotoOrphanCleanupRunnerTest fails 3 of 15, with the same causes as the prototype.
- DoD on the candidate: exit 0. PhotoOrphanCleanupRunnerTest 15/15; the skips are the symbolic-link cases above.
- Guard sweep on the candidate: M1, M2 and M3 above each exit 1 and fail the same named tests. Each file was restored and compared by SHA-256.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `runner keeps a pending JPEG that an active photo of another room names, on two passes` | pass; RED on base |
| A2 | `runner keeps a shared pending JPEG while the draft of its active photo is discarded` | pass; RED on base |
| A3 | `runner still deletes a shared pending JPEG once no active photo names it` | pass; passes on base too (R2) |
| A4 | `runner readopts a shared JPEG behind a malformed marker, on two passes` | pass; RED on base |
| A5 | PendingPhotoAssetCleanupTest 28 (2 skipped), OrphanedAssetCleanupTest 11 (1 skipped), unchanged | pass |
| A6 | KDoc of `PendingPhotoReference` and `PendingPhotoAssetCleanup` | for R3 |
| A7 | RED line above | exit 1 |

## PR summary

### What
Pending photo recovery no longer deletes a JPEG that another active photo names.

### Why / Intent
Issue #605: a reused photo file lost its bytes when the photo that first wrote it was removed with its marker still present.

### How / Behaviour
When the marker's own photo row is soft-deleted, the runner asks `orphanedAssets()` whether an active row still names the path.
If one does, recovery readopts the file and clears the marker. A malformed marker in that case is now readopted, not rejected.

### System impact
The periodic photo cleanup worker. No schema, query or dependency change.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`PhotoOrphanCleanupRunnerTest` gains 4 tests on real SQLite. Three mutants each fail a named test.

### Risk
Low. A file that no active photo names is deleted as before.

### Ownership
Card T2-PENDING-SHARED-FILE, plan `plans/capture-2.md`, issue #605.

### Docs
None.

---
id: T2-PHOTO-REUSE-CLEANUP-LOCK
title: A photo reuse holds one process lock from its plan read to its row insert, and both orphan cleanups hold it from each liveness check to its delete
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoAssetLock.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/VerifiedAssetWorkflow.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/OrphanedAssetCleanup.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/PendingPhotoAssetCleanup.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImportPipeline.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupRunnerTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoStreamingWiringTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/VerifiedAssetWorkflowTest.kt
  - specs/tasks/T2-PHOTO-REUSE-CLEANUP-LOCK.md
sweep: "git grep on ae76c4ce in android/*/src/main of deleteNoFollow, NoFollowLeafDeletion.delete, discardIn, ReuseExistingAsset, planPhotoAsset and encodeStagePublishRecord. Deletes of photo files: OrphanedAssetCleanup.run, PendingPhotoAssetCleanup.recover, the compensation of PhotoAssociationRecorder (through MediaFileStore.discardIn) and ImportCommitRecovery.discard. Reuse plans: CameraPhotoIngestPipeline (inside VerifiedAssetWorkflow) and PhotoImportPipeline."
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "A reuse reads its path from an active row and inserts its own row later. A cleanup checks that no active row names a path and deletes the file later. No lock spans either pair, so a delete can fall between the plan read and the row insert."
  same_class: "The ingest calls of the PhotoAssociationRecorder compensation run inside the record step of VerifiedAssetWorkflow, so the workflow hold covers their delete. ImportCommitRecovery.discard deletes only the files of an import without a receipt. No active row names those files, so no reuse plan reads them."
requirements:
  - R1. WHEN a reused row is soft-deleted and a cleanup pass starts between the plan step and the record step of VerifiedAssetWorkflow, the pass shall keep the reused JPEG and readopt its pending marker.
  - R2. VerifiedAssetWorkflow shall run its plan, lease, publish, record and lease close steps in one hold of PhotoAssetLock, and it shall stage the encoded file before the hold.
  - R3. WHEN PhotoImportPipeline plans a reuse, it shall look up the reuse candidates, read the plan and record the reuse row in one hold of PhotoAssetLock.
  - R4. OrphanedAssetCleanup shall recheck each path and delete it in one hold of PhotoAssetLock, and PendingPhotoAssetCleanup shall recover each marker in one hold.
  - R5. A cleanup pass shall keep its results, decisions and liveness rule for each path that no reuse races, as on the base of this card.
forbid:
  - A change to a frozen path, including every query file under android/core/src/main/sqldelight/
  - A change to PhotoAssociationRecorder, PhotoRunSave or their transactions
  - A new dependency, a file lock or a second lock object
non_goals:
  - "Issue #621, the own-row check of PhotoAssociationRecorder.compensate. This card does not change it (section Shared hunks)."
  - "ImportCommitRecovery.discard and ImportPhotoPublishing of the report import commit. Discard deletes only the files of an import without a receipt, and no active row names those files. The holds of this card also cover a later reuse of a committed import file."
  - "A cleanup worker in another process. The app declares no android:process, so WorkManager runs the worker in the app process."
  - "A file that is missing before the plan. verifyReuseExists already turns that reuse into a new asset."
  - "The byte deletes of T5-LOCAL-MEDIA-RETENTION (todo). That card decides whether its deletes take PhotoAssetLock."
acceptance:
  - "A1 [R1][R2][R4] PhotoOrphanCleanupRunnerTest - photo-b plans a reuse of the JPEG of photo-a through VerifiedAssetWorkflow. In the plan step photo-a is soft-deleted and a pass starts on another thread. The test fails unless JMX lock info shows the pass waiting on the PhotoAssetLock monitor within 10 s. Photo-b then names the path, the JPEG stays, and the pass ends without error and reads SUCCESS (dod)."
  - "A2 [R1][R2][R4] PhotoOrphanCleanupRunnerTest - in the case of A1 with a pending marker, the pass readopts the JPEG, clears the marker and reads SUCCESS (dod)."
  - "A3 [R3] PhotoStreamingWiringTest - the PhotoAssetLock hold of PhotoImportPipeline contains the candidate lookup, the plan read and the return of the reuse record (dod)."
  - "A4 [R2] VerifiedAssetWorkflowTest - stage, encode and verify run without the lock. Plan, shouldPublish, lease, publish, record, lease finish and close run with it (dod)."
  - "A5 [R5] The other tests of PhotoOrphanCleanupRunnerTest, PhotoStreamingWiringTest, PhotoOrphanCleanupWiringTest, OrphanedAssetCleanupTest, PendingPhotoAssetCleanupTest and VerifiedAssetWorkflowTest pass unchanged, and :app:compileDebugKotlin succeeds, in the same Gradle run (dod)."
  - "A6 [R2][R4] The KDoc of PhotoAssetLock names each holder and its span. A reuse holds it from plan read to row insert, and each cleanup from liveness check to delete. It also states that the worker runs in the app process (reviewer-verified against the diff)."
  - "A7 RED first - with the new tests on the base of this card, the DoD exits 1 on the four new tests. Attempt evidence records the exit code and the failing tests."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupRunnerTest" --tests "nz.myinspection.core.media.PhotoStreamingWiringTest" --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" --tests "nz.myinspection.core.media.OrphanedAssetCleanupTest" --tests "nz.myinspection.core.media.PendingPhotoAssetCleanupTest" --tests "nz.myinspection.core.media.VerifiedAssetWorkflowTest" :app:compileDebugKotlin
dod_exit: 0
dod_assert: PhotoOrphanCleanupRunnerTest passes on real SQLite. A pass that starts between a reuse plan and its row waits on PhotoAssetLock and keeps the JPEG, with or without a marker. The workflow hold spans plan to lease close, after staging. The import hold covers its lookup, plan read and reuse record. Every test of the six classes that runs passes, and :app:compileDebugKotlin succeeds.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test. M1 the workflow takes no lock (A1, A2, A4). M2 the workflow holds the lock for the plan step only (A4). M3 OrphanedAssetCleanup takes no lock (A1). M4 OrphanedAssetCleanup locks the delete but not the recheck (A1). M5 PendingPhotoAssetCleanup takes no lock (A2). M6 import reads its plan before the hold (A3). M7 import records the reuse after the hold (A3). M8 withLock runs the block without the monitor (A1, A2, A4). M9 the workflow also stages and encodes in the hold (A4). M10 import looks up its reuse candidates before the hold (A3).
doc_sync: None after merge.
---

# T2-PHOTO-REUSE-CLEANUP-LOCK

## Deliverable
A photo reuse and the two orphan cleanups now share one process lock (issue #620).
Neither cleanup can delete a file between a reuse plan and its row.
New: `PhotoAssetLock` in `core/media/PhotoAssetLock.kt`.
Changed: the hold in `VerifiedAssetWorkflow`, `OrphanedAssetCleanup.run`, `PendingPhotoAssetCleanup.run` and the reuse branch of `PhotoImportPipeline`.
Tests: two race tests in `PhotoOrphanCleanupRunnerTest`, one hold test in `VerifiedAssetWorkflowTest`, one wiring test in `PhotoStreamingWiringTest`.

## Why
Issue #620 is a follow-up of #605 (T2-PENDING-SHARED-FILE, PR 624, a non-goal there).
A reuse reads the path of an active row in its plan step and records its own row later.
On ae76c4ce the camera plan runs in `CameraPhotoIngestPipeline.kt:68-72`, and its record step at lines 79-81.
The import plan runs at `PhotoImportPipeline.kt:64`, and its reuse record at line 124.
`OrphanedAssetCleanup.run` rechecks `orphanedAssets()` at `OrphanedAssetCleanup.kt:65` and deletes at line 70.
`PendingPhotoAssetCleanup.recover` reads the photo reference at `PendingPhotoAssetCleanup.kt:126` and deletes at line 131.
No lock spans either pair. If the reused row is soft-deleted in that interval, a pass can delete the file, and the new row names a missing file.
With the new tests on ae76c4ce, both race tests fail: the pass takes no lock and does not wait for the reuse row.

## Design notes
- The issue offers a shared lock or a failed insert with a new plan. The card takes the shared lock: it needs no new result type and no change to the recorder.
- `PhotoAssetLock` is one `synchronized` monitor in a Kotlin object. `withLock` is inline, so a `return` or `continue` in its block leaves the hold.
- `VerifiedAssetWorkflow` stages and encodes before the hold. The hold spans the plan, lease, publish and record steps, so concurrent captures wait only for those steps.
- The camera pipeline needs no change: its plan read and its record step already run inside the workflow.
- The import pipeline looks up its candidates and reads its plan in the hold. A reuse records and returns inside the hold.
- A new import asset leaves the hold and takes it again in the workflow. Its path embeds its own photo id, so no reuse plan names it.
- The final line of the import branch becomes `error(...)`, since a reuse always returns inside the hold.
- Each cleanup takes the hold per path or per marker, not per pass. It releases the lock between candidates.
- The monitor is not fair, so a cleanup can take it again before a waiting capture. The card gives no bound on that wait.
- The race tests use a fixed reuse plan. They prove the lock protocol, not the candidate query of a real ingest.
- No lock cycle can form. The record step opens its transactions inside the hold, so no caller of this card holds a database write while it waits for the lock.
- The cleanup takes no database write in the hold: only reads, file deletes and non-blocking marker leases.
- `PhotoRunSave` has no production caller yet, and `PhotoReplacer` is held. This card does not change them.
- A later card that wires either one must open its transaction inside the record step, not around the ingest.
- The cleanup worker runs in the app process: the app declares no `android:process`, and WorkManager then runs workers in that process.
- `orphanedAssets` and the liveness rule of T2-PENDING-SHARED-FILE do not change. The lock only orders the check and the delete against a reuse.

## Shared hunks (issue #621)
- #621 changes `PhotoAssociationRecorder.compensate` in `PhotoAssociation.kt` on ae76c4ce: its KDoc at lines 132-149 and its body at lines 150-170.
- It may also reword the class KDoc at lines 56-57 and the `RejectedByGuard` KDoc at lines 41-46. It needs a query in the frozen `Photo.sq` and tests in `PhotoAssociationRecorderTest`.
- This card changes no line of `PhotoAssociation.kt`, `Photo.sq` or `PhotoAssociationRecorderTest.kt`. The two cards share no file.
- So this card can run before an owner ruling on #621, and it does not block #621. Neither change depends on the other.
- The ingest calls of the compensation run inside the record step, so they run in the hold of R2. A path-wide check that #621 adds runs in the same hold.
- The lock does not fix the own-row check of #621. That check can still delete a shared file after a reuse row exists.
- Recorder calls outside the workflow take no lock, as in `PhotoAssociationRecorderTest`.

## Overlap with T2-CAP2-PHOTO-REPLACE (held)
- No shared file: that card allows `PhotoReplace.kt`, `PhotoReplaceTest.kt` and its card file. Its forbid on `PhotoAssociationRecorder` still holds.
- A retake soft-deletes the old photo, which can leave its path to cleanup. `PhotoReplacer` has no production caller yet.
- IF a later card wires the retake inside the record step, THEN its soft delete runs in the hold. A concurrent reuse then reads the path before the retake or not at all.
- Its non-goal on file deletion stays true: `OrphanedAssetCleanup` still deletes the file, now in the hold.
- Its open decisions stay open: the same-content retake (unique index of `Photo.sq:39`) and the order against #621.
- Its tests call the recorder outside the workflow, so they take no lock and need no change.

## Size estimate
A prototype on origin/master ae76c4ce changes 132 lines (126 added, 6 deleted) in eight files.
Production: 12 in the new `PhotoAssetLock.kt`, 5 in `VerifiedAssetWorkflow.kt`, 4 in `OrphanedAssetCleanup.kt`, 3 in `PendingPhotoAssetCleanup.kt` and 12 in `PhotoImportPipeline.kt`.
Tests: 63 in `PhotoOrphanCleanupRunnerTest.kt`, 23 in `VerifiedAssetWorkflowTest.kt` and 10 in `PhotoStreamingWiringTest.kt`.
Issue #620 states no line cap. The budget is 150, the cap of the drafter brief.
The budget counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget leaves 18 lines for run records. About 15 lines is the planning estimate.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of the six classes that runs passes, and `:app:compileDebugKotlin` succeeds.
- Skips: three existing symlink tests skip on a host without symlink rights, one in `OrphanedAssetCleanupTest` and two in `PendingPhotoAssetCleanupTest`. The four new tests never skip.
## PR summary
### What
A photo reuse and both orphan cleanups now share one process lock, `PhotoAssetLock`. Issue #620.
### Why / Intent
A cleanup could delete a reused file between the reuse plan and its new row. The new row then named a missing file.
### How / Behaviour
`VerifiedAssetWorkflow` holds the lock from plan to lease close, after staging. The import reuse holds it from candidate lookup to row insert. Each cleanup holds it per path, from liveness check to delete.
### System impact
Five media files change. No query, schema, recorder or dependency changes.
### Security
No new input, storage or permission.
### Tests and review
Two race tests wait on the lock through JMX. A hold test and a wiring test cover the other spans. R3 reviews the candidate.
### Risk
Medium. A capture can wait for one cleanup step. No caller waits for the lock while it holds a database write.
### Ownership
Media module of core and the app import pipeline.
### Docs
Not applicable.
## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1-A5 | DoD on the GREEN candidate: 6 classes, 77 tests, 3 symlink skips; race tests 5 reruns | exit 0, 0 failures |
| A6 | KDoc of `PhotoAssetLock.kt` | reviewer |
| A7 | DoD on RED commit 3ad3a107 (tests and the lock object only) | exit 1; the 4 new tests fail |
| Guards | Mutants M1-M10 of the hygiene line, with a rewrite and an unmutated control | 10 of 10 killed by their named tests |

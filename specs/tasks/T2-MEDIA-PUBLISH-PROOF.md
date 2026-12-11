---
id: T2-MEDIA-PUBLISH-PROOF
title: Real-directory tests prove repeated publish, no-overwrite, rollback and the protection of a referenced photo file
status: merged
depends_on: [T2-MEDIA-OWNED-DISCARD, T2-MEDIA-DISCARD-OWNER]
parallelizable_with: [T2-MEDIA-REUSE-PROBE]
allow_paths:
  - android/app/src/test/kotlin/nz/myinspection/app/media/MediaPublishProofTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoAssociationRecorderTest.kt
  - specs/tasks/T2-MEDIA-PUBLISH-PROOF.md
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. WHEN the media store publishes bytes to a photo path that already holds the same bytes, the media store shall keep the existing file and leave no temporary file.
  - R2. IF the media store publishes bytes to a photo path that holds different bytes, THEN the media store shall throw, keep the existing bytes and leave no temporary file.
  - R3. WHEN an ingest is rolled back, the compensation shall remove the file that this ingest published and no other file.
  - R4. WHILE an active photo row references a file, the recorder shall not delete that file on a same-photoId retry or on a rejected reuse.
forbid:
  - Any change to production sources; a finding against them becomes a follow-up issue or an owner amendment
  - Removing or weakening an assertion of another test
non_goals:
  - File symbolic links (T2-MEDIA-SYMLINK-PROOF)
  - The pending lease, whose real-directory tests are in PendingPhotoLeaseTest
acceptance:
  - "A1 [R1] MediaPublishProofTest in a real temporary directory - two copyInto calls with the same bytes to one photo path return the same file, the bytes are unchanged and the directory holds only that file (dod). Old A2, clause - repeated publish."
  - "A2 [R2] A copyInto of different bytes to an existing photo path throws IllegalStateException; the existing bytes are unchanged and the directory holds only that file (dod). Old A2, clause - no-overwrite."
  - "A3 [R3] After a published file and a neighbour file exist, discardIn(root) removes the published file and the neighbour keeps its bytes (dod). Old A2, clause - rollback."
  - "A4 [R4] PhotoAssociationRecorderTest, two new real-directory tests with the real SQLite recorder and a NoFollowLeafDeletion compensation - a guard rejection of a new asset removes the real file and reports orphanedFileRemains false; a same-photoId retry and a rejected reuse of a file that an active row references leave its bytes unchanged (dod). Old A2, clause - referenced file protection."
  - "A5 RED first - on base the DoD exits 1 because no test matches MediaPublishProofTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaPublishProofTest"
dod_exit: 0
dod_assert: PhotoAssociationRecorderTest with its two real-directory tests and MediaPublishProofTest pass - a repeated publish adopts the same bytes, different bytes are refused with the original intact and no temporary file, a rollback removes only the published file, and a referenced file survives a retry and a rejected reuse. On base it exits 1 because the app filter matches no test.
review_gate: codex {verdict:pass}
budget: 130
hygiene: R4 mutants in a scratch copy, each must fail a named test - make publish adopt the target when the content differs (A2); delete the temporary file only on success (A1, A2 through the directory listing); make the recorder compensation skip the winner-row check (A4)
doc_sync: TASK-BOARD row
---

# T2-MEDIA-PUBLISH-PROOF

## Deliverable
A test-only card. `MediaPublishProofTest` under `app/src/test/.../app/media/` covers publish and rollback on a real
directory through `MediaFileStore`. Two tests added to `PhotoAssociationRecorderTest` cover the referenced-file rules
of the recorder with real files and the `NoFollowLeafDeletion` primitive that `MediaFileStore.discardIn` uses.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
On base, publish and the recorder compensation are tested with fakes or through `SafeLogTest` only; old A2 asks for
real temporary directories. The symbolic link part of old A2 is in T2-MEDIA-SYMLINK-PROOF, because it needs a host
right that this card does not.

## Design notes
- Use `MediaTestDirs` from T2-MEDIA-OWNED-DISCARD for the temporary root and the property ids.
- Use the internal five-argument `copyInto` with `MediaFileStore::deleteIfPresent` and `SafeLog(SafeLogSink { })`,
  as `SafeLogTest` does; `SafeLog.android()` needs the Android runtime.
- The recorder tests reuse the fixture of `PhotoAssociationRecorderTest` (`draftFixture`, `finalize`, `newPlan`).
  The test comment says that the production compensation is `MediaFileStore.discardIn`, built on the same primitive.
- One Gradle build runs both test tasks. The app filter matches nothing on base, so the build fails there.
- New comments and messages are in English.

## Size estimate
Measured sketch: `MediaPublishProofTest` 58 lines, about 45 with `MediaTestDirs`; the recorder additions 42 lines
plus about 4 import lines. Attempt evidence about 10. Total about 101; budget 130. The card text is registered on base before the run, so only its
evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaPublishProofTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a repeated publish of the same bytes adopts the existing file and leaves no temporary file`: both calls return the same file, its bytes are `same` and the directory lists only `p.jpg` | pass |
| A2 | `a publish of different bytes throws, keeps the existing bytes and leaves no temporary file`: `IllegalStateException`, the bytes stay `original` and the directory lists only `p.jpg` | pass |
| A3 | `a rollback removes the published file and keeps the neighbour file`: `discardIn(root)` returns true, `p.jpg` is gone and `n.jpg` keeps `neighbour` | pass |
| A4 | `a guard rejection removes the real new file and reports no orphan`; `a same-photoId retry and a rejected reuse keep the real file that an active row references`. The DoD run: `MediaPublishProofTest` tests="3", `PhotoAssociationRecorderTest` tests="18", each skipped="0" | pass |
| A5 | RED on base 792e8cf8: DoD exit 1, `No tests found for given includes: [nz.myinspection.app.media.MediaPublishProofTest](--tests filter)` | pass |
| Guards | The DoD ran with `--continue` once with the publish and winner-row mutants, which touch disjoint modules, and once with the temporary-file mutant alone; production files were restored to SHA-256 20e054dc (`MediaFileStore.kt`) and be213505 (`PhotoAssociation.kt`). Publish adopts different content (`check(true \|\| sameContent(...))`): the A2 test fails, no exception thrown. Temporary file deleted only on success: the A2 test fails, `found [[p.jpg, p.jpg-....tmp]]`. Winner-row check skipped (`else if (false)`): the A4 retry test fails with `FileNotFoundException`, and the two older same-photoId tests fail | pass |

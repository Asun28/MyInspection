---
id: T2-MEDIA-DISCARD-OWNER
title: The photo recorder discards a new asset only when its path belongs to the property of the target room
status: todo
depends_on: []
parallelizable_with: [T2-MEDIA-PATH-SEGMENTS, T2-MEDIA-OWNED-DISCARD]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoAssociation.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoDiscardOwnerTest.kt
  - specs/tasks/T2-MEDIA-DISCARD-OWNER.md
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. WHEN PhotoAssociationRecorder compensates a WriteNewAsset plan, the recorder shall call the discard only if MediaPaths.isPhotoRelPathForProperty accepts the plan path for the property that resolvePathContext returns for the target room.
  - R2. IF the plan path belongs to another property, THEN the recorder shall not call the discard and shall report the compensation as failed, on the guard-rejection path and on the insert-failure path.
forbid:
  - Any change under android/app/, to the schema, or to the ReuseExistingAsset and same-photoId winner rules
  - Removing or weakening an assertion of another test
non_goals:
  - The no-follow file deletion itself (T2-MEDIA-OWNED-DISCARD)
acceptance:
  - "A1 [R1, R2] PhotoDiscardOwnerTest on the real SQLite fixture - a finalized inspection rejects a WriteNewAsset plan whose path is derived for another property; the discard is never called and the result is RejectedByGuard with orphanedFileRemains true (dod). Old A1, clause - another property cannot be deleted, guard path."
  - "A2 [R2] an insert that fails on a duplicate photo id, with a plan path of another property, never calls the discard, and the thrown failure carries the suppressed compensation failed message (dod). Old A1, clause - another property cannot be deleted, failure path."
  - "A3 [R1] Every existing test of PhotoAssociationRecorderTest passes unchanged in the second DoD arm, so an own-property new asset is still discarded and reuse and winner rules are unchanged (dod)."
  - "A4 RED first - on base the first DoD arm exits 1 because no test matches PhotoDiscardOwnerTest; with the test committed and production unchanged it exits 1 because both tests see a discard call. Both outputs are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoDiscardOwnerTest" && cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest"
dod_exit: 0
dod_assert: PhotoDiscardOwnerTest passes, then PhotoAssociationRecorderTest passes; the two Gradle builds run one after the other - a new asset whose path belongs to another property is never discarded on the guard and the failure path and is reported as left behind, and every existing recorder rule still holds. On base the first arm exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 115
hygiene: R4 mutants, each must fail a named test - compare the plan path with the inspection id in place of the property id (A3, the existing test a finalized inspection rejects the row and the just-landed bytes are discarded: its own-property path is then not discarded); skip the owner check on the insert-failure path only (A2); return true in place of false for a foreign path (A1)
doc_sync: TASK-BOARD row
---

# T2-MEDIA-DISCARD-OWNER

## Deliverable
`PhotoAssociationRecorder.compensate` takes the `PhotoTarget`, resolves the owner property with `resolvePathContext`,
and returns false without calling the discard when the plan path is not a photo path of that property. New test class
`PhotoDiscardOwnerTest` with the in-memory SQLite setup of `PhotoAssociationRecorderTest`.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
Old R1 says media writes accept only references that domain validation produced. On base the recorder passes any
WriteNewAsset path to the discard. The ownership check belongs in `:core`, next to the database that knows the owner:
then no `:app` call site has to pass a property id, and a test with the real SQLite fixture decides it.

## Design notes
- `resolvePathContext` throws for a missing room; the existing try block of `compensate` turns that into false.
- The existing liveness query and the winner rule stay; the owner check runs first.
- New comments and messages are in English.

## Size estimate
Measured sketch: `PhotoAssociation.kt` 13 added and 4 deleted (`git diff --numstat` on a scratch copy). Two tests 30
lines; class setup (driver, schema, recorder, fixture helper) about 22; imports about 14. Attempt evidence about 8.
Total about 91; budget 115. The card text is registered on base
before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoDiscardOwnerTest" && cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

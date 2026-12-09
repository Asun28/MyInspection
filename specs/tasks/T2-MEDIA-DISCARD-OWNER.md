---
id: T2-MEDIA-DISCARD-OWNER
title: The photo recorder discards a new asset only when its path belongs to the property of the target room
status: merged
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

## PR summary
### What
`PhotoAssociationRecorder` checks the owner property before it discards a new asset. New test class `PhotoDiscardOwnerTest` proves it on the real SQLite fixture.
### Why / Intent
On base the recorder passed any new-asset path to the discard. A path of another property could delete a file of that property. This is card 2 of 8 from `T2-MEDIA-ACCESS-BOUNDARY`.
### How / Behaviour
`compensate` takes the `PhotoTarget` and resolves the owner property with `resolvePathContext`. When `MediaPaths.isPhotoRelPathForProperty` refuses the plan path, it returns false and does not call the discard. The guard path then reports `orphanedFileRemains` true; the failure path adds the suppressed "compensation failed" cause.
### System impact
No public signature changes. No `:app` file, schema or `.sq` file changes. The reuse and same-photoId winner rules stay as they were.
### Security
A failed photo ingest can no longer delete a file in the folder of another property through the compensation.
### Tests and review
`PhotoDiscardOwnerTest` covers the guard path and the insert-failure path. `PhotoAssociationRecorderTest` passes unchanged. Three hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. A foreign path now stays on disk and is reported, which favours keeping a file over deleting one.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T2-MEDIA-DISCARD-OWNER.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a guard rejection never discards a new asset whose path belongs to another property` | pass |
| A2 | `a failed insert never discards a new asset whose path belongs to another property` | pass |
| A3 | Second DoD arm on fix commit 7568f848: `PhotoAssociationRecorderTest` 16 tests, 0 failures, 0 skipped; the file is unchanged | pass |
| A4 | Base 45f12166: first arm exit 1, `No tests found for given includes: [nz.myinspection.core.media.PhotoDiscardOwnerTest](--tests filter)`. Test commit 000f4bc4, production unchanged: first arm exit 1, `2 tests completed, 2 failed`, each `expected [[]] but found [[photos/...jpg]]` on the discard calls | pass |
| Guards | Each mutant ran alone under both arms, then the file was restored to its committed hash. Owner from `inspectionId` in place of `propertyId`: second arm exit 1, `a finalized inspection rejects the row and the just-landed bytes are discarded` and five other own-property tests fail. Owner check skipped on the insert-failure path only: first arm exit 1, A2 test fails. `true` in place of `false` for a foreign path: first arm exit 1, A1 and A2 tests fail. No mutant failed to compile. Equivalent: the liveness query runs before the owner check; when either throws the result is the same false | pass |

---
id: T2-CAP2-SVC-RETAKE
title: PhotoRun.replace retakes a photo on the target of the old one through the gate, and a retired assembly keeps the old photo
status: todo
depends_on: [T2-CAP2-SVC-HISTORY-PORT]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRun.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoRunCommandTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - specs/tasks/T2-CAP2-SVC-RETAKE.md
plan_ref: plans/capture-2.md
requirements:
  - R1. PhotoRun.replace shall run PhotoReplacer.replace on the assembly database inside gatedWrite and return its result as PhotoWrite.Done.
  - R2. IF the assembly is retired, THEN PhotoRun.replace shall return PhotoWrite.Unavailable, leave the old photo active, and call no discard.
  - R3. The public JVM surface of PhotoRun, PhotoWrite and their facade shall name no database, driver, transacter, query, file or path type.
forbid:
  - A change to a frozen path, or a file operation inside :core
non_goals:
  - "The run items, the run save and AppServices.photoRun (T2-CAP2-SVC-PHOTO-RUN)"
  - "The Retake control of the photo run (issue #706, screen fix 4)"
acceptance:
  - "A1 [R1] PhotoRunCommandTest - a retake of a room photo with a new photo id returns Replaced with that id, and that id is the one active photo of the room (dod)."
  - "A2 [R2] PhotoRunCommandTest - after retire(), a retake returns Unavailable, the old photo stays the one active photo, and nothing was discarded (dod)."
  - "A3 [R3] CommandSurfaceTest walks the PhotoRunKt facade and reaches PhotoRun and PhotoWrite.Done with no finding (dod)."
  - "A4 PhotoReplaceTest passes unchanged in the same Gradle run (dod)."
  - "A5 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without PhotoRun.kt the compile fails. With replace stubbed to return OldPhotoNotActive and write nothing, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PhotoRunCommandTest" --tests "nz.myinspection.core.media.PhotoReplaceTest" --tests "nz.myinspection.core.application.CommandSurfaceTest"
dod_exit: 0
dod_assert: PhotoRunCommandTest passes on real SQLite through ApplicationAssembly.assemble - a retake replaces the old photo in one write, and a retired assembly keeps it and discards nothing. PhotoReplaceTest and CommandSurfaceTest pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - replace skips gatedWrite (A2); replace returns OldPhotoNotActive without PhotoReplacer (A1); replace returns Replaced with the old photo id and writes nothing (A1)
doc_sync: None after merge.
---

# T2-CAP2-SVC-RETAKE

## Deliverable
`ApplicationAssembly.photoRun()` retakes a photo through the gate (issue #703, fix 3, first part).
New: `PhotoWrite`, `PhotoRun`, `PhotoRunCommand` with `replace`, and `photoRun()` in `core/application/PhotoRun.kt`; `PhotoRunCommandTest`; one facade root in `CommandSurfaceTest`.

## Why
Issue #703: no file under `android/app/src/main` names `PhotoReplacer`.
`PhotoReplacer` takes the database and a recorder that takes it too, which a screen must not receive.
Fix 3 of issue #703 does not fit in 120 lines. The retake comes first because it brings the shared types. T2-CAP2-SVC-PHOTO-RUN adds the run items and the run save.

## Design notes
- `replace` takes what the record step of an ingest holds: the plan, the photo id, the source, the EXIF time and the discard of a new file. The ingest calls it after the file is published, as `VerifiedAssetWorkflow` orders the steps.
- `PhotoWrite.Unavailable` follows `PhotoReplaceResult.OldPhotoNotActive`: nothing ran, and the publication lease of the ingest owns a new file.
- `PhotoWrite` is generic, so T2-CAP2-SVC-PHOTO-RUN returns `PhotoWrite<PhotoAssociationResult>` with no new type.
- The test retakes a room photo of `CaptureTestFixtures.insertRoomPhoto`. `PhotoReplaceTest` already covers an item photo and a refusal.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-HISTORY-PORT changes 119 lines: `PhotoRun.kt` 43, `PhotoRunCommandTest.kt` 74, `CommandSurfaceTest.kt` 2.
The first count was 122. The KDoc of `replace` was then reworded from four lines to one; no statement was joined.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## Attempt evidence
Run of 2026-12-23 (local date) by the orch lane (session 03bae268, goal g-20261223013155-bb0a58), on base 82097f39. Each step is one run of the `dod_command`.

| Step | Result |
| --- | --- |
| RED 1 (A5) at fcecfbbd: the new tests, no `PhotoRun.kt` | DoD exit 1 in 80 s, the test compile fails |
| RED 2 (A5) at b678d521: `replace` returns `OldPhotoNotActive` and writes nothing | DoD exit 1 in 112 s, 9 tests, the 3 of PhotoRunCommandTest failed on their assertions |
| First GREEN try at 57d5c0fd, with `--rerun` on the test task | DoD exit 1 in 51 s, 9 tests, 1 failed: a defect of the new test, see below |
| RED 2 again at 447dabc5: the corrected test and the same stub | DoD exit 1 in 33 s, 9 tests, the same 3 failed on their assertions |
| GREEN at 32eca088, with `--rerun` on the test task | DoD exit 0 in 31 s, 9 tests, 0 failed, 0 skipped |

RED 1 output, among others: `PhotoRunCommandTest.kt:48:37 Unresolved reference 'photoRun'` and `CommandSurfaceTest.kt:94:35 Unresolved reference 'PhotoWrite'`.

The RED 2 failures, the same in both runs:
- A1: `expected [Done(result=Replaced(photoId=new))] but found [Done(result=OldPhotoNotActive)]`.
- A2: `expected [Unavailable] but found [Done(result=OldPhotoNotActive)]`.
- The refused retake: `Expected value to be of type <PhotoReplaceResult$Refused>, actual <PhotoReplaceResult$OldPhotoNotActive>` (package names left out).

The test defect: TestNG runs all tests of a class on one instance, so the discard list of the refused retake was still filled when the retired test read it. `setUp` now clears the list. No assertion changed.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | PhotoRunCommandTest `a retake records the new photo as the one active photo of the room` | pass |
| A2 | PhotoRunCommandTest `a retired assembly keeps the old photo and discards nothing` | pass |
| A3 | CommandSurfaceTest `the assembly and command surface names no database, driver, transacter, query, file or path` | pass |
| A4 | PhotoReplaceTest, 4 tests, in the same Gradle run; the file has no change | pass |
| A5 | The rows RED 1 and RED 2 | exit 1 each time |
| Size | 116 added and 3 deleted lines outside this card file, of 120 | pass |

PhotoRunCommandTest also holds `a refused retake keeps the old photo and discards the new file`: the refusal of a finalized inspection comes back through the gate as `Done(Refused)` (R1).

Mutants on 32eca088, each alone with `--rerun`, then the file restored and compared with the commit. The unchanged file passed the same runner first. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 `replace` skips `gatedWrite` (this is the one guard of the change) | A2 |
| M2 `replace` returns `OldPhotoNotActive` without PhotoReplacer | A1, A2, the refused retake |
| M3 `replace` returns `Replaced` with the old photo id and writes nothing | A1, A2, the refused retake |
| M4 `replace` does not pass the given discard on | the refused retake |
| M5 `replace` drops the EXIF time | A1 |
| M6 `replace` writes the source CAMERA for every photo | A1 |
| M7 `PhotoRun` names the database type | A3 |

M4 to M7 are additions of this run.

The change of T2-CAP2-PUBLISH-SYNC (PR 722) keeps the order that this card relies on: `VerifiedAssetWorkflow` syncs the directory after the publish and runs `record` only after that sync returns.

## PR summary
### What
`ApplicationAssembly.photoRun()` now lets a screen retake a photo. Issue #703.
### Why / Intent
No screen could reach `PhotoReplacer`, because it takes the database.
### How / Behaviour
`PhotoRun.replace` runs `PhotoReplacer` inside the write gate of the assembly. The new photo takes the place of the old one in one transaction. A refused retake or a retired assembly keeps the old photo.
### System impact
No screen calls `photoRun()` yet. No schema or dependency changes.
### Security
The public types name no database, driver, query, file or path type. A test checks this.
### Tests and review
Three new tests use real SQLite in memory. Seven mutants each fail a named test. No test ran on a device.
### Risk
Low. The gate checks for a retired assembly only when a write starts. A retake with the same content as the old photo removes the old photo, as the owner ruled on 2026-12-20.
### Ownership
Card T2-CAP2-SVC-RETAKE, plan `plans/capture-2.md`.
### Docs
None. The plan already describes the members.

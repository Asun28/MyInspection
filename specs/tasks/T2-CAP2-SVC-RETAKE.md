---
id: T2-CAP2-SVC-RETAKE
title: PhotoRun.replace retakes a photo on the target of the old one through the gate, and a retired assembly keeps the old photo
status: merged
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

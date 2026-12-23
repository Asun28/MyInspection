---
id: T2-CAP2-SVC-PHOTO-RUN
title: PhotoRun lists the run items of a room and saves a run photo, so the rating and the photo commit together or not at all, and AppServices holds PhotoRun
status: merged
depends_on: [T2-CAP2-SVC-RETAKE]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRun.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoRunCommandTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - specs/tasks/T2-CAP2-SVC-PHOTO-RUN.md
plan_ref: plans/capture-2.md
requirements:
  - R1. PhotoRun.items shall return InspectionRepository.photoRunItems of the room.
  - R2. PhotoRun.save shall record the landed photo with PhotoAssociationRecorder.record inside PhotoRunSave.save and gatedWrite, so a rating that rateOk makes commits only with a recorded photo.
  - R3. IF the recorder refuses the photo, THEN PhotoRun.save shall return the refusal, roll back a rating that this save made, and leave the compensation of the new file to the recorder.
  - R4. IF the assembly is retired, THEN PhotoRun.save shall return Unavailable without rating, recording or discarding.
  - R5. AppComposition.compose shall build AppServices with PhotoRun from the assembly.
  - R6. WHEN rateOk is off, PhotoRun.save shall pass it to PhotoRunSave, so the photo is recorded on the item stable id and no rating is added.
forbid:
  - A change to a frozen path, or a file operation inside :core
non_goals:
  - "The camera and import pipelines of :app, which call save in their record step (issue #706, screen fix 4, after issue #704)"
  - "The path context, the reuse lookup, a room photo and an item photo outside a run (plan, wave 2b open item W1)"
acceptance:
  - "A1 [R1][R2] PhotoRunCommandTest - BED-WALL-01 is the one run item of the bedroom; a save with rateOk rates it GOOD, links the photo to its item row, and the run then lists no item (dod)."
  - "A2 [R3] PhotoRunCommandTest - a save for the panorama item KIT-ROOM-01 returns RejectedByGuard, leaves no item row, and the recorder discarded the new rel path once (dod)."
  - "A3 [R4] PhotoRunCommandTest - after retire(), save returns Unavailable, the bedroom holds no item row and no photo, and nothing was discarded (dod)."
  - "A4 [R5] AppCompositionTest reaches PhotoRun through compose, and the walk of AppServices finds no banned type (dod)."
  - "A5 [R6] PhotoRunCommandTest - with rateOk off, a save of BED-WALL-01 returns Recorded, the photo row holds item_stable_id BED-WALL-01, and the bedroom holds no item row (dod)."
  - "A6 PhotoRunSaveTest, CommandSurfaceTest and the retake tests of PhotoRunCommandTest pass in the same Gradle run (dod)."
  - "A7 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without items, save and AppServices.photoRun the compile fails. With items stubbed to an empty list and save passing rateOk false, A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PhotoRunCommandTest" --tests "nz.myinspection.core.application.PhotoRunSaveTest" --tests "nz.myinspection.core.application.CommandSurfaceTest" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppCompositionTest"
dod_exit: 0
dod_assert: PhotoRunCommandTest passes on real SQLite through ApplicationAssembly.assemble - the run items, a save that rates and links in one write, a save with rateOk off that adds no rating, a refusal with no rating, a retired assembly that writes nothing, and the retake. PhotoRunSaveTest, CommandSurfaceTest and AppCompositionTest pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - save passes rateOk false (A1); save passes rateOk true (A5); save hands the recorder a discard that does nothing (A2); save skips gatedWrite (A3)
doc_sync: None after merge.
---

# T2-CAP2-SVC-PHOTO-RUN

## Deliverable
`PhotoRun` lists the run items of a room and saves a run photo through the gate, and `AppServices` holds it (issue #703, fix 3, second part).
New: `items` and `save` of `PhotoRun` and `PhotoRunCommand` in `core/application/PhotoRun.kt`; four tests in `PhotoRunCommandTest`; `AppServices.photoRun`.

## Why
Issue #703: no file under `android/app/src/main` names `photoRunItems` or `PhotoRunSave`.
`PhotoRunSave` takes the database and a recorder that takes it too, which a screen must not receive.

## Design notes
- `save` takes the same record-step arguments as `replace` of T2-CAP2-SVC-RETAKE and returns `PhotoWrite<PhotoAssociationResult>`.
- `items` is a read and does not pass the gate, as no read of the existing commands does.
- The test inspection now stores `EVERY_RATED_ITEM`, so the bedroom item with no photo rule is a run item. The retake tests do not depend on the policy.
- The facade root of `CommandSurfaceTest` comes from T2-CAP2-SVC-RETAKE and walks `save` and `items` with no new line.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-RETAKE changes 70 lines: `PhotoRun.kt` 21, `PhotoRunCommandTest.kt` 44, `AppComposition.kt` 2, `AppCompositionTest.kt` 3.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

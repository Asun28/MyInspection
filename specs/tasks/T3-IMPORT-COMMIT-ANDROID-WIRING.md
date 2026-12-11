---
id: T3-IMPORT-COMMIT-ANDROID-WIRING
title: The no-follow import-photo publisher and the committer factory connect the report-import commit to the app's media and staging storage
status: todo
depends_on: [T3-IMPORT-COMMIT-LOCK, T3-IMPORT-COMMIT-ANDROID-ENCODER, T3-IMPORT-COMMIT-HISTORY, T2-MEDIA-STORE-SURFACE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/ImportPhotoPublishing.kt
  - android/app/src/main/kotlin/nz/myinspection/app/importing/ReportImportCommits.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/ImportPhotoMediaTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-ANDROID-WIRING.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN the committer publishes a staged import photo, ImportPhotoPublishing shall resolve the target through MediaFileStore.resolve, create its parent and publish through MediaFileStore.publishStaged, so a different file at the same path is never replaced.
  - R2. IF any parent of the target is a directory alias, THEN ImportPhotoPublishing shall throw before it creates a directory or moves a byte.
  - R3. WHEN ReportImportCommits builds a committer, it shall use the PhotoRuntimeStorage media root, the marker directory report-import under the STAGING_METADATA namespace, ImportPhotoJpegEncoder and ImportPhotoPublishing.
forbid:
  - A reference to MediaFileStore outside nz.myinspection.app.media (MediaSurfaceTest)
  - Any change to PhotoImportPipeline, MediaFileStore, the core commit package or the import screens
non_goals:
  - The import screens, when they call recover, and the device run (T3-REPORT-IMPORT-UI)
acceptance:
  - "A1 [R1] ImportPhotoMediaTest in real temporary directories (MediaTestDirs) - ImportPhotoPublishing publishes a staged file to a new photo path, creating its parent, with its bytes; a second staged file with other bytes at the same path throws IllegalStateException and the first bytes stay (dod). Supports old A1, clause - stages all media (the production publisher)."
  - "A2 [R2] With photos/own a directory alias (a junction on this host) to photos/other, publishing to photos/own/new-inspection/p.jpg throws IllegalArgumentException, and photos/other still holds only its i directory, so photos/other/new-inspection never appears (dod)."
  - "A3 [R3] ReportImportCommits.parts(mediaRoot, stagingDir, profile) - the marker directory is stagingDir/report-import and is not under the media root, the encoder is an ImportPhotoJpegEncoder and the publisher is ImportPhotoPublishing; create(context, db, profile) builds the committer from parts with PhotoRuntimeStorage and the STAGING_METADATA location (dod for parts)."
  - "A4 RED first - on base the DoD exits 1 because no test matches ImportPhotoMediaTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoMediaTest"
dod_exit: 0
dod_assert: ImportPhotoMediaTest passes in real temporary directories - the import publisher creates the parent and publishes a staged photo, never replaces different bytes, refuses a parent alias with nothing written in the other property, and the factory keeps markers in the staging namespace outside the media root with the Android encoder and this publisher. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 105
hygiene: R4 mutants, each must fail a named test - publish with Files.move and REPLACE_EXISTING in place of publishStaged (A1); create the parent from File(mediaRoot, relPath) before resolve (A2, photos/other/new-inspection appears); use the media root as the marker directory parent (A3)
doc_sync: ADR-0007 + DATABASE-DESIGN + SECURITY + TASK-BOARD rows, for the whole commit split, at the close of this card
---

# T3-IMPORT-COMMIT-ANDROID-WIRING

## Deliverable
New `ImportPhotoPublishing` in `app/media/ImportPhotoPublishing.kt`; new `ReportImportCommits` and internal
`ReportImportCommitParts` in `app/importing/ReportImportCommits.kt`; new `ImportPhotoMediaTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`); the last
card of the split. T3-REPORT-IMPORT-UI then builds a committer with one call, with no media or storage rule in its
screens.

## Design notes
- The publisher lives in `app/media` because `MediaSurfaceTest` (T2-MEDIA-STORE-SURFACE) allows `MediaFileStore`
  references only there. That card makes `MediaFileStore.resolve` refuse a parent alias, which A2 relies on; hence the
  dependency.
- `publishStaged` does not create the parent, so the publisher resolves first and then creates it; the staged file
  comes from the attempt directory in the staging namespace (T3-IMPORT-COMMIT-STAGING).
- Markers live in `AppStoragePolicy.location(STAGING_METADATA).directory/report-import`: credential-encrypted, no
  backup, outside the media root that orphan cleanup scans.
- `create(context, ...)` needs the Android runtime; `parts(...)` holds every choice and is the tested value.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportPhotoPublishing.kt` 14 lines;
`ReportImportCommits.kt` 32 lines; `ImportPhotoMediaTest.kt` 37 lines. Total 83; budget 105. The card text is
registered on base before the run; its PR summary and evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoMediaTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

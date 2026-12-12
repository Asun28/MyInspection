---
id: T3-IMPORT-COMMIT-ANDROID-WIRING
title: The no-follow import-photo publisher and the committer factory connect the report-import commit to the app's media and staging storage
status: merged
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
  - R2. IF any parent of the target is a directory alias, THEN ImportPhotoPublishing shall throw before it creates a directory, copies a byte or moves a file.
  - R3. WHEN ReportImportCommits builds a committer, it shall pass the PhotoRuntimeStorage media root, the marker directory report-import in the STAGING_METADATA location, that location's root.directory as the durable root, ImportPhotoJpegEncoder and ImportPhotoPublishing.
  - R4. WHEN ImportPhotoPublishing publishes a staged file, it shall publish a StreamFileStager copy written beside that file in the attempt directory and delete the copy whether the publish returns or throws.
forbid:
  - A reference to MediaFileStore outside nz.myinspection.app.media (MediaSurfaceTest)
  - Any change to PhotoImportPipeline, MediaFileStore, the core commit package or the import screens
non_goals:
  - The import screens, when they call recover, and the device run (T3-REPORT-IMPORT-UI)
acceptance:
  - "A1 [R1, R4] ImportPhotoMediaTest in real temporary directories (MediaTestDirs) - ImportPhotoPublishing publishes a staged file from an attempt directory outside the media root to a new photo path, creating its parent, with its bytes; a second staged file with other bytes at the same path throws IllegalStateException and the first bytes stay; after each call the attempt directory holds only the staged file (dod). Supports old A1, clause - stages all media (the production publisher)."
  - "A2 [R2] With photos/own a directory alias (a junction on this host) to photos/other, publishing to photos/own/new-inspection/p.jpg throws IllegalArgumentException; photos/other still holds only its i directory, so photos/other/new-inspection never appears, and the attempt directory holds only the staged file (dod)."
  - "A3 [R3] ReportImportCommits.parts(mediaRoot, staging, profile), for a StorageLocation staging whose directory is a child of its root.directory, returns mediaRoot, the marker directory staging.directory/report-import, the durable root staging.root.directory (not staging.directory), an ImportPhotoJpegEncoder and ImportPhotoPublishing (dod); create(context, db, profile) passes PhotoRuntimeStorage.from(context).mediaRoot and the STAGING_METADATA location to parts and builds the committer with named directory arguments (reviewer-verified against the diff)."
  - "A4 RED first - with ImportPhotoMediaTest added and only a skeleton on base, whose publish does nothing and whose parts passes staging.directory as the durable root, the DoD exits 1 because each of the three tests fails on an assertion; the exit code and the failing assertions are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoMediaTest"
dod_exit: 0
dod_assert: ImportPhotoMediaTest passes in real temporary directories - the import publisher creates the parent and publishes a copy of a staged photo, never replaces different bytes, leaves no copy in the attempt directory, refuses a parent alias with nothing written in the other property, and the factory keeps markers in the staging namespace outside the media root, takes the no-backup root as the durable root, and uses the Android encoder and this publisher. On base with the skeleton it exits 1 because the three tests fail on assertions.
review_gate: codex {verdict:pass}
budget: 133
hygiene: R4 mutants, each must fail a named test of ImportPhotoMediaTest (the publish test holds A1, the alias test A2, the factory test A3) - M1 publish with Files.move and REPLACE_EXISTING in place of publishStaged (publish test, no IllegalStateException); M2 create the parent from File(mediaRoot, relPath) before resolve (alias test, photos/other/new-inspection appears); M3 pass staging.directory as the durable root (factory test); M4 use the media root as the marker directory parent (factory test); M5 publish the copy without useAndDiscard (publish test, the copy stays after the refused publish)
doc_sync: ADR-0007 + DATABASE-DESIGN + SECURITY + TASK-BOARD rows, for the whole commit split, at the close of this card
---

# T3-IMPORT-COMMIT-ANDROID-WIRING

## Deliverable
The report-import committer runs on the app's storage: new `ImportPhotoPublishing` in `app/media/ImportPhotoPublishing.kt`;
new `ReportImportCommits` and internal `ReportImportCommitParts` in `app/importing/ReportImportCommits.kt`; new
`ImportPhotoMediaTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`); the last
card of the split. T3-REPORT-IMPORT-UI then builds a committer with one call, with no media or storage rule in its
screens.

## Design notes
- The publisher lives in `app/media` because `MediaSurfaceTest` (T2-MEDIA-STORE-SURFACE) allows `MediaFileStore`
  references only there. That card makes `MediaFileStore.resolve` refuse a parent alias, which A2 relies on; hence the
  dependency.
- The port and the store do not join directly. `ImportPhotoPublisher.publish` (core `ImportMediaStaging.kt`) receives a
  `File`. `MediaFileStore.publishStaged` takes a `StagedFile`, and only `:core` can construct one
  (`StreamFileStager.kt`, internal constructor).
- The publisher therefore re-stages: `StreamFileStager.stage(staged)` copies the file into a forced and verified sibling
  in the attempt directory. `StreamFileStager.useAndDiscard` deletes that copy after `publishStaged` returns or throws.
  If the process dies before that delete, recovery deletes the copy: `clearAttempt` deletes every regular file of the attempt
  directory. `ImportMediaStaging` still discards its own staged file.
- The cost is one more copy and one more force per photo. A shared-interface change in `:core` would remove it, but it
  widens allow_paths and forbid and needs the owner. This card does not make it.
- Order: `resolve` first, so an alias throws before any directory, copy or move. Then the parent, then the copy and
  `publishStaged`, which resolves again.
- `ImportCommitter` needs a durable root, and `ImportMediaStaging` requires that root's own entry to be durable already,
  with the marker directory inside it. `parts` passes `StorageLocation.root.directory`, the credential-encrypted
  no-backup root, explicitly. It never passes `StorageLocation.directory`: the staging directory may not exist yet.
  Staging creates it and forces the marker directory, the staging directory and the no-backup root.
- Markers live in `AppStoragePolicy.location(STAGING_METADATA).directory/report-import`: credential-encrypted, no
  backup, outside the media root that orphan cleanup scans. `ImportCommitter` derives the lock file
  `<staging>/report-import.lock` and defaults its seams; recovery, `ImportCommitBusy` and the probe need no app code.
- `create(context, ...)` needs the Android runtime; `parts(...)` holds every choice and is the tested value.
  `ReportImportCommitParts.committer(db)` passes the three directories by name, because they share one type.
- New comments and messages are in English.

## Size estimate
Measured revised sketch of 2026-12-12 on master 5924c798 (scratch folder `sketch`, `git diff --numstat`):
`ImportPhotoPublishing.kt` 16 added; `ReportImportCommits.kt` 39 added; `ImportPhotoMediaTest.kt` 51 added; none
deleted. Total 106; budget 133, 125% of the sketch.
The sketch passes the DoD (3 tests) in a clone of master. With the skeleton of A4 on base, the three tests fail on
assertions. Each hygiene mutant fails the test it names. The registered 83-line sketch predates the durable root and
the re-staging copy. The card text is registered on base before the run; its PR summary and evidence sections do
not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoMediaTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New `ImportPhotoPublishing` publishes staged import photos into the media root. New `ReportImportCommits` builds the report-import committer from the app's storage. New `ImportPhotoMediaTest`.
### Why / Intent
Last of the ten cards split from `T3-REPORT-IMPORT-COMMIT` (plan `plans/report-import-commit.md`). T3-REPORT-IMPORT-UI can then build a committer with one call.
### How / Behaviour
The publisher calls `MediaFileStore.resolve` first, so a parent alias throws before any write. It then creates the parent directory.
It copies the staged file through `StreamFileStager.stage` into a sibling in the attempt directory. It publishes that copy with `MediaFileStore.publishStaged` inside `useAndDiscard`, which deletes the copy when the publish returns or throws.
`ReportImportCommits.parts` puts markers in `<STAGING_METADATA>/report-import` and passes the no-backup root as the durable root. It uses `ImportPhotoJpegEncoder` and this publisher. `create` reads the media root and the staging location from the Android context.
### System impact
Two new source files and one new test file in `:app`. No change in `:core`, in `MediaFileStore` or in a schema. Nothing calls `create` yet.
### Security
The publisher never replaces a different file at the same path, and it refuses a directory alias above the target. Markers stay in credential-encrypted, no-backup storage, outside the media root.
### Tests and review
Three new tests in real temporary directories, one with a Windows junction. Mutants M1 to M5 each fail the test the card names. R3 review is by Codex.
### Risk
Low. Each photo costs one more copy and one more force. A crash between the copy and its delete leaves a file that recovery clears.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-IMPORT-COMMIT-ANDROID-WIRING.
### Docs
The card's doc_sync updates ADR-0007, DATABASE-DESIGN, SECURITY and TASK-BOARD for the whole commit split at its close.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `publishes a staged photo into a new directory, discards its copy and never replaces other bytes`: the first publish creates `photos/own/new-inspection`, which then holds only `p.jpg` with the bytes `first`; a second staged file `second` throws `IllegalStateException` and `first` stays; after each call `parts` holds only `p.jpg-1.tmp` | pass |
| A2 | `refuses a parent alias before it creates a directory or copies a byte`: with `photos/own` a junction to `photos/other`, publish throws `IllegalArgumentException`; `photos/other` lists only `i`; `parts` holds only `p.jpg-1.tmp` | pass |
| A3 | `the factory keeps markers in the staging namespace, durable from the no-backup root, with the Android adapters`: `parts` returns the media root, `no_backup/staging/report-import`, `no_backup` (not `no_backup/staging`), an `ImportPhotoJpegEncoder` and `ImportPhotoPublishing`. `create` passes `PhotoRuntimeStorage.from(context).mediaRoot` and the `STAGING_METADATA` location, and `committer` names the three directories (reviewer-verified) | pass |
| A4 | RED at eb7e7062 (the test plus a skeleton whose publish does nothing and whose `parts` passes `staging.directory` as the durable root, on base eb425839): DoD exit 1, `3 tests completed, 3 failed`. Publish test: `did not expect to find [[p.jpg]] but found [null]`. Alias test: `Expected an exception of class java.lang.IllegalArgumentException to be thrown, but was completed successfully.` Factory test: `expected [...\no_backup] but found [...\no_backup\staging]` | pass |
| DoD | Exit 0; `TEST-nz.myinspection.app.media.ImportPhotoMediaTest.xml` tests=3 skipped=0 failures=0 errors=0 | pass |
| Size | 131 changed lines outside this card file (`git diff --numstat eb425839`): `ReportImportCommits.kt` 50 added, `ImportPhotoPublishing.kt` 20 added, `ImportPhotoMediaTest.kt` 61 added, none deleted. Budget 133 | pass |
| Hygiene | Each mutant ran alone under the DoD; the source was restored and its SHA-256 matched after each run. M1 (`Files.move` with `REPLACE_EXISTING`): publish test fails, `Expected an exception of class java.lang.IllegalStateException`. M2 (parent from `File(mediaRoot, relPath)` before `resolve`): alias test fails, `expected [[i]] but found [[i, new-inspection]]`. M3 (`staging.directory` as durable root): factory test fails on the durable root. M4 (media root as marker parent): factory test fails on the marker directory. M5 (no `useAndDiscard`): publish test fails, `parts` also holds the copy `p.jpg-1.tmp-<n>.tmp`. Each other test passed under each mutant | pass |
| Guards | `resolve` before any write: M2. No-overwrite publish: M1. Copy deleted after publish: M5. Durable root: M3. Marker directory: M4. Parent creation removed (M6): publish test fails with `NoSuchFileException`. Not covered by a test: the copy's directory; a copy staged beside the target and then deleted passes the DoD, so R4's "beside that file in the attempt directory" is reviewer-verified | pass |

---
id: T3-IMPORT-COMMIT-STAGING
title: Photo staging verifies each photo's bytes, writes a durable marker before any attempt file, and keeps every temporary file in the attempt directory
status: merged
depends_on: [T3-IMPORT-COMMIT-LIVE-CHECK]
parallelizable_with: [T3-IMPORT-COMMIT-DRAFT-TX, T3-IMPORT-COMMIT-HISTORY]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportMediaStaging.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportMediaStagingTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-STAGING.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN ImportMediaStaging.stage runs, the staging shall read each plan photo's bytes from the imageBytes source and shall throw ImportCommitRejected with IMAGE_MISSING or IMAGE_DIGEST_MISMATCH, before it writes any file, if the bytes are absent or their SHA-256 differs from the photo's source digest.
  - R2. WHEN the bytes are verified, the staging shall write the whole marker (header, property id, inspection id, source SHA-256, every photo id) to <inspectionId>.import.tmp, force it and move it to <inspectionId>.import before it creates any other file of the attempt. On a POSIX file system, the staging shall then force the marker directory and each of its ancestors up to and including the durable root named by its constructor, and shall propagate a failure to force.
  - R3. WHEN the marker is in place, the staging shall keep the source scratch and the staged JPEG temporary of each photo in the attempt directory <inspectionId>.parts, publish the staged JPEG through the publisher at MediaPaths.photoRelPath and delete the scratch, and shall write nothing under the media root itself.
  - R4. IF a photo fails to encode, stage or publish, THEN the staging shall throw, keep the marker naming every photo and leave no scratch or temporary file.
forbid:
  - Any database access; any change to core media sources, MediaFileStore or PhotoImportPipeline
  - A source DOCX copy, a source path or any source text in the marker
non_goals:
  - Discard and marker recovery (T3-IMPORT-COMMIT-RECOVERY); the Android encoder and publisher (T3-IMPORT-COMMIT-ANDROID-ENCODER, T3-IMPORT-COMMIT-ANDROID-WIRING)
acceptance:
  - "A1 [R2, R3] ImportMediaStagingTest in real temporary directories with a test encoder (a marker byte, then the source bytes) and a test publisher that creates the parent and moves without replace - a publisher spy at its first call reads exactly the marker lines and finds no file under the media root; after stage the photo path holds the encoder output and the marker directory holds only <inspectionId>.import (dod). Old A1, clause - stages all media and a durable recovery marker."
  - "A2 [R4] A publisher that throws makes stage throw; the marker still names every photo, the marker directory holds no other file and the media root holds no file (dod)."
  - "A3 [R1] Absent bytes throw IMAGE_MISSING and other bytes throw IMAGE_DIGEST_MISMATCH, and in both cases the marker directory and the media root hold no file (dod). Supports old A4, clause - each photo retains its source digest (verified before any write)."
  - "A4 RED first - on base the DoD exits 1 because no test matches ImportMediaStagingTest; the exit code and the Gradle message are in Attempt evidence."
  - "A5 [R1, R3] A local two-photo plan in ImportMediaStagingTest, whose two distinct equal-length images come through one reused buffer, stages both photos; each photo path holds the encoder output of its own image (dod). Supports old A1, clause - stages all media."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportMediaStagingTest"
dod_exit: 0
dod_assert: ImportMediaStagingTest passes in real temporary directories - bytes that are absent or differ from the source digest stop staging before any file, the marker names every photo before any other attempt file, nothing reaches the media root before the publisher, each photo holds the encoder output, two photos read through one reused buffer each hold their own image, and a failed publish keeps the marker and leaves no scratch or temporary file. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 180
hygiene: R5 mutants, each must fail a named test - write the marker after the photo loop (A1 spy); stage the JPEG beside its media path instead of in the attempt directory (A1 spy, media root not empty); publish without StreamFileStager.useAndDiscard (A2); skip the digest comparison (A3 mismatch row); keep the array returned by imageBytes instead of a copy (A5)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-STAGING

## Deliverable
New `ImportPhotoEncoder`, `ImportPhotoPublisher`, `ImportCommitMarker` and internal `ImportMediaStaging` (with
`markerFile` and `partsDir`) in `core/report/importing/commit/ImportMediaStaging.kt`, with `ImportMediaStagingTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
ADR-0007: commit stages reviewed media with a recovery marker before the transaction. Every file an attempt creates
must be named by, or sit beside, a durable marker, so recovery after a process death can find it.

## Design notes
- Marker format and states: plan sections 5 and 6. The marker holds ids and the source digest only.
- File ownership: the marker temporary `<id>.import.tmp` exists only before the marker; the attempt directory
  `<id>.parts` exists only after it and holds `<photoId>.src` and the `StreamFileStager` temporary of
  `<photoId>.jpg`; the published photo is at its derived path. Recovery removes all three (T3-IMPORT-COMMIT-RECOVERY).
- Staging the JPEG in the attempt directory keeps every write out of the media root until the publisher runs, so the
  publisher's no-follow target check (T3-IMPORT-COMMIT-ANDROID-WIRING) runs before any byte lands there.
- `ImportPhotoEncoder.encode(source: File, output)`: Android decodes a file. `ImportPhotoPublisher.publish(staged,
  mediaRoot, relPath)` creates the parent and publishes without replace.
- Marker write: `FileChannel` with `CREATE_NEW`, `force(true)`, then `Files.move` with `ATOMIC_MOVE`.
- Directory force (owner amendment 2026-12-11): the constructor takes a durable root, the app's staging-metadata root
  (T3-IMPORT-COMMIT-ANDROID-WIRING). The marker directory lies inside it. Production runs on Android, a POSIX file system.
  Windows is a test-only host: Java cannot open a directory as a channel there, so the staging skips the directory force.
- A5 builds its two-photo plan locally in the test file; `ImportCommitFixture` does not change.
- The test builds its plan and bytes with `ImportCommitFixture` (T3-IMPORT-COMMIT-LIVE-CHECK).
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportMediaStaging.kt` 72 lines with byte
verification; `ImportMediaStagingTest.kt` 47 lines with the A3 rows. Total 119; budget 150. The card text is
registered on base before the run; its PR summary and evidence sections do not count.
Owner amendment 2026-12-11: the candidate after R3 decision 1 measured 149 lines. The R3 decision 2 repairs (A5 test,
durable-root parameter, ancestor force) add an estimated 15 to 20 lines; budget 180.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportMediaStagingTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New `ImportPhotoEncoder`, `ImportPhotoPublisher`, `ImportCommitMarker` and internal `ImportMediaStaging` in `:core` package `report.importing.commit`, with `ImportMediaStagingTest`.
### Why / Intent
Fourth of the ten cards split from `T3-REPORT-IMPORT-COMMIT` (plan `plans/report-import-commit.md`). ADR-0007: the commit stages reviewed media with a recovery marker before the transaction.
### How / Behaviour
`stage(plan, inspectionId, photoIds, imageBytes)` reads each plan photo's bytes and throws `IMAGE_MISSING` or `IMAGE_DIGEST_MISMATCH` before it writes any file.
It keeps a copy of each verified array, so a source that reuses one buffer cannot change a verified image.
It then writes the marker lines (header, property id, inspection id, source SHA-256, photo ids) to `<id>.import.tmp` with `CREATE_NEW`, forces it and moves it to `<id>.import` with `ATOMIC_MOVE`.
On a POSIX file system it then forces the marker directory and each ancestor up to and including the durable root, also when they already exist, so the rename survives a crash.
The constructor takes the durable root and refuses a marker directory outside it. Windows is a test-only host: Java cannot open a directory as a channel there, so the force is skipped.
For each photo it writes `<photoId>.src` in `<id>.parts`, stages the encoder output there with `StreamFileStager`, and publishes it at `MediaPaths.photoRelPath` inside `useAndDiscard`.
The scratch and the attempt directory are deleted after success and after a failure; a cleanup failure is added to the first failure as suppressed.
### System impact
One new source file and one new test file. No database access and no change to media sources, `MediaFileStore`, `PhotoImportPipeline` or the shared fixture. Nothing calls the staging yet; T3-IMPORT-COMMIT-COMMITTER does.
### Security
The marker holds ids and the source digest only. Only the publisher writes under the media root.
### Tests and review
Five tests in real temporary directories through `ImportCommitFixture`; the two-photo test builds its plan in the test file. The five card mutants and five guard mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The preallocated photo ids are taken in plan photo order; the caller passes one id per plan photo.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-IMPORT-COMMIT-STAGING.
### Docs
No document changes. The plan defers ADR-0007 and the other documents to the closure of T3-IMPORT-COMMIT-ANDROID-WIRING.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `the marker names every photo before the first publish, and each photo holds the encoder output`: at its first call the publisher spy reads the marker lines `MYINSPECTION-IMPORT-MARKER-1`, property id, inspection id, `aaa...a`, photo id, and finds no file under the media root. After stage the photo path holds `M` plus the source bytes and the marker directory holds only `<id>.import` | pass |
| A2 | `a failed publish keeps the marker and leaves no scratch, temporary or media file`: stage throws; the marker holds the same five lines; the marker directory holds only `<id>.import`; the media root holds no file | pass |
| A3 | `absent or other bytes are refused before any file`: a null source gives `IMAGE_MISSING` and `other-bytes` gives `IMAGE_DIGEST_MISMATCH`; after each, the marker directory and the media root hold no file | pass |
| A4 | RED on base 0655c60d: DoD exit 1, `Execution failed for task ':core:test'. > No tests found for given includes: [nz.myinspection.core.report.importing.commit.ImportMediaStagingTest](--tests filter)` | pass |
| A5 | `two photos read through one reused buffer each hold their own image`: a local plan with `first-image` and `other-image` (11 bytes each) read into one buffer; each photo path holds `M` plus its own image | pass |
| DoD | Exit 0; `TEST-...ImportMediaStagingTest.xml` reports `tests="5" skipped="0" failures="0" errors="0"` | pass |
| Size | 177 added lines, 0 deleted, outside this card file: `ImportMediaStaging.kt` 87, `ImportMediaStagingTest.kt` 90. Budget 180 (owner amendment) | pass |
| Hygiene | Each mutant ran alone under the DoD on the amended code; the source was restored and compared. Marker written after the photo loop: A1, A2 and A5 tests fail (`NoSuchFileException`). JPEG staged beside its media path: A1 test fails (a `.tmp` file under the media root at the first publish). Publish without `useAndDiscard`: A2 test fails (`<id>.parts` left). Digest comparison skipped: A3 test fails. Array kept without a copy: A5 test fails (`Array elements differ at index 1`) | pass |
| Guards | Absent bytes treated as empty: A3 test fails (`IMAGE_DIGEST_MISMATCH` for `IMAGE_MISSING`). Scratch not deleted: A1, A2 and A5 tests fail. Attempt directory not deleted: A1 and A2 tests fail. Durable-root check dropped: `a marker directory outside the durable root is refused` fails. Directory force also on Windows: A1, A2 and A5 tests fail (`AccessDeniedException`). Not covered: `CREATE_NEW` (a leftover temporary belongs to T3-IMPORT-COMMIT-RECOVERY); `force(true)`, `ATOMIC_MOVE` and the POSIX directory force (no JVM test observes a power loss, and the DoD runs on Windows) | pass |
| R3 decision 1 | Block, two findings. F1 (buffer alias): fixed, each verified array is copied before its digest is computed. The asked two-photo regression is not added: `ImportCommitFixture` builds one photo, the fixture is outside this card's `allow_paths` (T3-IMPORT-COMMIT-DRAFT-TX edits it), and the budget leaves 1 line; the mutant without the copy passes the DoD. F2 (rename not durable): fixed, on POSIX the parent of each created directory is forced after its creation and the marker directory after the move | repaired |
| R3 decision 2 | Block, F1 and two F2 parts. Owner amendment 785216f6 (budget 180, A5, durable root, Windows test-only host). F1: A5 test added; the mutant without the copy now fails it. F2 ancestors: the marker directory and every ancestor up to and including the durable root are forced after each move, whether or not they existed. F2 Windows: disputed under the amended design note; production is Android | repaired |

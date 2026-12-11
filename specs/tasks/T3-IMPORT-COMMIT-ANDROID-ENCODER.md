---
id: T3-IMPORT-COMMIT-ANDROID-ENCODER
title: The Android import-photo encoder checks the memory bounds before decode, orients, downscales and writes a JPEG, and recycles every bitmap
status: merged
depends_on: [T3-IMPORT-COMMIT-STAGING]
parallelizable_with: [T3-IMPORT-COMMIT-DRAFT-TX, T3-IMPORT-COMMIT-RECOVERY, T3-IMPORT-COMMIT-HISTORY, T3-IMPORT-COMMIT-COMMITTER, T3-IMPORT-COMMIT-LOCK]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/ImportPhotoEncoding.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/ImportPhotoEncodingTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-ANDROID-ENCODER.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN ImportPhotoJpegEncoder encodes a source file, the encoder shall read the bounds and the EXIF orientation, check ImportBounds with the frozen quality profile and the memory budget before it decodes, then decode, bake the orientation, scale down by the profile and compress the scaled bitmap.
  - R2. IF ImportBounds rejects the source or the decode returns null, THEN the encoder shall throw ImportPhotoRejected and write nothing to the output.
  - R3. The encoder shall recycle every distinct bitmap it created, on success and on failure.
forbid:
  - Any change to PhotoImportPipeline, MediaFileStore, the core commit package or the import screens
  - A reference to MediaFileStore (MediaSurfaceTest, T2-MEDIA-STORE-SURFACE)
non_goals:
  - The publisher and the committer factory (T3-IMPORT-COMMIT-ANDROID-WIRING); a device run (T3-REPORT-IMPORT-UI)
acceptance:
  - "A1 [R1, R3] ImportPhotoEncodingTest with fake bitmap operations (String bitmaps that record each call) - the calls are bounds, orientation, decode, bake of the decoded bitmap with orientation 6, scale of the baked bitmap, compress of the scaled bitmap, then recycle of the decoded, baked and scaled bitmaps; the output holds the compressed bytes (dod). Supports old A1, clause - stages all media (the quality profile and orientation of a device photo)."
  - "A2 [R2] A 20000 x 20000 source with a budget of 1 byte throws ImportPhotoRejected without a decode call and with an empty output; a source whose decode returns null throws ImportPhotoRejected with an empty output (dod)."
  - "A3 [R3] A compress that throws still recycles the decoded, baked and scaled bitmaps (dod)."
  - "A4 RED first - on base the DoD exits 1 because no test matches ImportPhotoEncodingTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoEncodingTest"
dod_exit: 0
dod_assert: ImportPhotoEncodingTest passes - the encoder checks the bounds before any decode, compresses the scaled bitmap, rejects an over-budget or undecodable source with no output, and recycles every bitmap on success and on failure. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 135
hygiene: R4 mutants, each must fail a named test - move the ImportBounds check after the decode (A2 no-decode row); compress the baked bitmap instead of the scaled one (A1); recycle only on success (A3)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-ANDROID-ENCODER

## Deliverable
New `ImportPhotoJpegEncoder`, `ImportPhotoRejected`, internal `ImportBitmapOps` and internal `AndroidBitmapOps` in
`app/media/ImportPhotoEncoding.kt`, with `ImportPhotoEncodingTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
The core staging takes an `ImportPhotoEncoder` port. A report photo can be PNG or JPEG at any size, and the media
layout stores JPEG only, so the app must decode and re-encode it with the import pipeline's rules.

## Design notes
- The steps repeat the new-asset branch of `PhotoImportPipeline`: bounds decode, `PhotoExifReader.readOrientation`,
  `ImportBounds.check`, decode, `PhotoOrientationBaker.bake`, `PhotoBitmapScaler.scaleDown`, `PhotoJpegEncoder`.
  The card does not edit `PhotoImportPipeline`, which T2-MEDIA-HASH-IDENTITY edits.
- `ImportBitmapOps<B>` is the only seam: `AndroidBitmapOps` delegates each step to the existing Android helpers in one
  line each. The JVM test runs the real orchestration with fake operations, because `Bitmap` needs the Android runtime.
- The public constructor takes the frozen profile and uses `AndroidBitmapOps`; the memory budget is read from
  `PhotoMemoryBudget.transientBytes()` at each encode, as the import pipeline reads it per photo, not once per committer.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportPhotoEncoding.kt` 58 lines;
`ImportPhotoEncodingTest.kt` 47 lines. Total 105; budget 135. The card text is registered on base before the run; its
PR summary and evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoEncodingTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New `ImportPhotoJpegEncoder`, `ImportPhotoRejected`, internal `ImportBitmapOps` and internal `AndroidBitmapOps` in `:app` file `media/ImportPhotoEncoding.kt`, with `ImportPhotoEncodingTest`.
### Why / Intent
One of the ten cards split from `T3-REPORT-IMPORT-COMMIT` (plan `plans/report-import-commit.md`). The core staging takes an `ImportPhotoEncoder` port, and the media layout stores JPEG only.
### How / Behaviour
The encoder reads the bounds and the EXIF orientation of the source file first.
It calls `ImportBounds.check` with the frozen quality profile and the memory budget before any decode.
A rejected or undecodable source throws `ImportPhotoRejected` and writes nothing to the output.
An accepted source is decoded, baked to its orientation, scaled down by the profile and compressed as JPEG.
A `finally` block recycles each distinct bitmap, also after a failure.
The public constructor uses `AndroidBitmapOps` and reads `PhotoMemoryBudget.transientBytes()` at each encode.
### System impact
One new source file and one new test file in `:app`. No change to `PhotoImportPipeline`, `MediaFileStore`, the core commit package or the import screens. Nothing calls the encoder yet; T3-IMPORT-COMMIT-ANDROID-WIRING does.
### Security
No new input surface. The bounds check refuses an over-budget source before decode, so a large image cannot exhaust the heap.
### Tests and review
Three JVM tests run the real encoder steps over fake bitmap operations that record each call. The three card mutants and two guard mutants each fail a named test. R3 review is by Codex.
### Risk
Low. `AndroidBitmapOps` delegates each step to the existing helpers of the import pipeline in one line; no JVM test runs it, and the device run belongs to T3-REPORT-IMPORT-UI.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-IMPORT-COMMIT-ANDROID-ENCODER.
### Docs
No document changes. The plan defers the documents to the closure of T3-IMPORT-COMMIT-ANDROID-WIRING.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `an accepted source is checked before decode, oriented, scaled, compressed and each bitmap is recycled`: the calls are `bounds, orientation, decode, bake decoded 6, scale baked, compress scaled, recycle decoded, recycle baked, recycle scaled`; the output holds `jpeg of scaled` | pass |
| A2 | `an over-budget source is rejected before decode and an undecodable one after it, both with no output`: 20000 x 20000 with budget 1 throws `ImportPhotoRejected` after `bounds, orientation` only; a null decode throws `ImportPhotoRejected` after `bounds, orientation, decode`; each output is empty | pass |
| A3 | `a compress that throws still recycles each bitmap`: the last three calls are `recycle decoded, recycle baked, recycle scaled` | pass |
| A4 | RED on base 733e4d11: DoD exit 1, `Execution failed for task ':app:testDebugUnitTest'. > No tests found for given includes: [nz.myinspection.app.media.ImportPhotoEncodingTest](--tests filter)` | pass |
| DoD | Exit 0; `TEST-nz.myinspection.app.media.ImportPhotoEncodingTest.xml` reports `tests=3 skipped=0 failures=0 errors=0`. The branch merged master 6d460b7b (T3-IMPORT-COMMIT-HISTORY, a `:core` test only) before the success attempt | pass |
| Size | 133 added lines, 0 deleted, outside this card file: `ImportPhotoEncoding.kt` 69, `ImportPhotoEncodingTest.kt` 64. Budget 135 | pass |
| Hygiene | Each mutant ran alone under the DoD; an unchanged rewrite passed first, and the source SHA-256 matched after the batch. ImportBounds check after the decode: A2 test fails (`decode` called). Compress of the baked bitmap: A1 test fails. Recycle only on success: A3 test fails | pass |
| Guards | Bounds rejection dropped: A2 test fails (no exception). Null decode not rejected (`!!`): A2 test fails (`NullPointerException`). Not covered: the identity checks `baked !== decoded` and `scaled !== baked` before recycle; both loosened forms pass, because the fakes always return a new bitmap. They are equivalent on Android, where `Bitmap.recycle` on a recycled bitmap does nothing | pass |
| Closure | PR 550 merged as 4f372f82; CI `required` and `verify` pass; R3 decision 1 pass. `card close --cleanup` failed with `Filename too long` (AIDLC issue 1044). The coordinator checked the folder with a throwaway index against 7d83182f: 0 tracked files modified, 68 already deleted, 1776 untracked files all under `*/build/`. The coordinator removed the folder; the rerun of `--cleanup` passed | done |

---
id: T3-IMPORT-COMMIT-ANDROID-ENCODER
title: The Android import-photo encoder checks the memory bounds before decode, orients, downscales and writes a JPEG, and recycles every bitmap
status: todo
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

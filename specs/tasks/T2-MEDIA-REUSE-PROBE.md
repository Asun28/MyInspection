---
id: T2-MEDIA-REUSE-PROBE
title: Both ingest pipelines decide reuse through one helper that reuses only an existing regular photo file of the property, without following an alias
status: todo
depends_on: [T2-MEDIA-OWNED-DISCARD]
parallelizable_with: [T2-MEDIA-PUBLISH-PROOF]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/MediaFileStore.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoIngestOutcome.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotoIngestPipeline.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImportPipeline.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/MediaReuseProbeTest.kt
  - specs/tasks/T2-MEDIA-REUSE-PROBE.md
sweep: "rg -n 'verifyReuseExists|resolve\\(mediaRoot, relPath\\)\\.exists' android --glob '*.kt' found CameraPhotoIngestPipeline.kt:72 and :77 and PhotoImportPipeline.kt:67 and :72 in :app; PhotoIngest.kt and PhotoIngestTest in :core stay unchanged"
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. WHEN a pipeline plans a photo asset, the pipeline shall call one internal helper, planPhotoAsset, which runs PhotoIngest.plan and PhotoIngest.verifyReuseExists with MediaFileStore.photoAssetExists as the existence probe.
  - R2. The existence probe shall report true only for a regular file at a photo-shaped path under the media root, reached through parents that are real directories.
  - R3. IF a candidate belongs to another property, has a traversal segment or an unverified shape, is absent, is a directory, or is reached through a parent alias, THEN planPhotoAsset shall return WriteNewAsset at the derived path of the new photo.
forbid:
  - Any change to core sources, to PhotoIngest, or to the strings that PhotoStreamingWiringTest and PhotoOrphanCleanupWiringTest assert in the two pipelines
  - A public function that takes a media root or a relative path
non_goals:
  - The compiled-class check that only planPhotoAsset calls verifyReuseExists (T2-MEDIA-STORE-SURFACE A3)
  - File symbolic links (T2-MEDIA-SYMLINK-PROOF)
acceptance:
  - "A1 [R1, R2] MediaReuseProbeTest in a real temporary directory - planPhotoAsset returns ReuseExistingAsset on an existing regular photo file of the property (dod). Old A1, clause - a verified own reference is read."
  - "A2 [R3] For a candidate of another property, an absent own path, a directory with a photo name, a path with a .. segment and a path outside the photo shape, planPhotoAsset returns WriteNewAsset at the derived path of the new photo (dod). Old A1, clause - an unverified reference, a traversal, another property and a stale target cannot be read."
  - "A3 [R3] The parent photos/own/i is a directory alias to photos/other/i, made with MediaTestDirs; planPhotoAsset does not reuse photos/own/i/q.jpg (dod). Old A1, clause - another property through an alias."
  - "A4 [R1] Both pipelines call planPhotoAsset in place of their inline verifyReuseExists blocks, and keep the strings activeAssetLookup(propertyId, contentHash) and the lookup parameter type that PhotoStreamingWiringTest asserts (CI full suite; the compiled-class check is T2-MEDIA-STORE-SURFACE A3)."
  - "A5 RED first - on base the DoD exits 1 because no test matches MediaReuseProbeTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaReuseProbeTest"
dod_exit: 0
dod_assert: MediaReuseProbeTest passes - planPhotoAsset reuses an existing regular photo file of the property and plans a new asset for another property, an absent path, a directory, a traversal, an unshaped path and a parent alias. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 125
hygiene: R4 mutants, each must fail a named test - make photoAssetExists return resolve(root, relPath).exists() (A2 directory row, A3); drop the NoFollowLeafDeletion.isSafe check (A3); keep the shape check and replace the whole file-system predicate (isSafe and the no-follow leaf check) with File(root, relPath).isFile (A3); pass an empty candidate list in planPhotoAsset (A1); make PhotoIngest.plan ignore its property filter, in a scratch copy (A2, another-property row)
doc_sync: TASK-BOARD row
---

# T2-MEDIA-REUSE-PROBE

## Deliverable
`MediaFileStore.photoAssetExists(root, relPath)`, internal: the photo-shape check, `NoFollowLeafDeletion.isSafe`, and a
no-follow regular-file check of the leaf. `planPhotoAsset(mediaRoot, propertyId, inspectionId, photoId, contentHash,
candidates)`, internal, in `PhotoIngestOutcome.kt` next to `recordLanded`. Both pipelines call it. New test class
`MediaReuseProbeTest`.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
`PhotoIngest.plan` already drops candidates of another property or an invalid shape (PhotoIngestTest). The probe on
base is `MediaFileStore.resolve(mediaRoot, relPath).exists()` (CameraPhotoIngestPipeline.kt:77,
PhotoImportPipeline.kt:72). It follows an alias, so an own path whose parent is a junction to another property counts
as an existing own asset, and the new row would point at the other property's bytes. The pipelines need Android
`Bitmap` at run time, so the shared helper is what a JVM test can run; T2-MEDIA-STORE-SURFACE checks in the compiled
classes that both pipelines call it and nothing else calls `verifyReuseExists`.

## Design notes
- The property check stays in `PhotoIngest.plan`; the probe checks the file system only.
- Keep the call `activeAssetLookup(propertyId, contentHash)` at each call site; `PhotoStreamingWiringTest` asserts it.
- New comments and messages are in English.

## Size estimate
Measured sketch (`git diff --numstat` on scratch copies): `MediaFileStore.kt` 9 added; `PhotoIngestOutcome.kt` 19
added; each pipeline 1 added and 7 deleted. `MediaReuseProbeTest.kt` 46 lines. Attempt evidence about 10. Total about
100; budget 125. The card text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaReuseProbeTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

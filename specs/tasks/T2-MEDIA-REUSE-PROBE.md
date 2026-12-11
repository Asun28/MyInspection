---
id: T2-MEDIA-REUSE-PROBE
title: Both ingest pipelines decide reuse through one helper that reuses only an existing regular photo file of the property, without following an alias
status: merged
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

## PR summary
### What
Both photo pipelines now decide reuse through one internal helper, `planPhotoAsset`. Its probe, `MediaFileStore.photoAssetExists`, does not follow an alias.
### Why / Intent
The old probe was `resolve(mediaRoot, relPath).exists()`. It followed a junction, so a new photo row could point at another property's bytes. It also accepted a directory.
### How / Behaviour
`planPhotoAsset` runs `PhotoIngest.plan`, then `PhotoIngest.verifyReuseExists` with the new probe. The probe needs a photo-shaped path, `NoFollowLeafDeletion.isSafe`, and a regular file read without following links. Any other candidate, or a probe read error, gives `WriteNewAsset` at the derived path.
### System impact
The camera and import pipelines each replace six lines with one call. No core source changes. The strings that `PhotoStreamingWiringTest` and `PhotoOrphanCleanupWiringTest` assert stay the same.
### Security
A parent alias, a directory, a traversal or a path of another property can no longer become a reuse target.
### Tests and review
`MediaReuseProbeTest` runs four tests in real temporary directories. The parent alias is a Windows junction made by `MediaTestDirs`. Eight hand mutants each fail a named test. R3 review is by Codex. R3 round 1 found that a read error in the probe aborted the ingest; the probe now returns false.
### Risk
Low. A valid own photo file still gives reuse. A failed probe writes a new file, which costs storage only.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T2-MEDIA-REUSE-PROBE.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `reuses an existing regular photo file of the property`: `photos/own/i/q.jpg` exists; `planPhotoAsset` returns `ReuseExistingAsset(photos/own/i/q.jpg)` | pass |
| A2 | `plans a new photo for another property, an absent path, a directory, a traversal and an unshaped path`: rows `photos/other/i/q.jpg`, `photos/own/i/absent.jpg`, `photos/own/i/d.jpg` (a directory), `photos/own/../q.jpg` (the file `photos/q.jpg` exists) and `photos/own/notes/q.txt` each give `WriteNewAsset(photos/own/i/new.jpg)` | pass |
| A3 | `does not reuse a photo reached through a parent alias of another property`: `photos/own/i` is a junction to `photos/other/i` (this host cannot create a symbolic link); the result is `WriteNewAsset`. The DoD run reports `tests="3" skipped="0" failures="0"` | pass |
| A4 | Both pipelines call `planPhotoAsset(mediaRoot, propertyId, inspectionId, photoId, contentHash, activeAssetLookup(propertyId, contentHash))`; the lookup parameter type is unchanged. Local run: `PhotoStreamingWiringTest` 4 tests and `PhotoOrphanCleanupWiringTest` 2 tests, 0 failures; CI runs the full suite | pass |
| A5 | RED on base 7b17c1d8: DoD exit 1, `No tests found for given includes: [nz.myinspection.app.media.MediaReuseProbeTest](--tests filter)`. Test commit 32abef15 (helper with the old probe): DoD exit 1, `3 tests completed, 2 failed`; A2 found `photo-named directory=ReuseExistingAsset`, A3 found `ReuseExistingAsset(photos/own/i/q.jpg)` | pass |
| R3 F1 | `plans a new photo when the probe cannot read the candidate path`: rows `photos/own/<300 x i>/q.jpg` (`FileSystemException` from `isSafe`) and `photos/own/i/q<NUL>.jpg` (`InvalidPathException`) each give `WriteNewAsset(photos/own/i/new.jpg)`. RED on 228cdcd0 (`IOException` catch only): DoD exit 1, `4 tests`, 1 failed with `InvalidPathException: Illegal char <?> at index 14`. The absent row covers `NoSuchFileException` from the leaf read | pass |
| Guards | Each mutant ran alone under the DoD on 6021d23f, then `git checkout` restored the file (SHA-1 fdc13b55 after the run). `resolve(root, relPath).exists()`: A2 (directory row), A3 and R3 F1 fail. `isSafe` dropped: A3 fails. Shape check with `File(root, relPath).isFile`: A3 fails. `isSafe` outside the catch: R3 F1 fails with `FileSystemException`. `IOException` catch dropped: A2 fails with `NoSuchFileException` (absent row) and R3 F1 fails. `InvalidPathException` catch dropped: R3 F1 fails. On 914a2ead: `emptyList()` in place of the candidates: A1 fails; `PhotoIngest.plan` filter on shape only (scratch edit of core, restored): A2 fails, `another property=ReuseExistingAsset`. Equivalent: `.isRegularFile` loosened to `true`, because `isSafe` already rejects a leaf that is not a regular file and an absent leaf throws; the shape check dropped, because `PhotoIngest.plan` passes only own photo-shaped candidates | pass |

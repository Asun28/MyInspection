---
id: T2-MEDIA-STORE-SURFACE
title: MediaFileStore refuses a write path through an alias, and its compiled classes show that only the media package reaches it
status: merged
depends_on: [T2-MEDIA-REUSE-PROBE]
parallelizable_with: [T2-MEDIA-HASH-IDENTITY]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/MediaFileStore.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/MediaOwnedPublishTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/MediaSurfaceTest.kt
  - specs/tasks/T2-MEDIA-STORE-SURFACE.md
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. WHEN MediaFileStore resolves a relative path, the media store shall throw IllegalArgumentException before any write IF NoFollowLeafDeletion.isSafe rejects the path, that is, a parent below the root is an alias or the leaf is a link or not a regular file.
  - R2. resolve, copyInto, deleteIfPresent, discardIn, photoAssetExists and publishStaged shall be Kotlin internal, so their JVM names carry a module suffix and none of them is callable under its plain name from another module.
  - R3. No compiled main class of :app outside the package nz.myinspection.app.media shall reference MediaFileStore.
  - R4. Among the compiled main classes of :app, only the classes of PhotoIngestOutcome.kt shall reference PhotoIngest.verifyReuseExists, and the classes of both pipelines shall reference planPhotoAsset.
forbid:
  - Any change to core sources or NoFollowLeafDeletion
  - A change to the canonical-path containment check of resolve; the new check is added before it
non_goals:
  - EvidenceCommands and any screen code (T2-CAPTURE-UI)
  - File symbolic links (T2-MEDIA-SYMLINK-PROOF)
acceptance:
  - "A1 [R1] MediaOwnedPublishTest in a real temporary directory - with photos/own/i a directory alias to photos/other/i, resolve, the internal copyInto and publishStaged of a staged file each throw IllegalArgumentException for photos/own/i/new.jpg; the other property's directory then holds only its original file with its original bytes, so no temporary file was written there (dod). Old A1, clause - a write cannot reach another property."
  - "A2 [R1] A plain new photo path still resolves and publishes its bytes (dod)."
  - "A3 [R2, R3, R4] MediaSurfaceTest - MediaFileStore has no Kotlin-public method with any of the six plain names (an internal member compiles to a JVM-public method whose name carries a module suffix); a scan of the compiled main classes of :app, found from the code source of MediaFileStore, reads more than 50 class files, finds the name nz/myinspection/app/media/MediaFileStore in CameraPhotoIngestPipeline classes and in no class file outside nz/myinspection/app/media/, finds verifyReuseExists only in PhotoIngestOutcomeKt classes, and finds planPhotoAsset in the classes of both pipelines (dod). Old A1, clause - a public business interface cannot call discardIn; the pipeline wiring of the reuse probe."
  - "A4 RED first - on base the DoD exits 1 because no test matches MediaOwnedPublishTest or MediaSurfaceTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaOwnedPublishTest" --tests "nz.myinspection.app.media.MediaSurfaceTest"
dod_exit: 0
dod_assert: MediaOwnedPublishTest and MediaSurfaceTest pass - resolve, copy and staged publish refuse a parent alias and write nothing in the other property, a plain path still publishes, MediaFileStore has no plain-named public entry point, no :app class outside the media package references it, and only planPhotoAsset calls verifyReuseExists while both pipelines call planPhotoAsset. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 140
hygiene: R4 mutants, each must fail a named test - remove the isSafe check from resolve (A1); make resolve public again (A3); in a scratch copy add a call to MediaFileStore from a class outside the media package (A3); in a scratch copy put the old inline verifyReuseExists block back into the camera pipeline only (A3)
doc_sync: TASK-BOARD row
---

# T2-MEDIA-STORE-SURFACE

## Deliverable
`MediaFileStore.resolve` first requires `NoFollowLeafDeletion.isSafe(root, relPath)`; `resolve`, the public
`copyInto` and `deleteIfPresent` become internal. New test classes `MediaOwnedPublishTest` and `MediaSurfaceTest`.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
On base `resolve` canonicalizes through aliases and checks only containment in the root. Both pipelines resolve the
target file with it before staging, so a parent junction to another property makes the stager, the pending lease and
the publish write into that property. Every write entry point goes through `resolve`, so one check before
canonicalization covers copy, staged publish and the staging target, and reads the original path, not the referent.
Kotlin `internal` does not hide a member from screens in `:app`, because they are in the same module; so A3 checks
compiled class files (lesson of T1-PRIVACY-MANIFEST-MEDIA: decide on compiled classes, not on source text).

## Design notes
- `isSafe` returns true for an absent leaf and absent parents, so a first publish to a new directory still works.
- A check-then-write race remains between `isSafe` and the move; the app is the only writer of its private storage.
- `SafeLogTest` calls the internal `copyInto` overload with the path `media/photo.jpg`; it is in the same module and
  that path is safe, so it passes unchanged.
- The class scan finds the classes directory from `MediaFileStore::class.java.protectionDomain.codeSource`. The
  checks on CameraPhotoIngestPipeline and the class count show that the scan read the right directory.
- New comments and messages are in English.

## Size estimate
Measured sketch (`git diff --numstat` on scratch copies): `MediaFileStore.kt` 2 added for the check and 3 added and 3
deleted for visibility; `MediaOwnedPublishTest.kt` 44 lines; `MediaSurfaceTest.kt` 34 lines plus about 8 for the
verifyReuseExists and planPhotoAsset checks. Attempt evidence about 10. Total about 104; budget 140. The card text is
registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.MediaOwnedPublishTest" --tests "nz.myinspection.app.media.MediaSurfaceTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
`MediaFileStore.resolve` now refuses a path that `NoFollowLeafDeletion.isSafe` rejects, before any write. `resolve`, `copyInto` and `deleteIfPresent` become `internal`.
### Why / Intent
On base, `resolve` checked only containment in the root. A parent junction to another property let a copy or a staged publish write into that property.
### How / Behaviour
`resolve` first requires `isSafe(root, relPath)` and throws `IllegalArgumentException` otherwise. The canonical containment check after it is unchanged. Copy, staged publish and the pipeline staging target all go through `resolve`.
### System impact
No caller changes. An absent leaf and absent parents still pass, so a first publish to a new directory works. No core source changes.
### Security
A write can no longer reach another property through a directory alias. A class file scan shows that only the media package of `:app` references `MediaFileStore`.
### Tests and review
`MediaOwnedPublishTest` runs in real temporary directories with a Windows junction as the alias. `MediaSurfaceTest` checks reflection names and scans the compiled main classes of `:app`. Six hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. A check-then-write race remains between `isSafe` and the move; the app is the only writer of its private storage.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T2-MEDIA-STORE-SURFACE.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `resolve, copy and staged publish refuse a parent alias and write nothing in the other property`: `photos/own/i` is a junction to `photos/other/i` (this host cannot create a symbolic link); `resolve`, the internal `copyInto` and `publishStaged` of a file staged outside the root each throw `IllegalArgumentException` for `photos/own/i/new.jpg`; `photos/other/i` then lists only `p.jpg` with bytes `other` | pass |
| A2 | `a plain new photo path resolves under the root and publishes its bytes`: `resolve` returns `<canonical root>/photos/own/i/new.jpg`, `publishStaged` returns the same file, and it reads `staged` | pass |
| A3 | `MediaSurfaceTest`, 3 tests: no public method of `MediaFileStore` has one of the six plain names; the scan of the code source of `MediaFileStore` (the `:app` classes jar, 589 class entries) finds `nz/myinspection/app/media/MediaFileStore` in `CameraPhotoIngestPipeline` classes and in no class outside `nz/myinspection/app/media/`; `verifyReuseExists` only in `PhotoIngestOutcomeKt`; `planPhotoAsset` in both pipelines | pass |
| A4 | RED on base 5bd2b7f4: DoD exit 1, `No tests found for given includes: [nz.myinspection.app.media.MediaSurfaceTest, nz.myinspection.app.media.MediaOwnedPublishTest](--tests filter)`. Test commit 69a8e824 on base code: DoD exit 1, `5 tests completed, 2 failed`; A1 `resolve` returned `...\media\photos\own\i\new.jpg` with no exception, A3 found `[resolve, copyInto, deleteIfPresent]` | pass |
| DoD | On 4df1d15a: exit 0; `MediaOwnedPublishTest` tests=2 and `MediaSurfaceTest` tests=3, skipped=0, failures=0. Neighbours run locally: `MediaOwnedDiscardTest` 3, `MediaPublishProofTest` 3, `MediaReuseProbeTest` 4, `SafeLogTest` 7, 0 failures; CI runs the full suite | pass |
| Guards | Each mutant ran alone under the DoD on 4df1d15a; the file was restored from a copy and its blob hash matched the committed one. `isSafe` check removed from `resolve`: A1 fails. `resolve` public: A3 (plain names) fails. 3-argument `copyInto` public: A3 fails. `deleteIfPresent` public: A3 fails. New main file `nz/myinspection/app/ScratchMediaCaller.kt` calling `MediaFileStore.resolve`: A3 (outside the media package) fails. Camera pipeline with the old inline `PhotoIngest.verifyReuseExists(...) { MediaFileStore.resolve(mediaRoot, relPath).exists() }` block: A3 (wiring) fails. No mutant failed to compile | pass |

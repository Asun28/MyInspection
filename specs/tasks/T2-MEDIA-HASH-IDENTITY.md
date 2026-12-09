---
id: T2-MEDIA-HASH-IDENTITY
title: Camera and import keep their different hash identities, proved against literal digests that share no production hash code
status: merged
depends_on: [T2-MEDIA-REUSE-PROBE]
parallelizable_with: [T2-MEDIA-STORE-SURFACE]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImportPipeline.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/ImportIdentityTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/VerifiedAssetWorkflowTest.kt
  - specs/tasks/T2-MEDIA-HASH-IDENTITY.md
plan_ref: plans/media-access-boundary.md
requirements:
  - R1. WHEN the camera mode of VerifiedAssetWorkflow records a photo, the workflow shall record the SHA-256 of the final staged JPEG bytes.
  - R2. WHEN the import pipeline copies a source, the pipeline shall compute the import identity with one internal function, copySourceAndHash, that returns the SHA-256 of the original source bytes and takes no quality profile.
  - R3. WHEN a source is imported again into the same property after its first asset was recorded, planPhotoAsset shall return ReuseExistingAsset on the first asset's path; for another property or another source it shall return WriteNewAsset.
  - R4. The expected digests in these tests shall be literals computed outside the code base, and no assertion shall compute them with ContentHash or StreamDigests.
forbid:
  - Any change to core sources, to ContentHash, StreamDigests or VerifiedAssetWorkflow
  - A change to the strings that PhotoStreamingWiringTest asserts in PhotoImportPipeline.kt
  - Removing or weakening an assertion of another test
non_goals:
  - Android Bitmap decoding or JPEG encoding; the pipeline runs on a device in T2-CAPTURE-UI
  - The frozen canonical and backup hash code
acceptance:
  - "A1 [R1, R4] VerifiedAssetWorkflowTest - the camera mode test compares the recorded digest of the bytes final-camera-jpeg with the literal d9fb5c12f7462db7f001b29b9c7476f4a43c2cd9f2d05d781a1f689a37cda413, the import mode test uses the literal 5931e79c9a36e39f44806d8b1e472813b1d883f066ee5ce0df4e861e2c104c90 of original-import-source, sha256Of encodes hex with java.util.HexFormat, and the file no longer references ContentHash; every test of the class passes (dod). Old A3, clause - the hash oracle shares no implementation under test, camera."
  - "A2 [R2, R4] ImportIdentityTest in a real temporary directory - copySourceAndHash of the bytes original-import-source returns the literal 5931e79c... above and leaves the same bytes in the scratch file (dod). Old A3, clause - independent oracle, import."
  - "A3 [R2, R3] A first import plans a new asset and its file is written with arbitrary final JPEG bytes (any quality profile); a lookup keyed by property and hash records it; a second copySourceAndHash of the same source returns the same digest, and planPhotoAsset returns ReuseExistingAsset on the first path; for another property it returns WriteNewAsset at that property's derived path, and another source gives another digest and WriteNewAsset (dod). Old A3, clause - the same source at a different quality keeps the import dedupe identity."
  - "A4 [R1, R2] Camera and import still call VerifiedAssetWorkflow.encodeStagePublishRecord once each and keep their hash sources; PhotoStreamingWiringTest passes unchanged in the same DoD run (dod). Old A3, clause - camera and import reuse VerifiedAssetWorkflow (true on base; this card keeps the proof in its DoD)."
  - "A5 RED first - on base the DoD exits 1 because no test matches ImportIdentityTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.VerifiedAssetWorkflowTest" --tests "nz.myinspection.core.media.PhotoStreamingWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportIdentityTest"
dod_exit: 0
dod_assert: VerifiedAssetWorkflowTest with literal and HexFormat oracles, PhotoStreamingWiringTest and ImportIdentityTest pass - camera records the literal digest of its final bytes; import identity is the literal digest of the source bytes, a second import of the same source into the same property is planned as a reuse, and another property or another source is planned as a new asset. On base it exits 1 because the app filter matches no test.
review_gate: codex {verdict:pass}
budget: 110
hygiene: R4 mutants in a scratch copy, each must fail a named test - make ContentHash.hex emit upper-case hex (A1 and A2; with the old ContentHash oracle the A1 tests pass under this mutant, and the evidence records that run on base); make copySourceAndHash digest the scratch file name in place of the bytes (A2, A3). The PhotoIngest.plan property-filter mutant belongs to T2-MEDIA-REUSE-PROBE A2, which supplies a candidate of another property
doc_sync: TASK-BOARD row
---

# T2-MEDIA-HASH-IDENTITY

## Deliverable
`PhotoImportPipeline.copySourceAndHash(sourceStream, tempDir, scratchRelPath)`, internal, holds the copy and source
digest that `ingest` does inline on base; `ingest` calls it. New test class `ImportIdentityTest`. The ContentHash
oracles in `VerifiedAssetWorkflowTest` change to literals and to `java.util.HexFormat`.

## Why
One of eight cards split from `T2-MEDIA-ACCESS-BOUNDARY` on 2026-12-09 (plan `plans/media-access-boundary.md`).
Both pipelines already use `VerifiedAssetWorkflow` (CameraPhotoIngestPipeline.kt:65, PhotoImportPipeline.kt:102), and
`PhotoStreamingWiringTest` asserts it. Two parts of old A3 are open on base:
- The staged digest is `StreamDigests`, which encodes with `ContentHash.hex`. The workflow tests compute the expected
  value with `ContentHash.sha256Hex`, so the oracle shares the code under test.
- No test runs the production import identity: the digest is computed inline in `ingest`, which needs Android
  `BitmapFactory` and a database, so no JVM test reaches it.

## Design notes
- Keep the parameter name `sourceStream` and the lines `DigestInputStream(sourceStream, digest)` and
  `val contentHash = ContentHash.hex(digest.digest())` inside the helper; `PhotoStreamingWiringTest` asserts both
  strings in this file.
- The helper takes no quality profile, so the identity cannot depend on one. That `ingest` calls the helper is visible
  in the source; the device run of the pipeline belongs to T2-CAPTURE-UI.
- The literals are the SHA-256 of the ASCII strings `final-camera-jpeg` and `original-import-source`. The card author
  computed them with `sha256sum`; the implementer checks them with a second tool and records the command.
- New comments and messages are in English.

## Size estimate
Measured sketch (`git diff --numstat` on scratch copies): `PhotoImportPipeline.kt` 11 added and 3 deleted, about 2
more to keep the asserted strings; `VerifiedAssetWorkflowTest.kt` 6 added and 3 deleted; `ImportIdentityTest.kt` 50
lines. Attempt evidence about 10. Total about 85; budget 110. The card text is registered on base before the run, so
only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.VerifiedAssetWorkflowTest" --tests "nz.myinspection.core.media.PhotoStreamingWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportIdentityTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
`PhotoImportPipeline.copySourceAndHash` now holds the import identity, and `ingest` calls it. The workflow tests compare digests with literals, not with `ContentHash`.
### Why / Intent
The old oracles used `ContentHash`, the code under test. No JVM test ran the production import identity, because `ingest` needs Android `BitmapFactory` and a database.
### How / Behaviour
The helper copies the source to the scratch file through a `DigestInputStream` and returns the SHA-256 of the source bytes. It takes no quality profile. The behaviour of `ingest` does not change.
### System impact
One internal function in `PhotoImportPipeline.kt`. No core source changes. The strings that `PhotoStreamingWiringTest` asserts stay in the file.
### Security
No change to file access. The import dedupe identity stays the digest of the original source bytes.
### Tests and review
`ImportIdentityTest` runs in real temporary directories. Literal digests come from `sha256sum` and Node `crypto`. Two hand mutants each fail named tests. R3 review is by Codex.
### Risk
Low. The change moves three lines into a helper. That `ingest` calls the helper is a source fact until the device run of T2-CAPTURE-UI.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T2-MEDIA-HASH-IDENTITY.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `camera mode derives its plan hash from the closed staged JPEG` expects `d9fb5c12...cda413`; `import mode records its precomputed original source hash not the staged JPEG digest` uses `5931e79c...2c104c90`; `sha256Of` uses `HexFormat.of().formatHex`; the file has no `ContentHash` reference. DoD run: `tests="13" failures="0"` | pass |
| A2 | `copySourceAndHash returns the digest of the source bytes and leaves those bytes in the scratch file`: digest `5931e79c...2c104c90`, scratch bytes equal the source. Literals checked with `sha256sum` and `node` (`createHash('sha256')`), both equal | pass |
| A3 | `a second import of the same source reuses the first asset only in the same property`: first plan `WriteNewAsset(photos/own/i/p1.jpg)`, file written; second digest equal; `ReuseExistingAsset(photos/own/i/p1.jpg)`; property `other` gives `WriteNewAsset(photos/other/i/p3.jpg)`; source `other-import-source` gives `30c27353...c825856a` and `WriteNewAsset(photos/own/i/p4.jpg)`. DoD run: `tests="2" failures="0"` | pass |
| A4 | `PhotoStreamingWiringTest` unchanged, `tests="4" failures="0"` in the same DoD run | pass |
| A5 | RED on base 5bd2b7f4: DoD exit 1, `No tests found for given includes: [nz.myinspection.app.media.ImportIdentityTest](--tests filter)`. Test commit ec6b314a: DoD exit 1, `Unresolved reference 'copySourceAndHash'` | pass |
| Hygiene | Each mutant ran alone under the DoD with `--continue` on 8580a65d; an inverse `sed` restored the file and its SHA-256 matched. `ContentHash.hex` with `%02X`: on base 5bd2b7f4 the old ContentHash oracles pass (only the literal high entropy test fails, 13 tests, 1 failure); on the candidate the camera mode test (A1), the high entropy test and both `ImportIdentityTest` tests (A2, A3) fail. `copySourceAndHash` digesting `scratchRelPath`: both `ImportIdentityTest` tests (A2, A3) and `PhotoStreamingWiringTest` (asserted string) fail | pass |
| Guards | The change adds no guard. Not covered by a JVM test: `ingest` keeping an inline digest and not calling the helper; this stays a source fact until T2-CAPTURE-UI | n/a |

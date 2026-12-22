---
id: T2-CAP2-PUBLISH-SYNC
title: Photo ingest syncs the photo directory after each publish and before the photo row, at all three publish sites
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/VerifiedAssetWorkflow.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotoIngestPipeline.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImportPipeline.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/ImportPhotoPublishing.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/VerifiedAssetWorkflowTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - android/core/build.gradle.kts
  - android/app/src/test/kotlin/nz/myinspection/app/media/ImportPhotoMediaTest.kt
  - specs/tasks/T2-CAP2-PUBLISH-SYNC.md
sweep: "git grep on 5ec6c51d in android/*/src/main for Files.move, renameTo(, publishStaged and encodeStagePublishRecord. MediaFileStore.publish is the only rename of a photo file. Its callers are publishStaged at CameraPhotoIngestPipeline.kt:78, PhotoImportPipeline.kt:112 and ImportPhotoPublishing.kt:18, and copyInto, which writes the import scratch copy. The two workflow callers have one wiring guard, assertLeaseIsWired in PhotoOrphanCleanupWiringTest."
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "MediaFileStore.publish renames the staged file with Files.move, and no directory sync follows before the photo row commits. A rename is durable only after a sync of its parent directory, so a power cut can keep the row and lose the file name."
  same_class: "MediaFileStore.copyInto also calls publish; it writes the import scratch copy, which the pipeline deletes and no row names. ImportMediaStaging already forces its marker and the marker's directory chain. PendingPhotoLease.acquire syncs the directory chain of camera and import before publish; the report import publisher holds no lease."
requirements:
  - R1. WHEN VerifiedAssetWorkflow has published an asset, it shall call syncPublishedParent with the parent of the target after the publish step and before the record step.
  - R2. IF syncPublishedParent throws, THEN VerifiedAssetWorkflow shall throw that failure, run neither record nor lease finish, and close the lease.
  - R3. WHEN VerifiedAssetWorkflow publishes no asset, it shall not call syncPublishedParent.
  - R4. CameraPhotoIngestPipeline and PhotoImportPipeline shall pass PhotoDirectoryDurability::sync as syncPublishedParent.
  - R5. WHEN ImportPhotoPublishing has moved a photo into place, it shall sync each directory from the photo's parent up to the parent of the media root before it returns.
  - R6. IF a directory sync of ImportPhotoPublishing throws, THEN publish shall throw that failure and delete its staged copy.
forbid:
  - A change to a frozen path, to MediaFileStore, to PendingPhotoLease or to PhotoDirectoryDurability
  - A new dependency
non_goals:
  - "The phone measurement of shutter to next item (issue 704, Acceptance item 4). The owner takes it under the follow-up card T2-CAP2-PUBLISH-SYNC-TIMING; section Phone measurement states the handover. This card does not wait for it."
  - "Option B of issue 704, a sync in PublicationLease.finish after record."
  - "A sync after MediaFileStore.copyInto. It writes the import scratch copy under tempDir, which the pipeline deletes and no row names."
  - "A sync of the ancestors of the camera and import target. PendingPhotoLease.acquire syncs them, up to the parent of the media root, before publish (PendingPhotoLease.kt:210)."
  - "The SQLite journal and sync mode of the device (#710). Whether a power cut loses the row or the file first (issue 704, section Effect)."
  - "A power-cut or forced-kill test. A JVM test cannot cut power, and a process kill keeps a rename that returned (owner comment of 2026-12-22)."
acceptance:
  - "A1 [R1] VerifiedAssetWorkflowTest - recording fakes see stage, verify, lease, publish, sync of the target parent, record, finish and close, in that order (dod)."
  - "A2 [R2] VerifiedAssetWorkflowTest - a sync seam that throws an IOException makes the workflow throw that exception. Record and finish do not run, the lease closes, the published file stays and no staged temp remains (dod)."
  - "A3 [R3] VerifiedAssetWorkflowTest - a camera reuse, which publishes nothing, completes with a sync seam that throws (dod)."
  - "A4 [R2, R4] PhotoOrphanCleanupWiringTest - camera and import each pass syncPublishedParent = PhotoDirectoryDurability::sync between publish and record. ImportPhotoPublishing passes PhotoDirectoryDurability::sync by default (dod)."
  - "A5 [R2] PhotoOrphanCleanupWiringTest - PhotoIngestPendingLease starts with the disposition RETAIN and passes its disposition to its close action (dod)."
  - "A6 [R5] android/core/build.gradle.kts lists ImportPhotoPublishing.kt in appMediaWiringSources, so a change to it reruns the guard after a cached run (dod)."
  - "A7 [R5] ImportPhotoMediaTest - after the move, the publisher syncs the photo's parent, each ancestor below the media root, the media root and its parent. Each is synced once, in that order (dod)."
  - "A8 [R6] ImportPhotoMediaTest - a sync seam that throws an IOException makes publish throw it. The published file keeps its bytes, and the attempt directory holds only the committer's staged file (dod)."
  - "A9 In the same Gradle run, MediaPublishProofTest and the refusal of other bytes in ImportPhotoMediaTest pass. PendingPhotoLeaseTest, PendingPhotoAssetCleanupTest and ImportCommitterTest pass (dod)."
  - "A10 RED first - with the new tests and both seams declared but never called, the DoD exits 1 on assertion failures. Attempt evidence records the exit code and the failing tests."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.VerifiedAssetWorkflowTest" --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" --tests "nz.myinspection.core.media.PendingPhotoLeaseTest" --tests "nz.myinspection.core.media.PendingPhotoAssetCleanupTest" --tests "nz.myinspection.core.report.importing.commit.ImportCommitterTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoMediaTest" --tests "nz.myinspection.app.media.MediaOwnedPublishTest" --tests "nz.myinspection.app.media.MediaPublishProofTest"
dod_exit: 0
dod_assert: Every test of the five :core classes and the three :app classes that runs passes. The workflow syncs the target parent after publish and before record. A sync failure stops before record and closes the lease unfinished. Both pipelines wire PhotoDirectoryDurability::sync. An unfinished lease closes with RETAIN. The report import publisher syncs the new directory chain after the move.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test. M1 the workflow never calls the sync (A1, A2). M2 the workflow syncs after record (A1). M3 the workflow syncs the target instead of its parent (A1). M4 the workflow catches the sync failure and still records (A2). M5 the workflow syncs outside the publish branch (A3). M6 camera passes no sync (A4). M7 ImportPhotoPublishing syncs only the photo's parent (A7). M8 ImportPhotoPublishing catches the sync failure (A8). M9 ImportPhotoPublishing passes a no-op sync by default, run right after an unmutated run with the same tasks and test filters (A4, A6). M10 PhotoIngestPendingLease starts with RECORDED (A5).
doc_sync: None after merge. The registration commit updates plans/capture-2.md lines 59, 94 and 284 to 286.
---

# T2-CAP2-PUBLISH-SYNC

## Deliverable
Each photo publish now syncs the photo directory before the photo row commits (issue #704, option A).
New: the seam `syncPublishedParent: (File) -> Unit` of `VerifiedAssetWorkflow`, and the seam `syncDirectory` of `ImportPhotoPublishing.publish`.
Changed: the workflow call of `CameraPhotoIngestPipeline` and `PhotoImportPipeline`, and `ImportPhotoPublishing.publish`.
`android/core/build.gradle.kts` lists `ImportPhotoPublishing.kt` as an input of the `:core` test task.
Tests: two new tests and one changed reuse case in `VerifiedAssetWorkflowTest`, and one wiring line and two assertions in `PhotoOrphanCleanupWiringTest`.
`ImportPhotoMediaTest` has one changed case and one new case.

## Why
Issue #704, read on 5ec6c51d.
`VerifiedAssetWorkflow.kt:71-78` publishes, then records.
Camera publishes at `CameraPhotoIngestPipeline.kt:78`, import at `PhotoImportPipeline.kt:111-113`, and report import at `ImportPhotoPublishing.kt:18`.
Each calls `MediaFileStore.publishStaged`, a `Files.move` with no option (`MediaFileStore.kt:43-44`, `118-128`).
No directory sync follows. After a power cut, an active photo row can name a file whose directory entry was lost.
The issue cites Pillai et al., OSDI 2014: a rename is durable only after a sync of its parent directory.
The owner's comment of 2026-12-22 sets the proof as an ordering test. The photo row must not commit before the sync of the renamed file's directory returns.
A1 and A2 are that test: the fake publish renames a real file, and record runs only after the sync returns.

## Design notes
- The workflow calls `syncPublishedParent(target.parentFile)` inside the publish branch, after `publish` and before `record`. A reuse publishes nothing and syncs nothing.
- In both pipelines the workflow target is the final path: `WriteNewAsset.relPath` is `MediaPaths.photoRelPath(property, inspection, photo)`, and the staged temp is its sibling.
- A sync failure takes the existing catch path. The lease closes without `finish`, so `PhotoIngestPendingLease` keeps the disposition `RETAIN` and the marker stays.
- The published JPEG then has no row. `PendingPhotoAssetCleanup` deletes it before its marker on the next pass (`cleanup deletes an unadopted JPEG before its marker`, in the DoD).
- Camera and import sync only the parent. `StreamFileStager` created the parent before the lease. `PendingPhotoLease.acquire` synced the chain up to the parent of the media root before publish.
- Report import holds no lease, and its inspection directory is new. `ImportPhotoPublishing` therefore syncs the chain from the photo's parent up to the parent of the media root, as the lease does.
- A report import publish failure stops the committer before its transaction. `ImportCommitterTest` (`a failure while publishing ... leaves nothing`) covers that path.
- The workflow seam defaults to no sync, so the 13 existing test calls of `encodeStagePublishRecord` do not change. `assertLeaseIsWired` fails if a pipeline drops the wiring.
- The wiring test reads app sources as declared inputs of the `:core` test task. Without `ImportPhotoPublishing.kt` in that list, a cached run would miss a change to it.
- A second source guard checks that `PhotoIngestPendingLease` starts with `RETAIN` and passes its disposition to its close action. The class has no JVM test.
- `PhotoDirectoryDurability.sync` uses `android.system.Os`, which the JVM tests cannot run. The tests use the seams; the wiring guard checks the Android adapter is the one passed.
- The first `ImportPhotoMediaTest` case passes a recording seam, because its default would call `Os.open` on the JVM. Its assertions do not change, and one assertion is added.
- Cost: one directory sync for each new camera or import photo, on the ingest thread.
- Report import costs one sync for each directory of the chain, for each photo.

## Phone measurement (owner, follow-up card)
The issue asks for the time from shutter to next item on a physical phone, before and after, with sample count, p50 and p95.
This card does not take that measurement, and its run does not wait for it. No lane runs adb or touches the phone.
On 5ec6c51d no screen calls `CameraPhotoIngestPipeline.ingest` (issue #703, fact 4), so no shutter-to-next flow exists to time.
- Holder: the follow-up card `T2-CAP2-PUBLISH-SYNC-TIMING`. It is registered with the wave 2b card that connects the photo-run shutter to `CameraPhotoIngestPipeline.ingest`, and it depends on that card and on this card.
- Who measures: the owner, on the owner's test phone, a Samsung SM-A346E with Android 13 (owner comment of 2026-12-22).
- That phone mounts its data partition as f2fs with `fsync_mode=nobarrier`, so its fsync does not flush the device cache.
- The measured cost therefore applies to that phone and that mount only.
- The follow-up card adds a debug log line with the tag `MITiming`. Each line holds the APK label, a run id and the milliseconds from the shutter callback to the next item on screen.
- The label is `before` or `after`, set by the Gradle property `miTimingLabel`. The app picks the run id once per process start.
- Build handover: the lane builds two debug APKs from the follow-up candidate.
- The command is `cmd /c android\gradlew.bat -p android --offline --no-daemon -PmiTimingLabel=<before|after> :app:assembleDebug`.
- `after.apk` is the candidate. `before.apk` is the same commit with the line `syncPublishedParent = PhotoDirectoryDurability::sync,` removed from `CameraPhotoIngestPipeline.kt` in a scratch worktree, never committed.
- The lane copies each `android/app/build/outputs/apk/debug/app-debug.apk` to `_local/timing-704/`, records both SHA-256 values in the follow-up card and stops for the owner.
- Owner steps for each APK: `adb install -r -d <apk>`, then `adb logcat -c`, then at least 30 photos in one photo run.
- The owner then saves the log with `adb logcat -d -s MITiming > _local/timing-704/<before|after>.log`.
- Record: the session keeps the lines of one label and one run id in each log. It needs at least 30 such lines in each.
- The session computes the sample count, p50 and p95 of each log. It writes them in the Attempt evidence of the follow-up card, with both APK SHA-256 values and the phone model.
- The follow-up card closes only on this record.
- If the p95 of `after` exceeds 1000 ms, the record says so, and the sync stays (issue #704: durability ranks above speed).

## Size estimate
A prototype on 5ec6c51d changes 101 lines by `git diff --numstat`, 97 added and 4 deleted.
Production: 6 in `VerifiedAssetWorkflow.kt`, 1 each in the two pipelines, 13 in `ImportPhotoPublishing.kt`, 1 in `android/core/build.gradle.kts`.
Tests: 50 in `VerifiedAssetWorkflowTest.kt`, 9 in `PhotoOrphanCleanupWiringTest.kt`, 20 in `ImportPhotoMediaTest.kt`.
The budget of 120 is the owner's stop limit of issue #704. The card file does not count.
The registration commit changes 8 lines of `plans/capture-2.md`; with them the total is 109.
The change fits one card, so the camera path and the import path are not split.
On the prototype the DoD exits 0 with 81 tests and 0 failures. Three lease tests skip because the drafter's Windows host refuses symbolic links; the RED run skips the same three.
With the new tests and both sync calls removed, the DoD exits 1 on four assertion failures, two in each module.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the eight classes that runs passes.

## Attempt evidence
Run of 2026-12-22 by the orch lane (session 03bae268, goal g-20261222211006-daa6bf), on base b6254e59.

| Step | Result |
| --- | --- |
| RED (A10) at 34e71ff4: the new tests, both seams declared and never called, no pipeline wiring | DoD exit 1 in 132 s, 81 tests, 5 failed on assertions, 3 skipped |
| GREEN at 0eb1d455 | DoD exit 0 in 64 s, 81 tests, 0 failed, 3 skipped |

The RED failures:
- VerifiedAssetWorkflowTest, sync order: `expected [[stage, verify, lease, publish, sync:inspection, record, finish:recorded, close]] but found [[stage, verify, lease, publish, record, finish:recorded, close]]`.
- VerifiedAssetWorkflowTest, sync failure: `Expected an exception of class java.io.IOException to be thrown, but was completed successfully with the result: <recorded>`.
- PhotoOrphanCleanupWiringTest: ``expected `syncPublishedParent = PhotoDirectoryDurability::sync,` after the previous lifecycle boundary``.
- ImportPhotoMediaTest, directory chain: `expected [[media/photos/own/new-inspection, media/photos/own, media/photos, media, ]] but found [[]]`.
- ImportPhotoMediaTest, sync failure: `Expected an exception of class java.io.IOException to be thrown, but was completed successfully.`

| Item | Proof | Result |
| --- | --- | --- |
| A1 | VerifiedAssetWorkflowTest `issue 704 - the parent of the published target is synced after publish and before record` | pass |
| A2 | VerifiedAssetWorkflowTest `issue 704 - a parent sync failure is thrown before record and the lease closes unfinished` | pass |
| A3 | VerifiedAssetWorkflowTest `camera mode derives its plan hash from the closed staged JPEG`, whose sync seam throws | pass |
| A4 | PhotoOrphanCleanupWiringTest `both ingest adapters acquire the sidecar after planning before publish and resolve it after recording` | pass |
| A5 | The RETAIN assertion of the same wiring test | pass |
| A6 | Mutant M9 right after the unmutated run B9: the guard reran and failed | pass |
| A7 | ImportPhotoMediaTest `publishes a staged photo into a new directory, discards its copy and never replaces other bytes` | pass |
| A8 | ImportPhotoMediaTest `issue 704 - a directory sync failure is thrown after the move and the copy is discarded` | pass |
| A9 | The GREEN DoD: MediaPublishProofTest 3, ImportPhotoMediaTest 4, PendingPhotoLeaseTest 16 with 1 skipped, PendingPhotoAssetCleanupTest 28 with 2 skipped, ImportCommitterTest 10 | pass |
| A10 | The RED row | exit 1 |
| Size | 97 added and 4 deleted lines outside this card file, 101 of 120 | pass |

The three skipped tests need symbolic links, which this Windows host refuses. They skip in the RED run too.

Mutants and guard sweep on 0eb1d455, each alone, each restored by SHA-256. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 the workflow never calls the sync | A1, A2 |
| M2 the workflow syncs after record | A1, A2 |
| M3 the workflow syncs the target instead of its parent | A1 |
| M4 the workflow catches the sync failure and still records | A2 |
| M5 the workflow syncs outside the publish branch | A3 |
| M6 camera passes no sync | A4 |
| M6b import passes no sync | A4 |
| M7 ImportPhotoPublishing syncs only the photo's parent | A7 |
| M8 ImportPhotoPublishing catches the sync failure | A8 |
| G1 the directory chain has no upper bound | A7 |
| B9 control: no mutation, the tasks and filters of M9 | none, exit 0 |
| M9 ImportPhotoPublishing passes a no-op sync by default, right after B9 | A4 |
| M10 PhotoIngestPendingLease starts with RECORDED | A5 |

M6b and G1 are additions of this run. G1 loosens the one bound that the change adds, the stop at the parent of the media root.

## PR summary
### What
Each photo publish now syncs the photo directory before the photo row commits. Issue #704.
### Why / Intent
A rename is durable only after a sync of its directory. A power cut could keep the photo row and lose the file name.
### How / Behaviour
Camera and import sync the photo's directory after the move and before the row. Report import syncs each directory from the photo up to the parent of the media root. If a sync fails, the app writes no photo row.
### System impact
Camera and photo import add one directory sync for each new photo. Report import adds one sync for each directory of the chain. No schema or dependency changes.
### Security
Not applicable: the change adds no input, permission or network access.
### Tests and review
Tests check the order, the failure path and the wiring. Each planned mutant fails a named test. JVM tests cannot call the Android sync or cut power. No test ran on a phone.
### Risk
Low. A failed directory sync now fails the ingest. The existing cleanup deletes the file that has no row. The added time is not measured.
### Ownership
Card T2-CAP2-PUBLISH-SYNC, plan `plans/capture-2.md`. The owner measures the time on a phone under T2-CAP2-PUBLISH-SYNC-TIMING.
### Docs
None. The registration commit updated the plan.

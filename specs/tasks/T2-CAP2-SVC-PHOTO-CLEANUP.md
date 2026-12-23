---
id: T2-CAP2-SVC-PHOTO-CLEANUP
title: PhotoCleanup runs the orphan photo cleanup on the one database of the assembly, so the cleanup worker needs no database of its own
status: todo
depends_on: [T2-CAP2-SVC-PHOTO-RUN]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoCleanup.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoCleanupTest.kt
  - specs/tasks/T2-CAP2-SVC-PHOTO-CLEANUP.md
plan_ref: plans/capture-2.md
requirements:
  - R1. PhotoCleanup.run shall run PhotoOrphanCleanupRunner on the database of the assembly with the media root, deleter and directory sync that it is given, and return the report of that run.
  - R2. ApplicationAssembly.photoCleanup shall open no database and no file; a run uses the database of the assembly.
forbid:
  - A change to a frozen path, or a change of PhotoOrphanCleanupRunner or OrphanedAssetCleanup
non_goals:
  - "The composition and the worker that call it (T2-CAP2-SVC-CLEANUP-READY, T2-CAP2-SVC-CLEANUP-DB)"
  - "The draft step before the orphan cleanup (T2-CAP2-SVC-DRAFT-CLEANUP)"
  - "A gate for the orphan cleanup: it reads the database and deletes files without the gate, as on master; the card that retires the assembly before a restore stops the worker (plan, open item W4)"
acceptance:
  - "A1 [R1][R2] PhotoCleanupTest - on real SQLite through ApplicationAssembly.assemble, with a JPEG for each of two photos, a run deletes the JPEG of the soft-deleted photo, keeps the JPEG of the active one, and reports SUCCESS (dod)."
  - "A2 [R1] PhotoCleanupTest - a run deletes a pending JPEG that no photo row names, leaves no JPEG, and calls the given directory sync with its directory (dod)."
  - "A3 PhotoOrphanCleanupRunnerTest passes unchanged in the same Gradle run (dod)."
  - "A4 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without PhotoCleanup.kt the compile fails. With photoCleanup() stubbed to an empty report, A1 and A2 fail on their assertions: no file deleted."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PhotoCleanupTest" --tests "nz.myinspection.core.media.PhotoOrphanCleanupRunnerTest"
dod_exit: 0
dod_assert: PhotoCleanupTest passes on real SQLite through ApplicationAssembly.assemble - a run deletes the JPEG of a soft-deleted photo, keeps the JPEG of an active one, deletes a pending JPEG and forwards its directory sync. PhotoOrphanCleanupRunnerTest passes.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - photoCleanup runs no orphan cleanup (A1); photoCleanup drops the given directory sync (A2)
doc_sync: None after merge.
---

# T2-CAP2-SVC-PHOTO-CLEANUP

## Deliverable
`ApplicationAssembly.photoCleanup()` runs the orphan photo cleanup on the database of the assembly (issue #703, fix 5, first part).
New: `PhotoCleanup` and `photoCleanup()` in `core/application/PhotoCleanup.kt`; `PhotoCleanupTest`.

## Why
Issue #703, fix 5: the draft step runs before the orphan cleanup of the worker, on the one `DraftDiscard` of the process.
On master the worker opens its own `AndroidSqliteDriver` and builds `PhotoOrphanCleanupRunner` on that database.
`specs/android-module-boundaries.md` gives a worker only the use cases and results that it needs, not the whole database.
This card gives the worker that use case. T2-CAP2-SVC-CLEANUP-READY and T2-CAP2-SVC-CLEANUP-DB then wire it.

## Design notes
- `PhotoCleanup.run` takes the media root and the file adapters of `:app`, as `history(readable)` takes its port. `photoCleanup()` opens no database and no file when it builds the use case.
- A run uses the cleaners of `core/media`. They read the database and open the files and pending markers under the media root, as on master.
- The run takes a `File`, so the `PhotoCleanupKt` facade is not a root of `CommandSurfaceTest`, which bans file types. `AppServices` does not hold it either; T2-CAP2-SVC-CLEANUP-READY puts it on `CompositionResult.Ready` for the worker.
- The test creates a JPEG under a new media root for each path that it names. Its deleter records each path and returns the result of deleting the file.
- After the run the test lists the JPEGs that remain, so A1 and A2 check the files, not only the delete calls. The sync records each directory.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-PHOTO-RUN changes 112 lines: `PhotoCleanup.kt` 17 and `PhotoCleanupTest.kt` 95, all added.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223032101-530a2d), on base ec507f52. Each step is one run of the `dod_command`. Every step except RED 1 adds `--rerun`, so no test result comes from the build cache.

| Step | Result |
| --- | --- |
| RED 1 (A4) at 235a7bcd: the new test without PhotoCleanup.kt | DoD exit 1 in 63 s, the test compile fails: `Unresolved reference 'photoCleanup'` |
| RED 2 (A4) at 09ba29b6: `photoCleanup()` returns an empty report | DoD exit 1 in 35 s, 19 tests, 2 failed: A1 and A2, each on the JPEGs that remain, because no file was deleted |
| GREEN at e7e0dcec | DoD exit 0 in 22 s, 19 tests, 0 failed, 0 skipped |

The first RED 2 (c8c78874) also failed A1 and A2 on their assertions. The first GREEN (6760cbc0) then failed A1, because of the test: TestNG uses one instance of the class for both tests, so the record of deleted paths held the path of the other test. `setUp` now clears both records. No assertion changed, and RED 2 and GREEN ran again on the corrected test. The production code is the same in 6760cbc0 and e7e0dcec.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | PhotoCleanupTest `a run on the database of the assembly deletes the file of a soft-deleted photo and keeps the file of an active one` | pass |
| A2 | PhotoCleanupTest `a run deletes a pending JPEG that no photo row names, and syncs its directory through the given function` | pass |
| A3 | PhotoOrphanCleanupRunnerTest (17 tests), unchanged, in the same Gradle run | pass |
| A4 | The rows RED 1 and RED 2 | exit 1 each time |
| Size | 112 added lines outside this card file, of 120 | pass |

A1 and A2 read the path and the content of each JPEG under the media root after the run. Before the run A1 checks that both JPEGs exist. Each test has a new media root under the temp folder and removes it.

R2: the photo rows exist only in the in-memory database of the assembly, so a run on another database deletes no file for A1. `photoCleanup()` builds one lambda and receives no way to open a database. No test counts opened files.

Mutants on e7e0dcec, each alone with `--rerun` on the classes of the DoD, then the file restored and compared with the commit. The unchanged file passed the same runner first. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 `photoCleanup` runs no orphan cleanup | A1, A2 |
| M2 `photoCleanup` drops the given directory sync | A2 |
| M3 `photoCleanup` drops the given deleter and reports success | A1, A2, on the files |
| M4 `photoCleanup` uses another media root | A2 |
| M5 `photoCleanup` returns an empty report after the run | A1 |
| M6 `photoCleanup` also deletes every JPEG without the given deleter | A1, on the files: the active JPEG is gone |

M3 to M6 are additions of this run. The change adds no guard, so there is no guard to sweep.

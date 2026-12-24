---
id: T2-CAP2-SVC-DRAFT-CLEANUP
title: The photo cleanup soft-deletes the photos of discarded drafts whose Undo window has ended, through the one DraftDiscard of the assembly, before its orphan cleanup
status: todo
depends_on: [T2-CAP2-SVC-CLEANUP-DB, T2-CAP2-SVC-DRAFT-DISCARD]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DiscardedDraftPhotos.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoCleanup.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DiscardedDraftPhotosTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoCleanupTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - specs/tasks/T2-CAP2-SVC-DRAFT-CLEANUP.md
plan_ref: plans/capture-2.md
sweep: "git grep -nE 'removeEndedDiscardPhotos|PhotoOrphanCleanupRunner\\(' 5ec6c51d -- android/app/src/main android/core/src/main (2026-12-23): removeEndedDiscardPhotos has no caller, and after T2-CAP2-SVC-CLEANUP-DB photoCleanup() is the one caller of the orphan runner, so photoCleanup() is the one place that runs the draft step first."
requirements:
  - R1. DiscardedDraftPhotos.removeEnded shall run removeEndedDiscardPhotos of the one DraftDiscard of the assembly inside gatedWrite and return its number.
  - R2. IF the assembly is retired, THEN removeEnded shall soft-delete no photo and return 0.
  - R3. WHEN PhotoCleanup runs, it shall call removeEnded before PhotoOrphanCleanupRunner.run, so the orphan cleanup of the same run deletes the file of each released photo whose path no active photo names.
  - R4. The public JVM surface of DiscardedDraftPhotos and its facade shall name no database, driver, transacter, query, file or path type.
forbid:
  - A change to a frozen path, or a file deletion inside :core outside the orphan cleanup
non_goals:
  - "A new schedule for the worker: it keeps the schedule of PhotoOrphanCleanupScheduler"
  - "The connection of the worker and its Maintenance rule (T2-CAP2-SVC-CLEANUP-DB)"
  - "A change in :app: the worker already runs photoCleanup of the process composition"
acceptance:
  - "A1 [R1] DiscardedDraftPhotosTest - of two discarded drafts, the run removes the photo of the first, whose window the second discard ended, returns 1, and keeps the photo of the open window (dod)."
  - "A2 [R2] DiscardedDraftPhotosTest - after retire(), removeEnded returns 0 and the photo stays active (dod)."
  - "A3 [R3] PhotoCleanupTest - with a JPEG for the photo of each of two discarded drafts, one photo cleanup run deletes the JPEG of the photo whose window ended, keeps the JPEG of the open window, and reports SUCCESS (dod)."
  - "A4 [R4] CommandSurfaceTest walks the DiscardedDraftPhotosKt facade and reaches DiscardedDraftPhotos with no finding (dod)."
  - "A5 DraftCleanupTest passes unchanged, and the two tests of PhotoCleanupTest from T2-CAP2-SVC-PHOTO-CLEANUP pass, in the same Gradle run (dod)."
  - "A6 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without discardedDraftPhotos() the compile fails. With removeEnded on a new DraftDiscard outside the gate, and no draft step in photoCleanup, A1, A2 and A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DiscardedDraftPhotosTest" --tests "nz.myinspection.core.application.PhotoCleanupTest" --tests "nz.myinspection.core.application.DraftCleanupTest" --tests "nz.myinspection.core.application.CommandSurfaceTest"
dod_exit: 0
dod_assert: DiscardedDraftPhotosTest and PhotoCleanupTest pass on real SQLite through ApplicationAssembly.assemble - a run removes the photos of a draft whose window ended and deletes their file, keeps those of the open window, and a retired assembly removes none. DraftCleanupTest and CommandSurfaceTest pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - removeEnded uses a new DraftDiscard, which knows no open window (A1); removeEnded skips gatedWrite (A2); photoCleanup runs the draft step after the orphan cleanup (A3)
doc_sync: None after merge.
---

# T2-CAP2-SVC-DRAFT-CLEANUP

## Deliverable
The photo cleanup soft-deletes the photos of discarded drafts whose window has ended, before its orphan cleanup (issue #703, fix 5, fourth part).
New: `DiscardedDraftPhotos` and `discardedDraftPhotos()` in `core/application/DiscardedDraftPhotos.kt`; `DiscardedDraftPhotosTest`; the draft step in `photoCleanup()`; one test in `PhotoCleanupTest`.

## Why
Issue #703, fact 5: `DraftDiscard.removeEndedDiscardPhotos` has no caller, so nothing releases the photos of a discarded draft.
The plan, draft discard state: after the window ends, the cleanup soft-deletes the photos of the draft, and `OrphanedAssetCleanup` removes each file that no active photo names.

## Design notes
- The open window lives in the one `DraftDiscard` of the assembly (T2-CAP2-SVC-DRAFT-START). A new `DraftDiscard` knows no window and would remove the photos of a draft that Undo can still restore.
- The worker runs `photoCleanup` of the process composition (T2-CAP2-SVC-CLEANUP-DB), so the draft step uses that `DraftDiscard`. This card changes no file in `:app`.
- The worker runs in the app process. If no screen has composed yet, the worker composes, and no window is open in that process.
- The draft step runs inside the run of `PhotoOrphanCleanupExecution`, so a SQLite failure takes the retry rules of the worker.
- The query `orphanedAssets` has no age rule, and it leaves out a path that an active photo still names. The orphan cleanup of the same run therefore deletes each released file that no active photo names.
- A shared file stays, as `PhotoOrphanCleanupRunnerTest` checks on master. A failed delete takes the retry rules of the worker.
- The facade lives in its own file: the facade of `DraftCleanup.kt` also holds `draftCounts(db, id)`, which names the database.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-CLEANUP-DB changes 96 lines: `DiscardedDraftPhotos.kt` 15, `DiscardedDraftPhotosTest.kt` 61, `PhotoCleanup.kt` 4 added and 2 deleted, `PhotoCleanupTest.kt` 10 and 2, `CommandSurfaceTest.kt` 2.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `DiscardedDraftPhotosTest`: `a run removes the photo of the ended window and keeps the photo of the open one` | Pass. Mutant M1 fails it. |
| A2 | `DiscardedDraftPhotosTest`: `a retired assembly removes no photo` | Pass. Mutants M2 and M3 fail it. |
| A3 | `PhotoCleanupTest`: `a run deletes the JPEG of a discarded draft whose window ended and keeps the JPEG of the open window` | Pass. Mutants M4 and M5 fail it. |
| A4 | `CommandSurfaceTest`: `the assembly and command surface names no database, driver, transacter, query, file or path` walks `DiscardedDraftPhotosKt` and reaches `DiscardedDraftPhotos` | Pass. |
| A5 | `DraftCleanupTest` (4 tests, file unchanged) and the two older tests of `PhotoCleanupTest`, in the same DoD run | Pass. The DoD ran 13 tests, 0 failed, 0 skipped, exit 0. |
| A6 | Two runs of the `dod_command` with the tests of c38dc122, below | Both exit 1. |

RED 1, the test commit c38dc122 without product code: exit 1 at `:core:compileTestKotlin`, `DiscardedDraftPhotosTest.kt:48:34 Unresolved reference 'discardedDraftPhotos'`.

RED 2, the same tests with a stub in the worktree: `removeEnded` ran `DraftDiscard(database, clock, clock).removeEndedDiscardPhotos()` outside the gate, and `photoCleanup` had no draft step. Exit 1, 13 tests, 5 failed, each on an assertion:
- A1: `expected [1] but found [2]`
- A2: `expected [0] but found [2]`
- A3: `jpegs()` still held the JPEG of the ended draft beside that of the open window
- `a run keeps the JPEG of an ended draft that an active photo of another draft names`: `expected [[false, true]] but found [[true, true]]`
- `a run keeps the photo and the JPEG of a finalized inspection`: the JPEG of the ended draft was still there

The last two tests are not in the acceptance list. The orchestrator asked for them, because a wrong removal loses user data. The protection that they check is in `Inspection.sq` and `Photo.sq`, which this card does not change.

Mutants, all in one Gradle run beside unchanged copies that passed:
- M1 `removeEnded` uses a new `DraftDiscard`: A1 fails with `expected [1] but found [2]`.
- M2 `removeEnded` skips `gatedWrite`: A2 fails with `expected [0] but found [1]`.
- M3 (guard) a closed gate returns 1 in place of 0: A2 fails with `expected [0] but found [1]`.
- M4 the draft step runs after the orphan cleanup: A3 fails, the JPEG of the ended draft is still there.
- M5 no draft step: A3 and the two added tests fail.

Changed lines without the card file: 119 (product code 17, tests 102). The budget is 120.

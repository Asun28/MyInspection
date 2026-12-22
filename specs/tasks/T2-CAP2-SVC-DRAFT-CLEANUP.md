---
id: T2-CAP2-SVC-DRAFT-CLEANUP
title: The photo cleanup soft-deletes the photos of discarded drafts whose Undo window has ended, through the one DraftDiscard of the assembly, before its orphan cleanup
status: todo
depends_on: [T2-CAP2-SVC-CLEANUP-DB, T2-CAP2-SVC-DRAFT-DISCARD]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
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

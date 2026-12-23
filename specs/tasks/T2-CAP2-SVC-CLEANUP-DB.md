---
id: T2-CAP2-SVC-CLEANUP-DB
title: The photo cleanup worker runs the photo cleanup of the process composition on its one database, and with a pending recovery it opens no database and retries
status: todo
depends_on: [T2-CAP2-SVC-CLEANUP-READY]
parallelizable_with: [T2-CAP2-SVC-DEFAULTS]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoOrphanCleanupWorker.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoOrphanCleanupWorkerTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - android/core/build.gradle.kts
  - specs/tasks/T2-CAP2-SVC-CLEANUP-DB.md
plan_ref: plans/capture-2.md
sweep: "git grep -nE 'AndroidSqliteDriver|PhotoOrphanCleanupRunner\\(' 5ec6c51d -- android/app/src/main (2026-12-23): AppComposition.kt:28 and PhotoOrphanCleanupWorker.kt:39 construct the driver, and PhotoOrphanCleanupWorker.kt:45 is the one caller of the runner in :app. AppComposition keeps its driver and holds the cleanup after T2-CAP2-SVC-CLEANUP-READY, so the worker is the one main file to change."
requirements:
  - R1. WHEN PhotoOrphanCleanupWorker runs, the worker shall run photoCleanup of AppComposition.forProcess with its runtime storage media root, and close no database at the end of the run.
  - R2. IF the composition is Maintenance, THEN a run shall open no database, run no cleanup step, and return the retry result.
  - R3. The source of the worker shall name neither AndroidSqliteDriver nor MyInspectionDatabase.
  - R4. The worker wiring test shall keep its guards of runtime storage, lifecycle and scheduling, and check the database name in AppComposition, which then opens the one database.
forbid:
  - A change to a frozen path, or a change of PhotoOrphanCleanupRunner, PhotoOrphanCleanupExecution or the classification of SQLite failures
non_goals:
  - "The draft step of the cleanup (T2-CAP2-SVC-DRAFT-CLEANUP)"
  - "The journal mode of the connection (issue #710)"
  - "A new composition after retire(); the card that retires the assembly before a restore also stops the worker (plan, open item W4)"
acceptance:
  - "A1 [R1][R2] PhotoOrphanCleanupWorkerTest - execute with a Ready composition runs the cleanup once and returns SUCCESS. With a pending recovery task it opens no database, runs no cleanup and returns RETRY with RecoveryPending (dod)."
  - "A2 [R1][R3][R4] PhotoOrphanCleanupWiringTest - the worker takes AppComposition.forProcess, and its call ready.photoCleanup.run passes storage.mediaRoot and deleter first and then the directory sync; its source names no driver and no database; CleanupResources closes nothing (dod)."
  - "A3 [R4] PhotoOrphanCleanupWiringTest - AppComposition opens the driver with PhotoRuntimeStorage.DATABASE_NAME, and the other guards of the test pass unchanged (dod)."
  - "A4 AppCompositionTest passes unchanged, with its checks of Ready.photoCleanup from T2-CAP2-SVC-CLEANUP-READY (dod)."
  - "A5 SafeLogTest passes unchanged in the same Gradle run (dod)."
  - "A6 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without execute the compile fails. On master the worker opens its own driver and takes no composition. With that worker and execute stubbed as a run with no Maintenance rule, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.PhotoOrphanCleanupWorkerTest" --tests "nz.myinspection.app.platform.composition.AppCompositionTest" --tests "nz.myinspection.app.platform.SafeLogTest" --continue
dod_exit: 0
dod_assert: PhotoOrphanCleanupWorkerTest passes - a Ready composition runs the cleanup once, and Maintenance opens no database, runs no cleanup and retries. PhotoOrphanCleanupWiringTest passes with the driver in AppComposition. AppCompositionTest and SafeLogTest pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the retryable test of execute drops RecoveryPending (A1); execute casts the composition (A1); the worker opens a driver of its own (A2); the worker composes again instead of taking forProcess (A2); the worker passes another directory as the media root (A2)
doc_sync: None after merge.
---

# T2-CAP2-SVC-CLEANUP-DB

## Deliverable
`PhotoOrphanCleanupWorker` runs the photo cleanup of the process composition on its one database (issue #703, fix 5, third part).
New: `execute` and `RecoveryPending` in the worker companion; `PhotoOrphanCleanupWorkerTest`.
Changed: `PhotoOrphanCleanupWiringTest` and the test inputs of `android/core/build.gradle.kts`.

## Why
Issue #703, fix 5: the draft step runs before the orphan cleanup of the worker, on the one `DraftDiscard` of the process, which the composition holds.
On master the worker opens its own `AndroidSqliteDriver`. With the composition in the same process, a run would hold two connections.
`specs/android-module-boundaries.md` keeps one database connection, and gives a worker only its use cases and results.
`CompositionResult.Maintenance` means a startup recovery task is not done, and the database stays closed. On master the worker opens the database regardless.

## Design notes
- The worker reads `Ready.photoCleanup`, which T2-CAP2-SVC-CLEANUP-READY adds. Screens get `AppServices`, which does not hold it.
- The wiring test reads the three trimmed lines from `ready.photoCleanup.run(`. So the media root and the deleter are checked as the arguments of that call, not only as text elsewhere in the worker.
- The worker gets the database only through `AppComposition.forProcess`. That composition holds one assembly, so the worker and the screens share one connection.
- `execute` takes the compose and cleanup functions, so a JVM test runs the Maintenance rule with no Android worker. `doWork` passes `forProcess` and the runtime storage adapters.
- `RecoveryPending` fails the open step, and the retryable test of `execute` accepts it. `PhotoOrphanCleanupExecution` then returns `RETRY` and opened nothing.
- `PhotoOrphanCleanupWiringTest` reads `AppComposition.kt` for the database name, so `android/core/build.gradle.kts` declares that file as a test input.
- T2-CAP2-PUBLISH-SYNC (issue #704) changes other lines of `PhotoOrphanCleanupWiringTest.kt` and `android/core/build.gradle.kts`. The two cards run one at a time, and the one that merges second takes master first.
- Master guards that change: the worker constructs the driver, builds the runner on `MyInspectionDatabase(resources.driver)`, and closes the driver. The new guards check the opposite of each.
- The debug probe `TemplateAssetProbeActivity` constructs a driver for its own database file. It is in the debug source set and out of scope.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-CLEANUP-READY changes 113 lines: `PhotoOrphanCleanupWorker.kt` 27 added and 23 deleted, `PhotoOrphanCleanupWorkerTest.kt` 40 added, `PhotoOrphanCleanupWiringTest.kt` 13 and 9, `build.gradle.kts` 1 added.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

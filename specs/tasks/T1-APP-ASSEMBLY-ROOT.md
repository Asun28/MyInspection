---
id: T1-APP-ASSEMBLY-ROOT
title: ApplicationAssembly owns the single database, clock and id source, runs startup recovery first, and closes writes when retired
status: merged
depends_on: []
parallelizable_with: [T1-APP-DRAFT-RECHECK, T1-APP-PACKAGED-ASSET-READ]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/ApplicationAssembly.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/ApplicationAssemblyTest.kt
  - specs/tasks/T1-APP-ASSEMBLY-ROOT.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. The assembly shall hold one database instance, one clock and one id generator, and shall keep the database internal to the core module.
  - R2. WHEN the app assembles, the assembly shall run every registered startup recovery task in list order before it opens the database.
  - R3. IF a startup recovery task does not report COMPLETED, THEN the assembly shall return a maintenance result that names the task and its status, shall not open the database, and shall run no later task.
  - R4. WHEN an assembly is retired, the assembly shall refuse every later gated write without running it, and a new assemble call shall obtain a new database instance from the factory.
forbid:
  - Any change under core/capture, core/finalize, core/template, core/phrase, core/db or to any .sq or .sqm file
  - A second database connection or a connection pool (TD10 keeps the single-connection premise)
  - A recovery algorithm, an android import in :core, a coroutine or DI dependency
non_goals:
  - The recovery tasks themselves (T5-BACKUP-IO and T5-LOCAL-DATA-ERASURE register theirs)
  - Save and finalize commands (T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE) and production wiring (T1-APP-COMPOSITION-ANDROID)
acceptance:
  - "A1 [R2] ApplicationAssemblyTest records the call order - every recovery task runs before the database factory, and the factory runs exactly once for a Ready result (dod)."
  - "A2 [R3] A PENDING task and a FAILED task each yield a Maintenance result with that task name and status; the database factory is never called and the task after it never runs (dod). Old A3, clause - recovery not complete blocks the business use cases."
  - "A3 [R4] After retire(), the internal gated write returns closed and does not run its block; a second assemble call returns a Ready result whose database is a new instance from the factory (dod). Old A3, clause - reassembly after recovery."
  - "A4 [R1] ApplicationAssembly declares its database, clock and id generator with the Kotlin internal modifier, and no public (non-internal) property or function of ApplicationAssembly, AssemblyResult or its nested result classes returns MyInspectionDatabase, SqlDriver, java.io.File or java.nio.file.Path (reviewer-verified against the diff). Kotlin compiles an internal getter to a JVM-public method with a $ name suffix; T1-APP-COMMAND-BOUNDARY tests the Kotlin-visible surface and skips those."
  - "A5 RED first - on base the DoD exits 1 because no test matches ApplicationAssemblyTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.ApplicationAssemblyTest"
dod_exit: 0
dod_assert: ApplicationAssemblyTest passes - recovery runs before the database opens, a task that is not COMPLETED yields Maintenance with no database, and a retired assembly refuses gated writes while a new assemble opens a new database. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - open the database before the recovery loop; return Ready when a task is PENDING; let the gated write run after retire(); reuse the first database instance on the second assemble
doc_sync: TASK-BOARD row
---

# T1-APP-ASSEMBLY-ROOT

## Deliverable
`nz.myinspection.core.application.ApplicationAssembly`: the one assembly root of the app. A companion
`assemble(recovery, openDatabase, clock, ids)` runs the registered `StartupRecoveryTask`s in order and returns
`AssemblyResult.Ready(assembly)` or `AssemblyResult.Maintenance(task, status)`. The assembly holds the database,
clock and `Uuid7Generator` as internal members. An internal gated write runs a block only while the assembly is
not retired. `retire()` closes it for good; the caller assembles again after a restore.

## Why
Second of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`).
`specs/android-module-boundaries.md` says the restore journal runs before business assembly and that connection and
use cases are rebuilt after success. The backup, restore and erase cards register their tasks here; until they do,
the list is empty.

## Design notes
- Single connection, single thread, as in TD10. The gate is a synchronized flag, not a lock around the database.
- The database factory is a parameter, so the core tests use the in-memory JdbcSqliteDriver of DbTestFixtures and
  the app passes an AndroidSqliteDriver (T1-APP-COMPOSITION-ANDROID).
- Later cards add the commands as extension functions in their own files, so this file is not edited again.
- New comments and messages are in English.

## Size estimate
Main sketch: 64 lines (RecoveryStatus, StartupRecoveryTask, AssemblyResult, the gate result type, the class and
assemble). Tests: 3 tests at about 14 lines plus about 20 lines of setup, about 62. Attempt evidence (RED and four mutants)
about 10. Total about 136; budget 150. The card text is registered on base before the run, so only its evidence
edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.ApplicationAssemblyTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New `ApplicationAssembly` in `:core` holds the one database, clock and id source. It runs startup recovery before the database opens.
### Why / Intent
`specs/android-module-boundaries.md` requires recovery before business assembly, and a rebuild after a restore. This is card 2 of 11 from `T1-APP-BOUNDARY-ASSEMBLY`.
### How / Behaviour
`assemble` runs each recovery task in order. A task that is not COMPLETED gives `Maintenance`, and the database factory does not run. `retire()` closes the internal write gate for good.
### System impact
No caller uses it yet. Later cards add commands as extension functions and the Android wiring.
### Security
The database, clock and id source are Kotlin `internal`. No public member returns the database, a driver or a path.
### Tests and review
`ApplicationAssemblyTest` has three tests on an in-memory SQLite driver. Five hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The file is new and nothing calls it yet.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-ASSEMBLY-ROOT.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `every recovery task runs in order before the database opens once` | pass |
| A2 | `a task that is not completed yields maintenance with no database and no later task` (PENDING and FAILED) | pass |
| A3 | `a retired assembly refuses gated writes and a new assemble opens a new database` | pass |
| A4 | Diff: `database`, `clock`, `ids` and `gatedWrite` are `internal`; public members return no database, driver, File or Path | reviewer |
| A5 | RED on base a3ac1905: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.ApplicationAssemblyTest]`; with the test at 9ec469de: compile fails, `Unresolved reference 'RecoveryStatus'` | pass |
| Guards | Each mutant fails the DoD: open the database before the loop (A1, A2); Ready on PENDING (A2); gated write runs after retire (A3); reuse the first database (A1, A3); run the task after a failed one (A2) | pass |

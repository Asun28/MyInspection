---
id: T1-APP-COMMAND-BOUNDARY
title: One test proves the save and finalize commands share one database, recheck inside their own transaction, and expose no database, SQL entry or path
status: todo
superseded_by: T1-APP-COMMAND-SHARED-TX
depends_on: [T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE]
parallelizable_with: []
allow_paths:
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandBoundaryTest.kt
  - specs/tasks/T1-APP-COMMAND-BOUNDARY.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. The room save command and the finalize command of one assembly shall operate on the same database instance.
  - R2. WHEN either command runs, the command shall run the reads of recheckDraft while the transaction that holds its writes is open.
  - R3. The Kotlin-visible public API that screens receive from the core application package shall not expose a database, a driver, a transacter, a query, a file or a path.
forbid:
  - Any change to production sources; a finding against them becomes a follow-up issue or an owner amendment
  - Removing or weakening an assertion of another test
non_goals:
  - Members that Kotlin declares internal; they compile to JVM-public methods whose names carry a $ module suffix, and screens in :app cannot call them
  - The app-side services object (T1-APP-COMPOSITION-ANDROID tests its own surface)
acceptance:
  - "A1 [R1] CommandBoundaryTest builds one assembly over the real SQLite fixture, saves a room through roomSaver() so that the inspection becomes complete, and finalizes it through finalizer(); finalize returns Ran(Finalized), which it can only do when it reads the rows the save wrote (dod). Old A1, clause - default capture and finalize share one database."
  - "A2 [R2] A delegating SqlDriver around the fixture driver records, for each query, whether currentTransaction() is non-null; for one save and one finalize, the property and tenancy reads of recheckDraft are recorded inside an open transaction, before the first write of that command (dod)."
  - "A3 [R2] A finalize of an inspection whose property is soft-deleted returns Rejected(PROPERTY_INACTIVE), and a save that names a room instance of another inspection returns Rejected(ROOM_NOT_IN_INSPECTION); both leave every row unchanged (dod)."
  - "A4 [R3] A reflection walk starts at ApplicationAssembly, AssemblyResult, RoomSaver, RoomSave, ItemAnswer, SaveOutcome, InspectionFinalizer and FinalizeCommandOutcome and follows their public nested classes (the concrete sealed subtypes such as AssemblyResult.Ready and FinalizeCommandOutcome.Ran). It skips synthetic members and members whose JVM name holds a $ (Kotlin internal). Apart from the database factory parameter of ApplicationAssembly.assemble, which the composition root passes by design, no remaining public constructor parameter, method parameter, return or field type, nor a generic argument of one, is or extends MyInspectionDatabase, SqlDriver, Transacter, Query, java.io.File or java.nio.file.Path (dod). Old A1, clause - the UI interface exposes no database, arbitrary SQL or root path."
  - "A5 [R3] Two planted test-only classes check the walk - one with a public property of type MyInspectionDatabase makes it fail, and one with an internal property of that type passes, so the walk detects the named types and skips Kotlin internal members (dod)."
  - "A6 RED first - on base the DoD exits 1 because no test matches CommandBoundaryTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CommandBoundaryTest"
dod_exit: 0
dod_assert: CommandBoundaryTest passes - a save then a finalize through one assembly finalize the saved rows, both commands read the recheck inside their open transaction and reject a broken ownership without writes, and the public command types expose none of the named types while the walk fails on a planted public one and skips a planted internal one. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants in a scratch copy, each must fail a named test - give finalizer() its own database from a second factory call (A1); in the save command, move recheckDraft before the transaction opens (A2); in the finalize command, do the same (A2); widen the $ skip so that it skips every method (A5)
doc_sync: TASK-BOARD row
---

# T1-APP-COMMAND-BOUNDARY

## Deliverable
`CommandBoundaryTest`, a test-only card. It closes old acceptance A1 once both commands exist, and it shows that
both commands call recheckDraft inside the transaction of their writes.

## Why
Sixth of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). A1 needs
both commands, and neither command card had room for it under 150 lines. A single-connection, single-thread test
cannot see whether the recheck runs inside or outside the transaction from the rows alone, so A2 reads the driver's
transaction state.

## Design notes
- The walk reads the Kotlin-visible surface. ApplicationAssembly holds its database as `internal val`; Kotlin
  compiles that getter to a JVM-public method with a `$core` name suffix, so the walk skips names that hold a `$`
  and A5 proves the skip. Use Java reflection (`getConstructors`, `getMethods`, public `getFields`, `getClasses`)
  and read `getGenericReturnType` and `getGenericParameterTypes`, so a `List<MyInspectionDatabase>` or a
  `() -> MyInspectionDatabase` is caught.
- `ApplicationAssembly.assemble` takes the database factory as a parameter by design (the composition root passes
  it). The walk reads return and field types for ApplicationAssembly and its companion, and parameter types for the
  other start types; the test says so.
- The delegating driver forwards every SqlDriver member to the fixture driver and records the SQL text with the
  transaction flag.
- New comments and messages are in English.

## Size estimate
Test only: setup about 20 lines, A1 about 15, delegating driver about 20, A2 about 15, A3 about 15, the walk helper
about 30, A4 and A5 about 15. Attempt evidence (RED and four mutants) about 10. Total about 140; budget 150. The card
text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CommandBoundaryTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

Split on 2026-12-09 into T1-APP-COMMAND-SHARED-TX and T1-APP-COMMAND-SURFACE after a Codex review of the merged code (budget headroom and four contract mismatches).

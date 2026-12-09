---
id: T1-APP-COMMAND-SURFACE
title: One reflection walk proves the public types of the assembly, the room save command and the finalize command expose no database, driver, transacter, query, file or path
status: merged
depends_on: [T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE]
parallelizable_with: [T1-APP-COMMAND-SHARED-TX]
allow_paths:
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - specs/tasks/T1-APP-COMMAND-SURFACE.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. The Kotlin-visible public API of the assembly, the room save command and the finalize command shall expose no database, driver, transacter, query, file or path, except the database-factory parameter of ApplicationAssembly.assemble.
forbid:
  - Any change to production sources; a finding against them becomes a follow-up issue or an owner amendment
  - Kotlin full reflection (kotlin-reflect) or any new dependency; the walk uses Java reflection only
  - An exemption wider than parameter openDatabase of ApplicationAssembly.Companion.assemble, such as every parameter of assemble or every member of the companion
  - Removing or weakening an assertion of another test
non_goals:
  - Members that Kotlin declares internal; they compile to JVM-public methods whose names carry a $ module suffix, and screens in :app cannot call them
  - The template catalog surface (TemplateCatalog, TemplateAssetSource, the templates extension) and the app-side services object; T1-APP-COMPOSITION-ANDROID A3 walks AppServices
  - The shared-database and transaction tests (T1-APP-COMMAND-SHARED-TX)
acceptance:
  - "A1 [R1] CommandSurfaceTest walks, with Java reflection, the roots ApplicationAssembly, AssemblyResult, RoomSaver, RoomSave, ItemAnswer, SaveOutcome, SaveRejection, InspectionFinalizer, FinalizeCommandOutcome and nz.myinspection.core.finalize.FinalizeOutcome, plus the JVM facade classes RoomSaveKt and InspectionFinalizeKt that hold the top-level extensions roomSaver() and finalizer(). It follows public nested classes and every class under nz.myinspection that a checked type names. It reads public constructors, methods and fields, skips synthetic members and members whose JVM name holds a $, and checks each parameter, return and field type with every generic argument, wildcard bound and array component. Apart from parameter openDatabase of ApplicationAssembly.Companion.assemble, no checked type is or extends MyInspectionDatabase, SqlDriver, Transacter, Query, java.io.File or java.nio.file.Path (dod). Old A1, clause - the UI interface exposes no database, arbitrary SQL or root path."
  - "A2 [R1] The set of walked classes holds ApplicationAssembly.Companion, SaveRejection.Draft, SaveRejection.InvalidAnswer, DraftRejection, FinalizeOutcome.RejectedIncomplete, CompletenessResult, RoomSaveKt and InspectionFinalizeKt, so a walk that stops early fails (dod)."
  - "A3 [R1] Two planted test-only classes check the walk. Both have a no-argument constructor. PlantedPublic declares val database of type MyInspectionDatabase? set to null, and its walk returns exactly one finding, the getDatabase getter. PlantedInternal declares the same property as internal, and its walk returns no finding (dod)."
  - "A4 RED first - on base the DoD exits 1 because no test matches CommandSurfaceTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CommandSurfaceTest"
dod_exit: 0
dod_assert: CommandSurfaceTest passes - the walk from the command roots, their facades and the project types they name finds no named type outside the exempt factory parameter, it reaches SaveRejection and the FinalizeOutcome graph, and it fails on a planted public database property and skips a planted internal one. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 115
hygiene: R4 mutants in a scratch copy, each must fail a named test - make ApplicationAssembly.database public (A1); add a public top-level fun ApplicationAssembly.saveDatabase() that returns MyInspectionDatabase to RoomSave.kt (A1, facade walk); add a public val source of type MyInspectionDatabase? to SaveRejection.Draft (A1, SaveRejection root); add a defaulted constructor parameter of type MyInspectionDatabase? to FinalizeOutcome.Finalized (A1, FinalizeOutcome graph); widen the $ skip so that it skips every method (A3). Restore each file and compare its SHA-256 with the committed one before the next mutant.
doc_sync: TASK-BOARD row
---

# T1-APP-COMMAND-SURFACE

## Deliverable
`CommandSurfaceTest`, a test-only card. It closes old acceptance A1, clause "the UI interface exposes no database,
arbitrary SQL or root path", for the assembly and both commands.

## Why
Split on 2026-12-09 from `T1-APP-COMMAND-BOUNDARY` (old A4 and A5) after a Codex review of the merged code. The old
estimate of 140 lines left 6.7% headroom under a budget of 150. Three of the four contract points that the review
found belong here: old A4 never reached `SaveRejection` or the `FinalizeOutcome` graph, old design notes exempted
every assembly parameter, and old A5 allowed an internal-property fixture with a public database constructor
parameter. The shared-database and transaction tests (old A1 to A3) are `T1-APP-COMMAND-SHARED-TX`.

## Design notes
- Use Java reflection only: `getConstructors`, `getMethods` and `getFields` (public members, inherited ones
  included) and `getClasses` (public nested classes). Read `getGenericParameterTypes`, `getGenericReturnType` and
  `getGenericType`, so a `List<MyInspectionDatabase>` or a `() -> MyInspectionDatabase` is caught.
- One helper reduces a `Type` to classes: a `Class` (or its array component), a `ParameterizedType` (raw type and
  arguments), a `WildcardType` (bounds) and a `GenericArrayType`. A `TypeVariable` adds nothing, so the recursive
  bound of `Enum<E>` does not loop.
- Facades: Kotlin compiles `fun ApplicationAssembly.roomSaver()` and `fun ApplicationAssembly.finalizer()` to static
  methods of `RoomSaveKt` and `InspectionFinalizeKt`, so `ApplicationAssembly.getMethods()` does not list them. Load
  each facade with `Class.forName("nz.myinspection.core.application.RoomSaveKt")` (and `InspectionFinalizeKt`) and
  call `getMethod("roomSaver", ApplicationAssembly::class.java)` (and `finalizer`), so a moved facade fails the test
  rather than leaving the walk empty.
- Exemption: look up `ApplicationAssembly.Companion::class.java.getMethod("assemble", List::class.java,
  Function0::class.java, ClockMs::class.java, Uuid7Generator::class.java)` and skip only parameter index 1 of that
  method. Its other parameters and its `AssemblyResult` return stay checked, and a changed signature fails the
  lookup.
- Transitive walk: a class named in a checked type whose name starts with `nz.myinspection.` is walked too. This
  reaches `SaveRejection` from `SaveOutcome.Rejected`, and `CompletenessResult`, `MissingItem` and the other
  `FinalizeOutcome` types from `FinalizeCommandOutcome.Ran`. A named type is reported and not walked. The explicit
  roots still list `SaveRejection` and `FinalizeOutcome`.
- The `$` skip: `ApplicationAssembly` holds database, clock and ids as `internal val`, and `gatedWrite` is internal.
  Kotlin compiles them to JVM-public methods with a `$core` suffix. Constructors carry no suffix: the internal
  constructor of `AssemblyResult.Ready` is JVM-public, takes only `ApplicationAssembly`, and passes.
- Planted classes are public nested classes of the test with a no-argument constructor and a property set to null.
  A database constructor parameter is a public JVM constructor parameter and fails the walk for the internal case
  too; a `lateinit` property exposes a public backing field. The private backing field of a property set to null is
  not in `getFields()`.
- Each finding reads `<class>.<member>: <type>`, so a failure names the member.
- New comments and messages are in English.

## Size estimate
Test file only; the card file does not count toward the budget (aidlc Budget count rule, card T0-BUDGET-COUNT-RULE). Imports about 17 lines, the named types, exemption
lookup, facades and roots about 14, the type helper about 8, the walk about 22, the planted classes 2, the two tests
about 13, blank lines and comments about 14. Total about 90. A scratch sketch of 90 lines passed on master 535f4e60
and failed on the facade, SaveRejection and FinalizeOutcome mutants. Budget 115; 90 is 78% of it.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CommandSurfaceTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New test `CommandSurfaceTest` in `:core`. It walks the public JVM surface of the assembly, the room save command and the finalize command.
### Why / Intent
Screens in `:app` must not reach the database, a driver, arbitrary SQL, a file or a path. This test closes old acceptance A1 of `T1-APP-COMMAND-BOUNDARY` for that clause.
### How / Behaviour
The test uses Java reflection only. It starts from twelve roots, follows public nested classes and each `nz.myinspection` class that a checked type names. It checks constructors, methods and fields with every generic argument. Only parameter `openDatabase` of `ApplicationAssembly.assemble` is exempt.
### System impact
No production source changes. The test adds about one second to `:core:test`.
### Security
The test guards the boundary between the UI and storage. A future public member that exposes a database, driver, transacter, query, file or path fails the build.
### Tests and review
Two tests: the surface walk with its reach check, and two planted classes that check the walk. Five card mutants and two guard mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The change is one new test file.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-COMMAND-SURFACE.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `the assembly and command surface names no database, driver, transacter, query, file or path`: findings list is empty | pass |
| A2 | Same test: the walked set holds `ApplicationAssembly.Companion`, `SaveRejection.Draft`, `SaveRejection.InvalidAnswer`, `DraftRejection`, `FinalizeOutcome.RejectedIncomplete`, `CompletenessResult`, `RoomSaveKt` and `InspectionFinalizeKt` | pass |
| A3 | `the walk reports a public database property and skips an internal one`: one finding `PlantedPublic.getDatabase`, none for `PlantedInternal` | pass |
| A4 | RED on base 1b5b502b: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.CommandSurfaceTest](--tests filter)` | pass |
| Hygiene | Scratch copy, `--continue`, each file restored and its SHA-256 matched before the next mutant. `ApplicationAssembly.database` public: A1 test fails on `ApplicationAssembly.getDatabase`. Top-level `ApplicationAssembly.saveDatabase()` in `RoomSave.kt`: A1 test fails on `RoomSaveKt.saveDatabase`. `val source` on `SaveRejection.Draft`: A1 test fails on `SaveRejection$Draft.getSource`. Defaulted `db` parameter on `FinalizeOutcome.Finalized`: A1 test fails on `<init>` and `getDb`. The `$` skip widened to every method: A3 test fails, `PlantedPublic.getDatabase` missing | pass |
| Guards | No transitive walk: A1 test fails, `walk stopped early: missing DraftRejection, CompletenessResult`. No exemption: A1 test fails on `ApplicationAssembly$Companion.assemble: Function0<? extends MyInspectionDatabase>`. Exemption widened to every parameter of `assemble`: equivalent on this code, because no other `assemble` parameter names a banned type | pass |

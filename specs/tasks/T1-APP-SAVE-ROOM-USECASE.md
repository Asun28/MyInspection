---
id: T1-APP-SAVE-ROOM-USECASE
title: The room save command writes all answers of one room in one transaction through the existing capture rules, or nothing
status: merged
depends_on: [T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK]
parallelizable_with: [T1-APP-FINALIZE-USECASE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RoomSave.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RoomSaveUseCaseTest.kt
  - specs/tasks/T1-APP-SAVE-ROOM-USECASE.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. WHEN the UI saves a room, the save command shall run recheckDraft and then InspectionRepository.setItemStatus for every answer inside one database transaction.
  - R2. IF recheckDraft returns a rejection or any answer fails the capture rules, THEN the save command shall return a typed rejection and no answer of that save shall stay written.
  - R3. WHILE the assembly is retired, the save command shall return Unavailable and write nothing.
forbid:
  - Any change under core/capture, core/finalize, core/db or to any .sq or .sqm file, and a copy of any capture rule into the command
  - A save API that takes a timestamp, a hash, a database, a driver or a path
  - A second transaction or connection for one save
non_goals:
  - Photo, audio and wear-or-damage writes (their own cards); suppression and repeatable room counts
  - Navigation and ViewModels (T2-CAPTURE-UI)
acceptance:
  - "A1 [R1] RoomSaveUseCaseTest on the real SQLite fixture (in-memory JdbcSqliteDriver, FinalizeTestFixtures) - a save of two answers in one room returns Saved, and both inspection_item rows hold the given status and note (dod). Old A2, clause - normal save."
  - "A2 [R2] A save on a finalized inspection returns Rejected(FINALIZED), and every inspection_item row of that inspection is unchanged (dod). Old A2, clause - write after completion is rejected."
  - "A3 [R2] A save whose second answer has a status outside its allowed_statuses returns Rejected(INVALID_ANSWER), and the first answer is not written (dod). Old A2, clause - transaction rollback."
  - "A4 [R3] After retire(), save returns Unavailable and the inspection_item row count is unchanged (dod)."
  - "A5 The diff changes no file under core/capture, core/finalize or their test directories, so the existing capture and finalize tests run unchanged in CI (reviewer-verified against the diff). Old A2, clause - the existing core behaviour tests stay."
  - "A6 RED first - on base the DoD exits 1 because no test matches RoomSaveUseCaseTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.RoomSaveUseCaseTest"
dod_exit: 0
dod_assert: RoomSaveUseCaseTest passes - a valid room save writes every answer, a finalized inspection or an invalid answer writes nothing, and a retired assembly returns Unavailable. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 165
hygiene: R4 mutants, each must fail a named test - run each answer in its own transaction (A3); catch the IllegalArgumentException per answer and continue (A3); return Saved when the rejection reason is FINALIZED (A2); ignore the gate result (A4). The skipped-recheck and recheck-outside-the-transaction mutants are killed in T1-APP-COMMAND-BOUNDARY A2 and A3.
doc_sync: TASK-BOARD row
---

# T1-APP-SAVE-ROOM-USECASE

## Deliverable
In `nz.myinspection.core.application`: `ItemAnswer`, a `RoomSave` command (inspection id, room instance id, a
non-empty list of answers with distinct stable ids), `SaveOutcome` (Saved, Rejected(reason), Unavailable), the
`RoomSaver` interface, an internal use case, and `fun ApplicationAssembly.roomSaver(): RoomSaver`.

## Why
Fourth of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). Capture is
room-grained (`T2-CAPTURE-CORE`), but `InspectionRepository.setItemStatus` saves one item per transaction. The UI
needs one call that saves a room or nothing.

## Design notes
- Nest the existing per-item transaction inside the command transaction; SQLDelight joins a nested transaction to
  the outer one. Catch rejections outside the outer transaction, so an exception rolls the whole save back.
- The rejection reason reuses `DraftRejection` from T1-APP-DRAFT-RECHECK plus INVALID_ANSWER.
- The command is blocking, as the core is; T2-CAPTURE-UI calls it off the main thread. The spec sketch in
  `specs/android-module-boundaries.md` is a draft, and existing types win.
- New comments and messages are in English.

## Size estimate
Main sketch with the recheck inlined: 75 lines; with recheckDraft called instead, about 60. Tests: 4 tests at about
13 lines plus about 20 lines of setup over FinalizeTestFixtures, about 72. Attempt evidence (RED and four mutants)
about 10. Total about 142; budget 150. The card text is registered on base before the run, so only its evidence
edits count. The recheck wiring test sits in T1-APP-COMMAND-BOUNDARY to keep this card under 150.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.RoomSaveUseCaseTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New room save command in `:core`: `ItemAnswer`, `RoomSave`, `SaveOutcome`, `SaveRejection`, `RoomSaver` and `ApplicationAssembly.roomSaver()`.
### Why / Intent
The UI must save all answers of one room, or none. `setItemStatus` saves one item for each transaction. This is card 4 of 11 from `T1-APP-BOUNDARY-ASSEMBLY`.
### How / Behaviour
The command runs through the assembly gate. One transaction runs `recheckDraft` and then `setItemStatus` for each answer. A capture rule failure rolls back the whole save and returns `Rejected(InvalidAnswer)`. A failure after the commit propagates. `RoomSave` keeps its own unmodifiable copy of the answers.
### System impact
No caller uses the command yet. T1-APP-COMMAND-BOUNDARY and T2-CAPTURE-UI use it later. No file under `core/capture`, `core/finalize` or `core/db` changes.
### Security
The command writes only through `InspectionRepository.setItemStatus`. It adds no SQL, no schema change and no new connection.
### Tests and review
`RoomSaveUseCaseTest` has six tests on an in-memory SQLite database with the full schema. Ten hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The file is new and nothing calls it yet.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-SAVE-ROOM-USECASE.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a save of two answers writes both and returns Saved` | pass |
| A2 | `a save on a finalized inspection is rejected and changes no row` | pass |
| A3 | `an invalid second answer is rejected and the first answer is not written`: a status outside `allowed_statuses`, and an unknown stable id | pass |
| A4 | `a retired assembly returns Unavailable and writes nothing` | pass |
| A5 | `git diff --name-only 1beb9b9a` lists only `RoomSave.kt`, `RoomSaveUseCaseTest.kt` and this card | pass |
| A6 | RED on base 1beb9b9a: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.RoomSaveUseCaseTest](--tests filter)`. With the test and a stub that returns Saved at 2b1d38e4: DoD exit 1, `4 tests completed, 4 failed`, each an assertion failure such as `expected [Unavailable] but found [Saved]` | pass |
| Guards | Unmutated rewrite passes. Each mutant fails the DoD on the named test: each answer in its own transaction (A3 test); catch the IllegalArgumentException per answer and continue (A3 test); return Saved on FINALIZED (A2 test); ignore the gate result (A4 test); drop the IllegalStateException catch (A3 test); drop the non-empty check and drop the distinct stable id check (`a room save needs at least one answer and one answer per stable id`) | pass |
| R3 repair 1 | F1 (failure after commit reported as rejection): `a failure after the commit propagates and is not reported as a rejection`, a throwing inspection_item query listener; mutant "catch RuntimeException outside the transaction" fails it. F2 (mutable answers): `a room save needs at least one answer, one answer per stable id, and keeps its own copy`; mutant "no copy" fails it. Failure paths of the repair hunks: IllegalArgumentException in setItemStatus (A3 status case), IllegalStateException in setItemStatus (A3 unknown stable id case; mutant "drop the IllegalStateException wrap" fails it), exception after commit (F1 test) | pass |
| R3 repair 2 | F2 re-raise (the `answers` getter of two or more answers was a mutable `ArrayList`): `RoomSave` now wraps its copy in `Collections.unmodifiableList`. RED at 42d6b152 with the extended test: DoD exit 1, `6 tests completed, 1 failed`, `Expected an exception of class java.lang.UnsupportedOperationException`. Guard sweep: drop the wrap (the RED state) fails `a room save needs at least one answer, one answer per stable id, and keeps its own copy`. Input forms: a caller list cleared after construction (same test), a cast and clear of the exposed list of two answers (same test) | pass |

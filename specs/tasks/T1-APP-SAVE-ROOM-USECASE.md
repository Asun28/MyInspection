---
id: T1-APP-SAVE-ROOM-USECASE
title: The room save command writes all answers of one room in one transaction through the existing capture rules, or nothing
status: todo
depends_on: [T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK]
parallelizable_with: [T1-APP-FINALIZE-USECASE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RoomSave.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RoomSaveUseCaseTest.kt
  - specs/tasks/T1-APP-SAVE-ROOM-USECASE.md
plan_ref: specs/android-module-boundaries.md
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
budget: 150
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

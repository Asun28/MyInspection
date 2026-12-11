---
id: T1-APP-COMMAND-SHARED-TX
title: One test proves the save and finalize commands of one assembly share one database and read recheckDraft inside the transaction of their writes
status: merged
depends_on: [T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE]
parallelizable_with: [T1-APP-COMMAND-SURFACE]
allow_paths:
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSharedTxTest.kt
  - specs/tasks/T1-APP-COMMAND-SHARED-TX.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. The room save command and the finalize command of one assembly shall operate on the same database instance.
  - R2. WHEN either command runs, the command shall run the reads of recheckDraft in the transaction that holds its writes, before its first write.
  - R3. IF recheckDraft rejects the draft, THEN either command shall return its typed rejection and shall change no row.
forbid:
  - Any change to production sources; a finding against them becomes a follow-up issue or an owner amendment
  - A change to another test file or to a shared fixture (DbTestFixtures, FinalizeTestFixtures); removing or weakening an assertion of another test
  - A database factory in the test that returns the same instance on a second call, because it hides the A1 mutant
non_goals:
  - The public-surface reflection walk (T1-APP-COMMAND-SURFACE)
  - Recheck outcomes that other cards already test - FINALIZED, NOT_FOUND, retire and invalid answers per command (T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE) and the TENANCY_MISMATCH branch (T1-APP-DRAFT-RECHECK)
acceptance:
  - "A1 [R1] CommandSharedTxTest assembles once with a database factory that opens a new in-memory JdbcSqliteDriver with the full schema on every call. On the tenancy-bearing draft of Design notes, a save of wall.paint through roomSaver() returns Saved, then finalizer() returns Ran(Finalized), which it can only do when it reads the row the save wrote; the factory ran once (dod). Old A1, clause - default capture and finalize share one database."
  - "A2 [R2] A RecordingDriver records for each statement its SQL, whether it is a write (execute) or a read (executeQuery), and the number of the outermost transaction open at that time. For one save and then one finalize, the test asserts for each command that the selectActiveById read of property and the selectActiveById read of tenancy each occur at least once, that every such read ran in the outermost transaction of the first write of that command, and that the first such read ran before that write (dod)."
  - "A3 [R3] A save that names a room instance of another inspection returns SaveOutcome.Rejected(SaveRejection.Draft(DraftRejection.ROOM_NOT_IN_INSPECTION)). After a valid save, a finalize of the draft whose property is soft-deleted returns FinalizeCommandOutcome.Rejected(DraftRejection.PROPERTY_INACTIVE). SELECT total_changes() on the fixture connection reads the same before and after each rejected command (dod)."
  - "A4 RED first - on base the DoD exits 1 because no test matches CommandSharedTxTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CommandSharedTxTest"
dod_exit: 0
dod_assert: CommandSharedTxTest passes - a save then a finalize through one assembly finalize the saved row, both commands read the property and tenancy recheck in the transaction of their first write and before that write, and a foreign room or an inactive property is rejected with no changed row. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 145
hygiene: R4 mutants in a scratch copy, each must fail a named test - in ApplicationAssembly.assemble call openDatabase() a second time, keep that database in a new internal property finalizeDatabase, and let FinalizeCommandUseCase.finalize read it in place of database (A1); in RoomSaveUseCase.save run recheckDraft before assembly.gatedWrite, outside the transaction (A2); in FinalizeCommandUseCase.finalize run recheckDraft in its own db.transaction before the command transaction (A2); delete the recheckDraft call of RoomSaveUseCase.saveInTransaction (A3); in FinalizeCommandUseCase.finalize move recheckDraft after rule.finalize inside the transaction (A3). Restore each file and compare its SHA-256 with the committed one before the next mutant.
doc_sync: TASK-BOARD row
---

# T1-APP-COMMAND-SHARED-TX

## Deliverable
`CommandSharedTxTest`, a test-only card. It closes old acceptance A1, clause "share one database", now that both
commands exist. It shows that both commands read recheckDraft inside the transaction of their writes, and that a
recheck rejection changes no row.

## Why
Split on 2026-12-09 from `T1-APP-COMMAND-BOUNDARY` (old A1 to A3) after a Codex review of the merged code. The old
estimate of 140 lines left 6.7% headroom under a budget of 150. The review also found four contract points that did
not match the merged code; the two that belong here are the save rejection type of old A3 and the tenancy-bearing
fixture of old A2. The surface walk (old A4 and A5) is `T1-APP-COMMAND-SURFACE`.

A single-connection, single-thread test cannot see from the rows alone whether the recheck runs inside or outside
the transaction, so A2 reads the transaction state through the driver.

## Design notes
- Fixture, in `setUp` after assemble, through `assembly.database`: `DbTestFixtures.insertProperty(db, uuid)`,
  `DbTestFixtures.insertTemplateVersion(db, uuid)`, `FinalizeTestFixtures.insertCheckItemDef(db, uuid, template,
  "wall.paint")` (BEDROOM, ROUTINE statuses, no photo rule; before any inspection, as its guard requires),
  `FinalizeTestFixtures.insertTenancy(db, uuid, property, startMs = NOW)`,
  `DbTestFixtures.insertDraftInspection(db, uuid, property, template, tenancy)` and
  `DbTestFixtures.insertRoomInstance(db, uuid, inspection)`. This is
  `FinalizeTestFixtures.buildMinimalCompleteInspection` with a tenancy and without the answered item, so the draft
  becomes complete only through the save. Do not also call `buildMinimalCompleteInspection` in the same database:
  its second ROUTINE version 1 fails the UNIQUE(type, version) constraint of template_version.
- The tenancy is active and on the same property, so recheckDraft reads it and passes on to the room check.
- The factory opens a new in-memory `JdbcSqliteDriver`, runs `MyInspectionDatabase.Schema.create`, and wraps the
  driver in the RecordingDriver on every call. A factory that returns one shared instance, as
  `RoomSaveUseCaseTest` does with `{ db }`, would let the A1 mutant pass.
- RecordingDriver is `SqlDriver by delegate`, as `ItemInsertFault` in `core/template/TemplateStoreTest.kt`. It
  overrides `executeQuery`, `execute` and `newTransaction`. `newTransaction` increments the outermost-transaction
  number only when `delegate.currentTransaction()` is null, so the nested transactions of setItemStatus and of the
  finalize rule keep the number of the command transaction. A recheck in a separate transaction gets a new number;
  a plain non-null check of `currentTransaction()` cannot see that.
- Identify the recheck reads by SQL text: `FROM property` or `FROM tenancy`, then `WHERE id = ? AND deleted_at IS
  NULL` (selectActiveById). No other read of either command matches: `InspectionSnapshotAssembler` uses selectById,
  and setItemStatus reads property_item_override. The non-zero count assertion stops a skipped recheck from passing
  with no reads.
- Rows unchanged: read `SELECT total_changes()` through the first `JdbcSqliteDriver`, as `DraftRecheckTest.snapshot`
  does. It counts every changed row of the connection, a later rolled-back change included, so it passes only when
  the recheck rejects before the first write.
- Soft-delete the property with raw SQL on the fixture driver, as `DraftRecheckTest.softDelete` does; Property.sq has
  no soft-delete query. Run the foreign-room save first, while the property is still active.
- Close every driver in `@AfterTest` and clear the records; TestNG keeps one instance for all methods (see
  `ApplicationAssemblyTest`).
- New comments and messages are in English.

## Size estimate
Test file only; the card file does not count toward the budget (aidlc Budget count rule, card T0-BUDGET-COUNT-RULE). Imports about 21 lines, RecordingDriver about 11,
fields, factory, setUp and tearDown about 27, the save, finalize, unchanged and A2 assertion helpers about 18, the
three tests about 25, blank lines and comments about 10. Total about 112. A scratch sketch of 113 lines passed on
master 535f4e60 and failed on the A1 mutant and on the separate-transaction mutant of A2. Budget 145; the measured 113 is 78% of
it.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CommandSharedTxTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New test `CommandSharedTxTest` in `:core`. It adds no production code.
### Why / Intent
It closes old acceptance A1 of `T1-APP-COMMAND-BOUNDARY`, clause "share one database". It also proves that both commands run the draft recheck inside their write transaction.
### How / Behaviour
The database factory opens a new in-memory SQLite database on every call. A save and then a finalize of one assembly finalize the saved row. A recording driver numbers each outermost transaction. Both commands read the property and tenancy recheck in the transaction of their first write, before that write. A foreign room and an inactive property are rejected, and `total_changes()` stays the same.
### System impact
None. Only a test file and this card change.
### Security
Not applicable. The test adds no production SQL, no schema change and no connection.
### Tests and review
Three tests pass. Five hand mutants of the production code each fail a named test. R3 review is by Codex.
### Risk
Low. The change is test-only.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-COMMAND-SHARED-TX.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a save and then a finalize of one assembly operate on one database`: Saved, then `Ran(Finalized)`, factory ran once | pass |
| A2 | `each command reads the recheck in the transaction of its first write and before that write` | pass |
| A3 | `a recheck rejection of either command returns its typed rejection and changes no row` | pass |
| A4 | RED on base 1b5b502b: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.CommandSharedTxTest](--tests filter)` | pass |
| Size | Test file 129 added lines, 0 deleted; budget 145 | pass |
| Hygiene | Scratch copy; each file restored and its SHA-256 matched the committed one before the next mutant. Second database for finalize: exit 1, A1 test (`Ran(RejectedNotFound)`), A2 and A3 tests also fail. Save recheck before `gatedWrite`: exit 1, A2 test (`save recheck outside its write transaction`). Finalize recheck in its own transaction: exit 1, A2 test (`finalize recheck outside its write transaction`). Save recheck call deleted: exit 1, A3 test (`Rejected(InvalidAnswer)`) and A2 test. Finalize recheck after `rule.finalize`: exit 1, A3 test (`Ran(RejectedAlreadyFinalized)`), A1 and A2 tests also fail | pass |
| Guards | Factory count: a second `openDatabase()` result discarded fails only the A1 test (`expected [1] but found [2]`). Both recheck tables present: the tenancy read skipped fails the A2 test (`found [[property]]`). Same outermost transaction: the two transaction mutants above fail the A2 test. First read before first write: the save recheck moved after the writes fails the A2 test (`save wrote before its first recheck read`) and the A3 test. Unchanged `total_changes()`: no mutant isolates it, because each mutant that changes a row also changes the outcome | pass |
| R3 repair 1 | F1 (an all-zero transaction trace passed A2): the A2 helper now asserts that the first write of each command has an outermost transaction number above 0. Scratch proof with a RecordingDriver that never numbers a transaction: the test of 621d4b0c exits 0, the repaired test exits 1 on the A2 test (`save first write outside a transaction`). Guard sweep: drop the new check (the 621d4b0c state) and the all-zero trace passes; with it, the trace fails | pass |

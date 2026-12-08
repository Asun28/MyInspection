---
id: T1-APP-FINALIZE-USECASE
title: The finalize command takes only an inspection id and runs the existing finalize rule after the draft recheck in one transaction
status: todo
depends_on: [T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK]
parallelizable_with: [T1-APP-SAVE-ROOM-USECASE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/InspectionFinalize.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/FinalizeCommandUseCaseTest.kt
  - specs/tasks/T1-APP-FINALIZE-USECASE.md
plan_ref: specs/android-module-boundaries.md
requirements:
  - R1. WHEN the UI finalizes an inspection, the finalize command shall take only the inspection id and shall run FinalizeInspectionUseCase with DbCompletenessChecker on the assembly database and clock.
  - R2. WHEN the finalize transaction starts, the finalize command shall run recheckDraft in the same transaction as the finalize rule.
  - R3. IF recheckDraft returns a rejection or the finalize rule rejects, THEN the finalize command shall return that rejection, and every write made earlier in that transaction shall be rolled back.
  - R4. WHILE the assembly is retired, the finalize command shall return Unavailable and write nothing.
forbid:
  - Any change under core/capture, core/finalize, core/db or to any .sq or .sqm file
  - A public finalize API that takes a time, a hash, a completeness port, a database or a path
  - A second transaction or connection for one finalize
non_goals:
  - Supplements (SupplementChainService) and report export
  - The shared-database, transaction-scope and public-surface tests of both commands (T1-APP-COMMAND-BOUNDARY)
acceptance:
  - "A1 [R1] FinalizeCommandUseCaseTest on the real SQLite fixture (FinalizeTestFixtures.buildMinimalCompleteInspection) - finalize returns Ran(Finalized) whose finalizedAt equals the fixed clock of the assembly and whose dataHash equals the stored data_hash (dod). Old A2, clause - normal completion."
  - "A2 [R3] Through the internal completeness seam, a port writes one row change inside the transaction (for example the note of an inspection_item) and then reports incomplete; finalize returns Ran(RejectedIncomplete), the written change is gone, and finalized_at, data_hash and updated_at are unchanged (dod). Old A2, clause - rollback for finalize."
  - "A3 [R3] An inspection that is already finalized returns Ran(RejectedAlreadyFinalized), and an unknown id returns Ran(RejectedNotFound); data_hash of the finalized row is unchanged (dod)."
  - "A4 [R4] After retire(), finalize returns Unavailable and the inspection stays a draft (dod)."
  - "A5 RED first - on base the DoD exits 1 because no test matches FinalizeCommandUseCaseTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.FinalizeCommandUseCaseTest"
dod_exit: 0
dod_assert: FinalizeCommandUseCaseTest passes - a complete draft finalizes with the assembly clock and the stored hash, a write made before an incomplete verdict is rolled back, finalized and unknown ids keep their existing outcomes, and a retired assembly returns Unavailable. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - use SystemClockMs in place of the assembly clock (A1); return Ran(RejectedIncomplete) without letting the rule's rollback reach the outer transaction, for example by catching it inside (A2); map FINALIZED from recheckDraft to Rejected in place of RejectedAlreadyFinalized (A3); ignore the gate result (A4). The recheck-outside-the-transaction mutant is killed in T1-APP-COMMAND-BOUNDARY A2.
doc_sync: TASK-BOARD row
---

# T1-APP-FINALIZE-USECASE

## Deliverable
In `nz.myinspection.core.application`: `FinalizeCommandOutcome` (Ran(FinalizeOutcome), Rejected(DraftRejection),
Unavailable), the `InspectionFinalizer` interface, an internal use case with an internal completeness seam that
defaults to `DbCompletenessChecker`, and `fun ApplicationAssembly.finalizer(): InspectionFinalizer`.

## Why
Fifth of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). Old R2 bars
the UI from supplying the final hash or time; the existing `FinalizeInspectionUseCase` already computes both.

## Design notes
- The existing rule calls `rollback(FinalizeOutcome...)` inside its own `transactionWithResult`. In SQLDelight 2.3.2
  a rollback value in a nested transaction is returned by the outermost transaction. So the command transaction must
  have the result type `FinalizeOutcome`; wrap `Ran(...)` outside the transaction, never inside it.
- A recheck rejection leaves the transaction by a private exception, caught outside the transaction. NOT_FOUND and
  FINALIZED map to the existing `FinalizeOutcome.RejectedNotFound` and `RejectedAlreadyFinalized`, so one inspection
  state has one outcome; the other rejections map to `Rejected(reason)`.
- The completeness seam is internal and exists for A2, as `FinalizeInspectionUseCaseTest` already uses a writing
  seam for the same proof one level down.
- New comments and messages are in English.

## Size estimate
Main sketch: 43 lines; with the outside wrapping, the exception and the seam about 55. Tests: 4 tests at about 14
lines plus about 20 lines of setup, about 76. Attempt evidence (RED and four mutants) about 10. Total about 141;
budget 150. The card text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.FinalizeCommandUseCaseTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

---
id: T1-APP-FINALIZE-USECASE
title: The finalize command takes only an inspection id and runs the existing finalize rule after the draft recheck in one transaction
status: merged
depends_on: [T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK]
parallelizable_with: [T1-APP-SAVE-ROOM-USECASE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/InspectionFinalize.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/FinalizeCommandUseCaseTest.kt
  - specs/tasks/T1-APP-FINALIZE-USECASE.md
plan_ref: plans/app-boundary-assembly.md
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

## PR summary
### What
New finalize command in `:core`: `FinalizeCommandOutcome`, the `InspectionFinalizer` interface and `ApplicationAssembly.finalizer()`. The command takes only an inspection id.
### Why / Intent
The UI must not supply the final hash or time. This is card 5 of 11 from `T1-APP-BOUNDARY-ASSEMBLY` (old A2, normal completion and finalize rollback).
### How / Behaviour
The command runs `recheckDraft` and then `FinalizeInspectionUseCase` with `DbCompletenessChecker` in one transaction on the assembly database and clock. A recheck rejection leaves the transaction by a private exception. NOT_FOUND and FINALIZED map to the existing finalize outcomes. A retired assembly returns `Unavailable`.
### System impact
No caller uses the command yet. T1-APP-COMMAND-BOUNDARY and T1-APP-COMPOSITION-ANDROID use it later. No file under `core/finalize`, `core/capture` or `core/db` changes.
### Security
The command adds no SQL and no schema change. It writes only through the existing finalize rule.
### Tests and review
`FinalizeCommandUseCaseTest` has four tests on an in-memory SQLite database with the full schema. Three hand mutants fail a named test; the fourth is equivalent, with the reason in Attempt evidence. R3 review is by Codex.
### Risk
Low. The files are new and nothing calls them yet.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-FINALIZE-USECASE.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a complete draft finalizes with the assembly clock and the stored hash` | pass |
| A2 | `a write made before an incomplete verdict is rolled back with the whole transaction`: the port asserts its note update hit one row, then reports incomplete | pass |
| A3 | `finalized and unknown ids keep their existing finalize outcomes` | pass |
| A4 | `a retired assembly returns unavailable and the inspection stays a draft` | pass |
| A5 | RED on base e2ec125f: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.FinalizeCommandUseCaseTest](--tests filter)`. Test commit 33833844 alone: DoD exit 1, compile errors such as `Unresolved reference 'FinalizeCommandOutcome'`. With a stub `finalize` that returns `Unavailable`: DoD exit 1, `4 tests completed, 3 failed`, each `Expected value to be of type FinalizeCommandOutcome$Ran` | pass |
| Guards | SystemClockMs in place of the assembly clock fails A1 (`expected [1700000000500] but found [1796771014444]`). FINALIZED mapped to `Rejected(FINALIZED)` fails A3. `Closed` mapped to `Ran(rule.finalize(id))` fails A4. Equivalent: catching the rule's `RollbackException` inside the command transaction and returning its value. SQLDelight 2.3.2 sets `childrenSuccessful = false` on the outer transaction when a nested one rolls back, so the outer transaction still rolls back; the DoD passes 4 of 4 and no input can tell the two apart | pass |

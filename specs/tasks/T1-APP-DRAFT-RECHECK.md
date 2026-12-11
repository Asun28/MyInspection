---
id: T1-APP-DRAFT-RECHECK
title: One transaction-scoped recheck of inspection, property, tenancy and room ownership for the save and finalize commands
status: merged
depends_on: []
parallelizable_with: [T1-APP-ASSEMBLY-ROOT, T1-APP-PACKAGED-ASSET-READ]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftRecheck.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftRecheckTest.kt
  - specs/tasks/T1-APP-DRAFT-RECHECK.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. WHEN a command calls the recheck inside its transaction, the recheck shall read the inspection, its property, its tenancy and an optional room instance on the database of that transaction and shall write nothing.
  - R2. IF the inspection is absent, is finalized, belongs to a soft-deleted property, names a tenancy that is soft-deleted or belongs to another property, or the given room instance belongs to another inspection, THEN the recheck shall return the matching typed rejection.
  - R3. WHEN every check holds, the recheck shall return no rejection.
forbid:
  - Any change under core/capture, core/finalize, core/db or to any .sq or .sqm file, and any new SQL query
  - A write of any kind inside the recheck
non_goals:
  - The save and finalize commands that call it (T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE)
  - Completeness, which FinalizeInspectionUseCase already checks inside its own transaction
acceptance:
  - "A1 [R2] DraftRecheckTest on the real SQLite fixture (in-memory JdbcSqliteDriver with the full schema, DbTestFixtures) - a room instance of an inspection on another property, a soft-deleted property, and a tenancy of another property each return their own rejection (dod). Old A2, clause - cross-property reference."
  - "A2 [R2] An absent inspection id returns NOT_FOUND, a finalized inspection returns FINALIZED, and a soft-deleted tenancy returns TENANCY_MISMATCH (dod)."
  - "A3 [R1][R3] A draft inspection with an active property, its own active tenancy and its own room instance returns no rejection, and the row counts of every table it reads are unchanged after each call in A1 to A3 (dod)."
  - "A4 RED first - on base the DoD exits 1 because no test matches DraftRecheckTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftRecheckTest"
dod_exit: 0
dod_assert: DraftRecheckTest passes - each broken ownership or state yields its own rejection, a valid draft yields none, and no call writes. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 130
hygiene: R4 mutants, each must fail a named test - skip the property check; read the tenancy with selectAnyById in place of selectActiveById; drop the room-instance inspection check; treat a finalized inspection as a draft
doc_sync: TASK-BOARD row
---

# T1-APP-DRAFT-RECHECK

## Deliverable
`internal fun recheckDraft(db: MyInspectionDatabase, inspectionId: String, roomInstanceId: String?): DraftRejection?`
in `nz.myinspection.core.application`, with a public `DraftRejection` enum (NOT_FOUND, FINALIZED,
PROPERTY_INACTIVE, TENANCY_MISMATCH, ROOM_NOT_IN_INSPECTION). The caller runs it inside its own transaction.

## Why
Third of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). Old R2 asks
both commands to recheck property, tenancy and draft state at the transaction boundary. `InspectionRepository`
checks the template and room key per item but not the property or the tenancy; `FinalizeInspectionUseCase` checks
draft state and completeness only. One shared recheck keeps the two commands from drifting apart.

## Design notes
- Use the existing generated queries only: `inspectionQueries.selectById`, `propertyQueries.selectActiveById`,
  `tenancyQueries.selectActiveById`, `roomInstanceQueries.selectById`.
- The function takes the database, not the assembly, so it has no dependency on T1-APP-ASSEMBLY-ROOT.
- New comments and messages are in English.

## Size estimate
Main: enum about 8 lines, function about 20, KDoc about 5, so about 33. Tests: 4 tests at about 14 lines plus about
20 lines of setup over DbTestFixtures, about 76. Attempt evidence (RED and four mutants) about 10. Total about 119;
budget 130. The card text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftRecheckTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New `recheckDraft` in `:core` and the public `DraftRejection` enum. The function rechecks the ownership chain of a draft inspection.
### Why / Intent
The save and finalize commands must recheck property, tenancy and draft state at the transaction boundary. This is card 3 of 11 from `T1-APP-BOUNDARY-ASSEMBLY`.
### How / Behaviour
The function reads the inspection, its active property, its active tenancy and an optional room instance. It returns the first broken check as a `DraftRejection`, or null when all checks hold.
### System impact
No caller uses it yet. T1-APP-SAVE-ROOM-USECASE and T1-APP-FINALIZE-USECASE call it inside their transactions.
### Security
The function only reads through existing generated queries. It adds no SQL, no schema change and no write.
### Tests and review
`DraftRecheckTest` has seven tests on an in-memory SQLite database with the full schema. Each call runs in a transaction and must leave row counts and `total_changes()` unchanged. Seven hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The file is new and nothing calls it yet.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-DRAFT-RECHECK.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a room of an inspection on another property is not in the inspection`, `a soft-deleted property is inactive`, `a tenancy of another property is a mismatch` | pass |
| A2 | `an absent inspection is not found`, `a finalized inspection is rejected as finalized`, `a soft-deleted tenancy is a mismatch` | pass |
| A3 | `a draft with an active property, its own tenancy and its own room passes`; every call in A1 to A3 runs in a transaction and asserts unchanged row counts of inspection, property, tenancy and room_instance and unchanged `total_changes()` | pass |
| A4 | RED on base a596c91a: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.DraftRecheckTest](--tests filter)`. With the test and a stub that returns null at cfa4d036: DoD exit 1, `7 tests completed, 6 failed`, each an assertion failure such as `expected [NOT_FOUND] but found [null]` | pass |
| Guards | Unmutated rewrite passes. Each mutant fails the DoD on the named test: skip the property check (`a soft-deleted property is inactive`); tenancy through `selectAnyById` (`a soft-deleted tenancy is a mismatch`); drop the room-instance inspection check (`a room of an inspection on another property ...`); treat a finalized inspection as a draft (`a finalized inspection ...`); accept a tenancy of another property (`a tenancy of another property ...`); absent inspection returns null (`an absent inspection ...`); a write inside the recheck (`a draft with ... passes`). The two null checks on `tenancy_id` and `roomInstanceId` are equivalent: without them the call does not compile | pass |

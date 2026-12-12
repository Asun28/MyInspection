---
id: T3-IMPORT-COMMIT-COMMITTER
title: The import committer stages every photo before one draft transaction, cleans every failed attempt, refuses a duplicate source and lets an abandoned attempt restart
status: todo
depends_on: [T3-IMPORT-COMMIT-RECOVERY]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitter.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitRecovery.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitterTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-COMMITTER.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN ImportCommitter.commit runs with a plan and an imageBytes source, the committer shall run recovery, recheck the live context, stage every photo, and only then run the ImportDraftWriter transaction; after the transaction it shall clear the attempt and return Committed with the inspection id.
  - R2. IF staging or the transaction fails, THEN the committer shall discard the attempt and rethrow the failure; a discard that fails shall leave the marker for recovery.
  - R3. IF the live recheck returns a code, before staging or inside the transaction, THEN the committer shall return Rejected with that code and leave no inspection, photo file, attempt file or marker of the attempt.
  - R4. WHEN a well-formed marker of an earlier attempt has no import receipt, the committer shall remove that attempt before it commits the same source again.
forbid:
  - Any change to a .sq or .sqm file (frozen); any network access
  - Any change to the staging, recovery, writer or plan files of the earlier cards, other than removing the internal modifier of ImportRecoveryResult
non_goals:
  - Exclusive access across committers (T3-IMPORT-COMMIT-LOCK); the Android adapters; the import screens and when they call recover (T3-REPORT-IMPORT-UI)
acceptance:
  - "A1 [R1] ImportCommitterTest on real SQLite and real temporary directories - an internal afterStage seam observes the photo file and the marker present and no inspection row; after commit there is one DRAFT, its photo file is the only file in the media root and the marker directory is empty (dod). Old A1, clause - before one database transaction."
  - "A2 [R2] A publisher that throws, an afterStage seam that throws, and a writer failure injected before the receipt after a complete stage each make commit throw and leave zero inspections, no photo file and an empty marker directory (dod). Old A2, clause - a failure before commit exposes no inspection."
  - "A3 [R3] A soft delete of the property written by the afterStage seam (a live change between the preflight and the transaction) makes commit return Rejected(PROPERTY_INACTIVE) with no inspection of the attempt, no photo file and an empty marker directory; after a first commit, with that draft soft-deleted so no DRAFT blocks, a second commit of the same source returns Rejected(SOURCE_ALREADY_IMPORTED) and the database holds one import receipt (dod). Old A3, clause - source SHA idempotency prevents duplicate native drafts."
  - "A4 [R4] A marker, attempt directory and photo of an abandoned attempt for the same source with no receipt are removed, and the following commit returns Committed with a receipt holding that source digest (dod). Old A3, clause - a prior abandoned attempt with no committed receipt can restart."
  - "A5 RED first - on base the DoD exits 1 because no test matches ImportCommitterTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitterTest"
dod_exit: 0
dod_assert: ImportCommitterTest passes on real SQLite and temporary directories - photos and marker exist before the transaction, a commit leaves one draft, its photo and no attempt file, a failure while staging, before the transaction or inside it leaves nothing, a live change and a duplicate source are refused with one receipt, and an abandoned attempt is removed before the source commits. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 180
hygiene: R4 mutants, each must fail a named test - run the writer before staging (A1 seam); skip the discard on failure (A2); return Committed after an ImportLiveRejected without discarding (A3 live-change row); skip recovery at the start of commit (A4)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-COMMITTER

## Deliverable
New `ImportCommitter` and `ImportCommitOutcome` in `core/report/importing/commit/ImportCommitter.kt`, with
`ImportCommitterTest`. The public constructor takes the database, media root, marker directory, durable root, encoder and publisher.
The internal constructor takes the database, generator, clock, media root, marker directory, durable root, encoder, publisher and the `afterStage` and `beforeReceipt` test seams.
Both pass the durable root to `ImportMediaStaging`, which refuses a marker directory outside it.
The public `recover()` returns `ImportRecoveryResult`, which this card makes public in `ImportCommitRecovery.kt`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
The earlier cards deliver each step; this card fixes their order and the cleanup between them.

## Design notes
- Order: `recover()`, a read-only recheck in its own transaction (fail fast before any file), stage with the
  imageBytes source, `ImportDraftWriter.write`, then clear the attempt directory and marker. The writer rechecks again
  inside its transaction.
- After the transaction commits, a failed clear does not undo the draft; the next `recover()` clears it
  (T3-IMPORT-COMMIT-RECOVERY A2).
- A cleanup failure is added as suppressed to the primary failure and never hides it.
- A3 soft-deletes the first draft with raw SQL so `ACTIVE_DRAFT` does not decide first; the source check then decides.
- New comments and messages are in English.

## Size estimate
Measured pre-run sketch of 2026-12-12 (`wc -l`): `ImportCommitter.kt` 55 lines; `ImportCommitterTest.kt` 78 lines
with the complete tests of A1 to A4. `ImportCommitRecovery.kt` changes 1 line. Total 134; budget 168, 125% of the sketch.
The sketch compiles, and its four tests pass under the DoD in a clone of master 76d6c23d.
The budget is over the 150-line card cap in plan section 1.
The owner approved this exception in the orchestrator session on 2026-12-12 (UTC): the answer "Allow 168 (Recommended)". The card text is registered on base before the run; its PR
summary and evidence sections do not count.
Owner amendment of 2026-12-12 (UTC), during the run (goal g-20261212051047-fdef47): budget 180, the answer "Amend to 180 (Recommended)" in the orchestrator session.
Reason: the repair of R3 decision 3 (P1, a nested transaction left open after the noEnclosing refusal) adds a probe transaction and a test, about 177 lines.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitterTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

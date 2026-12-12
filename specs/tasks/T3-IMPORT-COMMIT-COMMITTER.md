---
id: T3-IMPORT-COMMIT-COMMITTER
title: The import committer stages every photo before one draft transaction, cleans every failed attempt, refuses a duplicate source and lets an abandoned attempt restart
status: merged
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

## PR summary
### What
New public `ImportCommitter` and `ImportCommitOutcome` in `:core` package `report.importing.commit`, with `ImportCommitterTest`. `ImportRecoveryResult` becomes public.
### Why / Intent
Sixth of the ten cards split from `T3-REPORT-IMPORT-COMMIT` (plan `plans/report-import-commit.md`). The earlier cards deliver each step; this card fixes their order and the cleanup between them.
### How / Behaviour
`recover` and `commit` refuse to run inside an enclosing database transaction, before any file work. A probe transaction that closes normally decides: its `afterCommit` hook runs at once only when no transaction encloses it.
`commit` runs recovery first, so an abandoned attempt of the same source is removed. When recovery retains any marker, `commit` throws before staging.
A read-only recheck in its own transaction returns `Rejected(code)` before any file is written.
Staging then writes the marker and publishes every photo. Only after that does `ImportDraftWriter` run its single transaction.
After the transaction, the committer clears the attempt files and marker and returns `Committed(inspectionId)`. A failed clear does not undo the draft; the next `recover` clears it.
A failure in staging or in the transaction cleans the attempt and is rethrown. The receipt decides the cleanup, as in recovery: with a receipt the draft and photos stay, without one they are discarded. The marker temporary is also deleted. A cleanup failure is added as suppressed and never hides the failure.
A live change found inside the transaction returns `Rejected(code)` only after a complete cleanup; otherwise it throws and the marker stays for recovery.
### System impact
One new source file, one new test file and one removed `internal` modifier. No schema change and no change to staging, recovery, the writer or the plan. Nothing calls the committer yet.
### Security
The committer deletes only through `ImportCommitRecovery`, which deletes no file through a link or alias. It reads no network.
### Tests and review
Eight tests on real SQLite and real temporary directories. The four card mutants and the guard mutants each fail a named test. R3 review is by Codex.
### Risk
Low. Two committers on one marker directory can still interfere; the exclusive lock is T3-IMPORT-COMMIT-LOCK.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-IMPORT-COMMIT-COMMITTER.
### Docs
No document changes. The plan defers ADR-0007 and the other documents to the closure of T3-IMPORT-COMMIT-ANDROID-WIRING.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a commit stages the photo and marker before the draft transaction and leaves one draft, its photo and no attempt file`: the afterStage seam sees one media file, one marker and zero inspections. After commit the inspection is `DRAFT`, it is the only one, the media root holds exactly the `rel_path` of the photo row, and the marker directory is empty | pass |
| A2 | `a failure while publishing, after staging or before the receipt throws and leaves nothing`: a publisher that throws `IOException`, an afterStage seam that throws and a beforeReceipt seam that throws each make `commit` throw `IOException`; after each there are zero inspections, no media file and no marker-directory entry | pass |
| A3 | `a live change after staging is rejected with its code and leaves nothing`: the afterStage seam soft-deletes the property; `commit` returns `Rejected(PROPERTY_INACTIVE)` and leaves nothing. `a second commit of an imported source is rejected and the database keeps one receipt`: the first draft is soft-deleted with raw SQL; the second commit returns `Rejected(SOURCE_ALREADY_IMPORTED)` before staging (its afterStage seam fails the test), and `report_import_receipt` holds one row | pass |
$1 The next commit returns `Committed`, and its afterStage seam sees the abandoned marker, directory and photo already gone; the receipt for the source digest names the new inspection, the media root holds only its photo and the marker directory is empty | pass |
| A5 | RED on base 45134bdf: DoD exit 1, `Execution failed for task ':core:test'. > No tests found for given includes: [nz.myinspection.core.report.importing.commit.ImportCommitterTest](--tests filter)`. Behavioural RED at 0e8c921b (a stub whose `commit` and `recover` call `TODO()`): DoD exit 1, `5 tests completed, 5 failed` | pass |
| DoD | Exit 0; `TEST-...ImportCommitterTest.xml` reports `tests="8" skipped="0" failures="0" errors="0"` | pass |
| Size | 178 changed lines outside this card file: `ImportCommitter.kt` 61 added, `ImportCommitterTest.kt` 115 added, `ImportCommitRecovery.kt` 1 added and 1 deleted. Budget 180 (owner amendment, revision 1) | pass |
| Hygiene | Each mutant ran alone under the DoD, on the first candidate and again on the repair; the source was restored and its SHA-256 compared after each batch (match). Writer before staging: A1, A2 and A3 live-change tests fail. Discard skipped on failure: A2 and A3 live-change tests fail. `Committed` returned after `ImportLiveRejected` without a discard: A3 live-change test fails. Recovery skipped at the start of `commit`: A4 test fails | pass |
| Guards | Rerun on the repair; the source SHA-256 matched after each batch. Enclosing-transaction guard removed from `recover`: enclosing/retained test fails (for `commit` and for `recover`). Retained result ignored: enclosing/retained test fails. `Rejected` returned after a failed cleanup: failed-cleanup test fails. Receipt decision dropped (always discard): post-commit failure test fails. Recovery moved after the writer: A4 and enclosing/retained tests fail. Preflight recheck removed: A3 duplicate-source test fails. `ImportLiveRejected` rethrown: A3 live-change test fails. Clear after the transaction removed: A1 and A4 tests fail. Not covered: deletion of the marker temporary (no test seam fails staging before the rename with a known id; the next recovery also deletes a lone temporary), a clear that throws after the transaction, and a cleanup failure added as suppressed (failure propagation is a follow-up) | pass |
| Repair paths | Each path of the repair hunks: an enclosing transaction (enclosing/retained test); recovery retaining a marker (enclosing/retained test); a failure before the transaction, no receipt (A2 test); a failure after the commit, receipt present (post-commit failure test); a live rejection with a complete cleanup (A3 live-change test); a live rejection whose cleanup returns false (failed-cleanup test). Not covered: the receipt query or a cleanup step throwing, and a marker temporary left by a failed rename | pass |
| R3 decision 1 | Block, six findings, all repaired. F1 (A4 order unasserted): the A4 afterStage seam asserts the abandoned attempt is gone. F2 (discard after a committed transaction): the receipt decides the cleanup; `a failure after the draft transaction commits keeps the draft and its photo` uses a throwing query listener. F3 (enclosing transaction): `commit` opens a `noEnclosing` transaction first; the enclosing/retained test. F4 (retained markers ignored): `commit` throws when recovery retains a marker; the enclosing/retained test. F5 (rejection hides a failed cleanup): `a live change whose attempt cannot be removed throws and keeps the marker for recovery`. F6 (marker temporary left): the cleanup deletes `<id>.import.tmp`; not covered by a test | repaired |
| R3 decision 2 | Block, one finding (re F3): public `recover` accepted an enclosing transaction. Repaired: the `noEnclosing` guard moved into `recover`, which `commit` calls first, so both refuse before any file work. The enclosing/retained test asserts that `recover` inside `db.transaction` throws `IllegalStateException` | repaired |
| R3 decision 3 | Block, one P1: the `noEnclosing` refusal of SQLDelight 2.3.2 leaves a nested transaction installed. Repaired: `recover` runs a probe transaction that closes normally and refuses when its `afterCommit` flag stays false. RED at fc23ecb9: the enclosing/retained test catches the refusal inside an outer transaction; a failed nested insert then committed and no notification came (`expected (2, 1) but found (3, 0)`). It passes on the repair. Mutants: the check removed, and the flag set true from the start, each fail that test | repaired |

---
id: T2-CAP2-DRAFT-DISCARD
title: DraftDiscard discards a draft and restores it inside a 5 s Undo window, with one open window per process
status: todo
depends_on: [T2-CAP2-DRAFT-DISCARD-SQL]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-POLICY-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-ITEM-PHOTO, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftDiscard.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftRecheck.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftDiscardTest.kt
  - specs/tasks/T2-CAP2-DRAFT-DISCARD.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHEN discard is called for an active DRAFT, DraftDiscard shall soft-delete it, clear a tenancy baseline that names it, open its Undo window and return a token.
  - R2. IF the inspection is not an active DRAFT, THEN discard shall return null and change nothing.
  - R3. WHILE the window of a token is open, restore shall clear the discard, give an Ingoing draft its tenancy baseline back and return RESTORED.
  - R4. The window shall end 5000 ms after the discard, at a later discard, or when the process ends; restore shall then return WINDOW_ENDED.
  - R5. IF the database fails during restore, THEN restore shall return FAILED and keep the window open.
  - R6. discard and restore shall run under one lock of the one DraftDiscard instance that the process holds.
  - R7. recheckDraft shall return NOT_FOUND for a discarded draft.
forbid:
  - A change to a frozen path, or a persisted Undo window
non_goals:
  - "Draft creation under the lock, one draft per property, and the end of the window at a new draft (T2-CAP2-DRAFT-CREATE)"
  - "The counts of the dialog and the photo cleanup (T2-CAP2-DRAFT-CLEANUP)"
  - "The single instance in :app and the routing of every draft creation through it (wave 2b)"
acceptance:
  - "A1 [R1][R3][R7] DraftDiscardTest - a discarded Ingoing draft leaves the draft list, clears its tenancy baseline and reads NOT_FOUND in recheck; restore at 4999 ms reads RESTORED and sets the baseline again; a second restore reads WINDOW_ENDED (dod)."
  - "A2 [R2][R4][R6] DraftDiscardTest - restore at 5000 ms reads WINDOW_ENDED. After a later discard of a draft of another property, restore of the first token reads WINDOW_ENDED. A second DraftDiscard instance, as in a new process, reads WINDOW_ENDED for the open token, which the first instance restores. Discard of a FINALIZED inspection returns null (dod)."
  - "A3 [R5] DraftDiscardTest - a trigger that aborts the update makes restore read FAILED, and the restore after it reads RESTORED (dod)."
  - "A4 [R6] discard and restore hold one lock object, and the KDoc names the one instance of the process (reviewer-verified against the diff)."
  - "A5 DraftRecheckTest passes unchanged in the same Gradle run (dod)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftDiscardTest" --tests "nz.myinspection.core.application.DraftRecheckTest"
dod_exit: 0
dod_assert: DraftDiscardTest passes on real SQLite - discard and restore inside 5 s, the window ends at 5 s, at a later discard and in a new instance, a finalized inspection is not discarded, the Ingoing baseline follows the draft, and a database failure reads FAILED with the window kept. DraftRecheckTest passes.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - the window never times out (A2); a later discard keeps the earlier window (A2); the baseline is not cleared (A1); restore gives no baseline back (A1); a failure ends the window (A3); recheck accepts a discarded draft (A1)
doc_sync: None after merge.
---

# T2-CAP2-DRAFT-DISCARD

## Deliverable
`DraftDiscard` discards a draft and restores it inside a 5 s Undo window. The process holds one instance, with one open window.
New: `DiscardToken`, `RestoreResult` and `DraftDiscard` in `core/application/DraftDiscard.kt`, and `DraftDiscardTest`. `recheckDraft` treats a discarded draft as not found.

## Why
`context/DESIGN.md` line 886, the draft discard contract: Undo restores the draft, and a restore after the window reads `This draft can no longer be restored`. A restore that fails for another cause offers `Try again` while the window is open.
`context/DESIGN.md` line 1718, the component `undo-snackbar`: timeout `5000ms`; a second action commits and replaces the first. So one Undo window is open at a time.
`recheckDraft` (`DraftRecheck.kt:14`) does not read `deleted_at`, so a room save could reach a discarded draft.

## Design notes
- The window is one token in memory, so it ends with the process. A token from an earlier discard is never open again.
- A later discard replaces the token, as the second action of `undo-snackbar` commits the first. The first draft stays discarded.
- `DiscardToken` names the property of the draft. T2-CAP2-DRAFT-CREATE uses it to end the window only at a new draft of that property.
- `:app` holds one `DraftDiscard` for the process. A second instance has no open window, as after a restart.
- Restore uses the SQL guard of T2-CAP2-DRAFT-DISCARD-SQL: another active draft of the property also gives `WINDOW_ENDED`.
- `FAILED` keeps the token open, so `Try again` works until 5 s have passed.

## Size estimate
A prototype on the stack of the 10 earlier wave 3 cards changes 124 lines: 48 in `DraftDiscard.kt`, 2 in `DraftRecheck.kt`, 74 in `DraftDiscardTest.kt`.
The budget of 150 is the cap; 1.25 times the count is 155. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Run of 2026-12-15, goal g-20261215010908-b2d777, base master 64cdb579. Every Gradle run used `--rerun`, and each report time was checked.
- RED (A6): the DoD with only `DraftDiscardTest.kt` added on 64cdb579 exits 1 in 78 s: `Execution failed for task ':core:compileTestKotlin'`, `Unresolved reference 'DraftDiscard'`.
- Behavioural RED: a throwaway clone of 64cdb579 with the first test and a test-only stub of the API (`discard` returns a token and writes nothing, `restore` returns WINDOW_ENDED) exits 1. DraftDiscardTest fails 3 of 3 on assertions, DraftRecheckTest passes 7 of 7.
- Attempt 1, candidate d5199421: DoD exit 0. R3 decision 1 blocked it with three findings: a read after the commit of the discard, a window timed on the wall clock, and tokens equal by value.
- Repair RED: the final test on the d5199421 code exits 1. The only change to that code is an unused third constructor argument. The read after commit fails line 50 (`expected [[<id>]] but found [[]]`), and the value-equal token fails line 74 (`expected [WINDOW_ENDED] but found [RESTORED]`).
- Repair: the discard transaction reads the property and builds the token. The window is timed on an injected monotonic clock `elapsed` and ends for good at 5 s. Each discard has its own token (identity equality), and a restore that does not fail ends the window.
- GREEN: the DoD exits 0. DraftDiscardTest 3/3, DraftRecheckTest 7/7.
- Changed lines outside this card file: 150 (51 `DraftDiscard.kt`, 4 `DraftRecheck.kt`, 95 `DraftDiscardTest.kt`), within the budget of 150.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | DraftDiscardTest, `a failed discard changes nothing, undo inside 5 s restores the draft and its Ingoing baseline, and recheck finds no discarded draft` | pass |
| A2 | DraftDiscardTest, `the window ends after 5 s, at a later discard and in a new process, and a finalized inspection is not discarded` | pass |
| A3 | DraftDiscardTest, `a database failure during restore is FAILED and keeps the window open` | pass |
| A4 | `DraftDiscard.kt`: `discard` and `restore` run in `synchronized(lock)` on one private `lock`; the class KDoc names the one instance of the process | for the reviewer |
| A5 | DraftRecheckTest 7/7 in the same Gradle run, test file unchanged | pass |
| A6 | RED above: exit 1, `Unresolved reference 'DraftDiscard'` | exit 1 |

Guard sweep on the final test file: each mutant ran alone through the DoD with `--rerun`, after the old test reports were deleted. Each file was restored and compared by SHA-256 (`DraftDiscard.kt` 0a38f391, `DraftRecheck.kt` 4960e0d8). The line is the first failing line of `DraftDiscardTest.kt`.

| Mutant | Change | Failing test and line |
| --- | --- | --- |
| U1 | the window never times out | A2 test, line 80, restore at 5000 ms |
| U1b | the window stays open at exactly 5000 ms (`>` for `>=`) | A2 test, line 80. U1b changes only the 5000 ms case, which U1 also changes, so no assertion can fail one and not the other. |
| U1c | the window is timed on the wall clock | A1 test, line 58, wall clock a minute ahead; A2 test, line 80, wall clock a minute back |
| U1d | an expired window stays open | A2 test, line 82 |
| U2 | any token restores while a window is open (`open == null`) | A2 test, line 67, restore of the first token |
| U2b | one window shared by all instances | A2 test, line 68, the second instance |
| U2c | tokens equal by value (`data class`, `!=`) | A2 test, line 74, restore of a token after a discard of the same draft in the same millisecond |
| U3 | the baseline is not cleared | A1 test, line 54 |
| U4 | restore gives no baseline back | A1 test, line 60 |
| U5 | a failure ends the window | A3 test, line 93 |
| U6 | recheck accepts a discarded draft | A1 test, line 55 |
| U7 | restore reads RESTORED when the SQL guard updates no row | A2 test, line 76, the property has another draft |
| U8 | a non-draft discard returns a token | A2 test, line 84 |
| U9 | the property is read after the commit | A1 test, line 50, the draft stays in the list |

| Mutant | Change | Result |
| --- | --- | --- |
| U10 | a RESTORED token keeps the window open | equivalent under R6: it survives. After a restore, only a later discard can make the token's `deleted_at` match again. In the one instance of the process, that discard replaces the window first. |

Failure paths and input forms of the repair hunks, each with its test (line of `DraftDiscardTest.kt`):
- `discard` of an inspection that is not an active DRAFT: null, no window change (line 84, finalized).
- A statement of the discard transaction fails after the update: `discard` throws, the transaction rolls back, and the draft and its baseline stay (lines 48-51).
- `restore` of a token that is not the open one: an earlier token (line 67), a token of another instance (line 68), a token of an earlier discard of the same draft in the same millisecond (line 74).
- `restore` at 5000 ms or later on the monotonic clock: WINDOW_ENDED, and the window stays ended (lines 80, 82).
- The wall clock moves a minute ahead (line 58) or back (line 80): the window does not move.
- The SQL guard updates no row because the property has another draft: WINDOW_ENDED (line 76).
- The restore transaction fails: FAILED, and the window stays open (line 93).
- A restore reads RESTORED: the window ends (line 61; U10 above is equivalent).

No `aidlc review repro` is recorded. The test needs the new third constructor argument, so at the reviewed candidate d5199421 it does not compile, and a repro there would exit 1 on compilation, not on a finding. The repair RED above, with the old code given an unused third argument, is the evidence for F1 and F3. U1c is the evidence for F2.

Void runs: a first sweep on the repair did not compile (`transactionWithResult` needed its type argument), and the first forms of U1d and U9 did not compile; none of them counts. A sweep before the last test change let U1, U1b and U1d survive, because another draft of the property hid the timer; the test now discards that draft.

Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied:
- RED, test only: exit 1 in 52 s with `DraftDiscard.kt` and the later draft files set aside and `DraftRecheck.kt` as on master, `Unresolved reference 'DraftDiscard'`.
- GREEN: exit 0 in 24 s on the compact prototype: `DraftDiscard.kt` at the stage of this card, without the files of T2-CAP2-DRAFT-CREATE and T2-CAP2-DRAFT-CLEANUP.
- Control: the same DoD on the stack of all fourteen prototypes, exit 0 in 20 s. DraftDiscardTest 3/3, DraftRecheckTest 7/7.

| Mutant | Change | Failing test |
| --- | --- | --- |
| U1 | the window never times out | DraftDiscardTest, `the window ends after 5 s, at a later discard and in a new process, and a finalized inspection is not discarded` |
| U2 | a later discard keeps the earlier window open | DraftDiscardTest, `the window ends after 5 s, at a later discard and in a new process, and a finalized inspection is not discarded` |
| U3 | the baseline is not cleared | DraftDiscardTest, `undo inside 5 s restores the draft and its Ingoing baseline, and recheck finds no discarded draft` |
| U4 | restore does not give the baseline back | DraftDiscardTest, `undo inside 5 s restores the draft and its Ingoing baseline, and recheck finds no discarded draft` |
| U5 | a failure ends the window | DraftDiscardTest, `a database failure during restore is FAILED and keeps the window open` |
| U6 | recheck accepts a discarded draft | DraftDiscardTest, `undo inside 5 s restores the draft and its Ingoing baseline, and recheck finds no discarded draft` |

U2 replaces a mutant of the first revision of this card: the window then ended at any create.
Each mutant ran alone on the stack of all fourteen prototypes, and its file was restored and compared by SHA-256.

## PR summary

### What
Discard and restore of a draft with a 5 s Undo window, one window at a time.

### Why / Intent
U6 of `plans/capture-2.md`: discard a draft with confirmation and Undo.

### How / Behaviour
Discard soft-deletes the draft and clears its Ingoing baseline in one transaction. Restore inside the window undoes both. The window ends at 5 s on a monotonic clock, at a later discard, or with the process. Each discard has its own token.

### System impact
No caller yet; wave 2b connects the dialog and holds the one instance. It passes a monotonic clock, such as `SystemClock.elapsedRealtime`. `recheckDraft` now refuses a discarded draft.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`DraftDiscardTest` has 3 tests on real SQLite. Fourteen mutants each fail a named test. One equivalent mutant is explained in the card.

### Risk
Low to medium: a discarded draft disappears from every draft list at once.

### Ownership
Card T2-CAP2-DRAFT-DISCARD, plan `plans/capture-2.md`.

### Docs
None.

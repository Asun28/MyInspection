---
id: T2-CAP2-UI-DISCARD-CALLS
title: The words of the question Discard draft with the counts of the draft, and the answers of core to a discard and its undo in words
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/DraftCalls.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/DraftCallsTest.kt
  - specs/tasks/T2-CAP2-UI-DISCARD-CALLS.md
plan_ref: plans/capture-2.md
sweep: "git grep on 132e6e18b (2027-01-02) in android/app/src/main for a call of Drafts.discard, Drafts.restore and Drafts.counts: no match, so no screen discards a draft yet. The card adds two files and changes no caller."
requirements:
  - R1. WHEN the page asks for the words of the question for an active draft, readLoss shall give one sentence with the type, the time and the counts of ratings, photos and notes of that draft.
  - R2. IF core has no such draft or a read fails, THEN readLoss shall give no words.
  - R3. IF the discard throws, THEN discardOrNull shall give null. IF the restore throws, THEN restoreOrFail shall give FAILED. Each other answer of core shall come through unchanged.
  - R4. Each answer that leaves the draft shall have its cause in words, and each message after a discard shall have its words and its action.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A count, or a rule about a draft, in :app. Drafts in :core stays the authority
  - An Android view, activity or context type in DraftCalls.kt
non_goals:
  - "The open question, the one discard and the time of the undo: T2-CAP2-UI-DISCARD-RULES"
  - "The action on the property page, the dialog and the message on the screen: the page card that follows, with its emulator run. Until then no page calls this file"
  - "The words for a question that cannot be read. The page card decides them"
acceptance:
  - "A1 [R1][R2] DraftCallsTest - a routine draft with 2, 1 and 0 reads '2 ratings, 1 photo and 0 notes', and one with 1, 3 and 1 reads '1 rating, 3 photos and 1 note', each with its type and its time. A missing draft, a failed read of the draft and a failed read of its counts give null (dod)."
  - "A2 [R3] DraftCallsTest - an Error gives null for the discard and FAILED for the restore. NotDraft and RESTORED come through, with the id and the token of the call (dod)."
  - "A3 [R4] DraftCallsTest - Discarded has no cause, NotDraft has its own one, and Unavailable and null share one. The three messages have the words and the actions of section Texts (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: the question without words, two calls that never ask core, and one cause for each answer. The three tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.*"
dod_exit: 0
dod_assert: DraftCallsTest passes - the words of the question, no escape of a failure, and the words of each answer. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a wrong plural (A1); photos counted as notes (A1); another time (A1); the type as core stores it (A1); a failed read escapes (A1); a failed read of the counts escapes (A1); only an Exception of the discard is caught (A2); only an Exception of the restore is caught (A2); a failed restore reads as ended (A2); one cause for each answer (A3); the ended message has an action (A3)
doc_sync: None after merge.
---

# T2-CAP2-UI-DISCARD-CALLS

## Deliverable
The words and the calls of `Discard draft`, without a composable (issue #706, screen fix 5).
New: `DraftCalls.kt` and `DraftCallsTest`.

## Why
A property holds one draft at a time. A user who starts the wrong inspection cannot remove it today: `:core` has the discard, the undo and the counts, and no screen calls them.
`context/DESIGN.md`, the paragraph of `DISCARD_DRAFT_CONFIRMATION`: the dialog names the inspection type and date and the counts of ratings, photos and notes. A failure keeps the dialog open and names the cause.

## Texts
| Place | Text | Source |
|---|---|---|
| Question | `Routine inspection of {date and time} with 2 ratings, 1 photo and 0 notes.` | new, the facts are of `context/DESIGN.md` |
| The draft is gone | `This inspection is no longer a draft.` | new |
| Another failure | `Couldn’t discard the draft. Try again.` | new |
| After a discard | `Draft discarded`, action `Undo` | `context/DESIGN.md` |
| After a failed undo | `Couldn’t restore the draft.`, action `Try again` | the action is of `context/DESIGN.md`, the sentence is new |
| After the undo time | `This draft can no longer be restored` | `context/DESIGN.md` |

## Decisions
- `readLoss` reads the draft through `CaptureReads`, which refuses an inspection that is not an active draft. So the question never names a finished inspection.
- The draft and its counts are two reads. Only this app writes the draft, and nothing writes it while the property page shows the question.
- The two calls catch `Throwable`, as `InspectionFinalizer.finish` does: the rollback of the database library is no `Exception`.
- The date and the time come from `shownTime`, as on the page of a finished inspection.

## Not proven
- A discard that commits and then throws loses its undo. The next try reads `This inspection is no longer a draft.`
- A restore that commits and then throws reads as failed, and the second try reads as ended although the draft is back. The page reads its property again after each answer, so it shows the draft.
- No device run, because no page uses this file. The page card runs it on the emulator.

## Order
- It only adds files, so it runs beside each other card. T2-CAP2-UI-DISCARD-RULES follows and is the first user. The page card, T2-CAP2-UI-DISCARD-PAGE (not registered), then shows the words.

## Size estimate
The prototype changes 67 lines: `DraftCalls.kt` 31, `DraftCallsTest.kt` 36, on 132e6e18b by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 132e6e18b, in one worktree with the prototypes of the three rule cards of this day.
- RED: exit 1. The three tests of DraftCallsTest failed on their assertions. All other tests of the two packages passed.
- GREEN: exit 0 for `feature.property`, `feature.inspection` and `:app:lintDebug`. The three tests pass.
- Mutants: each of the eleven of the hygiene line fails the test that it names, and the unchanged copy passes.
- The assertion about a failed read of the counts came after these runs. RED, GREEN of the two packages and its mutant ran again with it, with the same result. `:app:lintDebug` did not run again.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `DraftCallsTest`, `the question names type, time and counts, and a draft that is gone or cannot be read has none` | passes, DoD exit 0, 22 tests of the package, 2027-01-02T10:43Z |
| A2 | `DraftCallsTest`, `a discard and a restore that throw have failed, and each answer of core comes through` | passes, same run |
| A3 | `DraftCallsTest`, `each answer that leaves the draft has its cause, and each message after a discard has its action` | passes, same run |
| A4 | the `dod_command` on the test commit dc9aaceae, 2027-01-02T10:39Z | exit 1: 22 tests, 3 failed, the three of `DraftCallsTest`, each on an assertion |

- `readLoss` catches `Throwable` like the two calls, because a read in core also runs in a transaction and R2 names each failed read. The test throws an `Error` from the read of the counts.
- Mutants, one run with a green control: each of the eleven of the hygiene line fails a test of the item that it names.
- Guard sweep: the plural test, the three catches and the two causes are in those mutants. Equivalent: without the null check of the draft, the failure is caught and the answer is also null.
- Size by `git diff --numstat origin/master`, without the card file: 68 lines, `DraftCalls.kt` 31 and `DraftCallsTest.kt` 37. Budget 120.

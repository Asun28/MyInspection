---
id: T2-CAP2-UI-DISCARD-RULES
title: DraftDiscarding discards the draft of the open question once, keeps the question after a failure, and offers the undo for 6 seconds
status: todo
depends_on: [T2-CAP2-UI-DISCARD-CALLS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/DraftDiscarding.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/DraftDiscardingTest.kt
  - specs/tasks/T2-CAP2-UI-DISCARD-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n DraftDiscarding on 132e6e18b (2027-01-02), android: no match. The card adds two files and changes no caller."
requirements:
  - R1. WHEN the user confirms the open question, DraftDiscarding shall call core once with the id of the draft that the question names, also after a second tap.
  - R2. IF core does not discard the draft, THEN the question shall stay open with the cause. The next try shall clear the cause. Keep draft shall close the question and call nothing, and during a discard it shall do nothing.
  - R3. WHEN core has discarded the draft, the question shall close and the offer DISCARDED shall show for the undo time of 6 seconds.
  - R4. WHEN the user takes the undo within that time, DraftDiscarding shall call the restore once with the token of that discard. A restored draft shall end the offer, and a failed restore shall offer a second try while the time runs.
  - R5. WHEN the undo time ends, the undo shall do nothing any more. IF the last restore failed, THEN the offer shall read ENDED for one more undo time. Otherwise it shall go.
  - R6. WHILE a restore runs, the end of the undo time shall leave the offer, and the answer of core shall decide the next one. IF core answers that the window has ended, THEN the offer shall read ENDED.
  - R7. WHEN a new question opens, an earlier offer shall end, and its timer shall end no later offer.
  - R8. After each answer of core the count of answers shall rise by one, so that the page reads its property again.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A rule in :app that decides whether core may restore. The window in :core stays the authority
  - An Android view, activity or context type in DraftDiscarding.kt
non_goals:
  - "The action on the property page, the dialog, the message on the screen and the focus: the page card that follows, with its emulator run. Until then nothing makes a DraftDiscarding"
  - "The end of the offer when a new draft is saved on another page. Core refuses that restore, and R6 gives its words"
  - "The photos of a discarded draft after the undo time: T2-CAP2-SVC-DRAFT-CLEANUP and T2-CAP2-SVC-PHOTO-CLEANUP, both merged"
acceptance:
  - "A1 [R1][R2][R3][R8] DraftDiscardingTest - Keep draft closes the question, and a confirm after it calls nothing. Two taps make one discard for the id of the question, and Keep draft during it does nothing. An exception, NotDraft and Unavailable keep the question with their cause, and a new try clears the cause at once. A discard closes the question, shows DISCARDED, and is the fourth answer (dod)."
  - "A2 [R4][R6][R7] DraftDiscardingTest - a failed restore offers a second try, two taps make one restore with the token of the discard, and a restored draft ends the offer and the undo. The timer of the first discard leaves the offer of the second. WINDOW_ENDED reads ENDED, ends the undo, and goes after its time (dod)."
  - "A3 [R5][R6][R7] DraftDiscardingTest - the end of the time removes the offer and the undo, and after a failed restore it reads ENDED, which goes after one more undo time. During a restore the offer stays, then a failure reads ENDED and a restored draft ends the offer. A new question ends the offer and the undo of an earlier discard (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a stub: a second tap discards again, the undo does nothing, and its time never ends. The three tests fail on their assertions."
  - "A5 [R3] The default of the undo time is delay(6_000) in the scope of DraftDiscarding (reviewer-verified against the diff)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.*"
dod_exit: 0
dod_assert: DraftDiscardingTest passes - one discard for each confirmed question, a failure keeps the question, and the undo lasts for its time. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a second tap discards again (A1); Keep draft during a discard closes (A1); Keep draft leaves the cause (A1); a failure closes the question (A1); a discard leaves the question open (A1); the cause is lost (A1); the old cause stays during a new try (A1); the answers are not counted (A1); an undo after a restored draft (A2); an undo after an ended window (A2); a failure ends the undo (A2); an old timer ends a new offer (A2); the undo stays after its time (A3); a failure ends without words (A3); ENDED after a failure never goes (A3); the offer goes during a restore (A3); a restored draft reads as ended (A2); a new question keeps the offer (A3); a new question keeps the undo (A3)
doc_sync: None after merge.
---

# T2-CAP2-UI-DISCARD-RULES

## Deliverable
The rules of `Discard draft` and its undo on the property page, without a composable (issue #706, screen fix 5).
New: `DraftDiscarding.kt` and `DraftDiscardingTest`.

## Why
`context/DESIGN.md`, the draft discard contract: one core command for each confirmed discard, a failure keeps the dialog and the draft, and `undo-snackbar` offers `Undo` for 6 s.
These rules need no screen, so a JVM test holds them and what the end of the undo time does. A5 holds the 6 seconds.

## Decisions
- It is a holder as `InspectionFinish` and `CameraPage` are: the page keeps it over a rotation, and it holds no activity. So a rotation sends no second discard and loses no undo.
- The page counts its 6 s from the answer of core, and core counts from the discard. So the page can offer the undo for a moment longer. Core then answers WINDOW_ENDED, and the user reads that the draft can no longer be restored.
- A second try gets no new time, because the window of core does not move.
- `ENDED` stays for 6 s more. The user took the undo and has to see that it did not work.
- A new question ends an earlier offer: the property has a draft again, so core restores no other one.

## Not proven
- The end of the process ends the undo, as `context/DESIGN.md` says. No test shows it.
- A restore without an answer holds the page busy. The write of core waits only for other writes of the app.
- No device run, because no page uses this file. The page card runs it on the emulator.

## Order
- After T2-CAP2-UI-DISCARD-CALLS, which holds the words and the calls. It only adds files, so it runs beside each other card.
- The page card follows, T2-CAP2-UI-DISCARD-PAGE (not registered): the tertiary action on the property page, the dialog, the message and the focus. It changes `PropertyHubScreen.kt`, `AppHost.kt`, `scripts/ui-verify-main-screen.ps1` and the verify-main-screen skill, which lists both new files from then on.
- The page card also decides where the message shows after the user leaves the property page within the 6 s. `context/DESIGN.md` does not end the undo there, so the page must not drop its DraftDiscarding with the offer.

## Size estimate
The prototype changes 119 lines: `DraftDiscarding.kt` 66, `DraftDiscardingTest.kt` 53, on 132e6e18b by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted, so the words and the calls are a card of their own.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 132e6e18b, in one worktree with the prototypes of the three rule cards of this day.
- RED: exit 1. The three tests of DraftDiscardingTest failed on their assertions. All other tests of the two packages passed.
- GREEN: exit 0 for `feature.property`, `feature.inspection` and `:app:lintDebug`. The three tests pass.
- Mutants: each of the nineteen of the hygiene line fails the test that it names, and the unchanged copy passes. The RED of this card had the stub of T2-CAP2-UI-DISCARD-CALLS. In the lane that card is merged.
- The assertion that ENDED goes after a failed restore came after these runs. RED, GREEN of the two packages and its mutant ran again with it, with the same result. `:app:lintDebug` did not run again.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `DraftDiscardingTest`, `two taps make one discard, a failure keeps the question with its cause, and Keep draft discards nothing` | passes, DoD exit 0, 25 tests of the package, 2027-01-02T11:14Z |
| A2 | `DraftDiscardingTest`, `Undo restores the discarded draft once, and a failed restore can run again until the undo time ends` | passes, same run |
| A3 | `DraftDiscardingTest`, `the undo time ends the offer, a failed restore then reads as ended, and a new question ends an earlier offer` | passes, same run |
| A4 | the `dod_command` on the test commit 5abfbe46c, 2027-01-02T11:10Z | exit 1: 25 tests, 3 failed, the three of `DraftDiscardingTest`, each on an assertion |
| A5 | the default of `undoTime` in the constructor of `DraftDiscarding`, read in the diff | `delay(6_000)`, which `show` runs in `scope` |

- Mutants, one run with a green control: each of the nineteen of the hygiene line fails a test of the item that it names.
- Guard sweep, four more faulty copies in the same run, each killed: a question that replaces an open one (A1), a question during a restore (A2), a timer without an offer (A2, A3), a second try with a new undo time (A2, A3). Equivalent: without the early return on a missing question or a missing token the file does not compile.
- Size by `git diff --numstat origin/master`, without the card file: 119 lines, `DraftDiscarding.kt` 66 and `DraftDiscardingTest.kt` 53. Budget 120.

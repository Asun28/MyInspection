---
id: T5-CLEAR-CONTACT-RESULT
title: The clear-contact dialog stays open while core clears, names the cause of a rejection, and closes when the row is cleared
status: todo
depends_on: [T5-CLEAR-CONTACT-TOKEN]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/PurgeUiState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/RetentionSettingsScreen.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/settings/retention/PurgeUiStateTest.kt
  - specs/tasks/T5-CLEAR-CONTACT-RESULT.md
sweep: "git grep on ae26ed2f for RetentionSettingsScreen( and ContactPurgeRejected under android/. RetentionSettingsScreen has no caller, so the new parameter breaks none. ContactPurgeRejected has four subclasses, and only ContactRetentionService.purge throws them."
diagnosis:
  root_cause: "One click calls onPurge and clears the dialog state in the same handler. onPurge returns nothing, and the screen has no parameter for progress or failure. So the dialog closes before core answers, and a rejection has no place to show."
  same_class: "onPurge of RetentionSettingsScreen is the only destructive command of a settings screen today. T5-LOCAL-DATA-ERASURE and T5-LOCAL-MEDIA-RETENTION own their own states."
requirements:
  - R1. WHILE the clear runs, the dialog shall stay open and show Clearing contact info, with the confirm, Cancel, the field and system Back disabled.
  - R2. IF the clear fails after a confirm in this dialog, THEN the dialog shall stay open, name the cause, and enable Cancel, Back and, on a match, the confirm.
  - R3. Each of the four rejections of core, and a failure without a rejection, shall have its own text, which holds neither the tenancy id nor the tenant name.
  - R4. WHEN core has cleared the row and the state is Idle, the dialog shall close. A row that a reload cleared or dropped shall not close it while the clear runs or after a failure.
  - R5. WHEN the user opens a dialog again after a failure, the dialog shall not show that earlier failure.
  - R6. WHEN Android recreates the screen from its saved state, a dialog with a failure shall still show its cause.
forbid:
  - A change to ContactRetentionService, to a frozen path or to context/DESIGN.md
  - A call to core, a coroutine or a database read in the screen
  - A new dependency
non_goals:
  - "The code that calls ContactRetentionService.purge, sets PurgeUiState and reloads the rows: the card that wires the settings page"
  - "The debug scenario of this screen: T5-CLEAR-CONTACT-FIXTURE"
  - "Focus on the progress text after a confirm, and focus back to the trigger at close. The message is a polite live region here; the card that wires the page owns the focus order."
  - "A progress spinner, a success message besides the row text, and a different button for a rejection that a retry cannot fix"
acceptance:
  - "A1 [R1] PurgeUiStateTest - while InProgress, every match state gives a busy dialog, a disabled confirm and the text Clearing contact info (dod)."
  - "A2 [R2][R5] PurgeUiStateTest - Idle and Failed enable the confirm only on a match. Failed shows its reason after a confirm in this dialog, and no text before one (dod)."
  - "A3 [R3] PurgeUiStateTest - the four rejections give four different texts, and none holds the tenancy id. A failure without a rejection reads Contact info was not cleared. Try again. The dialog shows the text of a rejection (dod)."
  - "A4 [R4] PurgeUiStateTest - in Idle, a PURGED or missing row and no pending id close the dialog, and every other row keeps it open. In InProgress and in Failed, a PURGED or missing row keeps it open too, and a missing row gives the title the short id (dod)."
  - "A5 ClearContactConfirmationTest passes unchanged in the same Gradle run (dod)."
  - "A6 [R1][R2] While busy, the confirm, Cancel and the field are disabled and dismissOnBackPress is false. The message is a polite live region. A confirm calls onPurge and no longer closes the dialog (reviewer-verified against the diff)."
  - "A7 [R6] The confirm mark is held with rememberSaveable, inside the dialog that card 1 keys by the tenancy id (reviewer-verified against the diff)."
  - "A8 RED first - with the new test and stubs that hold the old behaviour, the DoD exits 1 on assertions of the three tests of PurgeUiStateTest. Attempt evidence holds the exit code and the test names."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.settings.retention.PurgeUiStateTest" --tests "nz.myinspection.app.feature.settings.retention.ClearContactConfirmationTest"
dod_exit: 0
dod_assert: Every test of PurgeUiStateTest and ClearContactConfirmationTest passes, and the main debug sources compile, RetentionSettingsScreen included. A running clear disables the confirm, a failure shows its own reason and allows another try, and a reload closes the dialog only in Idle.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the confirm enabled while core runs, not busy while core runs (A1, two mutants); an earlier failure shows, a failure shows no reason, a failure disables the confirm (A2, three mutants); the reason is the exception message, two rejections share one text (A3, two mutants); a cleared row keeps the dialog, a row that is not purgeable closes it, any row opens it, a reload hides a reason, a reload hides a running clear, a missing row stays open in Idle (A4, six mutants)
doc_sync: None after merge. context/DESIGN.md already asks for this behaviour in the confirmation-dialog row and in Overlay dismissal and interception.
---

# T5-CLEAR-CONTACT-RESULT

## Deliverable
The clear-contact dialog waits for core and shows what happened (issue #708, option A, item 2).
- New: `PurgeUiState.kt` with `PurgeUiState`, `ClearDialogUi`, `clearDialogUi`, `openClearDialog` and `purgeFailureText`, and `PurgeUiStateTest`.
- Changed: `RetentionSettingsScreen` takes a `purge: PurgeUiState` parameter, and its dialog reads that state.

This is card 2 of 3 for issue #708. The error colors and the tap outside the dialog are in card 1, T5-CLEAR-CONTACT-TOKEN.

## Why
Issue #708, fact 3. The cited code lines are unchanged on ae26ed2f until card 1 merges.
- `RetentionSettingsScreen.kt:72-75` calls `onPurge` and closes the dialog in one click.
- `onPurge` returns nothing (lines 34-37), and `ContactRetentionService.purge` throws four rejections (`ContactRetentionService.kt:42-55`).
- The screen takes `statuses` and `onPurge` only. After a rejection the user sees no reason, and cannot tell whether the details are gone.

`context/DESIGN.md:1742` gives the dialog the states OPEN, CONFIRMING, ERROR and CLOSED.
`context/DESIGN.md:1116` lets system Back act as Cancel, and `DESIGN.md:1723` says that Busy cannot be cancelled when a rollback is unsafe.

## Contract for the caller
The card that wires the settings page owns these steps. The KDoc of `PurgeUiState` states them in short.
1. `onPurge(tenancyId)` sets `InProgress` before it returns, then runs `ContactRetentionService.purge` off the main thread.
2. After a success the caller sets `Idle` together with the reloaded rows. The row then reads `Contact info cleared`, and the dialog closes.
3. After a `ContactPurgeRejected` the caller sets `Failed(rejection)`, and may reload the rows. After any other failure it sets `Failed(null)`.
4. The caller keeps the state and the running clear when Android recreates the screen, for example in a ViewModel.

## Design notes
- Cancel and Back are disabled while core runs. A closed dialog would suggest that the details were kept, but core does not stop.
- `PurgeUiState` holds no tenancy id, because one clear runs at a time. A dialog shows a failure only after a confirm in that dialog, so a stale failure stays hidden.
- A reload after `AlreadyPurged` reads PURGED, and a reload after `TenancyNotFound` has no row. Both keep the dialog open until the user closes it, so the user can read the reason.
- A dialog without a row takes its title from the short id. The screen does not save the `tenantName` of a row.
- A rejection keeps the confirm enabled. A second try runs the same checks in core and changes nothing.
- The texts do not use `ContactPurgeRejected.message`, which holds the tenancy id. The `when` has no `else`, so a new rejection does not compile without a text.
- Card 1 keeps the dialog through a rotation, so the result of a running clear still has a place to show.

## Order
- T2-NOTICE-TOUCH-SIZE (todo, issue #707) changes one import and the row action of `RetentionSettingsScreen.kt`. Either order works, one after the other. The lines of this card do not overlap with it.

## Size estimate
A prototype on the prototype of T5-CLEAR-CONTACT-TOKEN changes 117 lines by `git diff --numstat`, 107 added and 10 deleted.
Production: 45 in `PurgeUiState.kt`, 27 in `RetentionSettingsScreen.kt`. Test: 45.
The budget of 120 is the stop limit of issue #708. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
- RED: with the three new tests and stubs that hold the old behaviour, the DoD exited 1. The stub closes the dialog on a cleared or missing row in every state. The three tests failed on assertions, and the three tests of card 1 passed.
- RED and the mutants ran before card 1 keyed its dialog. `PurgeUiState.kt` and both tests are the same since then. Green ran on ae26ed2f with the final screen.
- Green: the DoD exited 0 in 32 s, with 6 tests passed.
- All 13 mutants of `hygiene` failed their named test. An unmutated rewrite passed.
- No device and no emulator ran.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Tests and mutants ran on 2026-12-24 (UTC) in the card worktree, Windows 11. The RED, GREEN and mutant runs used `--rerun`, so no result came from the build cache.
"Diff" means that no test proves the item: the reviewer reads it in the diff.

| Item | Test or command | Result |
|---|---|---|
| A1 | `a running clear is busy, and a failure shows its reason only after a confirm in this dialog` | Pass. |
| A2 | The test of A1, its rows for Idle and Failed | Pass. |
| A3 | `each rejection has its own text without the tenancy id, and the dialog shows it` | Pass. |
| A4 | `a cleared or missing row closes the dialog only in Idle` | Pass. |
| A5 | `ClearContactConfirmationTest`, in the same Gradle run | Pass, 3 tests. The file is not in the diff. |
| A6 | Diff, `PurgeConfirmDialog` | `ui.busy` disables Cancel, the field and `dismissOnBackPress`, and `ui.confirmEnabled` sets the confirm. The message has `LiveRegionMode.Polite`. The confirm sets `confirmed` and calls `onPurge`. It does not clear `pendingPurge`. |
| A7 | Diff, `PurgeConfirmDialog` | `rememberSaveable` holds `confirmed`, inside `key(pendingPurge)`. |
| A8 | The test command of the DoD with `--rerun` on d2912ca3, with stubs that hold the old behaviour | Exit 1, 6 tests, 3 failed. The three tests of A1 to A4 each failed on an assertion, and the three tests of A5 passed. |

After RED the test file changed in layout only. The row without a pending id is now an empty list, with the same expected value.

Mutants on 3f90c543, each killed by the test of its item. The unchanged copy passed in the same run.
- A1: the confirm enabled while core runs, not busy while core runs.
- A2: an earlier failure shows, a failure shows no reason, a failure disables the confirm.
- A3: the reason is the exception message, two rejections share one text.
- A4: a cleared row keeps the dialog, a row that is not purgeable closes it, any row opens it, a reload hides a reason, a reload hides a running clear, a missing row stays open in Idle. One more than `hygiene` names: no pending id opens a dialog.

Size: 120 changed lines by `git diff --numstat` without the card file, 110 added and 10 deleted.

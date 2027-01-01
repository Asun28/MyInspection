---
id: T5-RESTORE-FORM-PICKER
title: The form of the Restore page opens one picker at a time, and it keeps a chosen document until its name is there
status: merged
depends_on: [T5-RESTORE-FORM]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreForm.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreFormTest.kt
  - specs/tasks/T5-RESTORE-FORM-PICKER.md
plan_ref: plans/backup-restore.md
sweep: "git grep -n 'RestoreForm\\|RestoreForm.Saver' -- android on 9863d0fa9: only RestoreForm.kt and RestoreFormTest.kt name the form. No page makes one, so no saved form with three entries exists on a device. No verify skill covers the two files, and no test reads their source text."
requirements:
  - R1. WHILE a picker is open, a further tap shall open no second one. The answer of the picker, or a launch that throws, shall free the guard, and no saved form shall hold it.
  - R2. WHILE a picker is open or a chosen document waits for its name, the form shall start no check and shall keep the entry.
  - R3. WHILE a document waits for its name, the form shall not count as blank, a further choice shall replace the waiting one, and a saved form shall hold its address.
  - R4. A name that comes after a later choice shall change nothing. WHEN the user chooses the same document again, that shall be a new choice, so that the page reads its name again.
forbid:
  - A page, a picker of Android or a change of the navigation
  - A change to RestoreRun.kt, RestoreTexts.kt, to a file of feature/backup or of core, to context/DESIGN.md or to a frozen path, a new dependency or a new permission
  - A print or a saved state of the password
non_goals:
  - "The page that uses the guard and reads the name: T5-RESTORE-PAGE-CHOOSE"
  - "The guard of the picker on the page Backup: T5-BACKUP-ACTION"
acceptance:
  - "A1 [R1][R2][R3][R4] RestoreFormTest, one picker opens at a time, and a choice that waits for its name starts no check, is not lost and keeps the page open (dod)."
  - "A2 [R2] The two merged tests of RestoreFormTest keep their assertions, and only the saved list gets one more entry. RestoreRunTest, RestoreTextsTest and StoragePlacesTest pass without a change (dod)."
  - "A3 [R4] A choice is compared by identity: its class has no equals, it is no data class, and named compares it with ===. That the page calls only named is A5 of T5-RESTORE-PAGE-CHOOSE (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the final signatures and the saved list with four entries, and a guard that always launches. The test of A1 fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the package feature.restore and StoragePlacesTest pass, lint reports no error and the debug app is built. With the test commit of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the test of A1 - no guard, a guard that an answer does not free, a guard that a failed launch does not free, a check starts while a picker is open, a check starts while a name is read, the saved form loses the waiting document, the form counts as blank while a name is read, a late name replaces a later choice, the same document again is no new choice
doc_sync: none. No verify skill covers a file of this card.
---

# T5-RESTORE-FORM-PICKER

## Deliverable
`RestoreForm` gets a guard for the picker and a place for a chosen document whose name is not read yet. No page uses them yet. T5-RESTORE-PAGE-CHOOSE does, and it was one card with this one until 2027-01-01.

## Why
Two taps within a moment could open two pickers. And the provider of a document gives its name, which can take long. Until it is there, the page still shows the document before it. Without this card a check could then start with that older document, or a closed picker could close the page and lose the choice.

## The data and the password
The form reads no file and starts nothing but the check that the page gives it. So no row changes a record, a photo or a file of a backup.

| What happens | The choice | The password | Test |
|---|---|---|---|
| A second tap, or no app can open a file | Unchanged | The entry stays | The test of A1 |
| The user closes the picker while a name is read | The waiting document stays | The entry stays | The test of A1 |
| The user asks for a check while a picker is open or a name is read | No check starts | The entry stays. It is emptied when the name is there, because it belongs to the document before | The test of A1, and `a check gets the document and the entry once, and the entry is in no saved form` |
| A name comes late | The later choice stays | The entry stays | The test of A1 |
| Android makes the activity again, or ends the process | The address of the waiting document is in the saved form, as the one of the chosen document is since T5-RESTORE-FORM. The guard is not, so the button works on the new page | The entry is in no saved form, so it is gone | The same two tests |

**A start that Android makes**, for a reminder or the daily photo cleanup, shows no page and makes no form.

## Decisions
- **The guard ends with the answer of the picker, and not with the name.** Else a provider that never gives a name would lock the button. `OnePicker` of T5-BACKUP-ACTION ends later, because a second answer there would start a second backup. So the two rules stay apart.
- **A choice is an object of its own, and not its address.** With the address alone, the same document chosen twice would be no change, and nothing would read its name again. Then no check could start any more. The object also tells which choice a late name belongs to.
- **The saved form holds only the address.** A new page makes a new choice from it and reads the name again.
- **`choose` stays public**, as the merged tests call it. The page calls only `named`.

## Device check
None. No page makes this form yet, so no screen changes. T5-RESTORE-PAGE-CHOOSE shows it on the emulator.

## Not proven
- Two taps within one frame, and a slow name, on a device.
- The page with the form: that it reads a name again for a new choice, and that it gives the name to `named` only. T5-RESTORE-PAGE-CHOOSE has that in its acceptance list.

## Order
T5-RESTORE-FORM is merged, so the card can start now. It can run beside each open card: no other card changes its two files. T5-RESTORE-PAGE-CHOOSE waits for it.

## Drafting evidence
Checked on 2027-01-01 by reading and with `git apply`. The prototype applies on 9863d0fa9 and needs nothing that is not merged.
The independent reader of 2027-01-01 found two faults in the form before this one: a late name replaced a later choice, and the same document again was no new choice. The reader repaired both, and reports that the files compile without Gradle and that 3 of 3 tests pass. No output of those runs is on file, so the lane proves it with its RED and GREEN runs.
Without a run on file: lint, RED and the mutants.

## Size estimate
The prototype changes 40 lines by `git diff --numstat`, added/deleted: `RestoreForm.kt` 17/5, `RestoreFormTest.kt` 16/2.
The budget of 120 is the stop limit of the owner. The card file does not count. 80 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The split is then: the guard with its part of the test (R1, and the picker in R2) goes first, and the waiting document (R3, R4 and the rest of R2) is a card after it.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of the package `feature.restore` passes, lint reports no error and the debug app is built.

---
id: T5-RESTORE-FORM-PICKER
title: The form of the Restore page opens one picker at a time, and it keeps a chosen document until its name is there
status: todo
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

## Attempt evidence
The RED commit is `8a22b5f15`. The app code is in `d8c905ea7`. Each commit after it changes only this card.
The size is 49 changed lines by `git diff --numstat` against master `a81b9f39f`, the card file not counted: `RestoreForm.kt` 19/5, `RestoreFormTest.kt` 23/2.
The `dod_command` on `d8c905ea7` ended with exit code 0 after 1 min 59 s: 16 tests in 5 classes, 0 failed, 0 skipped, lint without an error, and the debug app built.
The prototype had 40. The lane added assertions for each sentence of the table above that says that something stays, and moved the class `Choice` above its first use.

| Item | Proof | Result |
|---|---|---|
| A1 | `RestoreFormTest`, `one picker opens at a time, and a choice that waits for its name starts no check, is not lost and keeps the page open`, in the `dod_command` | Passed on `d8c905ea7` |
| A2 | The two older tests of `RestoreFormTest`: the diff changes two lines, and each gets `null` as the fourth entry of the saved list. The diff changes no other test | Passed on `d8c905ea7` |
| A3 | `RestoreForm.kt`: `class Choice(val uri: String)` has no `equals` and is no data class. `named` has `if (choice === waiting)`. Mutants A2 and N2 | read |
| A4 | The `dod_command` on `8a22b5f15`: exit code 1 after 3 min 32 s, 16 tests, 1 failed: the test of A1, with `a second tap before the answer expected [1] but found [2]`. `pick` there is `launch(); isPicking = true` | RED, as named |

### What stays, and where the test reads it
The helper `held` compares three things at once: the text of the entry, that no check has started, and the whole saved list. So it also reads that the document and its name did not change.

| Step | Read back |
|---|---|
| A second tap | One picker opened. After it and after a request for a check: the entry `maple`, no check, the same document, nothing waits |
| A closed picker, then a launch that throws | The next tap opens a picker. The entry, the document and its name are as before |
| A chosen document, a further tap, a closed picker, and a request for a check | The tap opens a picker, so the guard does not wait for the name. The entry and the document before stay, and the new address waits |
| A new page from the saved form | Its first tap opens a picker, and it has the address that waits |
| The same document again | The new choice is not equal to the one before |
| A late name of an earlier choice | The entry, the document before and the later choice stay |
| The name of the last choice | The entry is empty, the new document is chosen, and nothing waits. The next check gets that document and the new entry `birch` |

`isBlank` is true only on a new form with no problem. It is false with a problem, with files that stay, with a document that only waits, and with a chosen document. That part has the one loop of the new test, over the two states `Closed(DAMAGED)` and `Closed(filesStay = true)`. The app code of this card has no loop.

### The saved form and the password
- On master `a81b9f39f` no page makes the form. `git grep 'RestoreForm()'` finds one line, `RestoreFormTest.kt:14`. `RestoreTexts.kt:64` names the form in a comment only. So no saved form with three entries exists.
- The saved list is the address, the name, the mark of the run and the address that waits. `held` and the older test compare all of it, and the entry is not in it. The code prints nothing.

### Guards and mutants
One Gradle run on `d8c905ea7` with a copy of the source and of `RestoreFormTest` for each mutant. The unchanged copy is green, and 25 of 25 mutants fail the test of A1. The nine of the front matter are marked.

| Mutant | In the front matter | Result |
|---|---|---|
| P1: no guard | yes | killed by 1 of 3 |
| P2: an answer does not free the guard | yes | killed by 1 of 3 |
| P3: a failed launch does not free the guard | yes | killed by 1 of 3 |
| P4: a closed picker does not free the guard | - | killed by 1 of 3 |
| P5: the guard also waits for the name | - | killed by 1 of 3 |
| C1: a check starts while a picker is open | yes | killed by 1 of 3 |
| C2: a check starts while a name is read | yes | killed by 1 of 3 |
| C3: a refused check empties the entry | - | killed by 1 of 3 |
| S1: the saved form loses the waiting document | yes | killed by 1 of 3 |
| S2: a new page does not take it from the saved form | - | killed by 1 of 3 |
| B1: blank while a name is read | yes | killed by 1 of 3 |
| B2: blank with a chosen document | - | killed by 1 of 3 |
| B3: blank with a problem | - | killed by 1 of 3 |
| B4: blank with files that stay | - | killed by 1 of 3 |
| N1: a late name replaces a later choice | yes | killed by 1 of 3 |
| N2: a late name of any choice counts | - | killed by 1 of 3 |
| N3: a late name empties the entry | - | killed by 1 of 3 |
| N4: the document waits on after its name came | - | killed by 1 of 3 |
| N5: the entry stays for the new document | - | killed by 2 of 3 |
| A1: the same document again is no new choice | yes | killed by 1 of 3 |
| A2: the class has an equals | - | killed by 1 of 3 |
| A3: a later choice does not replace the waiting one | - | killed by 1 of 3 |
| A4: a closed picker loses the waiting document | - | killed by 1 of 3 |
| A5: an answer empties the entry | - | killed by 1 of 3 |
| P6: a tap empties the entry | - | killed by 1 of 3 |

Equivalent, not run: `==` in place of `===` in `named`, because `Choice` has no `equals`.

### Verify skills
No verify skill covers a file of this card.

### Not proven
Only T5-RESTORE-PAGE-CHOOSE can show these:
- Two taps within one frame on a device, and a provider that gives the name slowly.
- The page reads a name again for a new choice and after a new activity, gives it only to `named`, and sends each launch and each answer through the form.
- The answer of a picker that was open when Android made the activity again reaches the new page.

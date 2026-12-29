---
id: T3-REPORT-SAVE-VERIFIED
title: A save asks core for the report again, and a text tells the user when the app wrote nothing to the file
status: todo
depends_on: [T3-REPORT-SAVE-DOCUMENT, T3-REPORT-HAND-OFF]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportSaving.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportSavingTest.kt
  - specs/tasks/T3-REPORT-SAVE-VERIFIED.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'ReportSaver\\|ReportSaving\\|verified(' on ef0914524, android: ReportSaver and ReportExports.verified have their definitions and their tests, and no caller. No other class makes a text about a saved report."
requirements:
  - R1. WHEN the app saves a report, it shall ask core for the report again and save only the artifact that core gives in this answer.
  - R2. IF core gives no report, THEN the app shall not open the document, and the text shall say that the app could not verify the report again, without a cause.
  - R3. IF a save fails before the app writes to the document, THEN the text shall add that the app wrote nothing, and that the user can delete the file if it is empty.
  - R4. IF an error ends the save at an unknown step, THEN the text shall say that the file may hold a part, and the error shall not end the app.
  - R5. The caller shall be able to tell a refusal of core, or a stored report that went, from each other result.
  - R6. IF an error ends the check of the report in core, THEN the text shall say that the app could not prepare the report, and shall not speak of a copy.
forbid:
  - A deletion of a document, or a text that says that the file is empty when the app did not look
  - A text that says that a report was sent, delivered or backed up, or that names a cause that the app did not find
  - A change to the backup code, to core or to a frozen path, or a new dependency
non_goals:
  - "The page, the file picker and the ContentResolver (T3-REPORT-PAGE-SAVE)"
acceptance:
  - "A1 [R1][R2][R4][R5][R6] ReportSavingTest, only a report that core verified again is saved, and the page hears when core gives none - a failed read and a full memory during the check give The app couldn’t prepare the report, so it didn’t save it, with the sentence of R3, and are no refusal (dod)."
  - "A2 [R3][R4] ReportSavingTest, each failure of the document has its text, and the user hears of a file that may hold a part - no access and no stream at the first look have the sentence of R3, and an error at the write has its own text (dod)."
  - "A3 [R3][R5] ReportSavingTest, a report that changed, is gone or has no copy never reaches the document - with the sentence of R3 (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, and a saveTo that gives an empty text. The five tests of ReportSavingTest fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.export.backup.*"
dod_exit: 0
dod_assert: The five tests of ReportSavingTest pass, and the tests of both packages pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportSavingTest - a refusal names a cause; the page hears no refusal; it hears not that the report went; a failed read reads as a refusal; a failed check speaks of a copy; an error at the write ends the app; no word on an unwritten file; a file with content reads as unwritten
doc_sync: None after merge.
---

# T3-REPORT-SAVE-VERIFIED

## Deliverable
`ReportExports.saveTo(uri, id, audience, saver)` and `isRefusal(text)`. No page uses them yet.

## Decisions
- Core gives no report: the new NOT_VERIFIED names no cause. REPORT_CHANGED stays for the private copy, which found a change.
- `The app couldn’t copy the report. Try again.` stays for the private copy. An error before it has the new NOT_CHECKED, because no copy began.
- The file picker of Android makes an empty file before the app writes. The user can also choose an old file, and after a refusal the app does not look into it. So the text says `If the file is empty, you can delete it.`
- A file with content keeps its own text without the new sentence.
- Changed behaviour: until now an OutOfMemoryError at the write ended the run. Now it gives the text STOPPED. The merged test asserted the end of the run, and it now asserts the text. Four more expected values of the merged tests get the sentence of R3. No assertion is dropped.
- The tests now save through `saveTo`, which is the function that the page calls.

## Order
It needs nothing that is not on master, and it shares no file with another open card. It can start now.

## Drafting evidence
Runs of 2026-12-30 on ef0914524, with the Kotlin compiler and TestNG.
- GREEN: the five tests of ReportSavingTest pass. Both packages also pass in Gradle, in the stack of the four drafts (exit 0).
- RED: with the stub of A4 all five tests failed on their assertions.
- Mutants: 8 of 8 failed. The unchanged control passed.

## Size estimate
A prototype changes 57 lines by `git diff --numstat`, without the card file. Above 120 the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root.
- Expected exit code: 0
- Assertion: every named test passes.

## Attempt evidence
Runs of 2026-12-29 (UTC). The test commit is b1bc8bbeb, the code commit 78845d9f2, both on the base 36345fa3d.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportSavingTest`, only a report that core verified again is saved, and the page hears when core gives none | pass |
| A2 | `ReportSavingTest`, each failure of the document has its text, and the user hears of a file that may hold a part | pass |
| A3 | `ReportSavingTest`, a report that changed, is gone or has no copy never reaches the document | pass |
| A4 | the `dod_command` on b1bc8bbeb, with a `saveTo` that gives an empty text and an `isRefusal` that gives false | exit code 1; 30 tests, 5 failed: the five of `ReportSavingTest`, each on an assertion |
| dod | the `dod_command` on 78845d9f2 | exit code 0; 30 tests in 12 classes, 0 failed, 0 skipped |

The first failed assertion of each test in A4 expected the text of the card or of the merged code, and found the empty text.

Mutants of `ReportSaving.kt` in one Gradle run on 78845d9f2. The unchanged copy passed, and the worktree was clean after the run. 14 of 14 failed a test.

| Mutant | Failed test |
|---|---|
| a refusal names a cause; the page hears no refusal | A1 |
| the page hears not that the report went | A3 |
| a failed read reads as a refusal; a failed check speaks of a copy; an error in the check ends the app | A1 |
| a cancelled check becomes a text | A1 |
| core is asked for another audience | A1 |
| an error at the write ends the app | A2 |
| no word on an unwritten file; a file with content reads as unwritten | A2 |
| a file that may hold a part is not named | A2, and the test for a provider that keeps other bytes |
| no copy, without the sentence of R3 | A3 |
| a saved report reads as unfinished | the test for the whole report |

Guard sweep. The guards that the change adds are the refusal without a report, the test for a `CancellationException`, the two `runCatching`, the two values of `isRefusal` and the branches of the last `when`. The mutants above loosen each of them, but for the refusal without a report, which the compiler demands: `save` takes no null.

Two points beyond the draft: a `CancellationException` from the check goes on to the caller, and A2 has a failed close with an exception that is no `IOException`, as Android gives for a failed sync.

Size by `git diff --numstat`, the card file not counted: 66 lines.

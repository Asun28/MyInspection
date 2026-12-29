---
id: T3-REPORT-PAGE-STATE
title: The report of each audience is made once at a time in Medium quality, and each answer of the export has a text for the page
status: todo
depends_on: [T3-REPORT-PHOTO-CHANGED]
parallelizable_with: [T3-REPORT-PDF-SUMMARY-TEXT, T3-REPORT-PDF-PHOTO-LEFT, T3-REPORT-PDF-HEADINGS, T1-VERIFIED-REPORT-STAGING]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportMaking.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportMakingTest.kt
  - specs/tasks/T3-REPORT-PAGE-STATE.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'reportExports\\|ReportExportOutcome' on 1768c87ad, android/app/src: AppServices.reportExports has one user, the debug probe. No screen turns an outcome into a text. InspectionFinish.kt has the same form: one run at a time, in a scope that outlives the page."
requirements:
  - R1. An audience without a run shall have the action Generate PDF. WHEN it is used, the app shall export the report of that audience in Medium quality.
  - R2. WHEN the export gives a new or a stored report, the state of that audience shall be Ready, with the format, the quality and the size of the file, and the words that the file is stored in this app on this device.
  - R3. IF the export gives no report, THEN the state shall be Failed with a text of its own for each answer. The text shall name each missing or changed photo by its reference.
  - R4. WHERE a second try can give another answer, the action after a failure shall read Try again. For every other failure, and for a report that is Ready, there shall be no action.
  - R5. While a report is made, no other run shall start and no audience shall have an action.
  - R6. The state of one audience shall stay when the report of the other one is made or fails.
forbid:
  - A text that says that a report was sent, delivered, backed up or stored outside of this app
  - A path, a file name or a hash in a state
  - A change to core, or a new dependency
non_goals:
  - "The page and its route (T3-REPORT-PAGE)"
  - "Another quality, HTML, private photos, and Open, Save and Share"
  - "A way out for a stored report whose file is damaged. A later choice of the quality is one"
  - "A report that goes on after the process ends. The next run then makes it again"
acceptance:
  - "A1 [R1][R2] ReportMakingTest, a new and a stored report are ready - 5,260,000 bytes read 5.3 MB, 900 bytes read 0.1 MB, and each call of the export has the inspection, the audience and MEDIUM (dod)."
  - "A2 [R3][R4] The same test - each of the eight answers without a report has the words of its own text. Those for missing and for changed photos hold the references. A full disk, a closed write gate and a thrown failure can be tried again, the other five not (dod)."
  - "A3 [R4][R5][R6] ReportMakingTest, two taps make one report - a second tap and a tap for the other audience start nothing during a run. After a failure that can pass, the same audience runs again. A ready report stays while the other audience fails, and neither runs again (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a presenter that starts each run and answers Failed with one text. Both tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*"
dod_exit: 0
dod_assert: both tests of ReportMakingTest pass. The stub of the RED commit makes the command exit 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - a stored report as a failure (A1); another quality (A1); the text for missing photos says that they changed (A2); damaged rows can be tried again (A2); a full disk cannot (A2); a thrown failure goes on (A2); the other audience has an action during a run (A3); a ready report runs again (A3); a run without a look at the action (A3)
doc_sync: None after merge.
---

# T3-REPORT-PAGE-STATE

## Deliverable
`feature/report/ReportMaking.kt`: the states Generating, Ready and Failed, the text for each `ReportExportOutcome`, and one run at a time. T3-REPORT-PAGE shows them.

| Answer of the export | Text | Try again |
|---|---|---|
| Made, AlreadyThere | PDF, Medium quality, 5.3 MB. It is stored in this app on this device. | |
| TakenByEarlier | No report was created, because the app can’t use its record of an earlier report. | no |
| NotFinalized | This inspection isn’t finished on this device, so it has no report. | no |
| RowsDamaged | The stored data of this inspection is damaged, so no report was created. | no |
| PhotosMissing | No report was created, because the files of these photos are missing on this device: 1.R.01, 2.3.01. | no |
| PhotosChanged | No report was created, because the files of these photos changed after the app stored them: 1.R.01, 2.3.01. | no |
| NoSpace | There isn’t enough free space on this device for the report. Free some space, and then try again. | yes |
| Unavailable | The app can’t save a report now. Close the app, open it again, and then try again. | yes |
| a thrown failure | Couldn’t create the report. Try again. | yes |

## Decisions
- `make` has an exhaustive `when`, so a new outcome of core does not compile without a text.
- TakenByEarlier has three causes in core: the stored file changed, it is gone, or the record of another report names its path. The text claims no more than is true for each of them.
- `make` catches each exception, so a run always ends in Ready or Failed. The caller gives a scope on the main thread that nobody cancels, and moves the blocking export off it.
- Made and AlreadyThere look the same. The user asked for a report and has it.
- The page of NotFinalized is not reachable: only a finished inspection opens it. The text exists because the `when` needs one.
- A reference such as 1.R.01 is the number that the report prints beside a photo. No page of the app shows it yet. It is the one name of a photo that core gives.
- The test takes the constructors of `Made` and the other classes from the class file, because they are internal to core. No product code can do that by accident.

## Order
It needs the outcome of T3-REPORT-PHOTO-CHANGED. It does not wait for T2-CAP2-UI-REVIEW-FINISH.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c with the prototype of T3-REPORT-PHOTO-CHANGED, without Gradle: both tests of ReportMakingTest pass, and each of the nine mutants fails its test.

## Size estimate
A prototype changes 109 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and both tests of ReportMakingTest pass.

## Attempt evidence
Runs of 2026-12-29 (UTC) on base a8853ac8e. The test commit is 065dd0395 and the code commit f1997da1d.

| Item | Proof | Result |
|---|---|---|
| A1, A2 | `ReportMakingTest`, a new and a stored report are ready, and each other answer of core has its own problem | pass |
| A3 | `ReportMakingTest`, two taps make one report, one audience waits for the other, and only a failure that can pass runs again | pass |
| A4 | the `dod_command` on 065dd0395 | exit code 1; both tests failed on their assertions: Failed in place of Ready, and three runs in place of one |
| dod | the `dod_command` with `--rerun` on f1997da1d | exit code 0; 2 tests, 0 failed, 0 skipped |

`make` catches `Throwable`, so a run that ends for lack of memory also ends in Failed. The test throws an `OutOfMemoryError` for this.

Mutants of `ReportMaking.kt`, one Gradle run on `ReportMakingTest`. The unchanged copy passed its 2 tests. Each mutant failed one test:

| Mutant | Failed test of |
|---|---|
| a stored report as a failure | A1 |
| another quality | A1 |
| a size below 0.1 MB printed as it is | A1 |
| the text for missing photos says that they changed | A2 |
| damaged rows can be tried again | A2 |
| a full disk cannot be tried again | A2 |
| a thrown failure goes on | A2 |
| only an `Exception` is caught | A2 |
| a thrown failure cannot be tried again | A2 |
| the other audience has an action during a run | A3 |
| a ready report runs again | A3 |
| each failure can be tried again | A3 |
| a run without a look at the action | A3 |

Guard sweep: the change adds the least size, the catch, the action during a run, the action after a failure, and the return of `run` without an action. The mutants loosen each one.

Seen in a probe that is not in the diff:
- The size has a decimal point with the device in English, German and Arabic. 0, 49,999 and 50,000 bytes read 0.1 MB, and 999,950,000 bytes read 1000.0 MB.
- 90 missing photos give a text of about 870 characters with every reference.
- A scope that is cancelled during the export leaves the state Generating, not Failed. The caller gives a scope that nobody cancels.

---
id: T3-REPORT-SHEET-STATE
title: The app reads the finished inspections of a property for its page, and keeps the reports of each one after the user left them
status: merged
depends_on: [T3-REPORT-PAGE, T3-REPORT-HAND-OFF-STATE, T2-CAP2-SVC-HISTORY-PORT]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportPages.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/FinishedInspection.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportPagesTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - specs/tasks/T3-REPORT-SHEET-STATE.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'pastInspections\\|HandOffState()\\|ReportMaking(' on 17071bf48, android/app/src/main: readFinished and readSchedule read the past inspections, and only ReportScreen.kt makes a ReportMaking. No code of the app makes a HandOffState yet."
requirements:
  - R1. WHEN the app reads a property for its page, it shall give the finished inspections of that property, in the order of core, the newest first.
  - R2. IF the property or its finished inspections cannot be read, THEN the read shall be a failure, and not an empty list.
  - R3. WHEN a place asks for the reports of an inspection again in the same process, it shall get the same reports, agreement, text of the last hand-off and choice of the audience.
  - R4. Each inspection shall have its own reports, and each audience its own agreement.
  - R5. WHEN a run or a hand-off ends after the user left, its result shall be kept.
forbid:
  - A change to core, to a query, to a frozen path or to a screen
  - An activity, a context or a view in ReportPages
  - A new dependency or a new permission
non_goals:
  - "The list and the sheet (T3-REPORT-SHEET). Until then no screen uses this code"
  - "Results that last beyond the process. Core stores each report and gives it again"
acceptance:
  - "A1 [R1][R2] PropertiesStateTest, the page of a property gets its own finished inspections in the order of core, and a failed read is a failure (dod)."
  - "A2 [R3][R4][R5] ReportPagesTest, the reports that the user opens again show the run and the hand-off that went on, and no other inspection does (dod)."
  - "A3 [R1] FinishedInspectionTest passes unchanged: the words for the type of an inspection now stand in one place (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds both tests, a readHub without the list, and a ReportPages.of that gives new reports each time. Both new tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.feature.property.*"
dod_exit: 0
dod_assert: ReportPagesTest, PropertiesStateTest and the other tests of both packages pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail one of the two tests or FinishedInspectionTest - new reports each time; no list; the same reports for each inspection; one agreement for both audiences; the list of another property; a failed read as an empty list; the oldest first; the type as a code name
doc_sync: None after merge.
---

# T3-REPORT-SHEET-STATE

## Deliverable
The state behind the sheet `REPORT_ACTION_SHEET`. T3-REPORT-SHEET shows it.

## Decisions
- `readHub` stands beside `readProperty` and uses `History.pastInspections`, which exists. No new query is needed.
- `ReportPages` belongs above the page and the sheet, because Android closes a sheet with its page. A run, and later a save, then ends in a place that the user can open again.
- An agreement lasts for the same report. `HandOffState.reset` drops it for a new one, as on the report page.
- Core gives no read that says whether a report is stored. So in a new process the user taps Generate PDF, and core then gives the stored report.

## Order
- It changes no file of T3-REPORT-PAGE-OPEN, T3-REPORT-MAKING-BACK or T3-REPORT-SAVE-VERIFIED, and can run beside them.

## Drafting evidence
2026-12-30 on 17071bf48, with the Kotlin compiler and TestNG.
- GREEN: the tests pass. RED: with both stubs of A4 the two new tests failed on their assertions.
- Mutants: 8 of 8 failed, and the control passed.

## Size estimate
A prototype changes 85 lines by `git diff --numstat`, without the card file. Above 120 the lane stops and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- The `dod_command`, run from the card worktree root, ends with exit code 0, and every named test passes.

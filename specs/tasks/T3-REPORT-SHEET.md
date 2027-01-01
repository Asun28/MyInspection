---
id: T3-REPORT-SHEET
title: The page of a property lists its finished inspections, and a tap opens the sheet with the reports and Open PDF
status: merged
depends_on: [T3-REPORT-PAGE-OPEN, T3-REPORT-SHEET-STATE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/FinishedInspection.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-SHEET.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'ReportScreen(\\|PropertyHubScreen(\\|ModalBottomSheet(' on 9465a1abc, android/app/src/main: AppHost.kt is the one caller of both screens. CaptureScreen.kt has the two sheets of the app."
requirements:
  - R1. The page of a property shall show the section Past inspections with one row for each finished inspection, the newest first, with its type, date and time. IF there is none, THEN it shall say No finalized inspections yet.
  - R2. WHEN the user taps a row, the app shall open the sheet REPORT_ACTION_SHEET over the page. The title Report actions shall have the first focus, also when a report or a result is there already.
  - R3. The sheet shall show the same inspection, audiences, states, callout and Open PDF as the report page, by the same code.
  - R4. WHEN the sheet closes, its row shall have the focus. IF that row is gone, THEN the next row that is there shall have it, else the nearest one before it, else the heading Past inspections.
  - R5. WHEN the user opens the sheet of an inspection again in the same process, it shall show a run that goes on, or how a run or hand-off ended.
  - R6. IF the sheet closes while the app prepares a copy, THEN no other app shall open.
  - R7. In a new process the sheet that was open shall be open again, and the return from the other app shall reach it.
  - R8. IF the sheet cannot read the inspection, THEN the title shall stand and have the first focus, and the error, Try again and Close shall follow it.
forbid:
  - A report page that a row opens, or a second form of the report page or of its state
  - Past inspections from a read other than readHub: the others leave the list empty
  - Share PDF, Save PDF or Export another, also disabled
  - A text that says that a report was saved, sent or delivered
  - A change to core, to a frozen path or to context/DESIGN.md, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, another installed app, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Share (T3-REPORT-SHEET-SHARE), Save (T3-REPORT-SHEET-SAVE), Export another, HTML and another quality"
  - "A label that tells a stored report from a new one. Core has no read for it"
  - "The focus after the report page closes (T3-REPORT-PAGE-ROW)"
acceptance:
  - "A1 [R4] PropertiesStateTest, the order of the focus after the sheet closes (dod)."
  - "A2 [R1][R2][R3][R4][R5] Attempt evidence holds the parts 1 to 8 of the flow on the candidate APK, part 8 directly after part 7: exit 0, every row Met (reviewer-verified against the diff)."
  - "A3 [R4][R5][R6][R7][R8] Attempt evidence holds the rows of section Device check, each Met or named as not possible with its reason (reviewer-verified against the diff)."
  - "A4 [R3][R4][R7][R8] The page and the sheet call one ReportScreen. ReportPages stands in AppHost, above both. The page saves the id of the open sheet and its rows for a new process. Only focusedRow chooses the row. The title of the sheet stands outside of the read (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a focusedRow that gives only the closed row. The test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.feature.property.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:assembleDebug
dod_exit: 0
dod_assert: The tests of the named packages pass, and the debug app is built. A2 to A4 cover the composables.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail PropertiesStateTest - a row that is gone gets the focus; the first row before and not the nearest; the rows before come first
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit.
---

# T3-REPORT-SHEET

## Decisions
- `context/DESIGN.md`, lines 826 and 1039: a finalized row opens the sheet, not a report page. Lines 1089 and 1160 give the first focus and the order of R4.
- `isSheet` of `ReportScreen` changes the title, its place, the first focus and the last button, `Close`.
- No path of the app deletes a finished inspection today. Only `discardDraft` of `Inspection.sq` sets `deleted_at` of an inspection, and it needs the status DRAFT. No statement deletes a property. `RestoreSwap` replaces the database only at the start of a process, and no code asks for it yet. So A1 proves the order of R4. The page reads its rows when it opens.
- Without a known report the sheet has Generate PDF. Core then gives a stored one again.

## Device check
Run the parts 1 to 8 of the flow as section Device check of T3-REPORT-PAGE describes. It also covers T3-REPORT-SHEET-STATE, which merged without it. Then do these rows by hand on emulator-5580.

| Row | Steps | Met when |
|---|---|---|
| empty | Open a property without a finished inspection | No finalized inspections yet |
| run | On the sheet, choose the landlord report, Generate PDF, close the sheet, open it again | Generating report or Report ready, without a tap, and the title has the focus |
| Back | Close the sheet with system Back, and with a swipe down | The row has the focus both times |
| closed | I understand, Open PDF, and Close while the sheet says Preparing | No other app opens |
| new process | Open PDF on the sheet, Home, `am kill nz.myinspection.app`, check with `pidof`, open the task from the recent apps, Back | The sheet is open, with Report ready without a tap and I understand |
| unread | On the page of a property with one finished inspection, run the statement with `1`, tap the row, run it with `NULL`, Try again | First R8. Then the sheet shows the inspection, and the title has the focus |
| gone | Run it with `1`, tap the row, make a new process as above, Close, and run it with `NULL` | In the new process R8. After Close, Past inspections has the focus, and no row is there |
| home | Open PDF on the sheet, and Home while it says Preparing | No other app opens |

The statement runs with `run-as nz.myinspection.app sqlite3 databases/myinspection.db`, as in the flow: `UPDATE inspection SET deleted_at = 1 WHERE id = '<its id>'`. IF the copy is ready too soon for closed and home, THEN name them as not possible.

## Order
- It runs beside no card that changes `AppHost.kt`, the flow or the skill. T5-BACKUP-PAGE runs after the report cards (decision of 2027-01-01).
- No flow step or hand row ran yet. The lane may correct a step or a wait, but drops no row and weakens no check. It runs selftest gates 1 and 7.

## Drafting evidence
2026-12-30 on 60d667d75.
- GREEN: the `dod_command` ends with exit 0 on all four drafts, after T5-BACKUP-PAGE. RED: with the stub of A5 the test failed. Mutants: 3 of 3 failed.

## Size estimate
A prototype changes 97 lines, without the card file. Above 120 the lane stops.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- The `dod_command`, run from the card worktree root, ends with exit code 0, and every named test passes.

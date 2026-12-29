---
id: T3-REPORT-PAGE
title: After the finish the app opens the report page, where the user chooses who the report is for and one action makes its PDF
status: merged
depends_on: [T2-CAP2-UI-REVIEW-FINISH, T3-REPORT-PAGE-STATE, T3-REPORT-PDF-HEADINGS, T3-REPORT-PDF-ROOM-CONTINUED]
parallelizable_with: [T1-VERIFIED-REPORT-STAGING]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/FinishedInspection.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/FinishedInspectionTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-PAGE.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'Inspection finished\\|onFinished\\|REPORT_EXPORT' on 1768c87ad with the waiting photo and Review cards: InspectionReviewScreen.kt shows the text and calls onFinished, AppHost.kt gives it, and part 8 of the flow reads the text. REPORT_EXPORT stands only in context/DESIGN.md and in cards."
requirements:
  - R1. WHEN core has finished the inspection, the app shall replace the inspection and its review with the page REPORT_EXPORT of that inspection. Back and Open property shall then lead to the page of the property.
  - R2. The page shall show Inspection finished with the focus, the type of the inspection, the address of its property, its time, and the words that its ratings, notes and photos are read-only on this device.
  - R3. The page shall offer Landlord report and Tenant report, and shall say in one sentence what the chosen report holds.
  - R4. WHEN the user chooses the action, the page shall make the report of the chosen audience and show Generating report… with the focus, then Report ready or the text of the failure with the focus.
  - R5. While a report is made, the choice shall stay as it is. A new activity shall show the same run or its result.
  - R6. WHEN the app opens the page again in a new process, the page shall find its inspection by the id of its route.
  - R7. IF the page finds no inspection, THEN it shall say so with the focus, offer Try again and Open property, and offer no report.
forbid:
  - A text that says that a report was sent, delivered, backed up or stored outside of this app
  - A file, a path or an artifact in a composable, or a change to core
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Open, Save and Share of the report (after T1-VERIFIED-REPORT-STAGING)"
  - "A way back to this page after the user left it (T3-REPORT-PAGE-AGAIN, the Past inspections of the property page)"
  - "The quality, HTML, private photos, and a service that keeps a run alive when Android ends the process"
acceptance:
  - "A1 [R2][R6][R7] FinishedInspectionTest - of two properties with two inspections each, the page gets the type, the address and the time of its own one. An unknown id, no id and a failed read give nothing (dod)."
  - "A2 [R1][R2][R3][R4] Attempt evidence holds the parts 1 to 8 of section Device check on the candidate APK, part 8 directly after part 7: exit 0, every row Met. The database then holds one receipt, of a tenant report in Medium quality (reviewer-verified against the diff)."
  - "A3 [R3][R4][R5] The page retains ReportMaking in a scope that outlives the activity, and passes no choice on during a run. It shows the action only when ReportMaking.actionFor gives a label. The state of the report takes the focus when it comes, a failure too, and the title takes it only before the first run (reviewer-verified against the diff)."
  - "A4 [R1] Review shows no Inspection finished any more, holds Back only while it finishes, and calls onFinished once core has finished. AppNavigationTest and the tests of the inspection package pass unchanged (dod, reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a readFinished that gives nothing. The new test fails on its first assertion."
  - "A6 [R1][R2][R3][R6][R7] The route holds the id of the inspection and stands on the page of the property, so Back leads there. The diff holds the words of R2, one sentence for each audience, and the page of R7 (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*" :app:assembleDebug
dod_exit: 0
dod_assert: FinishedInspectionTest passes, the tests of the three packages pass, and the debug app is built. The DoD drives no composable; A2, A3 and A6 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail FinishedInspectionTest - the first inspection of the first property for every id; the address of another property; the type as a code name; a failed read goes on
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T3-REPORT-PAGE

## Deliverable
The page `REPORT_EXPORT` of `context/DESIGN.md` in its smallest form. After this card a user can make a PDF report. It stays in the app until the card for Open, Save and Share.

## Design notes
- The page looks for the id in the past inspections of each active property, so it needs no new read in core.
- A run goes on when the user leaves the page. Its report is stored, and the next request for it gives the stored one.
- A failure with `Try again` has the error colour. A failure without an action has not, because `context/DESIGN.md` gives each Error exactly one recovery action.
- The text of a failure can name 90 photos. So it is body text below a short heading, and it scrolls.
- The finish starts from an active property, and no page of the app can archive one. The card that adds such a page decides what this one shows.

## Device check
1. Nothing listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Run the parts 1 to 8 of the flow with the APK of the `dod_command`, as section Device check of T2-CAP2-UI-REVIEW-FINISH describes, each with a new output directory.
3. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

Part 8 looks for the report until five minutes have passed. The drafter ran no emulator, so its new steps are untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The meta-layer changes are the skill and the flow script only. By the exemption in `CLAUDE.md` the lane runs selftest gates 1 and 7, not the full selftest.

## Order
- T2-CAP2-UI-REVIEW-FINISH merges before. This card changes `AppHost.kt`, the flow and the skill, so it runs beside no other card that changes one of them.
- The look cards and T3-REPORT-PHOTO-CHANGED merge before, because a stored PDF does not change.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c with the prototypes of the cards before it: the 74 tests of the three packages pass. Each of the four mutants fails FinishedInspectionTest. No part of the flow ran.

## Size estimate
A prototype changes 115 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

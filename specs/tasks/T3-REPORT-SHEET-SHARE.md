---
id: T3-REPORT-SHEET-SHARE
title: The user shares the report PDF of a finished inspection from its sheet
status: merged
depends_on: [T3-REPORT-SHEET]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportActions.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportActionsTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-SHEET-SHARE.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'ReportActions(\\|HandOff.OPEN\\|HandOff.SHARE' f825a9727 -- android/app/src (2027-01-01): ReportScreen.kt is the one caller of ReportActions, for the page and for the sheet, and no screen offers SHARE. AppHost.kt calls ReportScreen in one place and does not change."
requirements:
  - R1. WHEN a report is ready on the sheet, the sheet shall show Open PDF and then Share PDF after the callout. Both shall be disabled until the user acknowledged it.
  - R2. The report page shall show Open PDF only.
  - R3. WHEN the user chooses Share PDF, the app shall verify the report again, make a copy and open the share sheet of Android with it.
  - R4. WHEN the user comes back to the same report in the same process, the action that they used shall have the focus.
  - R5. WHILE one action runs, both shall be disabled.
  - R6. The file name, the extras of the intent and the texts that the app gives to the share sheet shall hold no address and no name of a person. R6 does not cover the content of the PDF.
  - R7. IF the sheet has begun to close or the app is not in front when the copy for Share PDF is ready, THEN the share sheet of Android shall not open.
forbid:
  - A text that says that a report was sent, delivered or shared, or that promises what the other app does with it or that the PDF names nobody
  - A subject or a text for the other app
  - Share PDF or Save PDF on the report page, or a disabled Save PDF on the sheet
  - A hand-off outside of the scope page of ReportScreen, or a second condition beside isOpen() with RESUMED
  - A change to ReportHandOff.kt, AppHost.kt, core, a frozen path or context/DESIGN.md, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or the installation of another app. The PDF app and the share targets that the emulator image has are allowed
  - A real transmission: no printer, device, contact or account is chosen
  - A capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "T1-SHARE-SCREEN-PRIVACY. This card changes nothing in it and claims none of its points"
  - "Save (T3-REPORT-SHEET-SAVE), and Save and Share on the report page (T3-REPORT-PAGE-ACTIONS, after Save)"
acceptance:
  - "A1 [R1][R2] ReportActionsTest, the page has Open as its one action, and the sheet has every way out with Open first (dod)."
  - "A2 [R1][R2][R3][R4][R6] Attempt evidence holds the parts 1 to 8 of the flow on the candidate APK, part 8 directly after part 7: exit 0, every row Met. The row share shows the file name, and no text or description of the share sheet contains the address. The row boundary still proves that the page shows no Share and no Save (reviewer-verified against the diff)."
  - "A3 [R1][R3] Attempt evidence holds the rows of section Device check, each Met or named as not possible with its reason (reviewer-verified against the diff)."
  - "A4 [R4][R5][R6][R7] One HandOffState holds both actions, and Open PDF is the one primary action. Both start in the scope page through the one handOffInFront of ReportScreen, which asks isOpen() and RESUMED once, when the copy is ready. The screen keeps the used action only directly before it opens the other app. ReportHandOff.kt is unchanged: the intent has the link and its clip data, no subject, no text and no title (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a waysOut that gives Open only. The test fails on its assertion for the sheet."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: The tests of the named packages pass, lint reports no error and the debug app is built. A2 to A4 cover the composables.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportActionsTest - the sheet has Open only; the page has every way out; Open is not first
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit.
---

# T3-REPORT-SHEET-SHARE

## Deliverable
The sheet of a finished inspection has Share PDF.

## Decisions
- `waysOut` holds the difference between the page and the sheet in one place. Decision of 2027-01-01: the report page gets Save and Share beside Open later, in T3-REPORT-PAGE-ACTIONS. Only this function, its test and line 860 of `context/DESIGN.md` change then.
- **Share takes the way of Open.** AppHost gives `report` to the page and to the sheet, and both call `ReportScreen`. So Share needs no change in AppHost. Share starts in the scope `page`, which Close cancels, and asks `isOpen()` and RESUMED once, when the copy is ready. T3-REPORT-SHEET repaired both after the first draft. The device rows closed and home of that card show it for Open. The moment in which the sheet still moves is proven there by reading only. Share runs the same lines, so this card has no row for them.
- **The used action is kept when its app opens, not at the tap.** A second tap can come before the buttons turn off. It starts nothing, so it must not move the focus of R4. The value lives in the composable, so no JVM test shows this, and adb is too slow for a second tap within one frame. The row `share` of part 8 shows R4 for one tap. The reviewer checks the second tap in the code (A4).
- The other app gets the whole PDF and can keep it. The PDF holds the address of the property, the notes and the photos that the report shows. The app prints no stored name of a tenant or landlord, but a note or a photo can hold a name. The callout tells the user that a copy leaves and that the other app can keep it. It promises nothing about the content.
- New text: with more than one action the callout ends with `Select I understand to turn on the actions below.` Decision D2, 2.7, of 2027-01-01 approved it. The label `Share PDF` is already in `ReportHandOff.kt`.

## The checks of part 8
- The row `boundary` is on the report page. It keeps `no:Share` and `no:Save`, because R2 keeps the page at Open PDF. T3-REPORT-PAGE-ACTIONS changes it.
- Two new rows come between `kept` and `closed`, on the sheet: `ways` (both actions are on) and `share` (the share sheet with the file name and no address). After them, Share PDF has the focus.

## Device check
Hold the emulator lock `D:/k/emulator.lock` from the install to the last row.
1. Run the parts 1 to 8 of the flow as section Device check of T3-REPORT-PAGE describes. Part 9, the camera, shows no report and is not needed.
2. Then do these rows by hand on emulator-5580.

| Row | Steps | Met when |
|---|---|---|
| app | Share PDF, choose the print app of the image (`com.android.bips`), read `dumpsys activity permissions`, choose no printer, and leave with Back | Nothing is printed. Only that app and the share sheet of Android have a right to the copy, with mode 0x1 and persistable 0x0 |
| new process | Share PDF, Home, `am kill nz.myinspection.app`, check with `pidof`, open the task from the recent apps, and press Back only if the share sheet of Android is still open | The sheet of the inspection is open, with Report ready without a tap and I understand. Open PDF and Share PDF are both off |

## Order
- It runs after T2-CAP2-UI-CAMERA-TAKE, which changes the flow and the skill, and beside no card that changes `ReportScreen.kt`, the flow or the skill.
- The new flow steps did not run yet. The lane may correct a step or a wait. It drops no row and weakens no check.
- Only the skill and the flow are meta-layer changes, so the lane runs selftest gates 1 and 7.

## Drafting evidence
2027-01-01 on e87f25935, the candidate of T2-CAP2-UI-CAMERA-TAKE, which holds the merge of T3-REPORT-SHEET. The prototype is renewed for it. Without Gradle and without a device: both files of the report compile, and the three tests of ReportActionsTest pass. RED: with the stub of A5 the test fails on the sheet. Mutants: 3 of 3 fail. The changed flow parses.

## Size estimate
A prototype changes 43 lines by `git diff --numstat`, added/deleted: `ReportActions.kt` 15/8, `ReportScreen.kt` 5/4, `ReportActionsTest.kt` 7/0, the flow 2/0, the skill 1/1.
The card file does not count. Above 120 the lane stops and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- The `dod_command`, run from the card worktree root, ends with exit code 0, and every named test passes.

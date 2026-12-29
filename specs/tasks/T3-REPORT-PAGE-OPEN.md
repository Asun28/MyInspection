---
id: T3-REPORT-PAGE-OPEN
title: The user opens the report PDF in another app, after the page said that a copy leaves this app
status: merged
depends_on: [T3-REPORT-PAGE, T1-REPORT-COPY-PROVIDER, T3-REPORT-HAND-OFF-STATE, T3-REPORT-MAKING-BACK]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportActions.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportMaking.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportActionsTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-PAGE-OPEN.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n -i 'Copy boundary\\|will leave MyInspection\\|LocalLifecycleOwner' on 66d62dc33: NoticeScreens.kt draws the callout inline for Copy notice, and context/DESIGN.md holds its sentence. No page reads its lifecycle."
requirements:
  - R1. WHEN a report is ready, the page shall show the boundary callout, and Open PDF directly after it.
  - R2. WHILE the user has not acknowledged the callout, Open PDF shall be disabled, and the callout shall say how to turn it on.
  - R3. WHILE the app prepares a copy, the page shall say so, disable Open PDF and keep the choice of the audience.
  - R4. IF the page is not in front when the copy is ready, THEN no other app shall open. After the return the user can tap again.
  - R5. IF core does not give the report again, THEN the page shall show the text for this case, call the report ready no more, and offer Generate PDF. It shall make no report without a tap.
  - R6. WHEN the user comes back from the other app to the same report, Open PDF shall have the focus. In a new process the page shall make the report ready again without a tap.
  - R7. The page shall ask for a new acknowledgement for the other audience, for a report that it makes again and in a new process.
forbid:
  - Share PDF or Save PDF on the page, also disabled, or a loop over HandOff.entries
  - A text that says or suggests that a report was saved, sent or delivered, or that names a cause that the app did not find
  - A file, a path or an artifact in a composable, or a change to core
  - A change to a frozen path or to context/DESIGN.md, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, another installed app, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Share, Save, and the question of the owner whether the page may show all three actions"
  - "A way back to the report after the user left the page. The sheet of the finished inspection comes next"
acceptance:
  - "A1 [R5] ReportActionsTest, a report that core refuses is not ready any more, and the page makes it again only after a tap - the state of the other audience stays (dod)."
  - "A2 [R1][R2][R3][R6] Attempt evidence holds the parts 1 to 8 of the flow on the candidate APK, part 8 directly after part 7: exit 0, every row Met. The row open shows page 1 of the report in the other app (reviewer-verified against the diff)."
  - "A3 [R4][R5][R6][R7] Attempt evidence holds the rows of section Device check, each Met or named as not possible with its reason (reviewer-verified against the diff)."
  - "A4 [R1][R4][R7] The first sentence of the callout is the one of context/DESIGN.md, and its other sentences are true with a default app and with a choice. The page gives the state RESUMED to handOffInFront, holds one HandOffState for each audience, and launches a coroutine on the main thread for each hand-off. Only the callout sets the agreement (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a ReportMaking.forget that does nothing. The test fails on its assertion of the state."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:assembleDebug
dod_exit: 0
dod_assert: The tests of the named packages pass, and the debug app is built. A2 to A4 cover the composables.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportActionsTest - forget does nothing; it drops both reports; a refused report has no action; the page makes a refused report again without a tap
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit, after confirming that the skill describes the merged code.
---

# T3-REPORT-PAGE-OPEN

## Decisions
- Open alone is a temporary part of `context/DESIGN.md`, lines 860 and 1172. Both name Save and Share, which are missing here. The question of the owner stays open: one action on this page, or all three.
- The callout: `A copy will leave MyInspection and may be stored by another app. The other app gets permission to read this copy for a limited time. It can keep its own copy after that.` Android can open a default app without a choice, so the text names none.
- Until the user agreed, the callout ends with `Select I understand to turn on Open PDF.`

## Device check
The image of the emulator has one app for a PDF: `com.google.android.apps.docs`. Android opens it without a question.
1. Run the parts 1 to 8 of the flow as section Device check of T3-REPORT-PAGE describes. Part 8 stops unless that app shows `page 1`, is the only app with a right to the copy, can only read, and loses the right after Back. Open PDF then has the focus.
2. Then do these rows by hand on emulator-5580.

| Row | Steps | Met when |
|---|---|---|
| picture | Look at the picture of the row open | It shows the first page of the tenant report, and a file name without an address |
| none | `pm disable-user --user 0 com.google.android.apps.docs`, then Open PDF. Then `pm enable` it, also after a failure | The page says that Android found no app |
| home | Open PDF, and Home while the page says Preparing | No app opens. After the return Open PDF is enabled |
| refused | With `run-as`, rename the PDF of the tenant report, then Open PDF. Then Generate PDF. Rename it back at the end | The text of `handOff`, no Report ready, and Generate PDF. Then Report not created with its reason |
| new process | Open PDF, Home, `am kill nz.myinspection.app`, check with `pidof`, open the task from the recent apps, Back | Report ready without a tap, and I understand is there again |

IF the copy is ready before Home, THEN name that row as not possible. A choice between two apps is not possible on this image.

## Order
- It runs beside no card that changes `AppHost.kt`, the flow or the skill.
- IF the owner lets the page show all three actions before this lane starts, THEN T3-REPORT-PAGE-OPEN-SHARE is registered in its place.
- The flow steps did not run yet. The lane may correct a step or a wait. It drops no row and weakens no check.
- Only the skill and the flow are meta-layer changes, so the lane runs selftest gates 1 and 7.

## Drafting evidence
2026-12-30 on 9345aca70, with the Kotlin compiler and TestNG.
- GREEN: the test passes, and the `dod_command` ends with exit 0. RED: with the stub of A5 it failed on the state.
- Mutants: 4 of 4 failed, and the control passed.
- Emulator, a test PDF from Download: the app showed `page 1`, held a right with mode 0x1, not persistable, and lost it after Back. The pattern of the flow reads that output.

## Size estimate
A prototype changes 95 lines by `git diff --numstat`, without the card file. Above 120 the lane stops and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- The `dod_command`, run from the card worktree root, ends with exit code 0, and every named test passes.

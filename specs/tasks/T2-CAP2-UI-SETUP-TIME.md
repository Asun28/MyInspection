---
id: T2-CAP2-UI-SETUP-TIME
title: A new inspection gets the time of the tap on Start inspection, and the page New inspection shows the current time when it comes back
status: todo
depends_on: [T2-CAP2-UI-SETUP]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionSetup.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionSetupScreen.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionSetupTest.kt
  - context/DESIGN.md
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-SETUP-TIME.md
plan_ref: plans/capture-2.md
sweep: "git grep on c0883d27b under android for InspectionStart, readSetup, drafts.start and scheduledAt: In the main sources, InspectionSetupScreen.kt:27 makes the one InspectionStart and its line 41 shows the time; AppHost.kt:98 is the one caller of readSetup; InspectionSetup.kt:15 is the one call of drafts.start. In the debug sources, BackupProbeActivity.kt:38 and ReportExportProbeActivity.kt:36 call drafts.start with the fixed time 1. The report import sets its own date (ImportDraftWriter.kt:28). None of these three changes."
requirements:
  - R1. WHEN the user taps Start inspection, the app shall store the time of that tap as the date and time of the new inspection.
  - R2. WHEN the page New inspection comes back to the front, in the same process or in a new one, it shall show the current time and keep the choice of the user.
forbid:
  - A change to a frozen path, to android/core, to the database schema or to a stored inspection, or a new dependency
  - A change of the clock of a device, or a check of the flow that becomes weaker
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "A page that stays in front. Its text keeps the time of its opening or of its last return. The inspection still gets the time of the tap"
  - "The choice of a date and a time by the user (non-goal of T2-CAP2-UI-SETUP)"
  - "The correction of an inspection that already has an old date. A finished inspection is read-only"
  - "The start of the skeleton demo. It stores nothing"
acceptance:
  - "A1 [R1] InspectionSetupTest, each start takes the time of its own tap, not the time that the page shows, and keeps the choice: a first start, and a second one after the first failed and the clock moved on (dod)."
  - "A2 [R1] The other tests of feature/inspection pass. In them only the two calls of the constructor InspectionStart change (dod)."
  - "A3 [R1][R2] Attempt evidence holds part 2 and part 3 of the main screen flow on the candidate APK: exit 0 and each row Met, with the new rows back and back-new. Part 3 also stops with an error when the page does not show the minute of its return, or when the database does not hold a time at or after the tap. Its check of the stored policy, which stays as it is, shows that the choice Issues only outlived both returns (reviewer-verified against the diff)."
  - "A4 [R1][R2] The row INSPECTION_SETUP of context/DESIGN.md says both: (a) the page shows the time at which it last came to the front, and (b) the draft stores the time of the tap on Start inspection. Both hold until the user can choose a date (reviewer-verified against the diff)."
  - "A5 Attempt evidence holds scripts/selftest.ps1 -Only 1,7 on the candidate with exit 0."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test, the new parameter of InspectionStart without an effect, and the call in the page that passes it. Exactly one test fails, the one of A1, on its assertion. Part 3 of the candidate flow on the APK of the base stops with an error at the row back."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of feature/inspection passes, lint reports no error and the debug app is built. The DoD draws no page, A3 covers that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 80
hygiene: Mutants, each must fail the test of A1 - the start gets the time that the page shows; the clock is read once for all starts; the start gets the stored default in place of the choice
doc_sync: none after the merge. The Sync commit of .claude/skills/verify-main-screen/SKILL.md stays, because the lane runs only the parts 2 and 3 of its flow. A later run of the parts 1 to 8 on master moves it.
---

# T2-CAP2-UI-SETUP-TIME

## Deliverable
Closes issue #1028. An inspection that starts the morning after its page was opened has the date of that morning. Changed: `InspectionStart`, the page (it passes the clock, and reads the time again on its return), one row of `context/DESIGN.md`, and part 3 of the main screen flow with its skill.

## Why
`AppHost.kt:98` reads the clock for `readSetup` when the page opens, or after `Try again`, and not later. `rememberSaveable` keeps that time, also in a new process, and `startIn` stores it (`InspectionSetup.kt:15`).
The stored time is the date in `Past inspections` and in the head of the report, and it is part of the data hash. No page can correct it.

## Decisions
Taken on 2027-01-02 under the owner's delegation of 2027-01-02T07:56Z.
- **The stored date is the time of the tap.** The user starts the inspection at that moment. A new read at the return alone is not enough: a page that stays in front past midnight would still store the day before.
- **The page also reads the time again when it comes back.** Otherwise it shows the day before and stores today.
- **A page that stays in front does not count on.** The difference is then the time since the last return, and the stored time is right. A clock on the page would need a timer for a text that no one has to act on.
- **A second tap after a failed start takes a new time.** The first try stored nothing.
- **IF a later card lets the user choose a date, THEN the chosen date is stored and not the tap.** So the sentence in `context/DESIGN.md` names that limit.
- **No text of the app is new.**
- **The flow waits for the next minute and does not move the clock.** The page shows minutes, and the database holds milliseconds, so this finds the fault. A moved clock would leave later times in the kept data of the emulator.

## Device check (A3, A6)
Use the commands of `.claude/skills/verify-main-screen/SKILL.md`, with a new `-Out` folder for each run and a limit of 15 minutes:
1. The APK of the base with the flow of the candidate: part 2, then part 3. Part 3 stops with `the page shows ..., not the minute ...` after the row `back`.
2. The candidate APK: part 2, then part 3. Exit 0, each row Met.

Look at the pictures `back` and `back-new`. Only part 3 opens the page `New inspection`, so the parts 1 and 4 to 9 do not run. They do not change, and part 3 ends in the same state as before.
The changed lines have not run on a device. The lane may correct a step or a wait of them, and names it in Attempt evidence. It does not drop a row or weaken a check.
Before a run, nothing may listen on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF something else than the orchestrating session holds one of them, THEN the lane stops and reports.
The meta-layer changes are the skill and the flow script only, so `CLAUDE.md` asks for selftest gates 1 and 7 and not for the full selftest.

## Not proven
- The change past midnight itself. The flow proves a later minute, and the same value holds the day.
- A phone whose clock is wrong. The app stores what the phone says.

## Order
After T4-SCHEDULE-FIRST-INSPECTION, which changes the same flow and skill. It needs nothing else of that card. That card changes part 2 in the same long paragraph of the skill, so the lane edits the merged text by hand and keeps the words on `First inspection`.
No waiting card whose `allow_paths` name the flow, its skill or `context/DESIGN.md` runs beside this card. Among them are T2-CAP2-UI-BACK-ARROW (flow and skill), T0-UI-VERIFY-WAIT-ROW (skill) and T4-DESIGN-PAIR-USAGE-DUTIES, T4-SCHEDULE-UI-SYMBOL-CHROME and T5-ERASURE-DOCS (`context/DESIGN.md`).

## Size estimate
The prototype on c0883d27b changes 39 lines by `git diff --numstat`, the card file not counted. Added/deleted: `SKILL.md` 1/1, `InspectionSetup.kt` 4/4, `InspectionSetupScreen.kt` 4/1, `InspectionSetupTest.kt` 13/2, `DESIGN.md` 1/1, `ui-verify-main-screen.ps1` 6/1.
IF a review repair takes the count above 80, THEN the lane stops before the ship and reports.

## Drafting evidence
2027-01-02, on c0883d27b with the prototype in a scratch worktree:
- `scripts/check-cards.ps1` passes with this card, exit code 0.
- RED: the test and the new parameter without an effect. The test part of `dod_command` exits 1. 1 of 75 tests fails, the one of A1, on its assertion.
- GREEN: the whole `dod_command` exits 0. All 75 tests pass, lint reports no error, and the debug app is built.
- Mutants: the 3 of `hygiene` in one Gradle run, beside an unchanged copy that passed. Each fails the test of A1.
- The added lines of the flow have no syntax error, and `scripts/ui-verify-main-screen-checks.ps1` passes. With stand-ins for the device they pass for the right app. They stop for an app that keeps the old time, and for one that stores the time of the last return.
- Not proven: no device ran the change or the added lines (A3, A6). No run shows R2.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

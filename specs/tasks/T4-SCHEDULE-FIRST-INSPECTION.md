---
id: T4-SCHEDULE-FIRST-INSPECTION
title: A row of the schedule list says First inspection where that type has no earlier inspection, also to a screen reader
status: todo
depends_on: [T4-SCHEDULE-UI-VERIFY]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T4-SCHEDULE-FIRST-INSPECTION.md
plan_ref: plans/schedule-retry-visibility.md
requirements:
  - R1. WHERE a row has the badge FIRST_INSPECTION, the row shall show the text First inspection directly after its type.
  - R2. WHERE a row has the badge DUE or NONE, the row shall not show that text.
  - R3. The text shall be one of the texts that SchedulePresentation.rowContentOf returns, which ScheduleScreen draws inside the one button of the row.
  - R4. Every other text of the schedule, their order, the count, the routes and the banners shall stay as they are.
  - R5. Part 2 of the main screen flow shall stop with an error unless one visible row holds the address of the run, Routine and First inspection.
forbid:
  - A change to ScheduleScreen.kt, SchedulePlanner.kt, ScheduleRead.kt, a scenario of the debug host, or scripts/ui-verify-schedule*.ps1
  - A change to ScheduleUiTest.kt other than the new test of A3 and the expected lists of the two tests that A1 and A2 name
  - An icon, a colour, a chip or a content description
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The size of the buttons: T4-SCHEDULE-BUTTON-SIZE"
  - "Words for a row that is due. It shows its date and the days that are left"
  - "Words for an Ingoing or Exit row that follows an earlier one. Core gives it no recurrence, so its badge is NONE"
acceptance:
  - "A1 [R1][R2][R3] ScheduleUiTest, A3 a row kind that declares no due date carries no due line - the texts of a first Annual inspection are its address, Annual home check and First inspection, in this order. The Ingoing row with the badge NONE holds its address and its type only (dod)."
  - "A2 [R1][R2][R4] ScheduleUiTest, A1 a dated row beside two undated rows keeps all three rows in the count - the same texts, and the dated row keeps its address, type and date without the new words (dod)."
  - "A3 [R1][R2] ScheduleUiTest, a first inspection says so for a type that never recurs, and a later one does not - an Ingoing row says First inspection without an earlier one, and does not say it with the badge NONE (dod)."
  - "A4 [R4] ScheduleVerificationTest and the other tests of ScheduleUiTest pass unchanged (dod)."
  - "A5 [R3][R5] Attempt evidence holds each part of the main screen flow that the skill names, on the candidate APK: exit 0, each row Met, the rows schedule-row and video included (reviewer-verified against the diff)."
  - "A6 [R1][R2][R4] Attempt evidence holds both flows of verify-schedule on the same APK, with their files unchanged: exit 0, each row Met, each video at most 120 s. It states what the picture of the row list shows: First inspection under Annual home check only (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds scripts/selftest.ps1 -Only 1,7 on the candidate with exit 0."
  - "A8 RED first - one DoD run on the test commit exits 1. That commit holds only the new test and the two changed lists, so exactly the three tests of A1, A2 and A3 fail, each on its assertion. Part 2 of the candidate flow on the base APK stops with the error no visible row holds this address, Routine and First inspection. Attempt evidence holds both."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.ScheduleUiTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest"
dod_exit: 0
dod_assert: ScheduleUiTest passes - a first inspection carries the words First inspection after its type, and no other row carries them. ScheduleVerificationTest passes unchanged. The run starts no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no words (A1, A2, A3); the words on a row with the badge NONE (A1, A2, A3); the words on a row that is due (A2); the words before the type (A1, A2, A3); other words (A1, A2, A3); no words on a first Ingoing (A3).
sweep: "git grep on 3112ae53 under android, scripts, .claude, specs and plans for FIRST_INSPECTION, rowContentOf and OwnRow: rowContentOf in ScheduleModels.kt is the one place that builds the texts of a row, and ScheduleScreen draws them. The badge is set and tested, and no code shows it. OwnRow stands only in scripts/ui-verify-main-screen.ps1."
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md and of .claude/skills/verify-schedule/SKILL.md to the squash merge commit of this card. IF a covered path of a skill differs between the candidate of the runs and that commit, THEN leave the Sync commit of that skill and report it.
---

# T4-SCHEDULE-FIRST-INSPECTION

## Deliverable
Closes issue #775. T4-SCHEDULE-RETRYABLE-RETRY gave a row its role `button` and the click label `Open property`. The missing part is the badge of a first inspection.
- Changed: `rowContentOf` in `ScheduleModels.kt` adds the words of the badge after the type.
- Added: the private function `badgeLabel`, a `when` without `else` over the three badges.
- Changed: the function `OwnRow` of the flow, one error text, and one sentence of the skill.
- Nothing is removed.

## Why
A row without a due date shows its address and its type, and nothing tells why it has no date. The state already holds the badge, but no text shows it, so a screen reader cannot say it.
`Modifier.clickable` merges the texts of a row into the name of its button. So a visible text also reaches the screen reader, and no content description is needed.

## Choices that a rule settles
| Choice | Source |
|---|---|
| The words `First inspection` | `plans/schedule-retry-visibility.md`, section T4-SCHEDULE-RETRYABLE-RETRY |
| A text and not an icon | It is content of the row, as the type and the date are |
| No words for a due row | `in 5 days` and the date say it. The old lists of the tests stay the same for it |

`SchedulePlanner` looks for an earlier inspection of the same type first, and at the recurrence after that. So a rental with only an Ingoing inspection says Routine and First inspection, and a first Ingoing or Exit would say it too. The Schedule page of the app lists recurring types only. This card changes none of these rules.

## Flow rows
| Flow | Change |
|---|---|
| `scripts/ui-verify-main-screen.ps1`, part 2, row `schedule-row` | `OwnRow` also needs a visible `First inspection` in the same row. The property of the run is new, so it has no earlier inspection |
| `scripts/ui-verify-main-screen.ps1`, the other rows | None |
| `scripts/ui-verify-schedule*.ps1` | None. Its row `list` checks the order of the count and the three addresses, which stays right. The second row gets one line higher, so the runs of A6 also show that the third row stays in view |

Both skills cover `ScheduleModels.kt` or its page, so both run on the candidate and both Sync commits move (`doc_sync`).
A check of the new words in the row `list` would change `scripts/ui-verify-schedule.ps1`. That file is not exempt from the full selftest, so this card leaves it.

## Device check (A5, A6, A8)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build one debug APK on the base and one on the candidate with the build command of verify-main-screen, Launch. Copy each to a new directory outside every worktree.
3. Before: run part 2 of the main screen flow of the candidate on the base APK. It stops at `schedule-row`, and `schedule-row.png` is the picture before the change.
4. After: run each command of verify-main-screen, Drive, and of verify-schedule, Drive, on the candidate APK, one after the other. Each run gets a new output directory outside every worktree.
5. Look at each picture. Record in Attempt evidence the serial, the API level, both APK sha256, each output row and each exit code.

The drafter ran no emulator. The lane may correct a step or a wait of the main screen flow. It does not drop a row or weaken a check.
The meta-layer changes are the skill and `scripts/ui-verify-main-screen.ps1` only. So the exemption in `CLAUDE.md` applies: selftest gates 1 and 7, and not the full selftest.

## Order
- After T4-SCHEDULE-UI-VERIFY, whose Sync commit covers `ScheduleModels.kt`.
- Before T4-SCHEDULE-BUTTON-SIZE, which changes a comment in `ScheduleModels.kt`, and before T2-CAP2-UI-BACK-ARROW, which changes the same flow and skill. This card runs beside neither.
- Every waiting card that changes the main screen flow or its skill runs before or after this card, not beside it: T2-CAP2-UI-SETUP, T2-CAP2-UI-CAPTURE-ROOMS and the cards that follow them. T2-CAP2-UI-SETUP adds a third part to the flow. IF it merges first, THEN this card runs the three parts.

## Size estimate
The prototype changes 33 lines by `git diff --numstat`: `ScheduleModels.kt` 10, `ScheduleUiTest.kt` 17, the flow 4, the skill 2. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, one Gradle run on 10a4b5f4 with the prototypes of this card, T4-SCHEDULE-BUTTON-SIZE and T2-CAP2-UI-BACK-ARROW together:
- `ScheduleUiTest` passed with 81 tests and `ScheduleVerificationTest` with 6. The test of A3 came later. It was compiled with the Kotlin compiler alone against the classes of that run, and the class then passed with 82 tests.
- Each of the six mutants of `hygiene` failed the tests that it names. The mutant without words equals the base, so it stands for the RED run of A8. It failed exactly the three tests of A1, A2 and A3.
- `OwnRow` gave the right answer on five made-up dumps. The `OwnRow` of the base accepts a row without `First inspection`.
- Not run: the emulator, the selftest and the RED run on a commit. The prototype of this card alone was not compiled.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

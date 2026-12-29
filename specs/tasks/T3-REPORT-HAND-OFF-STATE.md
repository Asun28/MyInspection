---
id: T3-REPORT-HAND-OFF-STATE
title: The hand-off of a report waits for the agreement of the user, runs once at a time, and opens no app over a page that is not in front
status: todo
depends_on: [T3-REPORT-HAND-OFF]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/HandOffState.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/HandOffStateTest.kt
  - specs/tasks/T3-REPORT-HAND-OFF-STATE.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'handOff(\\|HandOffState\\|isInFront\\|RESUMED' on 3307cbf16, android/app/src: handOff has its definition and its test, and no caller. No class holds an agreement of the user or asks whether a page is in front. ReportMaking allows one run at a time for the making of a report, not for its hand-off."
requirements:
  - R1. WHILE the user has not agreed that a copy leaves the app, the state shall start no hand-off.
  - R2. WHILE a hand-off runs, the state shall say so and start no second one.
  - R3. WHEN a hand-off starts, the state shall drop the text of the last one. WHEN it ends, the state shall hold its text, or none when another app opened.
  - R4. IF the page is not in front when the link is ready, THEN no other app shall open, the page shall get no text, and the user can tap again.
  - R5. IF core gives no report, THEN the page shall hear of it, also when it is not in front, and shall get the text for that case.
  - R6. WHEN the page makes a new report, the state shall drop the agreement and the text.
forbid:
  - A text that says that a report was sent, delivered, received or stored in another app
  - A change to ReportHandOff.kt, to core or to a frozen path
  - A new dependency or a new permission
non_goals:
  - "The page with its callout and buttons (T3-REPORT-PAGE-OPEN-SHARE)"
  - "Save (T3-REPORT-PAGE-SAVE). It uses the same state"
acceptance:
  - "A1 [R1][R2][R3][R6] HandOffStateTest, nothing leaves the app before the user agreed, and one hand-off runs at a time - it also covers a page that the user left during a hand-off, and the reset (dod)."
  - "A2 [R4][R5] HandOffStateTest, no other app opens over a page that is not in front, and the user can tap again - it also covers a report that core refuses, in front and not in front (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, a state that runs each hand-off at once, and a handOffInFront that only calls handOff. Both tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*"
dod_exit: 0
dod_assert: The two tests of HandOffStateTest and the other tests of the package pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail HandOffStateTest - no agreement needed; two hand-offs at a time; the old text stays; busy for ever after the user left; the agreement stays for the next report; opens behind another app; Home hides a refusal; the page does not hear a refusal
doc_sync: None after merge.
---

# T3-REPORT-HAND-OFF-STATE

## Deliverable
`HandOffState` and `handOffInFront` in one new file. No page uses them yet.

## Decisions
- The scope of a page does not end when the user presses Home. So the page asks whether it is in front after the copy is ready and before the other app starts. `T3-REPORT-PAGE-OPEN-SHARE` gives the lifecycle state RESUMED for this.
- When the page is not in front, the calling coroutine ends. `handOff` then gives no text, because `start` never ran and did not say that an app is missing.
- A refusal of core comes before the check of the page. The page must not call a report ready that core does not give, also after Home.
- The agreement belongs to one report. A new report needs a new one.
- `handOff` stays as it is merged.

## Order
It needs nothing that is not on master, and it shares no file with another open card. It can start now.

## Drafting evidence
Runs of 2026-12-29 on 462437573 (the lane of T3-REPORT-PAGE on 36f3a58a6), with the Kotlin compiler and TestNG.
- GREEN: both tests pass, with the 19 other tests of the package and of the navigation. They also pass in Gradle, together with T3-REPORT-PAGE-OPEN-SHARE (exit 0).
- RED: with the stub of A3 both tests failed on their assertions.
- Mutants: 8 of 8 failed. The unchanged control passed.

## Size estimate
A prototype changes 67 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `HandOffStateTest`: `nothing leaves the app before the user agreed, and one hand-off runs at a time` | Pass. M1 to M5 and G1 to G3 fail it. |
| A2 | `HandOffStateTest`: `no other app opens over a page that is not in front, and the user can tap again` | Pass. M4, M6 to M8, G2 and G4 to G6 fail it. |
| A3 | The `dod_command` on the test commit 7a4f2c3e7 | Exit 1, 10 tests, 2 failed: the two new tests, each on an assertion. |

The `dod_command` on the implementation c2c093243: exit 0, 10 tests, 0 failed.

Mutants of c2c093243 in one Gradle run: 14 of 14 failed. The unchanged copy passed.
- M1 to M8 are the mutants of the `hygiene` line in its order.
- G1 the text stays after the reset. G2 the reset does not cancel the hand-off that runs, as in the prototype. G3 a late text of the earlier report is shown.
- G4 a late refusal of the earlier report reaches the page. G5 Home ends the scope of the page. G6 the page always counts as not in front.

The prototype had a fault: after `reset` and a new agreement, the earlier hand-off still opened an app and wrote its text. G2 shows both. `reset` now cancels it.

The orders of events:
| Order | Result |
|---|---|
| tap before the agreement | Nothing runs. |
| second tap during a hand-off | Nothing runs. |
| Home, then the link is ready | No app and no text. The next tap runs in the same page scope. |
| Home, then core refuses | The page hears it, and the text is there after the return. |
| the user leaves the page, or a new activity ends the page scope | No app and no text. The agreement stays. The state is busy until the work ends, then free. |
| a new report during a hand-off, then a new agreement | No app, no text and no refusal from the earlier one. A tap runs after the earlier work ended. |

What the page keeps to:
- It sets `isAgreed` to true only for the report that it shows, after the user agreed for that report. A late result of another app must not set it for a newer report.
- It launches one coroutine for each call of `run`, on the main thread. `reset` and Home cancel that coroutine.
- It does not call `reset` inside `onRefused`, because that drops the text of the refusal.

Size by `git diff --numstat`, the card file not counted: 98 lines, main file 39 and test file 59.

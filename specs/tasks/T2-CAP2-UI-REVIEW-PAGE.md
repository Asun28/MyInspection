---
id: T2-CAP2-UI-REVIEW-PAGE
title: The last room of an inspection opens Review, which lists each item with missing evidence and goes back to the item that the user chooses
status: merged
depends_on: [T2-CAP2-UI-PHOTO-ADD, T2-CAP2-UI-REVIEW-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReview.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-REVIEW-PAGE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'InspectionReview\\|INSPECTION_REVIEW\\|CaptureScreen(' on eac29685a with the prototypes of the waiting cards (2026-12-28), android/app/src: InspectionReview.kt and its test, and no screen. CaptureScreen has one caller, AppHost.kt. AppPage has no Review."
requirements:
  - R1. In the last room, the page of an inspection shall show Review N missing items in the place of Next room, and Review inspection when core reports no gap.
  - R2. WHEN the user chooses that action, the page shall store each answer and photo first and then open Review.
  - R3. Review shall show how many of all items are complete. Under the name of each room it shall list each item with a gap, with the exact missing evidence and Fix.
  - R4. WHEN the user chooses a row, the app shall go back to the inspection, show the room of that row with its item first, and give the name of the item the focus.
  - R5. While an item has a gap, the primary action of Review shall read Review N missing items and do the same for the first row.
  - R6. WHEN the user goes Back from Review, the inspection shall show the place that the user left.
  - R7. IF the draft cannot be read, THEN Review shall say so and offer Try again.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A gap that the page finds by itself, or a write to the inspection
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Finish inspection: T2-CAP2-UI-REVIEW-FINISH. Until then a complete inspection shows its count and All required evidence captured, and no action"
  - "The tap on the missing evidence above the rooms: T2-CAP2-UI-GAP-JUMP"
  - "Focus on the exact button of a gap: the row gives the focus to the name of the item, and its buttons follow it (context/DESIGN.md, Missing-item jump)"
acceptance:
  - "A1 [R1][R4] InspectionReviewTest - the label of the action counts the items with a gap, and reads Review inspection without one. The place of a row is its room with its item first, and the capture page gives that item the focus (dod)."
  - "A2 [R1][R3][R4][R6] Attempt evidence holds part 7 of section Device check on the candidate APK, run directly after part 6 with the same APK: exit 0, every row Met. After Back each text of the inspection stands where it stood before (reviewer-verified against the diff)."
  - "A3 [R2][R5][R7] The action asks CapturePage for a step, and only that step opens Review. CapturePageTest covers a waiting step during a save, with typed text, and after a failed save or photo. The primary action calls the same function as the first row, and a failed read shows its message with Try again (reviewer-verified against the diff)."
  - "A4 Attempt evidence holds the parts 1 to 6 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A5 The other tests of the inspection and navigation packages pass with their assertions unchanged (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, a label that always reads Review inspection, and a place without an item. The new test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: InspectionReviewTest passes - the last room offers the review with the number of items that still need evidence, and a row opens its room at its item. The other tests of both packages pass unchanged. The DoD drives no composable; A2 to A4 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a complete draft reads Finish inspection in the last room (A1); a draft with gaps reads Review inspection (A1); the place names no item for the focus (A1); the item is not the first on the screen (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-REVIEW-PAGE

## Deliverable
The page `INSPECTION_REVIEW` of `context/DESIGN.md` for a draft with missing evidence (issue #771, screen fix 8).
New: `InspectionReviewScreen.kt`. Changed: the action of the last room, the route, part 7 of the flow and the skill.

## Why
T2-CAP2-UI-REVIEW-RULES made the texts of Review, and no page shows them. With the photo control each gap can be closed, and Review is the only way to `Finish inspection`.

## Design notes
- The page of the inspection asks its own step for Review. So a running save, typed text and a failed save hold it, as they hold Save and exit.
- `Fix` writes the kept place of the inspection (T2-CAP2-UI-RESUME-PLACE) and goes back. That page then opens at the row and gives its item the focus, with the code that it has. So this card does not wait for T2-CAP2-UI-GAP-JUMP.
- `AppHost` drops the saved state of the covered page before that. Otherwise the room that the user left comes before the kept place.
- Back drops no state, so the page returns to its place.
- Review reads the draft itself each time it opens. A change in the inspection is then on it.
- The dock has one primary action (`context/DESIGN.md`), so only the last room offers Review.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command, one after the other, with `-Ready 'Add property'`, `'Open property'`, `'Draft inspection'`, `'Draft'`, `'Draft ins'` and `'Draft i'`, each with a new output directory. These are parts 2 to 7.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.
The drafter ran no emulator, so part 7 is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The counts of parts 4 to 7 are exact. So each further run of part 7 needs new runs of parts 3 to 6 just before it.

## Order
- T2-CAP2-UI-PHOTO-ADD merges before: it changes the same files, and without it no photo gap can be closed.
- This card changes `CaptureScreen.kt`, `AppHost.kt`, the flow and the skill, so it runs beside no other card that changes one of them.
- T2-CAP2-UI-REVIEW-FINISH follows.

## Size estimate
A prototype changes 86 lines: `InspectionReviewScreen.kt` 34, `InspectionReview.kt` 8, `CaptureScreen.kt` 9, `AppHost.kt` 7, `AppNavigation.kt` 1, `InspectionReviewTest.kt` 16, the flow 5, the skill 6.
Checked by the drafter, 2026-12-28, with TestNG: all sources of `:app` compile, the tests of the inspection package pass, the new test fails on the stub of the RED, and each mutant of the hygiene line fails it. The flow script parses. The DoD command also passed with Gradle, on the tree that ends with this card. Not run: the flow.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

---
id: T2-CAP2-UI-REVIEW-FINISH
title: A complete inspection is finished from Review after one question, and the page then says that it is read-only
status: merged
depends_on: [T2-CAP2-UI-REVIEW-PAGE, T2-CAP2-UI-FINISH-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReview.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionFinish.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-REVIEW-FINISH.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'InspectionFinish\\|FinishResult\\|finalizer' on eac29685a with the prototypes of the waiting cards (2026-12-28), android/app/src: InspectionFinish.kt and its test, and AppComposition.kt, which gives services.finalizer. No screen uses one of them."
requirements:
  - R1. While core reports no gap, Review shall show All required evidence captured, Saved on this device and how many items need attention, and its one action shall read Finish inspection.
  - R2. WHEN the user chooses Finish inspection, Review shall ask with the type of the inspection, its address and the effect. Cancel shall change nothing and give the action the focus.
  - R3. WHEN the user confirms, Review shall finish the inspection once, also after a second tap or a new activity. Until core answers it shall show Finishing inspection… with the focus and hold Back.
  - R4. WHEN core has finished the inspection, Review shall show Inspection finished with the focus. Open property and Back shall then lead to the page of the property.
  - R5. IF core refuses the draft as incomplete, THEN Review shall say so with the focus, read the draft again and stay usable.
  - R6. IF the finish has no clear result, THEN Review shall say so with the focus, and the user shall be able to try again, also when a new activity finds no draft.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A finish without the question, or a disabled Finish inspection before it runs
  - The words Backed up, Report ready or Notice sent
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The report after the finish: T3-REPORT-EXPORT-UI builds the page REPORT_EXPORT and puts it in the place of Inspection finished. Until its merge, Inspection finished is a temporary exception from the row Finalize succeeds of context/DESIGN.md"
  - "The finished inspection on the page of its property (Past inspections, screen fix 5)"
  - "A read that gives the same answer as finalize (plans/capture-2.md). Core stays the authority, and R5 shows its refusal"
  - "The end of the process after core has finished the inspection: Review and the inspection then say that they cannot open the draft, and Back leads over both to the property"
acceptance:
  - "A1 [R1][R2] InspectionReviewTest - the facts count each adverse item of a complete draft, for none, one and two. The question names the type, the address and the effect, and reads this property without an address (dod)."
  - "A2 [R1][R2][R3][R4] Attempt evidence holds part 8 of section Device check on the candidate APK, run directly after part 7 with the same APK: exit 0, every row Met. The database then holds one finished inspection with its hash (reviewer-verified against the diff)."
  - "A3 [R3][R5][R6] The page retains InspectionFinish, holds Back while it runs, reads the draft again after INCOMPLETE, and shows the text of each result that is no finish. The progress, the finish and each such text take the focus when they come. After FAILED without a readable draft, Try again finishes again. Back after the finish leads to the property. InspectionFinishTest passes unchanged and covers one run at a time and the second try (reviewer-verified against the diff)."
  - "A4 Attempt evidence holds the parts 1 to 7 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A5 The other tests of the inspection and navigation packages pass with their assertions unchanged (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, facts that always read No items need attention, and an empty question. The new test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: InspectionReviewTest passes - a complete draft tells its facts, and the question names the inspection, its property and the effect. The other tests of both packages pass unchanged, with InspectionFinishTest for one finish at a time. The DoD drives no composable; A2 to A4 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the facts do not count an adverse item (A1); they count each rated item (A1); one item reads as several (A1); the question names no address (A1); it does not name the effect (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code. Close issue 771 when its three acceptance items hold.
---

# T2-CAP2-UI-REVIEW-FINISH

## Deliverable
`Finish inspection` with its question and its answer (issue #771, screen fix 8). After this card a user can finish an inspection.
Changed: `InspectionReviewScreen.kt`, the texts in `InspectionReview.kt` and `InspectionFinish.kt`, `AppHost.kt`, part 8 of the flow and the skill.

## Why
The finalizer of core and `InspectionFinish` are merged, and no screen calls them. A report needs a finished inspection.

## Design notes
- `InspectionFinish` holds one run at a time. The page retains it, so a new activity shows the run or its result and starts no second one.
- Core can finish the inspection and then fail to answer. The draft is gone then, so a new activity reads nothing. Its Try again runs the finish again, and core answers that the inspection is finished.
- Review can list no gap, and finalize can still refuse. Finalize also checks for a room without its record and for a status that the item does not allow. No page of the app writes such a draft. So R5 is a message and no dead end that a user meets in normal work.
- `context/DESIGN.md` replaces the inspection with `REPORT_EXPORT` after the finish. T3-REPORT-EXPORT-UI builds that page later. Until then Review says Inspection finished, and the user leaves it for the property.
- The confirm button repeats the verb of the action (`context/DESIGN.md`). The title is another text, so a screen reader does not say the same words twice.
- The kept place of the inspection goes after the finish, because nobody opens the draft again.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command, one after the other, with `-Ready 'Add property'`, `'Open property'`, `'Draft inspection'`, `'Draft'`, `'Draft ins'`, `'Draft i'` and `'Draf'`, each with a new output directory. These are parts 2 to 8.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

Part 8 writes the other 90 ratings and the room photos of the test inspection into the database of the emulator, because 90 ratings by hand take longer than a recording. It changes only the inspection of this run. The page then reads them through core.
The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.
The drafter ran no emulator, so part 8 is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The counts of parts 4 to 8 are exact. So each further run of part 8 needs new runs of parts 3 to 7 just before it.

## Order
- T2-CAP2-UI-REVIEW-PAGE merges before.
- This card changes `AppHost.kt`, the flow and the skill, so it runs beside no other card that changes one of them.
- The report page can follow: `AppServices.reportExports` exists since T3-REPORT-EXPORT-WIRING.

## Size estimate
A prototype changes 95 lines: `InspectionReviewScreen.kt` 50, `InspectionReview.kt` 11, `InspectionFinish.kt` 5, `AppHost.kt` 6, `InspectionReviewTest.kt` 9, the flow 8, the skill 6.
Checked by the drafter, 2026-12-28, with TestNG: all sources of `:app` compile, the tests of the inspection package pass, the new test fails on the stub of the RED, and each mutant of the hygiene line fails it. The flow script parses. The DoD command also passed with Gradle, on the tree that ends with this card. Not run: the flow.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

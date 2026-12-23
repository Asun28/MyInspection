---
id: T2-CAP2-UI-REVIEW-RULES
title: Review has its texts without a page: the items with missing evidence by room, the count, and the label of its one action
status: todo
depends_on: [T2-CAP2-UI-CAPTURE-STATE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReview.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewTest.kt
  - specs/tasks/T2-CAP2-UI-REVIEW-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'EvidenceGap\\|completedItems' on the prototype of T2-CAP2-UI-CAPTURE-STATE (2026-12-24), android/app/src/main: CaptureState.kt holds the words of the gaps and CaptureScreen.kt the count of a room. No file lists the items of all rooms."
requirements:
  - R1. The review of a draft shall list each item with a gap under the name of its room, in walk order, with its ids and the words of its gaps. It shall leave out a room without a gap.
  - R2. The review shall tell how many of all items are complete, with the singular for one item. An item counts as complete only when core gives no gap for it.
  - R3. The one action shall read Review 1 missing item or Review N missing items while core gives a gap, and Finish inspection only when it gives none.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A completeness rule in :app: the review only counts and names the gaps that core gives
  - A name or a text that calls a draft ready to finish: no gap means only that no missing evidence is known
  - An Android view, activity or context type in InspectionReview.kt
non_goals:
  - "The finish and the answers of core to it (T2-CAP2-UI-FINISH-RULES)"
  - "The page, its route and the dialog about the permanence (the page card of issue #771, after the photo cards)"
  - "A read of core that gives the same answer as finalize (the follow-up in :core that the plan names)"
  - "The count of the items that need attention in Ready to leave the property (the page card)"
acceptance:
  - "A1 [R1][R2][R3] InspectionReviewTest - of three rooms the first has no gap and is left out. The second gives its two items with a gap in order, and the third the item whose room photo is missing although it is rated. The text reads 2 of 5 items complete, and the action reads Review 3 missing items (dod)."
  - "A2 [R2][R3] InspectionReviewTest - one missing item reads Review 1 missing item. An inspection of one item without a gap reads 1 of 1 item complete and Finish inspection (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a review without any room. A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: InspectionReviewTest passes - the missing items by room, the count of complete items, and the label of the action. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a room without a gap is listed (A1); only an item without a rating is listed (A1); a rated item without its room photo is left out (A1); the row takes the id of another room (A1); the count takes the rooms and not the items (A1); one missing item reads as a plural (A2); one item in total reads as a plural (A2)
doc_sync: None after merge.
---

# T2-CAP2-UI-REVIEW-RULES

## Deliverable
The texts of the page `INSPECTION_REVIEW` without a composable (issue #771).
New: `InspectionReview.kt` and `InspectionReviewTest`.

## Why
Issue #771: no screen can finish an inspection.
`context/DESIGN.md`, page contract of `INSPECTION_REVIEW`: the missing items group by room, and `Finish inspection` appears only when none is missing.

## Design notes
- The count uses the gaps and not `completedItems` of `RoomProgress`. That number counts a rated item also when the photo of its room is missing, so the two texts of the page would not add up.
- A draft without a gap can still be refused. Finalize also checks for a room without its record and for a status that the type or the item does not allow. So the texts speak only of missing evidence, and finalize stays the authority.

## Order
- T2-CAP2-UI-CAPTURE-STATE merges before, because it gives the words for rooms and gaps.
- This card adds two new files. After T2-CAP2-UI-CAPTURE-STATE it runs beside each card that does not depend on it.
- The page card of issue #771 follows after the photo cards. Core needs a room photo for each room with a panorama item, under both photo choices, and each room of the present template has one. So nothing can be finished before them.

## Size estimate
A prototype changes 55 lines: `InspectionReview.kt` 26, `InspectionReviewTest.kt` 29.
The drafter compiled the prototype and its tests with the Kotlin compiler and ran them with TestNG, without Gradle, 2026-12-24: the tests pass, and each mutant of the hygiene line fails a test that it names. A copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the DoD and the RED on the branch of this card.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | InspectionReviewTest `review lists each item with a gap under its room, and counts only the other items as complete` | pass |
| A2 | InspectionReviewTest `the action names one missing item, and reads Finish inspection only without one` | pass |
| A3 | The `dod_command` on the test commit 393cdd23: 22 tests completed, 2 failed, each at an assertion. A1 failed because the list of rooms was empty. A2 failed with `expected [Review 1 missing item] but found [Finish inspection]` | exit 1 |
| Size | 57 changed lines outside this card file (57 added, 0 deleted), of 120 | pass |

Model check, not committed: a throwaway test compared `review` with a model of R1 to R3 for 77000 drafts. They are each draft of up to two rooms with up to two items and each set of gaps, and drafts of three rooms with three of the sets. No difference. `review` lists nothing exactly when `missing` and `firstOpenRoom` of the draft are null.

Mutants on the implementation, in two Gradle runs, each on its own copy of the source file and its test. The unchanged copies passed in both runs.

| Mutant | Failing test |
| --- | --- |
| V01 a room without a gap is listed | A1 |
| V02 only an item without a rating is listed | A1 |
| V03 a rated item without its room photo is left out | A1 |
| V04 the row takes the id of another room | A1 |
| V05 the count takes the rooms and not the items | A1 |
| V06 one missing item reads as a plural | A2 |
| V07 one item in total reads as a plural | A2 |
| V08 several items in total read as a singular | A1 |
| V09 the rooms are in reverse order | A1 |
| V10 the count of complete items takes the listed rooms | A2 |
| V11 no missing item reads Review 0 missing items | A2 |
| V12 an item without a gap is listed | A1 and A2 |
| V13 the items of a room are in reverse order | A1 |
| V14 the row takes the item id as its text | A1 |

Guard sweep. The filter of empty rooms: V01. The item without a gap, which gives no row: V12 removes it, V02 and V03 narrow it. The singular of the total: V07 and V08. The cases 1 and 0 of the action: V06 and V11.

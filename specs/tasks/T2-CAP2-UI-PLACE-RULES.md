---
id: T2-CAP2-UI-PLACE-RULES
title: The place where a user leaves an inspection has a text of stable ids, and falls back to what the draft still has
status: todo
depends_on: [T2-CAP2-SVC-CAPTURE-READ]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePlace.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePlaceTest.kt
  - specs/tasks/T2-CAP2-UI-PLACE-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CapturePlace\\|URLEncoder\\|URLDecoder' on f1c4a695 (2026-12-24), android: none. TemplateLoader.kt refuses a blank and a repeated stableId, and no other form of it."
requirements:
  - R1. A place shall hold the room, the first item on the screen or the heading, its hidden part, the item that the user touched last, and the item whose note is open. It shall come back unchanged from its text, whatever characters an id holds.
  - R2. IF a text is missing or is not exactly the text of a place, or its room is blank, or its hidden part is negative, THEN it shall give no place.
  - R3. IF the room is gone from the draft, THEN there shall be no place. IF the first item is gone, THEN the place shall start at the heading. IF the last item or the item of the open note is gone, THEN the place shall lose only that one.
  - R4. The entry of an item in the list of its room shall count the heading, and an unknown item shall give the heading.
  - R5. The text shall hold stable ids and one number, and no status, no text of a note, no address and no name.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android type or a composable in CapturePlace.kt
  - A list index in the text
non_goals:
  - "The page that keeps the place and opens at it, and the file of the text (T2-CAP2-UI-RESUME-PLACE)"
acceptance:
  - "A1 [R1][R2][R5] CapturePlaceTest - four places come back from their text: one with every part, one without items, one with a separator, a percent sign, a space and a plus sign in its ids, and one with an open note and no last item. The text of the first is exactly its four ids and 40. No place comes from a missing, an empty, a short or a too long text, a blank room, a broken escape, an escape that is no UTF-8, or a hidden part that is empty, a word, negative or 040 (dod)."
  - "A2 [R3] CapturePlaceTest - a place whose items all stand in its room stays, and so does the hidden part of a heading. Without its first item it starts at the heading. Without its last item it keeps its open note, and without the item of the note it keeps its last item. Another room with the missing item changes none of this. Without its room the place is gone (dod)."
  - "A3 [R4] CapturePlaceTest - the first item is entry 1, the second is entry 2, and an unknown item and no item are entry 0 (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: decode gives null, within gives the place unchanged, and entry gives 0. A1, A2 and A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePlaceTest passes - a place comes back from its text with any id, a damaged text gives none, a place keeps only what the draft still has, and an item has its entry in the list.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - an id is not escaped (A1); an escaped id stays escaped (A1); a damaged number throws (A1); a broken escape throws (A1); a short text throws (A1); a text that no place gives counts (A1); a blank room counts (A1); a negative number counts (A1); the heading reads as an empty item (A1); the open note is lost (A1); an open note needs a last item (A1); a place outlives its room (A2); an item of another room counts (A2); a gone first item keeps its hidden part (A2); a heading loses its hidden part (A2); a gone last item stays (A2); a gone item of the note stays (A2); the entry ignores the heading (A3)
doc_sync: None after merge.
---

# T2-CAP2-UI-PLACE-RULES

## Deliverable
The rules of the place in an inspection, without a composable (issue #706, screen fix 3).
New: `CapturePlace.kt` and `CapturePlaceTest`.

## Why
`context/DESIGN.md`, `inspection-capture-scaffold`: restore returns to the exact item.
The plan asks for the return by `inspectionId`, `roomInstanceId` and `stableId`, with the open state and the scroll position.

## Design notes
- `context/DESIGN.md` allows only stable ids as focus keys. An index would name another item after a change of the template.
- Two bedrooms have the same item ids. So an item counts only together with its room.
- The template check refuses a blank and a repeated item id, and no other id. So an id can hold the separator, and each part of the text is escaped with `URLEncoder`.
- `URLDecoder` turns a damaged escape into another character. So a read place must give back exactly the text that was read.
- A user can rate one item while the note of another is open. So the open note has its own id, and a text cannot say that a note is open without its item.

## Order
- T2-CAP2-SVC-CAPTURE-READ has merged. It gives the draft with its rooms.
- This card adds two new files, so it runs beside every other registered card. T2-CAP2-UI-RESUME-PLACE needs it and follows.

## Size estimate
A prototype changes 75 lines: `CapturePlace.kt` 36, `CapturePlaceTest.kt` 39.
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
| A1 | CapturePlaceTest `a place comes back from its text` and `any other text gives no place` | pass |
| A2 | CapturePlaceTest `a place keeps only what its own room still has` | pass |
| A3 | CapturePlaceTest `the heading is the first entry of a room` | pass |
| A4 | The `dod_command` on the test commit 0b72fcdc: 8 tests completed, 3 failed, each at an assertion. A1 failed because `decode` gave null for the first place. A2 failed with `expected top=null, offset=0 but found top=floor, offset=40`. A3 failed with `expected [1, 2, 0, 0] but found [0, 0, 0, 0]` | exit 1 |
| Size | 75 added lines outside this card file, of 120 | pass |

In the RED run, `any other text gives no place` passed, because the stub of `decode` gives null for every text. Mutants M03 to M08 show that this test can fail.

Mutants on the implementation, in one Gradle run, each on its own copy of `CapturePlace.kt` and of the test. The unchanged copy passed in the same run.

| Mutant | Failing test |
| --- | --- |
| M01 an id is not escaped | A1 |
| M02 an escaped id stays escaped | A1 |
| M03 a damaged number throws | A1 |
| M04 a broken escape throws | A1 |
| M05 a short text throws | A1 |
| M06 a text that no place gives counts | A1 |
| M07 a blank room counts | A1 |
| M08 a negative number counts | A1 |
| M09 the heading reads as an empty item | A1 |
| M10 the open note is lost | A1 |
| M11 an open note needs a last item | A1 |
| M12 a place outlives its room | A2 |
| M13 an item of another room counts | A2 |
| M14 a gone first item keeps its hidden part | A2 |
| M15 a heading loses its hidden part | A2 |
| M16 a gone last item stays | A2 |
| M17 a gone item of the note stays | A2 |
| M18 the entry ignores the heading | A3 |
| M19 a gone first item stays | A2 |
| M20 no last item reads as an empty item | A1 |
| M22 no open note reads as an empty item | A1 |

Guard sweep. `decode`: the number of parts M05, the blank room M07, the negative number M08, the equal text M06, the empty parts M09, M20 and M22, the catch M03 and M04. `within`: the room M12 and M13, the first item M14, M15 and M19, the last item M16, the note M17.
Two more loosened forms passed all tests, and no input can tell them apart. M21 accepts more than five parts: the place that it reads gives a text of five parts, so the comparison of the texts refuses it. M23 reads a damaged number as 0: the place then gives `0`, so the same comparison refuses it.

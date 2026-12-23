---
id: T2-CAP2-UI-CAPTURE-STATE
title: The capture page has its words for rooms, statuses and missing evidence, and a resumed draft opens at the first room with a gap
status: todo
depends_on: [T2-CAP2-SVC-CAPTURE-READ]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureState.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CaptureStateTest.kt
  - specs/tasks/T2-CAP2-UI-CAPTURE-STATE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'displayLabel\\|NOT_APPLICABLE' 5ab15e5f -- android/app/src/main (2026-12-23): no screen turns a room label or a status into words yet. git grep -n 'fun okStatus' 5ab15e5f -- android: PhotoRunSave.kt."
requirements:
  - R1. WHEN the user chose no room, or the chosen room is gone, roomIndex shall give the first room in walk order with a gap, and the first room when core reports no gap.
  - R2. WHEN the user chose a room of the draft, roomIndex shall give that room.
  - R3. The missing text of the inspection shall count ratings, photos and notes exactly, count a missing room photo once for its room, and be absent when core reports no gap.
  - R4. The missing text of an item shall name each of its gaps in the order of core, and be absent without a gap.
  - R5. Room names and statuses shall read in sentence case, and the OK status of the inspection type shall read OK.
  - R6. IF the read fails or core gives no draft, THEN readCapture shall return null.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A completeness rule in :app: the texts only count and name the gaps that core gives
  - An Android view, activity or context type in CaptureState.kt
non_goals:
  - "The page (T2-CAP2-UI-CAPTURE-ROOMS) and the focus on the first missing control (the status and photo cards)"
  - "The jump from Review to an item (screen fix 8)"
  - "A second language"
acceptance:
  - "A1 [R1][R2] CaptureStateTest - with gaps in the second and third of three rooms, no choice opens the second, a chosen room opens itself, also one without a gap, and an unknown id opens the second; a complete draft opens the first (dod)."
  - "A2 [R3] CaptureStateTest - ratings, item photos, notes and one room photo that two items carry give 3 ratings, 3 photos and 1 note missing; one photo reads in the singular; no gap gives no text (dod)."
  - "A3 [R4] CaptureStateTest - an unrated item that needs the room photo names both gaps, an item without photo and note names both, and a complete item has no text (dod)."
  - "A4 [R5] CaptureStateTest - KITCHEN-DINING reads Kitchen-dining and BEDROOM 2 reads Bedroom 2; GOOD reads OK, FAIR reads Fair, NOT_APPLICABLE reads Not applicable, and NO_ISSUE of an Annual inspection reads OK (dod)."
  - "A5 [R6] CaptureStateTest - a draft reads through, no draft gives null, and a read that throws gives null (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a CaptureState with the raw labels, no word for missing and a start at the first room. A1, A2 and A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.CaptureStateTest"
dod_exit: 0
dod_assert: CaptureStateTest passes - the room to open, the exact counts, the gaps of an item, the words for rooms and statuses, and a failed read.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the chosen room is ignored (A1); the last room with a gap opens (A1); a room photo counts for each item (A2); one photo reads in the plural (A2); an item names only its first gap (A3); GOOD reads Good (A4); a failed read throws (A5)
doc_sync: None after merge.
---

# T2-CAP2-UI-CAPTURE-STATE

## Deliverable
The rules of the capture page without a composable (issue #706, screen fixes 2 and 3).
New: `CaptureState.kt` and `CaptureStateTest`.

## Why
The owner asked on 2026-12-12 to save an inspection as a draft. Issue #706, fix 2, asks to continue that draft. `context/DESIGN.md`, `missing-evidence-strip`: the first gap resolves by room order, then item order, and the strip gives the exact count.
`context/DESIGN.md` allows no raw id and no enum name in the user interface.

## Design notes
- The wireframe of DESIGN.md reads `2 photos · 1 note missing`, and the item card reads `Photo needed`. The other words follow these two: `Not rated`, `Room photo needed` and `Note needed`. They are question 4 of this set for the owner.
- Room keys come from the template, such as `KITCHEN-DINING`. The name keeps the hyphen, because core has no name for display.
- Until a room photo can be taken, every new draft opens at its first room, because that room lacks its photo. This is the order of core.

## Order
- T2-CAP2-SVC-CAPTURE-READ merges before, because the texts read its types.
- This card and T2-CAP2-UI-STATUS-SAVE add different new files, so both can run side by side, and beside every property card.

## Size estimate
A prototype changes 105 lines: `CaptureState.kt` 49, `CaptureStateTest.kt` 56.
The drafter ran the tests and the mutants of this card once on 2026-12-24, on a stack of all prototypes: green, and each mutant failed its test. Not run: the RED run.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `CaptureStateTest` passes.

## Attempt evidence
RED commit `ca16d69a` holds the test and the stub of A6. The code commit is `2ad88aac`. Later commits of this card change only this card file.
Merge `ce461af9` brings in the base with PR #778, which changes no file of this card.
The CI run 51339299473 of `79ef103d` reached the 20 minute job limit in the Gradle build, with no compile or test failure. Merge `0db28afb` brings in the base with PR #779, which changes no file of this card. The code is unchanged.

| Item | Proof | Result |
|---|---|---|
| A1 | `a draft opens at the chosen room, else at the first room with a gap, else at the first room` | passed |
| A2 | `the missing evidence counts each gap, and a room photo once for its room` | passed |
| A3 | `an item names each of its gaps in the order of core` | passed |
| A4 | `rooms and statuses read as words, and the OK status of each type reads OK` | passed |
| A5 | `an inspection that is no draft and a failed read give nothing` | passed |
| A6 | The RED run below | exit 1 |

GREEN: the unchanged code of `2ad88aac` passed its 5 tests in the mutant run below. `aidlc card attempt` runs the `dod_command` on the candidate and keeps the receipt.

### RED (A6)
The `dod_command` plus `--rerun` at `ca16d69a`, 2026-12-23T12:53Z: exit 1, 5 tests, 5 failures.

| Item | Line | Failure |
|---|---|---|
| A1 | 22 | expected [1, 0, 2, 1], found [0, 0, 0, 0] |
| A2 | 31 | expected `3 ratings · 3 photos · 1 note missing`, found null |
| A3 | 40 | expected `Not rated · Room photo needed`, `Photo needed · Note needed` and null, found three nulls |
| A4 | 45 | expected `Kitchen-dining` and `Bedroom 2`, found `KITCHEN-DINING` and `BEDROOM 2` |
| A5 | 55 | the stub has no catch, so the `IllegalStateException` of the read reaches the test |

### Mutants and guard sweep (R4)
One Gradle run on `2ad88aac`. Each mutant and a copy of the test had their own package, removed after the run. The unchanged code passed its 5 tests in the same run.

| Mutant of CaptureState.kt | Failed test |
|---|---|
| the chosen room is ignored | A1 |
| the last room with a gap opens | A1 |
| a chosen room that is gone gives -1 | A1 |
| a complete draft has first open room -1 | A1 |
| the chosen id is compared with the label | A1 |
| a room photo counts for each item | A2 |
| one photo reads in the plural | A2 |
| a count of zero is shown | A2 |
| a complete draft reads `missing` | A2 |
| an item names only its first gap | A3 |
| a complete item has an empty text | A3 |
| GOOD reads Good | A4 |
| the inspection type is ignored | A4 |
| the underscore stays | A4 |
| the name comes from the room key | A4 |
| a failed read throws | A5 |

No test covers a draft without rooms: `roomIndex` gives 0 there, and the page must check for rooms before it uses the index.

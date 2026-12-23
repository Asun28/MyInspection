---
id: T2-CAP2-SVC-CAPTURE-READ
title: CaptureReads gives the rooms and items of a draft with the text, the stored answer and the missing evidence of each item
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/CaptureReads.kt
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CaptureReadsTest.kt
  - specs/tasks/T2-CAP2-SVC-CAPTURE-READ.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'loadRoomSnapshots' 5ab15e5f -- android (2026-12-23): InspectionRepository.kt only, where it is private. git grep -n 'text_en' 5ab15e5f -- android/core/src/main/kotlin: the template store, the history panes and the report read it; no capture read gives the text of an item."
requirements:
  - R1. WHEN draft gets the id of an active draft, CaptureReads shall return its property, type, scheduled time and photo policy, with its rooms in walk order.
  - R2. Each room shall carry the progress that walkProgress gives for it, and its items in template order.
  - R3. Each item shall carry its stable id, its English text, its allowed statuses, its stored status and note, and the gaps that missingEvidence gives for it in that room.
  - R4. IF the draft recheck of a room save refuses the inspection, THEN draft shall return null.
  - R5. CaptureReads shall read in one transaction and write nothing.
forbid:
  - A change to a frozen path
  - A second computation of progress or gaps beside Completeness.kt
  - A database, driver, query, file or path type in a public member of CaptureReads.kt
non_goals:
  - "The member of AppServices and the two surface tests: T2-CAP2-UI-CAPTURE-ROOMS adds them with the first caller, because two waiting cards change the same files"
  - "The photos of an item (the photo tile card reads them)"
  - "The previous status of an item (screen fix 6)"
  - "A finished inspection (T3-HISTORY-COMPARE and its successors)"
acceptance:
  - "A1 [R1][R2] CaptureReadsTest - on a template with one kitchen and two bedrooms, the rooms come as kitchen, bedroom 1, bedroom 2, with the ids of createInspection and the progress of walkProgress; the property, the type, the time and the policy are those of the draft (dod)."
  - "A2 [R3] CaptureReadsTest - the four items carry their text, the allowed statuses, the status and the note, and the exact gaps in the order of core. One stable id stands in both bedrooms with different answers. A second draft with the other photo policy gives that policy, and its item rated GOOD has no gap (dod)."
  - "A3 [R4] CaptureReadsTest - an unknown id, a discarded draft and a finished inspection each give null (dod)."
  - "A4 [R5] One transactionWithResult holds every query of draft, and the function holds no write. loadRoomSnapshots changes only from private to internal (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a CaptureReads whose draft returns null. Both tests fail at the assertion that the draft of the test comes back, so this run proves no other assertion; the mutants of hygiene do."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CaptureReadsTest" --tests "nz.myinspection.core.capture.*"
dod_exit: 0
dod_assert: CaptureReadsTest passes on real SQLite in memory - rooms in walk order, each item with its text, answer and gaps, and no draft for an unknown, a discarded or a finished inspection. The capture tests of core pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the photo policy is always EVERY_RATED_ITEM (A2); the text is the stable id (A2); the note is lost (A2); the status is lost (A2); the gaps use the other photo policy (A2); the gaps are looked up by stable id alone (A2); the rooms are in the order of their keys (A1); the progress uses the other photo policy (A1); the recheck goes (A3); a discarded draft opens (A3)
doc_sync: None after merge.
---

# T2-CAP2-SVC-CAPTURE-READ

## Deliverable
The read that the capture page needs (issue #706, screen fixes 2 and 3, and open item W9 of the plan).
New: `CaptureReads.kt` and `CaptureReadsTest`. Changed: one word in `InspectionRepository.kt`.

## Why
Open item W9: no group gives the rooms and items of an inspection, the saved ratings and notes, the progress and the missing evidence. `DraftStart.Started` returns only an id.

## Design notes
- One read serves the resume of a draft and the item screen, so the plan needs no second read service for screen fix 3. The plan edit of this registration says so.
- `recheckDraft` decides which inspection opens. So the page never shows a draft whose room save core would refuse.
- The read calls `computeRoomProgress` and `computeMissingEvidence` on one snapshot. `walkProgress` and `missingEvidence` would load that snapshot twice.
- `gaps` keeps the order of `EvidenceGap`, which is the order of the `missing-evidence-strip` row of `context/DESIGN.md`.
- The raw room label and status go to the page. T2-CAP2-UI-CAPTURE-STATE turns them into words.

## Order
- This card can start now, beside every property card. T3-REPORT-IMPORT-COMMIT also changes `InspectionRepository.kt`, so the two do not run in parallel.
- T2-CAP2-UI-CAPTURE-STATE and T2-CAP2-UI-STATUS-SAVE use its types and follow it.

## Size estimate
A prototype changes 111 lines: `CaptureReads.kt` 44, `InspectionRepository.kt` 2, `CaptureReadsTest.kt` 65.
The drafter ran the tests and the mutants of this card once on 2026-12-24, on a stack of all prototypes: green, and each mutant failed its test. Not run: the three test lines for the second photo policy and their mutant, which came later, and the RED run.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `CaptureReadsTest` and of the capture package passes.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | CaptureReadsTest `a draft reads its rooms in walk order, and each item with its text, its answer and its gaps` | pass |
| A2 | The test of A1 for the four items; `an unknown, a finished and a discarded inspection give no draft` for the second draft with the policy ADVERSE_ONLY | pass |
| A3 | CaptureReadsTest `an unknown, a finished and a discarded inspection give no draft` | pass |
| A4 | The diff: one `transactionWithResult` holds the recheck and every query, and no query of `draft` writes. `loadRoomSnapshots` changes one word | ready for the reviewer |
| A5 | The `dod_command` on the test commit 707a7a90: 126 tests completed, 2 failed. Both failures are `actual value is null expected object to not be null`, at lines 43 and 60 of CaptureReadsTest | exit 1 |
| Size | 110 added and 1 deleted line outside this card file, of 120 | pass |

Mutants on the implementation commit, in one Gradle run, each on its own copy of `CaptureReads.kt` and of the test. The unchanged copy passed in the same run. Each mutant failed at an assertion.
"Reads" is the test of A1, and "no draft" is the test of A3.

| Mutant | Failing test |
| --- | --- |
| M01 the policy is always EVERY_RATED_ITEM | no draft (A2, the second draft) |
| M02 the text is the stable id | reads (A2) |
| M03 the note is lost | reads (A2) |
| M04 the status is lost | reads (A2) |
| M05 the gaps use the other policy | reads and no draft (A2) |
| M06 the gaps are looked up by stable id alone | reads and no draft (A2) |
| M07 the rooms are in the order of their keys | reads (A1) and no draft |
| M08 the progress uses the other policy | reads (A1) |
| M09 the recheck goes; only an unknown id gives null | no draft (A3) |
| M10 a discarded draft opens | no draft (A3) |
| M11 a finished inspection opens | no draft (A3) |

M11 is an addition of this run. Guard sweep: the change adds one guard, the early return after `recheckDraft`. M09, M10 and M11 loosen it, and each fails the test of A3.
Not tested here: the refusals of `recheckDraft` for an inactive property and for a tenancy of another property. `recheckDraft` does not change.

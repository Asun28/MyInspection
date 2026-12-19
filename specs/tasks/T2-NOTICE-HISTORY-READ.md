---
id: T2-NOTICE-HISTORY-READ
title: Generating a notice reads the current inspection by id and the full inspection history once
status: merged
depends_on: [T2-NOTICE-DATE-SUGGESTION]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeService.kt
  - android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt
  - specs/tasks/T2-NOTICE-HISTORY-READ.md
requirements:
  - R1. WHEN generate loads the context of an active inspection, NoticeService shall read that inspection with selectById once and the full history with selectActive once.
  - R2. IF the current inspection is soft-deleted, THEN generate shall throw IllegalStateException "no such active inspection" and write no notice.
  - R3. WHEN recordDelivery names a notice whose inspection is soft-deleted, NoticeService shall still record the delivery.
  - R4. NoticeService shall pass ComplianceEngine every active inspection of every property as history, and name the current inspection.
forbid:
  - A change to ComplianceEngine, to the compliance config, to a frozen path or to the database schema
  - A history narrowed to one property, without the current inspection, or kept between calls
  - A change to NoticeGeneration.Blocked, which T2-NOTICE-DATE-SUGGESTION defines
non_goals:
  - "A new query. Inspection.sq is frozen, and selectById already exists."
  - "The reads of recordDelivery. It already reads the inspection by id and the history once."
  - "The verdict of a delivery record whose inspection is soft-deleted. It reads INVALID_HISTORY_ENTRY on master, because the history holds active rows only."
  - "Device latency. Issue 618 measured returned rows only."
acceptance:
  - "A1 [R1][R4] NoticeServiceTest `generate reads the full history once and the current inspection by id` - with 1 and with 1,001 active rows, each generate reads by id once and the full history once. 999 Routines of another property at the same time do not block. A same-property Routine 27 days earlier adds FREQUENCY_LIMIT. Only the allowed generate writes a notice (dod)."
  - "A2 [R1] On the base of this card, the A1 generate at 40 h is blocked for short notice alone, so the date search of T2-NOTICE-DATE-SUGGESTION runs. Its reads stay one by id and one full (dod)."
  - "A3 [R2][R3] NoticeServiceTest `a deleted inspection cannot generate and its earlier notice still records delivery` - generate throws with the inspection id in the message, and the notice row records SMS, the sent time and 60 h (dod)."
  - "A4 The existing NoticeServiceTest tests pass unchanged in the same Gradle run (dod)."
  - "A5 [R4] The history is the unfiltered selectActive list, and the diff adds no filter, cache or query (reviewer-verified against the diff)."
  - "A6 RED first - with the new tests on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.NoticeServiceTest"
dod_exit: 0
dod_assert: NoticeServiceTest passes on real SQLite - each generate reads the current inspection by id once and the full history once, with 1 and with 1,001 active rows, a soft-deleted inspection cannot generate, and its notice still records delivery. The existing tests pass.
review_gate: codex {verdict:pass}
budget: 99
hygiene: R4 mutants, each must fail a named test - generate accepts a soft-deleted inspection (A3); the delivery record refuses one (A3); a second full read finds the current inspection (A1); the history holds the current inspection only (A1)
doc_sync: None after merge.
---

# T2-NOTICE-HISTORY-READ

## Deliverable
Generating a notice reads the current inspection by id and the full inspection history once (issue #618).
Changed: `NoticeService.loadContext`. New: two `NoticeServiceTest` tests and a test driver that records each query.

## Why
Issue #618: `loadContext` scans every active inspection to find the current one, then reads them all again for the history.
With 1,001 active rows, one blocked generate returned 1,001 rows twice.
`NoticeService.kt:173-177` holds the scan and `NoticeService.kt:186` the history read, on f5e1995c and on aae7fc46.

## Design notes
- `loadContext` reads the current row with the existing `selectById` in both flows.
- For generate, a soft-deleted row counts as missing, as the scan of `selectActive` did. The error message does not change.
- recordDelivery keeps the soft-deleted row and the scheduled time of the notice, as before.
- The one `selectActive` read stays the history, unfiltered. `ComplianceEngine` requires the whole history and the current id (`ComplianceEngine.kt:7-16`).
- The date search of T2-NOTICE-DATE-SUGGESTION already reuses the `NoticeContext` of the blocked check, so it adds no read.
- Alternative not taken: find the current row in the history list, with no read by id. The issue and the triage prefer the read by id.
- The test wraps the test driver and records the SQL of each query. It learns the SQL of `selectById` and `selectActive` by running each once.
- No hunk of this card overlaps a hunk of the T2-NOTICE-DATE-SUGGESTION prototype. The nearest pair is the `kotlin.test` imports of `NoticeServiceTest.kt`, two lines apart.

## Size estimate
The prototype on f5e1995c changes 69 lines: 9 in `NoticeService.kt` and 60 in `NoticeServiceTest.kt`.
The issue caps the implementation PR at 99 added plus deleted lines across all files.
The card is registered in its own commit before the run.
The card PR total counts every later change to this file, the run records included.
IF that total exceeds 99, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of NoticeServiceTest passes.

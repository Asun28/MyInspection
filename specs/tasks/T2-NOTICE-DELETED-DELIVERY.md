---
id: T2-NOTICE-DELETED-DELIVERY
title: A delivery record of a soft-deleted inspection checks the notice with that inspection row in the history
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeService.kt
  - android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt
  - specs/tasks/T2-NOTICE-DELETED-DELIVERY.md
plan_ref: plans/notice-follow-ups.md
requirements:
  - R1. WHEN recordDelivery checks a notice whose inspection is soft-deleted, NoticeService shall pass ComplianceEngine every active inspection and that inspection row once as history, with that row as the current entry.
  - R2. WHEN recordDelivery checks a notice whose inspection is active, NoticeService shall pass ComplianceEngine the active inspections alone as history.
  - R3. WHEN recordDelivery checks a notice, NoticeService shall judge the scheduled time saved on the notice, not the scheduled time of the inspection row.
  - R4. NoticeService shall store and return every reason ComplianceEngine gives, INVALID_HISTORY_ENTRY of another malformed row included.
  - R5. IF the current inspection is soft-deleted, THEN generate shall throw IllegalStateException "no such active inspection" and write no notice.
forbid:
  - A change to ComplianceEngine, to the compliance config, to a frozen path or to the database schema
  - A filter of reason keys, a skipped check or a null currentEntryId in recordDelivery
  - A new query, or a second read of the current inspection
non_goals:
  - "A refused delivery record. The decision keeps the record of a real delivery."
  - "Other soft-deleted inspections. They stay out of the history, because the frequency rule counts active visits only."
  - "A delivery record made before this card. Its stored snapshot is not checked again."
  - "The entered time on blocked notice panels (issue 627, T2-NOTICE-BLOCK-ENTERED-TIME)."
acceptance:
  - "A1 [R1][R3] NoticeServiceTest `a delivery after the inspection is deleted is judged at the notice time with the deleted row in the history` - the row moves to 20:00 after generation and is then soft-deleted. SMS 60 h before the saved 10:00 reads compliant with no reasons. The notice row stores SMS, the sent time, 60 h and a PASS snapshot (dod)."
  - "A2 [R1][R4] NoticeServiceTest `a delivery after the inspection is deleted keeps its genuine reasons and a malformed history row` - after the deletion, a delivery 40 h ahead reads NOTICE_TOO_SHORT and FREQUENCY_LIMIT against an active same-property Routine 27 days earlier. An active blank-id row of another property then gives NOTICE_TOO_SHORT and INVALID_HISTORY_ENTRY (dod)."
  - "A3 [R1] The A1 test - for the deleted inspection, a delivery before generation reads BEFORE_GENERATION and a future one reads FUTURE. A second record reads AlreadyRecorded and leaves the notice row unchanged. The inspection keeps its deleted_at (dod)."
  - "A4 [R2][R5] The existing NoticeServiceTest tests pass unchanged in the same Gradle run, `a deleted inspection cannot generate and its earlier notice still records delivery` included (dod)."
  - "A5 [R1][R4] The diff adds no query, filter or cache. The history is the one selectActive list, plus the current row only when that row is soft-deleted. currentEntryId still names the current inspection (reviewer-verified against the diff)."
  - "A6 RED first - with the new tests on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.NoticeServiceTest"
dod_exit: 0
dod_assert: NoticeServiceTest passes on real SQLite - a delivery record of a soft-deleted inspection reads compliant at the saved notice time, keeps short notice, the frequency limit and a malformed unrelated row as reasons, and keeps the time checks and the first-record lock. The existing tests pass.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - M1 no supplement (A1, A2); M2 the supplement also for an active inspection (A4); M3 the deleted row twice (A1, A2); M4 the deleted row replaces the active history (A2); M5 the check reads the time of the inspection row (A1)
doc_sync: None after merge.
---

# T2-NOTICE-DELETED-DELIVERY

## Deliverable
A delivery record of a soft-deleted inspection checks the notice with that inspection row in the history (issue #631).
Changed: the history of `NoticeService.loadContext`. New: two `NoticeServiceTest` tests and a test helper `deliver`.

## Why
Issue #631 is a follow-up of #618 (T2-NOTICE-HISTORY-READ, a non-goal there).
`recordDelivery` reads a soft-deleted inspection on purpose (`NoticeService.kt:159` on c0712da2).
Its history holds the active rows only (`NoticeService.kt:199`), so `currentEntryId` names no history row.
`ComplianceEngine.kt:101-106` then adds INVALID_HISTORY_ENTRY and skips the frequency check.
So the record of a valid delivery reads non-compliant for a reason that has nothing to do with the delivery.
Section 10 of `docs/inspection-app-requirements.md` asks each delivery record to store its validation result.

## Decision
The owner asked for Codex advice on 2026-12-20, and that advice decides: record the delivery, and add the deleted inspection row once to the history of its check.

## Design notes
- `loadContext` adds the current row to the `selectActive` list only when its `deleted_at` is set. `selectActive` never holds that row, so it appears once.
- Generate passes `activeOnly`, so its current row is always active and its history does not change.
- The added row keeps its own scheduled time. It is the current entry, so the frequency check skips it.
- The request still uses the scheduled time saved on the notice (`NoticeService.kt:158-160`). A1 pins that time with a row moved to 20:00.
- Every other active inspection stays in the history. A same-property Routine still gives FREQUENCY_LIMIT, and an unrelated blank-id row still gives INVALID_HISTORY_ENTRY.
- Rejected, as the advice lists: a refused delivery loses a real event; a filtered INVALID_HISTORY_ENTRY hides bad input; a skipped check or a null `currentEntryId` weakens the identity contract.
- A null `currentEntryId` gives the same verdicts in these tests. A5 rejects it in review instead.
- Reads stay one `selectById` and one `selectActive` per check.

## Shared hunks (issue #627)
- T2-NOTICE-BLOCK-ENTERED-TIME (#627) is to follow this card. It shares `NoticeServiceTest.kt` and `plans/notice-follow-ups.md`.
- In `NoticeServiceTest.kt` this card adds one region on c0712da2: two tests and the helper `deliver`, after the test `delivery at exactly 48 hours remains compliant and records the selected method` (line 236).
- This card changes no other line of `NoticeServiceTest.kt`: no import, no shared helper and none of the suggestion tests at lines 269-324.
- In `NoticeService.kt` this card changes only the history read of `loadContext`, lines 198-199. #627 does not change `NoticeService.kt`.
- The registration of this card creates `plans/notice-follow-ups.md` with the rows and the section of this card. #627 adds its own rows and section, and changes no row of this card.

## Size estimate
The prototype on c0712da2 changes 46 lines (45 added, 1 deleted): 4 in `NoticeService.kt` and 42 in `NoticeServiceTest.kt`.
Issue #631 states no line cap. The budget is 150, the usual cap of a card PR.
The budget counts the added and deleted lines of every file in the card PR, run records included.
Register this card and `plans/notice-follow-ups.md` before the run. A later edit of this card in the card PR counts toward the budget.
The prototype leaves 104 lines for run records. About 15 lines is the planning estimate.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of NoticeServiceTest passes.

## Attempt evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master c0712da2.
- RED, tests only: the DoD exits 1 in 133 s. A1 fails with `expected [(true, [])] but found [(false, [INVALID_HISTORY_ENTRY])]`.
- In the same run, A2 fails with `expected [[NOTICE_TOO_SHORT, FREQUENCY_LIMIT]] but found [[NOTICE_TOO_SHORT, INVALID_HISTORY_ENTRY]]`. The other 15 tests pass.
- GREEN: the DoD exits 0 in 71 s, 17 of 17 tests pass.
- DoD: the `dod_command` exits 0 in 44 s, 17 of 17 tests pass.
- Probe of the rejected alternative: no added row, and a null `currentEntryId` when no history row has the current id. The DoD exits 0, 17 of 17 tests pass. So only A5 rejects it.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | no supplement: the history holds the active rows only | both new tests |
| M2 | the supplement also for an active inspection | 16 of 17 tests, `delivery at exactly 48 hours remains compliant and records the selected method` among them |
| M3 | the deleted row twice | both new tests |
| M4 | the deleted row replaces the active history | `a delivery after the inspection is deleted keeps its genuine reasons and a malformed history row` |
| M5 | the check reads the scheduled time of the inspection row | `a delivery after the inspection is deleted is judged at the notice time with the deleted row in the history` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

Lane run of 2026-12-20 in the card worktree on origin/master 34fc5013.
- RED: commit 67fa342d holds the new tests alone. The DoD exits 1, 2 of 17 tests fail with the two messages above.
- GREEN: the DoD exits 0, 17 of 17 tests pass. M1 to M5 ran again on the candidate, and each fails the tests of the table above.
- Attempt 2: CI of PR 649 failed on the master card T3-PDF-TEXT-OP-KDOC. Merge 34b33a96 takes the master fix e27070e3, with no change to the code.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a delivery after the inspection is deleted is judged at the notice time with the deleted row in the history` | pass; M1, M3, M5 fail it |
| A2 | `a delivery after the inspection is deleted keeps its genuine reasons and a malformed history row` | pass; M1, M3, M4 fail it |
| A3 | the A1 test: BEFORE_GENERATION, FUTURE, AlreadyRecorded, deleted_at kept | pass |
| A4 | the 15 existing NoticeServiceTest tests in the same run | pass; M2 fails 16 of 17 |
| A5 | the `NoticeService.kt` diff: one `selectActive` list plus the deleted row; `currentEntryId` unchanged | for R3 |
| A6 | the DoD on commit 67fa342d | exit 1, `There were failing tests` |

## PR summary

### What
A delivery record of a soft-deleted inspection no longer reads INVALID_HISTORY_ENTRY without cause.

### Why / Intent
Issue #631: the history of the check held active rows only, so the current inspection matched no row.

### How / Behaviour
For a soft-deleted inspection, `loadContext` adds that row once to the active history. Generate still refuses a soft-deleted inspection.

### System impact
`NoticeService.loadContext` in core. No query, rule, engine or schema changes. Earlier delivery records keep their stored snapshot.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`NoticeServiceTest` gains 2 tests on real SQLite. Five mutants each fail a named test.

### Risk
Low. Only the delivery check of a soft-deleted inspection changes.

### Ownership
Card T2-NOTICE-DELETED-DELIVERY, issue #631.

### Docs
None.

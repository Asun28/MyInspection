---
slug: notice-follow-ups
title: Follow-ups of the notice cards T2-NOTICE-DATE-SUGGESTION and T2-NOTICE-HISTORY-READ
spec: docs/inspection-app-requirements.md
size: T2
status: draft
created: 2026-12-20T03:45:00Z
---

# Notice follow-ups

This plan holds the follow-up cards of the notice cards T2-NOTICE-DATE-SUGGESTION (#613) and T2-NOTICE-HISTORY-READ (#618).
Section 10 of `docs/inspection-app-requirements.md` is the requirement source: every delivery record stores its validation result.
On 2026-12-20 the owner asked for Codex advice on these issues. That advice is the decision of each card.
For the blocked notice panel, `context/DESIGN.md` lines 1717 and 1920 are the design source: a compliance block states the entered value.

## Files that change
- android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeService.kt (T2-NOTICE-DELETED-DELIVERY)
- android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt (T2-NOTICE-DELETED-DELIVERY)
- android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeReasonText.kt (T2-NOTICE-BLOCK-ENTERED-TIME)
- android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt (T2-NOTICE-BLOCK-ENTERED-TIME)
- android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt (T2-NOTICE-BLOCK-ENTERED-TIME)

## Order of work
1. T2-NOTICE-DELETED-DELIVERY (#631): a delivery record of a soft-deleted inspection checks the notice with that inspection row in the history.
2. T2-NOTICE-BLOCK-ENTERED-TIME (#627): every blocked notice panel states the entered inspection time once. It runs after T2-NOTICE-DELETED-DELIVERY merges.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T2-NOTICE-DELETED-DELIVERY | MUST | Delivery record of a soft-deleted inspection without the false INVALID_HISTORY_ENTRY | - | W1 | 150 |
| T2-NOTICE-BLOCK-ENTERED-TIME | SHOULD | Entered inspection time on every blocked notice panel, apart from the suggested date | T2-NOTICE-DELETED-DELIVERY | W2 | 150 |

## T2-NOTICE-DELETED-DELIVERY (#631)
- Decision: recordDelivery keeps recording a delivery for an existing notice whose inspection was soft-deleted.
- For that check only, the history is every active inspection plus the deleted inspection row, once.
- The check still judges the scheduled time saved on the notice.
- Generate still refuses a soft-deleted inspection.
- Rejected: a refused delivery, a filtered INVALID_HISTORY_ENTRY, a skipped check and a null currentEntryId.

## T2-NOTICE-BLOCK-ENTERED-TIME (#627)
- Decision: every blocked notice-generation panel shows the entered inspection time once, with or without a suggestion.
- Suggestions keep their bounds: short notice as the only reason, the next 7 local days, the same local time.
- The suggestion copy states that bound. No copy claims the earliest valid correction, which stays the design goal.
- A block with a second reason still gets no suggestion. Navigation stays a separate integration task.
- Rejected: the entered time only beside a suggestion, suggestions for two-reason blocks, and copy that says "earliest".

## Risks
- The cards of this plan share `NoticeServiceTest.kt`. Each card adds its tests in its own region and names its hunks in its `## Shared hunks` section.

## Proof
- T2-NOTICE-DELETED-DELIVERY: NoticeServiceTest on real SQLite, a RED run first, and the R4 mutants of the card.
- T2-NOTICE-BLOCK-ENTERED-TIME: NoticeServiceTest on real SQLite and `:app:compileDebugKotlin`, a RED run first, and the R4 mutants of the card.

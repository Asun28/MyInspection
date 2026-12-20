---
slug: schedule-retry-visibility
title: The schedule list stays readable while a failed reminder registration waits for Retry
spec: context/DESIGN.md
size: T0
status: draft
created: 2026-12-20T05:00:00Z
---

# Schedule retry visibility

This plan holds the card T4-SCHEDULE-LIST-WITH-RETRY (#623), a follow-up of T4-SCHEDULE-RETRY-PERSIST (#610).
The `feedback-banner` row of `context/DESIGN.md` is the design source: an Error banner persists and has exactly one recovery.
On 2026-12-20 the owner asked for Codex advice on #623. That advice is the decision of the card.

## Files that change
- android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
- android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt
- android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt

## Order of work
1. T4-SCHEDULE-LIST-WITH-RETRY (#623): a permanent registration failure sets a flag on the UI state, and a banner above the current screen offers the one Retry.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T4-SCHEDULE-LIST-WITH-RETRY | MUST | Failure banner with the one Retry above the current list or empty state | - | W1 | 150 |

## T4-SCHEDULE-LIST-WITH-RETRY (#623)
- Decision: a persistent, non-blocking failure banner sits above the current filtered list or its empty state.
- The banner holds the one Retry of the failed submission.
- A refresh, a filter change, a resume or a row activation registers nothing.
- The permission banner stays beside the failure banner while notifications are blocked.
- The Error screen state leaves the sealed type, because the failure no longer replaces the screen.
- Rejected: the full-screen Error until an admission, a dismiss or "show list" action, and an automatic retry on refresh.

## Risks
- T4-SCHEDULE-UI-SYMBOL-CHROME (todo) lists the same three files. Commit 9d6f96c1 changed row 1 of its glyph table from the `RETRY` slot of the `Error` state to the Retry of the failure banner.

## Proof
- T4-SCHEDULE-LIST-WITH-RETRY: ScheduleUiTest on the JVM, a RED run first, and the R4 mutants of the card.
- ScheduleScreen.kt stays compile-only evidence: no test runs Compose, and no code outside the schedule package calls it.

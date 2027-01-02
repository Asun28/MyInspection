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
The review of 2026-12-23 adds T4-SCHEDULE-RETRYABLE-RETRY: the banner also shows after a failure that a retry can end.
On 2026-12-23 the owner ruled on the open question of #753: when a reminder can never be set, the message says so and shows no Retry. T4-SCHEDULE-NO-RETRY-BANNER does that.
On 2026-12-24 T4-SCHEDULE-RETRYABLE-RETRY also takes the role and the click label of a row (issue #775) by the group rule of the owner. The issue stays open until T4-SCHEDULE-FIRST-INSPECTION shows the words of a first inspection.
The device check of T0-UI-VERIFY-HOST-THEME adds T4-SCHEDULE-LAYOUT-HOST-EDGE (#767, #768): the screen gets its gutter, each inspection becomes one list row, and the debug host gets a readable status bar.

## Files that change
- android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
- android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt
- android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt
- T4-SCHEDULE-RETRYABLE-RETRY: also android/app/src/debug/kotlin/nz/myinspection/app/verification/ScheduleVerification.kt. In ScheduleScreen.kt only the click of a row (#775)
- T4-SCHEDULE-NO-RETRY-BANNER: also ScheduleVerification.kt, three more test files and one line of context/DESIGN.md
- T4-SCHEDULE-LAYOUT-HOST-EDGE: ScheduleScreen.kt and UiVerificationActivity.kt
- T4-SCHEDULE-BUTTON-SIZE: ScheduleScreen.kt, and one comment in ScheduleModels.kt
- T4-SCHEDULE-FIRST-INSPECTION: ScheduleModels.kt, ScheduleUiTest.kt, scripts/ui-verify-main-screen.ps1 and .claude/skills/verify-main-screen/SKILL.md

## Order of work
1. T4-SCHEDULE-LIST-WITH-RETRY (#623): a permanent registration failure sets a flag on the UI state, and a banner above the current screen offers the one Retry.
2. T4-SCHEDULE-RETRYABLE-RETRY: a retryable registration failure sets the same flag and clears the pending reminder, and no resume registers a pending reminder under the banner. A row of the list is a button that opens the property (#775). It merges before T4-SCHEDULE-UI-VERIFY.
3. T4-SCHEDULE-NO-RETRY-BANNER (#753): after a permanent failure the banner says that the reminder cannot be set and holds no Retry. It merges after T5-CLEAR-CONTACT-FIXTURE and before T4-SCHEDULE-UI-VERIFY.
4. T4-SCHEDULE-LAYOUT-HOST-EDGE (#767, #768): the gutter, the list rows and the gaps of context/DESIGN.md, and the edge-to-edge call of the debug host. It waits for no card above and merges before T4-SCHEDULE-UI-VERIFY.
5. T4-SCHEDULE-FIRST-INSPECTION (#775): a row says `First inspection` where its type has no earlier inspection. It merges after T4-SCHEDULE-UI-VERIFY.
6. T4-SCHEDULE-BUTTON-SIZE: the three actions of the screen become shared buttons of at least 56dp. It merges after T4-SCHEDULE-FIRST-INSPECTION.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T4-SCHEDULE-LIST-WITH-RETRY | MUST | Failure banner with the one Retry above the current list or empty state | - | W1 | 150 |
| T4-SCHEDULE-RETRYABLE-RETRY | MUST | The same banner after a retryable failure, and a row that is a button (#775) | T4-SCHEDULE-LIST-WITH-RETRY, T4-SCHEDULE-VERIFY-FIXTURES, T4-SCHEDULE-LAYOUT-HOST-EDGE | W2 | 120 |
| T4-SCHEDULE-NO-RETRY-BANNER | MUST | A message without a Retry after a permanent failure | T4-SCHEDULE-RETRYABLE-RETRY, T5-CLEAR-CONTACT-FIXTURE | W3 | 120 |
| T4-SCHEDULE-LAYOUT-HOST-EDGE | MUST | A gutter of 16dp, one list row for each inspection, and a readable status bar in the debug host | T0-UI-VERIFY-HOST-THEME | W2 | 120 |
| T4-SCHEDULE-FIRST-INSPECTION | MUST | The words `First inspection` in a row without an earlier inspection of its type (#775) | T4-SCHEDULE-UI-VERIFY | W4 | 120 |
| T4-SCHEDULE-BUTTON-SIZE | SHOULD | Actions of at least 56dp and full width, with their words | T4-SCHEDULE-UI-VERIFY, T4-SCHEDULE-FIRST-INSPECTION | W5 | 120 |

## T4-SCHEDULE-LIST-WITH-RETRY (#623)
- Decision: a persistent, non-blocking failure banner sits above the current filtered list or its empty state.
- The banner holds the one Retry of the failed submission.
- A refresh, a filter change, a resume or a row activation registers nothing.
- The permission banner stays beside the failure banner while notifications are blocked.
- The Error screen state leaves the sealed type, because the failure no longer replaces the screen.
- Rejected: the full-screen Error until an admission, a dismiss or "show list" action, and an automatic retry on refresh.

## T4-SCHEDULE-RETRYABLE-RETRY
- It replaces R8 of T4-SCHEDULE-LIST-WITH-RETRY for a retryable failure, and R8 of T4-SCHEDULE-VERIFY-FIXTURES.
- While the banner shows, only a Retry or a reminder action registers. A resume reads the permission and leaves each pending reminder.
- Without the banner, a resume after a new grant still registers the reminder that the user asked for while the permission was refused.
- After a permanent failure the Retry of this banner registers nothing. T4-SCHEDULE-NO-RETRY-BANNER removes it.
- Issue #775: the click of a row gets the role Button and the label Open property. The texts of a row do not change. A row without an earlier inspection does not say so yet. T4-SCHEDULE-FIRST-INSPECTION shows the words `First inspection` there, and the issue closes then.

## T4-SCHEDULE-NO-RETRY-BANNER (#753)
- The owner ruled on 2026-12-23: when a reminder can never be set, the message says that it cannot be set, and it shows no Retry.
- The presenter reads the outcome that the scheduler gives with each cause. PERMANENT_FAILURE shows the message, RETRYABLE_FAILURE shows the banner with Retry.
- A failed receipt write is first answered as retryable. If no receipt was stored before, one Retry then ends in RECEIPT_QUARANTINED and the message. Otherwise the Retry stays, because WorkManager may already hold the reminder.
- The message is a Warning of `feedback-banner`. The card adds to that row of `context/DESIGN.md` that a failure that no action can end persists without a recovery.
- Under the message, a resume submits a pending reminder again, because no Retry is there to protect.
- The scheduler and the receipt states do not change.

## T4-SCHEDULE-LAYOUT-HOST-EDGE (#767, #768)
- The design source is `spacing.screen-gutter`, `interaction.adjacentTargetGap` and the `result-list-row` row of `context/DESIGN.md`, whose base is `ListItem`.
- The padding and the gaps between the parts are those of the Notice and retention screens. The rows are those of `NoticeDeliveryRow`.
- The texts, their order, the routes, the banners and the accessibility nodes do not change.
- `context/DESIGN.md` names no text style, no divider and no distance between the parts for this list. The card takes the defaults of `ListItem`, no divider, and the distances of the other screens.
- The debug host calls `enableEdgeToEdge`, as `MainActivity` does. Its index and scenarios do not change.

## T4-SCHEDULE-FIRST-INSPECTION (#775)
- The words are a text of the row, directly after its type. The button of the row merges its texts, so a screen reader says them.
- A row that is due keeps its date and its days, and gets no further words. An Ingoing or Exit row that follows an earlier one has no recurrence and gets none.
- No row of the flows of verify-schedule changes. Part 2 of the main screen flow asks for the words in the row of the new property.

## T4-SCHEDULE-BUTTON-SIZE
- `context/DESIGN.md` asks for 56dp for a primary action and for a text label on `button-primary` and `button-secondary`.
- T2-NOTICE-TOUCH-SIZE (plans/notice-follow-ups.md) did the same for the Notice screens and left these actions open.
- The owner ruled on 2026-12-24: the three buttons keep their words and do not become symbols. So no flow row changes.

## Risks
- T4-SCHEDULE-UI-SYMBOL-CHROME is superseded by T4-SCHEDULE-FIRST-INSPECTION and T4-SCHEDULE-BUTTON-SIZE. Its section Superseded says which requirement is met, dropped or open.

## Proof
- T4-SCHEDULE-LIST-WITH-RETRY: ScheduleUiTest on the JVM, a RED run first, and the R4 mutants of the card.
- T4-SCHEDULE-RETRYABLE-RETRY: ScheduleUiTest and ScheduleVerificationTest on the JVM, a source check of the row, a RED run first, and the mutants of the card.
- T4-SCHEDULE-NO-RETRY-BANNER: the same two classes, ReminderSchedulerTest and NoticeScrollVerificationTest on the JVM, a RED run first, and the mutants of the card.
- T4-SCHEDULE-BUTTON-SIZE: a source check with its mutants, the unchanged JVM tests, and one flow of its own at normal and at 200% text on emulator-5580.
- T4-SCHEDULE-FIRST-INSPECTION: ScheduleUiTest on the JVM, a RED run first, the mutants of the card, part 2 of the flow of verify-main-screen, and the two Schedule flows of verify-schedule on emulator-5580.
- T4-SCHEDULE-LAYOUT-HOST-EDGE: a source check with one part for each issue and its mutants, the unchanged JVM tests, and two flows on emulator-5580. They measure the gutter, the rows and the gaps, and the clock against the paper in light and in dark mode.
- ScheduleScreen.kt stays compile-only evidence on the JVM: no test runs Compose. The page `SchedulePage` and the debug host call it, and T4-SCHEDULE-UI-VERIFY drives the host on the emulator.

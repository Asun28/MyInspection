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
- android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeService.kt (T2-NOTICE-DELETED-DELIVERY, T2-NOTICE-CORRECTION-CORE)
- android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt (T2-NOTICE-DELETED-DELIVERY, T2-NOTICE-CORRECTION-CORE)
- android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeReasonText.kt (T2-NOTICE-BLOCK-ENTERED-TIME)
- android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt (T2-NOTICE-BLOCK-ENTERED-TIME)
- android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt (T2-NOTICE-BLOCK-ENTERED-TIME, T2-NOTICE-MISSING-INPUT, T2-NOTICE-TOUCH-SIZE, T2-NOTICE-DELIVERY-PICKER, T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTED-RESULT, T2-NOTICE-CORRECTION-FORM)
- android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeReasonText.kt (T2-NOTICE-MISSING-INPUT)
- android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeDeliveryTimeTest.kt (T2-NOTICE-MISSING-INPUT)
- android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeBlockerTest.kt (T2-NOTICE-MISSING-INPUT, T2-NOTICE-DELIVERY-PICKER, T2-NOTICE-CORRECTION-FORM)
- android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt (T2-NOTICE-MISSING-INPUT, T2-NOTICE-DELIVERY-PICKER, T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTED-RESULT, T2-NOTICE-CORRECTION-FORM)
- android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt (T2-NOTICE-MISSING-INPUT, T2-NOTICE-DELIVERY-PICKER, T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTED-RESULT, T2-NOTICE-CORRECTION-FORM)
- android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt (T2-NOTICE-MISSING-INPUT, T2-NOTICE-CORRECTED-RESULT, T2-NOTICE-CORRECTION-FORM)
- android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerControls.kt (T2-NOTICE-TOUCH-SIZE, T2-NOTICE-RECORDED-RESULT)
- android/app/src/main/kotlin/nz/myinspection/app/feature/settings/media/PhotoQualitySettings.kt (T2-NOTICE-TOUCH-SIZE)
- android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/RetentionSettingsScreen.kt (T2-NOTICE-TOUCH-SIZE)
- android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeRecordedTest.kt (T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTED-RESULT)
- android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/main/sqldelight/databases/7.db (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/test/kotlin/nz/myinspection/core/db/SchemaV8Test.kt (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/test/kotlin/nz/myinspection/core/db/SchemaV7Test.kt (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/test/kotlin/nz/myinspection/core/db/TableIdentityContractTest.kt (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/test/kotlin/nz/myinspection/core/media/archive/MediaArchiveSchemaTest.kt (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/test/kotlin/nz/myinspection/core/report/interchange/ReportInterchangeSchemaTest.kt (T2-NOTICE-CORRECTION-SCHEMA)
- android/core/src/test/kotlin/nz/myinspection/core/template/TemplateRoomSchemaTest.kt (T2-NOTICE-CORRECTION-SCHEMA)
- configs/secrets/tracked-sensitive-allowlist.json (T2-NOTICE-CORRECTION-SCHEMA)
- docs/DATABASE-DESIGN.md (T2-NOTICE-CORRECTION-SCHEMA, T2-NOTICE-CORRECTION-CORE)

## Order of work
1. T2-NOTICE-DELETED-DELIVERY (#631): a delivery record of a soft-deleted inspection checks the notice with that inspection row in the history.
2. T2-NOTICE-BLOCK-ENTERED-TIME (#627): every blocked notice panel states the entered inspection time once. It runs after T2-NOTICE-DELETED-DELIVERY merges.
3. T2-NOTICE-MISSING-INPUT (#707): one line above a disabled action names the missing input. It runs after T2-NOTICE-SCROLL-FIXTURE merges.
4. T2-NOTICE-TOUCH-SIZE (#707): the primary actions and both radio groups are full width and at least 56dp high. It runs after card 3.
5. T2-NOTICE-DELIVERY-PICKER (#707): the delivery time comes from a date picker and a time picker. It runs after card 4.
6. T2-NOTICE-RECORDED-RESULT (#707): after Record delivery the screen shows the recorded method and time, and Done. It runs after card 5 and before T2-NOTICE-UI-VERIFY.
7. T2-NOTICE-CORRECTION-SCHEMA (#746): schema v8 adds the append-only table of delivery corrections. It needs an owner version review and can run beside cards 5 and 6.
8. T2-NOTICE-CORRECTION-CORE (#746): `NoticeService.correctDelivery`. It runs after card 7.
9. T2-NOTICE-CORRECTED-RESULT (#746): a recorded notice shows each earlier record. It runs after cards 6 and 8.
10. T2-NOTICE-CORRECTION-FORM (#746): the action and the form that correct a delivery. It runs after card 9 and before T2-NOTICE-UI-VERIFY.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T2-NOTICE-DELETED-DELIVERY | MUST | Delivery record of a soft-deleted inspection without the false INVALID_HISTORY_ENTRY | - | W1 | 150 |
| T2-NOTICE-BLOCK-ENTERED-TIME | SHOULD | Entered inspection time on every blocked notice panel, apart from the suggested date | T2-NOTICE-DELETED-DELIVERY | W2 | 150 |
| T2-NOTICE-MISSING-INPUT | SHOULD | The line above a disabled action, the pure delivery time functions and two debug scenarios | T2-NOTICE-SCROLL-FIXTURE | W3 | 120 |
| T2-NOTICE-TOUCH-SIZE | SHOULD | Full-width controls of at least 56dp on the Notice, photo quality and retention screens | T2-NOTICE-MISSING-INPUT | W4 | 120 |
| T2-NOTICE-DELIVERY-PICKER | SHOULD | The delivery time as an Instant from two pickers | T2-NOTICE-TOUCH-SIZE | W5 | 120 |
| T2-NOTICE-RECORDED-RESULT | SHOULD | The delivery line, Done and the tonal Copy notice on a recorded notice | T2-NOTICE-DELIVERY-PICKER | W6 | 120 |
| T2-NOTICE-CORRECTION-SCHEMA | MUST | Schema v8: the table `notice_delivery_correction`, its migration and the snapshot `7.db` | - | W5, frozen | 120 |
| T2-NOTICE-CORRECTION-CORE | MUST | `correctDelivery`, the check of the corrected time and the list of earlier deliveries | T2-NOTICE-CORRECTION-SCHEMA | W6 | 120 |
| T2-NOTICE-CORRECTED-RESULT | MUST | One line for each earlier record on a recorded notice | T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTION-CORE | W7 | 120 |
| T2-NOTICE-CORRECTION-FORM | MUST | Correct delivery, its form, Save correction and Cancel | T2-NOTICE-CORRECTED-RESULT | W8 | 120 |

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

## T2-NOTICE-MISSING-INPUT, T2-NOTICE-TOUCH-SIZE and T2-NOTICE-DELIVERY-PICKER (#707)
- Decision: option A of issue #707, five small fixes in three cards. Each card stays within 120 changed lines, tests included.
- `context/DESIGN.md` lines 980, 1133, 1556 and 1779 are the design source.
- The three cards change `NoticeScreens.kt`, so they run one after the other. They merge before T2-NOTICE-UI-VERIFY, which records these screens.
- The Schedule actions stay with T4-SCHEDULE-BUTTON-SIZE (plans/schedule-retry-visibility.md). The look of button-primary stays with the look 2 revision.
- Fact 5 of the issue, what the screen shows after Record delivery: T2-NOTICE-RECORDED-RESULT.

## T2-NOTICE-RECORDED-RESULT (#707, fact 5)
- Decision by a stand-in agent under the owner's delegation of 2026-12-22. It is not an owner ruling.
- The same screen stays. Its status panel gets a second line: Delivery, the method and the local time, both from the NoticeRecord that core returns.
- A new action Done stands below the compliance result. It is filled on a pass and tonal on a fail, where Review inspection time stays the one filled action.
- Copy notice stays as a tonal action. It does not report a copy, because COPIED would open the delivery form again.
- Rejected in that card: a snackbar, an Edit action, an Undo action, a dialog on Done, and the delivery form on a recorded notice.
- The taller screen puts Copy notice below the fold of the Pixel_6. So flow 1 of T2-NOTICE-UI-VERIFY swipes up before it checks that button.
- Changed by the owner ruling of 2026-12-23: a recorded delivery can be corrected. The four cards of the next section add it.

## Correction of a recorded delivery (#746)
- Owner ruling, 2026-12-23. Question: "The first record is final, and the form does not say so. Do you want a warning, or a way to correct the record?" The owner chose a way to correct.
- Storage: one immutable row in `notice_delivery_correction` for each correction. The notice row keeps the first record. The highest `correction_no` is current.
- Rejected: columns on `notice` (one correction only), old values moved out of `notice` (the evidence row changes), and a second notice row (the text twice).
- The corrected time gets the whole check of recordDelivery. A breach is saved and shown as a fail. An earlier fail stays on screen after a correction to a pass.
- Refused: a future time, a time before the generation, a deleted notice and a notice with no record. The current values again write nothing.
- Allowed: any number of corrections, also after the inspection and for a deleted inspection. There is no way back to "not sent".
- Screen: `Correct delivery` below `Done` opens the delivery form in place, with no dialog. Each earlier record stands in one line below the actions.
- No sentence is added before the first Record delivery, because the record is no longer final.
- A property backup includes a correction row when its notice is included. T5-BACKUP-FORMAT-V2 writes that rule into its contract.
- No user reaches these screens yet. The state holder belongs to issue 656, and the navigation to T2-CAPTURE-UI. The card that builds the state holder takes these checks:
  - A reopened notice and the notice list show the newest correction. Core needs a public read for that.
  - Open, Cancel and system Back change nothing. A refused time shows its error, and a new time clears it before the next save.
  - Recorded and AlreadyRecorded both give the screen the current result and every earlier record.

## Risks
- T2-NOTICE-DELETED-DELIVERY and T2-NOTICE-BLOCK-ENTERED-TIME share `NoticeServiceTest.kt`. Each card adds its tests in its own region and names its hunks in its `## Shared hunks` section.

## Proof
- T2-NOTICE-DELETED-DELIVERY: NoticeServiceTest on real SQLite, a RED run first, and the R4 mutants of the card.
- T2-NOTICE-BLOCK-ENTERED-TIME: NoticeServiceTest on real SQLite and `:app:compileDebugKotlin`, a RED run first, and the R4 mutants of the card.
- T2-NOTICE-MISSING-INPUT: NoticeDeliveryTimeTest, NoticeBlockerTest and the debug host tests, a RED run first, and the R4 mutants of the card.
- T2-NOTICE-TOUCH-SIZE: a source check in the DoD, and measured heights and an edge tap on the emulator through `scripts/ui-verify-android.ps1`.
- T2-NOTICE-DELIVERY-PICKER: NoticeBlockerTest and NoticeVerificationTest, a RED run first, and the picker flow on the emulator.
- T2-NOTICE-RECORDED-RESULT: NoticeRecordedTest and NoticeVerificationTest, a RED run first, the R4 mutants of the card, and the recorded screen on the emulator.
- T2-NOTICE-CORRECTION-SCHEMA: SchemaV8Test on a copy of `7.db` and on a fresh database, the migration verification, check-secrets, a RED run first, and the R4 mutants of the card.
- T2-NOTICE-CORRECTION-CORE: NoticeServiceTest on real SQLite, a RED run first, and the R4 mutants of the card.
- T2-NOTICE-CORRECTED-RESULT and T2-NOTICE-CORRECTION-FORM: NoticeRecordedTest, NoticeBlockerTest and the debug host tests, a RED run first, the R4 mutants of each card, and the new scenarios on the emulator.

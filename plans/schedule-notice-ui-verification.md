---
slug: schedule-notice-ui-verification
title: Emulator checks of the Schedule and Notice screens through a debug-only verification host
spec: context/DESIGN.md
size: T1
status: draft
created: 2026-12-20T12:00:00Z
---

# Schedule and Notice UI verification

This plan holds the six cards of issue 656: no device check covers the Schedule and Notice screens, because the app cannot open them.
The owner delegated the design to Codex on 2026-12-20. That design, issue comment 7882380834, is the decision of each card.
On 2026-12-20 the owner also asked Codex for solutions to all open issues. That answer adds T0-UI-VERIFY-ORDER-COUNT between cards 4 and 5.
A later answer to that request adds T2-NOTICE-SCROLL-FIXTURE before card 5, so that card 6 can check a scroll.
The review of 2026-12-23 adds T0-UI-VERIFY-HOST-THEME before card 5, so that each check sees the theme of the app.
Its device check adds T4-SCHEDULE-LAYOUT-HOST-EDGE (plans/schedule-retry-visibility.md) before card 5, so that the status bar of each picture is readable.
The app opens the Schedule screen with T4-SCHEDULE-PAGE (section The Schedule page in the app). No card opens the Notice screens in the app yet.

## Files that change
- Card 1: scripts/ui-verify-android.ps1, scripts/ui-verify-main-screen.ps1, .claude/skills/verify-main-screen/SKILL.md
- Card 2: android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt, android/app/src/debug/AndroidManifest.xml, this plan
- Cards 3 and 4: ScheduleVerification.kt and NoticeVerification.kt beside UiVerificationActivity.kt, and its `scenarios` line
- T0-UI-VERIFY-ORDER-COUNT: scripts/ui-verify-android.ps1, scripts/ui-verify-android-checks.ps1, .claude/skills/verify-main-screen/SKILL.md, this plan
- T2-NOTICE-SCROLL-FIXTURE: NoticeScrollVerification.kt beside UiVerificationActivity.kt, its `scenarios` line, NoticeScrollVerificationTest.kt, this plan
- T0-UI-VERIFY-HOST-THEME: UiVerificationActivity.kt
- T4-SCHEDULE-LAYOUT-HOST-EDGE: UiVerificationActivity.kt and ScheduleScreen.kt
- T4-SCHEDULE-READ: feature/schedule/ScheduleRead.kt and ScheduleReadTest.kt
- T4-SCHEDULE-PAGE: feature/schedule/SchedulePage.kt, navigation/AppHost.kt, navigation/AppNavigation.kt, AppNavigationTest.kt, scripts/ui-verify-main-screen.ps1, .claude/skills/verify-main-screen/SKILL.md
- T5-RETENTION-UI-VERIFY: .claude/skills/verify-retention/SKILL.md, scripts/ui-verify-retention.ps1 and the skill row of docs/DELIVERY-CHAINS.md
- Cards 5 and 6: .claude/skills/verify-schedule/SKILL.md, scripts/ui-verify-schedule*.ps1, .claude/skills/verify-notice/SKILL.md, scripts/ui-verify-notice*.ps1, and the skill row of docs/DELIVERY-CHAINS.md

## Order of work
1. T0-UI-VERIFY-DRIVER: the emulator driver moves to scripts/ui-verify-android.ps1, with explicit activity, readiness and flow inputs.
2. T0-UI-VERIFY-HOST: the debug-only UiVerificationActivity hosts one scenario at a time, with safe insets and Back.
3. T4-SCHEDULE-VERIFY-FIXTURES: Schedule scenarios run ScheduleScreen through the real presenter with fake ports.
4. T2-NOTICE-VERIFY-FIXTURES: Notice scenarios run NoticeComposeScreen with copy from the real formatting helpers.
   Then T0-UI-VERIFY-ORDER-COUNT: the driver checks once and above count matching nodes and order two nodes. It needs cards 1 and 2 only.
   Then T2-NOTICE-SCROLL-FIXTURE: Notice scroll, taller than the Pixel_6 screen, sits between the Schedule and Notice scenarios.
   Then T0-UI-VERIFY-HOST-THEME: the host draws in FieldLedgerTheme, before T5-CLEAR-CONTACT-FIXTURE edits the same file.
   Then T4-SCHEDULE-LAYOUT-HOST-EDGE: the host calls enableEdgeToEdge, before card 5. T5-CLEAR-CONTACT-FIXTURE edits the same file after it.
5. T4-SCHEDULE-UI-VERIFY: the verify-schedule skill and flow drive the Schedule scenarios on the emulator.
6. T2-NOTICE-UI-VERIFY: the verify-notice skill and flow drive the Notice scenarios on the emulator.
   T5-RETENTION-UI-VERIFY (issue 708) comes after card 5 and before or after card 6. The three change the same skill row.

## Host contract (card 2, for cards 3 to 6)
- `am start -n nz.myinspection.app/.verification.UiVerificationActivity` opens the index. The driver's `-Ready` text is `UI verification`.
- The index has one button per scenario, with its name. A `UiVerificationScenario` is a name and a composable with a `report` callback.
- The line `Last event: <text>` shows the last report, `Opened <name>` or `Back from <name>`.
- The Back button and system Back close a scenario. System Back on the index closes the activity.
- The host pads by the safe drawing insets and gives the scenario a box of bounded height.
- The host draws in `FieldLedgerTheme`, as `MainActivity` does, in the light or dark mode of the device (T0-UI-VERIFY-HOST-THEME).
- The host calls `enableEdgeToEdge`, as `MainActivity` does, so the status bar is readable in both modes (T4-SCHEDULE-LAYOUT-HOST-EDGE).
- Fixtures use made-up data, one fixed instant and the zone Pacific/Auckland. They open no production database.

## The retention screen (issue 708)
T5-CLEAR-CONTACT-FIXTURE added the scenario Retention clear. T5-RETENTION-UI-VERIFY drives it: a clear that runs and ends, a clear that is rejected, and a turn of the screen while a clear runs.
- It is a verify skill and not one evidence run. No skill covers this screen, and the card that connects it to the app can run the same flow again.
- The debug host needs no change: each clear of the scenario runs 15 s, and `sample-b` is rejected.
- A clear cannot be undone, so the flow stops with an error when it reads the running state too late, and does not judge the app then.

| Card | Output | depends_on | Budget (prototype) |
|---|---|---|---|
| T5-RETENTION-UI-VERIFY | The skill verify-retention with one flow in two parts | T4-SCHEDULE-UI-VERIFY | 120 (78) |

## The Schedule page in the app
T2-CAPTURE-UI was to connect it. The cards of issue #706 replace that card for the capture pages, and none of them holds Schedule. So these cards do it:

| Card | Output | depends_on | Budget (prototype) |
|---|---|---|---|
| T4-SCHEDULE-READ | The next recurring inspection of each property, the earliest due date first | - | 120 (96) |
| T4-SCHEDULE-PAGE | The Schedule tab shows that list, and a row opens the page of its property | T4-SCHEDULE-READ, T2-CAP2-UI-PROPERTY-HUB | 120 (77) |

T4-SCHEDULE-READ can start at once. T4-SCHEDULE-RETRYABLE-RETRY gives a row its button role and its click label, which is a part of issue #775.
Not registered yet, in this order:
1. A row goes on from the page of the property to its draft or to `New inspection`, as the route table of `context/DESIGN.md` says. It needs T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS, and for an Annual row the template of T6-TEMPLATES-REST. No release shows the Schedule page before this card (ruling of the owner, 2026-12-24).
2. The control that asks for a reminder. It stands on the page of the property (ruling of the owner, 2026-12-24). `context/DESIGN.md` does not say this yet, and a row holds no second button.
3. The reminders behind that control, with the requirements of the next section.
4. The tap on a reminder notification opens Schedule. It takes the emulator check of that tap from the next section.

From T4-SCHEDULE-PAGE on, the skill verify-main-screen covers `ScheduleScreen.kt`. Each later card that changes this file runs both parts of that flow on its candidate and sets the Sync commit of the skill in its closing commit.

## Requirements for the card that connects the reminders
No card connects the Schedule page to the real `ReminderScheduler` yet. The card that does it takes these requirements:
- The implementation of `ScheduleRegistrationPort` runs `ReminderScheduler.register` on a background executor. The WorkManager query in it can wait 30 s, and a direct call from a tap would block the main thread for that time.
- Every answer of the scheduler, a synchronous one and one of the watchdog included, reaches `SchedulePresenter` on the main thread, one at a time. The presenter holds its state in a plain `var`.
- The page shows the new state after an answer that arrives without a user action.
- A registration that starts later than its tap reads the notification permission again at its start.
- Tests drive a delayed, a synchronous and a watchdog answer through the connected presenter. A synthetic probe called the presenter from two threads at once, with an answer on one and scroll events on the other. In 20,000 rounds it lost 17,352 scroll positions and 10 answers. After a lost answer the presenter ignores each later Retry of that reminder.
- An emulator check taps a reminder notification and sees the Schedule page. No code reads `ACTION_OPEN_SCHEDULE` today, so the tap opens the start page.
- An emulator check turns the notification channel off, lets a reminder run, and compares the receipt with the notification shade. `ReminderWorker` checks only the runtime permission today.

## Risks
- The release APK must hold no class of the package nz.myinspection.app.verification, so every fixture stays in that package under src/debug.
- T5-CLEAR-CONTACT-FIXTURE (issue 708) also adds a scenario to UiVerificationActivity.kt. It merges before T4-SCHEDULE-UI-VERIFY, whose Sync commit covers that file.
- T4-SCHEDULE-RETRYABLE-RETRY (plans/schedule-retry-visibility.md) changes ScheduleModels.kt, a row in ScheduleScreen.kt, and ScheduleVerification.kt. It merges before T4-SCHEDULE-UI-VERIFY, whose Sync commit covers the three files.
- T4-SCHEDULE-NO-RETRY-BANNER (plans/schedule-retry-visibility.md) also changes ScheduleScreen.kt and adds the scenario Schedule no retry. It merges after T5-CLEAR-CONTACT-FIXTURE and before T4-SCHEDULE-UI-VERIFY.
- T4-SCHEDULE-LAYOUT-HOST-EDGE also changes the layout in ScheduleScreen.kt. It merges before T4-SCHEDULE-UI-VERIFY.
- Each check boots emulator-5580 and refuses a running adb server, so one check runs at a time.

## Proof
- Card 1: the skeleton check gives equal rows before and after the move.
- Card 2: the DoD reads the debug and release APKs, and a host flow runs on emulator-5580.
- T0-UI-VERIFY-ORDER-COUNT: its checks script passes, a Host check flow uses both checks, and the skeleton check stays green.
- T2-NOTICE-SCROLL-FIXTURE: its test pins the state and the index, and one driver run on emulator-5580 shows the scroll.
- T0-UI-VERIFY-HOST-THEME: one screen of each scenario passes in light and in dark mode on emulator-5580.
- T4-SCHEDULE-READ: its JVM test. T4-SCHEDULE-PAGE: its navigation test and both parts of the main screen flow on emulator-5580.
- T5-RETENTION-UI-VERIFY: its DoD compares the flow with section Flow of the card, and both parts run on emulator-5580.
- Cards 3 to 6: the checks that each card names, with the release APK check of card 2 kept green.
